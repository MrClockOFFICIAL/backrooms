package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.baylin.BaylinDirector;
import net.lal.backrooms.baylin.BaylinEntities;
import net.lal.backrooms.baylin.BaylinEntity;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.Suburb;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/** Baylin: trades two emeralds for a bottle of almond water (four a day, restocked daily), is looked at and talked to, and the director places him in Level 0 and the suburbs. */
public class BaylinClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void shot(ClientGameTestContext ctx, String n) {
        ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            double[] spot = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 0.5, 80, 0.5, 0);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Suburb.build(L, i, j);
                for (int cx = -8; cx < 8; cx++) for (int cz = -8; cz < 8; cz++) L.setChunkForced(cx, cz, true);
                return new double[]{0};
            });
            ctx.waitTicks(300);
            // the trade: 2 emeralds -> 1 almond water, 4 uses, restocked by the day
            String r = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BaylinEntity e = BaylinEntities.BAYLIN.create(L, EntitySpawnReason.COMMAND);
                e.setPos(p.getX() + 2, p.getY(), p.getZ());
                L.addFreshEntity(e);
                var offers = e.getOffers();
                if (offers.size() != 3) return "offers " + offers.size();
                MerchantOffer o = offers.get(0);
                if (!o.getResult().is(SanityItems.ALMOND_WATER) || o.getResult().getCount() != 1) return "result " + o.getResult();
                if (!o.getItemCostA().item().value().equals(Items.EMERALD) || o.getItemCostA().count() != 2) return "cost " + o.getItemCostA();
                if (o.getMaxUses() != BaylinEntity.STOCK) return "stock " + o.getMaxUses();
                for (int i = 0; i < BaylinEntity.STOCK; i++) o.increaseUses();
                if (!o.isOutOfStock()) return "not out of stock";
                e.restock();
                if (e.getOffers().get(0).isOutOfStock() || e.getOffers().size() != 3) return "no restock";
                p.getInventory().clearContent();
                var res = e.mobInteract(p, InteractionHand.MAIN_HAND);
                if (!res.consumesAction() || e.getTradingPlayer() != p || !(p.containerMenu instanceof MerchantMenu)) return "talking: " + res + " " + e.getTradingPlayer() + " " + p.containerMenu;
                p.closeContainer();
                e.setTradingPlayer(null);
                e.discard();
                return "ok";
            });
            System.out.println("[baylin] trade: " + r);
            check(r.equals("ok"), "trade: " + r);
            ctx.waitTicks(10);
            // photos: him standing in the street, from the front, the side and the back
            int[] res = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                double x = 0.5, z = 0.5, y = Suburb.GROUND + 1;
                for (int dy = 4; dy >= -4; dy--) if (!L.getBlockState(new net.minecraft.core.BlockPos(0, Suburb.GROUND + dy - 1, 0)).isAir()) { y = Suburb.GROUND + dy; break; }
                BaylinEntity e = BaylinEntities.BAYLIN.create(L, EntitySpawnReason.COMMAND);
                e.setPos(x, y, z);
                e.setNoAi(true);
                e.setYRot(0); e.setYHeadRot(0); e.setYBodyRot(0);
                e.setCustomName(null);
                L.addFreshEntity(e);
                return new int[]{(int) y};
            });
            double y = res[0];
            String[] names = {"baylin_front", "baylin_side", "baylin_back", "baylin_face"};
            double[][] cam = {{0.5, y, 3.3, 180}, {3.3, y, 0.5, 90}, {0.5, y, -2.3, 0}, {0.5, y + 0.1, 1.5, 180}};
            for (int i = 0; i < 4; i++) {
                server.runCommand(String.format("execute in backrooms:clock run tp @p %f %f %f %f " + (i == 3 ? "0" : "8"), cam[i][0], cam[i][1], cam[i][2], cam[i][3]));
                ctx.waitTicks(30);
                shot(ctx, names[i]);
            }
            // the director: 1 in 1 forces a roll every 10 s; one lands near the player in Level 0 and in the suburbs
            int[] counts = server.computeOnServer(s -> {
                ServerLevel L = ClockDimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                for (BaylinEntity b : L.getEntitiesOfClass(BaylinEntity.class, p.getBoundingBox().inflate(300))) b.discard();
                BaylinDirector.spawned = 0;
                BaylinEntity e = BaylinDirector.summon(L, p);
                int near = L.getEntitiesOfClass(BaylinEntity.class, p.getBoundingBox().inflate(101)).size();
                BaylinEntity again = BaylinDirector.summon(L, p);                 // not a second one
                double dist = e == null ? 999 : Math.sqrt(e.distanceToSqr(p));
                for (BaylinEntity b : L.getEntitiesOfClass(BaylinEntity.class, p.getBoundingBox().inflate(300))) b.discard();
                p.setAttached(BaylinDirector.TIMER, java.util.List.of(BaylinDirector.MIN_TICKS - 100, BaylinDirector.MIN_TICKS));
                boolean came = BaylinDirector.step(L, p);
                var after = p.getAttached(BaylinDirector.TIMER);
                boolean reset = after.get(0) == 0 && after.get(1) >= BaylinDirector.MIN_TICKS && after.get(1) <= BaylinDirector.MAX_TICKS;
                for (BaylinEntity b : L.getEntitiesOfClass(BaylinEntity.class, p.getBoundingBox().inflate(300))) b.discard();
                p.setAttached(BaylinDirector.TIMER, java.util.List.of(0, BaylinDirector.MAX_TICKS));
                boolean quiet = !BaylinDirector.step(L, p);
                System.out.println("[baylin] dist " + dist + ", timer fired " + came + ", reset " + reset + ", quiet before time " + quiet);
                if (!(came && reset && quiet && dist <= 100 && dist >= 20)) return new int[]{9, 9, 9};
                return new int[]{e == null ? 0 : 1, near, again == null ? 0 : 1};
            });
            System.out.println("[baylin] director: summoned " + counts[0] + ", near " + counts[1] + ", second " + counts[2]);
            check(counts[0] == 1 && counts[1] == 1 && counts[2] == 0, "director placement " + counts[0] + "/" + counts[1] + "/" + counts[2]);
            // the odds
            check(BaylinDirector.MIN_TICKS == 72000 && BaylinDirector.MAX_TICKS == 864000 && BaylinDirector.MAX_DIST == 100, "Level 0 timer changed");
            
        }
    }
}
