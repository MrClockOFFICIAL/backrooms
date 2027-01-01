package net.lal.backrooms.gate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Rifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;

/** Where a hole leads, who has been where, and going through it both ways. */
public final class GateTravel {
    private GateTravel() {}

    /** A place the machine can be pointed at: how {@code /backrooms go} spells it, the dimension, and the first tier that lists it (3: only once you've been). */
    public record Place(String id, String dim, int tier) {
        ResourceKey<Level> key() { return ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, dim)); }
    }

    /** Every level that isn't a secret. Pipe Dreams is left out too: nothing ever opens there. */
    public static final List<Place> PLACES = List.of(new Place("level0", "level0", 1), new Place("parking_lot", "level1", 2), new Place("deep_pools", "poolrooms", 2),
            new Place("fisher_mill", "fisher_mill", 3), new Place("motion", "level94", 3), new Place("dreamworld", "dreamworld", 3), new Place("liminal_home", "liminal_home", 3),
            new Place("level_fun", "level_fun", 3), new Place("level_64bit", "level_64bit", 3));
    /** Pointed at home, from any of those. */
    public static final String HOME = "home";

    public static final AttachmentType<List<String>> BEEN = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "gate_been"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
    public static final AttachmentType<Integer> RESEARCH = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "gate_research"), b -> b.persistent(Codec.INT).copyOnDeath());

    public static Place place(String id) {
        for (Place p : PLACES) if (p.id.equals(id)) return p;
        return null;
    }

    public static boolean allowedIn(Level l) {
        if (l.dimension() == Level.OVERWORLD) return true;
        for (Place p : PLACES) if (l.dimension() == p.key()) return true;
        return false;
    }

    public static boolean been(ServerPlayer p, String dim) {
        List<String> l = p.getAttached(BEEN);
        return l != null && l.contains(dim);
    }

    /** What this player's list shows at a machine of this tier. */
    public static List<String> listed(ServerPlayer p, int tier) {
        if (BackroomsDims.isBackrooms(p.level())) return List.of(HOME);
        List<String> out = new ArrayList<>();
        for (Place q : PLACES) if (tier >= q.tier && (q.tier < 3 || been(p, q.dim)) && p.level().getServer().getLevel(q.key()) != null) out.add(q.id);
        return out;
    }

    /** Kinds of sample a player's computers have already had. */
    public static final AttachmentType<List<String>> SAMPLED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "gate_sampled"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SAMPLES = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "gate_samples"));

    /** A sample put to the computer: each kind counts once for each player. */
    static boolean sample(ServerPlayer p, net.minecraft.world.item.ItemStack s) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        List<String> l = new ArrayList<>(p.getAttachedOrElse(SAMPLED, List.of()));
        if (l.contains(id)) { p.sendOverlayMessage(Component.translatable("gate.backrooms.sample.known")); return false; }
        l.add(id);
        p.setAttached(SAMPLED, l);
        s.consume(1, p);
        learn(p, GateConfig.get().samplePoints);
        p.sendOverlayMessage(Component.translatable("gate.backrooms.sample", research(p)));
        return true;
    }

    public static int research(ServerPlayer p) { return p.getAttachedOrElse(RESEARCH, 0); }

    public static void learn(ServerPlayer p, int n) {
        int was = allowed(p);
        p.setAttached(RESEARCH, Math.max(0, research(p) + n));
        int now = allowed(p);
        if (now > was) p.sendSystemMessage(Component.translatable("gate.backrooms.unlocked", Component.translatable("gate.backrooms.tier." + now)));
    }

    /** The tier a player's research allows them to build. */
    public static int allowed(ServerPlayer p) {
        int[] r = GateConfig.get().research;
        int n = research(p);
        return Math.max(net.lal.backrooms.rdd.RddResearch.level(p), n >= r[1] ? 3 : n >= r[0] ? 2 : 1);      // (what was learnt on the old machines still counts)
    }

    // ---------------------------------------------------------------- going through

    /** Going down a hole nobody's come out of yet: the machine waits to see where they land. */
    private record Pending(ResourceKey<Level> from, BlockPos machine, ResourceKey<Level> to, long until) {}

    /** What the machine opens onto: a way to each of its places, and (by accident) one more. */
    private static final Map<String, net.lal.backrooms.LevelLinks.Link> WAYS = new HashMap<>();
    static {
        for (Place q : PLACES) for (net.lal.backrooms.Locator.Lvl l : net.lal.backrooms.Locator.LEVELS)
            if (l.dim() == q.key() && l.layer() < 0) WAYS.put(l.word(), net.lal.backrooms.LevelLinks.way("rdd_" + l.word(), "overworld", l.word(), "A Reality Displacement Device (tier " + q.tier + " or better)", "one that's been built", true));
    }
    private static final net.lal.backrooms.LevelLinks.Link MISFIRE = net.lal.backrooms.LevelLinks.way("rdd_misfire", "overworld", "collective", "A Reality Displacement Device, by accident", "1 time in 20 for tier 1, 1 in 100 for tier 2", false);

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    /** Open holes with a far end, by machine. */
    static final Set<GateMachine> OPEN = new HashSet<>();
    /** Who is standing in the far end since they arrived: it doesn't take them back until they've stepped out of it. */
    private static final Set<UUID> INSIDE = new HashSet<>();
    public static int trips;

    static void through(GateMachine m, ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        if (PENDING.containsKey(p.getUUID())) return;
        ServerLevel from = (ServerLevel) m.getLevel();
        if (m.farDim != null && m.far != null) {
            ServerLevel to = server.getLevel(m.farDim);
            if (to == null) return;
            to.getChunk(m.far);
            INSIDE.add(p.getUUID());
            land(p, to, m.far, p.getYRot());
            credit(m, p, to);
            return;
        }
        Place q = place(m.dest);
        BlockPos c = m.frame.at(4, 1);
        if (q == null) {                                                         // home
            ServerLevel to = server.overworld();
            boolean l0 = from.dimension() == BackroomsDims.LEVEL0;
            BlockPos at = Rifts.outside(to, c.getX() * (l0 ? 12 : 1), c.getZ() * (l0 ? 12 : 1));
            if (at == null) at = to.getRespawnData().pos();
            arrived(m, p, to, at);
            return;
        }
        ServerLevel to = server.getLevel(q.key());
        if (to == null) return;
        if (m.misfire && net.lal.backrooms.collective.Collective.level(server) != null) {      // somewhere else, anywhere at all, and one way
            ServerLevel c0 = net.lal.backrooms.collective.Collective.level(server);
            arrived(m, p, c0, net.lal.backrooms.collective.Collective.misfireArrival(c0, from.getRandom()));
            return;
        }
        if (q.id.equals("level0")) {                                             // twelve steps out there are one in here
            BlockPos at = Rifts.inside(to, Math.floorDiv(c.getX(), 12), Math.floorDiv(c.getZ(), 12), Level0Dimension.arrivalFloor(c.getY()), from.getRandom());
            if (at != null) arrived(m, p, to, at);
            return;
        }
        for (var l : net.lal.backrooms.Locator.LEVELS) if (l.dim() == q.key() && WAYS.containsKey(l.word())) net.lal.backrooms.LevelLinks.by(p, WAYS.get(l.word()));
        PENDING.put(p.getUUID(), new Pending(from.dimension(), m.getBlockPos(), to.dimension(), from.getGameTime() + 600));
        server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput(), "backrooms go " + q.id);
    }

    private static void arrived(GateMachine m, ServerPlayer p, ServerLevel to, BlockPos at) {
        m.farEnd(to, at);
        INSIDE.add(p.getUUID());
        land(p, to, at, p.getYRot());
        credit(m, p, to);
    }

    private static void land(ServerPlayer p, ServerLevel to, BlockPos at, float yaw) {
        String here = net.lal.backrooms.LevelLinks.word(p.level(), p.getY()), there = net.lal.backrooms.LevelLinks.word(to, at.getY());
        var way = there.equals("collective") ? MISFIRE : WAYS.getOrDefault(there, WAYS.get(here));
        if (way != null) net.lal.backrooms.LevelLinks.by(p, way);
        if (BackroomsDims.isBackrooms(to)) BackroomsDims.send(p, to, at.getX() + .5, at.getY(), at.getZ() + .5, yaw);
        else {
            p.teleportTo(to, at.getX() + .5, at.getY(), at.getZ() + .5, Set.of(), yaw, 0, false);
            p.removeAttached(BackroomsDims.RETURN_POINT);
        }
        to.playSound(null, at, GateSounds.THROUGH, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
    }

    private static void credit(GateMachine m, ServerPlayer p, ServerLevel to) {
        trips++;
        if (BackroomsDims.isBackrooms(to)) learn(p, GateConfig.get().tripPoints);
        m.log("went", p.getGameProfile().name());
    }

    static void tick(MinecraftServer server) {
        if (!PENDING.isEmpty()) PENDING.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Pending w = e.getValue();
            if (p == null || server.overworld().getGameTime() > w.until) return true;
            if (p.level().dimension() != w.to) return false;
            ServerLevel from = server.getLevel(w.from);
            if (from != null && from.getBlockEntity(w.machine) instanceof GateMachine m) {
                if (m.sim.hole() && m.far == null) { m.farEnd(p.level(), p.blockPosition()); INSIDE.add(p.getUUID()); }
                credit(m, p, p.level());
            }
            return true;
        });
        OPEN.removeIf(m -> m.isRemoved() || !m.sim.hole());
        for (GateMachine m : List.copyOf(OPEN)) {                                 // back the other way
            if (m.far == null || m.misfire) continue;
            ServerLevel L = server.getLevel(m.farDim);
            if (L == null) continue;
            var box = new net.minecraft.world.phys.AABB(m.far).expandTowards(0, 1, 0).inflate(.1);
            for (ServerPlayer p : List.copyOf(L.players())) {
                boolean in = !p.isSpectator() && p.isAlive() && p.getBoundingBox().intersects(box);
                if (!in) { if (p.distanceToSqr(m.far.getX() + .5, m.far.getY(), m.far.getZ() + .5) > 1.7) INSIDE.remove(p.getUUID()); continue; }
                if (INSIDE.contains(p.getUUID())) continue;
                back(m, p);
            }
        }
        if (server.getTickCount() % 20 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!BackroomsDims.isBackrooms(p.level())) continue;
            String d = p.level().dimension().identifier().getPath();
            if (been(p, d)) continue;
            List<String> l = new ArrayList<>(p.getAttachedOrElse(BEEN, List.of()));
            l.add(d);
            p.setAttached(BEEN, l);
            learn(p, GateConfig.get().newLevelPoints);
        }
    }

    /** Out of the ring again, on the computer's side of it if there's room. */
    static void back(GateMachine m, ServerPlayer p) {
        ServerLevel L = (ServerLevel) m.getLevel();
        L.getChunk(m.getBlockPos());
        GateFrame f = m.frame;
        Direction n = f.axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        BlockPos mid = f.at(4, 1);
        if (f.axis == Direction.Axis.X ? m.getBlockPos().getZ() < mid.getZ() : m.getBlockPos().getX() < mid.getX()) n = n.getOpposite();
        BlockPos at = null;
        for (int out = 2; out <= 3 && at == null; out++) for (Direction d : new Direction[]{n, n.getOpposite()}) for (int dy = 0; dy >= -2 && at == null; dy--) {
            BlockPos q = mid.relative(d, out).above(dy);
            if (L.getBlockState(q).getCollisionShape(L, q).isEmpty() && L.getBlockState(q.above()).getCollisionShape(L, q.above()).isEmpty() && L.getBlockState(q.below()).isFaceSturdy(L, q.below(), Direction.UP)) { at = q; n = d; }
        }
        if (at == null) at = mid;
        m.cool.put(p.getUUID(), L.getGameTime() + 60);
        land(p, L, at, n.toYRot());
        m.log("came", p.getGameProfile().name());
    }

    static void clear() {
        PENDING.clear();
        OPEN.clear();
        INSIDE.clear();
    }
}
