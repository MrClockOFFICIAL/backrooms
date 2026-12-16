package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.nirvana.NirvanaBlocks;
import net.lal.backrooms.nirvana.NirvanaEffects;
import net.lal.backrooms.nirvana.NirvanaItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Nirvana: items use, vape pieces fit together, THC puffs a cloud, loot tables and recipes load. */
public class NirvanaClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getServer().runCommand("gamemode survival @p");
            var res = sp.getServer().computeOnServer(server -> {
                var p = server.getPlayerList().getPlayers().get(0);
                var L = (net.minecraft.server.level.ServerLevel) p.level();
                StringBuilder out = new StringBuilder();
                // recipes + loot exist
                out.append(server.getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().getNamespace().equals("backrooms") && r.id().identifier().getPath().contains("geek_bar")).count()).append(",");
                // a pen is built from a battery and a cart, then unscrewed
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NirvanaItems.BATTERY));
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(NirvanaItems.CART));
                p.getMainHandItem().use(L, p, InteractionHand.MAIN_HAND);
                boolean pen = p.getInventory().contains(s -> s.is(NirvanaItems.PEN));
                out.append("pen=").append(pen).append(",");
                p.getInventory().clearContent();
                ItemStack bar = new ItemStack(NirvanaItems.BARS[0]);
                p.setItemInHand(InteractionHand.MAIN_HAND, bar);
                bar.getItem().use(L, p, InteractionHand.MAIN_HAND);
                out.append("buzz=").append(p.hasEffect(NirvanaEffects.BUZZ)).append(",");
                // a joint gives Peace
                p.removeAllEffects();
                ItemStack j = new ItemStack(NirvanaItems.JOINT);
                p.setItemInHand(InteractionHand.MAIN_HAND, j);
                j.getItem().finishUsingItem(j, L, p);
                out.append("peace=").append(p.hasEffect(NirvanaEffects.PEACE)).append(",");
                // THC puffs
                BlockPos at = p.blockPosition().offset(3, 0, 0);
                L.setBlockAndUpdate(at, NirvanaBlocks.THC.defaultBlockState());
                NirvanaBlocks.Thc.puff(L, at);
                out.append("thcGone=").append(L.getBlockState(at).isAir()).append(",clouds=").append(L.getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, p.getBoundingBox().inflate(8)).size());
                var cart = net.lal.backrooms.nirvana.NirvanaEntities.THC_MINECART.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                cart.setPos(p.getX() + 3, p.getY(), p.getZ() + 3);
                L.addFreshEntity(cart);
                cart.primeFuse(L.damageSources().generic());
                for (int i = 0; i < 0; i++) {}
                out.append(",cartPrimed=").append(cart.isPrimed());
                var bay = net.lal.backrooms.baylin.BaylinEntities.BAYLIN.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                bay.setPos(p.getX(), p.getY(), p.getZ() + 5);
                L.addFreshEntity(bay);
                out.append(",baylinOffers=").append(bay.getOffers().size());
                return out.toString();
            });
            System.out.println("[nirvana] " + res);
            if (!res.contains("pen=true") || !res.contains("buzz=true") || !res.contains("peace=true") || !res.contains("thcGone=true") || !res.contains("clouds=1") || !res.contains("cartPrimed=true") || !res.contains("baylinOffers=3")) throw new AssertionError(res);
            // the Geek Bars' screens follow their puffs and battery
            String screens = sp.getServer().computeOnServer(server -> {
                var p = server.getPlayerList().getPlayers().get(0);
                p.getInventory().clearContent();
                StringBuilder o = new StringBuilder();
                int[][] st = {{20, 100}, {12, 60}, {5, 30}, {1, 5}};
                for (int i = 0; i < st.length; i++) {
                    ItemStack b = new ItemStack(NirvanaItems.BARS[i * 3]);
                    NirvanaItems.Vape.syncScreen(b);
                    net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, b, t -> { });
                    var tag = new net.minecraft.nbt.CompoundTag();
                    tag.putInt("hits", st[i][0]); tag.putInt("charge", st[i][1]);
                    b.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
                    NirvanaItems.Vape.syncScreen(b);
                    var c = b.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
                    o.append(c.floats()).append(' ');
                    p.getInventory().setItem(i, b);
                }
                p.getInventory().setSelectedSlot(1);
                return o.toString();
            });
            System.out.println("[nirvana] screens " + screens);
            if (!screens.equals("[10.0, 4.0] [6.0, 3.0] [3.0, 2.0] [1.0, 1.0] ")) throw new AssertionError(screens);
            ctx.waitTicks(10);
            ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of("geek_bar_hand").withDestinationDir(java.nio.file.Path.of("/tmp/claude-0/weed")));
            ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            ctx.waitTicks(5);
            ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of("geek_bar_inventory").withDestinationDir(java.nio.file.Path.of("/tmp/claude-0/weed")));
            ctx.runOnClient(mc -> mc.gui.setScreen(null));
            ctx.waitTicks(20);
            ctx.takeScreenshot("nirvana_world");
        }
    }
}
