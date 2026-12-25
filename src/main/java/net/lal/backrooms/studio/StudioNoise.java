package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Two rooms that listen [ANSWER 23 Dec]. In a foley room every footstep you take plays back a second later, where you took it. In a radio booth the ON AIR sign comes on and goes
 * off by itself; while it is lit the microphone is live, and any noise a player makes in there comes out of every loudspeaker near, and the Still Lifes in earshot come to the
 * booth. (The noises are the game's own: steps, blocks, doors. Nobody's real microphone is listened to.)
 */
public final class StudioNoise {
    private StudioNoise() {}

    /** How long after a step its copy comes. */
    public static final int LATE = 20;
    /** The sign: on for so much of every so much, in ticks. */
    static final int ROUND = 1900, LIT = 760;
    private static final double REACH = 40, EARSHOT = 32;

    private record Copy(ServerLevel L, long at, Vec3 where, Holder<SoundEvent> sound, float volume, float pitch) {}

    private static final List<Copy> COPIES = new ArrayList<>();
    private static final Map<BlockPos, Long> LAST = new HashMap<>();
    private static boolean replaying;
    /** Test hooks: the sign as it is told (0 off, 1 lit, -1 by itself), and how much has been played again and sent out. */
    public static volatile int sign = -1;
    public static volatile int stepsBack, broadcast, called;

    static void clear() {
        COPIES.clear();
        LAST.clear();
        sign = -1;
    }

    /** Whether a booth's sign is lit now. */
    public static boolean live(ServerLevel L, StudioRender R, StudioRender.Room q) {
        if (sign >= 0) return sign == 1;
        return Math.floorMod(L.getGameTime() + Math.floorMod(StudioMaze.mix(R.maze.seed, R.maze.rx, R.maze.rz, q.s.id), ROUND), ROUND) < LIT;
    }

    /** Every sound the server plays comes by here. */
    public static void heard(ServerLevel L, Entity from, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch) {
        if (replaying || source != SoundSource.PLAYERS && source != SoundSource.BLOCKS || !Studio.in(L, y)) return;
        BlockPos at = BlockPos.containing(x, y, z);
        StudioRender.Room q = StudioRegions.room(L, at);
        if (q == null || q.s.kind != Kind.FOLEY && q.s.kind != Kind.RADIO) return;
        if (from instanceof ServerPlayer p && p.isSpectator()) return;
        Vec3 where = new Vec3(x, y, z);
        if (q.s.kind == Kind.FOLEY) {
            if (from instanceof ServerPlayer && source == SoundSource.PLAYERS && sound.value().location().getPath().endsWith(".step") && COPIES.size() < 200)
                COPIES.add(new Copy(L, L.getGameTime() + LATE, where, sound, volume, pitch));
            return;
        }
        StudioRender R = StudioRegions.at(L, at);
        if (!live(L, R, q) || from == null && L.getNearestPlayer(x, y, z, 7, e -> !e.isSpectator()) == null) return;
        BlockPos booth = StudioRegions.world(R, new BlockPos(q.x0 + q.w / 2, q.base + 1, q.z0 + q.d / 2));
        Long last = LAST.get(booth);
        if (last != null && L.getGameTime() - last < 4 && L.getGameTime() >= last) return;
        LAST.put(booth, L.getGameTime());
        replaying = true;
        try {
            for (Vec3 s : speakers(L, booth, 8)) L.playSound(null, s.x, s.y, s.z, sound, SoundSource.BLOCKS, Math.clamp(volume * 4, 0.7f, 1.6f), pitch * 0.96f);
        } finally {
            replaying = false;
        }
        broadcast++;
        for (StillLifeEntity e : L.getEntitiesOfClass(StillLifeEntity.class, new AABB(booth).inflate(EARSHOT, 6, EARSHOT))) if (e.hear(Vec3.atBottomCenterOf(booth))) called++;
    }

    /** The loudspeakers nearest a booth, but for its own. */
    static List<Vec3> speakers(ServerLevel L, BlockPos booth, int most) {
        List<Vec3> out = new ArrayList<>();
        int level = StudioLevels.of(booth.getY());
        for (int a = Math.floorDiv(booth.getX() - (int) REACH, StudioRender.S); a <= Math.floorDiv(booth.getX() + (int) REACH, StudioRender.S); a++)
            for (int c = Math.floorDiv(booth.getZ() - (int) REACH, StudioRender.S); c <= Math.floorDiv(booth.getZ() + (int) REACH, StudioRender.S); c++) {
                StudioRender R = StudioRegions.region(L, level, a, c);
                for (StudioRender.Room q : R.rooms) if (q.s.kind != Kind.RADIO && q.s.kind != Kind.MASTER) for (int[] s : q.speakers) {
                    BlockPos b = StudioRegions.world(R, new BlockPos(s[0], q.base + 1, s[1]));
                    if (b.closerThan(booth, REACH)) out.add(Vec3.atCenterOf(b));
                }
            }
        Vec3 mid = Vec3.atCenterOf(booth);
        out.sort(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(mid)));
        return out.size() > most ? out.subList(0, most) : out;
    }

    static void tick(ServerLevel L) {
        for (Iterator<Copy> it = COPIES.iterator(); it.hasNext(); ) {
            Copy c = it.next();
            if (c.L != L) { if (c.L.getServer() != L.getServer()) it.remove(); continue; }
            if (L.getGameTime() < c.at) continue;
            it.remove();
            replaying = true;
            try {
                L.playSound(null, c.where.x, c.where.y, c.where.z, c.sound, SoundSource.BLOCKS, Math.min(1, c.volume * 2.2f), c.pitch * 0.97f);
            } finally {
                replaying = false;
            }
            stepsBack++;
        }
        if (L.getGameTime() % 10 != 3) return;
        for (ServerPlayer p : L.players()) {
            if (!Studio.in(L, p.getY()) || Math.abs(p.getX()) > 100_000 || StudioRegions.old(L, p.blockPosition())) continue;
            StudioRender R = StudioRegions.at(L, p.blockPosition());
            for (StudioRender.Room q : R.rooms) if (q.s.kind == Kind.RADIO) signs(L, R, q, p);
        }
    }

    private static void signs(ServerLevel L, StudioRender R, StudioRender.Room q, ServerPlayer p) {
        if (StudioRegions.world(R, new BlockPos(q.x0, q.base, q.z0)).distSqr(p.blockPosition()) > 48 * 48) return;
        boolean lit = live(L, R, q);
        for (StudioRender.Put s : R.puts) {
            if (s.room() != q.s.id || !s.name().equals("on_air")) continue;
            BlockPos at = StudioRegions.world(R, new BlockPos(s.x(), s.y(), s.z()));
            if (!L.isLoaded(at)) continue;
            BlockState is = L.getBlockState(at);
            if (!is.is(StudioProps.get(lit ? "on_air" : "on_air_lit"))) continue;
            L.setBlock(at, StudioProps.state(lit ? "on_air_lit" : "on_air", s.f(), 0), Block.UPDATE_CLIENTS);
            L.playSound(null, at, LevelSounds.STUDIO_SWITCH, SoundSource.BLOCKS, 0.5f, lit ? 0.8f : 0.7f);
        }
    }

    /** A stage lamp is switched on, or off: {@code first} is its first block. True if it is one. */
    static boolean lamp(ServerLevel L, BlockPos first, StudioProps.Spec spec, Direction f) {
        String name = spec.name().substring("studio_".length()), to = switch (name) {
            case "stage_lamp" -> "stage_lamp_on"; case "stage_lamp_on" -> "stage_lamp"; case "lamp_rack" -> "lamp_rack_on"; case "lamp_rack_on" -> "lamp_rack";
            case "studio_light" -> "studio_light_off"; case "studio_light_off" -> "studio_light"; default -> null;
        };
        if (to == null) return false;
        for (int k = 0; k < spec.parts().size(); k++) {
            BlockPos b = first.offset(StudioProps.offset(spec.parts().get(k), f));
            if (L.getBlockState(b).is(StudioProps.get(name))) L.setBlock(b, StudioProps.state(to, f, k), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        L.playSound(null, first, LevelSounds.STUDIO_LAMP, SoundSource.BLOCKS, 0.7f, to.endsWith("_on") || to.equals("studio_light") ? 1 : 0.86f);
        return true;
    }

    static boolean isLamp(String name) {
        return name.startsWith("studio_stage_lamp") || name.startsWith("studio_lamp_rack") || name.equals("studio_studio_light") || name.equals("studio_studio_light_off");
    }
}
