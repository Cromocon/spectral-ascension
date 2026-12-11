package cromocon.spectralascension.client;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.item.EnchantmentTooltip;
import cromocon.spectralascension.item.SABident;
import cromocon.spectralascension.item.SATools;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/**
 * Tooltip di bident e workstaff, parte client: toglie le righe vanilla degli incantesimi (una per riga), che i nostri
 * tooltip ({@link EnchantmentTooltip}) sostituiscono con righe accorpate, e sulla workstaff la riga dell'area di
 * Spectrum («5x5 area mining active (White Ink)»), che ha il doppione nella nostra (con il costo). Vale anche per JEI e
 * il creativo: è lo stesso evento.
 */
@EventBusSubscriber(modid = SpectralAscension.MOD_ID, value = Dist.CLIENT)
public final class SATooltipEvents {
    private SATooltipEvents() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        boolean workstaff = stack.getItem() instanceof SATools.Workstaff;
        if (!workstaff && !(stack.getItem() instanceof SABident)) {
            return;
        }
        List<Component> tooltip = event.getToolTip();
        ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null && !enchantments.isEmpty()) {
            // remove(Object) toglie una sola occorrenza per riga uguale: le nostre righe (Component.empty() con figli) non sono mai uguali alle vanilla
            for (Component line : EnchantmentTooltip.vanillaLines(enchantments, event.getContext(), event.getFlags())) {
                tooltip.remove(line);
            }
        }
        if (workstaff) {
            // Se Spectrum cambiasse chiave non succede niente di grave: ricompare la sua riga accanto alla nostra.
            tooltip.removeIf(c -> c.getContents() instanceof TranslatableContents t
                    && t.getKey().equals("item.spectrum.workstaff.tooltip.mining_range"));
        }
    }
}
