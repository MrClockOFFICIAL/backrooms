package net.lal.backrooms.momo.sound;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a player has recently heard near them: their own footsteps on each floor, a light switch, the water cooler, an
 * intercom, a door, a momoling's squeak, a cough, a "hm?". When Momo is being deceptive she copies one of these and
 * only one of these: a sound nobody made near that player is never imitated.
 *
 * <p>Per player, newest last, short (a few minutes of play), cleared when the server stops. Nothing is saved.
 */
public final class MimicLog {
    public enum Kind {
        STEP("mimic_step_"), SWITCH("mimic_switch"), COOLER("mimic_cooler"), CHIME("mimic_chime"), DOOR("mimic_door"),
        SQUEAK("mimic_squeak"), COUGH("mimic_cough"), HM("mimic_hm");

        public final String event;

        Kind(String event) {
            this.event = event;
        }
    }

    public record Heard(Kind kind, String floor, long at) {
        /** The short event name of her copy ("mimic_step_tile", "mimic_door"). */
        public String eventName() {
            return kind == Kind.STEP ? kind.event + floor : kind.event;
        }
    }

    /** How long a sound stays worth copying. */
    public static final long MEMORY_TICKS = 20 * 60 * 6;
    private static final int MAX = 40;
    private static final Map<UUID, ArrayDeque<Heard>> LOG = new HashMap<>();
    private static final Map<UUID, Vec3> LAST = new HashMap<>();
    private static final Map<UUID, Double> WALKED = new HashMap<>();

    private MimicLog() {}

    public static void heard(ServerPlayer p, Kind kind, String floor) {
        ArrayDeque<Heard> q = LOG.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        long now = p.level().getGameTime();
        if (kind == Kind.STEP && floor == null) floor = "carpet";
        q.addLast(new Heard(kind, floor, now));
        while (q.size() > MAX) q.pollFirst();
    }

    /** Everyone within {@code radius} of a sound heard it. */
    public static void heardNear(ServerLevel level, Vec3 at, Kind kind, double radius) {
        for (ServerPlayer p : level.players())
            if (p.distanceToSqr(at) <= radius * radius) heard(p, kind, null);
    }

    /** A sound this player heard lately, at random; null if there is nothing she may copy. */
    public static Heard pick(ServerPlayer p, RandomSource r) {
        ArrayDeque<Heard> q = LOG.get(p.getUUID());
        if (q == null || q.isEmpty()) return null;
        long now = p.level().getGameTime();
        Heard[] fresh = q.stream().filter(h -> now - h.at <= MEMORY_TICKS).toArray(Heard[]::new);
        return fresh.length == 0 ? null : fresh[r.nextInt(fresh.length)];
    }

    public static int count(ServerPlayer p) {
        ArrayDeque<Heard> q = LOG.get(p.getUUID());
        return q == null ? 0 : q.size();
    }

    /** The floor under a foot, by the block: carpet, tile, wood, concrete, metal or water. */
    public static String floorOf(BlockState s) {
        if (!s.getFluidState().isEmpty()) return "water";
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        if (id.contains("tile")) return "tile";
        if (id.contains("plank") || id.contains("wood") || id.contains("oak") || id.contains("log") || id.contains("parquet")) return "wood";
        if (id.contains("grat") || id.contains("iron") || id.contains("metal") || id.contains("copper") || id.contains("steel")) return "metal";
        if (id.contains("concrete") || id.contains("stone") || id.contains("brick") || id.contains("deepslate") || id.contains("cobble")) return "concrete";
        return "carpet";
    }

    /** Every couple of blocks a player walks, their step is noted. */
    public static void tick(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Vec3 now = p.position();
            Vec3 last = LAST.put(p.getUUID(), now);
            if (last == null || p.isSpectator() || !p.onGround()) continue;
            double d = Math.hypot(now.x - last.x, now.z - last.z);
            if (d > 3) continue;                                    // a teleport
            double w = WALKED.merge(p.getUUID(), d, Double::sum);
            if (w >= 1.8) {
                WALKED.put(p.getUUID(), 0.0);
                BlockState below = p.level().getBlockState(BlockPos.containing(now.x, now.y - 0.2, now.z));
                heard(p, Kind.STEP, floorOf(below));
            }
        }
    }

    /** Hooks for the things players do: a door, a switch, the water cooler, an intercom, a word typed. */
    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(MimicLog::tick);
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() || !(player instanceof ServerPlayer sp)) return net.minecraft.world.InteractionResult.PASS;
            String id = BuiltInRegistries.BLOCK.getKey(world.getBlockState(hit.getBlockPos()).getBlock()).getPath();
            if (id.contains("light_switch")) heard(sp, Kind.SWITCH, null);
            else if (id.contains("water_cooler")) heard(sp, Kind.COOLER, null);
            else if (id.contains("intercom")) heard(sp, Kind.CHIME, null);
            else if (world.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) heard(sp, Kind.DOOR, null);
            return net.minecraft.world.InteractionResult.PASS;
        });
        // a word typed in chat is a wordless "hm?" to her; a small hurt is a cough [DEFAULT choices: the mod has no cough or voice of its own]
        net.fabricmc.fabric.api.message.v1.ServerMessageEvents.CHAT_MESSAGE.register((msg, sender, params) -> heard(sender, Kind.HM, null));
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer sp && taken > 0 && taken <= 3) heard(sp, Kind.COUGH, null);
        });
    }

    public static void clear() {
        LOG.clear();
        LAST.clear();
        WALKED.clear();
    }
}
