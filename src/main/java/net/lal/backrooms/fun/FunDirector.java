package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Who comes to the party, and how many: it goes by how far from an Entrance Room you are. */
public final class FunDirector {
    private FunDirector() {}

    public static final EntityType<PartygoerEntity> PARTYGOER;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "partygoer"));
        PARTYGOER = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(PartygoerEntity::new, MobCategory.MONSTER).sized(.62f, 2.65f).eyeHeight(2.4f).clientTrackingRange(8).noSave().build(key));
    }

    public static final EntityType<PartypooperEntity> PARTYPOOPER;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "partypooper"));
        PARTYPOOPER = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(PartypooperEntity::new, MobCategory.MISC).sized(.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8).build(key));
    }

    /** One camp in so many has nobody in it. */
    public static volatile int EMPTY_IN = 6;

    /** Test hook: nobody comes by themselves. */
    public static volatile boolean paused;
    /** The most of them within 64 blocks of you, by step (config). */
    public static volatile int[] MOST = {1, 2, 3, 4, 5};
    /** How often one comes when there's room for one: chance each 2 seconds, by step. */
    public static volatile double[] COME = {.02, .05, .07, .09, .12};
    private static final double[][] WHO = {{1, 0, 0}, {3, 2, 0}, {2, 2, 1}, {1, 1.5, 1.5}, {.7, 2, 2.3}};

    public static void init() { FabricDefaultAttributeRegistry.register(PARTYGOER, PartygoerEntity.createAttributes()); FabricDefaultAttributeRegistry.register(PARTYPOOPER, PartypooperEntity.createAttributes()); }

    static void tick(ServerLevel L) {
        if (paused || L.getGameTime() % 40 != 0) return;
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) {
            if (!PartygoerEntity.fair(p)) continue;
            Room here = Fun.room(L, p.blockPosition());
            if (here != null && here.kind == Kind.ENTRANCE) continue;                               // not in there
            baker(L, p, r);
            camps(L, p);
            int step = FunPlan.step(p.getX(), p.getZ());
            List<PartygoerEntity> near = L.getEntitiesOfClass(PartygoerEntity.class, new AABB(p.position(), p.position()).inflate(64), g -> g.kind() != PartygoerEntity.BAKER);
            if (near.size() >= MOST[step - 1] || r.nextDouble() > COME[step - 1] * (FunBody.found(p) > 1 ? 1.5 : 1)) continue;
            double[] w = WHO[step - 1].clone();
            w[0] *= FunMemory.weight(p, FunMemory.GREETER);
            double q = r.nextDouble() * (w[0] + w[1] + w[2]);
            int kind = q < w[0] ? 0 : q < w[0] + w[1] ? 1 : 2;
            PartygoerEntity g = arrive(L, kind, p, step == 1 ? 26 : 20, 44);
            if (g != null && kind == PartygoerEntity.STALKER) g.prey = p.getUUID();
        }
    }

    /** Each camp once: somebody in it, or their mask on the floor. */
    private static void camps(ServerLevel L, ServerPlayer p) {
        FunPlan q = Fun.plan(L, p.blockPosition());
        for (Room m : q.rooms) if (m.kind == Kind.CAMP) {
            String key = "camp:" + q.i + "|" + q.j + "|" + m.a0 + "|" + m.b0;
            BlockPos at = Fun.clear(q, m);
            if (Fun.Data.get(L).hasKey(key) || !Fun.Data.get(L).hasKey(q.i + "|" + q.j) || !at.closerThan(p.blockPosition(), 40)) continue;
            Fun.Data.get(L).addKey(key);
            if (Math.floorMod(m.roll, EMPTY_IN) == 0) { PartypooperEntity.leaveMask(L, at); continue; }
            pooper(L, at);
        }
    }

    public static PartypooperEntity pooper(ServerLevel L, BlockPos at) {
        PartypooperEntity e = PARTYPOOPER.create(L, EntitySpawnReason.EVENT);
        if (e == null) return null;
        e.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, L.getRandom().nextFloat() * 360, 0);
        L.addFreshEntity(e);
        return e;
    }

    /** Two Kitchens in three have somebody baking in them. */
    private static void baker(ServerLevel L, ServerPlayer p, RandomSource r) {
        FunPlan q = Fun.plan(L, p.blockPosition());
        for (Room m : q.rooms) if (m.kind == Kind.KITCHEN && m.roll % 3 != 0) {
            AABB in = new AABB(q.i * FunPlan.S + m.x0 - 16, Fun.FLOOR, q.j * FunPlan.S + m.z0 - 16, q.i * FunPlan.S + m.x1 + 16, Fun.FLOOR + 6, q.j * FunPlan.S + m.z1 + 16);
            String key = "baker:" + q.i + "|" + q.j;
            if (Fun.Data.get(L).hasKey(key) || !L.getEntitiesOfClass(PartygoerEntity.class, in, g -> g.kind() == PartygoerEntity.BAKER).isEmpty()) continue;
            for (int t = 0; t < 12; t++) {
                BlockPos b = within(L, new BlockPos(q.i * FunPlan.S, 0, q.j * FunPlan.S), m, r);
                if (b == null || b.closerThan(p.blockPosition(), 6) || visible(L, p, b)) continue;
                spawn(L, PartygoerEntity.BAKER, b, r.nextInt());
                break;
            }
        }
    }

    public static PartygoerEntity spawn(ServerLevel L, int kind, BlockPos at, int seed) {
        PartygoerEntity g = PARTYGOER.create(L, EntitySpawnReason.EVENT);
        if (g == null) return null;
        g.be(kind, seed);
        g.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, L.getRandom().nextFloat() * 360, 0);
        L.addFreshEntity(g);
        return g;
    }

    /** One more, out of sight, somewhere it can walk to somebody from. */
    public static PartygoerEntity arrive(ServerLevel L, int kind, Player p, int from, int to) {
        for (int t = 0; t < 40; t++) {
            BlockPos b = spot(L, p.blockPosition(), from, to, L.getRandom());
            if (b == null || visible(L, p, b)) continue;
            return spawn(L, kind, b, L.getRandom().nextInt());
        }
        return null;
    }

    /** Whether somebody could see a tall thing standing there. */
    public static boolean visible(ServerLevel L, Player p, BlockPos b) {
        for (double h : new double[]{2.5, 1.2, .3}) if (L.clip(new ClipContext(p.getEyePosition(), new Vec3(b.getX() + .5, b.getY() + h, b.getZ() + .5), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        return false;
    }

    public static boolean stands(ServerLevel L, BlockPos b) {
        if (!L.isLoaded(b)) return false;
        for (int y = 0; y < 3; y++) { BlockState s = L.getBlockState(b.above(y)); if (!s.getCollisionShape(L, b.above(y)).isEmpty() || s.is(FunBlocks.BALLS) || s.is(FunBlocks.NET_FLAT)) return false; }
        BlockState f = L.getBlockState(b.below());
        return f.isCollisionShapeFullBlock(L, b.below());
    }

    /** Somewhere in a hall, between so far and so far from a place. Never in a room that's sealed, a camp, or the Entrance Room. */
    public static BlockPos spot(ServerLevel L, BlockPos of, int from, int to, RandomSource r) {
        for (int t = 0; t < 24; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from);
            int x = of.getX() + (int) (Math.cos(a) * d), z = of.getZ() + (int) (Math.sin(a) * d), na = Math.floorDiv(x, 4) * 4 + 2, nb = Math.floorDiv(z, 4) * 4 + 2;
            BlockPos b = new BlockPos(na, Fun.FLOOR + 1, nb);
            FunPlan p = Fun.plan(L, b);
            if (p.node[Math.floorMod(na, FunPlan.S) / 4][Math.floorMod(nb, FunPlan.S) / 4] == -1 && stands(L, b)) return b;
        }
        return null;
    }

    public static BlockPos within(ServerLevel L, BlockPos area, Room m, RandomSource r) {
        int ox = Math.floorDiv(area.getX(), FunPlan.S) * FunPlan.S, oz = Math.floorDiv(area.getZ(), FunPlan.S) * FunPlan.S;
        for (int t = 0; t < 30; t++) { BlockPos b = new BlockPos(ox + m.x0 + 1 + r.nextInt(m.w()), Fun.FLOOR + 1, oz + m.z0 + 1 + r.nextInt(m.d())); if (stands(L, b)) return b; }
        return new BlockPos(ox + (m.x0 + m.x1) / 2, Fun.FLOOR + 1, oz + (m.z0 + m.z1) / 2);
    }

    public static List<PartygoerEntity> all(ServerLevel L) { List<PartygoerEntity> out = new ArrayList<>(); for (var e : L.getAllEntities()) if (e instanceof PartygoerEntity g) out.add(g); return out; }
}
