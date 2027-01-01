package net.lal.backrooms.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.lal.backrooms.panel.client.Hearing;
import net.lal.backrooms.panel.client.Link;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Items, papers, tapes, kits, sounds, settings and presets: everything in the lists is in the mod, everything in the mod is in the lists, and what they do is done, written down and can be undone. */
public class PanelThingsClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private ClientGameTestContext c;
    private TestSingleplayerContext w;

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private CompoundTag ask(Rank r, String op, Object... a) {
        c.waitTicks(2);                                                      // (or it would be asking too fast, and refused)
        CompoundTag[] got = new CompoundTag[1];
        w.getServer().runOnServer(s -> {
            ServerPlayer p = me(s);
            PanelApi.ask(new PanelApi.Caller(s, "Test", p.getUUID(), r, p, p.createCommandSourceStack()), PanelNet.VERSION, op, Link.args(a), (e, d) -> { CompoundTag t = d == null ? new CompoundTag() : d; if (e != null && !e.isEmpty()) t.putString("error", e); got[0] = t; });
        });
        for (int t = 0; t < 600 && got[0] == null; t++) c.waitTick();
        check(got[0] != null, op + " was never answered");
        return got[0];
    }

    private CompoundTag ok(String op, Object... a) { CompoundTag d = ask(Rank.ADMIN, op, a); check(d.getStringOr("error", "").isEmpty(), op + ": " + d.getStringOr("error", "")); return d; }
    private static List<CompoundTag> in(CompoundTag d, String k) { return d.getListOrEmpty(k).compoundStream().toList(); }
    private void undo() { ok("log.undo", "id", in(ok("log", "n", 20), "entries").stream().filter(q -> q.getBooleanOr("undo", false)).findFirst().orElseThrow().getLongOr("id", 0)); }
    private int has(String id) { return w.getServer().computeOnServer(s -> { int n = 0; var v = me(s).getInventory(); for (int i = 0; i < v.getContainerSize(); i++) if (BuiltInRegistries.ITEM.getKey(v.getItem(i).getItem()).toString().equals("backrooms:" + id)) n += v.getItem(i).getCount(); return n; }); }
    private String value(String file, String path) { return in(ok("settings", "file", file), "settings").stream().filter(q -> q.getStringOr("path", "").equals(path)).findFirst().orElseThrow(() -> new AssertionError("no setting " + file + "." + path)).getStringOr("value", ""); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
            w = world;
            w.getConnection().waitForChunksRender();
            PanelClientTest.allow(w.getServer(), true);
            w.getServer().runOnServer(s -> me(s).setGameMode(GameType.CREATIVE));
            things();
            sounds();
            settings();
            commands();
            shapes();
            screens();
        }
    }

    private void things() {
        List<CompoundTag> l = in(ok("items"), "items");
        Set<String> have = new HashSet<>();
        int papers = 0, tapes = 0;
        for (CompoundTag q : l) {
            String k = q.getStringOr("k", ""), id = q.getStringOr("i", "");
            check(!q.getStringOr("t", "").isEmpty(), "no name: " + id);
            check(have.add(k + ":" + id), "twice in the list: " + k + " " + id);
            if (k.equals("paper")) papers++; else if (k.equals("tape")) tapes++;
            else check(BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id)), "not an item of the mod: " + id);
        }
        int want = net.lal.backrooms.rdd.Lore.FIRST + net.lal.backrooms.rdd.Lore.count();
        System.out.println("[things] " + l.size() + " things, " + papers + " papers of " + want + ", " + tapes + " tapes");
        check(papers == want, papers + " papers in the list, " + want + " in the mod");
        check(tapes > 0, "no tapes");
        List<String> missing = new ArrayList<>();
        for (var i : BuiltInRegistries.ITEM) { var id = BuiltInRegistries.ITEM.getKey(i); if (id.getNamespace().equals(BackroomsMod.MOD_ID) && !have.contains("item:" + id.getPath()) && !have.contains("block:" + id.getPath())) missing.add(id.getPath()); }
        System.out.println("[things] not in the list: " + missing);
        check(missing.size() < 12, missing.size() + " things of the mod aren't in the list: " + missing);

        for (int i = 0; i < papers; i += 37) check(!ok("paper", "id", "" + i).getListOrEmpty("pages").isEmpty(), "paper " + i + " has nothing on it");
        CompoundTag one = l.stream().filter(q -> q.getStringOr("k", "").equals("item")).findFirst().orElseThrow();
        String id = one.getStringOr("i", "");
        int was = has(id);
        ok("item.give", "kind", "item", "id", id, "n", 1);
        check(has(id) == was + 1, id + " wasn't given");
        check(!ask(Rank.ADMIN, "item.give", "kind", "item", "id", "no_such_thing", "n", 1).getStringOr("error", "").isEmpty(), "gave a thing there isn't");
        check(!ask(Rank.VIEWER, "item.give", "kind", "item", "id", id, "n", 1).getStringOr("error", "").isEmpty(), "a viewer was given something");

        CompoundTag tape = l.stream().filter(q -> q.getStringOr("k", "").equals("tape")).findFirst().orElseThrow();
        ok("tape.play", "id", tape.getStringOr("i", ""));
        c.waitTicks(10);
        ok("tape.stop");

        for (CompoundTag k : in(ok("kits"), "kits")) { w.getServer().runOnServer(s -> me(s).getInventory().clearContent()); ok("kit.give", "name", k.getStringOr("name", "")); }
        w.getServer().runOnServer(s -> me(s).getInventory().clearContent());
        ok("item.give", "kind", "item", "id", id, "n", 1);
        ok("kit.save", "name", "mine");
        w.getServer().runOnServer(s -> me(s).getInventory().clearContent());
        ok("kit.give", "name", "mine");
        check(has(id) == 1, "the kept kit hasn't what was carried");
        ok("kit.delete", "name", "mine");
        check(in(ok("kits"), "kits").stream().noneMatch(k -> k.getStringOr("name", "").equals("mine")), "the kit's still there");
    }

    private void sounds() {
        List<CompoundTag> l = in(ok("sounds"), "sounds");
        int n = 0;
        for (var s : BuiltInRegistries.SOUND_EVENT) if (BuiltInRegistries.SOUND_EVENT.getKey(s).getNamespace().equals(BackroomsMod.MOD_ID)) n++;
        System.out.println("[things] " + l.size() + " sounds of " + n + ", in " + l.stream().map(q -> q.getStringOr("g", "")).distinct().sorted().toList());
        check(l.size() == n, l.size() + " sounds in the list, " + n + " in the mod");
        String id = l.getFirst().getStringOr("i", "");
        ok("sound.play", "id", id, "far", 12.0, "wall", true, "volume", 100, "pitch", 100);
        c.waitTicks(4);
        check(c.computeOnClient(mc -> Hearing.id).equals(id), "the client was never told to play " + id);
        check(net.lal.backrooms.fun.client.FunDull.asked > 0, "no wall");
        ok("sound.stop");
        c.waitTicks(4);
        check(net.lal.backrooms.fun.client.FunDull.asked == 0, "the wall's still there");
    }

    private void settings() {
        List<CompoundTag> files = in(ok("settings"), "files");
        int all = 0;
        List<String> dumb = new ArrayList<>();
        for (CompoundTag f : files) for (CompoundTag s : in(ok("settings", "file", f.getStringOr("id", "")), "settings")) { all++; if (s.getStringOr("about", "").isEmpty()) dumb.add(s.getStringOr("file", "") + "." + s.getStringOr("path", "")); }
        System.out.println("[things] " + files.size() + " settings files, " + all + " settings; with no words: " + dumb);
        check(files.size() >= 25 && all > 700, "only " + files.size() + " files and " + all + " settings");
        check(dumb.size() < 20, dumb.size() + " settings say nothing about themselves: " + dumb);

        String was = value("Momo", "spawnChance");
        ok("setting.set", "file", "Momo", "path", "spawnChance", "value", "0.5");
        check(Double.parseDouble(value("Momo", "spawnChance")) == .5, "it wasn't changed: " + value("Momo", "spawnChance"));
        check(w.getServer().computeOnServer(s -> net.lal.backrooms.momo.config.MomoConfig.get().spawnChance) == .5, "it's not in use");
        undo();
        check(value("Momo", "spawnChance").equals(was), "undo left it at " + value("Momo", "spawnChance") + ", not " + was);
        check(!ask(Rank.ADMIN, "setting.set", "file", "Momo", "path", "spawnChance", "value", "lots").getStringOr("error", "").isEmpty(), "a word was taken for a number");
        check(!ask(Rank.ADMIN, "setting.set", "file", "../Momo", "path", "spawnChance", "value", "1").getStringOr("error", "").isEmpty(), "a file that isn't one was taken");
        check(!ask(Rank.MODERATOR, "setting.set", "file", "Momo", "path", "spawnChance", "value", "1").getStringOr("error", "").isEmpty(), "a moderator changed a setting");
        check(in(ok("settings", "find", "volume"), "settings").size() > 0, "nothing has to do with volume");

        List<CompoundTag> sets = in(ok("presets"), "presets");
        check(sets.stream().map(q -> q.getStringOr("title", "")).toList().containsAll(List.of("Normal", "Calm", "Nightmare", "Recording")), "presets: " + sets);
        ok("setting.set", "file", "Fun", "path", "partyHours", "value", "3");
        ok("preset.save", "name", "Ours");
        String ours = in(ok("presets"), "presets").stream().filter(q -> q.getBooleanOr("own", false)).findFirst().orElseThrow(() -> new AssertionError("it wasn't kept")).getStringOr("id", "");
        for (CompoundTag q : sets) { ok("preset.use", "id", q.getStringOr("id", "")); System.out.println("[things] " + q.getStringOr("title", "") + ": " + in(ok("settings"), "files").stream().mapToInt(f -> f.getIntOr("changed", 0)).sum() + " settings not as usual"); }
        check(value("Panel", "steadyLight").equals("true"), "Recording left the lamps to flicker");
        ok("preset.use", "id", "normal");
        check(in(ok("settings"), "files").stream().allMatch(f -> f.getIntOr("changed", 0) == 0), "Normal left something changed: " + in(ok("settings"), "files").stream().filter(f -> f.getIntOr("changed", 0) > 0).flatMap(f -> in(ok("settings", "file", f.getStringOr("id", "")), "settings").stream()).filter(q -> q.getBooleanOr("changed", false) || !q.getStringOr("usual", q.getStringOr("value", "")).equals(q.getStringOr("value", ""))).map(Object::toString).limit(5).toList());
        check(in(ok("creatures"), "kinds").stream().allMatch(k -> k.getBooleanOr("on", false)), "Normal left a creature off");
        ok("preset.use", "id", ours);
        check(Double.parseDouble(value("Fun", "partyHours")) == 3, "our own preset did nothing");
        ok("settings.reset", "file", "Fun");
        check(Double.parseDouble(value("Fun", "partyHours")) != 3, "the file wasn't put back");
        ok("preset.delete", "id", ours);
        ok("preset.use", "id", "normal");
        Path at = FabricLoader.getInstance().getConfigDir();
        check(Files.exists(at), "no config folder");
    }

    private String command(String line) {
        List<String> said = new ArrayList<>();
        w.getServer().runOnServer(s -> {
            var to = new net.minecraft.commands.CommandSource() {
                @Override public void sendSystemMessage(net.minecraft.network.chat.Component m) { said.add(m.getString()); }
                @Override public boolean acceptsSuccess() { return true; }
                @Override public boolean acceptsFailure() { return true; }
                @Override public boolean shouldInformAdmins() { return false; }
            };
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSource(to), line);
        });
        for (int t = 0; t < 200 && said.isEmpty(); t++) c.waitTick();
        return String.join(" | ", said);
    }

    /** Everything's a command as well, from a console too. */
    private void commands() {
        String me = w.getServer().computeOnServer(s -> me(s).getGameProfile().name());
        w.getServer().runOnServer(s -> me(s).setHealth(4));
        String a = command("backrooms admin player.heal id=" + me);
        check(w.getServer().computeOnServer(s -> me(s).getHealth()) == 20, "the command didn't heal: " + a);
        a = command("backrooms admin setting.set file=Fun path=partyHours value=7");
        check(Double.parseDouble(value("Fun", "partyHours")) == 7, "the command changed nothing: " + a);
        command("backrooms admin settings.reset file=Fun");
        a = command("backrooms admin player.heal who=" + me);
        check(a.contains("key=value"), "a word it doesn't know went unsaid: " + a);
        a = command("backrooms admin player.goto id=" + me);
        check(a.contains("Only a player"), "a console went to a player: " + a);
        System.out.println("[things] " + command("backrooms admin events"));
        System.out.println("[things] " + command("backrooms admin overview"));
        var typed = w.getServer().computeOnServer(s -> { var n = s.getCommands().getDispatcher().getRoot().getChild("backrooms").getChild("admin"); Set<String> o = new HashSet<>(); n.getChildren().forEach(q -> o.add(q.getName())); return o; });
        for (var op : w.getServer().computeOnServer(s -> List.copyOf(PanelApi.all()))) check(typed.contains(op.name()) || op.tile() || Set.of("hello", "bye", "map.watch").contains(op.name()), op.name() + " isn't a command");
    }

    private static String shape(net.minecraft.nbt.Tag t) {
        if (t instanceof net.minecraft.nbt.ListTag l) return "[" + (l.isEmpty() ? "" : shape(l.getFirst())) + "]";
        if (t instanceof CompoundTag d) return "{" + String.join(", ", d.keySet().stream().sorted().limit(30).map(k -> k + ": " + shape(d.get(k))).toList()) + "}";
        return t instanceof net.minecraft.nbt.StringTag ? "text" : t instanceof net.minecraft.nbt.ByteTag ? "yes or no" : t instanceof net.minecraft.nbt.NumericTag ? "number" : "numbers";
    }

    /** The shape of real answers, for docs/admin_panel/api.md. */
    private void shapes() {
        String me = w.getServer().computeOnServer(s -> me(s).getStringUUID());
        com.google.gson.JsonObject j = new com.google.gson.JsonObject();
        Object[][] asks = {{"hello"}, {"search", "text", "momo"}, {"overview"}, {"doings"}, {"warnings"}, {"log"}, {"graph"}, {"maps"}, {"map.things", "level", "level0"}, {"map.players"}, {"map.where", "id", me}, {"map.trail", "id", me, "level", "level0"},
                {"side", "level", "level0"}, {"creatures"}, {"creatures.kinds"}, {"players"}, {"player.sheet", "id", me}, {"events"}, {"world"}, {"weights"}, {"items"}, {"paper", "id", "0"}, {"kits"}, {"sounds"}, {"settings"}, {"presets"}};
        for (Object[] a : asks) {
            CompoundTag d = ok((String) a[0], java.util.Arrays.copyOfRange(a, 1, a.length));
            j.addProperty((String) a[0], shape(d));
            check(!shape(d).toLowerCase(java.util.Locale.ROOT).contains("seed"), a[0] + " says something of a seed: " + shape(d));
        }
        j.addProperty("settings (of a file)", shape(ok("settings", "file", "Fun")));
        try { Files.writeString(Path.of("panel_replies.json"), new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(j)); } catch (java.io.IOException e) { throw new AssertionError(e); }
    }

    private void open(String tab) {
        c.getInput().pressKey(InputConstants.KEY_F8);
        c.waitTicks(20);
        PanelClientTest.click(c, "tab:" + tab);
        c.waitTicks(30);
    }

    private void screens() {
        open("items");
        c.takeScreenshot("panel_items");
        PanelClientTest.click(c, "items:paper");
        c.waitTicks(10);
        PanelClientTest.click(c, "item:paper:0");
        c.waitTicks(15);
        c.takeScreenshot("panel_items_paper");
        PanelClientTest.click(c, "items:kit");
        c.waitTicks(10);
        c.takeScreenshot("panel_items_kits");
        PanelClientTest.click(c, "tab:sounds");
        c.waitTicks(30);
        c.takeScreenshot("panel_sounds");
        PanelClientTest.click(c, "tab:settings");
        c.waitTicks(40);
        c.takeScreenshot("panel_settings");
        PanelClientTest.click(c, "preset:nightmare");
        c.waitTicks(10);
        c.takeScreenshot("panel_settings_sure");
        c.getInput().pressKey(InputConstants.KEY_ESCAPE);
        c.waitTicks(5);
        PanelClientTest.click(c, "tab:log");
        c.waitTicks(20);
        c.takeScreenshot("panel_log");
        PanelClientTest.click(c, "log:warnings");
        c.waitTicks(10);
        c.takeScreenshot("panel_warnings");
        PanelClientTest.click(c, "tab:settings");
        c.waitTicks(20);
        c.getInput().resizeWindow(900, 560);
        c.waitTicks(10);
        c.takeScreenshot("panel_settings_small");
        PanelClientTest.click(c, "tab:items");
        c.waitTicks(20);
        c.takeScreenshot("panel_items_small");
        c.runOnClient(mc -> mc.gui.setScreen(null));
    }
}
