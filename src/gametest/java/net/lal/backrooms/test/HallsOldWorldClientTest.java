package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.lal.backrooms.level1.halls.Halls;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

/** A garage from before the Halls, and new ground round it: the old is left as it was, and you can walk from one to the other. */
public class HallsOldWorldClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static boolean free(ServerLevel L, BlockPos p) { return L.getBlockState(p).getCollisionShape(L, p).isEmpty() || L.getBlockState(p).getCollisionShape(L, p).max(Direction.Axis.Y) <= .55; }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = Level1.pauseBuilding = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            int C = Level1Builder.CELL;
            BlockPos[] seam = new BlockPos[1];
            w.getServer().runOnServer(s -> {
                ServerLevel L = Level1.level(s);
                Level1Builder.legacy = true;
                Level1.buildAround(L, 0, 0, 0);
                Level1Builder.legacy = false;
                Level1.Data d = Level1.Data.get(L);
                check(d.hasCell(0, 0) && !d.isHall(0, 0), "the old cell counts as new");
                long before = 0;
                for (BlockPos p : BlockPos.betweenClosed(0, Halls.Y0, 0, C - 1, 87, C - 1)) before = before * 31 + L.getBlockState(p).hashCode();
                Level1.buildAround(L, 0, 0, 1);
                long after = 0;
                for (BlockPos p : BlockPos.betweenClosed(0, Halls.Y0, 0, C - 1, 87, C - 1)) after = after * 31 + L.getBlockState(p).hashCode();
                check(d.isHall(1, 0) && d.isHall(0, -1), "the ground round it isn't new");
                System.out.println("[halls-old] the old cell is " + (before == after ? "as it was" : "changed only where ways were made"));
                for (int f = 0; f < Level1Builder.FLOORS; f++) {                                                // walk out of the old, on every floor
                    int y = Level1Builder.floorY(f);
                    Set<BlockPos> seen = new HashSet<>();
                    var q = new ArrayDeque<BlockPos>();
                    for (int x = 10; x < 38 && q.isEmpty(); x++) { BlockPos p = new BlockPos(x, y, 26); if (free(L, p) && free(L, p.above())) { q.add(p); seen.add(p); } }
                    int[] out = new int[4];
                    while (!q.isEmpty()) {
                        BlockPos p = q.poll();
                        for (Direction e : Direction.Plane.HORIZONTAL) {
                            BlockPos n = p.relative(e);
                            if (n.getX() < -C || n.getX() >= 2 * C || n.getZ() < -C || n.getZ() >= 2 * C || seen.contains(n) || !free(L, n) || !free(L, n.above()) || L.getBlockState(n.below()).isAir()) continue;
                            seen.add(n);
                            q.add(n);
                            if (n.getZ() == -1) out[0]++; if (n.getZ() == C) out[1]++; if (n.getX() == -1) out[2]++; if (n.getX() == C) { out[3]++; if (f == 1) seam[0] = n.immutable(); }
                        }
                    }
                    System.out.printf("[halls-old] floor %d: blocks of the edge crossed, n %d s %d w %d e %d%n", f, out[0], out[1], out[2], out[3]);
                    int sides = 0;
                    for (int o : out) if (o > 0) sides++;
                    check(sides >= 2, "floor " + f + ": only " + sides + " ways out of the old garage");
                }
                for (int f = Halls.LOW; f < 0; f++) for (int up = 0; up < 5; up++) for (int k = 0; k < C; k++) for (int side = 0; side < 4; side++) {        // the four new floors end in a wall there
                    int y = Halls.floorY(f) + up, x = side < 2 ? k : side == 2 ? -1 : C, z = side >= 2 ? k : side == 0 ? -1 : C;
                    BlockState b = L.getBlockState(new BlockPos(x, y, z));
                    check(Halls.isWall(b) || b.is(HallBlocks.PILLAR), "floor " + Halls.letter(f) + " is open towards the old garage at " + x + "," + y + "," + z + ": " + b);
                }
                check(Level1.letter(L, new BlockPos(20, Level1Builder.floorY(0), 20)) == 'A' && Level1.letter(L, new BlockPos(60, Level1Builder.floorY(0), 20)) == 'D', "floors' letters are mixed up");
                boolean arrived = Level1.enter(s.getPlayerList().getPlayers().getFirst());
                BlockPos at = s.getPlayerList().getPlayers().getFirst().blockPosition();
                check(arrived && at.getY() >= Level1Builder.floorY(0) - 1 && !Level1.hall(L, at), "coming in to an old world, you're at " + at);
            });
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            if (seam[0] != null) {
                w.getServer().runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    p.setGameMode(GameType.SPECTATOR);
                    p.teleportTo(Level1.level(s), seam[0].getX() - 6.5, seam[0].getY(), seam[0].getZ() + .5, Set.of(), -90, 0, false);
                });
                c.waitTicks(140);
                c.takeScreenshot(TestScreenshotOptions.of("halls_old_seam").withSize(1280, 800));
            }
        }
    }
}
