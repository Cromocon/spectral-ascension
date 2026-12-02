package cromocon.spectralascension.compat;

import cromocon.spectralascension.item.SATier;
import cromocon.spectralascension.registry.SAItems;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

import javax.annotation.Nullable;

/**
 * Slot per le gemme di Apotheosis (decisione utente 2026-12-02): T6 1, T7 1, T8 2, T9 2, su armi, attrezzi e armatura.
 * Compat opzionale senza dipendenza di compilazione: il componente {@code apotheosis:sockets} (un intero, 0 se assente,
 * letto da SocketHelper.getSockets) si legge dal registro e diventa un componente DI DEFAULT dei nostri oggetti. Il
 * Sigil of Socketing ne aggiunge sopra (fino al massimo di Apotheosis, 2), salvandolo sullo stack.
 * <p>
 * Upgrade di tier alla Fusion Shrine: copy_components di Spectrum fa transmuteCopy del primo ingrediente, quindi slot
 * aggiunti e gemme inserite ({@code apotheosis:socketed_gems}) passano già al pezzo nuovo; {@link #keepTierSockets}
 * garantisce solo che restino almeno gli slot del nuovo tier (slot finali = max(nuovo tier, vecchio pezzo)).
 */
public final class SAApotheosis {
    private SAApotheosis() {
    }

    public static int tierSockets(SATier tier) {
        return switch (tier) {
            case T6, T7 -> 1;
            case T8, ALLOY -> 2;
        };
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static DataComponentType<Integer> socketsType() {
        if (!ModList.get().isLoaded("apotheosis")) return null;
        return (DataComponentType<Integer>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("apotheosis", "sockets"));
    }

    /** Mod bus: slot di default per tier su tutti gli oggetti dei tier (la mazza di bedrock no). */
    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        DataComponentType<Integer> sockets = socketsType();
        if (sockets == null) return;
        for (var holder : SAItems.equipment()) {
            String path = holder.getId().getPath();
            for (SATier tier : SATier.values()) {
                if (path.startsWith(tier.idPrefix() + "_")) event.modify(holder.get(), b -> b.set(sockets, tierSockets(tier)));
            }
        }
    }

    /** Risultato della Fusion Shrine: se il pezzo di partenza aveva meno slot del nuovo tier, si torna al default del tier. */
    public static void keepTierSockets(ItemStack result) {
        DataComponentType<Integer> sockets = socketsType();
        if (sockets == null) return;
        int tier = result.getPrototype().getOrDefault(sockets, 0);
        if (result.getOrDefault(sockets, 0) < tier) result.set(sockets, tier); // uguale al default: toglie il valore salvato
    }
}
