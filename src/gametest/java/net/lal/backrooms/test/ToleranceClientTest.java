package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.client.ToleranceHud;
import net.lal.backrooms.nirvana.NirvanaEffects;
import net.lal.backrooms.nirvana.NirvanaItems;
import net.lal.backrooms.nirvana.Tolerance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Tolerance goes up with each hit, shortens the Peace, is synced, shows as a bar only with weed in the hotbar, and wears off. */
public class ToleranceClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runCommand("gamemode survival @p");
            ctx.waitTicks(10);
            check(!ctx.computeOnClient(c -> ToleranceHud.visible()), "the bar shows with an empty hotbar");
            String r = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                p.getInventory().clearContent();
                p.removeAllEffects();
                Tolerance.set(p, 0);
                ItemStack j = new ItemStack(NirvanaItems.JOINT);
                j.getItem().finishUsingItem(j, p.level(), p);
                int first = p.getEffect(NirvanaEffects.PEACE).getDuration();
                float after1 = Tolerance.get(p);
                p.removeAllEffects();
                Tolerance.set(p, 1f);
                ItemStack j2 = new ItemStack(NirvanaItems.JOINT);
                j2.getItem().finishUsingItem(j2, p.level(), p);
                int last = p.getEffect(NirvanaEffects.PEACE).getDuration();
                p.removeAllEffects();
                Tolerance.set(p, 0.5f);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NirvanaItems.WEED));
                return first + " " + after1 + " " + last;
            });
            System.out.println("[tolerance] " + r);
            String[] a = r.split(" ");
            check(Math.abs(Float.parseFloat(a[1]) - 0.07f) < 0.001f, "one hit should add 7%: " + r);
            check(Integer.parseInt(a[2]) < Integer.parseInt(a[0]) * 0.55, "full tolerance should halve the Peace: " + r);
            ctx.waitTicks(200);
            check(ctx.computeOnClient(c -> ToleranceHud.visible()), "no bar with weed in the hotbar");
            check(Math.abs(ctx.computeOnClient(c -> ToleranceHud.shown()) - 0.5f) < 0.05f, "the bar does not show the synced tolerance");
            ctx.takeScreenshot(TestScreenshotOptions.of("tolerance_bar").withDestinationDir(Path.of("/tmp/claude-0/weed")));
            float t0 = server.computeOnServer(s -> Tolerance.get(s.getPlayerList().getPlayers().get(0)));
            ctx.waitTicks(20 * 61);
            float t1 = server.computeOnServer(s -> Tolerance.get(s.getPlayerList().getPlayers().get(0)));
            check(t1 < t0 - 0.03f, "tolerance did not wear off: " + t0 + " -> " + t1);
        }
    }
}
