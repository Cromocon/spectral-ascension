package cromocon.spectralascension.mixin;

import cromocon.spectralascension.item.SAArmorPowers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Set completo T7+ (Ashen Circlet fuso nell'elmo T7): il giocatore è {@code fireImmune} come un mob del nether.
 * Il gioco lo usa ovunque serva: niente danno IS_FIRE (fuoco, lava, magma, palle di fuoco: Entity.isInvulnerableTo),
 * la lava non incendia (Entity.lavaHurt), isOnFire falso (niente fiamme disegnate, anche sul client: l'armatura è sincronizzata).
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
    private void spectral_ascension$armorFireImmune(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && SAArmorPowers.fireImmune(player)) cir.setReturnValue(true);
    }
}
