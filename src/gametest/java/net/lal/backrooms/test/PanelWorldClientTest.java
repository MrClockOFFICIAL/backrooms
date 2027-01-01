package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.LevelEvents;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.Weights;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.lal.backrooms.panel.client.Link;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Events and world: everything in the registry starts and ends, the clocks can be set, holes are found, a piece of every level can be built again, and rare places' odds go back. */
public class PanelWorldClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private ClientGameTestContext c;
    private TestSingleplayerContext w;
    private final List<String> wrong = new ArrayList<>();

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private CompoundTag ask(Rank r, String op, Object... a) {
        CompoundTag[] got = new CompoundTag[1];
        w.getServer().runOnServer(s -> {
            ServerPlayer p = me(s);
            PanelApi.ask(new PanelApi.Caller(s, "Test", p.getUUID(), r, p, p.createCommandSourceStack()), PanelNet.VERSION, op, Link.args(a), (e, d) -> { got[0] = d == null ? new CompoundTag() : d; got[0].putString("error", e == null ? "" : e); });
        });
        for (int t = 0; t < 600 && got[0] == null; t++) c.waitTick();
        check(got[0] != null, op + " was never answered");
        return got[0];
    }

    private CompoundTag ok(String op, Object... a) { CompoundTag d = ask(Rank.ADMIN, op, a); check(d.getStringOr("error", "").isEmpty(), op + ": " + d.getStringOr("error", "")); return d; }

    private void undo() { ok("log.undo", "id", ok("log", "n", 20).getListOrEmpty("entries").compoundStream().filter(q -> q.getBooleanOr("undo", false)).findFirst().orElseThrow().getLongOr("id", 0)); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        String only = System.getProperty("maps", System.getenv().getOrDefault("MAPS", ""));
        try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
            w = world;
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> mc.options.renderDistance().set(5));
            PanelClientTest.allow(w.getServer(), true);
            System.out.println("[world] seed " + w.getServer().computeOnServer(s -> s.overworld().getSeed()));
            w.getServer().runOnServer(s -> me(s).setGameMode(GameType.CREATIVE));

            // who may
            for (CompoundTag q : ask(Rank.VIEWER, "events").getListOrEmpty("events").compoundStream().toList()) {
                Locator.Lvl v = Locator.level(q.getStringOr("level", ""));
                check(v == null || !v.secret(), "a viewer is told of " + q.getStringOr("id", ""));
                check(!q.getStringOr("id", "").equals("lodger"), "a viewer is told of the lodger");
            }
            for (String op : new String[]{"event.start", "event.stop", "time.set", "time.stop", "style.set", "walls.check", "piece.rebuild", "weights", "weight.set"}) check(!ask(Rank.VIEWER, op).getStringOr("error", "").isEmpty(), "a viewer may " + op);
            check(ok("events").getListOrEmpty("events").size() == LevelEvents.all().size(), "not every event is in the list");

            // level by level: what happens there, and building a piece of it again
            Map<String, List<LevelEvents.Event>> by = new LinkedHashMap<>();
            for (Locator.Lvl v : Locator.LEVELS) if (only.isEmpty() || (" " + only.replace(',', ' ') + " ").contains(" " + v.word() + " ")) by.put(v.word(), LevelEvents.in(v.word()));
            for (var e : by.entrySet()) try { level(e.getKey(), e.getValue()); } catch (AssertionError x) { wrong.add(e.getKey() + ": " + x.getMessage()); System.out.println("[world] WRONG " + e.getKey() + ": " + x.getMessage()); }

            if (only.isEmpty() || only.contains("level0")) rest();
            c.runOnClient(mc -> mc.gui.setScreen(null));
            check(wrong.isEmpty(), String.join("; ", wrong));
        }
    }

    private void level(String word, List<LevelEvents.Event> events) {
        List<MapSource.Floor> floors = w.getServer().computeOnServer(s -> Maps.of(word).floors(s.getLevel(Locator.level(word).dim())));
        int k = word.equals("level0") || floors.size() == 1 ? 0 : floors.size() / 2;
        int[] at = floors.get(k).at() == null ? new int[]{40, 40} : floors.get(k).at();
        if (word.equals("fisher_mill")) {                                                                        // (there's none until somebody has found one)
            w.getServer().runOnServer(s -> net.lal.backrooms.fisher_mill.FisherMillPortal.build(s.overworld(), new BlockPos(0, 100, 0), net.minecraft.core.Direction.EAST, net.minecraft.util.RandomSource.create(5)));
            BlockPos o = w.getServer().computeOnServer(s -> net.lal.backrooms.fisher_mill.FisherMills.get(s.getLevel(Locator.level(word).dim())).origins().getFirst());
            at = new int[]{o.getX() + 12, o.getZ() + 12};
        }
        int[] to = at;
        System.out.println("[world] going to " + word + " " + floors.get(k).id() + " y " + floors.get(k).y0() + " at " + at[0] + "," + at[1]);
        CompoundTag sent = ok("tp.here", "level", word, "floor", k, "x", at[0], "z", at[1]);
        for (int t = 0, last = 0; t < 60; t++) { c.waitTick(); int h = w.getServer().computeOnServer(s -> java.util.Objects.hash(me(s).level().dimension(), net.lal.backrooms.Ahead.waiting(me(s)), me(s).getId())); if (h != last) System.out.println("[world] t " + t + " " + w.getServer().computeOnServer(s -> me(s).level().dimension().identifier() + " " + me(s).position() + " waiting " + net.lal.backrooms.Ahead.waiting(me(s)) + " #" + me(s).getId())); last = h; }
        if (word.equals("fisher_mill")) System.out.println("[world] there: " + w.getServer().computeOnServer(s -> { var L = s.getLevel(Locator.level(word).dim()); var q = new StringBuilder("" + net.lal.backrooms.fisher_mill.FisherMills.get(L).origins()); for (int y = -6; y < 7; y++) q.append(' ').append(L.getBlockState(new BlockPos(to[0], floors.get(k).y0() + y, to[1])).getBlock().getDescriptionId()); return q.toString(); }));
        for (int t = 0; t < 2400; t++) { c.waitTick(); if (t > 60 && w.getServer().computeOnServer(s -> LevelLinks.word(me(s).level(), me(s).getY()).equals(word))) break; }
        check(w.getServer().computeOnServer(s -> LevelLinks.word(me(s).level(), me(s).getY()).equals(word)), "never got there: " + w.getServer().computeOnServer(s -> me(s).level().dimension().identifier() + " " + me(s).position() + " waiting " + net.lal.backrooms.Ahead.waiting(me(s)) + " alive " + me(s).isAlive()));
        c.waitTicks(80);
        w.getServer().runOnServer(s -> { me(s).getAbilities().invulnerable = true; me(s).getAbilities().flying = false; me(s).onUpdateAbilities(); });

        // the piece again: strays go, and hardly anything else is different
        int[] p = w.getServer().computeOnServer(s -> { BlockPos b = me(s).blockPosition(); return new int[]{b.getX(), b.getY(), b.getZ(), Maps.floorOf(floors, b.getX(), b.getY(), b.getZ())}; });
        int S = Maps.of(word).piece(), x0 = Math.floorDiv(p[0], S) * S, z0 = Math.floorDiv(p[2], S) * S;
        if (p[3] < 0) wrong.add(word + ": on no floor at " + p[0] + " " + p[1] + " " + p[2]);
        else {
            int[][] box = w.getServer().computeOnServer(s -> {
                ServerLevel L = me(s).level();
                int[] was = look(L, x0, z0, S, p[1]);
                for (int i = 2; i < S - 2; i += 3) for (int j = 2; j < S - 2; j += 3) if (L.isLoaded(new BlockPos(x0 + i, p[1], z0 + j))) L.setBlock(new BlockPos(x0 + i, p[1] + 1, z0 + j), Blocks.GOLD_BLOCK.defaultBlockState(), 2 | 16);
                return new int[][]{was};
            });
            CompoundTag d = ask(Rank.ADMIN, "piece.rebuild", "level", word, "floor", p[3], "x", p[0], "z", p[2]);
            c.waitTicks(20);
            double[] now0 = w.getServer().computeOnServer(s -> new double[]{me(s).getY(), me(s).isAlive() ? 1 : 0, me(s).getGravity()});
            if (now0[1] == 0 || Math.abs(now0[0] - p[1]) > 6 || now0[2] == 0) wrong.add(word + ": whoever stood in the piece went from " + p[1] + " to " + now0[0] + (now0[1] == 0 ? ", dead" : "") + ", gravity " + now0[2]);
            if (!d.getStringOr("error", "").isEmpty()) System.out.println("[world] " + word + " rebuild: " + d.getStringOr("error", ""));
            c.waitTicks(20);
            int[] n = w.getServer().computeOnServer(s -> {
                ServerLevel L = me(s).level();
                int[] now = look(L, x0, z0, S, p[1]);
                int gold = 0, other = 0, all = 0, block = net.minecraft.world.level.block.Block.getId(Blocks.GOLD_BLOCK.defaultBlockState());
                for (int i = 0; i < now.length; i++) { if (box[0][i] < 0 || now[i] < 0) continue; all++; if (now[i] == block) gold++; else if (now[i] != box[0][i]) other++; }
                return new int[]{gold, other, all};
            });
            System.out.println("[world] " + word + " (" + floors.get(p[3]).title() + ") built again: " + n[0] + " strays left, " + n[1] + " of " + n[2] + " blocks different");
            boolean never = word.equals("fisher_mill");                                                          // (it's one building made all at once: the panel says so, and touches nothing)
            if (never && (n[0] == 0 || !d.getStringOr("error", "").contains("a piece at a time"))) wrong.add(word + ": the mill let itself be built again a piece at a time: " + d);
            if (n[2] == 0) wrong.add(word + ": none of the piece could be looked at");
            if (!never && n[0] > 0) wrong.add(word + ": " + n[0] + " strays left in the piece that was built again");
        }

        for (LevelEvents.Event e : events) {
            CompoundTag d = ask(Rank.ADMIN, "event.start", "event", e.id());
            String no = d.getStringOr("error", "");
            c.waitTicks(3);
            long left = w.getServer().computeOnServer(s -> e.left().applyAsLong(s.getLevel(Locator.level(word).dim())));
            System.out.println("[world] " + word + "/" + e.id() + ": " + (no.isEmpty() ? "started, " + left + " left" : "NOT started: " + no));
            if (!no.isEmpty()) { if (e.of() != LevelEvents.Of.PLAYER) wrong.add(e.id() + ": " + no); continue; }   // (some only happen to somebody in the right place: it says so)
            if (e.stop() == null) continue;
            if (left == 0) { wrong.add(e.id() + " isn't on after it's been started"); continue; }
            if (e == events.getFirst()) shot("events_" + word, "events");
            c.waitTicks(20);
            d = ask(Rank.ADMIN, "event.stop", "event", e.id());
            for (int i = 0; i < 260 && w.getServer().computeOnServer(s -> e.left().applyAsLong(s.getLevel(Locator.level(word).dim()))) != 0; i += 5) c.waitTicks(5);   // (a Party goes out in the dark, for ten seconds)
            left = w.getServer().computeOnServer(s -> e.left().applyAsLong(s.getLevel(Locator.level(word).dim())));
            if (!d.getStringOr("error", "").isEmpty() || left != 0) wrong.add(e.id() + " doesn't end: " + d.getStringOr("error", "") + " " + left);
        }

        // its clock, if it has one
        CompoundTag t = ok("world").getListOrEmpty("times").compoundStream().filter(q -> q.getStringOr("word", "").equals(word)).findFirst().orElse(null);
        if (t == null) return;
        ok("time.stop", "level", word, "on", true);
        ok("time.set", "level", word, "time", 18000);
        c.waitTicks(3);
        check(time(word) == 18000, word + "'s clock says " + time(word) + ", not 18000");
        undo();
        check(Math.abs(time(word) - t.getIntOr("time", 0)) < 1200, "the time didn't go back");
        w.getServer().runCommand("gamerule minecraft:advance_time true");                                     // (tests begin with every clock standing still)
        ok("time.stop", "level", word, "on", false);
        int is = time(word);
        c.waitTicks(200);
        check(time(word) != is, word + "'s clock doesn't go on");
    }

    private int time(String word) { return ok("world").getListOrEmpty("times").compoundStream().filter(q -> q.getStringOr("word", "").equals(word)).findFirst().orElseThrow().getIntOr("time", 0); }

    private static int[] look(ServerLevel L, int x0, int z0, int S, int y) {
        int[] out = new int[S * S * 4];
        for (int i = 0; i < S; i++) for (int j = 0; j < S; j++) for (int k = 0; k < 4; k++) {
            BlockPos b = new BlockPos(x0 + i, y - 1 + k, z0 + j);
            out[(i * S + j) * 4 + k] = i == 0 || j == 0 || i == S - 1 || j == S - 1 || !L.isLoaded(b) ? -1 : net.minecraft.world.level.block.Block.getId(L.getBlockState(b));
        }
        return out;
    }

    private void rest() {
        // Level 0's style, and holes
        String was = w.getServer().computeOnServer(s -> BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).style().name().toLowerCase(java.util.Locale.ROOT)), other = was.equals("open") ? "rooms" : "open";
        ok("style.set", "style", other);
        check(w.getServer().computeOnServer(s -> BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).style().name().equalsIgnoreCase(other)), "the style isn't set");
        undo();
        check(w.getServer().computeOnServer(s -> BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).style().name().equalsIgnoreCase(was)), "the style didn't go back");
        ok("tp.here", "level", "level0", "floor", w.getServer().computeOnServer(s -> { var f = Maps.of("level0").floors(s.getLevel(BackroomsDims.LEVEL0)); for (int i = 0; i < f.size(); i++) if (f.get(i).y0() <= 1 && f.get(i).y1() >= 1) return i; return 0; }), "x", 40, "z", 40);
        c.waitTicks(160);
        int[] p = w.getServer().computeOnServer(s -> { BlockPos b = me(s).blockPosition(); return new int[]{b.getX(), b.getZ()}; });
        int before = ok("walls.check", "level", "level0", "x", p[0], "z", p[1], "radius", 0).getIntOr("n", -1);
        w.getServer().runOnServer(s -> { ServerLevel L = me(s).level(); for (int y = 0; y > -45; y--) L.setBlock(new BlockPos(p[0], y, p[1]), Blocks.AIR.defaultBlockState(), 2 | 16); });
        int after = ok("walls.check", "level", "level0", "x", p[0], "z", p[1], "radius", 0).getIntOr("n", -1);
        System.out.println("[world] holes: " + before + " before, " + after + " after one was dug");
        check(after > before, "a hole in the floor isn't found");
        shot("events_building", "building");

        // rare places
        List<CompoundTag> l = ok("weights").getListOrEmpty("l").compoundStream().toList();
        System.out.println("[world] rare places: " + l.stream().map(q -> q.getStringOr("place", "") + "/" + q.getStringOr("title", "") + " " + q.getDoubleOr("usual", 0)).toList());
        check(l.size() >= 30, "only " + l.size() + " rare places");
        for (CompoundTag q : l) check(q.getDoubleOr("usual", 0) >= 1, q.getStringOr("id", "") + " isn't one in so many");
        for (Weights.Weight q : Weights.all()) { ok("weight.set", "id", q.id(), "n", 7.); check(q.now() == 7, q.id() + " is " + q.now()); }
        ok("weight.set");
        for (Weights.Weight q : Weights.all()) check(q.now() == q.usual(), q.id() + " isn't as it was");
        shot("events_rare", "rare");
        shot("events_time", "time");
        // lines in the world itself
        c.runOnClient(mc -> mc.gui.setScreen(null));
        PanelScreenLines.on(c);
        c.waitTicks(80);
        c.takeScreenshot("panel_lines");
        PanelScreenLines.off(c);
    }

    private void shot(String name, String chip) {
        c.getInput().pressKey(InputConstants.KEY_F8);
        c.waitTicks(20);
        PanelClientTest.click(c, "tab:events");
        c.waitTicks(15);
        if (!chip.equals("events")) { PanelClientTest.click(c, "world:" + chip); c.waitTicks(25); }
        c.takeScreenshot("panel_" + name);
        c.getInput().pressKey(InputConstants.KEY_ESCAPE);
        c.waitTicks(5);
    }

    /** (Pressing the switches, as somebody would.) */
    private static final class PanelScreenLines {
        static void on(ClientGameTestContext c) { press(c); }
        static void off(ClientGameTestContext c) { press(c); }
        private static void press(ClientGameTestContext c) {
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(20);
            PanelClientTest.click(c, "tab:events");
            c.waitTicks(15);
            PanelClientTest.click(c, "world:building");
            c.waitTicks(10);
            PanelClientTest.click(c, "lines:borders");
            c.waitTicks(3);
            PanelClientTest.click(c, "lines:names");
            c.waitTicks(3);
            c.getInput().pressKey(InputConstants.KEY_ESCAPE);
        }
    }
}
