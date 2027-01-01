package net.lal.backrooms.offices;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioProps.Part;
import net.lal.backrooms.studio.StudioShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Office Floors' objects (tools/make_offices2.py), made as the Studio's are: data/backrooms/office_props.json lists every one with its parts and their boxes, so a model and its
 * hitbox always match. Also the doors, the cubicles' walls and the sunken carpet. All are indestructible.
 */
public final class OfficeProps {
    public static final net.lal.backrooms.LevelLinks.Link ROOF = net.lal.backrooms.LevelLinks.way("roof_door", "offices", "overworld", "A door on the top floor", "1 stair core in 40", false);

    private OfficeProps() {}

    private static final Map<String, Block> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, StudioProps.Spec> SPECS = new LinkedHashMap<>();

    static {
        try (var in = new InputStreamReader(OfficeProps.class.getResourceAsStream("/data/backrooms/office_props.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                List<Part> parts = new ArrayList<>();
                for (var q : o.getAsJsonArray("parts")) {
                    JsonArray a = q.getAsJsonArray();
                    double[] b = new double[6];
                    for (int k = 0; k < 6; k++) b[k] = a.get(3 + k).getAsDouble();
                    parts.add(new Part(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), b));
                }
                StudioProps.Spec s = new StudioProps.Spec(o.get("name").getAsString(), o.get("group").getAsString(), o.get("solid").getAsBoolean(), o.get("light").getAsInt(), List.copyOf(parts));
                String n = s.name().substring(3);
                boolean metal = s.group().equals("files") || s.group().equals("rack") || n.contains("cupboard") || n.contains("locker") || n.contains("vending") || n.contains("radiator") || n.contains("trolley");
                boolean soft = n.contains("chair") || n.contains("sofa") || n.contains("plant") || n.contains("box") || n.contains("roll");
                var props = indestructible(MapColor.COLOR_LIGHT_GRAY, metal ? SoundType.METAL : soft ? SoundType.WOOL : SoundType.WOOD).noOcclusion().lightLevel(st -> s.light());
                if (!s.solid()) props = props.noCollision();
                Block b = register(s.name(), p -> s.parts().size() > 1 ? new Big(p, s) : new Prop(p, s), props);
                BY_NAME.put(n, b);
                SPECS.put(n, s);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("office_props.json", e);
        }
    }

    public static final Block PARTITION = wall("grey", false), PARTITION_TOP = wall("grey", true), PARTITION_CREAM = wall("cream", false), PARTITION_CREAM_TOP = wall("cream", true);
    /** The floors and walls of the newer areas [ANSWER 23 Dec]. */
    public static final Block LINO = floor("lino", MapColor.QUARTZ, SoundType.STONE), QUARRY = floor("quarry", MapColor.TERRACOTTA_RED, SoundType.STONE), RUBBER = floor("rubber", MapColor.COLOR_BLACK, SoundType.WOOL),
            CARPET_ORANGE = floor("carpet_orange", MapColor.COLOR_ORANGE, SoundType.WOOL), GARAGE = floor("garage_floor", MapColor.STONE, SoundType.STONE), HAZARD = floor("hazard", MapColor.COLOR_YELLOW, SoundType.STONE),
            TERRAZZO = floor("terrazzo", MapColor.QUARTZ, SoundType.STONE), WALL_SEVENTIES = floor("wall_seventies", MapColor.WOOD, SoundType.WOOD), WALL_STRIPES = floor("wall_stripes", MapColor.SAND, SoundType.WOOD),
            SKYLIGHT = register("of_skylight", Block::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15)), WET = register("of_wet", Block::new, indestructible(MapColor.WATER, SoundType.WOOL)),
            LINE = register("of_garage_line", net.minecraft.world.level.block.RotatedPillarBlock::new, indestructible(MapColor.STONE, SoundType.STONE)),
            BALUSTRADE = register("of_balustrade", p -> new StudioShapes.Partition(p, false), indestructible(MapColor.METAL, SoundType.GLASS).noOcclusion());

    private static Block floor(String n, MapColor c, net.minecraft.world.level.block.SoundType s) { return register("of_" + n, Block::new, indestructible(c, s)); }

    public static final Block SUNK = register("of_sunk", Sunk::new, indestructible(MapColor.SAND, SoundType.WOOL));
    public static final Block DOOR_WOOD = door("wood", SoundType.WOOD), DOOR_RED = door("red", SoundType.WOOD), DOOR_GLASS = door("glass", SoundType.GLASS), DOOR_FIRE = door("fire", SoundType.METAL);
    public static final Block SHUT_WOOD = shut("wood"), SHUT_RED = shut("red"), SHUT_GLASS = shut("glass"), SHUT_FIRE = shut("fire");

    public static final Block LIFT_DOOR = register("of_lift_door", LiftDoor::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block DOOR_ROOF = register("of_door_roof", RoofDoor::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    /** The Window's view: VARIANT the pane's column in the painting, HIGH the upper row. */
    public static final Block VIEW = register("of_window_view", View::new, indestructible(MapColor.COLOR_GRAY, SoundType.GLASS).lightLevel(s -> 8));

    /** One block of a lift's doors, for a landing that looks south: a is -1, 0 or 1 across. */
    public static BlockState liftDoor(int a, boolean high) {
        return LIFT_DOOR.defaultBlockState().setValue(LiftDoor.COL, a + 1).setValue(LiftDoor.HIGH, high);
    }

    /** A lift's sliding doors, three across and two high. Open, there's only the edge of them. */
    public static class LiftDoor extends Block {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty OPEN = net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, HIGH = net.minecraft.world.level.block.state.properties.BooleanProperty.create("high");
        public static final IntegerProperty COL = IntegerProperty.create("col", 0, 2);
        private static final VoxelShape SHUT = Block.box(0, 0, 6, 16, 16, 10), LEFT = Block.box(0, 0, 6, 1.5, 16, 10), RIGHT = Block.box(14.5, 0, 6, 16, 16, 10);

        public LiftDoor(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(HIGH, false).setValue(COL, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN, HIGH, COL); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return !s.getValue(OPEN) ? SHUT : s.getValue(COL) == 0 ? LEFT : s.getValue(COL) == 2 ? RIGHT : net.minecraft.world.phys.shapes.Shapes.empty();
        }
    }

    /** The one door on the top floor that is a way out [ANSWER 23 Dec]. */
    public static class RoofDoor extends DoorBlock {
        public RoofDoor(BlockBehaviour.Properties p) { super(BlockSetType.IRON, p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (p instanceof net.minecraft.server.level.ServerPlayer sp && Offices.in(l, pos.getY())) {
                l.playSound(null, pos, net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, .8f, .8f);
                net.lal.backrooms.LevelLinks.by(sp, ROOF);
                net.lal.backrooms.BackroomsDims.leave(sp);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class View extends Block {
        public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 7);
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty HIGH = LiftDoor.HIGH;
        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction> FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

        public View(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(VARIANT, 0).setValue(HIGH, false).setValue(FACING, Direction.NORTH)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(VARIANT, HIGH, FACING); }
    }

    private static Block wall(String c, boolean top) {
        return register("of_partition_" + c + (top ? "_top" : ""), p -> new StudioShapes.Partition(p, top), indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.WOOL).noOcclusion());
    }

    private static Block door(String n, net.minecraft.world.level.block.SoundType s) {
        return register("of_door_" + n, p -> new DoorBlock(BlockSetType.OAK, p) {}, indestructible(MapColor.WOOD, s).noOcclusion());
    }

    private static Block shut(String n) {
        return register("of_door_" + n + "_shut", StudioProps.ShutDoor::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    }

    public static void init() {}

    public static Block get(String name) {
        Block b = BY_NAME.get(name);
        if (b == null) throw new IllegalArgumentException("no office object called " + name);
        return b;
    }

    public static StudioProps.Spec spec(String name) { return SPECS.get(name); }

    public static java.util.Set<String> names() { return BY_NAME.keySet(); }

    /** An object's name if a block is one of them, or null. */
    public static String name(BlockState s) {
        return s.getBlock() instanceof StudioProps.Prop p && p.spec.name().startsWith("of_") ? p.spec.name().substring(3) : null;
    }

    public static BlockState state(String name, Direction f, int part) {
        BlockState s = get(name).defaultBlockState().setValue(Prop.FACING, f);
        return s.getBlock() instanceof Big ? s.setValue(Big.PART, part) : s;
    }

    public static class Prop extends StudioProps.Prop {
        public Prop(BlockBehaviour.Properties p, StudioProps.Spec s) { super(p, s); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            return OfficeThings.use(spec, s, l, pos, p, hit.getLocation());
        }
    }

    public static class Big extends StudioProps.Big {
        public Big(BlockBehaviour.Properties p, StudioProps.Spec s) { super(p, s); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            return OfficeThings.use(spec, s, l, pos.subtract(StudioProps.offset(spec.parts().get(Math.min(s.getValue(PART), spec.parts().size() - 1)), s.getValue(FACING))), p, hit.getLocation());
        }
    }

    /** Carpet that has sunk by DEPTH eighths of a block. */
    public static class Sunk extends Block {
        public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, 7);
        private static final VoxelShape[] SHAPES = java.util.stream.IntStream.range(0, 8).mapToObj(k -> Block.box(0, 0, 0, 16, 16 - k, 16)).toArray(VoxelShape[]::new);

        public Sunk(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(DEPTH, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(DEPTH); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(DEPTH)]; }
    }
}
