package net.lal.backrooms.rdd;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The device's sounds (tools/make_rdd_sounds.py): one set for every tier, played lower and rougher on the older machines. */
public final class RddSounds {
    public static final SoundEvent STARTUP = reg("block.backrooms.rdd.startup"), HUM = reg("block.backrooms.rdd.hum"),
            SYNC = reg("block.backrooms.rdd.sync"), DISTORT = reg("block.backrooms.rdd.distort"), CRACKLE = reg("block.backrooms.rdd.crackle"),
            OPEN = reg("block.backrooms.rdd.open"), CLOSE = reg("block.backrooms.rdd.close"), ALARM = reg("block.backrooms.rdd.alarm"),
            SHOCK = reg("block.backrooms.rdd.shock"), BOOT = reg("block.backrooms.rdd.boot"), TRAVEL = reg("block.backrooms.rdd.travel");

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private RddSounds() {}
}
