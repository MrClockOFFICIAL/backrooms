package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What the objects do, and what goes on by itself. */
public final class FunThings {
    private FunThings() {}

    /** A noise somebody made: heard by the Partygoers within so many blocks. */
    public record Noise(BlockPos at, double reach, long when, java.util.UUID who) {}

    private static final List<Noise> NOISES = new ArrayList<>();

    static void init() { FunItems.init(); FunSounds.init(); FunBody.init(); FunDirector.init(); FunCommands.init(); }

    static void clear() { NOISES.clear(); PLAYING.clear(); HITS.clear(); FunDoors.clear(); FunMemory.clear(); FunWays.clear(); FunParty.clear(); }

    public static void noise(ServerLevel L, BlockPos at, double reach, Player who) {
        NOISES.add(new Noise(at.immutable(), reach, L.getGameTime(), who == null ? null : who.getUUID()));
        if (NOISES.size() > 64) NOISES.remove(0);
    }

    /** The noises of the last second. */
    public static List<Noise> noises(ServerLevel L) { long now = L.getGameTime(); NOISES.removeIf(n -> now - n.when > 20 || n.when > now); return NOISES; }

    /** Jukeboxes that are on: until when. */
    private static final java.util.Map<BlockPos, Long> PLAYING = new java.util.HashMap<>();
    private static final java.util.Map<BlockPos, Integer> HITS = new java.util.HashMap<>();
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    static void tick(ServerLevel L) {
        long t = L.getGameTime();
        for (var i = PLAYING.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            if (t > e.getValue() || !L.isLoaded(e.getKey())) { i.remove(); continue; }
            if (t % 20 == 0) noise(L, e.getKey(), 32, null);
        }
        if (t % 200 == 60) for (ServerPlayer p : L.players()) walls(L, p);
        if (t % 5 == 0) for (ServerPlayer p : L.players()) if (p.isSprinting() && PartygoerEntity.fair(p)) noise(L, p.blockPosition(), 16, p);
    }

    /** The walls, when nobody's looking: a message that wasn't there, a picture that has turned; and once in a long while your name, for you alone. */
    private static void walls(ServerLevel L, ServerPlayer p) {
        RandomSource r = L.getRandom();
        if (p.isSpectator() || r.nextInt(3) != 0) return;
        Vec3 look = p.getLookAngle();
        for (int t = 0; t < 40; t++) {
            BlockPos b = new BlockPos(p.getBlockX() + r.nextInt(25) - 12, Fun.FLOOR + 2, p.getBlockZ() + r.nextInt(25) - 12);
            if (!L.isLoaded(b) || Vec3.atCenterOf(b).subtract(p.getEyePosition()).normalize().dot(look) > .1) continue;
            BlockState s = L.getBlockState(b);
            if (s.is(FunBlocks.WRITING)) { L.setBlock(b, s.setValue(FunBlocks.Writing.TEXT, r.nextInt(FunBlocks.MESSAGES)), FLAGS); return; }
            if (s.is(FunBlocks.MURAL)) { L.setBlock(b, s.setValue(FunBlocks.Mural.PIC, r.nextInt(FunBlocks.PICTURES)), FLAGS); return; }
            if (r.nextInt(6) != 0 || !s.isAir() || Fun.room(L, b) != null) continue;
            for (net.minecraft.core.Direction f : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                boolean ok = true;
                for (int q = -1; q <= 1 && ok; q++) for (int y = -1; y <= 1 && ok; y++) { BlockPos w = b.relative(f.getClockWise(), q).above(y); ok = L.getBlockState(w).isAir() && L.getBlockState(w.relative(f.getOpposite())).is(FunBlocks.WALL); }
                if (!ok) continue;
                if (NAMED_IN > 0 && r.nextInt(NAMED_IN) == 0) { named(L, p, b, f); return; }
                L.setBlock(b, FunBlocks.WRITING.defaultBlockState().setValue(FunBlocks.Writing.FACING, f).setValue(FunBlocks.Writing.TEXT, r.nextInt(FunBlocks.MESSAGES)), FLAGS);
                return;
            }
        }
    }

    /** Of the messages that turn up behind you, one in so many has your name in it. */
    public static volatile int NAMED_IN = 60;
    private static final String[] NAMED = {"HI %s = )", "%s! CAKE IS READY = )", "SAVE A SEAT FOR %s = )", "WHERE DID %s GO = )", "%s PLAYS NICE = )"};

    /** Written on the wall for one person: nobody else is told it's there, and it's gone when they next come. */
    public static int named(ServerLevel L, ServerPlayer p, BlockPos b, net.minecraft.core.Direction f) {
        var e = net.minecraft.world.entity.EntityTypes.TEXT_DISPLAY.create(L, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (e == null) return -1;
        String text = NAMED[L.getRandom().nextInt(NAMED.length)].formatted(p.getGameProfile().name().toUpperCase(java.util.Locale.ROOT));
        var d = (net.lal.backrooms.mixin.TextDisplayAccessor) e;
        d.backrooms$text(net.minecraft.network.chat.Component.literal(text).withStyle(q -> q.withColor(0xB01C22).withBold(true)));
        d.backrooms$back(0);
        d.backrooms$wide(110);
        e.snapTo(b.getX() + .5 - f.getStepX() * .47, b.getY() + .1, b.getZ() + .5 - f.getStepZ() * .47, f.toYRot(), 0);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(e.getId(), e.getUUID(), e.getX(), e.getY(), e.getZ(), e.getXRot(), e.getYRot(), e.getType(), 0, Vec3.ZERO, 0));
        var data = e.getEntityData().getNonDefaultValues();
        if (data != null) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket(e.getId(), data));
        return e.getId();
    }

    private static boolean once(ServerLevel L, String what, BlockPos at) {
        String k = what + ":" + at.getX() + "|" + at.getY() + "|" + at.getZ();
        if (Fun.Data.get(L).hasKey(k)) return false;
        Fun.Data.get(L).addKey(k);
        return true;
    }

    static int roll(ServerLevel L, BlockPos at, int n) { return FunPlan.dice(n, L.getSeed(), at.getX(), at.getY(), at.getZ(), 0x7B1); }

    static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) net.minecraft.world.Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), s); }

    private static void sound(ServerLevel L, BlockPos at, net.minecraft.sounds.SoundEvent s, float v) { L.playSound(null, at, s, SoundSource.BLOCKS, v, .95f + L.getRandom().nextFloat() * .1f); }

    private static void remove(ServerLevel L, StudioProps.Spec spec, BlockState s, BlockPos root) {
        for (var q : spec.parts()) { BlockPos b = root.offset(StudioProps.offset(q, s.getValue(StudioProps.Prop.FACING))); if (L.getBlockState(b).is(s.getBlock())) L.setBlock(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), FLAGS); }
    }

    private static ItemStack treat(RandomSource r) { int n = r.nextInt(12); if (n > 9) return new ItemStack(n == 10 ? FunItems.COOKIE : FunItems.CRISPS); return new ItemStack(n < 3 ? FunItems.CAKE : n < 5 ? FunItems.CUPCAKE : n < 7 ? FunItems.PUNCH : n < 8 ? FunItems.PIZZA : n < 9 ? FunItems.SWEETS : FunItems.RAVE_FUEL); }

    static InteractionResult use(StudioProps.Spec spec, BlockState s, Level l, BlockPos root, Player p, Vec3 hit) {
        String n = spec.name().substring(3), g = spec.group();
        if (!List.of("tickets", "present", "yours", "balloons", "cake", "food", "stained", "music", "horns", "arcade", "low", "tall", "camp").contains(g) && !n.equals("pinata") && !n.equals("k_fridge") && !n.equals("speaker")) return InteractionResult.PASS;
        if (!(l instanceof ServerLevel L) || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        RandomSource r = L.getRandom();
        switch (g) {
            case "tickets" -> {
                boolean had = FunItems.take(p, FunItems.INVITATION);
                sound(L, root, had ? FunSounds.TICKET : FunSounds.CLUNK, .9f);
                if (had) { give(sp, new ItemStack(FunItems.TICKET)); net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, sp, "invitation"); }
            }
            case "present" -> { sound(L, root, FunSounds.EAT, .6f); remove(L, spec, s, root); unwrap(L, sp, false); }
            case "yours" -> { remove(L, spec, s, root); ItemStack yours = new ItemStack(FunItems.PRESENT); yours.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("For " + sp.getGameProfile().name() + " = )").withStyle(q -> q.withItalic(false))); give(sp, yours); }
            case "balloons" -> {
                remove(L, spec, s, root);
                if (p.isCrouching() && n.startsWith("balloon_") && !n.equals("balloon_floor")) {                             // tied to your wrist: for a moment
                    p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 26, 0, true, false));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, true, false));
                    break;
                }
                sound(L, root, FunSounds.POP, 1.6f);
                L.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, root.getX() + .5, root.getY() + 1, root.getZ() + .5, 4, .2, .2, .2, .02);
                noise(L, root, 32, p);
            }
            case "cake", "food", "stained" -> {
                if (n.equals("table_round")) return InteractionResult.PASS;
                if (!once(L, "ate", root)) break;
                sound(L, root, FunSounds.EAT, .5f);
                give(sp, new ItemStack(g.equals("stained") ? FunItems.STAINED : g.equals("cake") ? FunItems.CAKE : r.nextInt(3) == 0 ? FunItems.PIZZA : r.nextBoolean() ? FunItems.PUNCH : FunItems.CUPCAKE));
                if (n.equals("table_cake")) FunProps.swap(L, root, n, "table_cake_cut", s.getValue(StudioProps.Prop.FACING));
                if (r.nextInt(FunConfig.get().papers) == 0) paper(L, sp);
            }
            case "horns" -> { if (once(L, "horn", root)) give(sp, new ItemStack(FunItems.KAZOO)); sound(L, root, FunSounds.EAT, .5f); }
            case "arcade" -> sound(L, root, FunSounds.ARCADE, .8f);
            case "camp" -> { if (n.equals("crate") && once(L, "crate", root)) crate(L, sp); }
            default -> {
                switch (n) {
                    case "jukebox" -> { if (PLAYING.remove(root) != null) sound(L, root, FunSounds.CLUNK, .8f); else { PLAYING.put(root.immutable(), L.getGameTime() + 20 * 50); sound(L, root, FunSounds.JUKEBOX, 2.6f); } }
                    case "drum" -> { sound(L, root, FunSounds.DRUM, 1f); noise(L, root, 24, p); }
                    case "k_fridge" -> { if (once(L, "fridge", root)) for (int q = 0; q < 2; q++) give(sp, new ItemStack(FunItems.RAVE_FUEL)); sound(L, root, FunSounds.CLUNK, .7f); }
                    case "prizes" -> { if (once(L, "prize", root)) give(sp, r.nextBoolean() ? new ItemStack(FunItems.SWEETS, 2) : new ItemStack(FunItems.KAZOO)); }
                    case "pinata" -> pinata(L, sp, spec, s, root);
                    default -> { return InteractionResult.PASS; }
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** It takes five. Sweets, nearly always. */
    private static void pinata(ServerLevel L, ServerPlayer p, StudioProps.Spec spec, BlockState s, BlockPos root) {
        sound(L, root, FunSounds.DRUM, .7f);
        if (HITS.merge(root.immutable(), 1, Integer::sum) < 5) return;
        HITS.remove(root);
        remove(L, spec, s, root);
        sound(L, root, FunSounds.POP, 1.4f);
        noise(L, root, 32, p);
        boolean wrong = roll(L, root, 8) == 0;
        for (int q = 0; q < (wrong ? 1 : 4); q++) net.minecraft.world.Containers.dropItemStack(L, root.getX() + .5, root.getY(), root.getZ() + .5, new ItemStack(wrong ? FunItems.STAINED : q % 2 == 0 ? FunItems.SWEETS : FunItems.CUPCAKE));
        if (!wrong) return;
        BlockPos b = root;
        while (b.getY() > Fun.FLOOR + 1 && L.getBlockState(b.below()).isAir()) b = b.below();
        if (L.getBlockState(b).isAir()) L.setBlock(b, FunProps.state("smear", net.minecraft.core.Direction.NORTH, 0), FLAGS);
    }

    /** What's in a present: paper streamers mostly, something to eat, something to read, a party favour. */
    static void unwrap(ServerLevel L, ServerPlayer p, boolean yours) {
        RandomSource r = L.getRandom();
        int n = r.nextInt(100);
        if (yours) { give(p, FunItems.invitation(p)); give(p, new ItemStack(FunItems.STAINED)); return; }
        if (n < 38) return;                                                                        // nothing but more wrapping
        if (n < 72) give(p, treat(r)); else if (n < 82) give(p, new ItemStack(FunItems.KAZOO)); else if (n < 90) paper(L, p); else if (n < 96) give(p, new ItemStack(net.lal.backrooms.lights.Lights.BATTERY)); else give(p, new ItemStack(FunItems.TICKET));
    }

    private static void crate(ServerLevel L, ServerPlayer p) {
        RandomSource r = L.getRandom();
        give(p, new ItemStack(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER));
        if (r.nextBoolean()) give(p, new ItemStack(net.lal.backrooms.sanity.SanityItems.CRACKERS, 2));
        if (r.nextInt(3) == 0) give(p, new ItemStack(net.lal.backrooms.lights.Lights.BATTERY));
        if (r.nextInt(2) == 0) paper(L, p);
    }

    static void paper(ServerLevel L, ServerPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        net.lal.backrooms.rdd.Lore.pick(net.lal.backrooms.rdd.Lore.FUN, L.getRandom(), out);
        for (ItemStack st : out) give(p, st);
    }

    // ------------------------------------------------------------------ a whole room at once

    /** Every door of the room a place is in goes shut. */
    public static int shut(ServerLevel L, BlockPos at) {
        FunPlan p = Fun.plan(L, at);
        FunPlan.Room m = Fun.room(L, at);
        int n = 0;
        if (m == null) return 0;
        for (int x = m.x0; x <= m.x1; x++) for (int z = m.z0; z <= m.z1; z++) {
            if (x != m.x0 && x != m.x1 && z != m.z0 && z != m.z1) continue;
            BlockPos b = new BlockPos(p.i * FunPlan.S + x, Fun.FLOOR + 1, p.j * FunPlan.S + z);
            BlockState s = L.getBlockState(b);
            if (!(s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock d) || !FunBlocks.inside(s)) continue;
            if (s.getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) d.setOpen(null, L, s, b, false);
            n++;
        }
        return n;
    }

    /** Every light of the room comes up, or goes out. */
    public static int lights(ServerLevel L, BlockPos at, boolean on) {
        FunPlan p = Fun.plan(L, at);
        FunPlan.Room m = Fun.room(L, at);
        int n = 0;
        if (m == null) return 0;
        for (int x = m.x0; x <= m.x1; x++) for (int z = m.z0; z <= m.z1; z++) n += light(L, new BlockPos(p.i * FunPlan.S + x, Fun.FLOOR + m.high + 1, p.j * FunPlan.S + z), on);
        return n;
    }

    static int light(ServerLevel L, BlockPos b, boolean on) {
        BlockState s = L.getBlockState(b);
        if (!s.is(FunBlocks.LIGHT) && !s.is(FunBlocks.LIGHT_FLICKER)) return 0;
        BlockState t = FunBlocks.LIGHT.defaultBlockState().setValue(net.lal.backrooms.LightPanelBlock.STYLE, s.getValue(net.lal.backrooms.LightPanelBlock.STYLE)).setValue(net.lal.backrooms.LightPanelBlock.LIT, on).setValue(net.lal.backrooms.LightPanelBlock.SWITCHED_OFF, !on);
        if (s == t) return 0;
        L.setBlock(b, t, FLAGS);
        return 1;
    }

    public static float sanity(ServerLevel L, ServerPlayer p) { return -.05f - .015f * FunPlan.step(p.getX(), p.getZ()); }
}
