package net.lal.backrooms.facility;

import java.util.LinkedHashMap;
import java.util.Map;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the doors and everything that goes with them sound like (tools/make_door_sounds.py). Each player hears a thing as it is where they stand: plainly, in a
 * great room, or, from a long way off or with a wall or a shut door between, only the low end of it.
 */
public final class DoorSounds {
    private DoorSounds() {}

    /** Every sound, and how far it carries. */
    public static final Map<String, SoundEvent> ALL = new LinkedHashMap<>();
    private static final Map<String, Integer> REACH = new LinkedHashMap<>();
    private static final Map<String, Integer> SIZES = Map.of("1x2", 16, "2x2", 24, "3x2", 28, "3x3", 34, "4x3", 42, "4x4", 48);

    private static void one(String n, int reach) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "doors." + n);
        ALL.put(n, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, reach)));
        REACH.put(n, reach);
    }

    /** With its far-off version (those that carry), and its version for a great room. */
    private static void reg(int reach, boolean far, String names) {
        for (String n : names.split(" ")) { one(n, reach); if (far) one(n + "_far", reach); }
    }

    static {
        for (DoorKind k : DoorKind.ALL) {
            int r = SIZES.get(k.size());
            reg(r, r >= 20, "slam_" + k.id());
            if (k.w() >= 3) one("slam_" + k.id() + "_hall", r);
            reg(r / 2, r / 2 >= 20, "stop_" + k.id());
            one("slide_" + k.id(), r * 2 / 3);
            if (k.canLift()) one("lift_" + k.id(), r * 2 / 3);
        }
        for (DoorKind.Style s : DoorKind.Style.values()) reg(s == DoorKind.Style.FACILITY ? 16 : 24, s != DoorKind.Style.FACILITY, "bolt_" + s.id());
        reg(18, false, "hand_door_open hand_door_close");
        reg(20, true, "start_motor start_hydraulic hatch_open cell_sealed");
        reg(20, false, "steel_place stone_place");
        reg(24, true, "turn_motor turn_hydraulic last_motor last_hydraulic seal_big door_buzz airlock_hiss keypad_lockout battery_switch shutter_chain shutter_top intercom_buzzer");
        reg(28, true, "joint_heavy strain cell_open");
        reg(32, true, "beep lockdown_off hatch_clang struck_stone");
        reg(16, false, "seal_small joint big_button grate_open intercom_crackle steel_step stone_step glass_step");
        reg(14, false, "loose panel_lock panel_unlock keypad_accept keypad_deny card_granted card_denied battery_in hatch_ratchet intercom_static");
        reg(12, false, "panel_press panel_refused intercom_release");
        reg(10, false, "keypad_key card_swipe card_written cover_up cover_down screw_in screw_out camera_servo monitor_switch intercom_press beacon sign_buzz");
        reg(8, false, "intercom_faint soft_step");
        reg(18, false, "grate_shut glass_place grating_step");
        reg(24, false, "steel_break stone_break");
        reg(26, false, "glass_break");
        reg(26, true, "duct_crawl");
        reg(30, true, "struck_glass");
        reg(34, true, "struck_metal");
        reg(36, true, "shutter_bottom");
        reg(40, true, "lockdown_on struck_door");
        reg(64, true, "klaxon frame_slam frame_fall");
        reg(60, true, "frame_stop_open");
        reg(56, true, "frame_unlock frame_crack frame_slide frame_locked frame_turn frame_groan");
        one("shutter_roll", 28);
        one("frame_move", 56);
    }

    private static SoundType type(String n, String step) { return new SoundType(1, 1, ALL.get(n + "_break"), ALL.get(step), ALL.get(n + "_place"), ALL.get(step), ALL.get(step)); }

    /** What the blocks sound like walked on, put down and broken. */
    public static final SoundType STEEL = type("steel", "steel_step"), STONE = type("stone", "stone_step"), GLASS = type("glass", "glass_step"), GRATING = type("steel", "grating_step"),
            SOFT = new SoundType(1, 1, SoundType.WOOL.getBreakSound(), ALL.get("soft_step"), SoundType.WOOL.getPlaceSound(), ALL.get("soft_step"), ALL.get("soft_step"));

    static void init() {}

    /** Walls between there and there, a shut door counting as one (a padded or a lead-lined one as two; at most 7). What it starts in and what it ends in don't count. */
    public static int walls(Level l, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1.2) return 0;
        int steps = (int) Math.min(200, Math.ceil(len / .4)), n = 0;
        BlockPos start = BlockPos.containing(from), end = BlockPos.containing(to), last = start;
        for (int i = 1; i < steps && n < 6; i++) {
            Vec3 p = from.add(d.scale(i / (double) steps));
            BlockPos b = BlockPos.containing(p);
            if (b.equals(last) || b.equals(start) || b.equals(end) || !l.isLoaded(b)) continue;
            last = b;
            BlockState s = l.getBlockState(b);
            if (s.isAir()) continue;
            if (s.isCollisionShapeFullBlock(l, b) || (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FrameBlock) && !s.getCollisionShape(l, b).isEmpty() && from.distanceToSqr(p) > 1.5) n += s.is(Reinforced.PADDED) || s.is(Reinforced.LEAD) ? 2 : 1;
        }
        return n;
    }

    /** Whether there's a great space round there. */
    static boolean great(Level l, Vec3 at) {
        int far = 0;
        for (Direction d : Direction.values()) {
            BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
            int n = 0;
            while (n < 14) { p.move(d); if (!l.isLoaded(p) || l.getBlockState(p).isCollisionShapeFullBlock(l, p)) break; n++; }
            if (d == Direction.UP ? n >= 5 : d != Direction.DOWN && n >= 9) far++;
        }
        return far >= 3;
    }

    /** Which one of a sound's versions somebody hears, this far off with so many walls between. */
    public static String version(String name, double dist, int walls, boolean great) {
        if (ALL.containsKey(name + "_far") && (walls > 0 || dist > REACH.get(name) * .6)) return name + "_far";
        return great && ALL.containsKey(name + "_hall") ? name + "_hall" : name;
    }

    /** The last few played, for the tests. */
    public static final java.util.ArrayDeque<String> LAST = new java.util.ArrayDeque<>();

    /** Heard by everybody near, each as it is where they are. */
    public static void play(Level level, Vec3 at, String name, double volume, double pitch) {
        if (!(level instanceof ServerLevel L)) return;
        Integer reach = REACH.get(name);
        if (reach == null) { BackroomsMod.LOGGER.warn("No door sound called {}", name); return; }
        LAST.addLast(name);
        while (LAST.size() > 400) LAST.removeFirst();
        if (volume <= 0) return;
        boolean great = ALL.containsKey(name + "_hall") && great(L, at);
        long seed = L.getRandom().nextLong();
        float p = (float) (pitch * (1 + (L.getRandom().nextDouble() - .5) * .03));
        for (ServerPlayer who : L.players()) {
            double d = Math.sqrt(who.distanceToSqr(at)), r = reach * Math.max(1, volume);
            if (d > r) continue;
            int w = walls(L, at, who.getEyePosition());
            String n = version(name, d, w, great);
            float v = (float) (volume * Math.pow(n.endsWith("_far") ? .85 : .6, w));
            who.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ALL.get(n)), SoundSource.BLOCKS, at.x, at.y, at.z, v, p, seed));
        }
        if (reach >= 24) {                                                                                       // what hunts by ear hears it too
            BacteriaNoise.emit(L, at, reach * .7 * volume, BacteriaNoise.Kind.DOOR, null);
            net.lal.backrooms.fun.FunThings.noise(L, BlockPos.containing(at), reach * .7 * volume, null);
        }
    }

    // ---- a door ------------------------------------------------------------------------------------------------------------------------

    static String drive(DoorKind k) { return k.style() == DoorKind.Style.BULKHEAD ? "hydraulic" : "motor"; }

    /** How many bolts one side of it has to draw (each is heard). */
    public static int bolts(DoorKind k) { return k.style() == DoorKind.Style.VAULT ? 5 : Math.clamp(k.h() + (k.w() >= 3 ? 1 : 0), 2, 5); }

    /** No two alike: a little quicker or slower in its voice, and one in three has something loose. */
    static double voice(BlockPos p) { return 1 + (Math.floorMod(Mth.getSeed(p), 1000) / 1000.0 - .5) * .05; }
    static boolean worn(BlockPos p) { return Math.floorMod(Mth.getSeed(p) >> 7, 3) == 0; }

    static void did(Level l, Vec3 at, BlockPos home, DoorKind k, DoorMotion.Did did) {
        double v = DoorConfig.get().volume(k), p = voice(home);
        switch (did) {
            case UNLOCK -> play(l, at, "start_" + drive(k), v, p);
            case CRACK -> play(l, at, k.w() >= 3 ? "seal_big" : "seal_small", v, p);
            case STOP_OPEN -> play(l, at, "stop_" + k.id(), v, p);
            case SLAM -> play(l, at, "slam_" + k.id(), v, p);
            case LOCKED -> play(l, at, "last_" + drive(k), v, p);
            case TURN -> play(l, at, "turn_" + drive(k), v, p);
            default -> {}
        }
    }

    /** Between one tick and the next: a bolt drawn or shot, a joint of the rail gone over, the big ones' warning. */
    static void between(Level l, Vec3 at, BlockPos home, DoorKind k, boolean lift, double bolts0, double bolts1, double at0, double at1) {
        double v = DoorConfig.get().volume(k), p = voice(home);
        int n = bolts(k);
        if (bolts0 != bolts1 && (int) Math.ceil(bolts0 * n - 1e-6) != (int) Math.ceil(bolts1 * n - 1e-6)) play(l, at.add(0, (l.getRandom().nextDouble() - .5) * k.h() * .8, 0), "bolt_" + k.style().id(), v, p);
        double run = (lift ? k.h() : k.w() == 1 || k.style() == DoorKind.Style.VAULT ? k.w() : k.w() / 2.0) / .55;           // a joint every 55 cm of rail
        if (!lift && at0 != at1 && (int) (at0 * run) != (int) (at1 * run)) play(l, at.add(0, -k.h() / 2.0 + .1, 0), k.w() >= 3 ? "joint_heavy" : "joint", v, p);
        if (k.big() && DoorConfig.get().bigDoorAlarm && l.getGameTime() % 14 == 0) play(l, at, "beep", v * (k.style() == DoorKind.Style.BULKHEAD ? 1 : .7), .93);
    }
}
