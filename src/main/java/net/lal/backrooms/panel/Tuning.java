package net.lal.backrooms.panel;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;

/**
 * Changing the mod's settings through the panel, and presets: many settings at once. The mod's own presets are the files in data/backrooms/presets, each
 * <pre>{"title", "about", "order", "all": put everything as usual first, "creatures": whether they may come, "hud": whether anything's drawn over the game,
 * "settings": {"Fun.camp": 10, or "x2": twice what's usual}}</pre>
 * and an admin's own are kept the same way in config/backrooms_presets.json.
 */
final class Tuning {
    private Tuning() {}

    /** What an operation wants done with the settings: found first, away from the server's own thread, then done on it. */
    private static CompletableFuture<CompoundTag> with(PanelApi.Caller w, Function<Map<String, Settings.Set>, CompoundTag> go) {
        return CompletableFuture.supplyAsync(Settings::all, net.lal.backrooms.panel.map.Maps.pool).thenApplyAsync(a -> {
            try { return go.apply(a); } catch (IllegalArgumentException e) { throw new PanelApi.Refused(e.getMessage()); }
        }, w.server());
    }

    static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> net.lal.backrooms.panel.map.Maps.pool.execute(Settings::all));
        PanelApi.later("settings", Rank.MODERATOR, false, "The mod's settings files; or, with a {file}, every setting in it; or, with {find}, every setting that has to do with that.", (w, a) -> with(w, all -> {
            String f = a.getStringOr("file", ""), q = a.getStringOr("find", "");
            return f.isEmpty() && q.isEmpty() ? Settings.files() : Settings.list(f, q);
        }));
        PanelApi.later("setting.set", Rank.ADMIN, false, "Changes a setting: in {file}, the one at {path}, to {value}. It's written to the file, and in use at once unless it says otherwise.", (w, a) -> with(w, all -> {
            String f = a.getStringOr("file", ""), p = a.getStringOr("path", "");
            Settings.Set s = Settings.need(f);
            String was = Settings.text(Settings.read(s.now(), p));
            CompoundTag t = Settings.set(f, p, a.getStringOr("value", ""));
            String now = t.getStringOr("value", "");
            if (!was.equals(now)) PanelLog.add(w, "setting", s.title() + ": " + t.getStringOr("title", p), was, now, () -> { Settings.set(f, p, was); World.planAnew(); });
            World.planAnew();
            return t;
        }));
        PanelApi.later("settings.reset", Rank.ADMIN, false, "Puts everything in a settings {file} back as usual.", (w, a) -> with(w, all -> {
            Settings.Set s = Settings.need(a.getStringOr("file", ""));
            String was = Settings.file(s);
            Settings.reset(s);
            World.planAnew();
            PanelLog.add(w, "setting", s.title() + ": everything back as usual", "", "", () -> { Settings.write(s, was); World.planAnew(); });
            return new CompoundTag();
        }));
        PanelApi.op("presets", Rank.MODERATOR, "The presets there are: the mod's own, and any an admin has kept.", (w, a) -> {
            ListTag l = new ListTag();
            shipped().forEach((id, j) -> l.add(preset(id, j, false)));
            own().forEach((id, j) -> l.add(preset(id, j, true)));
            CompoundTag d = new CompoundTag();
            d.put("presets", l);
            return d;
        });
        PanelApi.later("preset.use", Rank.ADMIN, false, "Sets everything a preset ({id}) says.", (w, a) -> with(w, all -> {
            String id = a.getStringOr("id", "");
            JsonObject j = shipped().getOrDefault(id, own().get(id));
            if (j == null) throw new PanelApi.Refused("There's no such preset.");
            Map<String, String> files = new HashMap<>();
            java.util.Set<String> off = Creatures.off(w.server());
            for (Settings.Set s : all.values()) files.put(s.id(), Settings.file(s));
            use(w.server(), all, j);
            PanelLog.add(w, "setting", "Preset: " + j.get("title").getAsString(), "", "", () -> {
                files.forEach((k, v) -> { if (!java.util.Objects.equals(v, Settings.file(Settings.get(k)))) Settings.write(Settings.get(k), v); });
                creatures(w.server(), k -> !off.contains(k));
                World.planAnew();
            });
            CompoundTag d = new CompoundTag();
            d.putString("title", j.get("title").getAsString());
            if (j.has("hud")) d.putBoolean("hud", j.get("hud").getAsBoolean());
            return d;
        }));
        PanelApi.later("preset.save", Rank.ADMIN, false, "Keeps all the settings as they are now as a preset called {name}.", (w, a) -> with(w, all -> {
            String name = a.getStringOr("name", "").strip();
            if (name.isEmpty() || name.length() > 40) throw new PanelApi.Refused("Give it a name, of 40 letters at most.");
            if (shipped().values().stream().anyMatch(q -> q.get("title").getAsString().equalsIgnoreCase(name))) throw new PanelApi.Refused("One that comes with the mod is called that.");
            JsonObject j = new JsonObject(), to = new JsonObject();
            for (Settings.Set s : all.values()) {
                Object now = s.now();
                for (Settings.One o : Settings.in(s)) {
                    Object u = Settings.read(s.usual(), o.path());
                    String v = Settings.text(Settings.read(now, o.path()));
                    if (u != null && !Settings.text(u).equals(v)) to.addProperty(s.id() + "." + o.path(), v);
                }
            }
            j.addProperty("title", name);
            j.addProperty("about", to.size() + (to.size() == 1 ? " setting" : " settings") + " that aren't as usual.");
            j.addProperty("all", true);
            j.add("settings", to);
            Map<String, JsonObject> m = own();
            JsonObject was = m.put(name, j);
            keep(m);
            PanelLog.add(w, "setting", "Kept the preset " + name, "", "", () -> { Map<String, JsonObject> n = own(); if (was == null) n.remove(name); else n.put(name, was); keep(n); });
            return new CompoundTag();
        }));
        PanelApi.op("preset.delete", Rank.ADMIN, "Forgets a preset an admin has kept ({id}).", (w, a) -> {
            String id = a.getStringOr("id", "");
            Map<String, JsonObject> m = own();
            JsonObject was = m.remove(id);
            if (was == null) throw new PanelApi.Refused("There's no preset like that to forget.");
            keep(m);
            PanelLog.add(w, "setting", "Forgot the preset " + id, "", "", () -> { Map<String, JsonObject> n = own(); n.put(id, was); keep(n); });
            return new CompoundTag();
        });
    }

    private static CompoundTag preset(String id, JsonObject j, boolean own) {
        CompoundTag t = new CompoundTag();
        t.putString("id", id);
        t.putString("title", j.get("title").getAsString());
        t.putString("about", j.has("about") ? j.get("about").getAsString() : "");
        t.putBoolean("own", own);
        return t;
    }

    private static void creatures(MinecraftServer s, java.util.function.Predicate<String> may) {
        for (var t : Actions.kinds(true)) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath();
            Creatures.allow(s, id, may.test(id));
        }
    }

    private static void use(MinecraftServer server, Map<String, Settings.Set> all, JsonObject j) {
        Map<String, Map<String, String>> to = new LinkedHashMap<>();
        if (j.has("settings")) for (var e : j.getAsJsonObject("settings").entrySet()) {
            int dot = e.getKey().indexOf('.');
            Settings.Set s = Settings.need(e.getKey().substring(0, dot));
            String p = e.getKey().substring(dot + 1), v = e.getValue().getAsString();
            if (v.matches("x[\\d.]+") && Settings.read(s.usual(), p) instanceof Number n) v = Settings.text(n.doubleValue() * Double.parseDouble(v.substring(1)));
            to.computeIfAbsent(s.id(), k -> new LinkedHashMap<>()).put(p, v);
        }
        boolean fresh = j.has("all") && j.get("all").getAsBoolean();
        for (Settings.Set s : all.values()) {
            if (fresh && Settings.in(s).stream().anyMatch(o -> { Object u = Settings.read(s.usual(), o.path()); return u != null && !Settings.text(u).equals(Settings.text(Settings.read(s.now(), o.path()))); })) Settings.reset(s);
            if (to.containsKey(s.id())) Settings.change(s, to.get(s.id()));
        }
        if (j.has("creatures")) { boolean on = j.get("creatures").getAsBoolean(); creatures(server, k -> on); if (!on) Creatures.clear(server); }
        World.planAnew();
    }

    // ------------------------------------------------------------------ the files

    static Map<String, JsonObject> shipped() {
        List<Map.Entry<String, JsonObject>> l = new ArrayList<>();
        for (Path root : FabricLoader.getInstance().getModContainer(BackroomsMod.MOD_ID).orElseThrow().getRootPaths()) {
            Path d = root.resolve("data/backrooms/presets");
            if (!Files.isDirectory(d)) continue;
            try (var f = Files.list(d)) {
                for (Path p : f.filter(q -> q.toString().endsWith(".json")).toList())
                    l.add(Map.entry(p.getFileName().toString().replace(".json", ""), JsonParser.parseString(Files.readString(p)).getAsJsonObject()));
            } catch (Exception e) { BackroomsMod.LOGGER.warn("[panel] presets can't be read: {}", e.toString()); }
        }
        l.sort(java.util.Comparator.comparingInt(e -> e.getValue().has("order") ? e.getValue().get("order").getAsInt() : 99));
        Map<String, JsonObject> m = new LinkedHashMap<>();
        for (var e : l) m.putIfAbsent(e.getKey(), e.getValue());
        return m;
    }

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_presets.json"); }

    private static Map<String, JsonObject> own() {
        Map<String, JsonObject> m = new LinkedHashMap<>();
        if (Files.exists(path())) try {
            for (var e : JsonParser.parseString(Files.readString(path())).getAsJsonObject().entrySet()) m.put(e.getKey(), e.getValue().getAsJsonObject());
        } catch (Exception e) { BackroomsMod.LOGGER.warn("Couldn't read {}: {}", path(), e.toString()); }
        return m;
    }

    private static void keep(Map<String, JsonObject> m) {
        JsonObject o = new JsonObject();
        m.forEach(o::add);
        try { Files.writeString(path(), new GsonBuilder().setPrettyPrinting().create().toJson(o)); }
        catch (java.io.IOException e) { throw new PanelApi.Refused("The file couldn't be written."); }
    }
}
