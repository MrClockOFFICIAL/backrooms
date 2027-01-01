package net.lal.backrooms.collective;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.collective.plan.Gen;
import net.lal.backrooms.collective.plan.Vox;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Collective builds itself, about once an hour, and only where nobody's looking: a corridor that wasn't there, a wall across one that was
 * (if there's another way round), one more copy of the room. It never touches ground a player has changed.
 */
public final class Growing {
    /** Test hooks: build at the next chance; how many it has built; the last one's middle and kind. */
    public static boolean now;
    public static int built, lastKind;
    public static BlockPos last;
    private static boolean due;

    private Growing() {}

    /** Everything already built in a world, told to what works the level out. */
    static void load(ServerLevel L, Gen g) {
        List<String> all = new ArrayList<>();
        for (String s : Collective.Data.get(L).notes) if (s.startsWith("built|")) all.add(s);
        all.sort(java.util.Comparator.comparingInt(s -> Integer.parseInt(s.split("\\|")[1])));
        for (String s : all) {
            String[] q = s.split("\\|");
            g.change(n(q[2]), n(q[3]), new int[]{n(q[4]), n(q[5]), n(q[6]), n(q[7])});
        }
    }

    private static int n(String s) { return Integer.parseInt(s); }

    static void tick(ServerLevel L) {
        if (L.getGameTime() % 20 != 0) return;
        RandomSource r = L.getRandom();
        double hour = CollectiveConfig.get().buildsPerHour;
        if (hour <= 0 && !now) return;
        if (now || r.nextDouble() < hour / 3600) due = true;
        if (!due) return;
        List<ServerPlayer> in = L.getPlayers(p -> p.isAlive());
        if (in.isEmpty()) return;
        ServerPlayer p = in.get(r.nextInt(in.size()));
        for (int t = 0; t < 4; t++) if (attempt(L, p, r)) { due = now = false; return; }
    }

    private static boolean attempt(ServerLevel L, ServerPlayer p, RandomSource r) {
        Gen g = Collective.gen(L);
        int x = p.getBlockX() + r.nextInt(97) - 48, z = p.getBlockZ() + r.nextInt(97) - 48, sx = Math.floorDiv(x, Gen.SECTOR), sz = Math.floorDiv(z, Gen.SECTOR);
        int i = Math.floorDiv(x - sx * Gen.SECTOR - 8, 16), j = Math.floorDiv(z - sz * Gen.SECTOR - 8, 16);
        if (i < 0 || j < 0) return false;
        int x0 = sx * Gen.SECTOR + 8 + 16 * i, z0 = sz * Gen.SECTOR + 8 + 16 * j;
        BlockPos mid = new BlockPos(x0 + 8, Gen.MAIN + 2, z0 + 8);
        if (!L.isLoaded(new BlockPos(x0 - 4, 60, z0 - 4)) || !L.isLoaded(new BlockPos(x0 + 20, 60, z0 + 20)) || !L.isLoaded(new BlockPos(x0 - 4, 60, z0 + 20)) || !L.isLoaded(new BlockPos(x0 + 20, 60, z0 - 4))) return false;
        List<int[]> could = g.could(sx, sz, i, j);
        if (could.isEmpty()) return false;
        int[] c = could.get(r.nextInt(could.size()));
        // the old and the new, side by side
        Vox was = g.vox(x0 - 4, z0 - 4, x0 + 20, z0 + 20);
        g.change(sx, sz, c);
        Vox will = g.vox(x0 - 4, z0 - 4, x0 + 20, z0 + 20);
        List<BlockPos> at = new ArrayList<>();
        AABB box = null;
        boolean ok = true;
        for (int a = x0 - 3; a <= x0 + 19 && ok; a++) for (int b = z0 - 3; b <= z0 + 19 && ok; b++) for (int y = Gen.MAIN - 1; y <= Gen.MAIN + 10; y++) {
            int o = was.result(a, y, b), n = will.result(a, y, b);
            if (o == n) continue;
            BlockPos q = new BlockPos(a, y, b);
            if (!L.getBlockState(q).is(state(o).getBlock())) { ok = false; break; }                // someone has been at it
            at.add(q);
            AABB one = new AABB(q);
            box = box == null ? one : box.minmax(one);
        }
        if (ok && box != null) {
            for (ServerPlayer q : L.players()) if (sees(L, q, box)) { ok = false; break; }
            if (ok && !L.getEntitiesOfClass(LivingEntity.class, box.inflate(3)).isEmpty()) ok = false;
        }
        if (!ok || box == null) { g.unchange(sx, sz); return false; }
        for (BlockPos q : at) L.setBlock(q, state(will.result(q.getX(), q.getY(), q.getZ()), q.getY()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        Collective.Data d = Collective.Data.get(L);
        int count = 0;
        for (String s : d.notes) if (s.startsWith("built|")) count++;
        d.notes.add("built|" + count + "|" + sx + "|" + sz + "|" + c[0] + "|" + c[1] + "|" + c[2] + "|" + c[3]);
        d.setDirty();
        built++;
        lastKind = c[0];
        last = BlockPos.containing(box.getCenter());
        if (r.nextInt(3) == 0) L.playSound(null, last, LevelSounds.COLLECTIVE_IMPACT, SoundSource.AMBIENT, .8f, .7f);      // now and then you hear it
        return true;
    }

    private static BlockState state(int code, int y) { return code < 0 ? state(code) : CollectiveGen.state(code, y); }

    private static BlockState state(int code) { return code < 0 ? CollectiveBlocks.CONCRETE.defaultBlockState() : CollectiveGen.state(code); }

    /** Whether any of it is too near someone, or in front of them with nothing between. */
    private static boolean sees(ServerLevel L, ServerPlayer p, AABB b) {
        if (b.distanceToSqr(p.getEyePosition()) < 14 * 14) return true;
        if (b.distanceToSqr(p.getEyePosition()) > 160 * 160) return false;
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1);
        for (double u = 0; u <= 1; u += .25) for (double v = 0; v <= 1; v += .25) for (double w = .1; w < 1; w += .4) {
            Vec3 at = new Vec3(b.minX + (b.maxX - b.minX) * u, b.minY + (b.maxY - b.minY) * w, b.minZ + (b.maxZ - b.minZ) * v), to = at.subtract(eye);
            if (to.normalize().dot(look) < -.25) continue;                                      // behind you
            HitResult h = L.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            if (h.getType() == HitResult.Type.MISS || h.getLocation().distanceToSqr(at) < 2.3) return true;
        }
        return false;
    }
}
