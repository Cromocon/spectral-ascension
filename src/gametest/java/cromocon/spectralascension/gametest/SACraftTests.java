package cromocon.spectralascension.gametest;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.compat.AlloyRecipeGate;
import cromocon.spectralascension.item.SAEnchantCap;
import cromocon.spectralascension.item.SAEnchantLevels;
import cromocon.spectralascension.item.SATier;
import cromocon.spectralascension.registry.SABlocks;
import cromocon.spectralascension.registry.SAItems;
import de.dafuqs.spectrum.api.item.Preenchanted;
import de.dafuqs.spectrum.blocks.fusion_shrine.FusionShrineBlockEntity;
import de.dafuqs.spectrum.recipe.fusion_shrine.FusionShrineRecipe;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import de.dafuqs.spectrum.registries.SpectrumItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static cromocon.spectralascension.gametest.SATestUtil.*;

/**
 * Craft veri per tutte le 64 ricette dei tier (la mazza di bedrock: SAMaceTests), seguendo la catena T6 → T7 → T8 → Alloy come un giocatore:
 * <ul>
 * <li>Fusion Shrine (tutti i pezzi di T6, T7, T8 e Alloy dal 2026-11-19): shrine piazzata, liquido del tier a
 * pieno, ingredienti negli slot, {@code matches} e poi {@code craft}. Il risultato esce a terra; quello del tier prima
 * fa da base al tier dopo, quindi si controlla che gli incantesimi passino (copy_components: vince il più alto).</li>
 * </ul>
 * La base di partenza di ogni catena è l'oggetto di Spectrum con un incantesimo in più (Looting/Lure/... dove
 * accettato) per vedere se sopravvive.
 */
@GameTestHolder(SpectralAscension.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SACraftTests {
    private static final String EMPTY = "empty";
    private static final List<SATier> TIERS = List.of(SATier.T6, SATier.T7, SATier.T8, SATier.ALLOY);
    private static final List<String> KINDS = List.of("workstaff", "ultra_greatsword", "crossbow", "bident", "axe", "shovel", "hoe",
            "sword", "bow", "fishing_rod", "shears", "mace", "helmet", "chestplate", "leggings", "boots");

    private SACraftTests() {
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void craft_chain_all(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var access = level.registryAccess();
        var manager = level.getServer().getRecipeManager();
        int row = 0;
        for (String kind : KINDS) {
            ItemStack previous = ItemStack.EMPTY;
            List<String> line = new ArrayList<>();
            for (SATier tier : TIERS) {
                Item item = SAFunctionTests.item(tier, kind);
                String id = id(item);
                String tierId = "t" + (tier.ordinal() + 6);
                var fusion = manager.byKey(SpectralAscension.id("fusion_shrine/" + tierId + "/" + id));
                BlockPos base = SAFunctionTests.slot(helper, row++ % 12);
                ItemStack result;
                if (fusion.isPresent()) {
                    result = fusionCraft(helper, (FusionShrineRecipe) fusion.get().value(), previous, base, problems, id);
                } else {
                    problems.add(id + ": nessuna ricetta");
                    break;
                }
                if (result.isEmpty()) break;
                if (!result.is(item)) problems.add(id + ": il craft dà " + result);
                if (!result.has(DataComponents.UNBREAKABLE)) problems.add(id + ": dopo il craft non è indistruttibile");
                // incantesimi del risultato: almeno quelli della ricetta
                var want = SAItems.defaultEnchantments(item);
                var reg = access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                for (var e : want.entrySet()) {
                    if (result.getEnchantments().getLevel(reg.getOrThrow(e.getKey())) < e.getValue())
                        problems.add(id + ": dopo il craft " + e.getKey().location() + " " + result.getEnchantments().getLevel(reg.getOrThrow(e.getKey())) + " invece di " + e.getValue());
                }
                // con la Fusion Shrine gli incantesimi della base restano (vince il livello più alto, senza somma)
                if (fusion.isPresent() && !previous.isEmpty() && !(item instanceof cromocon.spectralascension.item.SABident)) {
                    for (var e : previous.getEnchantments().entrySet()) {
                        int lvl = result.getEnchantments().getLevel(e.getKey());
                        // G1: gli stivali T6 -> T7 perdono Fire Protection (GatedSpectrumRecipeMixin); da T7 in poi resta quella che c'è
                        if (e.getKey().is(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION) && tier == SATier.T7 && kind.equals("boots")) {
                            if (lvl != 0) problems.add(id + ": Fire Protection " + lvl + " dopo T6 → T7, doveva uscire");
                            continue;
                        }
                        int expected = Math.max(e.getIntValue(), want.entrySet().stream().filter(w -> e.getKey().is(w.getKey())).mapToInt(Map.Entry::getValue).findFirst().orElse(0));
                        if (result.supportsEnchantment(e.getKey()) && lvl != expected)
                            problems.add(id + ": " + e.getKey().getRegisteredName() + " " + e.getIntValue() + " della base → " + lvl + " invece di " + expected);
                    }
                }
                line.add(id + " (Fusion)" + " " + enchList(result));
                previous = result;
            }
            report.add(String.join(" → ", line));
        }
        finish(helper, "catena di craft", problems, report);
    }

    /** Spec T7 (decisione dell'utente 2026-11-19): vibranium, polvere di onice, tick, xp, incantesimi del risultato. */
    private record T7Spec(int vibranium, int onyx, int time, float xp, Map<String, Integer> enchantments) {
    }

    private static final Map<String, T7Spec> T7_SPEC = Map.ofEntries(
            Map.entry("workstaff", new T7Spec(8, 64, 2000, 48f, Map.of("fortune", 7, "efficiency", 8, "foundry", 1))),
            Map.entry("axe", new T7Spec(8, 64, 1600, 24f, Map.of("efficiency", 8))),
            Map.entry("shovel", new T7Spec(4, 32, 1600, 24f, Map.of("efficiency", 8))),
            Map.entry("hoe", new T7Spec(4, 32, 1600, 24f, Map.of("fortune", 7))),
            Map.entry("sword", new T7Spec(6, 48, 1600, 24f, Map.of("sharpness", 8))),
            Map.entry("bow", new T7Spec(6, 48, 1600, 24f, Map.of("power", 8))),
            Map.entry("fishing_rod", new T7Spec(4, 32, 1600, 24f, Map.of("luck_of_the_sea", 7, "lure", 4))),
            Map.entry("shears", new T7Spec(2, 16, 1600, 24f, Map.of("efficiency", 8))),
            Map.entry("mace", new T7Spec(8, 64, 2000, 48f, Map.of("wind_burst", 7))),
            Map.entry("ultra_greatsword", new T7Spec(8, 64, 2000, 48f, Map.of("sweeping_edge", 7))),
            Map.entry("crossbow", new T7Spec(6, 48, 2000, 48f, Map.of("piercing", 7, "quick_charge", 4))),
            Map.entry("bident", new T7Spec(8, 64, 2000, 48f, Map.of("impaling", 9))),
            Map.entry("helmet", new T7Spec(5, 32, 1600, 24f, Map.of("projectile_protection", 10))),
            Map.entry("chestplate", new T7Spec(8, 64, 1600, 24f, Map.of("protection", 7))),
            Map.entry("leggings", new T7Spec(7, 64, 1600, 24f, Map.of("blast_protection", 8))),
            Map.entry("boots", new T7Spec(4, 32, 1600, 24f, Map.of("feather_falling", 10))));

    /** Spec T8 (decisione dell'utente 2026-11-19): unobtainium, polvere di moonstone, tick, xp, incantesimi del risultato. */
    private record T8Spec(int unobtainium, int moonstone, int time, float xp, Map<String, Integer> enchantments) {
    }

    private static final Map<String, T8Spec> T8_SPEC = Map.ofEntries(
            Map.entry("workstaff", new T8Spec(8, 64, 2400, 64f, Map.of("fortune", 8, "efficiency", 9, "foundry", 1, "inventory_insertion", 1))),
            Map.entry("axe", new T8Spec(8, 64, 2000, 48f, Map.of("efficiency", 9))),
            Map.entry("shovel", new T8Spec(4, 32, 2000, 48f, Map.of("efficiency", 9))),
            Map.entry("hoe", new T8Spec(4, 32, 2000, 48f, Map.of("fortune", 8))),
            Map.entry("sword", new T8Spec(6, 48, 2000, 48f, Map.of("sharpness", 9))),
            Map.entry("bow", new T8Spec(6, 48, 2000, 48f, Map.of("power", 9))),
            Map.entry("fishing_rod", new T8Spec(4, 32, 2000, 48f, Map.of("luck_of_the_sea", 8, "lure", 5))),
            Map.entry("shears", new T8Spec(2, 16, 2000, 48f, Map.of("efficiency", 9))),
            Map.entry("mace", new T8Spec(8, 64, 2400, 64f, Map.of("wind_burst", 8))),
            Map.entry("ultra_greatsword", new T8Spec(8, 64, 2400, 64f, Map.of("sweeping_edge", 8))),
            Map.entry("crossbow", new T8Spec(6, 48, 2400, 64f, Map.of("piercing", 8, "quick_charge", 4, "sniping", 1))),
            Map.entry("bident", new T8Spec(8, 64, 2400, 64f, Map.of("impaling", 10))),
            Map.entry("helmet", new T8Spec(5, 32, 2000, 48f, Map.of("projectile_protection", 11))),
            Map.entry("chestplate", new T8Spec(8, 64, 2000, 48f, Map.of("protection", 8, "inexorable", 1))),
            Map.entry("leggings", new T8Spec(7, 64, 2000, 48f, Map.of("blast_protection", 9))),
            Map.entry("boots", new T8Spec(4, 32, 2000, 48f, Map.of("feather_falling", 11))));

    /**
     * Spec T9 (decisione dell'utente 2026-11-19): Colorful Shooting Star, Pure Diamond (attrezzi semplici), Stardust, tick, xp. Gli incantesimi sono quelli
     * congelati del T9 (T9_ENCHANTMENTS in gen_data.py = SAItems.PRISMATIC_*).
     */
    private record T9Spec(int stars, int pureDiamond, int stardust, int time, float xp, Map<String, Integer> enchantments) {
    }

    private static final Map<String, T9Spec> T9_SPEC = Map.ofEntries(
            Map.entry("workstaff", new T9Spec(1, 0, 32, 2400, 64f, Map.of("fortune", 10, "efficiency", 11, "foundry", 1, "inventory_insertion", 1))),
            Map.entry("ultra_greatsword", new T9Spec(1, 0, 32, 2400, 64f, Map.of("sweeping_edge", 10))),
            Map.entry("bident", new T9Spec(1, 0, 32, 2400, 64f, Map.of("impaling", 12))),
            Map.entry("crossbow", new T9Spec(1, 0, 24, 2400, 64f, Map.of("piercing", 10, "quick_charge", 4, "sniping", 2))),
            Map.entry("axe", new T9Spec(0, 4, 32, 2000, 48f, Map.of("efficiency", 11))),
            Map.entry("shovel", new T9Spec(0, 3, 16, 2000, 48f, Map.of("efficiency", 11))),
            Map.entry("hoe", new T9Spec(0, 3, 16, 2000, 48f, Map.of("fortune", 10))),
            Map.entry("sword", new T9Spec(0, 4, 24, 2000, 48f, Map.of("sharpness", 11))),
            Map.entry("bow", new T9Spec(0, 4, 24, 2000, 48f, Map.of("power", 11))),
            Map.entry("fishing_rod", new T9Spec(0, 3, 16, 2000, 48f, Map.of("luck_of_the_sea", 10, "lure", 5))),
            Map.entry("shears", new T9Spec(0, 2, 8, 2000, 48f, Map.of("efficiency", 11))),
            Map.entry("mace", new T9Spec(1, 0, 32, 2400, 64f, Map.of("wind_burst", 10))),
            Map.entry("helmet", new T9Spec(1, 0, 20, 2000, 48f, Map.of("projectile_protection", 13))),
            Map.entry("chestplate", new T9Spec(1, 0, 32, 2000, 48f, Map.of("protection", 10))),
            Map.entry("leggings", new T9Spec(1, 0, 28, 2000, 48f, Map.of("blast_protection", 11))),
            Map.entry("boots", new T9Spec(1, 0, 16, 2000, 48f, Map.of("feather_falling", 13))));

    private static final Map<String, Map<String, Integer>> T6_FIXED = Map.of(
            "workstaff", Map.of("fortune", 6, "efficiency", 7), "hoe", Map.of("fortune", 6),
            "crossbow", Map.of("quick_charge", 3, "piercing", 6), "bident", Map.of("impaling", 8));

    /** Libro incantato con Inexorable I (l'ingrediente della corazza T8). */
    static ItemStack inexorableBook(GameTestHelper helper) {
        var reg = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var stored = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        stored.set(reg.getOrThrow(de.dafuqs.spectrum.registries.SpectrumEnchantmentKeys.INEXORABLE), 1);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
        return book;
    }

    /** Libro incantato con Feather Falling al livello dato (l'ingrediente degli stivali T7 vuole esattamente V). */
    static ItemStack featherFallingBook(GameTestHelper helper, int level) {
        var reg = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var stored = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        stored.set(reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FEATHER_FALLING), level);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
        return book;
    }

    /**
     * Ingredienti fusi dopo il T6 (2026-12-02), subito dopo la base: Ashen Circlet nell'elmo T7, libro di Feather Falling V
     * negli stivali T7, libro di Inexorable nella corazza T8, Ring of Aerial Grace negli stivali T9. Controlla l'ingrediente e lo toglie, così il resto dei controlli
     * resta quello di prima (base, metalli, polveri).
     */
    private static List<de.dafuqs.spectrum.api.recipe.IngredientStack> withoutExtra(GameTestHelper helper, String tierKind,
            List<de.dafuqs.spectrum.api.recipe.IngredientStack> ing, List<String> problems) {
        ItemStack want = switch (tierKind) {
            case "t7/helmet" -> new ItemStack(SpectrumItems.ASHEN_CIRCLET.get());
            case "t7/boots" -> featherFallingBook(helper, 5);
            case "t8/chestplate" -> inexorableBook(helper);
            case "t9/boots" -> new ItemStack(SpectrumItems.RING_OF_AERIAL_GRACE.get());
            default -> ItemStack.EMPTY;
        };
        if (want.isEmpty()) return ing;
        if (ing.size() < 2 || !ing.get(1).test(want) || ing.get(1).getCount() != 1) {
            problems.add(tierKind + ": il secondo ingrediente non è 1 " + want);
            return ing;
        }
        if (want.is(Items.ENCHANTED_BOOK) && ing.get(1).test(new ItemStack(Items.ENCHANTED_BOOK)))
            problems.add(tierKind + ": la ricetta accetta un libro senza Inexorable");
        // Stivali T7: esattamente V (min e max), né IV (sotto il vanilla, nessun overenchanting) né VI.
        if (tierKind.equals("t7/boots")) {
            for (int wrong : new int[]{1, 4, 6, 7})
                if (ing.get(1).test(featherFallingBook(helper, wrong))) problems.add(tierKind + ": la ricetta accetta Feather Falling " + wrong);
        }
        List<de.dafuqs.spectrum.api.recipe.IngredientStack> out = new ArrayList<>(ing);
        out.remove(1);
        // Elmo T7 (2026-12-04): anche 1 paio di stivali T6, restituito senza Fire Protection (umbral_helmet_returns_boots).
        if (tierKind.equals("t7/helmet")) {
            if (out.size() < 2 || !out.get(1).test(new ItemStack(SAItems.TRICHROMATIC_BOOTS.get())) || out.get(1).getCount() != 1)
                problems.add(tierKind + ": il terzo ingrediente non è 1 paio di stivali T6");
            else out.remove(1);
        }
        return out;
    }

    /**
     * La tabella di base «senza Apothic» (SAEnchantLevels.PLAIN_BASE, uguale a gen_data.SPECTRUM_BASE_LEVELS) coincide con gli
     * oggetti veri di Spectrum da cui si fanno i T6 (preimpostati di bedrock e glass crest; la mazza parte dalla nostra
     * mazza di bedrock). Dove il pezzo non ha l'incantesimo (Efficiency sulla workstaff) vale il massimo vanilla, V.
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void enchant_base_levels_match_spectrum(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        Map<String, Item> bases = new java.util.LinkedHashMap<>();
        bases.put("workstaff", SpectrumItems.GLASS_CREST_WORKSTAFF.get());
        bases.put("ultra_greatsword", SpectrumItems.GLASS_CREST_ULTRA_GREATSWORD.get());
        bases.put("crossbow", SpectrumItems.GLASS_CREST_CROSSBOW.get());
        bases.put("bident", SpectrumItems.FEROCIOUS_GLASS_CREST_BIDENT.get());
        bases.put("axe", SpectrumItems.BEDROCK_AXE.get());
        bases.put("shovel", SpectrumItems.BEDROCK_SHOVEL.get());
        bases.put("hoe", SpectrumItems.BEDROCK_HOE.get());
        bases.put("sword", SpectrumItems.BEDROCK_SWORD.get());
        bases.put("bow", SpectrumItems.BEDROCK_BOW.get());
        bases.put("fishing_rod", SpectrumItems.BEDROCK_FISHING_ROD.get());
        bases.put("shears", SpectrumItems.BEDROCK_SHEARS.get());
        bases.put("mace", SAItems.BEDROCK_MACE.get());
        bases.put("helmet", SpectrumItems.BEDROCK_HELMET.get());
        bases.put("chestplate", SpectrumItems.BEDROCK_CHESTPLATE.get());
        bases.put("leggings", SpectrumItems.BEDROCK_LEGGINGS.get());
        bases.put("boots", SpectrumItems.BEDROCK_BOOTS.get());
        for (String key : new java.util.TreeSet<>(SAEnchantLevels.plainKeys())) {
            String kind = key.substring(0, key.indexOf('/')), ench = key.substring(key.indexOf('/') + 1);
            Item base = bases.get(kind);
            int real = SAItems.defaultEnchantments(base).entrySet().stream()
                    .filter(e -> e.getKey().location().getPath().equals(ench)).mapToInt(Map.Entry::getValue).findFirst().orElse(-1);
            Integer vanilla = Map.of("efficiency", 5, "feather_falling", 4).get(ench); // senza: massimo vanilla (workstaff Efficiency V, stivali T7+ Feather Falling IV)
            int want = real >= 0 ? real : vanilla == null ? -1 : vanilla;
            int got = SAEnchantLevels.plainBase(kind, ench).orElse(-1);
            report.add(key + " base " + id(base) + ": " + got + (real >= 0 ? "" : " (massimo vanilla)"));
            if (got != want) problems.add(key + ": tabella " + got + " invece di " + want + " (" + id(base) + ")");
            if (real < 0 && vanilla == null) problems.add(key + ": il pezzo di Spectrum non ha l'incantesimo, serve il massimo vanilla di " + ench);
        }
        finish(helper, "livelli di base senza Apothic = Spectrum", problems, report);
    }

    /** Tetti della modalità attiva: ATM10 (42) con Apothic; senza, solo i principali, al livello T8 più alto fra gli oggetti. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void enchant_caps_follow_mode(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var registry = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        boolean apothic = SAEnchantLevels.apothic();
        Map<String, Integer> plain = new HashMap<>();
        for (String key : SAEnchantLevels.plainKeys()) {
            String kind = key.substring(0, key.indexOf('/')), ench = key.substring(key.indexOf('/') + 1);
            // T7 = T6 + 1, T8 = T7 + 1, T9 = T8 + 2 (senza Apothic)
            int t6 = SAEnchantLevels.main(false, SATier.T6, kind, ench);
            if (SAEnchantLevels.main(false, SATier.T7, kind, ench) != t6 + 1 || SAEnchantLevels.main(false, SATier.T8, kind, ench) != t6 + 2
                    || SAEnchantLevels.main(false, SATier.ALLOY, kind, ench) != t6 + 4) problems.add(key + ": T7/T8/T9 non sono T6 + 1, + 2, + 4");
            if (t6 != SAEnchantLevels.plainBase(kind, ench).getAsInt() + 1) problems.add(key + ": T6 non è base + 1");
            plain.merge(ench, SAEnchantLevels.main(false, SATier.T8, kind, ench), Math::max);
            // con Apothic: tetto ATM10 - 2, - 1, 0, + 2
            int t8 = SAEnchantLevels.main(true, SATier.T8, kind, ench);
            if (SAEnchantLevels.main(true, SATier.T6, kind, ench) != t8 - 2 || SAEnchantLevels.main(true, SATier.T7, kind, ench) != t8 - 1
                    || SAEnchantLevels.main(true, SATier.ALLOY, kind, ench) != t8 + 2) problems.add(key + ": con Apothic non è tetto - 2, - 1, 0, + 2");
        }
        report.add("tetti senza Apothic " + new java.util.TreeMap<>(plain));
        // Feather Falling (stivali T7+): tetto 11 con Apothic, 7 senza (livello T8 degli stivali); il T9 lo supera, come gli altri
        var feather = registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FEATHER_FALLING);
        int featherCap = apothic ? 11 : 7;
        if (SAEnchantCap.tableCap(feather).orElse(-1) != featherCap) problems.add("tetto di Feather Falling " + SAEnchantCap.tableCap(feather) + " invece di " + featherCap);
        var tooHigh = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        tooHigh.set(feather, 20);
        if (SAEnchantCap.clamp(tooHigh.toImmutable()).getLevel(feather) != featherCap) problems.add("Feather Falling XX non è tagliato a " + featherCap + " (Enchanter)");
        if (!plain.equals(SAEnchantLevels.plainCaps())) problems.add("plainCaps " + SAEnchantLevels.plainCaps() + " invece di " + plain);
        if (!apothic) {
            var ids = SAEnchantCap.capIds();
            if (ids.size() != plain.size()) problems.add("senza Apothic i tetti sono " + ids.size() + " invece di " + plain.size());
            for (var e : plain.entrySet()) {
                int cap = SAEnchantCap.tableCap(registry.getOrThrow(net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.ENCHANTMENT, net.minecraft.resources.ResourceLocation.withDefaultNamespace(e.getKey())))).orElse(-1);
                if (cap != e.getValue()) problems.add(e.getKey() + ": tetto " + cap + " invece di " + e.getValue());
            }
            var thorns = registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.THORNS);
            if (SAEnchantCap.tableCap(thorns).isPresent()) problems.add("Thorns non è principale di nessun oggetto: niente tetto nostro");
        } else if (SAEnchantCap.capIds().size() != 42) problems.add("con Apothic i tetti sono " + SAEnchantCap.capIds().size() + " invece di 42");
        finish(helper, "tetti secondo la modalità", problems, report);
    }

    /**
     * Livelli attesi nella modalità attiva (con o senza Apothic Enchanting): gli incantesimi PRINCIPALI di {@code kind} al
     * livello di SAEnchantLevels, i secondari (Quick Charge, Lure, Foundry...) come nella tabella data.
     */
    static Map<String, Integer> forMode(SATier tier, String kind, Map<String, Integer> table) {
        Map<String, Integer> out = new HashMap<>(table);
        for (var e : table.entrySet()) {
            if (SAEnchantLevels.plainBase(kind, e.getKey()).isPresent())
                out.put(e.getKey(), SAEnchantLevels.main(SAEnchantLevels.apothic(), tier, kind, e.getKey()));
        }
        return out;
    }

    private static Map<String, Integer> enchMap(ItemStack stack) {
        Map<String, Integer> out = new HashMap<>();
        stack.getEnchantments().entrySet().forEach(e -> out.put(e.getKey().unwrapKey().orElseThrow().location().getPath(), e.getIntValue()));
        return out;
    }

    /** Le 16 ricette T7 sono tutte Fusion Shrine (Dragonrot, pezzo T6 + vibranium + onice), niente Pedestal; T6 corretti. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void t7_fusion_recipes(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var access = level.registryAccess();
        var manager = level.getServer().getRecipeManager();
        for (String kind : KINDS) {
            Item t7 = SAFunctionTests.item(SATier.T7, kind), t6 = SAFunctionTests.item(SATier.T6, kind);
            String id = id(t7);
            if (manager.byKey(SpectralAscension.id("pedestal/tier4/t7/" + id)).isPresent()) problems.add(id + ": esiste ancora la ricetta Pedestal");
            var holder = manager.byKey(SpectralAscension.id("fusion_shrine/t7/" + id));
            if (holder.isEmpty() || !(holder.get().value() instanceof FusionShrineRecipe r)) {
                problems.add(id + ": manca la ricetta Fusion Shrine");
                continue;
            }
            T7Spec spec = T7_SPEC.get(kind);
            var ing = withoutExtra(helper, "t7/" + kind, r.getIngredientStacks(), problems);
            if (ing.size() != 3) {
                problems.add(id + ": " + ing.size() + " ingredienti invece di 3");
                continue;
            }
            if (!ing.get(0).test(new ItemStack(t6))) problems.add(id + ": il primo ingrediente non è " + id(t6));
            if (ing.get(1).getCount() != spec.vibranium()) problems.add(id + ": vibranium " + ing.get(1).getCount() + " invece di " + spec.vibranium());
            if (ing.get(1).getItems().noneMatch(i -> BuiltInRegistries.ITEM.getKey(i.getItem()).getPath().contains("vibranium")))
                problems.add(id + ": il secondo ingrediente non è vibranium");
            if (ing.get(2).getCount() != spec.onyx() || ing.get(2).getItems().noneMatch(i -> i.is(SpectrumItems.ONYX_POWDER.get())))
                problems.add(id + ": onice " + ing.get(2).getCount() + " invece di " + spec.onyx());
            if (!BuiltInRegistries.FLUID.getKey(r.getFluid().getStacks()[0].getFluid()).toString().equals("spectrum:dragonrot"))
                problems.add(id + ": il liquido non è Dragonrot");
            if (r.getCraftingTime() != spec.time()) problems.add(id + ": tempo " + r.getCraftingTime() + " invece di " + spec.time());
            if (Math.abs(r.getExperience() - spec.xp()) > 1e-4) problems.add(id + ": xp " + r.getExperience() + " invece di " + spec.xp());
            if (!r.areYieldAndEfficiencyUpgradesDisabled()) problems.add(id + ": upgrade Yield non disabilitati");
            var got = enchMap(r.getResultItem(access));
            // Il result salvato non scrive i livelli (dipendono da Apothic; il craft vero è craft_chain_all), ma getResultItem
            // (guidebook, EMI/JEI/REI) mostra i preimpostati della modalità (FusionShrineResultMixin).
            Map<String, Integer> wantResult = forMode(SATier.T7, kind, spec.enchantments());
            if (!got.equals(wantResult)) problems.add(id + ": incantesimi del risultato " + got + " invece di " + wantResult);
            Map<String, Integer> dflt = new HashMap<>();
            SAItems.defaultEnchantments(t7).forEach((k, v) -> dflt.put(k.location().getPath(), v));
            if (!dflt.equals(forMode(SATier.T7, kind, spec.enchantments()))) problems.add(id + ": gli incantesimi di default dell'oggetto sono " + dflt + " invece di " + forMode(SATier.T7, kind, spec.enchantments()));
            report.add(id + " " + got);
        }
        for (var e : T6_FIXED.entrySet()) {
            Item t6 = SAFunctionTests.item(SATier.T6, e.getKey());
            var holder = manager.byKey(SpectralAscension.id("fusion_shrine/t6/" + id(t6)));
            if (holder.isEmpty()) {
                problems.add(id(t6) + ": manca la ricetta");
                continue;
            }
            var got = enchMap(((FusionShrineRecipe) holder.get().value()).getResultItem(access));
            Map<String, Integer> dflt6 = new HashMap<>();
            SAItems.defaultEnchantments(t6).forEach((k, v) -> dflt6.put(k.location().getPath(), v));
            if (!dflt6.equals(forMode(SATier.T6, e.getKey(), e.getValue()))) problems.add(id(t6) + ": incantesimi di default " + dflt6 + " invece di " + forMode(SATier.T6, e.getKey(), e.getValue()));
            // getResultItem mostra i preimpostati della modalità (FusionShrineResultMixin).
            if (!got.equals(dflt6)) problems.add(id(t6) + ": il result mostrato ha " + got + " invece di " + dflt6);
        }
        finish(helper, "ricette T7 e T6 corrette", problems, report);
    }

    /** Le 16 ricette T8 sono tutte Fusion Shrine (Dragonrot, pezzo T7 + unobtainium + moonstone), niente Pedestal. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void t8_fusion_recipes(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var access = level.registryAccess();
        var manager = level.getServer().getRecipeManager();
        for (String kind : KINDS) {
            Item t8 = SAFunctionTests.item(SATier.T8, kind), t7 = SAFunctionTests.item(SATier.T7, kind);
            String id = id(t8);
            if (manager.byKey(SpectralAscension.id("pedestal/tier4/t8/" + id)).isPresent()) problems.add(id + ": esiste ancora la ricetta Pedestal");
            var holder = manager.byKey(SpectralAscension.id("fusion_shrine/t8/" + id));
            if (holder.isEmpty() || !(holder.get().value() instanceof FusionShrineRecipe r)) {
                problems.add(id + ": manca la ricetta Fusion Shrine");
                continue;
            }
            T8Spec spec = T8_SPEC.get(kind);
            var ing = withoutExtra(helper, "t8/" + kind, r.getIngredientStacks(), problems);
            if (ing.size() != 3) {
                problems.add(id + ": " + ing.size() + " ingredienti invece di 3");
                continue;
            }
            if (!ing.get(0).test(new ItemStack(t7))) problems.add(id + ": il primo ingrediente non è " + id(t7));
            if (ing.get(1).getCount() != spec.unobtainium()) problems.add(id + ": unobtainium " + ing.get(1).getCount() + " invece di " + spec.unobtainium());
            if (ing.get(1).getItems().noneMatch(i -> BuiltInRegistries.ITEM.getKey(i.getItem()).getPath().contains("unobtainium")))
                problems.add(id + ": il secondo ingrediente non è unobtainium");
            if (ing.get(2).getCount() != spec.moonstone() || ing.get(2).getItems().noneMatch(i -> i.is(SpectrumItems.MOONSTONE_POWDER.get())))
                problems.add(id + ": moonstone " + ing.get(2).getCount() + " invece di " + spec.moonstone());
            if (!BuiltInRegistries.FLUID.getKey(r.getFluid().getStacks()[0].getFluid()).toString().equals("spectrum:dragonrot"))
                problems.add(id + ": il liquido non è Dragonrot");
            if (r.getCraftingTime() != spec.time()) problems.add(id + ": tempo " + r.getCraftingTime() + " invece di " + spec.time());
            if (Math.abs(r.getExperience() - spec.xp()) > 1e-4) problems.add(id + ": xp " + r.getExperience() + " invece di " + spec.xp());
            if (!r.areYieldAndEfficiencyUpgradesDisabled()) problems.add(id + ": upgrade Yield non disabilitati");
            var got = enchMap(r.getResultItem(access));
            // getResultItem mostra i preimpostati della modalità (FusionShrineResultMixin); il craft vero è craft_chain_all.
            Map<String, Integer> wantResult = forMode(SATier.T8, kind, spec.enchantments());
            if (!got.equals(wantResult)) problems.add(id + ": incantesimi del risultato " + got + " invece di " + wantResult);
            Map<String, Integer> dflt = new HashMap<>();
            SAItems.defaultEnchantments(t8).forEach((k, v) -> dflt.put(k.location().getPath(), v));
            if (!dflt.equals(forMode(SATier.T8, kind, spec.enchantments()))) problems.add(id + ": gli incantesimi di default dell'oggetto sono " + dflt + " invece di " + forMode(SATier.T8, kind, spec.enchantments()));
            report.add(id + " " + got);
        }
        finish(helper, "ricette T8", problems, report);
    }

    /**
     * Le 16 ricette T9 sono tutte Fusion Shrine (Dragonrot, pezzo T8 + 1 lingotto per ciascuna delle 3 leghe + 1 Colorful
     * Shooting Star oppure, sui 7 attrezzi semplici, Pure Diamond + Stardust), niente Pedestal e niente polveri di gemma.
     * Per il set: 9 stelle e 23 Pure Diamond (2026-12-04).
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void t9_fusion_recipes(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var access = level.registryAccess();
        var manager = level.getServer().getRecipeManager();
        List<String> alloyNames = List.of("vibranium_allthemodium_alloy", "unobtainium_allthemodium_alloy", "unobtainium_vibranium_alloy");
        Item star = SpectrumBlocks.COLORFUL_SHOOTING_STAR.get().asItem();
        report.add("Colorful Shooting Star: pila massima " + new ItemStack(star).getMaxStackSize());
        int totalStars = 0, totalDiamond = 0;
        for (String kind : KINDS) {
            Item t9 = SAFunctionTests.item(SATier.ALLOY, kind), t8 = SAFunctionTests.item(SATier.T8, kind);
            String id = id(t9);
            if (manager.byKey(SpectralAscension.id("pedestal/tier4/t9/" + id)).isPresent()) problems.add(id + ": esiste ancora la ricetta Pedestal");
            var holder = manager.byKey(SpectralAscension.id("fusion_shrine/t9/" + id));
            if (holder.isEmpty() || !(holder.get().value() instanceof FusionShrineRecipe r)) {
                problems.add(id + ": manca la ricetta Fusion Shrine");
                continue;
            }
            T9Spec spec = T9_SPEC.get(kind);
            var ing = withoutExtra(helper, "t9/" + kind, r.getIngredientStacks(), problems);
            // La Colorful Shooting Star si impila a 1: ogni stella ha il suo slot (count 1); il Pure Diamond ha un solo slot con count N; poi la Stardust.
            int expectedSize = 5 + spec.stars() + (spec.pureDiamond() > 0 ? 1 : 0);
            if (ing.size() != expectedSize) {
                problems.add(id + ": " + ing.size() + " ingredienti invece di " + expectedSize);
                continue;
            }
            if (!ing.get(0).test(new ItemStack(t8))) problems.add(id + ": il primo ingrediente non è " + id(t8));
            for (int a = 0; a < 3; a++) {
                var slot = ing.get(1 + a);
                Item ingot = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("allthemodium", alloyNames.get(a) + "_ingot"));
                if (slot.getCount() != 1) problems.add(id + ": " + alloyNames.get(a) + " " + slot.getCount() + " invece di 1");
                if (!slot.test(new ItemStack(ingot, 64))) problems.add(id + ": l'ingrediente " + (2 + a) + " non è " + alloyNames.get(a));
            }
            for (int n = 0; n < spec.stars(); n++) {
                var slot = ing.get(4 + n);
                if (slot.getCount() != 1 || slot.getItems().noneMatch(i -> i.is(star)))
                    problems.add(id + ": slot " + (5 + n) + " non è 1 Colorful Shooting Star");
            }
            int next = 4 + spec.stars();
            if (spec.pureDiamond() > 0) {
                var diamond = ing.get(next++);
                if (diamond.getCount() != spec.pureDiamond() || diamond.getItems().noneMatch(i -> i.is(SpectrumItems.PURE_DIAMOND.get())))
                    problems.add(id + ": Pure Diamond " + diamond.getCount() + " invece di " + spec.pureDiamond());
            }
            totalStars += (int) ing.stream().filter(i -> i.getItems().anyMatch(x -> x.is(star))).count();
            totalDiamond += ing.stream().filter(i -> i.getItems().anyMatch(x -> x.is(SpectrumItems.PURE_DIAMOND.get()))).mapToInt(i -> i.getCount()).sum();
            var dust = ing.get(next);
            if (dust.getCount() != spec.stardust() || dust.getItems().noneMatch(i -> i.is(SpectrumItems.STARDUST.get())))
                problems.add(id + ": Stardust " + dust.getCount() + " invece di " + spec.stardust());
            if (!BuiltInRegistries.FLUID.getKey(r.getFluid().getStacks()[0].getFluid()).toString().equals("spectrum:dragonrot"))
                problems.add(id + ": il liquido non è Dragonrot");
            if (r.getCraftingTime() != spec.time()) problems.add(id + ": tempo " + r.getCraftingTime() + " invece di " + spec.time());
            if (Math.abs(r.getExperience() - spec.xp()) > 1e-4) problems.add(id + ": xp " + r.getExperience() + " invece di " + spec.xp());
            if (!r.areYieldAndEfficiencyUpgradesDisabled()) problems.add(id + ": upgrade Yield non disabilitati");
            var got = enchMap(r.getResultItem(access));
            // getResultItem mostra i preimpostati della modalità (FusionShrineResultMixin); il craft vero è craft_chain_all.
            Map<String, Integer> wantResult = forMode(SATier.ALLOY, kind, spec.enchantments());
            if (!got.equals(wantResult)) problems.add(id + ": incantesimi del risultato " + got + " invece di " + wantResult);
            Map<String, Integer> dflt = new HashMap<>();
            SAItems.defaultEnchantments(t9).forEach((k, v) -> dflt.put(k.location().getPath(), v));
            if (!dflt.equals(forMode(SATier.ALLOY, kind, spec.enchantments()))) problems.add(id + ": gli incantesimi di default dell'oggetto sono " + dflt + " invece di " + forMode(SATier.ALLOY, kind, spec.enchantments()));
            report.add(id + " " + got);
        }
        if (totalStars != 9) problems.add("Colorful Shooting Star per il set: " + totalStars + " invece di 9");
        if (totalDiamond != 23) problems.add("Pure Diamond per il set: " + totalDiamond + " invece di 23");
        finish(helper, "ricette T9", problems, report);
    }

    /** Tempo e meteo come /time set e /weather (Level.isRaining legge rainLevel, che /weather fa salire piano: qui subito). */
    private static void setWorld(net.minecraft.server.level.ServerLevel level, long time, boolean rain) {
        level.setDayTime(time);
        level.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, false);
        level.setRainLevel(rain ? 1f : 0f);
        level.setThunderLevel(0f);
    }

    /**
     * Le 3 leghe di Allthemodium alla Fusion Shrine (gen_data.ALLOYS). Spectrum controlla world_conditions solo all'avvio
     * del craft (FusionShrineBlockEntity.serverTick, craftingTime == 0, con areConditionMetCurrently): qui si mette il
     * mondo nella condizione sbagliata (la ricetta non deve partire) e poi in quella giusta, e si fa il craft. Tempo e
     * meteo tornano come prima nello stesso tick. Nell'ambiente di sviluppo nessun'altra ricetta fa le leghe (quella
     * blocco → lingotto di Allthemodium non conta): AlloyRecipeGate non toglie nulla e dà l'advancement della voce.
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void alloy_fusion_recipes(GameTestHelper helper) {
        if (atmMods()) {
            // con -Patm le leghe le fa ATM10 e AlloyRecipeGate toglie le nostre: lo controlla atm_alloys_removed_by_atm_script
            SpectralAscension.LOGGER.info("[GameTest] {}: saltato con le mod di ATM10 (leghe fatte da ATM10)", "ricette delle leghe");
            helper.succeed();
            return;
        }
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var server = level.getServer();
        long savedTime = level.getDayTime();
        boolean savedRain = level.isRaining();
        // gemBlock: il blocco compatto nostro (SABlocks) che la ricetta chiede, 1 solo (2026-11-28)
        record Case(String alloy, long okTime, boolean okRain, long badTime, boolean badRain, Item gemBlock) {
        }
        var cases = List.of(new Case("vibranium_allthemodium_alloy", 6000, false, 6000, true, SABlocks.STRATINE_GEM_BLOCK.asItem()),  // giorno + sereno
                new Case("unobtainium_allthemodium_alloy", 18000, false, 6000, false, SABlocks.PALTAERIA_GEM_BLOCK.asItem()),        // notte
                new Case("unobtainium_vibranium_alloy", 6000, true, 6000, false, SABlocks.MIDNIGHT_CHIP_BLOCK.asItem()));            // pioggia
        int row = 0;
        try {
            for (Case c : cases) {
                String rid = "fusion_shrine/alloys/" + c.alloy() + "_ingot";
                var holder = server.getRecipeManager().byKey(SpectralAscension.id(rid));
                if (holder.isEmpty() || !(holder.get().value() instanceof FusionShrineRecipe r)) {
                    problems.add(rid + ": manca la ricetta");
                    continue;
                }
                Item ingot = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("allthemodium", c.alloy() + "_ingot"));
                if (r.getIngredientStacks().size() != 7) problems.add(rid + ": " + r.getIngredientStacks().size() + " ingredienti invece di 7");
                if (r.getIngredientStacks().stream().noneMatch(i -> i.test(new ItemStack(c.gemBlock())) && i.getCount() == 1))
                    problems.add(rid + ": non chiede 1 " + id(c.gemBlock()));
                if (r.getCraftingTime() != 1200 || Math.abs(r.getExperience() - 32f) > 1e-4) problems.add(rid + ": tempo/xp " + r.getCraftingTime() + "/" + r.getExperience());
                if (!r.areYieldAndEfficiencyUpgradesDisabled()) problems.add(rid + ": upgrade Yield non disabilitati");
                ItemStack out = r.getResultItem(level.registryAccess());
                if (!out.is(ingot) || out.getCount() != 1) problems.add(rid + ": risultato " + out);
                BlockPos pos = SAFunctionTests.slot(helper, row++);
                setWorld(level, c.badTime(), c.badRain());
                if (r.areConditionMetCurrently(level, pos)) problems.add(rid + ": parte anche col mondo sbagliato");
                setWorld(level, c.okTime(), c.okRain());
                if (!r.areConditionMetCurrently(level, pos)) {
                    problems.add(rid + ": non parte col mondo giusto");
                    continue;
                }
                ItemStack result = fusionCraft(helper, r, ItemStack.EMPTY, pos, problems, rid);
                if (!result.is(ingot) || result.getCount() != 1) problems.add(rid + ": il craft dà " + result);
                report.add(c.alloy() + " → " + result);
            }
            var removed = AlloyRecipeGate.toRemove(server.getRecipeManager().getRecipes(), level.registryAccess(), id -> true);
            if (!removed.isEmpty()) problems.add("AlloyRecipeGate toglierebbe " + removed);
            ServerPlayer player = mockPlayer(helper);
            AlloyRecipeGate.updateAdvancement(server, java.util.stream.Stream.of(player));
            var adv = server.getAdvancements().get(AlloyRecipeGate.ADVANCEMENT);
            if (adv == null || !player.getAdvancements().getOrStartProgress(adv).isDone()) problems.add("advancement " + AlloyRecipeGate.ADVANCEMENT + " non dato");
        } finally {
            setWorld(level, savedTime, savedRain);
        }
        finish(helper, "ricette delle leghe", problems, report);
    }

    private static final java.util.function.Predicate<net.minecraft.resources.ResourceLocation> FAKE = id -> id.getNamespace().equals("sa_fake");

    private static RecipeHolder<?> fakeRecipe(String path, Item result, Ingredient ingredient) {
        return new RecipeHolder<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sa_fake", path),
                new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(result), NonNullList.of(Ingredient.EMPTY, ingredient)));
    }

    private static Item alloyIngot(String alloy) {
        return BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("allthemodium", alloy + "_ingot"));
    }

    private static TagKey<Item> itemTag(String id) {
        return TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.ResourceLocation.parse(id));
    }

    /**
     * AlloyRecipeGate sulle ricette vere più ricette finte: (a) un'altra ricetta che fa la lega vibranium-allthemodium da
     * oggetti qualsiasi → si toglie solo la nostra di quella lega; (b) blocco → lingotto, polvere → lingotto e pepita →
     * lingotto (oggetto o tag col nome della lega) non contano → non si toglie nulla.
     */
    @GameTest(template = EMPTY)
    public static void alloy_recipe_gate(GameTestHelper helper) {
        if (atmMods()) {
            // con -Patm le leghe le fa ATM10 e AlloyRecipeGate toglie le nostre: lo controlla atm_alloys_removed_by_atm_script
            SpectralAscension.LOGGER.info("[GameTest] {}: saltato con le mod di ATM10 (leghe fatte da ATM10)", "filtro delle ricette delle leghe");
            helper.succeed();
            return;
        }
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var real = level.getServer().getRecipeManager().getRecipes();
        var vib = AlloyRecipeGate.ALLOYS.get(0);
        List<RecipeHolder<?>> withProducer = new ArrayList<>(real);
        withProducer.add(fakeRecipe("powah_like", alloyIngot(vib), Ingredient.of(Items.DIRT)));
        var removedA = AlloyRecipeGate.toRemove(withProducer, level.registryAccess(), FAKE);
        if (!removedA.equals(java.util.Set.of(AlloyRecipeGate.ourRecipe(vib)))) problems.add("(a) tolte " + removedA + " invece della sola " + vib);
        report.add("(a) tolte " + removedA);
        List<RecipeHolder<?>> onlyForms = new ArrayList<>(real);
        for (String alloy : AlloyRecipeGate.ALLOYS) {
            Item block = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("allthemodium", alloy + "_block"));
            onlyForms.add(fakeRecipe(alloy + "_from_block", alloyIngot(alloy), Ingredient.of(block)));
            onlyForms.add(fakeRecipe(alloy + "_from_dust", alloyIngot(alloy), Ingredient.of(itemTag("c:dusts/" + alloy))));
            onlyForms.add(fakeRecipe(alloy + "_from_nugget", alloyIngot(alloy), Ingredient.of(itemTag("c:nuggets/" + alloy))));
        }
        var removedB = AlloyRecipeGate.toRemove(onlyForms, level.registryAccess(), FAKE);
        if (!removedB.isEmpty()) problems.add("(b) tolte " + removedB + " con sole ricette blocco/polvere/pepita → lingotto");
        report.add("(b) tolte " + removedB);
        // (c) le non candidate non si interrogano (getResultItem di IE in apply mette in cache un output vuoto); la candidata sì
        int[] calls = {0};
        List<RecipeHolder<?>> counted = new ArrayList<>(real);
        for (String path : List.of("not_candidate", "candidate")) {
            counted.add(new RecipeHolder<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sa_fake", path),
                    new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(alloyIngot(vib)), NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.DIRT))) {
                        @Override
                        public ItemStack getResultItem(net.minecraft.core.HolderLookup.Provider registries) {
                            if (path.equals("not_candidate")) calls[0]++;
                            return super.getResultItem(registries);
                        }
                    }));
        }
        var removedC = AlloyRecipeGate.toRemove(counted, level.registryAccess(), id -> id.getPath().equals("candidate"));
        if (calls[0] != 0) problems.add("(c) getResultItem chiamato " + calls[0] + " volte su una non candidata");
        if (!removedC.equals(java.util.Set.of(AlloyRecipeGate.ourRecipe(vib)))) problems.add("(c) tolte " + removedC + " invece della sola " + vib);
        var json = Map.<net.minecraft.resources.ResourceLocation, com.google.gson.JsonElement>of(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sa_fake", "j"), com.google.gson.JsonParser.parseString("{\"result\":{\"id\":\"allthemodium:" + vib + "_ingot\"}}"));
        var cand = AlloyRecipeGate.candidates(json);
        if (!cand.test(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sa_fake", "j")) || cand.test(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sa_fake", "k")))
            problems.add("(c) candidates() sbagliato");
        report.add("(c) tolte " + removedC + ", chiamate sulla non candidata " + calls[0]);
        finish(helper, "filtro delle ricette delle leghe", problems, report);
    }

    /**
     * Blocchi compatti (SABlocks, gen_data.COMPACT_BLOCKS): proprietà del bismuth_block di Spectrum, drop di sé stessi
     * col piccone (anche di legno) e niente a mani nude, ricette 9 → 1 e 1 → 9 col lucchetto della gemma, colore Ink,
     * sotto-tab Resources. Il Midnight Chip Block blocca la luce (cubo opaco).
     */
    @GameTest(template = EMPTY)
    public static void compact_blocks(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var params = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess());
        List<ItemStack> resources = new ArrayList<>();
        for (var sub : ((de.dafuqs.fractal.interfaces.ICreativeTabParent) de.dafuqs.spectrum.registries.SpectrumItemGroups.MAIN.get()).fractal$getChildren()) {
            if (sub.getIdentifier().equals(de.dafuqs.spectrum.api.item_group.ItemGroupIDs.SUBTAB_RESOURCES)) {
                sub.buildContents(params);
                resources.addAll(sub.getDisplayItems());
            }
        }
        record Gem(net.minecraft.world.level.block.Block block, Item gem, String unlock, Object ink) {
        }
        var gems = List.of(
                new Gem(SABlocks.MIDNIGHT_CHIP_BLOCK.get(), SpectrumItems.MIDNIGHT_CHIP.get(), "spectrum:midgame/collect_midnight_chip", de.dafuqs.spectrum.api.ink.color.InkColors.GRAY),
                new Gem(SABlocks.STRATINE_GEM_BLOCK.get(), SpectrumItems.STRATINE_GEM.get(), "spectrum:hidden/collect_stratine_gem", de.dafuqs.spectrum.api.ink.color.InkColors.RED),
                new Gem(SABlocks.PALTAERIA_GEM_BLOCK.get(), SpectrumItems.PALTAERIA_GEM.get(), "spectrum:hidden/collect_paltaeria_gem", de.dafuqs.spectrum.api.ink.color.InkColors.LIGHT_BLUE));
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        int row = 0;
        for (Gem g : gems) {
            Item item = g.block().asItem();
            String name = id(item);
            var state = g.block().defaultBlockState();
            if (!(item instanceof net.minecraft.world.item.BlockItem)) problems.add(name + ": nessun BlockItem");
            // Midnight Chip come il bismuth_block; Stratine/Paltaeria come i floatblock di Spectrum (utente 2026-12-02)
            var model = g.block() == SABlocks.STRATINE_GEM_BLOCK.get() ? SpectrumBlocks.STRATINE_FLOATBLOCK.get()
                    : g.block() == SABlocks.PALTAERIA_GEM_BLOCK.get() ? SpectrumBlocks.PALTAERIA_FLOATBLOCK.get() : SpectrumBlocks.BISMUTH_BLOCK.get();
            var ref = model.defaultBlockState();
            if (state.getDestroySpeed(level, BlockPos.ZERO) != ref.getDestroySpeed(level, BlockPos.ZERO)
                    || g.block().getExplosionResistance() != model.getExplosionResistance()
                    || !state.requiresCorrectToolForDrops() || state.getSoundType() != ref.getSoundType())
                problems.add(name + ": proprietà diverse da " + id(model.asItem()));
            if (!state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)) problems.add(name + ": non è in mineable/pickaxe");
            if (!new ItemStack(net.minecraft.world.item.Items.WOODEN_PICKAXE).isCorrectToolForDrops(state)) problems.add(name + ": il piccone di legno non basta");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (player.hasCorrectToolForDrops(state)) problems.add(name + ": si raccoglie a mani nude");
            if (state.getLightBlock(level, BlockPos.ZERO) != 15) problems.add(name + ": non blocca la luce");
            // Rotto davvero dal giocatore col piccone: il drop a terra è il blocco.
            BlockPos pos = SAFunctionTests.slot(helper, row++);
            level.setBlockAndUpdate(pos, state);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
            var drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, null, player, player.getMainHandItem());
            if (drops.size() != 1 || !drops.getFirst().is(item) || drops.getFirst().getCount() != 1) problems.add(name + ": drop " + drops);
            level.removeBlock(pos, false);
            // Compattazione come jar:data/spectrum/recipe/crafting_table/compacting/bismuth_*.json.
            String gemPath = BuiltInRegistries.ITEM.getKey(g.gem()).getPath();
            var toBlock = recipes.byKey(SpectralAscension.id("crafting_table/compacting/" + name));
            var toGems = recipes.byKey(SpectralAscension.id("crafting_table/compacting/" + gemPath + "_from_" + name));
            var reg = level.registryAccess();
            if (toBlock.isEmpty() || !(toBlock.get().value() instanceof de.dafuqs.spectrum.api.recipe.GatedRecipe<?> gb)
                    || !toBlock.get().value().getResultItem(reg).is(item) || toBlock.get().value().getIngredients().size() != 9
                    || !toBlock.get().value().getIngredients().stream().allMatch(i -> i.test(new ItemStack(g.gem())))
                    || !gb.getRequiredAdvancement().map(Object::toString).orElse("").equals(g.unlock()))
                problems.add(name + ": ricetta 9 → 1 mancante o sbagliata");
            if (toGems.isEmpty() || !(toGems.get().value() instanceof de.dafuqs.spectrum.api.recipe.GatedRecipe<?> gg)
                    || !toGems.get().value().getResultItem(reg).is(g.gem()) || toGems.get().value().getResultItem(reg).getCount() != 9
                    || !gg.getRequiredAdvancement().map(Object::toString).orElse("").equals(g.unlock()))
                problems.add(name + ": ricetta 1 → 9 mancante o sbagliata");
            var ink = de.dafuqs.spectrum.api.color.ColorRegistry.ITEM_COLORS.getInkColor(item);
            if (ink.isEmpty() || ink.get() != g.ink()) problems.add(name + ": colore Ink " + ink);
            if (resources.stream().noneMatch(st -> st.is(item))) problems.add(name + ": non è nella sotto-tab Resources");
            report.add(name + " ok");
        }
        finish(helper, "blocchi compatti", problems, report);
    }

    private static String enchList(ItemStack stack) {
        List<String> out = new ArrayList<>();
        stack.getEnchantments().entrySet().forEach(e -> out.add(e.getKey().getRegisteredName().replace("minecraft:", "") + " " + e.getIntValue()));
        return out.toString();
    }

    /** Shieldgrasp Amulet con questa quantità di Blue Ink (0 = vuoto). */
    private static ItemStack amulet(long ink) {
        ItemStack stack = new ItemStack(SpectrumItems.SHIELDGRASP_AMULET.get());
        if (ink > 0) {
            var item = (de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem) stack.getItem();
            item.setEnergyStorage(stack, new de.dafuqs.spectrum.api.ink.storage.FixedSingleInkStorage(
                    de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK, de.dafuqs.spectrum.api.ink.color.InkColors.BLUE, ink));
        }
        return stack;
    }

    /**
     * Potenziamento a Ink dello Shieldgrasp Amulet ereditato dagli stivali (2026-11-27, 2026-12-02). Craft veri alla Fusion
     * Shrine degli stivali T6 con un amuleto pieno (12 Dike → bonus 10), con 800 Ink (4 → bonus 2) e vuoto (bonus 0): gli
     * stivali partono con l'Ink dell'amuleto. Gli stivali T6 col bonus 10 → T7: il bonus si congela in dike_bonus e l'Ink
     * non passa. Dike del set = (4 + 6 + 8 + 2 + bonus) × 2, letto dagli stivali indossati; cambiare stivali lo aggiorna.
     * Tooltip: Dike reale del set e riga del potenziamento sugli stivali.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void boots_amulet_ink_bonus(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var manager = helper.getLevel().getServer().getRecipeManager();
        var t6 = (FusionShrineRecipe) manager.byKey(SpectralAscension.id("fusion_shrine/t6/trichromatic_boots")).orElseThrow().value();
        var t7 = (FusionShrineRecipe) manager.byKey(SpectralAscension.id("fusion_shrine/t7/umbral_boots")).orElseThrow().value();
        var bonusType = cromocon.spectralascension.registry.SAComponents.DIKE_BONUS.get();
        record Case(String name, long ink, int bonus) {
        }
        Map<Integer, ItemStack> boots = new HashMap<>();
        int row = 0;
        for (Case c : List.of(new Case("amuleto pieno", de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK, 10),
                new Case("amuleto con 800 Ink", 800, 2), new Case("amuleto vuoto", 0, 0))) {
            ItemStack amulet = amulet(c.ink());
            int amuletDike = ((de.dafuqs.spectrum.items.trinkets.AzureDikeAmuletItem) amulet.getItem()).maxAzureDike(amulet);
            ItemStack out = fusionCraft(helper, t6, ItemStack.EMPTY, SAFunctionTests.slot(helper, row++), problems, "trichromatic_boots (" + c.name() + ")",
                    s -> s.is(SpectrumItems.SHIELDGRASP_AMULET.get()) ? amulet.copy() : s);
            if (out.isEmpty()) continue;
            // Dal 2026-12-02 gli stivali T6 tengono l'Ink dell'amuleto (SAInkBootsItem): il bonus si calcola da quella.
            int got = cromocon.spectralascension.item.SAArmorSet.bonus(out);
            long ink = ((cromocon.spectralascension.item.SAInkBootsItem) out.getItem()).ink(out);
            if (got != c.bonus()) problems.add(c.name() + " (" + amuletDike + " Dike): stivali con bonus " + got + " invece di " + c.bonus());
            if (ink != c.ink()) problems.add(c.name() + ": stivali con " + ink + " Ink invece di " + c.ink());
            if (out.has(bonusType)) problems.add(c.name() + ": stivali T6 con dike_bonus (deve contare solo l'Ink)");
            boots.put(c.bonus(), out);
            report.add(c.name() + ": amuleto " + amuletDike + " Dike → stivali T6 con " + ink + " Ink, bonus " + got);
        }
        // T6 → T7: il bonus si congela in dike_bonus, la riserva di Ink non passa.
        ItemStack t7Boots = boots.containsKey(10) ? fusionCraft(helper, t7, boots.get(10), SAFunctionTests.slot(helper, row++), problems, "umbral_boots (bonus 10)") : ItemStack.EMPTY;
        int t7Bonus = t7Boots.getOrDefault(bonusType, 0);
        if (t7Bonus != 10) problems.add("stivali T7 da T6 con bonus 10: dike_bonus " + t7Bonus);
        if (t7Boots.has(de.dafuqs.spectrum.registries.SpectrumDataComponentTypes.INK_STORAGE)) problems.add("stivali T7 con la riserva di Ink dei T6");
        report.add("stivali T6 bonus 10 → T7 dike_bonus " + t7Bonus + ", senza Ink");

        // Dike del set per giocatore, dagli stivali indossati.
        ServerPlayer player = mockPlayer(helper);
        for (var piece : SAItems.armor(SATier.T6)) equip(player, piece.get().getEquipmentSlot(), new ItemStack(piece.get()));
        record Worn(String name, ItemStack boots, int want) {
        }
        List<Worn> worn = new ArrayList<>();
        worn.add(new Worn("stivali T6 senza bonus (/give)", new ItemStack(SAItems.TRICHROMATIC_BOOTS.get()), 40));
        for (var e : boots.entrySet()) worn.add(new Worn("stivali T6 bonus " + e.getKey(), e.getValue(), (4 + 6 + 8 + 2 + e.getKey()) * 2));
        if (!t7Boots.isEmpty()) worn.add(new Worn("stivali T7 bonus 10", t7Boots, 60));
        worn.add(new Worn("di nuovo senza bonus", new ItemStack(SAItems.TRICHROMATIC_BOOTS.get()), 40));
        for (Worn w : worn) {
            equip(player, EquipmentSlot.FEET, w.boots().copy());
            float max = player.getData(de.dafuqs.spectrum.attachment_types.AzureDikeAttachmentType.ATTACHMENT_TYPE).getMaxCharges();
            if (max != w.want()) problems.add(w.name() + ": Dike del set " + max + " invece di " + w.want());
            int shown = cromocon.spectralascension.item.SAArmorSet.tooltipSetDike(w.boots());
            if (shown != w.want()) problems.add(w.name() + ": il tooltip degli stivali dice " + shown + " invece di " + w.want());
            // la riga del potenziamento sta sotto Shift (solo client): si chiede il tooltip dettagliato direttamente al pezzo
            java.util.List<net.minecraft.network.chat.Component> detail = new java.util.ArrayList<>();
            ((cromocon.spectralascension.item.SAArmorItem) w.boots().getItem()).addSetTooltip(w.boots(), detail, true);
            boolean line = detail.stream()
                    .anyMatch(cmp -> cmp.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().endsWith("armor.tooltip.dike_bonus"));
            if (line != (cromocon.spectralascension.item.SAArmorSet.bonus(w.boots()) > 0)) problems.add(w.name() + ": riga del potenziamento nel tooltip " + (line ? "presente" : "assente"));
            report.add(w.name() + ": Dike del set " + max);
        }
        finish(helper, "potenziamento a Ink dello Shieldgrasp Amulet", problems, report);
    }

    /**
     * G1: Fire Protection è principale solo degli stivali T6, dal T7 lo è Feather Falling (10 / 11 / 13 con Apothic, 6 / 7 / 9
     * senza: scritti qui a mano, non letti da SAEnchantLevels). (c) preimpostati: T6 Fire Protection, T7-T9 solo Feather Falling.
     * (a) T6 con Fire Protection VII e Feather Falling a mano (III, poi XX) → T7, T8, T9: Fire Protection esce, Feather Falling
     * è il più alto fra quello a mano e il preimpostato (mai abbassato). (b) stivali T7 fatti a mano con Fire Protection VIII
     * → T8 e T9 la tengono.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void boots_fire_protection_g1(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var fire = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION);
        var feather = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FEATHER_FALLING);
        var manager = level.getServer().getRecipeManager();
        Item[] boots = {SAItems.TRICHROMATIC_BOOTS.get(), SAItems.UMBRAL_BOOTS.get(), SAItems.ARGENT_BOOTS.get(), SAItems.PRISMATIC_BOOTS.get()};
        String[] tierIds = {"t6", "t7", "t8", "t9"};
        boolean apothic = SAEnchantLevels.apothic();
        int[] wantFire = {apothic ? 7 : 6, 0, 0, 0};
        int[] wantFeather = apothic ? new int[]{0, 10, 11, 13} : new int[]{0, 6, 7, 9};
        // (c) preimpostati
        for (int i = 0; i < 4; i++) {
            var defaults = SAItems.defaultEnchantments(boots[i]);
            var stackDefaults = Preenchanted.buildDefaultEnchantments(level.registryAccess(), (Preenchanted) boots[i]);
            int[] got = {defaults.getOrDefault(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION, 0), stackDefaults.getLevel(fire),
                    defaults.getOrDefault(net.minecraft.world.item.enchantment.Enchantments.FEATHER_FALLING, 0), stackDefaults.getLevel(feather)};
            if (got[0] != wantFire[i] || got[1] != wantFire[i] || got[2] != wantFeather[i] || got[3] != wantFeather[i])
                problems.add(id(boots[i]) + ": preimpostati Fire Protection " + got[0] + "/" + got[1] + " (attesa " + wantFire[i] + "), Feather Falling " + got[2] + "/" + got[3] + " (attesa " + wantFeather[i] + ")");
            if (i > 0 && defaults.size() != 1) problems.add(id(boots[i]) + ": preimpostati " + defaults + ", solo Feather Falling");
            report.add(id(boots[i]) + " preimpostati Fire Protection " + got[0] + ", Feather Falling " + got[2]);
        }
        // (a) T6 -> T7 -> T8 -> T9 e (b) T7 a mano -> T8 -> T9, con Feather Falling a mano basso (III) e alto (XX)
        int row = 0;
        for (int manual : new int[]{3, 20}) {
            for (int start : new int[]{0, 1}) {
                ItemStack previous = new ItemStack(boots[start]);
                var ench = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
                ench.set(fire, start == 0 ? 7 : 8);
                ench.set(feather, manual);
                previous.set(DataComponents.ENCHANTMENTS, ench.toImmutable());
                for (int i = start + 1; i < 4; i++) {
                    var recipe = (FusionShrineRecipe) manager.byKey(SpectralAscension.id("fusion_shrine/" + tierIds[i] + "/" + id(boots[i]))).orElseThrow().value();
                    previous = fusionCraft(helper, recipe, previous, SAFunctionTests.slot(helper, row++ % 12), problems, id(boots[i]));
                    if (previous.isEmpty()) break;
                    int fireLevel = previous.getEnchantments().getLevel(fire);
                    int want = start == 0 ? 0 : 8;
                    if (fireLevel != want) problems.add(id(boots[i]) + ": Fire Protection " + fireLevel + " invece di " + want + " (partendo da " + id(boots[start]) + ")");
                    int wantF = Math.max(manual, wantFeather[i]);
                    int featherLevel = previous.getEnchantments().getLevel(feather);
                    if (featherLevel != wantF) problems.add(id(boots[i]) + ": Feather Falling " + featherLevel + " invece di " + wantF + " (a mano " + manual + ", partendo da " + id(boots[start]) + ")");
                    report.add(id(boots[i]) + " da " + id(boots[start]) + " (Feather Falling a mano " + manual + ") " + enchList(previous));
                }
            }
        }
        finish(helper, "G1: stivali, Fire Protection al T6 e Feather Falling dal T7", problems, report);
    }

    /**
     * Elmo T7 con gli stivali T6 (2026-12-04), dal vero path del craft ({@link #shrineTick}). (a) elmo T6 + stivali T6 con
     * Fire Protection, Feather Falling, Ink, dike_bonus, nome e custom_data (al posto di gemme/slot): l'elmo T7 non prende
     * niente dagli stivali, esce UN paio di stivali uguale ma senza Fire Protection, la Shrine resta vuota. (b) senza
     * stivali la ricetta non parte. (c) craft non finito: niente di extra. (d) stivali T6 -> T7 (stivali primi): nessuno
     * stivale restituito. (e) stivali con sola Fire Protection: tornano uguali a quelli di /give.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void umbral_helmet_returns_boots(GameTestHelper helper) throws ReflectiveOperationException {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var fire = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION);
        var feather = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FEATHER_FALLING);
        var respiration = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.RESPIRATION);
        var projectile = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROJECTILE_PROTECTION);
        var manager = level.getServer().getRecipeManager();
        @SuppressWarnings("unchecked")
        var helmetHolder = (RecipeHolder<FusionShrineRecipe>) (RecipeHolder<?>) manager.byKey(SpectralAscension.id("fusion_shrine/t7/umbral_helmet")).orElseThrow();
        @SuppressWarnings("unchecked")
        var bootsHolder = (RecipeHolder<FusionShrineRecipe>) (RecipeHolder<?>) manager.byKey(SpectralAscension.id("fusion_shrine/t7/umbral_boots")).orElseThrow();
        FusionShrineRecipe recipe = helmetHolder.value();
        Item t6Boots = SAItems.TRICHROMATIC_BOOTS.get();
        var ingredients = recipe.getIngredientStacks();
        if (ingredients.size() > 7 || !ingredients.get(0).test(new ItemStack(SAItems.TRICHROMATIC_HELMET.get()))
                || ingredients.stream().filter(i -> i.test(new ItemStack(t6Boots))).count() != 1)
            problems.add("ingredienti dell'elmo T7: " + ingredients.size() + ", primo o stivali sbagliati");
        if (recipe.getAdditionalResults().stream().noneMatch(s -> s.is(t6Boots))) problems.add("EMI: stivali non fra gli additional_recipe_viewer_results");

        ItemStack helmet = new ItemStack(SAItems.TRICHROMATIC_HELMET.get());
        helmet.enchant(respiration, 2);
        ItemStack boots = new ItemStack(t6Boots);
        boots.enchant(fire, 7);
        boots.enchant(feather, 3);
        ((cromocon.spectralascension.item.SAInkBootsItem) t6Boots).setEnergyStorage(boots, new de.dafuqs.spectrum.api.ink.storage.FixedSingleInkStorage(
                de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK, de.dafuqs.spectrum.api.ink.color.InkColors.BLUE, 800));
        boots.set(cromocon.spectralascension.registry.SAComponents.DIKE_BONUS.get(), 3);
        boots.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Stivali di prova"));
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("sa_test", 1);
        boots.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        ItemStack expected = boots.copy();
        net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(expected, e -> e.removeIf(h -> h.is(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION)));

        // (a)
        List<ItemStack> left = new ArrayList<>();
        List<ItemStack> drops = shrineTick(helper, helmetHolder, helmetInputs(recipe, helmet, boots), SAFunctionTests.slot(helper, 0), true, left);
        List<ItemStack> outHelmets = drops.stream().filter(s -> s.is(SAItems.UMBRAL_HELMET.get())).toList();
        List<ItemStack> outBoots = drops.stream().filter(s -> s.is(t6Boots)).toList();
        if (outHelmets.size() != 1 || outHelmets.get(0).getCount() != 1 || outBoots.size() != 1 || outBoots.get(0).getCount() != 1 || drops.size() != 2)
            problems.add("(a) uscito " + drops + " invece di 1 elmo T7 e 1 paio di stivali T6");
        if (!left.isEmpty()) problems.add("(a) nella Shrine resta " + left);
        if (outHelmets.size() == 1) {
            ItemStack h = outHelmets.get(0);
            var e = h.getEnchantments();
            if (e.getLevel(fire) != 0 || e.getLevel(feather) != 0) problems.add("(a) l'elmo T7 ha incantesimi degli stivali: " + enchList(h));
            if (e.getLevel(respiration) != 2 || e.getLevel(projectile) == 0) problems.add("(a) l'elmo T7 non ha i suoi incantesimi: " + enchList(h));
            if (h.has(DataComponents.CUSTOM_NAME) || h.has(DataComponents.CUSTOM_DATA) || h.has(de.dafuqs.spectrum.registries.SpectrumDataComponentTypes.INK_STORAGE)
                    || h.has(cromocon.spectralascension.registry.SAComponents.DIKE_BONUS.get()))
                problems.add("(a) l'elmo T7 ha componenti degli stivali: " + h.getComponentsPatch());
            report.add("(a) elmo T7 " + enchList(h));
        }
        if (outBoots.size() == 1) {
            ItemStack b = outBoots.get(0);
            if (!ItemStack.isSameItemSameComponents(b, expected)) problems.add("(a) stivali restituiti " + b.getComponentsPatch() + " invece di " + expected.getComponentsPatch());
            long ink = ((cromocon.spectralascension.item.SAInkBootsItem) t6Boots).ink(b);
            if (b.getEnchantments().getLevel(fire) != 0 || b.getEnchantments().getLevel(feather) != 3 || ink != 800)
                problems.add("(a) stivali restituiti: " + enchList(b) + ", " + ink + " Ink");
            report.add("(a) stivali restituiti " + enchList(b) + ", " + ink + " Ink, nome " + b.getHoverName().getString());
        }

        // (b) senza stivali: la ricetta non parte, tutto resta nella Shrine
        List<ItemStack> inputs = helmetInputs(recipe, helmet, boots);
        inputs.removeIf(s -> s.is(t6Boots));
        left = new ArrayList<>();
        drops = shrineTick(helper, helmetHolder, inputs, SAFunctionTests.slot(helper, 1), true, left);
        if (!drops.isEmpty()) problems.add("(b) senza stivali è uscito " + drops);
        if (left.size() != inputs.size()) problems.add("(b) senza stivali nella Shrine resta " + left + " invece di " + inputs);

        // (c) craft non finito: niente di extra, gli stivali restano com'erano
        left = new ArrayList<>();
        drops = shrineTick(helper, helmetHolder, helmetInputs(recipe, helmet, boots), SAFunctionTests.slot(helper, 2), false, left);
        if (!drops.isEmpty()) problems.add("(c) craft non finito: è uscito " + drops);
        if (left.stream().noneMatch(s -> ItemStack.isSameItemSameComponents(s, boots))) problems.add("(c) craft non finito: stivali cambiati o spariti " + left);

        // (d) stivali T6 -> T7: gli stivali sono la base, non tornano
        drops = shrineTick(helper, bootsHolder, helmetInputs(bootsHolder.value(), boots, boots), SAFunctionTests.slot(helper, 3), true, new ArrayList<>());
        if (drops.size() != 1 || !drops.get(0).is(SAItems.UMBRAL_BOOTS.get())) problems.add("(d) stivali T6 -> T7: uscito " + drops);

        // (e) sola Fire Protection: niente componente incantesimi rimasto
        ItemStack onlyFire = new ItemStack(t6Boots);
        onlyFire.enchant(fire, 7);
        drops = shrineTick(helper, helmetHolder, helmetInputs(recipe, helmet, onlyFire), SAFunctionTests.slot(helper, 4), true, new ArrayList<>());
        ItemStack back = drops.stream().filter(s -> s.is(t6Boots)).findFirst().orElse(ItemStack.EMPTY);
        if (!ItemStack.isSameItemSameComponents(back, new ItemStack(t6Boots))) problems.add("(e) stivali con sola Fire Protection tornati come " + back.getComponentsPatch());
        finish(helper, "elmo T7 restituisce gli stivali T6", problems, report);
    }

    /**
     * Stivali T7 col libro di Feather Falling V (2026-12-04, G1), dal vero path del craft ({@link #shrineTick}). Ricetta: stivali T6
     * primi, libro stored_enchantments Feather Falling esattamente V, al massimo 7 ingredienti. (a) con il libro V escono gli
     * stivali T7 con Feather Falling al livello preimpostato di SAEnchantLevels (non quello del libro, non sommato), il libro è
     * consumato (niente stored_enchantments nel risultato, Shrine vuota). (b) libro IV, VI o senza incantesimi, o senza libro:
     * la ricetta non parte, tutto resta nella Shrine.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void umbral_boots_need_feather_book(GameTestHelper helper) throws ReflectiveOperationException {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var level = helper.getLevel();
        var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var fire = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION);
        var feather = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FEATHER_FALLING);
        @SuppressWarnings("unchecked")
        var holder = (RecipeHolder<FusionShrineRecipe>) (RecipeHolder<?>) level.getServer().getRecipeManager()
                .byKey(SpectralAscension.id("fusion_shrine/t7/umbral_boots")).orElseThrow();
        FusionShrineRecipe recipe = holder.value();
        Item t6Boots = SAItems.TRICHROMATIC_BOOTS.get();
        var ingredients = recipe.getIngredientStacks();
        if (ingredients.size() != 4 || ingredients.size() > 7) problems.add("ingredienti degli stivali T7: " + ingredients.size() + " invece di 4 (massimo 7)");
        if (!ingredients.get(0).test(new ItemStack(t6Boots))) problems.add("il primo ingrediente non sono gli stivali T6 (copy_components copia da lì)");
        if (!ingredients.get(1).test(featherFallingBook(helper, 5)) || ingredients.get(1).getCount() != 1) problems.add("il secondo ingrediente non è 1 libro di Feather Falling V");
        if (ingredients.get(1).getItems().noneMatch(s -> s.is(Items.ENCHANTED_BOOK)
                && s.getOrDefault(DataComponents.STORED_ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).getLevel(feather) == 5))
            problems.add("l'anteprima (EMI/JEI/guidebook) non mostra il libro con Feather Falling V");
        int want = SAEnchantLevels.apothic() ? 10 : 6; // preimpostato degli stivali T7 (come in G1: stivali, Feather Falling dal T7)

        ItemStack boots = new ItemStack(t6Boots);
        boots.enchant(fire, 7);
        List<ItemStack> inputs = helmetInputs(recipe, boots, boots);

        // (a) libro V
        List<ItemStack> left = new ArrayList<>();
        List<ItemStack> drops = shrineTick(helper, holder, inputs, SAFunctionTests.slot(helper, 0), true, left);
        if (drops.size() != 1 || !drops.get(0).is(SAItems.UMBRAL_BOOTS.get())) problems.add("(a) con il libro V è uscito " + drops);
        else {
            ItemStack out = drops.get(0);
            int got = out.getEnchantments().getLevel(feather);
            if (got != want) problems.add("(a) Feather Falling " + got + " invece del preimpostato " + want + " (il libro non va né copiato né sommato)");
            if (out.getEnchantments().getLevel(fire) != 0) problems.add("(a) gli stivali T7 hanno ancora Fire Protection: " + enchList(out));
            if (out.has(DataComponents.STORED_ENCHANTMENTS)) problems.add("(a) il libro è finito nel risultato: " + out.getComponentsPatch());
            report.add("(a) stivali T7 " + enchList(out));
        }
        if (!left.isEmpty()) problems.add("(a) nella Shrine resta " + left + " (il libro va consumato)");

        // (b) libro sbagliato o assente
        int pos = 1;
        Map<String, ItemStack> wrong = new java.util.LinkedHashMap<>();
        wrong.put("Feather Falling IV", featherFallingBook(helper, 4));
        wrong.put("Feather Falling VI", featherFallingBook(helper, 6));
        wrong.put("libro senza incantesimi", new ItemStack(Items.ENCHANTED_BOOK));
        for (var e : wrong.entrySet()) {
            List<ItemStack> bad = new ArrayList<>(inputs);
            bad.set(1, e.getValue());
            left = new ArrayList<>();
            drops = shrineTick(helper, holder, bad, SAFunctionTests.slot(helper, pos++), true, left);
            if (!drops.isEmpty()) problems.add("(b) con " + e.getKey() + " è uscito " + drops);
            if (left.size() != bad.size()) problems.add("(b) con " + e.getKey() + " nella Shrine resta " + left);
        }
        List<ItemStack> none = new ArrayList<>(inputs);
        none.remove(1);
        left = new ArrayList<>();
        drops = shrineTick(helper, holder, none, SAFunctionTests.slot(helper, pos), true, left);
        if (!drops.isEmpty()) problems.add("(b) senza libro è uscito " + drops);
        if (left.size() != none.size()) problems.add("(b) senza libro nella Shrine resta " + left);
        finish(helper, "stivali T7: libro di Feather Falling V", problems, report);
    }

    /** Ingredienti per {@link #shrineTick}: il primo è {@code base}, gli stivali T6 sono {@code boots}, il resto come fusionCraft. */
    private static List<ItemStack> helmetInputs(FusionShrineRecipe recipe, ItemStack base, ItemStack boots) {
        List<ItemStack> out = new ArrayList<>();
        var ingredients = recipe.getIngredientStacks();
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack first = ingredients.get(i).getItems().findFirst().orElse(ItemStack.EMPTY);
            out.add(i == 0 ? base.copy() : first.is(boots.getItem()) ? boots.copy() : first.copyWithCount(ingredients.get(i).getCount()));
        }
        return out;
    }

    /**
     * Craft dal vero path di Spectrum: FusionShrineBlockEntity.serverTick (che ricalcola la ricetta dagli slot) all'ultimo
     * tick del tempo di craft ({@code finish}) o a metà. I campi privati del tempo si impostano per riflessione: senza
     * struttura e proprietario il controllo dell'avvio fallirebbe. Torna gli oggetti usciti; in {@code left} il resto.
     */
    private static List<ItemStack> shrineTick(GameTestHelper helper, RecipeHolder<FusionShrineRecipe> holder, List<ItemStack> items, BlockPos pos,
                                              boolean finish, List<ItemStack> left) throws ReflectiveOperationException {
        var level = helper.getLevel();
        // Oggetti rimasti da altri test vicini (es. i libri dell'Enchanter) non sono uscite di questo craft: via prima di partire.
        level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(4), e -> e instanceof ItemEntity || e instanceof ExperienceOrb).forEach(Entity::discard);
        level.setBlockAndUpdate(pos, SpectrumBlocks.FUSION_SHRINE_BASALT.get().defaultBlockState());
        var shrine = (FusionShrineBlockEntity) level.getBlockEntity(pos);
        var fluid = holder.value().getFluid().getStacks()[0].getFluid();
        shrine.getFluidTank().fill(new FluidStack(fluid, shrine.getFluidTank().getCapacity()), IFluidHandler.FluidAction.EXECUTE);
        for (int i = 0; i < items.size(); i++) shrine.setItem(i, items.get(i).copy());
        shrine.inventoryChanged();
        int total = holder.value().getCraftingTime();
        Object[][] fields = {{"currentRecipe", holder}, {"craftingTimeTotal", total}, {"craftingTime", finish ? total - 1 : 1}};
        for (Object[] f : fields) {
            var field = FusionShrineBlockEntity.class.getDeclaredField((String) f[0]);
            field.setAccessible(true);
            field.set(shrine, f[1]);
        }
        FusionShrineBlockEntity.serverTick(level, pos, level.getBlockState(pos), shrine);
        List<ItemStack> drops = new ArrayList<>(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)).stream().map(e -> e.getItem().copy()).toList());
        for (int i = 0; i < shrine.getContainerSize(); i++) if (!shrine.getItem(i).isEmpty()) left.add(shrine.getItem(i).copy());
        level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(4), e -> e instanceof ItemEntity || e instanceof ExperienceOrb).forEach(Entity::discard);
        for (int i = 0; i < shrine.getContainerSize(); i++) shrine.setItem(i, ItemStack.EMPTY);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        return drops;
    }

    /** La base di una ricetta: l'oggetto craftato prima o, al T6, quello di Spectrum con un incantesimo extra. */
    private static ItemStack baseStack(GameTestHelper helper, Item baseItem, ItemStack previous) {
        if (!previous.isEmpty() && previous.is(baseItem)) return previous.copy();
        ItemStack stack = new ItemStack(baseItem);
        var reg = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var ench = new net.minecraft.world.item.enchantment.ItemEnchantments.Mutable(net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        if (baseItem instanceof Preenchanted p) {
            Preenchanted.buildDefaultEnchantments(helper.getLevel().registryAccess(), p).entrySet().forEach(e -> ench.set(e.getKey(), e.getIntValue()));
        }
        for (var extra : List.of(net.minecraft.world.item.enchantment.Enchantments.LOOTING, net.minecraft.world.item.enchantment.Enchantments.LURE,
                net.minecraft.world.item.enchantment.Enchantments.PUNCH, net.minecraft.world.item.enchantment.Enchantments.THORNS,
                net.minecraft.world.item.enchantment.Enchantments.MULTISHOT, net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH)) {
            Holder<Enchantment> h = reg.getOrThrow(extra);
            if (stack.supportsEnchantment(h) && ench.keySet().stream().allMatch(k -> Enchantment.areCompatible(k, h)) && !(baseItem.toString().contains("workstaff"))) {
                ench.set(h, Math.min(3, h.value().getMaxLevel()));
                break;
            }
        }
        stack.set(DataComponents.ENCHANTMENTS, ench.toImmutable());
        return stack;
    }

    static ItemStack fusionCraft(GameTestHelper helper, FusionShrineRecipe recipe, ItemStack previous, BlockPos pos,
                                         List<String> problems, String id) {
        return fusionCraft(helper, recipe, previous, pos, problems, id, java.util.function.UnaryOperator.identity());
    }

    /** Come sopra, ma ogni ingrediente dopo il primo passa da {@code extra} (es. uno Shieldgrasp Amulet con Ink). */
    static ItemStack fusionCraft(GameTestHelper helper, FusionShrineRecipe recipe, ItemStack previous, BlockPos pos,
                                         List<String> problems, String id, java.util.function.UnaryOperator<ItemStack> extra) {
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos, SpectrumBlocks.FUSION_SHRINE_BASALT.get().defaultBlockState());
        var shrine = (FusionShrineBlockEntity) level.getBlockEntity(pos);
        var fluid = recipe.getFluid().getStacks()[0].getFluid();
        shrine.getFluidTank().fill(new FluidStack(fluid, shrine.getFluidTank().getCapacity()), IFluidHandler.FluidAction.EXECUTE);
        var ingredients = recipe.getIngredientStacks();
        for (int i = 0; i < ingredients.size(); i++) {
            var ing = ingredients.get(i);
            ItemStack first = ing.getItems().findFirst().orElse(ItemStack.EMPTY);
            ItemStack put = i == 0 ? baseStack(helper, first.getItem(), previous) : first.copyWithCount(ing.getCount());
            if (i == 1 && first.is(SpectrumItems.FRACTAL_GLASS_CREST_BIDENT.get())) put = new ItemStack(first.getItem());
            if (i > 0) put = extra.apply(put);
            shrine.setItem(i, put);
        }
        ItemStack result = ItemStack.EMPTY;
        if (!recipe.matches(shrine.getRecipeInput(), level)) {
            problems.add(id + ": la Fusion Shrine non riconosce la ricetta con gli ingredienti giusti");
        } else {
            recipe.craft(level, shrine);
            Item out = recipe.getResultItem(level.registryAccess()).getItem();
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4));
            result = drops.stream().map(ItemEntity::getItem).filter(s -> s.is(out)).findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY);
            if (result.isEmpty()) problems.add(id + ": la Fusion Shrine non ha prodotto niente");
            for (int i = 0; i < shrine.getContainerSize(); i++) {
                if (!shrine.getItem(i).isEmpty()) problems.add(id + ": dopo il craft resta " + shrine.getItem(i) + " nello slot " + i);
            }
        }
        level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(4), e -> e instanceof ItemEntity || e instanceof ExperienceOrb).forEach(Entity::discard);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        return result;
    }
}
