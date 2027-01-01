package net.lal.backrooms.clock;

import java.util.Random;

import net.lal.backrooms.clock.TownCanvas.Frame;
import net.lal.backrooms.clock.TownCanvas.Room;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The town's big open halls, its yards, and everything the Unfinished never got round to. */
final class TownHalls {
    private static final Direction N = Direction.NORTH, E = Direction.EAST, S = Direction.SOUTH, W = Direction.WEST;
    private final TownCanvas c;
    private final Lot lot;
    private final Type t;
    private final Frame f;
    private final Random r;
    private final int hw, d;

    TownHalls(TownCanvas c, Lot l, Frame f, Random r) {
        this.c = c;
        lot = l;
        t = l.type();
        this.f = f;
        this.r = r;
        hw = t.w / 2;
        d = t.d;
    }

    private static BlockState B(String n) { return TownCanvas.B(n); }

    void draw() {
        switch (t) {
            case MARKET_HALL -> marketHall();
            case THEATRE -> theatre();
            case FIELD -> field();
            case CLOCK_WORKS -> clockWorks();
            case FACTORY -> factory();
            case WAREHOUSE -> warehouse();
            case RAIL_YARD -> railYard();
            case FIRE -> fire();
            case BUSES -> buses();
            case WORKS_SHED -> worksShed();
            case BANDSTAND -> bandstand();
            case CEMETERY -> cemetery();
            case GLASSHOUSE -> glasshouse();
            case PLAYGROUND -> playground();
            case GARDEN_SHED -> gardenShed();
            case MOTOR_POOL -> motorPool();
            case STORES -> stores();
            case WATCHTOWER -> watchtower();
            case BUNKER -> bunker();
            case SHELL -> shell();
            case FRAME -> frame();
            case FOUNDATIONS -> foundations();
            case SITE -> site();
            default -> throw new IllegalStateException(t.name());
        }
    }

    // ------------------------------------------------------------------ one big room

    /** Four walls {@code h} high round one room, papered inside, floor and flat ceiling; doors and windows are the caller's. */
    private void hall(String wall, String in, String floor, String corner, int h) {
        f.box(-hw, -2, 0, hw, -1, d - 1, "concrete_floor");
        f.box(-hw + 1, -1, 1, hw - 1, -1, d - 2, floor);
        f.box(-hw + 1, 0, 0, hw - 1, h, 0, TownBlocks.wall(wall, in, f.dir(N)));
        f.box(-hw + 1, 0, d - 1, hw - 1, h, d - 1, TownBlocks.wall(wall, in, f.dir(S)));
        f.box(-hw, 0, 1, -hw, h, d - 2, TownBlocks.wall(wall, in, f.dir(W)));
        f.box(hw, 0, 1, hw, h, d - 2, TownBlocks.wall(wall, in, f.dir(E)));
        for (int u : new int[]{-hw, hw}) for (int v : new int[]{0, d - 1}) f.box(u, 0, v, u, h, v, corner);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
    }

    private void flat(int h, String trim) {
        f.box(-hw, h, 0, hw, h, d - 1, "tar");
        f.walls(-hw, h, 0, hw, h + 1, d - 1, B(trim));
    }

    /** A saw-toothed roof: glass to the front, slates sloping back. */
    private void sawtooth(int h) {
        f.box(-hw, h, 0, hw, h, 0, "tar");
        for (int v = 0; v < d; v++) {
            int k = v % 5;
            boolean last = v / 5 == (d - 1) / 5;
            for (int u = -hw; u <= hw; u++) {
                if (k == 0) {
                    f.set(u, h, v, "iron");
                    for (int j = 1; j < 4; j++) f.town("steel_window", u, h + j, v, N);
                    f.set(u, h + 4, v, "iron");
                } else {
                    f.stairs(u, h + 4 - k, v, "tar", N, false);
                    if (Math.abs(u) == hw) f.box(u, h, v, u, h + 3 - k, v, "soot_brick");
                }
            }
            if (last && v == d - 1 && k > 0 && k < 4) f.box(-hw, h, v, hw, h + 3 - k, v, "soot_brick");
        }
        for (int v = 1; v < d - 1; v++) if (v % 5 > 0) f.clear(-hw + 1, h, v, hw - 1, h, v);
    }

    private void lamps(int y, int step) {
        for (int u = -hw + step / 2 + 1; u < hw; u += step) for (int v = step / 2; v < d - 1; v += step) f.ceilingLamp(u, y, v);
    }

    private void panes(int y0, int y1, int step) {
        for (int v = 2; v < d - 3; v += step) for (int y = y0; y <= y1; y++) for (int k = 0; k < 2; k++) { f.town("steel_window", -hw, y, v + k, W); f.town("steel_window", hw, y, v + k, E); }
        for (int u = 5; u < hw - 2; u += step) for (int y = y0; y <= y1; y++) for (int k = 0; k < 2; k++) for (int m : new int[]{-1, 1}) { f.town("steel_window", m * (u + k), y, 0, N); f.town("steel_window", m * (u + k), y, d - 1, S); }
    }

    private void doors(String style) {
        f.door(0, 0, 0, style, S, true, false);
        f.door(-1, 0, 0, style, S, false, false);
    }

    /** An open way for something on wheels, with its iron lintel. */
    private void bay(int u0, int u1, int h) {
        f.clear(u0, 0, 0, u1, h, 0);
        f.box(u0, h + 1, 0, u1, h + 1, 0, "iron");
        f.box(u0, -1, 0, u1, -1, 0, "concrete_floor");
    }

    private void sign(String n, int y) { f.sign(0, y, -1, TownBlocks.SIGNS.indexOf(n), N); }

    private void person(String job, int u, int v, Direction look) { f.mark(TownCanvas.WORK, job, u, 0, v, look); }

    private void marketHall() {
        hall("red_brick", "plaster_cream", "flags", "limestone", 8);
        for (int u = -hw + 3; u <= hw - 3; u += 4) {
            if (Math.abs(u) > 1) { f.clear(u - 1, 0, 0, u, 4, 0); f.box(u - 1, 5, 0, u, 5, 0, "limestone"); f.box(u - 1, -1, 0, u, -1, 0, "flags"); }
            f.clear(u - 1, 0, d - 1, u, 4, d - 1);
            f.box(u - 1, -1, d - 1, u, -1, d - 1, "flags");
        }
        f.clear(-1, 0, 0, 1, 4, 0);
        f.box(-1, -1, 0, 1, -1, 0, "flags");
        for (int v = 5; v < d - 4; v += 5) for (int u = -hw + 5; u <= hw - 5; u += 5) {
            if (Math.abs(u) < 2) continue;
            stall(u, v, r.nextInt(4), 0);
        }
        f.box(-hw, 9, 0, hw, 9, d - 1, "iron");
        f.clear(-hw + 2, 9, 2, hw - 2, 9, d - 3);
        for (int u = -hw + 2; u <= hw - 2; u++) for (int v = 2; v <= d - 3; v++) f.set(u, 9, v, u % 4 == 0 || v % 4 == 0 ? "iron" : "dial_glass");
        lamps(8, 6);
        f.town("clock", 0, 7, -1, N);
        sign("GROCER", 6);
    }

    /** A market stall: a counter, posts and an awning; somebody behind it. */
    private void stall(int u, int v, int goods, int y) { stall(f, u, v, goods, y, new String[]{"red", "green", "blue", "gold"}[goods]); }

    static void stall(Frame f, int u, int v, int goods, int y, String colour) {
        String[][] on = {{"of_box", "es_basket"}, {"dream_pot_orange", "dream_pot_violet"}, {"lf_k_cupcakes", "es_till"}, {"es_basket", "es_book"}};
        for (int k = -1; k <= 1; k++) {
            f.prop("of_counter", u + k, y, v, N);
            f.town("awning_" + colour, u + k, y + 3, v, N);
            f.town("awning_" + colour, u + k, y + 3, v + 1, S);
        }
        f.prop(on[goods][0].equals("lf_k_cupcakes") ? "es_till" : on[goods][0], u - 1, y + 1, v, N);
        f.prop(on[goods][1], u + 1, y + 1, v, N);
        for (int k : new int[]{-1, 1}) for (int h = 0; h < 3; h++) f.set(u + k, y + h, v + 1, h == 0 ? TownBlocks.any(goods == 1 ? "dream_pot_white" : "home_barrel").defaultBlockState() : Blocks.AIR.defaultBlockState());
        f.mark(TownCanvas.WORK, "cashier", u, y, v + 1, N);
        f.mark(TownCanvas.SERVE, "cashier", u, y, v - 1, S);
    }

    private void theatre() {
        hall("red_brick", "paper_night", "carpet_red", "limestone", 13);
        // the foyer, then the seats, then the stage
        f.box(-hw + 1, 0, 6, hw - 1, 12, 6, "paper_night");
        f.box(-hw + 1, 4, 1, hw - 1, 4, 5, "ceiling");
        f.clear(-1, 0, 6, 1, 2, 6);
        Room q = f.room(-hw + 1, 1, hw - 1, 5, 0, r);
        q.keep(-1, 1, 1, 5);
        q.lamps();
        q.furnish("w:of_reception s:of_bench*2 w:lh_plant*2 o:x h:lh_picture_family*2");
        person("clerk", -4, 3, E);
        for (int v = 9; v < d - 10; v += 2) for (int u = -hw + 3; u <= hw - 3; u++) if (Math.abs(u) > 1) { f.prop("studio_theatre_seat", u, 0, v, S); f.mark(TownCanvas.SEAT, "audience", u, 0, v, S); }
        f.box(-hw + 1, 0, d - 8, hw - 1, 0, d - 2, "floorboards");
        for (int k : new int[]{-hw + 1, hw - 1}) f.stairs(k, 0, d - 9, "floorboards", S, false);
        f.box(-hw + 1, 1, d - 8, -hw + 2, 10, d - 8, "carpet_red");
        f.box(hw - 2, 1, d - 8, hw - 1, 10, d - 8, "carpet_red");
        f.box(-hw + 1, 8, d - 8, hw - 1, 12, d - 8, "carpet_red");
        // the scenery: a painted street with a painted clock over it
        for (int u = -hw + 3; u <= hw - 3; u++) for (int y = 1; y < 8; y++) f.set(u, y, d - 3, y < 4 + Math.floorMod(u * 7, 3) ? (u + y) % 4 == 0 ? "plaster_rose" : "timber_rail" : "plaster_blue");
        f.town("clock", 0, 6, d - 4, N);
        for (int u = -6; u <= 6; u += 4) f.mark(TownCanvas.WORK, "actor", u, 1, d - 6, N);
        for (int u = -hw + 5; u < hw - 3; u += 6) for (int v = 10; v < d - 9; v += 7) f.ceilingLamp(u, 12, v);
        f.box(-hw + 1, 13, 1, hw - 1, 13, d - 2, "ceiling");
        flat(14, "limestone");
        doors("oak");
        for (int u : new int[]{-hw + 4, hw - 5}) for (int y = 2; y < 4; y++) f.prop(y == 2 ? "studio_poster_opera" : "town_clock", u, y, -1, N);
        sign("THEATRE", 5);
        for (int u = -4; u <= 4; u++) { f.town("awning_red", u, 4, -1, N); f.town("awning_red", u, 4, -2, N); }
    }

    private void field() {
        f.box(-hw, -1, 0, hw, -1, d - 1, ClockBlocks.SUBURB_GRASS.defaultBlockState());
        for (int u = -hw + 2; u <= hw - 2; u++) for (int v = 2; v <= d - 3; v++) {
            boolean line = u == -hw + 2 || u == hw - 2 || v == 2 || v == d - 3 || u == 0;
            int q = (int) Math.round(Math.sqrt(u * u + (v - d / 2) * (v - d / 2)));
            if (line || q == 6) f.set(u, -1, v, "plaster_white");
        }
        for (int m : new int[]{-1, 1}) {
            int u = m * (hw - 2);
            for (int v = d / 2 - 3; v <= d / 2 + 3; v += 6) for (int y = 0; y < 3; y++) f.prop("motion_leg", u, y, v, N);
            for (int v = d / 2 - 3; v <= d / 2 + 3; v++) f.set(u, 3, v, TownCanvas.slab("limestone", false));
        }
        for (int u = -hw + 4; u <= hw - 5; u += 5) { f.prop("home_bench", u, 0, 0, S); f.mark(TownCanvas.SEAT, "", u, 0, 0, S); }
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        for (int k = 0; k < 6; k++) f.mark(TownCanvas.STAND, "play", -10 + k * 4, 0, 6 + k * 7 % (d - 12), N);
    }

    // ------------------------------------------------------------------ the Workshops

    /** A gear wheel of blocks standing in a wall's plane (u across) with its middle at (u, y). */
    static void gear(Frame f, int u, int y, int v, int ro, int teeth, String b, boolean along) {
        for (int a = -ro - 1; a <= ro + 1; a++) for (int h = -ro - 1; h <= ro + 1; h++) {
            double q = Math.sqrt(a * a + h * h), t = Math.atan2(h, a);
            boolean rim = q <= ro - (Math.cos(t * teeth) > 0 ? 0 : 1.1) + .3 && q > ro - 2.6, spoke = q < ro - 1 && Math.abs(Math.sin(t * 2.5)) * q < .7, hub = q < 1.6;
            if (rim || spoke || hub) f.set(along ? u : u + a, y + h, along ? v + a : v, hub ? "brass_dark" : b);
        }
    }

    /** You can walk all the way through it, along the line, from the bars of brass to the finished clocks. */
    private void clockWorks() {
        hall("soot_brick", "breeze", "concrete_floor", "soot_brick", 9);
        bay(-2, 2, 4);
        f.clear(-2, 0, d - 1, 2, 4, d - 1);
        f.box(-2, -1, d - 1, 2, -1, d - 1, "concrete_floor");
        panes(3, 6, 5);
        String[] step = {"fisher_mill_motor", "fisher_mill_gearbox", "of_press", "fisher_mill_workbench", "lh_workbench", "fisher_mill_workbench"};
        for (int m : new int[]{-1, 1})
            for (int row = 0; row < 3; row++) {
                int v = 6 + row * 10;
                // the belt, with what's on it at every stage
                for (int u = 5; u <= hw - 4; u++) {
                    f.set(m * u, 0, v, TownCanvas.slab("iron", true));
                    if (u % 3 == 0) f.prop(row == 0 ? "home_barrel" : row == 1 ? "es_box" : "town_clock", m * u, 1, v, row == 2 ? N : S);
                }
                for (int k = 0; k < 4; k++) {
                    int u = m * (7 + k * 5);
                    f.prop(step[(row * 2 + k % 2) % step.length], u, 0, v + 3, N);
                    person("clockmaker", u, v + 2, S);
                    person("clockmaker", m * (9 + k * 5), v - 1, S);
                }
            }
        for (int k = 0; k < 6; k++) gear(f, -hw + 6 + k * 10, 6, d - 2, k % 2 == 0 ? 3 : 4, 10, k % 2 == 0 ? "brass" : "brass_dark", false);
        for (int u : new int[]{-hw + 9, 0, hw - 9}) for (int v = 8; v < d - 2; v += 10) f.box(u == 0 ? 3 : u, 0, v, u == 0 ? 3 : u, 9, v, "iron");
        lamps(9, 8);
        for (int u = -hw + 1; u <= hw - 1; u++) f.set(u, 9, d / 2, "iron");
        sawtooth(10);
        for (int m : new int[]{-1, 1}) for (int k = 0; k < 4; k++) f.prop("town_parts_crate", m * (6 + k * 6), 0, d - 2, S);
        gear(f, 0, 12, -1, 5, 12, "brass", false);
        f.box(-6, 6, 0, 6, 17, 0, "soot_brick");
        gear(f, 0, 12, -1, 5, 12, "brass", false);
        sign("CLOCK PARTS", 6);
        stack(hw - 4, d - 4, 26);
        stack(hw - 9, d - 4, 23);
    }

    private void stack(int u, int v, int h) {
        for (int y = 9; y < h; y++) {
            int q = y < 14 ? 1 : 0;
            f.box(u - 1, y, v - 1, u + 1, y, v + 1, y > h - 3 ? "basalt" : "red_brick");
            f.set(u, y, v, Blocks.AIR.defaultBlockState());
        }
    }

    private void factory() {
        hall("soot_brick", "breeze", "concrete_floor", "soot_brick", 7);
        bay(-2, 2, 4);
        panes(2, 5, 5);
        boolean foundry = lot.kind() % 2 == 0;
        Room q = f.room(-hw + 1, 1, hw - 1, d - 2, 0, r);
        q.keep(-2, 1, 2, d - 3);
        String job = "foreman";
        q.furnish(foundry ? "j:clockmaker:of_boiler j:clockmaker:fisher_mill_boiler j:clockmaker:fisher_mill_workbench*3 w:home_barrel*4 m:fisher_mill_gearbox*3 w:fisher_mill_drum*3 h:fisher_mill_tool_rack*2 h:town_wall_gear*4 o:x"
                : "j:clockmaker:of_press j:clockmaker:lh_workbench*2 j:clockmaker:fisher_mill_workbench*3 w:town_parts_crate*3 m:fisher_mill_motor*2 w:hall_crate*5 h:town_wall_gear*5 h:fisher_mill_tool_rack*2 o:x");
        gear(f, -hw + 7, 4, d - 2, 3, 10, "brass_dark", false);
        gear(f, hw - 7, 4, d - 2, 3, 10, "brass", false);
        lamps(7, 7);
        sawtooth(8);
        sign(foundry ? "FOUNDRY" : "CLOCK PARTS", 6);
        stack(hw - 3, d - 3, 20);
    }

    private void warehouse() {
        hall("corrugated", "breeze", "concrete_floor", "iron", 7);
        bay(-2, 2, 4);
        panes(5, 6, 6);
        for (int m : new int[]{-1, 1}) for (int u = 5; u < hw - 1; u += 4) for (int v = 4; v < d - 3; v++) {
            for (int y = 0; y < 3; y++) f.set(m * u, y * 2, v, TownBlocks.any("hall_rack").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, f.dir(S).getAxis()));
            for (int y = 0; y < 3; y++) if (r.nextInt(3) > 0) f.prop(r.nextBoolean() ? "es_box" : "fisher_mill_crate", m * u, y * 2 + 1, v, N);
        }
        person("foreman", -3, 2, E);
        person("clockmaker", 3, d - 4, W);
        person("clockmaker", -3, d / 2, W);
        lamps(7, 8);
        f.box(-hw, 8, 0, hw, 8, d - 1, "corrugated");
        for (int k = 0; k < 4; k++) f.box(-hw, 8 + k, k * 2, hw, 8 + k, d - 1 - k * 2, "corrugated");
        sign("WAREHOUSE", 6);
    }

    private void railYard() {
        f.box(-hw, -1, 0, hw, -1, d - 1, "path");
        for (int v = 8; v < d - 3; v += 7) {
            for (int u = -hw; u <= hw; u++) {
                f.set(u, -1, v, u % 2 == 0 ? "dark_boards" : "path");
                f.set(u, 0, v, TownBlocks.any("dream_rails").defaultBlockState());
            }
            if (c.marks == null && TownBlocks.any("dream_rails").defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)) for (int u = -hw; u <= hw; u++) f.prop("dream_rails", u, 0, v, E);
        }
        // a train that has come from nowhere: there is no line out
        int v = 15;
        wagon(-hw + 4, v, 13, "iron", true);
        for (int k = 1; k < 4; k++) wagon(-hw + 4 + k * 13, v, 12, k % 2 == 0 ? "barn_boards" : "corrugated", false);
        wagon(-4, 29, 12, "barn_boards", false);
        wagon(10, 29, 12, "corrugated", false);
        f.walls(-hw, 0, 0, hw, 0, d - 1, B("soot_brick"));
        f.clear(-3, 0, 0, 3, 0, 0);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        for (int u : new int[]{-3, 3}) f.box(u, 0, 0, u, 5, 0, "soot_brick");
        f.box(-3, 6, 0, 3, 6, 0, "iron");
        sign("RAIL YARD", 6);
        for (int k = 0; k < 4; k++) person("foreman", -18 + k * 11, 11 + k % 2 * 13, k % 2 == 0 ? S : N);
        for (int u = -hw + 4; u < hw; u += 9) f.prop("hall_sack_stack", u, 0, d - 3, N);
    }

    private void wagon(int u, int v, int len, String b, boolean engine) {
        String side = b;
        f.box(u, 1, v - 1, u + len - 2, 1, v + 1, "iron");
        for (int k = 1; k < len - 2; k += 4) for (int m : new int[]{-1, 1}) f.prop("home_wagon_wheel", u + k, 0, v + m, m < 0 ? N : S);
        if (engine) {
            f.box(u, 2, v - 1, u + len - 5, 3, v + 1, "iron");
            f.box(u + 1, 4, v, u + len - 5, 4, v, "iron");
            f.box(u + 1, 4, v, u + 1, 6, v, "brass_dark");
            f.box(u + 5, 5, v, u + 5, 5, v, "brass");
            f.walls(u + len - 5, 2, v - 1, u + len - 2, 5, v + 1, B("iron"));
            f.clear(u + len - 4, 2, v, u + len - 3, 5, v);
            f.box(u + len - 5, 6, v - 1, u + len - 2, 6, v + 1, "brass_dark");
            for (int k = 0; k < 2; k++) f.town("steel_window", u + len - 4 + k, 4, v - 1, N);
        } else {
            f.walls(u, 2, v - 1, u + len - 2, 4, v + 1, B(side));
            f.box(u, 5, v - 1, u + len - 2, 5, v + 1, "tar");
            f.clear(u + len / 2 - 1, 2, v - 1, u + len / 2, 4, v - 1);
            f.prop("fisher_mill_crate", u + 2, 2, v, N);
            f.prop("hall_sack_stack", u + len - 4, 2, v, N);
        }
    }

    // ------------------------------------------------------------------ Station

    /** A box of a vehicle, nose to the front of the hall: a fire engine or a bus standing in its bay. */
    private void engine(int u, int v, String body, int len, boolean ladder) {
        f.box(u - 1, 0, v, u + 1, 0, v + len - 1, "iron");
        f.box(u - 1, 1, v, u + 1, ladder ? 1 : 2, v + len - 1, body);
        f.box(u - 1, 2, v, u + 1, 2, v + 2, body);
        for (int k = -1; k <= 1; k++) f.town("shop_window", u + k, 2, v, N);
        for (int m : new int[]{-1, 1}) for (int q : new int[]{1, len - 2}) f.prop("home_wagon_wheel", u + m * 2, 0, v + q, m < 0 ? W : E);
        if (ladder) {
            f.box(u, 2, v + 3, u, 2, v + len - 1, "brass");
            for (int q = 2; q <= len; q++) f.town("railing", u, 3, v + q, E);
            f.set(u - 1, 3, v + 1, "dial_glass");
        } else {
            for (int q = 1; q < len - 1; q++) for (int m : new int[]{-1, 1}) f.town("shop_window", u + m, 2, v + q, m < 0 ? W : E);
            f.box(u - 1, 3, v, u + 1, 3, v + len - 1, body);
        }
    }

    private void fire() {
        hall("red_brick", "plaster_cream", "concrete_floor", "limestone", 9);
        // three bays, a side door to the watch room, and the crew's beds over it
        for (int k = 0; k < 3; k++) { bay(-hw + 2 + k * 7, -hw + 6 + k * 7, 5); engine(-hw + 4 + k * 7, 3, "carpet_red", 9, true); }
        int w = 6;
        f.box(w, 0, 1, w, 9, d - 2, "plaster_cream");
        f.box(w + 1, 4, 1, hw - 1, 4, d - 2, "floorboards");
        TownRooms.Kind k0 = TownRooms.of("watch_room"), k1 = TownRooms.of("engine_crew");
        Room a = f.room(w + 1, 1, hw - 1, 10, 0, r), b = f.room(w + 1, 1, hw - 1, d - 4, 5, r), s = f.room(w + 1, 12, hw - 1, d - 2, 0, r);
        a.lamps();
        b.lamps();
        s.lamps();
        f.box(w + 1, 0, 11, hw - 1, 3, 11, "plaster_cream");
        f.door(w, 0, 6, "red", E, true, false);
        a.way(w + 1, 6, E);
        f.door(hw - 3, 0, 11, "red", S, true, false);
        a.way(hw - 3, 10, N);
        s.keep(w + 1, 12, hw - 1, 13).keep(hw - 1, 12, hw - 1, d - 2).keep(w + 1, d - 3, hw - 1, d - 2);
        for (int k = 0; k < 5; k++) s.take(w + 2 + k, d - 2);
        f.flight(w + 2, 0, d - 2, E, "floorboards", 1);
        for (int k = 1; k < 4; k++) f.town("railing", w + 2 + k, 5, d - 2, S);
        f.town("railing", w + 2, 5, d - 2, W);
        b.keep(w + 1, d - 4, hw - 1, d - 4);
        // the pole
        f.box(-hw + 1, 4, d - 5, w - 1, 4, d - 2, "floorboards");
        for (int u = -hw + 1; u < w; u++) f.town("railing", u, 5, d - 5, S);
        f.clear(w, 5, d - 3, w, 7, d - 3);
        f.set(-2, 4, d - 3, Blocks.AIR.defaultBlockState());
        for (int y = 0; y < 9; y++) f.prop("dream_pole", -2, y, d - 3, N);
        a.furnish(k0.things());
        b.furnish(k1.things());
        for (int u : new int[]{-hw + 3, -hw + 10, -hw + 17}) person("fire", u, d - 7, N);
        for (int u = w + 2; u < hw - 1; u += 3) for (int y : new int[]{1, 6}) for (int q = 0; q < 2; q++) f.town("steel_window", u, y + q, 0, N);
        for (int u = -hw + 4; u < w; u += 7) for (int v = 6; v < d; v += 7) f.ceilingLamp(u, 9, v);
        flat(10, "limestone");
        f.box(hw - 5, 10, d - 6, hw - 1, 22, d - 2, "red_brick");
        f.box(hw - 4, 18, d - 6, hw - 2, 20, d - 6, "dial_glass");
        sign("FIRE STATION", 8);
        f.town("clock", 3, 8, -1, N);
    }

    private void buses() {
        hall("orange_brick", "breeze", "concrete_floor", "limestone", 8);
        for (int k = 0; k < 6; k++) bay(-hw + 3 + k * 7, -hw + 7 + k * 7, 5);
        for (int k = 0; k < 4; k++) engine(-hw + 5 + k * 7, 16, k % 2 == 0 ? "carpet_green" : "carpet_blue", 11, false);
        int w = 14;
        f.box(w, 0, 1, w, 8, d - 2, "plaster_cream");
        f.box(w + 1, 5, 1, hw - 1, 5, d - 2, "ceiling");
        Room a = f.room(w + 1, 1, hw - 1, 17, 0, r), b = f.room(w + 1, 19, hw - 1, d - 2, 0, r);
        a.floor("check");
        b.floor("lino_green");
        f.box(w + 1, 0, 18, hw - 1, 4, 18, "plaster_cream");
        f.clear(w, 0, 6, w, 2, 7);
        a.way(w + 1, 6, E).way(w + 1, 7, E);
        f.door(w + 4, 0, 18, "white", S, true, false);
        a.way(w + 4, 17, N);
        b.way(w + 4, 19, S);
        f.door(w + 8, 0, 0, "glass", S, true, false);
        a.way(w + 8, 1, S);
        a.lamps();
        b.lamps();
        a.furnish("j:clerk:of_counter*2 s:of_bench*5 s:home_waiting_chair*4 h:es_noticeboard*2 h:hall_big_map o:x o:x w:lh_plant*2");
        b.furnish("w:of_locker*5 w:of_counter_coffee t:of_table_round:dream_chair:4 s:lh_sofa_green d:of_desk_papers:of_chair:foreman o:x");
        for (int k = 0; k < 4; k++) person("driver", -hw + 8 + k * 7, 13, N);
        for (int u = w + 2; u < hw - 1; u += 3) if (Math.abs(u - w - 8) > 1) for (int q = 0; q < 2; q++) f.town("steel_window", u, 1 + q, 0, N);
        for (int u = -hw + 5; u < w; u += 7) for (int v = 6; v < d; v += 8) f.ceilingLamp(u, 8, v);
        flat(9, "limestone");
        sign("BUS DEPOT", 7);
        f.town("clock", 3, 7, -1, N);
        f.town("clock", -3, 7, -1, N);
    }

    // ------------------------------------------------------------------ Low Town, Parks

    /** What stands over one of the ways down to the Works ({@link TownWorks}). */
    private void worksShed() {
        hall("soot_brick", "breeze", "iron", "soot_brick", 5);
        f.door(0, 0, 0, "steel", S, true, false);
        gear(f, 0, 3, d - 2, 2, 8, "brass_dark", false);
        f.town("wall_gear", -3, 2, d - 2, N);
        f.town("wall_gear", 3, 2, d - 2, N);
        f.ceilingLamp(-3, 5, 4);
        f.ceilingLamp(3, 5, 4);
        person("foreman", 4, 3, W);
        f.box(-hw, 6, 0, hw, 6, d - 1, "tar");
        f.walls(-hw, 6, 0, hw, 7, d - 1, B("soot_brick"));
        gear(f, 0, 8, -1, 2, 8, "brass", false);
        f.box(-2, 7, 0, 2, 11, 0, "soot_brick");
    }

    private void bandstand() {
        double m = d / 2.0 - .5;
        for (int u = -hw; u <= hw; u++) for (int v = 0; v < d; v++) {
            double q = Math.sqrt(u * u + (v - m) * (v - m));
            f.set(u, -1, v, "path");
            if (q < 5.4) f.set(u, 0, v, "floorboards");
            else if (q < 6.4) f.set(u, 0, v, TownCanvas.slab("limestone", false));
            if (q < 6.6) f.set(u, 5, v, q < 5.6 ? "ceiling" : "limestone");
            for (int k = 0; k < 5; k++) if (q < 6.8 - k * 1.5) f.set(u, 6 + k, v, "copper");
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 4 * k + Math.PI / 8;
            int u = (int) Math.round(Math.cos(a) * 4.9), v = (int) Math.round(m + Math.sin(a) * 4.9);
            f.column(u, 1, v, 4);
        }
        f.ceilingLamp(0, 4, (int) m);
        String[] band = {"studio_cello_case", "lf_drum", "lf_music_stand", "studio_music_stand"};
        for (int k = 0; k < 4; k++) {
            int u = k * 2 - 3, v = (int) m + 1 + (k == 0 || k == 3 ? 0 : 1);
            f.prop(band[k], u, 1, v - 1, S);
            f.mark(TownCanvas.WORK, "actor", u, 1, v, N);
        }
        for (int k = 0; k < 8; k++) if (k != 6) {
            double a = Math.PI / 4 * k;
            int u = (int) Math.round(Math.cos(a) * 7.4), v = (int) Math.round(m + Math.sin(a) * 7.4);
            Direction look = Direction.getApproximateNearest(-Math.cos(a), 0, -Math.sin(a));
            f.prop("home_bench", u, 0, v, look);
            f.mark(TownCanvas.SEAT, "", u, 0, v, look);
        }
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
    }

    /** A stopped clock on every grave. The rows at the back are the oldest; the last plots are open ({@link TownLives} buries there). */
    private void cemetery() {
        f.box(-hw, -1, 0, hw, -1, d - 1, ClockBlocks.SUBURB_GRASS.defaultBlockState());
        f.walls(-hw, 0, 0, hw, 1, d - 1, B("ashlar"));
        for (int u = -hw; u <= hw; u += 6) for (int v : new int[]{0, d - 1}) f.box(u, 0, v, u, 2, v, "limestone");
        f.clear(-2, 0, 0, 2, 2, 0);
        for (int m : new int[]{-3, 3}) f.box(m, 0, 0, m, 4, 0, "limestone");
        f.box(-3, 5, 0, 3, 5, 0, "iron");
        f.town("clock", 0, 5, -1, N);
        f.box(-1, -1, 0, 1, -1, d - 12, "path");
        for (int v = 5; v < d - 14; v += 5) {
            for (int u = -hw + 3; u <= hw - 3; u += 3) {
                if (Math.abs(u) < 3) continue;
                grave(f, u, v, r.nextInt(3));
                if (r.nextInt(4) == 0) f.prop("dream_pot_white", u, 0, v - 1, N);
            }
        }
        // the chapel at the end of the path
        int v0 = d - 11;
        f.walls(-5, 0, v0, 5, 6, d - 3, B("ashlar"));
        f.box(-4, -1, v0 + 1, 4, -1, d - 4, "marble");
        for (int k = 0; k <= 5; k++) for (int v = v0 - 1; v <= d - 3; v++) {
            if (k == 5) { f.set(0, 7 + k, v, "slate"); continue; }
            f.stairs(-5 + k, 7 + k, v, "slate", E, false);
            f.stairs(5 - k, 7 + k, v, "slate", W, false);
            if (v == v0 || v == d - 3) f.box(-5 + k + 1, 7 + k, v, 5 - k - 1, 7 + k, v, "ashlar");
        }
        f.door(0, 0, v0, "black", S, true, false);
        for (int v = v0 + 2; v < d - 4; v += 2) for (int m : new int[]{-1, 1}) { f.town("steel_window", m * 5, 2, v, m < 0 ? W : E); f.town("steel_window", m * 5, 3, v, m < 0 ? W : E); }
        for (int v = v0 + 2; v < d - 5; v += 2) for (int m : new int[]{-3, -2, 2, 3}) { f.prop("home_bench", m, 0, v, S); f.mark(TownCanvas.SEAT, "chapel", m, 0, v, S); }
        f.town("clock", 0, 4, d - 4, N);
        f.ceilingLamp(0, 9, v0 + 4);
        person("gardener", 6, 3, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        for (int k = 0; k < 14; k++) f.mark(TownCanvas.STAND, "mourn", -7 + k % 7 * 2 + (k % 7 >= 3 ? 1 : 0), 0, d - 13 - k / 7, S);
    }

    static void grave(Frame f, int u, int v, int kind) {
        f.set(u, 0, v, kind == 0 ? "limestone" : kind == 1 ? "ashlar" : "basalt");
        f.set(u, 1, v, kind == 1 ? B("ashlar") : TownCanvas.slab(kind == 0 ? "limestone" : "basalt", false));
        f.town("clock", u, 0, v - 1, N);
    }

    private void glasshouse() {
        f.box(-hw, -1, 0, hw, -1, d - 1, "path");
        for (int v = 0; v < d; v++) for (int u = -hw; u <= hw; u++) {
            double a = Math.abs(u) / (double) hw;
            int top = 4 + (int) Math.round(Math.sqrt(Math.max(0, 1 - a * a)) * 5);
            boolean end = v == 0 || v == d - 1, rib = v % 4 == 0;
            for (int y = 0; y <= top; y++) {
                boolean skin = end || Math.abs(u) == hw || y == top || y >= 4 + (int) Math.round(Math.sqrt(Math.max(0, 1 - Math.pow((Math.abs(u) + 1) / (double) hw, 2))) * 5) && Math.abs(u) < hw;
                if (!skin) continue;
                if (y == 0) f.set(u, y, v, "limestone");
                else if (rib && (y == top || Math.abs(u) == hw)) f.set(u, y, v, "copper");
                else if (Math.abs(u) == hw) f.town("shop_window", u, y, v, u < 0 ? W : E);
                else if (end) f.town("shop_window", u, y, v, N);
                else f.set(u, y, v, TownBlocks.any("dream_glass").defaultBlockState());
            }
        }
        f.clear(0, 0, 0, 0, 2, 0);
        f.door(0, 0, 0, "glass", S, true, false);
        String[] p = {"dream_pot_blue", "dream_pot_orange", "dream_pot_white", "dream_pot_violet", "dream_pot_fern"};
        for (int m : new int[]{-1, 1}) for (int v = 2; v < d - 3; v++) {
            f.set(m * 5, -1, v, "earth");
            f.set(m * 4, -1, v, "earth");
            f.prop(p[r.nextInt(5)], m * 5, 0, v, N);
            if (v % 6 == 3) f.prop("po_palm", m * 3, 0, v, N);
            else if (r.nextBoolean()) f.set(m * 4, 0, v, r.nextBoolean() ? "field_flowers" : "cabbage");
        }
        person("gardener", 1, 6, E);
        person("gardener", -1, 18, W);
        f.mark(TownCanvas.SEAT, "", 0, 0, d - 3, N);
        f.prop("home_bench", 0, 0, d - 3, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
    }

    private void playground() {
        f.box(-hw, -1, 0, hw, -1, d - 1, "path");
        for (int u = -hw; u <= hw; u++) for (int v : new int[]{0, d - 1}) if (Math.abs(u) > 1 || v > 0) f.town("railing", u, 0, v, v == 0 ? S : N);
        f.prop("lh_swing_set", -9, 0, 6, N);
        f.prop("lh_swing_set", -9, 0, 12, N);
        f.prop("lf_trampoline", 5, 0, 5, N);
        f.prop("lf_rocking_horse", 1, 0, 14, N);
        f.prop("lf_rocking_horse", 3, 0, 14, N);
        // a slide you go up the back of
        for (int k = 0; k < 4; k++) { f.stairs(7 + k, k, 13, "floorboards", E, false); f.box(7 + k, 0, 13, 7 + k, k - 1, 13, "red_brick"); }
        f.box(11, 0, 13, 12, 3, 13, "red_brick");
        for (int k = 0; k < 4; k++) f.stairs(12, 3 - k, 12 - k, "copper", S, false);
        for (int u : new int[]{-6, 0, 6}) { f.prop("home_bench", u, 0, d - 2, N); f.mark(TownCanvas.SEAT, "", u, 0, d - 2, N); }
        for (int k = 0; k < 6; k++) f.mark(TownCanvas.STAND, "play", -8 + k * 3, 0, 9 + k % 3, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
    }

    // ------------------------------------------------------------------ Estate, Base

    private void gardenShed() {
        hall("barn_boards", "wainscot", "floorboards", "barn_boards", 3);
        f.door(0, 0, 0, "old", S, true, false);
        Room q = f.room(-2, 1, 2, 5, 0, r);
        q.keep(0, 1, 0, 3).keep(-1, 3, 1, 4);
        q.furnish("w:lh_shelf_tools w:home_barrel w:home_wicker_basket h:fisher_mill_tool_rack");
        f.set(1, -1, 4, "scaffold_boards");                                            // the hatch: loose boards, a ladder under them (TownWorks)
        f.ceilingLamp(0, 3, 3);
        for (int k = 0; k <= 3; k++) { if (k == 3) { f.box(0, 4 + k, -1, 0, 4 + k, d, "wood_shingle"); break; }
            for (int v = -1; v <= d; v++) { f.stairs(-3 + k, 4 + k, v, "wood_shingle", E, false); f.stairs(3 - k, 4 + k, v, "wood_shingle", W, false); if (v == 0 || v == d - 1) f.box(-2 + k, 4 + k, v, 2 - k, 4 + k, v, "barn_boards"); } }
    }

    private void motorPool() {
        hall("army_concrete", "breeze", "concrete_floor", "army_concrete", 7);
        for (int k = 0; k < 4; k++) { bay(-hw + 3 + k * 8, -hw + 7 + k * 8, 5); if (k != 1) engine(-hw + 5 + k * 8, 6, "army_concrete", 9, false); }
        Room q = f.room(-hw + 1, 16, hw - 1, d - 2, 0, r);
        q.furnish("j:soldier:lh_workbench j:soldier:fisher_mill_workbench w:home_tyre*4 w:fisher_mill_drum*4 h:fisher_mill_tool_rack*2 o:x");
        lamps(7, 8);
        flat(8, "army_concrete");
        for (int k = 0; k < 2; k++) person("soldier", -5 + k * 12, 4, N);
    }

    private void stores() {
        hall("army_concrete", "breeze", "concrete_floor", "army_concrete", 4);
        f.door(0, 0, 0, "steel", S, true, true);
        Room q = f.room(-hw + 1, 1, hw - 1, d - 2, 0, r);
        q.keep(0, 1, 0, 3).keep(-1, d - 3, 1, d - 2);
        q.lamps();
        f.set(0, 0, d - 2, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f.dir(N)));           // where what the soldiers take from you ends up
        f.mark(TownCanvas.STAND, "locker", 0, 0, d - 2, N);
        q.furnish(TownRooms.of(lot.kind() % 2 == 0 ? "stores" : "armoury").things());
        f.box(-hw, 5, 0, hw, 5, d - 1, "army_concrete");
    }

    private void watchtower() {
        for (int u : new int[]{-2, 2}) for (int v : new int[]{1, 5}) f.box(u, 0, v, u, 9, v, "iron");
        f.box(-3, 10, 0, 3, 10, 6, "iron");
        f.walls(-3, 11, 0, 3, 11, 6, B("army_concrete"));
        for (int u : new int[]{-3, 3}) for (int v : new int[]{0, 6}) f.box(u, 12, v, u, 13, v, "iron");
        f.box(-3, 14, 0, 3, 14, 6, "corrugated");
        f.set(2, 10, 3, Blocks.AIR.defaultBlockState());
        BlockState ladder = net.lal.backrooms.level0.HomeBlocks.METAL_LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f.dir(W));
        for (int y = 0; y <= 10; y++) { f.set(3, y, 3, "iron"); f.set(2, y, 3, ladder); }
        f.prop("lh_sconce", 0, 12, 0, N);
        f.mark(TownCanvas.WORK, "soldier", 0, 11, 2, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
    }

    /** The way down into the Base's own bunker (its three rooms are {@link TownWorks}' to draw). */
    private void bunker() {
        hall("army_concrete", "breeze", "concrete_floor", "army_concrete", 4);
        f.door(0, 0, 0, "steel", S, true, true);
        f.box(-hw, 5, 0, hw, 6, d - 1, "army_concrete");
        f.box(-hw + 1, 7, 1, hw - 1, 7, d - 2, "army_concrete");
        f.ceilingLamp(-3, 4, 3);
        f.ceilingLamp(3, 4, 3);
        f.prop("l94_weapon_rack", -5, 0, 3, E);
        f.prop("of_locker", 5, 0, 3, W);
        person("soldier", 2, 2, W);
        person("soldier", -2, 2, E);
    }

    // ------------------------------------------------------------------ the Unfinished

    private void scaffold(int v, int h) {
        for (int u = -hw; u <= hw; u += 4) for (int y = 0; y <= h + 1; y++) f.prop("dream_pole", u, y, v, N);
        for (int y = 4; y <= h; y += 5) f.box(-hw, y, v, hw, y, v, TownCanvas.slab("scaffold_boards", true));
    }

    /** A front with paint, curtains and a number, and nothing at all behind it but the props that hold it up. */
    private void shell() {
        int h = 9;
        boolean whole = r.nextInt(3) == 0;
        String front = new String[]{"painted_boards", "red_brick", "villa", "buff_brick"}[r.nextInt(4)];
        f.box(-hw, -1, 0, hw, -1, d - 1, "earth");
        f.box(-hw, 0, 0, hw, h, 0, front);
        for (int s = 0; s < 2; s++) for (int u : new int[]{-4, 4, 0}) {
            if (s == 0 && u == 0) continue;
            for (int k = 0; k < 2; k++) f.town("steel_window", u, 1 + s * 5 + k, 0, N);
        }
        f.door(0, 0, 0, new String[]{"red", "blue", "green"}[r.nextInt(3)], S, true, false);
        for (int k = 0; k <= hw; k++) f.box(-hw + k, h + 1 + k / 2, 0, hw - k, h + 1 + k / 2, 0, front);
        if (whole) {
            // the sides came too, bare inside
            for (int u : new int[]{-hw, hw}) f.box(u, 0, 1, u, h - r.nextInt(4), d - 1, "breeze");
            f.box(-hw + 1, -1, 1, hw - 1, -1, d - 2, "scaffold_boards");
            f.prop("home_waiting_chair", 2, 0, 4, N);
            f.prop("lh_doormat", 0, 0, 1, N);
        }
        for (int u = -hw + 1; u <= hw; u += 5) for (int k = 0; k < 6; k++) f.stairs(u, 5 - k, 1 + k, "scaffold_boards", N, false);
        if (r.nextBoolean()) scaffold(d - 1, h);
        f.prop("hall_sack_stack", -hw + 2, 0, d - 2, N);
        f.prop("es_box", hw - 2, 0, d - 3, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        if (lot.id() % 3 == 0) f.mark(TownCanvas.WORK, "builder", 2, 0, d - 2, N);
    }

    /** All its timbers and none of its walls; a stair up to a floor that's half there. */
    private void frame() {
        f.box(-hw, -1, 0, hw, -1, d - 1, "concrete_floor");
        for (int s = 0; s < 2; s++) {
            int y = s * 5;
            for (int u = -hw; u <= hw; u += 3) for (int v : new int[]{0, d - 1}) f.box(u, y, v, u, y + 3, v, "scaffold_boards");
            for (int v = 0; v < d; v += 5) for (int u : new int[]{-hw, hw}) f.box(u, y, v, u, y + 3, v, "scaffold_boards");
            f.walls(-hw, y + 4, 0, hw, y + 4, d - 1, B("scaffold_boards"));
        }
        for (int u = -hw + 1; u < hw; u++) for (int v = 1; v < d - 1; v++) if (u < 1 || v < 4) f.set(u, 4, v, "scaffold_boards");
        f.flight(-hw + 2, 0, d - 2, E, "scaffold_boards", 1);
        for (int k = 0; k < hw; k += 2) f.box(-hw + k, 10 + k / 2, 0, -hw + k, 10 + k / 2, d - 1, "scaffold_boards");
        f.door(0, 0, 0, "white", S, true, false);                                          // the door came first
        f.set(0, 3, 0, "scaffold_boards");
        f.ceilingLamp(0, 3, d / 2);
        f.prop("lh_boxes", hw - 2, 0, 2, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        if (lot.id() % 2 == 0) f.mark(TownCanvas.WORK, "builder", 2, 0, 3, W);
    }

    private void foundations() {
        f.box(-hw, -1, 0, hw, -1, d - 1, "earth");
        f.walls(-hw, 0, 0, hw, r.nextInt(2), d - 1, B("breeze"));
        f.box(-1, 0, 1, -1, 0, d - 2, "breeze");
        f.clear(0, 0, 0, 0, 1, 0);
        f.clear(-1, 0, d / 2, -1, 1, d / 2);
        if (r.nextBoolean()) f.door(0, 0, 0, "red", S, true, false);
        f.prop("hall_sack_stack", hw - 2, 0, d - 3, N);
        f.prop(r.nextBoolean() ? "lh_mailbox" : "hall_sack_stack", -hw + 2, 0, 2, N);
        for (int u = 2; u < hw - 1; u += 2) f.prop("dream_pole", u, 0, 3, N);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        if (lot.id() % 3 == 0) f.mark(TownCanvas.WORK, "builder", 2, 0, d / 2, N);
    }

    /** A hole in the ground, a hut, and the crane over it. */
    private void site() {
        f.box(-hw, -1, 0, hw, -1, d - 1, "earth");
        for (int u = -hw; u <= hw; u++) for (int v : new int[]{0, d - 1}) if (Math.abs(u) > 2 || v > 0) f.prop("town_railing", u, 0, v, v == 0 ? S : N);
        for (int u = -8; u <= 3; u++) for (int v = 5; v <= 14; v++) { f.box(u, -4, v, u, -1, v, Blocks.AIR.defaultBlockState()); f.set(u, -5, v, "concrete_floor"); if (u == -8 || u == 3 || v == 5 || v == 14) f.box(u, -4, v, u, -1, v, "earth"); }
        for (int u = -7; u <= 2; u += 3) for (int v = 6; v <= 13; v += 7) f.box(u, -4, v, u, 1, v, "breeze");
        for (int k = 0; k < 4; k++) f.stairs(2 - k, -1 - k, 9, "scaffold_boards", E, false);
        int cu = 8, cv = 10;
        f.box(cu - 1, 0, cv - 1, cu + 1, 0, cv + 1, "concrete_floor");
        for (int y = 1; y < 24; y++) { f.set(cu, y, cv, "iron"); if (y % 3 == 0) for (int k = 0; k < 4; k++) f.set(cu + (k % 2 == 0 ? k - 1 : 0), y, cv + (k % 2 == 1 ? k - 2 : 0), TownCanvas.slab("brass", false)); }
        f.box(cu - 17, 24, cv, cu + 5, 24, cv, "brass");
        f.box(cu + 4, 22, cv, cu + 5, 23, cv, "concrete_floor");
        for (int k = 0; k < 4; k++) f.set(cu, 25 + k, cv, "iron");
        for (int y = 12; y < 24; y++) f.set(cu - 14, y, cv, Blocks.IRON_CHAIN.defaultBlockState());
        gear(f, cu - 14, 9, cv, 2, 8, "brass_dark", false);
        f.walls(8, 0, 3, 12, 3, 6, B("corrugated"));
        f.box(8, 4, 3, 12, 4, 6, "corrugated");
        f.door(8, 0, 5, "steel", E, true, false);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, S);
        for (int k = 0; k < 4; k++) f.mark(TownCanvas.WORK, "builder", new int[]{5, -10, 4, -3}[k], 0, new int[]{4, 9, 16, 16}[k], k % 2 == 0 ? W : E);
    }
}
