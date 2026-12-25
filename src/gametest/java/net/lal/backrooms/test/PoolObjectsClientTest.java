package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.MazeThings;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.PoolMaze;
import net.lal.backrooms.pools.PoolMaze.Way;
import net.lal.backrooms.pools.PoolProps;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Poolrooms' objects in use, the little scenes, and a real player going through each kind of tight passage: walking, crouching and swimming, on one breath. */
public class PoolObjectsClientTest implements FabricClientGameTest {
    private static final int D = PoolWalk.D;

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        double scenes = PoolConfig.get().objects.scenes;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v3";                         // this test is about the one floor of maze
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            Poolrooms.pauseBuilding = true;
            server.runCommand("gamerule spawn_mobs false");
            use(ctx, server);
            through(ctx, sp, server);
            PoolConfig.get().objects.scenes = 1;
            scenes(ctx, sp, server);
        } finally {
            PoolConfig.get().objects.scenes = scenes;
            MazeThings.forced = null;
            Poolrooms.pauseBuilding = false;
        }
    }

    // ------------------------------------------------------------------ what they do

    private static int items(ServerPlayer p) {
        int n = 0;
        for (int k = 0; k < p.getInventory().getContainerSize(); k++) n += p.getInventory().getItem(k).getCount();
        return n;
    }

    private static boolean click(ServerPlayer p, BlockPos at) {
        BlockState s = p.level().getBlockState(at);
        return s.useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)).consumesAction();
    }

    private static BlockPos put(ServerPlayer p, String name) {
        ServerLevel L = (ServerLevel) p.level();
        BlockPos at = p.blockPosition().offset(3, 0, 0);
        for (int y = 0; y < 3; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) L.setBlock(at.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        var spec = PoolProps.spec(name);
        for (int k = 0; k < spec.parts().size(); k++) L.setBlock(at.offset(net.lal.backrooms.studio.StudioProps.offset(spec.parts().get(k), Direction.WEST)), PoolProps.state(name, Direction.WEST, k, false), Block.UPDATE_CLIENTS);
        return at;
    }

    private static void use(ClientGameTestContext ctx, TestServerContext server) {
        for (String n : List.of("backpack", "swim_bag", "shelf", "bin", "logbook")) {
            String r = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                BlockPos at = put(p, n);
                Poolrooms.forgetUsed((ServerLevel) p.level(), at);
                p.getInventory().clearContent();
                check(click(p, at), n + " does nothing");
                int first = items(p);
                check(first > 0, n + " was empty");
                click(p, at);
                check(items(p) == first, n + " gave twice");
                return n + " " + first;
            });
            System.out.println("[pobj] " + r + ", once");
        }
        for (String n : List.of("radio", "shower", "tap", "sink")) {
            BlockPos at = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                BlockPos q = put(p, n);
                check(click(p, q) && p.level().getBlockState(q).getValue(PoolProps.Prop.ON), n + " does not turn on");
                return q;
            });
            ctx.waitTicks(n.equals("radio") ? 340 : 20);
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                check(p.level().getBlockState(at).getValue(PoolProps.Prop.ON), n + " stopped by itself at once");
                click(p, at);
                check(!p.level().getBlockState(at).getValue(PoolProps.Prop.ON), n + " does not turn off");
            });
        }
        server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            for (String n : List.of("telephone", "phone", "emergency_stop", "vending", "photo")) {
                BlockPos at = put(p, n);
                for (int k = 0; k < 80; k++) check(click(p, at), n + " does nothing");
            }
            BlockPos at = put(p, "bench");
            check(!click(p, at), "a bench does something");
            check(net.lal.backrooms.momo.phone.PhoneSupport.installed() || net.lal.backrooms.momo.phone.PhoneSupport.number() == null, "her number without the phone mod");
        });
        // the door that opens from one side
        BlockPos door = server.computeOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            BlockPos q = put(p, "bench");
            BlockState d = PoolProps.DOOR_ONEWAY.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);                          // facing the player: it does not open from here
            p.level().setBlock(q, d, Block.UPDATE_CLIENTS);
            p.level().setBlock(q.above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
            click(p, q);
            check(!p.level().getBlockState(q).getValue(DoorBlock.OPEN), "the one-way door opened from the wrong side");
            p.teleportTo(q.getX() + 2.5, q.getY(), q.getZ() + 0.5);
            click(p, q);
            check(p.level().getBlockState(q).getValue(DoorBlock.OPEN), "the one-way door does not open");
            return q;
        });
        ctx.waitTicks(80);
        server.runOnServer(s -> check(!s.getPlayerList().getPlayers().getFirst().level().getBlockState(door).getValue(DoorBlock.OPEN), "the one-way door did not shut"));
        System.out.println("[pobj] usable objects all right");
    }

    // ------------------------------------------------------------------ a player in the tight places

    private static void through(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        Map<Way, int[]> found = server.computeOnServer(s -> {
            PoolBuilder b = Poolrooms.builder(s.getLevel(Poolrooms.KEY));
            Map<Way, int[]> out = new EnumMap<>(Way.class);
            for (int rx = 0; rx < 14 && out.size() < Way.values().length; rx++) for (int rz = 0; rz < 14; rz++) {
                PoolMaze m = b.mazeOf(rx, rz);
                if (m != null) for (int k = 0; k < m.runs.size(); k++) if (m.runs.get(k).way() != Way.LOW || Math.floorMod(m.runs.get(k).a() * 7 + m.runs.get(k).b() * 13, 10) < 3) out.putIfAbsent(m.runs.get(k).way(), new int[]{rx, rz, k});
            }
            return out;
        });
        System.out.println("[pobj] stretches to go through: " + found.keySet());
        StringBuilder bad = new StringBuilder();
        for (var e : found.entrySet())
            for (int back = 0; back < (e.getKey().oneWay() ? 1 : 2); back++) {
                int[] f = e.getValue();
                boolean rev = back == 1;
                List<Vec3> way = server.computeOnServer(s -> {
                    ServerLevel L = s.getLevel(Poolrooms.KEY);
                    for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, f[0] * 2 + i, f[1] * 2 + j, 0);
                    PoolMaze.Run q = Poolrooms.builder(L).mazeOf(f[0], f[1]).runs.get(f[2]);
                    PoolWalk w = new PoolWalk(L, f[0], f[1]);
                    int len = q.n() * 4, x = q.a() * 4, z = q.b() * 4;
                    boolean ax = q.alongX();
                    int one = -1, two = -1;
                    for (int t : new int[]{2, 1, 3}) {                                                   // (a screen can stand in the middle)
                        if (one < 0) one = w.stand(ax ? x : x + t, ax ? z + t : z);
                        if (two < 0) two = w.stand(ax ? x + len + 1 : x + t, ax ? z + t : z + len + 1);
                    }
                    check(one >= 0 && two >= 0, "nowhere to stand at an end of " + q);
                    boolean flip = q.flip() && q.way().oneWay() || rev;
                    var path = w.path(flip ? two : one, flip ? one : two, c -> ax ? c / 128 >= x - 1 && c / 128 <= x + len + 1 && c % 128 >= z + 1 && c % 128 <= z + 3 : c % 128 >= z - 1 && c % 128 <= z + len + 1 && c / 128 >= x + 1 && c / 128 <= x + 3);
                    check(path != null, "no way through " + q);
                    List<Vec3> out = new ArrayList<>();
                    for (int i : path) out.add(new Vec3(w.x0 + i / PoolWalk.H / 128 + 0.5, PoolWalk.Y0 + i % PoolWalk.H + (w.low(i) ? 0.01 : 0), w.z0 + i / PoolWalk.H % 128 + 0.5));
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    p.setGameMode(GameType.SURVIVAL);
                    p.removeAllEffects();
                    p.setAirSupply(p.getMaxAirSupply());
                    p.teleportTo(L, out.getFirst().x, out.getFirst().y, out.getFirst().z, java.util.Set.of(), 0, 0, false);
                    return out;
                });
                ctx.waitTicks(20);
                sp.getConnection().waitForChunksRender();
                boolean low = e.getKey() == Way.LOW;
                int at = 0, ticks = 0, air = 300;
                if (low) ctx.getInput().holdKey(o -> o.keyShift);
                ctx.getInput().holdKey(o -> o.keyUp);
                if (!low) ctx.getInput().holdKey(o -> o.keySprint);
                boolean up = false;
                for (; ticks < 500 && at < way.size(); ticks++) {
                    int[] st = {at};
                    boolean jump = ctx.computeOnClient(mc -> {
                        var p = mc.player;
                        while (st[0] < way.size() && Math.hypot(way.get(st[0]).x - p.getX(), way.get(st[0]).z - p.getZ()) < 0.75 && Math.abs(way.get(st[0]).y - p.getY()) < 1.3) st[0]++;
                        for (int k = st[0] + 1; k < Math.min(st[0] + 3, way.size()); k++)                     // (a corner cut: already at the one after)
                            if (Math.hypot(way.get(k).x - p.getX(), way.get(k).z - p.getZ()) < 0.5 && Math.abs(way.get(k).y - p.getY()) < 0.6) st[0] = k + 1;
                        if (st[0] >= way.size()) return false;
                        Vec3 to = way.get(Math.min(st[0] + 1, way.size() - 1)), near = way.get(st[0]);
                        if (near.y > p.getY() + 0.4) to = near;
                        Vec3 d = to.add(0, 0.5, 0).subtract(p.getX(), p.isInWater() ? p.getEyeY() : to.y + 0.5, p.getZ());
                        p.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                        double rise = near.y - p.getY();
                        p.setXRot(!p.isInWater() ? 0 : rise < -0.7 ? 75 : rise > 0.7 ? -60 : (float) Math.clamp(-Math.toDegrees(Math.atan2(d.y, Math.max(0.6, Math.hypot(d.x, d.z)))), -40, 40));
                        // up a step, up in the water, or out of it: only where the way goes up (a swimmer who jumps at every wall never gets under one)
                        return rise > 0.55 || p.horizontalCollision && (p.isInWater() ? rise > 0.1 : !low);           // (on land: hop up against the side of a stair, as anyone would)
                    });
                    at = st[0];
                    // up against the lip of an underwater way in, and not swimming: back off for a run at it
                    if (ctx.computeOnClient(mc -> mc.player.isUnderWater() && !mc.player.isSwimming() && mc.player.horizontalCollision)) {
                        ctx.getInput().releaseKey(o -> o.keyUp);
                        ctx.getInput().holdKey(o -> o.keyDown);
                        ctx.waitTicks(12);
                        ctx.getInput().releaseKey(o -> o.keyDown);
                        ctx.getInput().holdKey(o -> o.keyUp);
                        ticks += 12;
                    }
                    if (jump != up) {
                        if (jump) ctx.getInput().holdKey(o -> o.keyJump); else ctx.getInput().releaseKey(o -> o.keyJump);
                        up = jump;
                    }
                    if (e.getKey() == Way.SHUT && ticks % 10 == 5) server.runOnServer(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                        for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-1, 0, -1), p.blockPosition().offset(1, 0, 1)))
                            if (p.level().getBlockState(q).is(PoolProps.DOOR_ONEWAY) && !p.level().getBlockState(q).getValue(DoorBlock.OPEN)) click(p, q.immutable());
                    });
                    ctx.waitTick();
                    air = Math.min(air, server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getAirSupply()));
                }
                if (up) ctx.getInput().releaseKey(o -> o.keyJump);
                ctx.getInput().releaseKey(o -> o.keyUp);
                if (low) ctx.getInput().releaseKey(o -> o.keyShift); else ctx.getInput().releaseKey(o -> o.keySprint);
                String said = e.getKey() + (rev ? " back" : "") + ": " + at + " of " + way.size() + " spots in " + ticks + " ticks, least air " + air + " of 300";
                System.out.println("[pobj] through " + said);
                if (at < way.size() || air < 60) {
                    bad.append("\n").append(said).append(" stuck at ").append(String.valueOf((Object) ctx.computeOnClient(mc -> mc.player.position()))).append(" for ").append(way.get(Math.min(at, way.size() - 1))).append(" of ").append(way);
                    Vec3 next = way.get(Math.min(at, way.size() - 1));
                    System.out.println("[pobj] stuck: " + ctx.computeOnClient(mc -> {
                        StringBuilder t = new StringBuilder(mc.player.position() + " " + mc.player.getPose() + " swimming " + mc.player.isSwimming() + " sprinting " + mc.player.isSprinting() + " eyes in water " + mc.player.isUnderWater() + ", next " + next);
                        for (int y = 1; y >= -1; y--) t.append(" | ").append(mc.level.getBlockState(BlockPos.containing(next).above(y)));
                        for (int y = 1; y >= -1; y--) t.append(" || ").append(mc.level.getBlockState(mc.player.blockPosition().above(y)));
                        return t.toString();
                    }));
                    shot(ctx, "stuck_" + e.getKey().name().toLowerCase(java.util.Locale.ROOT));
                }
                ctx.waitTicks(5);
            }
        check(bad.isEmpty(), bad.toString());
        check(found.size() == Way.values().length, "only these stretches in 196 regions: " + found.keySet());
    }

    // ------------------------------------------------------------------ the scenes

    private static void scenes(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        for (int k = 0; k < MazeThings.SCENES.size(); k++) {
            String n = MazeThings.SCENES.get(k);
            int row = k;
            MazeThings.forced = n;
            double[] v = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                PoolBuilder b = Poolrooms.builder(L);
                int rx = 20 + row % 6, rz = 20 + row / 6;
                while (b.mazeOf(rx, rz) == null) rz += 10;
                MazeThings t = b.thingsOf(rx, rz);
                check(t.scenes.size() > 5, "only " + t.scenes.size() + " places for the scene " + n);
                double[] best = null;
                double most = -1;
                for (String q : t.scenes) {
                    String[] c = q.substring(q.indexOf('@') + 1).split(", ");
                    BlockPos p = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
                    int near = (int) t.placed.stream().filter(o -> o.at().distManhattan(p) < 5).count();
                    for (Direction d : Direction.Plane.HORIZONTAL) for (int far = 3; far >= 2; far--) {
                        boolean clear = true;
                        for (int i = 1; i <= far; i++) {
                            PoolBuilder.Col col = b.column(PoolBuilder.MAIN, p.getX() + d.getStepX() * i, p.getZ() + d.getStepZ() * i);
                            clear &= col.kind == PoolBuilder.Col.OPEN && col.ceil >= p.getY() + 3 && col.floor < p.getY()
                                    && t.all().get(p.relative(d, i).above()) == null && (i < far || t.all().get(p.relative(d, i)) == null);     // (nothing tall in the picture's way)
                        }
                        if (clear && near + far * 0.1 > most) {
                            most = near + far * 0.1;
                            best = new double[]{p.getX() + 0.5 + d.getStepX() * far, p.getY(), p.getZ() + 0.5 + d.getStepZ() * far, d.getOpposite().toYRot(), 26};
                        }
                    }
                }
                if (best == null) return null;
                Poolrooms.ensure(L, PoolBuilder.cellOf(best[0]), PoolBuilder.cellOf(best[2]), 0);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(L, best[0], best[1], best[2], java.util.Set.of(), (float) best[3], (float) best[4], false);
                System.out.println("[pobj] scene " + n + ": " + t.scenes.size() + " in region " + rx + "," + rz);
                return best;
            });
            if (v == null) continue;
            ctx.waitTicks(25);
            sp.getConnection().waitForChunksRender();
            shot(ctx, "scene_" + n);
        }
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }
}
