package net.lal.backrooms.longstair;

import java.util.ArrayList;
import java.util.List;

import com.mojang.math.Transformation;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The steps that won't lie still. Never one near anybody: some way up or down a step lifts off, drifts, tilts, and settles back where it was. While it's off, its
 * blocks aren't there and what's seen is one of the game's own block displays, so everybody sees the same. Come close, and it drops back into place at once.
 */
public final class Restless {
    private Restless() {}

    private static final String TAG = "backrooms_step";
    /** Steps between the nearest player and one that starts to move, and as far as it's worth moving one. */
    public static final int NEAR = 9, FAR = 46;
    /** Ticks: getting there, staying off its place, and coming back. */
    private static final int GO = 50, STAY = 40, BACK = 50;

    private static final class Off {
        final Columns.Column c;
        final int k;
        final Num at;
        final Vec3 place;
        final Display.BlockDisplay shown;
        int age;

        Off(Columns.Column c, int k, Vec3 place, Display.BlockDisplay d) { this.c = c; this.k = k; at = c.base.plus(k); this.place = place; shown = d; }
    }

    private static final List<Off> OFF = new ArrayList<>();
    /** Test hooks: how many have started to move and settled again; how many dropped back because somebody came. */
    public static int moved, settled, dropped;

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Restless::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { ServerLevel L = LongStair.level(s); if (L != null) for (Off o : List.copyOf(OFF)) end(L, o); });
        ServerEntityEvents.ENTITY_LOAD.register((e, L) -> { if (e instanceof Display.BlockDisplay && e.entityTags().contains(TAG) && OFF.stream().noneMatch(o -> o.shown == e) && e != making) e.discard(); });
    }

    static void clear() { OFF.clear(); }

    // ------------------------------------------------------------------ taking a step's blocks away

    /** Takes one step's blocks out of the stairs (what's left is the half of each that belongs to its neighbour), or puts them back. */
    static List<BlockPos> set(ServerLevel L, Columns.Column c, int k, boolean there) {
        List<BlockPos> done = new ArrayList<>();
        int y = Math.floorDiv(k - 1, 2);
        StairBlocks.Half mine = Math.floorMod(k - 1, 2) == 0 ? StairBlocks.Half.LOW : StairBlocks.Half.HIGH;
        Vec3 m = LongStair.middle(k);
        for (int x = (int) Math.floor(m.x) - 3; x <= m.x + 3; x++) for (int z = (int) Math.floor(m.z) - 3; z <= m.z + 3; z++) {
            BlockState whole = LongStair.step(x, y, z, false);
            if (whole == null || !StairBlocks.Step.has(whole, mine)) continue;
            BlockPos p = new BlockPos(c.x() + x, y, c.z() + z);
            BlockState now = L.getBlockState(p);
            boolean other = now.is(StairBlocks.STEP) && now.getValue(StairBlocks.Step.PART) != mine && StairBlocks.Step.has(whole, mine.other());
            if (!now.is(StairBlocks.STEP) && !now.isAir()) continue;                      // (something else has been put there)
            BlockState to = there ? other ? whole : whole.setValue(StairBlocks.Step.PART, StairBlocks.Step.has(whole, mine.other()) ? mine : StairBlocks.Half.BOTH)
                    : other ? whole.setValue(StairBlocks.Step.PART, mine.other()) : Blocks.AIR.defaultBlockState();
            if (to != now) L.setBlock(p, to, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            done.add(p);
        }
        return done;
    }

    // ------------------------------------------------------------------ every tick

    private static void tick(MinecraftServer s) {
        ServerLevel L = LongStair.level(s);
        if (L == null) return;
        for (Off o : List.copyOf(OFF)) one(L, o);
        int every = StairConfig.get().stepMoves * 20;
        if (every <= 0 || L.players().isEmpty()) return;
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) if (!p.isSpectator() && !Perils.room(p) && r.nextInt(every) == 0) {
            Columns.Column c = Columns.of(p);
            if (c != null && Columns.near(c, p)) start(L, c, LongStair.under(p.getY()) + (r.nextInt(3) == 0 ? -1 : 1) * (NEAR + r.nextInt(FAR - NEAR)));
        }
    }

    private static Display.BlockDisplay making;

    /** Sets a step moving, if it may. */
    public static boolean start(ServerLevel L, Columns.Column c, int k) {
        if (c.id == Columns.UP && k < 2 * LongStair.ROOM_H + 6 || c.id == Columns.DOWN && k > -8) return false;       // (the Starting Room's stay put)
        if (Deco.crumbled(L.getSeed(), c.base.plus(k)) || c.base.plus(k).compareTo(Num.TOP) >= 0) return false;
        Vec3 m = LongStair.middle(k), at = new Vec3(c.x() + m.x, m.y - 7 / 16., c.z() + m.z);
        if (!L.isLoaded(BlockPos.containing(at)) || close(L, at, 4)) return false;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {                      // (nor one with something lying on it)
            BlockState on = L.getBlockState(BlockPos.containing(at.x + x, m.y, at.z + z));
            if (!on.isAir() && !on.is(StairBlocks.STEP)) return false;
        }
        for (Off o : OFF) if (o.c == c && Math.abs(o.k - k) < 4) return false;
        making = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, L);
        Off o = new Off(c, k, at, making);
        OFF.add(o);
        making.setPos(at);
        making.addTag(TAG);
        making.setBlockState(StairBlocks.TREAD.defaultBlockState().setValue(StairBlocks.KIND, Math.floorMod(k, 72) % 3));
        making.setViewRange(3);
        making.setTransformation(pose(k, 0, 0, 0, 0, 0));
        L.addFreshEntity(making);
        making = null;
        moved++;
        return true;
    }

    /** How it lies: moved outwards, up and along, tipped, and turned (degrees). */
    private static Transformation pose(int k, double out, double up, double along, double tip, double turn) {
        double a = Math.toRadians((k + .5) * 5);
        Quaternionf q = new Quaternionf().rotateY((float) (-a + Math.toRadians(turn))).rotateX((float) Math.toRadians(tip));
        Vector3f t = q.transform(new Vector3f(-.5f, 0, -.5f)).add((float) (Math.cos(a) * out - Math.sin(a) * along), (float) up, (float) (Math.sin(a) * out + Math.cos(a) * along));
        return new Transformation(t, q, new Vector3f(1, 1, 1), new Quaternionf());
    }

    private static boolean close(ServerLevel L, Vec3 at, double d) {
        for (ServerPlayer p : L.players()) if (!p.isSpectator() && Math.abs(p.getY() - at.y) < 6 && Math.hypot(p.getX() - at.x, p.getZ() - at.z) < d) return true;
        return false;
    }

    private static void one(ServerLevel L, Off o) {
        o.age++;
        boolean near = close(L, o.place, 3.6);
        if (near || o.shown.isRemoved() || !o.c.base.plus(o.k).equals(o.at)) {                  // somebody's coming, or the shaft's become another stretch
            if (near) { dropped++; thud(L, o); }
            end(L, o);
            return;
        }
        if (o.age == 4) set(L, o.c, o.k, false);                                                // (the display's there by now: no gap to be seen)
        if (o.age == 8) {
            RandomSource r = RandomSource.create(o.at.hash(L.getSeed(), 61) + L.getGameTime() / 6000);
            to(o, pose(o.k, r.nextDouble() * .5 - .1, .12 + r.nextDouble() * .4, r.nextDouble() * .3 - .15, r.nextDouble() * 22 - 11, r.nextDouble() * 16 - 8), GO);
            grind(L, o);
        }
        if (o.age == 8 + GO + STAY) { to(o, pose(o.k, 0, 0, 0, 0, 0), BACK); grind(L, o); }
        int home = 8 + GO + STAY + BACK + 3;
        if (o.age == home) { set(L, o.c, o.k, true); thud(L, o); }
        if (o.age == home + 4) { settled++; end(L, o); }
    }

    private static void to(Off o, Transformation t, int ticks) {
        o.shown.setTransformationInterpolationDelay(0);
        o.shown.setTransformationInterpolationDuration(ticks);
        o.shown.setTransformation(t);
    }

    private static void end(ServerLevel L, Off o) {
        OFF.remove(o);
        set(L, o.c, o.k, true);
        o.shown.discard();
    }

    private static void grind(ServerLevel L, Off o) { L.playSound(null, o.place.x, o.place.y, o.place.z, StairSounds.GRIND, SoundSource.BLOCKS, 2.2f, 1); }

    private static void thud(ServerLevel L, Off o) {
        L.playSound(null, o.place.x, o.place.y, o.place.z, StairSounds.SETTLE, SoundSource.BLOCKS, 2.6f, 1);
        L.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, StairBlocks.FLOOR.defaultBlockState()), o.place.x, o.place.y, o.place.z, 14, 1, .05, 1, 0);
    }
}
