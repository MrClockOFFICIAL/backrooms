package net.lal.backrooms.panel.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.panel.api.PanelNet;
import net.minecraft.nbt.CompoundTag;

/** The panel's end of the line: asks the server for things and hands the answers to whoever asked. */
public final class Link {
    private record Waiting(Consumer<CompoundTag> then, Consumer<String> no) {}

    private static final Map<Integer, Waiting> WAITING = new HashMap<>();
    private static final Map<String, Consumer<CompoundTag>> TOPICS = new HashMap<>();
    private static int next;

    private Link() {}

    public static boolean here() { return ClientPlayNetworking.canSend(PanelNet.Ask.TYPE); }

    /** {@code no} is told why, if it doesn't work (null: say so in a corner of the panel). */
    public static void ask(String op, CompoundTag args, Consumer<CompoundTag> then, Consumer<String> no) {
        if (!here()) { if (no != null) no.accept("This server doesn't have the panel."); return; }
        int id = ++next & 0xFFFFFF;
        WAITING.put(id, new Waiting(then, no != null ? no : PanelScreen::trouble));
        ClientPlayNetworking.send(new PanelNet.Ask(PanelNet.VERSION, id, op, args));
    }

    public static void ask(String op, CompoundTag args, Consumer<CompoundTag> then) { ask(op, args, then, null); }

    static void answered(PanelNet.Answer a) {
        Waiting w = WAITING.remove(a.id());
        if (w == null) return;
        if (a.error().isEmpty()) { if (w.then != null) w.then.accept(a.data()); }
        else w.no.accept(say(a.error()));
    }

    private static String say(String e) {
        return switch (e) {
            case "refused" -> "You're not allowed to do that.";
            case "wrong version" -> "Your mod and the server's are different versions.";
            case "too fast" -> "Too many requests at once.";
            default -> e;
        };
    }

    public static void on(String topic, Consumer<CompoundTag> go) { TOPICS.put(topic, go); }

    static void pushed(PanelNet.Push p) {
        var go = TOPICS.get(p.topic());
        if (go != null) go.accept(p.data());
    }

    static void hangUp() { WAITING.clear(); }

    /** Arguments, in pairs. */
    public static CompoundTag args(Object... kv) {
        CompoundTag t = new CompoundTag();
        for (int i = 0; i < kv.length; i += 2) {
            String k = (String) kv[i];
            switch (kv[i + 1]) {
                case String s -> t.putString(k, s);
                case Integer n -> t.putInt(k, n);
                case Long n -> t.putLong(k, n);
                case Double n -> t.putDouble(k, n);
                case Boolean b -> t.putBoolean(k, b);
                case net.minecraft.nbt.Tag n -> t.put(k, n);
                default -> throw new IllegalArgumentException(k);
            }
        }
        return t;
    }
}
