package net.lal.backrooms.fisher_mill;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.lal.backrooms.pipes.PipeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The two giant rooms under the mill: four boilers in one, two steam generators in the other. Coal goes in a boiler, the needle comes up, and then a generator can be
 * started, which is what the breakers upstairs wait for. Running, they're loud, they hurt, steam gets out of the joints, and Momo can hear it.
 */
public final class MillPlant {
    private MillPlant() {}

    /** Coal to light a boiler; ticks for the needle to come up one of its three marks; ticks a flywheel takes to go round. */
    public static final int COAL = 4, TURN = 48;
    public static int WARM = 300;
    /** Ticks a fire lasts once its steam's up; and the shortest a leaking joint stays quiet (the longest is twice that). */
    public static int BURN = 24000, QUIET = 600;
    /** Blocks from the ground floor's lowest corner. The boilers' and generators' lowest corners, their fire doors and switchboards, and the leaking joints. */
    static final int PIT = 5, FEET = -MillLayout.BASEMENT - PIT + 1;
    static final BlockPos[] BOILERS = {new BlockPos(64, FEET, 23), new BlockPos(64, FEET, 29), new BlockPos(64, FEET, 35), new BlockPos(64, FEET, 41)};
    static final BlockPos[] ENGINES = {new BlockPos(100, FEET, 27), new BlockPos(110, FEET, 27)};
    static final BlockPos FIRE = new BlockPos(10, 1, 2), BOARD = new BlockPos(4, 0, -1);

    record Joint(BlockPos at, Direction out) {}

    static final List<Joint> JOINTS = List.of(new Joint(new BlockPos(90, FEET + 1, 26), Direction.WEST), new Joint(new BlockPos(90, FEET + 1, 44), Direction.WEST), new Joint(new BlockPos(80, FEET + 1, 48), Direction.NORTH),
            new Joint(new BlockPos(93, FEET + 1, 36), Direction.NORTH), new Joint(new BlockPos(96, FEET + 1, 28), Direction.EAST), new Joint(new BlockPos(105, FEET + 1, 47), Direction.NORTH));

    public static List<BlockPos> fires(BlockPos mill) { return java.util.Arrays.stream(BOILERS).map(b -> mill.offset(b).offset(FIRE)).toList(); }
    public static List<BlockPos> boards(BlockPos mill) { return java.util.Arrays.stream(ENGINES).map(b -> mill.offset(b).offset(BOARD)).toList(); }

    // ------------------------------------------------------------------ the giants themselves

    record Cell(int x, int y, int z, VoxelShape shape) {}

    private static List<Cell> cells(String name) {
        try (var in = MillPlant.class.getResourceAsStream("/data/backrooms/mill_giants.json")) {
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject(name);
            List<Cell> l = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("parts")) {
                JsonArray a = e.getAsJsonArray();
                VoxelShape s = Shapes.empty();
                for (JsonElement q : a.get(3).getAsJsonArray()) {
                    JsonArray b = q.getAsJsonArray();
                    s = Shapes.or(s, Shapes.box(b.get(0).getAsInt() / 4., b.get(1).getAsInt() / 4., b.get(2).getAsInt() / 4., b.get(3).getAsInt() / 4., b.get(4).getAsInt() / 4., b.get(5).getAsInt() / 4.));
                }
                l.add(new Cell(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), s));
            }
            return List.copyOf(l);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** One block of something many blocks big. It only ever stands one way round. */
    public static class Giant extends Block {
        private static IntegerProperty next;
        final List<Cell> cells;
        final IntegerProperty part;

        private Giant(BlockBehaviour.Properties p, List<Cell> cells) {
            super(with(p, cells.size()));
            this.cells = cells;
            this.part = (IntegerProperty) stateDefinition.getProperty("part");
        }

        private static BlockBehaviour.Properties with(BlockBehaviour.Properties p, int n) { next = IntegerProperty.create("part", 0, n - 1); return p; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(next); }

        /** Its lowest corner, from any block of it. */
        BlockPos corner(BlockPos p, BlockState s) {
            Cell c = cells.get(s.getValue(part));
            return p.offset(-c.x, -c.y, -c.z);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return cells.get(s.getValue(part)).shape; }

        @Override
        protected boolean isPathfindable(BlockState s, PathComputationType t) { return MillBlocks.passable(s); }

        /** Wherever you touch a boiler, it's its fire you're seeing to. */
        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
            BlockPos fire = corner(p, s).offset(FIRE);
            BlockState f = l.getBlockState(fire);
            return f.getBlock() instanceof Firebox b ? b.feed(stack, f, l, fire, who, hand) : InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
            BlockPos fire = corner(p, s).offset(FIRE);
            BlockState f = l.getBlockState(fire);
            return f.getBlock() instanceof Firebox b ? b.look(f, l, who) : InteractionResult.PASS;
        }
    }

    /** All its blocks, from its lowest corner. */
    static void place(FisherMillGenerator g, Giant b, BlockPos at) {
        for (int i = 0; i < b.cells.size(); i++) {
            Cell c = b.cells.get(i);
            g.set(at.getX() + c.x, at.getY() + c.y, at.getZ() + c.z, b.defaultBlockState().setValue(b.part, i));
        }
    }

    // ------------------------------------------------------------------ the fire

    public static final IntegerProperty FUEL = IntegerProperty.create("fuel", 0, COAL), HEAT = IntegerProperty.create("heat", 0, 3), HEAP = IntegerProperty.create("heap", 1, 4), PART = IntegerProperty.create("part", 0, 4);

    /** A boiler's fire door, with its gauge over it. Four lumps and it takes; then the needle comes up, a mark at a time. */
    public static class Firebox extends Thing {
        public Firebox(BlockBehaviour.Properties p) { super(p, Block.box(1, 0, 3, 15, 16, 16), MillBlocks.FACING, FUEL, HEAT); }

        InteractionResult feed(ItemStack stack, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand) {
            if (!stack.is(Items.COAL) && !stack.is(Items.CHARCOAL) || s.getValue(FUEL) == COAL) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (l instanceof ServerLevel level) {
                int n = s.getValue(FUEL) + 1;
                stack.consume(1, who);
                level.setBlock(p, s.setValue(FUEL, n), Block.UPDATE_ALL);
                MillSounds.at(level, p, MillSounds.COAL, 1);
                if (n == COAL) MillSounds.at(level, p, MillSounds.FIRE_TAKES, 1.2f);
                if (n == COAL) level.scheduleTick(p, this, WARM);
                who.sendOverlayMessage(Component.literal(n == COAL ? "The fire takes. It'll want a while to make steam." : "Coal goes in. " + n + " of " + COAL + "."));
            }
            return InteractionResult.SUCCESS;
        }

        InteractionResult look(BlockState s, Level l, Player who) {
            if (!l.isClientSide()) who.sendOverlayMessage(Component.literal(s.getValue(FUEL) < COAL ? "Cold. It wants coal: " + s.getValue(FUEL) + " of " + COAL + "." : s.getValue(HEAT) < 3 ? "It's burning. The needle's still coming up." : "The needle's up. There's steam."));
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) { return feed(stack, s, l, p, who, hand); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) { return look(s, l, who); }

        @Override
        protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (s.getValue(FUEL) < COAL) return;
            if (s.getValue(HEAT) == 3) { out(s, l, p); return; }
            int h = s.getValue(HEAT) + 1;
            l.setBlock(p, s.setValue(HEAT, h), Block.UPDATE_ALL);
            l.scheduleTick(p, this, h < 3 ? WARM : BURN);
            if (h == 3) l.playSound(null, p, PipeSounds.HISS, SoundSource.BLOCKS, 2, .7f);
        }

        /** Burnt out. With no fire left in any of them, the generators run down, and everything upstairs with them. */
        private void out(BlockState s, ServerLevel l, BlockPos p) {
            l.setBlock(p, s.setValue(FUEL, 0).setValue(HEAT, 0), Block.UPDATE_ALL);
            MillSounds.at(l, p, MillSounds.FIRE_OUT, 1.2f);
            BlockPos mill = FisherMills.get(l).origin(p);
            if (mill == null || steam(l, mill)) return;
            for (BlockPos b : boards(mill)) if (on(l, b)) {
                l.setBlock(b, l.getBlockState(b).setValue(MillBlocks.ON, false), Block.UPDATE_ALL);
                l.playSound(null, b, LevelSounds.MILL_STOP, SoundSource.BLOCKS, 3, .8f);
                MillPower.dynamo(l, mill, false);
            }
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (s.getValue(FUEL) < COAL) return;
            Direction f = s.getValue(MillBlocks.FACING);
            double x = p.getX() + .5 + f.getStepX() * .35, z = p.getZ() + .5 + f.getStepZ() * .35;
            if (r.nextInt(3) == 0) l.playLocalSound(p, MillSounds.FIRE, SoundSource.BLOCKS, 1, .9f + r.nextFloat() * .2f, false);
            l.addParticle(ParticleTypes.FLAME, x + r.nextDouble() * .7 - .35, p.getY() + .2 + r.nextDouble() * .3, z + r.nextDouble() * .7 - .35, 0, .01, 0);
            if (r.nextInt(2) == 0) l.addParticle(ParticleTypes.SMOKE, x, p.getY() + .9, z, 0, .03, 0);
        }
    }

    /** Coal left lying: a lump at a time, until there's none. */
    public static class Coal extends Thing {
        private static final VoxelShape[] TALL = {Block.box(0, 0, 0, 16, 3, 16), Block.box(0, 0, 0, 16, 5, 16), Block.box(0, 0, 0, 16, 8, 16), Block.box(0, 0, 0, 16, 11, 16)};

        public Coal(BlockBehaviour.Properties p) { super(p, Shapes.block(), HEAP); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return TALL[s.getValue(HEAP) - 1]; }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
            if (!l.isClientSide()) {
                int n = s.getValue(HEAP);
                l.setBlock(p, n == 1 ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : s.setValue(HEAP, n - 1), Block.UPDATE_ALL);
                MillSounds.at(l, p, MillSounds.COAL, .7f);
                if (!who.getInventory().add(new ItemStack(Items.COAL))) who.spawnAtLocation((ServerLevel) l, new ItemStack(Items.COAL));
            }
            return InteractionResult.SUCCESS;
        }
    }

    // ------------------------------------------------------------------ the generators

    /** Whether any boiler in this mill has steam up. */
    static boolean steam(ServerLevel l, BlockPos mill) {
        for (BlockPos p : fires(mill)) { BlockState s = l.getBlockState(p); if (s.is(FIREBOX) && s.getValue(HEAT) == 3) return true; }
        return false;
    }

    /** Test hook: a boiler lit and hot, just like that. */
    public static void heat(ServerLevel l, BlockPos mill, int boiler) {
        BlockPos p = fires(mill).get(boiler);
        l.setBlock(p, l.getBlockState(p).setValue(FUEL, COAL).setValue(HEAT, 3), Block.UPDATE_ALL);
        l.scheduleTick(p, FIREBOX, BURN);
    }

    private static boolean on(ServerLevel l, BlockPos board) { BlockState s = l.getBlockState(board); return s.is(SWITCHBOARD) && s.getValue(MillBlocks.ON); }

    /** A generator's switchboard, which also keeps what turns on the generator behind it. */
    public static class Switchboard extends Thing implements EntityBlock {
        public Switchboard(BlockBehaviour.Properties p) { super(p, Block.box(-8, 0, 8, 24, 32, 14), MillBlocks.FACING, MillBlocks.ON); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Works(p, s); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
            if (!(l instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            BlockPos mill = FisherMills.get(level).origin(p);
            boolean start = !s.getValue(MillBlocks.ON);
            if (mill == null || start && !steam(level, mill)) {
                MillSounds.at(level, p, MillSounds.LEVER, .9f);
                who.sendOverlayMessage(Component.literal("You throw the switch. It doesn't stir. There's no steam behind it."));
                return InteractionResult.SUCCESS;
            }
            level.setBlock(p, s.setValue(MillBlocks.ON, start), Block.UPDATE_ALL);
            level.playSound(null, p, start ? LevelSounds.MILL_START : LevelSounds.MILL_STOP, SoundSource.BLOCKS, 3, .8f);
            boolean any = boards(mill).stream().anyMatch(b -> on(level, b));
            MillPower.dynamo(level, mill, any);
            who.sendOverlayMessage(Component.literal(start ? "The wheel leans, and goes over. Somewhere far above, something hums." : any ? "It winds down. The other one's still turning." : "It winds down. The whole building goes quiet."));
            if (start) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, who, "mill_generator");
            if (start && who instanceof ServerPlayer sp && level.getRandom().nextFloat() < MillPower.HEARD_START) MillPower.heard(level, sp);
            return InteractionResult.SUCCESS;
        }
    }

    /** How far round a generator's wheel is, and how fast it's going; only the side that draws it counts. */
    public static class Works extends BlockEntity {
        public double turned, speed, last = -1;

        public Works(BlockPos p, BlockState s) { super(WORKS, p, s); }

        /** The generator's lowest corner, if there is one behind this. */
        public BlockPos engine() {
            BlockPos c = worldPosition.offset(-BOARD.getX(), -BOARD.getY(), -BOARD.getZ());
            BlockState s = level == null ? null : level.getBlockState(c.offset(1, 0, 1));
            return s != null && s.getBlock() == ENGINE && ENGINE.corner(c.offset(1, 0, 1), s).equals(c) ? c : null;
        }
    }

    /** What turns; only ever drawn. */
    public static class Turning extends Thing {
        public Turning(BlockBehaviour.Properties p) { super(p, Shapes.block(), PART); }
    }

    // ------------------------------------------------------------------ every tick

    static final int RATTLE = 32, BLOW = 36;
    /** Test hook: how many jets have hurt somebody. */
    public static int scalded;

    /** Where a joint is in its round: below 0 it's quiet, up to RATTLE it drips and rattles, then it blows. */
    static int phase(int joint, long now) {
        int round = QUIET + joint * QUIET / 5;
        return (int) Math.floorMod(now + joint * 71L, (long) round) - (round - RATTLE - BLOW);
    }

    static void init() { ServerTickEvents.END_LEVEL_TICK.register(MillPlant::tick); }

    private static void tick(ServerLevel l) {
        if (l.dimension() != net.lal.backrooms.BackroomsDims.FISHER_MILL) return;
        long now = l.getGameTime();
        Set<BlockPos> done = new java.util.HashSet<>();
        for (ServerPlayer p : l.players()) {
            BlockPos mill = FisherMills.get(l).origin(p.blockPosition());
            if (mill == null || p.getY() > mill.getY() + 1) continue;
            Vec3 in = p.position().subtract(mill.getX(), mill.getY(), mill.getZ());
            if (in.x < 52 || in.x > 130 || in.z < 12 || in.z > 58) continue;
            boolean first = done.add(mill);
            boolean near = false;
            for (int k = 0; k < 2; k++) {
                BlockPos b = mill.offset(ENGINES[k]);
                if (!on(l, b.offset(BOARD))) continue;
                near = true;
                if (first && Math.floorMod(now + k * 19, TURN / 2) == 0) l.playSound(null, b.offset(1, 3, 4), LevelSounds.MILL_ENGINE, SoundSource.BLOCKS, 2.4f, .96f + k * .06f);
                if (now % 10 == 0 && !p.isCreative() && !p.isSpectator() && caught(p, b)) p.hurtServer(l, MillPower.source(l), MillPower.HURT);
            }
            if (near && !p.isSpectator() && now % 1200 == 0 && l.getRandom().nextFloat() < MillPower.HEARD_MINUTE) MillPower.heard(l, p);
            if (first && steam(l, mill)) for (int k = 0; k < JOINTS.size(); k++) blow(l, mill.offset(JOINTS.get(k).at), JOINTS.get(k).out, phase(k, now));
        }
    }

    /** Against the flywheel, the crank or the rods while they're going. */
    private static boolean caught(Player p, BlockPos engine) {
        AABB b = p.getBoundingBox().inflate(.1).move(-engine.getX(), -engine.getY(), -engine.getZ());
        double y = Math.clamp(3.25, b.minY, b.maxY) - 3.25, z = Math.clamp(10.5, b.minZ, b.maxZ) - 10.5;
        return b.minX < 3.65 && b.maxX > 2.75 && y * y + z * z < 22.5 || b.intersects(new AABB(.6, 2.4, 4.7, 2.4, 4.2, 12.4));
    }

    private static void blow(ServerLevel l, BlockPos q, Direction out, int t) {
        if (t < 0 || !l.isLoaded(q) || !l.getBlockState(q).is(STEAM_JOINT)) return;
        Vec3 c = Vec3.atCenterOf(q).add(out.getStepX() * .4, 0, out.getStepZ() * .4);
        if (t == 0) l.playSound(null, c.x, c.y, c.z, PipeSounds.RATTLE, SoundSource.BLOCKS, 1, .9f);
        if (t < RATTLE) {
            if (t % 4 == 0) l.sendParticles(ParticleTypes.DRIPPING_WATER, c.x, c.y - .2, c.z, 1, .15, .02, .15, 0);
            if (t % 7 == 0) l.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 1, .05, .05, .05, .01);
            return;
        }
        if (t == RATTLE) l.playSound(null, c.x, c.y, c.z, PipeSounds.JET, SoundSource.BLOCKS, 1.4f, .9f);
        for (int k = 0; k < 5; k++) {
            double f = k * .8 + l.getRandom().nextDouble() * .8;
            l.sendParticles(ParticleTypes.CLOUD, c.x + out.getStepX() * f, c.y - .1 * f, c.z + out.getStepZ() * f, 1, .08 + .07 * f, .06 + .06 * f, .08 + .07 * f, .02);
        }
        if (t % 10 == 0) for (Player w : l.getEntitiesOfClass(Player.class, new AABB(q).inflate(-.25).expandTowards(out.getStepX() * 3.4, -.1, out.getStepZ() * 3.4)))      // at head height: crouch, and it goes over you
            if (w.hurtServer(l, l.damageSources().hotFloor(), 1)) scalded++;
    }

    // ------------------------------------------------------------------ registered

    private static final net.minecraft.world.level.block.SoundType METAL = net.minecraft.world.level.block.SoundType.METAL;
    private static BlockBehaviour.Properties metal() { return MillBlocks.thing(net.minecraft.world.level.material.MapColor.METAL, METAL); }

    public static final Giant BOILER = giant("mill_giant_boiler", "boiler"), ENGINE = giant("mill_giant_engine", "engine");
    public static final Block FIREBOX = BackroomsMod.register("mill_firebox", Firebox::new, metal().lightLevel(s -> s.getValue(FUEL) == COAL ? 11 : 0)), SWITCHBOARD = BackroomsMod.register("mill_engine_panel", Switchboard::new, metal()),
            TURNING = BackroomsMod.register("mill_engine_part", Turning::new, metal()), HEAPS = BackroomsMod.register("mill_coal", Coal::new, MillBlocks.thing(net.minecraft.world.level.material.MapColor.COLOR_BLACK, net.minecraft.world.level.block.SoundType.GRAVEL)),
            GRATING = BackroomsMod.register("mill_grating", p -> new Thing(p, Block.box(0, 11, 0, 16, 16, 16)), metal()),
            STEAM_JOINT = BackroomsMod.register("mill_steam_joint", p -> new Thing(p, Block.box(1, 0, 1, 15, 16, 15), MillBlocks.FACING), metal());
    public static final List<Block> ALL = List.of(BOILER, ENGINE, FIREBOX, SWITCHBOARD, TURNING, HEAPS, GRATING, STEAM_JOINT);
    public static final BlockEntityType<Works> WORKS = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "mill_works"), FabricBlockEntityTypeBuilder.create(Works::new, SWITCHBOARD).build());

    static Giant giant(String id, String name) {
        List<Cell> c = cells(name);
        return (Giant) BackroomsMod.register(id, p -> new Giant(p, c), metal());
    }
}
