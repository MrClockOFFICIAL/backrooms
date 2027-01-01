package net.lal.backrooms.fisher_mill;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.encounter.EncounterTracker;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The mill's power. The generators in the basement come first (see {@link MillPlant}); then each milling floor, 8 to 14, has a
 * breaker somewhere on its walls, and turning it on starts that floor's machines. The lamps stay dead. Rollers and
 * belts hurt whoever touches them, and Momo can hear a floor running.
 */
public final class MillPower extends SavedData {
    private static final Codec<MillPower> CODEC = Codec.LONG.listOf().listOf().xmap(MillPower::new, m -> {
        java.util.Set<Long> mills = new java.util.TreeSet<>(m.on.keySet());
        mills.addAll(m.calls.keySet());
        return mills.stream().map(k -> List.of(k, (long) m.on.getOrDefault(k, 0), (long) m.calls.getOrDefault(k, 0))).toList();
    });
    public static final SavedDataType<MillPower> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "mill_power"), MillPower::new, CODEC, null);
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "machinery"));
    public static final int FIRST = 8, LAST = 14;
    /** What a touch does, every half second. */
    public static float HURT = 2;
    /** The chance that Momo comes when a floor starts, and again in every minute you spend on one that's running. */
    public static float HEARD_START = 0.35f, HEARD_MINUTE = 0.1f;

    /** By mill (its ground floor's lowest corner): bit 0 the generator, bit n floor n's breaker; from bit 16 the tags (see {@link MillSearch}). */
    private final Map<Long, Integer> on = new HashMap<>();
    /** By mill: how many times somebody has spoken into the control room's microphone. */
    private final Map<Long, Integer> calls = new HashMap<>();

    public MillPower() {}

    private MillPower(List<List<Long>> l) {
        for (List<Long> e : l) {
            on.put(e.get(0), e.get(1).intValue());
            if (e.size() > 2 && e.get(2) > 0) calls.put(e.get(0), e.get(2).intValue());          // (older saves have two numbers)
        }
    }

    public static MillPower get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Whether floor {@code n} of this mill is running; 0 asks about the generator. */
    public boolean running(BlockPos mill, int n) {
        return mill != null && (on.getOrDefault(mill.asLong(), 0) >> n & 1) != 0;
    }

    /** One more call through the microphone; how many there had been before it. */
    int called(BlockPos mill) {
        int before = calls.getOrDefault(mill.asLong(), 0);
        calls.put(mill.asLong(), before + 1);
        setDirty();
        return before;
    }

    void put(BlockPos mill, int n, boolean v) {
        on.merge(mill.asLong(), v ? 1 << n : 0, (a, b) -> v ? a | 1 << n : a & ~(1 << n));
        setDirty();
    }

    /** The power's there, or it's gone, and every floor with it. */
    static void dynamo(ServerLevel level, BlockPos mill, boolean start) {
        MillPower power = get(level);
        power.put(mill, 0, start);
        if (!start) for (int f = FIRST; f <= LAST; f++) if (power.running(mill, f)) { power.put(mill, f, false); machines(level, mill, f, false); }
        MillAreas.update(level, mill);
    }

    static DamageSource source(ServerLevel level) { return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE)); }

    private static int floor(BlockPos mill, BlockPos p) {
        return Math.floorDiv(p.getY() - mill.getY(), MillLayout.FH) + 1;
    }

    /** Starts or stops every machine on a floor. */
    private static int machines(ServerLevel level, BlockPos mill, int floor, boolean run) {
        int n = 0, y = MillLayout.floorY(floor);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 80; x < 148; x++)
            for (int z = 38; z < 87; z++)
                for (int dy = 1; dy <= 2; dy++) {
                    BlockState s = level.getBlockState(p.setWithOffset(mill, x, y + dy, z));
                    if (s.getBlock() instanceof MachineBlock m && m.moves() && s.getValue(MachineBlock.RUNNING) != run) { level.setBlock(p, s.setValue(MachineBlock.RUNNING, run), Block.UPDATE_CLIENTS); n++; }
                    else if (MillRooms.runs(s) && s.getValue(MillBlocks.ON) != run) level.setBlock(p, s.setValue(MillBlocks.ON, run), Block.UPDATE_CLIENTS);
                }
        return n;
    }

    public static void init() {
        ServerTickEvents.END_LEVEL_TICK.register(MillPower::tick);
        MillPlant.init();
        MillRooms.ALL.size();
        MillYards.ALL.size();
        MillAreas.ALL.size();                                                                   // (registers them)
    }

    private static void tick(ServerLevel level) {
        if (level.dimension() != net.lal.backrooms.BackroomsDims.FISHER_MILL || level.getGameTime() % 10 != 0) return;
        MillPower power = null;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            BlockPos mill = FisherMills.get(level).origin(p.blockPosition());
            if (mill == null) continue;
            if (power == null) power = get(level);
            if (!power.running(mill, 0)) continue;
            int f = floor(mill, p.blockPosition());
            if (f < FIRST || f > LAST || !power.running(mill, f)) continue;
            if (!p.isCreative() && touching(level, p)) p.hurtServer(level, source(level), HURT);
            MillSearch.tick(level, mill, power, f, p);
            if (level.getGameTime() % 1200 == 0 && level.getRandom().nextFloat() < HEARD_MINUTE) heard(level, p);
        }
    }

    /** Whether a player is against a roller, a sifter or a belt that's going. */
    private static boolean touching(ServerLevel level, Player p) {
        AABB b = p.getBoundingBox().inflate(0.08, 0.05, 0.08);
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY, b.minZ), BlockPos.containing(b.maxX, b.maxY, b.maxZ))) {
            BlockState s = level.getBlockState(q);
            if (s.getBlock() instanceof MachineBlock m && s.getValue(MachineBlock.RUNNING) && (m.kind == MachineBlock.Kind.ROLLER_MILL || m.kind == MachineBlock.Kind.BELT_WHEEL || m.kind == MachineBlock.Kind.SIFTER))
                for (AABB part : s.getShape(level, q).toAabbs()) if (part.move(q).intersects(b)) return true;
        }
        return false;
    }

    /** She heard that. */
    static void heard(ServerLevel level, ServerPlayer p) {
        EncounterTracker.get(level).scheduleComeback(p.getUUID(), MomoState.HUNTING, level.getGameTime() + 400 + level.getRandom().nextInt(800));
    }

    /** Something in the mill was very loud: as likely to bring her as a machine starting, for whoever's nearest. */
    static void loud(ServerLevel level, BlockPos at) {
        if (level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 48, false) instanceof ServerPlayer p && !p.isSpectator() && level.getRandom().nextFloat() < HEARD_START) heard(level, p);
    }

    /** What a machine that's going does on your side of the screen: noise, and flour shaken out of it. */
    static void rattle(Level level, BlockPos pos, RandomSource r, float pitch) {
        if (r.nextInt(24) == 0) level.playLocalSound(pos, LevelSounds.MILL_RUNNING, SoundSource.BLOCKS, 0.9f, pitch * (0.94f + r.nextFloat() * 0.12f), false);
        if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, 0, 0);
    }

    /** The old generator in the basement, in mills built before there were the giant ones (see {@link MillPlant}). */
    public static class Dynamo extends Thing {
        public Dynamo(BlockBehaviour.Properties p) {
            super(p, Block.box(0, 0, 1, 16, 14, 15), MillBlocks.FACING, MillBlocks.ON);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level l, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(l instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            boolean start = !state.getValue(MillBlocks.ON);
            BlockPos mill = FisherMills.get(level).origin(pos);
            level.setBlock(pos, state.setValue(MillBlocks.ON, start), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, start ? LevelSounds.MILL_START : LevelSounds.MILL_STOP, SoundSource.BLOCKS, 1.6f, 1);
            if (mill != null) {
                dynamo(level, mill, start);
            }
            player.sendOverlayMessage(Component.literal(start ? "It coughs, and catches. Somewhere far above, something hums." : "It winds down. The whole building goes quiet."));
            return InteractionResult.SUCCESS;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (!state.getValue(MillBlocks.ON)) return;
            if (r.nextInt(3) == 0) level.playLocalSound(pos, LevelSounds.MILL_RUNNING, SoundSource.BLOCKS, 1.1f, 0.62f, false);
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + 1.6, pos.getZ() + .5, 0, 0.03, 0);
        }
    }

    /** A milling floor's breaker. It shows on if its floor is running, whatever happened to the block since. */
    public static class Breaker extends Thing {
        public Breaker(BlockBehaviour.Properties p) {
            super(p, Block.box(3, 1, 11, 13, 15, 16), MillBlocks.FACING, MillBlocks.ON);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level l, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(l instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            BlockPos mill = FisherMills.get(level).origin(pos);
            MillPower power = get(level);
            int f = mill == null ? 0 : floor(mill, pos);
            if (f < FIRST || f > LAST || !power.running(mill, 0)) {
                MillSounds.at(level, pos, MillSounds.LEVER, 0.9f);
                player.sendOverlayMessage(Component.literal("You throw the switch. Dead. There's no power coming up from below."));
                return InteractionResult.SUCCESS;
            }
            boolean start = !power.running(mill, f);
            power.put(mill, f, start);
            boolean all = true;
            for (int k = FIRST; k <= LAST; k++) all &= power.running(mill, k);
            if (all) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.COMPLETED, player, "breakers");
            level.setBlock(pos, state.setValue(MillBlocks.ON, start), Block.UPDATE_CLIENTS);
            machines(level, mill, f, start);
            MillAreas.update(level, mill);
            if (start) MillSearch.again(level, mill, power, f);
            level.playSound(null, pos, start ? LevelSounds.MILL_START : LevelSounds.MILL_STOP, SoundSource.BLOCKS, 2.5f, start ? 1.15f : 1);
            player.sendOverlayMessage(Component.literal(start ? "The whole floor shudders, and starts to turn." : "Everything grinds to a stop."));
            if (start && player instanceof ServerPlayer sp && level.getRandom().nextFloat() < HEARD_START) heard(level, sp);
            return InteractionResult.SUCCESS;
        }
    }
}
