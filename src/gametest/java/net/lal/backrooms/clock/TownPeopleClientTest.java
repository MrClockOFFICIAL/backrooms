package net.lal.backrooms.clock;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.clock.TownFolk.Person;
import net.lal.backrooms.clock.TownPlan.Type;
import net.lal.backrooms.level1.halls.Talk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Knowing the residents: they remember you and tell their own; every favour can be done and thanked; a room can be let and slept in by day; the dead are mourned, the newborn grow up. */
public class TownPeopleClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    static ServerLevel L(net.minecraft.server.MinecraftServer s) { return ClockDimension.level(s); }
    static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    /** Waits on the server's own ticks, up to {@code most} of them. */
    static boolean until(ClientGameTestContext ctx, TestServerContext server, int most, java.util.function.Predicate<net.minecraft.server.MinecraftServer> ok) {
        int from = server.computeOnServer(s -> s.getTickCount());
        while (server.computeOnServer(s -> s.getTickCount()) - from < most) {
            if (server.computeOnServer(ok::test)) return true;
            ctx.waitTicks(2);
        }
        return server.computeOnServer(ok::test);
    }

    static void time(TestServerContext server, double hour) {
        server.runOnServer(s -> {
            ServerLevel L = L(s);
            long t = L.getDefaultClockTime();
            s.clockManager().setTotalTicks(TownTime.clock(s), t + Math.floorMod(Math.round(hour * 1000) - 6000 - t, 24000L));
            TownLives.moved(L);
        });
    }

    static void tp(TestServerContext server, BlockPos b) { server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %d.5 %d %d.5", b.getX(), b.getY(), b.getZ())); }

    /** Fetches a resident and stands you in front of them. */
    static ClockManEntity meet(ServerLevel L, ServerPlayer p, Person q) {
        TownDay.Where w = TownLives.now.where(q);
        BlockPos at = BlockPos.containing(w.x(), w.y(), w.z());
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) L.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        ClockManEntity c = TownLives.now.bring(q);
        if (c == null) return null;
        p.teleportTo(L, c.getX(), c.getY(), c.getZ() + .9, java.util.Set.of(), 180, 0, false);
        return c;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p minecraft:resistance infinite 5 true");
            ctx.runOnClient(mc -> mc.options.renderDistance().set(5));
            tp(server, ClockDimension.arrival());
            server.runCommand("gamerule advance_time true");
            time(server, 10);
            check(until(ctx, server, 1200, s -> TownLives.of(L(s)) != null && TownLives.now.folk != null), "the town's people were never worked out");
            ctx.waitTicks(20);

            // 1. somebody met is remembered, whatever is said has the time in it somewhere, and there are lines enough
            String r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                ServerPlayer p = me(s);
                TownFolk f = TownLives.now.folk;
                Person q = f.all.stream().filter(o -> o != null && o.job.equals("baker") && !o.child).findFirst().orElseThrow();
                ClockManEntity c = meet(L, p, q);
                if (c == null) return "couldn't fetch " + q.name();
                TownTalk.talk(p, c, "hello");
                TownData.View v = TownData.get(L).view(p.getUUID(), q.id);
                if (v.met != 1 || v.score < 1) return "not remembered: met " + v.met + ", score " + v.score;
                if (!TownTalk.time(10.25).equals("a quarter past ten") || !TownTalk.time(8.75).equals("a quarter to nine") || !TownTalk.time(0).equals("twelve o'clock")) return "the time is said wrong: " + TownTalk.time(10.25) + ", " + TownTalk.time(8.75) + ", " + TownTalk.time(0);
                TownTalk.think(L, p, q, -40);
                int told = 0;
                for (Person o : f.friends(q)) if (TownData.get(L).view(p.getUUID(), o.id).score < 0) told++;
                for (Person o : f.family(q)) if (o != q && TownData.get(L).view(p.getUUID(), o.id).score < 0) told++;
                if (!TownTalk.cold(TownData.get(L).of(p.getUUID()), v)) return "hurt, and not cold: " + v.score;
                if (told == 0 && !(f.friends(q).isEmpty() && f.family(q).isEmpty())) return "nobody was told";
                if (TownTalk.town(p) >= 0) return "the town thinks no worse of you";
                TownTalk.think(L, p, q, 60);
                return "ok, " + told + " told";
            });
            System.out.println("[people] memory: " + r);
            check(r.startsWith("ok"), r);
            int lines = 0;
            for (var fd : TownLines.class.getDeclaredFields()) try {
                fd.setAccessible(true);
                Object o = fd.get(null);
                if (o instanceof String[] a) lines += a.length;
                if (o instanceof Map<?, ?> m) for (Object a : m.values()) lines += ((String[]) a).length;
            } catch (IllegalAccessException e) { throw new AssertionError(e); }
            System.out.println("[people] " + lines + " lines");
            check(lines >= 150, "only " + lines + " lines to say");

            // 2. each favour, from the asking to the thanks
            for (String kind : new String[]{"letter", "flour", "fence", "pet", "stall"}) {
                time(server, 10);
                ctx.waitTicks(5);
                r = server.computeOnServer(s -> ask(L(s), me(s), kind));
                System.out.println("[people] " + kind + ": " + r);
                check(r.startsWith("ok"), kind + ": " + r);
                if (kind.equals("pet") || kind.equals("stall")) {
                    server.runOnServer(s -> { BlockPos b = BlockPos.of(TownData.get(L(s)).of(me(s).getUUID()).favour.at); for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) L(s).getChunk((b.getX() >> 4) + x, (b.getZ() >> 4) + z); me(s).teleportTo(L(s), b.getX() + 1.5, b.getY(), b.getZ() + .5, java.util.Set.of(), 0, 0, false); });
                    check(until(ctx, server, 1500, s -> TownData.get(L(s)).of(me(s).getUUID()).favour.done), kind + " was never done: " + server.computeOnServer(s -> TownData.get(L(s)).of(me(s).getUUID()).favour.n));
                }
                r = server.computeOnServer(s -> finish(L(s), me(s)));
                System.out.println("[people] " + kind + ", done: " + r);
                check(r.startsWith("ok"), kind + ": " + r);
            }

            // 3. a room of your own: asked for, a key, a bed that works by day; and it's nobody else's
            time(server, 10);
            r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                ServerPlayer p = me(s);
                TownData.Known k = TownData.get(L).of(p.getUUID());
                Person q = TownLives.now.folk.all.stream().filter(o -> o != null && !o.child && o.home != null).findFirst().orElseThrow();
                k.town = 40;
                ClockManEntity c = meet(L, p, q);
                TownTalk.talk(p, c, "room");
                if (k.let == null) return "no room to let";
                TownPlan.Lot l = TownLives.now.plan.lots.get(k.let.lot);
                TownCanvas.Mark door = TownLives.now.folk.marks.get(l.id()).stream().filter(m -> m.kind() == TownCanvas.DOOR).findFirst().orElseThrow();
                if (!k.keys.contains(l.id()) || !TownTalk.key(L, door.at(), p)) return "the key doesn't fit: " + k.keys + ", " + l + ", " + door;
                BlockPos bed = BlockPos.of(k.let.bed);
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) L.getChunk((bed.getX() >> 4) + x, (bed.getZ() >> 4) + z);
                p.teleportTo(L, bed.getX() + .5, bed.getY() + .6, bed.getZ() + .5, java.util.Set.of(), 0, 0, false);
                long was = L.getDefaultClockTime();
                TownTalk.sleep(L, p, bed);
                long now = L.getDefaultClockTime();
                return (now > was + 1000 ? "ok" : "didn't sleep") + ", " + TownTalk.where(l) + ", woke at " + TownTime.say(TownTime.hour(L));
            });
            System.out.println("[people] a room: " + r);
            check(r.startsWith("ok") && r.contains("woke at 7:"), r);

            // 4. a death: the house goes dark, those who loved them go to the cemetery next day, the bed is empty and then somebody comes
            time(server, 9);
            ctx.waitTicks(10);
            r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                TownLives t = TownLives.now;
                Person q = t.folk.all.stream().filter(o -> o != null && !o.child && o.home != null && o.home.type() == Type.TERRACE && t.folk.family(o).stream().filter(x -> x != null && x != o).count() >= 1).findFirst().orElseThrow();
                int kin = t.folk.family(q).stream().filter(x -> x != q).findFirst().orElseThrow().id;
                ClockManEntity c = meet(L, me(s), q);
                if (c == null) return "couldn't fetch them";
                c.hurtServer(L, L.damageSources().generic(), 1000);
                if (t.folk.all.get(q.id) != null) return "still on the town's list";
                if (TownData.get(L).s.dead.stream().noneMatch(x -> x.bed == q.id)) return "no one wrote it down";
                TownData.Bed b = TownData.get(L).s.beds.get(q.id);
                long day = TownTime.day(L);
                if (b == null || b.from < day + 6 || b.from > day + 10) return "the bed is filled on day " + (b == null ? "never" : b.from - day);
                s.clockManager().setTotalTicks(TownTime.clock(s), L.getDefaultClockTime() + 24000);
                TownLives.moved(L);
                boolean mourns = t.stops(t.folk.all.get(kin)).stream().anyMatch(x -> x.lot() != null && x.lot().type() == Type.CEMETERY);
                if (!mourns) return "their family doesn't go to the funeral: " + t.stops(t.folk.all.get(kin)).stream().map(TownDay.Stop::why).toList();
                return "ok " + q.id + " " + (b.from - day) + " " + q.name();
            });
            System.out.println("[people] a death: " + r);
            check(r.startsWith("ok"), r);
            int bed = Integer.parseInt(r.split(" ")[1]);
            String gone = r.substring(r.indexOf(' ', r.indexOf(' ', 3) + 1) + 1);
            server.runOnServer(s -> { s.clockManager().setTotalTicks(TownTime.clock(s), L(s).getDefaultClockTime() + 24000L * 10); TownLives.moved(L(s)); });
            check(until(ctx, server, 400, s -> TownLives.now.folk.all.get(bed) != null), "nobody new ever came");
            String who = server.computeOnServer(s -> TownLives.now.folk.all.get(bed).name());
            System.out.println("[people] and in that bed now: " + who);
            check(!who.equals(gone), "the dead came back: " + who);

            // 5. births, and growing up
            r = server.computeOnServer(s -> {
                TownData d = TownData.get(L(s));
                Integer kid = null;
                for (var e : d.s.beds.entrySet()) if (e.getValue().born >= 0) kid = e.getKey();
                return kid == null ? "" : kid + "";
            });
            for (int k = 0; k < 6 && r.isEmpty(); k++) {
                server.runOnServer(s -> { s.clockManager().setTotalTicks(TownTime.clock(s), L(s).getDefaultClockTime() + 24000L * 8); TownLives.moved(L(s)); });
                ctx.waitTicks(20);
                r = server.computeOnServer(s -> { for (var e : TownData.get(L(s)).s.beds.entrySet()) if (e.getValue().born >= 0) return e.getKey() + ""; return ""; });
            }
            check(!r.isEmpty(), "nobody was born in fifty days");
            int kid = Integer.parseInt(r);
            r = server.computeOnServer(s -> { Person q = TownLives.now.folk.all.get(kid); return q == null ? "none" : q.name() + ", child " + q.child + ", " + (TownTime.day(L(s)) - TownData.get(L(s)).s.beds.get(kid).born) + " days old"; });
            System.out.println("[people] born: " + r);
            check(r.contains("child true") || Integer.parseInt(r.replaceAll(".*, (\\d+) days old", "$1")) >= 20, "a newborn should be a child: " + r);
            server.runOnServer(s -> { s.clockManager().setTotalTicks(TownTime.clock(s), L(s).getDefaultClockTime() + 24000L * 21); TownLives.moved(L(s)); });
            check(until(ctx, server, 400, s -> TownLives.now.folk.all.get(kid) != null && !TownLives.now.folk.all.get(kid).child), "they never grew up");

            // 6. all of it is still there after saving
            r = server.computeOnServer(s -> {
                try {
                    var w = TownData.class.getDeclaredMethod("write");
                    var rd = TownData.class.getDeclaredMethod("read", List.class);
                    w.setAccessible(true);
                    rd.setAccessible(true);
                    TownData was = TownData.get(L(s)), is = (TownData) rd.invoke(null, w.invoke(was));
                    return was.s.beds.size() + "/" + is.s.beds.size() + " " + was.s.dead.size() + "/" + is.s.dead.size() + " " + was.of(me(s).getUUID()).let.lot + "/" + is.of(me(s).getUUID()).let.lot;
                } catch (ReflectiveOperationException e) { return e.toString(); }
            });
            System.out.println("[people] saved and read: " + r);
            for (String x : r.split(" ")) check(x.split("/").length == 2 && x.split("/")[0].equals(x.split("/")[1]), "lost in saving: " + r);
        }
    }

    /** Finds somebody who wants this done today, and says yes. */
    private static String ask(ServerLevel L, ServerPlayer p, String kind) {
        TownLives t = TownLives.now;
        TownData.Known k = TownData.get(L).of(p.getUUID());
        k.favour = null;
        long day = TownTime.day(L);
        int tried = 0;
        for (Person q : t.folk.all) {
            if (q == null || !kind.equals(TownTalk.favour(t, q, day))) continue;
            if (TownData.get(L).view(p.getUUID(), q.id).score < 0) TownData.get(L).view(p.getUUID(), q.id).score = 0;
            ClockManEntity c = meet(L, p, q);
            if (c == null || c.act == ClockManEntity.SLEEP) { if (++tried > 12) return "nobody awake wants it"; continue; }
            if (kind.equals("fence")) { BlockPos b = q.bed.at(); for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) L.getChunk((b.getX() >> 4) + x, (b.getZ() >> 4) + z); }
            TownTalk.talk(p, c, "favour");
            if (k.favour == null) { if (++tried > 12) return "asked twelve of them, and nothing"; continue; }
            if (!k.favour.kind.equals(kind)) return "asked for " + k.favour.kind;
            if (kind.equals("letter") && !p.getInventory().hasAnyMatching(i -> i.is(TownTalk.LETTER))) return "no letter was given";
            if (kind.equals("fence") && !p.getInventory().hasAnyMatching(i -> i.is(TownTalk.BOARDS))) return "no boards were given";
            if (kind.equals("fence")) {
                BlockPos b = BlockPos.of(k.favour.at);
                L.getChunk(b);
                if (!L.getBlockState(b).isAir()) return "the fence is still whole at " + b.toShortString() + ": " + L.getBlockState(b);
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(TownTalk.BOARDS)) { p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, p.getInventory().getItem(i).copy()); break; }
                p.teleportTo(L, b.getX() + 1.5, b.getY(), b.getZ() + 1.5, java.util.Set.of(), 0, 0, false);
                var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(b.below()), net.minecraft.core.Direction.UP, b.below(), false);
                net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, L, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                if (!k.favour.done || L.getBlockState(b).isAir()) return "the boards don't go in: " + k.favour.done + ", " + L.getBlockState(b);
            }
            return "ok, " + q.name() + ", " + TownFolk.trade(q);
        }
        return "nobody in town wants it today";
    }

    /** Takes it to whoever it goes to, and back. */
    private static String finish(ServerLevel L, ServerPlayer p) {
        TownLives t = TownLives.now;
        TownData.Known k = TownData.get(L).of(p.getUUID());
        TownData.Favour f = k.favour;
        Person by = t.folk.all.get(f.by), to = f.kind.equals("letter") ? t.folk.all.get(f.to) : by;
        if (f.kind.equals("flour")) {
            Person till = t.folk.all.stream().filter(o -> o != null && o.job.equals("cashier") && o.place != null && o.place.type() == Type.MARKET_HALL).findFirst().orElseThrow();
            TownData.get(L).view(p.getUUID(), till.id).score = 0;
            TownTalk.talk(p, meet(L, p, till), "give");
            if (!f.state.equals("got") || !p.getInventory().hasAnyMatching(i -> i.is(TownTalk.FLOUR))) return "no flour to be had from " + till.name();
        }
        TownData.get(L).view(p.getUUID(), to.id).score = 5;
        int town = k.town, had = count(p);
        ClockManEntity c = meet(L, p, to);
        if (c == null) return "can't find " + to.name();
        c.act = ClockManEntity.IDLE;
        TownTalk.talk(p, c, "give");
        if (k.favour != null) return to.name() + " wouldn't take it";
        int score = TownData.get(L).view(p.getUUID(), to.id).score;
        if (score <= 5 || k.town <= town) return "no thanks for it: " + score + ", town " + town + " to " + k.town;
        if (f.kind.equals("letter") && p.getInventory().hasAnyMatching(i -> i.is(TownTalk.LETTER)) || f.kind.equals("flour") && p.getInventory().hasAnyMatching(i -> i.is(TownTalk.FLOUR))) return "you've still got it";
        return "ok, " + to.name() + " thinks " + score + ", the town " + k.town;
    }

    private static int count(ServerPlayer p) { int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) n += p.getInventory().getItem(i).getCount(); return n; }
}
