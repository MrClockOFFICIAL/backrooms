package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddDocs;
import net.lal.backrooms.rdd.RddInstall;
import net.lal.backrooms.rdd.RddMultiblock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * The build guide's pictures: each tier of the Reality Displacement Device built exactly as the blueprint shows (with the cradle),
 * checked by the game as complete, and photographed; and the guide book itself, opened to its blueprint pages.
 */
public class RddGuideClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode spectator @p");
            ctx.waitTicks(10);
            ctx.getInput().pressKey(o -> o.keyToggleGui);                         // no HUD in the pictures
            for (int t = 1; t <= 3; t++) {
                int tier = t;
                BlockPos o = new BlockPos(400 + t * 40, -60, 400);
                String problems = server.computeOnServer(s -> {
                    BlockPos comp = RddClientTest.build(s.overworld(), o, tier);
                    for (BlockPos q : RddMultiblock.cradleCells(o, Direction.Axis.X)) s.overworld().setBlock(q, RddInstall.RING_FRAME.defaultBlockState(), Block.UPDATE_ALL);
                    var f = RddMultiblock.check(s.overworld(), comp);
                    return f.valid && f.cradled() && f.tier == tier ? "" : "valid " + f.valid + " cradled " + f.cradled() + " tier " + f.tier + " " + f.problems.stream().map(c -> c.getString()).toList();
                });
                System.out.println("[guide] tier " + t + ": " + (problems.isEmpty() ? "complete" : problems));
                if (!problems.isEmpty()) throw new AssertionError("tier " + t + " built from the blueprint isn't complete: " + problems);
                // a three-quarter view from the front-left, and one straight on
                look(ctx, server, new Vec3(o.getX() - 7.5, o.getY() + 2, o.getZ() - 12.5), new Vec3(o.getX() + 4.5, o.getY() + 3.5, o.getZ()));
                shot(ctx, sp, "rdd_tier" + t + "_built");
                look(ctx, server, new Vec3(o.getX() + 4.5, o.getY() + 14, o.getZ() - 7.5), new Vec3(o.getX() + 4.5, o.getY(), o.getZ() - 1));
                shot(ctx, sp, "rdd_tier" + t + "_from_above");
            }
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            // the guide book, at its first blueprint and its steps
            for (int page : new int[]{0, 1, 2}) {
                ctx.runOnClient(mc -> {
                    Rdd.client.openDocument(RddDocs.GUIDE, false);
                    var scr = mc.gui.screen();
                    try {
                        var f = scr.getClass().getDeclaredField("page");
                        f.setAccessible(true);
                        f.setInt(scr, page);
                    } catch (ReflectiveOperationException e) {
                        throw new AssertionError(e);
                    }
                });
                ctx.waitTicks(3);
                ctx.takeScreenshot(TestScreenshotOptions.of("rdd_guide_page" + (page + 1)).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/guide")));
            }
            ctx.runOnClient(mc -> mc.gui.setScreen(null));

            // every page of every paper fits on the paper (13 lines, 204 pixels wide, in the game's own font)
            String tooLong = ctx.computeOnClient(mc -> {
                for (var d : RddDocs.ALL)
                    for (String pg : d.pages())
                        if (!pg.startsWith("[img:") && mc.font.split(net.minecraft.network.chat.Component.literal(pg), 204).size() > 13)
                            return d.title() + ": " + mc.font.split(net.minecraft.network.chat.Component.literal(pg), 204).size() + " lines";
                return "";
            });
            check(tooLong.isEmpty(), "a page doesn't fit: " + tooLong);
            System.out.println("[guide] all " + RddDocs.ALL.size() + " documents' pages fit; " + net.lal.backrooms.rdd.Lore.count() + " papers, "
                    + net.lal.backrooms.rdd.Lore.SERIES.size() + " stories " + net.lal.backrooms.rdd.Lore.SERIES.keySet());
            check(net.lal.backrooms.rdd.Lore.count() >= 120 && net.lal.backrooms.rdd.Lore.SERIES.size() >= 8, "too few papers or stories");
            // reading papers is remembered, and /backrooms papers counts it
            String summary = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var parts = net.lal.backrooms.rdd.Lore.SERIES.get("Ruth's Diary");
                net.lal.backrooms.rdd.Papers.opened(p, parts.get(0));
                net.lal.backrooms.rdd.Papers.opened(p, parts.get(2));
                net.lal.backrooms.rdd.Papers.opened(p, parts.get(2));                       // (twice: counted once)
                net.lal.backrooms.rdd.Papers.opened(p, net.lal.backrooms.rdd.Lore.FIRST);
                return net.lal.backrooms.rdd.Papers.read(p).size() + "|" + net.lal.backrooms.rdd.Papers.summary(p).getString();
            });
            System.out.println("[guide] papers: " + summary.replace("\n", " / "));
            check(summary.startsWith("3|"), "papers read weren't remembered right: " + summary.split("\\|")[0]);
            check(summary.contains("Ruth's Diary") && summary.contains("2/6") && summary.contains("3 of "), "the papers summary is wrong");
            server.runCommand("backrooms papers");
            ctx.waitTicks(5);
            System.out.println("[guide] all good");
        }
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 at, Vec3 target) {
        double dx = target.x - at.x, dy = target.y - (at.y + 1.62), dz = target.z - at.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", at.x, at.y, at.z, yaw, pitch));
        ctx.waitTicks(30);
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/guide")));
    }
}
