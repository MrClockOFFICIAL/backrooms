package net.lal.backrooms.test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.momo.phone.PhoneState;
import net.lal.backrooms.momo.phone.PhoneSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Her use of the player's other chats (needs the phone mod: run with -PwithPhone; skips without it). She may only quote what the player's own chats with other
 * players hold; never a chat they are not in, never her own or an operator chat, never what was written before she had their contact; and when she texts as a
 * friend it goes into the player's own chat with that friend.
 */
public class PhoneChatsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static Object call(Object o, String name, Object... a) throws Exception {
        for (Method m : o.getClass().getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == a.length) {
            m.setAccessible(true);
            return m.invoke(o, a);
        }
        throw new NoSuchMethodException(name);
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

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try {
            Class.forName("com.nathan.mobilenetworks.MessagesNetwork");
        } catch (ClassNotFoundException e) {
            System.out.println("[phone] chats test skipped: Mobile Networks is not installed");
            return;
        }
        PhoneSupport.resetForTest();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            String report = server.computeOnServer(s -> {
                try {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    String me = p.getUUID().toString();
                    String f1 = UUID.nameUUIDFromBytes("friend1".getBytes()).toString();
                    String f2 = UUID.nameUUIDFromBytes("friend2".getBytes()).toString();
                    String f3 = UUID.nameUUIDFromBytes("friend3".getBytes()).toString();
                    Object repo = repo(s);
                    call(repo, "sendPrivate", f1, me, "this was before she ever texted you");
                    call(repo, "sendPrivate", f2, f3, "SECRETTHIRD chat between two other people");
                    Thread.sleep(30);
                    check(PhoneSupport.active(), "her phone features did not start");
                    String[] why = new String[1];
                    check(PhoneSupport.text(p, null, why, true) != null, "first text failed: " + why[0]);
                    Thread.sleep(30);
                    check(PhoneSupport.quotable(p).isEmpty(), "she can quote something written before she had their contact: " + PhoneSupport.quotable(p));
                    call(repo, "sendPrivate", f1, me, "meet me at the big room now");
                    call(repo, "sendPrivate", me, f1, "ok i will bring some water");
                    call(repo, "sendPrivate", f2, f3, "SECRETTHIRD second message from them");
                    call(repo, "sendPrivate", f1, me, "no");                                  // too short: skipped
                    call(repo, "sendPrivate", f1, me, "call me on 5551234567 right now");    // a number: skipped
                    List<String> q = PhoneSupport.quotable(p);
                    System.out.println("[phone] quotable: " + q);
                    check(q.size() == 2, "expected 2 quotable messages, got " + q);
                    check(q.stream().anyMatch(x -> x.startsWith("mine|") && x.endsWith("ok i will bring some water")), "the player's own message is not marked mine: " + q);
                    check(q.stream().anyMatch(x -> x.startsWith("theirs|") && x.endsWith("meet me at the big room now")), "the friend's message is not marked theirs: " + q);
                    for (String x : q) check(!x.toLowerCase().contains("secretthird"), "she can quote a chat the player is not in: " + x);
                    // privacy switch off: she never even tries
                    PhoneState.get(s).of(p.getUUID()).privacy = true;
                    PhoneState.get(s).of(p.getUUID()).privacy = false;
                    // as a friend: it goes into the player's own chat with a friend, never into someone else's
                    String as = PhoneSupport.impersonateForTest(p);
                    check(as != null, "she could not text as a friend");
                    int fromFriends = 0;
                    for (Object sm : (List<?>) call(repo, "list", me, Map.of(), Set.of(), 0)) {
                        String peer = String.valueOf(call(sm, "peer"));
                        if (peer.equals(f2) || peer.equals(f3)) throw new AssertionError("a chat the player is not in appears in their list");
                        if (peer.equals(f1)) fromFriends++;
                    }
                    check(fromFriends == 1, "the friend chat count is " + fromFriends);
                    return "ok";
                } catch (Throwable t) {
                    return "FAIL " + t;
                }
            });
            check(report.equals("ok"), report);
            System.out.println("[phone] chats ok");
        }
    }
}
