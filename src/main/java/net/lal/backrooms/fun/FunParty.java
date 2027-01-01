package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Party [BRIEF; ANSWER 24 Dec: how it ends]. Deep in, once in many hours: every light comes on, the music comes up, and all of them within reach go to one room and sing. They're waiting for you. After
 * about ninety seconds it stops in the middle of a word, and it's dark for ten; when the lights come back there's nobody, and one present, with your name on it.
 */
public final class FunParty {
    private FunParty() {}

    /** Hours somebody spends deep in, on average, for one of these (0: never). */
    public static volatile double HOURS = 6;
    public static final int SONG = 1800, DARK = 200;
    private static final int FAR = 44;

    public static final class One {
        public BlockPos at;
        public ServerPlayer of;
        public int t, sang;
        final List<BlockPos> lights = new ArrayList<>(), were = new ArrayList<>();
        public boolean over() { return t >= SONG + DARK; }
    }

    /** The one that's on, or null. */
    public static One now;

    static void clear() { now = null; }

    static void tick(ServerLevel L) {
        if (now != null) { go(L, now); return; }
        if (HOURS <= 0 || L.getGameTime() % 1200 != 77) return;
        for (ServerPlayer p : L.players())
            if (PartygoerEntity.fair(p) && FunPlan.step(p.getX(), p.getZ()) >= 4 && L.getRandom().nextDouble() < 1 / (60 * HOURS) && start(L, p)) return;
    }

    /** False if there's no room for one near enough. */
    public static boolean start(ServerLevel L, ServerPlayer p) {
        FunPlan here = Fun.plan(L, p.blockPosition());
        BlockPos best = null;
        double least = 1e9;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            FunPlan q = FunPlan.of(L.getSeed(), here.i + a, here.j + b);
            if (!Fun.Data.get(L).hasKey(q.i + "|" + q.j)) continue;
            for (Room m : q.rooms) if (m.kind == Kind.PARTY || m.kind == Kind.LONG || m.kind == Kind.MUSIC || m.kind == Kind.DARK) {
                BlockPos c = Fun.clear(q, m);
                double d = Math.sqrt(c.distSqr(p.blockPosition()));
                if (d > 14 && d < 70 && Math.abs(d - 30) < least && L.isLoaded(c)) { least = Math.abs(d - 30); best = c; }
            }
        }
        if (best == null) return false;
        One o = new One();
        o.at = best;
        o.of = p;
        for (int x = -FAR; x <= FAR; x++) for (int z = -FAR; z <= FAR; z++) for (int y = 4; y <= 6; y++) {
            BlockPos b = new BlockPos(best.getX() + x, Fun.FLOOR + y, best.getZ() + z);
            if (!L.isLoaded(b)) continue;
            BlockState s = L.getBlockState(b);
            if (!s.is(FunBlocks.LIGHT) && !s.is(FunBlocks.LIGHT_FLICKER)) continue;
            o.lights.add(b);
            if (s.is(FunBlocks.LIGHT) && s.getValue(net.lal.backrooms.LightPanelBlock.LIT)) o.were.add(b);
            FunThings.light(L, b, true);
        }
        now = o;
        for (ServerPlayer q : L.players()) if (q.blockPosition().closerThan(best, 64)) net.lal.backrooms.achieve.Through.joined("party", q);
        List<PartygoerEntity> all = L.getEntitiesOfClass(PartygoerEntity.class, new AABB(best).inflate(64), g -> g.kind() != PartygoerEntity.BAKER);
        for (PartygoerEntity g : all) g.sing(best, SONG);
        FunPlan bp = Fun.plan(L, best);
        Room room = Fun.room(L, best);
        for (int k = all.size(); k < 8 && room != null; k++) {
            BlockPos b = FunDirector.within(L, best, room, L.getRandom());
            if (b == null || FunDirector.visible(L, p, b)) continue;
            PartygoerEntity g = FunDirector.spawn(L, k % 3, b, L.getRandom().nextInt());
            if (g != null) { g.sing(best, SONG); o.sang++; }
        }
        o.sang += all.size();
        return true;
    }

    private static void go(ServerLevel L, One o) {
        if (o.t % 600 == 0 && o.t < SONG) L.playSound(null, o.at, FunSounds.PARTY, SoundSource.RECORDS, 5f, 1);
        o.t++;
        if (o.t == SONG) {
            var stop = new ClientboundStopSoundPacket(Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "fun.party"), SoundSource.RECORDS);
            for (ServerPlayer p : L.players()) p.connection.send(stop);
            L.playSound(null, o.at, FunSounds.PARTY_STOP, SoundSource.RECORDS, 3f, 1);
            for (BlockPos b : o.lights) if (L.isLoaded(b)) FunThings.light(L, b, false);
        }
        if (o.t == SONG + 40) for (PartygoerEntity g : L.getEntitiesOfClass(PartygoerEntity.class, new AABB(o.at).inflate(64), g -> g.kind() != PartygoerEntity.BAKER)) g.discard();
        if (o.t < SONG + DARK) return;
        net.lal.backrooms.achieve.Through.over("party", L);
        for (BlockPos b : o.were) if (L.isLoaded(b)) FunThings.light(L, b, true);
        for (int r = 0; r < 4; r++) for (int a = -r; a <= r; a++) for (int c = -r; c <= r; c++) {
            BlockPos b = o.at.offset(a, 0, c);
            if (Math.max(Math.abs(a), Math.abs(c)) != r || !L.isLoaded(b) || !L.getBlockState(b).isAir() || Fun.room(L, b) == null) continue;
            L.setBlock(b, FunProps.state("present_yours", Direction.NORTH, 0), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            now = null;
            return;
        }
        now = null;
    }
}
