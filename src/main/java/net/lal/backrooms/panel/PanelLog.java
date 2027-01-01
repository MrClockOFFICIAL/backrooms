package net.lal.backrooms.panel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** What admins did: who, when, what, and what it was before. One line of JSON each, in the world's folder; older than {@link PanelConfig#logDays} is thrown away. */
public final class PanelLog {
    /** {@code kind}: what sort of thing ("setting", "player", "creature", "event", "world", "items"). */
    public record Entry(long id, long at, String who, String kind, String what, String before, String after, boolean undone) {}

    private static final Gson GSON = new Gson();
    private static final List<Entry> ALL = new ArrayList<>();
    /** How to take back what can be taken back, while the server's up: by entry. */
    private static final java.util.Map<Long, Runnable> UNDO = new java.util.HashMap<>();
    private static Path file;
    private static long next = 1;

    private PanelLog() {}

    static synchronized void open(MinecraftServer s) {
        ALL.clear();
        UNDO.clear();
        next = 1;
        file = s.getWorldPath(LevelResource.ROOT).resolve("backrooms_panel_log.jsonl");
        if (!Files.exists(file)) return;
        long oldest = PanelConfig.get().logDays <= 0 ? 0 : System.currentTimeMillis() - PanelConfig.get().logDays * 86_400_000L;
        int lost = 0;
        try {
            for (String l : Files.readAllLines(file)) {
                Entry e = null;
                try { e = GSON.fromJson(l, Entry.class); } catch (RuntimeException broken) { /* (a line cut short when the game was killed) */ }
                if (e == null || e.at < oldest) { lost++; continue; }
                ALL.add(e);
                next = Math.max(next, e.id + 1);
            }
            if (lost > 0) rewrite();
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("[panel] could not read the log: {}", e.toString());
        }
    }

    static synchronized void close() {
        file = null;
        ALL.clear();
        UNDO.clear();
    }

    private static void rewrite() throws IOException {
        Path t = file.resolveSibling(file.getFileName() + ".new");
        Files.write(t, ALL.stream().map(GSON::toJson).toList());
        Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /** Writes something down. {@code undo} (or null) takes it back. */
    public static synchronized long add(PanelApi.Caller who, String kind, String what, String before, String after, Runnable undo) {
        Entry e = new Entry(next++, System.currentTimeMillis(), who.name(), kind, what, before, after, false);
        ALL.add(e);
        if (undo != null) UNDO.put(e.id, undo);
        if (file != null) try {
            Files.writeString(file, GSON.toJson(e) + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException x) {
            BackroomsMod.LOGGER.warn("[panel] could not write the log: {}", x.toString());
        }
        BackroomsMod.LOGGER.info("[panel] {}: {}{}", who.name(), what, before.isEmpty() && after.isEmpty() ? "" : " (" + before + " to " + after + ")");
        return e.id;
    }

    static CompoundTag undo(PanelApi.Caller who, long id) {
        Runnable r;
        Entry was = null;
        synchronized (PanelLog.class) {
            r = UNDO.remove(id);
            for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).id == id) {
                Entry e = was = ALL.get(i);
                if (r != null) ALL.set(i, new Entry(e.id, e.at, e.who, e.kind, e.what, e.before, e.after, true));
            }
        }
        if (r == null || was == null) throw new PanelApi.Refused("That can't be undone.");
        r.run();
        synchronized (PanelLog.class) { try { if (file != null) rewrite(); } catch (IOException x) { BackroomsMod.LOGGER.warn("[panel] could not write the log: {}", x.toString()); } }
        add(who, was.kind, "Undid: " + was.what, was.after, was.before, null);
        return new CompoundTag();
    }

    public static synchronized List<Entry> all() { return List.copyOf(ALL); }

    static synchronized CompoundTag read(String kind, String find, int from, int n) {
        ListTag l = new ListTag();
        int seen = 0, total = 0;
        String f = find.toLowerCase(java.util.Locale.ROOT);
        for (int i = ALL.size() - 1; i >= 0; i--) {
            Entry e = ALL.get(i);
            if (!kind.isEmpty() && !kind.equals(e.kind) || !f.isEmpty() && !(e.who + " " + e.what).toLowerCase(java.util.Locale.ROOT).contains(f)) continue;
            total++;
            if (seen++ < from || l.size() >= n) continue;
            CompoundTag t = new CompoundTag();
            t.putLong("id", e.id);
            t.putLong("at", e.at);
            t.putString("who", e.who);
            t.putString("kind", e.kind);
            t.putString("what", e.what);
            t.putString("before", e.before);
            t.putString("after", e.after);
            t.putBoolean("undone", e.undone);
            t.putBoolean("undo", UNDO.containsKey(e.id));
            l.add(t);
        }
        CompoundTag d = new CompoundTag();
        d.put("entries", l);
        d.putInt("total", total);
        return d;
    }
}
