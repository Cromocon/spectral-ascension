package cromocon.spectralascension.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Ogni payload di rete scritto e riletto con il suo StreamCodec torna identico, e il buffer è letto per intero. */
class PayloadRoundTripTest {
    private static <T> void roundTrip(StreamCodec<ByteBuf, T> codec, T payload) {
        ByteBuf buf = Unpooled.buffer();
        try {
            codec.encode(buf, payload);
            assertEquals(payload, codec.decode(buf));
            assertFalse(buf.isReadable(), "byte rimasti dopo la lettura di " + payload);
        } finally {
            buf.release();
        }
    }

    @Test
    void bidentMode() {
        for (int mode : new int[]{0, 1, 2, 127, 128, 100_000}) roundTrip(BidentModePayload.STREAM_CODEC, new BidentModePayload(mode));
    }

    @Test
    void prismaticTrail() {
        for (int id : new int[]{0, 1, 300, Integer.MAX_VALUE}) roundTrip(PrismaticTrailPayload.STREAM_CODEC, new PrismaticTrailPayload(id));
    }

    @Test
    void workstaffOption() {
        for (int i : new int[]{0, 1, 4, 200}) roundTrip(WorkstaffOptionPayload.STREAM_CODEC, new WorkstaffOptionPayload(i));
    }

    @Test
    void projectileVelocity() {
        roundTrip(ProjectileVelocityPayload.STREAM_CODEC, new ProjectileVelocityPayload(42, 0.0, -5.0, 12.345678901234));
        roundTrip(ProjectileVelocityPayload.STREAM_CODEC, new ProjectileVelocityPayload(7, -3.9000000001, 4.5, Double.MIN_VALUE));
    }
}
