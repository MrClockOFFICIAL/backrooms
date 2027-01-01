package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/** Being sent to a place in a level by somebody who can: the ground there is made first, whichever way that level makes its ground. For the commands and the admin panel. */
public final class Arrival {
    private Arrival() {}

    /** The chunks that have to be there first. */
    public static Ahead.Area area(ServerLevel to, String level, BlockPos at) {
        if (level.equals("studio")) return Ahead.Area.around(at.getX(), at.getZ(), 64);
        if (to.dimension() == net.lal.backrooms.pools.Poolrooms.KEY)
            return Ahead.Area.cell(net.lal.backrooms.pools.PoolBuilder.cellOf(at.getX()), net.lal.backrooms.pools.PoolBuilder.cellOf(at.getZ()), net.lal.backrooms.pools.PoolBuilder.CELL);
        return Ahead.Area.around(at.getX(), at.getZ(), 32);
    }

    /** Makes what's there, if it isn't yet; and where to stand in it. */
    public static BlockPos ground(ServerLevel to, String level, BlockPos at) {
        if (to.dimension() == net.lal.backrooms.pools.Poolrooms.KEY) net.lal.backrooms.pools.Poolrooms.ensureAt(to, at);
        if (net.lal.backrooms.fun.Fun.in(to)) net.lal.backrooms.fun.Fun.ensureAt(to, at);
        if (net.lal.backrooms.home.Home.in(to)) net.lal.backrooms.home.Home.ensureAt(to, at);
        if (Strata.isLevel0Dim(to) && Strata.at(at.getY()) == Strata.OFFICES) net.lal.backrooms.offices.Offices.ensureAt(to, at);
        if (level.equals("studio")) net.lal.backrooms.studio.Studio.ensureAround(to, net.lal.backrooms.studio.StudioLevels.of(at.getY()), at.getX(), at.getZ(), 1);
        return Locator.settle(to, level, at);
    }

    /** The same for anywhere at all, not only a place somebody has worked out to stand in. {@code sky}: on top of whatever's there. Null if there's nowhere. */
    public static BlockPos anywhere(ServerLevel to, String level, BlockPos at, boolean sky) {
        if (level.equals("level0") && Strata.at(at.getY()) == Strata.LEVEL0) {
            int tx = Math.floorDiv(at.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(at.getZ(), BackroomsGenerator.TILE), f = Level0Dimension.arrivalFloor(0), k = Math.max(0, Math.floorDiv(at.getY() - f, BackroomsGenerator.FLOOR_GAP));
            for (int n = 0; n < UpperFloors.TOP + 2 && !BackroomsTiles.get(to).hasFloor(tx, tz, f + k * BackroomsGenerator.FLOOR_GAP) && UpperFloors.step(to, tx, tz, f, k, to.getRandom()); n++) { }
        }
        BlockPos middle = null;
        if (level.equals("fisher_mill")) {                                                                        // a mill's only there once somebody has found a way to it: the nearest one, then, if it isn't in one
            BlockPos o = null;
            for (BlockPos q : net.lal.backrooms.fisher_mill.FisherMills.get(to).origins()) if (o == null || q.distToCenterSqr(at.getX(), q.getY(), at.getZ()) < o.distToCenterSqr(at.getX(), o.getY(), at.getZ())) o = q;
            if (o == null) return null;
            middle = o.offset(net.lal.backrooms.fisher_mill.MillLayout.W / 2, 0, net.lal.backrooms.fisher_mill.MillLayout.D / 2);
            at = new BlockPos(Math.clamp(at.getX(), o.getX() + 2, o.getX() + net.lal.backrooms.fisher_mill.MillLayout.W - 3), at.getY(), Math.clamp(at.getZ(), o.getZ() + 2, o.getZ() + net.lal.backrooms.fisher_mill.MillLayout.D - 3));
        }
        BlockPos p = ground(to, level, at);
        to.getChunk(p);                                                                                                // (it's been made; but the height of one that isn't loaded is nought)
        if (sky) p = p.atY(top(to, p.getX(), p.getZ()));
        for (int i = 0; sky && i < 4 && to.getBlockState(p.below()).getCollisionShape(to, p.below()).isEmpty() && to.getBlockState(p.below()).getFluidState().isEmpty(); i++) p = p.below();   // (a thin layer of turf is in the way of nothing)
        if (stands(to, p)) return p;
        BlockPos first = p;
        p = Locator.settle(to, p, 20, 5, q -> "");
        if (middle != null) for (int i = 1; i <= 6 && !stands(to, p); i++) {                                       // (the mill's upper floors are only its tower: from beside it, in towards the middle)
            BlockPos q = BlockPos.containing(first.getX() + (middle.getX() - first.getX()) * i / 6.0, first.getY(), first.getZ() + (middle.getZ() - first.getZ()) * i / 6.0);
            p = stands(to, q) ? q : Locator.settle(to, q, 14, 5, r -> "");
        }
        return stands(to, p) || !to.getBlockState(p).getFluidState().isEmpty() ? p : null;
    }

    /** The first air over whatever's there (not leaves), looked for from above: a level that makes its chunks itself may never have told the game how high they are. */
    private static int top(ServerLevel L, int x, int z) {
        int h = L.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (h > L.getMinY()) {                                                                                       // (it leaves out what's thin: Motion's top layer of turf)
            for (int i = 0; i < 3 && !L.getBlockState(new BlockPos(x, h, z)).getCollisionShape(L, new BlockPos(x, h, z)).isEmpty(); i++) h++;
            return h;
        }
        var q = new BlockPos.MutableBlockPos(x, L.getMaxY(), z);
        while (q.getY() > L.getMinY()) {
            var s = L.getBlockState(q);
            if (!s.getFluidState().isEmpty() || !s.is(net.minecraft.tags.BlockTags.LEAVES) && !s.getCollisionShape(L, q).isEmpty()) return q.getY() + 1;
            q.move(0, -1, 0);
        }
        return h;
    }

    private static boolean stands(ServerLevel L, BlockPos p) {
        return L.getBlockState(p).getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty() && L.getBlockState(p).getFluidState().isEmpty()
                && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty();                    // (not only whole blocks: Motion's hills are layers of turf)
    }

    /** Sends somebody there, as soon as there's ground. {@code done} is told whether it worked. True if it's been done already. */
    public static boolean send(ServerPlayer p, ServerLevel to, String level, BlockPos at, boolean sky, LevelLinks.Link by, java.util.function.Consumer<Boolean> done) {
        return Ahead.when(p, to, area(to, level, at), () -> {
            BlockPos q = anywhere(to, level, at, sky);
            if (q != null) {
                if (!LevelLinks.word(p.level(), p.getY()).equals(level)) LevelLinks.by(p, by);
                BackroomsDims.noteEntry(p);
                BackroomsDims.send(p, to, q.getX() + 0.5, q.getY(), q.getZ() + 0.5, p.getYRot());      // [links: the caller says]
            }
            if (q == null) BackroomsMod.LOGGER.warn("Nowhere to stand in {} near {} (sky {}, top {})", level, at, sky, top(to, at.getX(), at.getZ()));
            if (done != null) done.accept(q != null);
        });
    }
}
