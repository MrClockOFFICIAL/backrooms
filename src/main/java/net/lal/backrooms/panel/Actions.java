package net.lal.backrooms.panel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.Arrival;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.map.Live;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What can be done to players and creatures, for the map, the tabs and the commands alike. */
public final class Actions {
    private Actions() {}

    // ------------------------------------------------------------------ whom, and what

    /** A player who's on, by name or id. */
    public static ServerPlayer player(PanelApi.Caller w, CompoundTag a, String key) {
        String s = a.getStringOr(key, "");
        ServerPlayer p = null;
        try { p = w.server().getPlayerList().getPlayer(UUID.fromString(s)); } catch (IllegalArgumentException e) { p = w.server().getPlayerList().getPlayerByName(s); }
        if (p == null) throw new PanelApi.Refused(s.isEmpty() ? "Which player?" : "That player isn't here.");
        return p;
    }

    private static ServerPlayer me(PanelApi.Caller w) {
        if (w.player() == null) throw new PanelApi.Refused("Only a player can do that.");
        return w.player();
    }

    public static Entity creature(PanelApi.Caller w, CompoundTag a) {
        UUID id;
        try { id = UUID.fromString(a.getStringOr("id", "")); } catch (IllegalArgumentException e) { throw new PanelApi.Refused("Which creature?"); }
        for (ServerLevel L : w.server().getAllLevels()) {
            Entity e = L.getEntity(id);
            if (e != null && Live.ours(e, w.rank().secrets())) return e;
        }
        throw new PanelApi.Refused("It isn't there any more.");
    }

    private static CompoundTag ok() { return new CompoundTag(); }
    public static String name(Entity e) { return e instanceof ServerPlayer p ? p.getGameProfile().name() : e.getType().getDescription().getString(); }
    static String at(Entity e) { return e.getBlockX() + " " + e.getBlockY() + " " + e.getBlockZ() + " in " + title(LevelLinks.word(e.level(), e.getY())); }
    public static String title(String word) { Locator.Lvl v = Locator.level(word); return v == null ? word.equals(LevelLinks.OUT) ? "the overworld" : word : v.title(); }

    /** Which map and floor somebody is on; {@code floor} is left out if there's none. */
    public static CompoundTag where(PanelApi.Caller w, Entity e) {
        CompoundTag d = new CompoundTag();
        String word = LevelLinks.word(e.level(), e.getY());
        Locator.Lvl v = Locator.level(word);
        boolean hidden = v != null && v.secret() && !w.rank().secrets();
        d.putString("id", e.getUUID().toString());
        d.putString("name", name(e));
        d.putString("level", hidden ? "" : word);
        d.putString("title", hidden ? "somewhere else" : title(word));
        d.putString("dim", hidden ? "" : e.level().dimension().identifier().toString());
        if (hidden) return d;
        d.putDouble("x", e.getX());
        d.putDouble("y", e.getY());
        d.putDouble("z", e.getZ());
        MapSource s = Maps.of(word);
        if (s != null) {
            int f = Maps.floorOf(s.floors((ServerLevel) e.level()), e.getX(), e.getY(), e.getZ());
            if (f >= 0) d.putInt("floor", f);
        }
        return d;
    }

    // ------------------------------------------------------------------ creatures with minds of their own

    /** What a kind of creature does when told to go away, or to hunt somebody; those not here do what any mob would. */
    public interface Ways<T> { void away(T e); void hunt(T e, ServerPlayer p); }

    private static final Map<Class<?>, Ways<Entity>> WAYS = new LinkedHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T extends Entity> void ways(Class<T> of, Ways<T> w) { WAYS.put(of, (Ways<Entity>) w); }

    private static Ways<Entity> waysOf(Entity e) { for (var q : WAYS.entrySet()) if (q.getKey().isInstance(e)) return q.getValue(); return MOB; }

    private static final Ways<Entity> MOB = new Ways<>() {
        @Override
        public void away(Entity e) {
            if (e instanceof Mob m) { m.setTarget(null); m.getNavigation().stop(); }
            ServerLevel L = (ServerLevel) e.level();
            for (int t = 0; t < 40; t++) {                                     // somewhere out of sight, on the same floor, in ground that's there
                double turn = L.getRandom().nextDouble() * Math.PI * 2, far = 48 + L.getRandom().nextInt(40);
                BlockPos p = BlockPos.containing(e.getX() + Math.cos(turn) * far, e.getY(), e.getZ() + Math.sin(turn) * far);
                if (L.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null || !L.getBlockState(p).isAir() || !L.getBlockState(p.above()).isAir() || L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty()) continue;
                if (L.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 32, false) != null) continue;
                e.teleportTo(p.getX() + .5, p.getY(), p.getZ() + .5);
                return;
            }
            e.discard();
        }

        @Override
        public void hunt(Entity e, ServerPlayer p) {
            if (!(e instanceof Mob m) || !m.canAttack(p)) throw new PanelApi.Refused("It doesn't hunt.");
            m.setTarget(p);
        }
    };

    // ------------------------------------------------------------------ held still

    private static final Map<UUID, Object[]> FROZEN = new HashMap<>();

    public static boolean frozen(ServerPlayer p) { return FROZEN.containsKey(p.getUUID()); }

    public static void freeze(ServerPlayer p, boolean on) {
        if (on) FROZEN.put(p.getUUID(), new Object[]{p.level(), p.position()}); else FROZEN.remove(p.getUUID());
        p.sendOverlayMessage(Component.literal(on ? "You've been stopped where you are by an admin." : "You can move again."));
    }

    private static void hold(MinecraftServer s) {
        if (FROZEN.isEmpty()) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Object[] q = FROZEN.get(p.getUUID());
            if (q == null) continue;
            if (q[0] != p.level()) { FROZEN.put(p.getUUID(), new Object[]{p.level(), p.position()}); continue; }
            Vec3 at = (Vec3) q[1];
            if (p.position().distanceToSqr(at) > .01) p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());          // [links: stays in the level]
            p.setDeltaMovement(Vec3.ZERO);
        }
    }

    // ------------------------------------------------------------------ the operations

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Actions::hold);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> FROZEN.clear());
        ways(net.lal.backrooms.momo.MomoEntity.class, new Ways<>() {
            @Override public void away(net.lal.backrooms.momo.MomoEntity m) { m.forceState(net.lal.backrooms.momo.ai.MomoState.VANISHING); }
            @Override public void hunt(net.lal.backrooms.momo.MomoEntity m, ServerPlayer p) { m.begin(p, net.lal.backrooms.momo.ai.MomoState.HUNTING); }
        });

        PanelApi.op("map.players", Rank.VIEWER, "Who's on, and where.", (w, a) -> {
            ListTag l = new ListTag();
            for (ServerPlayer p : w.server().getPlayerList().getPlayers()) l.add(where(w, p));
            CompoundTag d = new CompoundTag();
            d.put("players", l);
            return d;
        });
        PanelApi.op("map.where", Rank.VIEWER, "Which level and floor player {id} is on.", (w, a) -> where(w, player(w, a, "id")));

        PanelApi.op("tp.here", Rank.MODERATOR, "Takes you (or player {id}) to {x}, {z} on a {level}'s {floor}; the ground is made first if nobody has been there.", (w, a) -> {
            ServerPlayer p = a.getStringOr("id", "").isEmpty() ? me(w) : player(w, a, "id");
            Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
            ServerLevel L = v == null || v.secret() && !w.rank().secrets() ? null : w.server().getLevel(v.dim());
            if (L == null) throw new PanelApi.Refused("There's no such level.");
            MapSource s = Maps.of(v.word());
            int k = a.getIntOr("floor", 0), x = a.getIntOr("x", 0), z = a.getIntOr("z", 0);
            MapSource.Floor f = s == null || k < 0 || k >= s.floors(L).size() ? null : s.floors(L).get(k);
            if (f == null || Math.abs(x) > PanelConfig.get().mapReach || Math.abs(z) > PanelConfig.get().mapReach) throw new PanelApi.Refused("There's nowhere to stand there.");
            String was = at(p);
            Arrival.send(p, L, v.word(), new BlockPos(x, f.y0() + 1, z), f.sky(), LevelLinks.COMMAND, good -> {
                if (good) PanelLog.add(w, "player", "Sent " + name(p) + " to " + at(p), was, "", null);
                else p.sendSystemMessage(Component.literal(v.word().equals("fisher_mill") && net.lal.backrooms.fisher_mill.FisherMills.get(L).origins().isEmpty() ? "No Fisher Mill has been found yet. One is only built when somebody finds a way to it." : "There's nowhere to stand there."));
            });
            return ok();
        });
        PanelApi.op("player.goto", Rank.MODERATOR, "Takes you to player {id}.", (w, a) -> { to(me(w), player(w, a, "id")); return ok(); });
        PanelApi.op("player.bring", Rank.MODERATOR, "Brings player {id} to you.", (w, a) -> {
            ServerPlayer p = player(w, a, "id");
            String was = at(p);
            to(p, me(w));
            PanelLog.add(w, "player", "Brought " + name(p), was, at(p), null);
            return ok();
        });
        PanelApi.op("player.spectate", Rank.MODERATOR, "Puts you in spectator mode, looking through player {id}'s eyes.", (w, a) -> {
            ServerPlayer me = me(w), p = player(w, a, "id");
            if (me == p) throw new PanelApi.Refused("That's you.");
            me.setGameMode(GameType.SPECTATOR);
            to(me, p);
            me.setCamera(p);
            PanelLog.add(w, "player", "Spectated " + name(p), "", "", null);
            return ok();
        });
        PanelApi.op("player.heal", Rank.MODERATOR, "Makes player {id} whole: health, food, sanity, water, the ill effects gone.", (w, a) -> {
            ServerPlayer p = player(w, a, "id");
            String was = "health " + Math.round(p.getHealth()) + ", sanity " + Math.round(net.lal.backrooms.sanity.Sanity.get(p));
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(5);
            p.clearFire();
            p.setAirSupply(p.getMaxAirSupply());
            for (var e : List.copyOf(p.getActiveEffects())) if (e.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) p.removeEffect(e.getEffect());
            net.lal.backrooms.sanity.Sanity.set(p, net.lal.backrooms.sanity.Sanity.MAX);
            net.lal.backrooms.level1.Thirst.set(p, net.lal.backrooms.level1.Thirst.MAX);
            PanelLog.add(w, "player", "Healed " + name(p), was, "whole", null);
            return ok();
        });
        PanelApi.op("player.freeze", Rank.MODERATOR, "Stops player {id} where they are, or lets them go; with {on}, whichever it says.", (w, a) -> {
            ServerPlayer p = player(w, a, "id");
            boolean on = a.getBooleanOr("on", !frozen(p));
            freeze(p, on);
            PanelLog.add(w, "player", (on ? "Froze " : "Unfroze ") + name(p), "", "", () -> { ServerPlayer q = w.server().getPlayerList().getPlayer(p.getUUID()); if (q != null) freeze(q, !on); });
            CompoundTag d = ok();
            d.putBoolean("frozen", on);
            return d;
        });

        PanelApi.op("creatures.kinds", Rank.VIEWER, "Every kind of creature in the mod.", (w, a) -> {
            ListTag l = new ListTag();
            for (EntityType<?> t : kinds(w.rank().secrets())) {
                CompoundTag q = new CompoundTag();
                q.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath());
                q.putString("title", t.getDescription().getString());
                l.add(q);
            }
            CompoundTag d = new CompoundTag();
            d.put("kinds", l);
            return d;
        });
        PanelApi.op("creature.spawn", Rank.ADMIN, "Puts a creature of a {kind} at {x}, {z} on a {level}'s {floor}, where the ground has been made already; with no level, in front of you. It can be told what to be: {option} and {choice}.", (w, a) -> {
            EntityType<?> t = kind(w, a.getStringOr("kind", ""));
            ServerLevel L;
            BlockPos at;
            Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
            if (v == null) {
                ServerPlayer p = me(w);
                L = p.level();
                Vec3 f = p.getLookAngle().multiply(1, 0, 1).normalize().scale(4);
                at = Locator.settle(L, BlockPos.containing(p.position().add(f)), 4, 3, q -> "");
            } else {
                L = w.server().getLevel(v.dim());
                MapSource s = Maps.of(v.word());
                int k = a.getIntOr("floor", 0), x = a.getIntOr("x", 0), z = a.getIntOr("z", 0);
                if (L == null || s == null || v.secret() && !w.rank().secrets() || k < 0 || k >= s.floors(L).size()) throw new PanelApi.Refused("There's nowhere to put it.");
                if (L.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) throw new PanelApi.Refused("Nobody is near there: it would be gone at once.");
                at = Arrival.anywhere(L, v.word(), new BlockPos(x, s.floors(L).get(k).y0() + 1, z), s.floors(L).get(k).sky());
            }
            Entity e;
            Creatures.asked = true;
            try { e = at == null ? null : t.spawn(L, at, EntitySpawnReason.COMMAND); } finally { Creatures.asked = false; }
            if (e != null) Creatures.chosen(e, a);
            if (e == null) throw new PanelApi.Refused("There's no room for it there.");
            UUID id = e.getUUID();
            PanelLog.add(w, "creature", "Put a " + name(e) + " at " + at(e), "", "", () -> { Entity q = L.getEntity(id); if (q != null) q.discard(); });
            CompoundTag d = ok();
            d.putString("id", id.toString());
            return d;
        });
        PanelApi.op("creature.goto", Rank.MODERATOR, "Takes you to creature {id}.", (w, a) -> { to(me(w), creature(w, a)); return ok(); });
        PanelApi.op("creature.remove", Rank.ADMIN, "Takes creature {id} out of the world.", (w, a) -> {
            Entity e = creature(w, a);
            PanelLog.add(w, "creature", "Removed a " + name(e), at(e), "", null);
            e.discard();
            return ok();
        });
        PanelApi.op("creature.away", Rank.MODERATOR, "Sends creature {id} somewhere out of everyone's sight.", (w, a) -> {
            Entity e = creature(w, a);
            PanelLog.add(w, "creature", "Sent a " + name(e) + " away", at(e), "", null);
            waysOf(e).away(e);
            return ok();
        });
        PanelApi.op("creature.hunt", Rank.ADMIN, "Sets creature {id} on a {player}.", (w, a) -> {
            Entity e = creature(w, a);
            ServerPlayer p = player(w, a, "player");
            if (p.level() != e.level()) throw new PanelApi.Refused(name(p) + " isn't in the same level.");
            if (p.isCreative() || p.isSpectator()) throw new PanelApi.Refused(name(p) + " is in " + (p.isCreative() ? "creative" : "spectator") + " mode: nothing hunts them.");
            waysOf(e).hunt(e, p);
            PanelLog.add(w, "creature", "Set a " + name(e) + " on " + name(p), "", "", null);
            return ok();
        });
    }

    /** Every living thing of the mod's own, in the order of their names. */
    public static List<EntityType<?>> kinds(boolean secrets) {
        List<EntityType<?>> l = new ArrayList<>();
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (id.getNamespace().equals(BackroomsMod.MOD_ID) && DefaultAttributes.hasSupplier(t) && (secrets || !Secrets.entity(id.getPath()))) l.add(t);
        }
        l.sort(java.util.Comparator.comparing(t -> t.getDescription().getString()));
        return l;
    }

    private static EntityType<?> kind(PanelApi.Caller w, String id) {
        for (EntityType<?> t : kinds(w.rank().secrets())) if (BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath().equals(id)) return t;
        throw new PanelApi.Refused("There's no such creature.");
    }

    /** Beside somebody. */
    private static void to(ServerPlayer p, Entity e) {
        if (p == e) throw new PanelApi.Refused("That's the same person.");
        if (!LevelLinks.word(p.level(), p.getY()).equals(LevelLinks.word(e.level(), e.getY()))) LevelLinks.by(p, LevelLinks.COMMAND);
        BackroomsDims.send(p, (ServerLevel) e.level(), e.getX(), e.getY(), e.getZ(), p.getYRot());                                   // [links: the caller says]
        if (FROZEN.containsKey(p.getUUID())) FROZEN.put(p.getUUID(), new Object[]{p.level(), p.position()});
    }
}
