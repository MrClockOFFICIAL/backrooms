package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** What the mill's things sound like when you work them (tools/make_mill_audio.py; none of it heard by ear). The building's own sounds are in LevelSounds, the blob's in BlobSounds. */
public final class MillSounds {
    private MillSounds() {}

    public static final SoundEvent DOOR_SLIDE = block("door_slide"), DOOR_STUCK = block("door_stuck"), CHEST = block("chest"), DEN_CHEST = block("den_chest"), LOCK = block("lock"),
            LOCK_BREAK = block("lock_break"), LEVER = block("lever"), BUTTON = block("button"), COAL = block("coal"), FIRE_TAKES = block("fire_takes"), FIRE = block("fire"),
            FIRE_OUT = block("fire_out"), FLOUR_BLAST = block("flour_blast"), SCALE = block("scale"), FLOUR = block("flour"), CRAWL = block("crawl"), IRON = block("machine_iron"),
            WOOD = block("machine_wood"), BELL = register("item.backrooms.momos_bell"), COMPASS = register("item.backrooms.den_compass"),
            MEDICINE = register("item.backrooms.old_medicine"), CHALK = register("item.backrooms.den_chalk");

    private static SoundEvent block(String name) { return register("block.backrooms.mill." + name); }

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static Holder<SoundEvent> holder(SoundEvent e) { return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(e); }

    /** Plays one from a block, its pitch a little different every time. */
    public static void at(Level l, BlockPos p, SoundEvent e, float volume) { l.playSound(null, p, e, SoundSource.BLOCKS, volume, .94f + l.getRandom().nextFloat() * .12f); }

    public static void init() {}
}
