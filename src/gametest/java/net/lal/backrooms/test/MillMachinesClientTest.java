package net.lal.backrooms.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.MachineBlock;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillClimb;
import net.lal.backrooms.fisher_mill.MillFloorsHooks;
import net.lal.backrooms.fisher_mill.MillLayout;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.fisher_mill.MillPower;
import net.lal.backrooms.fisher_mill.MillSearch;
import net.lal.backrooms.fisher_mill.MillWhistle;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The mill's drop holes, its silos, gallery and bridge, its power, what the machines do to you, better loot in the old end of the tower,
 * and Momo on the silo's ladder; then a picture of every kind of room.
 */
public class MillMachinesClientTest implements FabricClientGameTest {
    private static FisherMillGenerator.Mill mill;
    private static MomoEntity momo;
    private static int shot;

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void at(net.minecraft.server.MinecraftServer s, double x, double y, double z) {
        BlockPos o = mill.min();
        player(s).teleportTo(FisherMillPortal.millLevel(s), o.getX() + x, o.getY() + y, o.getZ() + z, Set.of(), 0, 0, false);
    }

    private static void use(ServerLevel L, ServerPlayer p, BlockPos at) {
        L.getBlockState(at).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static int running(ServerLevel L, int floor) {
        int n = 0;
        BlockPos o = mill.min().above(MillLayout.floorY(floor));
        for (BlockPos q : BlockPos.betweenClosed(o.offset(78, 1, 36), o.offset(149, 4, 88))) {
            BlockState st = L.getBlockState(q);
            if (st.getBlock() instanceof MachineBlock && st.getValue(MachineBlock.RUNNING)) n++;
        }
        return n;
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        MillPower.HEARD_START = MillPower.HEARD_MINUTE = 0;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            for (int k = 0; k < 4; k++) {
                int kk = k;
                w.getServer().runOnServer(s -> {
                    ServerLevel L = FisherMillPortal.millLevel(s);
                    long t = System.nanoTime();
                    mill = FisherMillGenerator.generate(L, new BlockPos(kk * 512, 40, 6000), Direction.EAST, RandomSource.create(1300 + kk));
                    BackroomsMod.LOGGER.info("[mill-13] mill {} built in {} ms", kk, (System.nanoTime() - t) / 1_000_000);
                    building(L);
                    inTheWay(L);
                });
                c.waitTicks(5);
            }
            int shake = MillSearch.SHAKE;
            MillSearch.SHAKE = 1_000_000;                                       // floor 9 runs in the first two: its tag stays put until it's looked for
            power(c, w);
            ladder(c, w);
            MillSearch.SHAKE = shake;
            search(c, w);
            whistle(c, w);
            echo(w);
            views(c, w);
            lifeform(c, w);
        }
    }

    // ------------------------------------------------------------------ the building

    private static void building(ServerLevel L) {
        BlockPos o = mill.min();
        List<BlockPos> holes = MillFloorsHooks.holes();
        check(holes.size() >= 6 && holes.size() <= 12, holes.size() + " drop holes");
        for (int f = 9; f <= 14; f++) {
            int y = MillLayout.floorY(f);
            long n = holes.stream().filter(h -> h.getY() == y).count();
            check(n == 1 || n == 2, n + " holes in floor " + f);
        }
        for (BlockPos h : holes)
            for (int dx = 0; dx <= 1; dx++)
                for (int dz = 0; dz <= 1; dz++) {
                    for (int dy = 2; dy >= -4; dy--) {
                        BlockPos q = o.offset(h).offset(dx, dy, dz);
                        check(L.getBlockState(q).getCollisionShape(L, q).isEmpty(), "something in the way of the hole at " + h + ", " + dy + " from it: " + L.getBlockState(q));
                    }
                    BlockPos q = o.offset(h).offset(dx, -5, dz);
                    check(L.getBlockState(q).isSolidRender(), "the hole at " + h + " goes on through the next floor down");
                }
        // everything with air in it, from the way in: never out of doors
        Set<Long> seen = new HashSet<>();
        java.util.ArrayDeque<Long> todo = new java.util.ArrayDeque<>();
        long from = mill.innerHole().east().asLong();
        seen.add(from);
        todo.add(from);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int gallery = 0, grain = 0;
        while (!todo.isEmpty()) {
            long p = todo.poll();
            for (Direction d : Direction.values()) {
                long n = BlockPos.offset(p, d);
                if (seen.contains(n)) continue;
                m.set(n);
                if (L.getBlockState(m).isCollisionShapeFullBlock(L, m)) continue;
                int x = m.getX() - o.getX(), y = m.getY() - o.getY(), z = m.getZ() - o.getZ();
                boolean silo = MillLayout.silo(x, y, z) >= 0, bridge = x >= 133 && x <= 139 && z >= 13 && z <= 37 && y >= 39 && y <= 56;
                boolean tower = x >= 78 && z >= 36 && z <= 88, wing = x < 80 && z >= 24 && z <= 96 && y <= 25, over = x >= 81 && x <= 146 && z >= 2 && z <= 14 && y >= 40 && y <= 45;
                check(y < 0 || silo || bridge || tower || wing || over, "there's a way out of the mill at " + x + " " + y + " " + z);
                if (over) gallery++;
                if (silo && y == MillLayout.GRAIN_TOP + 1) grain++;
                seen.add(n);
                todo.add(n);
            }
        }
        check(gallery > 1500 && grain > 40, "the gallery (" + gallery + ") or the silos (" + grain + ") can't be got to");
        for (int k : new int[]{MillLayout.SILO_OPEN_A, MillLayout.SILO_OPEN_B})
            for (int y = MillLayout.GRAIN_TOP + 1; y <= MillLayout.GALLERY_Y; y++) check(L.getBlockState(o.offset(MillLayout.SILO_X[k], y, MillLayout.SILO_Z - 3)).is(MillBlocks.LADDER), "the ladder in silo " + k + " stops at " + y);
        Set<BlockPos> walked = MillPlanClientTest.walk(L, mill, mill.innerHole().east(), "");
        check(walked.contains(o.offset(100, MillLayout.GALLERY_Y + 1, 8)), "nobody can walk over the bridge to the gallery");
        // more to find in the old end of the tower than in the wing beside it, for its size
        int[] chests = new int[2], area = new int[2];
        for (MillLayout.Room r : MillLayout.ROOMS) {
            if (r.floor() < 2 || r.floor() > 4) continue;
            int i = r.x0() >= 80 ? 1 : 0;
            area[i] += r.area();
            for (int x = r.x0(); x <= r.x1(); x++) for (int z = r.z0(); z <= r.z1(); z++) if (L.getBlockState(o.offset(x, r.y() + 1, z)).is(BackroomsMod.RUSTED_CHEST)) chests[i]++;
        }
        double wing = chests[0] * 1000. / area[0], old = chests[1] * 1000. / area[1];
        BackroomsMod.LOGGER.info("[mill-13] chests to 1000 blocks of floor, 2 to 4: wing {} ({}), old tower {} ({}); {} in all; holes {}", wing, chests[0], old, chests[1], mill.chests(), holes);
        check(old > wing * 1.4, "the old tower's no richer than the wing: " + old + " to " + wing);
        check(MillFloorsHooks.breakers().size() == 7, MillFloorsHooks.breakers().size() + " breakers");
        Set<BlockPos> hands = walked;
        for (BlockPos b : MillFloorsHooks.breakers()) check(near(hands, b), "nobody can reach the breaker at " + b.subtract(o));
        check(FisherMillGenerator.lastDynamo != null && near(hands, FisherMillGenerator.lastDynamo), "nobody can reach the generator");
    }

    private static boolean near(Set<BlockPos> hands, BlockPos b) {
        for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, -2, -2), b.offset(2, 0, 2))) if (hands.contains(q)) return true;
        return false;
    }

    // ------------------------------------------------------------------ the power

    /** Whoever's after you goes round what stands about, not through it: she once stood behind a set of steps for good. */
    private static void inTheWay(ServerLevel L) {
        int solid = 0, clear = 0;
        BlockPos o = mill.min();
        for (BlockPos q : BlockPos.betweenClosed(o.offset(0, 1, 0), o.offset(149, 74, 124))) {
            BlockState st = L.getBlockState(q);
            if (!(st.getBlock() instanceof MachineBlock || st.getBlock() instanceof net.lal.backrooms.fisher_mill.MillFixture)) continue;
            var shape = st.getCollisionShape(L, q);
            boolean open = st.isPathfindable(net.minecraft.world.level.pathfinder.PathComputationType.LAND);
            if (shape.isEmpty()) { check(open, "nobody walks under " + st); clear++; }
            else if (shape.min(Direction.Axis.X) < .2 && shape.max(Direction.Axis.X) > .8 && shape.min(Direction.Axis.Z) < .2 && shape.max(Direction.Axis.Z) > .8 && shape.min(Direction.Axis.Y) < .1 && shape.max(Direction.Axis.Y) > .8) { check(!open, "they'd walk into " + st); solid++; }
        }
        BackroomsMod.LOGGER.info("[mill-13] {} things to go round, {} to walk under", solid, clear);
        check(solid > 50, "only " + solid + " things stand in the way");
    }

    private static void power(ClientGameTestContext c, TestSingleplayerContext w) {
        BlockPos[] roller = new BlockPos[1];
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            ServerPlayer p = player(s);
            at(s, 134, 41, 60);
            BlockPos breaker = MillFloorsHooks.breakers().get(1);
            BlockState bs = L.getBlockState(breaker);
            BackroomsMod.LOGGER.info("[mill-13] breaker {} is {}, running before {}", breaker.subtract(mill.min()), bs, running(L, 9));
            use(L, p, breaker);
            check(running(L, 9) == 0 && !L.getBlockState(breaker).getValue(MillBlocks.ON), "a breaker worked with the generator off");
            use(L, p, FisherMillGenerator.lastDynamo);
            use(L, p, breaker);
            check(running(L, 9) == 0, "the generator ran with no steam");
            net.lal.backrooms.fisher_mill.MillPlant.heat(L, mill.min(), 0);
            use(L, p, FisherMillGenerator.lastDynamo);
            check(running(L, 9) == 0, "the generator started a floor by itself");
            use(L, p, breaker);
            int n = running(L, 9);
            check(n > 40, "only " + n + " machines started on floor 9");
            check(running(L, 10) == 0 && running(L, 8) == 0, "another floor started too");
            BackroomsMod.LOGGER.info("[mill-13] floor 9: {} machines going", n);
            BlockPos o = mill.min();
            Set<BlockPos> walked = MillPlanClientTest.walk(L, mill, mill.innerHole().east(), "");
            for (BlockPos q : BlockPos.betweenClosed(o.offset(80, 41, 38), o.offset(130, 41, 86)))
                if (roller[0] == null && L.getBlockState(q).getBlock() instanceof MachineBlock m && m.kind == MachineBlock.Kind.ROLLER_MILL && walked.contains(q.west()) && L.getBlockState(q.west()).isAir()) roller[0] = q.immutable();
            check(roller[0] != null, "no roller mill you can walk up to");
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            p.getFoodData().setFoodLevel(10);
            p.teleportTo(L, roller[0].getX() - 0.28, roller[0].getY(), roller[0].getZ() + 0.5, Set.of(), 0, 0, false);
        });
        c.waitTicks(70);
        w.getServer().runOnServer(s -> {
            ServerPlayer p = player(s);
            BackroomsMod.LOGGER.info("[mill-13] after three and a half seconds against a running roller: {} health", p.getHealth());
            check(p.getHealth() < 14, "the rollers don't hurt: " + p.getHealth());
            p.setHealth(20);
            at(s, 134.5, 41, 62.5);
        });
        c.waitTicks(40);
        w.getServer().runOnServer(s -> {
            check(player(s).getHealth() >= 20, "hurt by a machine out of reach");
            player(s).setGameMode(GameType.SPECTATOR);
            player(s).addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1));
        });
        c.getInput().resizeWindow(1280, 800);
        c.runOnClient(m -> { if (!m.gui.hud.isHidden()) m.gui.hud.toggle(); });
        shoot(c, w, "running", 82.5, 41, 60.5, 110, 42, 72);
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            use(L, player(s), FisherMillGenerator.lastDynamo);
            check(running(L, 9) == 0, "floor 9 still runs with the generator off");
            for (BlockPos b : MillFloorsHooks.breakers()) check(!MillPower.get(L).running(mill.min(), (b.getY() - mill.min().getY()) / 5 + 1), "a floor still counts as running");
        });
    }

    // ------------------------------------------------------------------ Momo, on the ladder

    private static void ladder(ClientGameTestContext c, TestSingleplayerContext w) {
        double sx = MillLayout.SILO_X[MillLayout.SILO_OPEN_A] + 0.5;
        w.getServer().runOnServer(s -> {
            ServerPlayer p = player(s);
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 4));
            at(s, sx, MillLayout.GRAIN_TOP + 1, MillLayout.SILO_Z + 2.5);
            ServerLevel L = FisherMillPortal.millLevel(s);
            MillClimb.climbed = 0;
        });
        c.waitTicks(20);
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            momo = MomoEntities.MOMO.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            BlockPos o = mill.min();
            momo.snapTo(o.getX() + sx + 7, o.getY() + 41, o.getZ() + 8.5, 90, 0);
            L.addFreshEntity(momo);
            momo.begin(player(s), MomoState.HUNTING);
        });
        double[] low = {999};
        for (int i = 0; i < 40 && low[0] > MillLayout.GRAIN_TOP + 2; i++) {
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { if (!momo.isRemoved()) low[0] = momo.getY() - mill.min().getY(); if (momo.brainState() != MomoState.HUNTING && !momo.isRemoved()) momo.forceState(MomoState.HUNTING); player(s).setHealth(20); });
        }
        BackroomsMod.LOGGER.info("[mill-13] Momo got down to {} (the grain is at {}), {} ticks on the ladder", low[0], MillLayout.GRAIN_TOP + 1, MillClimb.climbed);
        check(low[0] < MillLayout.GRAIN_TOP + 2, "Momo didn't follow down the silo: " + low[0]);
        w.getServer().runOnServer(s -> {
            at(s, sx + 12, 41, 8.5);
            if (momo.isRemoved()) throw new AssertionError("Momo left");
        });
        double[] high = {0};
        for (int i = 0; i < 40 && high[0] < 40.9; i++) {
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { high[0] = momo.getY() - mill.min().getY(); if (momo.brainState() != MomoState.HUNTING && !momo.isRemoved()) momo.forceState(MomoState.HUNTING); player(s).setHealth(20); });
        }
        check(high[0] >= 40.9, "Momo didn't come back up: " + high[0]);
        w.getServer().runOnServer(s -> { if (!momo.isRemoved()) momo.discard(); player(s).setGameMode(GameType.SPECTATOR); });
    }

    /** Each milling floor shakes its tag loose once it's running; the seven of them open the wall at the bottom of a silo, and there's one chest behind it. */
    private static void search(ClientGameTestContext c, TestSingleplayerContext w) {
        int was = MillSearch.SHAKE;
        MillSearch.SHAKE = 1;
        BlockPos board = MillSearch.lastBoard;
        BlockPos o = mill.min();
        BlockPos[] in = new BlockPos[2];
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            use(L, player(s), FisherMillGenerator.lastDynamo);
            check(L.getBlockState(board).is(MillBlocks.HOOKS), "no hooks in the silo");
            for (BlockPos q : BlockPos.betweenClosed(o.offset(80, 19, 3), o.offset(148, 19, 15))) if (L.getBlockState(q).is(BackroomsMod.RUSTED_CHEST) && MillLayout.hidden(q.getX() - o.getX(), 19, q.getZ() - o.getZ()) >= 0) in[0] = q.immutable();
            check(in[0] != null, "no chest in the hidden room");
            in[1] = in[0].relative(L.getBlockState(in[0]).getValue(net.lal.backrooms.fisher_mill.RustedChestBlock.FACING));
            check(!MillPlanClientTest.walk(L, mill, mill.innerHole().east(), "").contains(in[1]), "you can get into the hidden room without the tags");
        });
        for (int n = 8; n <= 14; n++) {
            int nn = n;
            BlockPos b = MillFloorsHooks.breakers().stream().filter(q -> (q.getY() - o.getY()) / 5 + 1 == nn).findFirst().orElseThrow();
            w.getServer().runOnServer(s -> {
                ServerLevel L = FisherMillPortal.millLevel(s);
                ServerPlayer p = player(s);
                p.setGameMode(GameType.CREATIVE);
                p.getInventory().clearContent();
                at(s, 100, MillLayout.floorY(nn) + 1, 60);
                check(tags(L, nn).isEmpty(), "a tag on floor " + nn + " before its machines ran");
                if (!MillPower.get(L).running(mill.min(), nn)) use(L, p, b);
            });
            c.waitTicks(60);
            w.getServer().runOnServer(s -> {
                ServerLevel L = FisherMillPortal.millLevel(s);
                var on = tags(L, nn);
                check(on.size() == 1, on.size() + " tags on floor " + nn + "; the generator " + MillPower.get(L).running(mill.min(), 0) + ", the floor " + MillPower.get(L).running(mill.min(), nn) + ", the player at " + player(s).position().subtract(Vec3.atLowerCornerOf(o)));
                BlockPos at = on.getFirst().blockPosition();
                check(at.getY() == o.getY() + MillLayout.floorY(nn) + 1, "floor " + nn + "'s tag isn't on its floor: " + at.subtract(o));
                check(near(MillPlanClientTest.walk(L, mill, mill.innerHole().east(), ""), at), "nobody can reach the tag at " + at.subtract(o));
                if (nn == 9) {                                                                   // lost: there's another when the floor starts again
                    on.getFirst().discard();
                    use(L, player(s), b);
                    use(L, player(s), b);
                }
            });
            if (n == 9) c.waitTicks(60);
            w.getServer().runOnServer(s -> {
                ServerLevel L = FisherMillPortal.millLevel(s);
                check(tags(L, nn).size() == 1, "floor " + nn + " gave " + tags(L, nn).size() + " tags in the end");
                tags(L, nn).forEach(e -> e.discard());
                use(L, player(s), b);
            });
        }
        MillSearch.SHAKE = was;
        w.getServer().runOnServer(s -> player(s).setGameMode(GameType.SPECTATOR));
        int k = board.getX() - o.getX() < 114 ? MillLayout.SILO_OPEN_A : MillLayout.SILO_OPEN_B, sx = MillLayout.SILO_X[k], side = k == MillLayout.SILO_OPEN_A ? 1 : -1;
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            for (int n = 8; n <= 11; n++) hang(L, player(s), board, n);
        });
        shoot(c, w, "hooks", sx + 1.0 * side + .5, 19, 9.5, board.getX() - o.getX() + .5, 20.6, 10.2);
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            ServerPlayer p = player(s);
            hang(L, p, board, 12);
            hang(L, p, board, 13);
            check(!MillPlanClientTest.walk(L, mill, mill.innerHole().east(), "").contains(in[1]) && !L.getBlockState(board.relative(side > 0 ? Direction.WEST : Direction.EAST).north()).isAir(), "it opened with six tags");
            hang(L, p, board, 14);
            check(L.getBlockState(board.relative(side > 0 ? Direction.WEST : Direction.EAST).north()).isAir(), "it didn't open with all seven");
            // shut in all round, but for the way through
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            for (int x = 95; x <= 134; x++) for (int y = 19; y <= 22; y++) for (int z = 3; z <= 15; z++) {
                if (MillLayout.hidden(x, y, z) != k) continue;
                for (Direction d : Direction.values()) {
                    int X = x + d.getStepX(), Y = y + d.getStepY(), Z = z + d.getStepZ();
                    if (MillLayout.silo(X, Y, Z) < 0) check(!L.getBlockState(q.setWithOffset(o, X, Y, Z)).isAir(), "the hidden room is open at " + X + " " + Y + " " + Z);
                }
            }
            p.getInventory().clearContent();
        });
        shoot(c, w, "hidden_way", sx + 2.3 * side + .5, 19, 9.5, sx - 6 * side, 20, 9.5);
        shoot(c, w, "hidden_room", sx - 5.2 * side + .5, 19, 9.0, sx - 11 * side, 19.8, 10.2);
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            use(L, player(s), in[0]);
            check(!L.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(in[0]).inflate(4), e -> e.getItem().is(FisherMillItems.MILL_WHISTLE)).isEmpty(), "no whistle in the chest");
            ServerPlayer p = player(s);                                                          // and she can come in after you
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            p.teleportTo(L, in[1].getX() + .5, in[1].getY(), in[1].getZ() + .5, Set.of(), 0, 0, false);
            momo = MomoEntities.MOMO.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            momo.snapTo(o.getX() + sx + 5.5, o.getY() + 41, o.getZ() + 8.5, 90, 0);
            L.addFreshEntity(momo);
            momo.begin(p, MomoState.HUNTING);
        });
        double[] d = {99};
        for (int i = 0; i < 50 && d[0] > 3; i++) {
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { if (momo.isRemoved()) return; d[0] = Math.min(d[0], momo.distanceTo(player(s))); if (momo.brainState() != MomoState.HUNTING) momo.forceState(MomoState.HUNTING); });
        }
        BackroomsMod.LOGGER.info("[mill-13] Momo came within {} of somebody in the hidden room", d[0]);
        check(d[0] <= 3, "Momo didn't come into the hidden room: " + d[0]);
        w.getServer().runOnServer(s -> { if (!momo.isRemoved()) momo.discard(); player(s).setGameMode(GameType.SPECTATOR); });
    }

    private static List<net.minecraft.world.entity.item.ItemEntity> tags(ServerLevel L, int n) {
        return L.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(mill.min()).expandTowards(150, 80, 125), e -> MillSearch.tag(e.getItem()) == n);
    }

    private static void hang(ServerLevel L, ServerPlayer p, BlockPos board, int n) {
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(FisherMillItems.TAGS.get(n - 8)));
        L.getBlockState(board).useItemOn(p.getMainHandItem(), L, p, net.minecraft.world.InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(board), Direction.UP, board, false));
        check(L.getBlockState(board).getValue(MillSearch.Hooks.TAG.get(n - 8)), "tag " + n + " didn't go on its hook");
    }

    /** The whistle: everything that's after you goes to where you blew it, and you've gone. */
    private static void whistle(ClientGameTestContext c, TestSingleplayerContext w) {
        net.minecraft.world.entity.Mob[] them = new net.minecraft.world.entity.Mob[5];
        double y = MillLayout.floorY(7) + 1;
        Vec3[] at = new Vec3[1];
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            ServerPlayer p = player(s);
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            at(s, 84.5, y, 42.5);
            at[0] = p.position();
            var r = net.minecraft.world.entity.EntitySpawnReason.COMMAND;
            them[0] = MomoEntities.MOMO.create(L, r);
            them[1] = net.lal.backrooms.bacteria.BacteriaEntities.BACTERIA.create(L, r);
            them[2] = net.lal.backrooms.level1.Level1Entities.SMILER.create(L, r);
            them[3] = net.lal.backrooms.fun.FunDirector.PARTYGOER.create(L, r);
            var still = net.lal.backrooms.stilllife.StillLives.TYPE.create(L, r);
            them[4] = still;
            BlockPos o = mill.min();
            for (int i = 0; i < 5; i++) {
                BlockPos want = o.offset(98 + i, (int) y, 48 + 3 * i), clear = null;                                // the nearest clear floor (spouts and pipes stand anywhere)
                for (int r2 = 0; r2 <= 5 && clear == null; r2++) for (BlockPos q : BlockPos.betweenClosed(want.offset(-r2, 0, -r2), want.offset(r2, 0, r2))) {
                    boolean ok = true;
                    for (BlockPos v : BlockPos.betweenClosed(q.offset(-1, 0, -1), q.offset(1, 2, 1))) ok &= L.getBlockState(v).getCollisionShape(L, v).isEmpty();
                    if (ok) { clear = q.immutable(); break; }
                }
                check(clear != null, "no clear floor round " + want);
                them[i].snapTo(clear.getX() + .5, clear.getY(), clear.getZ() + .5, 90, 0);
                L.addFreshEntity(them[i]);
            }
            still.be(net.lal.backrooms.stilllife.StillLifeEntity.RUSHER, net.lal.backrooms.stilllife.StillSkins.pick(L.getRandom(), net.lal.backrooms.stilllife.StillSkins.Place.OFFICE), 77);
        });
        c.waitTicks(5);
        int[] n = new int[2];
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            ServerPlayer p = player(s);
            ((net.lal.backrooms.momo.MomoEntity) them[0]).begin(p, MomoState.HUNTING);
            ((net.lal.backrooms.bacteria.BacteriaEntity) them[1]).hunt(p);
            them[2].setTarget(p);
            ((net.lal.backrooms.fun.PartygoerEntity) them[3]).prey = p.getUUID();
            for (var m : them) if (MillWhistle.hunts(m, p)) n[0]++; else BackroomsMod.LOGGER.info("[mill-13] {} isn't hunting", m);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(FisherMillItems.MILL_WHISTLE));
            p.getMainHandItem().use(L, p, net.minecraft.world.InteractionHand.MAIN_HAND);
            for (var m : them) if (MillWhistle.called(m)) n[1]++;
            check(p.getCooldowns().isOnCooldown(p.getMainHandItem()), "the whistle can be blown again at once");
            at(s, 136.5, y, 56.5);                                                                 // off down the hall
        });
        check(n[0] >= 4 && n[1] == n[0], n[0] + " were hunting and " + n[1] + " heard the whistle");
        double[] near = {99, 99, 99, 99, 99}, you = {99, 99, 99, 99, 99};
        for (int i = 0; i < 28; i++) {
            c.waitTicks(10);
            w.getServer().runOnServer(s -> {
                for (int k = 0; k < 5; k++) if (MillWhistle.called(them[k])) { near[k] = Math.min(near[k], them[k].position().distanceTo(at[0])); you[k] = Math.min(you[k], them[k].distanceTo(player(s))); }
            });
        }
        w.getServer().runOnServer(s -> BackroomsMod.LOGGER.info("[mill-13] whistle: Momo at {}, removed {}, still called {}, path {}, it was blown at {}", them[0].position(), them[0].isRemoved(),
                MillWhistle.called(them[0]), them[0].getNavigation().getPath(), at[0]));
        w.getServer().runOnServer(s -> { for (var m : them) { BlockPos b = m.blockPosition(); BackroomsMod.LOGGER.info("[mill-13] whistle: {} at {} (from the corner), removed {}, called {}, light {}, in {}, under it {}, path {}",
                m.getType(), b.subtract(mill.min()), m.isRemoved(), MillWhistle.called(m), m.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, b.above()), m.level().getBlockState(b), m.level().getBlockState(b.below()), m.getNavigation().getPath()); } });
        BackroomsMod.LOGGER.info("[mill-13] whistle: how near they came to where it was blown {}, and to the player {}", java.util.Arrays.toString(near), java.util.Arrays.toString(you));
        for (int i = 0; i < 5; i++) check(near[i] == 99 || near[i] < 3 && you[i] > 20, "a " + them[i].getType() + " didn't go to the whistle: " + near[i] + ", and " + you[i] + " from the player");
        for (int i = 0; i < 40; i++) {
            c.waitTicks(10);
            w.getServer().runOnServer(s -> player(s).setHealth(20));
        }
        w.getServer().runOnServer(s -> {
            check(player(s).isAlive(), "you were killed while they got over the whistle");
            for (var m : them) check(!MillWhistle.called(m) || m.isRemoved(), "a " + m.getType() + " never got over the whistle");
            check(them[0].isRemoved(), "Momo found nobody there and stayed");
            for (var m : them) if (!m.isRemoved()) m.discard();
            player(s).getInventory().clearContent();
            player(s).setHealth(20);
            player(s).setGameMode(GameType.SPECTATOR);
        });
    }

    /** One that's after you comes up the tower stair; and when it gives up up there, its blob is back in the mud. */
    private static void lifeform(ClientGameTestContext c, TestSingleplayerContext w) {
        net.lal.backrooms.fisher_mill.SlimeWalkerEntity[] it = new net.lal.backrooms.fisher_mill.SlimeWalkerEntity[1];
        w.getServer().runOnServer(s -> {
            ServerPlayer p = player(s);
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            at(s, 141.5, MillLayout.floorY(3) + 1, 62.5);
        });
        c.waitTicks(20);
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            it[0] = MomoEntities.SLIME_WALKER.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            BlockPos o = mill.min();
            it[0].snapTo(o.getX() + 138.5, o.getY() - 6, o.getZ() + 62.5, 90, 0);
            it[0].setHome(mill.blobs().getFirst());
            L.addFreshEntity(it[0]);
            it[0].setTarget(player(s));
        });
        double[] y = {-99};
        for (int i = 0; i < 45 && y[0] < MillLayout.floorY(3); i++) {
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { y[0] = Math.max(y[0], it[0].getY() - mill.min().getY()); if (it[0].getTarget() == null) it[0].setTarget(player(s)); player(s).setHealth(20); });
            if (i % 3 == 0) w.getServer().runOnServer(s -> {
                BlockPos o = mill.min();
                var path = it[0].getNavigation().getPath();
                BackroomsMod.LOGGER.info("[mill-13] Lifeform at {}, head room {}, crouched {}, target {}, path {}", it[0].blockPosition().subtract(o), net.lal.backrooms.fisher_mill.SlimeWalkerEntity.headroom(it[0].level(), it[0].blockPosition()), it[0].isCrouched(),
                        it[0].getTarget() != null, path == null ? "none" : path.getNodeCount() + " steps to " + path.getTarget().subtract(o) + (path.canReach() ? "" : " (can't reach)") + ", next " + (path.isDone() ? "done" : path.getNextNodePos().subtract(o)));
            });
        }
        BackroomsMod.LOGGER.info("[mill-13] the Lifeform climbed from -6 to {}", y[0]);
        check(y[0] >= MillLayout.floorY(3), "the Lifeform didn't follow up the stair: it got to " + y[0]);
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            BlockPos home = it[0].home();
            player(s).setGameMode(GameType.SPECTATOR);
            it[0].meltDown(L);
            check(!L.getEntitiesOfClass(net.lal.backrooms.fisher_mill.SlimeBlobEntity.class, new net.minecraft.world.phys.AABB(home).inflate(2)).isEmpty() || !L.isLoaded(home), "its blob isn't back in the basement");
        });
    }

    // ------------------------------------------------------------------ pictures

    private static void shoot(ClientGameTestContext c, TestSingleplayerContext w, String name, double x, double y, double z, double tx, double ty, double tz) {
        w.getServer().runOnServer(s -> {
            BlockPos o = mill.min();
            double dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
            player(s).teleportTo(FisherMillPortal.millLevel(s), o.getX() + x, o.getY() + y, o.getZ() + z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), false);
        });
        c.waitTicks(shot == 0 ? 80 : 20);
        w.getConnection().waitForChunksRender();
        c.takeScreenshot(String.format("mill13_%02d_%s", shot++, name));
    }

    /** From one corner of a room towards the other. */
    private static void room(ClientGameTestContext c, TestSingleplayerContext w, int floor, String id) {
        MillLayout.Room r = MillLayout.room(floor, id);
        double y = r.y() + 1;
        double[] at = w.getServer().computeOnServer(s -> {                                         // from wherever the way ahead is clear and there's the most to see
            ServerLevel L = FisherMillPortal.millLevel(s);
            double[] best = {r.x0() + 1.5, r.z0() + 1.5, Math.min(r.x1(), r.x0() + 23), Math.min(r.z1(), r.z0() + 17)};
            int most = -1;
            for (int x = r.x0() + 1; x < Math.min(r.x1(), r.x0() + 26); x++) for (int z = r.z0() + 1; z < Math.min(r.z1(), r.z0() + 26); z++) for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
                double dx = sx * .83, dz = sz * .56;
                boolean clear = true;
                for (double d = -1; d <= 5 && clear; d += .5) for (int side = -1; side <= 1; side++) for (int h = 0; h < 3; h++)
                    clear &= L.getBlockState(mill.min().offset(net.minecraft.util.Mth.floor(x + .5 + dx * d - dz * side), r.y() + 1 + h, net.minecraft.util.Mth.floor(z + .5 + dz * d + dx * side))).getCollisionShape(L, BlockPos.ZERO).isEmpty();
                if (!clear) continue;
                int see = 0;
                for (int d = 5; d < 17; d++) for (int side = -d / 2; side <= d / 2; side++) {
                    int qx = net.minecraft.util.Mth.floor(x + .5 + dx * d - dz * side), qz = net.minecraft.util.Mth.floor(z + .5 + dz * d + dx * side);
                    if (r.has(qx, qz)) see += L.getBlockState(mill.min().offset(qx, r.y() + 1, qz)).getBlock() instanceof net.lal.backrooms.fisher_mill.MachineBlock ? 6 : 1;
                }
                if (see > most) { most = see; best = new double[]{x + .5, z + .5, x + .5 + dx * 20, z + .5 + dz * 20}; }
            }
            return best;
        });
        shoot(c, w, floor + "_" + id.toLowerCase(java.util.Locale.ROOT).replace('-', '_'), at[0], y, at[1], at[2], y + .6, at[3]);
    }

    /** The middle one of the echoes all over a room: any one spot can have something standing by it. */
    private static float middle(ServerLevel L, BlockPos o, MillLayout.Room m, java.util.function.Function<double[], Float> at) {
        java.util.List<Float> all = new java.util.ArrayList<>();
        for (int x = m.x0() + 3; x < m.x1() - 1; x += 4) for (int z = m.z0() + 3; z < m.z1() - 1; z += 4)
            if (!L.getBlockState(o.offset(x, (m.floor() - 1) * 5 + 2, z)).isSolidRender()) all.add(at.apply(new double[]{x + .5, (m.floor() - 1) * 5 + 2.62, z + .5}));
        java.util.Collections.sort(all);
        BackroomsMod.LOGGER.info("[mill-13] echoes all over {}: {}", m.id(), all);
        return all.get(all.size() / 2);
    }

    /** The echo is a room's own: dry in an office, long in a hall of columns, longest in a silo, and a stair's on the stair. */
    private static void echo(TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = FisherMillPortal.millLevel(s);
            BlockPos o = mill.min();
            java.util.function.Function<double[], Float> at = q -> net.lal.backrooms.client.MillEcho.measure(L, new net.minecraft.world.phys.Vec3(o.getX() + q[0], o.getY() + q[1], o.getZ() + q[2]));
            MillLayout.Room of = null, hall = null;
            for (MillLayout.Room m : MillLayout.ROOMS) if (m.floor() == 1) { if (m.id().equals("OFFICE")) of = m; if (m.id().equals("HALL-COL")) hall = m; }
            float office = at.apply(new double[]{(of.x0() + of.x1() + 1) / 2., 2.62, (of.z0() + of.z1() + 1) / 2.}), column = middle(L, o, hall, at),
                    silo = at.apply(new double[]{MillLayout.SILO_X[MillLayout.SILO_OPEN_A] + 1.5, 21, 9.5}), stair = at.apply(new double[]{144.5, 52.6, 61.5});
            BackroomsMod.LOGGER.info("[mill-13] echo, in seconds: office {}, column hall {}, silo {}, tower stair {}", office, column, silo, stair);
            check(office < 1.3 && column > office * 1.6 && silo >= column && stair > office, "the rooms all echo alike");
        });
    }

    private static void views(ClientGameTestContext c, TestSingleplayerContext w) {
        MillFloorsHooks.basement().forEach((n, r) -> {
            int[][] corners = {{r[0], r[2]}, {r[1], r[3]}, {r[1], r[2]}, {r[0], r[3]}};                // from whichever corner there's room to stand in
            int[] at = corners[0];
            for (int[] q : corners) if (w.getServer().computeOnServer(s -> { ServerLevel L = FisherMillPortal.millLevel(s); BlockPos p = mill.min().offset(q[0], -6, q[1]); return L.getBlockState(p).getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty(); })) { at = q; break; }
            double cx = (r[0] + r[1] + 1) / 2., cz = (r[2] + r[3] + 1) / 2.;
            shoot(c, w, "base_" + n.toLowerCase(java.util.Locale.ROOT).replace('-', '_'), at[0] + .5, -6, at[1] + .5, cx, -5, cz);
        });
        shoot(c, w, "base_corridor", 129.5, -6, 67.5, 114, -5.2, 67.5);
        shoot(c, w, "base_tunnel", 33, -6, 14.8, 48, -5.4, 14.8);
        shoot(c, w, "den_door", 11.5, -6, 92.5, 12, -5, 101);
        shoot(c, w, "den_way_in", 14.5, -6, 104.5, 6, -5.2, 104.5);
        shoot(c, w, "den_nest", 10.5, -6, 110.5, 15, -5.8, 114.5);
        shoot(c, w, "den_nest_2", 14, -6, 107.5, 13.5, -5.4, 118);
        shoot(c, w, "den_side_room", 20.2, -6, 111.5, 24.5, -5, 111.5);
        shoot(c, w, "den_chest", 20.5, -6, 119.5, 24, -5.9, 119.5);
        for (String r : new String[]{"1:FORK", "1:HALL-W", "1:SLIDE", "1:DRIVE", "1:OFFICE", "1:LOBBY", "1:HALL-COL", "1:STORE-S", "2:HALL-N", "2:ROOM-MID", "3:ROOM-W", "4:HALL-S", "1:T-PASS", "2:T-OLD", "3:T-OLD", "4:T-OLD",
                "5:HALL-MACH", "5:ROOM-WIN", "5:LOBBY-VAT", "6:HALL-BIN", "6:HOPPER", "7:HALL-COL", "7:HALL-E", "7:SPOUT", "8:HALL", "9:HALL", "10:HALL", "11:HALL", "12:HALL", "13:HALL", "14:HALL", "15:LOBBY", "9:LAND", "11:LAND"})
            room(c, w, Integer.parseInt(r.substring(0, r.indexOf(':'))), r.substring(r.indexOf(':') + 1));
        shoot(c, w, "gallery", 84, 41, 8, 120, 42, 9);
        shoot(c, w, "bridge", 136.5, 51, 37.5, 136.5, 46, 14);
        double sx = MillLayout.SILO_X[MillLayout.SILO_OPEN_A] + .5;
        shoot(c, w, "silo_bottom", sx + 1.5, 19, 11.5, sx, 32, 6);
        shoot(c, w, "silo_hatch", sx + 2.5, 41, 9.5, sx, 40.5, 6.5);
        BlockPos h = MillFloorsHooks.holes().get(0);
        shoot(c, w, "drop_hole", h.getX() - 2.5, h.getY() + 1, h.getZ() + 3.5, h.getX() + 1, h.getY() - 1, h.getZ() + 1);
        BlockPos g = FisherMillGenerator.lastDynamo.subtract(mill.min()), b = MillFloorsHooks.breakers().get(1).subtract(mill.min());
        Direction[] f = new Direction[2];
        w.getServer().runOnServer(s -> { ServerLevel L = FisherMillPortal.millLevel(s); f[0] = L.getBlockState(FisherMillGenerator.lastDynamo).getValue(MillBlocks.FACING); f[1] = L.getBlockState(MillFloorsHooks.breakers().get(1)).getValue(MillBlocks.FACING); });
        shoot(c, w, "generator", g.getX() + .5 + f[0].getStepX() * 2.4, g.getY(), g.getZ() + .5 + f[0].getStepZ() * 2.4, g.getX() + .5, g.getY() + .6, g.getZ() + .5);
        shoot(c, w, "breaker", b.getX() + .5 + f[1].getStepX() * 1.8, b.getY() - 1, b.getZ() + .5 + f[1].getStepZ() * 1.8, b.getX() + .5, b.getY() + .5, b.getZ() + .5);
    }
}
