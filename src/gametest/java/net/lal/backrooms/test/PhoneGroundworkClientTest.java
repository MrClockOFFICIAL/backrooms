package net.lal.backrooms.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.momo.phone.PhoneBridge;
import net.lal.backrooms.momo.phone.PhoneRules;
import net.lal.backrooms.momo.phone.PhoneState;
import net.lal.backrooms.momo.phone.PhoneSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Momo's phone, groundwork. Without Mobile Networks (a normal run): her phone features report as off and say why, and nothing breaks. With it (run with -PwithPhone):
 * she is not in a new player's Messages; she can only make first contact in the backrooms; her contact then appears with her name and picture and the phone buzzes
 * (unread 1); the player's answer is stored and read back; in the overworld, answers to her are refused as not delivered until an RDD has opened in the world, and
 * then go through; and the three mixins into the phone mod applied.
 */
public class PhoneGroundworkClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    /** Her line bank: loads, has the brief's counts, mixes kinds, never repeats until a section runs out, and obeys switches and conditions. */
    private static void lineBank() {
        net.lal.backrooms.momo.phone.LineBank b = net.lal.backrooms.momo.phone.LineBank.get();
        check(b.size() == 603, "line bank has " + b.size() + " sections, expected 603");
        check(b.section("first_contact") != null, "no first_contact section");
        java.util.Random rng = new java.util.Random(1);
        java.util.Set<String> seen = new java.util.HashSet<>();
        java.util.Map<Character, Integer> n = new java.util.HashMap<>();
        java.util.Set<String> got = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) {
            var l = b.pick("first_contact", net.lal.backrooms.momo.phone.LineBank.Mix.DEFAULT, rng, seen, null, x -> true);
            check(l != null, "no first-contact line");
            check(got.add(l.text()), "repeated before the section ran out: " + l.text());
            n.merge(l.kind(), 1, Integer::sum);
        }
        check(n.size() >= 2, "kinds not mixed: " + n);
        check(b.pick("when_you_swear_at_her", net.lal.backrooms.momo.phone.LineBank.Mix.DEFAULT, rng, new java.util.HashSet<>(), l -> true, x -> false) == null, "swearing switch ignored");
        var sw = b.pick("when_you_swear_at_her", net.lal.backrooms.momo.phone.LineBank.Mix.DEFAULT, rng, new java.util.HashSet<>(), l -> true, x -> true);
        check(sw != null, "swearing section empty with the switch on");
        check(net.lal.backrooms.momo.phone.ReplyLogic.read("Im in the POOLROOMS!!").place() == net.lal.backrooms.momo.phone.ReplyLogic.Place.POOLS, "place not read");
        check("begging".equals(net.lal.backrooms.momo.phone.ReplyLogic.read("sorry").section()), "begging not read");
        check("when_you_swear_at_her".equals(net.lal.backrooms.momo.phone.ReplyLogic.read("fuck you").section()), "swearing not read");
        check("who_are_you".equals(net.lal.backrooms.momo.phone.ReplyLogic.read("who are you?").section()), "who are you not read");
        check("her_den".equals(net.lal.backrooms.momo.phone.ReplyLogic.read("i took from your den").section()), "den not read");
        check(net.lal.backrooms.momo.phone.ReplyLogic.read("garden hidden").section() == null, "'den' matched inside a word");
        check("hello there".equals(net.lal.backrooms.momo.phone.ReplyLogic.clean("  Hello,  THERE!! ")), "clean");
        var cond = b.pick("when_you_swear_at_her", net.lal.backrooms.momo.phone.LineBank.Mix.DEFAULT, new java.util.Random(2), new java.util.HashSet<>(), null, x -> true);
        check(cond == null || cond.condition().isEmpty(), "a conditional line was used with no fact allowing it");
    }

    private static Object repo(MinecraftServer s) throws Exception {
        Method service = null, db = null;
        for (Method m : Class.forName("com.nathan.mobilenetworks.MessagesNetwork").getDeclaredMethods()) if (m.getName().equals("service") && m.getParameterCount() == 1) service = m;
        service.setAccessible(true);
        Object svc = service.invoke(null, s);
        for (Method m : svc.getClass().getDeclaredMethods()) if (m.getName().equals("db") && m.getParameterCount() == 0) db = m;
        db.setAccessible(true);
        return db.invoke(svc);
    }

    private static Object call(Object o, String name, Object... a) throws Exception {
        for (Method m : o.getClass().getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == a.length) {
            m.setAccessible(true);
            return m.invoke(o, a);
        }
        throw new NoSuchMethodException(name);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        lineBank();
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            PhoneState.forgetCached();
            PhoneSupport.resetForTest();
            if (!PhoneSupport.installed()) {
                String[] why = new String[1];
                check(!PhoneSupport.active(), "her phone features are on without Mobile Networks");
                String sent = server.computeOnServer(s -> PhoneSupport.text(s.getPlayerList().getPlayers().getFirst(), null, why, true));
                check(sent == null && why[0] != null && why[0].contains("not installed"), "no clean refusal without Mobile Networks: " + sent + " / " + why[0]);
                System.out.println("[phone] without Mobile Networks: off, and says so");
                return;
            }
            String report = server.computeOnServer(s -> {
                try {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    String me = p.getUUID().toString();
                    check(PhoneSupport.active(), "her phone features did not start: see the log");
                    Object repo = repo(s);
                    for (String c : new String[]{"com.nathan.mobilenetworks.MessagesNetwork", "com.nathan.mobilenetworks.MobileNetworkData$MessageQuota", "com.nathan.mobilenetworks.messages.MessageRepository"})
                        Class.forName(c);                                                      // (a mixin applies when its target loads)
                    check(PhoneBridge.mixinsSeen >= 3, "the phone mixins applied: " + PhoneBridge.mixinsSeen);
                    check(((List<?>) call(repo, "list", me, Map.of(), Set.of(), 0)).isEmpty(), "she is in a new player's Messages");
                    String[] why = new String[1];
                    check(!PhoneRules.inBackrooms(p), "the test player starts in the backrooms");
                    check(PhoneSupport.text(p, null, why, false) == null, "she made first contact in the overworld");
                    check(((List<?>) call(repo, "list", me, Map.of(), Set.of(), 0)).isEmpty(), "a refused first text still added her");
                    // into the backrooms: first contact is allowed
                    var level0 = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                    p.teleportTo(level0, 8.5, 80, 8.5, Set.of(), 0f, 0f, false);
                    check(PhoneRules.inBackrooms(p), "the test player did not reach the backrooms");
                    String sent = PhoneSupport.text(p, null, why, false);
                    check(sent != null, "first contact in the backrooms failed: " + why[0]);
                    List<?> chats = (List<?>) call(repo, "list", me, Map.of(), Set.of(), 0);
                    check(chats.size() == 1, "her chat is not there after her first text");
                    Object sum = chats.getFirst();
                    check("momo".equals(call(sum, "name")), "her name is " + call(sum, "name"));
                    check(!String.valueOf(call(sum, "photo")).isEmpty(), "she has no picture");
                    check(Integer.valueOf(2).equals(call(sum, "unread")), "her text is not unread (her line, then her number): " + call(sum, "unread"));
                    check(Boolean.TRUE.equals(call(sum, "respondible")), "the player cannot answer her");
                    String chat = (String) call(sum, "id");
                    // a second player-side check: the answer is stored in the backrooms, and read back by the poll
                    call(repo, "reply", me, chat, "who are you");
                    // out to the overworld: before any RDD, an answer is not delivered
                    p.teleportTo(s.overworld(), 8.5, 80, 8.5, Set.of(), 0f, 0f, false);
                    check(!PhoneRules.canText(s, p), "she can be texted in the overworld before any RDD");
                    String refused = "";
                    try {
                        call(repo, "reply", me, chat, "are you there");
                    } catch (InvocationTargetException e) {
                        refused = String.valueOf(e.getCause().getMessage());
                    }
                    check(refused.equals("Not delivered"), "an answer in the overworld before any RDD: '" + refused + "'");
                    check(PhoneSupport.text(p, null, why, false) == null, "she texted in the overworld before any RDD");
                    PhoneRules.rddOpened(s);
                    check(PhoneRules.canText(s, p), "she cannot be texted in the overworld after an RDD");
                    call(repo, "reply", me, chat, "are you there");
                    return "ok";
                } catch (Throwable t) {
                    Throwable c = t instanceof InvocationTargetException && t.getCause() != null ? t.getCause() : t;
                    return "FAIL " + c;
                }
            });
            check(report.equals("ok"), report);
            ctx.waitTicks(60);                                                    // the poll reads her chat once a second
            int received = server.computeOnServer(s -> PhoneState.get(s).of(s.getPlayerList().getPlayers().getFirst().getUUID()).received);
            check(received >= 2, "her poll read " + received + " of the player's answers, expected 2");
            // her replies: with no delay, one text gets one reply; lies about where the player is are counted
            int before = server.computeOnServer(s -> PhoneState.get(s).of(s.getPlayerList().getPlayers().getFirst().getUUID()).sent);
            server.runOnServer(s -> {
                var c = net.lal.backrooms.momo.config.MomoConfig.get().phone;
                c.replyDelayScale = 0;
                c.corruption = false;
                c.floods = false;
                c.overworldReplyChance = 1;
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                try {
                    String chat = PhoneState.get(s).of(p.getUUID()).chat;
                    Object repo = repo(s);
                    call(repo, "reply", p.getUUID().toString(), chat, "who are you");
                } catch (Exception e) { throw new AssertionError(e); }
            });
            ctx.waitTicks(80);
            int after = server.computeOnServer(s -> PhoneState.get(s).of(s.getPlayerList().getPlayers().getFirst().getUUID()).sent);
            check(after > before, "she did not answer 'who are you' (sent " + before + " -> " + after + ")");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                try {
                    String chat = PhoneState.get(s).of(p.getUUID()).chat;
                    Object repo = repo(s);
                    for (int i = 0; i < 3; i++) call(repo, "reply", p.getUUID().toString(), chat, "im in the poolrooms " + i);
                } catch (Exception e) { throw new AssertionError(e); }
            });
            ctx.waitTicks(80);
            int lies = server.computeOnServer(s -> PhoneState.get(s).of(s.getPlayerList().getPlayers().getFirst().getUUID()).lies);
            check(lies == 3, "lies counted: " + lies + ", expected 3 (the player is in the overworld)");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                try {
                    call(repo(s), "reply", p.getUUID().toString(), PhoneState.get(s).of(p.getUUID()).chat, "go left");
                } catch (Exception e) { throw new AssertionError(e); }
            });
            ctx.waitTicks(80);
            double away = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                var at = PhoneSupport.lastRedirect();
                return at == null ? -1 : Math.hypot(at.x - p.getX(), at.z - p.getZ());
            });
            check(Math.abs(away - 24) < 1.5, "'go left' sent her " + away + " blocks away, expected 24");
            System.out.println("[phone] groundwork ok: contact, first text, replies read (" + received + "), overworld rules");
        }
    }
}
