package cromocon.spectralascension.mixin;

import cromocon.spectralascension.item.SAEnchantCap;
import de.dafuqs.spectrum.recipe.fusion_shrine.FusionShrineRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * I result delle nostre ricette alla Fusion Shrine non scrivono gli incantesimi (dipendono da Apothic Enchanting,
 * {@code SAEnchantLevels}): per il craft li aggiunge {@code GatedSpectrumRecipeMixin}. Qui li aggiungiamo a
 * {@code getResultItem}, che è ciò che leggono guidebook di Spectrum, EMI, JEI e REI. Si lavora su una COPIA: lo stack
 * salvato nella ricetta non cambia. Le ricette di Spectrum e delle altre mod passano invariate (solo oggetti nostri).
 * {@code assemble} di Spectrum non passa da getResultItem (copia direttamente il campo), quindi il craft resta coperto
 * dall'altro mixin.
 */
@Mixin(value = FusionShrineRecipe.class, remap = false)
public abstract class FusionShrineResultMixin {

    @Inject(method = "getResultItem", at = @At("RETURN"), cancellable = true)
    private void spectral_ascension$showDefaults(HolderLookup.Provider registries, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        if (!SAEnchantCap.isOurs(result)) {
            return;
        }
        ItemStack copy = result.copy();
        SAEnchantCap.mergeDefaultEnchantments(copy, registries);
        cir.setReturnValue(copy);
    }
}
