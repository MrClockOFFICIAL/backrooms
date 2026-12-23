package net.lal.backrooms.pools;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioProps.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Poolrooms' objects (tools/make_pools4.py), made as the Studio's are: data/backrooms/pool_props.json lists every object with its parts and their boxes, so a model and its
 * hitbox always match. An object bigger than a block is one block with a PART for each block it fills. All are indestructible and all can stand in water.
 */
public final class PoolProps {
    private PoolProps() {}

    private static final Map<String, Block> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, StudioProps.Spec> SPECS = new LinkedHashMap<>();

    static {
        try (var in = new InputStreamReader(PoolProps.class.getResourceAsStream("/data/backrooms/pool_props.json"), StandardCharsets.UTF_8)) {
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
                boolean soft = n.contains("towel") || n.contains("noodle") || n.contains("bag") || n.contains("backpack") || n.contains("duck") || n.contains("ring") || n.contains("board");
                var props = indestructible(MapColor.SNOW, soft ? BlockSoundSets.WOOL : n.contains("tile") || n.contains("counter") ? BlockSoundSets.STONE : n.contains("bench") || n.contains("desk") ? BlockSoundSets.WOOD : BlockSoundSets.METAL)
                        .noOcclusion().lightLevel(st -> s.light());
                if (!s.solid()) props = props.noCollision();
                Block b = register(s.name(), p -> s.parts().size() > 1 ? new Big(p, s) : new Prop(p, s), props);
                BY_NAME.put(n, b);
                SPECS.put(n, s);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("pool_props.json", e);
        }
    }

    public static final Block BARE = register("po_bare", Block::new, indestructible(MapColor.STONE, BlockSoundSets.STONE)), PAD = register("po_pad", Block::new, indestructible(MapColor.SAND, BlockSoundSets.WOOL)),
            CASING = register("po_casing", Block::new, indestructible(MapColor.COLOR_CYAN, BlockSoundSets.METAL));
    public static final List<Block> ANIMALS = List.of(animal("fish"), animal("duck"), animal("whale"), animal("turtle"));
    public static final Block DOOR = register("po_door", p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p) {}, indestructible(MapColor.SNOW, BlockSoundSets.WOOD).noOcclusion());
    public static final Block DOOR_ONEWAY = register("po_door_oneway", OneWay::new, indestructible(MapColor.SNOW, BlockSoundSets.WOOD).noOcclusion());
    /** Whole blocks and doors, for the creative tab. */
    public static final List<Block> CUBES = List.of(BARE, PAD, CASING, ANIMALS.get(0), ANIMALS.get(1), ANIMALS.get(2), ANIMALS.get(3), DOOR, DOOR_ONEWAY);

    private static Block animal(String n) {
        return register("po_animal_" + n, Block::new, indestructible(MapColor.SNOW, BlockSoundSets.STONE));
    }

    public static void init() {}

    public static Block get(String name) {
        Block b = BY_NAME.get(name);
        if (b == null) throw new IllegalArgumentException("no Poolrooms object called " + name);
        return b;
    }

    public static StudioProps.Spec spec(String name) {
        return SPECS.get(name);
    }

    public static java.util.Collection<Block> all() {
        return BY_NAME.values();
    }

    public static java.util.Set<String> names() {
        return BY_NAME.keySet();
    }

    public static BlockState state(String name, Direction f, int part, boolean wet) {
        BlockState s = get(name).defaultBlockState().setValue(Prop.FACING, f).setValue(Prop.WATERLOGGED, wet);
        return s.getBlock() instanceof Big ? s.setValue(Big.PART, part) : s;
    }

    // ------------------------------------------------------------------ the blocks

    /** An object in one block. */
    public static class Prop extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED, ON = BlockStateProperties.POWERED;
        public final StudioProps.Spec spec;
        final String name;
        final Map<Direction, VoxelShape[]> shapes = new EnumMap<>(Direction.class);

        public Prop(BlockBehaviour.Properties p, StudioProps.Spec spec) {
            super(p);
            this.spec = spec;
            name = spec.name().substring(3);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false).setValue(ON, false));
            for (Direction d : Direction.Plane.HORIZONTAL)
                shapes.put(d, spec.parts().stream().map(q -> turned(d, q.box())).toArray(VoxelShape[]::new));
        }

        private static VoxelShape turned(Direction f, double[] q) {
            return switch (f) {
                case SOUTH -> Block.box(16 - q[3], q[1], 16 - q[5], 16 - q[0], q[4], 16 - q[2]);
                case EAST -> Block.box(16 - q[5], q[1], q[0], 16 - q[2], q[4], q[3]);
                case WEST -> Block.box(q[2], q[1], 16 - q[3], q[5], q[4], 16 - q[0]);
                default -> Block.box(q[0], q[1], q[2], q[3], q[4], q[5]);
            };
        }

        int part(BlockState s) {
            return 0;
        }

        /** The object's first block, from any of its blocks. */
        BlockPos first(BlockState s, BlockPos pos) {
            return pos.subtract(StudioProps.offset(spec.parts().get(part(s)), s.getValue(FACING)));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, WATERLOGGED, ON);
        }

        @Override
        protected FluidState getFluidState(BlockState s) {
            return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(s);
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos pos, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            if (s.getValue(WATERLOGGED)) t.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(l));
            return super.updateShape(s, l, t, pos, d, np, ns, r);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getClickedFace().getAxis().isHorizontal() ? c.getClickedFace() : c.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING, f).setValue(WATERLOGGED, c.getLevel().getFluidState(c.getClickedPos()).is(Fluids.WATER));
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING))[part(s)];
        }

        // ---- what some of them do

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            boolean search = spec.group().equals("search");
            if (!search && !switch (name) {
                case "phone", "radio", "telephone", "shower", "tap", "sink", "logbook", "emergency_stop", "vending", "photo" -> true;
                default -> false;
            }) return InteractionResult.PASS;
            if (!(l instanceof ServerLevel L) || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
            BlockPos at = first(s, pos);
            RandomSource r = L.getRandom();
            if (search) {
                boolean office = name.equals("shelf") || name.equals("bin");
                if (Poolrooms.used(L, at)) sp.sendOverlayMessage(Component.literal("Nothing else in here."));
                else {
                    Poolrooms.use(L, at);
                    List<ItemStack> got = PoolBlocks.lost(r);
                    if (office) got.addAll(PoolBlocks.lost(r));
                    for (ItemStack st : got) if (!sp.getInventory().add(st)) sp.spawnAtLocation(L, st);
                    L.playSound(null, pos, net.lal.backrooms.Snd.WOOL_BREAK, SoundSource.BLOCKS, 0.8f, 1.1f);
                    sp.sendOverlayMessage(Component.literal(office ? "Other people's things. You take what you can use." : "Someone packed this for one afternoon."));
                }
                return InteractionResult.SUCCESS;
            }
            switch (name) {
                case "phone" -> {
                    String n = net.lal.backrooms.momo.phone.PhoneSupport.number();
                    sp.sendOverlayMessage(Component.literal(n != null ? "1 missed call: " + n : s.getValue(ON) ? "1 missed call. You don't know the number." : "It's dead. The glow is only the light in here."));
                }
                case "radio", "shower", "tap", "sink" -> {
                    boolean on = !s.getValue(ON);
                    for (Part q : spec.parts()) {
                        BlockPos w = at.offset(StudioProps.offset(q, s.getValue(FACING)));
                        BlockState t = L.getBlockState(w);
                        if (t.is(this)) L.setBlock(w, t.setValue(ON, on), Block.UPDATE_CLIENTS);
                    }
                    L.playSound(null, pos, net.minecraft.sounds.SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, on ? 1.3f : 1.0f);
                    if (on) {
                        sound(L, at, r);
                        L.scheduleTick(at, this, name.equals("radio") ? 160 : 60);
                    }
                    if (name.equals("shower") && on) p.clearFire();
                }
                case "telephone" -> {
                    int u = r.nextInt(100);
                    if (u < 4) L.playSound(null, pos, PoolSounds.PHONE_VOICE, SoundSource.BLOCKS, 0.7f, 1f);
                    else if (u < 60) L.playSound(null, pos, PoolSounds.PHONE_TONE, SoundSource.BLOCKS, 0.6f, 1f);
                    else sp.sendOverlayMessage(Component.literal("Nothing. Not even a tone."));
                }
                case "logbook" -> {
                    if (Poolrooms.used(L, at)) sp.sendOverlayMessage(Component.literal("The rest of the pages are blank."));
                    else {
                        Poolrooms.use(L, at);
                        ItemStack st = net.lal.backrooms.rdd.Lore.of("The Lifeguard's Log", r);
                        if (st != null && !sp.getInventory().add(st)) sp.spawnAtLocation(L, st);
                        sp.sendOverlayMessage(Component.literal("One page comes loose."));
                    }
                }
                case "emergency_stop" -> {
                    L.playSound(null, pos, net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.8f, 0.6f);
                    sp.sendOverlayMessage(Component.literal("Nothing stops."));
                }
                case "vending" -> sp.sendOverlayMessage(Component.literal("No power. The cans inside have faded."));
                default -> sp.sendOverlayMessage(Component.literal("Eleven swimmers. You can't make out a single face."));
            }
            return InteractionResult.SUCCESS;
        }

        private void sound(ServerLevel L, BlockPos at, RandomSource r) {
            L.playSound(null, at, switch (name) {
                case "radio" -> r.nextInt(5) == 0 ? PoolSounds.RADIO_MUSIC : PoolSounds.RADIO_STATIC;
                case "shower" -> PoolSounds.SHOWER;
                default -> PoolSounds.TAP;
            }, SoundSource.BLOCKS, name.equals("radio") ? 0.5f : 0.6f, 1f);
        }

        /** A radio plays on until it is turned off; taps and showers run half a minute. */
        @Override
        protected void tick(BlockState s, ServerLevel L, BlockPos pos, RandomSource r) {
            if (!s.getValue(ON) || part(s) != 0) return;
            boolean radio = name.equals("radio");
            if (!radio && r.nextInt(10) == 0) {
                for (Part q : spec.parts()) {
                    BlockPos w = pos.offset(StudioProps.offset(q, s.getValue(FACING)));
                    BlockState t = L.getBlockState(w);
                    if (t.is(this)) L.setBlock(w, t.setValue(ON, false), Block.UPDATE_CLIENTS);
                }
                return;
            }
            if (L.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), 24)) sound(L, pos, r);
            L.scheduleTick(pos, this, radio ? 160 : 60);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos pos, RandomSource r) {
            if (name.startsWith("clock_")) {
                if (r.nextInt(3) == 0) l.playLocalSound(pos, PoolSounds.CLOCK, SoundSource.BLOCKS, 0.25f, 0.92f + 0.16f * r.nextFloat(), false);
            } else if (s.getValue(ON) && name.equals("shower") && part(s) == spec.parts().size() - 1) {
                Direction f = s.getValue(FACING);
                for (int k = 0; k < 6; k++)
                    l.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + 0.5 + f.getStepX() * 0.1 + (r.nextDouble() - 0.5) * 0.25, pos.getY() + 0.72, pos.getZ() + 0.5 + f.getStepZ() * 0.1 + (r.nextDouble() - 0.5) * 0.25, 0, -0.2, 0);
                if (r.nextInt(4) == 0) l.addParticle(ParticleTypes.CLOUD, pos.getX() + r.nextDouble(), pos.getY() - 0.6 + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.01, 0);
                if (r.nextInt(12) == 0) l.playLocalSound(pos, PoolSounds.SHOWER, SoundSource.BLOCKS, 0.3f, 0.95f + 0.1f * r.nextFloat(), false);
            } else if (s.getValue(ON) && (name.equals("tap") || name.equals("sink"))) l.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 0, 0, 0);
            else if (name.equals("shower") && part(s) == spec.parts().size() - 1 && r.nextInt(8) == 0) l.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() + 0.72, pos.getZ() + 0.5, 0, 0, 0);
        }

        /** Lane ropes clack as you push through them. */
        @Override
        protected void entityInside(BlockState s, Level l, BlockPos pos, Entity e, InsideBlockEffectApplier a, boolean b) {
            if (!name.equals("lane_rope") || !(l instanceof ServerLevel L) || !(e instanceof Player) || L.getGameTime() % 7 != 0) return;
            if (e.position().distanceToSqr(e.xOld, e.yOld, e.zOld) > 1.0E-4) L.playSound(null, pos, PoolSounds.ROPE, SoundSource.BLOCKS, 0.4f, 0.85f + 0.3f * L.getRandom().nextFloat());
            e.makeStuckInBlock(s, new net.minecraft.world.phys.Vec3(0.7, 0.95, 0.7));
        }

    }

    /** An object that fills several blocks. */
    public static class Big extends Prop {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 11);

        public Big(BlockBehaviour.Properties p, StudioProps.Spec spec) {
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
            return Math.min(s.getValue(PART), spec.parts().size() - 1);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = super.getStateForPlacement(c);
            for (Part q : spec.parts()) if (!c.getLevel().getBlockState(c.getClickedPos().offset(StudioProps.offset(q, s.getValue(FACING)))).canBeReplaced()) return null;
            return s;
        }

        @Override
        public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity by, ItemStack st) {
            for (int k = 1; k < spec.parts().size(); k++) l.setBlock(pos.offset(StudioProps.offset(spec.parts().get(k), s.getValue(FACING))), s.setValue(PART, k), Block.UPDATE_ALL);
        }

        @Override
        public BlockState playerWillDestroy(Level l, BlockPos pos, BlockState s, Player p) {
            BlockPos at = first(s, pos);
            for (Part q : spec.parts()) {
                BlockPos w = at.offset(StudioProps.offset(q, s.getValue(FACING)));
                if (!w.equals(pos) && l.getBlockState(w).is(this)) l.setBlock(w, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            return super.playerWillDestroy(l, pos, s, p);
        }
    }

    /** A door that opens from one side only (the side it faces away from), and shuts behind you. */
    public static class OneWay extends DoorBlock {
        public OneWay(BlockBehaviour.Properties p) {
            super(BlockSetType.DEFAULT_WOOD, p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (l.isClientSide()) return InteractionResult.SUCCESS;
            Direction f = s.getValue(FACING);
            double side = (p.getX() - pos.getX() - 0.5) * f.getStepX() + (p.getZ() - pos.getZ() - 0.5) * f.getStepZ();
            if (!s.getValue(OPEN) && side > 0) {
                l.playSound(null, pos, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4f, 1.5f);
                if (p instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.literal("It doesn't open from this side."));
                return InteractionResult.SUCCESS;
            }
            InteractionResult r = super.useWithoutItem(s, l, pos, p, hit);
            BlockPos low = s.getValue(HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER ? pos : pos.below();
            if (l instanceof ServerLevel L) L.scheduleTick(low, this, 50);
            return r;
        }

        @Override
        protected void tick(BlockState s, ServerLevel L, BlockPos pos, RandomSource r) {
            if (!s.getValue(OPEN)) return;
            if (L.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).expandTowards(0, 1, 0)).isEmpty()) setOpen(null, L, s, pos, false);
            else L.scheduleTick(pos, this, 20);
        }
    }
}
