package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lattice.OosnaBrain;
import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.rdd.RddBlocks;
import net.lal.backrooms.rdd.RddGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Clock RDD [ANSWERS 9 Dec: a small brass clockwork ring, cheap (scrap alloy and clock parts), needs the research power setup, containment by
 * sealed room]. A 5 x 5 upright ring of {@link #RING} blocks with a {@link #CORE} at the crown round a 3 x 3 opening, built in the Clock Dimension.
 * With a research computer within 4 blocks and a research generator within 8 holding 200 power, the core opens it for 30 seconds: the opening fills
 * with cracks and a matching crack opens in the overworld at 25 times the ring's x and z (1 block : 25 blocks). Anyone can use either end.
 * If Oosna is walking the Clock Dimension (he followed someone in) and the ring is open, he comes through and raises hell ({@link OosnaRaid}).
 * All numbers are [DEFAULT]s.
 */
public final class ClockRdd {
    private ClockRdd() {}

    public static final int SCALE = 25, OPEN_TICKS = 600, POWER = 200;

    public static final Block RING = BackroomsMod.register("clock_ring", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(BlockSoundSets.COPPER).strength(3.0F, 12.0F).requiresCorrectToolForDrops());
    public static final Block CORE = BackroomsMod.register("clock_ring_core", CoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(BlockSoundSets.COPPER).strength(3.0F, 12.0F).lightLevel(s -> 8));
    public static final Item PART;

    static {
        var rk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_part"));
        PART = Registry.register(BuiltInRegistries.ITEM, rk, new Item(new Item.Properties().setId(rk).stacksTo(64)));
    }

    /** An open ring: where its opening is, where it leads, and when it shuts. */
    public record Active(BlockPos origin, Direction.Axis axis, long closes, BlockPos far, BlockPos front) {}
    private static final List<Active> active = new ArrayList<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(ClockRdd::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (Active a : new ArrayList<>(active)) close(s, a); });
        // rings left open by a crash or a hard stop are picked up again, so they close on time instead of standing for ever
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { active.clear(); active.addAll(RingData.get(s.overworld()).load()); });
    }

    public static class CoreBlock extends Block {
        public CoreBlock(Properties p) { super(p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel L && player instanceof ServerPlayer sp) activate(L, pos, sp);
            return InteractionResult.SUCCESS;
        }
    }

    private static BlockPos at(BlockPos origin, Direction.Axis axis, int i, int j) {
        return axis == Direction.Axis.X ? origin.offset(i, j, 0) : origin.offset(0, j, i);
    }

    /** The ring the core at {@code c} crowns, as its bottom-left corner and axis; null if the casing is not whole. */
    static Active shape(ServerLevel L, BlockPos c) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            BlockPos origin = axis == Direction.Axis.X ? c.offset(-2, -4, 0) : c.offset(0, -4, -2);
            boolean ok = true;
            for (int i = 0; i < 5 && ok; i++)
                for (int j = 0; j < 5 && ok; j++) {
                    if (i != 0 && i != 4 && j != 0 && j != 4) continue;
                    if (i == 2 && j == 4) continue;                                       // the core itself
                    if (!L.getBlockState(at(origin, axis, i, j)).is(RING)) ok = false;
                }
            if (!ok) continue;
            Direction n = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
            BlockPos mid = at(origin, axis, 2, 1);
            return new Active(origin, axis, 0, mid, mid.relative(n, 3));
        }
        return null;
    }

    public static void activate(ServerLevel L, BlockPos core, ServerPlayer p) {
        if (L.dimension() != ClockDimension.KEY) { p.sendOverlayMessage(Component.translatable("block.backrooms.clock_ring.no_signal")); return; }
        for (Active a : active) if (a.origin.distSqr(core) < 100) { p.sendOverlayMessage(Component.translatable("block.backrooms.clock_ring.already")); return; }
        Active s = shape(L, core);
        if (s == null) { p.sendOverlayMessage(Component.translatable("block.backrooms.clock_ring.incomplete")); return; }
        boolean computer = false;
        RddGenerator gen = null;
        for (BlockPos q : BlockPos.betweenClosed(core.offset(-8, -8, -8), core.offset(8, 8, 8))) {
            BlockState st = L.getBlockState(q);
            if (!computer && st.getBlock() instanceof RddBlocks.Computer && q.distSqr(core) <= 16) computer = true;
            if (gen == null && st.getBlock() instanceof RddBlocks.Generator && L.getBlockEntity(q) instanceof RddGenerator g && g.buffer() >= POWER) gen = g;
        }
        if (!computer) { p.sendOverlayMessage(Component.translatable("block.backrooms.clock_ring.no_computer")); return; }
        if (gen == null) { p.sendOverlayMessage(Component.translatable("block.backrooms.clock_ring.no_power")); return; }
        gen.draw(POWER);
        // the far end: 25 times as far, on the surface of the overworld
        ServerLevel O = L.getServer().overworld();
        BlockPos floor = s.far;
        int fx = floor.getX() * SCALE, fz = floor.getZ() * SCALE;
        O.getChunk(fx >> 4, fz >> 4);
        int fy = O.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz);
        BlockPos far = new BlockPos(fx, Math.max(fy, O.getMinY() + 2), fz);
        O.setBlock(far, ClockBlocks.CLOCK_CRACK.defaultBlockState(), 3);
        O.setBlock(far.above(), ClockBlocks.CLOCK_CRACK.defaultBlockState(), 3);
        for (int i = 1; i <= 3; i++) for (int j = 1; j <= 3; j++) L.setBlock(at(s.origin, s.axis, i, j), ClockBlocks.CLOCK_CRACK.defaultBlockState().setValue(ClockBlocks.CrackBlock.AXIS, s.axis).setValue(ClockBlocks.CrackBlock.TILE, (3 - j) * 3 + (i - 1)), 3);
        active.add(new Active(s.origin, s.axis, L.getGameTime() + OPEN_TICKS, far, s.front));
        RingData.get(O).save(active);
        L.playSound(null, core, ClockBlocks.CRACK_OPEN, SoundSource.BLOCKS, 2f, 0.7f);
        O.playSound(null, far, ClockBlocks.CRACK_OPEN, SoundSource.BLOCKS, 2f, 0.7f);
    }

    /** The overworld end this ring's crack leads to, or null if {@code crack} is not part of an open ring. */
    public static BlockPos exitFor(BlockPos crack) {
        for (Active a : active)
            for (int i = 1; i <= 3; i++) for (int j = 1; j <= 3; j++) if (at(a.origin, a.axis, i, j).equals(crack)) return a.far;
        return null;
    }

    /** Where to stand in the Clock Dimension after stepping into an overworld crack that belongs to an open ring (a spot in front of the ring), or null. */
    public static BlockPos entryFor(BlockPos crack) {
        for (Active a : active) if (a.far.equals(crack) || a.far.above().equals(crack)) return a.front;
        return null;
    }

    public static boolean isOpen() { return !active.isEmpty(); }

    private static void close(MinecraftServer s, Active a) {
        ServerLevel L = ClockDimension.level(s);
        if (L != null) for (int i = 1; i <= 3; i++) for (int j = 1; j <= 3; j++) {
            BlockPos q = at(a.origin, a.axis, i, j);
            if (L.getBlockState(q).is(ClockBlocks.CLOCK_CRACK)) L.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
        }
        ServerLevel O = s.overworld();
        for (BlockPos q : new BlockPos[]{a.far, a.far.above()}) if (O.getBlockState(q).is(ClockBlocks.CLOCK_CRACK)) O.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
        active.remove(a);
        RingData.get(s.overworld()).save(active);
    }

    private static void tick(MinecraftServer server) {
        if (active.isEmpty()) return;
        ServerLevel L = ClockDimension.level(server);
        if (L == null) return;
        long now = L.getGameTime();
        for (Active a : new ArrayList<>(active)) {
            if (now >= a.closes) { close(server, a); continue; }
            if (now % 10 != 0) continue;
            // Oosna, if he is walking the Clock Dimension, makes for the opening and goes through
            for (OosnaEntity o : L.getEntitiesOfClass(OosnaEntity.class, new AABB(a.front).inflate(100, 30, 100), x -> x.isAlive() && x.phase == OosnaBrain.OUT && !x.rampage)) {
                o.ringTarget = new Vec3(a.front.getX() + 0.5, a.front.getY(), a.front.getZ() + 0.5);
                o.ringTicks = 25;
                if (o.distanceToSqr(a.front.getX() + 0.5, a.front.getY(), a.front.getZ() + 0.5) < 9) {
                    ServerLevel O = server.overworld();
                    ClockVisitors.forget(o.getUUID());
                    o.rampage = true;
                    o.grabbed = null;
                    o.teleportTo(O, a.far.getX() + 1.5, a.far.getY(), a.far.getZ() + 0.5, Set.of(), o.getYRot(), 0f, false);
                    O.playSound(null, a.far, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4f, 0.5f);
                }
            }
        }
    }

    /** Test hook: how many open rings are saved with the world. */
    public static int savedCount(MinecraftServer s) { return RingData.get(s.overworld()).load().size(); }
    /** Test hook: how many rings are open. */
    public static int openCount() { return active.size(); }
    /** Test hook: make a fresh Oosna for the tests. */
    public static OosnaEntity spawnOosna(ServerLevel L, BlockPos at) {
        OosnaEntity o = net.lal.backrooms.lattice.Oosna.TYPE.create(L, EntitySpawnReason.COMMAND);
        if (o == null) return null;
        o.phase = OosnaBrain.OUT;
        o.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        L.addFreshEntity(o);
        return o;
    }
}
