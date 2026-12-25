package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** What Level Fun sounds like (tools/make_fun_sounds.py). */
public final class FunSounds {
    private FunSounds() {}

    public static final List<String> ALL = new ArrayList<>();

    public static final SoundEvent BALLS = reg("balls"), POP = reg("pop"), RATTLE = reg("rattle"), FORCED = reg("forced"), CLUNK = reg("clunk"), TICKET = reg("ticket"), DOOR = reg("door"), HORN = reg("horn"), MUSIC_BOX = reg("music_box"), KAZOO = reg("kazoo"), JUKEBOX = reg("jukebox"), DRUM = reg("drum"), ARCADE = reg("arcade"),
            NET = reg("net"), UNDER = reg("under"), RUSH = reg("rush"), CRASH = reg("crash"), EAT = reg("eat"), PARTY = reg("party"), PARTY_STOP = reg("party_stop"),
            G_STEP = reg("goer_step"), G_LAUGH = reg("goer_laugh"), G_HUM = reg("goer_hum"), G_BREATH = reg("goer_breath"), G_SCREAM = reg("goer_scream"), G_HURT = reg("goer_hurt"), G_DEATH = reg("goer_death"), G_WAVE = reg("goer_wave"), POOPER = reg("pooper"),
            FAR_LAUGH = reg("far_laugh"), FAR_POP = reg("far_pop"), FAR_SONG = reg("far_song"), FAR_RUN = reg("far_run"), FAR_MUSIC = reg("far_music");
    public static final SoundEvent HUM = loop("hum"), HALL = loop("hall"), PLAY = loop("play"), KITCHEN = loop("kitchen"), SMOKE = loop("smoke");

    private static SoundEvent reg(String n) { return at("fun." + n); }

    private static SoundEvent loop(String n) { return at("ambient.backrooms.fun." + n); }

    private static SoundEvent at(String n) {
        ALL.add(n);
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}
}
