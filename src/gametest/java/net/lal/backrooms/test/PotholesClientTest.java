package net.lal.backrooms.test;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.potholes.DustStorm;
import net.lal.backrooms.potholes.LotBlocks;
import net.lal.backrooms.potholes.LotGen;
import net.lal.backrooms.potholes.ObeliskRooms;
import net.lal.backrooms.potholes.Potholes;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.plan.LMat;
import net.lal.backrooms.potholes.plan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The redone Potholes: the ways in and out, that the game's blocks are the plan's, the covers and the lamps; and pictures of every part of it. */
public class PotholesClientTest implements FabricClientGameTest {
    private TestSingleplayerContext sp;
    private ClientGameTestContext ctx;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        this.ctx = ctx;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        DustStorm.disabled = true;
        ctx.getInput().resizeWindow(1280, 720);
        try (TestSingleplayerContext made = ctx.worldBuilder().create()) {
            sp = made;
            var server = sp.getServer();
            server.runCommand("gamemode creative @a");
            ways();
            blocks();
            Lot lot = server.computeOnServer(s -> Potholes.lot(level(s)));
            BlockPos at = server.computeOnServer(s -> Potholes.spawnOf(level(s), 0));
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(16); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("gamemode spectator @a");
            look("road", at.getX(), Potholes.FLOOR, at.getZ(), 40, 4);
            look("road_high", at.getX(), Potholes.FLOOR + 16, at.getZ(), 130, 24);
            for (String t : new String[]{"roadworks", "flooded_lot", "obelisk_field"}) {
                BlockPos q = near(t, at);
                look(t, q.getX(), Potholes.FLOOR + 5, q.getZ(), 40, 8);
            }
            BlockPos wq = near("roadworks", at);
            Lot.Site w = lot.site(Math.floorDiv(wq.getX(), 256), Math.floorDiv(wq.getZ(), 256));
            boolean t2 = w.turned();
            look("works_over", w.x() + (t2 ? 16 : -30), Potholes.FLOOR + 13, w.z() + (t2 ? -30 : 16), t2 ? 35 : 235, 24);
            look("works_digger", w.x() + (t2 ? 8 : 16), Potholes.FLOOR + 1, w.z() + (t2 ? 16 : 8), t2 ? 45 : 225, 4);
            look("works_trench", w.x(), Potholes.FLOOR - 4, w.z() + 0, t2 ? 0 : 270, -6);
            look("works_edge", w.x() + (t2 ? -9 : -20), Potholes.FLOOR, w.z() + (t2 ? -20 : -9), t2 ? 20 : 250, 4);
            int[] want = new int[5];
            for (Lot.Thing th : lot.things(at.getX() - 220, at.getZ() - 220, at.getX() + 220, at.getZ() + 220)) {
                int k = th.y() < Lot.ROAD - 20 ? 4 : th.what() == Lot.What2.WRECK ? th.pose() & 3 : th.what() == Lot.What2.POST && th.pose() == 1 ? 3 : -1;
                if (k < 0 || want[k]++ > 0) continue;
                look("fell_" + new String[]{"wheels", "roof", "nose", "post", "deep"}[k], th.x() + (k == 4 ? 9 : 4), k == 4 ? th.y() + 5 : Potholes.FLOOR + 1, th.z() + (k == 4 ? 9 : 4), 135, k == 4 ? 20 : 48);
            }
            System.out.println("[potholes] fell in: " + java.util.Arrays.toString(want) + " (wheels, roof, nose, lit posts, down the giants)");
            BlockPos f = near("flooded_lot", at);
            look("flooded_low", f.getX(), Potholes.FLOOR + .3, f.getZ(), 200, 0);
            BlockPos sink = near("sinkhole", at);
            Lot.Sink s = lot.sink(Math.floorDiv(sink.getX(), 256), Math.floorDiv(sink.getZ(), 256));
            look("sinkhole", s.x(), Potholes.FLOOR + 10, s.z() + s.r() + 14, 180, 32);
            look("sinkhole_in", s.x(), Potholes.FLOOR - 34, s.z() + s.r() * .4, 180, 2);
            look("sinkhole_floor", s.x(), Lot.OLD + 2, s.z(), 90, -8);
            BlockPos old = near("older_road", at);
            look("older_road", old.getX(), old.getY(), old.getZ(), 90, 0);
            BlockPos ladder = near("ladder", at);
            look("cover", ladder.getX() + 2, Potholes.FLOOR, ladder.getZ() + 2, 135, 40);
            look("drain_node", ladder.getX() + 3, Lot.DRAIN + 1, ladder.getZ() + 3, 135, 0);
            for (int k = 0; k < 2; k++) {
                boolean cave = k == 1;
                Lot.Edge e = null;
                for (int i = 0; i < 9 && e == null; i++) for (Lot.Edge x : lot.edges(Math.floorDiv(at.getX(), 256) + i % 3, Math.floorDiv(at.getZ(), 256) + i / 3)) if (x.cave() == cave && !x.bend()) e = x;
                int[] leg = {e.a().x(), e.a().z(), e.a().x(), e.b().z()};
                look(cave ? "cave" : "drain", leg[0], Lot.DRAIN + 1, (leg[1] + leg[3]) / 2, e.b().z() > e.a().z() ? 0 : 180, 0);
            }
            for (int i = 0, seen = 0; i < 40 && seen < 1; i++) {
                Lot.Node n = lot.node(Math.floorDiv(at.getX(), 64) + i % 8, Math.floorDiv(at.getZ(), 64) + i / 8);
                if (n != null && n.up() == Lot.Up.HOLE) { seen++; look("broken_through", n.x() + 9, Potholes.FLOOR + 5, n.z() + 9, 135, 42); look("broken_through_below", n.x() + 4, Lot.DRAIN + 1, n.z(), 90, -30); }
            }
            BlockPos hollow = near("hollow_obelisk", at);
            Lot.Obelisk o = null;
            for (Lot.Obelisk x : lot.obelisks(hollow.getX() - 3, hollow.getZ() - 3, hollow.getX() + 3, hollow.getZ() + 3)) if (x.hollow()) o = x;
            Direction d = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[o.door()];
            look("hollow_obelisk", hollow.getX() + d.getStepX() * 7, Potholes.FLOOR, hollow.getZ() + d.getStepZ() * 7, d.getOpposite().toYRot(), -20);
            System.out.println("[potholes] pictures done");
        } finally {
            DustStorm.disabled = false;
        }
    }

    private void ways() {
        var server = sp.getServer();
        BlockPos a = new BlockPos(8, 150, 8), b = new BlockPos(20, 150, 8);
        for (BlockPos g : new BlockPos[]{a, b}) {
            server.runOnServer(s -> {
                ServerLevel w = s.overworld();
                ServerPlayer p = player(s);
                p.teleportTo(w, 8.5, 151, 8.5, java.util.Set.of(), 0f, 0f, false);
                w.setBlockAndUpdate(g, BackroomsMod.POTHOLES_GENERATOR.defaultBlockState());
                use(w, g, p);
                int n = g == a ? 0 : 1;
                check(p.level() == level(s), "a generator leads into the Potholes");
                check(p.blockPosition().equals(Potholes.spawnOf(level(s), n)), "to a place of its own (" + p.blockPosition().toShortString() + ")");
                check(w.getBlockState(g).is(BackroomsMod.POTHOLES_MANHOLE), "and leaves a manhole");
                ServerLevel L = level(s);
                BlockPos at = p.blockPosition(), out = Potholes.exitOf(L, n);
                check(L.getBlockState(at).isAir() && L.getBlockState(at.above()).isAir() && !L.getBlockState(at.below()).getCollisionShape(L, at.below()).isEmpty(), "there's ground there");
                check(L.getBlockState(out).is(BackroomsMod.POTHOLES_MANHOLE), "and a manhole beside it (" + L.getBlockState(out) + ")");
                use(L, out, p);
                check(p.level() == w && p.blockPosition().distManhattan(g) <= 2, "which goes back up where you came from");
                use(w, g, p);
                check(p.level() == L && p.blockPosition().equals(at), "the first manhole goes down to the same place again, for anybody");
            });
            ctx.waitTicks(5);
        }
        server.runOnServer(s -> {
            double far = Math.sqrt(Potholes.spawnOf(level(s), 0).distSqr(Potholes.spawnOf(level(s), 1)));
            check(far > 3000, "two generators come out far apart (" + (int) far + " blocks)");
            java.util.Set<BlockPos> all = new java.util.HashSet<>();
            for (int i = 0; i < 60; i++) all.add(Potholes.spawnOf(level(s), i));
            check(all.size() == 60, "sixty ways in, sixty places");
            ServerPlayer p = player(s);
            BlockPos rare = Potholes.nearest(level(s), "manhole", p.blockPosition());
            check(level(s).getBlockState(rare).is(BackroomsMod.POTHOLES_MANHOLE), "one of the rare manholes is where it should be (" + rare.toShortString() + ")");
            use(level(s), rare, p);
            check(p.level().dimension() == net.lal.backrooms.level1.Level1.KEY, "and leads into the Parking Lot");
            BlockPos stair = Potholes.nearest(level(s), "stair_shaft", rare);
            check(level(s).getBlockState(stair).is(net.lal.backrooms.collective.CollectiveBlocks.SHAFT), "a stair-shaft is where it should be (" + stair.toShortString() + ")");
        });
    }

    /** The game's blocks against the plan's, and what can be used. */
    private void blocks() {
        sp.getServer().runOnServer(s -> {
            ServerLevel L = level(s);
            Lot lot = Potholes.lot(L);
            BlockPos at = Potholes.spawnOf(L, 0);
            long wrong = 0, n = 0;
            for (int c = 0; c < 12; c++) {
                int x0 = (at.getX() >> 4) * 16 + (c % 4) * 48, z0 = (at.getZ() >> 4) * 16 + (c / 4) * 64;
                Lot.Piece p = lot.piece(x0, z0, 16, 16);
                for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) for (int y = 0; y < Lot.H; y++) {
                    BlockState is = L.getBlockState(new BlockPos(x, y, z)), want = LotGen.state(p.get(x, y, z));
                    n++;
                    if (is != want && LMat.of(p.get(x, y, z)) != LMat.THING && !lot.obelisks(x - 2, z - 2, x + 2, z + 2).stream().anyMatch(Lot.Obelisk::hollow)) wrong++;
                }
            }
            check(wrong == 0, "the game's blocks are the plan's (" + wrong + " of " + n + " wrong)");
            BlockPos lid = Potholes.nearest(L, "ladder", at).west().below();
            check(L.getBlockState(lid).is(LotBlocks.COVER) && !L.getBlockState(lid).getCollisionShape(L, lid).isEmpty(), "a ladder has a cover you can walk on");
            use(L, lid, player(s));
            check(L.getBlockState(lid).getValue(LotBlocks.OPEN) && L.getBlockState(lid.below()).is(BackroomsMod.POTHOLES_LADDER), "that lifts, with the ladder under it");
            int lit = 0, dead = 0;
            for (Lot.Lamp l : lot.lamps(at.getX() - 100, at.getZ() - 100, at.getX() + 100, at.getZ() + 100)) {
                BlockState h = L.getBlockState(new BlockPos(l.x(), Lot.ROAD + Lot.TALL, l.z()));
                check(h.is(LotBlocks.POST_LAMP) && h.getValue(LotBlocks.LIT) != l.dead(), "a street lamp stands at " + l);
                if (l.dead()) dead++; else lit++;
            }
            check(lit > 10, lit + " street lamps lit, " + dead + " dead, within 100 blocks");
        });
    }

    private BlockPos near(String thing, BlockPos at) {
        return sp.getServer().computeOnServer(s -> {
            BlockPos q = Potholes.nearest(level(s), thing, at);
            check(q != null, "there's a " + thing);
            return q;
        });
    }

    private void look(String name, double x, double y, double z, double yaw, double pitch) {
        sp.getServer().runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %.1f %.1f %.1f %.1f %.1f", x + .5, y, z + .5, yaw, pitch));
        ctx.waitTicks(10);
        try { sp.getConnection().waitForChunksRender(false, 2400); } catch (AssertionError e) { System.out.println("[potholes] " + name + ": still drawing"); }
        ctx.waitTicks(25);
        ctx.takeScreenshot(TestScreenshotOptions.of("ph_" + name).disableCounterPrefix());
    }

    private static void use(ServerLevel L, BlockPos at, ServerPlayer p) { L.getBlockState(at).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)); }
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static ServerLevel level(MinecraftServer s) { return s.getLevel(PotholesData.DIMENSION); }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("[potholes] " + msg);
    }
}
