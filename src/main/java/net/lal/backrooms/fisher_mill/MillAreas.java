package net.lal.backrooms.fisher_mill;

import java.util.List;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Areas put into the mill's plain rooms after the rest: the foreman's control room on 10 (which floors are running, and a microphone every floor hears), the man-lift
 * up from 8 to 14, and the sack chute from 8 down to the basement. Neither the lift nor the chute lets anything through but a player.
 */
public final class MillAreas {
    private MillAreas() {}

    /** From the ground floor's lowest corner. The lift's one-block shaft and the floors it opens on; the chute's middle, how it's entered, and its top. */
    static final int LIFT_X = 142, LIFT_Z = 46, LIFT_BOTTOM = 36, LIFT_TOP = 69, CHUTE_X = 143, CHUTE_Z = 75, CHUTE_TOP = 36, CHUTE_CELLS = 43;
    static final int[] LIFT_FLOORS = {8, 9, 10, 12, 13, 14};
    /** Blocks a tick: up on the lift, down it with the power off, and along the chute. */
    public static final double RISE = 0.18, SINK = 0.15, SLIDE = 0.55;
    /** The control room: its floor, and where whatever comes to it ends up. */
    static final int CONTROL = 10;
    static final BlockPos CONTROL_SPOT = new BlockPos(136, MillLayout.floorY(CONTROL) + 1, 74);

    /** The chance that Momo comes to the microphone and not where it sent her: this much the first time, and as much again with every use in the same mill. */
    public static float BACKFIRE = 0.1f;
    public static int MIC_WAIT = 200, MIC_LONGEST = 2400;
    /** Test hook: where the last call sent somebody (null: to the control room), and how many it sent. */
    public static volatile Integer lastFloor;
    public static volatile int lastSent;

    public static final IntegerProperty FLOOR = IntegerProperty.create("floor", 1, 15);
    public static final BooleanProperty PICKED = BooleanProperty.create("picked"), CORNER = BooleanProperty.create("corner");

    /** The ring the chute goes round, from where you get in: x and z from its middle, clockwise. */
    private static final int[][] RING = {{-1, 0}, {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}};

    static BlockPos chute(int k) { int[] c = RING[k % 8]; return new BlockPos(CHUTE_X + c[0], CHUTE_TOP - k, CHUTE_Z + c[1]); }

    private static Direction onwards(int k) {
        if (k == CHUTE_CELLS - 1) return Direction.NORTH;                                       // out over the store's floor
        BlockPos a = chute(k), b = chute(k + 1);
        return Direction.getNearest(b.getX() - a.getX(), 0, b.getZ() - a.getZ(), Direction.NORTH);
    }

    /** Whether this is inside the lift's shaft or the chute, or the way into either. */
    static boolean real(int x, int y, int z) {
        if (z == LIFT_Z && x >= 140 && x <= LIFT_X && y >= LIFT_BOTTOM && y <= LIFT_TOP) return true;
        return x >= 140 && x <= CHUTE_X + 1 && z >= CHUTE_Z - 1 && z <= CHUTE_Z + 1 && y < CHUTE_TOP + 4;
    }

    // ------------------------------------------------------------------ building them

    /** The shafts, cut into the solid east side of the tower, with a clear way to each door. */
    static void cut(FisherMillGenerator g) {
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        for (int y = LIFT_BOTTOM; y <= LIFT_TOP; y++) {
            g.set(LIFT_X, y, LIFT_Z, LIFT.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST));
            g.set(LIFT_X + 1, y, LIFT_Z, BELT.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST));
        }
        g.set(LIFT_X, LIFT_BOTTOM - 1, LIFT_Z, MOVER.defaultBlockState());
        for (int n : LIFT_FLOORS) {
            int b = MillLayout.floorY(n);
            for (int x = 140; x < LIFT_X; x++) for (int dy = 1; dy <= 3; dy++) g.set(x, b + dy, LIFT_Z, air);
            g.trim(140, b, LIFT_Z, Direction.Axis.X, MillBlocks.YELLOW_TRIM);
            for (int x = 132; x <= 139; x++) g.res(n - 1, x, LIFT_Z);
            g.res(n - 1, 139, LIFT_Z - 1);
            g.res(n - 1, 139, LIFT_Z + 1);
        }
        for (int y = 1 - MillLayout.BASEMENT; y <= CHUTE_TOP + 3; y++)
            for (int[] c : RING) g.set(CHUTE_X + c[0], y, CHUTE_Z + c[1], air);
        for (int y = 1 - MillLayout.BASEMENT; y <= CHUTE_TOP + 3; y++) g.set(CHUTE_X, y, CHUTE_Z, MillBlocks.SHEET.defaultBlockState());
        for (int k = 0; k < CHUTE_CELLS; k++) {
            BlockPos p = chute(k);
            g.set(p.getX(), p.getY(), p.getZ(), CHUTE.defaultBlockState().setValue(MillBlocks.FACING, onwards(k)).setValue(CORNER, k % 2 == 1));
        }
        int b = MillLayout.floorY(8);
        for (int x = 140; x <= 141; x++) for (int dy = 1; dy <= 3; dy++) g.set(x, b + dy, CHUTE_Z, air);
        g.trim(140, b, CHUTE_Z, Direction.Axis.X, MillBlocks.YELLOW_TRIM);
        for (int x = 132; x <= 139; x++) for (int z = CHUTE_Z; z <= 78; z++) if (z == CHUTE_Z || x < 134) g.res(7, x, z);
        for (int x = CHUTE_X - 3; x <= CHUTE_X + 3; x++) for (int z = CHUTE_Z - 3; z <= CHUTE_Z + 2; z++) g.res(-1, x, z);
    }

    /** The control room: windows over the roller floor, a lamp for each floor over a long desk, and the microphone in the middle of it. */
    static void control(FisherMillGenerator g) {
        int f = CONTROL - 1, b = MillLayout.floorY(CONTROL);
        for (int z = 71; z <= 85; z++) {
            if (z >= 77 && z <= 80) continue;                                                      // the door
            for (int dy = 2; dy <= 3; dy++) g.set(131, b + dy, z, PANE.defaultBlockState().setValue(MillBlocks.FACING, Direction.EAST));
        }
        for (int n = 1; n <= 15; n++) g.set(139, b + (n > 7 ? 3 : 2), n > 7 ? 70 + n - 7 : 70 + n, PANEL.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST).setValue(FLOOR, n));
        for (int z = 71; z <= 78; z++) {
            g.set(139, b + 1, z, z == 74 ? MIC.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST)
                    : BackroomsMod.MACHINES.get(MachineBlock.Kind.WORKBENCH).defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
            for (int x = 137; x <= 139; x++) g.res(f, x, z);
        }
        g.set(137, b + 1, 75, BackroomsMod.MACHINES.get(MachineBlock.Kind.CHAIR).defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        for (int x = 132; x <= 136; x++) for (int z = 74; z <= 79; z++) g.res(f, x, z);
    }

    /** A loudspeaker over the way in from the stair, on every floor. */
    static void speakers(FisherMillGenerator g) {
        for (int n = 1; n <= 15; n++) {
            int b = MillLayout.floorY(n);
            for (int z : new int[]{61, 64, 60, 65}) if (g.get(139, b + 4, z).isAir() && g.get(140, b + 4, z).isSolidRender()) { g.set(139, b + 4, z, SPEAKER.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST)); break; }
        }
    }

    // ------------------------------------------------------------------ the power

    /** What shows, or goes, with the power: the lift with the generator, and a lamp for each floor in the control room. Mills from before have none of it. */
    static void update(ServerLevel l, BlockPos mill) {
        MillPower power = MillPower.get(l);
        boolean on = power.running(mill, 0);
        for (int y = LIFT_BOTTOM - 1; y <= LIFT_TOP; y++) for (int x = LIFT_X; x <= LIFT_X + 1; x++) set(l, mill.offset(x, y, LIFT_Z), on);
        MillYards.update(l, mill, on);
        for (int n = 1; n <= 15; n++) set(l, panel(mill, n), on && power.running(mill, n));
    }

    private static void set(ServerLevel l, BlockPos p, boolean on) {
        BlockState s = l.getBlockState(p);
        if ((s.is(LIFT) || s.is(BELT) || s.is(MOVER) || s.is(PANEL)) && s.getValue(MillBlocks.ON) != on) l.setBlock(p, s.setValue(MillBlocks.ON, on), Block.UPDATE_CLIENTS);
    }

    public static BlockPos panel(BlockPos mill, int n) { return mill.offset(139, MillLayout.floorY(CONTROL) + (n > 7 ? 3 : 2), n > 7 ? 63 + n : 70 + n); }

    public static BlockPos microphone(BlockPos mill) { return mill.offset(139, MillLayout.floorY(CONTROL) + 1, 74); }

    // ------------------------------------------------------------------ what only lets a player through

    private static class Way extends Thing {
        Way(BlockBehaviour.Properties p, net.minecraft.world.level.block.state.properties.Property<?>... of) {
            super(p.isSuffocating((s, l, q) -> false).isViewBlocking((s, l, q, e) -> false), Shapes.block(), of);          // solid to creatures, but you're inside it: it doesn't smother you
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return c instanceof EntityCollisionContext e && e.getEntity() instanceof Player ? Shapes.empty() : Shapes.block();
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }

        @Override
        protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
    }

    /** The man-lift: a belt with steps on it, going up as long as there's power. Off, you go down it hand under hand. */
    public static class Lift extends Way {
        public Lift(BlockBehaviour.Properties p) { super(p, MillBlocks.FACING, MillBlocks.ON); }

        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier fx, boolean precise) {
            if (!(e instanceof Player who) || who.isSpectator() || who.getAbilities().flying || !BlockPos.containing(e.position()).equals(p)) return;
            Vec3 v = e.getDeltaMovement();
            boolean on = s.getValue(MillBlocks.ON);
            if (on && e.tickCount % 10 == 0) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, who, "man_lift");
            e.setDeltaMovement(v.x, on ? RISE : Math.max(v.y, -SINK), v.z);
            e.resetFallDistance();
            if (on && l instanceof ServerLevel level && !who.isCreative() && e.tickCount % 10 == 0 && l.getBlockState(p.above(2)).getBlock() != this)
                who.hurtServer(level, MillPower.source(level), MillPower.HURT);                    // the wheel at the top: nobody stopped you
        }
    }

    /** One block of the chute: down one, and round. */
    public static class Chute extends Way {
        public Chute(BlockBehaviour.Properties p) { super(p, MillBlocks.FACING, CORNER); }

        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier fx, boolean precise) {
            if (!(e instanceof Player who) || who.isSpectator() || who.getAbilities().flying) return;
            if (Mth(e.getX()) != p.getX() || Mth(e.getZ()) != p.getZ() || e.getY() < p.getY() - 1.2 || e.getY() > p.getY() + 1) return;
            Direction d = s.getValue(MillBlocks.FACING);
            Vec3 to = new Vec3(p.getX() + .5 + d.getStepX(), p.getY() - .7, p.getZ() + .5 + d.getStepZ()).subtract(e.position());
            e.setDeltaMovement(to.normalize().scale(SLIDE));
            e.resetFallDistance();
            if (e.tickCount % 9 == 0) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, who, "chute");
            if (!l.isClientSide() && e.tickCount % 9 == 0) l.playSound(null, p, LevelSounds.MILL_CHUTE, SoundSource.BLOCKS, 1.6f, .9f + l.getRandom().nextFloat() * .2f);
        }

        private static int Mth(double v) { return (int) Math.floor(v); }
    }

    // ------------------------------------------------------------------ the control room

    /** A floor's number and its lamp. Press it to pick that floor for the microphone. */
    public static class Panel extends Thing {
        public Panel(BlockBehaviour.Properties p) { super(p, Block.box(1, 1, 13, 15, 15, 16), MillBlocks.FACING, FLOOR, MillBlocks.ON, PICKED); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
            if (!(l instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            BlockPos mill = FisherMills.get(level).origin(p);
            if (mill == null) return InteractionResult.SUCCESS;
            int mine = s.getValue(FLOOR);
            for (int n = 1; n <= 15; n++) {
                BlockState o = l.getBlockState(panel(mill, n));
                if (o.is(PANEL) && o.getValue(PICKED) != (n == mine)) l.setBlock(panel(mill, n), o.setValue(PICKED, n == mine), Block.UPDATE_CLIENTS);
            }
            MillSounds.at(level, p, MillSounds.BUTTON, .8f);
            who.sendOverlayMessage(Component.literal("Floor " + mine + (s.getValue(MillBlocks.ON) ? ". It's running." : ".")));
            return InteractionResult.SUCCESS;
        }
    }

    public static class Microphone extends Thing {
        public Microphone(BlockBehaviour.Properties p) { super(p, Shapes.or(Block.box(0, 0, 0, 16, 13, 16), Block.box(6, 13, 6, 10, 23, 10)), MillBlocks.FACING); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
            if (l instanceof ServerLevel level && who instanceof ServerPlayer sp) speak(level, p, sp, level.getRandom().nextFloat());
            return InteractionResult.SUCCESS;
        }
    }

    private static final java.util.Map<BlockPos, Long> SPOKEN = new java.util.HashMap<>();

    /** Someone speaks into it. {@code roll}, 0 to 1: under the chance it's grown to, Momo comes here instead. */
    public static void speak(ServerLevel l, BlockPos mic, ServerPlayer who, float roll) {
        BlockPos mill = FisherMills.get(l).origin(mic);
        if (mill == null) return;
        MillPower power = MillPower.get(l);
        if (!power.running(mill, 0)) {
            MillSounds.at(l, mic, MillSounds.BUTTON, 1);
            who.sendOverlayMessage(Component.literal("You press the key and speak. Nothing. There's no power coming up from below."));
            return;
        }
        int floor = 0;
        for (int n = 1; n <= 15; n++) { BlockState o = l.getBlockState(panel(mill, n)); if (o.is(PANEL) && o.getValue(PICKED)) floor = n; }
        if (floor == 0) { who.sendOverlayMessage(Component.literal("It hums. Pick a floor on the board first.")); return; }
        long now = l.getGameTime(), last = SPOKEN.getOrDefault(mic, now - MIC_WAIT);
        if (now >= last && now - last < MIC_WAIT) { who.sendOverlayMessage(Component.literal("It's still squealing from the last time.")); return; }
        SPOKEN.put(mic.immutable(), now);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, who, "microphone");
        boolean here = roll < BACKFIRE * (power.called(mill) + 1);
        BlockPos there = mill.offset(136, MillLayout.floorY(floor) + 1, 62);
        l.playSound(null, there, LevelSounds.MILL_SPEAKER, SoundSource.BLOCKS, 5, 1);
        l.playSound(null, mic, LevelSounds.MILL_SPEAKER, SoundSource.BLOCKS, .5f, 1.02f);
        BlockPos to = here ? mill.offset(CONTROL_SPOT) : there;
        int n = 0;
        for (MomoEntity m : l.getEntitiesOfClass(MomoEntity.class, new AABB(mill).expandTowards(MillLayout.W, 80, MillLayout.D).expandTowards(0, -20, 0), MomoEntity::isAlive)) {
            MillWhistle.send(m, Vec3.atBottomCenterOf(to), who, now, MIC_LONGEST);
            n++;
        }
        if (here && n == 0) MillPower.heard(l, who);                                             // she wasn't about. She is now
        lastFloor = here ? null : floor;
        lastSent = n;
        who.sendOverlayMessage(Component.literal("Your voice comes out of the wall on floor " + floor + ", a long way off."));
    }

    // ------------------------------------------------------------------ what's drawn moving

    /** At the foot of the lift: draws the steps going up it. */
    public static class Mover extends Thing implements EntityBlock {
        public Mover(BlockBehaviour.Properties p) { super(p, Shapes.block(), MillBlocks.ON); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Moving(p, s); }
    }

    public static class Moving extends BlockEntity {
        public double gone, speed, last = -1;

        public Moving(BlockPos p, BlockState s) { super(MOVING, p, s); }
    }

    // ------------------------------------------------------------------ registered

    private static BlockBehaviour.Properties metal() { return MillBlocks.thing(MapColor.METAL, SoundType.METAL); }

    public static final Block LIFT = BackroomsMod.register("mill_lift", Lift::new, metal()), BELT = BackroomsMod.register("mill_lift_belt", p -> new Thing(p, Shapes.block(), MillBlocks.FACING, MillBlocks.ON), metal()),
            MOVER = BackroomsMod.register("mill_lift_foot", Mover::new, metal()), STEP = BackroomsMod.register("mill_lift_step", p -> new Thing(p, Shapes.block()), metal()),
            CHUTE = BackroomsMod.register("mill_chute", Chute::new, metal()), PANEL = BackroomsMod.register("mill_floor_lamp", Panel::new, metal().lightLevel(s -> s.getValue(MillBlocks.ON) ? 4 : 0)),
            MIC = BackroomsMod.register("mill_microphone", Microphone::new, metal()), PANE = BackroomsMod.register("mill_pane", p -> new Thing(p, Block.box(0, 0, 6.5, 16, 16, 9.5), MillBlocks.FACING), MillBlocks.thing(MapColor.METAL, SoundType.GLASS)),
            SPEAKER = BackroomsMod.register("mill_speaker", p -> new Thing(p, Block.box(2, 2, 4, 14, 14, 16), MillBlocks.FACING), metal());
    public static final List<Block> ALL = List.of(LIFT, BELT, MOVER, STEP, CHUTE, PANEL, MIC, PANE, SPEAKER);
    public static final BlockEntityType<Moving> MOVING = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "mill_moving"), FabricBlockEntityTypeBuilder.create(Moving::new, MOVER).build());
}
