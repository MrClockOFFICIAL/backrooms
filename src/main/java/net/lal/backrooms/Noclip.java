package net.lal.backrooms;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flickering wallpaper: now and then in Level 0 (about one section in six), a patch of wall two blocks high
 * whose paper won't sit still. It flickers, it jumps, it buzzes faintly. It looks solid; it isn't. Walk into
 * it, all the way in, and you noclip through, out of Level 0 and into the Parking Lot.
 */
public final class Noclip {
    public static final LevelLinks.Link IN = LevelLinks.way("noclip_in", "overworld", "level0", "A flickering wall in a mineshaft, or suffocating in sand or gravel", "rare", false);
    public static final LevelLinks.Link THROUGH = LevelLinks.way("noclip_lot", "level0", "parking_lot", "Flickering wallpaper", "about 1 section in 6", false);

    private Noclip() {}

    /** The wallpaper it is (index into BackroomsMod.WALLPAPERS), and whether it's the bottom block (with the baseboard). */
    public static final IntegerProperty THEME = IntegerProperty.create("theme", 0, 13);
    public static final BooleanProperty LOWER = BooleanProperty.create("lower");

    public static class Flicker extends Block {
        public Flicker(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(THEME, 0).setValue(LOWER, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(THEME, LOWER);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier applier, boolean intersects) {
            if (level instanceof ServerLevel L && e instanceof ServerPlayer p && state.getValue(LOWER)) walkedIn(L, p, pos);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (!s.getValue(LOWER)) return;
            if (r.nextInt(12) == 0)
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, LevelSounds.FLICKER, SoundSource.BLOCKS, 0.5f, 0.9f + r.nextFloat() * 0.3f, false);
            if (r.nextInt(5) == 0)
                for (Direction d : Direction.Plane.HORIZONTAL)
                    if (level.getBlockState(pos.relative(d)).isAir())
                        level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.5 + d.getStepX() * 0.55, pos.getY() + r.nextDouble() * 2, pos.getZ() + 0.5 + d.getStepZ() * 0.55, 0, 0, 0);
        }
    }

    public static final Block FLICKER = BackroomsMod.register("flickering_wallpaper", Flicker::new,
            BackroomsMod.indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion().lightLevel(s -> 2));

    private static final Map<UUID, Integer> INSIDE = new HashMap<>();
    /** Test hook: how many have noclipped through. */
    public static int noclipped;

    /** Once the player's well inside the wall (their middle in the block), they're through. */
    private static void walkedIn(ServerLevel L, ServerPlayer p, BlockPos pos) {
        AABB block = new AABB(pos);
        if (!block.contains(p.getX(), pos.getY() + 0.5, p.getZ())) {
            if (INSIDE.merge(p.getUUID(), 1, Integer::sum) % 20 == 1)
                p.sendOverlayMessage(Component.literal("The wallpaper gives under your hand, like it isn't quite there."));
            return;
        }
        INSIDE.remove(p.getUUID());
        if (BackroomsReset.busy) return;
        L.playSound(null, pos, LevelSounds.FLICKER, SoundSource.BLOCKS, 1.4f, 0.6f);
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        if (L.dimension() == net.minecraft.world.level.Level.OVERWORLD) {               // a flickering wall out in the world: into Level 0
            if (Level0Dimension.level(p.level().getServer()) instanceof net.minecraft.server.level.ServerLevel L0) Ahead.when(p, L0, landing(pos), () -> {
                if (intoLevel0(p, pos)) p.sendSystemMessage(Component.literal("You press into the flickering wall, and through it. Carpet, damp and soft. A hum.").withStyle(net.minecraft.ChatFormatting.GRAY));
            });
            return;
        }
        LevelLinks.by(p, THROUGH);
        if (net.lal.backrooms.level1.Level1.enter(p)) {
            noclipped++;
            p.sendSystemMessage(Component.literal("You press into the flickering wall, and through it, and out of Level 0 altogether.").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    /** The section of Level 0 you land in from a place out in the world. */
    static Ahead.Area landing(BlockPos from) {
        return Ahead.Area.tile(Math.floorDiv(Math.floorDiv(from.getX(), Rifts.SCALE), BackroomsGenerator.TILE), Math.floorDiv(Math.floorDiv(from.getZ(), Rifts.SCALE), BackroomsGenerator.TILE));
    }

    /** Through the world's skin into Level 0: at the matching place (x and z divided by 12), on the floor for how deep you were. */
    public static boolean intoLevel0(ServerPlayer p, BlockPos from) {
        ServerLevel L0 = Level0Dimension.level(p.level().getServer());
        if (L0 == null || BackroomsReset.busy) return false;
        BlockPos at = Rifts.inside(L0, Math.floorDiv(from.getX(), Rifts.SCALE), Math.floorDiv(from.getZ(), Rifts.SCALE), Level0Dimension.arrivalFloor(from.getY()), p.getRandom());
        if (at == null) return false;
        LevelLinks.by(p, IN);
        BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false));
        noclipped++;
        return true;
    }

    // ---------------------------------------------------------------- the ways in from the overworld

    /** About one chunk in this many with part of a mineshaft in it gets a flickering wall in one of its corridors. */
    public static int MINESHAFT_RARITY = 8;
    /** The chance, each time sand or gravel would hurt you as you suffocate in it, that you slip through instead. */
    public static float SUFFOCATION_CHANCE = 1 / 3f;

    /** A newly generated overworld chunk with a mineshaft through it: now and then, a flickering patch in a corridor wall. */
    static void onChunkGenerate(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk) {
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        var reg = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        boolean mineshaft = false;
        for (var e : chunk.getAllReferences().entrySet()) {
            var key = reg.getResourceKey(e.getKey()).orElse(null);
            if (!e.getValue().isEmpty() && (key == net.minecraft.world.level.levelgen.structure.BuiltinStructures.MINESHAFT
                    || key == net.minecraft.world.level.levelgen.structure.BuiltinStructures.MINESHAFT_MESA)) mineshaft = true;
        }
        if (!mineshaft) return;
        var pos = chunk.getPos();
        if (Math.floorMod(net.lal.backrooms.collective.plan.Gen.hash(level.getSeed(), pos.x(), pos.z(), 811), MINESHAFT_RARITY) != 0) return;
        // not here: this runs while the chunk is still being finished, and setBlock would ask for the very chunk being finished and wait for it for ever
        WAITING.add(new Waiting(pos.x(), pos.z(), level.getServer().getTickCount()));
    }

    private record Waiting(int cx, int cz, int since) {}
    /** Overworld chunks that get a flickering wall as soon as they're finished. Only touched on the server thread. */
    private static final java.util.ArrayDeque<Waiting> WAITING = new java.util.ArrayDeque<>();
    /** How long a chunk may take to finish before it goes without its wall. */
    private static final int WAIT_TICKS = 600;

    static void tick(net.minecraft.server.MinecraftServer server) {
        if (WAITING.isEmpty()) return;
        ServerLevel level = server.overworld();
        for (int n = WAITING.size(); n > 0; n--) {
            Waiting w = WAITING.poll();
            var chunk = level.getChunkSource().getChunkNow(w.cx, w.cz);                    // never loads or waits
            if (chunk != null) placeInMineshaft(level, chunk);
            else if (server.getTickCount() - w.since < WAIT_TICKS) WAITING.add(w);
        }
    }

    /** A corridor wall in this chunk beside a mineshaft's supports (oak fence), with floor and headroom in front: two blocks of it flicker. */
    public static BlockPos placeInMineshaft(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk) {
        var pos = chunk.getPos();
        int x0 = pos.getMinBlockX(), z0 = pos.getMinBlockZ();
        for (int y = level.getMinY() + 4; y < 60; y++)
            for (int x = x0; x < x0 + 16; x++)
                for (int z = z0; z < z0 + 16; z++) {
                    BlockPos q = new BlockPos(x, y, z);
                    BlockState st = chunk.getBlockState(q);
                    if (!st.is(net.minecraft.tags.BlockTags.FENCES)) continue;
                    // a support post: look along the corridor beside it for wall with open floor in front
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        for (int k = 1; k <= 3; k++) {
                            BlockPos w = q.relative(d, k);
                            if (w.getX() < x0 || w.getX() >= x0 + 16 || w.getZ() < z0 || w.getZ() >= z0 + 16) continue;
                            BlockState ws = chunk.getBlockState(w), wu = chunk.getBlockState(w.above());
                            if (!ws.isSolidRender() || !wu.isSolidRender() || ws.hasBlockEntity()) continue;
                            BlockPos f = w.relative(d.getOpposite());
                            if (!chunk.getBlockState(f).isAir() || !chunk.getBlockState(f.above()).isAir() || !chunk.getBlockState(f.below()).isSolidRender()) continue;
                            level.setBlock(w, FLICKER.defaultBlockState().setValue(THEME, 0).setValue(LOWER, true), Block.UPDATE_CLIENTS);
                            level.setBlock(w.above(), FLICKER.defaultBlockState().setValue(THEME, 0).setValue(LOWER, false), Block.UPDATE_CLIENTS);
                            mineshaftWalls++;
                            return w;
                        }
                }
        return null;
    }

    /** Test hook: how many mineshaft walls have been put in. */
    public static int mineshaftWalls;

    /** Suffocating in sand or gravel, out in the world: now and then you slip through, into Level 0. */
    static boolean allowDamage(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(e instanceof ServerPlayer p) || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return true;
        if (!source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return true;
        BlockState at = p.level().getBlockState(BlockPos.containing(p.getEyePosition()));
        boolean loose = at.is(net.minecraft.tags.BlockTags.SAND) || at.is(net.minecraft.world.level.block.Blocks.GRAVEL) || at.is(net.minecraft.world.level.block.Blocks.SUSPICIOUS_GRAVEL);
        if (!loose || p.getRandom().nextFloat() >= SUFFOCATION_CHANCE) return true;
        if (!intoLevel0(p, p.blockPosition())) return true;
        p.sendSystemMessage(Component.literal("The sand closes over you, and then it doesn't. You're lying on damp carpet, under buzzing lights.").withStyle(net.minecraft.ChatFormatting.GRAY));
        return false;
    }

    /** The same, at a place already picked: the wall's foot, and the way out of it. Null if it isn't plain wall any more. */
    public static BlockPos cut(ServerLevel level, BlockPos q, Direction out, int flags) {
        int base = BackroomsMod.BASEBOARDS.indexOf(level.getBlockState(q).getBlock()), paper = BackroomsMod.WALLPAPERS.indexOf(level.getBlockState(q.above()).getBlock());
        if (base < 0 || paper < 0 || !level.getBlockState(q.relative(out)).isAir()) return null;
        level.setBlock(q, FLICKER.defaultBlockState().setValue(THEME, base).setValue(LOWER, true), flags);
        level.setBlock(q.above(), FLICKER.defaultBlockState().setValue(THEME, paper).setValue(LOWER, false), flags);
        return q;
    }

    /** Puts a patch of flickering wallpaper (two high) on a wall of this section, somewhere with open floor in front of it. Returns where, or null. */
    public static BlockPos place(ServerLevel level, BlockPos origin, int size, int floorY, java.util.Random r, int flags) {
        for (int t = 0; t < 400; t++) {
            BlockPos q = new BlockPos(origin.getX() + 2 + r.nextInt(size - 4), floorY, origin.getZ() + 2 + r.nextInt(size - 4));
            int base = BackroomsMod.BASEBOARDS.indexOf(level.getBlockState(q).getBlock());
            int paper = BackroomsMod.WALLPAPERS.indexOf(level.getBlockState(q.above()).getBlock());
            if (base < 0 || paper < 0) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos f = q.relative(d);
                if (level.getBlockState(f).isAir() && level.getBlockState(f.above()).isAir() && level.getBlockState(f.below()).is(BackroomsMod.LEVEL0_CARPET)) {
                    level.setBlock(q, FLICKER.defaultBlockState().setValue(THEME, base).setValue(LOWER, true), flags);
                    level.setBlock(q.above(), FLICKER.defaultBlockState().setValue(THEME, paper).setValue(LOWER, false), flags);
                    return q;
                }
            }
        }
        return null;
    }

    public static void clear() {
        INSIDE.clear();
        WAITING.clear();
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_GENERATE.register(Noclip::onChunkGenerate);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Noclip::tick);
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register(Noclip::allowDamage);
    }
}
