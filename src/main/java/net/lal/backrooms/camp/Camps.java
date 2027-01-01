package net.lal.backrooms.camp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.camp.CampBlocks.Mat;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;

/**
 * The camps: what their things do (tripwires, the sleeping bag, warmth by a stove or a candle), and building
 * them. Somebody camped here, once, a long time ago or not; a camp is very rare, in Level 0, the Parking Lot
 * and the Fisher Mill: one big A-frame tent like a scout's, of grey cloth on lashed poles; or two little
 * tents with a stove between; or a shack knocked together from plywood, scrap and pallets under a tarp; or,
 * where there's no room, a tarp lean-to against a wall. Inside: sleeping bags, a stash, lights. Round it:
 * tripwires, some with cans on, and things left lying about.
 */
public final class Camps {
    private Camps() {}

    // ------------------------------------------------------------------ rope and lights, wall to wall

    /** Pulls a rope (or a string of lights) from start across the way it faces, to the first solid thing. Returns its length, 0 if nothing in reach. */
    public static int stretch(ServerLevel level, BlockPos start, Direction dir, boolean lights) {
        List<BlockPos> run = new ArrayList<>();
        BlockPos p = start;
        for (int i = 0; i < CampItems.REACH; i++, p = p.relative(dir)) {
            BlockState s = level.getBlockState(p);
            if (s.isAir()) {
                run.add(p);
                continue;
            }
            if (run.isEmpty() || !CampItems.sturdy(level, p, dir.getOpposite())) return 0;
            BlockState line = (lights ? CampGear.FAIRY_LIGHTS : CampGear.TRIPWIRE).defaultBlockState().setValue(CampGear.Line.AXIS, dir.getAxis());
            for (BlockPos q : run) level.setBlock(q, line, Block.UPDATE_ALL);
            return run.size();
        }
        return 0;
    }

    /** Hangs rope straight down from start to the floor. Returns its length. */
    public static int hangRope(ServerLevel level, BlockPos start) {
        int n = 0;
        for (BlockPos p = start; n < 32 && level.getBlockState(p).isAir(); p = p.below(), n++)
            level.setBlock(p, CampGear.HANGING_ROPE.defaultBlockState(), Block.UPDATE_ALL);
        return n;
    }

    // ------------------------------------------------------------------ tripwires and nails

    private static final Map<Integer, Long> LAST_TRIP = new HashMap<>();
    /** Test hook: the last thing that tripped a wire, and whether the wire had cans on. */
    public static String lastTripped;
    public static boolean lastRattled;

    public static void tripped(ServerLevel level, BlockPos pos, BlockState state, LivingEntity e) {
        if (e instanceof Player p && (p.isShiftKeyDown() || p.isSpectator() || p.isCreative())) return;
        long now = level.getGameTime();
        Long last = LAST_TRIP.get(e.getId());
        if (last != null && now - last < 40) return;
        LAST_TRIP.put(e.getId(), now);
        boolean cans = false;
        Direction.Axis ax = state.getValue(CampGear.Line.AXIS);
        for (Direction d : new Direction[]{Direction.fromAxisAndDirection(ax, Direction.AxisDirection.POSITIVE), Direction.fromAxisAndDirection(ax, Direction.AxisDirection.NEGATIVE)}) {
            BlockPos q = pos;
            for (int i = 0; i <= CampItems.REACH && !cans; i++, q = q.relative(d)) {
                BlockState s = level.getBlockState(q);
                if (!s.is(CampGear.TRIPWIRE)) break;
                cans = s.getValue(CampGear.TripLine.CANS);
            }
        }
        lastTripped = e.getName().getString();
        lastRattled = cans;
        level.playSound(null, pos, cans ? CampSounds.CANS : CampSounds.TWANG, SoundSource.BLOCKS, cans ? 3.5f : 1.2f, 0.9f + level.getRandom().nextFloat() * 0.2f);
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.05);
        // it trips them
        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, e instanceof Player ? 20 : 50, e instanceof Player ? 1 : 3));
        if (!(e instanceof Player)) e.setDeltaMovement(e.getDeltaMovement().multiply(0.2, 1, 0.2));
        int hear = cans ? 72 : 28;
        for (ServerPlayer sp : level.players()) {
            if (sp == e) {
                sp.sendOverlayMessage(Component.literal("You catch your foot on a tripwire" + (cans ? ", and the cans on it rattle." : ".")));
                continue;
            }
            double d = Math.sqrt(sp.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
            if (d <= hear)
                sp.sendOverlayMessage(Component.literal((cans ? "Cans rattle on a tripwire " : "A tripwire twangs ") + Math.round(d) + " blocks away: " + e.getName().getString() + "."));
        }
    }

    private static final Map<Integer, Long> LAST_NAILS = new HashMap<>();

    public static void spiked(ServerLevel level, BlockPos pos, LivingEntity e) {
        if (e instanceof Player p && (p.isShiftKeyDown() || p.isSpectator() || p.isCreative())) return;
        long now = level.getGameTime();
        Long last = LAST_NAILS.get(e.getId());
        if (last != null && now - last < 15) return;
        LAST_NAILS.put(e.getId(), now);
        if (e.hurtServer(level, level.damageSources().cactus(), 3.0f)) {
            level.playSound(null, pos, CampSounds.NAILS, SoundSource.BLOCKS, 0.8f, 0.9f + level.getRandom().nextFloat() * 0.2f);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2));
            if (e instanceof Player p) p.sendOverlayMessage(Component.literal("Nails, through your shoe. (Sneak to pick your way over.)"));
        }
    }

    // ------------------------------------------------------------------ the sleeping bag

    private record Rest(ServerLevel level, BlockPos head, int[] ticks) {}

    private static final Map<UUID, Rest> RESTING = new HashMap<>();
    /** How long a rest takes, in ticks; and how likely it is you wake up to company (out of 100). */
    public static int REST_TICKS = 100, WAKE_CHANCE = 25;
    /** Test hooks: how the last rest ended. */
    public static String lastWake;

    public static void lieDown(ServerLevel level, ServerPlayer sp, BlockPos head) {
        if (sp.isSleeping()) return;
        if (!level.getEntitiesOfClass(Monster.class, new AABB(head).inflate(8, 4, 8), m -> m.isAlive()).isEmpty()) {
            sp.sendOverlayMessage(Component.literal("You can't rest, not with that so close."));
            return;
        }
        BlockState bag = level.getBlockState(head);
        float yaw = bag.hasProperty(AbstractBedBlock.FACING) ? bag.getValue(AbstractBedBlock.FACING).toYRot() : sp.getYRot();
        sp.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(level.dimension(), head, yaw, 0), true), false);
        level.playSound(null, head, CampSounds.RUSTLE, SoundSource.BLOCKS, 0.8f, 1.0f);
        sp.startSleeping(head);
        RESTING.put(sp.getUUID(), new Rest(level, head, new int[]{0}));
        sp.sendOverlayMessage(Component.literal("You crawl into the sleeping bag. If you die, you'll wake up here."));
    }

    public static boolean resting(Player p) {
        return RESTING.containsKey(p.getUUID());
    }

    private static void tickRests(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Rest>> it = RESTING.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            Rest r = en.getValue();
            ServerPlayer sp = server.getPlayerList().getPlayer(en.getKey());
            if (sp == null || sp.level() != r.level || !sp.isAlive()) {
                it.remove();
                continue;
            }
            int t = ++r.ticks[0];
            if (!sp.isSleeping() && t < REST_TICKS) {                       // got up before they'd rested
                it.remove();
                continue;
            }
            if (t % 20 == 0) Sanity.add(sp, 3);
            if (t < REST_TICKS) continue;
            it.remove();
            if (sp.isSleeping()) sp.stopSleepInBed(false, true);
            Sanity.add(sp, 10);
            if (r.level.getBlockState(r.head).getBlock() instanceof net.lal.backrooms.level1.halls.HallBlocks.Bunk && net.lal.backrooms.level1.halls.Bases.in(sp) != null)
                net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, sp, "bunk");
            if (madeCamp(r.level, r.head)) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, sp, "camped");
            if (r.level.getRandom().nextInt(100) < WAKE_CHANCE && company(r.level, sp)) {
                lastWake = "company";
                r.level.playSound(null, sp.blockPosition(), CampSounds.WAKE, SoundSource.PLAYERS, 1.2f, 1.0f);
                sp.sendOverlayMessage(Component.literal("You jolt awake. You're not alone any more."));
            } else {
                lastWake = "alone";
                sp.sendOverlayMessage(Component.literal("You wake up. Hours have gone by, or minutes. You feel steadier."));
            }
        }
    }

    /** Whether there's a whole camp round that sleeping bag: somewhere to put things, and a light. */
    private static boolean madeCamp(ServerLevel L, BlockPos bag) {
        if (!L.getBlockState(bag).is(CampGear.SLEEPING_BAG)) return false;
        boolean stash = false, light = false;
        for (BlockPos p : BlockPos.betweenClosed(bag.offset(-8, -3, -8), bag.offset(8, 3, 8))) {
            BlockState s = L.getBlockState(p);
            stash |= s.is(CampGear.STASH);
            light |= s.is(CampGear.CAMP_LANTERN) || s.is(CampGear.JAR_CANDLE) || s.is(CampGear.CAN_STOVE);
            if (stash && light) return true;
        }
        return false;
    }

    /** Something comes while you sleep: in the Parking Lot a Smiler, out in the dark nearby; elsewhere, the Bacteria. */
    private static boolean company(ServerLevel level, ServerPlayer sp) {
        RandomSource r = level.getRandom();
        if (level.dimension() == net.lal.backrooms.level1.Level1.KEY) {
            for (int i = 0; i < 30; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = 7 + r.nextDouble() * 5;
                BlockPos p = BlockPos.containing(sp.getX() + Math.cos(a) * d, sp.getY(), sp.getZ() + Math.sin(a) * d);
                for (int dy = 2; dy >= -2; dy--) {
                    BlockPos q = p.above(dy);
                    if (level.getBlockState(q).isAir() && level.getBlockState(q.above()).isAir() && level.getBlockState(q.above(2)).isAir()
                            && level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP)
                            && net.lal.backrooms.lights.Lights.at(level, q.above()) < 8) {   // out in the dark, past your light
                        var sm = net.lal.backrooms.level1.Level1Entities.SMILER.create(level, EntitySpawnReason.EVENT);
                        if (sm == null) return false;
                        sm.snapTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, r.nextFloat() * 360, 0);
                        level.addFreshEntity(sm);
                        lastCompany = sm.getName().getString();
                        return true;
                    }
                }
            }
            return false;
        }
        // (the Bacteria live on Level 0 only: nobody comes in the other levels, nor up in the offices)
        if (level.dimension().identifier().getNamespace().equals("backrooms") && level.dimension() != net.lal.backrooms.BackroomsDims.LEVEL0
                || net.lal.backrooms.offices.Offices.in(level, sp.getY())) return false;
        var b = net.lal.backrooms.bacteria.BacteriaSpawner.spawnFor(level, sp);
        if (b != null) lastCompany = b.getName().getString();
        return b != null;
    }

    /** Test hook: what came while you slept. */
    public static String lastCompany;

    // ------------------------------------------------------------------ the tick

    /** Test hook: how much sanity the last fire gave. */
    public static int warmed;

    public static void tick(MinecraftServer server) {
        tickRests(server);
        long now = server.overworld().getGameTime();
        if (now % 40 != 0) return;
        if (now % 1200 == 0) {
            LAST_TRIP.clear();
            LAST_NAILS.clear();
        }
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (sp.isSpectator() || !sp.isAlive()) continue;
            if (nearFire(sp.level(), sp.blockPosition())) {               // sitting by a fire, or even a candle, steadies you
                Sanity.add(sp, 1);
                warmed++;
            }
        }
    }

    public static boolean nearFire(ServerLevel level, BlockPos at) {
        if (!net.lal.backrooms.Ahead.loaded(level, net.lal.backrooms.Ahead.Area.around(at.getX(), at.getZ(), 4))) return false;      // (just arrived: never wait for the ground here)
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 2, 4))) {
            BlockState s = level.getBlockState(p);
            if (s.is(CampGear.CAN_STOVE) || s.is(CampGear.JAR_CANDLE)) return true;
        }
        return false;
    }

    public static void clear() {
        RESTING.clear();
        LAST_TRIP.clear();
        LAST_NAILS.clear();
    }

    // ------------------------------------------------------------------ the stash's contents

    public static void fill(CampGear.StashEntity be, RandomSource r) {
        List<ItemStack> out = new ArrayList<>();
        out.add(new ItemStack(CampItems.WEAPONS.get(r.nextInt(CampItems.WEAPONS.size()))));
        if (r.nextInt(10) < 4) out.add(new ItemStack(CampItems.WEAPONS.get(r.nextInt(CampItems.WEAPONS.size()))));
        if (out.stream().anyMatch(s -> s.is(CampItems.SLINGSHOT)) || r.nextInt(10) < 3) out.add(new ItemStack(CampItems.BALL_BEARINGS, 8 + r.nextInt(17)));
        if (out.stream().anyMatch(s -> s.is(CampItems.BOTTLE_BOMB))) out.add(new ItemStack(CampItems.BOTTLE_BOMB, 1 + r.nextInt(2)));
        for (int i = 0, n = 2 + r.nextInt(3); i < n; i++) {                       // building materials
            Mat m = Mat.values()[r.nextInt(Mat.values().length)];
            Block[] set = CampBlocks.SETS.get(m);
            out.add(new ItemStack(set[r.nextInt(set.length)], 4 + r.nextInt(13)));
        }
        if (r.nextInt(10) < 7) out.add(new ItemStack(CampItems.ROPE, 2 + r.nextInt(5)));
        if (r.nextInt(10) < 6) out.add(new ItemStack(CampItems.DUCT_TAPE, 1 + r.nextInt(3)));
        if (r.nextInt(10) < 4) out.add(new ItemStack(CampItems.EMPTY_CAN, 2 + r.nextInt(3)));
        if (r.nextInt(10) < 3) out.add(new ItemStack(CampGear.SPIKE_BOARD, 1 + r.nextInt(3)));
        if (r.nextInt(10) < 3) out.add(new ItemStack(CampBlocks.POLE, 2 + r.nextInt(5)));
        // lights
        if (r.nextInt(10) < 5) out.add(new ItemStack(CampItems.ROAD_FLARE, 1 + r.nextInt(3)));
        if (r.nextInt(10) < 5) out.add(new ItemStack(CampGear.CHEM_LIGHTS.get(r.nextInt(CampGear.CHEM_LIGHTS.size())), 2 + r.nextInt(4)));
        if (r.nextInt(10) < 4) out.add(new ItemStack(CampGear.JAR_CANDLE));
        if (r.nextInt(4) == 0) out.add(new ItemStack(CampGear.CAMP_LANTERN));
        if (r.nextInt(7) == 0) out.add(new ItemStack(CampItems.HEADLAMP));
        if (r.nextInt(10) < 3) out.add(new ItemStack(CampItems.FAIRY_STRING, 1 + r.nextInt(2)));
        if (r.nextInt(10) < 4) out.add(new ItemStack(net.lal.backrooms.lights.Lights.BATTERY, 1 + r.nextInt(2)));
        // food
        if (r.nextInt(10) < 6) out.add(new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(4)));
        if (r.nextInt(10) < 5) out.add(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(2)));
        if (r.nextInt(4) == 0) out.add(new ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.CANNED_PEACHES));
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.CAMP, r, out);   // and now and then, a paper
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < be.getContainerSize(); i++) slots.add(i);
        java.util.Collections.shuffle(slots, new java.util.Random(r.nextLong()));
        for (int i = 0; i < out.size() && i < slots.size(); i++) be.setItem(slots.get(i), out.get(i));
    }

    // ------------------------------------------------------------------ building a camp

    public enum Kind { TENT, TWIN, SHACK, LEAN_TO }

    /** Test hook: the camps built (their middles), and what kind. */
    public static final List<BlockPos> BUILT = new ArrayList<>();
    public static final List<Kind> BUILT_KIND = new ArrayList<>();

    /** Places blocks relative to an origin, turned by a rotation; the plans are drawn facing north (the way in at -z). */
    private static final class Plan {
        final ServerLevel level;
        final BlockPos o;
        final Rotation rot;
        final int flags;

        Plan(ServerLevel level, BlockPos o, Rotation rot, int flags) {
            this.level = level;
            this.o = o;
            this.rot = rot;
            this.flags = flags;
        }

        BlockPos at(int x, int y, int z) {
            return o.offset(new BlockPos(x, y, z).rotate(rot));
        }

        void set(int x, int y, int z, BlockState s) {
            level.setBlock(at(x, y, z), s.rotate(rot), flags);
        }

        /** Only where nothing is. */
        void maybe(int x, int y, int z, BlockState s) {
            BlockPos p = at(x, y, z);
            if (clearable(level, p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
                level.setBlock(p, s.rotate(rot), flags);
        }

        boolean clear(int x0, int z0, int x1, int z1, int h) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    BlockPos p = at(x, 0, z);
                    if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return false;
                    for (int y = 0; y < h; y++) if (!clearable(level, p.above(y))) return false;
                }
            return true;
        }

        boolean solid(int x, int y, int z) {
            BlockPos p = at(x, y, z);
            return level.getBlockState(p).isRedstoneConductor(level, p);
        }
    }

    /** Air, or something on the floor you'd camp on top of anyway (a puddle, grit, rubbish): nothing you'd bump into. */
    public static boolean clearable(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) return true;
        return s.getFluidState().isEmpty() && s.getCollisionShape(level, p).isEmpty() && s.getShape(level, p).max(Direction.Axis.Y) <= 0.25
                && !(s.getBlock() instanceof CampGear.Line) && !s.hasBlockEntity();
    }

    private static BlockState st(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState facing(Block b, Direction d) {
        return b.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d);
    }

    /** A sleeping bag, foot at (x,z), its head toward d. */
    private static void bag(Plan P, int x, int z, Direction d) {
        BlockState foot = CampGear.SLEEPING_BAG.defaultBlockState().setValue(AbstractBedBlock.FACING, d).setValue(AbstractBedBlock.PART, BedPart.FOOT);
        P.set(x, 0, z, foot);
        P.set(x + d.getStepX(), 0, z + d.getStepZ(), foot.setValue(AbstractBedBlock.PART, BedPart.HEAD));
    }

    private static void stash(Plan P, int x, int z, Direction d, RandomSource r) {
        P.set(x, 0, z, facing(CampGear.STASH, d));
        if (P.level.getBlockEntity(P.at(x, 0, z)) instanceof CampGear.StashEntity be) fill(be, r);
    }

    /** Tries to build a camp of some kind here (the floor at y-1, facing any way). Returns what it built, or null. */
    public static Kind tryBuild(ServerLevel level, BlockPos at, RandomSource r, int flags) {
        return tryBuild(level, at, r, flags, true);
    }

    /** As above; with leanTo false, only a proper camp (a tent, two tents or a shack), never the lean-to. */
    public static Kind tryBuild(ServerLevel level, BlockPos at, RandomSource r, int flags, boolean leanTo) {
        List<Kind> order = new ArrayList<>(List.of(Kind.TENT, Kind.TWIN, Kind.SHACK));
        java.util.Collections.shuffle(order, new java.util.Random(r.nextLong()));
        if (leanTo) order.add(Kind.LEAN_TO);
        Rotation[] rots = Rotation.values();
        for (Kind k : order) {
            int start = r.nextInt(4);
            for (int i = 0; i < 4; i++) {
                Plan P = new Plan(level, at, rots[(start + i) % 4], flags);
                if (build(P, k, r, false)) {
                    build(P, k, r, true);
                    BUILT.add(centre(P, k));
                    BUILT_KIND.add(k);
                    return k;
                }
            }
        }
        return null;
    }

    /** Builds one kind of camp; with doIt false, only checks that there's room for it. */
    public static boolean build(ServerLevel level, BlockPos at, Rotation rot, Kind k, RandomSource r, int flags) {
        Plan P = new Plan(level, at, rot, flags);
        if (!build(P, k, r, false)) return false;
        build(P, k, r, true);
        BUILT.add(centre(P, k));
        BUILT_KIND.add(k);
        return true;
    }

    /** The middle of a camp of this kind (for a look at it). */
    private static BlockPos centre(Plan P, Kind k) {
        return switch (k) {
            case TENT -> P.at(3, 0, 3);
            case TWIN -> P.at(4, 0, 1);
            case SHACK -> P.at(2, 0, 2);
            case LEAN_TO -> P.at(1, 0, 1);
        };
    }

    private static boolean build(Plan P, Kind k, RandomSource r, boolean doIt) {
        return switch (k) {
            case TENT -> bigTent(P, r, doIt);
            case TWIN -> twinTents(P, r, doIt);
            case SHACK -> shack(P, r, doIt);
            case LEAN_TO -> leanTo(P, r, doIt);
        };
    }

    /**
     * The big A-frame tent, like a scout's but bigger: seven wide, seven long, four high, grey cloth on 45-degree
     * sides over a ridge, its ends framed by lashed poles that cross over the top. Two sleeping bags, the stash at
     * the back, a lantern; out front, a tin-can stove and pallet seats; tripwires out to the sides.
     */
    private static boolean bigTent(Plan P, RandomSource r, boolean doIt) {
        if (!doIt) return P.clear(-1, -3, 7, 8, 4);
        boolean tarp = r.nextInt(4) == 0;
        Block slope = tarp ? CampBlocks.TARP_SLOPE : CampBlocks.CLOTH_SLOPE, ridge = tarp ? CampBlocks.TARP_RIDGE : CampBlocks.CLOTH_RIDGE;
        Block sheet = CampBlocks.thin(tarp ? Mat.TARP : Mat.CLOTH);
        for (int z = 0; z <= 6; z++) {
            for (int i = 0; i < 3; i++) {
                P.set(i, i, z, facing(slope, Direction.EAST));
                P.set(6 - i, i, z, facing(slope, Direction.WEST));
            }
            P.set(3, 3, z, st(ridge).setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
        }
        for (int z : new int[]{-1, 7}) {                                       // the poles at each end, crossed over the top
            for (int i = 0; i < 3; i++) {
                P.set(i, i, z, facing(CampBlocks.POLE_SLOPE, Direction.EAST));
                P.set(6 - i, i, z, facing(CampBlocks.POLE_SLOPE, Direction.WEST));
            }
            P.set(3, 3, z, st(CampBlocks.POLE_CROSS).setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
        }
        for (int[] c : new int[][]{{1, 0}, {2, 0}, {3, 0}, {4, 0}, {5, 0}, {2, 1}, {3, 1}, {4, 1}, {3, 2}})   // the back, closed
            P.set(c[0], c[1], 6, st(sheet).setValue(CampBlocks.ThinSlab.FACING, Direction.SOUTH));
        P.set(1, 0, 0, st(sheet).setValue(CampBlocks.ThinSlab.FACING, Direction.WEST));               // a flap, tied back
        bag(P, 2, 3, Direction.SOUTH);
        bag(P, 4, 3, Direction.SOUTH);
        stash(P, 3, 5, Direction.NORTH, r);
        for (int z = 1; z <= 4; z++) P.maybe(3, 0, z, st(CampBlocks.thin(Mat.CARPET)));
        P.maybe(1, 0, 2, st(r.nextBoolean() ? CampGear.CAMP_LANTERN : CampGear.JAR_CANDLE));
        P.maybe(5, 0, 5, st(CampBlocks.full(Mat.CARDBOARD)));
        // out front
        P.maybe(3, 0, -2, st(CampGear.CAN_STOVE));
        P.maybe(1, 0, -2, st(CampBlocks.slab(Mat.PALLET)));
        P.maybe(5, 0, -2, st(CampBlocks.slab(Mat.PALLET)));
        P.maybe(0, 0, -3, st(CampGear.CHEM_LIGHTS.get(r.nextInt(CampGear.CHEM_LIGHTS.size()))));
        tripwires(P, r, -1, 7);
        return true;
    }

    /** Two little tents, three wide and four long, side by side, a stove and the stash between them. */
    private static boolean twinTents(Plan P, RandomSource r, boolean doIt) {
        if (!doIt) return P.clear(-1, -2, 9, 5, 3);
        for (int t = 0; t < 2; t++) {
            int x0 = t * 6;
            boolean tarp = r.nextInt(3) == 0;
            Block slope = tarp ? CampBlocks.TARP_SLOPE : CampBlocks.CLOTH_SLOPE, ridge = tarp ? CampBlocks.TARP_RIDGE : CampBlocks.CLOTH_RIDGE;
            for (int z = 0; z <= 3; z++) {
                P.set(x0, 0, z, facing(slope, Direction.EAST));
                P.set(x0 + 2, 0, z, facing(slope, Direction.WEST));
                P.set(x0 + 1, 1, z, st(ridge).setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
            }
            for (int z : new int[]{-1, 4}) {
                P.set(x0, 0, z, facing(CampBlocks.POLE_SLOPE, Direction.EAST));
                P.set(x0 + 2, 0, z, facing(CampBlocks.POLE_SLOPE, Direction.WEST));
                P.set(x0 + 1, 1, z, st(CampBlocks.POLE_CROSS).setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
            }
            bag(P, x0 + 1, 1, Direction.SOUTH);
            P.set(x0 + 1, 0, 3, st(CampBlocks.thin(tarp ? Mat.TARP : Mat.CLOTH)).setValue(CampBlocks.ThinSlab.FACING, Direction.SOUTH));
        }
        P.set(4, 0, 1, st(CampGear.CAN_STOVE));
        stash(P, 4, 3, Direction.NORTH, r);
        P.maybe(3, 0, -1, st(CampBlocks.slab(Mat.PALLET)));
        P.maybe(5, 0, -1, st(CampBlocks.full(Mat.CARDBOARD)));
        P.maybe(4, 0, -2, st(CampGear.CHEM_LIGHTS.get(r.nextInt(CampGear.CHEM_LIGHTS.size()))));
        tripwires(P, r, -1, 9);
        return true;
    }

    /** A shack knocked together from whatever there was: plywood, scrap, pallets, patchwork; a tarp over it. */
    private static boolean shack(Plan P, RandomSource r, boolean doIt) {
        if (!doIt) return P.clear(-1, -2, 5, 5, 4);
        Mat[] walls = {Mat.PLYWOOD, Mat.SCRAP, Mat.PALLET, Mat.PATCHWORK, Mat.PLYWOOD, Mat.CARDBOARD};
        for (int x = 0; x <= 4; x++)
            for (int z = 0; z <= 4; z++) {
                boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                if (edge)
                    for (int y = 0; y < 3; y++) {
                        if (z == 0 && x == 2 && y < 2) continue;                    // the doorway
                        if (y == 1 && ((x == 0 && z == 2) || (x == 4 && z == 2)) && r.nextBoolean()) continue;   // a gap for a window
                        P.set(x, y, z, st(CampBlocks.full(walls[r.nextInt(walls.length)])));
                    }
                P.set(x, 3, z, st(CampBlocks.slab(r.nextInt(4) == 0 ? Mat.SCRAP : Mat.TARP)));
            }
        P.set(2, 0, -1, st(CampBlocks.thin(Mat.CLOTH)).setValue(CampBlocks.ThinSlab.FACING, Direction.WEST));
        bag(P, 1, 2, Direction.SOUTH);
        stash(P, 3, 3, Direction.WEST, r);
        P.set(3, 0, 1, st(CampGear.JAR_CANDLE));
        for (int z = 1; z <= 3; z++) P.maybe(2, 0, z, st(CampBlocks.thin(Mat.CARPET)));
        P.maybe(1, 0, -1, st(CampGear.CHEM_LIGHTS.get(r.nextInt(CampGear.CHEM_LIGHTS.size()))));
        P.maybe(4, 0, -2, st(CampBlocks.full(Mat.PALLET)));
        tripwires(P, r, -1, 5);
        return true;
    }

    /** Where there's little room: a tarp pitched against a wall, a sleeping bag under it, the stash. */
    private static boolean leanTo(Plan P, RandomSource r, boolean doIt) {
        if (!doIt) {
            if (!P.clear(0, 0, 2, 2, 3)) return false;
            for (int x = 0; x <= 2; x++) if (!P.solid(x, 0, 3) || !P.solid(x, 1, 3)) return false;
            return true;
        }
        for (int x = 0; x <= 2; x++) {
            P.set(x, 0, 0, facing(CampBlocks.TARP_SLOPE, Direction.SOUTH));
            P.set(x, 1, 1, facing(CampBlocks.TARP_SLOPE, Direction.SOUTH));
        }
        P.set(0, 0, 2, CampGear.SLEEPING_BAG.defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST).setValue(AbstractBedBlock.PART, BedPart.FOOT));
        P.set(1, 0, 2, CampGear.SLEEPING_BAG.defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST).setValue(AbstractBedBlock.PART, BedPart.HEAD));
        stash(P, 2, 2, Direction.WEST, r);
        P.maybe(1, 0, 1, st(CampGear.JAR_CANDLE));
        P.maybe(3, 0, 1, st(CampBlocks.full(Mat.CARDBOARD)));
        return true;
    }

    /** Tripwires out to either side, on lashed-pole stakes; now and then with cans on. */
    private static void tripwires(Plan P, RandomSource r, int xl, int xr) {
        boolean cans = r.nextInt(3) != 0;
        for (int z : new int[]{-1, 3}) {
            if (r.nextInt(3) == 0) continue;
            int a = xl - 1, b = xr + 1;
            if (!P.clear(a - 2, z, a, z, 1)) continue;
            P.maybe(a - 2, 0, z, st(CampBlocks.POLE));
            P.maybe(a, 0, z, st(CampBlocks.POLE));
            BlockState line = CampGear.TRIPWIRE.defaultBlockState().setValue(CampGear.Line.AXIS, Direction.Axis.X).setValue(CampGear.TripLine.CANS, cans);
            P.maybe(a - 1, 0, z, line);
            if (P.clear(b, z, b + 2, z, 1)) {
                P.maybe(b, 0, z, st(CampBlocks.POLE));
                P.maybe(b + 2, 0, z, st(CampBlocks.POLE));
                P.maybe(b + 1, 0, z, line.setValue(CampGear.TripLine.CANS, r.nextBoolean() && cans));
            }
        }
    }

    // ------------------------------------------------------------------ odds and ends lying about

    /** Some building stuff left lying about: a stack of boards, a sheet on the floor, a panel leant on a wall. Returns whether it put anything. */
    public static boolean pile(ServerLevel level, BlockPos at, RandomSource r, int flags) {
        if (!level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()
                || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) return false;
        Mat m = Mat.values()[r.nextInt(Mat.values().length)];
        Direction wall = null;
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(at.relative(d)).isRedstoneConductor(level, at.relative(d))) wall = d;
        int k = r.nextInt(5);
        if (wall != null && k < 2) level.setBlock(at, CampBlocks.vertical(m).defaultBlockState().setValue(CampBlocks.VerticalSlab.FACING, wall), flags);
        else if (k < 3) level.setBlock(at, CampBlocks.thin(m).defaultBlockState(), flags);
        else if (k < 4) {
            level.setBlock(at, CampBlocks.full(m).defaultBlockState(), flags);
            if (r.nextBoolean() && level.getBlockState(at.above(2)).isAir())
                level.setBlock(at.above(), CampBlocks.slab(m).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), flags);
        } else {
            level.setBlock(at, CampBlocks.slab(m).defaultBlockState(), flags);
            BlockPos n = at.relative(Direction.Plane.HORIZONTAL.getRandomDirection(r));
            if (level.getBlockState(n).isAir() && level.getBlockState(n.below()).isFaceSturdy(level, n.below(), Direction.UP))
                level.setBlock(n, CampBlocks.thin(Mat.values()[r.nextInt(Mat.values().length)]).defaultBlockState(), flags);
        }
        PILES++;
        return true;
    }

    /** Test hook. */
    public static int PILES;

    public static void init() {}
}
