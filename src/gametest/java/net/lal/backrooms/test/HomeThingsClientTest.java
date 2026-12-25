package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomeBlocks;
import net.lal.backrooms.home.HomeDoors;
import net.lal.backrooms.home.HomePlan;
import net.lal.backrooms.home.HomeProps;
import net.lal.backrooms.home.HomeThings;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.offices.Offices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The doors between the Office Floors and Liminal Home, the Front Door, the things in the house that do something, and that nobody else is there. */
public class HomeThingsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static void use(ServerLevel L, ServerPlayer p, BlockPos at) {
        L.getBlockState(at).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    /** The door of a sort next to where you'd stand in front of it. */
    private static BlockPos door(ServerLevel L, BlockPos front, Block which) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (L.getBlockState(front.relative(d)).is(which)) return front.relative(d);
        throw new AssertionError("no " + which + " by " + front + ": " + L.getBlockState(front));
    }

    private static Direction way(BlockPos from, BlockPos to) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (from.relative(d).equals(to)) return d;
        throw new AssertionError(from + " isn't next to " + to);
    }

    private static void put(ServerLevel L, String n, BlockPos at) {
        for (var q : HomeProps.spec(n).parts()) L.setBlock(at.offset(net.lal.backrooms.studio.StudioProps.offset(q, Direction.NORTH)), HomeProps.state(n, Direction.NORTH, HomeProps.spec(n).parts().indexOf(q)), 18);
    }

    private static String name(ServerLevel L, BlockPos at) { return HomeProps.name(L.getBlockState(at)); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            // up on the Office Floors, a glowing door
            BlockPos[] spot = new BlockPos[1];
            server.runOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                me(s).setGameMode(GameType.CREATIVE);
                var all = Offices.locate(L, "liminal_home_door", new BlockPos(0, Offices.y(2) + 1, 0));
                check(!all.isEmpty(), "no glowing door on the Office Floors");
                spot[0] = all.get(0);
                check(spot[0].getY() >= Offices.y(0), "a glowing door in Level 0 itself: " + spot[0]);
                Offices.ensureAt(L, spot[0]);
                Direction in = way(spot[0], door(L, spot[0], HomeBlocks.DOOR_GLOW));
                BlockPos back = spot[0].relative(in, -2);
                me(s).teleportTo(L, back.getX() + .5, back.getY(), back.getZ() + .5, Set.of(), in.toYRot(), 8, false);
            });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("homedoor_office");
            server.runOnServer(s -> use(Level0Dimension.level(s), me(s), door(Level0Dimension.level(s), spot[0], HomeBlocks.DOOR_GLOW)));
            ctx.waitTicks(120);
            server.runOnServer(s -> {
                check(Home.in(me(s).level()), "the door led to " + me(s).level().dimension().identifier());
                check(Home.where(Home.level(s), me(s).blockPosition()).contains("office"), "arrived in " + Home.where(Home.level(s), me(s).blockPosition()));
            });
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("homedoor_arrived");
            // and back by the door you came in by, to the same spot
            server.runOnServer(s -> use(Home.level(s), me(s), door(Home.level(s), me(s).blockPosition(), HomeBlocks.DOOR_GLOW)));
            ctx.waitTicks(120);
            server.runOnServer(s -> {
                check(me(s).level() == Level0Dimension.level(s), "back to " + me(s).level().dimension().identifier());
                check(me(s).blockPosition().closerThan(spot[0], 1.6), "back at " + me(s).blockPosition() + ", not " + spot[0]);
            });
            // things that work, in the arrival office
            server.runCommand("execute as @p run backrooms go liminal_home");
            ctx.waitTicks(120);
            server.runOnServer(s -> {
                ServerLevel L = Home.level(s);
                ServerPlayer p = me(s);
                p.setGameMode(GameType.SURVIVAL);
                HomePlan plan = HomePlan.of(L.getSeed(), Home.floorAt(p.getY()), Math.floorDiv(p.getBlockX(), HomePlan.S), Math.floorDiv(p.getBlockZ(), HomePlan.S));
                BlockPos at = p.blockPosition().above(20);                                        // (out of the way: over the roof of nothing, one at a time)
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y <= 3; y++) L.setBlock(at.offset(x, y, z), (y < 0 ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 18);
                String[] seen = {"tv_stand", "tv_stand_on", "tv_stand_snow", "tv_stand_menu", "tv_stand"};
                put(L, seen[0], at);
                for (int q = 1; q < seen.length; q++) { use(L, p, at); check(seen[q].equals(name(L, at)), "TV: " + name(L, at) + ", not " + seen[q]); }
                clear(L, at);
                for (String n : new String[]{"side_lamp", "floor_lamp", "fan_hub"}) {
                    put(L, n, at);
                    use(L, p, at);
                    check((n + "_off").equals(name(L, at)), n + " went to " + name(L, at));
                    use(L, p, at);
                    check(n.equals(name(L, at)), n + "_off went to " + name(L, at));
                    clear(L, at);
                }
                put(L, "fridge", at);
                for (int q = 0; q < 12; q++) use(L, p, at);
                int crackers = p.getInventory().countItem(net.lal.backrooms.sanity.SanityItems.CRACKERS);
                for (int q = 0; q < 5; q++) use(L, p, at);
                check(crackers <= 3 && crackers == p.getInventory().countItem(net.lal.backrooms.sanity.SanityItems.CRACKERS), "the fridge never runs out: " + crackers);
                clear(L, at);
                Thirst.set(p, 40);
                put(L, "sink_white", at);
                use(L, p, at);
                check(Thirst.get(p) > 41, "a drink from the tap: " + Thirst.get(p));
                clear(L, at);
                put(L, "bed_blue", at);
                use(L, p, at);
                check(!p.isSleeping(), "asleep");
                clear(L, at);
                int rang = HomeThings.doorbells;
                HomeThings.doorbell(L, p);
                check(HomeThings.doorbells == rang + 1, "no doorbell");
                // steady for ten minutes, then slowly down
                HomeThings.since(p, 5);
                check(HomeThings.sanity(L, p) == 0, "five minutes in: " + HomeThings.sanity(L, p));
                HomeThings.since(p, 11);
                check(HomeThings.sanity(L, p) < 0 && HomeThings.sanity(L, p) > -.1, "eleven minutes in: " + HomeThings.sanity(L, p));
            });
            // nobody comes, at night, on hard, with everything on
            server.runCommand("difficulty hard");
            server.runCommand("tick sprint 6000");
            ctx.waitTicks(500);
            server.runOnServer(s -> {
                ServerLevel L = Home.level(s);
                me(s).setHealth(20);
                check(Home.in(me(s).level()), "not there any more: " + me(s).level().dimension().identifier());
                var all = L.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(LivingEntity.class), e -> !(e instanceof ServerPlayer));
                check(all.isEmpty(), "somebody's here: " + all);
            });
            // the Front Door: found, real, and out
            server.runOnServer(s -> {
                ServerLevel L = Home.level(s);
                me(s).setGameMode(GameType.CREATIVE);
                var all = Home.locate(L, "front_door", me(s).blockPosition());
                check(!all.isEmpty(), "no Front Door");
                spot[0] = all.get(0);
                Home.ensureAt(L, spot[0]);
                BlockPos d = door(L, spot[0], HomeBlocks.DOOR_WAY_OUT);
                Direction in = way(spot[0], d);
                BlockPos back = spot[0].relative(in, -1);
                me(s).teleportTo(L, back.getX() + .5, back.getY(), back.getZ() + .5, Set.of(), in.toYRot(), 8, false);
            });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("homedoor_front");
            ctx.getInput().pressKey(o -> o.keyUse);
            ctx.waitTicks(12);
            check(HomeDoors.white > 0, "no white");
            ctx.waitTicks(100);
            server.runOnServer(s -> check(me(s).level() == s.overworld(), "the Front Door led to " + me(s).level().dimension().identifier()));
            ctx.takeScreenshot("homedoor_out");
        }
    }

    private static void clear(ServerLevel L, BlockPos at) { for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 3; y++) L.setBlock(at.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 18); }
}
