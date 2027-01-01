package net.lal.backrooms.momo.phone;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.BehavioralMemory;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.momo.mind.Bonds.Score;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** How Momo reads texts and what she makes of them, her second line bank, broken messages, and (with the phone mod installed) buzzing, silent mode, calls, silences, floods and typing. */
public class MomoTextingClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        feeling();
        topics();
        bank();
        broken();
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(MomoTextingClientTest::talk);
            server.runOnServer(MomoTextingClientTest::longTalk);
            if (!PhoneSupport.installed()) { System.out.println("[texting] ok without the phone mod"); return; }
            server.runCommand("give @p mobilenetworks:mobile_phone");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                PhoneRules.rddOpened(s);
                MomoConfig.Phone c = MomoConfig.get().phone;
                c.replyDelayScale = 0;
                PhoneSupport.text(p, "first_contact", new String[1], true);
            });
            ctx.waitTicks(20);
            net.lal.backrooms.test.Ach.check(sp, "new_message");
            // buzzing, and silent mode
            int[] was = server.computeOnServer(s -> new int[]{PhoneBuzz.made});
            server.runOnServer(s -> PhoneSupport.textSituation(player(s), "hallway", null, new String[1]));
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> PhoneBuzz.made) == was[0] + 1, "a text did not buzz");
            server.runOnServer(s -> check(PhoneBuzz.toggle(player(s)), "not silent after the toggle"));
            ctx.waitTicks(10);
            check(ctx.computeOnClient(mc -> net.lal.backrooms.momo.phone.client.PhoneFxClient.silent), "the client doesn't know the phone is on silent");
            int unread = server.computeOnServer(s -> PhoneState.get(s).of(player(s).getUUID()).sent);
            server.runOnServer(s -> PhoneSupport.textSituation(player(s), "hallway", null, new String[1]));
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> PhoneBuzz.made) == was[0] + 1, "it buzzed on silent");
            check(server.computeOnServer(s -> PhoneState.get(s).of(player(s).getUUID()).sent) > unread, "on silent the text did not come at all");
            server.runOnServer(s -> PhoneBuzz.toggle(player(s)));
            System.out.println("[texting] buzz and silent ok");
            // a call: rings, stops, a missed call and a voicemail
            int[] calls = server.computeOnServer(s -> new int[]{PhoneCalls.rung, PhoneCalls.missed, PhoneCalls.voicemails});
            server.runCommand("momo text @p call");
            ctx.waitTicks(25);
            check(server.computeOnServer(s -> PhoneCalls.ringing(player(s))), "it isn't ringing");
            shot(ctx, "texting_call");
            ctx.waitTicks(130);
            int[] after = server.computeOnServer(s -> new int[]{PhoneCalls.rung, PhoneCalls.missed, PhoneCalls.voicemails, PhoneCalls.ringing(player(s)) ? 1 : 0});
            check(after[0] == calls[0] + 1 && after[1] == calls[1] + 1 && after[2] == calls[2] + 1 && after[3] == 0, "a call: rung, missed, voicemail " + java.util.Arrays.toString(after));
            server.runCommand("momo text @p call_silent");
            ctx.waitTicks(10);
            server.runOnServer(s -> check(!PhoneCalls.touched(player(s).getUUID(), java.util.UUID.randomUUID()), "somebody else's call taken for hers"));
            ctx.waitTicks(150);
            check(server.computeOnServer(s -> PhoneCalls.voicemails) == after[2], "call_silent left a voicemail");
            System.out.println("[texting] calls ok");
            // typing: dots while the chat is shut, gone when it opens, no message
            int sent = server.computeOnServer(s -> PhoneState.get(s).of(player(s).getUUID()).sent);
            server.runCommand("momo text @p typing");
            ctx.waitTicks(30);
            check(server.computeOnServer(s -> PhoneTyping.showing(player(s))), "she isn't typing");
            check(ctx.computeOnClient(mc -> net.lal.backrooms.momo.phone.client.PhoneFxClient.showsTyping()), "the phone doesn't know she is typing");
            openInbox(ctx);
            ctx.waitTicks(60);
            shot(ctx, "texting_typing_list");
            openHers(ctx);
            int until = 0;                                                                         // (the phone asks for an open chat at once, or at its next five-second poll)
            while (until < 130 && server.computeOnServer(s -> PhoneTyping.showing(player(s)))) { ctx.waitTicks(5); until += 5; }
            ctx.waitTicks(30);                                                                     // (they linger for a moment)
            System.out.println("[texting] with the chat open the dots stopped after about " + until + " ticks");
            check(!server.computeOnServer(s -> PhoneTyping.showing(player(s))), "she kept typing with the chat open");
            check(!ctx.computeOnClient(mc -> net.lal.backrooms.momo.phone.client.PhoneFxClient.showsTyping()), "the dots stayed in the open chat");
            check(server.computeOnServer(s -> PhoneState.get(s).of(player(s).getUUID()).sent) == sent, "she sent something while only typing");
            shot(ctx, "texting_thread");
            ctx.runOnClient(mc -> mc.gui.setScreen(null));
            server.runOnServer(s -> PhoneTyping.stop(player(s)));
            System.out.println("[texting] typing ok");
            // silence, then the flood
            server.runCommand("momo text @p silence 2");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                PhoneState.Player me = PhoneState.get(s).of(p.getUUID());
                int n = me.sent;
                PhoneReplies.onPlayerText(p, "hello are you there");
                PhoneReplies.onPlayerText(p, "please answer me");
                check(PhoneReplies.pending() == 0 && me.sent == n, "she answered during her silence");
                check(!PhoneTriggers.textFirst(p, "hallway", "phone:test", 0), "she texted first during her silence");
                check(me.whileQuiet.size() == 2, "what they wrote into the silence is lost");
                me.quietUntil = s.overworld().getGameTime();                                        // time is up
            });
            int before = server.computeOnServer(s -> PhoneState.get(s).of(player(s).getUUID()).sent);
            ctx.waitTicks(40);
            List<String> flood = server.computeOnServer(s -> PhoneSeasons.lastFlood);
            MomoConfig.Phone c = MomoConfig.get().phone;
            check(flood.size() >= c.floodMin && flood.size() <= c.floodMax, "a flood of " + flood.size());
            check(new HashSet<>(flood).size() == flood.size(), "the flood repeats itself");
            check(flood.stream().anyMatch(l -> l.contains("2 times")), "no line that shows she went on watching: " + flood);
            check(flood.stream().noneMatch(l -> l.contains("(") || l.contains("·")), "a note to the author went out as a text: " + flood);
            System.out.println("[texting] flood: " + flood);
            server.runOnServer(s -> {
                PhoneState.Player me = PhoneState.get(s).of(player(s).getUUID());
                me.quietUntil = 1;
                check(!PhoneSeasons.flood(player(s), me), "two floods in an hour");
                me.quietUntil = 0;
            });
            ctx.waitTicks(1400);
            int got = server.computeOnServer(s -> PhoneState.get(s).of(player(s).getUUID()).sent) - before;
            check(got >= flood.size(), "of " + flood.size() + " messages only " + got + " came");
            openInbox(ctx);
            ctx.waitTicks(60);
            openHers(ctx);
            ctx.waitTicks(80);
            shot(ctx, "texting_flood");
            System.out.println("[texting] all ok");
        }
    }

    // ---------------------------------------------------------------- pure

    private static void feeling() {
        check(Sentiment.read("thank you momo youre so nice", false).kind() > 0, "kind not read");
        check(Sentiment.read("fuck you", false).atHer(), "swearing at her not read");
        var place = Sentiment.read("this fucking level", false);
        check(!place.atHer() && place.cruel() == 0 && place.swears(), "swearing at the level was taken personally: " + place);
        check(Sentiment.read("i dont hate you", false).cruel() == 0, "'i dont hate you' is cruel");
        check(Sentiment.read("come get me im not scared", false).bold() > 0, "bold not read");
        check(Sentiment.read("please dont hurt me im scared", false).fearful() > 0, "fear not read");
        check(Sentiment.read("i love you but youre ugly", false).mixed(), "mixed not read");
        check(Sentiment.read("im so sorry", false).sorry(), "sorry not read");
    }

    private static Set<String> ids(String text) {
        Set<String> s = new HashSet<>();
        for (Topics.Hit h : Topics.find(text, true)) s.add(h.topic().id());
        return s;
    }

    private static void topics() {
        check(Topics.all().size() > 150, "only " + Topics.all().size() + " topics");
        for (Topics.Topic t : Topics.all().values()) {                                              // every topic answers to its own names
            check(!t.aliases().isEmpty(), t.id() + " has no names");
            check(LineBank.get().section(t.id()) != null, t.id() + " has no lines");
        }
        check(ids("do you like phonk").contains("j34"), "phonk not read");
        check(ids("i was walking down the hall just now").isEmpty(), "ordinary words name a topic: " + ids("i was walking down the hall just now"));
        check(ids("where are you right now").isEmpty(), "'where are you' names a topic: " + ids("where are you right now"));
        check(ids("i need to drink water and drake is nice").size() >= 1, "drake not read");
        check("music".equals(Topics.category("what music do you like")) && "game".equals(Topics.category("do you play games")), "categories not read");
        check(Topics.askedAbout("do you know zorbo flimflam") != null, "an unknown thing asked about isn't noticed");
        check(Topics.stance("i love it") > 0 && Topics.stance("i hate it") < 0, "stance not read");
    }

    private static final Pattern BANNED = Pattern.compile("\\b(died|killed|murder\\w*|arrest\\w*|prison|jail|overdose|cancer|lawsuit|guilty|rehab|divorce\\w*|pregnant|rapist|pedo\\w*)\\b");

    /** The whole bank: slots known, people never accused, and no pop culture outside its topic. */
    private static void bank() {
        LineBank b = LineBank.get();
        Set<String> slots = Set.of("name", "time", "level", "place", "item", "count", "other", "answer", "topic", "friend", "text", "quote", "fav", "number", "x", "y", "ago", "days", "contact", "username", "you_said", "they_said", "gift", "gift_place", "weekday", "realtime", "dir", "block", "session", "deaths", "sanity");
        Set<String> unknown = new HashSet<>();
        int lines = 0, tagged = 0;
        for (String id : b.ids()) {
            Topics.Topic t = Topics.get(id);
            for (LineBank.Line l : b.section(id).lines()) {
                lines++;
                var m = Pattern.compile("\\{(\\w+)\\}").matcher(l.text());
                while (m.find()) if (!slots.contains(m.group(1))) unknown.add(m.group(1) + " in " + id);
                if (!l.topic().isEmpty()) tagged++;
                boolean person = t != null && t.pop();
                if (person && !l.sw().contains("pooh_shiesty") && !id.equals("j44")) check(!BANNED.matcher(l.text()).find(), "about a real person in " + id + ": " + l.text());
                if (t == null && l.topic().isEmpty() && !b.isCustom(l.text()))
                    for (Topics.Hit h : Topics.find(l.text(), false)) if (h.topic().pop() && h.topic().category().equals("music") && !LOOSE.contains(h.said())) check(false, id + " names " + h.topic().name() + " without its topic: " + l.text());
            }
        }
        System.out.println("[texting] " + lines + " lines, " + tagged + " tied to a topic");
        check(unknown.isEmpty(), "slots nobody fills: " + unknown);
        check(lines > 4500 && tagged > 800, "lines or topics missing");
        // a topic's lines need the topic open; closed, they are never picked
        LineBank.Audience shut = new LineBank.Audience("stranger", x -> false);
        check(b.pick("j34", LineBank.Mix.DEFAULT, new Random(3), new HashSet<>(), null, x -> true, Set.of(), shut) == null, "phonk lines without phonk");
        check(b.pick("j34", LineBank.Mix.DEFAULT, new Random(3), new HashSet<>(), null, x -> true, Set.of(), new LineBank.Audience("stranger", x -> x.equals("j34"))) != null, "no phonk line with phonk open");
        check(b.pick("j44", LineBank.Mix.DEFAULT, new Random(3), new HashSet<>(), null, x -> false, Set.of(), LineBank.Audience.ANYONE) == null, "j44 ignores its switch");
    }

    /** Names that are ordinary words in her own lines. */
    private static final Set<String> LOOSE = Set.of();

    private static void broken() {
        double[] at = {60, 40, 20}, near = {16, 5};
        check(Corruption.step(100, -1, false, at, near) == 0 && Corruption.step(50, -1, false, at, near) == 1 && Corruption.step(30, -1, false, at, near) == 2 && Corruption.step(10, -1, false, at, near) == 3, "steps by sanity");
        check(Corruption.step(100, 10, false, at, near) == 2 && Corruption.step(100, 3, false, at, near) == 3, "steps by how near she is");
        Random r = new Random(4);
        String l = "where are you going right now {name}";
        check(Corruption.apply(l, 0, null, false, r).equals(l), "a clean line changed");
        int changed = 0;
        for (int i = 0; i < 200; i++) {
            String o = Corruption.apply("where are you going right now", 1 + i % 3, i % 9 == 0 ? "sam" : null, i % 5 == 0, r);
            check(!o.isBlank() && o.length() < 120, "broken beyond use: " + o);
            if (!o.equals("where are you going right now")) changed++;
        }
        check(changed > 190, "only " + changed + " of 200 came out broken");
        System.out.println("[texting] broken: " + Corruption.apply("where are you going right now", 1, null, false, r) + " | " + Corruption.apply("where are you going right now", 2, null, false, r) + " | " + Corruption.apply("where are you going right now", 3, null, false, r));
    }

    // ---------------------------------------------------------------- in a world, without needing the phone

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static String say(ServerPlayer p, PhoneState.Player me, String text) {
        long now = p.level().getServer().overworld().getGameTime();
        var f = Sentiment.read(text, false);
        PhoneTalk.felt(p, me, f, now);
        String l = PhoneTalk.answer(p, me, f, ReplyLogic.read(text), text, now);
        PhoneSlots.spend(me);
        return l;
    }

    private static void talk(MinecraftServer s) {
        ServerPlayer p = player(s);
        Bonds b = Bonds.get(s);
        long now = s.overworld().getGameTime();
        PhoneState.Player me = PhoneState.get(s).of(p.getUUID());
        MomoConfig.get().relationship.mentionReactionChance = 1;
        for (Score k : Score.values()) b.set(p.getUUID(), k, 0, now);
        say(p, me, "thank you youre really nice");
        check(b.score(p.getUUID(), Score.AFFECTION, now) > 0, "kindness did nothing");
        double a = b.score(p.getUUID(), Score.AFFECTION, now);
        say(p, me, "you are ugly and i hate you");
        check(b.score(p.getUUID(), Score.AFFECTION, now) < a, "cruelty did nothing");
        String l = say(p, me, "do you like phonk");
        check(l != null && PhoneSlots.isOpen(me, "j34"), "no answer about phonk: " + l);
        System.out.println("[texting] phonk: " + l);
        System.out.println("[texting] i love phonk: " + say(p, me, "i love phonk"));
        for (String t : new String[]{"where are you", "how are you", "whats your favorite color", "are we friends", "are you gonna kill me", "what music do you like", "do you play minecraft", "do you know zorbo flimflam", "come get me", "im so sorry"})
            System.out.println("[texting] " + t + " -> " + say(p, me, t));
        check(say(p, me, "whats your favorite color") != null, "no favourite color");
        for (int i = 0; i < 8; i++) PhoneSlots.spend(me);
        check(!PhoneSlots.isOpen(me, "j34"), "the subject never closes");
        me.asked = "color";
        me.askedAt = System.currentTimeMillis();
        say(p, me, "my favorite color is blue");
        check("blue".equals(me.answers.get("color")), "her question's answer: " + me.answers);
        check("max".equals(PhoneTalk.told("a dog named max", "pet")), "a pet's name: " + PhoneTalk.told("a dog named max", "pet"));
        me.answers.clear();
    }

    /** Four hundred texts that never name anything: nothing of the outside world may come up by itself. */
    private static void longTalk(MinecraftServer s) {
        ServerPlayer p = player(s);
        PhoneState.Player me = PhoneState.get(s).of(p.getUUID());
        me.open = new java.util.HashMap<>();
        me.used.clear();
        String[] said = {"hello", "hi momo", "ok", "im lost", "its dark here", "i heard something", "why", "stop", "what was that", "im going left", "goodnight", "i saw you", "you scare me", "haha", "no"};
        Random r = new Random(5);
        int lines = 0;
        for (int i = 0; i < 400; i++) {
            String t = said[r.nextInt(said.length)], l = say(p, me, t);
            if (l == null) l = PhoneSlots.line(p, me, new String[]{"hallway", "watchful", "curious", "ignored", "very_rare_very_strange"}[r.nextInt(5)], PhoneSlots.mix(), false, false);
            if (l == null) continue;
            lines++;
            me.askedAt = 0;
            for (Topics.Hit h : Topics.find(l, false)) check(!h.topic().pop() || h.topic().category().isEmpty(), "she brought up " + h.topic().name() + " by herself: " + l);
        }
        System.out.println("[texting] " + lines + " answers without one bit of pop culture");
        check(lines > 200, "only " + lines + " answers");
    }

    // ---------------------------------------------------------------- the phone's screens (by reflection)

    private static Object call(Object on, String n, Object... a) {
        try {
            for (Class<?> k = on.getClass(); k != null; k = k.getSuperclass())
                for (var m : k.getDeclaredMethods()) if (m.getName().equals(n) && m.getParameterCount() == a.length) { m.setAccessible(true); return m.invoke(on, a); }
            throw new NoSuchMethodException(n);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static Object get(Object on, String n) {
        for (Class<?> k = on.getClass(); k != null; k = k.getSuperclass())
            for (var f : k.getDeclaredFields()) if (f.getName().equals(n)) {
                f.setAccessible(true);
                try { return f.get(on); } catch (Exception e) { throw new RuntimeException(e); }
            }
        throw new RuntimeException(n);
    }

    private static void openInbox(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            try {
                mc.gui.setScreen((net.minecraft.client.gui.screens.Screen) Class.forName("com.nathan.mobilenetworks.client.MessagesScreen").getConstructor(net.minecraft.client.gui.screens.Screen.class).newInstance((Object) null));
            } catch (Exception e) { throw new RuntimeException(e); }
        });
    }

    private static void openHers(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            Object hers = ((List<?>) get(mc.gui.screen(), "chats")).stream().filter(x -> "momo".equals(call(x, "name"))).findFirst().orElseThrow();
            call(mc.gui.screen(), "open", hers);
        });
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(5);
        ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("screenshots/pr")));
    }
}
