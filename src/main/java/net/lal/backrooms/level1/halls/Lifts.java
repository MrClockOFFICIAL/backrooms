package net.lal.backrooms.level1.halls;

import net.lal.backrooms.offices.OfficeLift;
import net.lal.backrooms.offices.OfficeProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Random;

import static net.lal.backrooms.level1.halls.Halls.LOW;
import static net.lal.backrooms.level1.halls.Halls.TOP;
import static net.lal.backrooms.level1.halls.Halls.floorY;

/**
 * The Halls' lifts, all the way from H to A: a shaft against the west side of a stairwell, by about one cell in six, with the Office Floors' cars in them
 * ({@link OfficeLift}). In Gild, where a hall is two storeys high, one only stops at the floors there are.
 */
public final class Lifts {
    private Lifts() {}

    /** A shaft beside a stairwell whose west wall is {@code wx} and whose first step is {@code sz}; if there's room for it on every floor. */
    static void place(Region g, int wx, int sz) {
        int cx = Math.floorDiv(wx, Halls.CELL), cz = Math.floorDiv(sz, Halls.CELL), xa = wx - 4;
        if (Halls.unit(g.spec.seed(), cx, cz, 520) >= HallsConfig.get().lifts) return;
        boolean tall = false;
        for (int f = LOW; f <= TOP; f++) {
            if (!g.free(xa - 1, sz - 1, wx - 2, sz + 6, f)) return;
            for (Bases.Base b : g.spec.near()) if (b.has(wx - 2, floorY(f), sz + 2, 8)) return;
            tall |= g.motif(f).upper;
        }
        Random r = g.dice(521, wx, sz);
        for (int f = LOW; f <= TOP; f++) {
            boolean stop = !g.motif(f).upper;
            int y = floorY(f);
            if (stop) g.clear(xa, y, sz + 5, wx - 1, y + 3, sz + 6);
            g.wall(xa, sz, wx, sz, f, HallBlocks.CONCRETE, r);
            g.wall(xa, sz + 1, xa, sz + 3, f, HallBlocks.CONCRETE, r);
            g.wall(xa, sz + 4, wx, sz + 4, f, HallBlocks.CONCRETE, r);
            for (int up = 0; up < Halls.STOREY - 1; up++) for (int x = xa; x <= wx; x++) for (int z = sz; z <= sz + 4; z++) {      // (right up to the next floor, whatever's over the ceiling)
                boolean in = x > xa && x < wx && z > sz && z < sz + 4;
                if (in) g.clear(x, y + up, z);
                else if (!Halls.isWall(g.get(x, y + up, z))) g.set(x, y + up, z, Halls.wall(HallBlocks.CONCRETE, x, z, up, z == sz || z == sz + 4, 0));
            }
            for (int x = xa + 1; x < wx; x++) for (int z = sz + 1; z < sz + 4; z++) {                                              // no floor in it; and at the very bottom, one the car sits down into
                if (f > LOW) g.clear(x, y - 1, z);
                else g.set(x, y - 1, z, HallBlocks.SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM));
            }
            if (stop) {
                for (int a = -1; a <= 1; a++) for (int up = 0; up < 2; up++) g.set(wx - 2 + a, y + up, sz + 4, OfficeProps.liftDoor(a, up == 1));
                g.set(xa, y + 1, sz + 5, OfficeProps.state("call", Direction.SOUTH, 0));
                g.set(wx - 2, y + 2, sz + 5, Halls.tube(Direction.SOUTH, r.nextDouble() >= Halls.dead(f)));
                g.take(xa - 1, sz - 1, wx - 1, sz + 6, f, false);
            }
            g.take(xa, sz, wx, sz + 4, f, true);
        }
        g.mark(tall ? "tall lift" : "lift", wx - 2, floorY(LOW), sz + 2);
    }

    /** Whether the stairwell there has one. */
    static boolean by(Region g, int wx, int sz) {
        for (String kind : new String[]{"lift", "tall lift"}) for (BlockPos at : g.marks.getOrDefault(kind, List.of())) if (at.getX() == wx - 2 && at.getZ() == sz + 2) return true;
        return false;
    }

    /** Anything in a region's shafts that a car would run into; empty if there's nothing. */
    public static String blocked(Region g) {
        for (String kind : new String[]{"lift", "tall lift"}) for (BlockPos at : g.marks.getOrDefault(kind, List.of()))
            for (int y = floorY(LOW); y < floorY(TOP) + 4; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                if (!g.air(at.getX() + x, y, at.getZ() + z)) return g.get(at.getX() + x, y, at.getZ() + z) + " at " + (at.getX() + x) + " " + y + " " + (at.getZ() + z);
        return "";
    }

    /** The cars near somebody, put in their shafts if they aren't there. */
    static void tick(ServerLevel L, HallBuilder h, ServerPlayer p) {
        if (p.tickCount % 40 != 7) return;
        int ri = Math.floorDiv(p.getBlockX(), Halls.SIZE), rj = Math.floorDiv(p.getBlockZ(), Halls.SIZE);
        for (int i = ri - 1; i <= ri + 1; i++) for (int j = rj - 1; j <= rj + 1; j++) {
            Region g = h.ready(i * 3, j * 3);
            if (g != null) for (String kind : new String[]{"lift", "tall lift"}) for (BlockPos at : g.marks.getOrDefault(kind, List.of())) {
                if (Math.abs(at.getX() - p.getX()) > 60 || Math.abs(at.getZ() - p.getZ()) > 60 || !L.areEntitiesLoaded(ChunkPos.pack(at)) || car(L, at) != null) continue;
                BlockState door = L.getBlockState(at.offset(0, 0, 2));
                if (!door.is(OfficeProps.LIFT_DOOR)) continue;                                                                     // (not built yet, or somebody has taken it apart)
                int every = kind.equals("lift") ? 1 : 2, stops = Halls.FLOORS / every;
                OfficeLift.put(L, at.getX(), at.getZ(), at.getY() - 1, Halls.STOREY * every, stops, Math.floorMod(Halls.hash(0, at.getX(), at.getZ(), 522), stops));
            }
        }
    }

    /** The car in a shaft, or null. */
    public static OfficeLift car(ServerLevel L, BlockPos at) {
        var l = L.getEntitiesOfClass(OfficeLift.class, new AABB(at.getX(), L.getMinY(), at.getZ(), at.getX() + 1, L.getMaxY(), at.getZ() + 1));
        return l.isEmpty() ? null : l.getFirst();
    }

    /** Whether somebody's in one. */
    static boolean in(ServerPlayer p) { return !p.level().getEntitiesOfClass(OfficeLift.class, p.getBoundingBox().inflate(.5, 1, .5)).isEmpty(); }
}
