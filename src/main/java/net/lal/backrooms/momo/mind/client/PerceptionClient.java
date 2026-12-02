package net.lal.backrooms.momo.mind.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.momo.mind.Perception;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * What one player perceives that isn't there: drawn only on their screen, and never touching the world (a changed block here goes
 * back before they can reach it, and the server's world is never altered). Sounds from nowhere, a door that seems open, a stretch of
 * hall that isn't quite what it was, a silence (and, deep, a stillness), a friend standing where they aren't, a friend gone, static.
 */
public final class PerceptionClient {
    private PerceptionClient() {}

    // ---- silence: until when (client ticks), and whether everything's still
    static int silentFor;
    static boolean still;

    /** The sound engine asks: is this sound to be heard? (Silenced: only your own sounds and the interface.) */
    public static boolean muted(SoundInstance s) {
        return silentFor > 0 && s.getSource() != SoundSource.PLAYERS && s.getSource() != SoundSource.MASTER && s.getSource() != SoundSource.UI;
    }

    public static boolean frozen() {
        return silentFor > 0 && still;
    }

    // ---- a player gone, for a while
    static final Map<Integer, Integer> HIDDEN = new HashMap<>();

    public static boolean hidden(Entity e) {
        return !HIDDEN.isEmpty() && HIDDEN.containsKey(e.getId());
    }

    // ---- static, on everything that carries sound and the computer's screen
    static volatile int staticFor;

    public static boolean staticNow() {
        return staticFor > 0;
    }

    // ---- blocks that look other than they are, and how they really are
    static final class Shift {
        final Map<BlockPos, BlockState> original = new HashMap<>();
        int ticks;
    }

    static final List<Shift> SHIFTS = new ArrayList<>();
    static final Map<BlockPos, Integer> DOORS = new HashMap<>();

    // ---- her, on one camera's feed only: where, and for how long
    static final Map<Long, Object[]> SURVEIL = new HashMap<>();

    /** Where she stands on this camera's feed (and nowhere else), if she does. */
    public static net.minecraft.world.phys.AABB surveilledAt(BlockPos camera) {
        Object[] o = SURVEIL.get(camera.asLong());
        return o == null ? null : (net.minecraft.world.phys.AABB) o[0];
    }

    // ---- doppelgangers
    static final class Double {
        RemotePlayer e;
        int ticks, lookedAt;
        Vec3 walk;
    }

    static final List<Double> DOUBLES = new ArrayList<>();
    static int nextId = -2000000;

    /** Test hooks: what's been perceived. */
    public static final Map<String, Integer> SEEN = new HashMap<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Perception.Payload.TYPE, (p, ctx) -> perceive(ctx.client(), p.data()));
        ClientTickEvents.END_CLIENT_TICK.register(PerceptionClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> clear());
    }

    public static void perceive(Minecraft mc, CompoundTag t) {
        ClientLevel L = mc.level;
        if (L == null || mc.player == null) return;
        String type = t.getStringOr("type", "");
        SEEN.merge(type, 1, Integer::sum);
        switch (type) {
            case "sound" -> {
                SoundEvent ev = SoundEvent.createVariableRangeEvent(Identifier.parse(t.getStringOr("sound", "minecraft:block.wool.step")));
                mc.getSoundManager().play(new SimpleSoundInstance(ev, SoundSource.AMBIENT, t.getFloatOr("volume", 0.7f), 0.9f + L.getRandom().nextFloat() * 0.2f,
                        SoundInstance.createUnseededRandom(), t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0)));
            }
            case "door" -> {
                BlockPos pos = BlockPos.of(t.getLongOr("pos", 0));
                BlockState s = L.getBlockState(pos);
                if (s.hasProperty(BlockStateProperties.OPEN)) {
                    L.setBlock(pos, s.setValue(BlockStateProperties.OPEN, true), Block.UPDATE_CLIENTS);
                    DOORS.put(pos, t.getIntOr("ticks", 60));
                }
            }
            case "shift" -> {
                Shift sh = new Shift();
                sh.ticks = t.getIntOr("ticks", 600);
                for (Tag e : t.getListOrEmpty("swaps")) {
                    if (!(e instanceof CompoundTag c)) continue;
                    BlockPos pos = BlockPos.of(c.getLongOr("pos", 0));
                    if (pos.distSqr(mc.player.blockPosition()) < 36) continue;     // never within reach
                    sh.original.put(pos, L.getBlockState(pos));
                    L.setBlock(pos, Block.stateById(c.getIntOr("state", 0)), Block.UPDATE_CLIENTS);
                }
                if (!sh.original.isEmpty()) SHIFTS.add(sh);
            }
            case "silence" -> {
                silentFor = t.getIntOr("ticks", 200);
                still = t.getBooleanOr("deep", false);
                mc.getSoundManager().stop(null, SoundSource.AMBIENT);
                mc.getSoundManager().stop(null, SoundSource.RECORDS);
                mc.getSoundManager().stop(null, SoundSource.MUSIC);
                mc.getSoundManager().stop(null, SoundSource.HOSTILE);
                mc.getSoundManager().stop(null, SoundSource.BLOCKS);
            }
            case "hide" -> HIDDEN.put(t.getIntOr("entity", 0), t.getIntOr("ticks", 300));
            case "static" -> staticFor = Math.max(staticFor, t.getIntOr("ticks", 60));
            case "surveil" -> {
                long cam = t.getLongOr("camera", 0);
                double x = t.getDoubleOr("x", 0), y = t.getDoubleOr("y", 0), z = t.getDoubleOr("z", 0);
                SURVEIL.put(cam, new Object[]{new net.minecraft.world.phys.AABB(x - 0.35, y, z - 0.35, x + 0.35, y + 2.5, z + 0.35), t.getIntOr("ticks", 400)});
                // the computer, if they're at it, opens the feed by itself
                if (mc.gui.screen() instanceof net.lal.backrooms.rdd.client.DesktopScreen ds) ds.showCamera(BlockPos.of(cam));
            }
            case "radio" -> net.lal.backrooms.rdd.client.RadioClient.receive(t.getIntOr("kind", 0), t.getStringOr("numbers", ""));
            case "doppel" -> {
                UUID who;
                try { who = UUID.fromString(t.getStringOr("who", "")); } catch (IllegalArgumentException e) { return; }
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(who);
                if (info == null) return;
                // their face and name, but an entity of its own (sharing their UUID, the game would quietly refuse to add it)
                var real = info.getProfile();
                var skin = info.getSkin();
                RemotePlayer e = new RemotePlayer(L, new com.mojang.authlib.GameProfile(UUID.randomUUID(), real.name(), real.properties())) {
                    @Override
                    public net.minecraft.world.entity.player.PlayerSkin getSkin() {
                        return skin;
                    }
                };
                e.setId(nextId--);
                BlockPos at = BlockPos.of(t.getLongOr("pos", 0));
                e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, L.getRandom().nextFloat() * 360, 0);
                L.addEntity(e);
                Double d = new Double();
                d.e = e;
                d.ticks = t.getIntOr("ticks", 120);
                if (t.getBooleanOr("walk", false)) {                               // walking across the end of the hall, as they do
                    float yaw = L.getRandom().nextFloat() * 360;
                    d.walk = Vec3.directionFromRotation(0, yaw).scale(0.12);
                    e.setYRot(yaw);
                    e.setYHeadRot(yaw);
                }
                DOUBLES.add(d);
            }
            default -> {}
        }
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (!SHIFTS.isEmpty() || !DOUBLES.isEmpty()) clear();
            return;
        }
        ClientLevel L = mc.level;
        if (silentFor > 0) silentFor--;
        if (staticFor > 0) staticFor--;
        HIDDEN.replaceAll((k, v) -> v - 1);
        SURVEIL.values().removeIf(o -> (int) (o[1] = (int) o[1] - 1) <= 0);
        HIDDEN.values().removeIf(v -> v <= 0);
        // changed blocks go back: in time, or as soon as you come near any of them
        SHIFTS.removeIf(sh -> {
            boolean near = sh.original.keySet().stream().anyMatch(p -> p.distSqr(mc.player.blockPosition()) < 25);
            if (--sh.ticks > 0 && !near) return false;
            sh.original.forEach((p, s) -> L.setBlock(p, s, Block.UPDATE_CLIENTS));
            return true;
        });
        DOORS.entrySet().removeIf(e -> {
            e.setValue(e.getValue() - 1);
            if (e.getValue() > 0 && e.getKey().distSqr(mc.player.blockPosition()) > 16) return false;
            BlockState s = L.getBlockState(e.getKey());
            if (s.hasProperty(BlockStateProperties.OPEN)) L.setBlock(e.getKey(), s.setValue(BlockStateProperties.OPEN, false), Block.UPDATE_CLIENTS);
            return true;
        });
        // doppelgangers: there, walking or standing; gone when you come close, or look too long
        DOUBLES.removeIf(d -> {
            d.ticks--;
            if (d.walk != null) {
                Vec3 to = d.e.position().add(d.walk);
                d.e.setPos(to);
                d.e.walkAnimation.setSpeed(0.6f);
            } else {
                Vec3 v = mc.player.getEyePosition().subtract(d.e.getEyePosition());
                float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
                d.e.setYHeadRot(yaw);
            }
            Vec3 look = mc.player.getViewVector(1);
            Vec3 to = d.e.getEyePosition().subtract(mc.player.getEyePosition());
            if (to.normalize().dot(look) > 0.97) d.lookedAt++;
            if (d.ticks > 0 && d.lookedAt < 30 && to.length() > 12) return false;
            L.removeEntity(d.e.getId(), Entity.RemovalReason.DISCARDED);
            return true;
        });
    }

    public static void clear() {
        SHIFTS.clear();
        DOORS.clear();
        HIDDEN.clear();
        SURVEIL.clear();
        Minecraft mc = Minecraft.getInstance();
        for (Double d : DOUBLES) if (mc.level != null) mc.level.removeEntity(d.e.getId(), Entity.RemovalReason.DISCARDED);
        DOUBLES.clear();
        silentFor = staticFor = 0;
    }

    /** Test hooks. */
    public static int doubles() {
        return DOUBLES.size();
    }

    public static int shifted() {
        int n = 0;
        for (Shift s : SHIFTS) n += s.original.size();
        return n;
    }

    public static int silence() {
        return silentFor;
    }
}
