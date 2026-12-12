package net.lal.backrooms.clock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Dusk and dawn: street lamps light at 19:00 and go out at 06:00; public buildings lock their doors for the night (iron doors, which residents cannot open). */
public final class ClockNight {
    private static final String[] LOCKING = {"shop", "school", "postoffice", "library", "townhall"};
    /** Test/anomaly hook: 1 forces the lamps on, 0 forces them off, -1 follows the clock. */
    public static volatile int lampOverride = -1;
    /** The anomaly 'streetlights in daylight': until this game time the lamps burn whatever the hour. */
    public static volatile long anomalyLampsUntil = 0;

    private ClockNight() {}

    public static boolean night(ServerLevel L) {
        float h = ClockSchedule.hour(L);
        return h >= 19f || h < 6f;
    }

    public static void tick(ServerLevel L) {
        if (L.getGameTime() % 100 != 7) return;
        boolean night = night(L), lamps = lampOverride < 0 ? (night || L.getGameTime() < anomalyLampsUntil) : lampOverride == 1;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            int px = p.getBlockX(), pz = p.getBlockZ(), y = Suburb.GROUND + 7;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int x = px - 48; x <= px + 48; x++)
                for (int z = pz - 48; z <= pz + 48; z++) {
                    m.set(x, y, z);
                    if (!L.hasChunkAt(m)) continue;
                    BlockState s = L.getBlockState(m);
                    if (s.is(ClockBlocks.STREET_LAMP) && s.getValue(ClockBlocks.Lamp.LIT) != lamps) L.setBlock(m, s.setValue(ClockBlocks.Lamp.LIT, lamps), 3);
                }
            SuburbData d = SuburbData.get(L);
            for (String k : LOCKING)
                for (SuburbData.Point pt : d.near(k, p.blockPosition(), 60)) {
                    for (int dx = 0; dx <= 1; dx++) {                    // a double door: both leaves
                        BlockPos low = pt.pos().offset(dx, 0, -2);       // centre buildings face north: the door is two blocks in front of the point
                        BlockState cur = L.getBlockState(low);
                        if (!(cur.getBlock() instanceof DoorBlock)) continue;
                        boolean iron = cur.is(Blocks.IRON_DOOR);
                        if (night == iron) continue;
                        BlockState nw = (night ? Blocks.IRON_DOOR : Blocks.SPRUCE_DOOR).defaultBlockState().setValue(DoorBlock.FACING, cur.getValue(DoorBlock.FACING)).setValue(DoorBlock.HINGE, cur.getValue(DoorBlock.HINGE));
                        L.setBlock(low, nw.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
                        L.setBlock(low.above(), nw.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
                    }
                }
        }
    }
}
