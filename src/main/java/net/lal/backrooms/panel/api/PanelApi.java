package net.lal.backrooms.panel.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.PanelConfig;
import net.lal.backrooms.panel.Rank;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Everything the panel can ask for or do, by name. It knows nothing of screens or packets, so that something else (the author's web panel, one day)
 * can stand where the in-game one does: it's handed who is asking, a name and some arguments, and gives an answer back. Each operation says what rank
 * it needs, and that is checked here, every time, whoever asks.
 */
public final class PanelApi {
    /** Who's asking: a player with the panel open, or the server itself (a command block, the console). */
    public record Caller(MinecraftServer server, String name, UUID id, Rank rank, ServerPlayer player, CommandSourceStack source) {
        public static Caller of(ServerPlayer p) {
            return new Caller(p.level().getServer(), p.getGameProfile().name(), p.getUUID(), Rank.of(p), p, p.createCommandSourceStack());
        }

        public static Caller of(CommandSourceStack s) { return s.getPlayer() != null ? of(s.getPlayer()) : new Caller(s.getServer(), s.getTextName(), new UUID(0, 0), Rank.of(s), null, s); }
    }

    /** Said back to whoever asked, in words. */
    public static final class Refused extends RuntimeException {
        public Refused(String why) { super(why, null, false, false); }
    }

    public interface Now { CompoundTag run(Caller who, CompoundTag args); }

    public interface Later { CompletableFuture<CompoundTag> run(Caller who, CompoundTag args); }

    /** @param about one line, for the documentation and the tests */
    public record Op(String name, Rank rank, boolean tile, String about, Later go) {}

    private static final Map<String, Op> OPS = new LinkedHashMap<>();
    private static final Map<UUID, double[]> SPENT = new ConcurrentHashMap<>();

    private PanelApi() {}

    /** An operation that is done at once, on the server's own thread. */
    public static void op(String name, Rank rank, String about, Now go) { later(name, rank, false, about, (w, a) -> CompletableFuture.completedFuture(go.run(w, a))); }

    /** One that's done somewhere else, and answers when it's ready. {@code tile}: it's a piece of map, with a limit of its own. */
    public static void later(String name, Rank rank, boolean tile, String about, Later go) {
        if (OPS.put(name, new Op(name, rank, tile, about, go)) != null) throw new IllegalStateException("Two panel operations called " + name);
    }

    public static java.util.Collection<Op> all() { return java.util.Collections.unmodifiableCollection(OPS.values()); }

    /** Asks for something. {@code answer} gets an error (empty if none) and the data, on the server's thread. */
    public static void ask(Caller who, int version, String name, CompoundTag args, BiConsumer<String, CompoundTag> answer) {
        Op op = OPS.get(name);
        String no = who.rank == Rank.NONE ? "refused" : version != PanelNet.VERSION ? "wrong version" : op == null ? "unknown request" : !who.rank.atLeast(op.rank) ? "refused"
                : !allowed(who, op.tile) ? "too fast" : "";
        if (!no.isEmpty()) { answer.accept(no, new CompoundTag()); return; }
        try {
            op.go.run(who, args).whenComplete((d, e) -> {
                Runnable say = () -> { if (e == null) answer.accept("", d == null ? new CompoundTag() : d); else answer.accept(why(name, e), new CompoundTag()); };
                if (who.server.isSameThread()) say.run(); else who.server.execute(say);
            });
        } catch (RuntimeException e) {
            answer.accept(why(name, e), new CompoundTag());
        }
    }

    private static String why(String name, Throwable e) {
        while (e instanceof java.util.concurrent.CompletionException && e.getCause() != null) e = e.getCause();
        if (e instanceof Refused) return e.getMessage();
        if (e instanceof java.util.concurrent.CancellationException) return "cancelled";
        BackroomsMod.LOGGER.warn("[panel] {} went wrong", name, e);
        return "it went wrong; the server's log says how";
    }

    /** A bucket that fills at so many a second and holds two seconds' worth. */
    private static boolean allowed(Caller who, boolean tile) {
        if (who.player == null) return true;
        PanelConfig c = PanelConfig.get();
        double now = System.nanoTime() / 1e9, per = Math.max(1, tile ? c.tilesPerSecond : c.requestsPerSecond);
        double[] b = SPENT.computeIfAbsent(who.id, k -> new double[]{c.requestsPerSecond * 2, now, c.tilesPerSecond * 2, now});
        int i = tile ? 2 : 0;
        b[i] = Math.min(per * 2, b[i] + (now - b[i + 1]) * per);
        b[i + 1] = now;
        if (b[i] < 1) return false;
        b[i]--;
        return true;
    }

    public static void forget() { SPENT.clear(); }
}
