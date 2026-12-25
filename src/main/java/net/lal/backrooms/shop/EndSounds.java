package net.lal.backrooms.shop;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** What the shop sounds like (tools/make_end_sounds.py). */
public final class EndSounds {
    private EndSounds() {}

    public static final List<String> ALL = new ArrayList<>();
    public static final SoundEvent BANK = reg("shop.bank"), CHIME = reg("shop.chime"), MIC = reg("shop.mic"), TILL = reg("shop.till"), TILL_SHUT = reg("shop.till_shut"), HOLD = reg("shop.hold"), PICK_UP = reg("shop.pick_up"),
            HANG_UP = reg("shop.hang_up"), BOARD = reg("shop.board"), CAMERA = reg("shop.camera"), LETTER = reg("shop.letter"), DOOR = reg("shop.door"), LOCKED = reg("shop.locked"), DRAWER = reg("shop.drawer"), SWITCH = reg("shop.switch");
    public static final SoundEvent ROOM = reg("ambient.backrooms.shop.room"), AIR = reg("ambient.backrooms.shop.air"), HUM = reg("ambient.backrooms.shop.hum"), SIGN = reg("ambient.backrooms.shop.sign");
    /** The shop's music: found nowhere else but on the tape in the manager's desk [ANSWER 24 Dec]. */
    public static final SoundEvent[] MUSIC = {reg("music.backrooms.shop.thank_you_for_shopping"), reg("music.backrooms.shop.aisle_nine"), reg("music.backrooms.shop.while_stocks_last")};

    /** One of the announcements, once the author has recorded it: say.1 to say.28. Registered whether or not there's a file for it yet; the client looks. */
    public static Identifier say(int line) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "shop.say." + (line + 1)); }

    private static SoundEvent reg(String n) {
        ALL.add(n);
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}
}
