package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.TownFolk.Person;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.lal.backrooms.level1.halls.Talk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The law of the clock town. Hurting or killing a resident makes you wanted; the police chase, tase and arrest you into a cell at the station
 * in the XII, and let you go after a while with your things. Crouch still when they're near and that's a surrender. At night they stop you and
 * ask your business. The Base in the X rings a bell once, then shoots to kill. Whoever sees violence runs.
 */
public final class TownLaw {
    private TownLaw() {}

    public static final int WARN_TICKS = 60, SURRENDER_TICKS = 40, TASE_COOLDOWN = 40;
    public static final double POLICE_HEAR = 40, SOLDIER_RANGE = 48;
    public static Item KEY;
    /** When a resident was last hurt by anybody. */
    static long lastHurt = -100000;

    private static final class Of {
        long wanted, release, cooldown, stopped, asked, inside, last;
        int trespass, still, hidden, refused, lot = -1, roll;
        ClockManEntity by;
        Vec3 at;
        boolean told;
    }
    private static final Map<UUID, Of> of = new HashMap<>();
    private static Of of(ServerPlayer p) { return of.computeIfAbsent(p.getUUID(), k -> new Of()); }
    static void stop() { of.clear(); lastHurt = -100000; }

    public static void init() {
        ResourceKey<Item> rk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "base_key"));
        KEY = Registry.register(BuiltInRegistries.ITEM, rk, new Item(new Item.Properties().setId(rk).stacksTo(1)));
        // the chest in the Base's stores only opens for the key
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!(world instanceof ServerLevel L) || L.dimension() != ClockDimension.KEY || !L.getBlockState(hit.getBlockPos()).is(Blocks.CHEST) || !base(hit.getBlockPos().getX(), hit.getBlockPos().getZ())) return InteractionResult.PASS;
            if (holds(player)) { net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, player, "base_chest"); return InteractionResult.PASS; }
            if (hand == InteractionHand.MAIN_HAND) {
                player.sendOverlayMessage(Component.translatable("block.backrooms.locker_locked"));
                L.playSound(null, hit.getBlockPos(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1f, 1f);
            }
            return InteractionResult.FAIL;
        });
        // breaking the town where somebody can see it
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (!(world instanceof ServerLevel L) || L.dimension() != ClockDimension.KEY || !(player instanceof ServerPlayer p) || p.isCreative() || TownThirteen.on(L)) return;
            for (ClockManEntity c : TownLives.round(L, p, 18, c -> c.resident >= 0 && c.act != ClockManEntity.SLEEP && c.hasLineOfSight(p))) {
                Person q = TownLives.now == null ? null : TownLives.now.person(c);
                if (c.job().law()) wantPlayer(L, p);
                TownTalk.think(L, p, q, ClockConfig.get().standingRude);
                c.getLookControl().setLookAt(p);
                break;
            }
        });
    }

    /** Helping yourself, with one of them looking. */
    static void took(ServerLevel L, ServerPlayer p) {
        for (ClockManEntity c : TownLives.round(L, p, 12, c -> c.resident >= 0 && c.act != ClockManEntity.SLEEP && c.hasLineOfSight(p))) {
            TownTalk.think(L, p, person(c), ClockConfig.get().standingTheft);
            c.getLookControl().setLookAt(p);
            return;
        }
    }

    static boolean holds(net.minecraft.world.entity.player.Player p) { return p.getMainHandItem().is(KEY) || p.getOffhandItem().is(KEY); }

    /** Inside the Base's fence. */
    public static boolean base(double x, double z) { return TownPlan.hour(x, z) == TownPlan.BASE && TownPlan.enclosed(x, z); }

    public static boolean isWanted(ServerPlayer p) { return of(p).wanted > p.level().getGameTime(); }
    /** Let out of the cell, if they're in one, and nobody's after them any more. */
    public static void free(ServerPlayer p) {
        Of o = of(p);
        o.wanted = 0;
        if (o.release > 0 && p.level() instanceof ServerLevel L && L.dimension() == ClockDimension.KEY) { o.release = 1; held(L, p, o, L.getGameTime()); }
        of.remove(p.getUUID());
    }

    public static boolean isHeld(ServerPlayer p) { return of(p).release > 0; }
    public static void wantPlayer(ServerLevel L, ServerPlayer p) { if (!p.isCreative() && !p.isSpectator()) of(p).wanted = L.getGameTime() + ClockConfig.get().wantedTicks; }
    public static void forgive(ServerPlayer p) { of.remove(p.getUUID()); }
    public static int trespassTicks(ServerPlayer p) { return of(p).trespass; }

    // ------------------------------------------------------------------ hurting them

    static void onHurt(ServerLevel L, ClockManEntity victim, DamageSource src) {
        lastHurt = L.getGameTime();
        if (src.getEntity() instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()) {
            boolean fresh = !isWanted(p);
            wantPlayer(L, p);
            if (fresh || victim.getRandom().nextInt(3) == 0) TownTalk.think(L, p, person(victim), ClockConfig.get().standingHurt);
        }
        victim.life.up();
        victim.panicUntil = L.getGameTime() + 200;
        if (!victim.job().law() && src.getEntity() != null) runFrom(L, victim, src.getEntity().position(), 1.5);
        panicAround(L, victim, 200);
    }

    static void onDeath(ServerLevel L, ClockManEntity victim, DamageSource src) {
        if (src.getEntity() instanceof ServerPlayer p && !p.isCreative()) { wantPlayer(L, p); TownTalk.think(L, p, person(victim), ClockConfig.get().standingKill); }
        panicAround(L, victim, 600);
        if (victim.hasKey && KEY != null) victim.spawnAtLocation(L, new ItemStack(KEY));
    }

    private static Person person(ClockManEntity c) { return TownLives.now == null || TownLives.now.folk == null ? null : TownLives.now.person(c); }

    private static void panicAround(ServerLevel L, ClockManEntity victim, int ticks) {
        for (ClockManEntity o : TownLives.round(L, victim, 24, o -> o != victim && !o.job().law() && !o.hourless())) {
            if (o.act != ClockManEntity.SLEEP) o.life.up();
            o.panicUntil = L.getGameTime() + ticks;
            runFrom(L, o, victim.position(), 1.6);
        }
    }

    /** Panic: for the nearest front door that isn't towards the trouble, or just away. */
    static void runFrom(ServerLevel L, ClockManEntity c, Vec3 threat, double speed) {
        Vec3 away = c.position().subtract(threat).multiply(1, 0, 1);
        if (away.lengthSqr() < .01) away = new Vec3(1, 0, 0);
        Vec3 dir = away.normalize(), t = c.position().add(dir.scale(16));
        double bd = 1e9;
        for (int dx = -48; dx <= 48; dx += 48) for (int dz = -48; dz <= 48; dz += 48) for (Lot h : TownPlan.of(L).lotsIn(c.getBlockX() + dx, c.getBlockZ() + dz)) {
            if (h.type().yard()) continue;
            net.minecraft.core.Direction in = h.front().getOpposite();
            Vec3 door = new Vec3(h.doorX() + .5 + in.getStepX() * 3, h.y(), h.doorZ() + .5 + in.getStepZ() * 3), to = door.subtract(c.position()).multiply(1, 0, 1);
            double d = to.length();
            if (d < 3 || d > 45 || to.normalize().dot(dir) < .1 || d >= bd) continue;
            bd = d;
            t = door;
        }
        c.getNavigation().moveTo(t.x, t.y, t.z, speed);
    }

    // ------------------------------------------------------------------ every tick

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        boolean thirteen = TownThirteen.on(L);
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            Of o = of(p);
            if (o.release > 0) { held(L, p, o, now); continue; }
            if (thirteen) continue;                                                              // nobody is there to mind
            soldiers(L, p, o);
            if (now % 5 != 0) continue;
            homes(L, p, o, now);
            guards(L, p, o, now);
            if (o.wanted > now) police(L, p, o, now);
            else if (o.wanted > 0) { o.wanted = 0; for (ClockManEntity c : TownLives.round(L, p, 90, c -> c.chasing)) c.chasing = false; }
            else night(L, p, o, now);
        }
    }

    // ------------------------------------------------------------------ police

    private static boolean cop(ClockManEntity c) { return c.job() == Occupation.POLICE || c.tunnel && c.job() == Occupation.SECURITY; }

    private static void police(ServerLevel L, ServerPlayer p, Of o, long now) {
        List<ClockManEntity> cops = TownLives.round(L, p, POLICE_HEAR, c -> cop(c) && c.worshipUntil <= now && Math.abs(c.getY() - p.getY()) < 24);
        if (cops.isEmpty() && now % 100 < 5 && p.getY() > TownPlan.Y - 4) { send(L, p); return; }
        Vec3 pos = p.position();
        boolean idle = o.at != null && pos.distanceToSqr(o.at) < 4e-4 && p.isShiftKeyDown();
        o.at = pos;
        o.still = idle ? o.still + 5 : 0;
        for (ClockManEntity c : cops) {
            if (!c.chasing) { c.chasing = true; c.life.up(); }
            double d = c.distanceTo(p);
            if (d > 2.2) { c.getNavigation().moveTo(p, 1.75); c.openDoors(L); continue; }
            c.getNavigation().stop();
            c.getLookControl().setLookAt(p);
            if (o.still >= SURRENDER_TICKS) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.SURRENDERED, p, "");
            if (o.still >= SURRENDER_TICKS || p.hasEffect(MobEffects.SLOWNESS) && p.getEffect(MobEffects.SLOWNESS).getAmplifier() >= 4) { arrest(L, p); return; }
            if (o.cooldown > now) continue;
            o.cooldown = now + TASE_COOLDOWN;
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 4));
            p.hurtServer(L, L.damageSources().mobAttack(c), 3f);
            L.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, .3f, 2f);
        }
    }

    /** Two of the town's own police, come round the corner. */
    private static void send(ServerLevel L, ServerPlayer p) {
        TownLives t = TownLives.now;
        if (t == null || t.folk == null) return;
        int n = 0;
        for (Person q : t.folk.all) {
            if (q == null || !q.job.equals("police") || t.live.containsKey(q.id)) continue;
            BlockPos at = corner(L, t, p, 26, 38);
            if (at == null) return;
            ClockManEntity c = t.put(q, new TownDay.Where(t.where(q).stop(), t.folk.roads.way(at.getX(), at.getZ(), at.getX() + 1, at.getZ()), 0, false, at.getX() + .5, at.getY(), at.getZ() + .5, -1));
            if (c == null) continue;
            c.chasing = true;
            if (++n == 2) return;
        }
    }

    /** A bit of pavement near a player that nobody is looking at. */
    static BlockPos corner(ServerLevel L, TownLives t, ServerPlayer p, int r0, int r1) {
        for (int k = 0; k < 40; k++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = r0 + p.getRandom().nextDouble() * (r1 - r0);
            BlockPos b = BlockPos.containing(p.getX() + Math.sin(a) * r, TownPlan.Y, p.getZ() + Math.cos(a) * r);
            byte g = t.plan.ground(b.getX(), b.getZ());
            if (g != TownPlan.WALK && g != TownPlan.KERB && g != TownPlan.PAVED && g != TownPlan.ROAD || !L.hasChunkAt(b) || !L.getBlockState(b).getCollisionShape(L, b).isEmpty() || t.seen(Vec3.atBottomCenterOf(b).add(0, 1.3, 0), 60)) continue;
            return b;
        }
        return null;
    }

    static List<TownCanvas.Mark> marks(ServerLevel L, Type type, String tag) {
        List<TownCanvas.Mark> l = new ArrayList<>();
        TownLives t = TownLives.must(L);
        for (Lot o : t.plan.lots) if (o.type() == type) for (TownCanvas.Mark m : t.folk.marks.get(o.id())) if (m.tag().equals(tag)) l.add(m);
        return l;
    }

    public static void arrest(ServerLevel L, ServerPlayer p) {
        Of o = of(p);
        o.wanted = 0;
        o.still = 0;
        for (ClockManEntity c : TownLives.round(L, p, 90, c -> c.chasing)) c.chasing = false;
        List<TownCanvas.Mark> cells = marks(L, Type.POLICE, "cell");
        if (cells.isEmpty()) return;
        BlockPos cell = cells.get(p.getRandom().nextInt(cells.size())).at();
        o.release = L.getGameTime() + ClockConfig.get().cellTicks;
        L.getChunk(cell);
        p.teleportTo(cell.getX() + .5, cell.getY(), cell.getZ() + .5);    // [links: stays in the level]
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.ARRESTED, p, "");
        L.playSound(null, cell, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1f, .6f);
    }

    private static void held(ServerLevel L, ServerPlayer p, Of o, long now) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 6, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20, 128, false, false));
        if (now < o.release) return;
        o.release = 0;
        p.removeEffect(MobEffects.SLOWNESS);
        p.removeEffect(MobEffects.JUMP_BOOST);
        for (Lot l : TownPlan.of(L).lots) if (l.type() == Type.POLICE) { p.teleportTo(l.doorX() + .5 + l.front().getStepX() * 3, l.y(), l.doorZ() + .5 + l.front().getStepZ() * 3); return; }    // [links: stays in the level]
    }

    /** After nine, out of doors: they stop you and ask. */
    private static void night(ServerLevel L, ServerPlayer p, Of o, long now) {
        TownLives t = TownLives.now;
        if (t == null || !TownNight.night(t.hour()) || p.getY() < TownPlan.Y - 3 || TownThirteen.near(L)) { o.by = null; return; }
        if (o.by != null && o.by.isAlive()) {
            ClockManEntity c = o.by;
            double d = c.distanceTo(p);
            c.talking = now + 20;
            c.getLookControl().setLookAt(p);
            if (!o.told && d > 3) { c.talking = 0; c.getNavigation().moveTo(p, 1.4); c.chasing = true; }
            else if (!o.told) {
                o.told = true;
                o.asked = now;
                c.chasing = false;
                c.getNavigation().stop();
                Person q = person(c);
                if (q != null) ServerPlayNetworking.send(p, new Talk(c.getId(), c.blockPosition(), 0, q.name() + ", police officer", TownTalk.fill(L, t, p, q, TownData.get(L).view(p.getUUID(), q.id), TownLines.POLICE_NIGHT[p.getRandom().nextInt(TownLines.POLICE_NIGHT.length)]), List.of("home:I'm going home", "lost:I'm lost", "none:That's none of yours")));
            }
            if (o.told && (d > 14 || now - o.asked > 400)) { answer(L, p, "run"); }                 // walked off without a word
            else if (!o.told && now - o.stopped > 300) { c.chasing = false; o.by = null; }
            return;
        }
        if (now - o.stopped < 3600 && o.stopped > 0 || indoors(L, p) != null) return;
        for (ClockManEntity c : TownLives.round(L, p, 16, c -> c.job() == Occupation.POLICE && c.act != ClockManEntity.SLEEP && c.hasLineOfSight(p))) { o.by = c; o.told = false; o.stopped = now; c.life.up(); return; }
    }

    /** What you said to the officer. Home and lost will do; anything else is remembered, and the second time it's the cell. */
    static boolean answer(ServerLevel L, ServerPlayer p, String what) {
        Of o = of(p);
        if (o.by == null) return false;
        ClockManEntity c = o.by;
        o.by = null;
        c.talking = 0;
        c.chasing = false;
        Person q = person(c);
        boolean fine = what.equals("home") || what.equals("lost") && o.refused == 0;
        if (fine) p.sendOverlayMessage(Component.literal(TownLines.POLICE_OK[p.getRandom().nextInt(TownLines.POLICE_OK.length)]));
        else {
            TownTalk.think(L, p, q, ClockConfig.get().standingRude);
            if (++o.refused >= 2) { o.refused = 0; wantPlayer(L, p); L.playSound(null, c.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1f, .5f); }
            else p.sendOverlayMessage(Component.literal("\"I'll remember you.\""));
        }
        return true;
    }

    // ------------------------------------------------------------------ the tunnels' guards

    /** Crouched in a hiding room they lose you after a few seconds. */
    private static void guards(ServerLevel L, ServerPlayer p, Of o, long now) {
        if (p.getY() > TownPlan.Y - 4) { o.hidden = 0; return; }
        List<ClockManEntity> g = TownLives.round(L, p, 40, c -> c.tunnel && c.job() == Occupation.SECURITY);
        if (g.isEmpty()) return;
        boolean close = g.stream().anyMatch(c -> c.distanceTo(p) < 4 && c.hasLineOfSight(p));
        if (p.isShiftKeyDown() && TownWorks.hide(L, p.blockPosition()) && !close) {
            if ((o.hidden += 5) >= 60 && o.wanted > 0) { o.wanted = 0; for (ClockManEntity c : g) c.chasing = false; }
            return;
        }
        o.hidden = 0;
        if (o.wanted <= now) for (ClockManEntity c : g) if (c.distanceTo(p) < 16 && c.hasLineOfSight(p)) { wantPlayer(L, p); return; }
    }

    // ------------------------------------------------------------------ the Base

    private static void soldiers(ServerLevel L, ServerPlayer p, Of o) {
        if (!TownGate.inside(TownPlan.of(L), p.blockPosition()) && (!base(p.getX(), p.getZ()) || p.getY() < TownWorks.TUNNEL - 1)) { o.trespass = 0; return; }
        int t = ++o.trespass;
        if (t != WARN_TICKS && (t <= WARN_TICKS * 2 || t % 20 != 0)) return;
        if (t == WARN_TICKS) { L.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3f, .5f); return; }      // the warning: one low bell
        List<ClockManEntity> guns = TownLives.round(L, p, SOLDIER_RANGE, c -> c.job() == Occupation.SOLDIER && c.act != ClockManEntity.SLEEP && c.hasLineOfSight(p));
        if (guns.isEmpty()) {
            for (ClockManEntity c : TownLives.round(L, p, SOLDIER_RANGE, c -> c.job() == Occupation.SOLDIER)) { c.life.up(); c.chasing = true; c.getNavigation().moveTo(p, 1.6); c.openDoors(L); }
            return;
        }
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "shot_at");
        ClockManEntity s = guns.get(p.getRandom().nextInt(guns.size()));
        s.life.up();
        s.chasing = true;
        s.getNavigation().stop();
        s.getLookControl().setLookAt(p, 90, 90);
        L.playSound(null, s.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, .6f, 2f);
        if (s.getRandom().nextFloat() < ClockConfig.get().soldierMiss) { L.playSound(null, p.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.HOSTILE, 1f, .5f); return; }
        if (p.getHealth() <= ClockConfig.get().soldierDamage + .5f) confiscate(L, p);
        p.hurtServer(L, L.damageSources().mobAttack(s), ClockConfig.get().soldierDamage);
    }

    /** About to die to a soldier: your things go into the locked chest in the stores. */
    private static void confiscate(ServerLevel L, ServerPlayer p) {
        for (TownCanvas.Mark m : marks(L, Type.STORES, "locker")) {
            L.getChunk(m.at());
            if (!(L.getBlockEntity(m.at()) instanceof ChestBlockEntity chest)) continue;
            var inv = p.getInventory();
            int slot = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (st.isEmpty()) continue;
                while (slot < chest.getContainerSize() && !chest.getItem(slot).isEmpty()) slot++;
                if (slot >= chest.getContainerSize()) break;
                chest.setItem(slot, st.copy());
                inv.setItem(i, ItemStack.EMPTY);
            }
            chest.setChanged();
            if (inv.isEmpty()) return;
        }
    }

    // ------------------------------------------------------------------ other people's houses

    /** The building they're inside, or null. */
    static Lot indoors(ServerLevel L, net.minecraft.world.entity.Entity e) {
        for (Lot l : TownPlan.of(L).lotsIn(e.getBlockX(), e.getBlockZ())) if (!l.type().yard() && e.getX() > l.x0() + .8 && e.getX() < l.x1() + .2 && e.getZ() > l.z0() + .8 && e.getZ() < l.z1() + .2 && e.getY() > l.y() - 1.5 && e.getY() < l.y() + 30) return l;
        return null;
    }

    /** By day they ask, and count; by night, or if you won't go, three in four ring the police, one in five fights and one in twenty shoots. */
    private static void homes(ServerLevel L, ServerPlayer p, Of o, long now) {
        Lot l = indoors(L, p);
        TownLives t = TownLives.now;
        if (l == null || t == null || t.folk == null || !TownFolk.home(l.type()) || TownNight.open(l.type(), t.hour()) && !quiet(l.type()) || TownData.get(L).of(p.getUUID()).keys.contains(l.id())) { o.lot = -1; o.inside = 0; o.roll = 0; return; }
        List<ClockManEntity> in = TownLives.round(L, p, 10, c -> c.resident >= 0 && !c.job().law() && c.panicUntil <= now && indoors(L, c) == l && person(c) != null && person(c).home == l && Math.abs(c.getY() - p.getY()) < 3);
        if (l.id() != o.lot) { o.lot = l.id(); o.inside = 0; o.roll = 0; }
        if (in.isEmpty()) return;
        ClockManEntity c = in.get(0);
        boolean late = TownNight.night(t.hour());
        TownData.View v = TownData.get(L).view(p.getUUID(), c.resident);
        if (!late && v.score > 20) return;                                                        // you're always welcome here
        if (o.inside == 0) {
            o.inside = now;
            if (!late) { p.sendSystemMessage(Component.literal(person(c).name() + ": \"" + TownTalk.fill(L, t, p, person(c), v, TownLines.INTRUDER[p.getRandom().nextInt(TownLines.INTRUDER.length)]) + "\"")); c.getLookControl().setLookAt(p); }
        }
        if (!late && now - o.inside < 400) { c.getLookControl().setLookAt(p); return; }
        if (o.roll == 0) {
            int d = c.getRandom().nextInt(100);
            o.roll = d < 75 ? 1 : d < 95 ? 2 : 3;
            c.life.up();
            TownTalk.think(L, p, person(c), ClockConfig.get().standingTheft);
            if (o.roll == 1) { wantPlayer(L, p); L.playSound(null, c.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1f, .5f); }
        }
        c.talking = now + 10;
        c.getLookControl().setLookAt(p, 60, 60);
        double d = c.distanceTo(p);
        if (o.roll == 2) {
            c.talking = 0;
            c.chasing = true;
            if (d > 1.8) c.getNavigation().moveTo(p, 1.3);
            else if (now % 20 == 0) p.hurtServer(L, L.damageSources().mobAttack(c), 2f);
        } else if (o.roll == 3 && now % 30 == 0 && d < 14 && c.hasLineOfSight(p)) {
            L.playSound(null, c.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, .6f, 2f);
            if (c.getRandom().nextFloat() >= .3f) p.hurtServer(L, L.damageSources().mobAttack(c), 4f);
        }
    }

    /** A home with no shop under it. */
    private static boolean quiet(Type t) { return switch (t) { case TERRACE, COTTAGE, HOME, VILLA, CROOKED, CROOKED_LONG, CROOKED_WIDE, LODGE -> true; default -> false; }; }
}
