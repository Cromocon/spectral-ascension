package cromocon.spectralascension.gametest;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.compat.AlloyRecipeGate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static cromocon.spectralascension.gametest.SATestUtil.mockPlayer;

/**
 * Le due correzioni della 0.4.0 con le mod VERE di ATM10 (dev: {@code ./gradlew runGameTestServer -Patm}: jar da libs/atm,
 * copiati in sola lettura dall'istanza, oppure da curse.maven se libs/atm manca; lo script KubeJS delle leghe da
 * libs/atm/kubejs oppure scaricato da fetchAtmScripts a un commit fissato di ATM-10). Senza quelle mod il generatore restituisce
 * una lista vuota: la run normale resta identica. I test leggono il RecipeManager del server appena avviato, SENZA /reload.
 */
@GameTestHolder(SpectralAscension.MOD_ID)
public final class SAAtmTests {
    private SAAtmTests() {
    }

    @GameTestGenerator
    public static Collection<TestFunction> atmTests() {
        if (!SATestUtil.atmMods()) return List.of();
        return List.of(
                test("atm_ie_tag_outputs_survive", SAAtmTests::ieTagOutputs),
                test("atm_alloys_removed_by_atm_script", SAAtmTests::alloysRemoved));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction("sa_atm", name, SpectralAscension.MOD_ID + ":empty", 200, 0L, true, body);
    }

    /**
     * Output a tag dei Crusher di IE come li legge la macchina: MultiblockRecipe.getItemOutputs()/getResultItem() passano da
     * TagOutputList.eagerList, che resta vuota per sempre se qualcuno la legge mentre i tag non sono ancora legati.
     */
    private static void ieTagOutputs(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        List<String> problems = new ArrayList<>();
        int crushers = 0;
        for (RecipeHolder<?> h : recipes.getRecipes()) {
            if (!h.value().getClass().getName().equals("blusunrize.immersiveengineering.api.crafting.CrusherRecipe")) continue;
            crushers++;
            if (itemOutputs(h.value()).stream().allMatch(ItemStack::isEmpty)) problems.add(h.id() + " output vuoto");
        }
        helper.assertTrue(crushers > 0, "nessuna ricetta Crusher di IE");
        var ore = recipes.byKey(ResourceLocation.parse("immersiveengineering:crusher/ore_iron")).orElseThrow(() -> new IllegalStateException("crusher/ore_iron mancante"));
        ItemStack oreOut = itemOutputs(ore.value()).isEmpty() ? ItemStack.EMPTY : itemOutputs(ore.value()).get(0);
        helper.assertTrue(!oreOut.isEmpty(), "crusher/ore_iron: output vuoto");
        SpectralAscension.LOGGER.info("[GameTest] atm_ie: {} Crusher, crusher/ore_iron -> {}, vuoti: {}", crushers,
                BuiltInRegistries.ITEM.getKey(oreOut.getItem()) + " x" + oreOut.getCount(), problems);
        helper.assertTrue(problems.isEmpty(), "output a tag vuoti: " + problems);
        helper.succeed();
    }

    @SuppressWarnings("unchecked")
    private static List<ItemStack> itemOutputs(Object recipe) {
        try {
            return (List<ItemStack>) recipe.getClass().getMethod("getItemOutputs").invoke(recipe);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("MultiblockRecipe.getItemOutputs non raggiungibile", e);
        }
    }

    /** Le 3 ricette Fusion Shrine delle leghe sono tolte, e l'advancement nascosto non va dato. */
    private static void alloysRemoved(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (String alloy : AlloyRecipeGate.ALLOYS) {
            helper.assertTrue(server.getRecipeManager().byKey(AlloyRecipeGate.ourRecipe(alloy)).isEmpty(), "ricetta ancora presente: " + alloy);
        }
        var advancement = server.getAdvancements().get(AlloyRecipeGate.ADVANCEMENT);
        helper.assertTrue(advancement != null, "advancement nascosto mancante");
        var player = mockPlayer(helper);
        AlloyRecipeGate.updateAdvancement(server, Stream.of(player));
        helper.assertTrue(!player.getAdvancements().getOrStartProgress(advancement).isDone(), "advancement dato nonostante le ricette tolte");
        SpectralAscension.LOGGER.info("[GameTest] atm_alloys: 3 ricette assenti, advancement non dato");
        helper.succeed();
    }
}
