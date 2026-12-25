package net.lal.backrooms.longstair;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What falling down the middle very rarely makes of somebody: a small place put together out of their own world. Pieces cut from round where they came into the
 * backrooms, where they sleep and where the world begins, set in a row in the white, turned about, with a way through, their name on signs, and a door at the end.
 * Nothing in it can be broken or taken.
 */
final class OwnPlace {
    private OwnPlace() {}

    /** Half as wide as a piece is, how far apart they are, and how much of the ground and the air of each there is. */
    private static final int R = 8, APART = 19, DOWN = 5, UP = 10;

    private record Cut(ServerLevel from, BlockPos at) {}

    /** The places it's made from: up to three of them, and the same ones over again to make up four. */
    private static List<Cut> cuts(ServerPlayer p, RandomSource r) {
        var s = p.level().getServer();
        List<Cut> out = new ArrayList<>();
        String rp = p.getAttached(net.lal.backrooms.BackroomsDims.RETURN_POINT);
        if (rp != null) {
            String[] q = rp.split("\\|");
            for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().toString().equals(q[0]) && !net.lal.backrooms.BackroomsDims.isBackrooms(l)) out.add(new Cut(l, new BlockPos(Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3]))));
        }
        var bed = p.getRespawnConfig();
        if (bed != null && s.getLevel(bed.respawnData().dimension()) instanceof ServerLevel l && !net.lal.backrooms.BackroomsDims.isBackrooms(l)) out.add(new Cut(l, bed.respawnData().pos()));
        out.add(new Cut(s.overworld(), s.overworld().getRespawnData().pos()));
        for (int n = out.size(), i = 0; out.size() < 4; i++) out.add(new Cut(out.get(i % n).from, out.get(i % n).at.offset(r.nextInt(25) - 12, 0, r.nextInt(25) - 12)));
        return out;
    }

    private static boolean left(BlockState b) {
        return b.hasBlockEntity() || !b.getFluidState().isEmpty() && b.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
                || b.is(Blocks.NETHER_PORTAL) || b.is(Blocks.END_PORTAL) || b.is(Blocks.FIRE) || b.is(Blocks.SOUL_FIRE) || b.is(Blocks.BARRIER);
    }

    static void build(ServerLevel L, ServerPlayer p, Doors.Visit v, RandomSource r, java.util.function.BiConsumer<BlockPos, BlockState> put) {
        List<Cut> cuts = cuts(p, r);
        String name = p.getGameProfile().name();
        for (int i = 0; i < cuts.size(); i++) {
            Cut c = cuts.get(i);
            BlockPos to = v.mid.offset(i * APART, 0, 0);
            net.minecraft.world.level.block.Rotation turn = net.minecraft.world.level.block.Rotation.values()[i == 0 ? 0 : r.nextInt(4)];
            int feet = c.at.getY();
            for (int k = 0; k < 24 && !c.from.getBlockState(c.at.atY(feet)).getCollisionShape(c.from, c.at.atY(feet)).isEmpty(); k++) feet++;
            for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) for (int y = -DOWN; y <= UP; y++) {
                if (Math.hypot(x, z) > R + .5 - (y < -2 ? -2 - y : 0) * 1.6) continue;                     // (a lump of ground, not a box)
                BlockState b = c.from.getBlockState(new BlockPos(c.at.getX() + x, feet + y, c.at.getZ() + z));
                if (b.isAir() || left(b)) continue;
                BlockPos o = new BlockPos(x, y, z).rotate(turn);
                put.accept(to.offset(o), b.getBlock() instanceof FallingBlock ? StairBlocks.PLASTER.defaultBlockState() : b.rotate(turn));
            }
        }
        // a way through all of them, on whatever there was underfoot
        int end = (cuts.size() - 1) * APART + R + 3;
        BlockState floor = Blocks.OAK_PLANKS.defaultBlockState();
        for (int x = -2; x <= end; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos f = v.mid.offset(x, -1, z);
                BlockState b = L.getBlockState(f);
                if (b.isCollisionShapeFullBlock(L, f)) floor = b;
                else put.accept(f, floor);
                for (int y = 0; y < 3; y++) if (!L.getBlockState(f.above(1 + y)).isAir()) put.accept(f.above(1 + y), Blocks.AIR.defaultBlockState());
            }
            if (x > 3 && x < end - 2 && x % 7 == 5) {
                BlockPos s = v.mid.offset(x, 0, x % 2 == 0 ? -1 : 1);
                put.accept(s, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, r.nextInt(16)));
                if (L.getBlockEntity(s) instanceof SignBlockEntity e) {
                    int line = r.nextInt(4);
                    List<Component> t = new ArrayList<>();
                    for (int k = 0; k < 4; k++) t.add(Component.literal(k == line || r.nextInt(6) == 0 ? name : ""));
                    e.setText(new SignText(t, t, DyeColor.BLACK, false), SignTextSlot.FRONT);
                    L.sendBlockUpdated(s, L.getBlockState(s), L.getBlockState(s), Block.UPDATE_CLIENTS);
                }
            }
        }
        v.exit = v.mid.offset(end, 0, 0);
        BlockState[] d = Doors.pair(Direction.WEST, 3);
        put.accept(v.exit, d[0]);
        put.accept(v.exit.above(), d[1]);
    }
}
