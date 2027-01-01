package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** What the town sounds like: the tower's strikes, as many as the hour; a murmur where people stand together; the hands grinding round under the street; and at night, ticking, and somebody crying. */
public final class ClockAudio {
    public static final SoundEvent CHIME = sound("entity.backrooms.town.chime"), BELL_FAR = sound("entity.backrooms.town.bell_far"), MURMUR = sound("entity.backrooms.town.murmur"),
            THIRTEEN = sound("entity.backrooms.town.thirteen"), GRIND = sound("entity.backrooms.town.grind"), SOB = sound("entity.backrooms.town.sob"), TICKING = sound("entity.backrooms.town.ticking"),
            STEP = sound("entity.backrooms.hourless.step"), SPIN = sound("entity.backrooms.hourless.spin"), CATCH = sound("entity.backrooms.hourless.catch"),
            ENGINE = sound("entity.backrooms.town.engine"), HORN = sound("entity.backrooms.town.horn"), GEARS = sound("entity.backrooms.town.gears"), ESCAPE = sound("entity.backrooms.town.escapement"), SPRING = sound("entity.backrooms.town.mainspring"),
            BIRDS = sound("entity.backrooms.town.birds"), CRUNCH = sound("entity.backrooms.town.crunch");
    static final BlockPos BELLS = new BlockPos(0, TownPlan.Y + 122, 0);
    private record Ring(long at, BlockPos pos, SoundEvent s, float vol) {}
    private static final List<Ring> rings = new ArrayList<>();
    private static int lastHour = -1;

    private ClockAudio() {}

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    static void stop() { rings.clear(); lastHour = -1; }

    /** A sound to play later. */
    public static void schedule(long at, BlockPos pos, SoundEvent s, float vol) { rings.add(new Ring(at, pos, s, vol)); }

    /** One stroke of the great bell, heard all over town; fainter the further you are, and never quite gone. */
    static void strike(ServerLevel L, boolean wrong) {
        for (ServerPlayer p : L.players()) {
            Vec3 to = Vec3.atCenterOf(BELLS).subtract(p.position());
            double d = to.length();
            Vec3 at = p.position().add(to.normalize().scale(Math.min(d, 24)));                      // from where it is, but close enough to be heard at the rim
            float v = (float) Math.max(.35, 1.5 - d / 520) * (p.getY() < TownPlan.Y - 4 ? .4f : TownLaw.indoors(L, p) != null ? .7f : 1);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(wrong ? THIRTEEN : CHIME), SoundSource.AMBIENT, at.x, at.y, at.z, wrong ? v * 1.6f : v, 1, L.getRandom().nextLong()));
        }
    }

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        if (!rings.isEmpty()) rings.removeIf(r -> { if (now < r.at) return false; if (r.pos == BELLS) strike(L, false); else L.playSound(null, r.pos, r.s, SoundSource.AMBIENT, r.vol, 1f); return true; });
        double h = TownTime.hour(L);
        int hour = (int) h;
        if (hour != lastHour) {
            boolean first = lastHour < 0 || Math.floorMod(hour - lastHour, 24) > 1;
            lastHour = hour;
            if (!first && !TownThirteen.near(L)) { int n = hour % 12 == 0 ? 12 : hour % 12; for (int k = 0; k < n; k++) schedule(now + 1 + k * 50L, BELLS, CHIME, 1); }
        }
        boolean thirteen = TownThirteen.on(L), night = TownNight.night(h);
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.getY() < TownPlan.Y - 4 || TownPlan.far(p.getX(), p.getZ()) > TownPlan.WALL) continue;
            RandomPlace r = new RandomPlace(L, p);
            if (now % 80 == 33 && !thirteen && !night) murmur(L, p);
            if (!night && !thirteen && now % 160 == 71 && h > 5.5 && h < 19) L.playSound(null, r.at(14, 6), BIRDS, SoundSource.AMBIENT, .35f, .9f + L.getRandom().nextFloat() * .2f);
            if ((night || thirteen) && now % 40 == 0) L.playSound(null, r.at(9, 1), TICKING, SoundSource.AMBIENT, thirteen ? .1f : .4f, thirteen ? .5f : 1);
            if (night && !thirteen && now % 2400 == 1777 && L.getRandom().nextInt(3) == 0) L.playSound(null, r.at(22, 1), SOB, SoundSource.AMBIENT, .8f, 1);      // behind some curtain or other
            // the minute hand going by under the street
            double d = Math.abs(((TownPlan.dial(p.getX(), p.getZ()) - h % 1 * 12) % 12 + 18) % 12 - 6);
            if (thirteen ? now % 60 == 0 : now % 60 == 20 && d < .35) L.playSound(null, p.blockPosition().below(5), GRIND, SoundSource.AMBIENT, thirteen ? 1.3f : night ? .9f : .4f, thirteen ? 1.5f : 1);
        }
    }

    private record RandomPlace(ServerLevel L, ServerPlayer p) {
        BlockPos at(int r, int up) { double a = L.getRandom().nextDouble() * Math.PI * 2; return p.blockPosition().offset((int) (Math.cos(a) * r), up, (int) (Math.sin(a) * r)); }
    }

    private static void murmur(ServerLevel L, ServerPlayer p) {
        List<ClockManEntity> near = TownLives.round(L, p, 20, c -> c.act != ClockManEntity.SLEEP);
        if (near.size() < 3) return;
        Vec3 c = Vec3.ZERO;
        for (ClockManEntity e : near) c = c.add(e.position());
        c = c.scale(1.0 / near.size());
        L.playSound(null, c.x, c.y, c.z, MURMUR, SoundSource.AMBIENT, .5f, .9f + L.getRandom().nextFloat() * .2f);
    }
}
