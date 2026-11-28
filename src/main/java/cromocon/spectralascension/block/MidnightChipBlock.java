package cromocon.spectralascension.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * Blocco di Midnight Chip: «assorbe la luce» solo come effetto (decisione dell'utente 2026-11-28, niente mixin sul
 * motore della luce). La luce la blocca già da cubo pieno opaco, come ogni blocco solido; qui solo particelle client:
 * a ogni animateTick (il gioco lo chiama di rado e a caso, come per le torce) un granello di polvere viola-nera nasce
 * poco fuori da una faccia libera e scivola verso il blocco (la polvere riduce la velocità data a un decimo).
 */
public class MidnightChipBlock extends Block {
    /** Il viola più scuro del Midnight Chip (49, 33, 71), un po' più cupo. */
    private static final DustParticleOptions DARK_DUST = new DustParticleOptions(new Vector3f(0.13f, 0.09f, 0.2f), 0.8f);

    public MidnightChipBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction face = Direction.getRandom(random);
        if (level.getBlockState(pos.relative(face)).isSolidRender(level, pos.relative(face))) {
            return;
        }
        double out = 0.5 + 0.25 + random.nextDouble() * 0.35;  // da 0,25 a 0,6 blocchi fuori dalla faccia
        double x = pos.getX() + 0.5 + face.getStepX() * out + (face.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
        double y = pos.getY() + 0.5 + face.getStepY() * out + (face.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
        double z = pos.getZ() + 0.5 + face.getStepZ() * out + (face.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
        double v = -0.3;  // verso il blocco (diventa 0,03 blocchi/tick)
        level.addParticle(DARK_DUST, x, y, z, face.getStepX() * v, face.getStepY() * v, face.getStepZ() * v);
    }
}
