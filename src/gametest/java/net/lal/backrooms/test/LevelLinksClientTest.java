package net.lal.backrooms.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.Noclip;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.Secrets;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** The ways between the levels: every teleport in the code says which way it is, every way declared is used and joins real levels; and using one is noticed. */
public class LevelLinksClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    @Override
    public void runTest(ClientGameTestContext c) {
        try { source(); } catch (java.io.IOException e) { throw new AssertionError(e); }
        Set<String> words = new HashSet<>(List.of(LevelLinks.OUT));
        for (Locator.Lvl l : Locator.LEVELS) words.add(l.word());
        Set<String> joined = new HashSet<>();
        for (LevelLinks.Link l : LevelLinks.all()) {
            check(words.contains(l.from()) && words.contains(l.to()), l.id() + " joins something that isn't a level: " + l.from() + ", " + l.to());
            check(!l.how().isBlank() && !l.rarity().get().isBlank(), l.id() + " says nothing about itself");
            joined.add(l.from());
            joined.add(l.to());
        }
        for (String w : words) check(joined.contains(w), "no way in or out of " + w);

        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { mc.options.renderDistance().set(5); mc.options.simulationDistance().set(5); });        // (it goes through six levels: no need to draw them all)
            // What the panel gets: all of it for a moderator, nothing secret for a viewer.
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                CompoundTag all = ask(p, Rank.MODERATOR), some = ask(p, Rank.VIEWER);
                check(all.getListOrEmpty("links").size() == LevelLinks.all().size(), "a moderator gets " + all.getListOrEmpty("links").size() + " ways of " + LevelLinks.all().size());
                check(all.getListOrEmpty("nodes").size() == words.size(), "a moderator gets " + all.getListOrEmpty("nodes").size() + " levels");
                for (LevelLinks.Link l : LevelLinks.all()) if (l.secret()) check(!some.toString().contains(l.how()), "a viewer is told of " + l.id());
                for (Locator.Lvl l : Locator.LEVELS) if (l.secret()) check(!some.toString().contains("\"" + l.word() + "\""), "a viewer is told of " + l.word());
            });
            go(c, w, "overworld", "level0", Noclip.IN, p -> Noclip.intoLevel0(p, p.blockPosition()));
            go(c, w, "level0", "parking_lot", Noclip.THROUGH, p -> { LevelLinks.by(p, Noclip.THROUGH); Level1.enter(p); });
            go(c, w, "parking_lot", "level0", Level1.STAIRS, Level1::leave);
            go(c, w, "level0", "poolrooms", Poolrooms.DRAIN, p -> { LevelLinks.by(p, Poolrooms.DRAIN); Poolrooms.enter(p); });
            go(c, w, "poolrooms", "level0", Poolrooms.DRAIN, Poolrooms::leave);
            go(c, w, "level0", "overworld", LevelLinks.COMMAND, p -> { LevelLinks.by(p, LevelLinks.COMMAND); BackroomsDims.leave(p); });
            check(LevelLinks.UNKNOWN.isEmpty(), "ways nobody declared: " + LevelLinks.UNKNOWN);
        }
    }

    private static CompoundTag ask(ServerPlayer p, Rank r) {
        CompoundTag[] out = {null};
        PanelApi.ask(PanelClientTest.as(p, r), net.lal.backrooms.panel.api.PanelNet.VERSION, "graph", new CompoundTag(), (e, d) -> { check(e.isEmpty(), "graph: " + e); out[0] = d; });
        check(out[0] != null, "no answer about the graph");
        return out[0];
    }

    private static void go(ClientGameTestContext c, TestSingleplayerContext w, String from, String to, LevelLinks.Link by, java.util.function.Consumer<ServerPlayer> how) {
        w.getServer().runOnServer(s -> how.accept(s.getPlayerList().getPlayers().getFirst()));
        for (int i = 0; i < 600; i++) {
            c.waitTicks(2);
            if (w.getServer().computeOnServer(s -> { var t = LevelLinks.TRIPS.peekLast(); return t != null && t.from().equals(from) && t.to().equals(to); })) {
                w.getServer().runOnServer(s -> check(LevelLinks.TRIPS.peekLast().link() == by, from + " to " + to + " was put down to " + LevelLinks.TRIPS.peekLast().link()));
                w.getConnection().waitForChunksRender();
                return;
            }
        }
        throw new AssertionError(from + " to " + to + ": nobody noticed; the last was " + w.getServer().computeOnServer(s -> String.valueOf(LevelLinks.TRIPS.peekLast())));
    }

    /** Every teleport is in a file that says which way it is, or its line says why it needn't; every way is declared in a class that's loaded, and used. */
    private static void source() throws java.io.IOException {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.isDirectory(root.resolve("src/main/java/net/lal/backrooms"))) root = root.getParent();
        check(root != null, "can't find the source from " + Path.of("").toAbsolutePath());
        Pattern go = Pattern.compile("teleportTo\\(|BackroomsDims\\.(send|leave)\\("), way = Pattern.compile("LevelLinks\\.Link ([A-Z_]+) = ");
        List<String> bad = new ArrayList<>(), names = new ArrayList<>();
        StringBuilder all = new StringBuilder();
        java.util.Map<String, String> files = new java.util.HashMap<>();
        try (var walk = Files.walk(root.resolve("src/main/java/net/lal/backrooms"))) {
            for (Path f : walk.filter(q -> q.toString().endsWith(".java")).toList()) {
                String s = Files.readString(f), short_ = f.getFileName().toString();
                all.append(s);
                files.put(short_.replace(".java", ""), s);
                boolean says = s.contains("LevelLinks.by(");
                for (String l : s.split("\n")) if (go.matcher(l).find() && !says && !l.contains("[links: ") && !l.strip().startsWith("*")) bad.add(short_ + ": " + l.strip());
                if (short_.equals("LevelLinks.java")) continue;
                Matcher m = way.matcher(s);
                while (m.find()) names.add(short_.replace(".java", "") + " " + m.group(1));
            }
        }
        check(bad.isEmpty(), "teleports nobody declared: " + bad);
        for (String n : names) {
            String cls = n.substring(0, n.indexOf(' ')), name = n.substring(n.indexOf(' ') + 1);
            check(all.toString().contains(cls + ".class"), cls + " declares a way, and LevelLinks doesn't load it");
            boolean walked = Set.of("STAIRS", "SPIRAL", "LOWER").contains(name) && !cls.equals("Level1");      // (on foot, up and down stairs: nothing moves you)
            int uses = 0;
            for (Matcher m = Pattern.compile("\\b" + cls + "\\." + name + "\\b").matcher(all); m.find(); ) uses++;
            for (Matcher m = Pattern.compile("(?<![\\w.])" + name + "\\b").matcher(files.get(cls)); m.find(); ) uses++;
            check(walked || uses > 1, n + " is declared and never used");
        }
    }
}
