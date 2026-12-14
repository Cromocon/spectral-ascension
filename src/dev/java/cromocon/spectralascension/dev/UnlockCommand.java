package cromocon.spectralascension.dev;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.klikli_dev.modonomicon.bookstate.BookUnlockStateManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.Criterion;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.TreeSet;

/**
 * Comando SERVER di sviluppo (permesso 2): {@code /sa_unlock <t6|t7|t8|t9|id di un nostro oggetto> [giocatori]}.
 * Concede tutto ciò che serve per arrivare a quello stadio: i nostri advancement di sblocco (tier e pezzi, compresi
 * gli stadi precedenti) e, a ritroso, ogni advancement da cui dipendono — genitori e criteri che ne citano un altro
 * ({@code revelationary:advancement_gotten}/{@code advancement_count}, predicato {@code advancements} del giocatore).
 * Le dipendenze si leggono dai dati caricati, quindi seguono le ricette. Si concede dalle radici in su, come se si
 * fosse giocato: toast e guida si aggiornano nell'ordine giusto.
 */
final class UnlockCommand {
    private static final String NS = "spectral_ascension";
    private static final List<String> STAGES = List.of("t6", "t7", "t8", "t9");
    private static final List<String> TIER_NAMES = List.of("trichromatic", "umbral", "argent", "prismatic");

    private UnlockCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("sa_unlock").requires(s -> s.hasPermission(2))
                .then(Commands.argument("stage", ResourceLocationArgument.id())
                        .suggests((c, b) -> {
                            STAGES.forEach(b::suggest);
                            return SharedSuggestionProvider.suggest(items(c.getSource().getServer()), b);
                        })
                        .executes(c -> run(c, List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("giocatori", EntityArgument.players())
                                .executes(c -> run(c, EntityArgument.getPlayers(c, "giocatori"))))));
    }

    /** Gli id dei nostri oggetti che hanno un advancement di sblocco. */
    private static Set<String> items(MinecraftServer server) {
        Set<String> out = new TreeSet<>();
        for (AdvancementHolder h : server.getAdvancements().getAllAdvancements()) {
            ResourceLocation id = h.id();
            if (id.getNamespace().equals(NS) && id.getPath().startsWith("unlocks/equipment/")) {
                out.add(NS + ":" + id.getPath().substring(id.getPath().lastIndexOf('/') + 1));
            }
        }
        return out;
    }

    /** Gli advancement nostri che definiscono la richiesta (senza le dipendenze). */
    private static List<ResourceLocation> targets(MinecraftServer server, ResourceLocation asked) {
        List<ResourceLocation> out = new ArrayList<>();
        int stage = asked.getNamespace().equals("minecraft") ? STAGES.indexOf(asked.getPath()) : -1;
        for (AdvancementHolder h : server.getAdvancements().getAllAdvancements()) {
            ResourceLocation id = h.id();
            if (!id.getNamespace().equals(NS)) continue;
            String path = id.getPath();
            for (int i = 0; i <= stage; i++) {
                if (path.equals("unlocks/tiers/" + TIER_NAMES.get(i)) || path.startsWith("unlocks/equipment/" + STAGES.get(i) + "/")) out.add(id);
            }
            if (stage < 0 && asked.getNamespace().equals(NS) && path.startsWith("unlocks/equipment/") && path.endsWith("/" + asked.getPath())) out.add(id);
        }
        return out;
    }

    private static int run(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
        MinecraftServer server = c.getSource().getServer();
        ResourceLocation asked = ResourceLocationArgument.getId(c, "stage");
        String name = asked.getNamespace().equals("minecraft") ? asked.getPath() : asked.toString();
        List<ResourceLocation> targets = targets(server, asked);
        if (targets.isEmpty()) {
            c.getSource().sendFailure(Component.literal("sa_unlock: «" + name + "» non è uno stadio (t6-t9) né un nostro oggetto"));
            return 0;
        }
        Map<ResourceLocation, AdvancementHolder> order = new LinkedHashMap<>();
        Set<ResourceLocation> seen = new HashSet<>();
        targets.forEach(id -> visit(server, id, seen, order));
        for (ServerPlayer player : players) {
            int granted = 0;
            for (AdvancementHolder h : order.values()) {
                var progress = player.getAdvancements().getOrStartProgress(h);
                if (progress.isDone()) continue;
                for (String criterion : progress.getRemainingCriteria()) {
                    player.getAdvancements().award(h, criterion);
                }
                granted++;
            }
            BookUnlockStateManager.get().updateAndSyncFor(player); // la guida ricalcola subito voci e pagine
            int n = granted;
            c.getSource().sendSuccess(() -> Component.literal("sa_unlock " + name + ": " + n + " advancement concessi a "
                    + player.getGameProfile().getName() + " (" + order.size() + " richiesti, gli altri li aveva già)"), false);
        }
        return order.size();
    }

    /** Prima le dipendenze, poi l'advancement (ordine di concessione); i cicli si fermano su {@code seen}. */
    private static void visit(MinecraftServer server, ResourceLocation id, Set<ResourceLocation> seen, Map<ResourceLocation, AdvancementHolder> order) {
        if (!seen.add(id)) return;
        AdvancementHolder holder = server.getAdvancements().get(id);
        if (holder == null) return; // di una mod assente
        holder.value().parent().ifPresent(p -> visit(server, p, seen, order));
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        for (Criterion<?> criterion : holder.value().criteria().values()) {
            Criterion.CODEC.encodeStart(ops, criterion).result().ifPresent(json -> references(json, server, seen, order));
        }
        order.put(id, holder);
    }

    private static void references(JsonElement json, MinecraftServer server, Set<ResourceLocation> seen, Map<ResourceLocation, AdvancementHolder> order) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(e -> references(e, server, seen, order));
        }
        if (!json.isJsonObject()) return;
        JsonObject object = json.getAsJsonObject();
        if (object.has("condition") && object.get("condition").getAsString().equals("minecraft:inverted")) return; // «non ha»
        for (Map.Entry<String, JsonElement> e : object.entrySet()) {
            JsonElement v = e.getValue();
            switch (e.getKey()) {
                case "advancement_identifier" -> visit(server, ResourceLocation.parse(v.getAsString()), seen, order);
                case "advancement_identifiers" -> v.getAsJsonArray().forEach(i -> visit(server, ResourceLocation.parse(i.getAsString()), seen, order));
                case "advancements" -> v.getAsJsonObject().entrySet().forEach(a -> {
                    if (!a.getValue().isJsonPrimitive() || a.getValue().getAsBoolean()) visit(server, ResourceLocation.parse(a.getKey()), seen, order);
                });
                default -> references(v, server, seen, order);
            }
        }
    }
}
