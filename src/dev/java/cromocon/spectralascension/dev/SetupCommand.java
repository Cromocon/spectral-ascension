package cromocon.spectralascension.dev;

import com.klikli_dev.modonomicon.api.ModonomiconAPI;
import com.klikli_dev.modonomicon.api.multiblock.Multiblock;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.dafuqs.spectrum.api.block.PlayerOwned;
import de.dafuqs.spectrum.api.item.Preenchanted;
import de.dafuqs.spectrum.api.ink.color.InkColor;
import de.dafuqs.spectrum.api.ink.color.InkColors;
import de.dafuqs.spectrum.api.ink.storage.InkStorageBlockEntity;
import de.dafuqs.spectrum.api.recipe.IngredientStack;
import de.dafuqs.spectrum.recipe.GatedStackSpectrumRecipe;
import de.dafuqs.spectrum.recipe.fusion_shrine.FusionShrineRecipe;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Comando SERVER di sviluppo (permesso 2): {@code /sa_setup} prepara un banco di prova in un mondo nuovo, a nord del
 * giocatore e al suo stesso piano (l'area viene svuotata): il Pedestal Moonstone con la struttura completa, la Fusion
 * Shrine con la sua, 16 Color Picker pieni di un Ink ciascuno con sopra il blocco di pigmento dello stesso colore e, a
 * sud, due file di casse che si guardano: a ovest gli ingredienti per un craft di ogni ricetta della mod (lette dal gioco)
 * e i secchi, a est un pezzo di ogni nostro oggetto. Ogni cassa ha davanti un cartello, sopra una cornice con un oggetto
 * e il nome nella schermata, così si capisce cosa contiene senza aprirla.
 */
final class SetupCommand {
    private static final String NS = "spectral_ascension";

    /** Un Ink e il blocco di pigmento che lo indica, nell'ordine chiesto (quello di Spectrum). */
    record Ink(InkColor color, Supplier<? extends Block> pigment) {
    }

    static final List<Ink> INKS = List.of(
            new Ink(InkColors.CYAN, SpectrumBlocks.CYAN_BLOCK),
            new Ink(InkColors.LIGHT_BLUE, SpectrumBlocks.LIGHT_BLUE_BLOCK),
            new Ink(InkColors.BLUE, SpectrumBlocks.BLUE_BLOCK),
            new Ink(InkColors.PURPLE, SpectrumBlocks.PURPLE_BLOCK),
            new Ink(InkColors.MAGENTA, SpectrumBlocks.MAGENTA_BLOCK),
            new Ink(InkColors.PINK, SpectrumBlocks.PINK_BLOCK),
            new Ink(InkColors.RED, SpectrumBlocks.RED_BLOCK),
            new Ink(InkColors.ORANGE, SpectrumBlocks.ORANGE_BLOCK),
            new Ink(InkColors.YELLOW, SpectrumBlocks.YELLOW_BLOCK),
            new Ink(InkColors.LIME, SpectrumBlocks.LIME_BLOCK),
            new Ink(InkColors.GREEN, SpectrumBlocks.GREEN_BLOCK),
            new Ink(InkColors.BROWN, SpectrumBlocks.BROWN_BLOCK),
            new Ink(InkColors.BLACK, SpectrumBlocks.BLACK_BLOCK),
            new Ink(InkColors.GRAY, SpectrumBlocks.GRAY_BLOCK),
            new Ink(InkColors.LIGHT_GRAY, SpectrumBlocks.LIGHT_GRAY_BLOCK),
            new Ink(InkColors.WHITE, SpectrumBlocks.WHITE_BLOCK));

    /** Una cassa del banco: il gruppo (scritto sul cartello), il tipo ("Ingredients", "Crafted", "Buckets") e il contenuto. */
    record Chest(String group, String kind, int part, int parts, List<ItemStack> items) {
    }

    private SetupCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("sa_setup").requires(s -> s.hasPermission(2)).executes(SetupCommand::run));
    }

    private static int run(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos p = player.blockPosition();
        Multiblock pedestal = ModonomiconAPI.get().getMultiblock(ResourceLocation.parse("spectrum:pedestal_complex"));
        Multiblock shrine = ModonomiconAPI.get().getMultiblock(ResourceLocation.parse("spectrum:fusion_shrine"));
        if (pedestal == null || shrine == null) {
            c.getSource().sendFailure(Component.literal("sa_setup: multiblocchi di Spectrum non trovati"));
            return 0;
        }
        MinecraftServer server = c.getSource().getServer();
        List<Chest> ingredients = split(contents(server), "Ingredients"), crafted = split(crafted(server), "Crafted");
        // lunghezza a sud: una cassa ogni 2 blocchi nella fila più lunga
        int south = 4 + 2 * Math.max(ingredients.size(), crafted.size());
        AABB area = new AABB(p.offset(-20, -3, -26).getCenter(), p.offset(16, 14, south + 4).getCenter());
        level.getEntitiesOfClass(ItemFrame.class, area).forEach(Entity::discard); // di un banco precedente
        clear(level, p, south);

        BlockPos pedestalPos = p.offset(-9, 0, -15), shrinePos = p.offset(5, 0, -15);
        boolean pedestalOk = build(level, player, pedestal, pedestalPos, SpectrumBlocks.PEDESTAL_MOONSTONE.get());
        boolean shrineOk = build(level, player, shrine, shrinePos, SpectrumBlocks.FUSION_SHRINE_BASALT.get());
        pickers(level, p);
        chests(level, p.offset(-4, 0, 2), Direction.EAST, ingredients);
        chests(level, p.offset(4, 0, 2), Direction.WEST, crafted);
        level.getEntitiesOfClass(ItemEntity.class, area).forEach(Entity::discard);

        c.getSource().sendSuccess(() -> Component.literal("sa_setup: Pedestal " + (pedestalOk ? "completo" : "INCOMPLETO")
                + " a " + pedestalPos.toShortString() + ", Fusion Shrine " + (shrineOk ? "completa" : "INCOMPLETA") + " a "
                + shrinePos.toShortString() + ", 16 Color Picker a nord; a sud " + ingredients.size()
                + " casse di ingredienti (ovest) e " + crafted.size() + " di oggetti pronti (est). Per craftare: /sa_unlock t9."), false);
        return pedestalOk && shrineOk ? 1 : 0;
    }

    /** Aria sopra un pavimento di pietra liscia nel rettangolo del banco di prova. */
    private static void clear(ServerLevel level, BlockPos p, int south) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-16, -1, -22), p.offset(11, 12, south))) {
            BlockState wanted = q.getY() < p.getY() ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
            if (level.getBlockState(q) != wanted) level.setBlock(q, wanted, Block.UPDATE_CLIENTS);
        }
    }

    /** La struttura attorno al blocco sotto la macchina, poi la macchina del giocatore; vero se Spectrum la riconosce. */
    private static boolean build(ServerLevel level, ServerPlayer player, Multiblock mb, BlockPos pos, Block machine) {
        BlockPos center = pos.below();
        level.setBlock(center, SpectrumBlocks.POLISHED_BASALT.get().defaultBlockState(), Block.UPDATE_ALL);
        Structures.placeMultiblock(level, mb, center, Rotation.NONE, false);
        level.setBlock(pos, machine.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof PlayerOwned owned) {
            owned.setOwner(player);
            level.getBlockEntity(pos).setChanged();
        }
        return mb.validate(level, center, Rotation.NONE);
    }

    private static void pickers(ServerLevel level, BlockPos p) {
        for (int i = 0; i < INKS.size(); i++) {
            BlockPos pos = p.offset(i - 8, 0, -4);
            level.setBlock(pos, SpectrumBlocks.COLOR_PICKER.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof InkStorageBlockEntity<?> tank) {
                var ink = tank.getInkStorage();
                InkColor color = INKS.get(i).color();
                ink.addEnergy(color, ink.getRoom(color));
                tank.setInkDirty();
                ((BlockEntity) tank).setChanged();
                level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), Block.UPDATE_CLIENTS);
            }
            level.setBlock(pos.above(), INKS.get(i).pigment().get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    // ---------- casse ----------

    /** Gli ingredienti di ogni ricetta della mod, raggruppati per cartella (tier), più un secchio per fluido. */
    static Map<String, List<ItemStack>> contents(MinecraftServer server) {
        Map<String, Map<String, ItemStack>> groups = new TreeMap<>();
        Set<Fluid> fluids = new LinkedHashSet<>();
        for (RecipeHolder<?> holder : ours(server)) {
            Recipe<?> recipe = holder.value();
            String[] path = holder.id().getPath().split("/");
            var group = groups.computeIfAbsent(path.length > 2 ? path[1] : path[0], k -> new LinkedHashMap<>());
            if (recipe instanceof GatedStackSpectrumRecipe<?> spectrum) {
                for (IngredientStack i : spectrum.getIngredientStacks()) add(server, group, i.getItems().toList(), i::test, i.getCount());
            } else {
                for (Ingredient i : recipe.getIngredients()) if (!i.isEmpty()) add(server, group, List.of(i.getItems()), i::test, 1);
            }
            if (recipe instanceof FusionShrineRecipe fusion && fusion.getFluid().getStacks().length > 0) {
                fluids.add(fusion.getFluid().getStacks()[0].getFluid());
            }
        }
        Map<String, List<ItemStack>> out = new LinkedHashMap<>();
        List<ItemStack> buckets = new ArrayList<>();
        for (Fluid fluid : fluids) if (fluid.getBucket() != Items.AIR) buckets.add(new ItemStack(fluid.getBucket()));
        buckets.add(new ItemStack(Items.BUCKET));
        out.put("fluids", buckets);
        groups.forEach((name, items) -> {
            List<ItemStack> stacks = new ArrayList<>();
            items.values().stream().sorted(Comparator.comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()))
                    .forEach(total -> {
                        for (int left = total.getCount(); left > 0; left -= total.getMaxStackSize()) {
                            stacks.add(total.copyWithCount(Math.min(left, total.getMaxStackSize())));
                        }
                    });
            out.put(name, stacks);
        });
        return out;
    }

    static List<RecipeHolder<?>> ours(MinecraftServer server) {
        List<RecipeHolder<?>> out = new ArrayList<>(server.getRecipeManager().getRecipes());
        out.removeIf(r -> !r.id().getNamespace().equals(NS));
        out.sort(Comparator.comparing((RecipeHolder<?> r) -> r.id().toString()));
        return out;
    }

    /** Somma {@code count} del primo oggetto che soddisfa l'ingrediente (un tag: il primo; un libro: quello giusto). */
    private static void add(MinecraftServer server, Map<String, ItemStack> group, List<ItemStack> candidates,
                            java.util.function.Predicate<ItemStack> matches, int count) {
        if (candidates.isEmpty()) return;
        ItemStack pick = candidates.getFirst().copyWithCount(count);
        if (!matches.test(pick)) pick = book(server, matches, count, pick);
        String key = BuiltInRegistries.ITEM.getKey(pick.getItem()) + " " + pick.getComponentsPatch();
        ItemStack total = group.get(key);
        if (total == null) group.put(key, pick);
        else total.grow(count);
    }

    /** Ingredienti che chiedono un incantesimo preciso (libri di Inexorable, Feather Falling V): si cerca il libro adatto. */
    private static ItemStack book(MinecraftServer server, java.util.function.Predicate<ItemStack> matches, int count, ItemStack fallback) {
        for (Holder.Reference<Enchantment> e : server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList()) {
            for (int lvl = 1; lvl <= 13; lvl++) {
                ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, lvl)).copyWithCount(count);
                if (matches.test(book)) return book;
            }
        }
        return fallback;
    }

    /** Un pezzo di ogni nostro oggetto, com'è nel creativo (incantesimi di base), per tier. */
    static Map<String, List<ItemStack>> crafted(MinecraftServer server) {
        Map<String, List<ItemStack>> groups = new LinkedHashMap<>();
        for (String g : List.of("t6", "t7", "t8", "t9", "other")) groups.put(g, new ArrayList<>());
        BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(NS))
                .sorted(Comparator.comparing(ResourceLocation::getPath)).forEach(id -> {
                    Item item = BuiltInRegistries.ITEM.get(id);
                    ItemStack stack = new ItemStack(item);
                    if (item instanceof Preenchanted preenchanted) {
                        stack.set(DataComponents.ENCHANTMENTS, Preenchanted.buildDefaultEnchantments(server.registryAccess(), preenchanted));
                    }
                    String path = id.getPath();
                    groups.get(path.startsWith("trichromatic_") ? "t6" : path.startsWith("umbral_") ? "t7"
                            : path.startsWith("argent_") ? "t8" : path.startsWith("prismatic_") ? "t9" : "other").add(stack);
                });
        groups.values().removeIf(List::isEmpty);
        return groups;
    }

    /** I gruppi a pezzi da 27, uno per cassa. */
    private static List<Chest> split(Map<String, List<ItemStack>> groups, String kind) {
        List<Chest> out = new ArrayList<>();
        groups.forEach((name, items) -> {
            String group = name.matches("t[0-9]") ? name.toUpperCase(Locale.ROOT)
                    : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
            int parts = (items.size() + 26) / 27;
            for (int i = 0; i < parts; i++) {
                out.add(new Chest(group, name.equals("fluids") ? "Buckets" : kind, i + 1, parts,
                        items.subList(i * 27, Math.min(items.size(), (i + 1) * 27))));
            }
        });
        return out;
    }

    /**
     * Una fila di casse da {@code first} verso sud, rivolte verso {@code facing} (il corridoio): dietro un muro bianco,
     * davanti a ogni cassa il cartello, sopra la cornice con un oggetto del contenuto.
     */
    private static void chests(ServerLevel level, BlockPos first, Direction facing, List<Chest> list) {
        for (int z = -1; z <= 2 * list.size() - 1; z++) {
            BlockPos wall = first.relative(facing.getOpposite()).south(z);
            level.setBlock(wall, Blocks.WHITE_CONCRETE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(wall.above(), Blocks.WHITE_CONCRETE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int n = 0; n < list.size(); n++) {
            Chest content = list.get(n);
            BlockPos pos = first.south(2 * n);
            level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), Block.UPDATE_ALL);
            String part = content.parts() > 1 ? content.part() + " of " + content.parts() : "";
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                ItemStack label = new ItemStack(Items.CHEST);
                label.set(DataComponents.CUSTOM_NAME, Component.literal(content.group() + " — "
                        + content.kind().toLowerCase(Locale.ROOT) + (part.isEmpty() ? "" : " (" + part + ")")));
                chest.applyComponentsFromItemStack(label);
                for (int slot = 0; slot < content.items().size(); slot++) chest.setItem(slot, content.items().get(slot).copy());
                chest.setChanged();
            }
            BlockPos signPos = pos.relative(facing);
            level.setBlock(signPos, Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), Block.UPDATE_ALL);
            if (level.getBlockEntity(signPos) instanceof SignBlockEntity sign) {
                sign.updateText(text -> text
                        .setMessage(0, Component.literal(content.group()).withStyle(ChatFormatting.BOLD))
                        .setMessage(1, Component.literal(content.kind()).withStyle(ChatFormatting.BOLD))
                        .setMessage(2, Component.literal(part))
                        .setHasGlowingText(true), true); // col contorno chiaro si legge anche da qualche blocco
                sign.setWaxed(true);
            }
            ItemFrame frame = new ItemFrame(level, pos.above(), facing);
            frame.setItem(representative(content).copyWithCount(1), false);
            frame.setInvulnerable(true);
            level.addFreshEntity(frame);
        }
    }

    /** L'oggetto in cornice: per gli ingredienti un lingotto, per gli oggetti pronti la spada del tier; se non c'è, il primo. */
    private static ItemStack representative(Chest chest) {
        return chest.items().stream().filter(s -> {
            String path = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
            return chest.kind().equals("Crafted") ? path.endsWith("_sword") : path.endsWith("_ingot");
        }).findFirst().orElse(chest.items().getFirst());
    }
}
