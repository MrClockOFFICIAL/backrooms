package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.gate.GateBlocks;
import net.lal.backrooms.gate.GateBuild;
import net.lal.backrooms.gate.GateConfig;
import net.lal.backrooms.gate.GateFrame;
import net.lal.backrooms.gate.GateMachine;
import net.lal.backrooms.gate.GateRingShape;
import net.lal.backrooms.gate.GateSim;
import net.lal.backrooms.gate.GateTravel;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddBlocks;
import net.lal.backrooms.rdd.RddConfig;
import net.lal.backrooms.rdd.RddController;
import net.lal.backrooms.rdd.RddInstall;
import net.lal.backrooms.rdd.RddResearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Reality Displacement Device's rules (GatePlayClientTest plays it by hand): what can be made and when, what the machine before it
 * turns into, where each tier can go, the way home, the odd hole that goes somewhere else, and that an open hole survives a save.
 */
public class RddClientTest implements FabricClientGameTest {
    private ClientGameTestContext ctx;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        RddConfig.get().researchSeconds = 2;
        GateConfig cfg = GateConfig.get();
        cfg.misfirePercent = new int[]{0, 0, 0};
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            server = sp.getServer();
            for (String s : new String[]{"gamerule doMobSpawning false", "time set 6000", "effect give @p resistance 99999 255 true", "gamemode survival @p"}) server.runCommand(s);
            ctx.waitTicks(5);
            recipes();
            research();
            old();
            places();
            home();
            nether();
            astray();
            saved();
            // a research paper, read
            ctx.runOnClient(mc -> Rdd.client.openDocument(4, false));
            ctx.waitTicks(5);
            shot("document_experiment_log");
            ctx.runOnClient(mc -> Rdd.client.openDocument(11, true));
            ctx.waitTicks(5);
            shot("terminal_facility_status");
            ctx.setScreen(() -> null);
        }
        net.lal.backrooms.Level0Dimension.paused = false;
        RddConfig.set(new RddConfig());
    }

    private void recipes() {
        server.runOnServer(s -> {
            var rm = s.getRecipeManager();
            for (int t = 1; t <= 3; t++) for (var k : GateBlocks.Kind.values()) check(rm.byKey(key("gate_" + k.name().toLowerCase(java.util.Locale.ROOT) + "_" + t)).isPresent(), "no recipe for " + k + " " + t);
            for (String m : new String[]{"reinforced_alloy", "circuit_board", "rubber", "advanced_circuit", "anomalous_alloy", "rdd_research_computer", "rdd_monitor", "rdd_keyboard", "rdd_guide", "blank_cassette", "walkman"})
                check(rm.byKey(key(m)).isPresent(), "no recipe for " + m);
            check(rm.byKey(key("electromagnetic_sensitive_block")).isEmpty(), "the old rift block can still be crafted");
            for (int t = 1; t <= 3; t++) for (String p : new String[]{"casing", "coil", "regulator", "computer", "core", "control", "generator", "cable"})
                check(rm.byKey(key("rdd_" + p + "_" + t)).isEmpty(), "the machine before this one can still be crafted: " + p + " " + t);
        });
        System.out.println("[rdd] recipes: all 24 new pieces, none of the old");
    }

    /** Tier 1 is free; the next wait for the research bar, filled by samples (each kind once) and trips. What was learnt from schematics still counts. */
    private void research() {
        check(result(new ItemStack(GateBlocks.of(GateBlocks.Kind.RING, 1))), "a tier 1 piece can't be taken from the grid with no research");
        check(!result(new ItemStack(GateBlocks.of(GateBlocks.Kind.RING, 2))), "a tier 2 piece could be taken with no research");
        server.runOnServer(s -> {
            ServerPlayer p = player(s);
            BlockPos o = p.blockPosition().offset(3, 40, 0);
            s.overworld().setBlock(o, GateBlocks.of(GateBlocks.Kind.COMPUTER, 1).defaultBlockState(), 3);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER, 3));
            use(s, s.overworld(), o);
            check(GateTravel.research(p) == 10 && p.getMainHandItem().getCount() == 2, "a sample taught " + GateTravel.research(p) + ", " + p.getMainHandItem().getCount() + " left");
            use(s, s.overworld(), o);
            check(GateTravel.research(p) == 10 && p.getMainHandItem().getCount() == 2, "the same kind of sample counted twice");
            s.overworld().removeBlock(o, false);
            p.getInventory().clearContent();
            GateTravel.learn(p, 90);
            check(GateTravel.allowed(p) == 2, "100 points didn't reach tier 2: " + GateTravel.allowed(p));
        });
        check(result(new ItemStack(GateBlocks.of(GateBlocks.Kind.RING, 2))), "a tier 2 piece still can't be taken");
        check(!result(new ItemStack(GateBlocks.of(GateBlocks.Kind.RING, 3))), "a tier 3 piece could be taken at tier 2");
        // a schematic at a research computer, as before
        BlockPos rc = server.computeOnServer(s -> {
            BlockPos at = player(s).blockPosition().offset(2, 0, 0);
            s.overworld().setBlock(at, RddResearch.RESEARCH_COMPUTER.defaultBlockState(), 3);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Rdd.SCHEMATICS[1]));
            use(s, s.overworld(), at);
            return at;
        });
        ctx.waitTicks(50);
        check(server.computeOnServer(s -> RddResearch.level(player(s))) == 0, "researched the second schematic without the first");
        server.runOnServer(s -> { player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Rdd.SCHEMATICS[0])); use(s, s.overworld(), rc); });
        ctx.waitTicks(60);
        check(server.computeOnServer(s -> RddResearch.level(player(s))) == 1, "analysing the first schematic did nothing");
        server.runOnServer(s -> { RddResearch.unlock(player(s), 2); RddResearch.unlock(player(s), 3); check(GateTravel.allowed(player(s)) == 3, "research from before doesn't count"); });
        System.out.println("[rdd] research: samples once each, tiers locked until learnt, schematics still count");
    }

    /** The old machine: every block gives its new piece, an old ring lets go, its computer keeps the tape in it. */
    private void old() {
        server.runOnServer(s -> {
            ServerLevel L = s.overworld();
            BlockPos at = new BlockPos(300, 150, 300);
            L.getChunk(at);
            for (int t = 1; t <= 3; t++) {
                Block[] was = {Rdd.CASING[t - 1], Rdd.COIL[t - 1], Rdd.CORE[t - 1], Rdd.REGULATOR[t - 1], Rdd.GENERATOR_BLOCK[t - 1], Rdd.COMPUTER[t - 1], Rdd.CONTROL[t - 1]};
                GateBlocks.Kind[] now = {GateBlocks.Kind.RING, GateBlocks.Kind.MAGNET, GateBlocks.Kind.CORE, GateBlocks.Kind.PUMP, GateBlocks.Kind.GENERATOR, GateBlocks.Kind.COMPUTER, GateBlocks.Kind.LAMP};
                for (int i = 0; i < was.length; i++) gives(L, at, was[i], GateBlocks.of(now[i], t));
            }
            for (Block w : RddInstall.WIRE) gives(L, at, w, GateBlocks.of(GateBlocks.Kind.CONDUIT, 1));
            gives(L, at, RddInstall.RING_FRAME, GateBlocks.of(GateBlocks.Kind.RING, 1));
            gives(L, at, RddInstall.TOWER, GateBlocks.of(GateBlocks.Kind.TOWER, 1));
            // one saved while it was running
            BlockPos o = new BlockPos(300, 150, 320);
            for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) {
                BlockPos q = GateRingShape.at(o, Direction.Axis.X, i, j);
                L.getChunk(q);
                if (GateRingShape.ring(i, j)) L.setBlock(q, Rdd.CASING[0].defaultBlockState().setValue(RddBlocks.FORMED, true), 3);
                else if (GateRingShape.opening(i, j)) L.setBlock(q, Rdd.RIFT.defaultBlockState(), 3);
            }
            BlockPos k = o.offset(4, 0, -3);
            L.setBlock(k, Rdd.COMPUTER[0].defaultBlockState(), 3);
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putLong("ring", o.asLong());
            tag.putString("ringAxis", "x");
            tag.putInt("stage", 5);
            L.getBlockEntity(k).loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, s.registryAccess(), tag));
            player(s).teleportTo(L, k.getX() + .5, k.getY() + 12, k.getZ() + .5, java.util.Set.of(), 0, 0, false);
            player(s).setNoGravity(true);
        });
        ctx.waitTicks(60);
        server.runOnServer(s -> {
            int formed = 0, rift = 0;
            for (BlockPos q : BlockPos.betweenClosed(new BlockPos(300, 150, 320), new BlockPos(308, 158, 320))) {
                BlockState st = s.overworld().getBlockState(q);
                if (st.is(Rdd.RIFT)) rift++;
                else if (st.hasProperty(RddBlocks.FORMED) && st.getValue(RddBlocks.FORMED)) formed++;
            }
            check(formed == 0 && rift == 0, "the old ring didn't let go: " + formed + " still formed, " + rift + " of the rift left");
            check(((RddController) s.overworld().getBlockEntity(new BlockPos(304, 150, 317))).drive().insert(new ItemStack(net.lal.backrooms.cassette.Cassettes.BLANK)), "the old computer won't take a tape");
        });
        System.out.println("[rdd] the old machine: every block gives its new piece; an old running ring lets go");
    }

    private static void gives(ServerLevel L, BlockPos at, Block was, Block now) {
        L.setBlock(at, was.defaultBlockState(), 2);
        List<ItemStack> d = Block.getDrops(L.getBlockState(at), L, at, L.getBlockEntity(at));
        check(d.size() == 1 && d.getFirst().is(now.asItem()), was + " gives " + d + " (wanted " + now + ")");
        L.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
    }

    /** What each tier lists, and a trip somewhere other than Level 0, and back. */
    private void places() {
        server.runOnServer(s -> {
            ServerPlayer p = player(s);
            p.removeAttached(GateTravel.BEEN);
            check(GateTravel.listed(p, 1).equals(List.of("level0")), "tier 1 lists " + GateTravel.listed(p, 1));
            check(GateTravel.listed(p, 2).equals(List.of("level0", "parking_lot", "deep_pools")), "tier 2 lists " + GateTravel.listed(p, 2));
            check(GateTravel.listed(p, 3).equals(GateTravel.listed(p, 2)), "tier 3 lists places nobody's been: " + GateTravel.listed(p, 3));
            p.setAttached(GateTravel.BEEN, List.of("level94", "collective", "lattice", "pipe_dreams", "clock"));
            List<String> l = GateTravel.listed(p, 3);
            check(l.size() == 4 && l.contains("motion"), "tier 3 lists " + l + " after Motion and the places never to be listed");
        });
        for (String[] w : new String[][]{{"2", "parking_lot", "level1"}, {"3", "motion", "level94"}}) {
            BlockPos o = new BlockPos(700 + 60 * Integer.parseInt(w[0]), 150, 300), k = built(null, o, Integer.parseInt(w[0]));
            into(k, w[1], "backrooms:" + w[2]);
            String far = server.computeOnServer(s -> { GateMachine m = machine(s, Level.OVERWORLD, k); return m.farDim() == null ? "none" : m.farDim().identifier() + " " + (s.getLevel(m.farDim()).getBlockState(m.far()).is(GateBlocks.FAR)); });
            check(far.equals("backrooms:" + w[2] + " true"), w[1] + "'s far end: " + far);
            // out of it, and in again: home
            server.runOnServer(s -> { GateMachine m = machine(s, Level.OVERWORLD, k); player(s).teleportTo(s.getLevel(m.farDim()), m.far().getX() + .5, m.far().getY() + 6, m.far().getZ() + .5, java.util.Set.of(), 0, 0, false); });
            ctx.waitTicks(6);
            server.runOnServer(s -> { GateMachine m = machine(s, Level.OVERWORLD, k); player(s).teleportTo(s.getLevel(m.farDim()), m.far().getX() + .5, m.far().getY(), m.far().getZ() + .5, java.util.Set.of(), 0, 0, false); });
            arrive("minecraft:overworld", "coming back from " + w[1]);
            shutDown(Level.OVERWORLD, k);
            check(server.computeOnServer(s -> machine(s, Level.OVERWORLD, k).farDim() == null), w[1] + "'s far end stayed after it shut");
        }
        System.out.println("[rdd] tier 2 to the Parking Lot and back, tier 3 to Motion and back; lists right");
    }

    /** Built in Level 0 it goes home, twelve steps out for each one in. */
    private void home() {
        server.runCommand("execute in backrooms:level0 run tp @p 40.5 230 40.5");
        ctx.waitTicks(30);
        BlockPos o = new BlockPos(40, 220, 40), k = built(BackroomsDims.LEVEL0, o, 1);
        into(k, BackroomsDims.LEVEL0, "home", "minecraft:overworld");
        Vec3 at = server.computeOnServer(s -> player(s).position());
        check(Math.abs(at.x - 44 * 12) < 40 && Math.abs(at.z - 40 * 12) < 40, "home from 44, 40 came out at " + at);
        shutDown(BackroomsDims.LEVEL0, k);
        System.out.printf("[rdd] home from Level 0 at 44, 40: out at %.0f, %.0f%n", at.x, at.z);
    }

    private void nether() {
        server.runOnServer(s -> {
            for (var d : List.of(Level.NETHER, Level.END, BackroomsDims.FISHER_MILL)) {
                if (d == BackroomsDims.FISHER_MILL) continue;
                check(!GateTravel.allowedIn(s.getLevel(d)), "it runs in " + d.identifier());
            }
            ServerLevel pipes = s.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("backrooms", "pipe_dreams")));
            check(pipes == null || !GateTravel.allowedIn(pipes), "it runs in Pipe Dreams");
        });
    }

    /** One in twenty on the first tier isn't Level 0 at all, and there's no way back through it. */
    private void astray() {
        GateConfig.get().misfirePercent = new int[]{100, 0, 0};
        BlockPos k = built(null, new BlockPos(960, 150, 300), 1);
        into(k, "level0", "backrooms:collective");
        check(server.computeOnServer(s -> { GateMachine m = machine(s, Level.OVERWORLD, k); return !s.getLevel(m.farDim()).getBlockState(m.far()).is(GateBlocks.FAR); }), "a hole that went astray has a way back");
        GateConfig.get().misfirePercent = new int[]{0, 0, 0};
        server.runCommand("execute in minecraft:overworld run tp @p 964.5 160 306.5");
        ctx.waitTicks(20);
        shutDown(Level.OVERWORLD, k);
        System.out.println("[rdd] a hole gone astray: one way");
    }

    /** Written out and read back in with the hole open, it's still open, still goes to the same place. */
    private void saved() {
        BlockPos k = built(null, new BlockPos(1040, 150, 300), 1);
        into(k, "level0", "backrooms:level0");
        server.runCommand("execute in minecraft:overworld run tp @p 1044.5 160 309.5");
        ctx.waitTicks(20);
        server.runOnServer(s -> {
            GateMachine m = machine(s, Level.OVERWORLD, k);
            var far = m.far();
            var tag = m.saveWithFullMetadata(s.registryAccess());
            var n = (GateMachine) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(k, m.getBlockState(), tag, s.registryAccess());
            check(n != null && n.sim.hole() && n.sim.phase == GateSim.Phase.OPEN && far.equals(n.far()) && n.farDim() == BackroomsDims.LEVEL0 && n.dest.equals("level0"), "read back in, the open hole is different");
        });
        shutDown(Level.OVERWORLD, k);
        System.out.println("[rdd] an open hole survives a save");
    }

    // ---------------------------------------------------------------- doing it

    /** A whole machine on a floor, with the player beside it. */
    private BlockPos built(ResourceKey<Level> dim, BlockPos o, int t) {
        ResourceKey<Level> d = dim == null ? Level.OVERWORLD : dim;
        server.runOnServer(s -> {
            for (BlockPos q : BlockPos.betweenClosed(o.offset(-3, -1, -5), o.offset(14, -1, 9))) { s.getLevel(d).getChunk(q); s.getLevel(d).setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), 2); }
            player(s).setNoGravity(false);
        });
        BlockPos k = server.computeOnServer(s -> GateBuild.build(s.getLevel(d), o, t, true));
        server.runCommand(String.format(java.util.Locale.ROOT, "execute in %s run tp @p %.1f %d %.1f 180 0", d.identifier(), o.getX() + 4.5, o.getY() + 1, o.getZ() + 7.5));
        ctx.waitTicks(30);
        check(server.computeOnServer(s -> GateFrame.look(s.getLevel(d), k).ready()), "built, and not ready");
        return k;
    }

    private void into(BlockPos k, String dest, String want) { into(k, Level.OVERWORLD, dest, want); }

    /** Holds it open (its needles are GatePlayClientTest's business) and stands the player in the opening. */
    private void into(BlockPos k, ResourceKey<Level> d, String dest, String want) {
        server.runOnServer(s -> {
            GateMachine m = machine(s, d, k);
            m.dest = dest;
            m.sim.tier = GateFrame.look(s.getLevel(d), k).tier;
            m.sim.phase = GateSim.Phase.OPENING;
        });
        for (int i = 0; i < 60 && server.computeOnServer(s -> machine(s, d, k).sim.phase) != GateSim.Phase.OPEN; i++) { steady(d, k); ctx.waitTicks(10); }
        check(server.computeOnServer(s -> machine(s, d, k).sim.phase) == GateSim.Phase.OPEN, "it never opened: " + server.computeOnServer(s -> machine(s, d, k).sim.phase));
        server.runOnServer(s -> {
            machine(s, d, k).sim.timer = 0;
            BlockPos c = machine(s, d, k).frame.at(4, 1);
            player(s).teleportTo(s.getLevel(d), c.getX() + .5, c.getY(), c.getZ() + .5, java.util.Set.of(), 0, 0, false);
        });
        arrive(want, "through to " + dest);
        steady(d, k);
    }

    private void steady(ResourceKey<Level> d, BlockPos k) { server.runOnServer(s -> { var m = machine(s, d, k).sim; for (int i = 0; i < 4; i++) m.at[i] = m.band[i]; m.strain = 0; }); }

    private void arrive(String want, String what) {
        for (int i = 0; i < 700; i++) {
            if (server.computeOnServer(s -> player(s).level().dimension().identifier().toString()).equals(want)) { ctx.waitTicks(10); return; }
            ctx.waitTick();
        }
        throw new AssertionError(what + ": still in " + server.computeOnServer(s -> player(s).level().dimension().identifier().toString()));
    }

    private void shutDown(ResourceKey<Level> d, BlockPos k) {
        server.runOnServer(s -> { s.getLevel(d).getChunk(k); s.getLevel(d).setChunkForced(k.getX() >> 4, k.getZ() >> 4, true); machine(s, d, k).sim.close(); });
        for (int i = 0; i < 60 && server.computeOnServer(s -> machine(s, d, k).sim.hole()); i++) { steady(d, k); ctx.waitTicks(10); }
        check(!server.computeOnServer(s -> machine(s, d, k).sim.hole()), "it wouldn't shut: " + server.computeOnServer(s -> machine(s, d, k).sim.phase));
    }

    private static GateMachine machine(MinecraftServer s, ResourceKey<Level> d, BlockPos k) { s.getLevel(d).getChunk(k); return (GateMachine) s.getLevel(d).getBlockEntity(k); }

    /** Whether this can come out of a crafting grid: its own recipe's ingredients, put in by hand. */
    private boolean result(ItemStack want) {
        return server.computeOnServer(s -> {
            ServerPlayer p = player(s);
            var r = (net.minecraft.world.item.crafting.ShapedRecipe) s.getRecipeManager().byKey(key(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(want.getItem()).getPath())).orElseThrow().value();
            CraftingMenu menu = new CraftingMenu(77, p.getInventory(), ContainerLevelAccess.create(s.overworld(), p.blockPosition()));
            for (int y = 0; y < r.getHeight(); y++) for (int x = 0; x < r.getWidth(); x++) {
                var in = r.getIngredients().get(x + y * r.getWidth());
                if (in.isPresent()) menu.getSlot(1 + y * 3 + x).set(new ItemStack(in.get().items().findFirst().orElseThrow()));
            }
            boolean got = menu.getSlot(0).getItem().is(want.getItem());
            for (int i = 0; i <= 9; i++) menu.getSlot(i).set(ItemStack.EMPTY);
            return got;
        });
    }

    private static void use(MinecraftServer s, ServerLevel L, BlockPos at) {
        L.getBlockState(at).useItemOn(player(s).getMainHandItem(), L, player(s), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private void shot(String n) { ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rdd"))); }

    private static ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key(String id) { return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("backrooms", id)); }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
}
