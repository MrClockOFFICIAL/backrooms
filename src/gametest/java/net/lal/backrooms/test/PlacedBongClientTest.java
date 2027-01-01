package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.nirvana.NirvanaBlocks;
import net.lal.backrooms.nirvana.NirvanaEffects;
import net.lal.backrooms.nirvana.NirvanaItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The placed bong: sneak-using the bong on a block sets it down, right-clicking draws (Peace), mining returns the bong. */
public class PlacedBongClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode survival @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            BlockPos floor = new BlockPos(900, 100, 900);
            String res = server.computeOnServer(s -> {
                var L = s.overworld();
                L.getChunk(floor);
                L.setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
                L.setBlock(floor.above(), Blocks.AIR.defaultBlockState(), 3);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.setShiftKeyDown(true);
                ItemStack bong = new ItemStack(NirvanaItems.BONG);
                p.setItemInHand(InteractionHand.MAIN_HAND, bong);
                var r = bong.useOn(new UseOnContext(L, p, InteractionHand.MAIN_HAND, bong, new BlockHitResult(Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false)));
                boolean placed = L.getBlockState(floor.above()).is(NirvanaBlocks.PLACED_BONG);
                p.setShiftKeyDown(false);
                int weed0 = 0;
                p.getInventory().add(new ItemStack(NirvanaItems.WEED, 3));
                L.getBlockState(floor.above()).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(floor.above()), net.minecraft.core.Direction.UP, floor.above(), false));
                boolean peace = p.hasEffect(NirvanaEffects.PEACE);
                int left = 0;
                for (ItemStack st : p.getInventory().getNonEquipmentItems()) if (st.is(NirvanaItems.WEED)) left += st.getCount();
                return r + "|" + placed + "|" + peace + "|" + left + "|" + bong.getCount();
            });
            System.out.println("[placedBong] " + res);
            String[] q = res.split("\\|");
            if (!q[1].equals("true")) throw new AssertionError("the bong was not placed: " + res);
            if (!q[2].equals("true")) throw new AssertionError("drawing gave no Peace: " + res);
            if (!q[3].equals("2")) throw new AssertionError("drawing did not use one weed: " + res);
            Ach.check(sp, "nirvana");
        }
    }
}
