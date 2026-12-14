package cromocon.spectralascension.item;

import cromocon.spectralascension.SpectralAscension;
import de.dafuqs.spectrum.api.ink.InkPowered;
import de.dafuqs.spectrum.api.ink.color.InkColors;
import de.dafuqs.spectrum.attachment_types.PrimordialFireAttachmentType;
import de.dafuqs.spectrum.items.trinkets.AshenCircletItem;
import de.dafuqs.spectrum.items.trinkets.RingOfAerialGraceItem;
import de.dafuqs.spectrum.items.trinkets.SpectrumCurioItem;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import de.dafuqs.spectrum.registries.SpectrumItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Effetti del set completo che vengono dagli accessori fusi dopo il T6 (decisioni utente 2026-12-02). «Set completo» =
 * {@link SAArmorSet#wornSetTier}: 4 pezzi nostri, tier misti ammessi, conta il più basso.
 * <ul>
 *   <li><b>T6+ (Puff Circlet nell'elmo T6):</b> i poteri del circlet ({@link #hasFusedPuffCirclet}, letto da
 *       mixin/SpectrumCurioItemMixin: per Spectrum è come indossarlo).</li>
 *   <li><b>T7+ (Ashen Circlet nell'elmo T7):</b> spegne il Primordial Fire come il circlet vero, con la sua ricarica
 *       ({@link #putOutPrimordialFire}; il danno di quel fuoco resta pieno, mixin/PrimordialFireMixin).</li>
 *   <li><b>T7+:</b> immunità a fuoco e lava ({@link #fireImmune}, letto da
 *       mixin/EntityMixin su {@code Entity.fireImmune}: niente danno IS_FIRE, niente fiamme, vale su server e client
 *       perché l'armatura indossata è sincronizzata) + gli attributi del circlet (lava_speed, lava_visibility).</li>
 *   <li><b>T9 (Ring of Aerial Grace negli stivali T9):</b> volo da creativa con l'attributo {@code neoforge:creative_flight}
 *       (sincronizzato al client), che consuma Ink bianco al secondo mentre si vola: {@link #flightCost}
 *       = 456, 380, 300, 230, 160, 100, 50 per livello 0-6 del ring fuso negli stivali. Mai gratis (utente 2026-12-03:
 *       con il Vantaclast di Spectrum 1.13 riempire gli stivali è facile, il volo deve restare legato all'Ink).
 *       Senza Ink si ricade subito dal decollo, togliendo un pezzo il volo si spegne; il Feather Falling degli stivali attutisce l'atterraggio.</li>
 * </ul>
 */
public final class SAArmorPowers {
    /** Ink bianco al secondo del volo per livello del ring 0-6 (i livelli di Spectrum): valori scelti dall'utente; Palette piena (409 600) ≈ 15/18/23/30/43/68/137 min per livello 0-6 (decisione utente 2026-12-03). */
    private static final long[] FLIGHT_COSTS = {456, 380, 300, 230, 160, 100, 50};
    public static final int MAX_RING_LEVEL = 6;
    private static final ResourceLocation FLIGHT_ID = SpectralAscension.id("prismatic_set_flight");
    private static final ResourceLocation LAVA_SPEED_ID = SpectralAscension.id("umbral_set_lava_speed");
    private static final ResourceLocation LAVA_VISIBILITY_ID = SpectralAscension.id("umbral_set_lava_visibility");

    /** Tick di volo dall'ultimo decollo, per pagare a ogni secondo di volo. */
    private static final Map<ServerPlayer, Integer> FLYING_TICKS = new WeakHashMap<>();

    private SAArmorPowers() {
    }

    /** Set completo di tier ≥ T7: immune a fuoco e lava. Chiamato a ogni {@code fireImmune()} di un giocatore. */
    public static boolean fireImmune(Player player) {
        SATier tier = SAArmorSet.wornSetTier(player);
        return tier != null && tier.compareTo(SATier.T7) >= 0;
    }

    /** Vero se {@code item} è il Puff Circlet e il set completo (di qualsiasi tier: parte dal T6) è indossato. */
    public static boolean hasFusedPuffCirclet(Player player, Item item) {
        return item == SpectrumItems.PUFF_CIRCLET.get() && SAArmorSet.wornSetTier(player) != null;
    }

    /** Livello 0-5 di un Ring of Aerial Grace: il «bonus» di Spectrum (GravityRingItem.getBonus, 0 sotto 100 Ink) limitato a 6 (ring pieno). */
    public static int ringLevel(ItemStack ring) {
        if (!(ring.getItem() instanceof RingOfAerialGraceItem item)) return 0;
        var storage = item.getEnergyStorage(ring);
        long ink = storage.getEnergy(storage.getStoredColor());
        return Math.min(MAX_RING_LEVEL, (int) item.getBonus(ink));
    }

    /** Ink bianco al secondo per volare con degli stivali di questo livello. */
    public static long flightCost(int level) {
        return FLIGHT_COSTS[Math.max(0, Math.min(MAX_RING_LEVEL, level))];
    }

    /** Costo del volo di chi indossa gli stivali (0 se non sono nostri). */
    public static long flightCost(Player player) {
        return flightCost(SAArmorSet.wornAerialLevel(player));
    }

    /** Set completo T9: può volare (se ha Ink bianco). */
    public static boolean flightSet(Player player) {
        return SAArmorSet.wornSetTier(player) == SATier.ALLOY;
    }

    /** Game bus: attributi dell'Ashen Circlet quando cambia l'armatura (anche a login e respawn, vedi SAArmorSet). */
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        if (!(event.getFrom().getItem() instanceof SAArmorItem) && !(event.getTo().getItem() instanceof SAArmorItem)) return;
        boolean on = fireImmune(player);
        lavaModifier(player, "generic.lava_speed", LAVA_SPEED_ID, AshenCircletItem.LAVA_MOVEMENT_SPEED_MOD, on);
        lavaModifier(player, "player.lava_visibility", LAVA_VISIBILITY_ID, AshenCircletItem.LAVA_VIEW_DISTANCE_MOD, on);
    }

    private static void lavaModifier(Player player, String attribute, ResourceLocation id, double value, boolean on) {
        // Additional Entity Attributes è dentro Spectrum (jar-in-jar, non sul classpath di compilazione): lo si legge dal registro.
        var holder = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath("additionalentityattributes", attribute));
        if (holder.isEmpty()) return;
        AttributeInstance instance = player.getAttribute(holder.get());
        if (instance == null) return;
        if (on && !instance.hasModifier(id)) instance.addTransientModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
        else if (!on) instance.removeModifier(id);
    }

    /**
     * Game bus: volo del set T9. Lato server; creativo e spettatore non si toccano. Col set completo e l'Ink sbloccato il
     * volo è sempre concesso; l'Ink si controlla al decollo e poi ogni 20 tick di volo (anche un volo breve costa, mai
     * gratis). Si paga solo se l'Ink <b>drenabile</b> basta ({@link InkDrain#has}): altrimenti non si toglie niente, il
     * volo si ferma e si ricade, e sopra la hotbar lo si dice, a ogni tentativo.
     */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator()) {
            FLYING_TICKS.remove(player);
            return;
        }
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) return;
        boolean has = flight.hasModifier(FLIGHT_ID);
        if (!flightSet(player) || !InkPowered.canUse(player)) {
            FLYING_TICKS.remove(player);
            if (has) stopFlight(player, flight);
            return;
        }
        if (!has) flight.addTransientModifier(flightModifier());
        if (!player.getAbilities().flying) {
            FLYING_TICKS.remove(player);
            return;
        }
        int ticks = FLYING_TICKS.getOrDefault(player, 0);
        if (ticks % 20 == 0) {
            long cost = flightCost(player);
            if (!InkDrain.has(player, InkColors.WHITE, cost) || !InkPowered.tryDrainEnergy(player, InkColors.WHITE, cost)) {
                FLYING_TICKS.remove(player);
                noInk(player, flight);
                return;
            }
        }
        FLYING_TICKS.put(player, ticks + 1);
    }

    /** Ink finito in volo o al decollo: si ricade e lo si dice; il volo resta concesso per il prossimo tentativo. */
    private static void noInk(ServerPlayer player, AttributeInstance flight) {
        if (otherFlight(player, flight)) return; // lo tiene in aria un'altra fonte di volo: non diciamo che si è fermato
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.displayClientMessage(Component.translatable("item." + SpectralAscension.MOD_ID + ".armor.flight_no_ink")
                .withStyle(ChatFormatting.RED), true);
    }

    /** Un'altra mod fa volare questo giocatore (abilità, valore base o un modificatore che non è il nostro). */
    private static boolean otherFlight(Player player, AttributeInstance flight) {
        return player.getAbilities().mayfly || flight.getBaseValue() > 0
                || flight.getModifiers().stream().anyMatch(m -> !m.id().equals(FLIGHT_ID) && m.amount() > 0);
    }

    /**
     * Chi «può volare» non subisce danni da caduta (NeoForge), e col set T9 il volo è sempre concesso: la caduta resta
     * annullata solo se l'Ink drenabile basterebbe per un decollo. Vero quando invece la caduta va trattata come per chi
     * non vola (letto da mixin/PlayerFallMixin dentro {@code Player.causeFallDamage}, così restano moltiplicatore,
     * Feather Falling, Puff Circlet ed eventi). Con un'altra fonte di volo non cambia niente.
     */
    public static boolean fallsWithoutInk(Player player) {
        if (!(player instanceof ServerPlayer) || player.isCreative() || player.isSpectator()) return false;
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null || !flight.hasModifier(FLIGHT_ID) || otherFlight(player, flight)) return false;
        return !InkDrain.has(player, InkColors.WHITE, flightCost(player));
    }

    /**
     * Game bus: il Primordial Fire col set T7+ si spegne come con l'Ashen Circlet indossato (AshenCircletItem.curioTick
     * di Spectrum): se la ricarica è finita, {@code putOut} di Spectrum, il suo suono e la sua ricarica, tenuta
     * sull'elmo nello stesso componente. Con un circlet vero addosso lo fa lui (una sola copia, come in Spectrum).
     */
    public static void putOutPrimordialFire(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !PrimordialFireAttachmentType.isOnPrimordialFire(player)) return;
        if (!fireImmune(player) || SpectrumCurioItem.hasEquipped(player, SpectrumItems.ASHEN_CIRCLET.get())) return;
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (AshenCircletItem.getCooldownTicks(helmet, player.level()) != 0 || !PrimordialFireAttachmentType.putOut(player)) return;
        player.level().playSound(null, player.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
        helmet.set(SpectrumDataComponentTypes.LAST_COOLDOWN_START, player.level().getGameTime());
    }

    private static AttributeModifier flightModifier() {
        return new AttributeModifier(FLIGHT_ID, 1, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void stopFlight(ServerPlayer player, AttributeInstance flight) {
        flight.removeModifier(FLIGHT_ID);
        if (flight.getValue() > 0) return; // un'altra fonte di volo (altra mod) lo tiene acceso: non lo spegniamo
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }
}
