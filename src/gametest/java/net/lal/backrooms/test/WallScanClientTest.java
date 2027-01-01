package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.ArchBlock;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.DoorFrameBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Counts what is wrong with the walls of the Level 0 that is built now (28 Dec), to find out why. It reports; it doesn't fail. */
public class WallScanClientTest implements FabricClientGameTest {
    static final int N = 6;
    static final Map<String, List<BlockPos[]>> found = new LinkedHashMap<>();       // what: {the place, where it's seen from}
    static final Map<String, Integer> atEdge = new LinkedHashMap<>();

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            sp.getConnection().waitForChunksRender();
            server.runCommand("time set 6000");
            server.runCommand("gamemode spectator @a");
            server.runCommand("effect give @a night_vision infinite 0 true");
            for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
                int tx = 80 + i, tz = 80 + j;
                server.runOnServer(s -> {
                    ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                    BackroomsGenerator.generateFloor(L, tx, tz, 0, 64, null, RandomSource.create(tx * 991L + tz));
                });
            }
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                long t0 = System.nanoTime();
                for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) scan(L, (80 + i) * BackroomsGenerator.TILE, 64, (80 + j) * BackroomsGenerator.TILE);
                System.out.println("[scan] " + N * N + " sections read in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
            });
            for (var e : found.entrySet())
                System.out.printf("[scan] %-34s %5d  (%.1f a section; %d of them on a section's edge)%n", e.getKey(), e.getValue().size(), e.getValue().size() / (double) (N * N), atEdge.getOrDefault(e.getKey(), 0));
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            int n = 0;
            for (var e : found.entrySet()) {
                List<BlockPos[]> at = e.getValue();
                for (int k = 0; k < 2 && k < at.size(); k++) {
                    BlockPos[] a = at.get((int) ((k + .4) / 2 * at.size()));
                    double dx = a[0].getX() - a[1].getX(), dz = a[0].getZ() - a[1].getZ();
                    server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(BackroomsDims.LEVEL0), a[1].getX() + .5, a[1].getY(), a[1].getZ() + .5,
                            Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)), 0, false));
                    ctx.waitTicks(30);
                    sp.getConnection().waitForChunksRender();
                    ctx.waitTicks(10);
                    ctx.takeScreenshot(TestScreenshotOptions.of("scan_" + n + "_" + k).withSize(1200, 750).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
                }
                n++;
            }
            System.out.println("[scan] done");
        } finally {
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    static boolean wall(BlockState s) { return BackroomsMod.isWallpaper(s) || s.getBlock() instanceof DoorFrameBlock || s.getBlock() instanceof ArchBlock; }

    static int paper(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof DoorFrameBlock f) return f.paper;
        int i = BackroomsMod.WALLPAPERS.indexOf(b);
        if (i < 0) i = BackroomsMod.BASEBOARDS.indexOf(b);
        if (i < 0) i = BackroomsMod.CROWNS.indexOf(b);
        return i;
    }

    static void add(String what, BlockPos at, Direction from, int ox, int oz) {
        found.computeIfAbsent(what, k -> new ArrayList<>()).add(new BlockPos[]{at, at.relative(from, 4)});
        int x = at.getX() - ox, z = at.getZ() - oz;
        if (x <= 1 || z <= 1 || x >= BackroomsGenerator.TILE - 1 || z >= BackroomsGenerator.TILE - 1) atEdge.merge(what, 1, Integer::sum);
    }

    /** One section's main floor, where its floor is at the main height. */
    static void scan(ServerLevel L, int ox, int y0, int oz) {
        int S = BackroomsGenerator.SIZE;
        BlockState[][][] b = new BlockState[S][16][S];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) for (int y = 0; y < 16; y++) b[x][y][z] = L.getBlockState(p.set(ox + x, y0 + y, oz + z));
        int[][] a = new int[S][S];                                                                  // how much air stands on the floor (0: a wall, or something in the way)
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) while (a[x][z] < 14 && b[x][a[x][z] + 1][z].isAir()) a[x][z]++;
        for (int axis = 0; axis < 2; axis++) {
            int ux = axis == 0 ? 1 : 0, uz = 1 - ux;                                               // along the wall
            Direction out = axis == 0 ? Direction.SOUTH : Direction.EAST;
            for (int x = 2; x < S - 12; x++)
                for (int z = 2; z < S - 12; z++) {
                    // an opening: wall, 1 to 8 open, wall; open floor before and behind; and its top is lower than the room's on at least one side
                    if (a[x][z] != 0 || !wall(b[x][1][z]) || a[x + ux][z + uz] < 2) continue;
                    int n = 1;
                    while (n <= 8 && a[x + ux * n][z + uz * n] >= 2) n++;
                    if (n > 8) continue;
                    int ex = x + ux * n, ez = z + uz * n;
                    boolean through = a[ex][ez] == 0;
                    int lo = 99, hi = 0, tall = 0;
                    for (int k = 1; k < n; k++) {
                        int cx = x + ux * k, cz = z + uz * k, f = a[cx + uz][cz + ux], g = a[cx - uz][cz - ux];
                        if (f < 2 || g < 2) through = false;
                        lo = Math.min(lo, a[cx][cz]);
                        hi = Math.max(hi, a[cx][cz]);
                        tall = Math.max(tall, Math.max(f, g));
                    }
                    // it's a hole in a wall, not a hall: the walls either side don't run on both ways out
                    boolean hall = a[x + uz][z + ux] == 0 && a[ex + uz][ez + ux] == 0 || a[x - uz][z - ux] == 0 && a[ex - uz][ez - ux] == 0;
                    if (!through || hall || lo >= tall) continue;
                    BlockPos at = new BlockPos(ox + x + ux, y0 + 1, oz + z + uz);
                    if (wall(b[ex][1][ez])) {
                        add("(all openings in walls)", at, out, ox, oz);
                        if (lo != hi) add("opening with an uneven top", at, out, ox, oz);
                        boolean bare = false, frame = n > 3;
                        for (int k = 1; k < n; k++) {
                            BlockState top = b[x + ux * k][a[x + ux * k][z + uz * k] + 1][z + uz * k];
                            if (!wall(top)) bare = true;
                            if (top.getBlock() instanceof DoorFrameBlock) frame = true;
                        }
                        if (bare) add("opening with ceiling for its top", at, out, ox, oz);
                        if (!frame) add("opening with no frame", at, out, ox, oz);
                    }
                    if (n == 2 || n == 3) {                                                          // and another right beside it: a single post between
                        if (a[ex + ux][ez + uz] >= 2 && a[ex + uz][ez + ux] >= 2 && a[ex - uz][ez - ux] >= 2) add("single post between two openings", at, out, ox, oz);
                    }
                }
        }
        for (int x = 1; x < S - 1; x++)
            for (int z = 1; z < S - 1; z++) {
                if (a[x][z] != 0) {
                    BlockState top = b[x][a[x][z] + 1][z];
                    if (a[x][z] >= 14) add("no ceiling", new BlockPos(ox + x, y0 + 1, oz + z), Direction.EAST, ox, oz);
                    continue;
                }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ(), f = a[nx][nz];
                    if (f < 2) continue;
                    BlockPos at = new BlockPos(ox + x, y0 + 1, oz + z);
                    boolean line = false, foreign = false, gap = false;
                    if (!wall(b[x][1][z])) continue;
                    for (int y = 1; y <= Math.min(f, 13); y++) {
                        Block k = b[x][y][z].getBlock();
                        if (BackroomsMod.CROWNS.contains(k) && y < f) line = true;
                        if (BackroomsMod.BASEBOARDS.contains(k) && y > 1) line = true;
                        if (b[x][y][z].isAir()) gap = true;
                        else if (!wall(b[x][y][z]) && b[x][y][z].isSolidRender()) foreign = true;
                    }
                    if (line) add("molding or board across a wall", at, d, ox, oz);
                    if (gap) add("hole or missing block above", at, d, ox, oz);
                    if (foreign) add("something else in the wall", at, d, ox, oz);
                    if (f <= 13 && !BackroomsMod.CROWNS.contains(b[x][f][z].getBlock()) && wall(b[x][f][z]) && !(b[x][f][z].getBlock() instanceof DoorFrameBlock) && !(b[x][f][z].getBlock() instanceof ArchBlock) && f > 2)
                        add("no molding at the ceiling", at, d, ox, oz);
                    Direction r = d.getClockWise();
                    int rx = x + r.getStepX(), rz = z + r.getStepZ();
                    if (rx > 0 && rz > 0 && rx < S && rz < S && a[rx][rz] == 0 && wall(b[rx][1][rz]) && a[Math.min(S - 1, Math.max(0, rx + d.getStepX()))][Math.min(S - 1, Math.max(0, rz + d.getStepZ()))] >= 2
                            && paper(b[x][1][z]) != paper(b[rx][1][rz])) add("paper changes along a flat wall", at, d, ox, oz);
                }
            }
    }
}
