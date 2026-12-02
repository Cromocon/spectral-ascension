package cromocon.spectralascension.gametest;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.registry.SABlocks;
import de.dafuqs.spectrum.entity.entity.FloatBlockEntity;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static cromocon.spectralascension.gametest.SATestUtil.finish;

/**
 * I blocchi di gemme di Stratine e Paltaeria si comportano come i floatblock di Spectrum (FloatBlock +
 * FloatBlockEntity): cadono / salgono come entità, l'oggetto porta spectrum:gravitable con gli stessi valori, e lo
 * scontro Paltaeria+Stratine dà l'Hoverblock (FloatBlockEntityMixin).
 */
@GameTestHolder(SpectralAscension.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SAFloatBlockTests {
    private static final String EMPTY = "empty";

    private SAFloatBlockTests() {
    }

    private static FloatBlockEntity floating(GameTestHelper helper, BlockPos rel) {
        var list = helper.getLevel().getEntitiesOfClass(FloatBlockEntity.class, new AABB(helper.absolutePos(rel)).inflate(0.6));
        return list.isEmpty() ? null : list.getFirst();
    }

    /** Piazzati senza appoggio (sotto per lo stratine, sopra per il paltaeria) diventano entità e si muovono nel verso giusto. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void gem_blocks_float_like_spectrum(GameTestHelper helper) {
        // x: stratine nostro, stratine Spectrum, paltaeria nostro, paltaeria Spectrum; stessa quota di partenza
        Block[] blocks = {SABlocks.STRATINE_GEM_BLOCK.get(), SpectrumBlocks.STRATINE_FLOATBLOCK.get(),
                SABlocks.PALTAERIA_GEM_BLOCK.get(), SpectrumBlocks.PALTAERIA_FLOATBLOCK.get()};
        for (int i = 0; i < 4; i++) helper.setBlock(new BlockPos(i * 2, 4, 3), blocks[i]);
        helper.runAfterDelay(15, () -> {
            List<String> problems = new ArrayList<>(), report = new ArrayList<>();
            double[] y0 = new double[4];
            for (int i = 0; i < 4; i++) {
                BlockPos rel = new BlockPos(i * 2, 4, 3);
                if (!helper.getBlockState(rel).isAir()) problems.add(blocks[i] + ": il blocco è rimasto al suo posto");
                FloatBlockEntity e = floating(helper, rel);
                if (e == null) {
                    problems.add(blocks[i] + ": nessuna FloatBlockEntity");
                    continue;
                }
                if (e.getBlockState().getBlock() != blocks[i]) problems.add(blocks[i] + ": l'entità porta " + e.getBlockState().getBlock());
                y0[i] = e.getY();
            }
            helper.runAfterDelay(10, () -> {
                for (int i = 0; i < 4; i++) {
                    FloatBlockEntity e = floating(helper, new BlockPos(i * 2, 4, 3));
                    if (e == null) {
                        // un'entità che ha già toccato terra (o il soffitto) non è un errore per sé, ma qui il vuoto è grande
                        problems.add(blocks[i] + ": entità sparita prima del tempo");
                        continue;
                    }
                    double dy = e.getY() - y0[i];
                    boolean up = i >= 2;
                    report.add(blocks[i] + ": dy " + dy);
                    if (up ? dy <= 0 : dy >= 0) problems.add(blocks[i] + ": si muove nel verso sbagliato (dy " + dy + ")");
                    e.discard();
                }
                finish(helper, "floatblock", problems, report);
            });
        });
    }

    /** Oggetto in inventario: spectrum:gravitable come quello dei floatblock (e fireResistant per lo stratine). */
    @GameTest(template = EMPTY)
    public static void gem_blocks_gravitable_item(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        Block[][] pairs = {{SABlocks.STRATINE_GEM_BLOCK.get(), SpectrumBlocks.STRATINE_FLOATBLOCK.get()},
                {SABlocks.PALTAERIA_GEM_BLOCK.get(), SpectrumBlocks.PALTAERIA_FLOATBLOCK.get()}};
        for (Block[] p : pairs) {
            ItemStack ours = new ItemStack(p[0]), theirs = new ItemStack(p[1]);
            Float a = ours.get(SpectrumDataComponentTypes.GRAVITABLE.get()), b = theirs.get(SpectrumDataComponentTypes.GRAVITABLE.get());
            report.add(p[0] + ": gravitable " + a + " (Spectrum " + b + "), fireResistant " + ours.getItem().components().has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT)
                    + " (Spectrum " + theirs.getItem().components().has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT) + ")");
            if (a == null || !a.equals(b)) problems.add(p[0] + ": gravitable " + a + " invece di " + b);
            if (ours.getItem().components().has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT)
                    != theirs.getItem().components().has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT)) problems.add(p[0] + ": fireResistant diverso");
        }
        finish(helper, "floatblock, oggetto", problems, report);
    }

    /** Hoverblock: ogni combinazione nostro/Spectrum di Paltaeria+Stratine, e non Paltaeria+Paltaeria. */
    @GameTest(template = EMPTY)
    public static void gem_blocks_hoverblock_collision(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        Block[] strat = {SABlocks.STRATINE_GEM_BLOCK.get(), SpectrumBlocks.STRATINE_FLOATBLOCK.get()};
        Block[] palt = {SABlocks.PALTAERIA_GEM_BLOCK.get(), SpectrumBlocks.PALTAERIA_FLOATBLOCK.get()};
        BlockPos at = helper.absolutePos(new BlockPos(3, 4, 3));
        for (Block s : strat) for (Block p : palt) {
            var a = new FloatBlockEntity(helper.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, s.defaultBlockState());
            var b = new FloatBlockEntity(helper.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, p.defaultBlockState());
            if (!a.isPaltaeriaStratineCollision(b) || !b.isPaltaeriaStratineCollision(a)) problems.add(s + " + " + p + ": non è uno scontro");
            helper.getLevel().addFreshEntity(a);
            helper.getLevel().addFreshEntity(b);
            a.moveEntities(); // è lui che cerca gli scontri (lo chiama move() a ogni spostamento)
            long hover = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3),
                    i -> i.getItem().is(SpectrumBlocks.HOVER_BLOCK.asItem())).size();
            report.add(s + " + " + p + ": " + hover + " hoverblock");
            if (hover != 1) problems.add(s + " + " + p + ": " + hover + " hoverblock invece di 1");
            a.discard();
            b.discard();
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3)).forEach(ItemEntity::discard);
        }
        var x = new FloatBlockEntity(helper.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, palt[0].defaultBlockState());
        var y = new FloatBlockEntity(helper.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, palt[1].defaultBlockState());
        if (x.isPaltaeriaStratineCollision(y)) problems.add("Paltaeria + Paltaeria non deve scontrarsi");
        if (x.isPaltaeriaStratineCollision(new FloatBlockEntity(helper.getLevel(), 0, 0, 0, Blocks.SAND.defaultBlockState()))) problems.add("Paltaeria + sabbia non deve scontrarsi");
        finish(helper, "floatblock, hoverblock", problems, report);
    }
}
