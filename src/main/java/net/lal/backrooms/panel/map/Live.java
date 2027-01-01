package net.lal.backrooms.panel.map;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.PanelConfig;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.Secrets;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** What moves: players and creatures in the part of a map somebody is looking at, sent to them a few times a second. */
public final class Live {
    private Live() {}

    private record Watch(Locator.Lvl level, AABB box, boolean secrets) {}

    private static final Map<UUID, Watch> WATCHING = new HashMap<>();
    /** What a kind of creature has to say of itself: {words, colour of its ring}. */
    private static final Map<Class<?>, Function<Entity, Object[]>> SAYS = new LinkedHashMap<>();
    /** Where each player has been lately: {dimension, x, y, z}, every two seconds. */
    private static final Map<UUID, ArrayDeque<Object[]>> TRAILS = new HashMap<>();
    private static final int TRAIL = 600, MOST = 400;

    public static <T extends Entity> void says(Class<T> of, Function<T, Object[]> what) { SAYS.put(of, e -> what.apply(of.cast(e))); }

    static void init() {
        says(net.lal.backrooms.momo.MomoEntity.class, m -> new Object[]{Level0Map.words(m.brainState().name().toLowerCase(java.util.Locale.ROOT)), 0xFFE06C5B});
        PanelApi.op("map.watch", Rank.VIEWER, "Send me what moves in this part of a level (level, x0, y0, z0, x1, y1, z1) as it moves, as \"map.live\"; with no level, stop.", (w, a) -> {
            Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
            if (w.id() == null) return new CompoundTag();
            if (v == null || v.secret() && !w.rank().secrets()) WATCHING.remove(w.id());
            else WATCHING.put(w.id(), new Watch(v, new AABB(a.getDoubleOr("x0", 0), a.getDoubleOr("y0", 0), a.getDoubleOr("z0", 0), a.getDoubleOr("x1", 0), a.getDoubleOr("y1", 0), a.getDoubleOr("z1", 0)), w.rank().secrets()));
            return new CompoundTag();
        });
        PanelApi.op("map.trail", Rank.VIEWER, "Where a player ({id}) has been in the last twenty minutes on a level: x, y, z for every two seconds or so.", (w, a) -> {
            Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
            UUID id;
            try { id = UUID.fromString(a.getStringOr("id", "")); } catch (IllegalArgumentException e) { throw new PanelApi.Refused("No such player."); }
            var l = new it.unimi.dsi.fastutil.ints.IntArrayList();
            CompoundTag d = new CompoundTag();
            if (v != null && (!v.secret() || w.rank().secrets())) for (Object[] q : TRAILS.getOrDefault(id, new ArrayDeque<>())) if (q[0] == v.dim()) for (int i = 1; i < 4; i++) l.add((int) q[i]);
            d.putIntArray("p", l.toIntArray());
            return d;
        });
        ServerTickEvents.END_SERVER_TICK.register(Live::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { WATCHING.clear(); TRAILS.clear(); });
    }

    private static void tick(MinecraftServer s) {
        int t = s.getTickCount();
        if (t % 40 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            var q = TRAILS.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            Object[] last = q.peekLast();
            if (last != null && last[0] == p.level().dimension() && Math.abs((int) last[1] - p.getBlockX()) + Math.abs((int) last[2] - p.getBlockY()) + Math.abs((int) last[3] - p.getBlockZ()) < 3) continue;
            q.add(new Object[]{p.level().dimension(), p.getBlockX(), p.getBlockY(), p.getBlockZ()});
            if (q.size() > TRAIL) q.poll();
        }
        if (WATCHING.isEmpty() || t % Math.max(1, 20 / Math.clamp(PanelConfig.get().markersPerSecond, 1, 20)) != 0) return;
        for (var e : Map.copyOf(WATCHING).entrySet()) {
            ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
            ServerLevel L = s.getLevel(e.getValue().level.dim());
            if (p == null || L == null || !Rank.of(p).atLeast(Rank.VIEWER)) { WATCHING.remove(e.getKey()); continue; }
            if (ServerPlayNetworking.canSend(p, PanelNet.Push.TYPE)) ServerPlayNetworking.send(p, new PanelNet.Push("map.live", see(L, e.getValue().box, e.getValue().secrets && Rank.of(p).secrets())));
        }
    }

    public static CompoundTag see(ServerLevel L, AABB box, boolean secrets) {
        ListTag l = new ListTag();
        for (ServerPlayer p : L.players()) if (box.contains(p.position())) {
            CompoundTag t = where(p);
            t.putBoolean("p", true);
            t.putString("t", p.getGameProfile().name());
            t.putInt("hp", Math.round(p.getHealth()));
            t.putInt("hpMax", Math.round(p.getMaxHealth()));
            t.putInt("sanity", Math.round(net.lal.backrooms.sanity.Sanity.get(p)));
            t.putInt("thirst", Math.round(net.lal.backrooms.level1.Thirst.get(p)));
            t.putBoolean("frozen", net.lal.backrooms.panel.Actions.frozen(p));
            l.add(t);
        }
        int n = 0;
        for (Entity e : L.getEntities((Entity) null, box, q -> ours(q, secrets))) {
            if (n++ >= MOST) break;
            l.add(creature(e));
        }
        CompoundTag d = new CompoundTag();
        d.putString("dim", L.dimension().identifier().toString());
        d.put("l", l);
        return d;
    }

    /** Where a creature is, what it is and what it's doing. */
    public static CompoundTag creature(Entity e) {
        CompoundTag t = where(e);
        t.putString("t", e.getDisplayName().getString());
        t.putString("k", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath());
        for (var q : SAYS.entrySet()) if (q.getKey().isInstance(e)) { Object[] o = q.getValue().apply(e); t.putString("say", (String) o[0]); t.putInt("ring", (int) o[1]); }
        return t;
    }

    /** One of the mod's own that's alive. */
    public static boolean ours(Entity e, boolean secrets) {
        if (!(e instanceof LivingEntity) || e instanceof net.minecraft.world.entity.player.Player) return false;
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return id.getNamespace().equals(BackroomsMod.MOD_ID) && (secrets || !Secrets.entity(id.getPath()));
    }

    private static CompoundTag where(Entity e) {
        CompoundTag t = new CompoundTag();
        t.putString("id", e.getUUID().toString());
        t.putDouble("x", e.getX());
        t.putDouble("y", e.getY());
        t.putDouble("z", e.getZ());
        t.putInt("r", Math.round(e.getYRot()));
        return t;
    }
}
