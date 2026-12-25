package net.lal.backrooms.shop;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What does something in the shop when it's used. */
final class EndThings {
    private EndThings() {}

    static InteractionResult use(StudioProps.Spec spec, BlockState s, Level l, BlockPos root, Player who, Vec3 hit) {
        String n = spec.name().substring(3);
        boolean does = switch (n) { case "till", "till_open", "phone", "phone_off", "switch", "door", "door_open", "rack_last", "noticeboard", "desk_manager" -> true; default -> false; };
        if (!does) return InteractionResult.PASS;
        if (!(l instanceof ServerLevel L) || !(who instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        Direction f = s.getValue(StudioProps.Prop.FACING);
        EndShops.Rec r = EndShops.inside(L, root);
        switch (n) {
            case "till" -> { EndProps.swap(L, root, "till", "till_open", f); EndShops.sound(L, root, EndSounds.TILL, .9f); }
            case "till_open" -> { EndProps.swap(L, root, "till_open", "till", f); EndShops.sound(L, root, EndSounds.TILL_SHUT, .8f); }
            case "phone" -> { EndProps.swap(L, root, "phone", "phone_off", f); EndShops.sound(L, root, EndSounds.PICK_UP, .7f); }       // (the hold music is the client's: it goes on as long as it's off the hook)
            case "phone_off" -> { EndProps.swap(L, root, "phone_off", "phone", f); EndShops.sound(L, root, EndSounds.HANG_UP, .7f); }
            case "switch" -> lights(L, root);
            case "door", "door_open" -> door(L, p, r, root, n.equals("door"), f);
            case "rack_last" -> {
                if (r != null) { r.loot |= EndShops.BOOK; EndShops.Data.get(L).setDirty(); }
                EndProps.swap(L, root, "rack_last", "rack", f);
                paper(L, p, "shop_book");
            }
            case "noticeboard" -> once(L, p, r, EndShops.BOARD, () -> paper(L, p, "shop_board"), "Pinholes, and nothing you'd want.");
            default -> {
                EndShops.sound(L, root, EndSounds.DRAWER, .7f);
                if (r != null && !r.took(EndShops.TAPE)) once(L, p, r, EndShops.TAPE, () -> give(p, Cassettes.shopTape()), "");
                else once(L, p, r, EndShops.DESK, () -> { for (int k = 0; k < 2; k++) paper(L, p, "shop_desk_" + k); }, "Empty.");
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Taken once for each shop, for good. */
    private static void once(ServerLevel L, ServerPlayer p, EndShops.Rec r, int what, Runnable have, String none) {
        if (r == null || r.took(what)) { p.sendOverlayMessage(Component.literal(none)); return; }
        r.loot |= what;
        EndShops.Data.get(L).setDirty();
        have.run();
    }

    private static void paper(ServerLevel L, ServerPlayer p, String place) {
        List<ItemStack> out = new ArrayList<>();
        Lore.pick(place, L.getRandom(), out);
        for (ItemStack st : out) give(p, st);
    }

    private static void give(ServerPlayer p, ItemStack st) { if (!p.getInventory().add(st)) p.spawnAtLocation((ServerLevel) p.level(), st); }

    /** STAFF ONLY: locked until the lights have gone out; from the stockroom's side it always opens. */
    private static void door(ServerLevel L, ServerPlayer p, EndShops.Rec r, BlockPos root, boolean shut, Direction f) {
        boolean behind = (p.getX() - root.getX() - .5) * f.getStepX() + (p.getZ() - root.getZ() - .5) * f.getStepZ() < 0;
        if (shut && !behind && r != null && r.phase() != EndShops.CLOSED) { EndShops.sound(L, root, EndSounds.LOCKED, .8f); return; }
        EndProps.swap(L, root, shut ? "door" : "door_open", shut ? "door_open" : "door", f);
        EndShops.sound(L, root, EndSounds.DOOR, .8f);
    }

    /** The stockroom's and the office's own lights. */
    private static void lights(ServerLevel L, BlockPos at) {
        EndShops.sound(L, at, EndSounds.SWITCH, .6f);
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        List<BlockPos> all = new ArrayList<>();
        Boolean on = null;
        java.util.Set<BlockPos> seen = new java.util.HashSet<>(List.of(at));
        java.util.ArrayDeque<BlockPos> go = new java.util.ArrayDeque<>(seen);
        while (!go.isEmpty() && seen.size() < 6000) {                                                        // everything over the air this room holds, as far as its walls and doors
            BlockPos a = go.poll();
            for (Direction d : Direction.values()) {
                BlockState b = L.getBlockState(q.setWithOffset(a, d));
                if (b.is(EndBlocks.TROFFER)) { all.add(q.immutable()); if (on == null) on = !b.getValue(EndBlocks.Troffer.LIT); continue; }
                String n = EndProps.name(b);
                if (!b.isAir() && !b.is(net.minecraft.world.level.block.Blocks.LIGHT) && (n == null || n.startsWith("door")) || Math.abs(q.getX() - at.getX()) > 48 || Math.abs(q.getZ() - at.getZ()) > 48 || through(L, q)) continue;
                BlockPos to = q.immutable();
                if (seen.add(to)) go.add(to);
            }
        }
        if (on == null) return;
        for (BlockPos t : all) EndShop.lamp(L, t, at.getY() - 2, on);                                         // (a switch is two up from the floor)
    }

    /** The bare opening between the stockroom and the office: two high, wall to either side and above. */
    private static boolean through(ServerLevel L, BlockPos q) {
        return L.getBlockState(q.north()).is(EndBlocks.BREEZE) && L.getBlockState(q.south()).is(EndBlocks.BREEZE) || L.getBlockState(q.east()).is(EndBlocks.BREEZE) && L.getBlockState(q.west()).is(EndBlocks.BREEZE);
    }
}
