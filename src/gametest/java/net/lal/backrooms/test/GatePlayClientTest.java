package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.gate.GateBlocks;
import net.lal.backrooms.gate.GateBuild;
import net.lal.backrooms.gate.GateConfig;
import net.lal.backrooms.gate.GateMachine;
import net.lal.backrooms.gate.GateSim;
import net.lal.backrooms.gate.GateSim.Phase;
import net.lal.backrooms.gate.GateTravel;
import net.lal.backrooms.gate.client.GateScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * The new RDD played as a player plays it: survival, the real left mouse button on the computer's screen (all three of them), needles
 * brought in and held by clicking, the movement keys to walk in, out the other end, and back. Then the hard parts: a failure, the hole it
 * leaves, what comes out, mending it and sealing it.
 */
public class GatePlayClientTest implements FabricClientGameTest {
    private ClientGameTestContext ctx;
    private TestServerContext server;
    private BlockPos k, o;

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private GateMachine at(MinecraftServer s) { return (GateMachine) s.overworld().getBlockEntity(k); }
    private Phase phase() { return server.computeOnServer(s -> at(s).sim.phase); }
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    /** Clicks a named place on the computer's screen with the real mouse. */
    private void click(String name) {
        double[] p = ctx.computeOnClient(mc -> {
            check(mc.gui.screen() instanceof GateScreen, "the computer isn't on the screen (for \"" + name + "\")");
            int[] w = ((GateScreen) mc.gui.screen()).where(name);
            check(w != null, "nothing on the screen called " + name + ": " + ((GateScreen) mc.gui.screen()).names());
            return new double[]{w[0] * (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(), w[1] * (double) mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()};
        });
        ctx.getInput().setCursorPos(p[0], p[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }

    private void sit() {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 40", k.getX() + .5, k.getY(), k.getZ() + 2.0));
        ctx.waitTicks(8);
        ctx.getInput().pressKey(opt -> opt.keyUse);
        ctx.waitTicks(8);
        check(ctx.computeOnClient(mc -> mc.gui.screen() instanceof GateScreen), "using the computer opened nothing");
    }

    /** Plays the needles by clicking until it gets to a phase (or runs out of time). About three clicks a second, on what the screen shows. */
    private int hold(Phase until, String then, int most) {
        int clicks = 0;
        for (int t = 0; t < most; t++) {
            Phase p = phase();
            if (p == until) return clicks;
            check(p != Phase.ALARM, "it failed in good hands, on the way to " + until);
            String b = ctx.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof GateScreen s)) return "";
                double worst = 3;
                String w = "";
                for (int n = 0; n < 4; n++) { double d = s.needle(n) - s.green(n); if (Math.abs(d) > worst) { worst = Math.abs(d); w = (d > 0 ? "down" : "up") + n; } }
                return w;
            });
            if (!b.isEmpty()) { click(b); clicks++; }
            else if (then != null && p == Phase.RUNNING) click(then);
            ctx.waitTicks(6);
        }
        throw new AssertionError("never got to " + until + ": " + server.computeOnServer(s -> at(s).sim.phase + " strain " + at(s).sim.strain + " held " + at(s).sim.held));
    }

    private String where() { return server.computeOnServer(s -> me(s).level().dimension().identifier() + String.format(Locale.ROOT, " %.1f %.1f %.1f", me(s).getX(), me(s).getY(), me(s).getZ())); }

    private void shot(String n) { ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gate"))); }

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        GateConfig cfg = GateConfig.get();
        cfg.misfirePercent = new int[]{0, 0, 0};                              // (RddClientTest tries those)
        cfg.creatureEveryMin = 3;
        cfg.creatureEveryMax = 4;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            server = sp.getServer();
            for (String s : new String[]{"time set 6000", "gamerule doMobSpawning false", "gamemode survival @p", "effect give @p resistance 99999 255 true"}) server.runCommand(s);
            for (int t = 1; t <= 3; t++) {
                final int tier = t;
                o = new BlockPos(400 + t * 48, 120, 400);
                server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f", o.getX() + 6.5, o.getY() + 6, o.getZ() + 9.5));
                ctx.waitTicks(15);
                k = server.computeOnServer(s -> {
                    for (BlockPos q : BlockPos.betweenClosed(o.offset(-8, -1, -9), o.offset(18, -1, 14))) s.overworld().setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                    return GateBuild.build(s.overworld(), o, tier, false);
                });
                sp.getConnection().waitForChunksRender(false, 2400);
                ctx.waitTicks(25);
                // the tanks, filled by hand; without them it says so and doesn't start
                sit();
                click("start");
                ctx.waitTicks(10);
                check(phase() == Phase.OFF, "it started with no fuel and no water");
                ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
                ctx.waitTicks(5);
                check(ctx.computeOnClient(mc -> mc.gui.screen() == null), "Escape doesn't close the computer");
                server.runOnServer(s -> { for (BlockPos q : new BlockPos[]{at(s).frame.pump, at(s).frame.generator}) ((GateBlocks.TankEntity) s.overworld().getBlockEntity(q)).fill(500); });
                sit();
                if (t == 3) check(server.computeOnServer(s -> GateTravel.listed(me(s), 3).contains("level0")), "tier 3 doesn't list Level 0");
                server.runOnServer(s -> at(s).dest = "level0");
                click("start");
                ctx.waitTicks(10);
                check(phase() == Phase.PRIMING, "[tier " + t + "] Start did nothing: " + phase());
                int n = hold(Phase.OPEN, "open", 900);
                System.out.println("[gate] tier " + t + ": open after " + n + " clicks");
                shot("play_" + t + "_open_screen");
                ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
                // walk in, from in front
                server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 0", o.getX() + 4.5, o.getY() + 1, o.getZ() + 2.9));
                ctx.waitTicks(4);
                ctx.getInput().holdKey(opt -> opt.keyUp);
                String w = "";
                boolean in = false;
                for (int i = 0; i < 100 && !in; i++) { ctx.waitTick(); in = (w = where()).startsWith("backrooms:level0"); }
                ctx.getInput().releaseKey(opt -> opt.keyUp);
                check(in, "[tier " + t + "] walked into the hole and stayed where I was: " + w + ", " + phase());
                System.out.println("[gate] tier " + t + ": walked in, now at " + w);
                sp.getConnection().waitForChunksRender(false, 2400);
                BlockPos f = server.computeOnServer(s -> at(s).far());
                check(f != null, "no far end");
                check(server.computeOnServer(s -> s.getLevel(at(s).farDim()).getBlockState(f).is(GateBlocks.FAR)), "nothing to see at the far end");
                server.runOnServer(s -> { at(s).sim.timer = 0; at(s).sim.openFor = 0; });
                // step out of it, look, and step back in
                server.runOnServer(s -> { for (int n2 = 0; n2 < 4; n2++) at(s).sim.at[n2] = at(s).sim.band[n2]; at(s).sim.strain = 0; });
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos q = f.relative(d, 3);
                    if (server.computeOnServer(s -> { var L = s.getLevel(at(s).farDim()); for (int i = 1; i <= 3; i++) if (!L.getBlockState(f.relative(d, i)).getCollisionShape(L, f.relative(d, i)).isEmpty() || !L.getBlockState(f.relative(d, i).above()).getCollisionShape(L, f.relative(d, i).above()).isEmpty()) return false; return true; })) {
                        server.runCommand(String.format(Locale.ROOT, "execute as @p at @s run tp @s %.1f %d %.1f %.0f 0", q.getX() + .5, q.getY(), q.getZ() + .5, d.getOpposite().toYRot()));
                        break;
                    }
                }
                ctx.waitTicks(10);
                if (t == 1) shot("play_far_end");
                ctx.getInput().holdKey(opt -> opt.keyUp);
                boolean out = false;
                for (int i = 0; i < 100 && !out; i++) { ctx.waitTick(); out = (w = where()).startsWith("minecraft:overworld"); }
                ctx.getInput().releaseKey(opt -> opt.keyUp);
                check(out, "[tier " + t + "] walked into the far end and stayed there: " + w + " (far " + f + ")");
                double dist = server.computeOnServer(s -> me(s).position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(o).add(4, 0, 0)));
                check(dist < 8, "came back " + dist + " blocks from the ring");
                ctx.waitTicks(20);
                check(where().startsWith("minecraft:overworld"), "coming back out put me straight in again");
                check(server.computeOnServer(s -> GateTravel.research(me(s))) > 0, "the trip taught nothing");
                // the switch: with the hole held open, pulling it is a failure
                sp.getConnection().waitForChunksRender(false, 2400);
                sit();
                if (phase() == Phase.OPEN) click("off");
                for (int i = 0; i < 60 && phase() != Phase.ALARM; i++) ctx.waitTicks(2);
                check(phase() == Phase.ALARM, "[tier " + t + "] switching off a held hole did nothing: " + phase());
                if (t == 1) shot("play_alarm");
                ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
                server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 160 5", o.getX() + 4.5, o.getY() + 1, o.getZ() + 13.5));
                for (int i = 0; i < 120 && phase() != Phase.WILD; i++) ctx.waitTicks(2);
                check(phase() == Phase.WILD, "it never burst: " + phase());
                ctx.waitTicks(30);
                shot("play_" + t + "_burst");
                check(server.computeOnServer(s -> at(s).sim.hole() && at(s).frame.burnt.size() >= 2 && at(s).frame.whole), "after a burst there should be a hole, a whole ring and burnt pieces");
                int before = server.computeOnServer(s -> { int m = 0; for (BlockPos q : BlockPos.betweenClosed(o.offset(-8, -1, -9), o.offset(18, -1, 14))) if (s.overworld().getBlockState(q).isAir()) m++; return m; });
                check(before > 5, "the burst broke nothing (" + before + ")");
                // something comes out
                String came = "";
                for (int i = 0; i < 130 && came.isEmpty(); i++) { ctx.waitTicks(5); came = server.computeOnServer(s -> at(s).cameOut(s.overworld())); }
                check(!came.isEmpty(), "nothing ever came out of it");
                System.out.println("[gate] tier " + t + ": burst broke " + before + " of the floor; out came " + came);
                check(server.computeOnServer(s -> at(s).loose()) <= 3, "too many out at once");
                cfg.creaturesAtOnce = 0;
                server.runCommand("kill @e[type=!minecraft:player]");
                // mend it with the right things in hand, start it, seal it
                server.runOnServer(s -> {
                    for (BlockPos q : BlockPos.betweenClosed(o.offset(-8, -1, -9), o.offset(18, -1, 14))) if (s.overworld().getBlockState(q).isAir()) s.overworld().setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                    for (BlockPos q : java.util.List.copyOf(at(s).frame.burnt)) {
                        var st = s.overworld().getBlockState(q);
                        var m = (GateBlocks.Burns) st.getBlock();
                        me(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(m.mendedWith(), 16));
                        me(s).gameMode.useItemOn(me(s), s.overworld(), me(s).getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(q), net.minecraft.core.Direction.SOUTH, q, false));
                        check(me(s).getMainHandItem().getCount() == 16 - m.mendCost(), "mending took " + (16 - me(s).getMainHandItem().getCount()));
                    }
                    me(s).getInventory().clearContent();
                });
                ctx.waitTicks(25);
                check(server.computeOnServer(s -> at(s).frame.ready()), "mended, and still not ready: " + server.computeOnServer(s -> at(s).frame.problems.stream().map(x -> x.getString()).toList().toString()));
                sit();
                click("start");
                ctx.waitTicks(10);
                check(phase() == Phase.PRIMING, "it won't start with a hole in it: " + phase());
                n = seal();
                System.out.println("[gate] tier " + t + ": sealed after " + n + " clicks");
                ctx.waitTicks(25);
                check(!server.computeOnServer(s -> at(s).sim.hole()), "sealed, and the hole's still there");
                click("off");
                ctx.waitTicks(10);
                check(phase() == Phase.OFF, "Off didn't turn it off: " + phase());
                ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
                cfg.creaturesAtOnce = 3;
            }
        }
    }

    private int seal() {
        int n = 0;
        for (int t = 0; t < 900; t++) {
            if (!server.computeOnServer(s -> at(s).sim.wild)) return n;
            final int turn = t;
            String b = ctx.computeOnClient(mc -> {
                GateScreen s = (GateScreen) mc.gui.screen();
                double worst = 3;
                String w = "";
                for (int i = 0; i < 4; i++) { double d = s.needle(i) - s.green(i); if (Math.abs(d) > worst) { worst = Math.abs(d); w = (d > 0 ? "down" : "up") + i; } }
                return w.isEmpty() && s.phase() == Phase.RUNNING ? "close" : w;
            });
            if (!b.isEmpty()) { click(b); n++; }
            ctx.waitTicks(6);
        }
        throw new AssertionError("couldn't seal it: " + server.computeOnServer(s -> at(s).sim.phase + " strain " + at(s).sim.strain + " held " + at(s).sim.held));
    }
}
