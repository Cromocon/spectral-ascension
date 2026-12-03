package cromocon.spectralascension.mixin;

import cromocon.spectralascension.registry.SABlocks;
import de.dafuqs.spectrum.entity.entity.FloatBlockEntity;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lo scontro Paltaeria+Stratine che crea l'Hoverblock confronta i blocchi con i floatblock di Spectrum per identità:
 * i nostri blocchi di gemme (stesso comportamento, SABlocks) non lo innescherebbero. Qui contano come i loro gemelli.
 */
@Mixin(FloatBlockEntity.class)
public abstract class FloatBlockEntityMixin {
    @Inject(method = "isPaltaeriaStratineCollision", at = @At("RETURN"), cancellable = true)
    private void spectral_ascension$ourBlocks(FloatBlockEntity other, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        Block a = ((FloatBlockEntity) (Object) this).getBlockState().getBlock(), b = other.getBlockState().getBlock();
        cir.setReturnValue(spectral_ascension$paltaeria(a) && spectral_ascension$stratine(b)
                || spectral_ascension$stratine(a) && spectral_ascension$paltaeria(b));
    }

    @Unique
    private static boolean spectral_ascension$paltaeria(Block b) {
        return b == SpectrumBlocks.PALTAERIA_FLOATBLOCK.get() || b == SABlocks.PALTAERIA_GEM_BLOCK.get();
    }

    @Unique
    private static boolean spectral_ascension$stratine(Block b) {
        return b == SpectrumBlocks.STRATINE_FLOATBLOCK.get() || b == SABlocks.STRATINE_GEM_BLOCK.get();
    }
}
