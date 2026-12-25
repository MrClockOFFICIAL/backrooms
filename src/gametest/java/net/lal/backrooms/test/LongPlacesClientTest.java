package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Locator;
import net.lal.backrooms.longstair.Climate;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.Deco;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.RemainBlocks;
import net.lal.backrooms.longstair.StairConfig;
import net.lal.backrooms.longstair.StairSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The endless staircase's commands (go and locate, for each of its places), its sounds, and the ice on its steps. */
public class LongPlacesClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        TheEndClientTest.quiet();
        StairConfig.get().stepMoves = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            for (String n : StairSounds.ALL) check(ctx.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n)) != null), "no sound for " + n);
            // ---- the commands
            command(server, "backrooms go level_64bit");
            LongStairClientTest.arrive(ctx, server);
            for (String t : new String[]{"starting_room", "top", "predatory_door"})
                check(server.computeOnServer(s -> !Locator.findThing(s, "level_64bit", t, player(s).level().dimension(), player(s).blockPosition()).isEmpty()), "locate finds no " + t);
            for (String t : new String[]{"starting_room", "top", "predatory_door"}) command(server, "backrooms locate level_64bit " + t);
            command(server, "backrooms go level_64bit top");
            reach(ctx, server, Num.TOP);
            command(server, "backrooms go level_64bit 5000");
            reach(ctx, server, new Num(0, 5000));
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), server.computeOnServer(s -> { var c = Columns.of(player(s)); Vec3 m = LongStair.middle(LongStair.under(player(s).getY())); return new Vec3(c.x() + m.x, m.y - .3, c.z() + m.z).add(player(s).getLookAngle().multiply(.2, 0, .2)); }));
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("places_number").withSize(1280, 800));
            Num door = server.computeOnServer(s -> Deco.nearestDoor(LongStair.level(s), Columns.of(player(s)), player(s).getY()));
            check(door != null, "no door anywhere");
            command(server, "backrooms go level_64bit predatory_door");
            reach(ctx, server, door.plus(-3));
            for (int t = 0; t < 200 && !server.computeOnServer(s -> close(s, RemainBlocks.DOOR) != null); t++) ctx.waitTick();
            check(server.computeOnServer(s -> close(s, RemainBlocks.DOOR) != null), "no door where it says there is one");
            // ---- ice
            Num storm = new Num(0, 4_000_000_000_000_000L);
            while (Climate.weather(storm) != Climate.Weather.ICE) storm = storm.plus(Climate.STRETCH);
            Num at = storm.plus(Climate.STRETCH / 2);
            server.runOnServer(s -> Columns.go(player(s), at, null));
            reach(ctx, server, at);
            ctx.waitTicks(60);
            BlockPos ice = server.computeOnServer(s -> close(s, RemainBlocks.ICE));
            check(ice != null, "no ice in a freezing storm");
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), Vec3.atBottomCenterOf(ice));
            ctx.takeScreenshot(TestScreenshotOptions.of("places_ice").withSize(1280, 800));
            check(ctx.computeOnClient(mc -> net.lal.backrooms.longstair.client.StairAmbience.on()).contains("snow"), "a freezing storm can't be heard");
            double slid = slide(ctx, server, ice, false), held = slide(ctx, server, ice, true);
            System.out.printf("[places] five ticks after letting go on ice you have %.2f of your speed left, crouching %.2f%n", slid, held);
            check(slid > .4 && held < .2, "ice isn't slippery: " + slid + ", crouching " + held);
        } finally { StairConfig.set(new StairConfig()); }
    }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void command(TestServerContext server, String c) { server.runOnServer(s -> s.getCommands().performPrefixedCommand(player(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), c)); }

    private static void reach(ClientGameTestContext ctx, TestServerContext server, Num n) {
        for (int t = 0; t < 600 && !n.equals(LongStairClientTest.number(server)); t++) ctx.waitTick();
        check(n.equals(LongStairClientTest.number(server)), "not at " + n + " but " + LongStairClientTest.number(server));
    }

    private static BlockPos close(MinecraftServer s, net.minecraft.world.level.block.Block b) {
        BlockPos at = player(s).blockPosition(), best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-16, -8, -16), at.offset(16, 10, 16))) if (player(s).level().getBlockState(p).is(b) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        return best;
    }

    /** Walks out along the step, lets go, and says how much of that speed is left five ticks later. */
    private static double slide(ClientGameTestContext ctx, TestServerContext server, BlockPos ice, boolean crouch) {
        server.runOnServer(s -> {
            var c = Columns.of(player(s));
            Vec3 out = new Vec3(ice.getX() + .5 - c.x(), 0, ice.getZ() + .5 - c.z()).normalize(), from = out.scale(14.6).add(c.x(), ice.getY(), c.z());
            player(s).teleportTo((net.minecraft.server.level.ServerLevel) player(s).level(), from.x, from.y, from.z, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(-out.x, out.z)), 30, false);
        });
        if (crouch) ctx.getInput().holdKey(o -> o.keyShift);
        ctx.waitTicks(20);
        ctx.getInput().holdKey(o -> o.keyUp);
        ctx.waitTicks(10);
        ctx.getInput().releaseKey(o -> o.keyUp);
        double was = speed(ctx);
        ctx.waitTicks(5);
        double is = speed(ctx);
        if (crouch) ctx.getInput().releaseKey(o -> o.keyShift);
        ctx.waitTicks(3);
        check(was > .01, "you can't walk on ice at all");
        return is / was;
    }

    private static double speed(ClientGameTestContext ctx) { return ctx.computeOnClient(mc -> mc.player.getDeltaMovement().horizontalDistance()); }
}
