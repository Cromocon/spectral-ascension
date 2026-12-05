package cromocon.spectralascension.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cromocon.spectralascension.item.SAEnchantCap;
import de.dafuqs.spectrum.helpers.SpectrumEnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * La copia degli incantesimi dalle bowl dell'Enchanter all'oggetto centrale (e il suo costo in XP) passa da
 * {@code EnchanterBlockEntity.getHighestEnchantmentsInItemBowls} → {@code collectHighestEnchantments} (unico chiamante,
 * verificato nei jar di Spectrum 1.12.9 e 1.13.0). Lì, per OGNI stack delle bowl (libri compresi, oggetti di qualunque mod), i
 * livelli degli incantesimi della tabella di {@link SAEnchantCap} sono tagliati al tetto: con Apothic Enchanting i 42
 * incantesimi ATM10 (un libro Sharpness XII dà Sharpness IX, un oggetto T9 con Sharpness XII pure), senza Apothic i
 * soli incantesimi principali dei nostri oggetti. Gli incantesimi fuori tabella (Spectrum, altre mod) non sono toccati. Il costo in XP segue i livelli tagliati (stessa strada).
 * <p>
 * shortcut: qui il Wind Burst intrinseco delle nostre mazze NON è tolto (niente {@code MaceWindBurst.extractable}), di
 * proposito: i Gilded Book non si craftano, si trovano soltanto, e il tetto ATM10 tiene il libro a Wind Burst VIII,
 * mai XI (decisione utente 2026-11-27).
 */
@Mixin(value = SpectrumEnchantmentHelper.class, remap = false)
public abstract class SpectrumEnchantmentHelperMixin {

    @WrapOperation(method = "collectHighestEnchantments",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;"))
    private static ItemEnchantments spectral_ascension$capToAtm10(ItemStack stack, Operation<ItemEnchantments> original) {
        return SAEnchantCap.clamp(original.call(stack));
    }
}
