package cromocon.spectralascension.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import cromocon.spectralascension.item.SAArmorPowers;
import de.dafuqs.spectrum.attachment_types.PrimordialFireAttachmentType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Il set T7+ rende il giocatore {@code fireImmune} (EntityMixin) e Spectrum, a chi lo è, riduce a un quarto il danno del
 * Primordial Fire. Il vero Ashen Circlet non lo fa: col set il danno resta pieno (il circlet lo spegne,
 * SAArmorPowers.putOutPrimordialFire). {@code remap = false}: classe di Spectrum.
 */
@Mixin(value = PrimordialFireAttachmentType.class, remap = false)
public abstract class PrimordialFireMixin {
    @ModifyExpressionValue(method = "getDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;fireImmune()Z", remap = true))
    private static boolean spectral_ascension$armorNoReduction(boolean immune, LivingEntity entity) {
        return immune && !(entity instanceof Player player && SAArmorPowers.fireImmune(player) && !player.getType().fireImmune());
    }
}
