package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.IndustrialLampBlock;
import net.lal.backrooms.fisher_mill.MillLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The Fisher Mill's plan as built: every floor from the basement to 15 can be walked to, by both ways
 * to floor 5; each stair joins only its own floors; nobody can get out of it or onto a roof; no lamp
 * works; the grate is dry and can be reached; and mills saved before this layout keep their own numbers.
 */
public class MillPlanClientTest implements FabricClientGameTest {
    private static FisherMillGenerator.Mill mill;
    private static int shot;

    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        oldMills();
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            for (int k = 0; k < 6; k++) {
                int kk = k;
                w.getServer().runOnServer(s -> {
                    ServerLevel L = FisherMillPortal.millLevel(s);
                    long t = System.nanoTime();
                    mill = FisherMillGenerator.generate(L, new BlockPos(kk * 512, 40, 3000), Direction.EAST, RandomSource.create(77 + kk));
                    BackroomsMod.LOGGER.info("[mill-plan] mill {} built in {} ms", kk, (System.nanoTime() - t) / 1_000_000);
                    if (mill == null) throw new AssertionError("no room for a mill");
                    checks(L);
                });
                c.waitTicks(5);
            }
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.SPECTATOR);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, -1));
            });
            c.getInput().resizeWindow(1280, 800);
            c.runOnClient(m -> { if (!m.gui.hud.isHidden()) m.gui.hud.toggle(); });
            views(c, w);
            closeUps(c, w);
        }
    }

    /** x, y (feet), z, then what's looked at. */
    private static final Object[][] VIEWS = {
            {"stair_a", 26.5, 1., 40.2, 30., 3.5, 36.}, {"stair_a_up", 32.3, 6., 40.3, 27., 7., 36.5}, {"stair_b", 70.3, 16., 47.6, 77., 18.5, 46.6},
            {"stair_c", 141.4, 1., 64.3, 146., 4., 60.}, {"stair_c_well", 141.4, 36., 61.4, 146., 31., 63.}, {"stair_c_basement", 141.4, -6., 63.6, 146., -3., 60.},
            {"stair_d", 90.3, 26., 74.3, 97., 28.5, 73.}, {"stair_e", 119.4, 26., 52.3, 125., 29., 48.5},
            {"floor1_hall", 36.5, 1., 28.5, 70., 2.5, 42.}, {"floor6_hall", 82.5, 26., 40.5, 110., 27.5, 64.}, {"floor11_hall", 82.5, 51., 40.5, 125., 52., 80.},
            {"basement", 137.5, -6., 62.9, 120., -5., 62.}, {"floor1_way_in", 2.5, 1., 62.5, 14., 2.3, 62.5}};

    private static void views(ClientGameTestContext c, TestSingleplayerContext w) {
        for (Object[] v : VIEWS) {
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                BlockPos m = mill.min();
                double x = (double) v[1], y = (double) v[2], z = (double) v[3];
                double dx = (double) v[4] - x, dy = (double) v[5] - y - 1.62, dz = (double) v[6] - z;
                p.teleportTo(FisherMillPortal.millLevel(s), m.getX() + x, m.getY() + y, m.getZ() + z, Set.of(),
                        (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), false);
            });
            c.waitTicks(shot == 0 ? 80 : 20);
            w.getConnection().waitForChunksRender();
            c.takeScreenshot(String.format("millplan_%02d_%s", shot++, v[0]));
        }
    }

    /** Every kind of thing left behind has to be in the mill, and gets its picture taken from three blocks off; so do the machines and the pipes. */
    private static void closeUps(ClientGameTestContext c, TestSingleplayerContext w) {
        java.util.Map<String, double[]> at = new java.util.TreeMap<>();
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            BlockPos m = mill.min(), q = m.offset(150, 78, 125);
            RandomSource r = RandomSource.create(5);
            java.util.Map<String, Integer> seen = new java.util.TreeMap<>(), all = new java.util.TreeMap<>();
            for (BlockPos p : BlockPos.betweenClosed(m.below(8), q)) {
                net.minecraft.world.level.block.state.BlockState b = L.getBlockState(p);
                if (b.isAir()) continue;
                String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
                all.merge(id, 1, Integer::sum);
                if (b.is(net.lal.backrooms.fisher_mill.MillBlocks.FIXTURE)) id = String.format("fixture_%02d", b.getValue(net.lal.backrooms.fisher_mill.MillFixture.KIND));
                else if (b.is(BackroomsMod.GRAFFITI_DECAL)) { if (b.getValue(net.lal.backrooms.fisher_mill.GraffitiDecalBlock.OFFSET) != 8) continue; id = "column_words"; }
                else if (!id.matches("fisher_mill_(blower|roller_mill|sifter|purifier|hopper|filing_cabinet|chair|forklift|drum|bag_packer|gearbox|sliding_door|door_trim|fallen_tape|corrugated_tagged_1|moss_carpet|moss_drape|hanging_moss|momo_poster|crawl_hole)|mill_(spout|cream_spout|sloping_duct|ribbed_tube|cream_pipe|teal_pipe|white_duct)")) continue;
                int n = seen.merge(id, 1, Integer::sum);
                if (at.containsKey(id) && r.nextInt(n) > 0) continue;                      // any of them, evenly
                for (int t = 0; t < 36; t++) {
                    double a = r.nextDouble() * Math.PI * 2, x = p.getX() + .5 + Math.cos(a) * (3.2 - t * .06), z = p.getZ() + .5 + Math.sin(a) * (3.2 - t * .06);
                    int fy = m.getY() + (p.getY() - m.getY() < 0 ? -7 : Math.floorDiv(p.getY() - m.getY(), 5) * 5) + 1;
                    Vec3 eye = new Vec3(x, fy + 1.62, z), to = Vec3.atCenterOf(p);
                    BlockPos feet = BlockPos.containing(x, fy, z);
                    if (!L.getBlockState(feet).isAir() || !L.getBlockState(feet.above()).isAir()) continue;
                    net.minecraft.world.phys.BlockHitResult hit = L.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                    if (!hit.getBlockPos().equals(p) && hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                    at.put(id, new double[]{x, fy, z, to.x, to.y, to.z});
                    break;
                }
            }
            BackroomsMod.LOGGER.info("[mill-plan] left behind: {}", seen);
            BackroomsMod.LOGGER.info("[mill-plan] every block: {}", all);
            for (int k = 0; k <= 16; k++) if (!seen.containsKey(String.format("fixture_%02d", k))) throw new AssertionError("nothing of kind " + k + " in the mill");
            if (seen.getOrDefault("column_words", 0) < 20) throw new AssertionError("hardly any words on the columns: " + seen);
        });
        for (java.util.Map.Entry<String, double[]> e : at.entrySet()) {
            double[] v = e.getValue();
            w.getServer().runOnServer(s -> {
                double dx = v[3] - v[0], dy = v[4] - v[1] - 1.62, dz = v[5] - v[2];
                s.getPlayerList().getPlayers().getFirst().teleportTo(FisherMillPortal.millLevel(s), v[0], v[1], v[2], Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), false);
            });
            c.waitTicks(12);
            w.getConnection().waitForChunksRender();
            c.takeScreenshot(String.format("millplan_%02d_%s", shot++, e.getKey()));
        }
    }

    /** Whether whoever's walking can slide a door: you can, Momo can't. */
    private static boolean hands = true;

    private static boolean free(ServerLevel L, BlockPos p) {
        var st = L.getBlockState(p);
        if (hands && st.getBlock() instanceof net.lal.backrooms.fisher_mill.SlidingDoorBlock && !st.getValue(net.lal.backrooms.fisher_mill.SlidingDoorBlock.STUCK)) return true;       // it slides
        if (hands && st.is(net.lal.backrooms.fisher_mill.MillYards.FLOUR)) return true;                                // you dig
        var shape = st.getCollisionShape(L, p);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.1;
    }

    private static boolean stand(ServerLevel L, BlockPos p) {
        return free(L, p) && free(L, p.above()) && !free(L, p.below());
    }

    /** Everywhere you can walk to, in the plan's own numbers, without going through the stairs named. */
    static Set<BlockPos> walk(ServerLevel L, FisherMillGenerator.Mill m, BlockPos from, String shut) {
        Set<BlockPos> seen = new java.util.HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        BlockPos o = m.min();
        seen.add(from);
        todo.add(from);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d), to = null;
                if (stand(L, n)) to = n;
                else if (stand(L, n.above()) && free(L, p.above(2))) to = n.above();
                else if (free(L, n) && free(L, n.above())) {
                    BlockPos q = n.below();
                    while (q.getY() > o.getY() - 14 && free(L, q) && !stand(L, q)) q = q.below();
                    if (stand(L, q)) to = q;
                }
                if (to == null) continue;
                int x = to.getX() - o.getX(), z = to.getZ() - o.getZ();
                if (x < 0 || z < 0 || x >= MillLayout.W || z >= MillLayout.D) throw new AssertionError("walked out of the mill at " + x + " " + (to.getY() - o.getY()) + " " + z);
                boolean no = false;
                for (MillLayout.Stair s : MillLayout.STAIRS) if (shut.indexOf(s.id()) >= 0 && s.has(x, z) && to.getY() - o.getY() > s.y0() && to.getY() - o.getY() < s.y1()) no = true;
                if (!no && seen.add(to)) todo.add(to);
            }
        }
        return seen;
    }

    private static int floorOf(BlockPos p) {
        int y = p.getY() - mill.min().getY();
        return y < 0 ? 0 : y / MillLayout.FH + 1;
    }

    private static void checks(ServerLevel L) {
        BlockPos o = mill.min(), start = mill.innerHole().east();
        Set<BlockPos> all = walk(L, mill, start, "");
        Map<Integer, int[]> per = new HashMap<>();
        for (MillLayout.Room r : MillLayout.ROOMS) {
            if (r.floor() == 0) continue;
            int n = 0, got = 0;
            for (int x = r.x0(); x <= r.x1(); x++)
                for (int z = r.z0(); z <= r.z1(); z++) {
                    BlockPos p = o.offset(x, r.y() + 1, z);
                    if (!stand(L, p)) continue;
                    n++;
                    if (all.contains(p)) got++;
                }
            int[] f = per.computeIfAbsent(r.floor(), k -> new int[2]);
            f[0] += got;
            f[1] += n;
            if (n == 0 || got == 0) throw new AssertionError("floor " + r.floor() + ": nobody can get into " + r.id() + " (" + n + " places to stand)");
        }
        StringBuilder sb = new StringBuilder();
        for (var e : per.entrySet()) {
            sb.append(' ').append(e.getKey()).append(':').append(e.getValue()[0] * 100 / e.getValue()[1]).append('%');
            if (e.getValue()[0] * 100 < e.getValue()[1] * 85) throw new AssertionError("floor " + e.getKey() + " is mostly cut off");
        }
        long basement = all.stream().filter(p -> floorOf(p) == 0).count();
        BackroomsMod.LOGGER.info("[mill-plan] can be walked:{}; {} spots in the basement; {} in all", sb, basement, all.size());
        if (basement < 5000) throw new AssertionError("hardly any of the basement can be reached: " + basement);

        // both ways up to floor 5, and no third
        String ways = "";
        for (String shut : new String[]{"C", "AB", "BC", "AC"}) {
            boolean five = walk(L, mill, start, shut).stream().anyMatch(p -> floorOf(p) == 5 && p.getY() == o.getY() + MillLayout.floorY(5) + 1 && MillLayout.roomAt(5, p.getX() - o.getX(), p.getZ() - o.getZ()) != null);
            ways += " without " + shut + ": " + five + ";";
            if (five != (shut.equals("C") || shut.equals("AB"))) throw new AssertionError("floor 5 with stair " + shut + " shut: " + five);
        }
        BackroomsMod.LOGGER.info("[mill-plan] floor 5{}", ways);

        // each stair opens only onto its own floors
        Map<Character, Set<Integer>> want = Map.of('A', Set.of(1, 2, 3, 4), 'B', Set.of(4, 5), 'D', Set.of(6, 7), 'E', Set.of(6, 7),
                'C', new TreeSet<>(java.util.stream.IntStream.rangeClosed(0, 15).boxed().toList()));
        for (MillLayout.Stair s : MillLayout.STAIRS) {
            Set<Integer> got = new TreeSet<>();
            for (int x = s.x0() - 1; x <= s.x1() + 1; x++)
                for (int z = s.z0() - 1; z <= s.z1() + 1; z++) {
                    if (s.has(x, z) || (x < s.x0() || x > s.x1()) && (z < s.z0() || z > s.z1())) continue;
                    for (int y = s.y0() + 1; y < s.y1(); y++) if (all.contains(o.offset(x, y, z))) got.add(floorOf(o.offset(x, y, z)));
                }
            if (!got.equals(want.get(s.id()))) throw new AssertionError("Stair " + s.id() + " opens onto " + got);
        }

        // nobody gets anywhere that isn't a room; and Momo can walk from her door to the top, and all through the wing
        FisherMills mills = FisherMills.get(L);
        for (BlockPos p : all) if (!mills.inRoom(p)) throw new AssertionError("walked to somewhere that isn't in the mill's rooms: " + p.subtract(o));
        for (int[] a : new int[][]{{40, 21, 40}, {100, 76, 60}, {5, 21, 30}, {145, 76, 80}, {60, 30, 10}, {10, 2, 10}})
            if (mills.inRoom(o.offset(a[0], a[1], a[2]))) throw new AssertionError("a roof counts as a room at " + a[0] + " " + a[1] + " " + a[2]);
        hands = false;
        Set<BlockPos> hers = walk(L, mill, mill.denDoor().door().north(), "");
        hands = true;
        if (hers.stream().noneMatch(p -> floorOf(p) == 15) || hers.stream().noneMatch(p -> floorOf(p) == 1 && p.getX() - o.getX() < 34)) throw new AssertionError("Momo can't walk from her den to the top, or through the wing");

        int lit = 0, grates = 0, water = 0;
        for (BlockPos p : BlockPos.betweenClosed(mill.basementMin(), mill.max())) {
            var st = L.getBlockState(p);
            if (st.is(BackroomsMod.INDUSTRIAL_LAMP) && st.getValue(IndustrialLampBlock.LIT) || st.is(BackroomsMod.FISHER_MILL_BULB)) lit++;
            if (st.is(BackroomsMod.SEWER_GRATE)) grates++;
            if (!st.getFluidState().isEmpty()) water++;
        }
        if (lit > 0) throw new AssertionError(lit + " lamps work");
        if (grates != 1 || water > 0) throw new AssertionError(grates + " grates, " + water + " blocks of water");
        BlockPos g = mill.sewerGrate();
        if (!all.contains(g) && !all.contains(g.above())) {
            boolean beside = false;
            for (Direction d : Direction.Plane.HORIZONTAL) beside |= all.contains(g.relative(d));
            if (!beside) throw new AssertionError("nobody can get to the grate");
        }
        if (L.getBlockState(g).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) throw new AssertionError("the grate is under water");
        if (g.getX() - o.getX() >= 140 && g.getZ() - o.getZ() >= 59 && g.getZ() - o.getZ() <= 65) throw new AssertionError("the grate is in the stairwell");
    }

    /** A mill saved by Beta 1.2 (fourteen numbers): its den door and both its basements are where they were. */
    private static void oldMills() {
        List<Integer> old = List.of(1000, 41, 7, 5, 1001, 41, 62, 5, 1000, 26, 0, 1149, 110, 124);
        var json = new com.google.gson.JsonArray();
        var one = new com.google.gson.JsonArray();
        old.forEach(one::add);
        json.add(one);
        FisherMills m = FisherMills.TYPE.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        if (!m.denDoors().equals(List.of(new BlockPos(1012, 34, 103)))) throw new AssertionError("an old mill's den door moved to " + m.denDoors());
        if (!m.inRoom(new BlockPos(1050, 28, 50)) || !m.inRoom(new BlockPos(1050, 100, 10))) throw new AssertionError("an old mill's rooms don't count");
        var back = FisherMills.TYPE.codec().encodeStart(JsonOps.INSTANCE, m).getOrThrow();
        if (!back.equals(json)) throw new AssertionError("an old mill was rewritten: " + back);
    }
}
