package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.Rdd.Part;
import net.lal.backrooms.rdd.RddBlocks;
import net.lal.backrooms.rdd.RddConfig;
import net.lal.backrooms.rdd.RddInstall;
import net.lal.backrooms.rdd.RddController;
import net.lal.backrooms.rdd.RddGenerator;
import net.lal.backrooms.rdd.RddMultiblock;
import net.lal.backrooms.rdd.RddPortals;
import net.lal.backrooms.rdd.RddResearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Reality Displacement Device, end to end: its recipes and the research lock, the research computer, building a machine and
 * the checks on it, fuelling it, the five-stage activation, the rift (overworld to Level 0 at 1:12 and back through the same
 * pair), negative coordinates, two rifts at once, a machine in Level 0, refusal in the Nether, malfunctions (a shock that
 * doesn't kill, worn parts), upgrading by swapping parts, the three screens, and photos of it all.
 */
public class RddClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 800;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = false;
        Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        RddConfig cfg = new RddConfig();
        cfg.activationSeconds = new int[]{8, 6, 4};
        cfg.riftSeconds = new int[]{40, 60, 80};
        cfg.malfunctionChance = new double[]{0, 0, 0};
        cfg.researchSeconds = 2;
        cfg.wearChance = 0;
        // no misfires into The Collective here (the Collective test has those)
        cfg.destinations = java.util.List.of(java.util.Map.of("level0", 1.0), java.util.Map.of("level0", 1.0), java.util.Map.of("level0", 1.0));
        RddConfig.set(cfg);
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 13000");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");
            server.runCommand("gamemode creative @p");

            // ---- 1. recipes: every part has one, and the old electromagnetic block's is gone
            server.runOnServer(s -> {
                var rm = s.getRecipeManager();
                for (int t = 1; t <= 3; t++)
                    for (String p : new String[]{"casing", "coil", "regulator", "computer", "core", "control", "generator"})
                        check(rm.byKey(key("rdd_" + p + "_" + t)).isPresent(), "no recipe for rdd_" + p + "_" + t);
                for (String m : new String[]{"reinforced_alloy", "circuit_board", "rubber", "advanced_circuit", "anomalous_alloy", "rdd_research_computer",
                        "rdd_wire", "rdd_wire_hazard", "rdd_wire_braided", "rdd_magnet_tower", "rdd_monitor", "rdd_keyboard", "blank_cassette", "walkman"})
                    check(rm.byKey(key(m)).isPresent(), "no recipe for " + m);
                check(rm.byKey(key("electromagnetic_sensitive_block")).isEmpty(), "the old rift block can still be crafted");
                for (int t = 1; t <= 3; t++) check(rm.byKey(key("rdd_cable_" + t)).isEmpty(), "the old pipe cable can still be crafted");
            });

            // ---- 2. the research lock, through a real crafting grid, and research by analysing a schematic
            String[] grid = {"CIC", "CRC", " I "};
            boolean lockedBefore = server.computeOnServer(s -> craft(s, grid).isEmpty());
            check(lockedBefore, "a rudimentary coil could be crafted before any research");
            BlockPos rc = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos at = p.blockPosition().offset(2, 0, 0);
                s.overworld().setBlock(at, RddResearch.RESEARCH_COMPUTER.defaultBlockState(), Block.UPDATE_ALL);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Rdd.SCHEMATICS[1]));
                return at;
            });
            server.runOnServer(s -> useItemOn(s, rc));                                // tier 2 first: refused (needs tier 1)
            ctx.waitTicks(50);
            check(server.computeOnServer(s -> RddResearch.level(player(s))) == 0, "researched tier 2 without tier 1");
            server.runOnServer(s -> {
                player(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Rdd.SCHEMATICS[0]));
                useItemOn(s, rc);
            });
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> RddResearch.level(player(s))) == 1, "analysing the tier 1 schematic didn't unlock tier 1");
            ItemStack coil = server.computeOnServer(s -> craft(s, grid));
            check(coil.is(Rdd.COIL[0].asItem()), "a rudimentary coil couldn't be crafted after research (got " + coil + ")");
            server.runOnServer(s -> { RddResearch.unlock(player(s), 2); RddResearch.unlock(player(s), 3); });
            System.out.println("[rdd] recipes present; research lock and analysis work");

            // ---- 3. a rudimentary machine, out in the world at (1200, 100, 600), facing along x
            BlockPos o1 = new BlockPos(1200, 100, 600);
            tp(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 9, 0, 0);
            ctx.waitTicks(20);
            BlockPos comp1 = server.computeOnServer(s -> build(s.overworld(), o1, 1));
            String probs = server.computeOnServer(s -> problems(s.overworld(), comp1));
            check(probs.isEmpty(), "a complete tier 1 machine fails its check: " + probs);
            // take a coil away: the check says what and where
            server.runOnServer(s -> s.overworld().setBlock(o1.offset(7, 7, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
            String missing = server.computeOnServer(s -> problems(s.overworld(), comp1));
            System.out.println("[rdd] with a coil missing: " + missing);
            check(missing.contains("coil") && missing.contains(String.valueOf(o1.getX() + 7)), "the missing coil isn't reported: " + missing);
            server.runOnServer(s -> s.overworld().setBlock(o1.offset(7, 7, 0), Rdd.COIL[0].defaultBlockState(), Block.UPDATE_ALL));
            // the electromagnetic towers: both needed, both wired in
            server.runOnServer(s -> { for (int k = 3; k >= 0; k--) s.overworld().setBlock(o1.offset(11, k, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); });
            String noTower = server.computeOnServer(s -> problems(s.overworld(), comp1));
            System.out.println("[rdd] with the right tower gone: " + noTower);
            check(noTower.contains("tower") && noTower.contains("right"), "the missing tower isn't reported: " + noTower);
            server.runOnServer(s -> tower(s.overworld(), o1.offset(11, 0, 0)));
            server.runOnServer(s -> s.overworld().setBlock(o1.offset(-1, 0, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
            String unwired = server.computeOnServer(s -> problems(s.overworld(), comp1));
            System.out.println("[rdd] with the left tower's wire cut: " + unwired);
            check(unwired.contains("wired") && unwired.contains("left"), "the unwired tower isn't reported: " + unwired);
            server.runOnServer(s -> s.overworld().setBlock(o1.offset(-1, 0, 0), ((RddInstall.Wire) RddInstall.WIRE[0]).connectTest(s.overworld(), o1.offset(-1, 0, 0)), Block.UPDATE_ALL));
            check(server.computeOnServer(s -> problems(s.overworld(), comp1)).isEmpty(), "the machine isn't whole again");
            server.runOnServer(s -> decorate(s.overworld(), o1));
            // the cradle (optional): seven of its eight frames, then the last; whole, it locks together and holds the ring steadier
            List<BlockPos> cradle = RddMultiblock.cradleCells(o1, Direction.Axis.X);
            server.runOnServer(s -> { for (int k = 0; k < 7; k++) s.overworld().setBlock(cradle.get(k), RddInstall.RING_FRAME.defaultBlockState(), Block.UPDATE_ALL); });
            check(server.computeOnServer(s -> problems(s.overworld(), comp1)).isEmpty(), "a half-built cradle stops the machine");
            check(!server.computeOnServer(s -> RddMultiblock.check(s.overworld(), comp1).cradled()), "seven frames count as a cradle");
            server.runOnServer(s -> s.overworld().setBlock(cradle.get(7), RddInstall.RING_FRAME.defaultBlockState(), Block.UPDATE_ALL));
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> s.overworld().getBlockState(o1.offset(4, 0, 0)).getValue(RddBlocks.FORMED)), "the finished ring didn't lock together");
            check(server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).cradled()), "the whole cradle didn't lock together");
            check(server.computeOnServer(s -> s.overworld().getBlockState(cradle.get(0)).getValue(RddBlocks.FORMED)), "the cradle's frames didn't hide");
            System.out.println("[rdd] the ring sits in its cradle");
            look(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 11, new Vec3(o1.getX() + 4.5, o1.getY() + 4.5, o1.getZ() + 0.5));
            snap(ctx, sp, "machine_tier1");
            look(ctx, server, o1.getX() - 4.5, o1.getY(), o1.getZ() - 12, new Vec3(o1.getX() + 1.5, o1.getY() + 2.5, o1.getZ() + 1));
            snap(ctx, sp, "lab_installation");

            // the screen, with no fuel
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).open(player(s)));
            ctx.waitTicks(10);
            snap(ctx, sp, "screen_tier1_no_power");
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).action(player(s), 0));
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).stage()) == 0, "it started without power");
            ctx.setScreen(() -> null);
            // fuel (by hand, the real way: coal) and activate
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                RddGenerator g = gen(s.overworld(), o1);
                g.feed(new ItemStack(Items.COAL, 1), p);
                check(!g.accepts(new ItemStack(Items.LAVA_BUCKET)), "a basic generator accepts lava");
                g.charge(30000);
            });
            ctx.waitTicks(40);
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).action(player(s), 0));
            ctx.waitTicks(4);
            check(server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).stage()) == RddController.INIT, "it didn't start");
            look(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 11, new Vec3(o1.getX() + 4.5, o1.getY() + 4.5, o1.getZ() + 0.5));
            int[] seenStages = new int[6];
            for (int i = 0; i < 40; i++) {
                ctx.waitTicks(5);
                int st = server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).stage());
                if (seenStages[st]++ == 0 && st >= RddController.UNSTABLE) snap(ctx, sp, "activation_stage" + st);
                if (st == RddController.OPEN) break;
            }
            for (int st = 1; st <= 5; st++) check(seenStages[st] > 0, "stage " + st + " never happened");
            snap(ctx, sp, "rift_open_overworld");
            // a GIF of the rift, close up
            look(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 5, new Vec3(o1.getX() + 4.5, o1.getY() + 4.5, o1.getZ() + 0.5));
            for (int f = 0; f < 16; f++) {
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format("gif_rift_%02d", f)).withSize(800, 450).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
            // the screen, rift open
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).open(player(s)));
            ctx.waitTicks(10);
            snap(ctx, sp, "screen_tier1_rift_open");
            ctx.setScreen(() -> null);

            // ---- 4. through: the far end is at x / 12, z / 12 in Level 0, on the floor for this height
            RddPortals.Portal p1 = server.computeOnServer(s -> RddPortals.data(s).portals().get(0));
            System.out.printf(Locale.ROOT, "[rdd] portal %d: %s %s -> %s %s, tier %d%n", p1.id(), p1.fromDim(), p1.from(), p1.toDim(), p1.to(), p1.tier());
            check(p1.toDim().equals("backrooms:level0"), "the rift doesn't lead to Level 0");
            int ex = Math.floorDiv(o1.getX() + 4, 12), ez = Math.floorDiv(o1.getZ(), 12);
            check(Math.abs(p1.to().getX() - ex) <= 60 && Math.abs(p1.to().getZ() - ez) <= 60, "the far end " + p1.to() + " isn't near " + ex + ", " + ez);
            // (the Level 0 update's V3 sections have one main floor, so the far end is on it whatever the machine's height; the old twelve-floor sections still match the height)
            boolean v3 = server.computeOnServer(s -> net.lal.backrooms.BackroomsTiles.get(Level0Dimension.level(s)).isV3(Math.floorDiv(ex, 200), Math.floorDiv(ez, 200)));
            int floorK = v3 ? 0 : Level0Dimension.arrivalFloor(o1.getY());
            int base = server.computeOnServer(s -> net.lal.backrooms.BackroomsTiles.get(Level0Dimension.level(s)).floorY(Math.floorDiv(ex, 200), Math.floorDiv(ez, 200)));
            System.out.printf(Locale.ROOT, "[rdd] machine at y %d -> floor %d (base %d): far end at y %d%n", o1.getY(), floorK, base, p1.to().getY());
            check(p1.to().getY() == base + floorK * 8 + 1, "the far end isn't on floor " + floorK);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.teleportTo(s.overworld(), o1.getX() + 4.5, o1.getY() + 1, o1.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(10);
            String dimIn = server.computeOnServer(s -> player(s).level().dimension().identifier().toString());
            BlockPos inAt = server.computeOnServer(s -> player(s).blockPosition());
            System.out.println("[rdd] stepped through to " + dimIn + " " + inAt);
            check(dimIn.equals("backrooms:level0") && inAt.distManhattan(p1.to()) <= 3, "walking into the rift didn't arrive by its far end");
            ctx.waitTicks(20);
            look(ctx, server, inAt.getX() + 0.5, inAt.getY(), inAt.getZ() + 0.5, Vec3.atCenterOf(p1.to().above()));
            server.runOnServer(s -> { ServerPlayer p = player(s); BlockPos b = p.blockPosition(); Vec3 d = Vec3.atCenterOf(p1.to().above()).subtract(p.position()).normalize();
                p.teleportTo((ServerLevel) p.level(), b.getX() + 0.5 - d.x * 3, b.getY(), b.getZ() + 0.5 - d.z * 3, java.util.Set.of(), p.getYRot(), 0, false); });
            ctx.waitTicks(30);
            snap(ctx, sp, "rift_far_end_level0");
            // and back, through the same pair
            ctx.waitTicks(60);
            server.runOnServer(s -> player(s).teleportTo(Level0Dimension.level(s), p1.to().getX() + 0.5, p1.to().getY(), p1.to().getZ() + 0.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(10);
            BlockPos back = server.computeOnServer(s -> player(s).blockPosition());
            String dimBack = server.computeOnServer(s -> player(s).level().dimension().identifier().toString());
            System.out.println("[rdd] back through to " + dimBack + " " + back);
            check(dimBack.equals("minecraft:overworld") && back.closerThan(o1.offset(4, 1, 0), 4), "coming back didn't arrive at the machine");

            // ---- 4b. the console: power decides how far it goes, the field has to match it, the towers follow
            tp(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 9, 0, 0);
            ctx.waitTicks(10);
            java.util.function.Function<MinecraftServer, RddController> m1 = s -> (RddController) s.overworld().getBlockEntity(comp1);
            server.runOnServer(s -> gen(s.overworld(), o1).charge(30000));
            server.runOnServer(s -> m1.apply(s).command(player(s), "set", "power", 50));
            for (int i = 0; i < 60 && server.computeOnServer(s -> m1.apply(s).stage()) != RddController.FORMING; i++) ctx.waitTicks(5);
            check(server.computeOnServer(s -> m1.apply(s).stage()) == RddController.FORMING, "at 50% it didn't build up to the rift forming");
            ctx.waitTicks(120);
            check(server.computeOnServer(s -> m1.apply(s).stage()) == RddController.FORMING, "at 50% it went past forming");
            int[] tw = server.computeOnServer(s -> {
                var te = (RddInstall.TowerEntity) s.overworld().getBlockEntity(o1.offset(-2, 0, 0));
                return new int[]{te.power, te.field, te.linked() ? 1 : 0};
            });
            System.out.printf(Locale.ROOT, "[rdd] at 50%%: held at forming; the left tower runs at power %d, field %d, linked %d%n", tw[0], tw[1], tw[2]);
            check(tw[0] == 50 && tw[2] == 1, "the tower doesn't follow the console");
            server.runOnServer(s -> m1.apply(s).command(player(s), "set", "power", 20));
            for (int i = 0; i < 60 && server.computeOnServer(s -> m1.apply(s).stage()) != RddController.SYNC; i++) ctx.waitTicks(5);
            ctx.waitTicks(100);
            check(server.computeOnServer(s -> m1.apply(s).stage()) <= RddController.SYNC && server.computeOnServer(s -> m1.apply(s).stage()) >= RddController.INIT,
                    "at 20% it didn't fall back to the coils and hold there");
            server.runOnServer(s -> { m1.apply(s).command(player(s), "set", "power", 100); m1.apply(s).command(player(s), "set", "field", 100); });
            for (int i = 0; i < 80 && server.computeOnServer(s -> m1.apply(s).stage()) != RddController.OPEN; i++) ctx.waitTicks(5);
            check(server.computeOnServer(s -> m1.apply(s).stage()) == RddController.OPEN, "at 100% it didn't open");
            look(ctx, server, o1.getX() + 4.5, o1.getY() + 1, o1.getZ() - 15, new Vec3(o1.getX() + 4.5, o1.getY() + 3.5, o1.getZ() + 0.5));
            snap(ctx, sp, "towers_running");
            for (int f = 0; f < 12; f++) {
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format("gif_towers_%02d", f)).withSize(800, 450).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
            // the computer's desktop, from its monitor
            server.runOnServer(s -> m1.apply(s).openDesktop(player(s)));
            ctx.waitTicks(50);
            check(ctx.computeOnClient(mc -> mc.gui.screen() instanceof net.lal.backrooms.rdd.client.DesktopScreen), "the desktop didn't open");
            snap(ctx, sp, "desktop_rdd_control");
            ctx.runOnClient(mc -> ((net.lal.backrooms.rdd.client.DesktopScreen) mc.gui.screen()).open("diag"));
            ctx.waitTicks(5);
            snap(ctx, sp, "desktop_diagnostics");
            ctx.setScreen(() -> null);
            // overdriven, with the field left behind: it tears itself apart (field mismatch)
            server.runOnServer(s -> { m1.apply(s).command(player(s), "set", "power", 120); m1.apply(s).command(player(s), "set", "field", 5); });
            look(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 11, new Vec3(o1.getX() + 4.5, o1.getY() + 4.5, o1.getZ() + 0.5));
            ctx.waitTicks(30);
            snap(ctx, sp, "rift_unstable");
            for (int i = 0; i < 80 && server.computeOnServer(s -> m1.apply(s).stage()) != 0; i++) ctx.waitTicks(5);
            String last = server.computeOnServer(s -> m1.apply(s).log().isEmpty() ? "" : m1.apply(s).log().get(0));
            System.out.println("[rdd] overdriven with the field at 5%: " + last);
            check(server.computeOnServer(s -> m1.apply(s).stage()) == 0 || last.contains("field"), "the mismatched field didn't bring it down");
            // switched off: everything stops, and the window's only a ghost
            server.runOnServer(s -> m1.apply(s).command(player(s), "set", "on", 0));
            ctx.waitTicks(30);
            check(server.computeOnServer(s -> m1.apply(s).stage()) == 0 && !server.computeOnServer(s -> m1.apply(s).on()), "switched off, it kept going");
            snap(ctx, sp, "ring_powered_down");
            // and on again, at full power with the field matched: its rift opens again (the next machine's makes two)
            server.runOnServer(s -> { gen(s.overworld(), o1).charge(30000); m1.apply(s).command(player(s), "set", "power", 100); m1.apply(s).command(player(s), "set", "field", 100);
                m1.apply(s).command(player(s), "set", "on", 1); });
            for (int i = 0; i < 120 && server.computeOnServer(s -> m1.apply(s).stage()) != RddController.OPEN; i++) ctx.waitTicks(5);
            check(server.computeOnServer(s -> m1.apply(s).stage()) == RddController.OPEN, "switched back on at full power, it didn't open again");

            // ---- 5. a second machine at negative coordinates (tier 2, with a module): its own, separate pair
            BlockPos o2 = new BlockPos(-1200, 100, -600);
            tp(ctx, server, o2.getX() + 4.5, o2.getY() + 1, o2.getZ() - 9, 0, 0);
            ctx.waitTicks(20);
            BlockPos comp2 = server.computeOnServer(s -> build(s.overworld(), o2, 2));
            server.runOnServer(s -> {
                check(RddMultiblock.check(s.overworld(), comp2).tier == 2, "the tier 2 machine isn't tier 2");
                ItemStack mod = new ItemStack(Rdd.MODULES[Rdd.ModuleKind.SPEED.ordinal()]);
                ((RddController) s.overworld().getBlockEntity(comp2)).install(mod, player(s));
                gen(s.overworld(), o2).charge(80000);
                ((RddController) s.overworld().getBlockEntity(comp2)).action(player(s), 0);
            });
            look(ctx, server, o2.getX() + 4.5, o2.getY(), o2.getZ() - 11, new Vec3(o2.getX() + 4.5, o2.getY() + 4.5, o2.getZ() + 0.5));
            waitStage(ctx, server, Level.OVERWORLD, comp2, RddController.OPEN, 300);
            snap(ctx, sp, "machine_tier2_rift_open");
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp2)).open(player(s)));
            ctx.waitTicks(10);
            snap(ctx, sp, "screen_tier2");
            ctx.setScreen(() -> null);
            List<RddPortals.Portal> both = server.computeOnServer(s -> List.copyOf(RddPortals.data(s).portals()));
            check(both.size() == 2, "two machines, " + both.size() + " rifts");
            RddPortals.Portal p2 = both.get(1);
            System.out.printf(Locale.ROOT, "[rdd] portal %d: %s -> %s (expected about %d, %d)%n", p2.id(), p2.from(), p2.to(), Math.floorDiv(o2.getX() + 4, 12), Math.floorDiv(o2.getZ(), 12));
            check(Math.abs(p2.to().getX() - Math.floorDiv(o2.getX() + 4, 12)) <= 60 && Math.abs(p2.to().getZ() - Math.floorDiv(o2.getZ(), 12)) <= 60, "the negative machine's far end is off");
            check(p2.to().distManhattan(p1.to()) > 100, "two machines' rifts lead to the same place");

            // ---- 6. close one: the other stays
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp2)).action(player(s), 1));
            ctx.waitTicks(5);
            List<RddPortals.Portal> left = server.computeOnServer(s -> List.copyOf(RddPortals.data(s).portals()));
            check(left.size() == 1 && left.get(0).id() == both.get(0).id(), "closing one rift closed the wrong one");
            check(server.computeOnServer(s -> s.overworld().getBlockState(p2.fromBlocks().get(0)).isAir()), "the closed rift's blocks are still there");
            check(server.computeOnServer(s -> s.overworld().getBlockState(p1.fromBlocks().get(0)).is(Rdd.RIFT)), "the other rift's blocks went too");
            String log2 = server.computeOnServer(s -> String.join(" | ", ((RddController) s.overworld().getBlockEntity(comp2)).log()));
            System.out.println("[rdd] tier 2 log: " + log2);
            check(log2.contains("emergency"), "the emergency shutdown isn't in the log");

            // ---- 7. the portals are saved data: they survive being written out and read back
            server.runOnServer(s -> {
                var ops = s.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
                var data = RddPortals.data(s);
                var tag = RddPortals.Data.TYPE.codec().encodeStart(ops, data).getOrThrow();
                var read = RddPortals.Data.TYPE.codec().parse(ops, tag).getOrThrow();
                check(read.portals().size() == data.portals().size() && read.portals().get(0).equals(data.portals().get(0)), "the portals don't round-trip through saving");
            });

            // ---- 8. a machine in Level 0 leads out to the overworld at x 12
            BlockPos l0spot = p1.to().offset(20, 0, 20);
            BlockPos o3 = server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                BlockPos o = new BlockPos(l0spot.getX(), 200, l0spot.getZ());
                return o;
            });
            server.runOnServer(s -> player(s).teleportTo(Level0Dimension.level(s), o3.getX() + 4.5, o3.getY() + 1, o3.getZ() - 9, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(20);
            BlockPos comp3 = server.computeOnServer(s -> build(Level0Dimension.level(s), o3, 3));
            server.runOnServer(s -> {
                gen(Level0Dimension.level(s), o3).charge(250000);
                ((RddController) Level0Dimension.level(s).getBlockEntity(comp3)).action(player(s), 0);
            });
            look(ctx, server, o3.getX() + 4.5, o3.getY(), o3.getZ() - 11, new Vec3(o3.getX() + 4.5, o3.getY() + 4.5, o3.getZ() + 0.5));
            for (int f = 0; f < 24; f++) {                                           // a GIF of it coming up: rings turning, the window opening
                ctx.waitTicks(4);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format("gif_t3_%02d", f)).withSize(800, 450).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
            waitStage(ctx, server, BackroomsDims.LEVEL0, comp3, RddController.OPEN, 200);
            snap(ctx, sp, "machine_tier3_level0_rift_open");
            server.runOnServer(s -> ((RddController) Level0Dimension.level(s).getBlockEntity(comp3)).open(player(s)));
            ctx.waitTicks(10);
            snap(ctx, sp, "screen_tier3");
            ctx.setScreen(() -> null);
            RddPortals.Portal p3 = server.computeOnServer(s -> RddPortals.data(s).portals().stream().filter(p -> p.fromDim().equals("backrooms:level0")).findFirst().orElseThrow());
            System.out.printf(Locale.ROOT, "[rdd] Level 0 portal %s -> %s %s (expected about %d, %d)%n", p3.from(), p3.toDim(), p3.to(), (o3.getX() + 4) * 12, o3.getZ() * 12);
            check(p3.toDim().equals("minecraft:overworld") && Math.abs(p3.to().getX() - (o3.getX() + 4) * 12) <= 14 && Math.abs(p3.to().getZ() - o3.getZ() * 12) <= 14,
                    "the Level 0 machine's rift doesn't lead to x 12 in the overworld");

            // ---- 9. refused in the Nether
            String nether = server.computeOnServer(s -> {
                ServerLevel N = s.getLevel(Level.NETHER);
                BlockPos o = new BlockPos(0, 100, 0);
                BlockPos c = build(N, o, 1);
                gen(N, o).charge(30000);
                RddController rc2 = (RddController) N.getBlockEntity(c);
                rc2.action(player(s), 0);
                return rc2.stage() + "";
            });
            check(nether.equals("0"), "the machine started in the Nether");
            check(!RddPortals.allowedIn(server.computeOnServer(s -> s.getLevel(BackroomsDims.FISHER_MILL))), "the machine is allowed in the Fisher Mill");

            // ---- 10. malfunctions: a shock that hurts but never kills at full health, and a part wearing out
            cfg.malfunctionChance = new double[]{1, 1, 0};
            cfg.wearChance = 1;
            server.runCommand("gamemode survival @p");
            server.runCommand("effect clear @p");
            RddController.shocks = 0;
            server.runOnServer(s -> player(s).teleportTo(s.overworld(), o1.getX() + 4.5, o1.getY() + 1, o1.getZ() - 2, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(10);
            int faults = 0;
            float lowest = 20;
            for (int run = 0; run < 8 || (RddController.shocks == 0 && run < 30); run++) {   // a shock is a roll: keep going (up to 30 runs) until one has landed
                server.runOnServer(s -> {
                    RddController c1 = (RddController) s.overworld().getBlockEntity(comp1);
                    if (c1.stage() != 0) c1.action(player(s), 1);
                    for (BlockPos q : BlockPos.betweenClosed(o1.offset(-3, -1, -3), o1.offset(9, 9, 3)))
                        if (s.overworld().getBlockState(q).hasProperty(RddBlocks.Worn.WEAR)) s.overworld().setBlock(q, s.overworld().getBlockState(q).setValue(RddBlocks.Worn.WEAR, 0), Block.UPDATE_ALL);
                    player(s).setHealth(20);
                    gen(s.overworld(), o1).charge(30000);
                    c1.action(player(s), 0);
                });
                for (int i = 0; i < 80; i++) {
                    ctx.waitTicks(4);
                    float hp = server.computeOnServer(s -> player(s).getHealth());
                    lowest = Math.min(lowest, hp);
                    if (server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp1)).stage()) == 0) break;
                }
                String lg = server.computeOnServer(s -> String.join(" | ", ((RddController) s.overworld().getBlockEntity(comp1)).log()));
                String mine = lg.split(" \\| ")[0];
                System.out.println("[rdd] malfunction run " + run + ": " + mine);
                if (java.util.Arrays.stream(lg.split(" \\| ")).limit(8).anyMatch(l -> l.matches(".*(failed|aborted|collapsed|interference|power failure).*"))) faults++;
                check(server.computeOnServer(s -> player(s).isAlive()), "a shock killed the player");
            }
            String wornLog = server.computeOnServer(s -> String.join(" | ", ((RddController) s.overworld().getBlockEntity(comp1)).log()));
            System.out.printf(Locale.ROOT, "[rdd] %d runs went wrong; lowest health %.1f; log: %s%n", faults, lowest, wornLog);
            System.out.println("[rdd] shocks given: " + RddController.shocks);
            check(faults >= 3, "malfunctions never happened");
            check(RddController.shocks > 0 && lowest < 20, "no shock ever landed");
            check(wornLog.contains("wear") || wornLog.contains("burnt"), "rudimentary parts never wore");
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p resistance 99999 255 true");

            // ---- 11. upgrading: swap every part of the first machine for tier 2
            server.runOnServer(s -> {
                ServerLevel O = s.overworld();
                for (BlockPos q : BlockPos.betweenClosed(o1.offset(-4, -1, -5), o1.offset(10, 9, 2))) {
                    BlockState st = O.getBlockState(q);
                    if (st.getBlock() instanceof RddBlocks.PartOf po && po.tier() == 1 && po.part() != Part.COMPUTER) {
                        BlockState n = Rdd.partBlock(po.part(), 2).defaultBlockState();
                        for (var prop : st.getProperties()) if (n.hasProperty(prop)) n = copy(n, st, prop);
                        O.setBlock(q.immutable(), n, Block.UPDATE_ALL);
                    }
                }
                check(RddMultiblock.check(O, comp1).tier == 1, "a tier 1 computer left in didn't hold the machine at tier 1");
                BlockState cst = O.getBlockState(comp1);
                O.setBlock(comp1, Rdd.COMPUTER[1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, cst.getValue(HorizontalDirectionalBlock.FACING)), Block.UPDATE_ALL);
                check(RddMultiblock.check(O, comp1).tier == 2, "the upgraded machine isn't tier 2");
                // and tier 3 parts next to tier 1 ones are refused
                O.setBlock(o1.offset(7, 7, 0), Rdd.COIL[2].defaultBlockState(), Block.UPDATE_ALL);
                O.setBlock(o1.offset(1, 7, 0), Rdd.COIL[0].defaultBlockState(), Block.UPDATE_ALL);
                check(!RddMultiblock.check(O, comp1).valid, "tier 1 and tier 3 parts worked together");
                O.setBlock(o1.offset(7, 7, 0), Rdd.COIL[1].defaultBlockState(), Block.UPDATE_ALL);
                O.setBlock(o1.offset(1, 7, 0), Rdd.COIL[1].defaultBlockState(), Block.UPDATE_ALL);
            });
            tp(ctx, server, o1.getX() + 4.5, o1.getY() + 1, o1.getZ() - 11, 0, 0);
            ctx.waitTicks(90);
            look(ctx, server, o1.getX() + 4.5, o1.getY(), o1.getZ() - 11, new Vec3(o1.getX() + 4.5, o1.getY() + 4.5, o1.getZ() + 0.5));
            snap(ctx, sp, "machine_upgraded_tier2");

            // ---- 12. a research paper, read
            ctx.runOnClient(mc -> Rdd.client.openDocument(4, false));
            ctx.waitTicks(5);
            snap(ctx, sp, "document_experiment_log");
            ctx.runOnClient(mc -> Rdd.client.openDocument(11, true));
            ctx.waitTicks(5);
            snap(ctx, sp, "terminal_facility_status");
            ctx.setScreen(() -> null);
            System.out.println("[rdd] travels through rifts: " + RddPortals.travels);
        }
        Level0Dimension.paused = false;
        RddConfig.set(new RddConfig());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState copy(BlockState to, BlockState from, net.minecraft.world.level.block.state.properties.Property p) {
        return to.setValue(p, from.getValue(p));
    }

    private static ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key(String id) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("backrooms", id));
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    private static void useItemOn(net.minecraft.server.MinecraftServer s, BlockPos at) {
        ServerPlayer p = player(s);
        BlockState st = s.overworld().getBlockState(at);
        st.useItemOn(p.getMainHandItem(), s.overworld(), p, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** Puts these into a crafting grid (C copper, I iron, R redstone) the way a player would, and reads the result. */
    private static ItemStack craft(net.minecraft.server.MinecraftServer s, String[] rows) {
        ServerPlayer p = player(s);
        CraftingMenu menu = new CraftingMenu(77, p.getInventory(), ContainerLevelAccess.create(s.overworld(), p.blockPosition()));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++) {
                char ch = rows[r].charAt(c);
                ItemStack st = switch (ch) {
                    case 'C' -> new ItemStack(Items.COPPER_INGOT);
                    case 'I' -> new ItemStack(Items.IRON_INGOT);
                    case 'R' -> new ItemStack(Items.REDSTONE);
                    default -> ItemStack.EMPTY;
                };
                menu.getSlot(1 + r * 3 + c).set(st);
            }
        ItemStack out = menu.getSlot(0).getItem().copy();
        for (int i = 1; i <= 9; i++) menu.getSlot(i).set(ItemStack.EMPTY);
        return out;
    }

    /** Builds a whole machine of one tier: the frame along x from o, regulator in front, towers either side, floor wiring to them and a generator, control and computer (with monitor and keyboard) nearby. */
    static BlockPos build(ServerLevel L, BlockPos o, int t) {
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-6, -1, -15), o.offset(12, 10, 5))) {
            L.getChunk(q);
            L.setBlock(q, q.getY() == o.getY() - 1 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int i = 0; i < 9; i++)
            for (int j = 0; j < 9; j++) {
                if (!RddMultiblock.ring(i, j)) continue;
                boolean coil = false;
                for (int[] c : RddMultiblock.COILS) coil |= c[0] == i && c[1] == j;
                Block b = coil ? Rdd.COIL[t - 1] : (j == 8 && i == 4) ? Rdd.CORE[t - 1] : Rdd.CASING[t - 1];
                BlockState st = b.defaultBlockState();
                if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
                L.setBlock(o.offset(i, j, 0), st, Block.UPDATE_ALL);
            }
        L.setBlock(o.offset(2, 0, -1), Rdd.REGULATOR[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        L.setBlock(o.offset(4, 0, -2), Rdd.GENERATOR_BLOCK[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        // an electromagnetic tower each side of the ring, and floor wiring from the regulator to them and to the generator
        Block wire = RddInstall.WIRE[(t - 1) % 3];
        java.util.List<BlockPos> run = new java.util.ArrayList<>();
        run.add(o.offset(2, 0, -2));
        for (int x = 2; x <= 12; x++) run.add(o.offset(x, 0, -3));
        run.add(o.offset(12, 0, -2));
        run.add(o.offset(12, 0, -1));
        run.add(o.offset(12, 0, 0));
        for (int x = 1; x >= -1; x--) run.add(o.offset(x, 0, -1));
        run.add(o.offset(-1, 0, 0));
        for (BlockPos q : run) L.setBlock(q, wire.defaultBlockState(), Block.UPDATE_ALL);
        tower(L, o.offset(-2, 0, 0));
        tower(L, o.offset(11, 0, 0));
        for (BlockPos q : run) L.setBlock(q, ((RddInstall.Wire) wire).connectTest(L, q), Block.UPDATE_ALL);
        L.setBlock(o.offset(-2, 0, -1), Rdd.CONTROL[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        BlockPos comp = o.offset(-2, 0, -3);
        L.setBlock(comp, Rdd.COMPUTER[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        L.setBlock(comp.above(), RddInstall.MONITOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        L.setBlock(comp.east(), RddInstall.KEYBOARD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        for (int i = 0; i < 6; i++) L.setBlock(o.offset(10, 0, -2 + i % 3).above(i / 3 * 4 + 1), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true), Block.UPDATE_CLIENTS);
        return comp;
    }

    /** An electromagnetic tower, all four blocks of it. */
    static void tower(ServerLevel L, BlockPos base) {
        for (int k = 0; k < 4; k++)
            L.setBlock(base.above(k), RddInstall.TOWER.defaultBlockState().setValue(RddInstall.Tower.PART, k).setValue(RddInstall.Tower.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
    }

    /** Dresses a machine as an installation: lit foundations under the ring, railings, control equipment, power and cooling, panels and glass. */
    private static void decorate(ServerLevel L, BlockPos o) {
        java.util.function.BiConsumer<BlockPos, Block> put = (q, b) -> {
            BlockState st = b.defaultBlockState();
            if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            L.setBlock(q, st, Block.UPDATE_ALL);
        };
        for (int i = -1; i <= 9; i++) {
            put.accept(o.offset(i, -1, 0), i % 2 == 0 ? net.lal.backrooms.rdd.RddLab.FOUNDATION_LIT : net.lal.backrooms.rdd.RddLab.FOUNDATION);
            put.accept(o.offset(i, -1, 1), net.lal.backrooms.rdd.RddLab.FOUNDATION);
            put.accept(o.offset(i, -1, -1), net.lal.backrooms.rdd.RddLab.FOUNDATION);
        }
        for (int i = 9; i <= 11; i++) put.accept(o.offset(i, 0, -1), net.lal.backrooms.rdd.RddLab.RAILING);
        put.accept(o.offset(-4, 0, 0), net.lal.backrooms.rdd.RddLab.PDU);
        put.accept(o.offset(-5, 0, 0), net.lal.backrooms.rdd.RddLab.TRANSFORMER);
        put.accept(o.offset(-4, 1, 0), net.lal.backrooms.rdd.RddLab.CRT);
        put.accept(o.offset(-5, 1, 0), net.lal.backrooms.rdd.RddLab.OSCILLOSCOPE);
        put.accept(o.offset(-3, 0, 1), net.lal.backrooms.rdd.RddLab.GAUGES);
        put.accept(o.offset(-4, 0, 1), net.lal.backrooms.rdd.RddLab.SWITCHES);
        put.accept(o.offset(-5, 0, 1), net.lal.backrooms.rdd.RddLab.COOLING_UNIT);
        put.accept(o.offset(-5, 1, 1), net.lal.backrooms.rdd.RddLab.WARNING_LIGHT);
        put.accept(o.offset(10, 0, 1), net.lal.backrooms.rdd.RddLab.CONTAINMENT_HOUSING);
        put.accept(o.offset(10, 1, 1), net.lal.backrooms.rdd.RddLab.BEACON);
        put.accept(o.offset(11, 0, 1), net.lal.backrooms.rdd.RddLab.HAZARD_PLATING);
        for (int j = 0; j < 3; j++) {
            put.accept(o.offset(12, j, 2), net.lal.backrooms.rdd.RddLab.PANEL_RIVETED);
            put.accept(o.offset(11, j, 2), j == 1 ? net.lal.backrooms.rdd.RddLab.GLASS : net.lal.backrooms.rdd.RddLab.PANEL_VENTED);
            put.accept(o.offset(-6, j, 2), net.lal.backrooms.rdd.RddLab.PANEL);
            L.setBlock(o.offset(-6, j, 1), net.lal.backrooms.rdd.RddLab.COOLANT_PIPE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int i = -5; i <= 0; i++) put.accept(o.offset(i, 4, 2), net.lal.backrooms.rdd.RddLab.CABLE_TRAY);
    }

    private static RddGenerator gen(ServerLevel L, BlockPos o) {
        return (RddGenerator) L.getBlockEntity(o.offset(4, 0, -2));
    }

    private static String problems(ServerLevel L, BlockPos comp) {
        var f = RddMultiblock.check(L, comp);
        StringBuilder sb = new StringBuilder();
        for (var c : f.problems) sb.append(c.getString()).append("; ");
        return sb.toString();
    }

    private static void waitStage(ClientGameTestContext ctx, TestServerContext server, ResourceKey<Level> dim, BlockPos comp, int stage, int maxTicks) {
        for (int i = 0; i < maxTicks / 5; i++) {
            ctx.waitTicks(5);
            if (server.computeOnServer(s -> ((RddController) s.getLevel(dim).getBlockEntity(comp)).stage()) == stage) return;
        }
        throw new AssertionError("the machine at " + comp + " never reached stage " + stage);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        String dim = server.computeOnServer(s -> player(s).level().dimension().identifier().toString());
        server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", dim, x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(10);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
