package cromocon.spectralascension.registry;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.block.MidnightChipBlock;
import de.dafuqs.fractal.api.CreativeSubTabEvent;
import de.dafuqs.spectrum.api.item_group.ItemGroupIDs;
import de.dafuqs.spectrum.blocks.FloatBlock;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * I blocchi della mod (2026-11-28): blocchi compatti (9 gemme ↔ 1 blocco) di gemme di Spectrum che non ne hanno uno.
 * Proprietà COPIATE da spectrum:bismuth_block (SpectrumBlocks.gemstoneBlock: strength 1.5, requiresCorrectToolForDrops,
 * SoundType.CHAIN), con la map color della gemma. Piccone (qualsiasi livello): tag minecraft:mineable/pickaxe, nessun
 * needs_*_tool, come il bismuth_block. Dati e ricette: tools/gen_data.py (COMPACT_BLOCKS).
 */
public final class SABlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SpectralAscension.MOD_ID);

    /** Con le particelle scure che «assorbono la luce» (MidnightChipBlock). */
    public static final DeferredBlock<MidnightChipBlock> MIDNIGHT_CHIP_BLOCK = gemBlock("midnight_chip_block", MapColor.COLOR_BLACK, MidnightChipBlock::new);
    /**
     * Come i floatblock di Spectrum (SpectrumBlocks, 1.13.0): FloatBlock con gravity_mod -0,2 (cade) e +0,2 (sale), e
     * l'oggetto con spectrum:gravitable -0,02 / +0,02 (alleggerisce/appesantisce chi lo porta; lo stratine è anche
     * fireResistant). Durezza 4, resistenza 6, suono di metallo come loro (utente 2026-12-02). Lo scontro Paltaeria+Stratine (Hoverblock) è in FloatBlockEntityMixin.
     */
    public static final DeferredBlock<FloatBlock> STRATINE_GEM_BLOCK = gemBlock("stratine_gem_block", MapColor.COLOR_RED,
            p -> new FloatBlock(floatblock(p), -0.2f), () -> new Item.Properties().fireResistant().component(SpectrumDataComponentTypes.GRAVITABLE.get(), -0.02f));
    public static final DeferredBlock<FloatBlock> PALTAERIA_GEM_BLOCK = gemBlock("paltaeria_gem_block", MapColor.COLOR_LIGHT_BLUE,
            p -> new FloatBlock(floatblock(p), 0.2f), () -> new Item.Properties().component(SpectrumDataComponentTypes.GRAVITABLE.get(), 0.02f));

    /** Nell'ordine del creativo (sotto-tab Resources di Spectrum, dove stanno bismuth_block e midnight_chip). */
    public static final List<DeferredBlock<? extends Block>> ALL = List.of(MIDNIGHT_CHIP_BLOCK, STRATINE_GEM_BLOCK, PALTAERIA_GEM_BLOCK);

    private SABlocks() {
    }

    /** Blocco + BlockItem con le proprietà di SpectrumBlocks.gemstoneBlock(color, SoundType.CHAIN) (il bismuth_block). */
    private static <B extends Block> DeferredBlock<B> gemBlock(String id, MapColor color, Function<BlockBehaviour.Properties, B> factory) {
        return gemBlock(id, color, factory, Item.Properties::new);
    }

    /** Proprietà dei floatblock di Spectrum al posto di quelle del bismuth_block (stesso piccone, stessi drop). */
    private static BlockBehaviour.Properties floatblock(BlockBehaviour.Properties p) {
        return p.strength(4.0f, 6.0f).sound(SoundType.METAL).instrument(NoteBlockInstrument.BASEDRUM);
    }

    private static <B extends Block> DeferredBlock<B> gemBlock(String id, MapColor color, Function<BlockBehaviour.Properties, B> factory, Supplier<Item.Properties> item) {
        DeferredBlock<B> block = BLOCKS.registerBlock(id, factory, BlockBehaviour.Properties.of()
                .mapColor(color).sound(SoundType.CHAIN).strength(1.5f).requiresCorrectToolForDrops());
        // Supplier: il componente gravitable di Spectrum non è ancora registrato quando questa classe si carica
        SAItems.ITEMS.register(id, () -> new BlockItem(block.get(), item.get()));
        return block;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    /** Mette i blocchi nella sotto-tab "Resources" del creativo di Spectrum. */
    public static void addToSpectrumSubTabs(CreativeSubTabEvent event) {
        if (event.subGroup().getIdentifier().equals(ItemGroupIDs.SUBTAB_RESOURCES)) {
            ALL.forEach(b -> event.getItemDisplayBuilder().accept(b.get()));
        }
    }
}
