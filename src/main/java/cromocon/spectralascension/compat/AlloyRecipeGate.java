package cromocon.spectralascension.compat;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import cromocon.spectralascension.SAConfig;
import cromocon.spectralascension.SpectralAscension;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Le nostre 3 ricette delle leghe di Allthemodium (gen_data.ALLOYS) servono solo dove la lega non ha già una ricetta:
 * ATM10 le fa con KubeJS (Powah, Ars, Industrial Foregoing), Allthemodium con Tinkers. Alla fine di
 * RecipeManager.apply (RecipeManagerMixin: KubeJS ha già scritto le sue ricette nella mappa JSON all'inizio di apply)
 * si toglie la nostra ricetta di ogni lega che ha una ricetta "produttrice" di un'altra mod. Si rivaluta a ogni /reload.
 * SAConfig.ALLOY_RECIPES = ALWAYS / NEVER le tiene / toglie sempre.
 * L'advancement nascosto {@link #ADVANCEMENT} (sblocca la voce del libro) si dà se almeno una delle nostre è rimasta;
 * quello di ogni lega ({@link #pageAdvancement}, sblocca la pagina della sua ricetta) se è rimasta quella.
 */
public final class AlloyRecipeGate {
    public static final List<String> ALLOYS = List.of("vibranium_allthemodium_alloy", "unobtainium_allthemodium_alloy", "unobtainium_vibranium_alloy");
    public static final ResourceLocation ADVANCEMENT = SpectralAscension.id("hidden/alloy_recipes_active");
    public static final String CRITERION = "active";

    private AlloyRecipeGate() {
    }

    public static ResourceLocation ourRecipe(String alloy) {
        return SpectralAscension.id("fusion_shrine/alloys/" + alloy + "_ingot");
    }

    /** Candidate: ricette il cui JSON sorgente nomina il lingotto di una lega. Quelle fuori dalla mappa non lo sono. */
    public static Predicate<ResourceLocation> candidates(Map<ResourceLocation, JsonElement> json) {
        return id -> {
            JsonElement j = json.get(id);
            if (j == null) return false;
            return mentionsIngot(j);
        };
    }

    private static final List<String> INGOT_IDS = ALLOYS.stream().map(a -> "allthemodium:" + a + "_ingot").toList();

    /**
     * Il JSON nomina un lingotto di lega? Stesso risultato di {@code toString().contains(...)} ma senza serializzare ogni
     * ricetta (in ATM10 decine di migliaia a ogni caricamento): si scorrono chiavi e stringhe. Gli id non hanno caratteri
     * che toString() scriverebbe in escape, quindi cercare nel testo grezzo equivale a cercare nel JSON serializzato.
     */
    static boolean mentionsIngot(JsonElement element) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                if (containsIngot(entry.getKey()) || mentionsIngot(entry.getValue())) return true;
            }
            return false;
        }
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                if (mentionsIngot(child)) return true;
            }
            return false;
        }
        return element.isJsonPrimitive() && element.getAsJsonPrimitive().isString() && containsIngot(element.getAsString());
    }

    private static boolean containsIngot(String text) {
        for (String id : INGOT_IDS) {
            if (text.contains(id)) return true;
        }
        return false;
    }

    /** Id delle nostre ricette da togliere: quelle delle leghe con una ricetta produttrice non nostra. Logga una riga per lega. */
    public static Set<ResourceLocation> toRemove(Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries, Predicate<ResourceLocation> candidate) {
        Map<ResourceLocation, String> ingotToAlloy = new HashMap<>();
        for (String alloy : ALLOYS) ingotToAlloy.put(ResourceLocation.fromNamespaceAndPath("allthemodium", alloy + "_ingot"), alloy);
        Set<ResourceLocation> present = new HashSet<>();
        Map<String, ResourceLocation> producers = new HashMap<>();
        for (RecipeHolder<?> holder : recipes) {
            if (holder.id().getNamespace().equals(SpectralAscension.MOD_ID)) {
                present.add(holder.id());
                continue;
            }
            // solo le candidate: durante apply i tag non sono legati e getResultItem di altre mod (es. IE) mette in cache un output vuoto
            if (!candidate.test(holder.id())) continue;
            try {
                ItemStack result = holder.value().getResultItem(registries);
                String alloy = result.isEmpty() ? null : ingotToAlloy.get(BuiltInRegistries.ITEM.getKey(result.getItem()));
                if (alloy == null || producers.containsKey(alloy)) continue;
                if (holder.value().getIngredients().stream().noneMatch(i -> mentions(i, alloy, registries))) producers.put(alloy, holder.id());
            } catch (RuntimeException ignored) {
                // ricette speciali che non sanno dare un risultato o gli ingredienti senza un input: non contano
            }
        }
        Set<ResourceLocation> remove = new HashSet<>();
        for (String alloy : ALLOYS) {
            ResourceLocation ours = ourRecipe(alloy);
            if (!present.contains(ours)) continue;
            ResourceLocation other = producers.get(alloy);
            SAConfig.AlloyRecipes mode = SAConfig.ALLOY_RECIPES.get();
            if (mode == SAConfig.AlloyRecipes.NEVER) {
                remove.add(ours);
                SpectralAscension.LOGGER.info("Alloy recipe {} removed: alloy_recipes = NEVER", ours);
            } else if (mode == SAConfig.AlloyRecipes.ALWAYS) {
                SpectralAscension.LOGGER.info("Alloy recipe {} kept: alloy_recipes = ALWAYS", ours);
            } else if (other == null) {
                SpectralAscension.LOGGER.info("Alloy recipe {} kept: no other recipe makes {}", ours, alloy);
            } else {
                remove.add(ours);
                SpectralAscension.LOGGER.info("Alloy recipe {} removed: {} already makes {}", ours, other, alloy);
            }
        }
        return remove;
    }

    /**
     * L'ingrediente nomina la lega (blocco, pepita, polvere: id dell'oggetto o del tag)? Si legge il JSON dell'ingrediente,
     * non getItems(): durante apply i tag non sono ancora legati e getItems() metterebbe in cache un risultato sbagliato.
     */
    private static boolean mentions(Ingredient ingredient, String alloy, HolderLookup.Provider registries) {
        return Ingredient.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), ingredient).result()
                .map(json -> json.toString().contains(alloy))
                .orElse(true); // non leggibile: meglio tenere la nostra ricetta (al massimo un doppione) che toglierla a torto
    }

    /** Dà o toglie l'advancement nascosto ai giocatori: login e dopo /reload (gli advancement sono già ricaricati). */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        updateAdvancement(event.getPlayerList().getServer(), event.getRelevantPlayers());
    }

    public static ResourceLocation pageAdvancement(String alloy) {
        return SpectralAscension.id("hidden/alloy_recipe_active/" + alloy);
    }

    public static void updateAdvancement(MinecraftServer server, Stream<ServerPlayer> players) {
        updateAdvancement(server, players, a -> server.getRecipeManager().byKey(ourRecipe(a)).isPresent());
    }

    /** Come sopra, ma dice {@code kept} quali ricette di lega sono rimaste (così i test provano una rimozione parziale). */
    public static void updateAdvancement(MinecraftServer server, Stream<ServerPlayer> players, Predicate<String> kept) {
        Map<ResourceLocation, Boolean> wanted = new HashMap<>();
        wanted.put(ADVANCEMENT, ALLOYS.stream().anyMatch(kept));
        ALLOYS.forEach(a -> wanted.put(pageAdvancement(a), kept.test(a)));
        players.forEach(p -> wanted.forEach((id, active) -> {
            AdvancementHolder advancement = server.getAdvancements().get(id);
            if (advancement == null) return;
            if (active) p.getAdvancements().award(advancement, CRITERION);
            else p.getAdvancements().revoke(advancement, CRITERION);
        }));
    }
}
