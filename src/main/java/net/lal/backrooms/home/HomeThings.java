package net.lal.backrooms.home;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.sanity.SanityItems;
import net.lal.backrooms.home.HomePlan.Area;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What happens when you use something in the house, and what the house does by itself. */
public final class HomeThings {
    private HomeThings() {}

    private static final Map<BlockPos, long[]> RINGING = new HashMap<>();
    /** Test hooks: what's on the line (-1: by chance), and how many times the doorbell has rung. */
    public static volatile int line = -1, doorbells;

    static void clear() { RINGING.clear(); SINCE.clear(); }

    private static void sound(ServerLevel L, BlockPos p, SoundEvent s, float v, float pitch) { L.playSound(null, p.getX() + .5, p.getY() + .6, p.getZ() + .5, s, SoundSource.BLOCKS, v, pitch); }

    private static void say(ServerPlayer p, String t) { p.sendOverlayMessage(Component.literal(t)); }

    private static int roll(ServerLevel L, BlockPos p, long salt, int in) { return Math.floorMod(HomePlan.mix(L.getSeed(), p.getX(), p.getY(), p.getZ(), salt) >>> 11, in); }

    private static String key(String what, BlockPos p) { return what + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ(); }

    private static void give(ServerLevel L, ServerPlayer p, ItemStack st) { if (!p.getInventory().add(st)) p.spawnAtLocation(L, st); }

    static InteractionResult use(StudioProps.Spec spec, BlockState s, Level l, BlockPos at, Player p, Vec3 hit) {
        String n = spec.name().substring(3), g = spec.group();
        if (!List.of("lamp", "fan", "tv", "fridge", "sink", "bed", "doorbell", "phone", "washer", "drawers", "toilet", "stove", "counter", "cupboard", "box", "cake", "clock").contains(g)) return InteractionResult.PASS;
        if (!(l instanceof ServerLevel L) || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        Direction f = s.getValue(StudioProps.Prop.FACING);
        switch (g) {
            case "lamp", "fan" -> { sound(L, at, HomeSounds.LAMP, .4f, n.endsWith("_off") ? 1.05f : .95f); toggle(L, at, n, f, n.endsWith("_off")); }
            case "tv" -> { sound(L, at, HomeSounds.TV, .5f, 1f); HomeProps.swap(L, at, n, nextPicture(n), f); }
            case "fridge" -> fridge(L, sp, at);
            case "sink" -> { if (dry(L, at)) { say(sp, "Nothing comes out."); break; } sound(L, at, HomeSounds.TAP, .6f, 1f); Thirst.add(sp, HomeConfig.get().tapThirst); }
            case "bed" -> say(sp, "You can't sleep here. Someone else is.");
            case "doorbell" -> sound(L, at, HomeSounds.DOORBELL, .7f, 1f);
            case "phone" -> phone(L, sp, at);
            case "washer" -> sound(L, at, HomeSounds.WASHER, .6f, 1f);
            case "toilet" -> sound(L, at, HomeSounds.FLUSH, .6f, 1f);
            case "stove" -> { sound(L, at, SoundEvents.WOODEN_BUTTON_CLICK_ON, .3f, .9f); say(sp, "Still warm."); }
            case "clock" -> say(sp, "It's right twice a day. This isn't one of them.");
            case "cake" -> { if (!net.lal.backrooms.fun.FunBirthday.take(L, sp, at, n, f)) say(sp, "The candles don't go out."); }
            default -> search(L, sp, at);
        }
        return InteractionResult.SUCCESS;
    }

    /** Off, a blue screen, static, a disc's menu, and off again. (The old set only gets static.) */
    static String nextPicture(String n) {
        if (n.startsWith("tv_old")) return n.equals("tv_old") ? "tv_old_on" : "tv_old";
        List<String> all = List.of("tv_stand", "tv_stand_on", "tv_stand_snow", "tv_stand_menu");
        return all.get((all.indexOf(n) + 1) % all.size());
    }

    private static void toggle(ServerLevel L, BlockPos at, String n, Direction f, boolean on) {
        boolean off = n.endsWith("_off");
        if (off != on) return;
        HomeProps.swap(L, at, n, on ? n.substring(0, n.length() - 4) : n + "_off", f);
    }

    /** A wall switch: the lights in its own room, the fan with them. Returns how many changed. */
    public static int switched(ServerLevel L, BlockPos pos, boolean on) {
        int S = HomePlan.S, ox = Math.floorDiv(pos.getX(), S) * S, oz = Math.floorDiv(pos.getZ(), S) * S, k = Home.floorAt(pos.getY()), n = 0;
        Area a = Home.area(L, pos);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) {
            if (LightPanelBlock.setSwitched(L, m.set(ox + x, Home.y(k) + 4, oz + z).immutable(), on)) n++;
            BlockPos q = m.set(ox + x, Home.y(k) + 3, oz + z).immutable();
            BlockState s = L.getBlockState(q);
            String t = HomeProps.name(s);
            if (t != null && (t.startsWith("fan_hub") || t.startsWith("chandelier")) && t.endsWith("_off") == on) { toggle(L, q, t, s.getValue(StudioProps.Prop.FACING), on); n++; }
        }
        return n;
    }

    /** Whether a tap has run dry; if not, that is one use of it. (With "tap_uses" at 0 it never does.) */
    private static boolean dry(ServerLevel L, BlockPos at) {
        int most = HomeConfig.get().tapUses, had = 0;
        if (most <= 0) return false;
        Home.Data d = Home.Data.get(L);
        while (had < most && d.hasKey(key("tap" + had, at))) had++;
        if (had < most) d.addKey(key("tap" + had, at));
        return had >= most;
    }

    private static void fridge(ServerLevel L, ServerPlayer p, BlockPos at) {
        Home.Data d = Home.Data.get(L);
        sound(L, at, HomeSounds.FRIDGE, .6f, 1f);
        int had = 0, stocked = roll(L, at, 0xF21D6EL, 4) == 0 ? HomeConfig.get().fridgeUses : roll(L, at, 0xF21D6FL, 3) == 0 ? 0 : Math.min(1, HomeConfig.get().fridgeUses);
        while (had < 64 && d.hasKey(key("fridge" + had, at))) had++;
        if (had == 0 && HomeConfig.get().papers > 0 && roll(L, at, 0x9A9E3L, HomeConfig.get().papers) == 0) { d.addKey(key("fridge" + had, at)); paper(L, p); return; }
        if (had >= stocked) { say(p, "Empty. The light's on."); return; }
        d.addKey(key("fridge" + had, at));
        give(L, p, new ItemStack(SanityItems.CRACKERS));
    }

    private static void search(ServerLevel L, ServerPlayer p, BlockPos at) {
        Home.Data d = Home.Data.get(L);
        sound(L, at, HomeSounds.DRAWER, .4f, 1f);
        String k = key("paper", at);
        int in = HomeConfig.get().papers;
        if (d.hasKey(k)) { say(p, "Nothing else in here."); return; }
        if (in <= 0 || roll(L, at, 0x9A9E2L, in) != 0) { say(p, new String[]{"Empty.", "Batteries. Dead.", "Takeaway menus.", "Somebody's keys.", "Folded towels."}[roll(L, at, 0xD057L, 5)]); return; }
        d.addKey(k);
        paper(L, p);
    }

    private static void paper(ServerLevel L, ServerPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        Lore.pick(Lore.HOME, L.getRandom(), out);
        for (ItemStack st : out) give(L, p, st);
    }

    /** A dead line; or, if it rang, a busy one, and very rarely somebody. */
    private static void phone(ServerLevel L, ServerPlayer p, BlockPos at) {
        boolean rang = RINGING.remove(at) != null;
        int in = HomeConfig.get().areYouHome, k = rang && in > 0 && L.getRandom().nextInt(in) == 0 ? 2 : rang ? 1 : 0;
        if (line >= 0) k = line;
        SoundEvent s = k == 2 ? HomeSounds.ARE_YOU_HOME : HomeSounds.BUSY;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), SoundSource.BLOCKS, at.getX() + .5, at.getY() + .5, at.getZ() + .5, .6f, 1f,
                L.getRandom().nextLong()));
    }

    /** Seconds somebody has been in the house this time, by when they were last seen there. */
    private static final Map<java.util.UUID, long[]> SINCE = new HashMap<>();

    /** Steady for about ten minutes, then slowly down [ANSWER 23 Dec]. Gone for a minute, it starts again. */
    public static float sanity(ServerLevel L, ServerPlayer p) {
        long t = L.getGameTime();
        long[] s = SINCE.computeIfAbsent(p.getUUID(), k -> new long[]{t, t});
        if (t - s[1] > 1200 || t < s[1]) s[0] = t;
        s[1] = t;
        return t - s[0] < HomeConfig.get().calmMinutes * 1200 ? 0 : (float) -HomeConfig.get().drain;
    }

    /** Test hook: as if they'd been here so many minutes. */
    public static void since(ServerPlayer p, double minutes) { long t = p.level().getGameTime(); SINCE.put(p.getUUID(), new long[]{t - (long) (minutes * 1200), t}); }

    // ------------------------------------------------------------------ by itself

    private static boolean now(RandomSource r, double minutes) { return minutes > 0 && r.nextDouble() < 1 / (minutes * 60); }

    static void tick(ServerLevel L) {
        long t = L.getGameTime();
        for (Iterator<Map.Entry<BlockPos, long[]>> i = RINGING.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            if (t > e.getValue()[0] || !L.isLoaded(e.getKey())) { i.remove(); continue; }
            if (t >= e.getValue()[1]) { e.getValue()[1] = t + 84; sound(L, e.getKey(), HomeSounds.PHONE, 1.2f, 1f); }
        }
        if (t % 20 != 13) return;
        HomeConfig c = HomeConfig.get();
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            if (now(r, c.doorbellMinutes)) doorbell(L, p);
            if (now(r, c.phoneMinutes)) ring(L, p);
            if (now(r, c.farSoundMinutes)) far(L, p, new SoundEvent[]{HomeSounds.FAR_TV, HomeSounds.FAR_STEPS, HomeSounds.FAR_DOOR, HomeSounds.FAR_DISHES, HomeSounds.TAP, HomeSounds.WASHER}[r.nextInt(6)], 1.6f);
            if (now(r, c.washerMinutes)) { BlockPos q = near(L, p, 6, 24, n -> n.equals("washer")); if (q != null) sound(L, q, HomeSounds.WASHER, 1f, 1f); }
        }
    }

    /** Somebody's at the door. There's never a door it is. */
    public static void doorbell(ServerLevel L, ServerPlayer p) { far(L, p, HomeSounds.DOORBELL, 2.2f); doorbells++; }

    private static void far(ServerLevel L, ServerPlayer p, SoundEvent s, float v) {
        double a = L.getRandom().nextDouble() * Math.PI * 2, d = 17 + L.getRandom().nextDouble() * 9;
        L.playSound(null, p.getX() + Math.cos(a) * d, p.getY() + (L.getRandom().nextInt(3) - 1) * Home.PITCH, p.getZ() + Math.sin(a) * d, s, SoundSource.AMBIENT, v, .97f + L.getRandom().nextFloat() * .06f);
    }

    public static BlockPos ring(ServerLevel L, ServerPlayer p) {
        BlockPos q = near(L, p, 4, 24, n -> n.equals("phone"));
        if (q != null) RINGING.put(q, new long[]{L.getGameTime() + 84 * 7, 0});
        return q;
    }

    /** An object on a player's floor between so far and so far from them, picked at random; or null. */
    static BlockPos near(ServerLevel L, ServerPlayer p, int from, int to, java.util.function.Predicate<String> which) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y = Home.y(Home.floorAt(p.getY()));
        for (int x = -to; x <= to; x++) for (int z = -to; z <= to; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) < from || !L.isLoaded(m.set(p.getBlockX() + x, y, p.getBlockZ() + z))) continue;
            for (int h = 1; h < 3; h++) {
                BlockState s = L.getBlockState(m.set(p.getBlockX() + x, y + h, p.getBlockZ() + z));
                String n = HomeProps.name(s);
                if (n != null && (!(s.getBlock() instanceof StudioProps.Big) || s.getValue(StudioProps.Big.PART) == 0) && which.test(n)) all.add(m.immutable());
            }
        }
        return all.isEmpty() ? null : all.get(L.getRandom().nextInt(all.size()));
    }
}
