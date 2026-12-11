package cromocon.spectralascension.mixin.jei;

import cromocon.spectralascension.SpectralAscension;
import de.dafuqs.spectrum.api.recipe.GatedRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thelm.spectrumjei.recipe.category.AbstractUnlockableRecipeCategory;

/**
 * Solo client, solo con SpectrumJEI (config spectral_ascension.jei.mixins.json): la categoria Fusion Shrine di SpectrumJEI
 * mostra anche additional_recipe_viewer_results (es. stivali T6 restituiti dall'elmo Umbral), come già fa EMI.
 * Uno slot di uscita per risultato, a destra del risultato principale (che occupa 94..116 su 136 di larghezza).
 */
@Pseudo
@Mixin(targets = "thelm.spectrumjei.recipe.category.FusionShrineRecipeCategory", remap = false)
public abstract class FusionShrineRecipeCategoryMixin {
    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("RETURN"), require = 0)
    private void spectral_ascension$extraResults(IRecipeLayoutBuilder builder, RecipeHolder<?> holder, IFocusGroup focuses, CallbackInfo ci) {
        try {
            if (!(holder.value() instanceof GatedRecipe<?> recipe)) return;
            // come il risultato principale: ricetta bloccata o segreta = ingrediente invisibile (ricercabile, non mostrato)
            @SuppressWarnings("unchecked")
            boolean visible = ((AbstractUnlockableRecipeCategory<Object>) (Object) this).isVisible(holder);
            int i = 0;
            for (ItemStack stack : recipe.getAdditionalResults()) {
                if (stack.isEmpty()) continue;
                if (visible) {
                    // shortcut: colonna x=118 sotto il risultato; dal 2° risultato in poi copre la descrizione, oggi ce n'è uno solo
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 118, 26 + 18 * i++).setStandardSlotBackground().addItemStack(stack);
                } else {
                    builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(stack);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            SpectralAscension.LOGGER.warn("SpectrumJEI: risultati aggiuntivi Fusion Shrine non mostrati", e);
        }
    }
}
