package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.rdd.RddConfig;
import net.lal.backrooms.rdd.RddController;
import net.lal.backrooms.rdd.client.DesktopScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The research computer, used the way a person uses it: the real mouse and keyboard on the real screen. Boot, the power switch,
 * both sliders, the Start menu, every program's window (minimise, drag, close), the burner's text boxes and buttons, the overwrite
 * question, the emergency button, the icons, Escape. Everything is checked against the machine on the server, and run again at
 * the GUI scales a smaller window or a higher setting gives.
 */
public class DesktopUiClientTest implements FabricClientGameTest {
    static final int ESC = 256;
    static final String LINK = "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC";
    /**
     * {window width, window height, GUI scale (0: auto)}: the sizes people really play at. (The game never makes the GUI smaller than
     * 320 x 240, so 640 x 480 at scale 2 is the smallest there is: the desktop is drawn smaller to fit it.)
     */
    static final int[][] COMBOS = {{854, 480, 0}, {640, 480, 2}, {1280, 720, 3}, {1366, 768, 3}, {1920, 1080, 3}, {1920, 1080, 4}, {2560, 1440, 5}};
    int failures;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        RddConfig.get().activationSeconds = new int[]{5, 5, 5};
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p resistance 99999 255 true");
            ctx.waitTicks(10);
            BlockPos o = new BlockPos(1500, 100, 600);
            server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d", o.getX() + 4, o.getY() + 3, o.getZ() - 8));
            ctx.waitTicks(20);
            BlockPos comp = server.computeOnServer(s -> RddClientTest.build(s.overworld(), o, 1));
            server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d", o.getX() + 4, o.getY(), o.getZ() - 8));
            ctx.waitTicks(10);
            server.runOnServer(s -> check(ctl(s, comp).insertCassette(new ItemStack(Cassettes.BLANK, 5), player(s)), "the blank tape didn't go in"));

            for (int[] combo : COMBOS) {
                int scale = combo[2];
                ctx.getInput().resizeWindow(combo[0], combo[1]);
                ctx.waitTicks(10);
                ctx.runOnClient(mc -> {
                    mc.options.guiScale().set(scale);                                 // (the option, so it holds when a screenshot resizes the window and back)
                    mc.resizeGui();
                });
                ctx.waitTicks(5);
                int[] size = ctx.computeOnClient(mc -> new int[]{mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()});
                System.out.println("[ui] ===== window " + combo[0] + " x " + combo[1] + ", GUI scale " + (scale == 0 ? "auto" : scale) + ": " + size[0] + " x " + size[1] + " =====");
                use(ctx, server, comp, combo[0] + "x" + combo[1] + (scale == 0 ? "auto" : "s" + scale));
                ctx.setScreen(() -> null);
                ctx.waitTicks(5);
            }
            System.out.println("[ui] failures: " + failures);
            check(failures == 0, failures + " things in the computer's UI didn't work (see [ui] FAIL lines)");
            System.out.println("[ui] all good");
        }
    }

    void use(ClientGameTestContext ctx, TestServerContext server, BlockPos comp, String tag) {
        server.runOnServer(s -> {
            RddController c = ctl(s, comp);
            c.setting(player(s), "on", 0);
            c.setting(player(s), "power", 0);
            c.setting(player(s), "field", 0);
            c.ejectCassette(player(s));
            c.insertCassette(new ItemStack(Cassettes.BLANK, 1), player(s));
        });
        server.runOnServer(s -> ctl(s, comp).openDesktop(player(s)));
        ctx.waitTicks(10);
        ok(ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen), tag + ": the computer's screen didn't open");
        ok(!ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).isBooted()), tag + ": it was booted at once, with no boot screen");
        ctx.waitTicks(40);
        ok(ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).isBooted()), tag + ": it never finished booting");
        ok(has(ctx, "control"), tag + ": RDD CONTROL didn't open by itself after boot");
        shot(ctx, tag + "_1_booted");

        // ---- everything in RDD CONTROL has to be on the screen (inside its window) to be used
        for (String k : new String[]{"ctl:switch", "slider:power", "slider:field", "ctl:emergency", "ctl:diag"})
            ok(inside(ctx, k, "win:control"), tag + ": " + k + " isn't inside the RDD CONTROL window: " + show(rect(ctx, k)) + " vs " + show(rect(ctx, "win:control")));
        for (String k : new String[]{"start", "win:control", "icon:control", "icon:cameras"})
            ok(onScreen(ctx, k), tag + ": " + k + " is off the screen: " + show(rect(ctx, k)));

        // ---- the power switch
        click(ctx, "ctl:switch");
        ctx.waitTicks(4);
        ok(server.computeOnServer(s -> ctl(s, comp).on()), tag + ": the power switch didn't switch it on");
        ok(server.computeOnServer(s -> ctl(s, comp).powerPct()) == 100 && server.computeOnServer(s -> ctl(s, comp).fieldPct()) == 100,
                tag + ": switched on from nothing, it should start at full power with the field matched (power " + server.computeOnServer(s -> ctl(s, comp).powerPct()) + ", field " + server.computeOnServer(s -> ctl(s, comp).fieldPct()) + ")");
        click(ctx, "ctl:switch");
        ctx.waitTicks(4);
        ok(!server.computeOnServer(s -> ctl(s, comp).on()), tag + ": the power switch didn't switch it off again");
        // ---- sliders: click part-way, then drag, then drag past each end
        slideTo(ctx, "slider:power", 0.5);
        ctx.waitTicks(4);
        int p = server.computeOnServer(s -> ctl(s, comp).powerPct());
        ok(Math.abs(p - 60) <= 3, tag + ": the power slider's middle gave " + p + " (wanted about 60)");
        slideTo(ctx, "slider:power", 5.0);
        ctx.waitTicks(4);
        ok(server.computeOnServer(s -> ctl(s, comp).powerPct()) == 120, tag + ": dragging the power slider to the end gave " + server.computeOnServer(s -> ctl(s, comp).powerPct()));
        slideTo(ctx, "slider:power", -5.0);
        ctx.waitTicks(4);
        ok(server.computeOnServer(s -> ctl(s, comp).powerPct()) == 0, tag + ": dragging the power slider to the start gave " + server.computeOnServer(s -> ctl(s, comp).powerPct()));
        slideTo(ctx, "slider:field", 0.25);
        ctx.waitTicks(4);
        int f = server.computeOnServer(s -> ctl(s, comp).fieldPct());
        ok(Math.abs(f - 25) <= 3, tag + ": the field slider's quarter gave " + f);
        shot(ctx, tag + "_2_sliders");

        // ---- the keyboard works RDD CONTROL too: O switches, up/down move POWER, right/left move FIELD
        server.runOnServer(s -> { ctl(s, comp).setting(player(s), "on", 0); ctl(s, comp).setting(player(s), "power", 50); ctl(s, comp).setting(player(s), "field", 50); });
        ctx.waitTicks(6);
        ctx.getInput().pressKey(79);
        ctx.waitTicks(4);
        ok(server.computeOnServer(s -> ctl(s, comp).on()), tag + ": the O key didn't switch it on");
        ctx.getInput().pressKey(265);
        ctx.waitTicks(6);
        ok(server.computeOnServer(s -> ctl(s, comp).powerPct()) == 55, tag + ": the up arrow gave power " + server.computeOnServer(s -> ctl(s, comp).powerPct()) + " (wanted 55)");
        ctx.getInput().pressKey(264);
        ctx.waitTicks(6);
        ok(server.computeOnServer(s -> ctl(s, comp).powerPct()) == 50, tag + ": the down arrow gave power " + server.computeOnServer(s -> ctl(s, comp).powerPct()) + " (wanted 50)");
        ctx.getInput().pressKey(262);
        ctx.waitTicks(6);
        ok(server.computeOnServer(s -> ctl(s, comp).fieldPct()) == 55, tag + ": the right arrow gave field " + server.computeOnServer(s -> ctl(s, comp).fieldPct()) + " (wanted 55)");
        ctx.getInput().pressKey(263);
        ctx.waitTicks(6);
        ok(server.computeOnServer(s -> ctl(s, comp).fieldPct()) == 50, tag + ": the left arrow gave field " + server.computeOnServer(s -> ctl(s, comp).fieldPct()) + " (wanted 50)");
        ctx.getInput().pressKey(79);
        ctx.waitTicks(4);
        ok(!server.computeOnServer(s -> ctl(s, comp).on()), tag + ": the O key didn't switch it off again");
        // ... and RDD CONTROL says why when it's on with no power (and not otherwise)
        ok(!ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).hasHint()), tag + ": a hint showed up with it switched off");
        server.runOnServer(s -> { ctl(s, comp).setting(player(s), "field", 10); ctl(s, comp).setting(player(s), "on", 1); ctl(s, comp).setting(player(s), "power", 0); });
        ctx.waitTicks(6);
        ok(ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).hasHint()), tag + ": switched on with no power, RDD CONTROL said nothing about it");
        shot(ctx, tag + "_2b_hint");
        server.runOnServer(s -> { ctl(s, comp).setting(player(s), "on", 0); ctl(s, comp).setting(player(s), "power", 0); ctl(s, comp).setting(player(s), "field", 0); });
        ctx.waitTicks(6);

        // ---- the Start menu: opens, closes when Start is clicked again, closes when something else is, opens a program
        click(ctx, "start");
        ok(menu(ctx), tag + ": Start didn't open the menu");
        click(ctx, "start");
        ok(!menu(ctx), tag + ": Start didn't close the menu it had opened");
        click(ctx, "start");
        ok(menu(ctx), tag + ": Start didn't open the menu a second time");
        shot(ctx, tag + "_3_start_menu");
        click(ctx, "menu:burner");
        ok(!menu(ctx) && has(ctx, "burner"), tag + ": the menu's Cassette Burner didn't open it (menu open " + menu(ctx) + ", window " + has(ctx, "burner") + ")");
        click(ctx, "start");
        ok(menu(ctx), tag + ": the menu didn't open with a window up");
        click(ctx, "win:control", 0.5, 0.5);                                              // away from the menu (into a window)
        ok(!menu(ctx), tag + ": clicking elsewhere left the menu open");

        // ---- windows: the burner's in front now. Minimise, restore from the taskbar, drag, close.
        ok(inside(ctx, "burner:burn", "win:burner") && inside(ctx, "burner:eject", "win:burner"), tag + ": the burner's buttons aren't inside its window: " + show(rect(ctx, "burner:burn")) + " vs " + show(rect(ctx, "win:burner")));
        click(ctx, "min:burner");
        ok(minimised(ctx, "burner"), tag + ": the _ button didn't minimise the window");
        click(ctx, "task:burner");
        ok(has(ctx, "burner") && !minimised(ctx, "burner"), tag + ": the taskbar didn't bring the window back");
        int[] t0 = rect(ctx, "win:burner");
        int[] ti = rect(ctx, "title:burner");
        drag(ctx, ti[0] + 20, ti[1] + ti[3] / 2.0, ti[0] + 20 - 24, ti[1] + ti[3] / 2.0 - 8);
        int[] t1 = rect(ctx, "win:burner");
        ok(t1 != null && (t1[0] != t0[0] || t1[1] != t0[1]) && t1[0] >= rect(ctx, "win:control")[0] - 400, tag + ": dragging the title bar didn't move the window: " + show(t0) + " -> " + show(t1));

        // ---- the burner: the text boxes take typing, burn writes the tape, a second burn asks first
        int[] box = ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).sourceBox());
        ok(box != null, tag + ": the burner's source box isn't there");
        if (box != null) {
            clickAt(ctx, box[0] + box[2] / 2.0, box[1] + box[3] / 2.0);
            boolean foc = ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).sourceFocused());
            ok(foc, tag + ": clicking the source box didn't focus it (box " + show(box) + ", burner window " + show(rect(ctx, "win:burner")) + ", top " + ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).topApp())
                    + ", focused widget " + ctx.computeOnClient(mc -> String.valueOf(mc.gui.screen().getFocused())) + ")");
            ctx.getInput().typeChars(LINK);
            ctx.waitTicks(2);
            String typed = ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).sourceText());
            ok(typed.equals(LINK), tag + ": typing into the source box gave \"" + typed + "\"");
            shot(ctx, tag + "_4_burner_typed");
            click(ctx, "burner:burn");
            waitBurn(ctx, server, comp);
            Cassettes.Tape t = server.computeOnServer(s -> Cassettes.tapeOf(ctl(s, comp).cassette()));
            ok(t != null && t.kind().equals("link"), tag + ": Burn didn't write the tape (" + t + ", message " + server.computeOnServer(s -> ctl(s, comp).snapshotForTest().getStringOr("burnMsg", "")) + ")");
            ctx.waitTicks(10);
            shot(ctx, tag + "_5_burned");
            // burn again onto a written tape: it asks first
            click(ctx, "burner:burn");
            ok(ctx.computeOnClient(mc -> (mc.gui.screen() instanceof DesktopScreen d && d.asking())), tag + ": Burn onto a written tape didn't ask first");
            shot(ctx, tag + "_6_asking");
            ctx.getInput().pressKey(ESC);
            ctx.waitTicks(2);
            ok(!ctx.computeOnClient(mc -> (mc.gui.screen() instanceof DesktopScreen d && d.asking())) && ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen),
                    tag + ": Escape should close the question, and only the question");
            click(ctx, "burner:burn");
            ok(ctx.computeOnClient(mc -> (mc.gui.screen() instanceof DesktopScreen d && d.asking())), tag + ": the question didn't come back");
            // the question's "No" and "Yes" are drawn by the screen itself: click where they are
            int[] sz = ctx.computeOnClient(mc -> new int[]{mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()});
            int[] ask = ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).askButtons());
            clickAt(ctx, ask[0] + ask[2] / 2.0, ask[1] + ask[3] / 2.0);                    // No
            ok(!ctx.computeOnClient(mc -> (mc.gui.screen() instanceof DesktopScreen d && d.asking())), tag + ": \"No\" left the question up");
            click(ctx, "burner:burn");
            ask = ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).askButtons());
            clickAt(ctx, ask[4] + ask[6] / 2.0, ask[5] + ask[7] / 2.0);                    // Yes
            waitBurn(ctx, server, comp);
            ok(!ctx.computeOnClient(mc -> (mc.gui.screen() instanceof DesktopScreen d && d.asking())), tag + ": \"Yes\" left the question up");
            click(ctx, "burner:eject");
            ctx.waitTicks(6);
            ok(server.computeOnServer(s -> ctl(s, comp).cassette().isEmpty()), tag + ": Eject didn't take the tape out");
        }
        // a file in the folder's list can be picked (if the folder has files; the test world's is empty, so just that nothing breaks)
        click(ctx, "close:burner");
        ok(!has(ctx, "burner"), tag + ": the x button didn't close the window");

        // ---- diagnostics from RDD CONTROL, and the emergency button
        click(ctx, "win:control", 0.5, 0.3);
        click(ctx, "ctl:diag");
        ok(has(ctx, "diag"), tag + ": Diagnostics didn't open from RDD CONTROL");
        click(ctx, "close:diag");
        server.runOnServer(s -> { ctl(s, comp).setting(player(s), "on", 1); ctl(s, comp).setting(player(s), "power", 80); });
        ctx.waitTicks(5);
        click(ctx, "ctl:emergency");
        ctx.waitTicks(4);
        ok(!server.computeOnServer(s -> ctl(s, comp).on()) && server.computeOnServer(s -> ctl(s, comp).powerPct()) == 0, tag + ": Emergency shutdown didn't shut it down");

        // ---- the desktop's icons: double-click to open, one click doesn't
        for (String app : new String[]{"control", "burner", "info", "diag", "cameras"}) for (int n = 0; n < 3 && has(ctx, app) && rect(ctx, "close:" + app) != null; n++) click(ctx, "close:" + app);
        click(ctx, "icon:info");
        ok(!has(ctx, "info"), tag + ": one click on an icon opened it");
        doubleClick(ctx, "icon:info");
        ok(has(ctx, "info"), tag + ": double-clicking the icon didn't open the program");
        doubleClick(ctx, "icon:cameras");
        ok(has(ctx, "cameras"), tag + ": double-clicking the Cameras icon didn't open it");
        shot(ctx, tag + "_7_windows");
        // the Start menu's shutdown closes the computer
        click(ctx, "start");
        click(ctx, "menu:shutdown");
        ctx.waitTicks(3);
        ok(!ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen), tag + ": Shut down didn't close the computer");

        // ---- Escape closes it too
        server.runOnServer(s -> ctl(s, comp).openDesktop(player(s)));
        ctx.waitTicks(45);
        ok(ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen), tag + ": it didn't open again");
        ctx.getInput().pressKey(ESC);
        ctx.waitTicks(3);
        ok(!ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen), tag + ": Escape didn't close the computer (screen is " + ctx.computeOnClient(mc -> String.valueOf(mc.gui.screen())) + ")");
    }

    // ---------------------------------------------------------------- the player's hands

    /** Where the thing was drawn (GUI pixels), or null. */
    static int[] rect(ClientGameTestContext ctx, String key) {
        return ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen d ? d.rect(key) : null);
    }

    static boolean has(ClientGameTestContext ctx, String app) {
        return ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen d && d.hasWindow(app));
    }

    static boolean minimised(ClientGameTestContext ctx, String app) {
        return ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen d && d.minimised(app));
    }

    static boolean menu(ClientGameTestContext ctx) {
        return ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen d && d.startMenuOpen());
    }

    /** The GUI-pixel point to the window's: the cursor works in window pixels. */
    static void moveTo(ClientGameTestContext ctx, double gx, double gy) {
        double[] k = ctx.computeOnClient(mc -> new double[]{(double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
                (double) mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()});
        ctx.getInput().setCursorPos(gx * k[0], gy * k[1]);
    }

    static void clickAt(ClientGameTestContext ctx, double gx, double gy) {
        moveTo(ctx, gx, gy);
        ctx.waitTick();
        ctx.getInput().pressMouse(0);
        ctx.waitTick();
    }

    /** A click in the middle of what was drawn there (fx, fy: how far across it). */
    void click(ClientGameTestContext ctx, String key, double fx, double fy) {
        int[] r = rect(ctx, key);
        if (r == null) {
            fail("[ui] FAIL: nothing was drawn for " + key + " to click");
            return;
        }
        clickAt(ctx, r[0] + r[2] * fx, r[1] + r[3] * fy);
    }

    void click(ClientGameTestContext ctx, String key) {
        click(ctx, key, 0.5, 0.5);
    }

    void doubleClick(ClientGameTestContext ctx, String key) {
        int[] r = rect(ctx, key);
        if (r == null) {
            fail("[ui] FAIL: nothing was drawn for " + key + " to double-click");
            return;
        }
        moveTo(ctx, r[0] + r[2] / 2.0, r[1] + r[3] / 2.0);
        ctx.waitTick();
        String app = key.substring(key.indexOf(':') + 1);
        // two clicks count as one double-click within 450 ms. A big window drawn without a graphics card can take longer than that over a single
        // frame, and then it was never a double-click: only those are tried again. One that was quick enough and opened nothing is a failure.
        for (int go = 1; go <= 8; go++) {
            long from = System.nanoTime();
            ctx.getInput().pressMouse(0);
            ctx.getInput().pressMouse(0);
            long took = (System.nanoTime() - from) / 1_000_000;
            ctx.waitTick();
            boolean open = has(ctx, app);
            System.out.println("[ui] double-click " + key + ", try " + go + ": " + took + " ms, " + (open ? "opened" : "not opened"));
            if (open || took < 450) return;
            ctx.waitTicks(12);
        }
        // never quick enough here: both clicks to the screen in one go, between two frames
        ctx.runOnClient(mc -> {
            var e = new net.minecraft.client.input.MouseButtonEvent(r[0] + r[2] / 2.0, r[1] + r[3] / 2.0, new net.minecraft.client.input.MouseButtonInfo(0, 0));
            for (int n = 0; n < 2; n++) {
                var screen = mc.gui.screen();
                screen.mouseClicked(e, false);
                screen.mouseReleased(e);
            }
        });
        ctx.waitTick();
        System.out.println("[ui] double-click " + key + ", both between two frames: " + (has(ctx, app) ? "opened" : "not opened"));
    }

    /** Press on the slider's knob end, drag to a fraction of its track (past 0..1 goes beyond the ends), let go. */
    void slideTo(ClientGameTestContext ctx, String key, double frac) {
        int[] r = rect(ctx, key);
        if (r == null) {
            fail("[ui] FAIL: nothing was drawn for " + key + " to drag");
            return;
        }
        moveTo(ctx, r[0] + r[2] * 0.1, r[1] + r[3] / 2.0);
        ctx.waitTick();
        ctx.getInput().holdMouse(0);
        ctx.waitTick();
        for (int i = 1; i <= 4; i++) {
            moveTo(ctx, r[0] + r[2] * (0.1 + (frac - 0.1) * i / 4), r[1] + r[3] / 2.0);
            ctx.waitTick();
        }
        ctx.waitTicks(4);                                                                      // (the slider sends at most every 150 ms; letting go sends the last)
        ctx.getInput().releaseMouse(0);
        ctx.waitTick();
    }

    /** The burner takes a few seconds; wait for the machine to say it's done. */
    void waitBurn(ClientGameTestContext ctx, TestServerContext server, BlockPos comp) {
        for (int i = 0; i < 60; i++) {
            ctx.waitTicks(10);
            String msg = server.computeOnServer(s -> ctl(s, comp).snapshotForTest().getStringOr("burnMsg", ""));
            if (msg.endsWith("done") || msg.contains(".err.")) break;
        }
        ctx.waitTicks(5);
    }

    void drag(ClientGameTestContext ctx, double x0, double y0, double x1, double y1) {
        moveTo(ctx, x0, y0);
        ctx.waitTick();
        ctx.getInput().holdMouse(0);
        ctx.waitTick();
        for (int i = 1; i <= 4; i++) {
            moveTo(ctx, x0 + (x1 - x0) * i / 4, y0 + (y1 - y0) * i / 4);
            ctx.waitTick();
        }
        ctx.getInput().releaseMouse(0);
        ctx.waitTick();
    }

    // ---------------------------------------------------------------- checks

    static boolean inside(ClientGameTestContext ctx, String inner, String outer) {
        int[] a = rect(ctx, inner), b = rect(ctx, outer);
        return a != null && b != null && a[0] >= b[0] && a[1] >= b[1] && a[0] + a[2] <= b[0] + b[2] && a[1] + a[3] <= b[1] + b[3];
    }

    static boolean onScreen(ClientGameTestContext ctx, String key) {
        int[] a = rect(ctx, key);
        int[] sz = ctx.computeOnClient(mc -> new int[]{mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()});
        return a != null && a[0] >= 0 && a[1] >= 0 && a[0] + a[2] <= sz[0] && a[1] + a[3] <= sz[1];
    }

    static String show(int[] r) {
        return r == null ? "(not drawn)" : r[0] + "," + r[1] + " " + r[2] + "x" + r[3];
    }

    void ok(boolean good, String msg) {
        if (!good) fail("[ui] FAIL: " + msg);
    }

    void fail(String msg) {
        failures++;
        System.out.println(msg);
    }

    static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/desktop")));
    }

    static RddController ctl(MinecraftServer s, BlockPos comp) {
        return (RddController) s.overworld().getBlockEntity(comp);
    }

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
