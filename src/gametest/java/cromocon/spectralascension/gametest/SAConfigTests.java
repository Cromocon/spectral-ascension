package cromocon.spectralascension.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import cromocon.spectralascension.SAConfig;
import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.compat.AlloyRecipeGate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static cromocon.spectralascension.gametest.SATestUtil.*;

/** Opzioni di SAConfig nello stato non predefinito (le altre due sono in SAFunctionTests e SAWorkstaffTargetTests). */
@GameTestHolder(SpectralAscension.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SAConfigTests {
    private static final String EMPTY = "empty";
    private static final List<String> ORES = List.of("shimmerstone_ore", "azurite_ore", "stratine_ore", "paltaeria_ore");

    private SAConfigTests() {
    }

    /**
     * mining_dimension_ores: i 4 biome modifier sono caricati (default true) e le loro condizioni, rilette dai JSON del
     * datapack, diventano false con l'opzione spenta (il caricamento li salterebbe).
     */
    @GameTest(template = EMPTY)
    public static void config_mining_dimension_ores_off(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        MinecraftServer server = helper.getLevel().getServer();
        var modifiers = server.registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        for (String ore : ORES) {
            var id = SpectralAscension.id("mining_dim/" + ore);
            if (!modifiers.containsKey(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, id))) problems.add(id + ": biome modifier non caricato con l'opzione accesa");
            var file = SpectralAscension.id("neoforge/biome_modifier/mining_dim/" + ore + ".json");
            var resource = server.getResourceManager().getResource(file);
            if (resource.isEmpty()) {
                problems.add(file + " non trovato");
                continue;
            }
            try (Reader r = resource.get().openAsReader()) {
                var json = JsonParser.parseReader(r);
                boolean on = ICondition.conditionsMatched(JsonOps.INSTANCE, json);
                SAConfig.MINING_DIMENSION_ORES.set(false);
                boolean off;
                try {
                    off = ICondition.conditionsMatched(JsonOps.INSTANCE, json);
                } finally {
                    SAConfig.MINING_DIMENSION_ORES.set(true);
                }
                report.add(ore + ": condizioni accesa " + on + ", spenta " + off);
                if (!on || off) problems.add(ore + ": condizioni accesa " + on + " / spenta " + off + " invece di true / false");
            } catch (Exception e) {
                problems.add(file + ": " + e);
            }
        }
        finish(helper, "config_mining_dimension_ores_off", problems, report);
    }

    private static CompletableFuture<Void> reload;

    /**
     * alloy_recipes: senza le mod di ATM10 NEVER (oggi le nostre restano), con -Patm ALWAYS (oggi le toglie ATM10). Vero
     * /reload, poi l'advancement della voce del libro deve seguire; infine AUTO e un altro /reload. Batch a parte: la
     * config resta cambiata per qualche tick.
     */
    @GameTest(template = EMPTY, batch = "sa_config_reload", timeoutTicks = 1200)
    public static void config_alloy_recipes_reload(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = mockPlayer(helper);
        boolean keep = atmMods();
        SAConfig.ALLOY_RECIPES.set(keep ? SAConfig.AlloyRecipes.ALWAYS : SAConfig.AlloyRecipes.NEVER);
        reload = server.reloadResources(server.getPackRepository().getSelectedIds());
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(reload.isDone(), "primo /reload in corso"))
                .thenExecute(() -> {
                    if (reload.isCompletedExceptionally()) problems.add("primo /reload fallito");
                    SAConfig.ALLOY_RECIPES.set(SAConfig.AlloyRecipes.AUTO);
                    for (String alloy : AlloyRecipeGate.ALLOYS) {
                        boolean present = server.getRecipeManager().byKey(AlloyRecipeGate.ourRecipe(alloy)).isPresent();
                        if (present != keep) problems.add(alloy + ": ricetta " + (present ? "presente" : "assente") + " con " + (keep ? "ALWAYS" : "NEVER"));
                    }
                    AlloyRecipeGate.updateAdvancement(server, Stream.of(player));
                    var adv = server.getAdvancements().get(AlloyRecipeGate.ADVANCEMENT);
                    boolean done = adv != null && player.getAdvancements().getOrStartProgress(adv).isDone();
                    if (done != keep) problems.add("advancement " + AlloyRecipeGate.ADVANCEMENT + (done ? " dato" : " non dato"));
                    report.add((keep ? "ALWAYS" : "NEVER") + ": ricette e voce del libro " + (done ? "attive" : "spente"));
                    reload = server.reloadResources(server.getPackRepository().getSelectedIds());
                })
                .thenWaitUntil(() -> helper.assertTrue(reload.isDone(), "secondo /reload in corso"))
                .thenExecute(() -> {
                    if (reload.isCompletedExceptionally()) problems.add("secondo /reload fallito");
                    report.forEach(r -> SpectralAscension.LOGGER.info("[GameTest] config_alloy_recipes_reload: {}", r));
                    if (!problems.isEmpty()) helper.fail(problems.size() + " problemi, il primo: " + problems.getFirst());
                })
                .thenSucceed();
    }

    /**
     * Revisione G1-5: con la ricetta di una sola lega tolta, il giocatore ha l'advancement della voce e quelli delle altre
     * due pagine, non quello della lega tolta; con tutte tolte nessuno. Le pagine del libro hanno quelle condizioni.
     */
    @GameTest(template = "empty")
    public static void alloy_pages_partial_removal(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = mockPlayer(helper);
        String gone = AlloyRecipeGate.ALLOYS.get(1);
        java.util.function.Predicate<net.minecraft.resources.ResourceLocation> done = id -> {
            var adv = server.getAdvancements().get(id);
            helper.assertTrue(adv != null, "advancement mancante: " + id);
            return player.getAdvancements().getOrStartProgress(adv).isDone();
        };
        AlloyRecipeGate.updateAdvancement(server, Stream.of(player), a -> true);
        AlloyRecipeGate.updateAdvancement(server, Stream.of(player), a -> !a.equals(gone));
        helper.assertTrue(done.test(AlloyRecipeGate.ADVANCEMENT), "voce del libro spenta con due leghe rimaste");
        for (String alloy : AlloyRecipeGate.ALLOYS) {
            helper.assertTrue(done.test(AlloyRecipeGate.pageAdvancement(alloy)) != alloy.equals(gone), "pagina di " + alloy + " sbagliata");
        }
        AlloyRecipeGate.updateAdvancement(server, Stream.of(player), a -> false);
        helper.assertTrue(!done.test(AlloyRecipeGate.ADVANCEMENT)
                && AlloyRecipeGate.ALLOYS.stream().noneMatch(a -> done.test(AlloyRecipeGate.pageAdvancement(a))), "con nessuna lega resta qualcosa");
        var file = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("spectrum",
                "modonomicon/books/guidebook/entries/equipment/spectral_ascension_alloys.json");
        try (var in = server.getResourceManager().getResourceOrThrow(file).open()) {
            String entry = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            for (String alloy : AlloyRecipeGate.ALLOYS) {
                helper.assertTrue(entry.contains(AlloyRecipeGate.pageAdvancement(alloy).toString()), "pagina senza condizione: " + alloy);
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        SpectralAscension.LOGGER.info("[GameTest] pagine delle leghe: tolta {}, restano le altre due", gone);
        helper.succeed();
    }
}
