package net.lal.backrooms.level1.halls;

import java.util.EnumSet;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.level1.Level1;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ways between the Halls and the Corridors above them. Two pairs of push doors with a few steps between: and that little space is there twice, block for
 * block, once in the Halls and once in the Corridors. Whoever pushes the far pair is in the other one before it opens.
 */
public final class Ways {
    private Ways() {}

    /** From the outer doors to the inner ones. */
    public static final int DEEP = 7;
    /** Test hook: how many have gone through, either way. */
    public static int moves;

    /**
     * One of them: {@code x} is the left (west) of its two middle columns, {@code z} its outer doors, going in north or south, on a floor of the Halls
     * and a storey of the Corridors.
     */
    public record Way(int x, int z, boolean south, int floor, int storey) {
        public int z(int on) { return south ? z + on : z - on; }
        Direction in() { return south ? Direction.SOUTH : Direction.NORTH; }
        public int hall() { return Halls.floorY(floor); }
        int up() { return Passages.y(storey) - hall(); }
        /** Whether a column is one of the space between (or its doors'). */
        boolean has(int px, int pz) { int on = south ? pz - z : z - pz; return px >= x - 1 && px <= x + 2 && on >= 0 && on <= DEEP; }
        public BlockPos front() { return new BlockPos(x, hall(), z(-2)); }
    }

    interface Set { void at(int x, int y, int z, BlockState s); }

    /** Sets down the space between, and its doors: the same in both places, {@code y} being its floor there. */
    static void build(Way w, int y, Set to) {
        for (int on = 0; on <= DEEP; on++) for (int x = w.x - 2; x <= w.x + 3; x++) {
            int z = w.z(on);
            boolean end = on == 0 || on == DEEP, side = x == w.x - 2 || x == w.x + 3, leaf = end && (x == w.x || x == w.x + 1);
            to.at(x, y - 1, z, Halls.flat(HallBlocks.PALE_FLOOR, x, z, 0));
            to.at(x, y + 3, z, Halls.wall(HallBlocks.PALE, x, z, 3, true, 0));
            for (int up = 0; up < 3; up++) {
                if (leaf && up < 2) {
                    boolean left = (x == w.x) == !w.south;                                                    // (as you see them going in)
                    to.at(x, y + up, z, Halls.facing(HallBlocks.PUSH_DOOR, w.in()).setValue(HallBlocks.LEFT, left).setValue(HallBlocks.UPPER, up == 1));
                } else to.at(x, y + up, z, end || side ? Halls.wall(HallBlocks.PALE, x, z, up, end, 0) : null);
            }
        }
        for (int on : new int[]{2, 5}) to.at(w.x, y + 2, w.z(on), Halls.batten(true, true));
    }

    /** Somebody pushes one of a way's doors: if it's the one the other place begins at, they're there, and it opens. False: it's just a door. */
    static boolean through(ServerLevel L, BlockPos p, ServerPlayer who) {
        var b = Level1.builder(L);
        Way w = b.halls.way(p);
        if (w == null) return false;
        boolean above = p.getY() >= Passages.BASE, inner = Math.abs(p.getZ() - w.z) == DEEP;
        double on = (who.getZ() - w.z(0) - .5) * (w.south ? 1 : -1);
        if (Math.abs(who.getY() - p.getY()) > 2.5) return false;                                            // (already gone: the other leaf, pushed in the same step)
        if (above == inner || on < 0 || on > DEEP) return false;                                              // (from outside, either door is only a door)
        int dy = above ? -w.up() : w.up();
        if (!above) b.halls.passages.now(Math.floorDiv(w.x, Halls.CELL), Math.floorDiv(w.z, Halls.CELL));
        for (int end : new int[]{0, DEEP}) for (int y : new int[]{w.hall(), w.hall() + w.up()}) { BlockPos q = new BlockPos(w.x, y, w.z(end)); PushDoor.open(L, q, L.getBlockState(q), false); }
        ServerPlayNetworking.send(who, new Drift.Soon(0, dy, 0));
        double fell = who.fallDistance;
        who.teleportTo(L, 0, dy, 0, EnumSet.allOf(Relative.class), 0, 0, false);    // [links: stays in the level]
        who.fallDistance = fell;
        BlockPos there = p.above(dy);
        PushDoor.open(L, there, L.getBlockState(there), true);
        moves++;
        return true;
    }

    /** Whoever's between the doors has the other place drawn beforehand. */
    public static void tick(ServerLevel L) {
        if (L.getGameTime() % 10 != 0) return;
        for (ServerPlayer p : L.players()) {
            Way w = Level1.builder(L).halls.way(p.blockPosition());
            if (w != null) ServerPlayNetworking.send(p, new Drift.Soon(0, p.getY() >= Passages.BASE ? -w.up() : w.up(), 0));
        }
    }
}
