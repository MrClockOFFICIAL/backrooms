package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The pulsing blob in the muddy basement, and the thing that climbs out of it. */
public final class BlobSounds {
    public static final SoundEvent HEARTBEAT = register("entity.slime_blob.heartbeat");
    public static final SoundEvent BURST = register("entity.slime_blob.burst");
    public static final SoundEvent MELT = register("entity.slime_blob.melt");
    public static final SoundEvent WALKER_AMBIENT = register("entity.slime_walker.ambient");
    public static final SoundEvent WALKER_HURT = register("entity.slime_walker.hurt");
    public static final SoundEvent WALKER_DEATH = register("entity.slime_walker.death");
    public static final SoundEvent WALKER_STEP = register("entity.slime_walker.step");

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private BlobSounds() {}
}
