package net.lal.backrooms.studio;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Studio's objects (tools/make_studio3.py). That script writes the models and data/backrooms/studio_props.json, the list of every object with its parts and their
 * hitboxes, and this class registers a block for each from the list: so a model and its hitbox always come from the same boxes. An object bigger than a block is one block
 * with a PART for each block it fills. All are indestructible.
 */
public final class StudioProps {
    private StudioProps() {}

    /** Where a part is (blocks from the first one, for an object facing north) and its box, in pixels. */
    public record Part(int x, int y, int z, double[] box) {}

    public record Spec(String name, String group, boolean solid, int light, List<Part> parts) {}

    private static final Map<String, Block> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, Spec> SPECS = new LinkedHashMap<>();
    private static final Set<Block> SPEAKERS = new HashSet<>();

    /** Handed to the block's constructor by way of here: a block makes its states before its own fields are set. */
    static {
        try (var in = new InputStreamReader(StudioProps.class.getResourceAsStream("/data/backrooms/studio_props.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                List<Part> parts = new java.util.ArrayList<>();
                for (var q : o.getAsJsonArray("parts")) {
                    JsonArray a = q.getAsJsonArray();
                    double[] b = new double[6];
                    for (int k = 0; k < 6; k++) b[k] = a.get(3 + k).getAsDouble();
                    parts.add(new Part(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), b));
                }
                Spec s = new Spec(o.get("name").getAsString(), o.get("group").getAsString(), o.get("solid").getAsBoolean(), o.get("light").getAsInt(), List.copyOf(parts));
                var props = indestructible(MapColor.COLOR_BLACK, s.group.equals("speaker") || s.name.contains("rack") ? SoundType.METAL : SoundType.WOOD).noOcclusion().lightLevel(st -> s.light);
                if (!s.solid) props = props.noCollision();
                Block b = register(s.name, p -> s.group.equals("turning") ? new Turning(p, s) : s.parts.size() > 1 ? new Big(p, s) : new Prop(p, s), props);
                BY_NAME.put(s.name.substring("studio_".length()), b);
                SPECS.put(s.name.substring("studio_".length()), s);
                if (s.group.equals("speaker") && !s.name.endsWith("amp")) SPEAKERS.add(b);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("studio_props.json", e);
        }
    }

    public static final Block CABLE = register("studio_cable", Cable::new, indestructible(MapColor.COLOR_BLACK, SoundType.WOOL).noOcclusion().noCollision());
    public static final Block MIRROR = register("studio_mirror", Mirror::new, indestructible(MapColor.COLOR_GRAY, SoundType.GLASS));
    public static final Block MESH = register("studio_mesh", p -> new IronBarsBlock(p) {}, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block SWITCH = register("studio_switch", Switch::new, indestructible(MapColor.SNOW, SoundType.STONE).noOcclusion().noCollision());
    public static final Block DOOR = register("studio_door", p -> new DoorBlock(BlockSetType.OAK, p) {}, indestructible(MapColor.SNOW, SoundType.WOOD).noOcclusion());
    public static final Block DOOR_LOCKED = register("studio_door_locked", ShutDoor::new, indestructible(MapColor.SNOW, SoundType.WOOD).noOcclusion());
    public static final Block DOOR_FIRE = register("studio_door_fire", ShutDoor::new, indestructible(MapColor.COLOR_RED, SoundType.METAL).noOcclusion());

    public static final BlockEntityType<Turner> TURNER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_turner"),
            FabricBlockEntityTypeBuilder.create(Turner::new, get("fan"), get("fan_big"), get("placard")).build());

    public static void init() {}

    public static Block get(String name) {
        Block b = BY_NAME.get(name);
        if (b == null) throw new IllegalArgumentException("no Studio object called " + name);
        return b;
    }

    public static Spec spec(String name) {
        return SPECS.get(name);
    }

    public static Set<String> names() {
        return SPECS.keySet();
    }

    /** Anything in the Studio that sound comes out of. */
    public static boolean isSpeaker(BlockState s) {
        return s.is(StudioBlocks.SPEAKER) || SPEAKERS.contains(s.getBlock());
    }

    /** Pieces that only exist to be drawn (a fan's blades): not in the creative tab. */
    public static boolean hidden(Block b) {
        return b instanceof Prop p && p.spec.group.equals("hidden");
    }

    /** Where a part lies for an object that faces {@code f}, from its first block. */
    public static BlockPos offset(Part p, Direction f) {
        return switch (f) {
            case SOUTH -> new BlockPos(-p.x, p.y, -p.z);
            case EAST -> new BlockPos(-p.z, p.y, p.x);
            case WEST -> new BlockPos(p.z, p.y, -p.x);
            default -> new BlockPos(p.x, p.y, p.z);
        };
    }

    public static BlockState state(String name, Direction f, int part) {
        BlockState s = get(name).defaultBlockState().setValue(StudioBlocks.Facing.FACING, f);
        return s.getBlock() instanceof Big ? s.setValue(Big.PART, part) : s;
    }

    // ------------------------------------------------------------------ the blocks

    /** An object in one block. */
    public static class Prop extends StudioBlocks.Facing {
        public final Spec spec;
        final Map<Direction, VoxelShape[]> shapes = new EnumMap<>(Direction.class);

        public Prop(BlockBehaviour.Properties p, Spec spec) {
            super(p);
            this.spec = spec;
            for (Direction d : Direction.Plane.HORIZONTAL)
                shapes.put(d, spec.parts.stream().map(q -> StudioShapes.turned(d, q.box[0], q.box[1], q.box[2], q.box[3], q.box[4], q.box[5])).toArray(VoxelShape[]::new));
        }

        int part(BlockState s) {
            return 0;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getClickedFace().getAxis().isHorizontal() ? c.getClickedFace() : c.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING, f);
        }

        /** What can be picked up, and what can be looked through. */
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            boolean tape = spec.name.equals("studio_tape") || spec.name.equals("studio_tape_desk"), sheet = spec.name.equals("studio_paper");
            boolean lamp = StudioNoise.isLamp(spec.name), shutter = spec.name.equals("studio_shutter");
            if (!tape && !sheet && !lamp && !shutter && !StudioTapes.holds(spec.name)) return InteractionResult.PASS;
            if (l instanceof ServerLevel L && p instanceof net.minecraft.server.level.ServerPlayer sp) {
                BlockPos first = pos.subtract(offset(spec.parts.get(part(s)), s.getValue(FACING)));
                if (lamp) StudioNoise.lamp(L, first, spec, s.getValue(FACING));
                else if (shutter) StudioDock.use(L, first, s.getValue(FACING));
                else if (tape) StudioTapes.take(L, pos, sp);
                else if (sheet) StudioTapes.sheet(L, pos, sp);
                else {
                    L.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.25f, 0.8f);
                    if (!StudioTapes.search(L, first, sp)) sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal(spec.name.startsWith("studio_deck_wall") ? "All of these are still copying." : spec.name.startsWith("studio_tape_shelf") ? "Empty boxes, all of these." : "Nothing in here."));
                }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING))[part(s)];
        }
    }

    /** An object that fills several blocks. */
    public static class Big extends Prop {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 11);

        public Big(BlockBehaviour.Properties p, Spec spec) {
            super(p, spec);
            registerDefaultState(defaultBlockState().setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART);
        }

        @Override
        int part(BlockState s) {
            return Math.min(s.getValue(PART), spec.parts.size() - 1);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = super.getStateForPlacement(c);
            for (Part q : spec.parts) if (!c.getLevel().getBlockState(c.getClickedPos().offset(offset(q, s.getValue(FACING)))).canBeReplaced()) return null;
            return s;
        }

        @Override
        public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity by, ItemStack st) {
            for (int k = 1; k < spec.parts.size(); k++) l.setBlock(pos.offset(offset(spec.parts.get(k), s.getValue(FACING))), s.setValue(PART, k), Block.UPDATE_ALL);
        }

        @Override
        public BlockState playerWillDestroy(Level l, BlockPos pos, BlockState s, Player p) {
            BlockPos first = pos.subtract(offset(spec.parts.get(part(s)), s.getValue(FACING)));
            for (int k = 0; k < spec.parts.size(); k++) {
                BlockPos q = first.offset(offset(spec.parts.get(k), s.getValue(FACING)));
                if (!q.equals(pos) && l.getBlockState(q).equals(s.setValue(PART, k))) l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            return super.playerWillDestroy(l, pos, s, p);
        }
    }

    /** A thing that turns, slowly (fans, the hanging placards): its still part is the block, the rest is drawn by the client. */
    public static class Turning extends Prop implements EntityBlock {
        public Turning(BlockBehaviour.Properties p, Spec spec) {
            super(p, spec);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return new Turner(pos, s);
        }
    }

    public static class Turner extends BlockEntity {
        public Turner(BlockPos pos, BlockState s) {
            super(TURNER, pos, s);
        }
    }

    /** Black cable lying on the floor: joined to the cable (or the speaker) on each side that says so. */
    public static class Cable extends Block {
        public static final BooleanProperty N = BlockStateProperties.NORTH, E = BlockStateProperties.EAST, S = BlockStateProperties.SOUTH, W = BlockStateProperties.WEST;
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

        public Cable(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(N, false).setValue(E, false).setValue(S, false).setValue(W, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(N, E, S, W);
        }

        public static BooleanProperty side(Direction d) {
            return switch (d) { case NORTH -> N; case EAST -> E; case SOUTH -> S; default -> W; };
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = defaultBlockState();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState o = c.getLevel().getBlockState(c.getClickedPos().relative(d));
                s = s.setValue(side(d), o.is(this) || isSpeaker(o));
            }
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            return d.getAxis().isHorizontal() && ns.is(this) ? s.setValue(side(d), true) : s;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }
    }

    /**
     * A mirror wall's panel: ROW 0 the top to 3 the bottom, SECOND the right half of a pane. The game cannot reflect a room, so it is a dark gloss with a faint blurred room
     * painted in it, stained at the bottom. FIGURE: there is somebody in it.
     */
    public static class Mirror extends StudioBlocks.Facing {
        public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 3);
        public static final BooleanProperty SECOND = BooleanProperty.create("second"), FIGURE = BooleanProperty.create("figure");

        public Mirror(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(ROW, 1).setValue(SECOND, false).setValue(FIGURE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ROW, SECOND, FIGURE);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getHorizontalDirection().getOpposite();
            BlockPos p = c.getClickedPos();
            BlockState s = defaultBlockState().setValue(FACING, f), below = c.getLevel().getBlockState(p.below()), left = c.getLevel().getBlockState(p.relative(f.getClockWise()));
            if (below.is(this)) return s.setValue(ROW, Math.max(0, below.getValue(ROW) - 1)).setValue(SECOND, below.getValue(SECOND));
            return s.setValue(ROW, 3).setValue(SECOND, left.is(this) && !left.getValue(SECOND));
        }
    }

    /** A room's light switch (see {@link StudioLights}). */
    public static class Switch extends StudioShapes.Flat {
        public static final BooleanProperty ON = BlockStateProperties.POWERED;

        public Switch(BlockBehaviour.Properties p) {
            super(p, 6, 5, 10, 11, 1.4);
            registerDefaultState(defaultBlockState().setValue(ON, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ON);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L) StudioLights.flick(L, pos, s);
            return InteractionResult.SUCCESS;
        }
    }

    /** A door that does not open: it rattles. */
    public static class ShutDoor extends DoorBlock {
        public ShutDoor(BlockBehaviour.Properties p) {
            super(BlockSetType.IRON, p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (!l.isClientSide()) l.playSound(null, pos, s.is(DOOR_FIRE) ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.35f, 0.6f);
            return InteractionResult.SUCCESS;
        }
    }
}
