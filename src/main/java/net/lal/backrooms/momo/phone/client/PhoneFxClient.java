package net.lal.backrooms.momo.phone.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.momo.phone.PhoneFx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** The client's half of {@link PhoneFx}: the held phone shaking, "momo is typing..." in the phone's Messages, and no ringtone while it is on silent. Only set up when the phone mod is installed. */
public final class PhoneFxClient {
    private PhoneFxClient() {}

    private static int shake, shakeO;
    private static boolean typing;
    /** When the typing line should be gone (it lingers for a moment after her chat is opened, then stops). */
    private static long typingUntil;
    private static long toldOpen;
    public static boolean silent;
    /** Whether the call ringing now is hers. */
    public static boolean herCall;
    /** Test hook: how many frames showed her typing. */
    public static int typingShown;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(PhoneFx.TYPE, (p, ctx) -> {
            switch (p.what()) {
                case "vibrate" -> shake = shakeO = p.value();
                case "typing" -> {
                    if (typing && p.value() == 0) typingUntil = System.currentTimeMillis() + 900;
                    typing = p.value() != 0;
                }
                case "silent" -> silent = p.value() != 0;
                case "call" -> herCall = p.value() != 0;
                default -> { }
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { shakeO = shake; if (shake > 0) shake--; });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { shake = shakeO = 0; typing = silent = herCall = false; typingUntil = 0; });
    }

    /** {yaw, pitch} for the camera while the phone vibrates in your hand. */
    public static float[] offset(float partialTick) {
        if (shake <= 0 && shakeO <= 0 || Minecraft.getInstance().player == null) return new float[]{0, 0};
        float t = (Minecraft.getInstance().player.tickCount + partialTick) * 5.3f, a = Math.min(1, Mth.lerp(partialTick, shakeO, shake) / 6f) * 0.35f;
        return new float[]{Mth.sin(t) * a, Mth.sin(t * 1.7f + 1) * a * 0.6f};
    }

    public static boolean showsTyping() {
        return typing || System.currentTimeMillis() < typingUntil;
    }

    // ---------------------------------------------------------------- drawing in the phone's own Messages screen (all by reflection)

    private static Method text, sx, sw, top, bottom, name;
    private static Field chat;

    private static Method find(Class<?> c, String n, int k) throws NoSuchMethodException {
        for (Class<?> x = c; x != null; x = x.getSuperclass()) for (Method m : x.getDeclaredMethods()) if (m.getName().equals(n) && m.getParameterCount() == k) { m.setAccessible(true); return m; }
        throw new NoSuchMethodException(n);
    }

    /** From the mixin, after the phone has drawn a chat: lets the server know hers is open, and draws the status line under what was said, if this is her chat and she is typing. */
    public static void drawThread(Object screen, Object g) {
        try {
            if (chat == null) {
                sx = find(screen.getClass(), "sx", 0); sw = find(screen.getClass(), "sw", 0); top = find(screen.getClass(), "top", 0);
                bottom = find(screen.getClass(), "conversationBottom", 0);
                chat = screen.getClass().getDeclaredField("chat");
                chat.setAccessible(true);
                text = find(screen.getClass(), "text", 6);
            }
            Object c = chat.get(screen);
            if (c == null) return;
            if (name == null) name = c.getClass().getMethod("name");
            if (!"momo".equals(name.invoke(c))) return;
            long now = System.currentTimeMillis();
            if (now - toldOpen > 2000 || now < toldOpen) {                                      // with no signal the phone reads the chat from its own copy, and the server never hears that it is open
                toldOpen = now;
                if (ClientPlayNetworking.canSend(PhoneFx.TYPE)) ClientPlayNetworking.send(new PhoneFx("open", 1));
            }
            if (!showsTyping()) return;
            text.invoke(screen, g, dots(), (int) sx.invoke(screen) + 10, (int) bottom.invoke(screen) - 10, (int) sw.invoke(screen) - 20, 0xFF717B84);
            typingShown++;
        } catch (Throwable t) {
            typing = false;                                                                   // it doesn't fit this version of the phone: just don't draw it
            typingUntil = 0;
        }
    }

    /** The same in the list of chats: her row says she is typing. */
    public static void drawRow(Object screen, Object g, Object summary, int y) {
        if (!showsTyping()) return;
        try {
            if (name == null) name = summary.getClass().getMethod("name");
            if (!"momo".equals(name.invoke(summary))) return;
            if (text == null) text = find(screen.getClass(), "text", 6);
            if (sx == null) { sx = find(screen.getClass(), "sx", 0); sw = find(screen.getClass(), "sw", 0); }
            text.invoke(screen, g, "is typing" + dots().substring(14), (int) sx.invoke(screen) + 78, y + 6, (int) sw.invoke(screen) - 92, 0xFF2F80ED);
            typingShown++;
        } catch (Throwable t) {
            typing = false;
            typingUntil = 0;
        }
    }

    private static String dots() {
        return "momo is typing" + ".".repeat(1 + (int) (System.currentTimeMillis() / 400 % 3));
    }
}
