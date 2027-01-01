package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoApparition;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.mind.BehavioralMemory;
import net.lal.backrooms.momo.mind.Deception;
import net.lal.backrooms.momo.mind.Director;
import net.lal.backrooms.momo.mind.MindConfig;
import net.lal.backrooms.momo.mind.MomoDebug;
import net.lal.backrooms.momo.mind.Personality;
import net.lal.backrooms.momo.mind.Tactic;
import net.lal.backrooms.momo.mind.Tactics;
import net.lal.backrooms.momo.mind.client.MomoDebugHud;
import net.lal.backrooms.momo.mind.client.PerceptionClient;
import net.lal.backrooms.rdd.Cameras;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddController;
import net.lal.backrooms.rdd.RddInstall;
import net.lal.backrooms.rdd.client.CameraFeed;
import net.lal.backrooms.rdd.client.DesktopScreen;
import net.lal.backrooms.rdd.client.RadioClient;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Momo's mind, end to end: the pacing of what happens (every 10-15 minutes in Level 0, sooner in the Fisher Mill); the deception
 * engine adapting to what a player has come to expect, not repeating itself, and coloured by her disposition; each tactic carried
 * out (holding, turning away, stepping closer, walking off, watching something else); escape habits and where she searches; the
 * small events reaching the player's client and only theirs (a sound, a door, a stretch of hall that shifts back as you near it, the
 * silence, a double, a player gone, static); the rare encounters and their cooldowns; the security cameras' live feed, the
 * surveillance encounter on it; the radio; and the /momo debug panel.
 */
public class MomoMindClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;
    static final BlockPos A = new BlockPos(2000, -60, 2000);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Deception.legacy = false;
        Director.paused = true;                                   // nothing on its own; each event is made to happen here
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 6000");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode survival @p");

            // ---- 1. pacing: every 10-15 minutes in Level 0, more often in the Fisher Mill, less near an installation elsewhere
            server.runOnServer(s -> {
                RandomSource r = RandomSource.create(3);
                long l0min = Long.MAX_VALUE, l0max = 0, mmin = Long.MAX_VALUE, mmax = 0;
                for (int i = 0; i < 500; i++) {
                    long a = Director.interval(1, r), b = Director.interval(2, r);
                    l0min = Math.min(l0min, a); l0max = Math.max(l0max, a);
                    mmin = Math.min(mmin, b); mmax = Math.max(mmax, b);
                }
                check(l0min >= 12000 && l0max <= 18000, "Level 0 pacing isn't 10-15 minutes: " + l0min + ".." + l0max);
                check(mmax <= 10000 && mmin >= 6000, "Fisher Mill pacing isn't more often: " + mmin + ".." + mmax);
                check(Director.interval(3, r) >= 12000, "near an installation it should be rarer");
                System.out.println("[mind-test] pacing: Level 0 " + l0min / 1200.0 + "-" + l0max / 1200.0 + " min, mill " + mmin / 1200.0 + "-" + mmax / 1200.0 + " min");
            });

            // ---- the arena: a wallpapered corridor (5 wide, 64 long) with a side door, a light ceiling and a computer at one end
            server.runOnServer(s -> arena(s.overworld()));
            tp(ctx, server, A.getX() + 0.5, A.getY(), A.getZ() + 20.5, 0, 0);
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();

            // ---- 2. the deception engine: what you've come to expect, she does less
            Map<String, Double> rates = server.computeOnServer(s -> {
                ServerPlayer p = player(s);
                MomoEntity m = place(s, A.getX() + 0.5, A.getY(), A.getZ() + 34.5, MomoState.OBSERVING);
                MindConfig.get().purposelessChance = 0;
                BehavioralMemory mem = BehavioralMemory.get(s);
                long now = s.overworld().getGameTime();
                Map<String, Double> out = new java.util.HashMap<>();
                for (int round = 0; round < 3; round++) {
                    Map<Tactic, Integer> n = new EnumMap<>(Tactic.class);
                    for (int i = 0; i < 400; i++) {
                        mem.forget(p.getUUID());
                        m.personality().now = round == 2 ? Personality.Disposition.AGGRESSIVE : Personality.Disposition.WATCHFUL;
                        if (round == 1) for (int k = 0; k < 6; k++) mem.witnessed(p.getUUID(), "approached:VANISH", now);
                        n.merge(Deception.decide(Deception.Moment.APPROACHED, m, p, true), 1, Integer::sum);
                    }
                    out.put("vanish" + round, n.getOrDefault(Tactic.VANISH, 0) / 400.0);
                    out.put("hunt" + round, n.getOrDefault(Tactic.HUNT, 0) / 400.0);
                    System.out.println("[mind-test] approached, " + (round == 0 ? "fresh" : round == 1 ? "used to her vanishing" : "her aggressive") + ": " + n);
                }
                // she doesn't repeat herself: what she's just done to someone, she's less likely to do again
                Map<Tactic, Integer> n = new EnumMap<>(Tactic.class);
                for (int i = 0; i < 400; i++) {
                    mem.forget(p.getUUID());
                    m.personality().now = Personality.Disposition.WATCHFUL;
                    for (int k = 0; k < 3; k++) mem.did(p.getUUID(), "approached:HOLD");
                    n.merge(Deception.decide(Deception.Moment.APPROACHED, m, p, true), 1, Integer::sum);
                }
                out.put("holdRepeated", n.getOrDefault(Tactic.HOLD, 0) / 400.0);
                mem.forget(p.getUUID());
                Map<Tactic, Integer> f = new EnumMap<>(Tactic.class);
                for (int i = 0; i < 400; i++) {
                    mem.forget(p.getUUID());
                    m.personality().now = Personality.Disposition.WATCHFUL;
                    f.merge(Deception.decide(Deception.Moment.APPROACHED, m, p, true), 1, Integer::sum);
                }
                out.put("holdFresh", f.getOrDefault(Tactic.HOLD, 0) / 400.0);
                out.put("distinct", (double) f.size());
                m.discard();
                mem.forget(p.getUUID());
                MindConfig.get().purposelessChance = 0.12;
                return out;
            });
            check(rates.get("vanish0") > 0.08, "she hardly ever vanishes even to a fresh player: " + rates);
            check(rates.get("vanish1") < rates.get("vanish0") * 0.6, "she didn't adapt to a player who's used to her vanishing: " + rates);
            check(rates.get("hunt2") > rates.get("hunt0") * 1.5, "an aggressive disposition doesn't hunt more: " + rates);
            check(rates.get("holdRepeated") < rates.get("holdFresh") * 0.6, "she repeats herself: " + rates);
            check(rates.get("distinct") >= 5, "too few different answers to being approached: " + rates);
            System.out.println("[mind-test] deception adapts: " + rates);

            // ---- 3. her tactics, carried out
            Vec3 eye = new Vec3(A.getX() + 0.5, A.getY(), A.getZ() + 20.5);
            // HOLD: stays put, staring, while you look; gone once you look away (after a while)
            MomoEntity h = server.computeOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 34.5, MomoState.OBSERVING));
            look(ctx, server, eye, h.position().add(0, 2, 0));
            server.runOnServer(s -> Tactics.start(h, player(s), Tactic.HOLD));
            Vec3 h0 = h.position();
            ctx.waitTicks(60);
            check(h.isAlive() && h.tactic == Tactic.HOLD && h.position().distanceTo(h0) < 0.1, "HOLD: she didn't hold her ground while watched");
            shot(ctx, "tactic_hold");
            h.tacticLength = 1;
            look(ctx, server, eye, eye.add(0, 1.6, -10));                                    // look away
            ctx.waitTicks(40);
            check(h.isRemoved(), "HOLD: she didn't go once looked away from");
            // TURN_AWAY: stands with her back to you
            MomoEntity ta = server.computeOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 30.5, MomoState.OBSERVING));
            look(ctx, server, eye, ta.position().add(0, 2, 0));
            server.runOnServer(s -> Tactics.start(ta, player(s), Tactic.TURN_AWAY));
            ctx.waitTicks(40);
            float body = ta.yBodyRot;
            Vec3 face = Vec3.directionFromRotation(0, body);
            check(face.dot(eye.subtract(ta.position()).normalize()) < -0.5, "TURN_AWAY: she isn't facing away: body " + body);
            shot(ctx, "tactic_turned_away");
            server.runOnServer(s -> ta.discard());
            // STEP_TOWARD: a few steps closer, then still
            MomoEntity st = server.computeOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 36.5, MomoState.OBSERVING));
            double st0 = st.position().distanceTo(eye);
            server.runOnServer(s -> Tactics.start(st, player(s), Tactic.STEP_TOWARD));
            ctx.waitTicks(100);
            double st1 = st.position().distanceTo(eye);
            check(st1 < st0 - 2, "STEP_TOWARD: she didn't come closer: " + st0 + " -> " + st1);
            server.runOnServer(s -> st.discard());
            // WATCH_ELSE: her attention on something else (a cow here)
            server.runCommand(String.format(Locale.ROOT, "summon cow %d %d %d", A.getX() - 1, A.getY(), A.getZ() + 40));
            MomoEntity we = server.computeOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 32.5, MomoState.OBSERVING));
            server.runOnServer(s -> Tactics.start(we, player(s), Tactic.WATCH_ELSE));
            check(we.tacticEntity != null || we.tacticPos != null, "WATCH_ELSE: nothing else to watch");
            look(ctx, server, eye, we.position().add(0, 2, 0));
            ctx.waitTicks(30);
            shot(ctx, "tactic_watching_something_else");
            server.runOnServer(s -> we.discard());
            // WALK_OFF: she walks off and is gone; the encounter left unfinished (sometimes) and remembered
            MomoEntity wo = server.computeOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 30.5, MomoState.OBSERVING));
            server.runOnServer(s -> Tactics.start(wo, player(s), Tactic.WALK_OFF));
            for (int i = 0; i < 40 && wo.isAlive(); i++) ctx.waitTicks(10);
            check(wo.isRemoved(), "WALK_OFF: she never went");
            String woOut = server.computeOnServer(s -> {
                var notes = BehavioralMemory.get(s).notes(player(s).getUUID());
                return notes.isEmpty() ? "" : notes.getLast().outcome();
            });
            check(woOut.equals("walked_off"), "the encounter's end wasn't remembered: '" + woOut + "'");
            System.out.println("[mind-test] tactics: hold, turn away, step toward, watch else, walk off all carried out");

            // ---- 4. how you get away: a habit, and where she searches next time
            String habit = server.computeOnServer(s -> {
                BehavioralMemory mem = BehavioralMemory.get(s);
                long now = s.overworld().getGameTime();
                for (int i = 0; i < 3; i++) mem.escaped(player(s).getUUID(), "doorway", now);
                mem.escaped(player(s).getUUID(), "distance", now);
                return mem.habit(player(s).getUUID(), now);
            });
            check("doorway".equals(habit), "escape habit not learned: " + habit);
            System.out.println("[mind-test] escape habit: " + habit);

            // ---- 5. the small things, on this player's client only
            RandomSource r = RandomSource.create(9);
            tp(ctx, server, eye.x, eye.y, eye.z, 0, 0);
            ctx.waitTicks(5);
            // a sound from where nothing could make it
            int sounds = seen("sound");
            fire(server, null, Director.Small.SOUND);
            ctx.waitTicks(5);
            check(seen("sound") > sounds, "the sound never reached the client");
            // a door that's open (only for you), and shut again when you get to it
            BlockPos door = A.offset(3, 0, 26);
            String dr = fire(server, null, Director.Small.DOOR);
            check(dr.startsWith("small"), "no door event: " + dr);
            ctx.waitTicks(5);
            boolean clientOpen = ctx.computeOnClient(mc -> mc.level.getBlockState(door).getValue(BlockStateProperties.OPEN));
            boolean serverOpen = server.computeOnServer(s -> s.overworld().getBlockState(door).getValue(BlockStateProperties.OPEN));
            check(clientOpen && !serverOpen, "the door wasn't open for this player only: client " + clientOpen + " server " + serverOpen);
            look(ctx, server, eye, Vec3.atCenterOf(door));
            shot(ctx, "small_door_open");
            tp(ctx, server, door.getX() - 1.5, door.getY(), door.getZ() + 0.5, -90, 0);
            ctx.waitTicks(5);
            check(!ctx.computeOnClient(mc -> mc.level.getBlockState(door).getValue(BlockStateProperties.OPEN)), "the door didn't shut again when reached");
            // familiarity: a stretch of the hall ahead isn't quite as it was; it goes back as you near it
            tp(ctx, server, eye.x, eye.y, eye.z, 0, 0);
            ctx.waitTicks(5);
            String fam = fire(server, null, Director.Small.FAMILIARITY);
            check(fam.startsWith("small"), "no familiarity event: " + fam);
            ctx.waitTicks(5);
            int shifted = ctx.computeOnClient(mc -> PerceptionClient.shifted());
            check(shifted > 0, "nothing in the hall changed");
            shot(ctx, "small_familiarity");
            for (int k = 0; k < 20 && ctx.computeOnClient(mc -> PerceptionClient.shifted()) > 0; k++) {
                tp(ctx, server, eye.x, eye.y, eye.z + 2 + k, 0, 0);
            }
            check(ctx.computeOnClient(mc -> PerceptionClient.shifted()) == 0, "the hall didn't go back as you came near");
            boolean same = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(A.offset(-3, 0, -20), A.offset(3, 4, 44)))
                    if (s.overworld().getBlockState(q) != clientState(q)) return false;
                return true;
            });
            check(same, "the client's blocks don't match the world after the shift went back");
            System.out.println("[mind-test] familiarity: " + shifted + " blocks shifted, all back");
            // the silence: nothing but your own sounds; and the frozen moment (everything still)
            tp(ctx, server, eye.x, eye.y, eye.z, 0, 0);
            fire(server, null, Director.Small.SILENCE);
            ctx.waitTicks(5);
            check(ctx.computeOnClient(mc -> PerceptionClient.silence() > 0
                    && PerceptionClient.muted(SimpleSoundInstance.forAmbientAddition(SoundEvents.AMBIENT_CAVE.value()))
                    && !PerceptionClient.muted(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f))), "the silence isn't silent (or silences the interface)");
            check(!ctx.computeOnClient(mc -> PerceptionClient.frozen()), "an ordinary silence froze everything");
            String deep = fire(server, Director.Rare.SILENCE, null);
            ctx.waitTicks(5);
            check(deep.startsWith("rare") && ctx.computeOnClient(mc -> PerceptionClient.frozen()), "the frozen moment didn't freeze: " + deep);
            // a false sighting: an image of her, for this player only
            int ghosts0 = server.computeOnServer(s -> s.overworld().getEntities(MomoEntities.MOMO_APPARITION, e -> true).size());
            String fs = fire(server, null, Director.Small.FALSE_SIGHTING);
            int ghosts1 = server.computeOnServer(s -> s.overworld().getEntities(MomoEntities.MOMO_APPARITION, e -> true).size());
            check(fs.startsWith("small") && ghosts1 > ghosts0, "no false sighting: " + fs);
            // interference: static on everything that carries sound and on the computer's screen
            ctx.waitTicks(20);
            float quiet = ctx.computeOnClient(mc -> PerceptionClient.staticNow() ? -1f : hissRms(false));
            check(quiet > 0, "static still on before the interference");
            fire(server, null, Director.Small.INTERFERENCE);
            ctx.waitTicks(3);
            check(ctx.computeOnClient(mc -> PerceptionClient.staticNow()), "no static");
            float noisy = ctx.computeOnClient(mc -> hissRms(true));
            check(noisy > quiet * 2, "tapes don't crackle through her interference: " + quiet + " vs " + noisy);
            // a double: someone you know, standing down the hall (here: you); and gone when you come close
            ctx.runOnClient(mc -> {
                CompoundTag t = new CompoundTag();
                t.putString("type", "doppel");
                t.putString("who", mc.player.getUUID().toString());
                t.putLong("pos", A.offset(0, 0, 34).asLong());
                t.putInt("ticks", 400);
                PerceptionClient.perceive(mc, t);
            });
            ctx.waitTicks(3);
            check(ctx.computeOnClient(mc -> PerceptionClient.doubles()) == 1, "no double");
            look(ctx, server, eye, Vec3.atCenterOf(A.offset(0, 1, 34)));
            shot(ctx, "small_doppelganger");
            tp(ctx, server, A.getX() + 0.5, A.getY(), A.getZ() + 26.5, 0, 0);
            ctx.waitTicks(10);
            check(ctx.computeOnClient(mc -> PerceptionClient.doubles()) == 0, "the double didn't go when approached");
            // a player gone (for one viewer): not drawn
            boolean hid = ctx.computeOnClient(mc -> {
                CompoundTag t = new CompoundTag();
                t.putString("type", "hide");
                t.putInt("entity", mc.player.getId());
                t.putInt("ticks", 40);
                PerceptionClient.perceive(mc, t);
                return PerceptionClient.hidden(mc.player);
            });
            check(hid, "a hidden player still drawn");
            System.out.println("[mind-test] small events: " + ctx.computeOnClient(mc -> new java.util.TreeMap<>(PerceptionClient.SEEN)));

            // ---- 6. the rare encounters, and their cooldowns
            tp(ctx, server, eye.x, eye.y, eye.z, 0, 0);
            ctx.waitTicks(5);
            Map<String, String> rare = new java.util.TreeMap<>();
            for (Director.Rare k : Director.Rare.values()) {
                if (k == Director.Rare.SURVEILLANCE || k == Director.Rare.SILENCE) continue;   // below, with the cameras; above
                if (k == Director.Rare.WITNESS) server.runCommand(String.format(Locale.ROOT, "summon cow %d %d %d", A.getX() + 1, A.getY(), A.getZ() + 30));
                if (k == Director.Rare.INTERRUPTION) server.runOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 40.5, MomoState.HUNTING));
                rare.put(k.name(), fire(server, k, null));
                ctx.waitTicks(2);
            }
            System.out.println("[mind-test] rare: " + rare);
            long ok = rare.values().stream().filter(v -> v.startsWith("rare")).count();
            check(ok >= 6, "too many rare encounters couldn't happen here: " + rare);
            check(rare.get("STARE").startsWith("rare") && rare.get("LOOP").startsWith("rare") && rare.get("SIGNAL").startsWith("rare"), "the stare, the loop or the signal failed: " + rare);
            look(ctx, server, eye, eye.add(0, 1.6, 30));
            shot(ctx, "rare_stare");
            // cooldowns: one rare encounter (the dice forced), then none until the cooldown's over
            String[] two = server.computeOnServer(s -> {
                MindConfig c = MindConfig.get();
                double was = c.rareEncounterChance;
                c.rareEncounterChance = 1;
                BehavioralMemory.get(s).forget(player(s).getUUID());
                String a = Director.happen(player(s), RandomSource.create(1), null, null);
                String b = Director.happen(player(s), RandomSource.create(2), null, null);
                c.rareEncounterChance = was;
                return new String[]{a, b};
            });
            check(two[0].startsWith("rare") && !two[1].startsWith("rare"), "rare cooldowns don't hold: " + two[0] + " then " + two[1]);
            server.runOnServer(s -> {
                for (MomoApparition g : s.overworld().getEntities(MomoEntities.MOMO_APPARITION, e -> true)) g.discard();
                for (MomoEntity m : s.overworld().getEntities(MomoEntities.MOMO, e -> true)) m.discard();
            });

            // ---- 7. the security cameras, the live feed, and the surveillance encounter
            BlockPos comp = A.offset(1, 0, 14), cam = A.offset(0, 3, 43);
            server.runOnServer(s -> {
                ServerLevel O = s.overworld();
                O.setBlock(comp, Rdd.COMPUTER[0].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                O.setBlock(comp.above(), RddInstall.MONITOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                O.setBlock(comp.west(), RddInstall.KEYBOARD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                O.setBlock(cam.south(), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
                O.setBlock(cam, Cameras.CAMERA.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
            });
            ctx.waitTicks(10);
            tp(ctx, server, comp.getX() + 0.5, comp.getY(), comp.getZ() + 2.5, 180, 10);
            ctx.waitTicks(5);
            int linked = server.computeOnServer(s -> RddController.Desk.snapshot(s.overworld(), comp, false).getListOrEmpty("cameras").size());
            check(linked == 1, "the camera isn't linked to the computer: " + linked);
            boolean sees = server.computeOnServer(s -> ((Cameras.CameraEntity) s.overworld().getBlockEntity(cam)).sees(s.overworld(), player(s)));
            check(sees, "the camera can't see the player down the corridor");
            server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp)).openDesktop(player(s)));
            ctx.waitTicks(50);
            check(ctx.computeOnClient(mc -> mc.gui.screen() instanceof DesktopScreen), "the desktop didn't open");
            ctx.runOnClient(mc -> ((DesktopScreen) mc.gui.screen()).open("cameras"));
            ctx.waitTicks(10);
            int frames = CameraFeed.framesRendered;
            System.out.println("[mind-test] client cameras: " + ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).cameraCount() + " top " + ((DesktopScreen) mc.gui.screen()).topApp()));
            check(frames > 0, "the camera feed never rendered");
            for (int i = 0; i < 60 && CameraFeed.lastFigurePixels <= 0; i++) ctx.waitTick();     // (it sweeps: wait for it to come round to you)
            check(CameraFeed.lastFigurePixels > 0, "the player isn't in the camera's picture");
            shot(ctx, "cameras_feed");
            // the camera sweeps on its own
            float[] a0 = ctx.computeOnClient(mc -> ((Cameras.CameraEntity) mc.level.getBlockEntity(cam)).aim(mc.level.getGameTime(), mc.level::getEntity));
            float swept = 0;                                                     // (looked at twice: two looks alone can fall either side of its turn)
            for (int i = 0; i < 2; i++) {
                ctx.waitTicks(60);
                float[] a1 = ctx.computeOnClient(mc -> ((Cameras.CameraEntity) mc.level.getBlockEntity(cam)).aim(mc.level.getGameTime(), mc.level::getEntity));
                swept = Math.max(swept, Math.abs(a0[0] - a1[0]));
            }
            check(swept > 2, "the camera doesn't sweep");
            // the surveillance encounter: on the feed (only), she's right behind you; the camera follows you
            ctx.runOnClient(mc -> ((DesktopScreen) mc.gui.screen()).open("info"));
            String sv = fire(server, Director.Rare.SURVEILLANCE, null);
            check(sv.startsWith("rare"), "no surveillance encounter: " + sv);
            ctx.waitTicks(15);
            check(ctx.computeOnClient(mc -> ((DesktopScreen) mc.gui.screen()).topApp()).equals("cameras"), "the computer didn't open CAMERAS by itself");
            check(CameraFeed.lastHerPixels > 0, "she isn't on the feed");
            int realHer = server.computeOnServer(s -> s.overworld().getEntities(MomoEntities.MOMO, e -> true).size()
                    + s.overworld().getEntities(MomoEntities.MOMO_APPARITION, e -> true).size());
            check(realHer == 0, "she's actually there (she should only be on the feed)");
            int mode = server.computeOnServer(s -> ((Cameras.CameraEntity) s.overworld().getBlockEntity(cam)).mode);
            check(mode == Cameras.TRACK, "the camera didn't follow the player");
            shot(ctx, "cameras_surveillance");
            String presence = server.computeOnServer(s -> {
                CompoundTag t = RddController.Desk.snapshot(s.overworld(), comp, false);
                Director.decorateSnapshot(player(s), t);
                return t.getStringOr("presence", "");
            });
            check(presence.startsWith("UNIDENTIFIED"), "the computer doesn't report the presence: '" + presence + "'");
            ctx.runOnClient(mc -> ((DesktopScreen) mc.gui.screen()).open("info"));
            shot(ctx, "computer_unknown_presence");
            ctx.runOnClient(mc -> mc.gui.setScreen(null));
            ctx.waitTicks(10);
            // the camera itself, turned to follow
            look(ctx, server, new Vec3(A.getX() + 0.5, A.getY(), A.getZ() + 36.5), Vec3.atCenterOf(cam));
            ctx.waitTicks(20);
            shot(ctx, "security_camera");
            System.out.println("[mind-test] cameras: " + frames + " frames, figure px " + CameraFeed.lastFigurePixels + ", her px " + CameraFeed.lastHerPixels);

            // ---- 8. the radio: hiss, worse near her; numbers through the static
            server.runOnServer(s -> {
                ItemStack radio = new ItemStack(Cameras.RADIO);
                Cameras.Radio.setOn(radio, true);
                player(s).getInventory().setItem(0, radio);
                player(s).getInventory().setSelectedSlot(0);
            });
            ctx.waitTicks(10);
            check(ctx.computeOnClient(mc -> RadioClient.on()), "the radio isn't playing");
            float calm = ctx.computeOnClient(mc -> RadioClient.lastIntensity);
            MomoEntity[] by = {null};                                                      // this close she may choose to vanish at once (and the radio is right to go quiet): put her back then
            float scared = 0;
            for (int q = 0; q < 30 && scared <= calm + 0.2f; q++) {
                server.runOnServer(s -> { if (by[0] == null || by[0].isRemoved()) by[0] = place(s, A.getX() + 0.5, A.getY(), A.getZ() + 42.5, MomoState.OBSERVING); });
                ctx.waitTicks(10);
                scared = ctx.computeOnClient(mc -> RadioClient.lastIntensity);
            }
            check(scared > calm + 0.2f, "the radio doesn't hiss worse near her: " + calm + " -> " + scared);
            server.runOnServer(s -> by[0].discard());
            for (int q = 0; q < 100 && ctx.computeOnClient(mc -> net.lal.backrooms.momo.mind.client.PerceptionClient.silence() > 0); q++) ctx.waitTicks(10);   // a silence mutes the radio too
            check(ctx.computeOnClient(mc -> RadioClient.testRms(0.9f, 22050) > RadioClient.testRms(0, 22050) * 2), "the radio's static doesn't get louder");
            int heard = RadioClient.numbersHeard;
            boolean got = server.computeOnServer(s -> Cameras.radio(player(s), 1, "120 -45"));
            ctx.waitTicks(5);
            check(got && RadioClient.numbersHeard == heard + 1 && ctx.computeOnClient(mc -> RadioClient.pipsQueued()) > 10, "numbers didn't come through");
            shot(ctx, "radio_numbers");
            server.runOnServer(s -> Cameras.Radio.setOn(player(s).getInventory().getItem(0), false));
            ctx.waitTicks(5);
            check(!ctx.computeOnClient(mc -> RadioClient.on()), "the radio didn't switch off");

            // ---- 9. /momo debug, and /momo trigger
            MomoEntity dbg = server.computeOnServer(s -> place(s, A.getX() + 0.5, A.getY(), A.getZ() + 30.5, MomoState.OBSERVING));
            look(ctx, server, eye, dbg.position().add(0, 2, 0));
            server.runCommand("execute as @p run momo debug");
            ctx.waitTicks(25);
            check(ctx.computeOnClient(mc -> !MomoDebugHud.LINES.isEmpty() && MomoDebugHud.LINES.getFirst().contains("MOMO DEBUG")), "no debug panel");
            String panel = ctx.computeOnClient(mc -> String.join(" | ", MomoDebugHud.LINES));
            check(panel.contains("state") && panel.contains("disposition") && panel.contains("rare"), "the debug panel is missing things: " + panel);
            System.out.println("[mind-test] debug panel: " + panel);
            shot(ctx, "momo_debug");
            int beforeSound = seen("sound");
            server.runCommand("execute as @p run momo trigger small sound");
            ctx.waitTicks(5);
            check(seen("sound") > beforeSound, "/momo trigger small sound did nothing");
            server.runCommand("execute as @p run momo debug");
            ctx.waitTicks(5);
            check(ctx.computeOnClient(mc -> MomoDebugHud.LINES.isEmpty()), "the debug panel didn't go away");
            check(server.computeOnServer(s -> !MomoDebug.on(player(s).getUUID())), "debug still on");
            server.runOnServer(s -> dbg.discard());

            // ---- 10. selective attention: the player she's fixed on, more; a group, less
            double att = server.computeOnServer(s -> {
                Director.noteEncounterStart(player(s));
                return Director.attention(s.overworld(), player(s));
            });
            check(att > 1.2, "her attention doesn't fix on someone: " + att);
            System.out.println("[mind-test] all good");
        } finally {
            Deception.legacy = true;
            Director.paused = true;
        }
    }

    // ---------------------------------------------------------------- helpers

    /** A corridor along +z: wallpapered walls, a side door at z+26, a ceiling of lights, closed ends. */
    static void arena(ServerLevel O) {
        Block wall = BackroomsMod.WALLPAPERS.get(0);
        for (BlockPos q : BlockPos.betweenClosed(A.offset(-10, 0, -22), A.offset(10, 6, 48))) O.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (BlockPos q : BlockPos.betweenClosed(A.offset(-10, -1, -22), A.offset(10, -1, 48))) O.setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int z = -20; z <= 44; z++)
            for (int y = 0; y < 4; y++) {
                Block w = z >= 28 ? BackroomsMod.WALLPAPERS.get(1) : wall;     // the far end papered differently (the loop swaps what differs)
                O.setBlock(A.offset(-3, y, z), w.defaultBlockState(), Block.UPDATE_CLIENTS);
                O.setBlock(A.offset(3, y, z), w.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        for (int x = -3; x <= 3; x++)
            for (int y = 0; y < 4; y++) {
                O.setBlock(A.offset(x, y, -21), wall.defaultBlockState(), Block.UPDATE_CLIENTS);
                O.setBlock(A.offset(x, y, 45), wall.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        for (int z = -20; z <= 44; z++)
            for (int x = -2; x <= 2; x++)
                O.setBlock(A.offset(x, 4, z), (z % 4 == 0 && x == 0 ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState(), Block.UPDATE_CLIENTS);
        // a side room beyond a door
        for (BlockPos q : BlockPos.betweenClosed(A.offset(4, 0, 22), A.offset(8, 3, 30))) O.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos d = A.offset(3, 0, 26);
        O.setBlock(d, Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        O.setBlock(d.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
    }

    static net.minecraft.world.level.block.state.BlockState clientState(BlockPos q) {
        return net.minecraft.client.Minecraft.getInstance().level.getBlockState(q);
    }

    static String fire(TestServerContext server, Director.Rare rare, Director.Small small) {
        return server.computeOnServer(s -> Director.happen(player(s), RandomSource.create(rare != null ? rare.ordinal() * 7 + 1 : small.ordinal() * 5 + 2), rare, small));
    }

    static int seen(String type) {
        return PerceptionClient.SEEN.getOrDefault(type, 0);
    }

    /** RMS of a hiss-only tape's sound, with or without her interference. */
    static float hissRms(boolean glitch) {
        try {
            if (!glitch) {
                // make sure there's none for the quiet one
                CompoundTag t = new CompoundTag();
            }
            var st = new net.lal.backrooms.cassette.client.TapeStream(null, "", 0, 0, 2, false);
            var b = st.read(22050 * 2);
            double sum = 0;
            int n = b.remaining() / 2;
            for (int i = 0; i < n; i++) { double v = b.getShort() / 32768.0; sum += v * v; }
            return (float) Math.sqrt(sum / Math.max(1, n));
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    static MomoEntity place(MinecraftServer s, double x, double y, double z, MomoState state) {
        MomoEntity m = MomoEntities.MOMO.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        m.snapTo(x, y, z, 180, 0);
        s.overworld().addFreshEntity(m);
        m.begin(player(s), state);
        return m;
    }

    static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 at, Vec3 target) {
        double dx = target.x - at.x, dy = target.y - (at.y + 1.62), dz = target.z - at.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        tp(ctx, server, at.x, at.y, at.z, yaw, pitch);
    }

    static void shot(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(3);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/mind")));
    }

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
