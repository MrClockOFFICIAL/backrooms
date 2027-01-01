package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.achieve.Feats;
import net.lal.backrooms.achieve.Sets;
import net.lal.backrooms.achieve.Tally;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.rdd.Papers;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.scare.DeathJumpscares;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The achievements themselves: their data, the tree, what's hidden, the sets, what's kept, and the look of it all. What earns each is in the tests of what does it (see {@link Ach}). */
public class AchievementsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static AdvancementHolder get(MinecraftServer s, String id) { return s.getAdvancements().get(Identifier.fromNamespaceAndPath("backrooms", id)); }
    private static boolean has(MinecraftServer s, String id) { return me(s).getAdvancements().getOrStartProgress(get(s, id)).isDone(); }
    private static void take(MinecraftServer s, String id) { for (String c : get(s, id).value().criteria().keySet()) me(s).getAdvancements().revoke(get(s, id), c); }
    private static String word(net.minecraft.network.chat.Component c) { return c.getContents() instanceof TranslatableContents t ? Language.getInstance().getOrDefault(t.getKey(), "") : ""; }

    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Feats.anyone = false;
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            save = w.getWorldSave();
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(AchievementsClientTest::data);
            w.getServer().runOnServer(AchievementsClientTest::creative);
            w.getServer().runOnServer(s -> me(s).setGameMode(GameType.SURVIVAL));
            w.getServer().runOnServer(AchievementsClientTest::sets);
            w.getServer().runOnServer(AchievementsClientTest::papers);
            c.waitTicks(40);
            fresh(c, w);
            toast(c, w);
            full(c, w);
            w.getServer().runOnServer(s -> { Tally.of(me(s)).set("ticks", 7777); Tally.of(me(s)).put("box_sizes", "fake"); });
        } catch (RuntimeException | Error e) { Feats.anyone = true; throw e; }
        try (TestSingleplayerContext again = save.open()) {
            again.getConnection().waitForChunksRender();
            again.getServer().runOnServer(s -> {
                check(Tally.of(me(s)).get("ticks") >= 7777 && Tally.of(me(s)).all("box_sizes").contains("fake"), "the counts weren't saved: " + Tally.of(me(s)).get("ticks"));
                check(has(s, "you_got_out") && has(s, "archivist"), "the achievements weren't saved");
            });
        } finally { Feats.anyone = true; }
    }

    /** Every one of them is whole, points only at what's there, and nothing hidden is given away; the tree lies flat. */
    private static void data(MinecraftServer s) {
        List<AdvancementHolder> all = s.getAdvancements().getAllAdvancements().stream().filter(a -> Ach.ours(a.id())).toList();
        check(all.size() >= 147, "only " + all.size() + " loaded");
        Set<String> titles = new HashSet<>();
        int challenges = 0, hidden = 0;
        for (AdvancementHolder a : all) {
            String id = a.id().getPath();
            DisplayInfo d = a.value().display().orElseThrow(() -> new AssertionError(id + " can't be seen"));
            String t = word(d.title()), e = word(d.description());
            check(!t.isBlank() && !e.isBlank(), id + " has no words");
            check(titles.add(t), "two called " + t);
            check(!d.icon().create().isEmpty(), id + " has no icon");
            check(d.showToast() && d.announceToChat(), id + " comes quietly");
            for (String no : new String[]{"collective", "lattice", "clock dimension", "oosna", "wallflower", "lodger", "hourless", "red street", "hollow suburb"}) check(!(t + " " + e).toLowerCase().contains(no), id + " says " + no);
            if (d.type() == AdvancementType.CHALLENGE) challenges++;
            if (d.hidden()) hidden++;
            AdvancementNode n = s.getAdvancements().tree().get(a);
            check(n != null && getRoot(n).equals("root"), id + " isn't in the tab");
            check(id.equals("root") == a.value().parent().isEmpty(), id + " hangs in the air");
        }
        check(challenges == 15, challenges + " challenges");
        System.out.println("[achievements] " + all.size() + ", " + challenges + " challenges, " + hidden + " hidden");
        // the whole tree, as the game lays it out: no two in one place, and all in one piece
        AdvancementNode root = s.getAdvancements().tree().get(get(s, "root"));
        net.minecraft.advancements.TreeNodePosition.run(root);
        Map<String, String> at = new HashMap<>();
        List<AdvancementNode> to = new ArrayList<>(List.of(root));
        float deep = 0, tall = 0;
        for (int i = 0; i < to.size(); i++) {
            AdvancementNode n = to.get(i);
            for (AdvancementNode k : n.children()) to.add(k);
            float x = n.x(), y = n.y();
            String was = at.put(x + "," + y, n.holder().id().getPath());
            check(was == null, was + " and " + n.holder().id().getPath() + " are in one place");
            deep = Math.max(deep, x);
            tall = Math.max(tall, y);
        }
        check(to.size() == all.size(), to.size() + " in the tree of " + all.size());
        System.out.println("[achievements] tree " + (deep + 1) + " wide, " + (tall + 1) + " tall");
        check(get(s, "you_got_out").value().criteria().containsKey("got_out") && get(s, "you_got_out").value().display().orElseThrow().hidden(), "You got out has changed");
        for (var f : Feats.ALL) check(all.stream().anyMatch(a -> a.value().criteria().values().stream().anyMatch(k -> k.trigger() == f)), "nothing uses " + net.minecraft.core.registries.BuiltInRegistries.TRIGGER_TYPES.getKey(f));
        // every dimension of the mod's is a level, and the two inside Level 0's
        Set<String> dims = new HashSet<>(Set.of("offices", "studio"));
        for (var k : s.levelKeys()) if (k.identifier().getNamespace().equals("backrooms")) { dims.add(BackroomsDims.id(k)); check(BackroomsDims.isBackrooms(k), k + " isn't the backrooms"); }
        check(dims.equals(BackroomsDims.LEVELS), "levels: " + dims + " but listed " + BackroomsDims.LEVELS);
        check(BackroomsDims.LEVELS.containsAll(BackroomsDims.SECRET), "a secret level that isn't one");
        // everything that has a scene when it kills is something that can be ticked off
        for (var e : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            if (!net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e).getNamespace().equals("backrooms")) continue;
            var it = e.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (it instanceof net.minecraft.world.entity.LivingEntity && DeathJumpscares.scares(it) && !(it instanceof net.lal.backrooms.fisher_mill.SlimeBlobEntity))
                check(DeathJumpscares.KILLERS.values().stream().filter(k -> k.test(it)).count() == 1, "who is " + it);
        }
    }

    private static String getRoot(AdvancementNode n) { return AdvancementNode.getRoot(n).holder().id().getPath(); }

    /** Nobody in creative earns anything. */
    private static void creative(MinecraftServer s) {
        me(s).setGameMode(GameType.CREATIVE);
        Feats.fire(Feats.USED_EXIT, me(s), "fake", 9);
        Sets.found(me(s), "box_sizes", "HUGE");
        check(!has(s, "fooled_you") && Tally.of(me(s)).all("box_sizes").isEmpty(), "creative counts");
    }

    /** What's in each set comes from the mod's own lists, so one more there is one more to find; and it isn't taken away again. */
    private static void sets(MinecraftServer s) {
        ServerPlayer p = me(s);
        List<String> told = new ArrayList<>();
        for (String set : Sets.names()) {
            String id = switch (set) { case "levels" -> "tourist"; case "secret_levels" -> "all_secrets"; case "box_sizes" -> "every_size"; case "settlements" -> "all_three";
                case "dream_places" -> "dream_tourist"; case "killers" -> "collect_them_all"; case "tapes" -> "mixtape"; default -> throw new AssertionError("nothing for " + set); };
            List<String> all = List.copyOf(Sets.of(set));
            told.add(set + " " + all.size());
            for (String x : all.subList(0, all.size() - 1)) { Sets.found(p, set, x); Sets.found(p, set, x); }
            check(!has(s, id), id + " with one to go");
            Runnable undo = () -> {};
            boolean grows = true;
            switch (set) {
                case "levels" -> { BackroomsDims.LEVELS.add("a_new_one"); undo = () -> BackroomsDims.LEVELS.remove("a_new_one"); }
                case "secret_levels" -> { BackroomsDims.SECRET.add("a_new_one"); undo = () -> BackroomsDims.SECRET.remove("a_new_one"); }
                case "killers" -> { DeathJumpscares.KILLERS.put("a_new_one", e -> false); undo = () -> DeathJumpscares.KILLERS.remove("a_new_one"); }
                case "tapes" -> {
                    String[][] was = Cassettes.TAPE_ONLY;
                    Cassettes.TAPE_ONLY = java.util.Arrays.copyOf(was, was.length + 1);
                    Cassettes.TAPE_ONLY[was.length] = new String[]{"a_new_one", "New", "", "1", "x"};
                    undo = () -> Cassettes.TAPE_ONLY = was;
                }
                default -> grows = false;                                                               // (read straight off an enum or a map of the ground: nothing to add to)
            }
            Sets.found(p, set, all.getLast());
            if (grows) {
                check(Sets.of(set).size() == all.size() + 1 && !has(s, id), id + " didn't grow with its list");
                Sets.found(p, set, "a_new_one");
            }
            check(has(s, id), id + " isn't given for all of it");
            undo.run();
        }
        System.out.println("[achievements] sets: " + told);
    }

    /** Papers: what you haven't read comes first; how many; the wet ones; every one; and one more makes it more. */
    private static void papers(MinecraftServer s) {
        ServerPlayer p = me(s);
        List<Integer> mill = Lore.at("fisher_mill"), wet = new ArrayList<>();
        for (String x : Sets.WET) { check(!Lore.at(x).isEmpty(), "no papers in " + x); wet.addAll(Lore.at(x)); }
        System.out.println("[achievements] " + wet.size() + " wet papers of " + Lore.count());
        for (int d : mill.subList(3, mill.size())) Papers.opened(p, d);
        p.getInventory().add(Rdd.document(mill.get(1)));
        List<ItemStack> out = new ArrayList<>();
        Lore.reaching(p);
        for (int i = 0; i < 40; i++) Lore.pick("fisher_mill", RandomSource.create(i), out);
        for (ItemStack i : out) { int d = i.get(Rdd.DOCUMENT); check(d == mill.get(0) || d == mill.get(2), "one that's been read, or is in their pocket: " + d); }
        for (int k = 0; k < 3; k++) Papers.opened(p, mill.get(k));
        out.clear();
        Lore.pick("fisher_mill", RandomSource.create(1), out);
        check(out.size() == 1, "nothing left to read, so nothing found");
        check(has(s, "read_the_room") && has(s, "union_member"), "the mill's papers, " + mill.size() + " of them");
        check(!has(s, "archive_on_waters"), "wet papers too soon");
        for (int d : wet.subList(0, wet.size() - 1)) Papers.opened(p, d);
        check(!has(s, "archive_on_waters"), "one wet paper to go");
        Papers.opened(p, wet.getLast());
        check(has(s, "archive_on_waters") && has(s, "bookworm"), "every wet paper read");
        int last = Lore.FIRST + Lore.count() - 1;
        for (int d = Lore.FIRST; d < last; d++) Papers.opened(p, d);
        check(!has(s, "archivist"), "one paper to go");
        Papers.opened(p, last);
        check(has(s, "archivist"), "every paper read");
    }

    private static void show(ClientGameTestContext c, String as) {
        c.runOnClient(mc -> mc.gui.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements())));
        c.waitTicks(4);
        c.getInput().setCursorPos(2, 2);                                                                // (opening a screen puts it in the middle, where it would open one)
        c.runOnClient(mc -> { var a = mc.player.connection.getAdvancements(); a.setSelectedTab(a.get(Identifier.fromNamespaceAndPath("backrooms", "root")), true); });
        c.waitTicks(4);
        c.runOnClient(mc -> mc.gui.toastManager().clear());
        String name = c.computeOnClient(mc -> tab(mc.gui.screen()).getTitle().getString());
        check(name.equals("The Backrooms"), "the tab is called " + name);
        c.waitTicks(4);
        c.takeScreenshot(TestScreenshotOptions.of(as).disableCounterPrefix());
        c.runOnClient(mc -> tab(mc.gui.screen()).scroll(0, 100000));                                     // all of it, from the top down, to be put together
        for (int i = 0; i < 26; i++) {
            c.waitTicks(1);
            c.takeScreenshot(TestScreenshotOptions.of(String.format("%s_part_%02d", as, i)).disableCounterPrefix());
            c.runOnClient(mc -> tab(mc.gui.screen()).scroll(0, -100));
        }
    }

    private static net.minecraft.client.gui.screens.advancements.AdvancementTab tab(net.minecraft.client.gui.screens.Screen s) {
        try { var f = AdvancementsScreen.class.getDeclaredField("selectedTab"); f.setAccessible(true); return (net.minecraft.client.gui.screens.advancements.AdvancementTab) f.get(s); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** Only the first thing done: what's one or two steps on shows, and nothing that's hidden does. */
    private static void fresh(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            for (AdvancementHolder a : s.getAdvancements().getAllAdvancements()) if (Ach.ours(a.id())) take(s, a.id().getPath());
            me(s).getAdvancements().award(get(s, "root"), "done");
        });
        c.waitTicks(10);
        c.runOnClient(mc -> {
            var tree = mc.player.connection.getAdvancements().tree();
            int n = 0;
            for (AdvancementNode a : tree.nodes()) if (a.holder().id().getNamespace().equals("backrooms")) { n++; for (AdvancementNode u = a; u != null; u = u.parent()) check(!u.advancement().display().orElseThrow().hidden(), a.holder().id() + " gives away " + u.holder().id()); }
            check(n > 40 && tree.get(Identifier.fromNamespaceAndPath("backrooms", "sixty_four_bit")) == null, "shows " + n);
            System.out.println("[achievements] a new player sees " + n);
        });
        show(c, "ach_fresh");
        c.runOnClient(mc -> mc.gui.setScreen(null));
    }

    private static void toast(ClientGameTestContext c, TestSingleplayerContext w) {
        c.waitTicks(4);
        for (String id : new String[]{"lost_count", "between_the_shelves", "what_they_were_looking_for"}) {
            c.runOnClient(mc -> mc.gui.toastManager().clear());
            w.getServer().runOnServer(s -> {
                AdvancementHolder a = get(s, id);
                String said = a.value().display().orElseThrow().type().createAnnouncement(a, me(s)).toString();
                check(said.contains(".description") != a.value().display().orElseThrow().hidden(), id + " says in chat: " + said);
                me(s).getAdvancements().award(a, "done");
            });
            for (int k = 0; k < 7; k++) { c.waitTicks(k < 5 ? 2 : 14); c.takeScreenshot(TestScreenshotOptions.of("toast_" + id + "_" + k).disableCounterPrefix()); }
        }
    }

    private static void full(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> { for (AdvancementHolder a : s.getAdvancements().getAllAdvancements()) if (Ach.ours(a.id())) for (String k : a.value().criteria().keySet()) me(s).getAdvancements().award(a, k); });
        c.waitTicks(10);
        show(c, "ach_full");
        c.runOnClient(mc -> mc.gui.setScreen(null));
        // the look of a paper that's been in the water, and of one that hasn't
        int wet = Lore.at("poolrooms").getFirst(), dry = Lore.at("fisher_mill").getFirst();
        w.getServer().runOnServer(s -> { me(s).getInventory().clearContent(); me(s).getInventory().setItem(0, Rdd.document(wet)); me(s).getInventory().setItem(1, Rdd.document(dry)); });
        c.waitTicks(10);
        c.runOnClient(mc -> mc.gui.toastManager().clear());
        c.waitTicks(20);
        c.takeScreenshot(TestScreenshotOptions.of("paper_hand").disableCounterPrefix());
        for (int d : new int[]{wet, dry}) {
            c.runOnClient(mc -> mc.gui.setScreen(new net.lal.backrooms.rdd.client.DocumentScreen(d, false)));
            c.waitTicks(4);
            c.takeScreenshot(TestScreenshotOptions.of(d == wet ? "paper_wet" : "paper_dry").disableCounterPrefix());
        }
        c.runOnClient(mc -> mc.gui.setScreen(null));
    }
}
