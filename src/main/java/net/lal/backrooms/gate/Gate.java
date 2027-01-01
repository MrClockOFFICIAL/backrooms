package net.lal.backrooms.gate;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** The Reality Displacement Device, redone from nothing [BRIEF 30 Dec]: docs/plans/rdd-redo.md. */
public final class Gate {
    private Gate() {}

    public static void init() {
        GateSounds.init();
        GateBlocks.init();
        GateNet.init();
        ServerTickEvents.END_SERVER_TICK.register(GateTravel::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> GateTravel.clear());
    }
}
