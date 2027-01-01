package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.ClockBlocks;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.ClockManEntity;
import net.lal.backrooms.clock.ClockMen;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaDen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** The Clock Dimension: the alloy in the den's chest, the crack it leaves, the flat plane with its clock guys, the way back. */
public class ClockClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void at(TestServerContext server, ClientGameTestContext ctx, String dim, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format("execute in %s run tp @p %f %f %f %f %f", dim, x, y, z, yaw, pitch));
        ctx.waitTicks(30);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("effect give @p resistance 99999 255 true");
            // ---- an old world's Clock Dimension is cleared once, and only once; somebody who was in it is stood at the XII
            String once = server.computeOnServer(s -> {
                try {
                    var L = ClockDimension.level(s);
                    Path dir = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(ClockDimension.KEY, s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)).resolve("region"), old = dir.resolve("r.77.77.mca"), keep = dir.resolve("notes.txt");
                    java.nio.file.Files.createDirectories(dir);
                    java.nio.file.Files.write(old, new byte[8192]);
                    java.nio.file.Files.write(keep, new byte[3]);
                    var d = net.lal.backrooms.clock.TownData.get(L);
                    if (d.s.version < 1) return "a new world isn't marked as done";
                    ClockDimension.rebuildOnce(s);
                    if (!java.nio.file.Files.exists(old)) return "cleared a world that was already new";
                    d.s.version = 1;                                              // (a world with the town as it was before its tunnels)
                    ClockDimension.rebuildOnce(s);
                    if (java.nio.file.Files.exists(old) || !java.nio.file.Files.exists(keep) || d.s.version != ClockDimension.CLEARS) return "not cleared as it should be: old file " + java.nio.file.Files.exists(old) + ", other file " + java.nio.file.Files.exists(keep);
                    java.nio.file.Files.delete(keep);
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    var from = p.level();
                    var at = p.position();
                    p.teleportTo(L, 300, 70, 300, java.util.Set.of(), 0f, 0f, false);
                    var m = ClockDimension.class.getDeclaredMethod("joined", ServerPlayer.class);
                    m.setAccessible(true);
                    m.invoke(null, p);
                    String o = p.blockPosition().equals(ClockDimension.arrival()) ? "ok" : "left standing at " + p.blockPosition().toShortString();
                    p.teleportTo((net.minecraft.server.level.ServerLevel) from, at.x, at.y, at.z, java.util.Set.of(), 0f, 0f, false);
                    return o;
                } catch (Exception e) { return e.toString(); }
            });
            System.out.println("[clock] an old world: " + once);
            check(once.equals("ok"), once);
            // ---- what an old ring left behind (two cracks, one on the other) closes, and takes nobody anywhere
            String ring = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos b = p.blockPosition().above(3);
                for (int k = 0; k < 2; k++) s.overworld().setBlock(b.above(k), ClockBlocks.CLOCK_CRACK.defaultBlockState(), 3);
                ClockDimension.step(p, s.overworld(), b);
                return p.level().dimension().identifier() + " " + s.overworld().getBlockState(b).isAir() + " " + s.overworld().getBlockState(b.above()).isAir();
            });
            System.out.println("[clock] an old ring's cracks: " + ring);
            check(ring.equals("minecraft:overworld true true"), "an old ring's cracks should close: " + ring);
            ctx.waitTicks(80);
            BlockPos door = server.computeOnServer(s -> OosnaDen.doorSpot(Lattice.level(s).getSeed()));
            int[] o = server.computeOnServer(s -> OosnaDen.origin(Lattice.level(s).getSeed()));
            server.computeOnServer(s -> {
                var L = Lattice.level(s);
                Lattice.ensureAround(L, door.getX(), door.getZ(), 3);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 180);
                return 0;
            });
            ctx.waitTicks(40);
            // ---- the chest outside the cage holds exactly the alloy block
            BlockPos chest = new BlockPos(o[0] + OosnaDen.SPECIAL_CHEST[0], o[1] + OosnaDen.SPECIAL_CHEST[1], o[2] + OosnaDen.SPECIAL_CHEST[2]);
            boolean has = server.computeOnServer(s -> {
                var L = Lattice.level(s);
                if (!L.getBlockState(chest).is(Blocks.CHEST) || !(L.getBlockEntity(chest) instanceof ChestBlockEntity c)) return false;
                int n = 0;
                for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(ClockBlocks.SHIELDED_ALLOY.asItem())) n += c.getItem(i).getCount();
                return n == 1;
            });
            System.out.println("[clock] chest at " + chest + " holds the alloy: " + has);
            check(has, "the chest outside the cage should hold one Shielded Anomalous Alloy");
            // ---- placed, it glows; broken by a player, it opens a crack
            BlockPos spot = door.offset(-3, 0, 1);
            boolean cracked = server.computeOnServer(s -> {
                var L = Lattice.level(s);
                L.setBlock(spot, ClockBlocks.SHIELDED_ALLOY.defaultBlockState(), 3);
                check(L.getBlockState(spot).getLightEmission() > 0, "the alloy should glow a bit");
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.gameMode.destroyBlock(spot);
                return L.getBlockState(spot).is(ClockBlocks.CLOCK_CRACK);
            });
            System.out.println("[clock] crack opened where the alloy was broken: " + cracked);
            check(cracked, "breaking the alloy should leave a crack");
            at(server, ctx, "backrooms:lattice", door.getX() - 4.5, door.getY(), door.getZ() + 1.5, -90, 0);
            shot(ctx, "990_alloy_crack");
            // ---- walking into the crack takes you to the Clock Dimension
            server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(Lattice.level(s), spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, java.util.Set.of(), 0f, 0f, false);
                return 0;
            });
            ctx.waitTicks(40);
            String dim = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString());
            System.out.println("[clock] after stepping into the crack: " + dim);
            check(dim.equals("backrooms:clock"), "the crack should lead to the Clock Dimension, but the player is in " + dim);
            boolean back = server.computeOnServer(s -> ClockDimension.level(s).getBlockState(ClockDimension.returnCrack()).is(ClockBlocks.CLOCK_CRACK));
            if (!back) System.out.println("[clock] block at the return crack: " + server.computeOnServer(s -> ClockDimension.level(s).getBlockState(ClockDimension.returnCrack()) + " / below " + ClockDimension.level(s).getBlockState(ClockDimension.returnCrack().below())));
            check(back, "a crack should stand where you arrive, leading back");
            // ---- the plane and its clock guys
            server.runCommand("gamemode creative @p");
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int k = 0; k < 3; k++) {
                    ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.TRIGGERED);
                    e.setKind(k);
                    e.setNoAi(true);
                    e.setPos(-3.2 + 3.2 * k, ClockDimension.FLOOR_Y, -552.5);
                    e.setYRot(180f);
                    e.yBodyRot = e.yHeadRot = 180f;
                    L.addFreshEntity(e);
                }
                return 0;
            });
            at(server, ctx, "backrooms:clock", 0.5, 144, -559.5, 0, 2);
            ctx.waitTicks(20);
            shot(ctx, "991_clock_guys_front");
            at(server, ctx, "backrooms:clock", 0.5, 144, -555.8, 0, 0);
            ctx.waitTicks(5);
            shot(ctx, "994_clock_guy_close");
            // one walking, seen from the side, to check the stride (frames a few ticks apart)
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (ClockManEntity e : L.getEntities(ClockMen.TYPE, x -> true)) e.discard();
                ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.TRIGGERED);
                e.setKind(0);
                e.setPos(-6.5, ClockDimension.FLOOR_Y, -551.5);
                e.setYRot(-90f);
                e.yBodyRot = e.yHeadRot = -90f;
                L.addFreshEntity(e);
                return 0;
            });
            at(server, ctx, "backrooms:clock", -1.5, 144, -555.8, 0, 0);
            for (int f = 0; f < 4; f++) {
                server.computeOnServer(s -> {
                    for (ClockManEntity e : ClockDimension.level(s).getEntities(ClockMen.TYPE, x -> true)) e.getNavigation().moveTo(12.5, 144, -551.5, 1.4);
                    return 0;
                });
                ctx.waitTicks(f == 0 ? 25 : 4);
                shot(ctx, "995_clock_walk_" + f);
            }
            server.computeOnServer(s -> {
                for (ClockManEntity e : ClockDimension.level(s).getEntities(ClockMen.TYPE, x -> true)) { e.setYRot(0f); e.yBodyRot = e.yHeadRot = 0f; }
                return 0;
            });
            ctx.waitTicks(20);
            shot(ctx, "992_clock_guys_back");
            at(server, ctx, "backrooms:clock", 0.5, 144, -559.5, 0, -4);
            shot(ctx, "993_clock_avenue");
            // wandering ones appear by themselves
            // (since 1.1.1 the people are scheduled from claimed homes, so discarded ones do not come back: keep them and wait)
            server.runCommand("gamerule advance_time true");
            server.runCommand("execute in backrooms:clock run time set 4000");
            for (int t = 0, from = server.computeOnServer(x -> x.getTickCount()); server.computeOnServer(x -> x.getTickCount()) - from < 1500 && server.computeOnServer(x -> ClockDimension.level(x).getEntities(ClockMen.TYPE, y -> true).size()) < 1; t++) ctx.waitTicks(10);
            int wild = server.computeOnServer(s -> ClockDimension.level(s).getEntities(ClockMen.TYPE, x -> true).size());
            System.out.println("[clock] clock guys wandering after 25 s: " + wild);
            check(wild >= 1, "clock guys should be about near a player (scheduled from homes since 1.1.1: fewer than the first version's three)");
            // ---- and the way back
            server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos rc = ClockDimension.returnCrack();
                p.teleportTo(ClockDimension.level(s), rc.getX() + 0.5, rc.getY(), rc.getZ() + 0.5, java.util.Set.of(), 0f, 0f, false);
                return 0;
            });
            ctx.waitTicks(40);
            String dim2 = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString());
            System.out.println("[clock] after the way back: " + dim2);
            check(dim2.equals("backrooms:lattice"), "the return crack should lead back to the Lattice, but the player is in " + dim2);
            ctx.waitTicks(100);
            check(server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString()).equals("backrooms:lattice"),
                    "the player was sent back into the Clock Dimension (a loop)");
        }
    }
}
