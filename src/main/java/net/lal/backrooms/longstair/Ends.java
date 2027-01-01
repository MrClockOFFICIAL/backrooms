package net.lal.backrooms.longstair;

import java.util.List;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The far ends of the staircase: the last step and the door by it, how far out nobody comes back from, and what the stairs are like past the end of the numbers. */
public final class Ends {
    public static final net.lal.backrooms.LevelLinks.Link TOP = net.lal.backrooms.LevelLinks.way("last_step", "level_64bit", "overworld", "The door by the last step", "one, at the very top", false);
    public static final net.lal.backrooms.LevelLinks.Link SHORT = net.lal.backrooms.LevelLinks.way("last_step_short", "level_64bit", "level0", "The same door, now and then", () -> net.lal.backrooms.LevelLinks.oneIn(StairConfig.get().topToLevel0) + " times", false);

    private Ends() {}

    /** Test hooks: how many have gone out at the top, and how many of those to Level 0; people turned round on their way back to a room that's gone. */
    public static int out, down, turned;
    /** Test hook: 0 the next one goes home, 1 to Level 0. */
    public static int next = -1;

    static void init() { ServerTickEvents.END_SERVER_TICK.register(Ends::tick); }

    // ------------------------------------------------------------------ the point of no return

    private static void tick(MinecraftServer s) {
        if (s.getTickCount() % 20 != 0) return;
        ServerLevel L = LongStair.level(s);
        if (L == null) return;
        Columns.Data d = Columns.Data.get(L);
        if (d.lost.removeIf(u -> s.getPlayerList().getPlayer(u) instanceof ServerPlayer p && !LongStair.in(p.level()) && p.isAlive())) d.setDirty();   // (they've left the level: it's as it was)
        for (ServerPlayer p : List.copyOf(L.players())) {
            Num n = Columns.number(p);
            if (n == null) continue;
            if (!n.real() || Math.abs((double) n.n()) >= StairConfig.get().noReturn) { if (d.lost.add(p.getUUID())) d.setDirty(); }
            else if (lost(p) && Math.abs((double) n.n()) < 3000 && !Ahead.waiting(p) && LongStair.onStairs(p.getX() - Columns.of(p).x(), p.getZ() - Columns.of(p).z())) {
                turned++;                                                               // it isn't there: only more stairs
                Columns.go(p, n.plus((n.side() < 0 ? -72_000L : 72_000L)), null);
            }
        }
    }

    /** Whether the Starting Room is gone for somebody. */
    public static boolean lost(ServerPlayer p) { return LongStair.in(p.level()) && Columns.Data.get((ServerLevel) p.level()).lost.contains(p.getUUID()); }

    // ------------------------------------------------------------------ the top

    /** Whether a quarter turn has the last step in it, or is past it. */
    static boolean top(Num quarter) { return quarter.plus(Deco.QUARTER - 1).compareTo(Num.TOP) >= 0; }

    /** The last step, and past it a platform of the same concrete, with a stretch of wall at the end of it and a door in that. */
    static void build(ServerLevel L, Columns.Column c, int q, Num at, Deco.Putting put) {
        int last = at.compareTo(Num.TOP) > 0 ? -1 : (int) Num.TOP.minus(at);
        for (int j = last + 1; j < Deco.QUARTER; j++) for (BlockPos p : Restless.set(L, c, q * Deco.QUARTER + j, false)) put.was(p);
        if (last < 0) return;
        int k = q * Deco.QUARTER + last, y = Math.floorDiv(k, 2) - 1;                    // (the platform's top is at the last step's, or half a step under it)
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) {
            double r = Math.hypot(x + .5, z + .5), a = Math.toDegrees(Math.atan2(z + .5, x + .5)) - (k + .5) * 5;
            a -= 360 * Math.floor((a + 90) / 360);
            if (r < 11.5 || r > 21 || a < 3.2 || a > 74) continue;
            put.at(new BlockPos(c.x() + x, y, c.z() + z), StairBlocks.FLOOR.defaultBlockState());
        }
        double a = Math.toRadians((k + .5) * 5 + 62.5);
        Direction back = Direction.getApproximateNearest(Math.sin(a), 0, -Math.cos(a)), side = back.getClockWise();
        BlockPos door = BlockPos.containing(c.x() + Math.cos(a) * 16, y + 1, c.z() + Math.sin(a) * 16);
        RandomSource r = RandomSource.create(64);
        for (int b = -3; b <= 3; b++) for (int u = 0; u < 7; u++) if (b != 0 || u > 1) put.at(door.relative(side, b).above(u), (r.nextInt(4) == 0 ? StairBlocks.WALL_STAINED : StairBlocks.WALL).defaultBlockState());
        for (int b = -3; b <= 3; b++) { BlockPos f = door.relative(side, b).below(); put.at(f, StairBlocks.FLOOR.defaultBlockState()); put.at(f.relative(back), StairBlocks.FLOOR.defaultBlockState()); }
        BlockState d = RemainBlocks.LAST_DOOR.defaultBlockState().setValue(StairBlocks.Turned.FACING, back);
        put.at(door, d);
        put.at(door.above(), d.setValue(RemainBlocks.Door.HIGH, true));
    }

    /** Out: nearly always back to where you came into the backrooms from; now and then only as far as Level 0. */
    static void leave(ServerLevel L, ServerPlayer p, BlockPos at) {
        if (p.isSpectator() || Ahead.waiting(p)) return;
        L.playSound(null, at, StairSounds.LAST_DOOR, SoundSource.BLOCKS, 2, 1);
        boolean zero = next >= 0 ? next == 1 : p.getRandom().nextInt(Math.max(1, StairConfig.get().topToLevel0)) == 0 && StairConfig.get().topToLevel0 > 0;
        next = -1;
        p.setTicksFrozen(0);
        p.resetFallDistance();
        out++;
        ServerLevel l0 = Level0Dimension.level(L.getServer());
        if (zero && l0 != null) {
            down++;
            BlockPos s = Level0Dimension.randomSpot(l0, p.getRandom(), 25);
            net.lal.backrooms.LevelLinks.by(p, SHORT);
            BackroomsDims.send(p, l0, s.getX() + .5, s.getY(), s.getZ() + .5, p.getRandom().nextFloat() * 360);
        } else {                                                                          // as the Exit does: somewhere out in the open, not far from where the world begins
            BlockPos o = L.getServer().overworld().getRespawnData().pos();
            net.lal.backrooms.LevelLinks.by(p, TOP);
            net.lal.backrooms.level0.ExitDoors.getOut(p, new BlockPos(o.getX() / 12 + p.getRandom().nextInt(161) - 80, 0, o.getZ() / 12 + p.getRandom().nextInt(161) - 80));
        }
    }

    // ------------------------------------------------------------------ past the end of the numbers

    /** How many of the steps there are missing, and how many blocks of the wall and loose steps are wrong. */
    static void broken(ServerLevel L, Columns.Column c, int q, Num at, Deco.Putting put) {
        RandomSource r = RandomSource.create(at.hash(L.getSeed(), 21));
        boolean gap = false;
        for (int j = 0; j < Deco.QUARTER; j++) {
            int k = q * Deco.QUARTER + j;
            if (!gap && j > 1 && j < Deco.QUARTER - 1 && r.nextInt(14) == 0) { gap = true; for (BlockPos p : Restless.set(L, c, k, false)) put.was(p); continue; }
            gap = false;
            if (r.nextInt(7) != 0) continue;                                              // a step that's there twice
            double a = Math.toRadians((k + .5) * 5 + r.nextInt(9) - 4), out = r.nextBoolean() ? 19.5 + r.nextInt(3) : 10.5 - r.nextInt(3);
            put.at(BlockPos.containing(c.x() + Math.cos(a) * out, k / 2. + r.nextInt(5) - 2, c.z() + Math.sin(a) * out), StairBlocks.TREAD.defaultBlockState().setValue(StairBlocks.KIND, r.nextInt(3)));
        }
        for (int i = 0; i < 30; i++) {                                                    // bits of something else hanging about the steps, never where you walk
            double a = Math.toRadians((q * Deco.QUARTER + r.nextInt(Deco.QUARTER)) * 5), out = r.nextBoolean() ? 18.5 + r.nextInt(5) : 11.5 - r.nextInt(5);
            BlockPos p = BlockPos.containing(c.x() + Math.cos(a) * out, q * 9 + r.nextInt(12), c.z() + Math.sin(a) * out);
            BlockState w = RemainBlocks.WRONG.defaultBlockState().setValue(RemainBlocks.KIND, r.nextInt(4));
            for (int u = 0, n = 1 + r.nextInt(4); u < n; u++) { put.at(p, w); p = p.relative(Direction.getRandom(r)); if (Math.abs(Math.hypot(p.getX() + .5 - c.x(), p.getZ() + .5 - c.z()) - 15.5) < 2.8) break; }
        }
        for (int i = 0; i < 10; i++) {                                                    // and pieces of the shaft that aren't what they were
            double a = r.nextDouble() * Math.PI * 2;
            int y = q * 9 + r.nextInt(9), kind = r.nextInt(4), n = 1 + r.nextInt(6);
            for (int o = (int) LongStair.WALL - 4; o < LongStair.WALL + 2; o++) {
                BlockPos p = BlockPos.containing(c.x() + Math.cos(a) * o, y, c.z() + Math.sin(a) * o);
                if (LongStair.at(p.getX(), p.getY(), p.getZ()) == null) continue;
                for (int u = 0; u < n; u++) if (LongStair.at(p.getX(), p.getY() + u, p.getZ()) != null) put.at(p.above(u), RemainBlocks.WRONG.defaultBlockState().setValue(RemainBlocks.KIND, kind));
                break;
            }
        }
    }
}
