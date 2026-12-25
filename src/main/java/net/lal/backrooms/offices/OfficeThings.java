package net.lal.backrooms.offices;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.sanity.SanityItems;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the office objects do [BRIEF 23 Dec]: drinks from a water cooler until it's empty, crackers once from a vending machine that's lit, a phone that rings and what is on the line,
 * copiers and printers that start by themselves, papers in drawers, call buttons, and, very rarely, a computer that still works. And the document in The Office Left On, which is a
 * little longer each time somebody comes back to it.
 */
public final class OfficeThings {
    private OfficeThings() {}

    /** A phone that's ringing: until when, and when it rings next. */
    private static final class Call { long until, next; }

    private static final Map<BlockPos, Call> RINGING = new HashMap<>();
    /** Printers at work: when the page comes out. */
    private static final Map<BlockPos, Long> PRINTING = new HashMap<>();
    /** Desks with an unfinished document that a player is by (or was, a moment ago). */
    private static final Map<BlockPos, Long> VISITED = new HashMap<>();
    /** Test hooks: what the next phone picked up has on it (0 a dial tone, 1 hold music, 2 breathing; -1 by chance), and what's been done. */
    public static volatile int line = -1;
    public static volatile int rung, printed, farOff;

    public static void clear() {
        RINGING.clear();
        PRINTING.clear();
        VISITED.clear();
        line = -1;
    }

    private static void sound(ServerLevel L, BlockPos p, SoundEvent s, float v, float pitch) {
        L.playSound(null, p.getX() + .5, p.getY() + 1, p.getZ() + .5, s, SoundSource.BLOCKS, v, pitch);
    }

    static InteractionResult use(StudioProps.Spec spec, BlockState s, Level l, BlockPos at, Player p, Vec3 hit) {
        String n = spec.name().substring(3);
        boolean works = n.startsWith("desk") || n.startsWith("files_") || n.startsWith("vending") || n.startsWith("cooler") || n.startsWith("shelf_")
                || List.of("lateral", "cupboard", "locker", "mail_slots", "mail_trolley", "copier", "printer", "fax", "call", "table", "reception", "box", "boxes").contains(n);
        if (!works) return InteractionResult.PASS;
        if (!(l instanceof ServerLevel L) || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        Direction f = s.getValue(StudioProps.Prop.FACING);
        double x = switch (f) { case SOUTH -> at.getX() + 1 - hit.x; case EAST -> hit.z - at.getZ(); case WEST -> at.getZ() + 1 - hit.z; default -> hit.x - at.getX(); } * 16, y = hit.y - at.getY();
        switch (n) {
            case "cooler" -> drink(L, sp, at, s);
            case "cooler_empty" -> { sound(L, at, SoundEvents.WOODEN_BUTTON_CLICK_ON, .3f, 1.2f); say(sp, "Empty."); }
            case "vending" -> { sound(L, at, SoundEvents.WOODEN_BUTTON_CLICK_ON, .3f, .8f); say(sp, "Dead."); }
            case "vending_on" -> snack(L, sp, at);
            case "copier", "printer", "fax" -> print(L, sp, at, n);
            case "call" -> { sound(L, at, SoundEvents.STONE_BUTTON_CLICK_ON, .3f, 1f); OfficeLift.callTo(L, at); }
            case "table" -> phone(L, sp, at);
            default -> {
                boolean screen = n.startsWith("desk_crt") && y > .77 && x < 18;
                if (screen) screen(L, sp, at, n);
                else if (phoneAt(n) && y > .72 && x > 19) phone(L, sp, at);
                else search(L, sp, at);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean phoneAt(String n) { return n.startsWith("desk_crt") || n.equals("desk_left_on") || n.startsWith("desk_left_on_") || n.equals("desk_exec"); }

    private static void say(ServerPlayer p, String t) { p.sendOverlayMessage(Component.literal(t)); }

    /** A number that's always the same for a place. */
    private static int roll(ServerLevel L, BlockPos p, long salt, int in) { return Math.floorMod(OfficePlan.mix(L.getSeed(), p.getX(), p.getY(), p.getZ(), salt) >>> 11, in); }

    private static String key(String what, BlockPos p) { return what + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ(); }

    private static void give(ServerLevel L, ServerPlayer p, ItemStack st) { if (!p.getInventory().add(st)) p.spawnAtLocation(L, st); }

    // ------------------------------------------------------------------ one by one

    private static void drink(ServerLevel L, ServerPlayer p, BlockPos at, BlockState s) {
        OfficeConfig c = OfficeConfig.get();
        Offices.Data d = Offices.Data.get(L);
        int n = 0;
        while (n < 64 && d.hasKey(key("drink" + n, at))) n++;
        d.addKey(key("drink" + n, at));
        Thirst.add(p, c.coolerThirst);
        sound(L, at, OfficeSounds.COOLER, .6f, .95f + L.getRandom().nextFloat() * .1f);
        if (n + 1 < c.coolerDrinks) return;
        for (int k = 0; k < OfficeProps.spec("cooler_empty").parts().size(); k++) {
            BlockPos q = at.offset(StudioProps.offset(OfficeProps.spec("cooler_empty").parts().get(k), s.getValue(StudioProps.Prop.FACING)));
            L.setBlock(q, OfficeProps.state("cooler_empty", s.getValue(StudioProps.Prop.FACING), k), Block.UPDATE_CLIENTS);
        }
    }

    private static void snack(ServerLevel L, ServerPlayer p, BlockPos at) {
        Offices.Data d = Offices.Data.get(L);
        if (d.hasKey(key("snack", at))) { sound(L, at, SoundEvents.WOODEN_BUTTON_CLICK_ON, .3f, 1f); say(p, "Sold out."); return; }
        d.addKey(key("snack", at));
        sound(L, at, OfficeSounds.VENDING, .7f, 1f);
        give(L, p, new ItemStack(SanityItems.CRACKERS));
    }

    private static void search(ServerLevel L, ServerPlayer p, BlockPos at) {
        Offices.Data d = Offices.Data.get(L);
        String k = key("paper", at);
        int in = OfficeConfig.get().papers;
        sound(L, at, SoundEvents.BARREL_OPEN, .25f, 1.3f);
        if (d.hasKey(k)) { say(p, "Nothing else in here."); return; }
        if (in <= 0 || roll(L, at, 0x9A9E2L, in) != 0) { say(p, new String[]{"Empty.", "Paper clips.", "Blank forms.", "Dust."}[roll(L, at, 0xD057L, 4)]); return; }
        d.addKey(k);
        paper(L, p);
    }

    private static void paper(ServerLevel L, ServerPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        Lore.pick(Lore.OFFICES, L.getRandom(), out);
        for (ItemStack st : out) give(L, p, st);
    }

    /** A copier or a printer: the first press starts it, and there may be a page in it. */
    private static void print(ServerLevel L, ServerPlayer p, BlockPos at, String n) {
        if (PRINTING.containsKey(at)) return;
        Offices.Data d = Offices.Data.get(L);
        if (d.hasKey(key("print", at))) { sound(L, at, SoundEvents.WOODEN_BUTTON_CLICK_ON, .3f, 1f); say(p, "Out of paper."); return; }
        d.addKey(key("print", at));
        start(L, at, n, OfficeConfig.get().papers > 0 && L.getRandom().nextInt(Math.max(1, OfficeConfig.get().papers / 3)) == 0);
    }

    private static void start(ServerLevel L, BlockPos at, String n, boolean page) {
        boolean copier = n.equals("copier");
        sound(L, at, copier ? OfficeSounds.COPIER : OfficeSounds.PRINTER, .7f, 1f);
        PRINTING.put(at.immutable(), page ? L.getGameTime() + (copier ? 90 : 80) : -(L.getGameTime() + 100));
    }

    /** What's on the line. */
    private static void phone(ServerLevel L, ServerPlayer p, BlockPos at) {
        Call c = RINGING.remove(at);
        RandomSource r = L.getRandom();
        int in = Math.max(1, OfficeConfig.get().breathing), k = c != null ? r.nextInt(in) == 0 && OfficeConfig.get().breathing > 0 ? 2 : r.nextInt(3) == 0 ? 0 : 1 : r.nextInt(7) == 0 ? 1 : r.nextInt(in * 8) == 0 && OfficeConfig.get().breathing > 0 ? 2 : 0;
        if (line >= 0) k = line;
        if (c != null) L.getServer().getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(OfficeSounds.PHONE_RING.location(), SoundSource.BLOCKS));
        sound(L, at, OfficeSounds.PHONE_DOWN, .35f, 1.15f);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(k == 2 ? OfficeSounds.PHONE_BREATH : k == 1 ? OfficeSounds.PHONE_HOLD : OfficeSounds.PHONE_DIAL),
                SoundSource.BLOCKS, at.getX() + .5, at.getY() + 1, at.getZ() + .5, .5f, 1f, r.nextLong()));
    }

    /**
     * A computer: nearly all are dead or stuck. One login screen in so many opens the research computer's own desktop [ANSWER 23 Dec: very rarely, if it can be done safely]. It can:
     * the desktop is told of a machine at this desk, the server looks for a machine there before it does anything it's asked, and there is none, so it's only to look at.
     */
    private static void screen(ServerLevel L, ServerPlayer p, BlockPos at, String n) {
        sound(L, at, OfficeSounds.KEYS, .35f, 1f);
        int in = OfficeConfig.get().workingComputer;
        if (!n.equals("desk_crt_login") || in <= 0 || roll(L, at, 0xC0AFL, in) != 0) return;
        CompoundTag t = new CompoundTag();
        t.putBoolean("open", true);
        t.putLong("pos", at.asLong());
        t.putInt("tier", 1);
        ServerPlayNetworking.send(p, new net.lal.backrooms.rdd.Rdd.Status(t));
        sound(L, at, net.lal.backrooms.rdd.RddSounds.BOOT, .3f, 1f);
    }

    // ------------------------------------------------------------------ by themselves

    private static boolean now(RandomSource r, double minutes) { return minutes > 0 && r.nextDouble() < 1 / (minutes * 60); }

    /** Once a tick, for the whole layer. */
    static void tick(ServerLevel L) {
        long t = L.getGameTime();
        for (Iterator<Map.Entry<BlockPos, Call>> i = RINGING.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            if (t > e.getValue().until || !L.isLoaded(e.getKey())) { i.remove(); continue; }
            if (t >= e.getValue().next) { e.getValue().next = t + 84; rung++; sound(L, e.getKey(), OfficeSounds.PHONE_RING, 1.6f, 1f); }
        }
        for (Iterator<Map.Entry<BlockPos, Long>> i = PRINTING.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            if (t < Math.abs(e.getValue())) continue;
            i.remove();
            if (e.getValue() < 0 || !L.isLoaded(e.getKey())) continue;
            List<ItemStack> out = new ArrayList<>();
            Lore.pick(Lore.OFFICES, L.getRandom(), out);
            BlockPos q = e.getKey();
            for (ItemStack st : out) {
                ItemEntity it = new ItemEntity(L, q.getX() + .5, q.getY() + 1.3, q.getZ() + .5, st, 0, .05, 0);
                it.setPickUpDelay(10);
                L.addFreshEntity(it);
                printed++;
            }
        }
        if (t % 20 != 11) return;
        for (ServerPlayer p : L.players()) if (Offices.in(L, p.getY()) && !p.isSpectator()) second(L, p);
        VISITED.entrySet().removeIf(e -> {
            if (t - e.getValue() < 200) return false;                                          // everybody's been gone ten seconds
            longer(L, e.getKey());
            return true;
        });
    }

    private static void second(ServerLevel L, ServerPlayer p) {
        OfficeConfig c = OfficeConfig.get();
        RandomSource r = L.getRandom();
        if (now(r, c.phoneMinutes)) ring(L, p);
        if (now(r, c.printerMinutes)) {
            BlockPos q = near(L, p, 9, 26, n -> n.equals("copier") || n.equals("printer") || n.equals("fax"));
            if (q != null && !PRINTING.containsKey(q)) { Offices.Data.get(L).addKey(key("print", q)); start(L, q, OfficeProps.name(L.getBlockState(q)), true); }
        }
        if (now(r, c.farSoundMinutes)) {
            double a = r.nextDouble() * Math.PI * 2, d = 24 + r.nextDouble() * 14;
            SoundEvent[] s = {OfficeSounds.PHONE_RING, OfficeSounds.PRINTER, OfficeSounds.LIFT_BELL, OfficeSounds.LIFT_DOOR, OfficeSounds.KEYS, OfficeSounds.KEYS, SoundEvents.WOODEN_DOOR_CLOSE, SoundEvents.IRON_DOOR_CLOSE};
            L.playSound(null, p.getX() + Math.cos(a) * d, p.getY() + 1, p.getZ() + Math.sin(a) * d, s[r.nextInt(s.length)], SoundSource.AMBIENT, 2.6f, .8f + r.nextFloat() * .1f);
            farOff++;
        }
        BlockPos doc = near(L, p, 0, 5, n -> n.startsWith("desk_left_on"));
        if (doc != null) {
            VISITED.put(doc, L.getGameTime());
            Direction f = L.getBlockState(doc).getValue(StudioProps.Prop.FACING);                // (the mug is at 19.75, 5.75 of 16 on the desk, seen from in front)
            double x = 19.75 / 16 - .5, z = 5.75 / 16 - .5;
            Vec3 m = switch (f) { case SOUTH -> new Vec3(-x, 0, -z); case EAST -> new Vec3(-z, 0, x); case WEST -> new Vec3(z, 0, -x); default -> new Vec3(x, 0, z); };
            L.sendParticles(ParticleTypes.WHITE_SMOKE, doc.getX() + .5 + m.x, doc.getY() + .95, doc.getZ() + .5 + m.z, 1, .01, .02, .01, .004);
        }
    }

    /** Has a phone near a player ring. */
    public static BlockPos ring(ServerLevel L, ServerPlayer p) {
        BlockPos q = near(L, p, 8, 24, n -> phoneAt(n) || n.equals("table"));
        if (q == null) return null;
        Call c = new Call();
        c.until = L.getGameTime() + 84 * 7;
        RINGING.put(q, c);
        return q;
    }

    public static boolean ringing(BlockPos p) { return RINGING.containsKey(p); }

    /** The first part of an object on a player's floor between so far and so far from them, picked at random; or null. */
    static BlockPos near(ServerLevel L, ServerPlayer p, int from, int to, java.util.function.Predicate<String> which) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y = Offices.y(Offices.floorAt(p.getY())) + 1;
        for (int x = -to; x <= to; x++) for (int z = -to; z <= to; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) < from || !L.isLoaded(m.set(p.getBlockX() + x, y, p.getBlockZ() + z))) continue;
            BlockState s = L.getBlockState(m);
            String n = OfficeProps.name(s);
            if (n != null && (!(s.getBlock() instanceof StudioProps.Big) || s.getValue(StudioProps.Big.PART) == 0) && which.test(n)) all.add(m.immutable());
        }
        return all.isEmpty() ? null : all.get(L.getRandom().nextInt(all.size()));
    }

    /** The unfinished document: a few lines more. */
    public static void longer(ServerLevel L, BlockPos at) {
        if (!L.isLoaded(at)) return;
        BlockState s = L.getBlockState(at);
        String n = OfficeProps.name(s);
        if (n == null || !n.startsWith("desk_left_on")) return;
        int k = n.equals("desk_left_on") ? 1 : n.charAt(n.length() - 1) - '0';
        if (k >= 6) return;
        String to = "desk_left_on_" + (k + 1);
        Direction f = s.getValue(StudioProps.Prop.FACING);
        for (int q = 0; q < OfficeProps.spec(to).parts().size(); q++) L.setBlock(at.offset(StudioProps.offset(OfficeProps.spec(to).parts().get(q), f)), OfficeProps.state(to, f, q), Block.UPDATE_CLIENTS);
    }
}
