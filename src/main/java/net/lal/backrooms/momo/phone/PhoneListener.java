package net.lal.backrooms.momo.phone;

import java.util.Map;
import java.util.Random;

import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.BondEvents;
import net.lal.backrooms.momo.mind.Bonds;
import net.minecraft.server.level.ServerPlayer;

/** What happens between her and a player, told to her phone side: only ever set when the phone mod is installed. */
final class PhoneListener implements BondEvents.Listener {
    private static final Random RNG = new Random();

    /** Which lines go with what a player has just done. */
    private static final Map<String, String> ABOUT = Map.ofEntries(Map.entry("played_too_hood", "too_hood"), Map.entry("read_paper", "reading_papers_and_diaries"),
            Map.entry("picture_struck", "her_pictures"), Map.entry("momoling_killed", "d2"), Map.entry("momoling_hurt", "d2"), Map.entry("spared_momolings", "d1"),
            Map.entry("walked_up_to_her", "d3"), Map.entry("escaped", "you_escaped"), Map.entry("found_place", "noclipping_and_changing_levels"), Map.entry("den_robbed", "f1"),
            Map.entry("blew_whistle", "y2"), Map.entry("opened_rdd", "the_rdd_and_the_way"), Map.entry("drank_puddle", "drinking_and_eating"), Map.entry("slept", "q2"),
            Map.entry("ignored_her", "ignored"));

    private static PhoneState.Player known(ServerPlayer p) {
        if (!PhoneSupport.active()) return null;
        PhoneState.Player me = PhoneState.get(p.level().getServer()).players.get(p.getUUID().toString());
        return me != null && me.revealed && me.quietUntil <= 0 ? me : null;
    }

    private static boolean send(ServerPlayer p, String key, long cooldown, String section, Map<String, String> slots) {
        PhoneState.Player me = known(p);
        return me != null && PhoneTriggers.sendFirst(p, key, cooldown, () -> PhoneSlots.from(p, me, section, slots));
    }

    @Override
    public void changed(ServerPlayer p, Bonds.Type from, Bonds.Type to) {
        PhoneState.Player me = known(p);
        if (me == null || !me.used.add("became|" + to.id())) return;                                // once for each
        String s = switch (to) { case FRIEND -> "c1"; case PET -> "c2"; case RIVAL -> "c3"; case PREY -> "c4"; case OBSESSION -> "c5"; case ENEMY -> "c6"; case STRANGER -> "c7"; };
        if (!send(p, "phone:type", 0, s, Map.of())) me.used.remove("became|" + to.id());
    }

    @Override
    public void forgiven(ServerPlayer p) {
        send(p, "phone:type", 0, "f3", Map.of());
    }

    @Override
    public boolean warn(ServerPlayer p, String danger) {
        PhoneState.Player me = known(p);
        if (me == null) return false;
        return PhoneTriggers.sendFirst(p, "phone:warn", 6000, () -> PhoneSlots.from(p, me, danger.equals("bacteria") ? "q12" : "a2", Map.of()));
    }

    @Override
    public void jealous(ServerPlayer favourite, ServerPlayer friend) {
        Map<String, String> who = Map.of("other", friend.getGameProfile().name().toLowerCase(java.util.Locale.ROOT));
        if (!send(favourite, "phone:jealous", 12000, RNG.nextInt(3) == 0 ? "a17" : "g3", who)) send(favourite, "phone:jealous", 12000, "g3", who);
        if (RNG.nextInt(3) == 0) send(friend, "phone:jealous", 24000, "g2", Map.of());
    }

    @Override
    public void happened(ServerPlayer p, String key) {
        if (!PhoneSupport.active()) return;
        PhoneState.Player any = PhoneState.get(p.level().getServer()).players.get(p.getUUID().toString());
        if (any != null && key.equals("slept")) PhoneSeasons.did(any, "slept");
        String s = ABOUT.get(key);
        PhoneState.Player me = s == null ? null : known(p);
        if (me == null || RNG.nextDouble() >= MomoConfig.get().phone.eventTextChance) return;
        PhoneTriggers.sendFirst(p, "phone:event", 6000, () -> PhoneSlots.line(p, me, s, PhoneSlots.mix(), false, false));
    }

    private static final java.util.regex.Pattern MENTIONS = java.util.regex.Pattern.compile("water|drink|battery|crackers|snack|hair|picture|photo|tooth|note|drew|chlorine|flashlight");

    /** Whether a line fits this gift: one that names a thing names this thing, and one that says where, says so with the true place. */
    private static boolean fits(String line, net.lal.backrooms.momo.gift.Gifts.Kind k) {
        if (line.contains("hall you always avoid") || line.contains("sleeping bag") && !line.contains("{")) return false;
        if (!MENTIONS.matcher(line).find()) return true;
        return switch (k) {
            case WATER -> line.matches(".*(water|drink|snack).*") && !line.contains("battery"); case CRACKERS -> line.matches(".*(crackers|snack).*"); case BATTERY -> line.matches(".*(battery|flashlight).*");
            case CHLORINE -> line.contains("chlorine"); case NOTE -> line.contains("note"); case DRAWING -> line.contains("drew"); case PHOTO -> line.matches(".*(picture|photo).*");
            case TOOTH -> line.contains("tooth"); case HAIR -> line.contains("hair"); };
    }

    private static String giftLine(ServerPlayer p, PhoneState.Player me, net.lal.backrooms.momo.gift.Gifts.Given g, Map<String, String> slots, String... sections) {
        for (int i = 0; i < 14; i++) {
            String l = PhoneSlots.pickRaw(p, me, sections[i % sections.length], slots.keySet(), x -> g.what() == null || fits(x.text(), g.what()));
            if (l != null) return LineBank.fill(l, slots).replaceAll("by the (by|a little|at) ", "$1 ");
        }
        return null;
    }

    @Override
    public void gift(ServerPlayer p, String stage, net.lal.backrooms.momo.gift.Gifts.Given g, String other) {
        PhoneState.Player me = known(p);
        if (me == null) return;
        Map<String, String> slots = new java.util.HashMap<>(PhoneSlots.of(p));
        if (g.what() != null) slots.put("gift", g.what().said());
        if (!g.place().isEmpty()) slots.put("gift_place", g.place());
        if (!other.isEmpty()) slots.put("other", other);
        boolean keepsake = g.kind().equals("tooth") || g.kind().equals("hair") || g.kind().equals("photo");
        String[] from = switch (stage) {
            case "left" -> new String[]{"ac1", "h1", "h1"};
            case "real" -> g.kind().equals("tooth") && PhoneSupport.switchOn("gore") && RNG.nextBoolean() ? new String[]{"h10"} : keepsake || RNG.nextInt(3) == 0 ? new String[]{"h9"} : RNG.nextInt(2) == 0 ? new String[]{"h7"} : new String[]{"h2", "ac3"};
            case "bait" -> new String[]{"h3"};
            case "poison" -> new String[]{"h4"};
            case "edge" -> new String[]{"h5"};
            case "empty" -> new String[]{"h6"};
            case "ignored" -> new String[]{"ac2"};
            case "given_away" -> new String[]{"ac4"};
            case "to_her" -> new String[]{other.equals("flower") ? "e3" : other.equals("food") ? "e2" : "e1"};
            default -> new String[0]; };
        if (from.length == 0 || !stage.equals("left") && RNG.nextInt(100) >= 70) return;            // she doesn't always say something
        String line = giftLine(p, me, g, slots, from);
        if (line == null) return;
        if (from[0].equals("h7")) { me.asked = "gift" + stage; me.askedAt = System.currentTimeMillis(); }
        boolean soon = stage.equals("left");
        if (soon) PhoneReplies.enqueue(p, line, 0);
        else PhoneReplies.enqueue(p, line, stage.equals("real") ? 200 + RNG.nextInt(800) : 60 + RNG.nextInt(160));
    }

    /** A tape where she can hear it: that opens the subject, and phonk gets an answer. */
    @Override
    public void played(ServerPlayer p, String title, String artist) {
        PhoneState.Player me = known(p);
        if (me == null) return;
        boolean phonk = net.lal.backrooms.momo.mind.PhonkRage.isPhonk(title, artist);
        for (Topics.Hit h : Topics.find(title + " " + artist, false)) PhoneSlots.open(me, h.topic().id());
        if (!phonk) return;
        PhoneSlots.open(me, "j34");
        PhoneTriggers.sendFirst(p, "phone:phonk", 1200, () -> PhoneSlots.from(p, me, "j34a", Map.of(), "j34"));
    }
}
