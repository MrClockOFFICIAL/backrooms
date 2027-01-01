package net.lal.backrooms.longstair;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Level 9223372036854775807, "64-bit Integer": a staircase of floating steps in a shaft, numbered from end to end of a long, and the Starting Room at step 0.
 *
 * <p>The world holds a few shafts ("columns", {@link Columns}), each {@link #HIGH} blocks tall and all exactly alike: they come out of the chunk generator
 * ({@link StairGen}) complete, for the stair repeats every turn. What a step's number is, and so what is on it, is worked out ({@link Num}, {@link Deco}).
 * See docs/plans/level-64bit.md.
 */
public final class LongStair {
    public static final net.lal.backrooms.LevelLinks.Link SHELF = net.lal.backrooms.LevelLinks.way("flickering_shelf", "level0", "level_64bit", "The flickering shelf in The End Is Near", () -> net.lal.backrooms.LevelLinks.oneIn(StairConfig.get().shelf) + " of its shops", false);

    private LongStair() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level_64bit"));
    public static final String NAME = "Level 9223372036854775807", SHORT = "64-bit Integer";
    public static final int MIN_Y = -1024, HIGH = 2048;
    /** Steps, and blocks, in a turn. */
    public static final int TURN = 72, TURN_Y = 36;
    /** The steps run from this far from the middle to that far; the shaft's wall is out here. */
    public static final double RI = 14, RO = 17, MID = 15.5, WALL = 44;
    /** The Starting Room: its floor's top is y 0 (step 0), this high; and from here out, east, there is no room, but the other columns. */
    public static final int ROOM_H = 34, COLUMNS_X = 20_000_000, COLUMN_GAP = 512, ROOM_END = COLUMNS_X - 4096;
    public static final int PILLARS = 40;

    private static final short[][][] CELL = new short[9][32][32], RAILED = new short[9][32][32];
    /** How far up the white balustrade goes from the Starting Room's floor, in blocks. */
    public static final int BALUSTRADE = 22;

    static {
        for (short[][] a : CELL) for (short[] b : a) java.util.Arrays.fill(b, (short) -1);
        for (short[][] a : RAILED) for (short[] b : a) java.util.Arrays.fill(b, (short) -1);
        for (long[] r : StepTable.RAILED) RAILED[(int) r[0]][(int) r[2] + 8][(int) r[3] + 8] = (short) r[1];
        for (long[] r : StepTable.ROWS) CELL[(int) r[0]][(int) r[2] + 8][(int) r[3] + 8] = (short) r[1];
    }

    public static void init() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level_64bit"), StairGen.CODEC);
        StairBlocks.init();
        StairNet.init();
        Columns.init();
        StairLifts.init();
        Perils.init();
        Restless.init();
        RemainBlocks.init();
        Doors.init();
        Ends.init();
    }

    public static boolean in(Level l) { return l.dimension() == KEY; }

    public static ServerLevel level(MinecraftServer s) { return s.getLevel(KEY); }

    // ------------------------------------------------------------------ the shape (x and z from the middle of a column)

    public static BlockState step(int x, int y, int z, boolean railed) {
        if (x < -19 || x > 18 || z < -19 || z > 18) return null;
        int t = Math.floorMod(y, 9), q = Math.floorMod(Math.floorDiv(y, 9), 4);
        for (int k = 0; k < q; k++) { int o = x; x = z; z = -o - 1; }
        if (x < -8 || x > 23 || z < -8 || z > 23) return null;
        int c = (railed ? RAILED : CELL)[t][x + 8][z + 8];
        if (railed) return c < 0 ? null : StairBlocks.RAILED.defaultBlockState().setValue(StairBlocks.Step.LAYER, t).setValue(StairBlocks.Railed.CELL, c).setValue(StairBlocks.Step.QUARTER, q);
        return c < 0 ? null : StairBlocks.STEP.defaultBlockState().setValue(StairBlocks.Step.LAYER, t).setValue(StairBlocks.Step.CELL, c).setValue(StairBlocks.Step.QUARTER, q);
    }

    /** The shaft's wall: eight bays, each a pillar, a stretch of wall and a tall gap onto the white. */
    private static BlockState wall(int x, int y, int z) {
        double cx = x + .5, cz = z + .5, r = Math.sqrt(cx * cx + cz * cz);
        if (r < WALL - 3 || r >= WALL + 2) return null;
        double bay = Math.toDegrees(Math.atan2(cz, cx)) / 45 + 8.5;
        bay -= Math.floor(bay);                                                          // (0 to 1, a pillar in the middle)
        boolean pillar = Math.abs(bay - .5) < .085;
        if (r < WALL) return pillar ? StairBlocks.PILLAR.defaultBlockState() : null;
        if (pillar) return StairBlocks.PILLAR.defaultBlockState();
        boolean gap = bay < .28 || bay > .72;
        if (gap && Math.floorMod(y, TURN_Y) >= 5) return null;
        return ((x * 7349 ^ z * 9151) >> 3 & 7) < 2 ? StairBlocks.WALL_STAINED.defaultBlockState() : StairBlocks.WALL.defaultBlockState();
    }

    /** What the generator puts at a place, or null for air. */
    public static BlockState at(int x, int y, int z) {
        if (x >= Doors.X - 2048) return Doors.ground(x, y, z);
        if (x >= ROOM_END) {
            int cx = x - COLUMNS_X, cz = z - Math.floorDiv(z + COLUMN_GAP / 2, COLUMN_GAP) * COLUMN_GAP;
            if (cx < -48 || cx > 48 || cz < -48 || cz > 48) return null;
            BlockState s = step(cx, y, cz, false);
            return s != null ? s : wall(cx, y, cz);
        }
        boolean mid = x >= -48 && x < 48 && z >= -48 && z < 48;
        if (mid) {
            BlockState s = step(x, y, z, y >= 0 && y < BALUSTRADE);
            if (s != null) return s;
            if (x == 17 && y == 0 && z == -1) return StairBlocks.NEWEL.defaultBlockState();                        // where it starts, on the floor
        }
        if (y < -3 || y > ROOM_H + 1) return mid ? wall(x, y, z) : null;
        if (y < 5) {
            BlockState s = StairLifts.room(x, y, z);
            if (s != null) return s.isAir() ? null : s;
        }
        boolean floor = y < 0, roof = y >= ROOM_H;
        if (floor || roof) {
            if (mid && Math.hypot(x + .5, z + .5) < 20.5 && !(floor && x >= 17 && z >= -3 && z < 3)) return null;        // the hole it goes down, and up, through
            return (floor ? StairBlocks.FLOOR : StairBlocks.CEILING).defaultBlockState();
        }
        if (x == 18 && y == 1 && z >= 19 && z <= 20) return StairBlocks.TALLY.defaultBlockState().setValue(StairBlocks.Turned.FACING, net.minecraft.core.Direction.WEST);
        return pillar(x, z) ? StairBlocks.PILLAR.defaultBlockState() : null;
    }

    /** The Starting Room's columns: four blocks thick, every {@link #PILLARS}. */
    static boolean pillar(int x, int z) { return Math.floorMod(x + PILLARS / 2 + 2, PILLARS) < 4 && Math.floorMod(z + PILLARS / 2 + 2, PILLARS) < 4; }

    // ------------------------------------------------------------------ steps and places

    /** Where the middle of step k of a column's own count is (k 0: the top of the Starting Room's floor), from the column's middle. */
    public static Vec3 middle(int k) {
        double a = Math.toRadians((k + .5) * 5);
        return new Vec3(MID * Math.cos(a), k / 2., MID * Math.sin(a));
    }

    /** Facing up the stairs there. */
    public static float uphill(int k) { return (float) net.minecraft.util.Mth.wrapDegrees((k + .5) * 5); }

    /** Which step of the column's own count somebody at this place (from the middle) is standing on or over: the one whose top is at or just under them. */
    public static int under(double y) { return (int) Math.floor(y * 2 + 1e-3); }

    public static boolean onStairs(double x, double z) { double r = Math.hypot(x, z); return r > RI - .3 && r < RO + .3; }

    /** Somebody's camp by the foot of the stairs, left as it was: put there once, the first time anybody comes. */
    private static void camp(ServerLevel L) {
        Columns.Data d = Columns.Data.get(L);
        if (d.camped) return;
        d.camped = true;
        d.setDirty();
        var r = net.minecraft.util.RandomSource.create(L.getSeed() ^ 0x64);
        for (int i = 0; i < 60; i++) {
            double a = r.nextDouble() * Math.PI * 2, out = 27 + r.nextDouble() * 8;
            BlockPos at = BlockPos.containing(Math.cos(a) * out, 0, Math.sin(a) * out);
            if (net.lal.backrooms.camp.Camps.tryBuild(L, at, r, net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE, false) != null) return;
        }
    }

    /** Test hook: how many have come through the shelf. */
    public static int through;

    /** Somebody walking into the wrong shelf in The End Is Near: well inside it, they're through. Nobody tells them anything. */
    public static void shelf(ServerLevel L, ServerPlayer p, BlockPos at) {
        if (p.isSpectator() || Ahead.waiting(p) || Math.abs(p.getX() - at.getX() - .5) > .32 || Math.abs(p.getZ() - at.getZ() - .5) > .32) return;
        if (!enter(p)) return;
        through++;
        net.lal.backrooms.LevelLinks.by(p, SHELF);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.NOCLIPPED, p, "shelf");
        L.playSound(null, at, net.lal.backrooms.LevelSounds.FLICKER, net.minecraft.sounds.SoundSource.BLOCKS, 1.4f, .6f);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 100, 0, false, false));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 30, 0, false, false));
    }

    /** Into the Starting Room, not far from the stairs. */
    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        double a = p.getRandom().nextDouble() * Math.PI * 2, r = 27 + p.getRandom().nextDouble() * 8;
        double x = Math.cos(a) * r, z = Math.sin(a) * r;
        if (at((int) Math.floor(x), 0, (int) Math.floor(z)) != null) x += 5;
        double fx = x, fz = z;
        Ahead.when(p, L, Ahead.Area.around(0, 0, 47), () -> { camp(L); BackroomsDims.send(p, L, fx, 0, fz, (float) Math.toDegrees(Math.atan2(fx, -fz))); });
        return true;
    }
}
