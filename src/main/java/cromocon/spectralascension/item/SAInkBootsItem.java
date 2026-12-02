package cromocon.spectralascension.item;

import cromocon.spectralascension.registry.SAComponents;
import de.dafuqs.spectrum.api.ink.color.InkColor;
import de.dafuqs.spectrum.api.ink.storage.FixedSingleInkStorage;
import de.dafuqs.spectrum.api.ink.storage.InkStorage;
import de.dafuqs.spectrum.api.ink.storage.InkStorageItem;
import de.dafuqs.spectrum.api.render.ExtendedItemBarProvider;
import de.dafuqs.spectrum.api.render.SlotBackgroundEffectProvider;
import de.dafuqs.spectrum.components.InkStorageComponent;
import de.dafuqs.spectrum.helpers.Support;
import de.dafuqs.spectrum.items.trinkets.AzureDikeAmuletItem;
import de.dafuqs.spectrum.items.trinkets.GravityRingItem;
import de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Stivali con la riserva di Ink dell'accessorio fuso nel loro tier (decisione utente 2026-12-02): T6 = Shieldgrasp Amulet
 * (Ink blu → Dike del set), T9 = Ring of Aerial Grace (Ink bianco → costo del volo). Come gli accessori «Ink Drain» di
 * Spectrum: stessa capacità e colore dell'accessorio, Ink nel componente {@code spectrum:ink_storage}, si caricano nel
 * Color Picker (capability {@code InkCapabilities.ITEM} registrata in SpectralAscension) e non si possono svuotare per
 * alimentare altro ({@link #canDrain}). I T7/T8 sono SAArmorItem normali: il Dike resta congelato in dike_bonus.
 * <p>
 * Stivali T6 vecchi (fino alla 1.0.x) con solo dike_bonus: letti come la minima quantità di Ink che dà quel livello; il
 * primo salvataggio dell'Ink (Color Picker) toglie il componente. Sui T9 dike_bonus è il Dike congelato e resta.
 */
public final class SAInkBootsItem extends SAArmorItem implements InkStorageItem<FixedSingleInkStorage>, ExtendedItemBarProvider, SlotBackgroundEffectProvider {
    private final Supplier<? extends InkDrainCurioItem> accessory;

    public SAInkBootsItem(SATier tier, Holder<ArmorMaterial> material, Properties properties,
                          Map<ResourceKey<Enchantment>, Integer> enchantments, Supplier<? extends InkDrainCurioItem> accessory) {
        super(tier, material, Type.BOOTS, properties, enchantments);
        this.accessory = accessory;
    }

    /** Vero per gli stivali T6 (Shieldgrasp Amulet): l'Ink decide il Dike. Falso per i T9 (Ring of Aerial Grace). */
    public boolean dike() {
        return accessory.get() instanceof AzureDikeAmuletItem;
    }

    private InkColor color() {
        return accessory.get().inkColor;
    }

    /** Livello dato da questa Ink, con le formule dell'accessorio: T6 Dike sopra il minimo 2 (0-10), T9 livello del ring (0-6). */
    public int level(long ink) {
        if (accessory.get() instanceof AzureDikeAmuletItem amulet) return Math.max(0, amulet.getDike(ink) - amulet.getDike(100));
        if (accessory.get() instanceof GravityRingItem ring) return Math.min(SAArmorPowers.MAX_RING_LEVEL, (int) ring.getBonus(ink));
        return 0;
    }

    public int level(ItemStack stack) {
        return level(ink(stack));
    }

    public long ink(ItemStack stack) {
        return getEnergyStorage(stack).getEnergy(color());
    }

    /** Minima Ink che dà almeno {@code level} (le soglie di Spectrum sono 100 × 8^k). */
    long minInk(int level) {
        if (level <= 0) return 0;
        for (long ink = 100; ink < InkDrainCurioItem.MAX_INK; ink *= 8) {
            if (level(ink) >= level) return ink;
        }
        return InkDrainCurioItem.MAX_INK;
    }

    @Override
    public FixedSingleInkStorage getEnergyStorage(ItemStack stack) {
        InkStorageComponent stored = stack.get(SpectrumDataComponentTypes.INK_STORAGE);
        long ink = stored != null ? stored.storedEnergy().getOrDefault(color(), 0L) : dike() ? minInk(stack.getOrDefault(SAComponents.DIKE_BONUS.get(), 0)) : 0;
        return new FixedSingleInkStorage(InkDrainCurioItem.MAX_INK, color(), ink);
    }

    @Override
    public void setEnergyStorage(ItemStack stack, InkStorage storage) {
        stack.set(SpectrumDataComponentTypes.INK_STORAGE, new InkStorageComponent(storage));
        if (dike()) stack.remove(SAComponents.DIKE_BONUS.get()); // T6 vecchi: da qui conta solo l'Ink
    }

    @Override
    public boolean canDrain(boolean isCreative) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        // Stesse righe degli accessori Ink Drain di Spectrum (InkDrainCurioItem.appendHoverText).
        long ink = ink(stack);
        if (ink >= InkDrainCurioItem.MAX_INK) {
            tooltip.add(Component.translatable("spectrum.tooltip.ink_drain.tooltip.maxed_out").withStyle(ChatFormatting.GRAY));
        } else {
            long next = 100;
            while (next <= ink) next *= 8;
            tooltip.add(Component.translatable("spectrum.tooltip.ink_drain.tooltip.ink_for_next_step",
                    ink, color().getColoredInkName(), Support.getShortenedNumberString(next - ink)).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public int barCount(ItemStack stack) {
        return 1;
    }

    @Override
    public boolean allowVanillaDurabilityBarRendering(Player player, ItemStack stack) {
        return false;
    }

    /** Barra dell'Ink come InkDrainCurioItem.getSignature: scala logaritmica, nascosta se vuota o piena. */
    @Override
    public BarSignature getSignature(Player player, ItemStack stack, int index) {
        int fill = (int) Math.round(Mth.clampedLerp(0, 14, Math.log(ink(stack) / 100F) / Math.log(8) / 5));
        if (fill == 0 || fill == 14) return PASS;
        return new BarSignature(1, 13, 14, fill, 1, color().getTextColorInt(), 2, 0xFF000000);
    }

    /** Sfondo dello slot come InkDrainCurioItem: pulsa col colore dell'Ink solo a riserva piena. */
    @Override
    public SlotEffect backgroundType(Player player, ItemStack stack) {
        return getEnergyStorage(stack).isFull() ? SlotEffect.PULSE : SlotEffect.NONE;
    }

    @Override
    public int getBackgroundColor(Player player, ItemStack stack, float tickDelta) {
        return color().getColorARGB();
    }
}
