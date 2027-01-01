package net.lal.backrooms.test;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBlocks;
import net.lal.backrooms.collective.CollectiveEntities;
import net.lal.backrooms.collective.plan.Gen;
import net.lal.backrooms.rdd.RddDocs;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;

/** The first room: one code on no wall, notes that give it away between them, the same room in every area that ought to have it, one little room in the world, and nothing that can get at you. */
public class CollectiveFirstRoomClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p night_vision 1 0 true");
            Gen g = server.computeOnServer(s -> Collective.gen(Collective.level(s)));
            int miss = g.missing();
            Set<Integer> codes = new TreeSet<>();
            for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) codes.add(Gen.code(x, z));
            check(codes.size() == 64, "only " + codes.size() + " codes of sixty-four are used");

            // ---- the notes say which
            String all = server.computeOnServer(s -> {
                StringBuilder b = new StringBuilder();
                for (int n = 8; n < Collective.NOTES; n++) b.append(RddDocs.get(Collective.note(Collective.level(s), n)).pages().get(0)).append('\n');
                return b.toString();
            });
            String letters = line(all, "A, ", "nothing, B"), figures = line(all, "0, ", "nothing, 1");
            check(letters.split(", ").length == 8 && letters.replace(".", "").split(", ")[miss >> 3].equals("nothing"), "the note about going east: " + letters);
            check(figures.split(", ").length == 8 && figures.replace(".", "").split(", ")[miss & 7].equals("nothing"), "the note about going south: " + figures);

            // ---- the room, at two of its doors
            int bx = miss >> 3, bz = miss & 7;
            int[] one = g.firstRoom(bx, bz), two = g.firstRoom(bx + 8, bz);
            check(one != null && two != null, "an area without a sign, and no room in it");
            server.runCommand("gamemode creative @p");
            go(ctx, sp, server, one[2] + .5, one[1] - 3.5, 0, 12);
            snap(ctx, "door");
            server.runOnServer(s -> {
                ServerLevel L = Collective.level(s);
                BlockPos d = new BlockPos(one[2], Gen.MAIN + 1, one[3]);
                check(L.getBlockState(d).getBlock() instanceof DoorBlock, "no door but " + L.getBlockState(d));
                ((DoorBlock) L.getBlockState(d).getBlock()).setOpen(null, L, L.getBlockState(d), d, true);
                for (int x = one[0]; x <= one[0] + 8; x++) for (int z = one[1]; z <= one[1] + 8; z++) check(!L.getBlockState(new BlockPos(x, Gen.MAIN, z)).is(CollectiveBlocks.CONCRETE), "concrete in the floor of the first room");
            });
            ctx.waitTicks(10);
            snap(ctx, "open");
            go(ctx, sp, server, one[2] + .5, one[1] + .5, 0, 14);
            snap(ctx, "room");
            go(ctx, sp, server, one[0] + 1.5, one[1] + 6.5, -125, 14);
            snap(ctx, "room_2");
            go(ctx, sp, server, one[2] + .5, one[1] + 2.2, 0, 55);
            snap(ctx, "little");

            // ---- it does you good, nothing cries, and the thing in the wall gives up
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                Sanity.set(p, 50);
                Collective.cryNow = true;
                Collective.cries = 0;
                var w = CollectiveEntities.WALLFLOWER.create(p.level(), EntitySpawnReason.COMMAND);
                w.snapTo(one[2] + .5, Gen.MAIN + 1, one[3] - 2.5, 0, 0);
                p.level().addFreshEntity(w);
                w.wake(p);
            });
            ctx.waitTicks(200);
            String after = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                Collective.cryNow = false;
                var near = p.level().getEntitiesOfClass(net.lal.backrooms.collective.WallflowerEntity.class, new AABB(p.blockPosition()).inflate(40));
                String out = (Sanity.get(p) > 50.5 ? "" : "sanity " + Sanity.get(p) + "; ") + (p.getHealth() < p.getMaxHealth() ? "hurt; " : "") + (Collective.cries > 0 ? "crying; " : "")
                        + (near.stream().anyMatch(e -> e.getTarget() != null) ? "still being hunted; " : "") + (near.stream().anyMatch(e -> Collective.inFirstRoom(p.level(), e.blockPosition())) ? "it came in; " : "");
                near.forEach(net.minecraft.world.entity.Entity::discard);
                return out;
            });
            check(after.isEmpty(), "in the first room: " + after);

            // ---- the little room: one to a world
            BlockPos q1 = new BlockPos(one[0] + 4, Gen.MAIN + 1, one[1] + 4), q2 = new BlockPos(two[0] + 4, Gen.MAIN + 1, two[1] + 4);
            int dropped = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                check(p.level().getBlockState(q1).is(CollectiveBlocks.LITTLE_ROOM), "nothing on its floor");
                p.gameMode.destroyBlock(q1);
                return p.level().getEntitiesOfClass(ItemEntity.class, new AABB(q1).inflate(3)).stream().mapToInt(e -> e.getItem().is(CollectiveBlocks.LITTLE_ROOM.asItem()) ? e.getItem().getCount() : 0).sum()
                        + p.getInventory().countItem(CollectiveBlocks.LITTLE_ROOM.asItem());
            });
            check(dropped == 1, "taking it gave " + dropped);
            server.runCommand("gamemode creative @p");
            go(ctx, sp, server, two[2] + .5, two[1] + .5, 0, 14);
            ctx.waitTicks(60);
            boolean gone = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                boolean out = L.getBlockState(q2).isAir();
                L.setBlockAndUpdate(q2, CollectiveBlocks.LITTLE_ROOM.defaultBlockState());                     // (one somebody has put back)
                return out;
            });
            check(gone, "there's a second one behind another of its doors");
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> Collective.level(s).getBlockState(q2).is(CollectiveBlocks.LITTLE_ROOM)), "one put down again by hand was taken away");
            System.out.println("[first room] all good: " + (char) ('A' + bx) + "-" + bz);
        } finally {
            net.lal.backrooms.Level0Dimension.paused = false;
        }
    }

    /** The line of a note that begins one of two ways. */
    private static String line(String all, String a, String b) {
        for (String l : all.split("\n")) if (l.startsWith(a) || l.startsWith(b)) return l;
        return "";
    }

    private static void go(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, double x, double z, int yaw, int pitch) {
        ctx.runOnClient(mc -> { mc.options.renderDistance().set(6); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %d %.2f %d %d", x, Gen.MAIN + 1, z, yaw, pitch));
        ctx.waitTicks(20);
        sp.getConnection().waitForChunksRender(false, 2400);
        ctx.waitTicks(20);
    }

    private static void snap(ClientGameTestContext ctx, String name) { ctx.takeScreenshot(TestScreenshotOptions.of("first_" + name).withSize(1280, 720)); }

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
