package net.lal.backrooms.test;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.potholes.Collapses;
import net.lal.backrooms.potholes.DustStorm;
import net.lal.backrooms.potholes.LotBlocks;
import net.lal.backrooms.potholes.ObeliskItems;
import net.lal.backrooms.potholes.ObeliskRooms;
import net.lal.backrooms.potholes.Potholes;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.plan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The redone Potholes, stages 6 and 7: a picture of every kind of obelisk room, the stair that meets itself, the road giving way, and the lamps before a storm. */
public class PotholesRoomsClientTest implements FabricClientGameTest {
    private ClientGameTestContext ctx;
    private TestSingleplayerContext sp;

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        DustStorm.disabled = true;
        Collapses.disabled = true;
        try (TestSingleplayerContext made = ctx.worldBuilder().create()) {
            sp = made;
            var server = sp.getServer();
            server.runCommand("gamemode spectator @a");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(8); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            Lot lot = server.computeOnServer(s -> Potholes.lot(level(s)));
            BlockPos at = server.computeOnServer(s -> Potholes.spawnOf(level(s), 0));
            Map<Integer, int[]> seen = new HashMap<>();
            Map<Integer, Integer> many = new HashMap<>();
            int hollow = 0;
            for (Lot.Obelisk o : lot.obelisks(at.getX() - 900, at.getZ() - 900, at.getX() + 900, at.getZ() + 900)) if (o.hollow()) {
                hollow++;
                for (int[] q : ObeliskRooms.of(lot, o).rooms) {
                    many.merge(q[3], 1, Integer::sum);
                    if (!seen.containsKey(q[3]) || q[5] > seen.get(q[3])[5]) seen.put(q[3], q);
                }
            }
            StringBuilder b = new StringBuilder();
            for (var e : many.entrySet()) b.append(ObeliskRooms.ROOM_NAMES[e.getKey()]).append(' ').append(e.getValue()).append(", ");
            System.out.println("[rooms] " + hollow + " hollow obelisks: " + b);
            for (int k = 0; k < ObeliskRooms.ROOM_NAMES.length; k++) check(seen.containsKey(k), "there's a room of the kind " + ObeliskRooms.ROOM_NAMES[k]);
            quarters(lot);
            stair(seen.get(ObeliskRooms.ROOM_STAIR));
            collapse(lot, at);
            lamps(lot, at);
            server.runCommand("gamemode spectator @a");
            for (int[] q : seen.values()) {
                double half = (q[5] - 1) / 2.0;
                boolean sand = q[3] == ObeliskRooms.ROOM_SAND;
                if (ObeliskRooms.ROOM_NAMES[q[3]].equals("entry") || ObeliskRooms.ROOM_NAMES[q[3]].equals("embers")) half -= 1;       // (there's stone in their corners)
                if (sand) sp.getServer().runOnServer(s -> {                                    // dig a way in to look from, as a player would
                    for (BlockPos b2 : BlockPos.betweenClosed(q[0], Lot.ROAD + q[1], q[2], q[0] + q[5] / 2, Lot.ROAD + q[1] + 3, q[2] + q[5] / 2))
                        if (level(s).getBlockState(b2).is(LotBlocks.DUST)) level(s).setBlockAndUpdate(b2, Blocks.AIR.defaultBlockState());
                });
                look(ObeliskRooms.ROOM_NAMES[q[3]], q[0] + half - .1, Lot.ROAD + q[1] + (q[3] == ObeliskRooms.ROOM_STAIR ? 6 : 1.5), q[2] + half - .1, 135, q[3] == ObeliskRooms.ROOM_STAIR ? 10 : 12);
                String walls = walls(q);
                System.out.println("[rooms] " + ObeliskRooms.ROOM_NAMES[q[3]] + " at " + q[0] + " " + (Lot.ROAD + q[1]) + " " + q[2] + ", " + q[5] + " wide: gaps in its walls, open cells inside: " + walls);
                check(walls.startsWith("0,") && !walls.endsWith(",0"), "the room has all its walls and an inside");
            }
            System.out.println("[rooms] pictures done");
        } finally {
            DustStorm.disabled = false;
            Collapses.disabled = false;
        }
    }

    /** Is a room all really there: "gaps in its ring of wall, open cells inside". */
    private String walls(int[] q) {
        return sp.getServer().computeOnServer(s -> {
            int n = q[5], x0 = q[0] - (n - 1) / 2, z0 = q[2] - (n - 1) / 2, y = Lot.ROAD + q[1] + (q[1] == 1 ? 4 : 2), holes = 0, open = 0;
            for (int x = x0 - 1; x <= x0 + n; x++) for (int z = z0 - 1; z <= z0 + n; z++) {
                boolean ring = x == x0 - 1 || x == x0 + n || z == z0 - 1 || z == z0 + n, solid = level(s).getBlockState(new BlockPos(x, y, z)).isSolidRender();
                if (ring && !solid) holes++;
                if (!ring && !solid) open++;
            }
            return holes + "," + open;
        });
    }

    /** Hollow obelisks are hollow whichever side of nought they stand. */
    private void quarters(Lot lot) {
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int ax = sx * 700, az = sz * 700, n = 0;
            for (Lot.Obelisk o : lot.obelisks(ax - 200, az - 200, ax + 200, az + 200)) if (o.hollow() && n < 2) {
                int[] q = ObeliskRooms.of(lot, o).rooms.getLast();                                      // (the shrine, always at the top)
                String w = walls(q);
                System.out.println("[rooms] a hollow obelisk at " + q[0] + ", " + q[2] + ": " + w);
                check(w.startsWith("0,") && !w.endsWith(",0"), "it's hollow in the quarter " + sx + "," + sz);
                n++;
            }
            check(n > 0, "there's a hollow obelisk in the quarter " + sx + "," + sz);
        }
    }

    /** Up it, past the second turn, you're a turn lower; and down it you come to the bottom. */
    private void stair(int[] q) {
        var server = sp.getServer();
        server.runCommand("gamemode survival @a");
        go(q[0] + 2, Lot.ROAD + q[1] + 10, q[2] + 1, 0, 0);
        ctx.waitTicks(20);
        double y = server.computeOnServer(s -> player(s).getY()) - Lot.ROAD - q[1];
        check(Math.abs(y - 6) < .3, "climbing the stair puts you a turn lower (" + y + " up it)");
        go(q[0] + 2, Lot.ROAD + q[1] + 2, q[2] + 1, 0, 0);
        ctx.waitTicks(20);
        double z = server.computeOnServer(s -> player(s).getY()) - Lot.ROAD - q[1];
        check(Math.abs(z - 2) < .3, "and near the bottom it leaves you alone (" + z + ")");
    }

    private void collapse(Lot lot, BlockPos from) {
        var server = sp.getServer();
        server.runCommand("gamemode creative @a");
        BlockPos spot = null;
        for (int k = 0; k < 60 && spot == null; k++) {
            int x = from.getX() + (k % 8 - 4) * 32, z = from.getZ() + (k / 8 - 4) * 32;
            BlockPos q = null;
            for (int dx = 0; dx < 32 && q == null; dx++) for (int dz = 0; dz < 32; dz += 3) if (lot.overTunnel(x + dx, z + dz) && lot.depth(x + dx, z + dz) == 0) { q = new BlockPos(x + dx, Potholes.FLOOR, z + dz); break; }
            if (q == null) continue;
            BlockPos w = q;
            go(q.getX(), q.getY(), q.getZ(), 0, 30);
            ctx.waitTicks(30);
            boolean ok = server.computeOnServer(s -> {
                ServerLevel L = level(s);
                BlockPos mine = w.offset(1, 0, 1).below(3);
                var was = L.getBlockState(mine);
                L.setBlockAndUpdate(mine, Blocks.OAK_PLANKS.defaultBlockState());
                boolean built = Collapses.start(L, w);
                L.setBlock(mine, was, 2);
                check(!built, "nothing gives way where somebody has built");
                ItemStack cone = new ItemStack(ObeliskItems.FOLDED_CONE);
                BlockPos g = w.offset(-6, -1, 0);
                if (L.getBlockState(g.above()).isAir() && L.getBlockState(g).isSolidRender()) {
                    player(s).setItemInHand(InteractionHand.MAIN_HAND, cone);
                    cone.useOn(new UseOnContext(player(s), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(g), Direction.UP, g, false)));
                    check(L.getBlockState(g.above()).is(LotBlocks.SET_CONE), "the cone unfolds where it's set");
                    check(!Collapses.start(L, w), "and the road round it won't give way");
                    L.removeBlock(g.above(), false);
                    System.out.println("[rooms] a cone tried");
                }
                return Collapses.start(L, w);
            });
            if (ok) spot = w;
        }
        check(spot != null, "the road can give way somewhere");
        server.runCommand("gamemode survival @a");
        server.runOnServer(s -> player(s).setHealth(20));
        ctx.waitTicks(60);
        look("creaking", spot.getX(), spot.getY(), spot.getZ(), 40, 50);
        for (int i = 0; i < 8; i++) { ctx.waitTicks(3); ctx.takeScreenshot(TestScreenshotOptions.of("pr_going_" + i).disableCounterPrefix()); }
        ctx.waitTicks(120);
        double y = server.computeOnServer(s -> player(s).getY());
        float hp = server.computeOnServer(s -> player(s).getHealth());
        check(y < Lot.DRAIN + 12 && y > Lot.DRAIN - 3, "it drops you into the tunnel (" + y + ")");
        check(hp > 0 && hp < 20, "hurt, but alive (" + hp + ")");
        server.runCommand("gamemode spectator @a");
        look("gone_below", spot.getX() + 1, Lot.DRAIN + 2, spot.getZ(), 90, -50);
        look("gone_above", spot.getX() + 8, Potholes.FLOOR + 5, spot.getZ() + 8, 135, 40);
    }

    private void lamps(Lot lot, BlockPos at) {
        var server = sp.getServer();
        server.runCommand("gamemode creative @a");
        go(at.getX(), Potholes.FLOOR, at.getZ(), 90, 0);
        ctx.waitTicks(60);
        String glass = server.computeOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ObeliskItems.STORM_GLASS));
            return ObeliskItems.STORM_GLASS.use(level(s), player(s), InteractionHand.MAIN_HAND).toString();
        });
        System.out.println("[rooms] storm glass: " + glass);
        int[] before = count(lot, at);
        look("lamps_before", at.getX(), Potholes.FLOOR + 14, at.getZ(), 90, 12);
        server.runOnServer(s -> DustStorm.start(level(s), Direction.WEST));
        ctx.waitTicks(500);
        int[] half = count(lot, at);
        look("lamps_half", at.getX(), Potholes.FLOOR + 14, at.getZ(), 90, 12);
        ctx.waitTicks(560);
        int[] after = count(lot, at);
        System.out.println("[rooms] lamps lit (west, east): " + before[0] + "," + before[1] + " then " + half[0] + "," + half[1] + " then " + after[0] + "," + after[1]);
        check(before[0] > 4 && half[0] < before[0] && half[1] == before[1] && after[0] == 0, "the lamps go out before a storm, the side it's coming from first");
        server.runOnServer(s -> DustStorm.placeFront(level(s), player(s).blockPosition(), Direction.WEST, 85));
        ctx.waitTicks(10);
        ctx.takeScreenshot(TestScreenshotOptions.of("pr_storm_far").disableCounterPrefix());
        ctx.waitTicks(28);
        ctx.takeScreenshot(TestScreenshotOptions.of("pr_storm_near").disableCounterPrefix());
        ctx.waitTicks(16);
        ctx.takeScreenshot(TestScreenshotOptions.of("pr_storm_close").disableCounterPrefix());
        server.runOnServer(s -> DustStorm.stop(level(s)));
        ctx.waitTicks(900);
        int[] again = count(lot, at);
        check(again[0] == before[0] && again[1] == before[1], "and come back on when it's over (" + again[0] + "," + again[1] + ")");
    }

    private int[] count(Lot lot, BlockPos at) {
        return sp.getServer().computeOnServer(s -> {
            int[] n = new int[2];
            for (Lot.Lamp l : lot.lamps(at.getX() - 105, at.getZ() - 105, at.getX() + 105, at.getZ() + 105)) {
                var h = level(s).getBlockState(new BlockPos(l.x(), Lot.ROAD + Lot.TALL, l.z()));
                if (h.is(LotBlocks.POST_LAMP) && h.getValue(LotBlocks.LIT)) n[l.x() < at.getX() - 30 ? 0 : 1]++;
            }
            return n;
        });
    }

    private void go(double x, double y, double z, double yaw, double pitch) {
        sp.getServer().runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %.1f %.1f %.1f %.1f %.1f", x + .5, y, z + .5, yaw, pitch));
    }

    private void look(String name, double x, double y, double z, double yaw, double pitch) {
        go(x, y, z, yaw, pitch);
        ctx.waitTicks(10);
        if (!name.equals("creaking")) {
            try { sp.getConnection().waitForChunksRender(false, 1200); } catch (AssertionError e) { System.out.println("[rooms] " + name + ": still drawing"); }
            ctx.waitTicks(20);
            if (name.equals("entry") || name.equals("embers")) {                                        // (the furthest jumps: let the client catch up)
                ctx.waitTicks(100);
                try { sp.getConnection().waitForChunksRender(false, 1200); } catch (AssertionError e) { System.out.println("[rooms] " + name + ": still drawing"); }
            }
        }
        ctx.takeScreenshot(TestScreenshotOptions.of("pr_" + name).disableCounterPrefix());
    }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static ServerLevel level(MinecraftServer s) { return s.getLevel(PotholesData.DIMENSION); }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError("not so: " + msg);
        System.out.println("[rooms] " + msg);
    }
}
