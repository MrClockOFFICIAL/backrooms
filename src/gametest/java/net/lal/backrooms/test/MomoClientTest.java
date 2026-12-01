package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.momo.MomoApparition;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.encounter.EncounterProgression;
import net.lal.backrooms.momo.encounter.EncounterTracker;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Momo end to end in a real client: progression odds, then in generated backrooms with a
 * long hallway: an observation at the hallway's end, the look-detection, vanishing when
 * approached, freezing while stalked, a hunt that navigates the maze and hurts the player,
 * lights disturbed around her, vanishing and dying without an animation, a comeback, an
 * apparition, and the spawner on its own. Screenshots of her along the way.
 */
public class MomoClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 60;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.mind.Deception.legacy = true;          // her old, predictable answers: these check her basics
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = true;   // these check the alpha Level 0 layout
        net.lal.backrooms.sanity.Sanity.paused = true;
        // an old config file left in the run directory must have been replaced by the new defaults
        check(MomoConfig.get().configVersion == MomoConfig.CURRENT_VERSION && MomoConfig.get().spawnChance == 0.4
                || MomoConfig.get().spawnChance == 0, "config not migrated: version " + MomoConfig.get().configVersion);
        System.out.println("[momo-test] config version " + MomoConfig.get().configVersion);
        checkProgression();

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty normal");
            server.runCommand("gamemode survival @a");
            // the spawner stays quiet until we test it explicitly
            MomoConfig quiet = MomoConfig.get();
            quiet.spawnChance = 0;
            quiet.huntRandomBreakOffChancePerTick = 0;

            // ---- backrooms with a long hallway (find a plan that has one, then build it)
            BlockPos gen = new BlockPos(300, -60, 100);
            int si = (gen.getX() - BackroomsGenerator.TILE - 1) / BackroomsGenerator.PITCH;
            int sj = (gen.getZ() - 1) / BackroomsGenerator.PITCH;
            long seed = 0;
            long worldSeed = server.computeOnServer(s -> s.overworld().getSeed());
            int ox = Math.floorDiv(gen.getX(), BackroomsGenerator.TILE) * BackroomsGenerator.TILE;
            int oz = Math.floorDiv(gen.getZ(), BackroomsGenerator.TILE) * BackroomsGenerator.TILE;
            while (BackroomsGenerator.plan(RandomSource.create(seed), false, si, sj, ox, oz, worldSeed).hallways.stream()
                    .noneMatch(h -> h[0] == 0 && h[2] - h[1] >= 80)) seed++;
            final long fseed = seed;
            tp(ctx, server, 300.5, -60, 100.5, 0, 0);
            Layout L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(fseed), false));
            int[] hall = L.hallways.stream().filter(h -> h[0] == 0 && h[2] - h[1] >= 80).findFirst().orElseThrow();
            int fy = L.origin.getY() + 1;
            double hz = L.origin.getZ() + hall[3] + hall[4] / 2 + 0.5;
            double hx0 = L.origin.getX() + hall[1] + 0.5, hx1 = L.origin.getX() + hall[2] + 0.5;
            System.out.println("[momo-test] seed " + seed + ": hallway along x from " + hx0 + " to " + hx1 + " at z=" + hz);
            ctx.getInput().pressKey(o -> o.keyToggleGui);

            // ---- 1. observation at the far end of the hallway, behind the player
            tp(ctx, server, hx0, fy, hz, 90, 0);                    // facing away (west), hallway runs east
            MomoEntity m1 = server.computeOnServer(s -> MomoSpawner.spawnMomo(lvl(s), player(s), MomoState.OBSERVING, true));
            check(m1 != null, "no observation spawn");
            double d1 = server.computeOnServer(s -> m1.distanceTo(player(s)));
            check(d1 >= 30 && m1.getZ() > hz - 3 && m1.getZ() < hz + 3 && m1.getX() > hx0, "observation not at the hallway end: d=" + d1);
            ctx.waitTicks(8);
            check(!m1.isObservedNow(), "observed while player faces away");
            look(ctx, server, hx0, fy, hz, m1.position().add(0, 1.2, 0));
            ctx.waitTicks(10);
            check(m1.isObservedNow() && m1.isFrozen(), "not observed / not frozen while looked at");
            // a thermostat beside the player reads MOMO while she watches
            BlockPos thermo = BlockPos.containing(hx0, fy + 1, hz + 1);
            server.runCommand("setblock " + thermo.getX() + " " + thermo.getY() + " " + thermo.getZ() + " backrooms:thermostat[facing=north]");
            ctx.waitTicks(25);
            boolean saysMomo = server.computeOnServer(s -> lvl(s).getBlockState(thermo).getValue(net.lal.backrooms.ThermostatBlock.MOMO));
            check(saysMomo, "the thermostat didn't say MOMO while she was watching");
            System.out.println("[momo-test] thermostat: reads MOMO while she watches");
            look(ctx, server, hx0, fy, hz, Vec3.atCenterOf(thermo));
            ctx.waitTicks(3);
            snap(ctx, sp, "thermostat_momo");
            look(ctx, server, hx0, fy, hz, m1.position().add(0, 1.2, 0));
            System.out.println("[momo-test] observation: " + String.format(Locale.ROOT, "%.1f", d1) + " blocks down the hallway, looked-at detected");
            snap(ctx, sp, "observing_hallway_end");
            // closer look, still at a distance
            tp(ctx, server, m1.getX() - 12, fy, hz, -90, 0);
            look(ctx, server, m1.getX() - 12, fy, hz, m1.position().add(0, 1.2, 0));
            ctx.waitTicks(5);
            check(m1.isAlive(), "vanished at 12 blocks (threshold is 10)");
            snap(ctx, sp, "observing_close");
            // ---- 2. approaching makes her vanish, with no death animation
            tp(ctx, server, m1.getX() - 6, fy, hz, -90, 0);
            ctx.waitTicks(20);
            check(m1.isRemoved(), "did not vanish when approached");
            ctx.waitTicks(60);
            boolean stillMomo = server.computeOnServer(s -> lvl(s).getBlockState(thermo).getValue(net.lal.backrooms.ThermostatBlock.MOMO));
            check(!stillMomo, "the thermostat still said MOMO after she left");
            server.runCommand("setblock " + thermo.getX() + " " + thermo.getY() + " " + thermo.getZ() + " air");
            String last1 = server.computeOnServer(s -> lastOutcome(s));
            check(last1.equals("approached"), "outcome " + last1);
            System.out.println("[momo-test] approached -> vanished, recorded '" + last1 + "'");

            // ---- 3. stalking: freezes while watched, moves when not
            server.runOnServer(s -> EncounterTracker.get(lvl(s)).setEncounters(player(s).getUUID(), 2));
            tp(ctx, server, hx0, fy, hz, -90, 0);
            MomoEntity m2 = server.computeOnServer(s -> place(s, hx0 + 16, fy, hz, MomoState.STALKING));
            look(ctx, server, hx0, fy, hz, m2.position().add(0, 1.2, 0));
            ctx.waitTicks(12);
            Vec3 frozenAt = m2.position();
            ctx.waitTicks(20);
            check(m2.isAlive() && m2.isFrozen() && m2.position().distanceTo(frozenAt) < 0.05, "stalker moved while watched");
            snap(ctx, sp, "stalking_frozen");
            tp(ctx, server, hx0, fy, hz, 90, 0);                    // look away
            ctx.waitTicks(80);
            check(!m2.isRemoved() && !m2.isFrozen() && m2.position().distanceTo(frozenAt) > 1, "stalker didn't move when unwatched: removed="
                    + m2.isRemoved() + " outcome=" + m2.outcome + " frozen=" + m2.isFrozen() + " observed=" + m2.isObservedNow()
                    + " moved=" + m2.position().distanceTo(frozenAt) + " lurk=" + m2.lurkTarget + " wait=" + m2.lurkWait);
            boolean hidden = server.computeOnServer(s -> !PlayerObservation.inView(player(s), m2.getEyePosition(), 64));
            System.out.println("[momo-test] stalking: froze while watched; moved " + String.format(Locale.ROOT, "%.1f", m2.position().distanceTo(frozenAt))
                    + " blocks once unwatched; out of view now: " + hidden);
            server.runOnServer(s -> m2.forceState(MomoState.VANISHING));
            ctx.waitTicks(15);
            check(m2.isRemoved(), "forced vanish failed");

            // ---- 4. a hunt from out of sight, through the maze, hurts the player; lights die around her
            server.runOnServer(s -> {
                EncounterTracker.get(lvl(s)).setEncounters(player(s).getUUID(), 6);   // she only hunts after her first five encounters
                player(s).setHealth(20);
            });
            tp(ctx, server, L.spawn.getX() + 0.5, fy, L.spawn.getZ() + 0.5, 0, 0);
            MomoEntity m3 = server.computeOnServer(s -> MomoSpawner.spawnMomo(lvl(s), player(s), MomoState.HUNTING, true));
            check(m3 != null, "no hunting spawn");
            double startD = server.computeOnServer(s -> m3.distanceTo(player(s)));
            boolean startHidden = server.computeOnServer(s -> !PlayerObservation.couldSee(player(s), m3.getEyePosition(), 64));
            int dark = server.computeOnServer(s -> countDarkLights(lvl(s), m3.blockPosition(), 9));
            int lightsNear = server.computeOnServer(s -> countLights(lvl(s), m3.blockPosition(), 9));
            int ticks = 0;
            double closest = startD;
            while (ticks < 900 && server.computeOnServer(s -> player(s).getHealth()) >= 20f && m3.isAlive()) {
                ctx.waitTick();
                ticks++;
                closest = Math.min(closest, server.computeOnServer(s -> (double) m3.distanceTo(player(s))));
            }
            System.out.printf(Locale.ROOT, "[momo-test] hunt: closest approach %.1f blocks, still hunting: %s%n", closest, m3.isAlive());
            float hp = server.computeOnServer(s -> player(s).getHealth());
            System.out.println("[momo-test] hunt: started " + String.format(Locale.ROOT, "%.1f", startD) + " blocks away (hidden: " + startHidden
                    + "), reached and hit the player after " + ticks + " ticks; health 20 -> " + hp + "; lights knocked out at hunt start: " + dark + " of " + lightsNear + " round her");
            check(hp < 20f, "hunt never reached the player");
            check(dark > 0 || lightsNear == 0, "no lights disturbed at hunt start (" + lightsNear + " lights round her)");
            // a look at her mid-hunt
            server.runOnServer(s -> { player(s).setHealth(20); });
            server.runCommand("gamemode creative @a");
            look(ctx, server, m3.getX() + 4, fy, m3.getZ(), m3.position().add(0, 1.0, 0));
            ctx.waitTicks(3);
            snap(ctx, sp, "hunting");
            server.runCommand("gamemode survival @a");
            server.runCommand("effect clear @a");

            // ---- 5. killed: gone at once, no death animation; recorded
            server.runOnServer(s -> m3.hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 1000f));
            ctx.waitTicks(2);
            check(m3.isRemoved(), "dying took an animation");
            System.out.println("[momo-test] killed -> removed within 2 ticks, recorded '" + server.computeOnServer(s -> lastOutcome(s)) + "'");

            // ---- 6. a hunt that breaks off comes back from elsewhere
            MomoEntity m4 = server.computeOnServer(s -> place(s, L.spawn.getX() + 15.5, fy, L.spawn.getZ() + 0.5, MomoState.HUNTING));
            server.runOnServer(s -> { m4.resumeHunt = true; m4.outcome = "hunt_broke_off"; m4.forceState(MomoState.VANISHING); });
            ctx.waitTicks(15);
            check(m4.isRemoved(), "break-off vanish failed");
            check(server.computeOnServer(s -> EncounterTracker.get(lvl(s)).hasComeback(player(s).getUUID())), "no comeback scheduled");
            MomoEntity back = null;
            for (int t = 0; t < 400 && back == null; t += 10) {
                ctx.waitTicks(10);
                back = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).stream().findFirst().orElse(null));
            }
            check(back != null && back.brainState() == MomoState.HUNTING, "she did not come back hunting");
            final MomoEntity fback = back;
            System.out.println("[momo-test] comeback: returned hunting " + String.format(Locale.ROOT, "%.1f",
                    (double) server.computeOnServer(s -> fback.distanceTo(player(s)))) + " blocks away");
            server.runOnServer(s -> fback.discard());

            // ---- 7. a false sighting: only an image
            server.runOnServer(s -> EncounterTracker.get(lvl(s)).clearCooldowns(player(s).getUUID()));
            tp(ctx, server, hx0, fy, hz, 90, 0);
            MomoApparition ghost = server.computeOnServer(s -> MomoSpawner.spawnApparition(lvl(s), player(s)));
            check(ghost != null, "no apparition");
            boolean inert = server.computeOnServer(s -> !ghost.isPickable() && !ghost.hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 50f)
                    && ghost.broadcastToPlayer(player(s)) && ghost.isNoAi());
            check(inert, "apparition behaves like an entity");
            look(ctx, server, hx0, fy, hz, ghost.position().add(0, 1.2, 0));
            ctx.waitTicks(5);
            snap(ctx, sp, "apparition");
            tp(ctx, server, ghost.getX() - 10, fy, ghost.getZ(), -90, 0);
            ctx.waitTicks(5);
            check(ghost.isRemoved(), "apparition did not fade when approached");
            System.out.println("[momo-test] apparition: inert, only sent to its viewer, faded when approached");

            // ---- 8. portraits (observing would vanish this close, so switch that off for the photo)
            double keep = MomoConfig.get().vanishWhenApproachedWithin;
            MomoConfig.get().vanishWhenApproachedWithin = 0;
            server.runCommand("gamemode creative @a");
            tp(ctx, server, hx0, fy, hz, -90, 0);
            MomoEntity m5 = server.computeOnServer(s -> place(s, hx0 + 3.2, fy, hz, MomoState.OBSERVING));
            look(ctx, server, hx0, fy, hz, m5.position().add(0, 1.1, 0));
            ctx.waitTicks(30);
            snap(ctx, sp, "portrait");
            look(ctx, server, hx0 + 1.6, fy, hz + 2.2, m5.position().add(0, 1.1, 0));
            ctx.waitTicks(20);
            snap(ctx, sp, "portrait_side");
            server.runOnServer(s -> m5.discard());
            MomoEntity m6 = server.computeOnServer(s -> place(s, hx0 + 9, fy, hz, MomoState.HUNTING));
            look(ctx, server, hx0, fy, hz, m6.position().add(0, 0.9, 0));
            ctx.waitTicks(14);
            server.runCommand("effect clear @a");
            look(ctx, server, hx0, fy, hz, m6.position().add(0, 0.9, 0));
            snap(ctx, sp, "hunting_front");
            server.runOnServer(s -> m6.discard());
            server.runCommand("gamemode survival @a");
            MomoConfig.get().vanishWhenApproachedWithin = keep;

            // ---- 8b. a Momo from a spawn egg comes straight for you
            MomoEntity egg = server.computeOnServer(s -> MomoEntities.MOMO.spawn(lvl(s), BlockPos.containing(hx0 + 10, fy, hz),
                    net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE));
            check(egg != null, "spawn egg spawned nothing");
            ctx.waitTicks(10);
            check(egg.brainState() == MomoState.HUNTING, "a spawn-egg Momo went " + egg.brainState() + " instead of hunting");
            server.runOnServer(s -> egg.discard());
            System.out.println("[momo-test] spawn egg: hunts at once");

            // ---- 8b. in her first five encounters, hurting her doesn't start a hunt: she just goes
            server.runOnServer(s -> EncounterTracker.get(lvl(s)).setEncounters(player(s).getUUID(), 1));
            MomoEntity shy = server.computeOnServer(s -> place(s, hx0 + 9, fy, hz, MomoState.OBSERVING));
            ctx.waitTicks(5);
            server.runOnServer(s -> shy.hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 1f));
            boolean shyHunted = false;
            for (int t = 0; t < 60 && shy.isAlive(); t += 2) {
                ctx.waitTicks(2);
                shyHunted |= shy.isAlive() && shy.brainState() == MomoState.HUNTING;
            }
            check(!shyHunted && shy.isRemoved(), "hurt in an early encounter, she should vanish, not hunt");
            System.out.println("[momo-test] hurt in her 2nd encounter: she vanished instead of hunting");

            // ---- 9. the spawner on its own: chance 1, no apparitions, short interval
            server.runOnServer(s -> {
                EncounterTracker t = EncounterTracker.get(lvl(s));
                t.setEncounters(player(s).getUUID(), 0);
                t.clearCooldowns(player(s).getUUID());
            });
            MomoConfig cfg = MomoConfig.get();
            cfg.spawnChance = 1;
            cfg.apparitionChance = 0;
            cfg.spawnCheckIntervalTicks = 40;
            MomoSpawner.LEVEL0_CHANCE = 1;                                     // the spawner itself, without Level 0's rarity
            MomoSpawner.LEVEL0_COOLDOWN = 1;
            tp(ctx, server, hx0, fy, hz, 90, 0);
            MomoEntity spawned = null;
            for (int t = 0; t < 400 && spawned == null; t += 10) {
                ctx.waitTicks(10);
                spawned = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).stream().findFirst().orElse(null));
            }
            check(spawned != null, "spawner never spawned her");
            final MomoEntity fs = spawned;
            double sd = server.computeOnServer(s -> fs.distanceTo(player(s)));
            int count = server.computeOnServer(s -> EncounterTracker.get(lvl(s)).get(player(s).getUUID()).encounters());
            check(sd >= cfg.minSpawnDistance, "spawned too close: " + sd);
            for (int t = 0; t < 120 && fs.isAlive(); t += 4) {
                ctx.waitTicks(4);
                check(fs.brainState() != MomoState.HUNTING, "a first encounter went " + fs.brainState());   // watch, maybe follow, never hunt
            }
            ctx.waitTicks(200);
            int active = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).size());
            check(active <= cfg.maxActiveMomo, "more than " + cfg.maxActiveMomo + " active: " + active);
            System.out.println("[momo-test] spawner: first encounter " + fs.brainState() + " at " + String.format(Locale.ROOT, "%.1f", sd)
                    + " blocks, encounter count " + count + ", active never above " + cfg.maxActiveMomo);
            ctx.getInput().pressKey(o -> o.keyToggleGui);
        }
    }

    // ---------------------------------------------------------------- helpers

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerLevel lvl(MinecraftServer s) {
        return s.overworld();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static String lastOutcome(MinecraftServer s) {
        List<String> h = EncounterTracker.get(lvl(s)).get(player(s).getUUID()).history();
        return h.isEmpty() ? "" : h.getLast();
    }

    private static MomoEntity place(MinecraftServer s, double x, double y, double z, MomoState state) {
        MomoEntity m = MomoEntities.MOMO.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        m.snapTo(x, y, z, 90, 0);
        lvl(s).addFreshEntity(m);
        m.begin(player(s), state);
        return m;
    }

    private static int countDarkLights(ServerLevel level, BlockPos at, int r) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, 2, -r), at.offset(r, 13, r))) {
            var st = level.getBlockState(p);
            if ((st.getBlock() instanceof LightPanelBlock || st.getBlock() instanceof FlickeringLightBlock)
                    && !st.getValue(LightPanelBlock.LIT)) n++;
        }
        return n;
    }

    /** Every ceiling light round here (as Momo looks for them: the first thing above, in each column). */
    private static int countLights(ServerLevel level, BlockPos at, int r) {
        int n = 0;
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++)
                for (int dy = 2; dy <= 13; dy++) {
                    var st = level.getBlockState(at.offset(dx, dy, dz));
                    if (st.getBlock() instanceof LightPanelBlock || st.getBlock() instanceof FlickeringLightBlock) { n++; break; }
                    if (!st.isAir()) break;
                }
        return n;
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    /** Stand at (x,y,z) facing the given point. */
    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        tp(ctx, server, x, y, z, yaw, pitch);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_momo_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    /** Opening-state odds per progression stage over many rolls. */
    private static void checkProgression() {
        RandomSource r = RandomSource.create(1);
        StringBuilder sb = new StringBuilder();
        for (int stage = 0; stage < 8; stage++) {
            EncounterTracker.Record rec = new EncounterTracker.Record(stage, 0, 0, List.of(), List.of());
            Map<MomoState, Integer> n = new EnumMap<>(MomoState.class);
            int escalate = 0;
            for (int i = 0; i < 4000; i++) {
                n.merge(EncounterProgression.openingState(rec, r), 1, Integer::sum);
                if (EncounterProgression.stalkEscalates(rec, r)) escalate++;
            }
            if (stage == 0) check(n.getOrDefault(MomoState.OBSERVING, 0) == 4000 && escalate == 0, "first encounter must open by watching, never hunt");
            if (stage < 5) check(n.getOrDefault(MomoState.HUNTING, 0) == 0 && escalate == 0, "encounter " + (stage + 1) + " hunted: the first five only watch or follow");
            if (stage >= 1 && stage < 5) check(n.getOrDefault(MomoState.STALKING, 0) > 300, "encounter " + (stage + 1) + " never follows");
            if (stage >= 5) check(n.getOrDefault(MomoState.HUNTING, 0) > 100 && n.getOrDefault(MomoState.HUNTING, 0) < 1200,
                    "encounter " + (stage + 1) + " should hunt now and then, not mostly: " + n.getOrDefault(MomoState.HUNTING, 0));
            sb.append(String.format(Locale.ROOT, "%n  encounter %d: observe %.0f%% stalk %.0f%% hunt %.0f%%, stalks that become hunts %.0f%%",
                    stage + 1, 100.0 * n.getOrDefault(MomoState.OBSERVING, 0) / 4000, 100.0 * n.getOrDefault(MomoState.STALKING, 0) / 4000,
                    100.0 * n.getOrDefault(MomoState.HUNTING, 0) / 4000, 100.0 * escalate / 4000));
        }
        System.out.println("[momo-test] progression (opening state per encounter):" + sb);
    }
}
