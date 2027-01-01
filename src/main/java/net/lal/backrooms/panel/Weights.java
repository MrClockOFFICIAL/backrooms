package net.lal.backrooms.panel;

import java.lang.classfile.ClassModel;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import net.lal.backrooms.BackroomsMod;

/**
 * How rare the rare places are, for trying things out: every number in the mod that says "one in so many", which is any that may be changed and is called
 * SOMETHING_IN or SOMETHING_RARITY. Nobody writes them down here: the mod's own classes are looked through. Changes last until the world is closed.
 */
public final class Weights {
    private Weights() {}

    public record Weight(String id, String place, String title, Field field, double usual) {
        public double now() { try { return ((Number) field.get(null)).doubleValue(); } catch (IllegalAccessException e) { throw new IllegalStateException(e); } }

        public void set(double v) {
            try {
                Class<?> t = field.getType();
                if (t == int.class) field.setInt(null, (int) Math.round(v)); else if (t == float.class) field.setFloat(null, (float) v); else field.setDouble(null, v);
            } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
    }

    private static Map<String, Weight> all;

    /** The first time, this reads a couple of thousand small files: not on the server's thread. */
    public static synchronized Collection<Weight> all() {
        if (all == null) {
            Map<String, Weight> l = new TreeMap<>();
            ModClasses.each(c -> look(c, l));
            all = new LinkedHashMap<>(l);
        }
        return all.values();
    }

    public static Weight get(String id) { all(); return all.get(id); }

    private static void look(ClassModel c, Map<String, Weight> l) {
        for (var q : c.fields()) {
            String n = q.fieldName().stringValue(), t = q.fieldType().stringValue();
            if (!n.endsWith("_IN") && !n.endsWith("_RARITY") || !(t.equals("I") || t.equals("F") || t.equals("D"))) continue;
            if (!q.flags().has(AccessFlag.PUBLIC) || !q.flags().has(AccessFlag.STATIC) || q.flags().has(AccessFlag.FINAL)) continue;
            String name = c.thisClass().asInternalName(), of = name.substring(name.lastIndexOf('/') + 1);
            try {
                Field r = Class.forName(name.replace('/', '.')).getField(n);
                double v = ((Number) r.get(null)).doubleValue();
                l.put(of + "." + n, new Weight(of + "." + n, words(of), words(n.substring(0, n.lastIndexOf('_'))), r, v));
            } catch (ReflectiveOperationException | LinkageError e) { BackroomsMod.LOGGER.warn("[panel] {}.{} can't be read: {}", of, n, e.toString()); }
        }
    }

    /** "HomePlan" or "WAY_BACK" as somebody would say it. */
    private static String words(String s) {
        String w = s.equals(s.toUpperCase(Locale.ROOT)) ? s.replace('_', ' ') : s.replaceAll("(?<=[a-z0-9])(?=[A-Z])", " ").replaceAll(" (Generator|Builder|Plan)$", "");
        w = w.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(w.charAt(0)) + w.substring(1);
    }

    /** Everything as it was. */
    public static synchronized void back() { if (all != null) for (Weight w : all.values()) if (w.now() != w.usual) w.set(w.usual); }
}
