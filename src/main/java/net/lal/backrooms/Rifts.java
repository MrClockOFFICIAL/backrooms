package net.lal.backrooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The natural way in: a rift. Place an Electromagnetic Sensitive Block and give it a redstone signal; it
 * shorts out, and where it stood a thin crack opens in the world, three blocks tall, glowing light blue.
 * Step into it. From the overworld (or anywhere outside the backrooms) it opens into Level 0, at a twelfth
 * of the distance from the middle (one block in the backrooms is twelve out here); a crack opens there too,
 * and the two are joined, both ways. Build one inside the backrooms and it opens back out, twelve times as far.
 */
public final class Rifts {
    public static final LevelLinks.Link WAY = LevelLinks.way("rift", "overworld", "level0", "A rift left by an old Reality Displacement Device", "one that's been made", true);

    private Rifts() {}

    /** One backrooms block is this many blocks outside. */
    public static final int SCALE = 12;

    // ------------------------------------------------------------------ the blocks

    /** Electromagnetic Sensitive Block: copper coils round an amethyst core. Powered, it shorts out and tears a rift. */
    public static class Sensitive extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

        public Sensitive(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        /** The crack will face you: it runs across your line of sight. */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getClockWise().getAxis());
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, Orientation o, boolean moved) {
            if (level instanceof ServerLevel L && L.hasNeighborSignal(pos)) open(L, pos, state.getValue(AXIS));
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (level instanceof ServerLevel L && !old.is(this) && L.hasNeighborSignal(pos)) open(L, pos, state.getValue(AXIS));
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(4) == 0)
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + r.nextDouble(), pos.getY() + 1.02, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
        }
    }

    /** A rift: a thin crack in the world, light blue and glowing, three blocks tall (PART 0 at the bottom). */
    public static class Rift extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
        private static final VoxelShape X = Block.box(0, 0, 7, 16, 16, 9), Z = Block.box(7, 0, 0, 9, 16, 16);
        private static final DustParticleOptions BLUE = new DustParticleOptions(0x7FE0FF, 1.0f);

        public Rift(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, PART);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        /** Break one part and the whole crack seals. */
        @Override
        protected BlockState updateShape(BlockState s, LevelReader level, ScheduledTickAccess t, BlockPos pos, Direction d, BlockPos np, BlockState n, RandomSource r) {
            int part = s.getValue(PART);
            if (d == Direction.UP && part < 2 && !(n.is(this) && n.getValue(PART) == part + 1)) return Blocks.AIR.defaultBlockState();
            if (d == Direction.DOWN && part > 0 && !(n.is(this) && n.getValue(PART) == part - 1)) return Blocks.AIR.defaultBlockState();
            return s;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier applier, boolean intersects) {
            if (level instanceof ServerLevel L && e instanceof ServerPlayer p) travel(L, p, pos.below(state.getValue(PART)), state.getValue(AXIS));
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            boolean x = s.getValue(AXIS) == Direction.Axis.X;
            double a = (r.nextDouble() - 0.5) * 0.3;
            level.addParticle(BLUE, pos.getX() + 0.5 + (x ? a : 0), pos.getY() + r.nextDouble(), pos.getZ() + 0.5 + (x ? 0 : a), 0, 0, 0);
            if (r.nextInt(6) == 0) level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + r.nextDouble(), pos.getZ() + 0.5,
                    (r.nextDouble() - 0.5) * 0.2, 0, (r.nextDouble() - 0.5) * 0.2);
            if (s.getValue(PART) == 1 && r.nextInt(40) == 0)
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, HUM, SoundSource.BLOCKS, 0.6f, 0.9f + r.nextFloat() * 0.2f, false);
        }
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static final SoundEvent OPEN = sound("block.backrooms.rift.open"), HUM = sound("block.backrooms.rift.hum"),
            TRAVEL = sound("block.backrooms.rift.travel"), FIZZLE = sound("block.backrooms.rift.fizzle");

    public static final Block SENSITIVE = BackroomsMod.register("electromagnetic_sensitive_block", Sensitive::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.COPPER).strength(2.0f, 6.0f).requiresCorrectToolForDrops().lightLevel(s -> 3));
    public static final Block RIFT = net.lal.backrooms.camp.CampGear.bare("rift", Rift::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.AMETHYST).strength(-1.0f, 3_600_000f).noLootTable()
                    .noCollision().noOcclusion().lightLevel(s -> 13).pushReaction(PushReaction.IMMOVEABLE));

    // ------------------------------------------------------------------ opening one

    /** Test hooks. */
    public static int opened, fizzled, travels;

    /** The block shorts out, and a crack opens where it was (if there's room for three blocks of it). */
    public static boolean open(ServerLevel L, BlockPos pos, Direction.Axis axis) {
        if (!room(L, pos, true)) {
            fizzled++;
            L.playSound(null, pos, FIZZLE, SoundSource.BLOCKS, 1.0f, 1.0f);
            L.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.01);
            return false;
        }
        place(L, pos, axis);
        opened++;
        L.playSound(null, pos, OPEN, SoundSource.BLOCKS, 1.6f, 1.0f);
        L.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 60, 0.2, 1.2, 0.2, 0.3);
        L.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 30, 0.1, 1.2, 0.1, 0.05);
        return true;
    }

    private static boolean room(ServerLevel L, BlockPos pos, boolean sensitiveHere) {
        for (int dy = 0; dy < 3; dy++) {
            BlockState s = L.getBlockState(pos.above(dy));
            if (dy == 0 && sensitiveHere && s.is(SENSITIVE)) continue;
            if (!(s.isAir() || s.canBeReplaced())) return false;
        }
        return true;
    }

    private static void place(ServerLevel L, BlockPos pos, Direction.Axis axis) {
        for (int dy = 0; dy < 3; dy++) L.setBlock(pos.above(dy), RIFT.defaultBlockState().setValue(Rift.AXIS, axis).setValue(Rift.PART, dy), Block.UPDATE_CLIENTS);
        for (int dy = 0; dy < 3; dy++) L.updateNeighborsAt(pos.above(dy), RIFT);
    }

    // ------------------------------------------------------------------ going through

    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    public static void travel(ServerLevel from, ServerPlayer p, BlockPos bottom, Direction.Axis axis) {
        if (BackroomsReset.busy) return;
        MinecraftServer server = from.getServer();
        long now = server.overworld().getGameTime();
        Long until = COOLDOWN.get(p.getUUID());
        if (until != null && now < until) return;
        Links links = Links.get(server);
        String[] there = links.partner(key(from.dimension(), bottom));
        ServerLevel to = null;
        BlockPos dest = null;
        Direction.Axis destAxis = axis;
        if (there != null) {
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(there[0])));
            BlockPos q = new BlockPos(Integer.parseInt(there[1]), Integer.parseInt(there[2]), Integer.parseInt(there[3]));
            if (to != null) {
                to.getChunk(q);
                BlockState s = to.getBlockState(q);
                if (s.is(RIFT)) {
                    dest = q;
                    destAxis = s.getValue(Rift.AXIS);
                }
            }
        }
        if (dest == null) {                                                   // no rift at the other end (yet): tear one there
            boolean out = BackroomsDims.isBackrooms(from);
            to = out ? server.overworld() : Level0Dimension.level(server);
            if (to == null) {
                p.sendOverlayMessage(Component.literal("The crack crackles, but it doesn't go anywhere."));
                return;
            }
            dest = out ? outside(to, bottom.getX() * SCALE, bottom.getZ() * SCALE) : inside(to, Math.floorDiv(bottom.getX(), SCALE), Math.floorDiv(bottom.getZ(), SCALE), Level0Dimension.arrivalFloor(bottom.getY()), p.getRandom());
            if (dest == null) {
                p.sendOverlayMessage(Component.literal("The crack crackles, but there's no room on the other side."));
                return;
            }
            place(to, dest, axis);
            links.link(key(from.dimension(), bottom), key(to.dimension(), dest));
        }
        // out in front of it, on whichever side has room, facing away
        Direction n = Direction.fromAxisAndDirection(destAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X, Direction.AxisDirection.POSITIVE);
        if (!to.getBlockState(dest.relative(n)).isAir() || !to.getBlockState(dest.relative(n).above()).isAir()) n = n.getOpposite();
        BlockPos at = dest.relative(n);
        COOLDOWN.put(p.getUUID(), now + 60);
        travels++;
        from.playSound(null, bottom, TRAVEL, SoundSource.PLAYERS, 1.2f, 1.0f);
        LevelLinks.by(p, WAY);
        if (BackroomsDims.isBackrooms(to)) BackroomsDims.send(p, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, n.toYRot());
        else {
            p.teleportTo(to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), n.toYRot(), 0, false);
            p.removeAttached(BackroomsDims.RETURN_POINT);
        }
        to.playSound(null, at, TRAVEL, SoundSource.PLAYERS, 1.2f, 1.0f);
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, false, false));
        p.sendOverlayMessage(Component.literal(BackroomsDims.isBackrooms(to)
                ? "The crack takes you, and lets you go somewhere yellow and humming. Behind you, it's still open."
                : "Out through the crack: air, and sky, and the world. Behind you, it's still open."));
    }

    /** Somewhere in Level 0 near (x, z) (built for you if it isn't yet) with room for a rift and a step in front of it. */
    public static BlockPos inside(ServerLevel L0, int x, int z, int k, RandomSource r) {
        int tx = Math.floorDiv(x, BackroomsGenerator.TILE), tz = Math.floorDiv(z, BackroomsGenerator.TILE);
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        if (!tiles.has(tx, tz))
            BackroomsGenerator.generate(L0, new BlockPos(tx * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2, 65, tz * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2), r, false);
        Integer floor = tiles.floorY(tx, tz);
        if (floor != null && tiles.isV3(tx, tz)) {                             // the Level 0 update: one main floor
            if (!tiles.hasFloor(tx, tz, floor)) BackroomsGenerator.generateFloor(L0, tx, tz, 0, floor, null, r);
        } else if (floor != null && tiles.isV2(tx, tz)) {                      // the Beta 1.0 tower: the floor that matches how high you were
            floor += k * net.lal.backrooms.level0.L0Config.PITCH;
            if (!tiles.hasFloor(tx, tz, floor)) BackroomsGenerator.generateFloor(L0, tx, tz, k, tiles.floorY(tx, tz), null, r);
        }
        int y = floor == null ? 65 : floor + 1;
        int cx = Math.max(tx * BackroomsGenerator.TILE + 3, Math.min(x, (tx + 1) * BackroomsGenerator.TILE - 4));
        int cz = Math.max(tz * BackroomsGenerator.TILE + 3, Math.min(z, (tz + 1) * BackroomsGenerator.TILE - 4));
        for (int rad = 0; rad < 60; rad++)
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != rad) continue;
                    BlockPos q = new BlockPos(cx + dx, y, cz + dz);
                    if (riftable(L0, q)) return q;
                }
        return null;
    }

    /** On the surface near (x, z) out in the world. */
    public static BlockPos outside(ServerLevel L, int x, int z) {
        for (int rad = 0; rad < 12; rad++)
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != rad) continue;
                    L.getChunk((x + dx) >> 4, (z + dz) >> 4);
                    int y = L.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                    BlockPos q = new BlockPos(x + dx, y, z + dz);
                    if (riftable(L, q)) return q;
                }
        return null;
    }

    /** Three blocks of air on solid floor, and a step's room on at least one side. */
    private static boolean riftable(ServerLevel L, BlockPos q) {
        if (!L.getBlockState(q.below()).isFaceSturdy(L, q.below(), Direction.UP) || !L.getFluidState(q).isEmpty()) return false;
        for (int dy = 0; dy < 3; dy++) if (!L.getBlockState(q.above(dy)).isAir()) return false;
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST})
            if (L.getBlockState(q.relative(d)).isAir() && L.getBlockState(q.relative(d).above()).isAir()
                    && L.getBlockState(q.relative(d).below()).isFaceSturdy(L, q.relative(d).below(), Direction.UP)) return true;
        return false;
    }

    static String key(ResourceKey<Level> dim, BlockPos p) {
        return dim.identifier() + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ();
    }

    /** Which rifts are joined to which: "a>b" pairs, kept with the overworld. */
    public static class Links extends SavedData {
        private static final Codec<Links> CODEC = Codec.STRING.listOf().xmap(Links::new, l -> l.entries);
        public static final SavedDataType<Links> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rifts"), Links::new, CODEC, null);
        private final List<String> entries;

        public Links() {
            this(new ArrayList<>());
        }

        private Links(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Links get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }

        public String[] partner(String k) {
            for (String e : entries) {
                String[] ab = e.split(">");
                if (ab[0].equals(k)) return ab[1].split("\\|");
                if (ab[1].equals(k)) return ab[0].split("\\|");
            }
            return null;
        }

        public void link(String a, String b) {
            entries.removeIf(e -> e.startsWith(a + ">") || e.endsWith(">" + a) || e.startsWith(b + ">") || e.endsWith(">" + b));
            entries.add(a + ">" + b);
            setDirty();
        }

        public int count() {
            return entries.size();
        }
    }

    public static void clear() {
        COOLDOWN.clear();
    }

    public static void init() {}
}
