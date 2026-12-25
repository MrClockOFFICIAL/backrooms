package net.lal.backrooms.pipes;

import java.util.ArrayList;
import java.util.List;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** What Pipe Dreams sounds like (tools/make_pipe_sounds.py). */
public final class PipeSounds {
    private PipeSounds() {}

    public static final List<String> ALL = new ArrayList<>();
    public static final SoundEvent RATTLE = reg("pipes.rattle"), JET = reg("pipes.jet"), HISS = reg("pipes.hiss"), VALVE = reg("pipes.valve"), BURST = reg("pipes.burst"), SINGE = reg("pipes.singe"), KNOCK = reg("pipes.knock"),
            HAMMER = reg("pipes.hammer"), TICK = reg("pipes.tick"), LAMP_OUT = reg("pipes.lamp_out"), LAMP_ON = reg("pipes.lamp_on"), POWER = reg("pipes.power"), CHAIN = reg("pipes.chain"), DRIP = reg("pipes.drip"),
            WELL = reg("pipes.well"), FAR = reg("pipes.far"), STATIC = reg("pipes.static"), FUSE = reg("pipes.fuse");
    public static final SoundEvent TUNNEL = reg("ambient.backrooms.pipes.tunnel"), FLOW = reg("ambient.backrooms.pipes.flow"), DIG = reg("ambient.backrooms.pipes.dig"), GARAGE = reg("ambient.backrooms.pipes.garage"),
            BOILER = reg("ambient.backrooms.pipes.boiler"), PUMP = reg("ambient.backrooms.pipes.pump"), BUZZ = reg("ambient.backrooms.pipes.buzz"), UNDER = reg("ambient.backrooms.pipes.under");

    static void init() {}

    private static SoundEvent reg(String n) {
        ALL.add(n);
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
