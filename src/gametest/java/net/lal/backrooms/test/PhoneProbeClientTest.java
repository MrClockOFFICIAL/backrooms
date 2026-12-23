package net.lal.backrooms.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Exploration of Mobile Networks (only when it is loaded, run with -PwithPhone; otherwise passes at once): reaches the message repository by reflection, makes a "momo"
 * profile with the avatar, sends an operator chat that takes replies, reads it back and replies to it. Prints what it finds ([phone] lines).
 */
public class PhoneProbeClientTest implements FabricClientGameTest {
    private static Method find(Class<?> c, String name, int n) {
        for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == n) {
            m.setAccessible(true);
            return m;
        }
        throw new IllegalStateException("no method " + name + "/" + n + " in " + c.getName());
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (!FabricLoader.getInstance().isModLoaded("mobilenetworks")) {
            System.out.println("[phone] Mobile Networks is not loaded: nothing to probe");
            return;
        }
        System.out.println("[phone] version " + FabricLoader.getInstance().getModContainer("mobilenetworks").get().getMetadata().getVersion());
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            sp.getServer().runOnServer(s -> {
                try {
                    Class<?> mn = Class.forName("com.nathan.mobilenetworks.MessagesNetwork");
                    Object service = find(mn, "service", 1).invoke(null, s);
                    Object repo = find(service.getClass(), "db", 0).invoke(service);
                    System.out.println("[phone] repository " + repo.getClass().getName());
                    String player = s.getPlayerList().getPlayers().getFirst().getUUID().toString();
                    String server = java.util.UUID.nameUUIDFromBytes("backrooms-momo".getBytes()).toString();
                    byte[] jpg = Files.readAllBytes(Path.of("/home/user/backrooms/src/main/resources/assets/backrooms/momo_phone/avatar.jpg"));
                    Object token = find(repo.getClass(), "stage", 2).invoke(repo, player, jpg);
                    System.out.println("[phone] staged photo token " + token);
                    Object profile = find(repo.getClass(), "createProfile", 6).invoke(repo, server, player, "momo", token, false, 64);
                    System.out.println("[phone] profile " + profile);
                    String pid = (String) profile.getClass().getMethod("id").invoke(profile);
                    Object chat = find(repo.getClass(), "sendOperator", 5).invoke(repo, server, pid, player, "hi", true);
                    System.out.println("[phone] chat " + chat);
                    String cid = (String) chat.getClass().getMethod("id").invoke(chat);
                    Object list = find(repo.getClass(), "list", 4).invoke(repo, player, Map.of(), Set.of(), 0);
                    System.out.println("[phone] list(0) " + list);
                    System.out.println("[phone] unread after her text " + find(repo.getClass(), "unread", 1).invoke(repo, player));
                    find(repo.getClass(), "sendOperator", 5).invoke(repo, server, pid, player, "second", true);
                    System.out.println("[phone] unread after two " + find(repo.getClass(), "unread", 1).invoke(repo, player));
                    Object rep = find(repo.getClass(), "reply", 3).invoke(repo, player, cid, "who are you");
                    System.out.println("[phone] reply result " + rep);
                    Object page = find(repo.getClass(), "page", 6).invoke(repo, player, cid, 0, false, Map.of(), Set.of());
                    System.out.println("[phone] page " + page);
                    System.out.println("[phone] list after reply " + find(repo.getClass(), "list", 4).invoke(repo, player, Map.of(), Set.of(), 0));
                    Object unread = find(repo.getClass(), "unread", 1).invoke(repo, player);
                    System.out.println("[phone] unread " + unread);
                } catch (Throwable t) {
                    Throwable c = t.getCause() != null ? t.getCause() : t;
                    System.out.println("[phone] PROBE FAILED: " + c);
                    c.printStackTrace(System.out);
                }
            });
        }
    }
}
