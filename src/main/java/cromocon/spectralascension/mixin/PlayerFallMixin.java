package cromocon.spectralascension.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import cromocon.spectralascension.item.SAArmorPowers;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Set T9 senza Ink: la caduta fa danno come per chi non vola ({@link SAArmorPowers#fallsWithoutInk}). Non si usa
 * PlayerFlyableFallEvent perché NeoForge 21.1 ci mette l'altezza anche al posto del moltiplicatore (fieno, miele, slime).
 */
@Mixin(Player.class)
public abstract class PlayerFallMixin {
    @ModifyExpressionValue(method = "causeFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;mayFly()Z"))
    private boolean spectral_ascension$noInkNoFlight(boolean mayFly) {
        return mayFly && !SAArmorPowers.fallsWithoutInk((Player) (Object) this);
    }
}
