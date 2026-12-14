package cromocon.spectralascension.dev;

import com.klikli_dev.modonomicon.api.ModonomiconAPI;
import com.klikli_dev.modonomicon.api.multiblock.Multiblock;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.dafuqs.spectrum.api.block.PlayerOwned;
import de.dafuqs.spectrum.api.ink.color.InkColor;
import de.dafuqs.spectrum.api.ink.color.InkColors;
import de.dafuqs.spectrum.api.ink.storage.InkStorageBlockEntity;
import de.dafuqs.spectrum.api.recipe.IngredientStack;
import de.dafuqs.spectrum.recipe.GatedStackSpectrumRecipe;
import de.dafuqs.spectrum.recipe.fusion_shrine.FusionShrineRecipe;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.EnchantedBookItem;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Comando SERVER di sviluppo (permesso 2): {@code /sa_setup} prepara un banco di prova in un mondo nuovo, a nord del
 * giocatore e al suo stesso piano (l'area viene svuotata): il Pedestal Moonstone con la struttura completa, la Fusion
 * Shrine con la sua, 16 Color Picker pieni di un Ink ciascuno con sopra la lana dello stesso colore e, a sud, delle
 * casse con gli ingredienti per un craft di ogni ricetta della mod (lette dal gioco) e un secchio per ogni fluido.
 */
final class SetupCommand {
    private static final String NS = "spectral_ascension";

    /** Un Ink e la lana che lo indica, nell'ordine chiesto (quello di Spectrum). */
    record Ink(InkColor color, Block wool) {
    }

    static final List<Ink> INKS = List.of(
            new Ink(InkColors.CYAN, Blocks.CYAN_WOOL), new Ink(InkColors.LIGHT_BLUE, Blocks.LIGHT_BLUE_WOOL),
            new Ink(InkColors.BLUE, Blocks.BLUE_WOOL), new Ink(InkColors.PURPLE, Blocks.PURPLE_WOOL),
            new Ink(InkColors.MAGENTA, Blocks.MAGENTA_WOOL), new Ink(InkColors.PINK, Blocks.PINK_WOOL),
            new Ink(InkColors.RED, Blocks.RED_WOOL), new Ink(InkColors.ORANGE, Blocks.ORANGE_WOOL),
            new Ink(InkColors.YELLOW, Blocks.YELLOW_WOOL), new Ink(InkColors.LIME, Blocks.LIME_WOOL),
            new Ink(InkColors.GREEN, Blocks.GREEN_WOOL), new Ink(InkColors.BROWN, Blocks.BROWN_WOOL),
            new Ink(InkColors.BLACK, Blocks.BLACK_WOOL), new Ink(InkColors.GRAY, Blocks.GRAY_WOOL),
            new Ink(InkColors.LIGHT_GRAY, Blocks.LIGHT_GRAY_WOOL), new Ink(InkColors.WHITE, Blocks.WHITE_WOOL));

    private SetupCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("sa_setup").requires(s -> s.hasPermission(2)).executes(SetupCommand::run));
    }

    private static int run(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos p = player.blockPosition();
        Multiblock pedestal = ModonomiconAPI.get().getMultiblock(net.minecraft.resources.ResourceLocation.parse("spectrum:pedestal_complex"));
        Multiblock shrine = ModonomiconAPI.get().getMultiblock(net.minecraft.resources.ResourceLocation.parse("spectrum:fusion_shrine"));
        if (pedestal == null || shrine == null) {
            c.getSource().sendFailure(Component.literal("sa_setup: multiblocchi di Spectrum non trovati"));
            return 0;
        }
        clear(level, p);

        BlockPos pedestalPos = p.offset(-9, 0, -15), shrinePos = p.offset(5, 0, -15);
        boolean pedestalOk = build(level, player, pedestal, pedestalPos, SpectrumBlocks.PEDESTAL_MOONSTONE.get());
        boolean shrineOk = build(level, player, shrine, shrinePos, SpectrumBlocks.FUSION_SHRINE_BASALT.get());
        pickers(level, p);
        int chests = chests(c.getSource().getServer(), level, p);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(p.offset(-20, -3, -26).getCenter(), p.offset(16, 14, 12).getCenter()))
                .forEach(Entity::discard);

        c.getSource().sendSuccess(() -> Component.literal("sa_setup: Pedestal " + (pedestalOk ? "completo" : "INCOMPLETO")
                + " a " + pedestalPos.toShortString() + ", Fusion Shrine " + (shrineOk ? "completa" : "INCOMPLETA") + " a "
                + shrinePos.toShortString() + ", 16 Color Picker a nord, " + chests + " casse a sud. Per craftare: /sa_unlock t9."), false);
        return pedestalOk && shrineOk ? 1 : 0;
    }

    /** Aria sopra un pavimento di pietra liscia nel rettangolo del banco di prova. */
    private static void clear(ServerLevel level, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-16, -1, -22), p.offset(11, 12, 8))) {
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
            level.setBlock(pos.above(), INKS.get(i).wool().defaultBlockState(), Block.UPDATE_ALL);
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
        out.put("fluidi", buckets);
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

    /** Casse in file da 9 a sud del giocatore, col gruppo nel nome; tornano le casse piazzate. */
    private static int chests(MinecraftServer server, ServerLevel level, BlockPos p) {
        int n = 0;
        for (var group : contents(server).entrySet()) {
            List<ItemStack> items = group.getValue();
            for (int from = 0, part = 1; from < items.size(); from += 27, part++, n++) {
                BlockPos pos = p.offset(-8 + (n % 9) * 2, 0, 3 + (n / 9) * 2);
                level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                    ItemStack label = new ItemStack(Items.CHEST);
                    label.set(DataComponents.CUSTOM_NAME, Component.literal("SA " + group.getKey() + (items.size() > 27 ? " " + part : "")));
                    chest.applyComponentsFromItemStack(label);
                    for (int slot = 0; slot < 27 && from + slot < items.size(); slot++) chest.setItem(slot, items.get(from + slot).copy());
                    chest.setChanged();
                }
            }
        }
        return n;
    }
}
