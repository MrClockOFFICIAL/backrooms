package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The things in Momo's den. */
public final class DenItems {
    private DenItems() {}

    /**
     * Momo's Bell: a little tarnished bell on a ribbon. Ring it and Momo (and her apparitions)
     * within 48 blocks are gone, and her momolings settle down. It cracks after three rings.
     */
    public static class Bell extends Item {
        public Bell(Item.Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel server) {
                server.playSound(null, player.blockPosition(), MillSounds.BELL, SoundSource.PLAYERS, 0.8f, 1);
                int gone = 0;
                for (MomoEntity m : server.getEntitiesOfClass(MomoEntity.class, player.getBoundingBox().inflate(48))) {
                    m.outcome = "belled";
                    m.vanishNow();
                    gone++;
                }
                for (var a : server.getEntitiesOfClass(net.lal.backrooms.momo.MomoApparition.class, player.getBoundingBox().inflate(48))) a.discard();
                for (MomolingEntity m : server.getEntitiesOfClass(MomolingEntity.class, player.getBoundingBox().inflate(48))) m.calm();
                player.sendOverlayMessage(Component.literal(gone > 0 ? "The bell rings, thin and clear. She's gone, for now." : "The bell rings, thin and clear, into the dark."));
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                player.getCooldowns().addCooldown(stack, 200);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /**
     * Wall Chalk: draw an arrow on a wall so you can find your way back (it points the way
     * you click, left or right of the middle; sneak for an X). 48 marks to a stick.
     */
    public static class Chalk extends Item {
        public Chalk(Item.Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Direction face = ctx.getClickedFace();
            if (face.getAxis().isVertical()) return InteractionResult.PASS;
            Level level = ctx.getLevel();
            BlockPos at = ctx.getClickedPos().relative(face);
            if (!level.getBlockState(at).isAir()) return InteractionResult.FAIL;
            if (level instanceof ServerLevel server) {
                int mark;
                if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) mark = 2;
                else {
                    // left or right of the middle, as you face the wall: your right is the face's clockwise side
                    Direction right = face.getCounterClockWise();
                    double off = (ctx.getClickLocation().x - (at.getX() + 0.5)) * right.getStepX() + (ctx.getClickLocation().z - (at.getZ() + 0.5)) * right.getStepZ();
                    mark = off >= 0 ? 1 : 0;
                }
                BlockState s = BackroomsMod.CHALK_MARK.defaultBlockState().setValue(WallDecalBlock.FACING, face).setValue(WallDecalBlock.VARIANT, mark);
                server.setBlock(at, s, net.minecraft.world.level.block.Block.UPDATE_ALL);
                server.playSound(null, at, MillSounds.CHALK, SoundSource.PLAYERS, 0.8f, 1);
                if (ctx.getPlayer() != null) ctx.getItemInHand().hurtAndBreak(1, ctx.getPlayer(), net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /**
     * The Lost Compass: its needle swings to the nearest way out of the mill (a crawl hole),
     * and tells you how far.
     */
    public static class Compass extends Item {
        public Compass(Item.Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                // the nearest crawl hole: the way out, inside a mill (its own dimension, or an old mill built in place)
                var holes = net.lal.backrooms.Teleporters.find(server, player.blockPosition(), net.lal.backrooms.Teleporters.KINDS.get("crawl_hole"));
                var links = FisherMillPortal.Links.get(server.getServer());
                int mill = server.dimension() == net.lal.backrooms.BackroomsDims.FISHER_MILL ? Math.floorDiv(player.getBlockX() + FisherMillPortal.SPACING / 2, FisherMillPortal.SPACING) : -1;
                if (mill >= 0 && mill < links.count() && links.isTorn(mill) && links.grate(mill) != null) holes = java.util.List.of(new net.lal.backrooms.Teleporters.Found(links.grate(mill), net.lal.backrooms.BackroomsMod.SEWER_GRATE, ""));   // (the way in fell in: it's the grate, then)
                BlockPos way = holes.isEmpty() ? FisherMills.get(server).nearestHole(player.blockPosition()) : holes.getFirst().pos();
                if (way == null) player.sendOverlayMessage(Component.literal("The needle spins and spins. There's no way out near here."));
                else {
                    double dx = way.getX() + 0.5 - player.getX(), dz = way.getZ() + 0.5 - player.getZ();
                    String dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "east" : "west") : (dz > 0 ? "south" : "north");
                    int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                    int dy = way.getY() - player.getBlockY();
                    String up = Math.abs(dy) < 3 ? "" : dy > 0 ? ", " + dy + " up" : ", " + (-dy) + " down";
                    player.sendOverlayMessage(Component.literal("The needle settles: the way out is " + dist + " blocks " + dir + up + "."));
                }
                server.playSound(null, player.blockPosition(), MillSounds.COMPASS, SoundSource.PLAYERS, 0.8f, 1);
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
