package net.lal.backrooms.client;

import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.lights.Lights;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;

/**
 * How the mod's things are held, seen from outside: the boombox carried in front in both hands; a lit flashlight aimed ahead in
 * both; the taped spear levelled like a spear; a whistle raised to the mouth while it's blown. Anything else is held as usual.
 */
public final class HoldPoses {
    private HoldPoses() {}

    public static HumanoidModel.ArmPose pose(Avatar who, ItemStack stack, InteractionHand hand) {
        if (stack.isEmpty()) return null;
        if (stack.is(Cassettes.BOOMBOX)) return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        if (stack.is(Lights.FLASHLIGHT) && hand == InteractionHand.MAIN_HAND && Lights.isOn(stack)) return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        if (stack.is(CampItems.TAPED_SPEAR)) return HumanoidModel.ArmPose.SPEAR;
        if ((stack.is(net.lal.backrooms.pools.PoolItems.WHISTLE) || stack.is(net.lal.backrooms.level94.Level94Items.TIN_WHISTLE)) && who.isUsingItem())
            return HumanoidModel.ArmPose.TOOT_HORN;
        return null;
    }
}
