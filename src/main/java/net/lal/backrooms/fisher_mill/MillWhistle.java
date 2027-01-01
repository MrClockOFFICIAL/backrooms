package net.lal.backrooms.fisher_mill;

import java.util.Map;
import java.util.WeakHashMap;

import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.lodger.LodgerEntity;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The mill's whistle. Blow it anywhere, and whatever is hunting you goes to where you blew it, not to where you are: it gets there, looks
 * about for a while, and only then is itself again. While it's on its way nothing in its own head runs (see MobMixin).
 */
public class MillWhistle extends Item {
    /** How far off a hunter hears it, how long one takes at most, how long it looks about there, and how long until the next blow, in ticks. */
    public static double RANGE = 128;
    public static int LONGEST = 600, LOOK = 100, WAIT = 6000;

    private static final class Call {
        final Vec3 at; final ServerPlayer by; final long until; int there;
        Call(Vec3 at, ServerPlayer by, long until) { this.at = at; this.by = by; this.until = until; }
    }

    private static final Map<Mob, Call> CALLED = new WeakHashMap<>();

    public MillWhistle(Item.Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer p) {
            int n = howl(server, p);
            player.sendOverlayMessage(Component.literal(n > 0 ? "It howls. Something turns towards it. Move." : "It howls, and the howl goes on a long way."));
            player.getCooldowns().addCooldown(stack, WAIT);
        }
        return InteractionResult.SUCCESS;
    }

    /** The sound of it, and what comes of that. */
    public static int howl(ServerLevel level, ServerPlayer p) {
        level.playSound(null, p.blockPosition(), LevelSounds.MILL_WHISTLE, SoundSource.PLAYERS, 4, 1);
        return blow(level, p);
    }

    /** Calls everything that's hunting this player to where they stand; how many. */
    public static int blow(ServerLevel level, ServerPlayer p) {
        int n = 0;
        for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(RANGE), m -> m.isAlive() && hunts(m, p))) {
            if (m instanceof LodgerEntity l) l.whistled();
            else CALLED.put(m, new Call(p.position(), p, level.getGameTime() + LONGEST));
            n++;
        }
        return n;
    }

    /** Sends one thing somewhere, whatever it was doing, for at most so many ticks: the control room's microphone uses it. */
    static void send(Mob m, Vec3 to, ServerPlayer by, long now, int longest) {
        CALLED.put(m, new Call(to, by, now + longest));
    }

    /** Whether it's after this player now. */
    public static boolean hunts(Mob m, ServerPlayer p) {
        return switch (m) {
            case MomoEntity o -> o.brainState() == MomoState.HUNTING && o.targetPlayer() == p;
            case BacteriaEntity b -> b.chasing();
            case PartygoerEntity g -> p.getUUID().equals(g.prey);
            case StillLifeEntity s -> s.after(p);
            case LodgerEntity l -> l.after(p);
            default -> m.getTarget() == p;
        };
    }

    public static boolean called(Mob m) {
        return CALLED.containsKey(m);
    }

    /** One tick of going there; false once it's its own again. */
    public static boolean tick(Mob m) {
        Call c = CALLED.isEmpty() ? null : CALLED.get(m);
        if (c == null || !(m.level() instanceof ServerLevel level)) return false;
        double flat = Math.hypot(m.getX() - c.at.x, m.getZ() - c.at.z);
        boolean here = flat < 2.2 && Math.abs(m.getY() - c.at.y) < 3;
        if (here) c.there++;
        if (level.getGameTime() > c.until || c.there > LOOK) {
            CALLED.remove(m);
            done(m, c.by);
            return !m.isAlive();
        }
        m.setTarget(null);
        if (here) {                                                                              // nobody. It looks one way, then the other
            m.getNavigation().stop();
            double a = Math.floor(c.there / 25.0) * 2.1 + m.getId();
            m.getLookControl().setLookAt(m.getX() + Math.cos(a) * 4, m.getEyeY(), m.getZ() + Math.sin(a) * 4, 12, 30);
        } else if (m.tickCount % 10 == 0 || m.getNavigation().isDone()) m.getNavigation().moveTo(c.at.x, c.at.y, c.at.z, pace(m));
        return true;
    }

    /** As fast as it comes after you. */
    private static double pace(Mob m) {
        return m instanceof MomoEntity ? 1.0 : m instanceof StillLifeEntity || m instanceof PartygoerEntity ? .34 : 1.2;
    }

    /** It has looked. If it can't see you it has lost you. */
    private static void done(Mob m, ServerPlayer p) {
        if (p.level() == m.level() && m.hasLineOfSight(p) && m.distanceTo(p) < 32) return;
        if (m instanceof MomoEntity o) { o.outcome = "whistled"; o.vanishNow(); }
        else if (m instanceof BacteriaEntity b) b.loseTrack();
        else if (m instanceof PartygoerEntity g) g.lose();
    }
}
