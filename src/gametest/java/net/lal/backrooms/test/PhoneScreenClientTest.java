package net.lal.backrooms.test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.momo.phone.PhoneState;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * The phone as a player uses it (with -PwithPhone; otherwise passes at once): in Level 0 with a phone, /momo text, then Messages on the phone's own screen:
 * her chat is there, opens, and can be answered; the answer reaches her.
 */
public class PhoneScreenClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static Field field(Class<?> c, String n) throws Exception {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            for (Field f : k.getDeclaredFields()) if (f.getName().equals(n)) { f.setAccessible(true); return f; }
        throw new NoSuchFieldException(n);
    }

    private static Object call(Object on, String n, Object... a) {
        try {
            for (Class<?> k = on instanceof Class<?> c ? c : on.getClass(); k != null; k = k.getSuperclass())
                for (Method m : k.getDeclaredMethods()) if (m.getName().equals(n) && m.getParameterCount() == a.length) { m.setAccessible(true); return m.invoke(on instanceof Class<?> ? null : on, a); }
            throw new NoSuchMethodException(n);
        } catch (InvocationTargetException e) {
            throw new RuntimeException(e.getCause());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Object get(Object on, String n) {
        try { return field(on.getClass(), n).get(on); } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(10);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (!FabricLoader.getInstance().isModLoaded("mobilenetworks")) return;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("give @p mobilenetworks:mobile_phone");
            server.computeOnServer(s -> {
                var L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 25);
                BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
                return 0;
            });
            ctx.waitTicks(100);
            ctx.runOnClient(mc -> { try { call(Class.forName("com.nathan.mobilenetworks.client.GramClient"), "probe"); } catch (ClassNotFoundException e) { throw new RuntimeException(e); } });
            boolean known = false, online = false;                                                          // (what the Gram and Maps apps do when they open: now the phone knows its signal; what it heard is only good for 3.5 seconds)
            for (int t = 0; t < 60 && !online; t++) {
                ctx.waitTicks(2);
                known |= ctx.computeOnClient(mc -> { try { return field(Class.forName("com.nathan.mobilenetworks.client.GramClient"), "signalKnown").getBoolean(null); } catch (Exception e) { throw new RuntimeException(e); } });
                online = ctx.computeOnClient(mc -> { try { return (Boolean) call(Class.forName("com.nathan.mobilenetworks.client.GramClient"), "online"); } catch (ClassNotFoundException e) { throw new RuntimeException(e); } });
            }
            check(known, "the phone never heard about its signal: the test proves nothing");
            System.out.println("[phoneui] the phone has signal in Level 0: " + online);
            check(online, "the phone has no signal in Level 0: Messages would hide the box to answer her in");   // (5.25.0 always has some)
            String name = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getGameProfile().name());
            server.runCommand("momo text " + name + " hallway");                                   // the command a player types
            ctx.waitTicks(40);
            shot(ctx, "phone_1_notice");
            ctx.getInput().pressKey(o -> o.keyUse);                                                // the phone in hand
            ctx.waitTicks(20);
            String first = ctx.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName());
            System.out.println("[phoneui] right click opens " + first);
            check(first.equals("PhoneScreen"), "the phone did not open: " + first);
            shot(ctx, "phone_2_phone");
            ctx.runOnClient(mc -> {
                try {
                    var c = Class.forName("com.nathan.mobilenetworks.client.MessagesScreen").getConstructor(Screen.class);
                    mc.gui.setScreen((Screen) c.newInstance(mc.gui.screen()));
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            ctx.waitTicks(80);
            shot(ctx, "phone_3_inbox");
            List<?> chats = ctx.computeOnClient(mc -> (List<?>) get(mc.gui.screen(), "chats"));
            System.out.println("[phoneui] inbox " + chats);
            Object hers = chats.stream().filter(x -> "momo".equals(call(x, "name"))).findFirst().orElse(null);
            check(hers != null, "momo is not in the phone's inbox");
            ctx.runOnClient(mc -> call(mc.gui.screen(), "open", hers));
            ctx.waitTicks(80);
            shot(ctx, "phone_4_thread");
            int n = ctx.computeOnClient(mc -> ((List<?>) get(mc.gui.screen(), "messages")).size());
            System.out.println("[phoneui] messages in her chat: " + n);
            check(n >= 1, "her chat opens empty");
            check(ctx.computeOnClient(mc -> (Boolean) call(mc.gui.screen(), "canReply")), "no box to answer her in");
            net.lal.backrooms.momo.config.MomoConfig.get().phone.replyDelayScale = .05;                    // (a patient or detached Momo takes two to ten minutes over it)
            ctx.runOnClient(mc -> {
                Screen s = mc.gui.screen();
                try { field(s.getClass(), "draft").set(s, "who are you"); } catch (Exception e) { throw new RuntimeException(e); }
                call(s, "send");
            });
            ctx.waitTicks(80);
            shot(ctx, "phone_5_answered");
            int after = ctx.computeOnClient(mc -> ((List<?>) get(mc.gui.screen(), "messages")).size());
            String err = ctx.computeOnClient(mc -> String.valueOf(get(mc.gui.screen(), "error")));
            System.out.println("[phoneui] after answering: " + after + " messages, error '" + err + "'");
            check(after > n, "the answer was not sent: '" + err + "'");
            int mine = n + 1; // our answer is one message; hers may already be there, she can be quick
            for (int t = 0; t < 60 && ctx.computeOnClient(mc -> ((List<?>) get(mc.gui.screen(), "messages")).size()) <= mine; t++) ctx.waitTicks(40);
            int last = ctx.computeOnClient(mc -> ((List<?>) get(mc.gui.screen(), "messages")).size());
            shot(ctx, "phone_6_her_answer");
            System.out.println("[phoneui] at the end " + last + " messages; she wrote back: " + (last > mine));
            check(last > mine, "she did not write back on the phone");
        }
    }
}
