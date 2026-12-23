package net.lal.backrooms.momo.phone;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The only phone-related class the rest of the game talks to. It never names a Mobile Networks class and loads {@link MomoPhone} (which does, by reflection) only
 * when that mod is installed, so without it nothing of the phone side is ever loaded. If the phone mod turns out not to fit (a class, method or field missing), one
 * warning is logged and her phone features stay off for the session.
 */
public final class PhoneSupport {
    private PhoneSupport() {}

    /** The phone mod versions this was written and tried against. */
    public static final String TESTED = "5.25.0";

    private static boolean tried, ok;

    public static boolean installed() {
        return FabricLoader.getInstance().isModLoaded("mobilenetworks");
    }

    /** Whether her phone features are running: the phone mod is there, fits, and the config allows it. */
    public static boolean active() {
        if (!installed() || !net.lal.backrooms.momo.config.MomoConfig.get().phone.enabled) return false;
        if (!tried) {
            tried = true;
            try {
                String v = FabricLoader.getInstance().getModContainer("mobilenetworks").get().getMetadata().getVersion().getFriendlyString();
                if (!v.startsWith(TESTED)) BackroomsMod.LOGGER.warn("Momo phone: Mobile Networks {} is not a version this was tried against ({}); trying anyway.", v, TESTED);
                MomoPhone.link();
                ok = true;
            } catch (Throwable t) {
                BackroomsMod.LOGGER.warn("Momo phone: Mobile Networks does not fit what was expected ({}); her phone features are off for this session.", t.toString());
                ok = false;
            }
        }
        return ok;
    }

    /** At start-up: the parts that only exist when the phone mod is installed. */
    public static void init() {
        PhoneSounds.init();
        if (!installed()) return;
        PhoneFx.register();
        PhoneBuzz.init();
        net.lal.backrooms.momo.mind.BondEvents.listener = new PhoneListener();
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> PhoneFx.send(h.getPlayer(), "silent", PhoneBuzz.silent(h.getPlayer()) ? 1 : 0));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> { PhoneReplies.reset(); PhoneTyping.reset(); PhoneCalls.reset(); });
    }

    /** She makes the phone of someone hiding near her ring out ({@link net.lal.backrooms.momo.mind.Tactics#ringOut}). Returns whether a text went. */
    public static boolean ringOut(ServerPlayer p) {
        return active() && knows(p) && !PhoneBuzz.silent(p) && PhoneTriggers.textFirst(p, "hiding_and_crouching", "phone:ringout", 12000);
    }

    /** Her number, where the phone mod is installed and her phone side is on; else null. */
    public static String number() {
        return active() ? MomoPhone.NUMBER : null;
    }

    private static boolean knows(ServerPlayer p) {
        PhoneState.Player me = PhoneState.get(p.level().getServer()).players.get(p.getUUID().toString());
        return me != null && me.revealed;
    }

    /** Called every server tick: reads the players' texts to her. */
    public static void tick(MinecraftServer server) {
        try { PhoneTriggers.tick(server); PhoneTriggers.tickEvents(server); } catch (Throwable t) { fail(t); }
        if (server.getTickCount() % 5 != 2 || !active()) return;
        try {
            PhoneCalls.tick(server);
            PhoneReplies.flush(server);
            if (server.getTickCount() % 10 == 2) PhoneTyping.tick(server);
            if (server.getTickCount() % 20 != 7) return;
            PhoneSeasons.tick(server);
            MomoPhone.poll(server);
        } catch (Throwable t) {
            fail(t);
        }
    }

    /** Sends the player a text from her now (the first one adds her contact). Returns the text sent, or null with the reason in {@code why[0]}. */
    public static String text(ServerPlayer p, String line, String[] why, boolean force) {
        if (!installed()) { why[0] = "Mobile Networks is not installed."; return null; }
        if (!active()) { why[0] = "Her phone features are off (config, or the phone mod did not fit)."; return null; }
        PhoneState.Player me = PhoneState.get(p.level().getServer()).players.get(p.getUUID().toString());
        boolean has = me != null && me.revealed;
        if (!force && !has && !PhoneRules.canFirstText(p)) { why[0] = "She only makes first contact in the backrooms."; return null; }
        if (!force && has && !PhoneRules.canText(p.level().getServer(), p)) { why[0] = "She can't be texted here."; return null; }
        try {
            return MomoPhone.send(p, line);
        } catch (Throwable t) {
            fail(t);
            why[0] = t.toString();
            return null;
        }
    }

    /** /momo text with a situation (a section id or alias) and a kind (short, odd, sharp): sends one line from it. Returns the text, or null with the reason. */
    public static String textSituation(ServerPlayer p, String situation, String kind, String[] why) {
        LineBank bank = LineBank.get();
        String sec = bank.resolve(situation);
        if (sec == null) { why[0] = "no such situation: " + situation; return null; }
        PhoneState.Player me = PhoneState.get(p.level().getServer()).of(p.getUUID());
        if (me.used == null) me.used = new java.util.HashSet<>();
        String l = PhoneSlots.line(p, me, sec, LineBank.mixFor(kind), true, true);
        if (l == null) { why[0] = "that situation has nothing to say (its switch is off, or no " + kind + " line it can fill in)"; return null; }
        return text(p, l, why, true);
    }

    /** /momo text <player> call | call_silent | flood | silence | typing. Returns what happened, or null with the reason. */
    public static String act(ServerPlayer p, String what, double days, String[] why) {
        if (!active()) { why[0] = "Her phone features are off, or Mobile Networks is not installed."; return null; }
        try {
            PhoneState st = PhoneState.get(p.level().getServer());
            PhoneState.Player me = st.of(p.getUUID());
            if (!me.revealed) MomoPhone.send(p, null);
            switch (what) {
                case "call" -> PhoneCalls.call(p, true);
                case "call_silent" -> PhoneCalls.call(p, false);
                case "flood" -> PhoneSeasons.floodNow(p, me);
                case "silence" -> PhoneSeasons.hush(p, me, days, p.level().getServer().overworld().getGameTime());
                case "typing" -> PhoneTyping.start(p);
                default -> { why[0] = "unknown"; return null; }
            }
            st.save();
            return what;
        } catch (Throwable t) {
            fail(t);
            why[0] = t.toString();
            return null;
        }
    }

    public static java.util.List<String> situations() {
        java.util.List<String> out = new java.util.ArrayList<>(LineBank.get().ids());
        out.addAll(LineBank.ALIASES.keySet());
        out.add("custom");
        return out;
    }

    public static void reveal(ServerPlayer p, String[] why) {
        text(p, null, why, true);
    }

    public static String status(MinecraftServer server) {
        if (!installed()) return "Mobile Networks: not installed";
        StringBuilder b = new StringBuilder("Mobile Networks: ").append(FabricLoader.getInstance().getModContainer("mobilenetworks").get().getMetadata().getVersion().getFriendlyString());
        b.append(active() ? "; her phone features: on (connection: a profile 'momo' with an operator chat that takes replies)" : "; her phone features: off");
        b.append("; an RDD has opened here: ").append(PhoneState.get(server).rddOpened);
        b.append("; mixins applied: ").append(PhoneBridge.mixinsSeen);
        return b.toString();
    }

    private static void fail(Throwable t) {
        BackroomsMod.LOGGER.warn("Momo phone: something went wrong ({}); her phone features are off for this session.", t.toString());
        ok = false;
    }

    /** Test hook. */
    public static void resetForTest() {
        tried = false;
        ok = false;
    }

    /** The line bank's section switches (swearing, gore, fourth_wall.*) read from the config. */
    public static boolean switchOn(String name) {
        net.lal.backrooms.momo.config.MomoConfig.Phone c = net.lal.backrooms.momo.config.MomoConfig.get().phone;
        return switch (name) {
            case "swearing" -> c.swearing;
            case "gore" -> c.gore;
            case "fourth_wall.username" -> c.fourthWall.username;
            case "fourth_wall.realtime" -> c.fourthWall.realtime;
            case "fourth_wall.game" -> c.fourthWall.game;
            case "named_players" -> c.namedPlayers;
            case "topics.pooh_shiesty" -> c.topics.poohShiesty;
            default -> true;
        };
    }

    /** For tests and /momo debugging: the messages she could quote from this player's chats right now ("mine|friend|text"), after the privacy rules. */
    public static java.util.List<String> quotable(ServerPlayer p) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (!active()) return out;
        try {
            PhoneState.Player me = PhoneState.get(p.level().getServer()).of(p.getUUID());
            for (MomoPhone.Quote q : MomoPhone.quotes(p, me)) out.add((q.mine() ? "mine" : "theirs") + "|" + q.friend() + "|" + q.text());
        } catch (Throwable t) {
            fail(t);
        }
        return out;
    }

    /** For tests: she texts as the player's friend (their chat with that friend). Returns the friend's name or null. */
    public static String impersonateForTest(ServerPlayer p) {
        if (!active()) return null;
        try {
            return MomoPhone.impersonate(p, PhoneState.get(p.level().getServer()).of(p.getUUID()));
        } catch (Throwable t) {
            fail(t);
            return null;
        }
    }

    /** For tests: the last spot her searching was sent to by a text (or null). */
    public static net.minecraft.world.phys.Vec3 lastRedirect() {
        return PhoneReplies.lastRedirect;
    }
}
