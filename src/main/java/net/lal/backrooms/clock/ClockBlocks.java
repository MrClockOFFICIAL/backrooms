package net.lal.backrooms.clock;


import static net.lal.backrooms.BackroomsMod.register;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The two blocks that lead to the Clock Dimension (9 Dec, the author's idea; textures from tools/make_clock.py).
 * Shielded Anomalous Alloy sits in a chest in Oosna's den: a dark, cracked, humming lump with light leaking out [ANSWER 30 Dec]. Broken, it
 * leaves a tear ({@link #CLOCK_CRACK}), tall and glassy, that you can see the town through and walk into. The client draws it (client/Tear).
 */
public final class ClockBlocks {
    private ClockBlocks() {}

    /** The suburbs' own ground, roads, lamps and tunnels break like stone [ANSWER 12 Dec: "blocks in the clockwork suburbs should be destructible"]; they drop nothing. */
    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties soft(MapColor color, net.minecraft.world.level.block.SoundType sound) {
        return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(2.0F, 6.0F).noLootTable();
    }

    public static final SoundEvent HUM = sound("block.backrooms.alloy_hum"), CRACK_OPEN = sound("block.backrooms.crack_open");

    public static final Block SHIELDED_ALLOY = register("shielded_anomalous_alloy", AlloyBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.NETHERITE_BLOCK).strength(4.0F, 30.0F).lightLevel(s -> 8).noOcclusion().noLootTable());
    public static final Block CLOCK_CRACK = register("clock_crack", CrackBlock::new,
            net.lal.backrooms.BackroomsMod.indestructible(MapColor.COLOR_BLACK, SoundType.AMETHYST).noOcclusion().noCollision().lightLevel(s -> 11));

    /** Nothing in them but where they are: so that the client knows what to draw there. */
    public static class Drawn extends net.minecraft.world.level.block.entity.BlockEntity {
        /** The client's game time when it first saw this. */
        public long since = -1;
        public Drawn(BlockPos p, BlockState s) { super(s.is(CLOCK_CRACK) ? TEAR : GEAR, p, s); }
    }
    public static final net.minecraft.world.level.block.entity.BlockEntityType<Drawn> TEAR = drawn("clock_crack", CLOCK_CRACK), GEAR = drawn("town_duct_gear", TownBlocks.get("duct_gear"));

    private static net.minecraft.world.level.block.entity.BlockEntityType<Drawn> drawn(String n, Block b) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n), net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.<Drawn>create(Drawn::new, b).build());
    }

    /** The suburbs' own green lawn, foliage, lamp pole and street lamp (tools/make_suburb.py): untinted, so the grey biome cannot dull them. */
    public static final Block SUBURB_GRASS = register("suburb_grass", Block::new, soft(MapColor.GRASS, SoundType.GRASS));
    public static final Block SUBURB_FOLIAGE = register("suburb_foliage", Block::new, soft(MapColor.PLANT, SoundType.GRASS));
    public static final Block LAMP_POLE = register("street_lamp_pole", p -> new Slim(p, 5, 11), soft(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block STREET_LAMP = register("street_lamp", Lamp::new, soft(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(Lamp.LIT) ? 15 : 0));

    /** The "photo" set (tools/make_suburb.py): road, sidewalk and worn paint are unbreakable ground; the wall surfaces break like stone. */
    public static final Block ASPHALT = register("suburb_road_asphalt", Block::new, soft(MapColor.COLOR_BLACK, SoundType.STONE));
    public static final Block SIDEWALK = register("suburb_road_sidewalk", Block::new, soft(MapColor.STONE, SoundType.STONE));
    public static final Block ROAD_LINE = register("suburb_road_line", Block::new, soft(MapColor.COLOR_YELLOW, SoundType.STONE));
    public static final Block STUCCO = register("suburb_wall_stucco", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).sound(SoundType.STONE).strength(2.0F, 6.0F));
    public static final Block BRICK = register("suburb_wall_brick", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).sound(SoundType.STONE).strength(2.0F, 6.0F));
    public static final Block SIDING = register("suburb_wall_siding", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.STONE).strength(2.0F, 6.0F));

    /** A loose sheet in the suburbs: take it to read it (the Clock Dimension's papers, rdd/Lore place "clock"). */
    public static final Block PAPER = register("clock_paper", p -> new net.lal.backrooms.dreamworld.DreamPaper(p) {
        @Override
        protected String place() {
            return net.lal.backrooms.rdd.Lore.CLOCK;
        }
    }, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.WOOL).noCollision().instabreak().noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));

    public static final Block TUNNEL_WALL = register("tunnel_wall", Block::new, soft(MapColor.STONE, SoundType.STONE));
    public static final Block TUNNEL_FLOOR = register("tunnel_floor", Block::new, soft(MapColor.STONE, SoundType.METAL));
    public static final Block TUNNEL_LIGHT = register("tunnel_light", Block::new, soft(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15));
    public static final Block TUNNEL_PIPE = register("tunnel_pipe", PipeBlock::new, soft(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision());

    /** More tunnel detail (all plain blocks, textures from tools/make_suburb.py): looked up by name, e.g. {@code tunnel("wall_panel")}. */
    private static final java.util.Map<String, Block> TUNNEL = new java.util.HashMap<>();
    static {
        for (String n : new String[]{"wall_panel", "wall_hazard", "wall_rust", "wall_moss", "vent", "valve", "wall_sign_a", "wall_sign_b", "wall_warning", "puddle", "drain", "floor_hazard", "light_dead", "crate"})
            TUNNEL.put(n, register("tunnel_" + n, Block::new, soft(MapColor.STONE, n.equals("crate") ? SoundType.WOOD : SoundType.STONE)));
    }
    public static final Block TUNNEL_TRAY = register("tunnel_tray", p -> new PipeBlock(p, Block.box(2, 13, 0, 14, 16, 16), Block.box(0, 13, 2, 16, 16, 14)), soft(MapColor.METAL, SoundType.METAL).noOcclusion().noCollision());

    public static Block tunnel(String n) {
        return TUNNEL.get(n);
    }

    /** A steel pipe run along the X or Z axis (the model is a box 8 px thick, rotated by the blockstate). */
    public static class PipeBlock extends Block {
        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
        private final VoxelShape zShape, xShape;

        public PipeBlock(Properties p) {
            this(p, Block.box(4, 4, 0, 12, 12, 16), Block.box(0, 4, 4, 16, 12, 12));
        }

        public PipeBlock(Properties p, VoxelShape z, VoxelShape x) {
            super(p);
            zShape = z;
            xShape = x;
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? xShape : zShape;
        }
    }

    /** A post-shaped block: a square column from {@code lo} to {@code hi} pixels. */
    /** The street lamp: lit by night (ClockNight switches it), dark by day. */
    public static class Lamp extends Slim {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

        public Lamp(Properties p) {
            super(p, 3, 13);
            registerDefaultState(stateDefinition.any().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(LIT);
        }
    }

    public static class Slim extends Block {
        private final VoxelShape shape;

        public Slim(Properties p, int lo, int hi) {
            super(p);
            shape = Block.box(lo, 0, lo, hi, 16, hi);
        }

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) {
            return shape;
        }
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        // broken by a player: nothing drops, and a crack opens where it was
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (!state.is(SHIELDED_ALLOY) || !(level instanceof ServerLevel L)) return;
            L.setBlock(pos, CLOCK_CRACK.defaultBlockState(), 3);
            L.playSound(null, pos, CRACK_OPEN, SoundSource.BLOCKS, 1.0f, 1.0f);
        });
    }

    /** It hums, now and then, for anyone near it: the sound is made on the client. */
    public static class AlloyBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 15, 15);

        public AlloyBlock(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(45) == 0)
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, HUM, SoundSource.BLOCKS, 0.55f, 0.92f + r.nextFloat() * 0.16f, false);
            if (r.nextInt(6) == 0) level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + .2 + r.nextDouble() * .6, pos.getY() + .5 + r.nextDouble() * .5, pos.getZ() + .2 + r.nextDouble() * .6, 0, .012, 0);
        }
    }

    /** The way in: no collision, walk into it. */
    public static class CrackBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Drawn(p, s); }

        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
        /** 9: a whole tear, three blocks tall, from its foot; 0: the foot of the great one in the soldiers' machine; 1: a part of that one that shows nothing itself. */
        public static final net.minecraft.world.level.block.state.properties.IntegerProperty TILE = net.minecraft.world.level.block.state.properties.IntegerProperty.create("tile", 0, 9);

        public CrackBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(TILE, 9));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, TILE);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier fx, boolean b) {
            if (entity instanceof ServerPlayer sp && !sp.isSpectator() && level instanceof ServerLevel L) ClockDimension.step(sp, L, pos);
        }
    }
}
