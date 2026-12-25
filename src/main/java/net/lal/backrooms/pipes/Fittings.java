package net.lal.backrooms.pipes;

import java.util.ArrayList;
import java.util.List;
import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The things in Pipe Dreams that do something when used. */
public final class Fittings {
    private Fittings() {}

    /** A wheel: shuts off the cracked joints near it, or opens them again. */
    static class Valve extends PipeBlocks.Thing {
        Valve(Properties p, VoxelShape s, Property<?>... of) { super(p, s, of); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L) turn(L, at);
            return InteractionResult.SUCCESS;
        }
    }

    /** Turns a valve, and with it every joint within six blocks. */
    static void turn(ServerLevel L, BlockPos at) {
        BlockState s = L.getBlockState(at);
        if (!s.is(PipeBlocks.VALVE)) return;
        boolean open = !s.getValue(PipeBlocks.OPEN);
        L.setBlock(at, s.setValue(PipeBlocks.OPEN, open), Block.UPDATE_CLIENTS);
        L.playSound(null, at, PipeSounds.VALVE, SoundSource.BLOCKS, 1, open ? 1.06f : .96f);
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, -2, -6), at.offset(6, 2, 6))) {
            BlockState b = L.getBlockState(q);
            if (b.is(PipeBlocks.LEAK)) L.setBlock(q, b.setValue(PipeBlocks.OPEN, open), Block.UPDATE_CLIENTS);
        }
    }

    /** Brings a stretch's lights back in a power cut. Otherwise it only clunks. */
    static class FuseBox extends PipeBlocks.Thing {
        FuseBox(Properties p, VoxelShape s, Property<?>... of) { super(p, s, of); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L) {
                L.playSound(null, at, PipeSounds.FUSE, SoundSource.BLOCKS, 1, 1);
                if (PipeDreams.in(L)) Dangers.back(L, Math.floorDiv(at.getX(), Maze.S), Math.floorDiv(at.getZ(), Maze.S), Maze.depthAt(at.getY()));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A bare bulb with a chain: it goes off and on. */
    static class Bulb extends PipeBlocks.Thing {
        Bulb(Properties p, VoxelShape s, Property<?>... of) { super(p, s, of); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L) {
                L.playSound(null, at, PipeSounds.CHAIN, SoundSource.BLOCKS, .8f, 1);
                if (!PipeDreams.in(L) || !Dangers.out(L, at)) L.setBlock(at, s.cycle(PipeBlocks.LIT), Block.UPDATE_CLIENTS);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Something somebody left. Take it and see what's in it: it's only there once. */
    static class Left extends PipeBlocks.Thing {
        Left(Properties p, VoxelShape s, Property<?>... of) { super(p, s, of); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            boolean box = s.is(PipeBlocks.CARTON), bag = s.is(PipeBlocks.LEFT);
            if (bag && s.getValue(PipeBlocks.LOOK3) != 0) return InteractionResult.PASS;                           // (a hat and a pair of gloves are only that)
            if (l instanceof ServerLevel L) {
                RandomSource r = L.getRandom();
                L.setBlock(at, L.getFluidState(at).createLegacyBlock(), Block.UPDATE_ALL);
                L.playSound(null, at, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, .8f, .9f);
                for (ItemStack i : box ? carton(r) : bag ? bag(r) : thermos(r)) if (!p.getInventory().add(i)) p.drop(i, false, null);
            }
            return InteractionResult.SUCCESS;
        }
    }

    static List<ItemStack> bag(RandomSource r) {
        List<ItemStack> out = new ArrayList<>();
        if (r.nextInt(10) < 6) Lore.pick(Lore.PIPES, r, out);
        if (r.nextInt(10) < 4) out.add(new ItemStack(Lights.BATTERY));
        if (r.nextInt(10) < 3) out.add(new ItemStack(CampItems.DUCT_TAPE));
        if (r.nextInt(10) < 2) out.add(new ItemStack(Level1Items.SCRAP_ALLOY, 1 + r.nextInt(2)));
        if (r.nextInt(20) == 0) out.add(new ItemStack(r.nextBoolean() ? CampItems.PIPE_WRENCH : Level1Items.ALLOY_PIPE));
        if (out.isEmpty()) out.add(new ItemStack(Lights.BATTERY));
        return out;
    }

    static List<ItemStack> thermos(RandomSource r) {
        List<ItemStack> out = new ArrayList<>(List.of(new ItemStack(SanityItems.ALMOND_WATER)));
        if (r.nextInt(10) < 5) Lore.pick(Lore.PIPES, r, out);
        return out;
    }

    /** Under the water, where hardly anybody gets: worth the breath. */
    static List<ItemStack> carton(RandomSource r) {
        List<ItemStack> out = new ArrayList<>(List.of(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(3))));
        out.add(new ItemStack(Lights.BATTERY, 1 + r.nextInt(3)));
        if (r.nextInt(10) < 4) out.add(new ItemStack(CampItems.HEADLAMP));
        if (r.nextInt(10) < 3) out.add(new ItemStack(CampItems.PIPE_WRENCH));
        if (r.nextInt(10) < 3) out.add(new ItemStack(CampItems.ROAD_FLARE, 2 + r.nextInt(3)));
        if (r.nextInt(10) < 5) Lore.pick(Lore.PIPES, r, out);
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        return out;
    }

    /** Flour that got here somehow. A little of it is always in the air. */
    static class Flour extends PipeBlocks.Thing {
        Flour(Properties p) { super(p, Block.box(0, 0, 0, 16, 1, 16)); }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) { return Shapes.empty(); }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (r.nextInt(3) == 0) l.addParticle(ParticleTypes.WHITE_ASH, p.getX() + r.nextDouble(), p.getY() + .4 + 2 * r.nextDouble(), p.getZ() + r.nextDouble(), 0, 0, 0);
        }
    }

    static Vec3 middle(BlockPos p) { return Vec3.atCenterOf(p); }
}
