package cromocon.spectralascension.item;

import cromocon.spectralascension.SpectralAscension;
import de.dafuqs.spectrum.api.ink.InkPowered;
import de.dafuqs.spectrum.api.ink.color.InkColors;
import de.dafuqs.spectrum.items.trinkets.AshenCircletItem;
import de.dafuqs.spectrum.items.trinkets.RingOfAerialGraceItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Effetti del set completo che vengono dagli accessori fusi dopo il T6 (decisioni utente 2026-12-02). «Set completo» =
 * {@link SAArmorSet#wornSetTier}: 4 pezzi nostri, tier misti ammessi, conta il più basso.
 * <ul>
 *   <li><b>T7+ (Ashen Circlet nell'elmo T7):</b> immunità a fuoco e lava ({@link #fireImmune}, letto da
 *       mixin/EntityMixin su {@code Entity.fireImmune}: niente danno IS_FIRE, niente fiamme, vale su server e client
 *       perché l'armatura indossata è sincronizzata) + gli attributi del circlet (lava_speed, lava_visibility).</li>
 *   <li><b>T9 (Ring of Aerial Grace negli stivali T9):</b> volo da creativa con l'attributo {@code neoforge:creative_flight}
 *       (sincronizzato al client), che consuma Ink bianco al secondo mentre si vola: {@link #flightCost}
 *       = 456, 380, 300, 230, 160, 100, 50 per livello 0-6 del ring fuso negli stivali. Mai gratis (utente 2026-12-03:
 *       con il Vantaclast di Spectrum 1.13 riempire gli stivali è facile, il volo deve restare legato all'Ink).
 *       Senza Ink o togliendo un pezzo il volo si spegne e si scende con Slow Falling fino a terra.</li>
 * </ul>
 */
public final class SAArmorPowers {
    /** Ink bianco al secondo del volo per livello del ring 0-6 (i livelli di Spectrum): valori scelti dall'utente; Palette piena (409 600) ≈ 15/18/23/30/43/68/137 min per livello 0-6 (decisione utente 2026-12-03). */
    private static final long[] FLIGHT_COSTS = {456, 380, 300, 230, 160, 100, 50};
    public static final int MAX_RING_LEVEL = 6;
    private static final ResourceLocation FLIGHT_ID = SpectralAscension.id("prismatic_set_flight");
    private static final ResourceLocation LAVA_SPEED_ID = SpectralAscension.id("umbral_set_lava_speed");
    private static final ResourceLocation LAVA_VISIBILITY_ID = SpectralAscension.id("umbral_set_lava_visibility");
    /** Giocatori a cui il volo si è spento in aria: Slow Falling finché non toccano terra. Solo server. */
    private static final Set<UUID> DESCENDING = new HashSet<>();

    private SAArmorPowers() {
    }

    /** Set completo di tier ≥ T7: immune a fuoco e lava. Chiamato a ogni {@code fireImmune()} di un giocatore. */
    public static boolean fireImmune(Player player) {
        SATier tier = SAArmorSet.wornSetTier(player);
        return tier != null && tier.compareTo(SATier.T7) >= 0;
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

    /** Game bus: volo del set T9 e discesa lenta. Lato server; creativo e spettatore non si toccano. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) return;
        if (!DESCENDING.isEmpty() && DESCENDING.contains(player.getUUID())) descend(player);
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null) return;
        boolean has = flight.hasModifier(FLIGHT_ID);
        if (!flightSet(player)) {
            if (has) stopFlight(player, flight);
            return;
        }
        if (player.tickCount % 20 != 0) return; // Ink controllato (e pagato, se vola) una volta al secondo
        long cost = flightCost(player);
        boolean ink = cost == 0 || (player.getAbilities().flying
                ? InkPowered.tryDrainEnergy(player, InkColors.WHITE, cost)
                : InkPowered.hasAvailableInk(player, InkColors.WHITE, cost));
        if (ink && !has) flight.addTransientModifier(new AttributeModifier(FLIGHT_ID, 1, AttributeModifier.Operation.ADD_VALUE));
        else if (!ink && has) stopFlight(player, flight);
    }

    private static void stopFlight(ServerPlayer player, AttributeInstance flight) {
        flight.removeModifier(FLIGHT_ID);
        if (flight.getValue() > 0) return; // un'altra fonte di volo (altra mod) lo tiene acceso: non lo spegniamo
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        if (!player.onGround()) {
            DESCENDING.add(player.getUUID());
            descend(player);
        }
    }

    /** Il giocatore esce: la sua voce in DESCENDING non serve più. */
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        DESCENDING.remove(event.getEntity().getUUID());
    }

    /** Server fermo (anche in un mondo singolo): niente UUID rimasti da una partita all'altra. */
    public static void onServerStopped(ServerStoppedEvent event) {
        DESCENDING.clear();
    }

    /** Slow Falling breve rinnovato finché il giocatore non tocca terra (o acqua, o rivola): mai danno da caduta. */
    private static void descend(ServerPlayer player) {
        if (player.onGround() || player.isInWater() || player.isPassenger() || player.getAbilities().flying) {
            DESCENDING.remove(player.getUUID());
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
        if (current == null || current.getDuration() < 10) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, true));
        }
    }
}
