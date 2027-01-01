package net.lal.backrooms.panel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The mod's creatures: which there are and what they're doing, what each kind can be told to be, and which kinds may turn up at all. */
public final class Creatures {
    private Creatures() {}

    /** Something a creature can be told to be. A new creature with kinds of its own only has to declare them ({@link #option}). */
    public record Option<E extends Entity>(Class<E> of, String id, String title, List<String> choices, BiConsumer<E, Integer> set) {}

    private static final List<Option<?>> OPTIONS = new ArrayList<>();
    public static <E extends Entity> void option(Class<E> of, String id, String title, List<String> choices, BiConsumer<E, Integer> set) { OPTIONS.add(new Option<>(of, id, title, choices, set)); }

    private static String nice(String s) { s = s.toLowerCase(Locale.ROOT).replace('_', ' '); return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    static {
        List<String> n = new ArrayList<>();
        for (int i = 0; i < AnimationEntity.VARIANTS; i++) n.add("Number " + (i + 1));
        option(AnimationEntity.class, "variant", "Which one", n, AnimationEntity::setVariant);
        option(PartygoerEntity.class, "kind", "Kind", java.util.Arrays.stream(PartygoerEntity.KINDS).map(Creatures::nice).toList(), (e, i) -> e.be(i, e.getRandom().nextInt(1 << 20)));
        option(StillLifeEntity.class, "kind", "Kind", List.of("Poser", "Follower", "Mimic", "Rusher"), (e, i) -> e.be(i, e.skin(), e.seed()));
        option(MomoEntity.class, "state", "What she's doing", java.util.Arrays.stream(MomoState.values()).map(s -> nice(s.name())).toList(), (e, i) -> e.forceState(MomoState.values()[i]));
    }

    /** What a kind of creature can be told: found out by the class it makes. */
    private static final Map<EntityType<?>, Class<?>> MADE = new java.util.HashMap<>();
    private static List<Option<?>> options(EntityType<?> t, ServerLevel L) {
        Class<?> c = MADE.computeIfAbsent(t, k -> { Entity e = k.create(L, net.minecraft.world.entity.EntitySpawnReason.LOAD); return e == null ? Entity.class : e.getClass(); });
        return OPTIONS.stream().filter(o -> o.of.isAssignableFrom(c)).toList();
    }

    @SuppressWarnings("unchecked")
    private static String set(Entity e, String id, int i) {
        for (Option<?> o : OPTIONS) if (o.of.isInstance(e) && o.id.equals(id)) {
            if (i < 0 || i >= o.choices.size()) throw new PanelApi.Refused("It can't be that.");
            ((Option<Entity>) o).set.accept(e, i);
            return o.title + ": " + o.choices.get(i);
        }
        throw new PanelApi.Refused("It can't be that.");
    }

    // ------------------------------------------------------------------ which may turn up

    /** The kinds that mayn't turn up by themselves in this world. */
    private static final class Off extends SavedData {
        static final SavedDataType<Off> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "panel_creatures"), Off::new, Codec.STRING.listOf().xmap(Off::new, d -> List.copyOf(d.off)), null);
        final Set<String> off = new HashSet<>();
        Off() {}
        Off(List<String> l) { off.addAll(l); }
        static Off of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }
    }

    /** Set while an admin puts one there: that's always allowed. */
    static boolean asked;

    /** Whether something new may come into the world by itself (the mod's own creatures only). */
    public static boolean may(ServerLevel L, Entity e) {
        if (asked || !(e instanceof net.minecraft.world.entity.LivingEntity)) return true;
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return !id.getNamespace().equals(BackroomsMod.MOD_ID) || !Off.of(L.getServer()).off.contains(id.getPath());
    }

    public static Set<String> off(MinecraftServer s) { return Set.copyOf(Off.of(s).off); }
    public static void allow(MinecraftServer s, String kind, boolean on) { Off d = Off.of(s); if (on) d.off.remove(kind); else d.off.add(kind); d.setDirty(); }

    // ------------------------------------------------------------------ the operations

    private static CompoundTag ok() { CompoundTag d = new CompoundTag(); d.putBoolean("ok", true); return d; }
    private static String id(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); }

    /** Takes every one of the mod's creatures that's loaded out of the world. */
    static void clear(MinecraftServer s) {
        List<Entity> l = new ArrayList<>();
        for (ServerLevel L : s.getAllLevels()) for (Entity e : L.getAllEntities())
            if (e instanceof net.minecraft.world.entity.LivingEntity && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(BackroomsMod.MOD_ID)) l.add(e);
        l.forEach(Entity::discard);
    }

    private static List<Entity> all(PanelApi.Caller w) {
        List<Entity> l = new ArrayList<>();
        for (ServerLevel L : w.server().getAllLevels()) for (Entity e : L.getAllEntities())
            if (e instanceof net.minecraft.world.entity.LivingEntity && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(BackroomsMod.MOD_ID) && (w.rank().secrets() || !Secrets.entity(id(e)))) l.add(e);
        return l;
    }

    static void init() {
        PanelApi.op("creatures", Rank.VIEWER, "Every kind of creature: how many there are now, whether it may turn up by itself, and what it can be told to be; and every one that's loaded.", (w, a) -> {
            Set<String> off = off(w.server());
            Map<String, Integer> n = new TreeMap<>();
            ListTag l = new ListTag(), kinds = new ListTag();
            for (Entity e : all(w)) {
                n.merge(id(e), 1, Integer::sum);
                if (l.size() >= 400) continue;
                CompoundTag t = net.lal.backrooms.panel.map.Live.creature(e);
                t.putString("kind", id(e));
                t.putString("level", LevelLinks.word(e.level(), e.getY()));
                t.putString("where", Actions.title(LevelLinks.word(e.level(), e.getY())));
                t.putBoolean("still", e instanceof Mob m && m.isNoAi());
                l.add(t);
            }
            for (EntityType<?> k : Actions.kinds(w.rank().secrets())) {
                CompoundTag t = new CompoundTag();
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(k).getPath();
                t.putString("id", id);
                t.putString("title", k.getDescription().getString());
                t.putInt("n", n.getOrDefault(id, 0));
                t.putBoolean("on", !off.contains(id));
                ListTag o = new ListTag();
                for (Option<?> q : options(k, w.server().overworld())) {
                    CompoundTag b = new CompoundTag();
                    b.putString("id", q.id);
                    b.putString("title", q.title);
                    ListTag c = new ListTag();
                    q.choices.forEach(s -> c.add(StringTag.valueOf(s)));
                    b.put("choices", c);
                    o.add(b);
                }
                t.put("options", o);
                kinds.add(t);
            }
            for (CompoundTag t : kinds.compoundStream().toList()) if (kinds.compoundStream().filter(q -> q.getStringOr("title", "").equals(t.getStringOr("title", ""))).count() > 1 && t.getStringOr("id", "").contains("_"))
                t.putString("title", Search.words(t.getStringOr("id", "")));   // (two by one name)
            CompoundTag d = new CompoundTag();
            d.put("kinds", kinds);
            d.put("l", l);
            return d;
        });
        PanelApi.op("creature.allow", Rank.ADMIN, "Whether creatures of a {kind} may turn up by themselves in this world ({on}). Those already there stay.", (w, a) -> {
            String k = a.getStringOr("kind", "");
            boolean on = a.getBooleanOr("on", true);
            if (Actions.kinds(w.rank().secrets()).stream().noneMatch(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath().equals(k))) throw new PanelApi.Refused("There's no such creature.");
            boolean was = !off(w.server()).contains(k);
            allow(w.server(), k, on);
            PanelLog.add(w, "creature", nice(k) + " may turn up", was ? "yes" : "no", on ? "yes" : "no", () -> allow(w.server(), k, was));
            return ok();
        });
        PanelApi.op("creature.clear", Rank.ADMIN, "Takes every creature of a {kind} out of the world, or with no kind every one of the mod's.", (w, a) -> {
            String k = a.getStringOr("kind", "");
            int n = 0;
            for (Entity e : all(w)) if (k.isEmpty() || id(e).equals(k)) { e.discard(); n++; }
            PanelLog.add(w, "creature", k.isEmpty() ? "Removed every creature" : "Removed every " + nice(k), "" + n, "0", null);
            CompoundTag d = ok();
            d.putInt("n", n);
            return d;
        });
        PanelApi.op("creature.still", Rank.ADMIN, "Stops creature {id} where it is, or with {on} false lets it go on.", (w, a) -> {
            if (!(Actions.creature(w, a) instanceof Mob m)) throw new PanelApi.Refused("It can't be stopped.");
            boolean on = a.getBooleanOr("on", true);
            m.setNoAi(on);
            m.getNavigation().stop();
            UUID id = m.getUUID();
            ServerLevel L = (ServerLevel) m.level();
            PanelLog.add(w, "creature", (on ? "Stopped a " : "Let go a ") + Actions.name(m), "", "", () -> { if (L.getEntity(id) instanceof Mob q) q.setNoAi(!on); });
            return ok();
        });
        PanelApi.op("creature.be", Rank.ADMIN, "Tells creature {id} to be something else: {option} and which {choice} (a number, from 0).", (w, a) -> {
            Entity e = Actions.creature(w, a);
            String now = set(e, a.getStringOr("option", ""), a.getIntOr("choice", 0));
            PanelLog.add(w, "creature", "Changed a " + Actions.name(e), "", now, null);
            return ok();
        });
    }

    /** What was chosen for a new one, before it's put there. */
    static void chosen(Entity e, CompoundTag a) { if (!a.getStringOr("option", "").isEmpty()) set(e, a.getStringOr("option", ""), a.getIntOr("choice", 0)); }
}
