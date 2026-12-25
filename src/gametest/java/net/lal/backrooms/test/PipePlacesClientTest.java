package net.lal.backrooms.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pipes.Dangers;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeBlocks;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pipes.PipeFind;
import net.lal.backrooms.pipes.PipeLife;
import net.lal.backrooms.pipes.client.PipeAmbience;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Every kind of place in Pipe Dreams can be found and is what it says; a picture of each room; the flooded garage keeps its water; what's left behind can be taken once; each place has its sound. */
public class PipePlacesClientTest implements FabricClientGameTest {
    private static BlockPos at;
    private static String seen;

    @Override
    public void runTest(ClientGameTestContext c) {
        Dangers.still = true;
        PipeLife.noSmilers = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runCommand("execute as @p run gamemode creative");
            for (String t : PipeFind.THINGS) {
                w.getServer().runOnServer(s -> {
                    ServerLevel L = PipeDreams.level(s);
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    long a = System.nanoTime();
                    List<BlockPos> l = PipeFind.locate(L, t, PipeDreams.start(L));
                    if (l.isEmpty()) throw new AssertionError("no " + t);
                    at = l.getFirst();
                    for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) L.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
                    if (!L.getBlockState(at).getCollisionShape(L, at).isEmpty() && !L.getBlockState(at).getFluidState().isEmpty()) throw new AssertionError(t + ": no room to stand");
                    String where = PipeFind.where(L, at);
                    BackroomsMod.LOGGER.info("[pipes] {} is at {} ({}, {} ms)", t, at, where, (System.nanoTime() - a) / 1_000_000);
                    if (!Set.of("ladder", "stairs", "way_back").contains(t) && !where.contains(t.replace('_', ' '))) throw new AssertionError(t + " is " + where);
                    Direction f = Direction.NORTH;
                    int best = 0;
                    for (Direction d : Direction.Plane.HORIZONTAL) { int n = 0; while (n < 20 && L.getBlockState(at.above().relative(d, n + 1)).getCollisionShape(L, at.above().relative(d, n + 1)).isEmpty()) n++; if (n > best) { best = n; f = d; } }
                    if (t.endsWith("_room") || t.endsWith("entrance")) f = L.getBlockState(at.above().relative(Direction.NORTH, 3)).getCollisionShape(L, at.above().relative(Direction.NORTH, 3)).isEmpty() ? Direction.SOUTH : Direction.NORTH;
                    p.teleportTo(L, at.getX() + .5 - f.getStepX() * (t.endsWith("_room") ? .9 : 0), at.getY(), at.getZ() + .5 - f.getStepZ() * (t.endsWith("_room") ? .9 : 0), Set.of(), f.toYRot(), 8, false);
                    p.getAbilities().flying = t.equals("lower_garage");
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 4000, 0, false, false));
                });
                c.waitTicks(20);
                w.getConnection().waitForChunksRender();
                c.waitTicks(50);
                c.runOnClient(mc -> { seen = PipeAmbience.on(); });
                String want = switch (t) { case "dig" -> "dig"; case "flooded_garage" -> "garage"; case "boiler_room" -> "boiler"; case "pump_room" -> "pump"; case "lower_garage" -> "under"; default -> "tunnel"; };
                BackroomsMod.LOGGER.info("[pipes] {} sounds of: {}", t, seen);
                if (!(seen + " ").contains(want)) throw new AssertionError(t + " sounds of " + seen + ", not " + want);
                c.takeScreenshot("pipeplace_" + t);
            }
            leaks(c, w);
            left(c, w);
        } finally {
            Dangers.still = false;
            PipeLife.noSmilers = false;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** A block beside the water is taken away and put back, and it's left to run: twenty seconds later every block of the garage is what it was. */
    private void leaks(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            at = PipeFind.locate(L, "flooded_garage", PipeDreams.start(L)).getFirst();
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            p.teleportTo(L, at.getX() + .5, at.getY(), at.getZ() + .5, Set.of(), 90, 0, false);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) L.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
            for (int x = -20; x <= 20; x += 2) for (int z = -5; z <= 5; z++) for (int y = -6; y < 1; y++) { BlockPos q = at.offset(x, y, z); if (!L.getFluidState(q).isEmpty()) L.scheduleTick(q, L.getFluidState(q).getType(), 1 + (x + 20) % 7); }
        });
        c.waitTicks(400);
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            int wet = 0;
            Maze.Plan p = Maze.at(L.getSeed(), at.getX(), at.getZ(), Maze.depthAt(at.getY()));
            for (int x = p.i * 48; x < p.i * 48 + 48; x++) for (int z = p.j * 48; z < p.j * 48 + 48; z++) for (int y = -7; y < 5; y++) {
                BlockPos q = new BlockPos(x, Maze.floorY(p.d) + y, z);
                boolean was = !PipeDreams.at(p, x, q.getY(), z).getFluidState().isEmpty(), is = !L.getFluidState(q).isEmpty();
                if (is) wet++;
                if (was != is) throw new AssertionError("water got " + (is ? "to " : "away from ") + q + ", " + y + " from the floor: " + L.getBlockState(q));
            }
            BackroomsMod.LOGGER.info("[pipes] the garage holds {} blocks of water, and they stay", wet);
            if (wet < 200) throw new AssertionError("only " + wet + " blocks of water");
        });
    }

    private void left(ClientGameTestContext c, TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel L = PipeDreams.level(s);
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            p.setGameMode(GameType.SURVIVAL);
            BlockPos q = p.blockPosition().above(2);
            BlockState keep = L.getBlockState(q);
            Set<String> got = new HashSet<>();
            for (int k = 0; k < 120; k++) for (var b : List.of(PipeBlocks.LEFT, PipeBlocks.THERMOS, PipeBlocks.CARTON)) {
                L.setBlock(q, b.defaultBlockState(), 2);
                L.getBlockState(q).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false));
                if (!L.getBlockState(q).isAir()) throw new AssertionError(b + " can be taken twice");
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!p.getInventory().getItem(i).isEmpty()) got.add(p.getInventory().getItem(i).getItem().toString());
                p.getInventory().clearContent();
            }
            L.setBlock(q, keep, 2);
            BackroomsMod.LOGGER.info("[pipes] found in what's been left: {}", got);
            for (String n : List.of("battery", "almond_water", "duct_tape", "pipe_wrench")) if (got.stream().noneMatch(g -> g.endsWith(n))) throw new AssertionError("never a " + n + ": " + got);
        });
    }
}
