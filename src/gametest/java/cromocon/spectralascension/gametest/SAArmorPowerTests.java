package cromocon.spectralascension.gametest;

import cromocon.spectralascension.item.SAArmorSet;
import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.item.SAArmorPowers;
import cromocon.spectralascension.item.SATier;
import cromocon.spectralascension.registry.SAItems;
import de.dafuqs.spectrum.api.ink.InkPowered;
import de.dafuqs.spectrum.api.ink.color.InkColors;
import de.dafuqs.spectrum.attachment_types.AzureDikeAttachmentType;
import de.dafuqs.spectrum.attachment_types.PrimordialFireAttachmentType;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import de.dafuqs.spectrum.items.trinkets.SpectrumCurioItem;
import de.dafuqs.spectrum.registries.SpectrumItems;
import de.dafuqs.spectrum.recipe.fusion_shrine.FusionShrineRecipe;
import de.dafuqs.spectrum.registries.SpectrumEnchantmentKeys;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import top.theillusivec4.curios.api.CuriosApi;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import static cromocon.spectralascension.gametest.SATestUtil.*;

/**
 * Effetti degli accessori fusi nell'armatura (SAArmorPowers, 2026-12-02): poteri del Puff Circlet col set T6+, fuoco e lava col set T7+, Inexorable sulla
 * corazza T8 (e poi T9), volo del set T9 che consuma Ink bianco.
 */
@GameTestHolder(SpectralAscension.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SAArmorPowerTests {
    private static final String EMPTY = "empty";

    private SAArmorPowerTests() {
    }

    private static void wear(ServerPlayer player, SATier tier) {
        for (var piece : SAItems.armor(tier)) equip(player, piece.get().getEquipmentSlot(), new ItemStack(piece.get()));
    }

    private static double attribute(ServerPlayer player, String path) {
        var holder = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath("additionalentityattributes", path)).orElseThrow();
        return player.getAttributeValue(holder);
    }

    /** Danni del fuoco: lava, fiamme, essere in fiamme, magma. Vero se NESSUNO ha tolto vita. */
    private static boolean fireProof(ServerPlayer player) {
        var src = player.level().damageSources();
        float before = player.getHealth();
        boolean hurt = false;
        for (DamageSource s : List.of(src.lava(), src.inFire(), src.onFire(), src.hotFloor())) {
            player.invulnerableTime = 0;
            hurt |= player.hurt(s, 4);
        }
        boolean proof = !hurt && player.getHealth() == before;
        player.setHealth(player.getMaxHealth());
        return proof;
    }

    @GameTest(template = EMPTY)
    public static void armor_fire_immunity(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        double speed0 = attribute(player, "generic.lava_speed"), sight0 = attribute(player, "player.lava_visibility");

        wear(player, SATier.T6);
        if (player.fireImmune() || fireProof(player)) problems.add("set T6: immune al fuoco (non deve)");
        for (SATier tier : List.of(SATier.T7, SATier.T8, SATier.ALLOY)) {
            wear(player, tier);
            player.igniteForSeconds(10);
            if (!player.fireImmune()) problems.add("set " + tier + ": fireImmune falso");
            if (player.isOnFire()) problems.add("set " + tier + ": in fiamme");
            if (!fireProof(player)) problems.add("set " + tier + ": il fuoco o la lava fanno danno");
            double speed = attribute(player, "generic.lava_speed") - speed0, sight = attribute(player, "player.lava_visibility") - sight0;
            if (Math.abs(speed - 0.4) > 1e-6 || Math.abs(sight - 24) > 1e-6) problems.add("set " + tier + ": lava_speed +" + speed + ", lava_visibility +" + sight);
            report.add("set " + tier + ": immune, lava_speed +" + speed + ", lava_visibility +" + sight);
        }
        // Tier misti: conta il più basso (T6 + T9 = niente).
        equip(player, EquipmentSlot.HEAD, new ItemStack(SAItems.TRICHROMATIC_HELMET.get()));
        if (player.fireImmune()) problems.add("elmo T6 + resto T9: immune (non deve)");
        equip(player, EquipmentSlot.HEAD, new ItemStack(SAItems.UMBRAL_HELMET.get()));
        if (!player.fireImmune()) problems.add("elmo T7 + resto T9: non immune");
        // Set incompleto: niente immunità, niente attributi.
        equip(player, EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setRemainingFireTicks(0);
        if (player.fireImmune()) problems.add("senza elmo: ancora immune");
        if (fireProof(player)) problems.add("senza elmo: il fuoco non fa danno");
        if (attribute(player, "generic.lava_speed") != speed0 || attribute(player, "player.lava_visibility") != sight0) problems.add("senza elmo: restano gli attributi in lava");
        report.add("set incompleto: il fuoco fa danno, attributi tolti");
        finish(helper, "fuoco e lava col set T7+", problems, report);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void chestplate_inexorable(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var manager = helper.getLevel().getServer().getRecipeManager();
        var inexorable = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(SpectrumEnchantmentKeys.INEXORABLE);
        var t8 = (FusionShrineRecipe) manager.byKey(SpectralAscension.id("fusion_shrine/t8/argent_chestplate")).orElseThrow().value();
        var t9 = (FusionShrineRecipe) manager.byKey(SpectralAscension.id("fusion_shrine/t9/prismatic_chestplate")).orElseThrow().value();
        ItemStack t7 = enchanted(helper, SAItems.UMBRAL_CHESTPLATE.get());
        ItemStack argent = SACraftTests.fusionCraft(helper, t8, t7, SAFunctionTests.slot(helper, 0), problems, "argent_chestplate",
                s -> s.is(net.minecraft.world.item.Items.ENCHANTED_BOOK) ? SACraftTests.inexorableBook(helper) : s);
        int a = argent.getEnchantments().getLevel(inexorable);
        if (a != 1) problems.add("corazza T8 craftata: Inexorable " + a);
        ItemStack prismatic = argent.isEmpty() ? ItemStack.EMPTY : SACraftTests.fusionCraft(helper, t9, argent, SAFunctionTests.slot(helper, 1), problems, "prismatic_chestplate");
        int p = prismatic.getEnchantments().getLevel(inexorable);
        if (p != 1) problems.add("corazza T9 dalla T8: Inexorable " + p);
        report.add("T8 Inexorable " + a + " → T9 Inexorable " + p);
        finish(helper, "Inexorable sulla corazza T8 e T9", problems, report);
    }

    /**
     * Poteri del Puff Circlet fuso nell'elmo T6 (2026-12-14): col set completo (T6 o più, tier misti) si hanno quelli di
     * Spectrum — farmland non calpestata, caduta annullata al costo di 2 Dike, freccia respinta al costo di 4 —; con
     * tre pezzi no. Il circlet vero nello slot Curios insieme al set non raddoppia nulla (stessi consumi, Dike 40).
     */
    @GameTest(template = EMPTY)
    public static void armor_puff_circlet_powers(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        if (!CuriosApi.getCuriosInventory(player).flatMap(i -> i.getStacksHandler("head")).map(h -> h.getSlots() > 0).orElse(false)) {
            helper.fail("slot Curios 'head' assente sul giocatore finto");
            return;
        }
        var puff = SpectrumItems.PUFF_CIRCLET.get();

        wear(player, SATier.T6);
        puffCase(helper, player, "set T6", true, problems);
        wear(player, SATier.T7);
        equip(player, EquipmentSlot.FEET, new ItemStack(SAItems.TRICHROMATIC_BOOTS.get())); // senza Feather Falling
        puffCase(helper, player, "elmo T7 + stivali T6", true, problems);

        wear(player, SATier.T6);
        equip(player, EquipmentSlot.FEET, ItemStack.EMPTY);
        puffCase(helper, player, "tre pezzi", false, problems);
        // Circlet vero: su un giocatore nuovo, perché Curios ricorda per tutto il tick che al primo non l'aveva trovato.
        ServerPlayer real = mockPlayer(helper);
        real.setGameMode(GameType.SURVIVAL);
        real.moveTo(player.position());
        CuriosApi.getCuriosInventory(real).orElseThrow().setEquippedCurio("head", 0, new ItemStack(puff));
        if (!SpectrumCurioItem.hasEquipped(real, puff)) problems.add("circlet vero senza set: non risulta indossato");
        if (farmlandTurnsToDirt(helper, real)) problems.add("circlet vero senza set: farmland calpestata");

        wear(real, SATier.T6);
        AzureDikeAttachmentType.recalculate(real);
        float max = real.getData(AzureDikeAttachmentType.ATTACHMENT_TYPE).getMaxCharges();
        if (max != SAArmorSet.dikeStats().max()) problems.add("set + circlet vero: Dike " + max);
        puffCase(helper, real, "set T6 + circlet vero", true, problems);
        report.add("set T6 e misto: farmland intatta, caduta -2 Dike, freccia -4; tre pezzi no; col circlet vero uguale, Dike " + max);
        finish(helper, "poteri del Puff Circlet col set", problems, report);
    }

    /** Vero se il salto ha trasformato la farmland in terra (la regola vanilla, con l'evento di NeoForge). */
    private static boolean farmlandTurnsToDirt(GameTestHelper helper, ServerPlayer player) {
        var pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
        Blocks.FARMLAND.fallOn(level, level.getBlockState(pos), pos, player, 10F);
        return !level.getBlockState(pos).is(Blocks.FARMLAND);
    }

    /** Farmland, caduta e freccia per chi indossa quello che ha addosso ora; {@code powers} = il circlet deve valere. */
    private static void puffCase(GameTestHelper helper, ServerPlayer player, String name, boolean powers, List<String> problems) {
        boolean dirt = farmlandTurnsToDirt(helper, player);
        if (dirt == powers) problems.add(name + ": farmland " + (dirt ? "calpestata" : "intatta"));
        if (!powers) { // tre pezzi: niente Dike del set, la caduta fa danno
            player.invulnerableTime = 0;
            player.causeFallDamage(10F, 1F, player.level().damageSources().fall());
            if (player.getHealth() >= player.getMaxHealth()) problems.add(name + ": la caduta non fa danno");
            player.setHealth(player.getMaxHealth());
            return;
        }
        var dike = player.getData(AzureDikeAttachmentType.ATTACHMENT_TYPE);
        for (int i = 0; i < 2000 && dike.getCurrentCharges() < dike.getMaxCharges(); i++) dike.serverTick(player);
        float before = dike.getCurrentCharges();
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.causeFallDamage(10F, 1F, player.level().damageSources().fall());
        float fall = before - dike.getCurrentCharges();
        var arrow = new Arrow(net.minecraft.world.entity.EntityType.ARROW, player.level());
        arrow.setPos(player.getX() + 2, player.getY() + 1, player.getZ());
        arrow.setDeltaMovement(-1, 0, 0);
        before = dike.getCurrentCharges();
        player.invulnerableTime = 0;
        player.hurt(player.level().damageSources().arrow(arrow, null), 6F);
        float shot = before - dike.getCurrentCharges();
        // senza i poteri il Dike assorbirebbe tutto il danno (7 la caduta, 6 la freccia)
        if (fall != 2F || shot != 4F || player.getHealth() != player.getMaxHealth()) {
            problems.add(name + ": caduta -" + fall + " Dike, freccia -" + shot + ", vita " + player.getHealth());
        }
    }

    private static void tick(ServerPlayer player, int tickCount) {
        player.tickCount = tickCount;
        SAArmorPowers.onPlayerTick(new PlayerTickEvent.Post(player));
    }

    @GameTest(template = EMPTY)
    public static void prismatic_flight(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 10, 1.5)));
        player.setOnGround(false);
        wear(player, SATier.ALLOY);
        player.getInventory().setItem(9, fullPalette()); // fuori dalla hotbar: in mano verrebbe contata due volte da getAvailableInk

        tick(player, 20);
        if (player.mayFly()) problems.add("senza unlock_ink_use può volare");
        unlockInk(helper, player);
        tick(player, 40);
        if (!player.mayFly()) problems.add("set T9 con Ink bianco: non può volare");

        player.getAbilities().flying = true;
        long before = InkPowered.getAvailableInk(player, InkColors.WHITE);
        for (int i = 0; i < 100; i++) tick(player, 60 + i);  // 5 secondi in volo
        long used = before - InkPowered.getAvailableInk(player, InkColors.WHITE);
        if (used != 5 * SAArmorPowers.flightCost(0)) problems.add("5 s di volo: " + used + " Ink bianco invece di " + 5 * SAArmorPowers.flightCost(0));
        report.add("5 s di volo: " + used + " Ink bianco");
        player.getAbilities().flying = false;
        tick(player, 180);
        if (InkPowered.getAvailableInk(player, InkColors.WHITE) != before - used) problems.add("a terra consuma Ink");

        // Senza Ink: il volo si spegne in aria (modificatore tolto) e si cade: niente Slow Falling, e la caduta non viene azzerata.
        player.getAbilities().flying = true;
        player.fallDistance = 7;
        player.getInventory().items.clear(); // non clearContent: toglierebbe anche l'armatura
        tick(player, 200);
        if (player.getAbilities().flying) problems.add("senza Ink: vola ancora");
        if (!player.mayFly()) problems.add("senza Ink: il set non concede più il volo");
        if (player.hasEffect(MobEffects.SLOW_FALLING)) problems.add("senza Ink in aria: Slow Falling dato subito");
        tick(player, 205);
        tick(player, 220);
        if (player.hasEffect(MobEffects.SLOW_FALLING)) problems.add("ancora in aria: Slow Falling dato dopo alcuni tick");
        if (player.fallDistance != 7) problems.add("senza Ink: fallDistance cambiata dal nostro codice (" + player.fallDistance + ")");
        report.add("senza Ink: volo spento, niente Slow Falling, si cade");

        // Togliendo un pezzo il volo si spegne subito (anche fuori dal secondo).
        player.getInventory().setItem(9, fullPalette()); // fuori dalla hotbar: in mano verrebbe contata due volte da getAvailableInk
        tick(player, 220);
        if (!player.mayFly()) problems.add("di nuovo con Ink: non può volare");
        equip(player, EquipmentSlot.FEET, new ItemStack(SAItems.ARGENT_BOOTS.get()));
        tick(player, 221);
        if (player.mayFly()) problems.add("stivali T8 al posto dei T9: può ancora volare");
        if (player.hasEffect(MobEffects.SLOW_FALLING)) problems.add("tolto un pezzo in aria: Slow Falling dato");
        tick(player, 225);
        if (player.hasEffect(MobEffects.SLOW_FALLING)) problems.add("tolto un pezzo in aria: Slow Falling dato dopo alcuni tick");
        report.add("tolto un pezzo: volo spento, si cade");

        // Un'altra fonte di volo (altra mod, stesso attributo): togliendo un pezzo non la spegniamo noi.
        var foreign = cromocon.spectralascension.SpectralAscension.id("test_other_flight");
        var flight = player.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT);
        flight.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(foreign, 1,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        wear(player, SATier.ALLOY);
        tick(player, 222);
        player.getAbilities().flying = true;
        equip(player, EquipmentSlot.FEET, new ItemStack(SAItems.ARGENT_BOOTS.get()));
        tick(player, 223);
        if (!player.getAbilities().flying || player.hasEffect(MobEffects.SLOW_FALLING)) problems.add("con un'altra fonte di volo: tolto un pezzo, il volo è stato spento");
        flight.removeModifier(foreign);
        player.getAbilities().flying = false;
        report.add("con un'altra fonte di volo: resta acceso");

        // Creativo: non si tocca niente (né Ink né volo).
        wear(player, SATier.ALLOY);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        long creative = InkPowered.getAvailableInk(player, InkColors.WHITE);
        tick(player, 240);
        if (InkPowered.getAvailableInk(player, InkColors.WHITE) != creative) problems.add("in creativo consuma Ink");
        if (!player.getAbilities().flying) problems.add("in creativo il volo è stato spento");
        finish(helper, "volo del set T9", problems, report);
    }

    /**
     * Revisione G1-2 e G1-3: il costo si paga dal tick in cui si comincia a volare, anche per un volo di meno di un
     * secondo, e poi a ogni secondo di volo; il volo si concede al primo tick utile; finito l'Ink arriva un solo avviso.
     */
    @GameTest(template = EMPTY)
    public static void prismatic_short_flight(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        List<Component> messages = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        capture(helper, player, messages);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 10, 1.5)));
        player.setOnGround(false);
        unlockInk(helper, player);
        wear(player, SATier.ALLOY);
        player.getInventory().setItem(9, fullPalette());
        long cost = SAArmorPowers.flightCost(0);
        long start = InkPowered.getAvailableInk(player, InkColors.WHITE);

        tick(player, 3); // non multiplo di 20
        if (!player.mayFly()) problems.add("set e Ink al tick 3: volo non concesso subito");
        for (int flight = 1; flight <= 3; flight++) { // tre voletti di 5 tick
            player.getAbilities().flying = true;
            for (int i = 0; i < 5; i++) tick(player, 3);
            player.getAbilities().flying = false;
            tick(player, 3);
        }
        long used = start - InkPowered.getAvailableInk(player, InkColors.WHITE);
        if (used != 3 * cost) problems.add("tre voli di 5 tick: " + used + " Ink invece di " + 3 * cost);
        player.getAbilities().flying = true;
        for (int i = 0; i < 41; i++) tick(player, 3); // decollo, poi ai tick di volo 20 e 40
        long longer = start - used - InkPowered.getAvailableInk(player, InkColors.WHITE);
        if (longer != 3 * cost) problems.add("41 tick di volo: " + longer + " Ink invece di " + 3 * cost);
        if (!messages.isEmpty()) problems.add("avviso con l'Ink ancora presente");

        player.getInventory().items.clear();
        for (int i = 0; i < 60; i++) tick(player, i);
        if (player.getAbilities().flying) problems.add("senza Ink: vola ancora");
        if (messages.size() != 1 || !messages.getFirst().getString().equals("Not enough White Ink to fly")) {
            problems.add("avvisi senza Ink: " + messages.stream().map(Component::getString).toList());
        }
        player.getAbilities().flying = true; // un altro tentativo
        tick(player, 61);
        if (messages.size() != 2 || player.getAbilities().flying) problems.add("secondo tentativo: avvisi " + messages.size() + ", in volo " + player.getAbilities().flying);
        equip(player, EquipmentSlot.FEET, ItemStack.EMPTY);
        tick(player, 62);
        if (messages.size() != 2 || player.mayFly()) problems.add("tolto un pezzo: avvisi " + messages.size() + ", può volare " + player.mayFly());
        report.add("3 voli di 5 tick = " + used + " Ink, 41 tick = " + longer + ", un avviso per tentativo senza Ink");
        finish(helper, "volo breve e avviso", problems, report);
    }

    /** Sostituisce la connessione del giocatore finto con una che raccoglie i messaggi sopra la hotbar. */
    private static void capture(GameTestHelper helper, ServerPlayer player, List<Component> messages) {
        player.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override
            public void send(Packet<?> packet) {
                if (packet instanceof ClientboundSystemChatPacket chat && chat.overlay()) messages.add(chat.content());
            }

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {
                send(packet);
            }
        };
    }

    /**
     * Revisione G2-1 e G2-2: si paga solo Ink drenabile. Stivali T9 di scorta pieni (non drenabili) o una palette in mano
     * con Ink tra metà costo e il costo (che Spectrum conta due volte) non bastano: decollo rifiutato, Ink intatta, avviso.
     * Indossare il set senza Ink non avvisa; con un'altra fonte di volo non si dice che il volo si è fermato.
     */
    @GameTest(template = EMPTY)
    public static void prismatic_flight_drainable_ink(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        List<Component> messages = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        capture(helper, player, messages);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 10, 1.5)));
        player.setOnGround(false);
        unlockInk(helper, player);
        wear(player, SATier.ALLOY);
        for (int i = 0; i < 25; i++) tick(player, i);
        if (!player.mayFly()) problems.add("set T9 senza Ink: volo non concesso");
        if (!messages.isEmpty()) problems.add("avviso appena indossato il set");
        long cost = SAArmorPowers.flightCost(0);

        var bootsItem = (cromocon.spectralascension.item.SAInkBootsItem) SAItems.PRISMATIC_BOOTS.get();
        ItemStack spare = new ItemStack(bootsItem);
        bootsItem.setEnergyStorage(spare, new de.dafuqs.spectrum.api.ink.storage.FixedSingleInkStorage(
                de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK, InkColors.WHITE, 100_000));
        player.getInventory().setItem(9, spare);
        takeOff(player, problems, "stivali di scorta pieni");
        if (bootsItem.ink(player.getInventory().getItem(9)) != 100_000) problems.add("l'Ink degli stivali di scorta è cambiata");

        ItemStack palette = new ItemStack(SpectrumItems.PIGMENT_PALETTE.get());
        @SuppressWarnings("unchecked")
        var storageItem = (de.dafuqs.spectrum.api.ink.storage.InkStorageItem<de.dafuqs.spectrum.api.ink.storage.InkStorage>) palette.getItem();
        var storage = storageItem.getEnergyStorage(palette);
        storage.addEnergy(InkColors.WHITE, cost * 3 / 4);
        storageItem.setEnergyStorage(palette, storage);
        player.getInventory().items.clear();
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, palette);
        takeOff(player, problems, "palette in mano con 3/4 del costo");
        long left = storageItem.getEnergyStorage(player.getMainHandItem()).getEnergy(InkColors.WHITE);
        if (left != cost * 3 / 4) problems.add("la palette è passata da " + cost * 3 / 4 + " a " + left + " Ink");
        if (messages.size() != 2) problems.add("avvisi dopo due tentativi: " + messages.size());

        var flight = player.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT);
        flight.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SpectralAscension.id("test_other_flight"), 1,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        player.getAbilities().flying = true;
        tick(player, 30);
        if (!player.getAbilities().flying || messages.size() != 2) problems.add("con un'altra fonte di volo: in volo " + player.getAbilities().flying + ", avvisi " + messages.size());
        report.add("Ink non drenabile o insufficiente: decollo rifiutato, Ink intatta, un avviso per tentativo; nessuno indossando il set o con un altro volo");
        finish(helper, "volo solo con Ink drenabile", problems, report);
    }

    private static void takeOff(ServerPlayer player, List<String> problems, String name) {
        player.getAbilities().flying = true;
        tick(player, 7);
        if (player.getAbilities().flying) problems.add(name + ": decollo accettato");
    }

    /** Ring of Aerial Grace con questa quantità di Ink bianco. */
    private static ItemStack ring(long ink) {
        ItemStack stack = new ItemStack(de.dafuqs.spectrum.registries.SpectrumItems.RING_OF_AERIAL_GRACE.get());
        var item = (de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem) stack.getItem();
        item.setEnergyStorage(stack, new de.dafuqs.spectrum.api.ink.storage.FixedSingleInkStorage(
                de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK, InkColors.WHITE, ink));
        return stack;
    }

    /** Ink bianco consumato da 5 secondi di volo con questi stivali (set T9 completo, palette piena in inventario). */
    private static long fiveSecondsCost(GameTestHelper helper, ItemStack boots, boolean withInk) {
        ServerPlayer player = mockPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 10, 1.5)));
        player.setOnGround(false);
        wear(player, SATier.ALLOY);
        equip(player, EquipmentSlot.FEET, boots.copy());
        unlockInk(helper, player);
        if (withInk) player.getInventory().setItem(9, fullPalette());
        tick(player, 20);
        if (!player.mayFly()) return -1;
        player.getAbilities().flying = true;
        long before = InkPowered.getAvailableInk(player, InkColors.WHITE);
        for (int i = 0; i < 100; i++) tick(player, 40 + i);
        if (!player.getAbilities().flying) return withInk ? -2 : -1; // senza Ink: ricaduto al decollo
        return before - InkPowered.getAvailableInk(player, InkColors.WHITE);
    }

    /**
     * Costo del volo dal livello del Ring of Aerial Grace (2026-12-02): craft vero degli stivali T9 dai T8 con un ring
     * vuoto (livello 0, 456/s), con 6 400 Ink (bonus 3, 230/s), con 409 600 (5, 100/s) e pieno (6, 50/s); gli stivali
     * partono con l'Ink del ring, e anche a livello 6 senza Ink non si vola (mai gratis, utente 2026-12-03).
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void flight_cost_by_ring_level(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var t9 = (FusionShrineRecipe) helper.getLevel().getServer().getRecipeManager()
                .byKey(SpectralAscension.id("fusion_shrine/t9/prismatic_boots")).orElseThrow().value();
        record Case(String name, long ink, int level, long cost) {
        }
        int row = 0;
        for (Case c : List.of(new Case("ring vuoto", 0, 0, 456), new Case("ring con 6 400 Ink", 6400, 3, 230),
                new Case("ring con 409 600 Ink", 409600, 5, 100),
                new Case("ring pieno", de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK, 6, 50))) {
            ItemStack ring = ring(c.ink());
            if (SAArmorPowers.ringLevel(ring) != c.level()) problems.add(c.name() + ": ringLevel " + SAArmorPowers.ringLevel(ring) + " invece di " + c.level());
            ItemStack boots = SACraftTests.fusionCraft(helper, t9, new ItemStack(SAItems.ARGENT_BOOTS.get()), SAFunctionTests.slot(helper, row++), problems,
                    "prismatic_boots (" + c.name() + ")", s -> s.is(ring.getItem()) ? ring.copy() : s);
            if (boots.isEmpty()) continue;
            // Dal 2026-12-02 gli stivali T9 tengono l'Ink del ring (SAInkBootsItem): il livello si calcola da quella.
            int got = cromocon.spectralascension.item.SAArmorSet.aerialLevel(boots);
            long ink = ((cromocon.spectralascension.item.SAInkBootsItem) boots.getItem()).ink(boots);
            if (got != c.level()) problems.add(c.name() + ": stivali di livello " + got + " invece di " + c.level());
            if (ink != c.ink()) problems.add(c.name() + ": stivali con " + ink + " Ink invece di " + c.ink());
            long used = fiveSecondsCost(helper, boots, true);
            if (used != 5 * c.cost()) problems.add(c.name() + ": 5 s di volo costano " + used + " invece di " + 5 * c.cost());
            if (SAArmorPowers.flightCost(c.level()) != c.cost()) problems.add(c.name() + ": flightCost " + SAArmorPowers.flightCost(c.level()));
            if (c.level() == 6 && fiveSecondsCost(helper, boots, false) != -1) problems.add(c.name() + ": a stivali pieni vola senza Ink");
            report.add(c.name() + ": livello " + got + ", 5 s di volo = " + used + " Ink bianco");
        }
        finish(helper, "costo del volo dal livello del ring", problems, report);
    }
    /**
     * Revisione G1-1 e G1-8: ogni pezzo d'armatura basta a non congelare nella neve polverosa (come la bedrock di
     * Spectrum) e tutti i nostri oggetti sono nella lista nera del Replicator di Modern Industrialization.
     */
    @GameTest(template = EMPTY)
    public static void armor_freeze_and_replicator_tags(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        if (!player.canFreeze()) problems.add("senza armatura non congela: prova inutile");
        for (SATier tier : SATier.values()) {
            for (var piece : SAItems.armor(tier)) {
                EquipmentSlot slot = piece.get().getEquipmentSlot();
                equip(player, slot, new ItemStack(piece.get()));
                if (player.canFreeze()) problems.add(piece.getId().getPath() + ": da solo lascia congelare");
                equip(player, slot, ItemStack.EMPTY);
            }
        }
        var blacklist = net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("modern_industrialization", "replicator_blacklist"));
        int ours = 0;
        for (var item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(SpectralAscension.MOD_ID)) continue;
            ours++;
            if (!new ItemStack(item).is(blacklist)) problems.add(id + ": non è in replicator_blacklist");
        }
        report.add("16 pezzi non lasciano congelare, " + ours + " oggetti nella lista nera del Replicator");
        finish(helper, "tag freeze_immune_wearables e replicator_blacklist", problems, report);
    }

    /**
     * Revisione G3-1: col set T9 la caduta fa danno solo se l'Ink drenabile non basta per un decollo. Senza Ink: con il
     * Dike scarico si perde vita, con il Dike carico il potere del Puff Circlet la annulla (2 Dike, come in Spectrum);
     * con l'Ink o con un'altra fonte di volo nessun danno (e il Dike non si tocca).
     */
    @GameTest(template = EMPTY)
    public static void prismatic_set_fall_damage(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        unlockInk(helper, player);
        wear(player, SATier.ALLOY);
        tick(player, 1);
        if (!player.mayFly()) problems.add("set T9: volo non concesso");
        var dike = player.getData(AzureDikeAttachmentType.ATTACHMENT_TYPE);

        float lost = fall(player);
        if (lost <= 0) problems.add("senza Ink e senza Dike: la caduta non fa danno");
        report.add("senza Ink, Dike scarico: -" + lost + " vita");
        // il moltiplicatore della caduta resta quello del blocco: fieno (0,2) attutisce, slime (0) annulla
        float hay = fall(player, 0.2F), slime = fall(player, 0F);
        if (hay >= lost || slime != 0) problems.add("fieno -" + hay + " e slime -" + slime + " contro -" + lost);
        for (int i = 0; i < 4000 && dike.getCurrentCharges() < dike.getMaxCharges(); i++) dike.serverTick(player);
        float before = dike.getCurrentCharges();
        lost = fall(player);
        if (lost != 0 || before - dike.getCurrentCharges() != 2F) problems.add("senza Ink, Dike carico: -" + lost + " vita, -" + (before - dike.getCurrentCharges()) + " Dike");

        player.getInventory().setItem(9, fullPalette());
        before = dike.getCurrentCharges();
        lost = fall(player);
        if (lost != 0 || dike.getCurrentCharges() != before) problems.add("con l'Ink: -" + lost + " vita, Dike " + before + " → " + dike.getCurrentCharges());

        player.getInventory().items.clear();
        var flight = player.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT);
        flight.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SpectralAscension.id("test_other_flight"), 1,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        lost = fall(player);
        if (lost != 0 || dike.getCurrentCharges() != before) problems.add("con un'altra fonte di volo: -" + lost + " vita");
        if (!flight.hasModifier(SpectralAscension.id("prismatic_set_flight"))) problems.add("il nostro modificatore non è tornato");
        report.add("Dike carico: -2 Dike e niente danno; con Ink o un altro volo nessun danno");
        finish(helper, "caduta col set T9", problems, report);
    }

    /** Vita persa in una caduta di 10 blocchi (il giocatore torna sano dopo). */
    private static float fall(ServerPlayer player) {
        return fall(player, 1F);
    }

    private static float fall(ServerPlayer player, float multiplier) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.causeFallDamage(10F, multiplier, player.level().damageSources().fall());
        float lost = player.getMaxHealth() - player.getHealth();
        player.setHealth(player.getMaxHealth());
        return lost;
    }

    /**
     * Primordial Fire col set T7+ (utente 2026-12-14): come l'Ashen Circlet lo spegne con la sua ricarica (sull'elmo), e
     * il danno resta pieno; col T6 niente; con un circlet vero addosso lo fa lui.
     */
    @GameTest(template = EMPTY)
    public static void armor_primordial_fire(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        ServerPlayer player = mockPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        float full = 0.1F * player.getMaxHealth();
        for (SATier tier : List.of(SATier.T6, SATier.T7, SATier.ALLOY)) {
            wear(player, tier);
            float damage = PrimordialFireAttachmentType.getDamage(player);
            if (damage != full) problems.add("set " + tier + ": danno del Primordial Fire " + damage + " invece di " + full);
        }

        wear(player, SATier.T7);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        ready(helmet, helper);
        burn(player);
        if (PrimordialFireAttachmentType.isOnPrimordialFire(player)) problems.add("set T7: non spegne il Primordial Fire");
        if (helmet.getOrDefault(SpectrumDataComponentTypes.LAST_COOLDOWN_START, 0L) != helper.getLevel().getGameTime()) problems.add("ricarica non partita");
        burn(player);
        if (!PrimordialFireAttachmentType.isOnPrimordialFire(player)) problems.add("set T7: spegne anche durante la ricarica");

        wear(player, SATier.T6);
        ready(player.getItemBySlot(EquipmentSlot.HEAD), helper);
        burn(player);
        if (!PrimordialFireAttachmentType.isOnPrimordialFire(player)) problems.add("set T6: spegne il Primordial Fire");

        ServerPlayer real = mockPlayer(helper);
        real.setGameMode(GameType.SURVIVAL);
        CuriosApi.getCuriosInventory(real).orElseThrow().setEquippedCurio("head", 0, new ItemStack(SpectrumItems.ASHEN_CIRCLET.get()));
        wear(real, SATier.T7);
        ready(real.getItemBySlot(EquipmentSlot.HEAD), helper);
        burn(real);
        if (!PrimordialFireAttachmentType.isOnPrimordialFire(real)) problems.add("con un circlet vero: ha spento anche il set");
        report.add("danno pieno " + full + "; T7 spegne e ricarica, T6 no, col circlet vero ci pensa lui");
        finish(helper, "Primordial Fire col set", problems, report);
    }

    /** Ricarica finita sull'elmo (un elmo senza storia conta la ricarica dall'inizio del mondo, come il circlet). */
    private static void ready(ItemStack helmet, GameTestHelper helper) {
        helmet.set(SpectrumDataComponentTypes.LAST_COOLDOWN_START, helper.getLevel().getGameTime() - de.dafuqs.spectrum.items.trinkets.AshenCircletItem.COOLDOWN_TICKS);
    }

    private static void burn(ServerPlayer player) {
        PrimordialFireAttachmentType.setPrimordialFireTicks(player, 200);
        SAArmorPowers.putOutPrimordialFire(new PlayerTickEvent.Post(player));
    }

    /** Armatura totale per tier (elmo + petto + gambali + stivali): 36 / 46 / 58 / 72 (difesa-dike.md, 2026-12-04). */
    @GameTest(template = EMPTY)
    public static void armor_totals(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        int[] want = {36, 46, 58, 72};
        SATier[] tiers = {SATier.T6, SATier.T7, SATier.T8, SATier.ALLOY};
        for (int i = 0; i < tiers.length; i++) {
            int total = 0;
            for (var holder : SAItems.armor(tiers[i])) total += ((cromocon.spectralascension.item.SAArmorItem) holder.get()).getDefense();
            if (total != want[i]) problems.add(tiers[i] + ": armatura " + total + " invece di " + want[i]);
            report.add(tiers[i] + ": armatura " + total);
        }
        finish(helper, "armatura totale per tier", problems, report);
    }

    /** Creativo: la versione piena degli stivali Ink (come getFullStack di Spectrum) ha riserva massima, livello massimo e sfondo che pulsa. */
    @GameTest(template = EMPTY)
    public static void fullInkBootsStacks(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (var holder : List.of(SAItems.TRICHROMATIC_BOOTS, SAItems.PRISMATIC_BOOTS)) {
            var boots = (cromocon.spectralascension.item.SAInkBootsItem) holder.get();
            ItemStack empty = new ItemStack(boots);
            ItemStack full = SAItems.fullInk(empty, boots);
            int max = holder == SAItems.TRICHROMATIC_BOOTS ? 10 : 6;
            if (boots.ink(full) != de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK) problems.add(holder.getId() + ": riserva " + boots.ink(full));
            if (boots.level(full) != max) problems.add(holder.getId() + ": livello " + boots.level(full) + " invece di " + max);
            if (boots.backgroundType(null, full) != de.dafuqs.spectrum.api.render.SlotBackgroundEffectProvider.SlotEffect.PULSE) problems.add(holder.getId() + ": pieno senza pulsazione");
            if (boots.backgroundType(null, empty) != de.dafuqs.spectrum.api.render.SlotBackgroundEffectProvider.SlotEffect.NONE) problems.add(holder.getId() + ": vuoto con sfondo");
            if (boots.level(empty) != 0) problems.add(holder.getId() + ": vuoto con livello " + boots.level(empty));
        }
        // Seconda voce degli stivali (SAItems.maxedBoots): T7/T8/T9 col Dike del set uguale a quello degli stivali T6 pieni.
        List<String> report = new ArrayList<>();
        int t6Full = SAArmorSet.tooltipSetDike(SAItems.maxedBoots(new ItemStack(SAItems.TRICHROMATIC_BOOTS.get())));
        report.add("T6 pieni: Dike del set " + t6Full);
        for (var holder : List.of(SAItems.UMBRAL_BOOTS, SAItems.ARGENT_BOOTS, SAItems.PRISMATIC_BOOTS)) {
            ItemStack plain = new ItemStack(holder.get()), maxed = SAItems.maxedBoots(plain);
            int dike = SAArmorSet.tooltipSetDike(maxed), base = SAArmorSet.tooltipSetDike(plain);
            report.add(holder.getId().getPath() + ": " + base + " → " + dike);
            if (dike != t6Full || dike <= base) problems.add(holder.getId() + ": al massimo dà " + dike + " (normale " + base + ", T6 pieni " + t6Full + ")");
        }
        var prismatic = (cromocon.spectralascension.item.SAInkBootsItem) SAItems.PRISMATIC_BOOTS.get();
        if (prismatic.level(SAItems.maxedBoots(new ItemStack(prismatic))) != 6) problems.add("T9 al massimo senza riserva piena");
        if (!SAItems.maxedBoots(new ItemStack(SAItems.UMBRAL_HELMET.get())).isEmpty()) problems.add("seconda voce anche per un elmo");
        finish(helper, "stivali Ink pieni nel creativo", problems, report);
    }

    /** Mette questa Ink negli stivali come fa il Color Picker: capability dell'Ink di Spectrum, addEnergy, markDirty. */
    private static long charge(ItemStack boots, de.dafuqs.spectrum.api.ink.color.InkColor color, long amount) {
        var cap = boots.getCapability(de.dafuqs.spectrum.api.ink.capability.InkCapabilities.ITEM);
        long left = cap.getStorage().addEnergy(color, amount);
        cap.markDirty();
        return left;
    }

    /**
     * Stivali caricabili con l'Ink (decisione utente 2026-12-02). T6: capability dell'Ink presente, solo Ink blu, il bonus
     * del Dike sale con l'Ink (409 600 → 8, pieno → 10) e niente svuotamento per altri usi. T7/T8: niente capability. T9:
     * solo Ink bianco, il costo del volo scende (409 600 → 100/s, pieno → 50/s). Color Picker vero: accetta gli stivali
     * T6/T9 nello slot dell'Ink e non i T7, e riempie gli stivali T6 con l'Ink blu che ha. T6 vecchi: dike_bonus senza Ink
     * vale come la minima Ink di quel livello, e al primo caricamento il componente sparisce. T9: caricarli non tocca il
     * Dike congelato (dike_bonus).
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void boots_ink_charging(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        var capType = de.dafuqs.spectrum.api.ink.capability.InkCapabilities.ITEM;
        long max = de.dafuqs.spectrum.items.trinkets.InkDrainCurioItem.MAX_INK;
        var dikeType = cromocon.spectralascension.registry.SAComponents.DIKE_BONUS.get();

        ItemStack t6 = new ItemStack(SAItems.TRICHROMATIC_BOOTS.get());
        if (t6.getCapability(capType) == null) problems.add("stivali T6 senza capability dell'Ink");
        else {
            if (charge(t6, InkColors.WHITE, 1000) != 1000) problems.add("stivali T6 accettano Ink bianco");
            if (t6.getCapability(capType).canDrain(false)) problems.add("stivali T6 svuotabili");
            charge(t6, InkColors.BLUE, 409600);
            int b = cromocon.spectralascension.item.SAArmorSet.bonus(t6);
            if (b != 8) problems.add("stivali T6 con 409 600 Ink blu: bonus " + b + " invece di 8");
            charge(t6, InkColors.BLUE, max);
            b = cromocon.spectralascension.item.SAArmorSet.bonus(t6);
            if (b != 10) problems.add("stivali T6 pieni: bonus " + b + " invece di 10");
            report.add("T6: 409 600 Ink → bonus 8, pieni → " + b);
        }
        for (var item : List.of(SAItems.UMBRAL_BOOTS.get(), SAItems.ARGENT_BOOTS.get())) {
            ItemStack st = new ItemStack(item);
            if (st.getCapability(capType) != null || item instanceof de.dafuqs.spectrum.api.ink.storage.InkStorageItem<?>)
                problems.add(item + " caricabile con l'Ink");
        }
        ItemStack t9 = new ItemStack(SAItems.PRISMATIC_BOOTS.get());
        if (t9.getCapability(capType) == null) problems.add("stivali T9 senza capability dell'Ink");
        else {
            if (charge(t9, InkColors.BLUE, 1000) != 1000) problems.add("stivali T9 accettano Ink blu");
            charge(t9, InkColors.WHITE, 409600);
            long cost = SAArmorPowers.flightCost(cromocon.spectralascension.item.SAArmorSet.aerialLevel(t9));
            if (cost != 100) problems.add("stivali T9 con 409 600 Ink bianco: volo " + cost + "/s invece di 100");
            charge(t9, InkColors.WHITE, max);
            long full = SAArmorPowers.flightCost(cromocon.spectralascension.item.SAArmorSet.aerialLevel(t9));
            if (full != 50) problems.add("stivali T9 pieni: volo " + full + "/s invece di 50");
            report.add("T9: 409 600 Ink → " + cost + "/s, pieni → " + full + "/s");
        }

        // Color Picker vero: slot dell'Ink (0) e trasferimento a ogni tick del blocco.
        net.minecraft.core.BlockPos pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos, de.dafuqs.spectrum.registries.SpectrumBlocks.COLOR_PICKER.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(pos) instanceof de.dafuqs.spectrum.blocks.ink.gen.ColorPickerBlockEntity picker)) {
            problems.add("Color Picker non piazzato");
        } else {
            if (!picker.canPlaceItem(0, new ItemStack(SAItems.TRICHROMATIC_BOOTS.get()))) problems.add("il Color Picker rifiuta gli stivali T6");
            if (!picker.canPlaceItem(0, new ItemStack(SAItems.PRISMATIC_BOOTS.get()))) problems.add("il Color Picker rifiuta gli stivali T9");
            if (picker.canPlaceItem(0, new ItemStack(SAItems.UMBRAL_BOOTS.get()))) problems.add("il Color Picker accetta gli stivali T7");
            picker.getInkStorage().addEnergy(InkColors.BLUE, 51200);
            picker.setItem(0, new ItemStack(SAItems.TRICHROMATIC_BOOTS.get()));
            for (int t = 0; t < 100; t++) de.dafuqs.spectrum.blocks.ink.BaseInkBlockEntity.serverTick(helper.getLevel(), pos, picker.getBlockState(), picker);
            ItemStack charged = picker.getItem(0);
            long ink = ((cromocon.spectralascension.item.SAInkBootsItem) charged.getItem()).ink(charged);
            int b = cromocon.spectralascension.item.SAArmorSet.bonus(charged);
            if (ink <= 0 || b <= 0) problems.add("Color Picker: stivali T6 con " + ink + " Ink, bonus " + b);
            report.add("Color Picker (51 200 Ink blu): stivali T6 con " + ink + " Ink, bonus " + b);
        }

        // Pezzi vecchi: nessuno perde il livello.
        for (int lvl = 0; lvl <= 10; lvl += 2) {
            ItemStack old = new ItemStack(SAItems.TRICHROMATIC_BOOTS.get());
            if (lvl > 0) old.set(dikeType, lvl);
            if (cromocon.spectralascension.item.SAArmorSet.bonus(old) != lvl) problems.add("T6 vecchi dike_bonus " + lvl + ": bonus " + cromocon.spectralascension.item.SAArmorSet.bonus(old));
            charge(old, InkColors.BLUE, 1);
            if (old.has(dikeType)) problems.add("T6 vecchi dike_bonus " + lvl + ": componente rimasto dopo il caricamento");
            if (cromocon.spectralascension.item.SAArmorSet.bonus(old) != lvl) problems.add("T6 vecchi dike_bonus " + lvl + " caricati: bonus " + cromocon.spectralascension.item.SAArmorSet.bonus(old));
        }
        ItemStack t9Dike = new ItemStack(SAItems.PRISMATIC_BOOTS.get());
        t9Dike.set(dikeType, 10);
        if (cromocon.spectralascension.item.SAArmorSet.aerialLevel(t9Dike) != 0) problems.add("T9 con solo dike_bonus: livello del ring " + cromocon.spectralascension.item.SAArmorSet.aerialLevel(t9Dike));
        charge(t9Dike, InkColors.WHITE, 1);
        if (cromocon.spectralascension.item.SAArmorSet.bonus(t9Dike) != 10) problems.add("T9 caricati: Dike congelato perso");
        report.add("pezzi vecchi T6 (0-10) convertiti senza perdere il livello; T9 caricati tengono il Dike congelato");
        finish(helper, "stivali caricabili con l'Ink", problems, report);
    }
}
