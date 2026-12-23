package net.lal.backrooms.momo.gift;

import java.nio.file.Path;
import java.util.Random;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.camp.CampGear;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What Momo leaves for people and what they leave for her: odds, places, every kind of trap, the command, and what each one looks like. */
public class MomoGiftsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    /** A floor in the air, 25 square, with a wall round it, a six-deep shaft near one side, and stairs, a table and a sleeping bag. */
    private static final BlockPos O = new BlockPos(0, 160, 0);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        MomoConfig.get().spawnChance = 0;
        odds();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(MomoGiftsClientTest::build);
            ctx.waitTicks(40);
            server.runOnServer(MomoGiftsClientTest::places);
            server.runOnServer(MomoGiftsClientTest::traps);
            server.runOnServer(MomoGiftsClientTest::lay);
            server.runCommand("time set day");
            server.runCommand("gamemode spectator @p");
            ctx.waitTicks(260);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            sp.getConnection().waitForChunksRender();
            for (int i = 0; i < 3; i++) {
                int x = i * 3 - 4;
                server.runCommand("tp @p " + (x + 1.5) + " 161.2 -5.2 0 48");
                ctx.waitTicks(30);
                shot(ctx, "gift_" + i);
            }
            server.runCommand("tp @p 0 161 -7.5 180 0");
            ctx.waitTicks(20);
            shot(ctx, "gift_drawings");
            ctx.runOnClient(mc -> GiftItems.client.note("you walk past here a lot so i left this here hi"));
            ctx.waitTicks(5);
            shot(ctx, "gift_note_open");
            ctx.runOnClient(mc -> GiftItems.client.photo());
            ctx.waitTicks(5);
            shot(ctx, "gift_photo_open");
            ctx.runOnClient(mc -> { mc.gui.setScreen(null); if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p resistance 99999 255 true");
            // something for her: dropped near her, gone when nobody looks
            double[] before = server.computeOnServer(s -> {
                ServerPlayer p = player(s);
                p.teleportTo(s.overworld(), 0.5, 160, -8.5, Set.of(), 180f, 0f, false);
                MomoEntity m = MomoEntities.MOMO.create(s.overworld(), EntitySpawnReason.COMMAND);
                m.setNoAi(true);
                m.snapTo(0.5, 160, 6.5, 0, 0);
                s.overworld().addFreshEntity(m);
                var it = new net.minecraft.world.entity.item.ItemEntity(s.overworld(), 0.5, 160.2, 4.5, new ItemStack(SanityItems.ALMOND_WATER));
                it.setThrower(p);
                it.setPickUpDelay(400);
                s.overworld().addFreshEntity(it);
                return new double[]{Bonds.get(s).score(p.getUUID(), Bonds.Score.AFFECTION, s.overworld().getGameTime()), Gifts.offered};
            });
            ctx.waitTicks(100);
            server.runOnServer(s -> {
                // (offerings are only looked for in the backrooms; the overworld arena calls it itself)
                ServerPlayer p = player(s);
                check(Gifts.offerings(p) == 1 && Gifts.offered == (int) before[1] + 1, "she didn't take what was left for her");
                check(Bonds.get(s).score(p.getUUID(), Bonds.Score.AFFECTION, s.overworld().getGameTime()) > before[0], "a gift to her did nothing");
                check(Bonds.get(s).of(p.getUUID()).firstGift.equals("almond water"), "the first gift is forgotten: " + Bonds.get(s).of(p.getUUID()).firstGift);
                for (MomoEntity m : s.overworld().getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(60))) m.discard();
            });
            System.out.println("[gifts] offerings ok");
            // in Level 0 itself, by the command and with bait
            server.computeOnServer(s -> {
                var L0 = net.lal.backrooms.Level0Dimension.level(s);
                ServerPlayer p = player(s);
                BlockPos at = net.lal.backrooms.Level0Dimension.randomSpot(L0, p.getRandom(), 25);
                net.lal.backrooms.BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
                return 0;
            });
            ctx.waitTicks(120);
            server.runCommand("momo gift @p");
            server.runCommand("momo gift @p water real");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel L = p.level();
                int ok = 0;
                for (int i = 0; i < 12; i++) {
                    Gifts.Given g = Gifts.leave(p, null, "real");
                    if (g == null) continue;
                    ok++;
                    check(L.getBlockState(g.pos()).getBlock() instanceof GiftItems.GiftBlock && L.getBlockState(g.pos()).canSurvive(L, g.pos()), "a gift in Level 0 floats: " + g);
                    System.out.println("[gifts] level 0: " + g.kind() + " " + g.place() + " " + Math.round(Math.sqrt(p.blockPosition().distSqr(g.pos()))) + " blocks away");
                }
                check(ok >= 8, "only " + ok + " of 12 gifts found a place in Level 0");
                Gifts.Given g = Gifts.leave(p, Gifts.Kind.WATER, "bait");
                int n = Gifts.baited;
                Gifts.take(L, g.pos(), p);
                check(Gifts.baited == n + 1, "bait did nothing");
                var her = L.getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(60));
                System.out.println("[gifts] bait: " + (her.isEmpty() ? "she found no spot to come from" : "she is " + Math.round(her.getFirst().distanceTo(p)) + " blocks away"));
                check(!her.isEmpty(), "bait, and she isn't there");
            });
            // the picture the photo is made from: a sleeping bag on the carpet, from where she would have stood
            float[] at = server.computeOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel L = p.level();
                for (MomoEntity m : L.getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(60))) m.discard();
                for (BlockPos c : Gifts.walk(L, p.blockPosition(), 20, 900).keySet()) for (Direction d : Direction.Plane.HORIZONTAL) {
                    boolean ok = true;
                    for (int i = -1; i < 4; i++) for (int y = 0; y < 3; y++) if (!L.getBlockState(c.relative(d, i).above(y)).isAir() || y == 0 && !L.getBlockState(c.relative(d, i).below()).isSolidRender()) ok = false;
                    if (!ok) continue;
                    for (int i = 0; i < 2; i++) L.setBlock(c.relative(d, 1 + i), CampGear.SLEEPING_BAG.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d)
                            .setValue(net.minecraft.world.level.block.BedBlock.PART, i == 0 ? net.minecraft.world.level.block.state.properties.BedPart.FOOT : net.minecraft.world.level.block.state.properties.BedPart.HEAD), 2);
                    return new float[]{c.getX() + 0.5f - d.getStepX() * 0.4f, c.getY() + 0.35f, c.getZ() + 0.5f - d.getStepZ() * 0.4f, d.toYRot()};
                }
                return null;
            });
            if (at != null) {
                server.runCommand("gamemode spectator @p");
                server.runCommand("execute in backrooms:level0 run tp @p " + at[0] + " " + at[1] + " " + at[2] + " " + at[3] + " 42");
                ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
                ctx.waitTicks(40);
                shot(ctx, "sleeping_bag_original");
                ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            }
            System.out.println("[gifts] all ok");
        }
    }

    private static void odds() {
        Random r = new Random(9);
        for (Bonds.Type t : Bonds.Type.values()) for (int a : new int[]{50, -50}) {
            int real = 0, n = 6000;
            for (int i = 0; i < n; i++) if (Gifts.pickTrap(i % 2 == 0 ? Gifts.Kind.WATER : Gifts.Kind.CRACKERS, t, a, r).equals("real")) real++;
            check(Math.abs(real / (double) n - Gifts.realChance(t, a)) < 0.03, t + ": " + real + " of " + n + " real, expected " + Gifts.realChance(t, a));
        }
        for (int i = 0; i < 2000; i++) check(!Gifts.pickTrap(Gifts.Kind.BATTERY, Bonds.Type.ENEMY, -50, r).equals("poison"), "a poisoned battery");
        check(Gifts.realChance(Bonds.Type.FRIEND, 50) > Gifts.realChance(Bonds.Type.ENEMY, -50), "friends fare no better");
        System.out.println("[gifts] odds ok");
    }

    private static void build(MinecraftServer s) {
        ServerLevel L = s.overworld();
        for (BlockPos q : BlockPos.betweenClosed(O.offset(-14, -9, -14), O.offset(14, 5, 14))) {
            int dx = Math.abs(q.getX()), dz = Math.abs(q.getZ()), y = q.getY() - 160;
            boolean shaft = q.getX() >= -10 && q.getX() <= -7 && q.getZ() >= 6 && q.getZ() <= 9;
            boolean solid = y == -9 || dx == 14 || dz == 14 || y < 0 && !shaft;
            L.setBlock(q, (solid ? y == -1 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int x = -3; x <= 3; x++) for (int y = 0; y < 3; y++) L.setBlock(O.offset(x, y, 0), Blocks.SANDSTONE.defaultBlockState(), 2);      // something to be out of sight behind
        L.setBlock(O.offset(10, 0, -10), Blocks.OAK_STAIRS.defaultBlockState(), 2);
        L.setBlock(O.offset(-11, 0, -11), Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP), 2);
        for (int i = 0; i < 2; i++) L.setBlock(O.offset(9, 0, 9 + i), CampGear.SLEEPING_BAG.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, i == 0 ? net.minecraft.world.level.block.state.properties.BedPart.FOOT : net.minecraft.world.level.block.state.properties.BedPart.HEAD), 2);
        ServerPlayer p = player(s);
        p.teleportTo(L, 0.5, 160, -3.5, Set.of(), 180f, 0f, false);
    }

    private static void places(MinecraftServer s) {
        ServerPlayer p = player(s);
        ServerLevel L = s.overworld();
        for (Gifts.Kind k : Gifts.Kind.values()) for (int i = 0; i < 6; i++) {
            Gifts.Given g = Gifts.leave(p, k, "real");
            check(g != null, "no place for " + k);
            var st = L.getBlockState(g.pos());
            check(st.is(GiftItems.BLOCKS.get(k)) && st.canSurvive(L, g.pos()), k + " floats at " + g.pos());
            check(st.getCollisionShape(L, g.pos()).isEmpty() && !st.getShape(L, g.pos()).isEmpty(), k + " is in the way, or can't be clicked");
            boolean says = switch (g.place()) {
                case "by the stairs" -> g.pos().closerThan(O.offset(10, 0, -10), 5);
                case "by the sleeping bag" -> g.pos().closerThan(O.offset(9, 0, 9), 6);
                case "by the ladder", "by the door", "by the water" -> false;
                default -> {
                    double dx = g.pos().getX() + 0.5 - p.getX(), dz = g.pos().getZ() + 0.5 - p.getZ();
                    yield (!g.place().contains("north") || dz < 0) && (!g.place().contains("south") || dz > 0) && (!g.place().contains("east") || dx > 0) && (!g.place().contains("west") || dx < 0);
                }
            };
            check(says, "she says " + g.place() + " but it is at " + g.pos());
            if (k == Gifts.Kind.DRAWING) { L.setBlock(g.pos(), Blocks.AIR.defaultBlockState(), 2); continue; }
            p.getInventory().clearContent();
            Gifts.take(L, g.pos(), p);
            check(L.getBlockState(g.pos()).isAir(), k + " is still there after it was taken");
            check(p.getInventory().contains(x -> x.is(k.item().getItem())), "taking " + k + " gave nothing");
        }
        check(Gifts.get(s).all().stream().noneMatch(g -> !g.kind().equals("drawing")), "taken gifts are still on her list");
        System.out.println("[gifts] places and pickup ok");
    }

    private static ItemStack taken(ServerPlayer p, Gifts.Kind k, String trap) {
        Gifts.Given g = Gifts.leave(p, k, trap);
        check(g != null, "no place for a " + trap + " " + k);
        p.getInventory().clearContent();
        Gifts.take(p.level(), g.pos(), p);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!p.getInventory().getItem(i).isEmpty()) return p.getInventory().getItem(i).copy();
        return ItemStack.EMPTY;
    }

    private static void traps(MinecraftServer s) {
        ServerPlayer p = player(s);
        ServerLevel L = s.overworld();
        ItemStack good = taken(p, Gifts.Kind.WATER, "real"), bad = taken(p, Gifts.Kind.WATER, "poison");
        check(good.is(SanityItems.ALMOND_WATER) && bad.is(SanityItems.ALMOND_WATER) && good.getHoverName().equals(bad.getHoverName()) && good.getComponentsPatch().size() == bad.getComponentsPatch().size()
                && good.getRarity() == bad.getRarity(), "the poisoned bottle shows");
        p.removeAllEffects();
        good.finishUsingItem(L, p);
        check(!p.hasEffect(net.lal.backrooms.level1.Level1Items.HYDROLITIS), "a real one made them ill");
        bad.finishUsingItem(L, p);
        check(p.hasEffect(net.lal.backrooms.level1.Level1Items.HYDROLITIS), "the poisoned one did nothing");
        p.removeAllEffects();
        taken(p, Gifts.Kind.CRACKERS, "poison").finishUsingItem(L, p);
        check(p.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER) && p.hasEffect(net.minecraft.world.effect.MobEffects.NAUSEA), "poisoned crackers did nothing");
        p.removeAllEffects();
        check(taken(p, Gifts.Kind.WATER, "empty").is(net.minecraft.world.item.Items.GLASS_BOTTLE), "the empty bottle isn't empty");
        check("made you look".equals(taken(p, Gifts.Kind.NOTE, "empty").get(GiftItems.NOTE_TEXT)), "the empty note says something else");
        Set<String> notes = new java.util.HashSet<>();
        for (int i = 0; i < 12; i++) notes.add(taken(p, Gifts.Kind.NOTE, "real").get(GiftItems.NOTE_TEXT));
        check(notes.size() >= 11 && notes.stream().noneMatch(n -> n.contains("{")), "her notes repeat or are unfinished: " + notes);
        System.out.println("[gifts] notes " + notes);
        for (int i = 0; i < 5; i++) {
            Gifts.Given g = Gifts.leave(p, Gifts.Kind.WATER, "edge");
            check(g != null && Gifts.drop(L, g.pos()) >= Gifts.EDGE, "an edge gift with no edge: " + g);
            Gifts.take(L, g.pos(), p);
        }
        check(Gifts.leave(p, Gifts.Kind.BATTERY, "poison") == null, "a poisoned battery");
        System.out.println("[gifts] traps ok");
    }

    /** One of each in a row, both ways they can lie, and the drawings on a wall. */
    private static void lay(MinecraftServer s) {
        ServerLevel L = s.overworld();
        for (BlockPos q : BlockPos.betweenClosed(O.offset(-13, 0, -13), O.offset(13, 3, 13))) if (L.getBlockState(q).getBlock() instanceof GiftItems.GiftBlock) L.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        int i = 0;
        for (Gifts.Kind k : Gifts.Kind.values()) {
            if (k == Gifts.Kind.DRAWING) continue;
            for (int pose = 0; pose < 2; pose++)
                L.setBlock(new BlockPos(-4 + i % 9, 160, -4 + pose), GiftItems.BLOCKS.get(k).defaultBlockState().setValue(GiftItems.GiftBlock.POSE, pose).setValue(GiftItems.GiftBlock.FACING, Direction.NORTH), 2);
            i++;
        }
        for (int d = 0; d < 5; d++) L.setBlock(new BlockPos(-4 + d * 2, 161, -13), GiftItems.BLOCKS.get(Gifts.Kind.DRAWING).defaultBlockState().setValue(GiftItems.GiftBlock.POSE, d).setValue(GiftItems.GiftBlock.FACING, Direction.SOUTH), 2);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }
}
