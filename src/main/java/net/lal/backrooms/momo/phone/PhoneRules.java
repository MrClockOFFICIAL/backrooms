package net.lal.backrooms.momo.phone;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Where she can be texted (the brief's section 3). Pure Java, no phone classes: both the game side and the mixins ask it. */
public final class PhoneRules {
    private PhoneRules() {}

    /** The backrooms: Level 0 and every dimension under {@code backrooms:}. */
    public static boolean inBackrooms(ServerPlayer p) {
        return p.level().dimension().identifier().getNamespace().equals("backrooms");
    }

    /** Liminal Home: nothing from her at all, no texts, calls or gifts, until they leave [ANSWER 23 Dec]. */
    public static boolean silent(ServerPlayer p) { return net.lal.backrooms.home.Home.in(p.level()); }

    /**
     * Whether her chat with this player takes messages here: always in the backrooms; elsewhere only once an RDD has opened in this world (the flag never resets).
     * She still has to have texted the player first.
     */
    public static boolean canText(MinecraftServer server, ServerPlayer p) {
        if (silent(p)) return false;
        if (inBackrooms(p)) return true;
        return PhoneState.get(server).rddOpened;
    }

    /** Whether she may make the first contact with this player: only in the backrooms. */
    public static boolean canFirstText(ServerPlayer p) {
        return inBackrooms(p) && !silent(p);
    }

    /** An RDD's rift opened in this world: from now on she can be texted in the overworld too. */
    public static void rddOpened(MinecraftServer server) {
        PhoneState s = PhoneState.get(server);
        if (s.rddOpened) return;
        s.rddOpened = true;
        s.save();
    }
}
