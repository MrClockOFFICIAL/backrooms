package net.lal.backrooms.gate;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The machine's sounds (tools/make_gate_sounds.py): a hum and a computer for each tier, the rest shared. */
public final class GateSounds {
    private GateSounds() {}

    public static final SoundEvent[] HUM = {reg("hum_1"), reg("hum_2"), reg("hum_3")}, BOOT = {reg("boot_1"), reg("boot_2"), reg("boot_3")};
    public static final SoundEvent HOLE = reg("hole"), START = reg("start"), OPEN = reg("open"), CLOSE = reg("close"), SEAL = reg("seal"), ALARM = reg("alarm"), BURST = reg("burst"), SPARK = reg("spark"),
            THROUGH = reg("through"), OUT = reg("out");

    private static SoundEvent reg(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "block.backrooms.gate." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    static void init() {}
}
