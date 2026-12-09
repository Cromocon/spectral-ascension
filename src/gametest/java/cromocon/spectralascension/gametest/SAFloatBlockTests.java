package cromocon.spectralascension.gametest;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.registry.SABlocks;
import de.dafuqs.spectrum.entity.entity.FloatBlockEntity;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static cromocon.spectralascension.gametest.SATestUtil.finish;
import static cromocon.spectralascension.gametest.SATestUtil.mockPlayer;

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

    private static final TicketType<ChunkPos> TICKET = TicketType.create("spectral_ascension_gametest", Comparator.comparingLong(ChunkPos::toLong), 300);
    private static final int[] SLOT_Y = {22, 20, 5, 3};

    /**
     * Gli slot stanno tutti nella colonna della struttura (x 0, z 0), a quote diverse: stratine in alto, che cadono, e
     * paltaeria in basso, che salgono, quindi si allontanano subito e non si scontrano (scontro = Hoverblock, l'entità
     * sparisce). Prima erano in riga (x 0-6): con i test vicini a 6 blocchi in x, lo slot 3 di un test era lo slot 0 del
     * successivo (un paltaeria di uno si scontrava con lo stratine dell'altro, o la ricerca trovava l'entità sbagliata), e
     * a cavallo di un confine di chunk le entità non tickano (il GameTest forza solo il chunk della struttura 1x1x1).
     * Nella colonna della struttura nessuno dei due può succedere. La causa che restava, il ticket del chunk tolto da un
     * altro test, è in floatCheck.
     */
    private static BlockPos slot(int i) {
        return new BlockPos(0, SLOT_Y[i], 0);
    }

    /**
     * L'entità di {@code rel} che porta proprio {@code block}, la più vicina allo slot (null se non c'è). Si cerca per blocco
     * e non "la prima entità vicina": nel test ogni slot ha un blocco diverso, e a coordinate di test enormi (il server dei
     * GameTest piazza i test fino a +-15 milioni di blocchi) una vicina poteva finire nel box dello slot accanto.
     */
    private static FloatBlockEntity floating(GameTestHelper helper, BlockPos rel, Block block) {
        BlockPos abs = helper.absolutePos(rel);
        return helper.getLevel().getEntitiesOfClass(FloatBlockEntity.class, new AABB(abs).inflate(1.2, 1.5, 1.2),
                        e -> e.getBlockState().getBlock() == block).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(abs.getX() + .5, abs.getY() + .5, abs.getZ() + .5)))
                .orElse(null);
    }

    /** Descrive dove sono le FloatBlockEntity vicine allo slot (per il messaggio d'errore quando quella giusta manca). */
    private static String nearby(GameTestHelper helper, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        var all = helper.getLevel().getEntitiesOfClass(FloatBlockEntity.class, new AABB(abs).inflate(4, 4, 4));
        if (all.isEmpty()) {
            // diagnostica: dov'è finita? (chunk che non tickano, entità rimosse da un altro test, o altrove nel mondo)
            long anywhere = 0;
            for (var e : helper.getLevel().getAllEntities()) if (e instanceof FloatBlockEntity) anywhere++;
            return "nessuna FloatBlockEntity nei dintorni (slot a " + abs.toShortString() + "; nel mondo " + anywhere + ", chunk dello slot tick "
                    + helper.getLevel().isPositionEntityTicking(abs) + ")";
        }
        StringBuilder sb = new StringBuilder("slot a " + abs.toShortString() + ", entità vicine:");
        for (var e : all) sb.append(' ').append(e.getBlockState().getBlock()).append(" a ").append(e.position());
        return sb.toString();
    }

    /** Piazzati senza appoggio (sotto per lo stratine, sopra per il paltaeria) diventano entità e si muovono nel verso giusto. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void gem_blocks_float_like_spectrum(GameTestHelper helper) {
        floatCheck(helper);
    }

    private static void floatCheck(GameTestHelper helper) {
        // Il chunk di un test appena piazzato, lontano da tutto, è "freddo": per qualche tick non tickano né i blocchi (il
        // blocco non diventa entità) né le entità (restano ferme, dy 0). Si parte solo quando tickano le entità.
        // Il chunk della colonna ha un ticket tutto nostro (raggio 2 = livello 31, entità che tickano): quello del GameTest
        // lo toglie il primo test che finisce nello stesso chunk (i test stanno a 6 x 7 blocchi, due o tre per chunk, e i lotti
        // partono tutti insieme), e le entità restano ferme (tickCount 0, dy 0) a metà del nostro.
        ChunkPos chunk = new ChunkPos(helper.absolutePos(slot(0)));
        helper.getLevel().getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk);
        SATestUtil.whenReady(helper, () -> helper.getLevel().isPositionEntityTicking(helper.absolutePos(slot(0))), () -> floatRun(helper,
                () -> helper.getLevel().getChunkSource().removeRegionTicket(TICKET, chunk, 2, chunk)));
    }

    private static void floatRun(GameTestHelper helper, Runnable release) {
        // slot 0-3: stratine nostro, stratine Spectrum, paltaeria nostro, paltaeria Spectrum
        Block[] blocks = {SABlocks.STRATINE_GEM_BLOCK.get(), SpectrumBlocks.STRATINE_FLOATBLOCK.get(),
                SABlocks.PALTAERIA_GEM_BLOCK.get(), SpectrumBlocks.PALTAERIA_FLOATBLOCK.get()};
        for (int i = 0; i < 4; i++) helper.setBlock(slot(i), blocks[i]);
        helper.runAfterDelay(15, () -> {
          try {
            List<String> problems = new ArrayList<>(), report = new ArrayList<>();
            FloatBlockEntity[] found = new FloatBlockEntity[4];
            double[] y0 = new double[4];
            for (int i = 0; i < 4; i++) {
                BlockPos rel = slot(i);
                if (!helper.getBlockState(rel).isAir()) problems.add(blocks[i] + ": il blocco è rimasto al suo posto");
                found[i] = floating(helper, rel, blocks[i]);
                if (found[i] == null) {
                    problems.add(blocks[i] + ": nessuna FloatBlockEntity che porti questo blocco (" + nearby(helper, rel) + ")");
                    continue;
                }
                y0[i] = found[i].getY();
            }
            helper.runAfterDelay(10, () -> {
              try {
                for (int i = 0; i < 4; i++) {
                    if (found[i] == null) continue; // già segnalato sopra
                    FloatBlockEntity e = found[i];
                    if (e.isRemoved()) {
                        // un'entità che ha già toccato terra (o il soffitto) non è un errore per sé, ma qui il vuoto è grande
                        problems.add(blocks[i] + ": entità sparita prima del tempo");
                        continue;
                    }
                    double dy = e.getY() - y0[i];
                    boolean up = i >= 2;
                    report.add(blocks[i] + ": dy " + dy);
                    if (up ? dy <= 0 : dy >= 0) problems.add(blocks[i] + ": si muove nel verso sbagliato (dy " + dy + ", " + e.position() + ", tickCount " + e.tickCount
                            + ", chunk con entità che tickano " + helper.getLevel().isPositionEntityTicking(e.blockPosition()) + ", velocità " + e.getDeltaMovement() + ")");
                    e.discard();
                }
                for (int i = 0; i < 4; i++) if (found[i] != null) found[i].discard();
                finish(helper, "floatblock", problems, report);
              } finally {
                release.run(); // su ogni percorso, anche se il corpo lancia
              }
            });
          } catch (Throwable t) {
              release.run(); // il corpo esterno ha lanciato prima di programmare il rilascio interno
              throw t;
          }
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
        BlockPos at = SATestUtil.inOriginChunk(helper, 4); // nel chunk caldo dell'origine: le FloatBlockEntity si vedono sempre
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

    /**
     * Fa scontrare i due blocchi e dice se "The Scenic Route" è andato a un giocatore vicino e a uno lontano (oltre 16
     * blocchi, ma nella stessa colonna di chunk: i giocatori finti non sono nella lista dei giocatori, ce li mettiamo).
     */
    private static boolean[] scenicRoute(GameTestHelper helper, Block s, Block p) {
        var level = helper.getLevel();
        var advancement = level.getServer().getAdvancements().get(SpectralAscension.id("hidden/the_scenic_route"));
        helper.assertTrue(advancement != null, "advancement mancante: hidden/the_scenic_route");
        BlockPos at = SATestUtil.inOriginChunk(helper, 4); // nel chunk caldo dell'origine: le FloatBlockEntity si vedono sempre
        ServerPlayer near = mockPlayer(helper), far = mockPlayer(helper);
        near.moveTo(at.getX() + 2.5, at.getY(), at.getZ() + .5);
        far.moveTo(at.getX() + .5, at.getY() + 20, at.getZ() + .5);
        level.addNewPlayer(near);
        level.addNewPlayer(far);
        var a = new FloatBlockEntity(level, at.getX() + .5, at.getY(), at.getZ() + .5, s.defaultBlockState());
        var b = new FloatBlockEntity(level, at.getX() + .5, at.getY(), at.getZ() + .5, p.defaultBlockState());
        level.addFreshEntity(a);
        level.addFreshEntity(b);
        try {
            a.moveEntities();
            return new boolean[]{near.getAdvancements().getOrStartProgress(advancement).isDone(),
                    far.getAdvancements().getOrStartProgress(advancement).isDone()};
        } finally {
            a.discard();
            b.discard();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3)).forEach(ItemEntity::discard);
            level.removePlayerImmediately(near, Entity.RemovalReason.DISCARDED);
            level.removePlayerImmediately(far, Entity.RemovalReason.DISCARDED);
        }
    }

    /** The Scenic Route: con almeno un nostro blocco di gemme lo ha il giocatore vicino (entro 16 blocchi), non quello lontano. */
    @GameTest(template = EMPTY)
    public static void gem_blocks_scenic_route_awarded(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        Block[][] pairs = {{SABlocks.STRATINE_GEM_BLOCK.get(), SABlocks.PALTAERIA_GEM_BLOCK.get()},
                {SABlocks.STRATINE_GEM_BLOCK.get(), SpectrumBlocks.PALTAERIA_FLOATBLOCK.get()},
                {SpectrumBlocks.STRATINE_FLOATBLOCK.get(), SABlocks.PALTAERIA_GEM_BLOCK.get()}};
        for (Block[] pair : pairs) {
            boolean[] got = scenicRoute(helper, pair[0], pair[1]);
            report.add(pair[0] + " + " + pair[1] + ": vicino " + got[0] + ", lontano " + got[1]);
            if (!got[0]) problems.add(pair[0] + " + " + pair[1] + ": advancement non dato al giocatore vicino");
            if (got[1]) problems.add(pair[0] + " + " + pair[1] + ": advancement dato al giocatore lontano");
        }
        finish(helper, "floatblock, scenic route", problems, report);
    }

    /** Due floatblock di Spectrum fanno l'Hoverblock come sempre, ma non danno "The Scenic Route". */
    @GameTest(template = EMPTY)
    public static void spectrum_floatblocks_no_scenic_route(GameTestHelper helper) {
        boolean[] got = scenicRoute(helper, SpectrumBlocks.STRATINE_FLOATBLOCK.get(), SpectrumBlocks.PALTAERIA_FLOATBLOCK.get());
        List<String> problems = new ArrayList<>();
        if (got[0]) problems.add("advancement dato con due floatblock di Spectrum");
        finish(helper, "floatblock, niente scenic route", problems, List.of("vicino " + got[0]));
    }
}
