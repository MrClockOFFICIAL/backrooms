package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.dreamworld.DreamPockets;
import net.lal.backrooms.dreamworld.DreamRide;
import net.lal.backrooms.dreamworld.DreamWilds;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The Dreamworld's eleven rarer places: how rare they are, that you can walk to every slit in them, and the doors, the train and the balloons. */
public class DreamPlacesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;

        // ---- 1. about one in four is a new one, on the ground and wherever else you're sent
        int[] n = new int[DreamLayout.AREAS];
        for (int i = -100; i < 100; i++) for (int j = -100; j < 100; j++) n[DreamLayout.outdoor(i, j)]++;
        int fresh = n[DreamLayout.BEACH] + n[DreamLayout.MEADOW] + n[DreamLayout.BALLOONS];
        System.out.println("[dreamplaces] of 40000 regions " + fresh + " are new ones: " + java.util.Arrays.toString(n));
        check(Math.abs(fresh / 40000. - 0.25) < 0.01, "new regions: " + fresh);
        for (int a = DreamLayout.BEACH; a <= DreamLayout.BALLOONS; a++) check(n[a] > 2500, "few of " + DreamLayout.NAMES[a]);
        java.util.Random rnd = new java.util.Random(5);
        int far = 0;
        Set<Integer> seen = new HashSet<>();
        for (int k = 0; k < 20000; k++) {
            int to = DreamLayout.somewhere(rnd.nextDouble(), rnd.nextDouble(), DreamLayout.SKY);
            check(to != DreamLayout.SKY && to >= 0 && to < DreamLayout.AREAS, "somewhere: " + to);
            if (to >= DreamLayout.FIRST) far++;
            seen.add(to);
        }
        check(Math.abs(far / 20000. - 0.25) < 0.015 && seen.size() == DreamLayout.AREAS - 1, "sent somewhere new " + far + " of 20000 times, " + seen.size() + " places");

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(6); mc.options.simulationDistance().set(6); });

            // ---- 2. on foot from where you arrive to every slit of the place, over what's really there
            StringBuilder wrong = new StringBuilder();
            for (int a = DreamLayout.FIRST; a < DreamLayout.AREAS; a++) {
                final int area = a;
                List<DreamLayout.Slit> to = DreamLayout.slits().stream().filter(s -> s.area() == area).toList();
                if (to.isEmpty()) continue;
                String bad = server.computeOnServer(s -> walk(Dreamworld.level(s), DreamLayout.arrival(area), to));
                System.out.println("[dreamplaces] " + DreamLayout.NAMES[a] + ": " + bad);
                if (bad.startsWith("no way")) wrong.append(DreamLayout.NAMES[a]).append(": ").append(bad).append("; ");
                ctx.waitTicks(2);
            }
            check(wrong.isEmpty(), wrong.toString());

            // ---- 3. the doors on the beach: some go somewhere, and nowhere twice as easily as to the first eight
            int goes = 0, all = 0;
            for (int i = -60; i < 60; i++) for (int j = -60; j < 60; j++) if (DreamLayout.outdoor(i, j) == DreamLayout.BEACH)
                for (int k = 3; k < DreamWilds.DOORS; k++) {
                    int[] d = DreamWilds.door(i, j, k);
                    if (d == null) continue;
                    all++;
                    if (d[3] >= 0) goes++;
                }
            System.out.println("[dreamplaces] " + goes + " of " + all + " doors go somewhere");
            check(goes > all * 0.3 && goes < all * 0.5, goes + " of " + all + " doors go somewhere");
            int[] d = DreamWilds.door(-1, 0, 0), shut = DreamWilds.door(-1, 0, 1);
            go(ctx, server, DreamLayout.BEACH);
            tp(ctx, server, shut[0] + 0.5, 129, shut[1] + 1.5);
            check(area(server) == DreamLayout.BEACH, "the door that goes nowhere went somewhere");
            tp(ctx, server, d[0] + 0.5, 129, d[1] - 0.7);
            check(area(server) == DreamLayout.BEACH, "gone before stepping through");
            tp(ctx, server, d[0] + 0.5, 129, d[1] + 0.65);
            check(area(server) == d[3], "the first door led to " + DreamLayout.NAMES[area(server)]);

            // ---- 4. the train: get on at a station, and get off at the next
            go(ctx, server, DreamLayout.RAIL);
            waitFor(ctx, server, "the train at the first station", 4000, s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                DreamRide.Train t = near(p, DreamRide.Train.class);
                return t != null && t.getZ() < 3 && Math.floorMod(s.overworld().getGameTime(), DreamRide.Train.GO + 140) < 60;
            });
            String on = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                DreamRide.Train t = near(p, DreamRide.Train.class);
                t.interact(p, InteractionHand.MAIN_HAND, t.position());
                return p.getVehicle() == t ? "" : "not on the train";
            });
            check(on.isEmpty(), on);
            ctx.waitTicks(20);
            boolean aboard = ctx.computeOnClient(mc -> mc.player.getVehicle() instanceof DreamRide.Train);
            check(aboard, "the client doesn't know it's on the train");
            // smooth on the client: it never goes backwards and never jumps
            double[] prev = {ctx.computeOnClient(mc -> mc.player.getZ()), 0, 0};
            for (int k = 0; k < 360; k++) {
                ctx.waitTicks(1);
                double z = ctx.computeOnClient(mc -> mc.player.getZ());
                prev[1] = Math.max(prev[1], z - prev[0]);
                prev[2] = Math.min(prev[2], z - prev[0]);
                prev[0] = z;
            }
            System.out.printf(Locale.ROOT, "[dreamplaces] rode to z %.1f, at most %.2f a tick forward and %.3f back%n", prev[0], prev[1], prev[2]);
            check(prev[0] > DreamPockets.STOP - 4 && prev[1] < 1.8 && prev[2] > -0.05, "a rough ride: " + java.util.Arrays.toString(prev));
            String off = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.stopRiding();
                return p.getX() + " " + p.getY() + " " + p.getZ();
            });
            ctx.waitTicks(10);
            String stood = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                return p.getY() >= DreamPockets.DECK + 1.9 && p.getX() < DreamLayout.cx(DreamLayout.RAIL) - 2 && s.overworld() != p.level() ? "" : p.position().toString();
            });
            check(stood.isEmpty(), "got off at " + off + ", now at " + stood);

            // ---- 5. a loose balloon: get in, and it takes you somewhere else
            go(ctx, server, DreamLayout.BALLOONS);
            waitFor(ctx, server, "a loose balloon", 200, s -> near(s.getPlayerList().getPlayers().get(0), DreamRide.Balloon.class) != null);
            int hops = Dreamworld.hops;
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                DreamRide.Balloon b = near(p, DreamRide.Balloon.class);
                b.interact(p, InteractionHand.MAIN_HAND, b.position());
            });
            ctx.waitTicks(150);
            double up = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY());
            ctx.waitTicks(100);
            double higher = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY());
            check(higher > up + 15, "the balloon doesn't rise: " + up + ", " + higher);
            waitFor(ctx, server, "the balloon's end", 200, s -> Dreamworld.hops > hops);
            ctx.waitTicks(10);
            int landed = area(server);
            boolean loose = server.computeOnServer(s -> !s.getPlayerList().getPlayers().get(0).isPassenger());
            System.out.println("[dreamplaces] the balloon went up from y " + up + " by " + higher + " and led to " + DreamLayout.NAMES[landed]);
            check(landed != DreamLayout.BALLOONS && loose, "the balloon led to " + DreamLayout.NAMES[landed]);

            // a copy of one that a player rode when they left: it goes, and they're set down where you arrive
            go(ctx, server, DreamLayout.RAIL);
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                DreamRide.Train t = DreamRide.TRAIN.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
                t.snapTo(p.position());
                p.level().addFreshEntity(t);
                p.startRiding(t);
            });
            ctx.waitTicks(20);
            String set = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                int trains = p.level().getEntitiesOfClass(DreamRide.Train.class, p.getBoundingBox().inflate(700)).size();
                return p.isPassenger() || trains > 1 ? "riding: " + p.isPassenger() + ", trains: " + trains : "";
            });
            check(set.isEmpty(), set);

            // ---- 6. falling out of the sky places: somewhere else, every one
            for (int a : new int[]{DreamLayout.SKYHALL, DreamLayout.RAIL, DreamLayout.FLOAT, DreamLayout.MOON, DreamLayout.STAIRS}) {
                go(ctx, server, a);
                tp(ctx, server, DreamLayout.cx(a) + 100, 97, 0);
                check(area(server) != a, "fell from " + DreamLayout.NAMES[a] + " and stayed there");
            }
        }
    }

    private static <T extends DreamRide> T near(ServerPlayer p, Class<T> kind) {
        return p.level().getEntitiesOfClass(kind, p.getBoundingBox().inflate(150)).stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    private static void go(ClientGameTestContext ctx, TestServerContext server, int area) {
        ctx.waitTicks(45);
        server.runOnServer(s -> Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), area));
        ctx.waitTicks(50);
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z) {
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %.2f %.2f %.2f", x, y, z));
        ctx.waitTicks(8);
    }

    private static int area(TestServerContext server) {
        return server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX(), s.getPlayerList().getPlayers().get(0).getZ()));
    }

    private static void waitFor(ClientGameTestContext ctx, TestServerContext server, String what, int ticks, java.util.function.Predicate<net.minecraft.server.MinecraftServer> yes) {
        for (int k = 0; k < ticks; k += 5) {
            if (server.computeOnServer(yes::test)) return;
            ctx.waitTicks(5);
        }
        throw new AssertionError("waited in vain for " + what);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    // ------------------------------------------------------------------ on foot

    /** The top of what's in the block, in sixteenths; 0 for nothing. Doors open. */
    private static int top(ServerLevel L, BlockPos.MutableBlockPos m, int x, int y, int z) {
        BlockState s = L.getBlockState(m.set(x, y, z));
        if (s.isAir() || s.getBlock() instanceof DoorBlock) return 0;
        var shape = s.getCollisionShape(L, m);
        return shape.isEmpty() ? 0 : (int) Math.round(shape.max(Direction.Axis.Y) * 16);
    }

    /** Where feet at height {@code from} (sixteenths) end up in the next column: up a block at most, down three; or MIN_VALUE. */
    private static int step(ServerLevel L, BlockPos.MutableBlockPos m, int x, int z, int from) {
        for (int y = Math.floorDiv(from + 17, 16); y >= Math.floorDiv(from, 16) - 4; y--) {
            int t = top(L, m, x, y, z);
            if (t == 0) continue;
            int feet = y * 16 + t;
            if (feet > from + 17) return Integer.MIN_VALUE;
            if (feet < from - 48) return Integer.MIN_VALUE;
            for (int k = y + 1; k * 16 < Math.max(feet, from) + 29; k++) if (top(L, m, x, k, z) > 0) return Integer.MIN_VALUE;
            return feet;
        }
        return Integer.MIN_VALUE;
    }

    private static String walk(ServerLevel L, DreamLayout.Arrival from, List<DreamLayout.Slit> to) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int[] first = {(int) Math.floor(from.x()), (int) Math.round(from.y() * 16), (int) Math.floor(from.z())};
        q.add(first);
        seen.add(BlockPos.asLong(first[0], first[1] / 8, first[2]));
        Set<DreamLayout.Slit> left = new HashSet<>(to);
        int far = 0;
        while (!q.isEmpty() && !left.isEmpty() && seen.size() < 400_000) {
            int[] c = q.poll();
            far++;
            left.removeIf(s -> c[0] == s.x() && c[2] == s.z() - s.dir() && Math.abs(c[1] - s.y() * 16) <= 8);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = c[0] + d.getStepX(), z = c[2] + d.getStepZ(), y = step(L, m, x, z, c[1]);
                if (y != Integer.MIN_VALUE && seen.add(BlockPos.asLong(x, y / 8, z))) q.add(new int[]{x, y, z});
            }
        }
        return left.isEmpty() ? "every slit reached (" + far + " places stood)" : "no way to " + left + " (" + far + " places stood)";
    }
}
