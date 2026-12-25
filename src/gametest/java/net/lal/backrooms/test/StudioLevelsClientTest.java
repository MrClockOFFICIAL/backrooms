package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioLevels;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Studio's three levels: joined on foot, the same whichever is built first, clean at the top and broken at the bottom; and what each new room looks like. */
public class StudioLevelsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> me(s).setGameMode(GameType.SPECTATOR));
            String joined = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                StringBuilder out = new StringBuilder();
                boolean ladder = false;
                int regions = 0;
                for (int n = 0; n < 12 && (regions < 2 || !ladder); n++) {
                    int rx = 6 + n, rz = 5;
                    StudioLevels.Links l = StudioLevels.links(L, rx, rz);
                    boolean has = l.ladder()[0] >= 0 || l.ladder()[1] >= 0;
                    if (l.down().isEmpty() || l.up().isEmpty() || regions >= 1 && !has) continue;
                    regions++;
                    ladder |= has;
                    // one region from the top down, the next from the bottom up
                    for (int k = 0; k < 3; k++) { int level = regions % 2 == 0 ? k : 2 - k; for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) Studio.ensure(L, level, rx * 4 + i, rz * 4 + j); }
                    StudioRender mid = StudioRegions.region(L, StudioLevels.MIDDLE, rx, rz);
                    BlockPos from = StudioRegions.world(mid, mid.stand(mid.rooms.get(0)));
                    for (int way = 0; way < 2; way++) {                                   // by the stairs only, and then with ladders too
                        Set<Long> got = walk(L, from, rx, rz, way == 1);
                        for (int level = 0; level < 3; level++) {
                            StudioRender R = StudioRegions.region(L, level, rx, rz);
                            int in = 0;
                            StringBuilder not = new StringBuilder();
                            for (StudioRender.Room q : R.rooms) { if (q.s.kind == Kind.STAIR) { in++; continue; } BlockPos b = R.stand(q); if (b != null && got.contains(StudioRegions.world(R, b).asLong())) in++; else not.append(q.s.kind).append(q.gaps.size()).append(b).append(q.features).append(got.contains(b == null ? 0 : StudioRegions.world(R, b).above().asLong())).append(" "); }
                            out.append(level).append(':').append(in).append('/').append(R.rooms.size()).append(' ');
                            check(in > R.rooms.size() * 0.95, "region " + rx + ", level " + level + ": only " + in + " of " + R.rooms.size() + " rooms can be walked to; " + out + l + " not: " + not);
                        }
                    }
                    if (l.ladder()[0] >= 0) climbs(L, rx, rz, l.ladder()[0], 0);
                    if (l.ladder()[1] >= 0) climbs(L, rx, rz, l.ladder()[1], 1);
                }
                check(ladder && regions >= 2, "no region here has a ladder between levels");
                return out.toString();
            });
            System.out.println("[studio-levels] " + joined);
            String lamps = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                int[] lit = new int[3], dead = new int[3], rooms = new int[3], still = new int[3];
                for (int n = 0; n < 24; n++) for (int level = 0; level < 3; level++) {
                    StudioRender R = StudioRegions.region(L, level, 30 + n % 6, 30 + n / 6);
                    for (int x = 0; x < 128; x++) for (int z = 0; z < 128; z++) for (int y = 4; y < 13; y++) {
                        BlockState b = R.get(x, y, z);
                        if (b.is(net.lal.backrooms.studio.StudioBlocks.LIGHT) || b.is(net.lal.backrooms.studio.StudioBlocks.LIGHT_DIM)) lit[level]++;
                        if (b.is(net.lal.backrooms.studio.StudioBlocks.LIGHT_OFF)) dead[level]++;
                    }
                }
                for (int level = 0; level < 3; level++) for (int n = 0; n < 400000; n++) if (net.lal.backrooms.stilllife.StillLifeDirector.room(77, level, n / 400, n % 400, n % 31, Kind.SPEAKER)) still[level]++;
                String t = java.util.Arrays.toString(lit) + " lit, " + java.util.Arrays.toString(dead) + " dead, Still Lifes " + java.util.Arrays.toString(still);
                check(dead[2] == 0 && dead[0] > lit[0] && dead[1] * 10 < lit[1], "the lamps: " + t);
                check(still[0] > still[1] * 1.8 && still[0] < still[1] * 2.2 && still[2] > still[1] * 0.4 && still[2] < still[1] * 0.6, "Still Lifes: " + t);
                return t;
            });
            System.out.println("[studio-levels] " + lamps);
            // what they look like
            Map<String, Integer> seen = new HashMap<>();
            for (int level = 2; level >= 0; level--) for (Kind k : level == 1 ? new Kind[]{Kind.FOLEY, Kind.MASTER, Kind.DUPE, Kind.RADIO, Kind.LAMPS, Kind.DOCK, Kind.LOT, Kind.HATCH, Kind.SPEAKER} : new Kind[]{Kind.SPEAKER, Kind.CARPET, Kind.STAIR, Kind.CONTROL}) shot(ctx, sp, level, k);
            rig(ctx, sp);
        }
    }

    /** Every cell you can get to on foot from a place, up steps and (if {@code ladders}) ladders, in one region. */
    static Set<Long> walk(ServerLevel L, BlockPos from, int rx, int rz, boolean ladders) {
        Set<Long> got = new HashSet<>();
        ArrayDeque<BlockPos> list = new ArrayDeque<>(List.of(from));
        got.add(from.asLong());
        while (!list.isEmpty()) {
            BlockPos b = list.poll();
            boolean on = L.getBlockState(b).getBlock() instanceof LadderBlock;
            if (ladders) for (BlockPos o : new BlockPos[]{b.above(), b.below()}) if ((on || L.getBlockState(o).getBlock() instanceof LadderBlock) && open(L, o) && got.add(o.asLong())) list.add(o);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -2; dy--) {
                BlockPos o = b.relative(d).above(dy);
                if (Math.floorDiv(o.getX(), 128) != rx || Math.floorDiv(o.getZ(), 128) != rz || !open(L, o) || !open(L, o.above())) continue;
                if (dy == 1 && !open(L, b.above(2)) || dy < 0 && !open(L, b.relative(d).above())) continue;
                if (!stands(L, o) && !(ladders && L.getBlockState(o).getBlock() instanceof LadderBlock)) continue;
                if (got.add(o.asLong())) list.add(o);
                break;
            }
        }
        return got;
    }

    private static boolean open(ServerLevel L, BlockPos b) {
        BlockState s = L.getBlockState(b);
        if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || s.getBlock() instanceof LadderBlock) return true;
        VoxelShape v = s.getCollisionShape(L, b);
        return v.isEmpty() || v.max(Direction.Axis.Y) <= 0.51 || v.bounds().getSize() < 0.75 && v.bounds().getXsize() * v.bounds().getZsize() < 0.25;
    }

    private static boolean stands(ServerLevel L, BlockPos b) {
        VoxelShape v = L.getBlockState(b).getCollisionShape(L, b), u = L.getBlockState(b.below()).getCollisionShape(L, b.below());
        return !v.isEmpty() && !(L.getBlockState(b).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) || !u.isEmpty() && u.max(Direction.Axis.Y) > 0.5;
    }

    /** From the catwalk of one level to the floor of the next, all ladder. */
    private static void climbs(ServerLevel L, int rx, int rz, int cell, int level) {
        int x = rx * 128 + cell / 4 * 32 + 16, z = rz * 128 + cell % 4 * 32 + 16;
        for (int y = StudioLevels.floor(level) + StudioRender.WALK; y <= StudioLevels.floor(level + 1); y++)
            check(L.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof LadderBlock, "no ladder at " + (y - StudioLevels.floor(level)) + " over level " + level + ": " + L.getBlockState(new BlockPos(x, y, z)));
        for (int y = 1; y < 3; y++) check(L.getBlockState(new BlockPos(x, StudioLevels.floor(level + 1) + y, z)).isAir(), "something over the hatch");
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, int level, Kind k) {
        String ok = sp.getServer().computeOnServer(s -> {
            ServerLevel L = Studio.level(s);
            for (int n = 0; n < 60; n++) {
                StudioRender R = StudioRegions.region(L, level, 30 + n % 8, 30 + n / 8);
                for (StudioRender.Room q : R.rooms) {
                    if (q.s.kind != k || q.w < 6 && k != Kind.HATCH) continue;
                    BlockPos c = StudioRegions.world(R, new BlockPos(q.x0 + q.w / 2, q.base + 1, q.z0 + q.d / 2));
                    Studio.ensureAround(L, level, c.getX(), c.getZ(), 1);
                    boolean lot = k == Kind.LOT, ax = q.w > q.d;                          // from a corner, or from one end of the street
                    double x = lot ? ax ? q.x0 + 2 : q.x0 + q.w / 2.0 + 1 : q.x0 + 1.2, z = lot ? ax ? q.z0 + q.d / 2.0 + 1 : q.z0 + 2 : q.z0 + 1.2;
                    double y = q.base + (lot ? 1.2 : Math.min(q.h - 2.2, k == Kind.DOCK ? 4.5 : 2));
                    double wx = R.maze.rx * 128 + x, wz = R.maze.rz * 128 + z, wy = StudioLevels.floor(level) + y;
                    float yaw = (float) Math.toDegrees(Math.atan2(-(c.getX() + 0.5 - wx), c.getZ() + 0.5 - wz));
                    me(s).teleportTo(L, wx, wy, wz, Set.of(), yaw, k == Kind.LOT ? -4 : 14, true);
                    return q + "";
                }
            }
            return null;
        });
        check(ok != null, "no " + k + " on level " + level);

        ctx.waitTicks(60);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot("level" + level + "_" + k.name().toLowerCase());
    }

    private static void rig(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        for (int view = 0; view < 3; view++) {
            int v = view;
            String ok = sp.getServer().computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                int found = 0;
                for (int n = 0; n < 60; n++) {
                    StudioRender R = StudioRegions.region(L, v == 2 ? 0 : 1, 30 + n % 8, 30 + n / 8);
                    if (R.rig == null || found++ < (v == 1 ? 1 : 0)) continue;
                    BlockPos a = StudioRegions.world(R, R.rig.stand());
                    int[] far = R.rig.walk.get(0);
                    BlockPos b = StudioRegions.world(R, new BlockPos(far[0], 8, far[1]));
                    for (int i = R.rig.x0; i <= R.rig.x1 + 31; i += 32) for (int j = R.rig.z0; j <= R.rig.z1 + 31; j += 32) Studio.ensureAround(L, R.level, R.maze.rx * 128 + Math.min(i, 127), R.maze.rz * 128 + Math.min(j, 127), 0);
                    float yaw = (float) Math.toDegrees(Math.atan2(-(b.getX() - a.getX()), b.getZ() - a.getZ()));
                    me(s).teleportTo(L, a.getX() + 0.5, a.getY(), a.getZ() + 0.5, Set.of(), yaw, v == 1 ? 60 : 32, true);
                    return "ok";
                }
                return null;
            });
            check(ok != null, "no Rigging near");
            ctx.waitTicks(60);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("rigging_" + view);
        }
    }
}
