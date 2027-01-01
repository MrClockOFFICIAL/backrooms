package net.lal.backrooms.fun;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What is behind the doors that say EXIT: Level 0, or the party. A fake always does the same thing, for everyone. */
public final class FunExits {
    public static final net.lal.backrooms.LevelLinks.Link EXIT = net.lal.backrooms.LevelLinks.way("fun_exit", "level_fun", "level0", "A plain grey door under an EXIT sign: a real one", "most aren't", false).hidden();

    private FunExits() {}

    /** WALL painted to look like more hall; TABLE one more laid table in a closet; DEEPER you come out further in; LAUGH nothing at all, and somebody finds it funny. */
    public enum Fake { WALL, TABLE, DEEPER, LAUGH }

    /** The plan's own word for a door, or null if there's none planned there (one somebody put there themselves). */
    public static FunPlan.Exit at(ServerLevel L, BlockPos low) {
        FunPlan p = Fun.plan(L, low);
        int x = Math.floorMod(low.getX(), FunPlan.S), z = Math.floorMod(low.getZ(), FunPlan.S);
        for (FunPlan.Exit e : p.exits) if (e.x() == x && e.z() == z) return e;
        return null;
    }

    public static Fake fake(long seed, BlockPos low) { return Fake.values()[FunPlan.dice(4, seed, low.getX(), low.getZ(), 0xFA4E)]; }

    public static void open(ServerLevel L, BlockPos low, Direction in, ServerPlayer p) {
        if (Ahead.waiting(p) || L.getBlockState(low).getValue(DoorBlock.OPEN)) return;
        FunPlan.Exit e = at(L, low);
        L.playSound(null, low, FunSounds.CLUNK, SoundSource.BLOCKS, .8f, .9f);
        if (e != null && e.real()) { out(p); return; }
        net.lal.backrooms.achieve.Feats.fooled(p);
        Fake k = fake(L.getSeed(), low);
        if (k == Fake.DEEPER) { deeper(L, low, p); return; }
        BlockPos back = low.relative(in);
        boolean ns = in.getAxis() == Direction.Axis.Z;
        for (int y = 0; y < 2; y++) {
            BlockState w = k == Fake.WALL ? FunBlocks.WALL.defaultBlockState().setValue(FunBlocks.Wall.AXIS, ns ? Direction.Axis.Z : Direction.Axis.X).setValue(FunBlocks.Wall.ROW, y).setValue(FunBlocks.WEAR, 1)
                    : k == Fake.TABLE ? y == 0 ? FunProps.state("table_round", in.getOpposite(), 0) : FunProps.state("balloon_black", in, 0) : FunBlocks.SHAFT.defaultBlockState();
            L.setBlock(back.above(y), w, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        swing(L, low, true);
        L.scheduleTick(low, FunBlocks.DOOR_EXIT, 100);
        if (k == Fake.LAUGH) { L.playSound(null, low, FunSounds.G_LAUGH, SoundSource.HOSTILE, 1.2f, 1f); FunThings.noise(L, low, 40, p); }
    }

    private static void swing(ServerLevel L, BlockPos low, boolean open) {
        for (int y = 0; y < 2; y++) { BlockState s = L.getBlockState(low.above(y)); if (s.is(FunBlocks.DOOR_EXIT)) L.setBlock(low.above(y), s.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); }
        L.playSound(null, low, FunSounds.DOOR, SoundSource.BLOCKS, .8f, open ? 1.1f : 1f);
    }

    static void shut(ServerLevel L, BlockPos low) { swing(L, low, false); }

    /** To Level 0: quiet, and nobody follows. */
    public static void out(ServerPlayer p) {
        ServerLevel L0 = Level0Dimension.level(p.level().getServer());
        if (L0 == null) return;
        BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 25);
        net.lal.backrooms.LevelLinks.by(p, EXIT);
        p.removeAttached(FunDoors.CAME_FROM);
        p.fallDistance = 0;
        BackroomsDims.send(p, L0, at.getX() + .5, at.getY(), at.getZ() + .5, p.getRandom().nextFloat() * 360);
    }

    /** Out of another door, two or three areas further from where it all starts. */
    private static void deeper(ServerLevel L, BlockPos low, ServerPlayer p) {
        double A = FunPlan.APART * FunPlan.S, dx = low.getX() - 32 - Math.rint((low.getX() - 32) / A) * A, dz = low.getZ() - 32 - Math.rint((low.getZ() - 32) / A) * A, d = Math.max(1, Math.hypot(dx, dz));
        int i = Math.floorDiv((int) (low.getX() + dx / d * 170), FunPlan.S), j = Math.floorDiv((int) (low.getZ() + dz / d * 170), FunPlan.S);
        BlockPos to = hall(FunPlan.of(L.getSeed(), i, j), low.asLong());
        Ahead.when(p, L, Ahead.Area.cell(i, j, FunPlan.S), () -> {
            Fun.ensureAt(L, to);
            p.fallDistance = 0;
            BackroomsDims.send(p, L, to.getX() + .5, to.getY(), to.getZ() + .5, p.getYRot() + 180);
            L.playSound(null, to, FunSounds.DOOR, SoundSource.BLOCKS, .8f, 1f);
        });
    }

    /** The middle of some piece of hall in an area. */
    public static BlockPos hall(FunPlan p, long roll) {
        java.util.List<BlockPos> can = new java.util.ArrayList<>();
        for (int a = 0; a < FunPlan.N; a++) for (int b = 0; b < FunPlan.N; b++) if (p.node[a][b] == -1 && Integer.bitCount(p.open[a][b]) >= 2) can.add(new BlockPos(p.i * FunPlan.S + a * 4 + 2, Fun.FLOOR + 1, p.j * FunPlan.S + b * 4 + 2));
        return can.get(Math.floorMod(FunPlan.mix(p.seed, roll), can.size()));
    }
}
