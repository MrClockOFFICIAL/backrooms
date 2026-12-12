package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.ClockBlocks;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.ClockManEntity;
import net.lal.backrooms.clock.ClockMen;
import net.lal.backrooms.clock.Suburb;
import net.lal.backrooms.clock.SuburbData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;

/** Every house can be entered by its front door and walked through (upstairs too), residents fit inside it, and the suburbs' blocks can be broken. */
public class SuburbHousesClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void shot(ClientGameTestContext ctx, String n) {
        ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private void at(TestServerContext s, ClientGameTestContext ctx, double x, double y, double z, float yaw, float pitch) {
        s.runCommand(String.format("execute in backrooms:clock run tp @p %f %f %f %f %f", x, y, z, yaw, pitch));
        ctx.waitTicks(25);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            // the suburbs' blocks all break
            server.runOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                for (var b : new net.minecraft.world.level.block.Block[]{ClockBlocks.SUBURB_GRASS, ClockBlocks.SUBURB_FOLIAGE, ClockBlocks.ASPHALT, ClockBlocks.SIDEWALK, ClockBlocks.ROAD_LINE,
                        ClockBlocks.STREET_LAMP, ClockBlocks.LAMP_POLE, ClockBlocks.TUNNEL_WALL, ClockBlocks.TUNNEL_FLOOR, ClockBlocks.STUCCO})
                    check(b.defaultBlockState().getDestroySpeed(L, BlockPos.ZERO) > 0, b + " can't be broken");
            });
            int[] cells = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 0.5, 80, 0.5, 0);
                int n = 0;
                for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) {
                    int k = Suburb.kind(L.getSeed(), i, j);
                    Suburb.build(L, i, j);
                    if (k == 2 || k == 3 || k == 6) n++;
                }
                for (int cx = -3 * 4; cx < 4 * 4; cx++) for (int cz = -3 * 4; cz < 4 * 4; cz++) L.setChunkForced(cx, cz, true);
                return new int[]{n};
            });
            ctx.waitTicks(400);
            System.out.println("[houses] built, " + cells[0] + " house-bearing cells");
            String report = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                SuburbData data = SuburbData.get(L);
                List<SuburbData.Point> homes = data.near("home", BlockPos.ZERO, 400);
                int ok = 0, bad = 0, upper = 0, upperOk = 0;
                StringBuilder why = new StringBuilder();
                for (SuburbData.Point h : homes) {
                    BlockPos home = h.pos();
                    // room to stand, on a floor
                    ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.COMMAND);
                    e.setPos(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
                    if ((!L.getBlockState(home).getCollisionShape(L, home).isEmpty() && L.getBlockState(home).getCollisionShape(L, home).max(net.minecraft.core.Direction.Axis.Y) > 0.2) || !L.getBlockState(home.above()).getCollisionShape(L, home.above()).isEmpty() || !L.getBlockState(home.above(2)).getCollisionShape(L, home.above(2)).isEmpty() || L.getBlockState(home.below()).getCollisionShape(L, home.below()).isEmpty()) {
                        bad++;
                        if (bad < 3) System.out.println("[houses] nospace debug at " + home.toShortString() + ": " + L.getBlockState(home) + " / below " + L.getBlockState(home.below()) + " / above " + L.getBlockState(home.above()) + " box " + e.getBoundingBox() + " free " + L.noCollision(e, e.getBoundingBox()));
                        if (bad < 2) for (int dy = 0; dy <= 4; dy++) { StringBuilder sb = new StringBuilder("[houses] y+" + dy + ": "); for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) { var st = L.getBlockState(home.offset(dx, dy, dz)); sb.append(st.isAir() ? "." : st.is(Blocks.OAK_PLANKS) ? "P" : "#"); } System.out.println(sb); }
                        if (why.length() < 600) why.append(" nospace@").append(home.toShortString());
                        continue;
                    }
                    // the front door: the spruce door nearest the home point
                    BlockPos door = null;
                    for (BlockPos q : BlockPos.betweenClosed(home.offset(-8, -1, -8), home.offset(8, 3, 8)))
                        if (L.getBlockState(q).is(Blocks.SPRUCE_DOOR) && L.getBlockState(q).getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                                && (door == null || q.distSqr(home) < door.distSqr(home))) door = q.immutable();
                    if (door == null) { bad++; why.append(" nodoor@").append(home.toShortString()); continue; }
                    BlockPos start = null;
                    for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        BlockPos q = door.relative(d, 3);
                        if (start == null || q.distSqr(home) > start.distSqr(home)) start = q;
                    }
                    e.setPos(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
                    L.addFreshEntity(e);
                    e.setOnGround(true);
                    var path = e.getNavigation().createPath(home, 1);
                    boolean reach = path != null && path.canReach();
                    if (!reach && why.length() < 100) {
                        System.out.println("[houses] debug door " + door.toShortString() + " " + L.getBlockState(door) + " path " + path + (path != null ? " end " + path.getEndNode() + " n=" + path.getNodeCount() : ""));
                        for (int dz = -9; dz <= 9; dz++) { StringBuilder sb = new StringBuilder(); for (int dx = -9; dx <= 9; dx++) { BlockPos q = new BlockPos(door.getX() + dx, door.getY(), door.getZ() + dz); var st = L.getBlockState(q); sb.append(st.isAir() ? (L.getBlockState(q.below()).isAir() ? '_' : '.') : st.getBlock() instanceof DoorBlock ? 'D' : '#'); } System.out.println("[houses] " + sb); }
                    }
                    if (reach) ok++; else { bad++; if (why.length() < 600) why.append(" noreach@").append(home.toShortString()).append("<-").append(start.toShortString()); }
                    // upstairs (for the player; the residents live on the ground floor): five steps climbing one block each, headroom over every step, a floor at the top
                    java.util.List<BlockPos> steps = new java.util.ArrayList<>();
                    for (BlockPos q : BlockPos.betweenClosed(home.offset(-8, 0, -8), home.offset(8, 8, 8)))
                        if (L.getBlockState(q).getBlock() instanceof StairBlock) steps.add(q.immutable());
                    if (!steps.isEmpty()) {
                        steps.sort(java.util.Comparator.comparingInt(BlockPos::getY));
                        upper++;
                        boolean good = steps.size() == 5;
                        for (int i = 0; i < steps.size() && good; i++) {
                            BlockPos q = steps.get(i);
                            if (q.getY() != home.getY() + i) good = false;
                            for (int hh = 1; hh <= 3; hh++) if (!L.getBlockState(q.above(hh)).getCollisionShape(L, q.above(hh)).isEmpty()) good = false;
                            if (i > 0 && Math.abs(q.getX() - steps.get(i - 1).getX()) + Math.abs(q.getZ() - steps.get(i - 1).getZ()) != 1) good = false;
                        }
                        if (good) {                                           // a floor to step onto, with room above it
                            BlockPos t = steps.get(4), prev = steps.get(3);
                            BlockPos land = t.offset(t.getX() - prev.getX(), 0, t.getZ() - prev.getZ());
                            if (L.getBlockState(land).getCollisionShape(L, land).isEmpty()) good = false;
                            for (int hh = 1; hh <= 3; hh++) if (!L.getBlockState(land.above(hh)).getCollisionShape(L, land.above(hh)).isEmpty()) good = false;
                        }
                        if (good) upperOk++; else why.append(" noupstairs@").append(steps.get(0).toShortString());
                    }
                    e.discard();
                }
                return "homes " + homes.size() + ", walk in ok " + ok + ", bad " + bad + ", with an upper floor " + upper + " (reachable " + upperOk + ")" + why;
            });
            System.out.println("[houses] " + report);
            check(!report.contains(" nospace@") && !report.contains(" noreach@") && !report.contains(" nodoor@") && !report.contains(" noupstairs@"), report);
            // photos: the house from the street, the open front door, the hall with its stair
            double[] v = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                List<SuburbData.Point> homes = SuburbData.get(L).near("home", BlockPos.ZERO, 400);
                for (int pass = 0; pass < 2; pass++)
                    for (SuburbData.Point h : homes) {
                        BlockPos home = h.pos(), door = null;
                        boolean stairs = false;
                        for (BlockPos q : BlockPos.betweenClosed(home.offset(-8, 0, -8), home.offset(8, 8, 8))) if (L.getBlockState(q).getBlock() instanceof StairBlock) stairs = true;
                        if (pass == 0 && !stairs) continue;
                        for (BlockPos q : BlockPos.betweenClosed(home.offset(-8, -1, -8), home.offset(8, 3, 8)))
                            if (L.getBlockState(q).is(Blocks.SPRUCE_DOOR) && L.getBlockState(q).getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                                    && (door == null || q.distSqr(home) < door.distSqr(home))) door = q.immutable();
                        if (door == null) continue;
                        net.minecraft.core.Direction out = L.getBlockState(door.relative(net.minecraft.core.Direction.NORTH, 2)).isAir() ? net.minecraft.core.Direction.NORTH : null;
                        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {              // outside is the way with open air for three blocks and the home point the other way
                            if (door.relative(d, 3).distSqr(home) > door.relative(d.getOpposite(), 3).distSqr(home)) out = d;
                        }
                        // open both leaves of the double door for the picture
                        for (int dx = -1; dx <= 2; dx++) for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                            BlockPos q = door.relative(d, dx);
                            var st = L.getBlockState(q);
                            if (st.is(Blocks.SPRUCE_DOOR) && st.getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
                                L.setBlock(q, st.setValue(DoorBlock.OPEN, true), 10);
                                L.setBlock(q.above(), L.getBlockState(q.above()).setValue(DoorBlock.OPEN, true), 10);
                            }
                        }
                        return new double[]{door.getX() + 0.5, door.getY(), door.getZ() + 0.5, out.getStepX(), out.getStepZ(), home.getX() + 0.5, home.getY(), home.getZ() + 0.5};
                    }
                return new double[8];
            });
            System.out.println("[houses] photographing the door at " + v[0] + " " + v[1] + " " + v[2] + " facing out " + v[3] + "," + v[4]);
            double yawOut = Math.toDegrees(Math.atan2(v[3], -v[4]));             // the camera looks back along -out, towards the door
            at(server, ctx, v[0] + v[3] * 7, v[1] + 0.0, v[2] + v[4] * 7, (float) yawOut, 6);
            shot(ctx, "houses_front_door_open");
            at(server, ctx, v[0] + v[3] * 2.5, v[1] + 0.0, v[2] + v[4] * 2.5, (float) yawOut, 10);
            shot(ctx, "houses_through_the_door");
            at(server, ctx, v[5], v[6], v[7], (float) (yawOut + 90), 8);
            shot(ctx, "houses_inside");
            at(server, ctx, v[5], v[6], v[7], (float) (yawOut - 90), 8);
            shot(ctx, "houses_inside_other_way");
        }
    }
}
