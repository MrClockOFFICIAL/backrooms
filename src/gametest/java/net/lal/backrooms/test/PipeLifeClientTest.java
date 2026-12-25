package net.lal.backrooms.test;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.lal.backrooms.pipes.Dangers;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeBlocks;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pipes.PipeLife;
import net.lal.backrooms.pipes.Rooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

/** What happens in Pipe Dreams: heat, steam, valves, bursts, power cuts, Momo, the Smilers, the crawl hole to the Fisher Mill; and that nobody else is ever there. */
public class PipeLifeClientTest implements FabricClientGameTest {
    private static BlockPos leak, valve, mill;
    private static float health;
    private static int lamps;

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void to(TestSingleplayerContext w, ClientGameTestContext c, java.util.function.Supplier<BlockPos> at, int wait) {
        w.getServer().runOnServer(s -> {
            ServerPlayer p = me(s);
            ServerLevel L = PipeDreams.level(s);
            BlockPos q = at.get();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) L.getChunk((q.getX() >> 4) + x, (q.getZ() >> 4) + z);
            p.teleportTo(L, q.getX() + .5, q.getY(), q.getZ() + .5, Set.of(), 0, 0, false);
            p.setHealth(20);
        });
        c.waitTicks(wait);
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        Dangers.still = true;
        PipeLife.noSmilers = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> {
                ServerLevel L = PipeDreams.level(s);
                me(s).setGameMode(GameType.SURVIVAL);
                long seed = L.getSeed();
                int stretches = 0, mills = 0, rooms = 0, alone = 0, leaks = 0, valves = 0;
                double hot = 0, cold = 99;
                for (int i = -45; i < 45; i++) for (int j = -45; j < 45; j++) {
                    int d = Math.floorMod(i + j, 6);
                    Maze.Plan p = Maze.of(seed, i, j, d);
                    stretches++;
                    for (Rooms.Room r : p.rooms) {
                        rooms++;
                        if (r.what() != Rooms.What.MILL) continue;
                        mills++;
                        BlockPos m = new BlockPos(r.x(), Maze.floorY(d), r.wall() + r.side() * 4);
                        if (!PipeDreams.at(p, m.getX(), m.getY(), m.getZ()).is(BackroomsMod.FISHER_MILL_CRAWL_HOLE)) throw new AssertionError("no hole at the end of the mill's passage");
                        if (mill == null) mill = m;
                    }
                }
                for (int i = -4; i < 4; i++) for (int j = -4; j < 4; j++) for (int d = 0; d < 6; d++) {
                    Dangers.Things t = Dangers.things(Maze.of(seed, i, j, d));
                    for (BlockPos v : t.valves()) {                                                              // (its joint may be over the edge of the stretch)
                        int found = 0;
                        for (BlockPos q : new BlockPos[]{v.offset(-3, 1, 0), v.offset(0, 1, -3)}) if (PipeDreams.at(Maze.at(seed, q.getX(), q.getZ(), d), q.getX(), q.getY(), q.getZ()).is(PipeBlocks.LEAK)) found++;
                        if (found == 0) throw new AssertionError("a valve with no joint at " + v);
                    }
                    for (BlockPos v : t.leaks()) {
                        int found = 0;
                        for (BlockPos q : new BlockPos[]{v.offset(3, -1, 0), v.offset(0, -1, 3)}) if (PipeDreams.at(Maze.at(seed, q.getX(), q.getZ(), d), q.getX(), q.getY(), q.getZ()).is(PipeBlocks.VALVE)) found++;
                        if (found == 0) alone++;
                    }
                    leaks += t.leaks().size(); valves += t.valves().size();
                    if (leak == null && d == 0) for (BlockPos q : t.leaks()) for (BlockPos v : t.valves()) if (q.distManhattan(v) < 6) { leak = q; valve = v; }
                    for (int k = 0; k < 3; k++) {
                        BlockPos q = new BlockPos(i * 48 + 9 + 13 * k, Maze.floorY(d), j * 48 + 24);
                        float a = Dangers.temperature(L, q);
                        hot = Math.max(hot, a); cold = Math.min(cold, a);
                    }
                }
                BackroomsMod.LOGGER.info("[pipes] {} stretches: a mill entrance in 1 of {}, {} rooms a stretch; {} leaking joints and {} valves in 384 stretches; {} to {} degrees", stretches, mills == 0 ? 0 : stretches / mills, rooms / (double) stretches, leaks, valves, cold, hot);
                if (mills == 0 || stretches / (double) mills < 70 || stretches / (double) mills > 170) throw new AssertionError(mills + " mill entrances in " + stretches + " stretches");
                if (alone > leaks / 20) throw new AssertionError(alone + " of " + leaks + " joints have no valve");
                if (leaks < 20) throw new AssertionError("only " + leaks + " joints");
                if (hot > 43 || cold < 18 || hot < 36) throw new AssertionError(cold + " to " + hot + " degrees");
            });
            steam(c, w);
            power(c, w);
            momo(c, w);
            smilers(c, w);
            mill(c, w);
        } finally {
            Dangers.still = false;
            PipeLife.noSmilers = false;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    private void steam(ClientGameTestContext c, TestSingleplayerContext w) {
        // in front of a joint: hurt now and then, never before it has rattled; with its valve shut, never
        to(w, c, () -> { BlockState s = PipeDreams.at(Maze.at(w.getServer().computeOnServer(q -> PipeDreams.level(q).getSeed()), leak.getX(), leak.getZ(), 0), leak.getX(), leak.getY(), leak.getZ()); return leak.relative(s.getValue(PipeBlocks.FACING), 1).below(2); }, 20);
        for (int t = 0; t < 260 && !w.getServer().computeOnServer(s -> me(s).getHealth() < 20); t++) c.waitTick();
        if (!w.getServer().computeOnServer(s -> me(s).getHealth() < 20)) throw new AssertionError("a joint never blew");
        c.takeScreenshot("pipelife_jet");
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            L.getBlockState(valve).useWithoutItem(L, me(s), new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(valve), Direction.UP, valve, false));
            if (L.getBlockState(leak).getValue(PipeBlocks.OPEN)) throw new AssertionError("the valve doesn't shut the joint");
        });
        c.waitTicks(20);
        w.getServer().runOnServer(s -> { me(s).setHealth(12); me(s).getFoodData().setFoodLevel(10); });
        c.waitTicks(260);
        if (w.getServer().computeOnServer(s -> me(s).getHealth()) < 12) throw new AssertionError("a shut joint still hurts");
        w.getServer().runOnServer(s -> {
            ServerPlayer p = me(s);
            p.teleportTo(PipeDreams.level(s), p.getX() + (Maze.at(PipeDreams.level(s).getSeed(), leak.getX(), leak.getZ(), 0).seg(Maze.at(PipeDreams.level(s).getSeed(), leak.getX(), leak.getZ(), 0).at(leak.getX(), leak.getZ())).alongX() ? 9 : 0), p.getY(), p.getZ() + (Maze.at(PipeDreams.level(s).getSeed(), leak.getX(), leak.getZ(), 0).seg(Maze.at(PipeDreams.level(s).getSeed(), leak.getX(), leak.getZ(), 0).at(leak.getX(), leak.getZ())).alongX() ? 0 : 9), Set.of(), 90, 0, false);
        });
        c.waitTicks(10);
        if (!w.getServer().computeOnServer(s -> Dangers.burst(PipeDreams.level(s), me(s)))) throw new AssertionError("nothing to burst");
        c.waitTicks(240);
        c.takeScreenshot("pipelife_burst");
    }

    private void power(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            ServerPlayer p = me(s);
            lamps = lit(L, p);
            Dangers.cut(L, p, 100_000);
        });
        c.waitTicks(400);
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            int left = lit(L, me(s));
            if (lamps == 0 || left > 0) throw new AssertionError(left + " of " + lamps + " lamps still on in a power cut");
            BlockPos at = me(s).blockPosition();
            Dangers.back(L, Math.floorDiv(at.getX(), 48), Math.floorDiv(at.getZ(), 48), Maze.depthAt(at.getY()));
        });
        c.waitTicks(50);
        w.getServer().runOnServer(s -> { int now = lit(PipeDreams.level(s), me(s)); if (now != lamps) throw new AssertionError(now + " of " + lamps + " lamps back"); });
    }

    private static int lit(ServerLevel L, ServerPlayer p) {
        int n = 0;
        for (BlockPos q : Dangers.things(Maze.at(L.getSeed(), p.getBlockX(), p.getBlockZ(), Maze.depthAt(p.getBlockY()))).lamps()) { BlockState s = L.getBlockState(q); if (Dangers.isLamp(s) && s.getValue(PipeBlocks.LIT)) n++; }
        return n;
    }

    private void momo(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            ServerPlayer p = me(s);
            if (!MomoSpawner.inBackrooms(L, p)) throw new AssertionError("Momo can't come here");
            MomoEntity m = null;
            for (int t = 0; t < 12 && m == null; t++) m = MomoSpawner.spawnMomo(L, p, MomoState.STALKING, false);
            if (m == null) throw new AssertionError("no place for Momo in 12 tries");
            int knocks = PipeLife.knocks;
            PipeLife.knock(L, m, p);
            if (PipeLife.knocks != knocks + 1) throw new AssertionError("no knock");
            boolean dark = false, ahead = false;
            for (int t = 0; t < 40 && !dark; t++) { p.setYRot(t * 90); dark = PipeLife.behind(L, p); }
            if (!dark) throw new AssertionError("nothing goes out behind you");
            for (int t = 0; t < 120 && !ahead; t++) {
                double a = t * Math.PI / 2;
                ahead = PipeLife.ahead(L, m, p, p.position().subtract(Math.cos(a), 0, Math.sin(a)));
            }
            if (!ahead) throw new AssertionError("she never gets ahead of you");
            m.vanishNow();
            if (!m.isRemoved()) m.discard();
        });
        c.waitTicks(20);
    }

    private void smilers(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            int dark = 0, tried = 0;
            BlockPos at = me(s).blockPosition();
            for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
                BlockPos q = at.offset(x, 0, z).atY(Maze.floorY(Maze.depthAt(at.getY())));
                tried++;
                if (!PipeLife.spawnable(L, q)) continue;
                dark++;
                if (L.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q) > 1) throw new AssertionError("a Smiler in the light");
            }
            BackroomsMod.LOGGER.info("[pipes] a Smiler could come at {} of {} columns", dark, tried);
        });
        PipeLife.noSmilers = false;
        Dangers.still = false;
        Set<String> seen = new HashSet<>();
        w.getServer().runOnServer(s -> { me(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 100_000, 4, false, false)); net.lal.backrooms.pipes.PipeConfig.get().smilers = .5; Dangers.cut(PipeDreams.level(s), me(s), 100_000); });
        for (int t = 0; t < 60; t++) {
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { for (Entity e : PipeDreams.level(s).getAllEntities()) if (e instanceof LivingEntity && !(e instanceof Player)) seen.add(e.getClass().getSimpleName()); });
        }
        BackroomsMod.LOGGER.info("[pipes] a minute in a power cut: {} Smilers came; seen: {}", PipeLife.smilers, seen);
        if (PipeLife.smilers == 0) throw new AssertionError("no Smilers in a minute of darkness");
        for (String n : seen) if (!n.equals("SmilerEntity") && !n.startsWith("Momo")) throw new AssertionError("somebody else is here: " + seen);
        PipeLife.noSmilers = true;
        Dangers.still = true;
        w.getServer().runOnServer(s -> { for (Entity e : java.util.List.copyOf(iter(PipeDreams.level(s)))) if (e instanceof SmilerEntity) e.discard(); });
    }

    private static java.util.List<Entity> iter(ServerLevel L) { java.util.List<Entity> o = new java.util.ArrayList<>(); L.getAllEntities().forEach(o::add); return o; }

    private void mill(ClientGameTestContext c, TestSingleplayerContext w) {
        Direction[] out = new Direction[1];
        w.getServer().runOnServer(s -> out[0] = PipeDreams.at(Maze.at(PipeDreams.level(s).getSeed(), mill.getX(), mill.getZ(), Maze.depthAt(mill.getY())), mill.getX(), mill.getY(), mill.getZ()).getValue(net.lal.backrooms.fisher_mill.CrawlHoleBlock.FACING));
        for (int round = 0; round < 2; round++) {
            final int r = round;
            to(w, c, () -> mill.relative(out[0], 6), 40);
            w.getServer().runOnServer(s -> { ServerPlayer p = me(s); p.setYRot(out[0].getOpposite().toYRot()); p.teleportTo(PipeDreams.level(s), p.getX(), p.getY(), p.getZ(), Set.of(), out[0].getOpposite().toYRot(), 8, false); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0, false, false)); });
            c.waitTicks(60);
            if (r == 0) c.takeScreenshot("pipelife_mill");
            w.getServer().runOnServer(s -> {
                ServerLevel L = PipeDreams.level(s);
                if (!FisherMillPortal.crawl(L, me(s), mill)) throw new AssertionError("the hole goes nowhere");
            });
            c.waitTicks(60);
            w.getServer().runOnServer(s -> {
                ServerPlayer p = me(s);
                if (p.level().dimension() != BackroomsDims.FISHER_MILL) throw new AssertionError("not in the mill but in " + p.level().dimension().identifier());
                int n = FisherMillPortal.Links.get(s).count();
                if (n != 1) throw new AssertionError(n + " mills after crawling in " + (r + 1) + " times");
                if (net.lal.backrooms.fisher_mill.FisherMills.inBasement((ServerLevel) p.level(), p)) throw new AssertionError("in the basement, not on the ground floor");
                BlockPos in = FisherMillPortal.Links.get(s).inner(0);
                if (FisherMillPortal.crawl((ServerLevel) p.level(), p, in)) throw new AssertionError("the hole leads back");
            });
        }
        c.takeScreenshot("pipelife_in_the_mill");
    }
}
