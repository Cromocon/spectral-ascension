package cromocon.spectralascension.item;

import com.mojang.logging.LogUtils;
import cromocon.spectralascension.SAConfig;
import cromocon.spectralascension.SpectralAscension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;

/**
 * FTB Ultimine con la workstaff ad area in mano: prima l'area intera, poi Ultimine scava i blocchi FUORI dall'area, dal
 * più vicino al blocco mirato, finché il totale (area + Ultimine) arriva al suo limite (max_blocks, 64 di default).
 *
 * <p>Ultimine (2101.1.15) sceglie i blocchi PRIMA di romperli (ShapelessShape: flood fill, ordinati per distanza dal
 * blocco mirato, tagliati a max_blocks) e poi li rompe in ordine, il mirato per primo. Il mirato fa l'area
 * (WorkstaffArea.targetedSide), che rompe i blocchi vicini già scelti da Ultimine. Per questo:
 * <ol>
 *   <li>durante il BreakEvent del colpo, max_blocks sale di N − 1 (modificatore temporaneo dell'attributo pubblico
 *       {@code ftbultimine:max_blocks_modifier} sul giocatore), così la lista ha abbastanza blocchi fuori dall'area;</li>
 *   <li>un BlockBreakHandler di Ultimine (API pubblica, RegisterBlockBreakHandlerEvent) salta i blocchi già rotti
 *       dall'area e si ferma (FAIL) quando area + Ultimine arrivano al limite di prima.</li>
 * </ol>
 * Tutto per riflessione e Proxy: la mod compila e gira senza Ultimine. Il modificatore è sul giocatore e solo per la
 * durata del colpo: il tasto destro di Ultimine (stripping, zappa) e il contorno di anteprima restano a 64.
 */
@EventBusSubscriber(modid = SpectralAscension.MOD_ID)
public final class WorkstaffUltimine {
    private WorkstaffUltimine() {
    }

    public static final ResourceLocation MAX_BLOCKS_ATTRIBUTE =
            ResourceLocation.fromNamespaceAndPath("ftbultimine", "max_blocks_modifier");
    public static final ResourceLocation MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(SpectralAscension.MOD_ID, "workstaff_area_ultimine");

    /** Limite di Ultimine per il giocatore (FTBUltimineServerConfig.getMaxBlocks); null = Ultimine assente. I GameTest lo impostano a mano. */
    @Nullable
    public static ToIntFunction<ServerPlayer> ultimineMaxBlocks;

    /** Colpo in corso con Ultimine: limite di prima, blocchi rotti (area compresa), blocchi dell'area. */
    private static final class Session {
        final Object event;
        final int tick;
        final int cap;
        int used;
        final Set<BlockPos> area = new HashSet<>();

        Session(Object event, int tick, int cap) {
            this.event = event;
            this.tick = tick;
            this.cap = cap;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
    }

    static {
        init(); // la classe si carica alla costruzione della mod (@EventBusSubscriber), prima dell'avvio del server
    }

    /** Risultato di BlockBreakHandler.breakBlock, con gli stessi nomi dell'enum di Ultimine. */
    public enum Result { SUCCESS, PASS, FAIL }

    /** Quanto alzare max_blocks durante il colpo: N − 1, dove N sono i blocchi dell'area (il centro è già di Ultimine). */
    public static int boost(ItemStack stack) {
        return stack.getItem() instanceof SATools.Workstaff staff
                ? WorkstaffArea.areaSize(staff.getAoERange(stack)) - 1 : 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onBreakStart(BlockEvent.BreakEvent event) {
        ToIntFunction<ServerPlayer> max = ultimineMaxBlocks;
        // config spenta: nessuna sessione, breakBlock dà PASS e Ultimine e area lavorano ognuno per conto suo
        if (max == null || !SAConfig.WORKSTAFF_ULTIMINE.get() || !(event.getPlayer() instanceof ServerPlayer sp)) {
            return;
        }
        int now = sp.server.getTickCount();
        Session open = SESSIONS.get(sp.getUUID());
        if (open != null && open.tick == now) {
            return; // i BreakEvent annidati (blocchi rotti da Ultimine o dall'area) stanno nella sessione del colpo
        } // una sessione di un altro tick è rimasta aperta per un'eccezione: si ricomincia
        if (SESSIONS.remove(sp.getUUID()) != null) {
            removeBoost(sp);
        }
        int boost = boost(sp.getMainHandItem());
        if (boost <= 0) {
            return;
        }
        SESSIONS.put(sp.getUUID(), new Session(event, now, max.applyAsInt(sp)));
        AttributeInstance attr = attribute(sp);
        if (attr != null && !attr.hasModifier(MODIFIER_ID)) {
            attr.addTransientModifier(new AttributeModifier(MODIFIER_ID, boost, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    static void onBreakEnd(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer sp) {
            Session s = SESSIONS.get(sp.getUUID());
            if (s != null && s.event == event) {
                SESSIONS.remove(sp.getUUID());
                removeBoost(sp);
            }
        }
    }

    private static void removeBoost(ServerPlayer sp) {
        AttributeInstance attr = attribute(sp);
        if (attr != null) {
            attr.removeModifier(MODIFIER_ID);
        }
    }

    @Nullable
    private static AttributeInstance attribute(ServerPlayer sp) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(MAX_BLOCKS_ATTRIBUTE).map(sp::getAttribute).orElse(null);
    }

    /** C'è un colpo con l'area in corso per questo giocatore (fra i BreakEvent HIGHEST e LOWEST)? */
    public static boolean sessionOpen(Player player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** Chiamato da SATools.Workstaff.afterBreakingBlock con i blocchi che l'area ha rotto (centro escluso). */
    public static void onAreaBroken(Player player, Collection<BlockPos> broken) {
        Session s = SESSIONS.get(player.getUUID());
        if (s != null) {
            s.area.addAll(broken);
            s.used += broken.size();
        }
    }

    /**
     * BlockBreakHandler.breakBlock per un blocco della lista di Ultimine. Fuori da un colpo con l'area: PASS (Ultimine
     * fa da sé). Blocco già rotto dall'area: SUCCESS senza fare niente. Limite raggiunto: FAIL. Altrimenti lo rompe come
     * il ripiego di Ultimine (gameMode.destroyBlock) e lo conta.
     */
    public static Result breakBlock(Player player, BlockPos pos) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null || !(player instanceof ServerPlayer sp)) {
            return Result.PASS;
        }
        if (s.area.contains(pos)) {
            return Result.SUCCESS;
        }
        if (s.used >= s.cap) {
            return Result.FAIL;
        }
        if (!sp.gameMode.destroyBlock(pos)) {
            return Result.FAIL;
        }
        s.used++;
        return Result.SUCCESS;
    }

    /** Registra il BlockBreakHandler e il limite di Ultimine, se c'è. */
    private static void init() {
        if (!ModList.get().isLoaded("ftbultimine")) {
            return;
        }
        try {
            ClassLoader cl = WorkstaffUltimine.class.getClassLoader();
            Method getMax = Class.forName("dev.ftb.mods.ftbultimine.config.FTBUltimineServerConfig", true, cl)
                    .getDeclaredMethod("getMaxBlocks", ServerPlayer.class);
            getMax.setAccessible(true); // package-private
            Class<?> handlerType = Class.forName("dev.ftb.mods.ftbultimine.api.blockbreaking.BlockBreakHandler", true, cl);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Class<Enum> resultType = (Class<Enum>) Class.forName("dev.ftb.mods.ftbultimine.api.blockbreaking.BlockBreakHandler$Result", true, cl);
            Class<?> eventType = Class.forName("dev.ftb.mods.ftbultimine.api.blockbreaking.RegisterBlockBreakHandlerEvent", true, cl);
            Class<?> registryType = Class.forName("dev.ftb.mods.ftbultimine.api.blockbreaking.RegisterBlockBreakHandlerEvent$Registry", true, cl);
            Method registerHandler = registryType.getMethod("registerHandler", handlerType);

            Object handler = Proxy.newProxyInstance(cl, new Class<?>[]{handlerType}, (proxy, m, args) -> switch (m.getName()) {
                case "breakBlock" -> Enum.valueOf(resultType, breakBlock((Player) args[0], (BlockPos) args[1]).name());
                case "postBreak" -> null;
                default -> objectMethod(proxy, m.getName(), args);
            });
            Object listener = Proxy.newProxyInstance(cl, new Class<?>[]{eventType}, (proxy, m, args) -> {
                if (m.getName().equals("register")) {
                    registerHandler.invoke(args[0], handler); // a ogni avvio del server (Ultimine svuota il registro alla chiusura)
                    return null;
                }
                return objectMethod(proxy, m.getName(), args);
            });
            Class.forName("dev.architectury.event.Event", true, cl).getMethod("register", Object.class)
                    .invoke(eventType.getField("REGISTER").get(null), listener);
            ultimineMaxBlocks = sp -> {
                try {
                    return (int) getMax.invoke(null, sp);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogUtils.getLogger().warn("FTB Ultimine: integrazione con l'area della workstaff disattivata", e);
            ultimineMaxBlocks = null;
        }
    }

    private static Object objectMethod(Object proxy, String name, Object[] args) {
        return switch (name) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "SpectralAscension WorkstaffUltimine";
            default -> null;
        };
    }
}
