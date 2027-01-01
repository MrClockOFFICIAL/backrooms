package net.lal.backrooms.clock;

import static net.lal.backrooms.clock.TownPlan.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerLevel;

/** The town by name: every place in it for {@code /backrooms locate clock}, and {@code /backrooms clock time|thirteen|resident}. */
public final class TownFind {
    private TownFind() {}

    private static final String[] DISTRICTS = {"civic", "market", "school", "hospital", "workshops", "station", "low_town", "parks", "suburbs", "estate", "base", "unfinished"};
    /** The buildings there's a word for; the nearest of its kind. */
    private static final Map<String, Type> KINDS = new LinkedHashMap<>();
    static {
        KINDS.put("police_station", Type.POLICE); KINDS.put("town_hall", Type.TOWN_HALL); KINDS.put("court", Type.COURT); KINDS.put("bank", Type.BANK); KINDS.put("theatre", Type.THEATRE);
        KINDS.put("market_hall", Type.MARKET_HALL); KINDS.put("bakery", Type.BAKERY); KINDS.put("diner", Type.DINER); KINDS.put("pub", Type.PUB); KINDS.put("hotel", Type.HOTEL); KINDS.put("shop", Type.SHOP);
        KINDS.put("school_house", Type.SCHOOL_HOUSE); KINDS.put("library", Type.LIBRARY); KINDS.put("hospital_house", Type.HOSPITAL_HOUSE); KINDS.put("clock_works", Type.CLOCK_WORKS); KINDS.put("fire_station", Type.FIRE);
        KINDS.put("post_office", Type.POST); KINDS.put("bus_depot", Type.BUSES); KINDS.put("cemetery", Type.CEMETERY); KINDS.put("glasshouse", Type.GLASSHOUSE); KINDS.put("bandstand", Type.BANDSTAND);
        KINDS.put("villa", Type.VILLA); KINDS.put("garden_shed", Type.GARDEN_SHED); KINDS.put("headquarters", Type.HEADQUARTERS); KINDS.put("barracks", Type.BARRACKS);
    }
    private static final List<String> OWN = List.of("tower", "tower_top", "works", "mainspring", "tunnels", "low_stair", "base_bunker", "portal", "deep_tunnels", "crack", "gate_xii", "gate_iii", "gate_vi", "gate_ix");

    public static boolean district(String thing) { return List.of(DISTRICTS).contains(thing); }

    public static List<String> things() {
        List<String> l = new ArrayList<>(List.of(DISTRICTS));
        l.addAll(OWN);
        l.addAll(KINDS.keySet());
        return l;
    }

    /** Where in the town a thing is, and what to call it; nothing if there's none. A resident by name, first or last, with _ for the gap. */
    public static Map<BlockPos, String> find(ServerLevel L, String thing, BlockPos from) {
        TownPlan p = TownPlan.of(L);
        Map<BlockPos, String> out = new LinkedHashMap<>();
        for (int k = 0; k < 12; k++) if (DISTRICTS[k].equals(thing)) out.put(avenue(k, 300), "the " + (k == LOW_TOWN ? "Low Town" : DISTRICT[k] + " district") + ", under the " + NUMERAL[k]);
        switch (thing) {
            case "tower" -> out.put(avenue(0, 26), "the clock tower's door");
            case "tower_top" -> out.put(new BlockPos(4, TownTower.KEEPER, 4), "the keeper's rooms, at the top of the clock tower");
            case "works" -> out.put(avenue(0, TownWorks.HALLS[0]).atY(TownWorks.WALK), "the Works");
            case "mainspring" -> out.put(avenue(0, 22).atY(TownWorks.SPRING), "the mainspring");
            case "tunnels" -> out.put(avenue(0, TownWorks.RINGS[0]).atY(TownWorks.TUNNEL), "the tunnels");
            case "low_stair" -> { BlockPos q = TownWorks.deep(p, 2); if (q != null) out.put(q, "the stair down in the Low Town"); }
            case "base_bunker" -> { BlockPos q = TownWorks.deep(p, 0); if (q != null) out.put(q.atY(TownWorks.BUNKER), "what's under the Base"); }
            case "crack" -> out.put(new BlockPos(0, Y, -597), "the crack you came in by");
            case "gate_xii", "gate_iii", "gate_vi", "gate_ix" -> { int k = List.of("gate_xii", "gate_iii", "gate_vi", "gate_ix").indexOf(thing) * 3; out.put(avenue(k, 606), "the gate under the " + NUMERAL[k]); }
            case "portal" -> { BlockPos q = TownGate.ring(p); if (q != null) out.put(q.west(4), "the soldiers' machine, under the Base"); }
            case "deep_tunnels" -> { for (int l = 1; l < 8; l++) { BlockPos q = TownBurrow.nearest(p, l, from); if (q != null) out.put(q, "the stair from the tunnels' layer " + l + " down to " + (l + 1)); } }
            default -> { }
        }
        if (KINDS.containsKey(thing)) for (Lot l : p.lots) if (l.type() == KINDS.get(thing)) {
            BlockPos q = new BlockPos(l.doorX(), Y, l.doorZ()).relative(l.front(), 2);
            out.put(q, thing.replace('_', ' ') + ", " + DISTRICT[l.hour()]);
        }
        if (out.isEmpty()) {
            TownLives t = TownLives.must(L);
            TownFolk.Person q = t.folk.find(thing.replace('_', ' '));
            if (q != null) { TownDay.Where w = t.where(q); out.put(BlockPos.containing(w.x(), w.y(), w.z()), q.name() + ", " + TownFolk.trade(q)); }
        }
        return out;
    }

    private static BlockPos avenue(int k, int far) {
        double t = Math.toRadians(k * 30);
        return BlockPos.containing(Math.sin(t) * far, Y, -Math.cos(t) * far);
    }

    // ------------------------------------------------------------------ the commands

    public static LiteralArgumentBuilder<CommandSourceStack> commands() {
        return Commands.literal("clock").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> tell(c))
                .then(Commands.literal("time").executes(c -> tell(c)).then(Commands.argument("hour", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0, 24)).executes(c -> {
                    ServerLevel L = town(c);
                    if (L == null) return 0;
                    if (TownThirteen.on(L)) TownThirteen.end(L);
                    double h = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(c, "hour");
                    long t = L.getDefaultClockTime(), to = Math.round(h * 1000) - 6000;
                    c.getSource().getServer().clockManager().setTotalTicks(TownTime.clock(c.getSource().getServer()), t + Math.floorMod(to - t, 24000L));       // (forwards: a day that's over stays over)
                    TownLives.moved(L);
                    return tell(c);
                })))
                .then(Commands.literal("thirteen").executes(c -> {
                    ServerLevel L = town(c);
                    if (L == null) return 0;
                    if (TownThirteen.on(L)) { TownThirteen.end(L); say(c, "It strikes one."); return 1; }
                    var by = c.getSource().getPlayer();
                    if (by != null && !by.isCreative()) { c.getSource().sendFailure(Component.literal("Only in creative.")); return 0; }
                    TownThirteen.begin(L, true);
                    say(c, "The tower strikes. (Again to end it.)");
                    return 1;
                }))
                .then(Commands.literal("resident").then(Commands.argument("name", StringArgumentType.greedyString()).suggests((c, b) -> {
                    ServerLevel L = ClockDimension.level(c.getSource().getServer());
                    TownLives t = L == null ? null : TownLives.of(L);
                    String had = b.getRemainingLowerCase();
                    if (t != null) for (TownFolk.Person q : t.folk.all) if (q != null && q.nameKey().startsWith(had)) b.suggest(q.name());
                    return b.buildFuture();
                }).executes(c -> resident(c, StringArgumentType.getString(c, "name")))));
    }

    private static ServerLevel town(CommandContext<CommandSourceStack> c) {
        ServerLevel L = ClockDimension.level(c.getSource().getServer());
        if (L == null) c.getSource().sendFailure(Component.literal("This world has no Clock Dimension."));
        return L;
    }

    private static void say(CommandContext<CommandSourceStack> c, String s) { c.getSource().sendSuccess(() -> Component.literal(s), false); }

    private static int tell(CommandContext<CommandSourceStack> c) {
        ServerLevel L = town(c);
        if (L == null) return 0;
        say(c, TownThirteen.on(L) ? "It's thirteen o'clock." : "It's " + TownTime.say(TownTime.hour(L)) + " in the town, day " + TownTime.day(L) + ".");
        return 1;
    }

    private static int resident(CommandContext<CommandSourceStack> c, String name) {
        ServerLevel L = town(c);
        if (L == null) return 0;
        TownLives t = TownLives.must(L);
        TownFolk.Person q = t.folk.find(name.replace('_', ' '));
        if (q == null) { c.getSource().sendFailure(Component.literal("Nobody in the town is called that.")); return 0; }
        TownDay.Where w = t.where(q);
        BlockPos b = BlockPos.containing(w.x(), w.y(), w.z());
        TreeSet<String> kin = new TreeSet<>();
        for (TownFolk.Person o : t.folk.family(q)) if (o != q) kin.add(o.name());
        String at = String.format(Locale.ROOT, "/execute in %s run tp @s %d %d %d", ClockDimension.KEY.identifier(), b.getX(), b.getY(), b.getZ());
        c.getSource().sendSuccess(() -> Component.literal(q.name() + ", " + TownFolk.trade(q) + (q.home == null ? "" : ", lives in the " + DISTRICT[q.home.hour()] + " district") + (kin.isEmpty() ? "" : " with " + String.join(", ", kin)) + ". "
                + (w.gone() ? "Out of town. " : w.walking() ? "On the way: " : w.stop().why() + ": ")).append(Component.literal(b.toShortString()).withStyle(s -> s.withUnderlined(true).withClickEvent(new ClickEvent.RunCommand(at)).withHoverEvent(new HoverEvent.ShowText(Component.literal("Go there"))))), false);
        return 1;
    }
}
