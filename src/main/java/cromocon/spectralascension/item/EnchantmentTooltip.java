package cromocon.spectralascension.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Righe degli incantesimi nei tooltip di bident e workstaff: quelle di vanilla (una per incantesimo) si accorpano in
 * poche righe («Fortune IX, Efficiency X, Foundry»). Le righe si ricavano con la stessa chiamata di vanilla
 * ({@link ItemEnchantments#addToTooltip}), così nomi, livelli, ordine e colori (maledizioni rosse) sono quelli giusti, e
 * {@link #vanillaLines} dice al gestore del client quali righe togliere dopo. Nessuna classe solo client (niente Font):
 * vale anche sul server dedicato.
 */
public final class EnchantmentTooltip {
    private EnchantmentTooltip() {
    }

    /** Le righe che vanilla stampa per questi incantesimi (una per incantesimo, nell'ordine di vanilla). */
    public static List<Component> vanillaLines(ItemEnchantments enchantments, Item.TooltipContext context, TooltipFlag flag) {
        List<Component> lines = new ArrayList<>();
        if (!enchantments.isEmpty()) {
            enchantments.addToTooltip(context, lines::add, flag);
        }
        return lines;
    }

    /**
     * Aggiunge gli incantesimi accorpati, {@code perLine} per riga, separati da «, ». Ogni riga è sempre un
     * {@code Component.empty()} con le parti come figlie, anche con un solo incantesimo: così non è mai uguale a una
     * riga vanilla e il gestore che toglie le righe vanilla non tocca le nostre.
     */
    public static void addGrouped(List<Component> tooltip, ItemEnchantments enchantments, Item.TooltipContext context,
                                  TooltipFlag flag, int perLine) {
        MutableComponent line = null;
        int n = 0;
        for (Component part : vanillaLines(enchantments, context, flag)) {
            if (n % perLine == 0) {
                if (line != null) tooltip.add(line);
                line = Component.empty();
            } else {
                line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            }
            line.append(part);
            n++;
        }
        if (line != null) tooltip.add(line);
    }
}
