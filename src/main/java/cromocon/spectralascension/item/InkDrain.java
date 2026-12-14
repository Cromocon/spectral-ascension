package cromocon.spectralascension.item;

import de.dafuqs.spectrum.api.ink.InkPowered;
import de.dafuqs.spectrum.api.ink.color.InkColor;
import de.dafuqs.spectrum.api.ink.storage.InkStorageItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * C'è abbastanza Ink che un pagamento può davvero togliere? Solo lettura: copia di InkPowered.tryDrainEnergy (mani,
 * Curios, inventario, contando solo i contenitori con {@code canDrain(true)}, ogni stack una volta). Serve prima di
 * pagare: {@code InkPowered.hasAvailableInk} conta anche l'Ink non drenabile (stivali T9, accessori), e un
 * tryDrainEnergy che fallisce toglie comunque quello che trova. Usato dall'area della workstaff e dal volo del set T9.
 */
final class InkDrain {
    private InkDrain() {
    }

    /** Vero in creativo, o con lo sblocco dell'Ink e almeno {@code amount} di Ink drenabile. */
    static boolean has(Player player, InkColor color, long amount) {
        if (player.isCreative()) {
            return true;
        }
        if (!InkPowered.canUse(player)) {
            return false;
        }
        // Le mani sono anche in inventory.items: tryDrainEnergy le svuota al primo giro, qui non vanno contate due volte.
        Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ItemStack s : player.getHandSlots()) {
            amount -= drainable(s, color, seen);
            if (amount <= 0) return true;
        }
        for (SlotResult r : CuriosApi.getCuriosInventory(player)
                .map(inv -> inv.findCurios(s -> s.getItem() instanceof InkStorageItem<?>))
                .orElse(List.of())) {
            amount -= drainable(r.stack(), color, seen);
            if (amount <= 0) return true;
        }
        for (ItemStack s : player.getInventory().items) {
            amount -= drainable(s, color, seen);
            if (amount <= 0) return true;
        }
        return false;
    }

    private static long drainable(ItemStack stack, InkColor color, Set<ItemStack> seen) {
        if (seen.add(stack) && stack.getItem() instanceof InkStorageItem<?> storage && storage.canDrain(true)) {
            return storage.getEnergyStorage(stack).getEnergy(color);
        }
        return 0L;
    }
}
