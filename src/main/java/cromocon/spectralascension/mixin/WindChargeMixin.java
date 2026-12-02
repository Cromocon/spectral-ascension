package cromocon.spectralascension.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import cromocon.spectralascension.item.MaceWindBurst;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/** Wind Charge lanciata: chi l'ha lanciata viene sbalzato ignorando la sua resistenza (vedi {@link MaceWindBurst#ignoringOwnResistance}). */
@Mixin(WindCharge.class)
public abstract class WindChargeMixin {

    @WrapMethod(method = "explode")
    private void spectral_ascension$ownCharge(Vec3 pos, Operation<Void> original) {
        MaceWindBurst.ignoringOwnResistance(((WindCharge) (Object) this).getOwner(), () -> original.call(pos));
    }
}
