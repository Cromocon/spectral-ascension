package cromocon.spectralascension.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import cromocon.spectralascension.item.MaceWindBurst;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.ExplodeEffect;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Wind Burst: l'esplosione non ha sorgente ({@code attribute_to_user} assente), quindi chi impugna la mazza si riconosce
 * qui ({@code entity == owner}) e la folata lo sbalza ignorando la sua resistenza (vedi {@link MaceWindBurst#ignoringOwnResistance}).
 */
@Mixin(ExplodeEffect.class)
public abstract class ExplodeEffectMixin {

    @WrapMethod(method = "apply")
    private void spectral_ascension$ownBurst(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity,
                                             Vec3 origin, Operation<Void> original) {
        MaceWindBurst.ignoringOwnResistance(entity == item.owner() ? entity : null,
                () -> original.call(level, enchantmentLevel, item, entity, origin));
    }
}
