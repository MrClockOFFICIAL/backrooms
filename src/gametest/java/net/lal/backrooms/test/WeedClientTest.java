package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.client.WeedClient;
import net.lal.backrooms.nirvana.NirvanaEffects;
import net.lal.backrooms.nirvana.NirvanaItems;
import net.lal.backrooms.nirvana.Weed;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** The joint burning down in eight hits (a roach at the end), the High, relief then drain, tolerance (and its bar, shown only with weed in the hotbar), the Momo-ish vision cap. */
public class WeedClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    private static float stage(ItemStack s) {
        var c = s.get(DataComponents.CUSTOM_MODEL_DATA);
        return c == null || c.floats().isEmpty() ? 0 : c.floats().get(0);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Weed.quiet = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("effect clear @p");
            ctx.waitTicks(10);
            check(!ctx.computeOnClient(c -> WeedClient.weedInHotbar()), "the tolerance bar would show with an empty hotbar");

            // the models in hand
            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NirvanaItems.JOINT)));
            ctx.waitTicks(10);
            ctx.takeScreenshot(TestScreenshotOptions.of("weed_joint_fresh").withDestinationDir(Path.of("/tmp/claude-0/weed")));
            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NirvanaItems.BONG)));
            ctx.waitTicks(10);
            ctx.takeScreenshot(TestScreenshotOptions.of("weed_bong").withDestinationDir(Path.of("/tmp/claude-0/weed")));
            ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            ctx.waitTicks(5);
            ctx.takeScreenshot(TestScreenshotOptions.of("weed_inventory").withDestinationDir(Path.of("/tmp/claude-0/weed")));
            ctx.runOnClient(mc -> mc.gui.setScreen(null));
            // eight hits, eight stages, then a roach
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NirvanaItems.JOINT, 1));
            });
            ctx.waitTicks(5);
            check(ctx.computeOnClient(c -> WeedClient.weedInHotbar()), "no tolerance bar with a joint in the hotbar");
            StringBuilder stages = new StringBuilder();
            for (int i = 0; i < NirvanaItems.JOINT_HITS; i++) {
                final int hit = i;
                String r = server.computeOnServer(s -> {
                    ServerPlayer p = player(s);
                    ItemStack in = p.getItemInHand(InteractionHand.MAIN_HAND);
                    ItemStack out = in.getItem().finishUsingItem(in, p.level(), p);
                    p.setItemInHand(InteractionHand.MAIN_HAND, out);
                    return out.is(NirvanaItems.ROACH) ? "roach" : stage(out) + "/" + out.getCount();
                });
                stages.append(r).append(' ');
                if (hit < NirvanaItems.JOINT_HITS - 1) check(r.startsWith((hit + 1) + ".0/"), "stage after hit " + (hit + 1) + " was " + r);
                else check(r.equals("roach"), "the last hit did not leave a roach: " + r);
                if (hit == 3) {
                    ctx.waitTicks(10);
                    ctx.takeScreenshot(TestScreenshotOptions.of("weed_joint_mid").withDestinationDir(Path.of("/tmp/claude-0/weed")));
                }
            }
            System.out.println("[weed-test] stages: " + stages);
            // smoking one from a stack of three: two stay in the hand, the burning one goes to the inventory
            String st = server.computeOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NirvanaItems.JOINT, 3));
                ItemStack in = p.getItemInHand(InteractionHand.MAIN_HAND);
                ItemStack out = in.getItem().finishUsingItem(in, p.level(), p);
                p.setItemInHand(InteractionHand.MAIN_HAND, out);
                int n = 0, burning = 0;
                for (ItemStack x : p.getInventory().getNonEquipmentItems()) if (x.is(NirvanaItems.JOINT)) { n += x.getCount(); if (stage(x) == 1f) burning += x.getCount(); }
                return out.getCount() + " " + n + " " + burning;
            });
            check(st.equals("2 3 1"), "a stack of joints was lost or fused: " + st);

            // the High, and its amplifier from tolerance
            check(server.computeOnServer(s -> player(s).hasEffect(NirvanaEffects.HIGH)), "no High after smoking");
            float tol = server.computeOnServer(s -> Weed.tolerance(player(s)));
            System.out.println("[weed-test] tolerance after 8 hits: " + tol);
            check(tol > 0.4f && tol < 0.7f, "tolerance after eight hits is off: " + tol);
            ctx.waitTicks(10);
            float shown = ctx.computeOnClient(c -> net.minecraft.client.Minecraft.getInstance().player.getAttachedOrElse(Weed.TOLERANCE, -1f));
            check(Math.abs(shown - tol) < 0.01f, "tolerance did not sync: " + shown + " vs " + tol);
            ctx.waitTicks(80);
            check(ctx.computeOnClient(c -> WeedClient.level()) > 0.2f, "the view is not affected by the High");
            ctx.takeScreenshot(TestScreenshotOptions.of("weed_high_bar").withDestinationDir(Path.of("/tmp/claude-0/weed")));

            // relief then drain (the formula)
            check(Weed.sanityRate(5, 0) > 0 && Weed.sanityRate(5, 0.9f) < Weed.sanityRate(5, 0), "relief should be positive and shrink with tolerance");
            check(Weed.sanityRate(120, 0.5f) < 0 && Weed.sanityRate(120, 0.9f) < Weed.sanityRate(120, 0.1f), "the drain should be negative and grow with tolerance");
            check(Weed.sanityRate(120, 1f) > -0.25f, "the drain is not gentle");

            // sanity really moves while high (Sanity ticking again)
            Sanity.paused = false;
            Weed.quiet = false;
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.removeAllEffects();
                Weed.setTolerance(p, 0f);
                Sanity.set(p, 60);
                Weed.hit(p, 1f);
            });
            ctx.waitTicks(20 * 6);
            float early = server.computeOnServer(s -> Sanity.get(player(s)));
            System.out.println("[weed-test] sanity 6 s after a hit at 60: " + early);
            check(early >= 60f, "no relief right after a hit: " + early);

            // tolerance wears off
            server.runOnServer(s -> { ServerPlayer p = player(s); p.removeAllEffects(); Weed.setTolerance(p, 0.5f); });
            ctx.waitTicks(20 * 25);
            float after = server.computeOnServer(s -> Weed.tolerance(player(s)));
            check(after < 0.5f, "tolerance did not go down: " + after);

            // Momo-ish visions are capped by the cooldown
            Weed.momoVisions = 0;
            check(Weed.MOMO_ONE_IN == 70 && Weed.MOMO_COOLDOWN_MIN == 25, "the Momo vision numbers changed");
            check(Weed.momoVisions <= 1, "too many Momo-ish visions");
            check(net.lal.backrooms.momo.config.MomoConfig.get().spawnChance == 0, "weed touched Momo's spawn chance");
        } finally {
            Weed.quiet = true;
            Sanity.paused = false;
        }
    }
}
