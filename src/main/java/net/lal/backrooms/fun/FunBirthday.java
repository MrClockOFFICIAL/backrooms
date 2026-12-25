package net.lal.backrooms.fun;

import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomeBlocks;
import net.lal.backrooms.home.HomePlan;
import net.lal.backrooms.home.HomePlan.Area;
import net.lal.backrooms.home.HomeProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Liminal Home's Birthday: a painted door in one of its walls, and an invitation on its table. Put in when somebody comes near, so that the rooms already built in a world get theirs too; only where the
 * wall is still as it was made.
 */
public final class FunBirthday {
    private FunBirthday() {}

    static void tick(MinecraftServer server, ServerLevel F) {
        ServerLevel H = Home.level(server);
        if (H == null || server.getTickCount() % 20 != 7) return;
        int S = HomePlan.S;
        for (ServerPlayer p : H.players()) {
            int i = Math.floorDiv(p.getBlockX(), S), j = Math.floorDiv(p.getBlockZ(), S), k = Home.floorAt(p.getY());
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) door(H, F, k, i + a, j + b);
        }
    }

    /** Sees to one section of Liminal Home, once it's built. */
    public static void door(ServerLevel H, ServerLevel F, int k, int i, int j) {
        String key = k + "|" + i + "|" + j;
        if (!Home.Data.get(H).hasKey(key) || Fun.Data.get(F).hasKey("home:" + key)) return;
        HomePlan p = HomePlan.of(H.getSeed(), k, i, j);
        boolean all = true;
        for (Area a : p.areas) if (a.kind == HomePlan.Kind.BIRTHDAY) all &= door(H, k, i, j, p, a);
        if (all) Fun.Data.get(F).addKey("home:" + key);
    }

    /** False if the ground isn't loaded yet. */
    private static boolean door(ServerLevel H, int k, int i, int j, HomePlan p, Area a) {
        int S = HomePlan.S, y = Home.y(k) + 1;
        BlockPos o = new BlockPos(i * S, y, j * S);
        if (!H.isLoaded(o.offset(a.x0, 0, a.z0)) || !H.isLoaded(o.offset(a.x1, 0, a.z1))) return false;
        BlockPos best = null;
        Direction out = null;
        double most = -1e9;
        for (int x = a.x0; x <= a.x1; x++) for (int z = a.z0; z <= a.z1; z++) {
            boolean ew = x == a.x0 || x == a.x1, ns = z == a.z0 || z == a.z1;
            if (ew == ns) continue;                                                               // a corner, or the middle of the room
            Direction f = ew ? x == a.x0 ? Direction.EAST : Direction.WEST : z == a.z0 ? Direction.SOUTH : Direction.NORTH;
            BlockPos w = o.offset(x, 0, z), in = w.relative(f);
            boolean ok = true;
            for (int h = 0; h < 3 && ok; h++) ok = H.getBlockState(w.above(h)).is(HomeBlocks.WALL);
            for (int q = -1; q <= 1 && ok; q++) ok = H.getBlockState(w.relative(f.getClockWise(), q)).is(HomeBlocks.WALL);
            for (int h = 0; h < 2 && ok; h++) ok = H.getBlockState(in.above(h)).isAir() || h == 1 && H.getBlockState(in.above(h)).getCollisionShape(H, in.above(h)).isEmpty();
            if (!ok) continue;
            double v = -Math.abs(ew ? z - (a.z0 + a.z1) / 2. : x - (a.x0 + a.x1) / 2.);
            if (v > most) { most = v; best = w; out = f; }
        }
        if (best == null) return true;
        BlockState d = FunBlocks.DOOR_PAINTED.defaultBlockState().setValue(DoorBlock.FACING, out.getOpposite());
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        H.setBlock(best, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), flags);
        H.setBlock(best.above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), flags);
        BlockPos side = best.relative(out).relative(out.getClockWise());
        if (H.getBlockState(side).isAir()) H.setBlock(side, FunProps.state("balloon_yellow", out, 0), flags);
        net.lal.backrooms.Landmarks.add(H, "lf:way_in", best.relative(out));
        return true;
    }

    /** The invitation off the table, made out to whoever picks it up. */
    public static boolean take(ServerLevel H, ServerPlayer p, BlockPos root, String name, Direction f) {
        if (!name.equals("cake_table")) return false;
        HomeProps.swap(H, root, "cake_table", "cake_table_plain", f);
        H.playSound(null, root, net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, .8f, 1f);
        var s = FunItems.invitation(p);
        if (!p.getInventory().add(s)) net.minecraft.world.Containers.dropItemStack(H, p.getX(), p.getY(), p.getZ(), s);
        return true;
    }
}
