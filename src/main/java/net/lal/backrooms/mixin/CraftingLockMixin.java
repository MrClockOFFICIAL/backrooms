package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddResearch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** The research lock: a device part (or material) of a tier you haven't researched yet crafts into nothing. */
@Mixin(CraftingMenu.class)
public class CraftingLockMixin {
    @WrapOperation(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;assemble(Lnet/minecraft/world/item/crafting/RecipeInput;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack backrooms$researchLock(CraftingRecipe recipe, net.minecraft.world.item.crafting.RecipeInput input, Operation<ItemStack> original,
                                                    @Local(argsOnly = true) Player player) {
        ItemStack out = original.call(recipe, input);
        int tier = Rdd.tierOf(out.getItem());
        if (tier > 0 && (player instanceof net.minecraft.server.level.ServerPlayer sp ? net.lal.backrooms.gate.GateTravel.allowed(sp) : RddResearch.level(player)) < tier) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("gate.backrooms.locked",
                    player instanceof net.minecraft.server.level.ServerPlayer q ? net.lal.backrooms.gate.GateTravel.research(q) : 0, net.lal.backrooms.gate.GateConfig.get().research[Math.max(0, tier - 2)]));
            return ItemStack.EMPTY;
        }
        return out;
    }
}
