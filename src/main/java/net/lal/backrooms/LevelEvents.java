package net.lal.backrooms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.ToLongFunction;

import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.momo.mind.Director;
import net.lal.backrooms.pools.PoolFog;
import net.lal.backrooms.potholes.DustStorm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Everything that happens in the levels by itself and can be made to happen now: each declared once, here, with what it can be told.
 * The admin panel's Events page and its command are made from this list.
 */
public final class LevelEvents {
    private LevelEvents() {}

    /** Whom or what an event is about: a whole level, a player in it, or a spot of ground. */
    public enum Of { LEVEL, PLAYER, PLACE }

    /** Something it can be told: how many seconds, or one of several. */
    public record Opt(String id, String title, int least, int most, int usual, List<String> choices) {
        static Opt secs(String id, String title, int least, int most, int usual) { return new Opt(id, title, least, most, usual, List.of()); }
        static Opt pick(String id, String title, List<String> choices) { return new Opt(id, title, 0, choices.size() - 1, 0, choices); }
    }

    /** What it's been told: {@code p} is null for a whole level, {@code at} is where {@code p} is, or the spot. */
    public record Go(ServerLevel level, ServerPlayer p, BlockPos at, Map<String, Integer> told) {
        public int n(String id) { return told.get(id); }
        int ticks(String id) { return n(id) * 20; }
    }

    /**
     * @param level where it happens (a {@link Locator} word), or "" for wherever a player is
     * @param go    starts it, and says what kept it from starting (null: nothing did)
     * @param stop  ends it early, or null if it can't be
     * @param left  ticks until it's over; 0 if it isn't on, -1 if it's on until it's stopped
     */
    public record Event(String id, String level, String title, String about, Of of, List<Opt> opts, BiFunction<ServerLevel, Go, String> go, Consumer<ServerLevel> stop, ToLongFunction<ServerLevel> left) {}

    private static final Map<String, Event> ALL = new LinkedHashMap<>();

    public static Collection<Event> all() { return java.util.Collections.unmodifiableCollection(ALL.values()); }
    public static Event get(String id) { return ALL.get(id); }

    private static void add(String id, String level, String title, String about, Of of, List<Opt> opts, BiFunction<ServerLevel, Go, String> go, Consumer<ServerLevel> stop, ToLongFunction<ServerLevel> left) {
        if (ALL.put(id, new Event(id, level, title, about, of, opts, go, stop, left)) != null) throw new IllegalStateException("two events called " + id);
    }

    private static void add(String id, String level, String title, String about, Of of, List<Opt> opts, BiFunction<ServerLevel, Go, String> go) { add(id, level, title, about, of, opts, go, null, L -> 0); }

    private static String done(boolean did, String why) { return did ? null : why; }
    private static List<String> names(Enum<?>[] all) { return Arrays.stream(all).map(k -> nice(k.name())).toList(); }
    private static String nice(String s) { s = s.toLowerCase(Locale.ROOT).replace('_', ' '); return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    static {
        // ---- Level 0 and what's under and over it
        add("closing_time", "level0", "Closing time", "The End Is Near closes: the last announcement, then the lights, row by row. For whoever is in the shop.", Of.PLAYER, List.of(Opt.secs("in", "Closes in", 0, 1200, 0)),
                (L, g) -> done(net.lal.backrooms.shop.EndShops.closeIn(L, g.at, g.ticks("in")), "They aren't in The End Is Near, or it's closed already."));
        add("arrow", "level0", "An arrow turns round", "One painted arrow behind the player points the other way when they look again.", Of.PLAYER, List.of(),
                (L, g) -> done(net.lal.backrooms.level0.WaterDamage.turnArrowBehind(L, g.p), "There's no arrow behind them."));
        add("lodger", "level0", "Something in the ceiling", "The Lodger comes for a player.", Of.PLAYER, List.of(),
                (L, g) -> done(net.lal.backrooms.lodger.Lodger.summon(L, g.p) != null, "There's no ceiling near them it could hang from, or it's here already."));
        add("song", "studio", "Do You Like Air Conditioning", "The song comes on down in the Studio, and what comes with it.", Of.LEVEL, List.of(),
                (L, g) -> { if (net.lal.backrooms.studio.StudioSong.here(L).isEmpty()) return "Nobody's in the Studio to play it to."; net.lal.backrooms.studio.StudioSong.start(L); return null; },
                net.lal.backrooms.studio.StudioSong::stop, L -> net.lal.backrooms.studio.StudioSong.playing() ? -1 : 0);

        // ---- the Parking Lot
        add("blackout", "parking_lot", "Blackout", "Every tube in the Parking Lot goes out.", Of.LEVEL, List.of(Opt.secs("seconds", "How long", 5, 600, 35)),
                (L, g) -> { Level1.startBlackout(L, g.ticks("seconds")); return null; }, Level1::endBlackout, L -> Level1.left(L, 0));
        add("heat", "parking_lot", "Heat spike", "The air goes thick and hot, all at once.", Of.LEVEL, List.of(Opt.secs("seconds", "How long", 20, 600, 65)),
                (L, g) -> { Level1.startHeat(L, g.ticks("seconds")); return null; }, L -> Level1.calm(L, true), L -> Level1.left(L, 1));
        add("fog", "parking_lot", "Fog", "The puddles steam, and a grey fog rolls in.", Of.LEVEL, List.of(Opt.secs("seconds", "How long", 20, 600, 75)),
                (L, g) -> { Level1.startFog(L, g.ticks("seconds")); return null; }, L -> Level1.calm(L, false), L -> Level1.left(L, 2));
        add("flicker", "parking_lot", "Flicker", "A patch of tubes near a player starts to go on and off.", Of.PLAYER, List.of(),
                (L, g) -> done(net.lal.backrooms.level1.halls.Flickers.start(L, g.p), "There are no lit tubes near them for it."), net.lal.backrooms.level1.halls.Flickers::end, L -> net.lal.backrooms.level1.halls.Flickers.any() ? -1 : 0);

        // ---- the rest, in the order of the levels
        add("party", "level_fun", "The Party", "A Party in one of the rooms near a player: the music, the lights, and everybody singing.", Of.PLAYER, List.of(),
                (L, g) -> net.lal.backrooms.fun.FunParty.now != null ? "There's one on already." : done(net.lal.backrooms.fun.FunParty.start(L, g.p), "There's no room for one near them."),
                L -> { var o = net.lal.backrooms.fun.FunParty.now; if (o != null) o.t = Math.max(o.t, net.lal.backrooms.fun.FunParty.SONG - 1); },
                L -> { var o = net.lal.backrooms.fun.FunParty.now; return o == null ? 0 : net.lal.backrooms.fun.FunParty.SONG + net.lal.backrooms.fun.FunParty.DARK - o.t; });
        add("doorbell", "liminal_home", "The doorbell", "Somebody's at the door. There's never a door it is.", Of.PLAYER, List.of(), (L, g) -> { net.lal.backrooms.home.HomeThings.doorbell(L, g.p); return null; });
        add("phone", "liminal_home", "A telephone rings", "One of the telephones near a player.", Of.PLAYER, List.of(), (L, g) -> done(net.lal.backrooms.home.HomeThings.ring(L, g.p) != null, "There's no telephone near them."));
        add("step", "level_64bit", "A step moves", "One of the stairs near a player slides out from the rest.", Of.PLAYER, List.of(), (L, g) -> {
            var c = net.lal.backrooms.longstair.Columns.of(g.p);
            if (c != null) for (int k = 4; k < 24; k++) if (net.lal.backrooms.longstair.Restless.start(L, c, net.lal.backrooms.longstair.LongStair.under(g.p.getY()) + (k % 2 == 0 ? k : -k))) return null;
            return "None of the steps near them can.";
        });
        for (PoolFog.Kind k : PoolFog.Kind.values()) {
            boolean thick = k == PoolFog.Kind.THICK;
            add(thick ? "pool_fog" : "chlorine", "poolrooms", thick ? "Thick fog" : "Chlorine leak", thick ? "Fog fills the floor a player is on." : "Chlorine gas fills the floor a player is on. It hurts to breathe.", Of.PLAYER,
                    List.of(Opt.pick("warned", "Begins", List.of("With its warning", "At once"))), (L, g) -> { PoolFog.start(L, g.p, k, g.n("warned") == 0); return null; }, L -> PoolFog.stop(L, k), L -> PoolFog.left(L, k));
        }
        add("power_cut", "pipe_dreams", "Power cut", "The lamps go out one by one in the stretches round a player.", Of.PLAYER, List.of(Opt.secs("seconds", "How long", 10, 600, 90)),
                (L, g) -> { net.lal.backrooms.pipes.Dangers.cut(L, g.p, g.ticks("seconds")); return null; });
        add("behind", "pipe_dreams", "Something behind you", "Behind a player, a lamp goes out or a valve turns.", Of.PLAYER, List.of(), (L, g) -> done(net.lal.backrooms.pipes.PipeLife.behind(L, g.p), "There's nothing behind them that could."));
        add("clay", "motion", "Clay weather", "Motion's weather: something that isn't rain or snow.", Of.LEVEL,
                List.of(Opt.pick("kind", "Which", Arrays.stream(net.lal.backrooms.level94.Level94Weather.Kind.values()).skip(1).map(k -> nice(k.name())).toList())),
                (L, g) -> { if (net.lal.backrooms.level94.Level94.isNight(L)) return "There's none at night."; net.lal.backrooms.level94.Level94Weather.plan(net.lal.backrooms.level94.Level94Weather.Kind.values()[g.n("kind") + 1], L.getGameTime(), 2); return null; },
                L -> net.lal.backrooms.level94.Level94Weather.stop(), L -> net.lal.backrooms.level94.Level94Weather.left(L.getGameTime()));
        add("whistle", "fisher_mill", "The mill's whistle", "It howls, and everything hunting that player turns towards it.", Of.PLAYER, List.of(),
                (L, g) -> done(net.lal.backrooms.fisher_mill.MillWhistle.howl(L, g.p) >= 0, ""));
        add("storm", "potholes", "Dust storm", "A wall of dust comes over the Potholes. Everybody out in it had better find a manhole.", Of.LEVEL, List.of(Opt.pick("from", "Comes from", List.of("North", "East", "South", "West"))),
                (L, g) -> L.players().isEmpty() ? "Nobody's in the Potholes for a storm to roll over." : start(L, g.n("from")), DustStorm::stop, L -> DustStorm.phase() == DustStorm.Phase.NONE ? 0 : -1);
        add("collapse", "potholes", "The road falls in", "The asphalt gives way into a tunnel: there, or at the nearest place it can.", Of.PLACE, List.of(),
                (L, g) -> done(near(g.at, 60, q -> net.lal.backrooms.potholes.Collapses.start(L, q)), "It can't give way there: there has to be a tunnel close by, and nothing built or coned off."));
        add("thirteen", "clock", "The thirteenth hour", "The tower strikes thirteen. Get inside.", Of.LEVEL, List.of(),
                (L, g) -> { if (net.lal.backrooms.clock.TownThirteen.near(L)) return "It's that hour already."; net.lal.backrooms.clock.TownThirteen.begin(L, true); return null; },
                net.lal.backrooms.clock.TownThirteen::end, L -> net.lal.backrooms.clock.TownThirteen.near(L) ? -1 : 0);
        add("oddity", "clock", "A small wrongness", "One of the things in town that nobody will explain.", Of.PLAYER, List.of(Opt.pick("kind", "Which", List.of("They all look up", "The same man twice", "Lamps by day", "The bells", "The clocks"))),
                (L, g) -> net.lal.backrooms.clock.TownThirteen.near(L) ? "Not in the thirteenth hour." : done(net.lal.backrooms.clock.TownOdd.now(L, g.p, g.n("kind")), "Nobody's about for that one, or it's the wrong time of day."));
        add("building", "collective", "It builds something", "A piece of the Collective is put up or taken away near somebody, where nobody is looking.", Of.LEVEL, List.of(),
                (L, g) -> { if (L.players().isEmpty()) return "Nobody's there."; net.lal.backrooms.collective.Growing.now = true; return null; });
        add("wallflower", "collective", "A Wallflower", "One is far off already, a piece of the wall.", Of.LEVEL, List.of(),
                (L, g) -> { if (L.players().isEmpty()) return "Nobody's there."; net.lal.backrooms.collective.Wallflowers.spawnNow = true; return null; });

        // ---- wherever she is
        add("momo_small", "", "Momo: a small thing", "One of the things she does to somebody. Some need Level 0, the mill, or other people.", Of.PLAYER, List.of(Opt.pick("which", "Which", names(Director.Small.values()))),
                (L, g) -> done(!Director.happen(g.p, g.p.getRandom(), null, Director.Small.values()[g.n("which")]).startsWith("couldn't"), "That one doesn't fit where they are."));
        add("momo_rare", "", "Momo: a rare encounter", "One of the ten. Each needs the right place.", Of.PLAYER, List.of(Opt.pick("which", "Which", names(Director.Rare.values()))),
                (L, g) -> done(!Director.happen(g.p, g.p.getRandom(), Director.Rare.values()[g.n("which")], null).startsWith("couldn't"), "That one doesn't fit where they are."));
    }

    private static String start(ServerLevel L, int from) {
        if (DustStorm.phase() != DustStorm.Phase.NONE) return "One's coming already.";
        DustStorm.start(L, List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST).get(from));
        return null;
    }

    public static List<Event> in(String level) { List<Event> l = new ArrayList<>(); for (Event e : ALL.values()) if (e.level.equals(level)) l.add(e); return l; }

    /** The nearest place, a few blocks apart, that will do. */
    private static boolean near(net.minecraft.core.BlockPos at, int r, java.util.function.Predicate<net.minecraft.core.BlockPos> go) {
        if (go.test(at)) return true;
        for (int d = 4; d <= r; d += 4) for (int a = -d; a <= d; a += 4)
            if (go.test(at.offset(a, 0, -d)) || go.test(at.offset(a, 0, d)) || go.test(at.offset(-d, 0, a)) || go.test(at.offset(d, 0, a))) return true;
        return false;
    }
}
