package net.lal.backrooms.momo.mind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * /momo debug: for an operator, a panel of what she's thinking, updated twice a second: the nearest Momo's state, disposition (and
 * how it's shifted), what she's doing and why, who she's after; what's happening to the operator (the director's last event, when
 * the next is due, each rare encounter's cooldown); what the operator has come to expect of her; and her last decisions, with the
 * scores they came from.
 */
public final class MomoDebug {
    private MomoDebug() {}

    static final Set<UUID> ON = new HashSet<>();

    public static boolean toggle(ServerPlayer p) {
        if (!ON.remove(p.getUUID())) {
            ON.add(p.getUUID());
            return true;
        }
        ServerPlayNetworking.send(p, new Perception.Debug(new CompoundTag()));       // empty: the panel goes away
        return false;
    }

    public static boolean on(UUID p) {
        return ON.contains(p);
    }

    public static void tick(MinecraftServer server) {
        if (ON.isEmpty() || server.getTickCount() % 10 != 0) return;
        ON.removeIf(u -> server.getPlayerList().getPlayer(u) == null);
        for (UUID u : ON) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            ServerPlayNetworking.send(p, new Perception.Debug(panel(p)));
        }
    }

    /** The panel's lines, for this operator. */
    public static CompoundTag panel(ServerPlayer p) {
        ServerLevel L = (ServerLevel) p.level();
        long now = L.getGameTime();
        BehavioralMemory mem = BehavioralMemory.get(L.getServer());
        List<String> lines = new ArrayList<>();
        lines.add("§6MOMO DEBUG");
        MomoEntity best = null;
        for (MomoEntity m : L.getEntities(MomoEntities.MOMO, e -> e.isAlive()))
            if (best == null || m.distanceTo(p) < best.distanceTo(p)) best = m;
        if (best == null) lines.add("§7no Momo in this dimension");
        else {
            var t = best.targetPlayer();
            lines.add(String.format("§fstate §e%s§f  dist §e%.0f§f  target §e%s", best.brainState(), best.distanceTo(p), t == null ? "-" : t.getGameProfile().name()));
            Personality per = best.personality();
            lines.add("§fdisposition §e" + (per == null ? "-" : per.now + " §7" + per.history));
            lines.add("§ftactic §e" + (best.tactic == null ? "-" : best.tactic + " §7" + best.tacticTicks + "/" + best.tacticLength));
        }
        Director.Pace pace = Director.PACE.get(p.getUUID());
        int zone = Director.zone(p);
        lines.add(String.format("§fzone §e%s§f  next event §e%s", switch (zone) { case 1 -> "Level 0"; case 2 -> "Fisher Mill"; case 3 -> "installation"; default -> "none"; },
                pace == null || pace.nextAt < 0 ? "-" : (pace.nextAt - pace.zoneTicks) / 20 + "s"));
        lines.add("§factive §e" + Director.active(p.getUUID()) + "§f  her focus §e" + Director.focus());
        // rare encounters: global and each cooldown
        MindConfig c = MindConfig.get();
        long g = c.rareEncounterGlobalCooldown - (now - mem.lastTime(p.getUUID(), "rare"));
        StringBuilder sb = new StringBuilder("§frare §7global " + (g > 0 ? g / 20 + "s" : "ready"));
        for (Director.Rare k : Director.Rare.values()) {
            long left = c.rareEncounterEachCooldown - (now - mem.lastTime(p.getUUID(), "rare:" + k));
            if (left > 0) sb.append(" §7").append(k.name().toLowerCase()).append(" ").append(left / 20).append("s");
        }
        lines.add(sb.toString());
        // what this player has come to expect of her
        BehavioralMemory.Mind mind = mem.of(p.getUUID());
        List<Map.Entry<String, Double>> ex = new ArrayList<>();
        for (String k : mind.expect.keySet()) ex.add(Map.entry(k, mem.expectation(p.getUUID(), k, now)));
        ex.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        StringBuilder es = new StringBuilder("§fexpects §7");
        for (int i = 0; i < Math.min(4, ex.size()); i++) es.append(String.format("%s=%.1f ", ex.get(i).getKey(), ex.get(i).getValue()));
        lines.add(es.toString());
        String habit = mem.habit(p.getUUID(), now);
        lines.add("§fescape habit §e" + (habit == null ? "-" : habit) + "§f  unfinished §e" + (mem.unfinished(p.getUUID()) == null ? "no" : "yes"));
        lines.add("§fdecisions §7(" + Deception.decisions + ")");
        List<Deception.Decision> log = Deception.log();
        for (int i = Math.max(0, log.size() - 4); i < log.size(); i++) {
            Deception.Decision d = log.get(i);
            lines.add("§7 " + d.moment().name().toLowerCase() + " -> §e" + d.chosen() + " §8" + d.why());
        }
        lines.add("§fevents");
        List<String> ev = Director.events();
        for (int i = Math.max(0, ev.size() - 4); i < ev.size(); i++) lines.add("§7 " + ev.get(i));
        CompoundTag t = new CompoundTag();
        ListTag l = new ListTag();
        for (String s : lines) l.add(StringTag.valueOf(s));
        t.put("lines", l);
        return t;
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(MomoDebug::tick);
    }

    public static void clear() {
        ON.clear();
    }
}
