package cromocon.spectralascension.client;

import de.dafuqs.revelationary.api.advancements.AdvancementHelper;
import de.dafuqs.spectrum.api.recipe.GatedRecipe;
import de.dafuqs.spectrum.recipe.crafting.GatedCraftingRecipe;
import de.dafuqs.spectrum.recipe.crafting.ShapedGatedCraftingRecipe;
import de.dafuqs.spectrum.recipe.crafting.ShapelessGatedCraftingRecipe;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import cromocon.spectralascension.SpectralAscension;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

/**
 * Ricette gated di Spectrum (gated_crafting_shaped/shapeless, quindi anche le nostre compattazioni) in JEI. Sono
 * CustomRecipe, non ShapedRecipe: JEI scarta in silenzio ogni ricetta Crafting senza estensione e SpectrumJEI 21.1.11.1
 * non ne registra una (Spectrum ha solo i plugin EMI e REI). Qui la mettiamo noi.
 * <p>
 * Con il required_advancement mancante facciamo come le categorie gated di SpectrumJEI (AbstractGatedRecipeCategory):
 * ingredienti e risultato invisibili e lo stesso testo «non ancora sbloccata». Si valuta a ogni apertura della ricetta,
 * quindi l'advancement preso a partita in corso vale senza rilogin. Sta in client/ perché importa JEI (il GameTest del
 * server dedicato salta quel package) e JEI resta opzionale: nessuno carica questa classe se JEI non c'è.
 */
@JeiPlugin
public class SAJeiPlugin implements IModPlugin {
    private static final Component LOCKED_1 = Component.translatable("container.spectrum.rei.pedestal_crafting.recipe_not_unlocked_line_1");
    private static final Component LOCKED_2 = Component.translatable("container.spectrum.rei.pedestal_crafting.recipe_not_unlocked_line_2");
    private static final Component SECRET = Component.translatable("container.spectrum.rei.pedestal_crafting.secret_recipe");
    private static final Component SECRET_HINT = Component.translatable("container.spectrum.rei.pedestal_crafting.secret_recipe.hint");

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(SpectralAscension.MOD_ID, "jei");
    }

    /** L'Hoverblock di Spectrum non ha ricetta (nasce dallo scontro di due floatblock): pagina informativa (utente 2026-12-02). */
    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        reg.addIngredientInfo(SpectrumBlocks.HOVER_BLOCK.get(), Component.translatable("jei." + SpectralAscension.MOD_ID + ".info.hover_block"));
    }

    /**
     * I menu della workstaff e del bident sono tutta la finestra: JEI non deve disegnarci sopra la lista degli oggetti.
     * Come area della schermata si dichiara l'intera finestra, così per la lista non resta posto e non compare.
     */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration reg) {
        reg.addGuiScreenHandler(SAWorkstaffScreen.class, SAJeiPlugin::wholeWindow);
        reg.addGuiScreenHandler(BidentScreen.class, SAJeiPlugin::wholeWindow);
    }

    private static IGuiProperties wholeWindow(Screen screen) {
        if (screen.width <= 1 || screen.height <= 1) {
            return null; // la schermata non è ancora inizializzata: JEI stesso non l'accetta con misure 0 (e scrive un errore)
        }
        return new WholeWindow(screen.getClass(), screen.width, screen.height);
    }

    private record WholeWindow(Class<? extends Screen> screenClass, int screenWidth, int screenHeight) implements IGuiProperties {
        @Override public int guiLeft() { return 0; }
        @Override public int guiTop() { return 0; }
        @Override public int guiXSize() { return screenWidth; }
        @Override public int guiYSize() { return screenHeight; }
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration reg) {
        reg.getCraftingCategory().addExtension(ShapedGatedCraftingRecipe.class, new Gated<ShapedGatedCraftingRecipe>());
        reg.getCraftingCategory().addExtension(ShapelessGatedCraftingRecipe.class, new Gated<ShapelessGatedCraftingRecipe>());
    }

    private static boolean has(ResourceLocation advancement) {
        return advancement == null || AdvancementHelper.hasAdvancementClient(advancement);
    }

    private static boolean unlocked(GatedRecipe<?> r) {
        return has(r.getRequiredAdvancement().orElse(null));
    }

    private static final int W = 116, H = 54; // dimensioni della ricetta Crafting di JEI

    private static class Gated<R extends GatedCraftingRecipe> implements ICraftingCategoryExtension<R> {
        @Override
        public void setRecipe(RecipeHolder<R> holder, IRecipeLayoutBuilder b, ICraftingGridHelper grid, IFocusGroup focuses) {
            R r = holder.value();
            ItemStack out = r.getResultItem(Minecraft.getInstance().level.registryAccess());
            if (!unlocked(r)) {
                // Come SpectrumJEI: gli ingredienti restano nell'indice di JEI ma non si vedono.
                for (Ingredient i : r.getIngredients()) b.addInvisibleIngredients(RecipeIngredientRole.INPUT).addIngredients(i);
                b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(out);
                return;
            }
            grid.createAndSetIngredients(b, r.getIngredients(), getWidth(holder), getHeight(holder));
            grid.createAndSetOutputs(b, List.of(out));
        }

        @Override
        public int getWidth(RecipeHolder<R> holder) {
            return holder.value() instanceof ShapedGatedCraftingRecipe s ? s.getWidth() : 0; // 0 = senza forma
        }

        @Override
        public int getHeight(RecipeHolder<R> holder) {
            return holder.value() instanceof ShapedGatedCraftingRecipe s ? s.getHeight() : 0;
        }

        /**
         * La freccia la aggiunge la categoria Crafting dopo drawInfo, quindi da lì non si può coprire: si disegna qui,
         * che JEI chiama per ultimo. Rettangolo del grigio dello sfondo (0xC6C6C6, campionato dallo screenshot) e
         * testo dentro il riquadro 116x54, centrato.
         */
        @Override
        public void createRecipeExtras(RecipeHolder<R> holder, IRecipeExtrasBuilder extras, ICraftingGridHelper grid, IFocusGroup focuses) {
            R r = holder.value();
            Component[] lines;
            if (!unlocked(r)) {
                lines = new Component[]{LOCKED_1, LOCKED_2};
            } else if (!has(r.getRevealSecretAdvancement().orElse(null))) {
                Component hint = r.getSecretHintText(holder.id());
                lines = hint == null ? new Component[]{SECRET} : new Component[]{SECRET_HINT, hint};
            } else {
                return;
            }
            extras.addDrawable(new IDrawable() {
                @Override public int getWidth() { return W; }
                @Override public int getHeight() { return H; }

                @Override
                public void draw(GuiGraphics g, int x, int y) {
                    g.fill(x + 2, y + 2, x + W - 2, y + H - 2, 0xFFC6C6C6);
                    Font font = Minecraft.getInstance().font;
                    int widest = 0;
                    for (Component c : lines) widest = Math.max(widest, font.width(c));
                    // Il testo di Spectrum è largo più del riquadro: si rimpicciolisce quanto basta, restando su 2 righe.
                    float scale = Math.min(1f, (W - 8f) / widest);
                    int total = lines.length * 10 - 1;
                    g.pose().pushPose();
                    g.pose().translate(x + W / 2f, y + (H - total * scale) / 2f, 0);
                    g.pose().scale(scale, scale, 1f);
                    for (int i = 0; i < lines.length; i++) {
                        g.drawString(font, lines[i], -font.width(lines[i]) / 2, i * 10, 4144959, false);
                    }
                    g.pose().popPose();
                }
            }, 0, 0);
        }
    }
}
