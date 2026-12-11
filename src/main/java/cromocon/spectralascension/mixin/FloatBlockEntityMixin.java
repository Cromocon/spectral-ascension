package cromocon.spectralascension.mixin;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.registry.SABlocks;
import de.dafuqs.spectrum.entity.entity.FloatBlockEntity;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lo scontro Paltaeria+Stratine che crea l'Hoverblock confronta i blocchi con i floatblock di Spectrum per identità:
 * i nostri blocchi di gemme (stesso comportamento, SABlocks) non lo innescherebbero. Qui contano come i loro gemelli.
 * Chi li usa al posto dei floatblock vince "The Scenic Route" (advancement nascosto).
 */
@Mixin(FloatBlockEntity.class)
public abstract class FloatBlockEntityMixin {
    @Inject(method = "isPaltaeriaStratineCollision", at = @At("RETURN"), cancellable = true)
    private void spectral_ascension$ourBlocks(FloatBlockEntity other, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        FloatBlockEntity self = (FloatBlockEntity) (Object) this;
        Block a = self.getBlockState().getBlock(), b = other.getBlockState().getBlock();
        boolean collision = spectral_ascension$paltaeria(a) && spectral_ascension$stratine(b)
                || spectral_ascension$stratine(a) && spectral_ascension$paltaeria(b);
        cir.setReturnValue(collision);
        // Qui l'originale ha detto no: se per noi è uno scontro, almeno uno dei due è un nostro blocco (due floatblock di Spectrum li avrebbe presi lui).
        // Un blocco che cade non ha proprietario: si premiano i giocatori vicini. Solo lato server, e solo allo scontro.
        if (collision && self.level() instanceof ServerLevel level) {
            AdvancementHolder advancement = level.getServer().getAdvancements().get(SpectralAscension.id("hidden/the_scenic_route"));
            if (advancement == null) return;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(self) <= 16 * 16) player.getAdvancements().award(advancement, "collided");
            }
        }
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
