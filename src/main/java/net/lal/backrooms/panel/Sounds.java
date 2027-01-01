package net.lal.backrooms.panel;

import java.util.Locale;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.AudioTest;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;

/** Every sound the mod has, to hear one at a time: here, some way off, or with a wall between. Only whoever asks hears it. */
final class Sounds {
    private Sounds() {}

    /** What sort of sound it is, going by how it's named. Anything new falls under its own first word. */
    static String group(String path) {
        if (path.contains("chime") || path.contains("bell") || path.contains("thirteen") || path.contains("strike")) return "Chimes";
        String first = path.substring(0, path.indexOf('.') < 0 ? path.length() : path.indexOf('.'));
        return switch (first) {
            case "ambient" -> "Ambiences";
            case "entity" -> "Creatures";
            case "site" -> "Site audio";
            case "scare" -> "Stingers";
            case "music" -> "Music";
            case "block" -> "Blocks";
            case "item" -> "Items";
            default -> Search.words(first);
        };
    }

    static void init() {
        PanelApi.op("sounds", Rank.MODERATOR, "Every sound the mod has, by sort; and the places all of whose sounds can be played one after another.", (w, a) -> {
            ListTag l = new ListTag();
            BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(i -> i.getNamespace().equals(BackroomsMod.MOD_ID)).map(Identifier::getPath).sorted().forEach(p -> {
                CompoundTag t = new CompoundTag();
                t.putString("i", p);
                t.putString("g", group(p));
                l.add(t);
            });
            CompoundTag d = new CompoundTag();
            d.put("sounds", l);
            ListTag q = new ListTag();
            for (String s : AudioTest.PLACES.keySet()) q.add(StringTag.valueOf(s));
            d.put("places", q);
            return d;
        });
        PanelApi.op("sound.play", Rank.MODERATOR, "Plays a sound ({id}) to whoever asks: {far} blocks in front of them (0: all round), with a wall between if {wall}, {volume} loud and {pitch} high (100: as made).", (w, a) -> {
            var p = Things.self(w);
            Identifier id = Identifier.tryParse(BackroomsMod.MOD_ID + ":" + a.getStringOr("id", "").toLowerCase(Locale.ROOT));
            if (id == null || !BuiltInRegistries.SOUND_EVENT.containsKey(id)) throw new PanelApi.Refused("There's no such sound.");
            CompoundTag d = new CompoundTag();
            d.putString("id", id.getPath());
            d.putDouble("far", Math.clamp(a.getDoubleOr("far", 0), 0, 128));
            d.putBoolean("wall", a.getBooleanOr("wall", false));
            d.putFloat("volume", Math.clamp(a.getIntOr("volume", 100), 1, 200) / 100f);
            d.putFloat("pitch", Math.clamp(a.getIntOr("pitch", 100), 50, 200) / 100f);
            if (ServerPlayNetworking.canSend(p, PanelNet.Push.TYPE)) ServerPlayNetworking.send(p, new PanelNet.Push("sound", d));
            return new CompoundTag();
        });
        PanelApi.op("sound.stop", Rank.MODERATOR, "Stops the sound the panel is playing you, and a run through a place's sounds.", (w, a) -> {
            AudioTest.stop(Things.self(w));
            if (ServerPlayNetworking.canSend(w.player(), PanelNet.Push.TYPE)) ServerPlayNetworking.send(w.player(), new PanelNet.Push("sound", new CompoundTag()));
            return new CompoundTag();
        });
        PanelApi.op("sound.test", Rank.MODERATOR, "Plays every sound of a {place} one after another, eight seconds of each.", (w, a) -> {
            int n = AudioTest.start(Things.self(w), a.getStringOr("place", ""));
            if (n == 0) throw new PanelApi.Refused("There are no sounds for that place.");
            CompoundTag d = new CompoundTag();
            d.putInt("n", n);
            return d;
        });
    }
}
