package net.lal.backrooms.clock;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.Level;

/** The town's own time: a day of 24,000 as everywhere, only slower ({@link ClockConfig#dayMinutes}). Everything that keeps time asks here. */
public final class TownTime {
    private TownTime() {}

    public static final ResourceKey<WorldClock> CLOCK = ResourceKey.create(Registries.WORLD_CLOCK, Identifier.fromNamespaceAndPath("backrooms", "clock"));

    static void init() { ServerLifecycleEvents.SERVER_STARTED.register(TownTime::rate); }

    public static Holder<WorldClock> clock(MinecraftServer s) { return s.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(CLOCK); }

    /** The town's ticks for each real one. */
    public static float perTick() { return (float) (24000 / (ClockConfig.get().dayMinutes * 1200) * ClockConfig.get().handSpeed); }

    public static void rate(MinecraftServer s) { s.clockManager().setRate(clock(s), perTick()); }

    /** The hour, 0 to 24, with its minutes as a fraction. */
    public static double hour(long time) { return Math.floorMod(time + 6000, 24000L) / 1000.0; }

    public static double hour(Level l) { return hour(l.getDefaultClockTime()); }

    /** Days since the town was first seen; a new one begins at midnight. */
    public static long day(Level l) { return Math.floorDiv(l.getDefaultClockTime() + 6000, 24000L); }

    public static String say(double hour) { return String.format(java.util.Locale.ROOT, "%d:%02d", (int) hour, (int) (hour % 1 * 60)); }
}
