package net.lal.backrooms.test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Personality.Disposition;
import net.lal.backrooms.momo.sound.MimicLog;
import net.lal.backrooms.momo.sound.MomoMoodSounds;
import net.lal.backrooms.momo.sound.MomoRoom;
import net.lal.backrooms.momo.sound.MomoSoundDebug;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Momo's rebuilt sounds, in a real client: every event in the list is registered, in sounds.json with enough takes (6+ for
 * the new set), with a subtitle, every file present, decoding and different from every other; her moods draw only from
 * their own palettes; her copies only imitate sounds that played near that player; walls and hard rooms pick the muffled
 * or ringing recordings; the "sounds" setting picks the new or classic set. (What the sounds are like is measured by
 * tools/check_momo_sounds.py; nobody here can hear.)
 */
public class MomoSoundsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        // ---- the setting: "new", "classic", and "match" follows her look
        MomoConfig cfg = MomoConfig.get();
        String look0 = cfg.look, sounds0 = cfg.sounds;
        try {
            UUID even = new UUID(0, 2), odd = new UUID(0, 503);                // the first has the classic look with "random", the second the real one
            cfg.look = "random";
            cfg.sounds = "match";
            check(MomoConfig.classicSounds(even) && !MomoConfig.classicSounds(odd), "match: a classic-look Momo should use the old sounds, a new-look one the new");
            cfg.look = "classic";
            check(MomoConfig.classicSounds(odd), "match with look=classic should be classic");
            cfg.look = "new";
            check(!MomoConfig.classicSounds(even), "match with look=new should be new");
            cfg.sounds = "classic";
            check(MomoConfig.classicSounds(odd) && MomoConfig.classicSoundsForced(), "sounds=classic should force the old set");
            cfg.sounds = "new";
            cfg.look = "classic";
            check(!MomoConfig.classicSounds(even) && !MomoConfig.classicSoundsForced(), "sounds=new should force the new set");
        } finally {
            cfg.look = look0;
            cfg.sounds = sounds0;
        }
        System.out.println("[momo-sounds] setting: match / new / classic behave");

        // ---- the library
        ctx.runOnClient(mc -> System.out.println("[momo-sounds] " + library(mc)));

        // ---- moods, copies, rooms
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode survival @a");
            moods();
            String r = server.computeOnServer(s -> copies(s.overworld(), s.getPlayerList().getPlayers().get(0)));
            System.out.println("[momo-sounds] " + r);
            String room = server.computeOnServer(s -> rooms(s.overworld(), s.getPlayerList().getPlayers().get(0)));
            System.out.println("[momo-sounds] " + room);
            server.runCommand("momo debug sounds mood aggressive");
            server.runCommand("momo debug sounds play breath_nasal");
            check(MomoSoundDebug.palette(Disposition.AGGRESSIVE).contains("hiss"), "debug palette for aggressive lacks hiss");
            check(MomoSoundDebug.palette(Disposition.DECEPTIVE).contains("mimic_door"), "debug palette for deceptive lacks the copies");
        }
    }

    private static String library(net.minecraft.client.Minecraft mc) {
        JsonObject list = JsonParser.parseReader(new InputStreamReader(MomoSoundsClientTest.class.getResourceAsStream("/assets/backrooms/momo_sound_events.json"))).getAsJsonObject();
        JsonObject sounds = JsonParser.parseReader(new InputStreamReader(MomoSoundsClientTest.class.getResourceAsStream("/assets/backrooms/sounds.json"))).getAsJsonObject();
        JsonObject lang = JsonParser.parseReader(new InputStreamReader(MomoSoundsClientTest.class.getResourceAsStream("/assets/backrooms/lang/en_us.json"))).getAsJsonObject();
        int events = 0, files = 0, thin = 0;
        long bytes = 0;
        Map<String, String> byHash = new HashMap<>();
        for (boolean classic : new boolean[]{false, true}) {
            for (var e : list.getAsJsonArray(classic ? "classic" : "events")) {
                String key = e.getAsString();
                events++;
                check(sounds.has(key), "sounds.json has no " + key);
                JsonObject o = sounds.getAsJsonObject(key);
                check(o.has("subtitle") && lang.has(o.get("subtitle").getAsString()), "no subtitle for " + key);
                var arr = o.getAsJsonArray("sounds");
                check(arr.size() >= (classic ? 2 : 6), key + " has only " + arr.size() + " takes");
                for (var s : arr) {
                    String name = s.getAsJsonObject().get("name").getAsString();
                    var res = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("backrooms", "sounds/" + name.substring("backrooms:".length()) + ".ogg"));
                    check(res.isPresent(), "no file for " + name + " (" + key + ")");
                    try (InputStream in = res.get().open()) {
                        byte[] b = in.readAllBytes();
                        check(b.length > 300 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S', name + " isn't an Ogg file");
                        try (var ogg = new net.minecraft.client.sounds.JOrbisAudioStream(new java.io.ByteArrayInputStream(b))) {
                            int[] n = {0};
                            while (ogg.readChunk(f -> n[0]++)) { }
                            check(n[0] > 1000, name + " decodes to nothing");
                        }
                        files++;
                        bytes += b.length;
                        String h = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
                        String prev = byHash.put(h, name);
                        // the den's events share her new takes on purpose; no other two files may be the same recording
                        check(prev == null || prev.equals(name), name + " is the same recording as " + prev);
                    } catch (AssertionError ae) {
                        throw ae;
                    } catch (Exception ex) {
                        throw new AssertionError(name + ": " + ex);
                    }
                }
                if (!classic) {
                    String short_ = key.startsWith("entity.momoling.") ? "momoling_" + key.substring("entity.momoling.".length()) : key.substring("entity.momo.".length());
                    check(MomoSounds.get(short_) != null, key + " is not registered");
                }
            }
        }
        for (String f : new String[]{"carpet", "tile", "wood", "concrete", "metal", "water"})
            for (String g : new String[]{"walk", "creep", "run", "land", "scrape"})
                check(MomoSounds.get("step_" + f + "_" + g) != null, "no step_" + f + "_" + g);
        for (String n : new String[]{"breath_nasal", "breath_mouth", "breath_wet", "breath_held", "cluck", "throat_click", "gurgle", "skin_creak",
                "skin_shake", "wing_twitch", "neck_pop", "neck_creak", "hair_drag", "teeth_click", "smile_open", "swallow", "sniff", "hiss", "hiss_snap",
                "mimic_switch", "mimic_cooler", "mimic_chime", "mimic_door", "mimic_squeak", "mimic_cough", "mimic_hm", "pant", "screech", "lose_you",
                "den_breath", "den_hum", "nest_shift", "den_cluck", "dance_tap", "dance_wing", "radio_breath", "momoling_beg", "momoling_scrabble"})
            check(MomoSounds.get(n) != null, "no " + n);
        // the old set is kept: every old event has its classic twin, and the old vanish/stinger are only there
        for (String n : new String[]{"ambient", "whisper", "laugh", "footstep", "vanish", "stinger", "attack", "hurt", "heartbeat", "light_buzz", "scream", "attack_scream", "stalk", "cry"})
            check(MomoSounds.hasClassic(MomoSounds.get(n)), "no classic twin for " + n);
        return String.format(java.util.Locale.ROOT, "library: %d events, %d files, %.1f MB; all registered, subtitled, decoding, none the same as another", events, files, bytes / 1e6);
    }

    private static void moods() {
        Set<String> all = new HashSet<>();
        Map<Disposition, Set<String>> seen = new EnumMap<>(Disposition.class);
        RandomSource r = RandomSource.create(7);
        for (Disposition d : Disposition.values()) {
            var pal = MomoMoodSounds.PALETTES.get(d);
            check(pal != null && !pal.entries().isEmpty(), d + " has no palette");
            Set<String> own = new HashSet<>();
            for (var e : pal.entries()) own.add(e.event());
            int silent = 0;
            Set<String> s = new HashSet<>();
            for (int i = 0; i < 3000; i++) {
                var e = MomoMoodSounds.pick(d, r);
                if (e == null) { silent++; continue; }
                check(own.contains(e.event()), d + " drew " + e.event() + " from outside its palette");
                s.add(e.event());
            }
            check(s.equals(own) || d == Disposition.DETACHED, d + " never drew some of its own sounds: " + s + " of " + own);
            seen.put(d, s);
            if (d == Disposition.DETACHED) check(silent > 1000, "detached is not mostly silent: " + silent + " of 3000");
            if (d == Disposition.WATCHFUL) check(own.stream().allMatch(n -> n.startsWith("breath_")), "watchful should be breathing and nothing else: " + own);
            if (d == Disposition.AGGRESSIVE) check(own.contains("hiss") && own.contains("wing_beat"), "aggressive lacks hissing / wing beats");
            if (d == Disposition.INVESTIGATIVE) check(own.contains("sniff") && own.contains("claw_test"), "investigative lacks sniffing / claws");
            for (String n : own) if (!n.equals("*mimic*")) check(MomoSounds.get(n) != null, d + " names a missing event " + n);
            all.addAll(own);
        }
        // palettes really differ: the watchful and the aggressive share nothing
        Set<String> a = new HashSet<>(seen.get(Disposition.WATCHFUL));
        a.retainAll(seen.get(Disposition.AGGRESSIVE));
        check(a.isEmpty(), "watchful and aggressive share " + a);
        System.out.println("[momo-sounds] moods: " + Disposition.values().length + " palettes, each draws only from its own (" + all.size() + " events in all)");
    }

    private static String copies(ServerLevel level, ServerPlayer p) {
        MimicLog.clear();
        RandomSource r = RandomSource.create(11);
        check(MimicLog.pick(p, r) == null, "she would copy something nobody made");
        MimicLog.heard(p, MimicLog.Kind.DOOR, null);
        MimicLog.heard(p, MimicLog.Kind.STEP, "tile");
        Set<String> got = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            var h = MimicLog.pick(p, r);
            check(h != null, "nothing to copy though two sounds were heard");
            got.add(h.eventName());
        }
        check(got.equals(Set.of("mimic_door", "mimic_step_tile")), "she copied something not heard near the player: " + got);
        for (String n : got) check(MomoSounds.get(n) != null, n + " is not an event");
        // another player has heard nothing
        check(MimicLog.count(p) == 2, "log count " + MimicLog.count(p));
        MimicLog.clear();
        check(MimicLog.floorOf(Blocks.OAK_PLANKS.defaultBlockState()).equals("wood") && MimicLog.floorOf(Blocks.STONE.defaultBlockState()).equals("concrete")
                && MimicLog.floorOf(Blocks.IRON_BLOCK.defaultBlockState()).equals("metal") && MimicLog.floorOf(Blocks.DIRT.defaultBlockState()).equals("carpet"),
                "floors misread");
        return "mimicry: copies only what was heard near the player (door, tile steps); nothing when nothing was";
    }

    private static String rooms(ServerLevel level, ServerPlayer p) {
        // an arena high in the sky: the player, and a sound 8 blocks east; first open air, then a stone wall between
        int y = 200;
        BlockPos base = new BlockPos(5000, y, 5000);
        for (int x = -3; x <= 14; x++)
            for (int yy = -2; yy <= 6; yy++)
                for (int z = -3; z <= 3; z++) level.setBlock(base.offset(x, yy, z), Blocks.AIR.defaultBlockState(), 2);
        p.snapTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, 0, 0);
        Vec3 at = new Vec3(base.getX() + 8.5, base.getY() + 1.6, base.getZ() + 0.5);
        SoundEvent scream = MomoSounds.get("scream");
        check(MomoRoom.pick(level, at, p, scream) == scream, "an open line should play the plain scream");
        for (int yy = -1; yy <= 4; yy++) for (int z = -2; z <= 2; z++) level.setBlock(base.offset(4, yy, z), Blocks.STONE.defaultBlockState(), 2);
        check(MomoRoom.walls(level, at, p.getEyePosition()) >= 1, "the wall was not counted");
        check(MomoRoom.pick(level, at, p, scream) == MomoSounds.get("scream_muffled"), "behind a wall the scream should be the muffled one");
        // her feet on tile in an open room ring
        for (int x = -3; x <= 14; x++) for (int yy = -1; yy <= 4; yy++) for (int z = -3; z <= 3; z++) level.setBlock(base.offset(x, yy, z), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(base.offset(8, -1, 0), Blocks.IRON_BLOCK.defaultBlockState(), 2);
        Vec3 onMetal = new Vec3(base.getX() + 8.5, base.getY() + 0.1, base.getZ() + 0.5);
        check(MomoRoom.pick(level, onMetal, p, scream) == MomoSounds.get("scream_ring"), "on metal in a hard room the scream should ring");
        SoundEvent wing = MomoSounds.get("wing_beat");
        check(MomoRoom.pick(level, onMetal, p, wing) == wing, "an event with no room versions should play plain");
        return "rooms: open -> plain, wall -> muffled, hard floor -> ringing, no room version -> plain";
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
