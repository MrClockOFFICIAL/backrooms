package net.lal.backrooms.panel;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.annotations.SerializedName;

import java.io.InputStreamReader;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

/**
 * Every settings file the mod has. None is named here: a class called SomethingConfig that knows a file called backrooms-something.json is one, and its
 * public fields are its settings. What each is for, how low and high it goes and what it can be are read out of the code by tools/make_settings.py.
 * A change goes into the file and the file is read again, by the same code that reads it when the game starts: what that won't have, the panel can't do.
 */
public final class Settings {
    private Settings() {}

    /** One file. */
    public record Set(String id, String title, String about, Class<?> of, Path path, Field live, Object usual) {
        public Object now() { try { return of.getMethod("get").invoke(null); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    }

    /** One setting: where it is ("fog.damage", "generatorBuffer.2"), and which field that is, in what. */
    public record One(String path, String group, String title, String about, Class<?> type, String key) {}

    private static Map<String, Set> all;
    private static JsonObject about = new JsonObject();

    /** The first time, this looks through the whole mod: not on the server's thread. */
    public static synchronized Map<String, Set> all() {
        if (all != null) return all;
        try (var in = new InputStreamReader(Settings.class.getResourceAsStream("/data/backrooms/settings_about.json"), StandardCharsets.UTF_8)) {
            about = JsonParser.parseReader(in).getAsJsonObject();
        } catch (Exception e) { BackroomsMod.LOGGER.warn("[panel] no words for the settings: {}", e.toString()); }
        Map<String, Set> l = new TreeMap<>();
        ModClasses.each(c -> {
            String name = c.thisClass().asInternalName(), file = null;
            if (!name.endsWith("Config") || name.contains("$")) return;
            for (var e : c.constantPool()) if (e instanceof java.lang.classfile.constantpool.StringEntry s && s.stringValue().matches("backrooms[-_a-z0-9]*\\.json")) file = s.stringValue();
            if (file == null) return;
            try {
                Class<?> k = Class.forName(name.replace('/', '.'));
                Field live = null;
                for (Field f : k.getDeclaredFields()) if (Modifier.isStatic(f.getModifiers()) && f.getType() == k) live = f;
                if (live == null) return;
                live.setAccessible(true);
                var make = k.getDeclaredConstructor();
                make.setAccessible(true);
                String id = k.getSimpleName().substring(0, k.getSimpleName().length() - 6);
                l.put(id, new Set(id, title(file), words("about", k.getSimpleName()), k, FabricLoader.getInstance().getConfigDir().resolve(file), live, make.newInstance()));
            } catch (ReflectiveOperationException | LinkageError e) { BackroomsMod.LOGGER.warn("[panel] {} can't be read: {}", name, e.toString()); }
        });
        return all = l;
    }

    /** Whether they've been looked for yet. */
    static boolean ready() { return all != null; }

    public static Set get(String id) { return all().get(id); }

    /** What the file is about, going by what it's called: a level by its own name. */
    private static String title(String file) {
        String w = file.substring(9, file.length() - 5).replaceAll("^[-_]", "").replace('-', '_');
        var v = net.lal.backrooms.Locator.level(w);
        return v != null ? v.title() : w.isEmpty() ? "The mod" : w.equals("level1") ? "The Parking Lot" : Search.words(w);
    }

    private static String words(String what, String key) {
        JsonObject o = about.getAsJsonObject(what);
        return o != null && o.has(key) ? o.get(key).getAsString() : "";
    }

    private static String spaced(String s) {
        String w = s.replaceAll("(?<=[a-z0-9])(?=[A-Z])", " ").replace('_', ' ').toLowerCase(Locale.ROOT);
        return w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1);
    }

    // ------------------------------------------------------------------ what's in a file

    private static boolean plain(Class<?> t) { return t.isPrimitive() || t == String.class || t.isEnum() || Number.class.isAssignableFrom(t) || t == Boolean.class; }

    /** Every setting in it, in the order it's written. */
    public static List<One> in(Set s) {
        List<One> l = new ArrayList<>();
        walk(s.usual, s.now(), s.of.getSimpleName(), "", "", l, 0);
        return l;
    }

    private static void walk(Object usual, Object now, String key, String at, String group, List<One> l, int deep) {
        if (now == null || deep > 4) return;
        for (Field f : now.getClass().getFields()) {
            if (Modifier.isStatic(f.getModifiers()) || Modifier.isTransient(f.getModifiers())) continue;
            try {
                Object v = f.get(now);
                String k = key + "." + f.getName(), p = at + f.getName(), say = words("about", k), t = spaced(f.getName());
                if (say.endsWith("Not to be changed.") || f.getName().equals("configVersion")) continue;
                if (plain(f.getType())) l.add(new One(p, group, t, say, f.getType(), k));
                else if (v == null) continue;
                else if (f.getType().isArray() && plain(f.getType().componentType())) { for (int i = 0; i < Array.getLength(v); i++) l.add(new One(p + "." + i, group, t + ", " + (i + 1), say, f.getType().componentType(), k)); }
                else if (v instanceof Map<?, ?> m && f.getGenericType() instanceof ParameterizedType q && q.getActualTypeArguments()[1] instanceof Class<?> c && plain(c)) { for (Object n : m.keySet()) l.add(new One(p + "." + n, t, spaced("" + n), say, c, k)); }
                else if (v instanceof List<?> m) {
                    if (f.getGenericType() instanceof ParameterizedType q && q.getActualTypeArguments()[0] instanceof Class<?> c)
                        for (int i = 0; i < m.size(); i++) if (plain(c)) l.add(new One(p + "." + i, group, t + ", " + (i + 1), say, c, k)); else walk(null, m.get(i), nest(c), p + "." + i + ".", t + ", " + (i + 1), l, deep + 1);
                } else if (f.getType().getName().startsWith("net.lal.")) walk(null, v, nest(f.getType()), p + ".", (group.isEmpty() ? "" : group + ": ") + t, l, deep + 1);
            } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
    }

    private static String nest(Class<?> c) { return c.getName().substring(c.getName().lastIndexOf('.') + 1).replace('$', '.'); }

    /** What a setting is in {@code o}; null if there's no such thing in it. */
    @SuppressWarnings("unchecked")
    static Object read(Object o, String path) {
        for (String s : path.split("\\.")) {
            if (o == null) return null;
            try {
                if (o.getClass().isArray()) { int i = Integer.parseInt(s); o = i < Array.getLength(o) ? Array.get(o, i) : null; }
                else if (o instanceof List<?> l) { int i = Integer.parseInt(s); o = i < l.size() ? l.get(i) : null; }
                else if (o instanceof Map<?, ?> m) o = ((Map<Object, Object>) m).get(m.keySet().stream().filter(k -> s.equals("" + k)).findFirst().orElse(null));
                else o = o.getClass().getField(s).get(o);
            } catch (ReflectiveOperationException | NumberFormatException e) { return null; }
        }
        return o;
    }

    static String text(Object v) {
        if (v instanceof Double || v instanceof Float) { String s = new java.math.BigDecimal(v.toString()).stripTrailingZeros().toPlainString(); return s; }
        return v == null ? "" : v instanceof Enum<?> e ? e.name() : v.toString();
    }

    /** How low and how high it goes: as the code that reads it says, or as its words do; null if neither does. */
    static double[] limits(One o, Object usual) {
        if (!(usual instanceof Number n)) return null;
        JsonObject l = about.getAsJsonObject("limits");
        if (l != null && l.has(o.key)) {
            var a = l.getAsJsonArray(o.key);
            for (int i = 0; i + 1 < a.size(); i += 2) { double lo = a.get(i).getAsDouble(), hi = a.get(i + 1).getAsDouble(); if (n.doubleValue() >= lo && n.doubleValue() <= hi) return new double[]{lo, hi}; }
        }
        return (o.type == double.class || o.type == float.class) && n.doubleValue() <= 1 && n.doubleValue() >= 0 && o.path.matches(".*(Chance|Odds|Share|chance)") ? new double[]{0, 1} : null;
    }

    static List<String> choices(One o) {
        List<String> l = new ArrayList<>();
        if (o.type.isEnum()) for (Object e : o.type.getEnumConstants()) l.add(((Enum<?>) e).name());
        JsonObject c = about.getAsJsonObject("choices");
        if (o.type == String.class && c != null && c.has(o.key)) c.getAsJsonArray(o.key).forEach(e -> l.add(e.getAsString()));
        return l;
    }

    private static boolean restart(One o) {
        var l = about.getAsJsonArray("restart");
        if (l != null) for (JsonElement e : l) if (e.getAsString().equals(o.key)) return true;
        return false;
    }

    // ------------------------------------------------------------------ for whoever asks

    public static CompoundTag files() {
        ListTag l = new ListTag();
        for (Set s : all().values()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", s.id);
            t.putString("title", s.title);
            t.putString("about", s.about);
            t.putString("file", s.path.getFileName().toString());
            int n = 0, m = 0;
            Object now = s.now();
            for (One o : in(s)) { m++; Object u = read(s.usual, o.path); if (u != null && !text(u).equals(text(read(now, o.path)))) n++; }
            t.putInt("n", m);
            t.putInt("changed", n);
            l.add(t);
        }
        CompoundTag d = new CompoundTag();
        d.put("files", l);
        return d;
    }

    /** What's in one file; or, with no file, every setting that has to do with {@code find}. */
    public static CompoundTag list(String file, String find) {
        ListTag l = new ListTag();
        String w = find.strip().toLowerCase(Locale.ROOT);
        for (Set s : file.isEmpty() ? all().values() : List.of(need(file))) {
            Object now = s.now();
            for (One o : in(s)) {
                if (!w.isEmpty() && !(o.title + " " + o.group + " " + o.about + " " + s.title).toLowerCase(Locale.ROOT).contains(w)) continue;
                CompoundTag t = one(s, o, now);
                if (file.isEmpty()) t.putString("of", s.title);
                l.add(t);
            }
        }
        CompoundTag d = new CompoundTag();
        d.put("settings", l);
        return d;
    }

    private static CompoundTag one(Set s, One o, Object now) {
        CompoundTag t = new CompoundTag();
        Object v = read(now, o.path), u = read(s.usual, o.path);
        t.putString("file", s.id);
        t.putString("path", o.path);
        t.putString("title", o.title);
        if (!o.group.isEmpty()) t.putString("group", o.group);
        t.putString("about", o.about);
        List<String> c = choices(o);
        boolean whole = o.type == int.class || o.type == long.class || o.type == Integer.class || o.type == Long.class;
        t.putString("type", v instanceof Boolean ? "switch" : v instanceof Number ? whole ? "whole" : "number" : c.isEmpty() ? "text" : "choice");
        t.putString("value", text(v));
        t.putString("usual", u == null ? text(v) : text(u));
        double[] m = limits(o, u == null ? v : u);
        if (m != null) { t.putDouble("from", m[0]); t.putDouble("to", m[1]); }
        if (!c.isEmpty()) { ListTag q = new ListTag(); for (String x : c) q.add(StringTag.valueOf(x)); t.put("choices", q); }
        if (restart(o)) t.putBoolean("restart", true);
        return t;
    }

    static Set need(String file) {
        Set s = get(file);
        if (s == null) throw new IllegalArgumentException("There are no such settings.");
        return s;
    }

    /** Changes one. Returns how it is after: what was asked for may have been too much. */
    public static synchronized CompoundTag set(String file, String path, String value) {
        Set s = need(file);
        change(s, Map.of(path, value));
        for (One o : in(s)) if (o.path.equals(path)) return one(s, o, s.now());
        throw new IllegalArgumentException("There's no such setting.");
    }

    /** Changes several in one file at once. A value of null: as it usually is. */
    static synchronized void change(Set s, Map<String, String> to) {
        Object now = s.now();
        Map<String, JsonPrimitive> all = new LinkedHashMap<>();
        for (One o : in(s)) if (to.containsKey(o.path)) {
            Object usual = read(s.usual, o.path), v = read(now, o.path);
            String w = to.get(o.path);
            if (w == null) { if (usual == null) continue; w = text(usual); }
            all.put(o.path, value(o, w, usual == null ? v : usual));
        }
        if (all.size() < to.size() && to.values().stream().noneMatch(java.util.Objects::isNull)) throw new IllegalArgumentException("There's no such setting.");
        JsonObject j;
        try { j = JsonParser.parseString(Files.readString(s.path)).getAsJsonObject(); }
        catch (Exception e) { throw new IllegalArgumentException("The file " + s.path.getFileName() + " can't be read. Mend it, or put it all back as usual."); }
        all.forEach((p, v) -> put(j, now, p.split("\\."), 0, v));
        write(s, new GsonBuilder().setPrettyPrinting().create().toJson(j));
    }

    /** A value as it goes in the file, if it's one this setting could have. */
    private static JsonPrimitive value(One o, String w, Object usual) {
        w = w.strip();
        if (usual instanceof Boolean) {
            if (!w.equals("true") && !w.equals("false")) throw new IllegalArgumentException("That can only be on or off.");
            return new JsonPrimitive(w.equals("true"));
        }
        if (usual instanceof Number n) {
            double v;
            try { v = Double.parseDouble(w); } catch (NumberFormatException e) { throw new IllegalArgumentException("That isn't a number."); }
            double[] m = limits(o, usual);
            if (!Double.isFinite(v) || Math.abs(v) > 2e9) throw new IllegalArgumentException("That's too much.");
            if (m != null) v = Math.clamp(v, m[0], m[1]); else if (v < 0 && n.doubleValue() >= 0) throw new IllegalArgumentException("That can't be less than nothing.");
            return usual instanceof Integer || usual instanceof Long ? new JsonPrimitive(Math.round(v)) : new JsonPrimitive(new java.math.BigDecimal(text(v)));
        }
        List<String> c = choices(o);
        if (!c.isEmpty() && !c.contains(w)) throw new IllegalArgumentException("That can only be " + String.join(", ", c) + ".");
        if (w.length() > 200) throw new IllegalArgumentException("That's too long.");
        return new JsonPrimitive(w);
    }

    /** Into the file, under whatever name the file has it. */
    private static void put(JsonElement j, Object in, String[] p, int i, JsonPrimitive v) {
        boolean last = i == p.length - 1;
        if (j.isJsonArray()) {
            int n = Integer.parseInt(p[i]);
            if (last) j.getAsJsonArray().set(n, v); else put(j.getAsJsonArray().get(n), ((List<?>) in).get(n), p, i + 1, v);
            return;
        }
        JsonObject o = j.getAsJsonObject();
        String name = p[i];
        Object next = null;
        if (!(in instanceof Map<?, ?>)) try {
            Field f = in.getClass().getField(p[i]);
            next = f.get(in);
            SerializedName s = f.getAnnotation(SerializedName.class);
            String low = p[i].replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
            name = s != null ? s.value() : o.has(low) ? low : p[i];
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        if (last) o.add(name, v); else put(o.get(name), next, p, i + 1, v);
    }

    /** All of a file as usual. */
    static synchronized void reset(Set s) { write(s, null); }

    /** What's in the file (null: there isn't one), and has it read again. */
    static synchronized void write(Set s, String text) {
        try {
            if (text == null) Files.deleteIfExists(s.path); else Files.writeString(s.path, text);
            Method load = null;
            for (Method m : s.of.getDeclaredMethods()) if (m.getName().equals("load") && m.getParameterCount() == 0 && m.getReturnType() == void.class && Modifier.isStatic(m.getModifiers())) load = m;
            if (load != null) { load.setAccessible(true); load.invoke(null); } else s.live.set(null, null);
            s.now();
        } catch (java.io.IOException | ReflectiveOperationException e) {
            BackroomsMod.LOGGER.warn("[panel] couldn't change {}: {}", s.path, e.toString());
            throw new IllegalArgumentException("The file couldn't be written.");
        }
    }

    static String file(Set s) { try { return Files.exists(s.path) ? Files.readString(s.path) : null; } catch (java.io.IOException e) { return null; } }
}
