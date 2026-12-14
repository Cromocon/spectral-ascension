package cromocon.spectralascension.dev;

import com.klikli_dev.modonomicon.api.multiblock.Multiblock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;

/** Costruzione delle strutture di Spectrum dai suoi multiblocchi Modonomicon (scenari e {@code /sa_setup}). */
final class Structures {
    private Structures() {
    }

    /**
     * Come Multiblock.place di Modonomicon, ma prima (con {@code clear}) svuota l'ingombro (place salta le posizioni
     * occupate, per esempio il terreno) e piazza dal basso in alto. Per i caratteri a tag piazza il blocco "display"
     * del JSON del multiblock.
     */
    static int placeMultiblock(ServerLevel level, Multiblock mb, BlockPos center, Rotation rot, boolean clear) {
        mb.setLevel(level);
        var results = new ArrayList<>(mb.simulate(level, center, rot, false, false).getSecond());
        results.sort(Comparator.comparingInt(r -> r.getWorldPosition().getY()));
        if (clear && !results.isEmpty()) {
            BlockPos min = results.get(0).getWorldPosition(), max = min;
            for (var r : results) {
                min = BlockPos.min(min, r.getWorldPosition());
                max = BlockPos.max(max, r.getWorldPosition());
            }
            for (BlockPos p : BlockPos.betweenClosed(min, max)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockPos lo = center, hi = center;
        for (var r : results) {
            lo = BlockPos.min(lo, r.getWorldPosition());
            hi = BlockPos.max(hi, r.getWorldPosition());
        }
        int n = 0;
        long time = level.getGameTime();
        for (var r : results) {
            BlockState st = r.getStateMatcher().getDisplayedState(time).rotate(rot);
            if (st.isAir()) continue;
            level.setBlock(r.getWorldPosition(), st, Block.UPDATE_ALL);
            n++;
        }
        // oggetti caduti durante la costruzione (blocchi che si staccano mentre i vicini cambiano)
        level.getEntitiesOfClass(ItemEntity.class, new AABB(Vec3.atLowerCornerOf(lo), Vec3.atLowerCornerOf(hi).add(1, 1, 1)).inflate(2))
                .forEach(Entity::discard);
        return n;
    }
}
