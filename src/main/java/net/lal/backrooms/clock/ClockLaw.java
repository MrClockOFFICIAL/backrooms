package net.lal.backrooms.clock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The law of the Clockwork Suburbs. Hurting or killing a resident makes the player wanted; police in earshot chase, tase (stun plus a
 * little damage) and arrest them into a holding cell, released after a while with their items. Crouching still near police surrenders.
 * Standing in a military base gets a warning, then soldiers shoot to kill. Residents who see violence panic. Ticks, chimes, no speech.
 * [DEFAULT] numbers for the author to tune.
 */
public final class ClockLaw {
    public static final int WANTED_TICKS = 2400, DETAIN_TICKS = 900, WARN_TICKS = 60, SURRENDER_TICKS = 40, TASE_COOLDOWN = 40;
    public static final double POLICE_HEAR = 40, SOLDIER_RANGE = 48;
    private static final Map<UUID, Long> wanted = new HashMap<>();        // until game time
    private static final Map<UUID, Long> held = new HashMap<>();          // release game time
    private static final Map<UUID, Integer> trespass = new HashMap<>();   // ticks spent in a base
    private static final Map<UUID, Integer> still = new HashMap<>();
    private static final Map<UUID, Vec3> lastPos = new HashMap<>();
    private static final Map<UUID, Long> cooldown = new HashMap<>();

    private ClockLaw() {}

    public static net.minecraft.world.item.Item KEY;

    public static void init() {
        var id = net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "base_key");
        var rk = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id);
        KEY = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, rk, new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().setId(rk).stacksTo(1)));
        // the base locker only opens for the key
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() || !(world instanceof ServerLevel L) || L != ClockDimension.level(L.getServer())) return net.minecraft.world.InteractionResult.PASS;
            if (!SuburbData.get(L).near("milock", hit.getBlockPos(), 1).isEmpty()) {                                // a locked military door or hatch
                var st = L.getBlockState(hit.getBlockPos());
                boolean key = player.getMainHandItem().is(KEY) || player.getOffhandItem().is(KEY);
                if (!key) { player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("block.backrooms.locker_locked")); L.playSound(null, hit.getBlockPos(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1f, 1f); return net.minecraft.world.InteractionResult.FAIL; }
                BlockPos lo = st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? hit.getBlockPos().below() : hit.getBlockPos();
                var ls = L.getBlockState(lo);
                if (ls.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
                    boolean open = !ls.getValue(net.minecraft.world.level.block.DoorBlock.OPEN);
                    L.setBlock(lo, ls.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, open), 10);
                    L.setBlock(lo.above(), L.getBlockState(lo.above()).setValue(net.minecraft.world.level.block.DoorBlock.OPEN, open), 10);
                } else if (ls.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock) L.setBlock(lo, ls.cycle(net.minecraft.world.level.block.TrapDoorBlock.OPEN), 10);
                L.playSound(null, lo, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 1f);
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
            if (!SuburbData.get(L).near("locker", hit.getBlockPos(), 0).isEmpty() && !player.getMainHandItem().is(KEY) && !player.getOffhandItem().is(KEY)) {
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("block.backrooms.locker_locked"));
                L.playSound(null, hit.getBlockPos(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1f, 1f);
                return net.minecraft.world.InteractionResult.FAIL;
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
    }

    public static boolean isWanted(ServerPlayer p) { return wanted.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime(); }
    public static boolean isHeld(ServerPlayer p) { return held.containsKey(p.getUUID()); }
    public static void wantPlayer(ServerLevel L, ServerPlayer p) { wanted.put(p.getUUID(), L.getGameTime() + WANTED_TICKS); }
    public static int trespassTicks(ServerPlayer p) { return trespass.getOrDefault(p.getUUID(), 0); }

    /** A resident was hurt: the attacker is wanted, and everyone who can see it panics. */
    static void onHurt(ServerLevel L, ClockManEntity victim, DamageSource src) {
        if (src.getEntity() instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator()) wantPlayer(L, p);
        panicAround(L, victim, 200);
    }

    static void onDeath(ServerLevel L, ClockManEntity victim, DamageSource src) {
        if (src.getEntity() instanceof ServerPlayer p && !p.isCreative()) wantPlayer(L, p);
        panicAround(L, victim, 600);
        if (victim.hasKey && KEY != null) victim.spawnAtLocation(L, new net.minecraft.world.item.ItemStack(KEY));
    }

    private static void panicAround(ServerLevel L, ClockManEntity victim, int ticks) {
        for (ClockManEntity o : L.getEntitiesOfClass(ClockManEntity.class, victim.getBoundingBox().inflate(24))) {
            if (o == victim || o.job().law()) continue;
            o.panicUntil = L.getGameTime() + ticks;
            runFrom(L, o, victim.position(), 1.3);
        }
    }

    /** Panic: run for the nearest home that is not towards the threat (the front door is opened by the walker), or just away from it. */
    static void runFrom(ServerLevel L, ClockManEntity c, Vec3 threat, double speed) {
        Vec3 away = c.position().subtract(threat).multiply(1, 0, 1);
        if (away.lengthSqr() < 0.01) away = new Vec3(1, 0, 0);
        Vec3 dir = away.normalize();
        SuburbData.Point best = null;
        double bd = Double.MAX_VALUE;
        for (SuburbData.Point h : SuburbData.get(L).near("home", c.blockPosition(), 45)) {
            Vec3 to = Vec3.atBottomCenterOf(h.pos()).subtract(c.position()).multiply(1, 0, 1);
            double d = to.length();
            if (d < 3 || to.normalize().dot(dir) < 0.1) continue;                 // not behind them, not already there
            if (d < bd) { bd = d; best = h; }
        }
        Vec3 t = best != null ? Vec3.atBottomCenterOf(best.pos()) : c.position().add(dir.scale(16));
        c.getNavigation().moveTo(t.x, t.y, t.z, speed);
    }

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            UUID id = p.getUUID();
            Long rel = held.get(id);
            if (rel != null) { tickHeld(L, p, rel, now); continue; }
            soldiers(L, p);
            breakIns(L, p, now);
            tunnelWatch(L, p, now);
            if (now % 5 == 0 && wanted.getOrDefault(id, 0L) > now) police(L, p, now);
            else if (wanted.containsKey(id) && wanted.get(id) <= now) { wanted.remove(id); L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(80)).forEach(c -> c.chasing = false); }
        }
    }

    // ---- the utility tunnels: guards who see you want you, unless you are crouched in a hiding room ----
    private static final Map<UUID, Integer> hidden = new HashMap<>();

    private static boolean inHide(ServerLevel L, ServerPlayer p) {
        return p.isShiftKeyDown() && !SuburbData.get(L).near("hide", p.blockPosition(), 5).isEmpty() && p.getY() < Suburb.GROUND - 4;
    }

    private static void tunnelWatch(ServerLevel L, ServerPlayer p, long now) {
        if (p.getY() > Suburb.GROUND - 4) { hidden.remove(p.getUUID()); return; }
        List<ClockManEntity> guards = L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(40), g -> g.tunnel && g.job() == Occupation.SECURITY && g.isAlive());
        if (guards.isEmpty()) return;
        boolean hide = inHide(L, p);
        boolean closeGuard = false;
        for (ClockManEntity g : guards) if (g.distanceTo(p) < 4 && g.hasLineOfSight(p)) closeGuard = true;
        if (hide && !closeGuard) {                                                                           // out of sight: after a few seconds they lose you
            int h = hidden.merge(p.getUUID(), 1, Integer::sum);
            if (h >= 60 && wanted.containsKey(p.getUUID())) { wanted.remove(p.getUUID()); guards.forEach(g -> g.chasing = false); }
            return;
        }
        hidden.remove(p.getUUID());
        if (!isWanted(p)) for (ClockManEntity g : guards) if (g.worshipUntil <= now && g.distanceTo(p) < 16 && g.hasLineOfSight(p)) { wantPlayer(L, p); break; }
    }

    // ---- police ----
    private static void police(ServerLevel L, ServerPlayer p, long now) {
        UUID id = p.getUUID();
        List<ClockManEntity> cops = L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(POLICE_HEAR), c -> (c.job() == Occupation.POLICE || c.tunnel && c.job() == Occupation.SECURITY) && c.isAlive() && c.worshipUntil <= now);
        // surrender: crouch and stand still while police are near
        Vec3 pos = p.position(), last = lastPos.put(id, pos);
        boolean idle = last != null && pos.distanceToSqr(last) < 0.0004 && p.isShiftKeyDown();
        int st = idle ? still.merge(id, 5, Integer::sum) : 0;
        still.put(id, st);
        for (ClockManEntity c : cops) {
            c.chasing = true;
            double d = c.distanceTo(p);
            if (d > 2.2) { c.getNavigation().moveTo(p, 1.15); continue; }
            c.getNavigation().stop();
            c.getLookControl().setLookAt(p);
            if (st >= SURRENDER_TICKS || p.hasEffect(MobEffects.SLOWNESS) && p.getEffect(MobEffects.SLOWNESS).getAmplifier() >= 4) { arrest(L, p); return; }
            if (cooldown.getOrDefault(id, 0L) <= now) {
                cooldown.put(id, now + TASE_COOLDOWN);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 4));
                p.hurtServer(L, L.damageSources().mobAttack(c), 3f);
                L.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.3f, 2f);
            }
        }
    }

    public static void arrest(ServerLevel L, ServerPlayer p) {
        BlockPos at = p.blockPosition();
        var cells = SuburbData.get(L).near("cell", at, 2000);
        BlockPos cell = cells.isEmpty() ? null : cells.get(0).pos();
        if (cell == null) { var po = SuburbData.get(L).near("police", at, 2000); if (!po.isEmpty()) cell = po.get(0).pos(); }
        wanted.remove(p.getUUID());
        for (ClockManEntity c : L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(80))) c.chasing = false;
        if (cell == null) return;
        held.put(p.getUUID(), L.getGameTime() + DETAIN_TICKS);
        p.teleportTo(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
        L.playSound(null, cell, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.6f);
    }

    private static void tickHeld(ServerLevel L, ServerPlayer p, long rel, long now) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 6, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20, 128, false, false));
        if (now < rel) return;
        held.remove(p.getUUID());
        p.removeEffect(MobEffects.SLOWNESS);
        p.removeEffect(MobEffects.JUMP_BOOST);
        var po = SuburbData.get(L).near("police", p.blockPosition(), 2000);
        if (!po.isEmpty()) { BlockPos d = po.get(0).pos(); p.teleportTo(d.getX() + 0.5, d.getY(), d.getZ() + 0.5 - 4); }
    }

    // ---- soldiers ----
    private static void soldiers(ServerLevel L, ServerPlayer p) {
        UUID id = p.getUUID();
        int ci = Suburb.cellOf(p.getX()), cj = Suburb.cellOf(p.getZ());
        boolean inBase = Math.abs(ci) <= Suburb.RADIUS && Math.abs(cj) <= Suburb.RADIUS && Suburb.kind(L.getSeed(), ci, cj) == 4;
        if (!inBase) { trespass.remove(id); return; }
        int t = trespass.merge(id, 1, Integer::sum);
        List<ClockManEntity> guns = L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(SOLDIER_RANGE), c -> c.job() == Occupation.SOLDIER && c.isAlive() && c.worshipUntil <= L.getGameTime() && c.hasLineOfSight(p));
        if (guns.isEmpty()) return;
        if (t == WARN_TICKS) L.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2f, 0.5f);       // the warning: a low bell
        if (t > WARN_TICKS * 2 && t % 20 == 0) {
            ClockManEntity s = guns.get(0);
            s.getLookControl().setLookAt(p);
            L.playSound(null, s.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6f, 2f);
            if (s.getRandom().nextFloat() < 0.3f) { L.playSound(null, p.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.HOSTILE, 1f, 0.5f); return; }   // a miss [DEFAULT 30%]
            if (p.getHealth() <= 4.5f) confiscate(L, p);
            p.hurtServer(L, L.damageSources().mobAttack(s), 4f);                                      // 2 hearts per bullet that hits [ANSWER 9 Dec]
        }
    }

    /** About to die to a soldier: the items go to the base locker (a chest). */
    private static void confiscate(ServerLevel L, ServerPlayer p) {
        var lk = SuburbData.get(L).near("locker", p.blockPosition(), 200);
        if (lk.isEmpty()) return;
        if (!(L.getBlockEntity(lk.get(0).pos()) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest)) return;
        var inv = p.getInventory();
        int slot = 0;
        for (int i = 0; i < inv.getContainerSize() && slot < chest.getContainerSize(); i++) {
            var st = inv.getItem(i);
            if (st.isEmpty()) continue;
            chest.setItem(slot++, st.copy());
            inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
        }
        chest.setChanged();
    }

    // ---- break-ins: a stranger inside a resident's home. 75% police, 20% fight back, 5% shoot [ANSWER 9 Dec] ----
    private static final Map<UUID, Integer> roll = new HashMap<>();      // resident -> 1 police, 2 fight, 3 shoot

    private static void breakIns(ServerLevel L, ServerPlayer p, long now) {
        for (ClockManEntity c : L.getEntitiesOfClass(ClockManEntity.class, p.getBoundingBox().inflate(10, 4, 10), c -> c.home != null && !c.job().law() && c.isAlive())) {
            Boolean in = SuburbData.get(L).insideHouse(p.blockPosition(), 30);
            boolean near = in != null ? in && Math.abs(c.home.getX() - p.getX()) <= 16 && Math.abs(c.home.getZ() - p.getZ()) <= 16
                : Math.abs(c.home.getX() - p.getX()) <= 5 && Math.abs(c.home.getZ() - p.getZ()) <= 5 && p.getY() >= c.home.getY() - 1 && p.getY() <= c.home.getY() + 8;   // old worlds: no house boxes
            if (!near) { roll.remove(c.getUUID()); continue; }
            if (c.panicUntil > now) continue;
            Integer r = roll.get(c.getUUID());
            if (r == null) {
                int d = c.getRandom().nextInt(100);
                r = d < 75 ? 1 : d < 95 ? 2 : 3;
                roll.put(c.getUUID(), r);
                if (r == 1) { wantPlayer(L, p); L.playSound(null, c.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1f, 0.5f); }
            }
            if (r == 1) { c.getNavigation().stop(); continue; }
            c.getLookControl().setLookAt(p);
            double d = c.distanceTo(p);
            if (r == 2) {
                if (d > 1.8) c.getNavigation().moveTo(p, 1.1);
                else if (now % 20 == 0) p.hurtServer(L, L.damageSources().mobAttack(c), 2f);
            } else if (now % 30 == 0 && d < 14 && c.hasLineOfSight(p)) {
                L.playSound(null, c.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6f, 2f);
                if (c.getRandom().nextFloat() >= 0.3f) p.hurtServer(L, L.damageSources().mobAttack(c), 4f);
            }
        }
    }
}
