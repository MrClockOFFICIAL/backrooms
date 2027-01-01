package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.panel.Panel;
import net.lal.backrooms.panel.PanelConfig;
import net.lal.backrooms.panel.PanelLog;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.Secrets;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.lal.backrooms.panel.client.PanelScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * The admin panel's frame: its key, its tabs with the real mouse, the search, the same at every window size and GUI scale; and above all that somebody who
 * isn't an operator gets nothing, whatever their client sends.
 */
public class PanelClientTest implements FabricClientGameTest {
    private ClientGameTestContext ctx;
    private TestServerContext server;

    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    static int[] spot(ClientGameTestContext ctx, String name) {
        return ctx.computeOnClient(mc -> {
            check(mc.gui.screen() instanceof PanelScreen, "the panel isn't open (for \"" + name + "\")");
            int[] w = ((PanelScreen) mc.gui.screen()).where(name);
            check(w != null, "nothing in the panel called " + name + ": " + ((PanelScreen) mc.gui.screen()).names());
            return new int[]{w[0] * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(), w[1] * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()};
        });
    }

    static void click(ClientGameTestContext ctx, String name) {
        int[] p = spot(ctx, name);
        ctx.getInput().setCursorPos(p[0], p[1]);
        ctx.waitTick();
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private boolean open() { return ctx.computeOnClient(mc -> mc.gui.screen() instanceof PanelScreen); }

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            server = w.getServer();
            w.getConnection().waitForChunksRender();
            for (String s : Secrets.CREATURES) check(BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.fromNamespaceAndPath("backrooms", s)), "a secret creature that doesn't exist: " + s);

            allow(true);
            c.waitTicks(3);
            // Operators: the key opens it, the key closes it
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(20);
            check(open(), "F8 opened nothing");
            check(c.computeOnClient(mc -> ((PanelScreen) mc.gui.screen()).rank()) == Rank.ADMIN, "a singleplayer owner isn't an admin of their own world");
            for (int[] s : new int[][]{{854, 480}, {1280, 720}, {1920, 1080}, {2560, 1440}}) {
                c.getInput().resizeWindow(s[0], s[1]);
                c.waitTicks(4);
                for (int g = 1; g <= 3; g += 2) {
                    int gg = g;
                    c.runOnClient(mc -> { mc.options.guiScale().set(gg); mc.resizeGui(); });
                    c.waitTicks(3);
                    click(c, "tab:log");
                    if (!c.computeOnClient(mc -> ((PanelScreen) mc.gui.screen()).page().id).equals("log")) {
                        c.takeScreenshot("panel_missed");
                        System.out.println("[panel test] " + c.computeOnClient(mc -> java.util.Arrays.toString(((PanelScreen) mc.gui.screen()).where("tab:log")) + " screen " + mc.gui.screen().width + "x" + mc.gui.screen().height
                                + " gui " + mc.getWindow().getGuiScaledWidth() + "x" + mc.getWindow().getGuiScaledHeight() + " window " + mc.getWindow().getScreenWidth() + "x" + mc.getWindow().getScreenHeight() + " mouse "
                                + mc.mouseHandler.xpos() + "," + mc.mouseHandler.ypos() + " " + ((PanelScreen) mc.gui.screen()).names()));
                    }
                    check(c.computeOnClient(mc -> ((PanelScreen) mc.gui.screen()).page().id).equals("log"), "the Log tab wasn't where it was drawn, at " + s[0] + "x" + s[1] + ", GUI scale " + g);
                    click(c, "tab:overview");
                    c.waitTicks(3);
                    c.takeScreenshot("panel_frame_" + s[0] + "_gui" + g);
                }
            }

            // The search finds things out of every registry, and is typed into like anything else
            click(c, "search");
            c.getInput().typeChars("smiler");
            c.waitTicks(15);
            check(c.computeOnClient(mc -> ((PanelScreen) mc.gui.screen()).names().contains("hit:0")), "searching for a Smiler found nothing");
            c.takeScreenshot("panel_search");
            c.getInput().pressKey(InputConstants.KEY_ESCAPE);
            c.waitTicks(2);
            check(open(), "Escape in the search closed the whole panel");
            for (String q : new String[]{"poolrooms", "oosna", "momo", "sanity", "crackers"}) {
                int n = server.computeOnServer(s -> hits(s.getPlayerList().getPlayers().getFirst(), Rank.ADMIN, q));
                check(n > 0 || q.equals("sanity"), "nothing found for " + q);
            }
            check(server.computeOnServer(s -> hits(s.getPlayerList().getPlayers().getFirst(), Rank.VIEWER, "oosna")) == 0, "a viewer was told of a secret");
            check(server.computeOnServer(s -> hits(s.getPlayerList().getPlayers().getFirst(), Rank.VIEWER, "collective")) == 0, "a viewer was told of a secret level");

            // The log: written down, shown, taken back
            int[] x = {5};
            server.runOnServer(s -> PanelLog.add(PanelApi.Caller.of(s.getPlayerList().getPlayers().getFirst()), "setting", "Test setting", "5", "6", () -> x[0] = 5));
            x[0] = 6;
            click(c, "tab:log");
            c.waitTicks(15);
            c.takeScreenshot("panel_log");
            long id = server.computeOnServer(s -> PanelLog.all().getLast().id());
            click(c, "log:undo:" + id);
            c.waitTicks(15);
            check(x[0] == 5, "Undo didn't");
            check(server.computeOnServer(s -> PanelLog.all().stream().anyMatch(e -> e.id() == id && e.undone())), "what was undone doesn't say so");
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(5);
            check(!open(), "F8 didn't close it");
            server.runCommand("execute as @p run backrooms admin");
            c.waitTicks(10);
            check(open(), "/backrooms admin opened nothing");
            c.getInput().pressKey(InputConstants.KEY_ESCAPE);
            c.waitTicks(5);
            check(!open(), "Escape didn't close it");

            // Every request there is, at every rank: the server says no to whoever isn't enough of an operator
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                for (PanelApi.Op op : PanelApi.all()) for (Rank r : Rank.values()) {
                    if (r.atLeast(op.rank())) continue;
                    String[] e = {null};
                    PanelApi.ask(as(p, r), PanelNet.VERSION, op.name(), new CompoundTag(), (why, d) -> { check(d.isEmpty(), op.name() + " gave a " + r + " something"); e[0] = why; });
                    check("refused".equals(e[0]), op.name() + " (for " + op.rank() + ") was done for a " + r + ": " + e[0]);
                }
            });
            // ...and the same over the wire, from a player who isn't one, asking anyway
            server.runOnServer(s -> {
                ((net.minecraft.world.level.storage.PrimaryLevelData) s.getWorldData()).setAllowCommands(false);
                s.getPlayerList().sendPlayerPermissionLevel(s.getPlayerList().getPlayers().getFirst());
                check(Rank.of(s.getPlayerList().getPlayers().getFirst()) == Rank.NONE, "still an operator");
                Panel.refused = 0;
            });
            List<String> ops = server.computeOnServer(s -> { List<String> l = new ArrayList<>(); for (var o : PanelApi.all()) l.add(o.name()); return l; });
            for (String o : ops) { c.runOnClient(mc -> ClientPlayNetworking.send(new PanelNet.Ask(PanelNet.VERSION, 1, o, new CompoundTag()))); }
            c.waitTicks(10);
            check(server.computeOnServer(s -> Panel.refused) == ops.size(), "of " + ops.size() + " requests from a player who isn't an operator, only " + server.computeOnServer(s -> Panel.refused) + " were refused");
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(20);
            check(!open(), "the panel opened for a player who isn't an operator");
            server.runCommand("execute as @p run backrooms admin");
            server.runOnServer(s -> ((net.minecraft.world.level.storage.PrimaryLevelData) s.getWorldData()).setAllowCommands(true));

            // Too fast, and a version that isn't ours
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                PanelApi.forget();
                int[] fast = {0};
                for (int i = 0; i < PanelConfig.get().requestsPerSecond * 4; i++) PanelApi.ask(PanelApi.Caller.of(p), PanelNet.VERSION, "bye", new CompoundTag(), (why, d) -> { if (why.equals("too fast")) fast[0]++; });
                check(fast[0] > 0, "nothing stops somebody asking without end");
                PanelApi.forget();
                PanelApi.ask(PanelApi.Caller.of(p), 99, "bye", new CompoundTag(), (why, d) -> check(why.equals("wrong version"), "an unknown version was let in: " + why));
                PanelApi.ask(PanelApi.Caller.of(p), PanelNet.VERSION, "nonsense", new CompoundTag(), (why, d) -> check(why.equals("unknown request"), "nonsense was let in: " + why));
            });
            System.out.println("[panel] " + ops.size() + " operations, all refused to a player who isn't an operator");
        }
    }

    private void allow(boolean b) { allow(server, b); }

    static void allow(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server, boolean b) {
        server.runOnServer(s -> {
            ((net.minecraft.world.level.storage.PrimaryLevelData) s.getWorldData()).setAllowCommands(b);
            s.getPlayerList().sendPlayerPermissionLevel(s.getPlayerList().getPlayers().getFirst());
        });
    }

    static PanelApi.Caller as(ServerPlayer p, Rank r) { return new PanelApi.Caller(p.level().getServer(), "test", p.getUUID(), r, null, p.createCommandSourceStack()); }

    private static int hits(ServerPlayer p, Rank r, String q) {
        int[] n = {-1};
        CompoundTag a = new CompoundTag();
        a.putString("text", q);
        PanelApi.ask(as(p, r), PanelNet.VERSION, "search", a, (why, d) -> { check(why.isEmpty(), why); n[0] = d.getListOrEmpty("hits").size(); });
        return n[0];
    }
}
