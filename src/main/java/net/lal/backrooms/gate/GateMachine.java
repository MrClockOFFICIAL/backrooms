package net.lal.backrooms.gate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.cassette.TapeDrive;
import net.lal.backrooms.gate.GateBlocks.Kind;
import net.lal.backrooms.gate.GateBlocks.Piece;
import net.lal.backrooms.gate.GateBlocks.Signal;
import net.lal.backrooms.gate.GateBlocks.TankEntity;
import net.lal.backrooms.gate.GateSim.Phase;
import net.lal.backrooms.rdd.RddController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The computer, and through it the machine. The server runs {@link GateSim} once a second; the picture, the teleport and whatever comes
 * out all ask it the same question ({@link GateSim#hole}), so the ring can't look open when it isn't.
 */
public class GateMachine extends BlockEntity {
    public final GateSim sim = new GateSim();
    public GateFrame frame = new GateFrame();
    public String dest = "level0";
    ResourceKey<Level> farDim;
    BlockPos far;
    final Map<UUID, Long> cool = new HashMap<>();
    /** This hole goes nowhere it was pointed (the author's old rule: 1 in 20 on the first tier, 1 in 100 on the second), and there's no way back through it. */
    boolean misfire;
    private final TapeDrive drive = new TapeDrive(this, this::setChanged, s -> log("tape", s));
    private final List<String> log = new ArrayList<>();
    private final Set<UUID> watching = new HashSet<>(), out = new HashSet<>();
    private int next = 30;
    private boolean forced;
    private String shown = "";
    public static int bursts;
    /** On the client: how far round the ring's collar is, how fast it's going, and when that was worked out. */
    public double turned, rate, looked;

    public GateMachine(BlockPos p, BlockState s) { super(GateBlocks.MACHINE, p, s); }

    public TapeDrive drive() { return drive; }

    public int screen() { return getBlockState().getBlock() instanceof Piece p ? p.tier : 1; }

    // ---------------------------------------------------------------- running

    static void tick(Level l, BlockPos pos, BlockState st, GateMachine m) {
        if (!(l instanceof ServerLevel L)) return;
        long now = L.getGameTime() + (pos.asLong() & 15);
        m.drive.tick(L);
        if (m.sim.hole()) m.walkIn(L);
        if (now % 20 == 0) m.second(L);
        if (now % 5 == 0 && !m.watching.isEmpty()) m.tell(L);
        if (m.sim.live() || m.sim.phase == Phase.ALARM || m.sim.wild) m.show(L, now);
    }

    private void second(ServerLevel L) {
        Phase was = sim.phase;
        boolean hole = sim.hole(), wild = sim.wild;
        frame = GateFrame.look(L, worldPosition);
        for (BlockPos p : new BlockPos[]{frame.pump, frame.generator}) if (p != null) GateBlocks.Tank.grow(L, p);
        if (sim.towers != frame.steadied) log(frame.steadied ? "towers" : "no_towers");
        sim.towers = frame.steadied;
        if (!frame.ready() && (sim.live() || sim.phase == Phase.PRIMING)) {          // somebody took a piece out of it
            log("broken");
            sim.off();
        }
        boolean running = sim.live() || sim.phase == Phase.PRIMING;
        boolean fuel = running && tank(L, frame.generator) instanceof TankEntity g && g.draw(), water = running && tank(L, frame.pump) instanceof TankEntity w && w.draw();
        boolean burst = sim.second(new Dice(L.getRandom()), fuel, water);
        if (running && !fuel && L.getGameTime() % 200 < 20) log("no_fuel");
        if (running && !water && L.getGameTime() % 200 < 20) log("no_water");
        if (burst) burst(L);
        if (sim.phase != was) {
            log("phase." + sim.phase.name().toLowerCase(java.util.Locale.ROOT));
            Vec3 c = middle();
            if (sim.phase == Phase.OPEN) {
                L.playSound(null, BlockPos.containing(c), GateSounds.OPEN, SoundSource.BLOCKS, 2, 1);
                misfire = dest.equals("level0") && L.getRandom().nextInt(100) < GateConfig.get().misfirePercent[sim.tier - 1];
                net.lal.backrooms.momo.phone.PhoneRules.rddOpened(L.getServer());                  // from now on she can be texted in the overworld too (never resets)
                for (ServerPlayer p : L.players()) if (p.blockPosition().closerThan(worldPosition, 48)) net.lal.backrooms.momo.mind.Bonds.event(p, "opened_rdd");
            }
        }
        if (hole && !sim.hole()) shut(L, wild);
        if (sim.hole()) GateTravel.OPEN.add(this);
        boolean keep = sim.phase == Phase.OPEN || sim.phase == Phase.CLOSING || sim.phase == Phase.ALARM;      // it runs on with nobody near, so that its timer (or its failure) happens
        if (keep != forced) L.setChunkForced(worldPosition.getX() >> 4, worldPosition.getZ() >> 4, forced = keep);
        if (sim.wild && sim.phase != Phase.ALARM) creatures(L);
        dress(L);
        setChanged();
        String k = sim.phase + "|" + sim.wild + "|" + frame.origin + "|" + frame.whole + "|" + frame.burnt.size() + "|" + (int) (sim.strain / 10) + "|" + frame.towers;
        if (sim.live()) for (double a : sim.at) k += "|" + (int) (a / 4);                // (the ring's own dials)
        if (!k.equals(shown)) {
            shown = k;
            L.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static TankEntity tank(ServerLevel L, BlockPos p) { return p != null && L.getBlockEntity(p) instanceof TankEntity t ? t : null; }

    /** The ring drawn whole, the lights, the pump and the generator going: all follow what the machine is doing. */
    private void dress(ServerLevel L) {
        for (BlockPos p : frame.ring) {
            BlockState s = L.getBlockState(p);
            if (s.hasProperty(GateBlocks.FORMED) && s.getValue(GateBlocks.FORMED) != frame.whole) L.setBlock(p, s.setValue(GateBlocks.FORMED, frame.whole), 2);
        }
        Signal g = signal();
        for (BlockPos p : frame.lamps) if (L.getBlockState(p).getValue(GateBlocks.SIGNAL) != g) L.setBlock(p, L.getBlockState(p).setValue(GateBlocks.SIGNAL, g), 3);
        boolean on = sim.live() || sim.phase == Phase.PRIMING;
        for (BlockPos p : new BlockPos[]{frame.pump, frame.generator}) if (p != null) {
            BlockState s = L.getBlockState(p);
            boolean v = on && tank(L, p) instanceof TankEntity t && t.left > 0;
            if (s.hasProperty(GateBlocks.ON) && s.getValue(GateBlocks.ON) != v) L.setBlock(p, s.setValue(GateBlocks.ON, v), 3);
            if (tank(L, p) instanceof TankEntity t) t.tell(on ? (int) sim.at[p.equals(frame.pump) ? GateSim.COOLING : GateSim.POWER] : 0);
        }
        for (BlockPos p : frame.towers) for (int k = 3; k >= 0; k--) {
            BlockState s = L.getBlockState(p.above(k));
            if (s.hasProperty(GateBlocks.PART) && s.getValue(GateBlocks.ON) != on) L.setBlock(p.above(k), s.setValue(GateBlocks.ON, on), 2);
        }
    }

    public Signal signal() {
        if (sim.wild || sim.phase == Phase.ALARM || sim.strain >= GateSim.RED) return Signal.RED;
        if (sim.phase == Phase.OFF) return Signal.OFF;
        return sim.strain >= GateSim.AMBER ? Signal.AMBER : Signal.GREEN;
    }

    Vec3 middle() { return Vec3.atCenterOf(frame.origin == null ? worldPosition : frame.at(4, 4)); }

    /** What you see and hear while it runs. */
    private void show(ServerLevel L, long now) {
        if (frame.origin == null) return;
        RandomSource r = L.getRandom();
        Vec3 c = middle();
        boolean x = frame.axis == Direction.Axis.X;
        if (sim.hole() && now % 2 == 0) {                                         // dust off the floor and out of the air, in towards the black
            double a = r.nextDouble() * 6.283, d = 3 + r.nextDouble() * 4, off = (r.nextBoolean() ? 1 : -1) * (1 + r.nextDouble() * 4);
            double dx = Math.cos(a) * d, dy = Math.sin(a) * d * .7;
            Vec3 p = c.add(x ? dx : off, dy, x ? off : dx);
            Vec3 v = c.subtract(p).scale(.09);
            L.sendParticles(r.nextInt(3) == 0 ? ParticleTypes.ASH : ParticleTypes.WHITE_ASH, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1);
            L.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1);
        }
        if (now % 40 == 0 && sim.phase != Phase.WILD) L.playSound(null, BlockPos.containing(c), GateSounds.HUM[sim.tier - 1], SoundSource.BLOCKS, 1, 1 + (float) sim.strain / 400);
        if (now % 45 == 0 && sim.hole()) L.playSound(null, BlockPos.containing(c), GateSounds.HOLE, SoundSource.BLOCKS, 1.4f, 1);
        if (sim.strain >= GateSim.AMBER && r.nextInt(sim.strain >= GateSim.RED ? 3 : 10) == 0 && !frame.ring.isEmpty()) {
            BlockPos q = frame.ring.get(r.nextInt(frame.ring.size()));
            L.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.getX() + .5, q.getY() + .5, q.getZ() + .5, 5, .5, .5, .5, .1);
            if (r.nextInt(3) == 0) L.playSound(null, q, GateSounds.SPARK, SoundSource.BLOCKS, .8f, .9f + r.nextFloat() * .3f);
        }
        if (sim.phase == Phase.ALARM ? now % 20 == 0 : sim.strain >= GateSim.RED && now % 60 == 0) L.playSound(null, worldPosition, GateSounds.ALARM, SoundSource.BLOCKS, sim.phase == Phase.ALARM ? 2 : 1, sim.phase == Phase.ALARM ? 1.15f : .85f);
    }

    // ---------------------------------------------------------------- through it

    private void walkIn(ServerLevel L) {
        if (frame.origin == null) return;
        AABB all = new AABB(frame.at(0, 0)).minmax(new AABB(frame.at(8, 8)));
        for (ServerPlayer p : List.copyOf(L.players())) {
            if (p.isSpectator() || !p.isAlive() || !p.getBoundingBox().intersects(all) || cool.getOrDefault(p.getUUID(), 0L) > L.getGameTime()) continue;
            for (BlockPos q : frame.opening()) if (p.getBoundingBox().intersects(new AABB(q))) {
                cool.put(p.getUUID(), L.getGameTime() + 40);
                GateTravel.through(this, p);
                break;
            }
        }
    }

    void farEnd(ServerLevel to, BlockPos at) {
        farDim = to.dimension();
        far = at.immutable();
        if (!misfire && to.getBlockState(at).isAir()) to.setBlock(at, GateBlocks.FAR.defaultBlockState(), 3);
        GateTravel.OPEN.add(this);
        setChanged();
    }

    private void shut(ServerLevel L, boolean seal) {
        L.playSound(null, BlockPos.containing(middle()), seal ? GateSounds.SEAL : GateSounds.CLOSE, SoundSource.BLOCKS, 2, 1);
        dropFar(L);
    }

    private void dropFar(ServerLevel L) {
        ServerLevel to = farDim == null ? null : L.getServer().getLevel(farDim);
        if (to != null) {
            to.getChunk(far);
            if (to.getBlockState(far).is(GateBlocks.FAR)) to.removeBlock(far, false);
            to.playSound(null, far, GateSounds.CLOSE, SoundSource.BLOCKS, 1, 1);
        }
        farDim = null;
        far = null;
    }

    // ---------------------------------------------------------------- going wrong

    private void burst(ServerLevel L) {
        bursts++;
        GateConfig c = GateConfig.get();
        RandomSource r = L.getRandom();
        Vec3 m = middle();
        BlockPos at = BlockPos.containing(m);
        L.playSound(null, at, GateSounds.BURST, SoundSource.BLOCKS, 3, 1);
        L.sendParticles(ParticleTypes.EXPLOSION_EMITTER, m.x, m.y, m.z, 3, 2, 2, 2, 0);
        for (LivingEntity e : L.getEntitiesOfClass(LivingEntity.class, new AABB(m, m).inflate(c.burstRadius + 2))) {
            double d = Math.sqrt(e.distanceToSqr(m));
            if (d > c.burstRadius + 2 || e instanceof ServerPlayer p && (p.isCreative() || p.isSpectator())) continue;
            e.hurtServer(L, L.damageSources().explosion(null, null), (float) (18 * (1 - d / (c.burstRadius + 4))));
            Vec3 v = e.position().subtract(m).normalize().scale(1.2);
            e.push(v.x, .5, v.z);
        }
        if (c.burstBreaksBlocks) for (BlockPos q : BlockPos.betweenClosed(at.offset(-c.burstRadius, -c.burstRadius, -c.burstRadius), at.offset(c.burstRadius, c.burstRadius, c.burstRadius))) {
            BlockState s = L.getBlockState(q);
            double d = Math.sqrt(q.distToCenterSqr(m));
            if (d > c.burstRadius || s.isAir() || s.getBlock() instanceof Piece || s.hasBlockEntity() || s.getDestroySpeed(L, q) < 0 || s.getBlock().getExplosionResistance() > 100) continue;
            if (r.nextDouble() < .95 * (1 - d / (c.burstRadius + 3)) / (1 + s.getBlock().getExplosionResistance() / 14)) L.destroyBlock(q, r.nextInt(2) == 0);
        }
        List<BlockPos> hurt = new ArrayList<>(List.of(frame.at(4, 8)));
        int[][] k = net.lal.backrooms.gate.GateRingShape.COILS;
        int a = r.nextInt(4);
        hurt.add(frame.at(k[a][0], k[a][1]));
        if (r.nextBoolean()) hurt.add(frame.at(k[(a + 2) % 4][0], k[(a + 2) % 4][1]));
        for (BlockPos q : hurt) { BlockState s = L.getBlockState(q); if (s.hasProperty(GateBlocks.BURNT)) L.setBlock(q, s.setValue(GateBlocks.BURNT, true), 3); }
        frame = GateFrame.look(L, worldPosition);
        next = 12 + r.nextInt(15);
        log("burst");
    }

    /** What lives where it leads comes looking [ANSWER 30 Dec]. */
    private void creatures(ServerLevel L) {
        GateConfig c = GateConfig.get();
        Vec3 m = middle();
        if (L.getNearestPlayer(m.x, m.y, m.z, 64, e -> !e.isSpectator()) == null || --next > 0) return;
        next = c.creatureEveryMin + L.getRandom().nextInt(Math.max(1, c.creatureEveryMax - c.creatureEveryMin + 1));
        out.removeIf(id -> { Entity e = L.getEntity(id); return e == null || !e.isAlive(); });
        if (out.size() >= c.creaturesAtOnce) return;
        spawn(L, what(L.getRandom(), dest, c.momoOneIn));
    }

    static EntityType<?> what(RandomSource r, String dest, int momo) {
        if (momo > 0 && r.nextInt(momo) == 0) return net.lal.backrooms.momo.MomoEntities.MOMO;
        return switch (dest) {
            case "level_fun" -> net.lal.backrooms.fun.FunDirector.PARTYGOER;
            case "parking_lot", "deep_pools" -> net.lal.backrooms.level1.Level1Entities.SMILER;
            default -> r.nextInt(3) == 0 ? net.lal.backrooms.level1.Level1Entities.SMILER : net.lal.backrooms.bacteria.BacteriaEntities.BACTERIA;
        };
    }

    public Entity spawn(ServerLevel L, EntityType<?> t) {
        BlockPos mid = frame.at(4, 1);
        Direction n = frame.axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        if (L.getRandom().nextBoolean()) n = n.getOpposite();
        Entity e = t.create(L, EntitySpawnReason.EVENT);
        if (e == null) return null;
        for (int d = 1; d <= 3; d++) for (Direction s : new Direction[]{n, n.getOpposite()}) {
            BlockPos q = mid.relative(s, d);
            e.snapTo(q.getX() + .5, q.getY(), q.getZ() + .5, s.toYRot(), 0);
            if (!L.noCollision(e)) continue;
            L.addFreshEntity(e);
            out.add(e.getUUID());
            L.playSound(null, mid, GateSounds.OUT, SoundSource.HOSTILE, 1.5f, 1);
            log("something");
            return e;
        }
        return null;
    }

    public BlockPos far() { return far; }
    public ResourceKey<Level> farDim() { return farDim; }
    /** How many that came out are still about, and what the last one looked at was. */
    public int loose() { return out.size(); }
    public String cameOut(ServerLevel L) { for (UUID id : out) if (L.getEntity(id) instanceof Entity e) return e.getType().toShortString(); return ""; }

    // ---------------------------------------------------------------- the computer

    void show(ServerPlayer p) {
        if (watching.isEmpty()) level.playSound(null, worldPosition, GateSounds.BOOT[screen() - 1], SoundSource.BLOCKS, .7f, 1);
        frame = GateFrame.look(level, worldPosition);
        watching.add(p.getUUID());
        ServerPlayNetworking.send(p, new GateNet.Status(status(p, true)));
    }

    private void tell(ServerLevel L) {
        watching.removeIf(id -> {
            ServerPlayer p = L.getServer().getPlayerList().getPlayer(id);
            if (p == null || p.level() != L || p.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 100) return true;
            ServerPlayNetworking.send(p, new GateNet.Status(status(p, false)));
            return false;
        });
    }

    public void command(ServerPlayer p, String what, int v) {
        ServerLevel L = (ServerLevel) level;
        frame = GateFrame.look(L, worldPosition);
        switch (what) {
            case "closed" -> { watching.remove(p.getUUID()); return; }
            case "dest" -> {
                List<String> l = GateTravel.listed(p, tier());
                if (v >= 0 && v < l.size() && (sim.phase == Phase.OFF || sim.phase == Phase.RUNNING) && !sim.wild) dest = l.get(v);
            }
            case "timer" -> { int[] t = GateSim.TIMERS[tier() - 1]; if (v >= 0 && v < t.length) sim.timer = t[v]; }
            case "start" -> {
                if (!GateTravel.allowedIn(L)) log("not_here");
                else if (!frame.ready()) log("not_ready");
                else if (tank(L, frame.generator).left <= 0) log("no_fuel");
                else if (tank(L, frame.pump).left <= 0) log("no_water");
                else {
                    if (!sim.wild && !GateTravel.listed(p, tier()).contains(dest)) dest = GateTravel.listed(p, tier()).getFirst();
                    boolean ok = false;
                    for (int t : GateSim.TIMERS[frame.tier - 1]) ok |= t == sim.timer;
                    if (!ok) sim.timer = GateSim.TIMERS[frame.tier - 1][0];
                    if (sim.start(frame.tier, new Dice(L.getRandom()))) { log("start"); L.playSound(null, worldPosition, GateSounds.START, SoundSource.BLOCKS, 1, 1); }
                }
            }
            case "push" -> sim.push(v >> 1, (v & 1) == 1 ? 1 : -1);
            case "open" -> { if (sim.open()) log("opening"); }
            case "close" -> { if (sim.close()) log("closing"); }
            case "off" -> sim.off();
            case "desk" -> { watching.remove(p.getUUID()); RddController.Desk.open(p, worldPosition); return; }
            default -> { return; }
        }
        setChanged();
        if (watching.contains(p.getUUID())) ServerPlayNetworking.send(p, new GateNet.Status(status(p, false)));
    }

    public int tier() { return frame.whole ? frame.tier : screen(); }

    void log(String k, String... a) {
        log.addFirst(k + (a.length > 0 ? "|" + a[0] : ""));
        while (log.size() > 14) log.removeLast();
    }

    public CompoundTag status(ServerPlayer p, boolean open) {
        CompoundTag t = new CompoundTag();
        t.putLong("pos", worldPosition.asLong());
        t.putBoolean("open", open);
        t.putInt("screen", screen());
        t.putInt("tier", tier());
        t.putString("phase", sim.phase.name());
        t.putBoolean("wild", sim.wild);
        t.putInt("strain", (int) sim.strain);
        t.putInt("held", sim.held);
        t.putInt("needed", sim.needed());
        t.putDouble("half", GateSim.HALF[tier() - 1]);
        for (int n = 0; n < GateSim.NEEDLES; n++) {
            t.putDouble("at" + n, sim.at[n]);
            t.putDouble("band" + n, sim.band[n]);
        }
        t.putInt("timer", sim.timer);
        t.putInt("left", sim.phase == Phase.OPEN && sim.timer > 0 ? Math.max(0, sim.timer - sim.openFor) : -1);
        TankEntity g = tank((ServerLevel) level, frame.generator), w = tank((ServerLevel) level, frame.pump);
        t.putInt("fuel", g == null ? -1 : g.left);
        t.putInt("water", w == null ? -1 : w.left);
        t.putBoolean("ready", frame.ready());
        t.putBoolean("allowed", GateTravel.allowedIn(level));
        t.putString("dest", dest);
        t.putBoolean("tape", !drive.cassette().isEmpty());
        ListTag d = new ListTag();
        for (String s : GateTravel.listed(p, tier())) d.add(StringTag.valueOf(s));
        t.put("dests", d);
        ListTag pr = new ListTag();
        for (Component c : frame.problems) if (pr.size() < 8) pr.add(StringTag.valueOf(c.getString()));
        t.put("problems", pr);
        ListTag lg = new ListTag();
        for (String s : log) lg.add(StringTag.valueOf(s));
        t.put("log", lg);
        t.putInt("research", GateTravel.research(p));
        t.putInt("research2", GateConfig.get().research[0]);
        t.putInt("research3", GateConfig.get().research[1]);
        net.lal.backrooms.momo.mind.Director.decorateSnapshot(p, t);                  // what this player's screen shows that isn't so: only ever words in the log
        for (String wrong : new String[]{t.getStringOr("dest", dest).equals(dest) ? "" : "SYS: far end reads " + t.getStringOr("dest", ""), t.getStringOr("presence", "")}) if (!wrong.isEmpty()) {
            ListTag l = t.getListOrEmpty("log").copy();
            l.addFirst(StringTag.valueOf(wrong));
            t.put("log", l);
        }
        t.putString("dest", dest);
        return t;
    }

    // ---------------------------------------------------------------- kept

    @Override
    public void preRemoveSideEffects(BlockPos p, BlockState s) {
        super.preRemoveSideEffects(p, s);
        drive.drop(p);
        if (!(level instanceof ServerLevel L)) return;
        if (forced) L.setChunkForced(p.getX() >> 4, p.getZ() >> 4, false);
        sim.wild = false;
        sim.phase = Phase.OFF;
        dropFar(L);
        for (BlockPos q : frame.ring) { BlockState b = L.getBlockState(q); if (b.hasProperty(GateBlocks.FORMED)) L.setBlock(q, b.setValue(GateBlocks.FORMED, false), 2); }
        for (BlockPos q : frame.towers) for (int k = 0; k < 4; k++) { BlockState b = L.getBlockState(q.above(k)); if (b.hasProperty(GateBlocks.PART)) L.setBlock(q.above(k), b.setValue(GateBlocks.ON, false), 2); }
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putString("phase", sim.phase.name());
        o.putBoolean("wild", sim.wild);
        o.putBoolean("steadied", sim.towers);
        o.putDouble("strain", sim.strain);
        o.putInt("held", sim.held);
        o.putInt("tier", sim.tier);
        o.putInt("timer", sim.timer);
        o.putInt("openFor", sim.openFor);
        for (int n = 0; n < GateSim.NEEDLES; n++) { o.putDouble("at" + n, sim.at[n]); o.putDouble("band" + n, sim.band[n]); }
        o.putString("dest", dest);
        o.putBoolean("forced", forced);
        o.putBoolean("misfire", misfire);
        drive.save(o);
        if (farDim != null) { o.putString("farDim", farDim.identifier().toString()); o.putLong("far", far.asLong()); }
        if (frame.origin != null) { o.putLong("origin", frame.origin.asLong()); o.putBoolean("x", frame.axis == Direction.Axis.X); o.putBoolean("whole", frame.whole); o.putInt("look", frame.tier); }
        o.store("towers", BlockPos.CODEC.listOf(), List.copyOf(frame.towers));
        o.store("log", Codec.STRING.listOf(), List.copyOf(log));
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        try { sim.phase = Phase.valueOf(i.getStringOr("phase", "OFF")); } catch (IllegalArgumentException e) { sim.phase = Phase.OFF; }
        sim.wild = i.getBooleanOr("wild", false);
        sim.towers = i.getBooleanOr("steadied", false);
        sim.strain = i.getDoubleOr("strain", 0);
        sim.held = i.getIntOr("held", 0);
        sim.tier = Math.clamp(i.getIntOr("tier", 1), 1, 3);
        sim.timer = i.getIntOr("timer", 15);
        sim.openFor = i.getIntOr("openFor", 0);
        for (int n = 0; n < GateSim.NEEDLES; n++) { sim.at[n] = i.getDoubleOr("at" + n, 0); sim.band[n] = i.getDoubleOr("band" + n, 50); }
        dest = i.getStringOr("dest", "level0");
        forced = i.getBooleanOr("forced", false);
        misfire = i.getBooleanOr("misfire", false);
        drive.load(i);
        String fd = i.getStringOr("farDim", "");
        farDim = fd.isEmpty() ? null : ResourceKey.create(Registries.DIMENSION, Identifier.parse(fd));
        far = fd.isEmpty() ? null : BlockPos.of(i.getLongOr("far", 0));
        long o = i.getLongOr("origin", Long.MIN_VALUE);
        frame = new GateFrame();
        i.read("towers", BlockPos.CODEC.listOf()).ifPresent(frame.towers::addAll);
        if (o != Long.MIN_VALUE) {
            frame.origin = BlockPos.of(o);
            frame.axis = i.getBooleanOr("x", true) ? Direction.Axis.X : Direction.Axis.Z;
            frame.whole = i.getBooleanOr("whole", false);
            frame.tier = Math.clamp(i.getIntOr("look", 1), 1, 3);
        }
        log.clear();
        log.addAll(i.read("log", Codec.STRING.listOf()).orElse(List.of()));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }

    /** The world's own dice, in the shape {@link GateSim} throws. */
    private record Dice(RandomSource r) implements java.util.random.RandomGenerator {
        @Override
        public long nextLong() { return r.nextLong(); }
    }
}
