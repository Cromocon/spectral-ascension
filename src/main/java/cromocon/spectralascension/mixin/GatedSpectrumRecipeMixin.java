package cromocon.spectralascension.mixin;

import cromocon.spectralascension.item.SAArmorItem;
import cromocon.spectralascension.item.SAEnchantCap;
import cromocon.spectralascension.item.SATier;
import cromocon.spectralascension.item.SATools;
import cromocon.spectralascension.item.WorkstaffOption;
import de.dafuqs.spectrum.recipe.GatedSpectrumRecipe;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * copy_components di Spectrum scarta gli incantesimi dell'input che il risultato ha già (addOrUpgradeEnchantment li
 * giudica incompatibili con se stessi): vince sempre il livello del result, anche se l'input è più alto (una spada
 * bedrock con Sharpness IX uscirebbe con Sharpness VII). Per i NOSTRI risultati lo correggiamo: per lo stesso
 * incantesimo vince il livello più alto, senza sommare (VII + VII = VII). Non tocca gli altri incantesimi.
 * <p>
 * I NOSTRI risultati delle ricette alla Fusion Shrine non scrivono i livelli degli incantesimi (dipendono da Apothic
 * Enchanting, {@code SAEnchantLevels}): li prende da {@link Preenchanted} dell'oggetto, qui, prima della copia (livello più
 * alto fra quello già presente e il preimpostato).
 * <p>
 * G1: gli stivali T7+ non hanno Fire Protection preimpostata; nel passaggio T6 -> T7 quella degli stivali T6 viene tolta.
 * <p>
 * Fra tier Spectral la workstaff conserva la modalità di scavo selezionata. Foundry e Inventory Insertion vengono
 * poi allineati agli interruttori copiati da Spectrum, così Foundry resta sospesa se è attivo Silk Touch.
 */
@Mixin(value = GatedSpectrumRecipe.class, remap = false)
public abstract class GatedSpectrumRecipeMixin {

    /**
     * PRIMA della copia: il result ha già i preimpostati dell'oggetto, così gli incantesimi dell'input incompatibili con
     * quelli del tier (Silk Touch contro Fortune sulla workstaff) sono scartati da addOrUpgradeEnchantment come quando i
     * livelli stavano nel JSON della ricetta.
     */
    @Inject(method = "copyComponents", at = @At("HEAD"))
    private static void spectral_ascension$applyDefaults(ItemStack output, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            SAEnchantCap.mergeDefaultEnchantments(output, server.registryAccess());
        }
    }

    @Inject(method = "copyComponents", at = @At("RETURN"))
    private static void spectral_ascension$keepHigherLevel(ItemStack output, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        if (!SAEnchantCap.isOurs(result)) {
            return;
        }
        if (result.getItem() instanceof SATools.Workstaff) {
            if (input.getItem() instanceof SATools.Workstaff) {
                WorkstaffOption.preserveMiningMode(input, result);
            }
            WorkstaffOption.syncDropEnchantments(null, result);
        }
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(result.getTagEnchantments());
        boolean changed = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> e : input.getTagEnchantments().entrySet()) {
            int current = merged.getLevel(e.getKey());
            if (current > 0 && e.getIntValue() > current) {
                merged.set(e.getKey(), e.getIntValue());
                changed = true;
            }
        }
        // G1: Fire Protection esce solo nel passaggio stivali T6 -> T7 (dal T7 non è più dell'oggetto); i T7+ che l'hanno già la tengono.
        if (result.getItem() instanceof SAArmorItem to && to.getType() == ArmorItem.Type.BOOTS && to.tier() != SATier.T6
                && input.getItem() instanceof SAArmorItem from && from.tier() == SATier.T6) {
            for (Holder<Enchantment> e : merged.keySet()) {
                if (e.is(Enchantments.FIRE_PROTECTION) && merged.getLevel(e) > 0) {
                    merged.set(e, 0);
                    changed = true;
                    break;
                }
            }
        }
        // Tutto in place su result, che È il valore di ritorno: niente setReturnValue.
        if (changed) {
            EnchantmentHelper.setEnchantments(result, merged.toImmutable());
        }
    }
}
