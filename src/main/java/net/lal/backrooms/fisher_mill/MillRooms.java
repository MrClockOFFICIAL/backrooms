package net.lal.backrooms.fisher_mill;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** More of what's put into the plain rooms: the packing line on 8, the test kitchen on 9, and the dust room on 12. */
public final class MillRooms {
    private MillRooms() {}

    static final int PACKING = 8, KITCHEN = 9, DUST = 12, LINE = 26;

    /** The dust room going up: what it takes off you, and how long the flour takes to fill the air again, in ticks. */
    public static float BLAST = 4;
    public static int SETTLE = 12000;
    /** Test hook: how many times it's gone up. */
    public static volatile int blasts;

    public static final BooleanProperty THIN = BooleanProperty.create("thin"), HEAD = BooleanProperty.create("head");
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 3), DEEP = IntegerProperty.create("deep", 1, 4);

    // ------------------------------------------------------------------ the packing line

    /** The belt, waist high. With the floor running it takes the sacks, and you, along. */
    public static class PackBelt extends Thing implements EntityBlock {
        public PackBelt(BlockBehaviour.Properties p) { super(p, Block.box(0, 0, 0, 16, 11, 16), MillBlocks.FACING, MillBlocks.ON, HEAD); }

        @Override
        public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(HEAD) ? new Sacks(p, s) : null; }

        @Override
        public void stepOn(Level l, BlockPos p, BlockState s, Entity e) {
            if (s.getValue(MillBlocks.ON)) { Direction d = s.getValue(MillBlocks.FACING); e.push(d.getStepX() * .03, 0, d.getStepZ() * .03); }
            super.stepOn(l, p, s, e);
        }
    }

    public static class Sacks extends BlockEntity {
        public double gone, speed, last = -1;
        public int length;

        public Sacks(BlockPos p, BlockState s) { super(SACKS, p, s); }
    }

    /** One long line down the hall, baggers behind it and the sewing head over it, and sacks piled head high in rows with gaps to get behind. */
    static void packing(FisherMillGenerator g, RandomSource r, int x0, int x1, int z0, int z1) {
        int f = PACKING - 1, b = MillLayout.floorY(PACKING), lx = -1, lz = -1;
        search:
        for (int z = z0 + 4; z < z1 - 8; z++)
            for (int x = x0 + 3; x + LINE < x1 - 6; x++) {
                boolean ok = true;
                for (int k = 0; k < LINE && ok; k++) ok = g.free(x + k, f, z) && g.free(x + k, f, z + 1);
                if (ok) { lx = x; lz = z; break search; }
            }
        if (lx < 0) return;
        for (int k = 0; k < LINE; k++) {
            g.set(lx + k, b + 1, lz, PACK_BELT.defaultBlockState().setValue(MillBlocks.FACING, Direction.EAST).setValue(HEAD, k == 0));
            g.res(f, lx + k, lz);
            g.res(f, lx + k, lz + 1);
        }
        for (int k : new int[]{2, 6, 10})
            if (g.machine(MachineBlock.Kind.BAG_PACKER, lx + k, f, lz - 1, Direction.SOUTH)) g.column(lx + k, lz - 1, b + 2, b + MillLayout.FH - 1, BackroomsMod.FISHER_MILL_DUCT);
        for (int k = 15; k <= 17; k++)                                                          // (a column may be where it would stand)
            if (g.free(lx + k, f, lz - 1)) { g.set(lx + k, b + 1, lz - 1, SEWING.defaultBlockState().setValue(MillBlocks.FACING, Direction.SOUTH)); g.res(f, lx + k, lz - 1); break; }
        g.machine(MachineBlock.Kind.SCALE, lx + LINE, f, lz, Direction.WEST);
        g.res(f, lx + LINE, lz + 1);
        for (int row = 0; row < 5; row++) {
            int z = lz + 4 + row * 3;
            for (int x = lx + row % 2 * 3; x < lx + LINE; x++) {
                if ((x - lx - row % 2 * 3) % 7 > 4 || !g.free(x, f, z)) continue;
                int high = r.nextInt(6) == 0 ? 1 : r.nextInt(8) == 0 ? 3 : 2;
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                for (int dy = 1; dy <= high; dy++) if (g.get(x, b + dy, z).isAir()) g.set(x, b + dy, z, STACK.defaultBlockState().setValue(MillBlocks.FACING, dy % 2 == 0 ? d.getClockWise() : d));
                g.res(f, x, z);
            }
        }
    }

    // ------------------------------------------------------------------ the test kitchen

    /** Ovens along one wall, the bench under the shelves of sample jars, and what was baking. */
    static void kitchen(FisherMillGenerator g, RandomSource r) {
        int f = KITCHEN - 1, b = MillLayout.floorY(KITCHEN);
        for (int z = 71; z <= 74; z++) put(g, f, 139, z, OVEN.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST));
        for (int z = 75; z <= 84; z++) {
            int k = z == 77 || z == 82 ? 0 : z % 3 == 0 ? 1 : z % 3 == 1 ? 2 : 3;                  // a balance; loaves; flour in dishes; clear, with a book
            put(g, f, 139, z, BENCH.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST).setValue(KIND, k));
            for (int dy = 3; dy <= 3; dy++) if (g.get(139, b + dy, z).isAir()) g.set(139, b + dy, z, JARS.defaultBlockState().setValue(MillBlocks.FACING, Direction.WEST).setValue(KIND, r.nextInt(4)));
        }
        for (int z = 73; z <= 76; z++) for (int x = 134; x <= 135; x++)                          // and an island, both sides
            put(g, f, x, z, BENCH.defaultBlockState().setValue(MillBlocks.FACING, x == 134 ? Direction.WEST : Direction.EAST).setValue(KIND, (x + z * 2) % 4));
        for (int x = 136; x <= 138; x++) for (int z = 71; z <= 84; z++) g.res(f, x, z);
        for (int x = 132; x <= 137; x++) for (int z = 77; z <= 80; z++) g.res(f, x, z);
        for (int z = 71; z <= 77; z++) g.res(f, 133, z);
    }

    private static void put(FisherMillGenerator g, int f, int x, int z, BlockState s) {
        if (!g.free(x, f, z)) return;
        g.set(x, MillLayout.floorY(f + 1) + 1, z, s);
        g.res(f, x, z);
    }

    // ------------------------------------------------------------------ the dust room

    /** Flour in every bit of the air, and lying deep in the corners. After everything else in there. */
    static void dust(FisherMillGenerator g, RandomSource r) {
        int b = MillLayout.floorY(DUST);
        for (int x = 132; x <= 139; x++)
            for (int z = 70; z <= 86; z++)
                for (int dy = 1; dy < MillLayout.FH; dy++) {
                    if (!g.get(x, b + dy, z).isAir()) continue;
                    int in = Math.min(Math.min(x - 132, 139 - x), Math.min(z - 70, 86 - z));
                    boolean drift = dy == 1 && !(z >= 77 && z <= 80 && x < 135) && !(x == 132 && z >= 74 && z <= 83) && g.get(x, b, z).isSolidRender() && r.nextInt(3) <= (in == 0 ? 2 : in == 1 ? 1 : 0);
                    g.set(x, b + dy, z, drift ? DRIFT.defaultBlockState().setValue(DEEP, Math.max(1, 3 - in - r.nextInt(2))) : AIR.defaultBlockState());
                }
    }

    /** The air of it. Any flame and it goes up; then it's clear until the flour's settled back into it. */
    public static class FlourAir extends Block {
        public FlourAir(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(THIN, false)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(THIN); }

        @Override
        protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }

        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier fx, boolean precise) {
            if (l instanceof ServerLevel level && !s.getValue(THIN) && (e.isOnFire() || e instanceof LivingEntity who && (flame(who.getMainHandItem()) || flame(who.getOffhandItem())))) blast(level, p);
        }

        @Override
        protected void neighborChanged(BlockState s, Level l, BlockPos p, Block by, Orientation o, boolean moved) {
            if (l instanceof ServerLevel level && !s.getValue(THIN)) for (Direction d : Direction.values()) if (flame(l.getBlockState(p.relative(d)))) { blast(level, p); return; }
        }

        @Override
        protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            if (s.getValue(THIN)) l.setBlock(p, s.setValue(THIN, false), Block.UPDATE_CLIENTS);
        }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (r.nextInt(s.getValue(THIN) ? 24 : 2) == 0) l.addParticle(ParticleTypes.WHITE_ASH, p.getX() + r.nextDouble(), p.getY() + r.nextDouble(), p.getZ() + r.nextDouble(), 0, 0, 0);
        }
    }

    static boolean flame(BlockState s) {
        Block b = s.getBlock();
        return b instanceof BaseFireBlock || b instanceof BaseTorchBlock && !(b instanceof RedstoneTorchBlock) || b instanceof LanternBlock || s.is(Blocks.LAVA)
                || (b instanceof CampfireBlock || b instanceof AbstractCandleBlock || b instanceof WardCandleBlock) && (!s.hasProperty(BlockStateProperties.LIT) || s.getValue(BlockStateProperties.LIT));
    }

    /** Something alight in the hand: a torch, a lantern, a bucket of lava. */
    static boolean flame(ItemStack i) {
        return i.is(Items.LAVA_BUCKET) || i.getItem() instanceof BlockItem b && (b.getBlock() instanceof BaseTorchBlock && !(b.getBlock() instanceof RedstoneTorchBlock) || b.getBlock() instanceof LanternBlock);
    }

    /** The whole room at once: mostly noise. */
    static void blast(ServerLevel l, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        ArrayDeque<BlockPos> todo = new ArrayDeque<>(seen);
        while (!todo.isEmpty() && seen.size() < 3000) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.values()) { BlockPos q = p.relative(d); if (l.getBlockState(q).is(AIR) && seen.add(q)) todo.add(q); }
        }
        blasts++;
        RandomSource r = l.getRandom();
        for (BlockPos p : seen) {
            l.setBlock(p, AIR.defaultBlockState().setValue(THIN, true), Block.UPDATE_CLIENTS);
            l.scheduleTick(p, AIR, SETTLE * 9 / 10 + r.nextInt(SETTLE / 5 + 1));
            if (r.nextInt(6) == 0) l.sendParticles(ParticleTypes.FLAME, p.getX() + .5, p.getY() + .5, p.getZ() + .5, 3, .4, .4, .4, .06);
            if (r.nextInt(40) == 0) l.sendParticles(ParticleTypes.EXPLOSION, p.getX() + .5, p.getY() + .5, p.getZ() + .5, 1, 0, 0, 0, 0);
            if (r.nextInt(9) == 0) l.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + .5, p.getY() + .5, p.getZ() + .5, 2, .4, .4, .4, .02);
        }
        l.playSound(null, from, MillSounds.FLOUR_BLAST, SoundSource.BLOCKS, 5, 1);
        Vec3 at = Vec3.atCenterOf(from);
        for (ServerPlayer p : l.players()) {
            boolean in = seen.contains(p.blockPosition()) || seen.contains(p.blockPosition().above());
            if (!in && p.position().distanceTo(at) > 14) continue;
            if (p.isSpectator()) continue;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(LevelSounds.MILL_RINGING), SoundSource.PLAYERS, p.getX(), p.getEyeY(), p.getZ(), in ? 1 : .5f, 1, r.nextLong()));
            if (!in) continue;
            p.hurtServer(l, l.damageSources().explosion(null, null), BLAST);
            Vec3 push = p.position().subtract(at).multiply(1, 0, 1);
            push = push.lengthSqr() < .01 ? Vec3.ZERO : push.normalize().scale(.5);
            p.push(push.x, .25, push.z);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        }
        MillPower.loud(l, from);
    }

    // ------------------------------------------------------------------ registered

    private static BlockBehaviour.Properties metal() { return MillBlocks.thing(MapColor.METAL, SoundType.METAL); }

    public static final Block PACK_BELT = BackroomsMod.register("mill_pack_belt", PackBelt::new, metal()),
            SEWING = BackroomsMod.register("mill_sewing_head", p -> new Thing(p, Block.box(3, 0, 3, 13, 16, 16), MillBlocks.FACING, MillBlocks.ON), metal()),
            SACK = BackroomsMod.register("mill_sack", p -> new Thing(p, Block.box(4, 0, 2, 12, 5, 14), MillBlocks.FACING), MillBlocks.thing(MapColor.SAND, SoundType.WOOL)),
            STACK = BackroomsMod.register("mill_sack_stack", p -> new Thing(p, Shapes.block(), MillBlocks.FACING), MillBlocks.thing(MapColor.SAND, SoundType.WOOL)),
            OVEN = BackroomsMod.register("mill_oven", p -> new Thing(p, Shapes.or(Block.box(0, 0, 1, 16, 16, 16), Block.box(0, 16, 12, 16, 24, 16)), MillBlocks.FACING, MillBlocks.ON), metal().lightLevel(s -> s.getValue(MillBlocks.ON) ? 6 : 0)),
            BENCH = BackroomsMod.register("mill_test_bench", p -> new Thing(p, Block.box(0, 0, 0, 16, 14, 16), MillBlocks.FACING, KIND), MillBlocks.thing(MapColor.WOOD, SoundType.WOOD)),
            JARS = BackroomsMod.register("mill_sample_jars", p -> new Thing(p, Block.box(0, 1, 9, 16, 14, 16), MillBlocks.FACING, KIND), MillBlocks.thing(MapColor.WOOD, SoundType.GLASS)),
            DRIFT = BackroomsMod.register("mill_flour_drift", p -> new Thing(p, Block.box(0, 0, 0, 16, 3, 16), DEEP), MillBlocks.thing(MapColor.SNOW, SoundType.SAND).noCollision()),
            AIR = BackroomsMod.register("mill_flour_air", FlourAir::new, MillBlocks.thing(MapColor.NONE, SoundType.WOOL).noCollision());
    public static final List<Block> ALL = List.of(PACK_BELT, SEWING, SACK, STACK, OVEN, BENCH, JARS, DRIFT);
    /** What runs with its floor, along with the machines. */
    static boolean runs(BlockState s) { return s.is(PACK_BELT) || s.is(SEWING) || s.is(OVEN); }
    public static final BlockEntityType<Sacks> SACKS = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "mill_sacks"), FabricBlockEntityTypeBuilder.create(Sacks::new, PACK_BELT).build());
}
