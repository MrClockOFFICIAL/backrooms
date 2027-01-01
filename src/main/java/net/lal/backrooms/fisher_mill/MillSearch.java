package net.lal.backrooms.fisher_mill;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The search. Each milling floor, 8 to 14, shakes one brass number tag loose once its machines are going; all seven, hung on the
 * hooks at the bottom of a silo, open the wall beside them. Nothing says why.
 */
public final class MillSearch {
    private MillSearch() {}

    public static final int FIRST = MillPower.FIRST, COUNT = MillPower.LAST - MillPower.FIRST + 1;
    /** One in this many half seconds, with somebody on a floor that's running: about ten seconds. */
    public static int SHAKE = 20;
    /** Test hook: where the last mill's hooks are. */
    public static volatile BlockPos lastBoard;

    /** The bits {@link MillPower} keeps for floor {@code n}: its tag has been shaken loose; its tag is on its hook. */
    static int loose(int n) { return 16 + n - FIRST; }
    static int hung(int n) { return 16 + COUNT + n - FIRST; }

    /** Which floor's tag this is, or 0. */
    public static int tag(ItemStack s) {
        for (int k = 0; k < COUNT; k++) if (s.is(FisherMillItems.TAGS.get(k))) return FIRST + k;
        return 0;
    }

    /** Every half second for somebody on a floor that's running. */
    static void tick(ServerLevel level, BlockPos mill, MillPower power, int n, ServerPlayer p) {
        RandomSource r = level.getRandom();
        if (!power.running(mill, loose(n))) {
            if (r.nextInt(SHAKE) == 0 && shake(level, mill, n, p, r)) power.put(mill, loose(n), true);
        } else if (level.getGameTime() % 80 == 0)                                             // it rings against the floor for as long as the machines shake it
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40, 4, 40), e -> tag(e.getItem()) == n))
                level.playSound(null, e.blockPosition(), LevelSounds.MILL_TAG, SoundSource.BLOCKS, 1.4f, 0.9f + r.nextFloat() * 0.2f);
    }

    /** A tag comes off one of the machines somewhere round about. */
    private static boolean shake(ServerLevel level, BlockPos mill, int n, ServerPlayer p, RandomSource r) {
        int y = mill.getY() + MillLayout.floorY(n) + 1;
        for (int far : new int[]{16, 40}) {                                                     // near you if there's one, else anywhere on the floor
            java.util.List<BlockPos> spots = new java.util.ArrayList<>();
            for (BlockPos m : BlockPos.betweenClosed(p.getBlockX() - far, y, p.getBlockZ() - far, p.getBlockX() + far, y, p.getBlockZ() + far)) {
                if (!(level.getBlockState(m).getBlock() instanceof MachineBlock b) || !b.moves() || m.distToCenterSqr(p.position()) < 16) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos q = m.relative(d);
                    if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty() && level.getBlockState(q.below()).isSolidRender()
                            && MillLayout.real(q.getX() - mill.getX(), q.getY() - mill.getY(), q.getZ() - mill.getZ())) spots.add(q);
                }
            }
            if (spots.isEmpty()) continue;
            BlockPos q = spots.get(r.nextInt(spots.size()));
            ItemEntity e = new ItemEntity(level, q.getX() + .5, q.getY() + 1.3, q.getZ() + .5, new ItemStack(FisherMillItems.TAGS.get(n - FIRST)), 0, 0, 0);
            e.setUnlimitedLifetime();
            level.addFreshEntity(e);
            level.playSound(null, q, LevelSounds.MILL_TAG, SoundSource.BLOCKS, 2.4f, 1);
            return true;
        }
        return false;
    }

    /** A floor is started again: if its tag isn't on its hook, on somebody or lying in the mill, it has another. */
    static void again(ServerLevel level, BlockPos mill, MillPower power, int n) {
        if (!power.running(mill, loose(n)) || power.running(mill, hung(n))) return;
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers())
            for (int k = 0; k < p.getInventory().getContainerSize(); k++) if (tag(p.getInventory().getItem(k)) == n) return;
        AABB all = new AABB(mill.getX(), mill.getY() - 10, mill.getZ(), mill.getX() + MillLayout.W, mill.getY() + 80, mill.getZ() + MillLayout.D);
        if (level.getEntitiesOfClass(ItemEntity.class, all, e -> tag(e.getItem()) == n).isEmpty()) power.put(mill, loose(n), false);
    }

    /** The seven hooks. */
    public static class Hooks extends Thing {
        public static final List<BooleanProperty> TAG = java.util.stream.IntStream.rangeClosed(FIRST, MillPower.LAST).mapToObj(n -> BooleanProperty.create("tag_" + n)).toList();

        public Hooks(BlockBehaviour.Properties p) {
            super(p, Block.box(1, 1, 13, 15, 15, 16), MillBlocks.FACING, TAG.get(0), TAG.get(1), TAG.get(2), TAG.get(3), TAG.get(4), TAG.get(5), TAG.get(6));
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level l, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            int n = tag(stack);
            if (n == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            BooleanProperty mine = TAG.get(n - FIRST);
            if (state.getValue(mine)) return InteractionResult.CONSUME;
            if (!(l instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            stack.consume(1, player);
            BlockState now = state.setValue(mine, true);
            level.setBlock(pos, now, Block.UPDATE_ALL);
            level.playSound(null, pos, LevelSounds.MILL_TAG, SoundSource.BLOCKS, 0.8f, 1.25f);
            BlockPos mill = FisherMills.get(level).origin(pos);
            if (mill == null) return InteractionResult.SUCCESS;
            MillPower.get(level).put(mill, hung(n), true);
            if (TAG.stream().allMatch(now::getValue)) open(level, mill, pos, state.getValue(MillBlocks.FACING), player);
            return InteractionResult.SUCCESS;
        }

        private static void open(ServerLevel level, BlockPos mill, BlockPos board, Direction out, Player player) {
            BlockPos door = board.relative(out.getOpposite()).north();
            for (int dy = -1; dy <= 1; dy++) {
                level.setBlock(door.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            level.playSound(null, door, LevelSounds.MILL_WALL, SoundSource.BLOCKS, 2, 1);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.WHITE_ASH, door.getX() + .5, door.getY() + .5, door.getZ() + .5, 80, .5, 1.2, .5, 0);
            player.sendOverlayMessage(Component.literal("Part of the wall sinks into the floor."));
        }
    }

    /** Whether this chest is the one in the hidden room. */
    static boolean last(ServerLevel level, BlockPos pos) {
        BlockPos mill = FisherMills.get(level).origin(pos);
        return mill != null && MillLayout.hidden(pos.getX() - mill.getX(), pos.getY() - mill.getY(), pos.getZ() - mill.getZ()) >= 0;
    }
}
