package cromocon.spectralascension.mixin;

import cromocon.spectralascension.item.SAArmorPowers;
import de.dafuqs.spectrum.items.trinkets.SpectrumCurioItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Set completo T6+ (Puff Circlet fuso nell'elmo T6): per Spectrum il giocatore «ha addosso» il Puff Circlet, quindi
 * proiettili deviati, cadute ammortizzate e farmland non calpestata sono proprio quelli di Spectrum
 * (SpectrumEventListeners chiede {@code hasEquipped}). Il Dike non passa di qui: quello del circlet è già nel set
 * (SAArmorSet), e il circlet vero negli slot Curios resta spento per il Dike. {@code remap = false}: classe di Spectrum.
 */
@Mixin(value = SpectrumCurioItem.class, remap = false)
public abstract class SpectrumCurioItemMixin {
    @Inject(method = "hasEquipped", at = @At("HEAD"), cancellable = true)
    private static void spectral_ascension$armorTrinket(LivingEntity entity, Item item, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player player && SAArmorPowers.hasFusedPuffCirclet(player, item)) cir.setReturnValue(true);
    }
}
