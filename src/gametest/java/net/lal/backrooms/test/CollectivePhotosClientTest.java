package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBlocks;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.collective.CollectiveBuilder.Landmark;
import net.lal.backrooms.collective.CollectiveBuilder.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Her photographs in the Collective: more of them in the tunnels, and now some on the main level, in the wards, the institutions and
 * the concrete halls (and only there). Each one hangs on a wall at eye height, over a floor, facing into a room; they're photographed.
 */
public class CollectivePhotosClientTest implements FabricClientGameTest {
    static final Style[] HANG = {Style.WARD, Style.INSTITUTION, Style.BULBS, Style.DARK};
    static final Style[] NOT = {Style.MINE, Style.PLAZA, Style.CISTERN};

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Collective.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            long seed = server.computeOnServer(s -> Collective.level(s).getSeed());
            check(CollectiveBuilder.PHOTO_ODDS == 5, "the tunnels' photo odds should be 1 in 5, they're 1 in " + CollectiveBuilder.PHOTO_ODDS);
            check(CollectiveBuilder.UPSTAIRS_ODDS == 12, "the main level's photo odds should be 1 in 12");
            check(CollectiveBuilder.hangsPhotos(Style.WARD) && CollectiveBuilder.hangsPhotos(Style.INSTITUTION) && CollectiveBuilder.hangsPhotos(Style.BULBS) && CollectiveBuilder.hangsPhotos(Style.DARK)
                    && !CollectiveBuilder.hangsPhotos(Style.MINE) && !CollectiveBuilder.hangsPhotos(Style.PLAZA) && !CollectiveBuilder.hangsPhotos(Style.CISTERN) && !CollectiveBuilder.hangsPhotos(Style.VOID)
                    && !CollectiveBuilder.hangsPhotos(Style.PILLAR_HALL), "the wrong kinds of place hang photographs");

            List<int[]> used = new ArrayList<>();
            // ---- 1. forced: every kind of place that can hang one does, correctly
            for (Style st : HANG) {
                int[] sec = sector(seed, st, used);
                check(sec != null, "no " + st + " sector found");
                int cx0 = sec[0] * CollectiveBuilder.SECTOR + 2, cz0 = sec[1] * CollectiveBuilder.SECTOR + 2;
                List<BlockPos> found = server.computeOnServer(s -> {
                    ServerLevel L = Collective.level(s);
                    CollectiveBuilder.forceUpstairs = true;
                    for (int i = cx0; i < cx0 + 3; i++) for (int j = cz0; j < cz0 + 3; j++) Collective.ensure(L, i, j);
                    CollectiveBuilder.forceUpstairs = false;
                    return photosIn(L, cx0, cz0, 3, CollectiveBuilder.MAIN + 2);
                });
                System.out.printf(Locale.ROOT, "[photos] %s: %d photographs upstairs in 9 cells (forced)%n", st, found.size());
                check(found.size() >= 3, st + ": only " + found.size() + " photographs upstairs in 9 cells (each cell should have one)");
                for (BlockPos q : found) {
                    String bad = server.computeOnServer(s -> checkHang(Collective.level(s), q));
                    check(bad == null, st + ": the photograph at " + q.toShortString() + " " + bad);
                }
                // photograph the first, from two blocks in front
                BlockPos q = found.get(0);
                Direction f = server.computeOnServer(s -> Collective.level(s).getBlockState(q).getValue(HorizontalDirectionalBlock.FACING));
                int back = server.computeOnServer(s -> clear(Collective.level(s), q, f, 2) ? 2 : 1);
                Vec3 eye = Vec3.atBottomCenterOf(q.relative(f, back)).add(0, -1, 0);
                server.runOnServer(s -> {
                    ServerLevel L = Collective.level(s);
                    L.setBlock(q.relative(f, 1).above(), net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState(), 3);
                });
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f", eye.x, eye.y, eye.z));
                ctx.waitTicks(30);
                look(ctx, server, eye, Vec3.atCenterOf(q));
                ctx.waitTicks(10);
                ctx.takeScreenshot(TestScreenshotOptions.of("upstairs_" + st.name().toLowerCase(Locale.ROOT)).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/photos")));
            }

            // ---- 2. the other kinds of place never do, even forced
            for (Style st : NOT) {
                int[] sec = sector(seed, st, used);
                if (sec == null) continue;
                int cx0 = sec[0] * CollectiveBuilder.SECTOR + 2, cz0 = sec[1] * CollectiveBuilder.SECTOR + 2;
                List<BlockPos> found = server.computeOnServer(s -> {
                    ServerLevel L = Collective.level(s);
                    CollectiveBuilder.forceUpstairs = true;
                    for (int i = cx0; i < cx0 + 2; i++) for (int j = cz0; j < cz0 + 2; j++) Collective.ensure(L, i, j);
                    CollectiveBuilder.forceUpstairs = false;
                    return photosIn(L, cx0, cz0, 2, CollectiveBuilder.MAIN + 2);
                });
                System.out.printf(Locale.ROOT, "[photos] %s: %d photographs upstairs (should be none)%n", st, found.size());
                check(found.isEmpty(), st + " shouldn't hang photographs, found " + found.size());
            }

            // ---- 3. the real odds: a block of 7 x 7 cells in one sector of a kind that can hang them, nothing forced
            int[] sec = sector(seed, Style.BULBS, used);
            if (sec == null) sec = sector(seed, Style.DARK, used);
            check(sec != null, "no sector left for the odds");
            int cx0 = sec[0] * CollectiveBuilder.SECTOR, cz0 = sec[1] * CollectiveBuilder.SECTOR;
            int[] counts = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                int tunnels = CollectiveBuilder.photosPlaced, up = CollectiveBuilder.photosUpstairs;
                for (int i = cx0; i < cx0 + 7; i++) for (int j = cz0; j < cz0 + 7; j++) Collective.ensure(L, i, j);
                return new int[]{CollectiveBuilder.photosPlaced - tunnels, CollectiveBuilder.photosUpstairs - up};
            });
            System.out.printf(Locale.ROOT, "[photos] 49 cells, nothing forced: %d in the tunnels (1 in 5 would be about 10), %d upstairs (1 in 12 would be about 4)%n", counts[0], counts[1]);
            check(counts[0] >= 3 && counts[0] <= 22, "the tunnels' photographs are way off 1 cell in 5: " + counts[0] + " in 49 cells");
            check(counts[1] <= 14, "far too many photographs upstairs: " + counts[1] + " in 49 cells");
            System.out.println("[photos] all good");
        }
    }

    /** The next sector (nearest the origin, not yet used) of this style with no landmark in it. */
    static int[] sector(long seed, Style st, List<int[]> used) {
        for (int d = 0; d < 60; d++)
            for (int sx = -d; sx <= d; sx++)
                for (int sz = -d; sz <= d; sz++) {
                    if (Math.max(Math.abs(sx), Math.abs(sz)) != d || CollectiveBuilder.style(seed, sx, sz) != st || CollectiveBuilder.landmark(seed, sx, sz) != Landmark.NONE) continue;
                    boolean taken = false;
                    for (int[] u : used) taken |= u[0] == sx && u[1] == sz;
                    if (taken) continue;
                    used.add(new int[]{sx, sz});
                    return new int[]{sx, sz};
                }
        return null;
    }

    static List<BlockPos> photosIn(ServerLevel L, int cx0, int cz0, int n, int y) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(cx0 * 32, y, cz0 * 32), new BlockPos((cx0 + n) * 32 - 1, y, (cz0 + n) * 32 - 1)))
            if (L.getBlockState(q).is(CollectiveBlocks.MOMO_PHOTO)) out.add(q.immutable());
        return out;
    }

    /** What's wrong with how this photograph hangs, or null: it's on a wall, over a floor, facing air. */
    static String checkHang(ServerLevel L, BlockPos q) {
        Direction f = L.getBlockState(q).getValue(HorizontalDirectionalBlock.FACING);
        if (!L.getBlockState(q.relative(f.getOpposite())).isSolidRender()) return "isn't against a solid wall";
        if (!L.getBlockState(q.relative(f)).isAir()) return "has something in front of it";
        if (!L.getBlockState(q.below(2)).isSolidRender()) return "has no floor under it";
        return null;
    }

    static boolean clear(ServerLevel L, BlockPos q, Direction f, int n) {
        for (int k = 1; k <= n; k++) {
            BlockPos p = q.relative(f, k);
            if (!L.getBlockState(p).isAir() || !L.getBlockState(p.below()).isAir() || !L.getBlockState(p.below(2)).isSolidRender()) return false;
        }
        return true;
    }

    static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 eye, Vec3 at) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y, eye.z, yaw, pitch));
        ctx.waitTicks(3);
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
