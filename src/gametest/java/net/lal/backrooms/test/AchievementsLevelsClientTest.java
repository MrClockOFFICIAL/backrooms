package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.achieve.Feats;
import net.lal.backrooms.achieve.Tally;
import net.lal.backrooms.level0.ExitDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

/** Going from level to level, as a player: each one's achievement, the places in them, the time spent, the way out and the way back in. */
public class AchievementsLevelsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void go(ClientGameTestContext c, TestSingleplayerContext w, String where, String... earns) {
        long t = System.currentTimeMillis();
        w.getServer().runCommand("execute as @p at @p run backrooms go " + where);
        Trip.arrive(c, w.getServer());
        for (int i = 0; i < 30 && !Ach.earned().containsAll(Set.of(earns)); i++) {
            w.getServer().runOnServer(s -> { me(s).setHealth(20); me(s).resetFallDistance(); });
            c.waitTicks(10);
        }
        System.out.println("[ach-levels] " + where + ": " + w.getServer().computeOnServer(s -> me(s).level().dimension().identifier().getPath() + " " + me(s).blockPosition().toShortString()) + ", " + (System.currentTimeMillis() - t) / 1000 + " s");
        Ach.check(w, earns);
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.level1.Level1.noEvents = net.lal.backrooms.level1.Level1.noSmilers = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Feats.anyone = false;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000000, 4)); me(s).addEffect(new MobEffectInstance(MobEffects.SATURATION, 1000000)); });
            c.waitTicks(20);
            check(Ach.earned().isEmpty(), "before they've been anywhere: " + Ach.earned());
            go(c, w, "level0", "root");
            check(!Ach.earned().contains("tourist") && !Ach.earned().contains("humming"), "too soon: " + Ach.earned());
            // out by the real way, quickly, without having died; and back in
            w.getServer().runOnServer(s -> ExitDoors.getOut(me(s), me(s).blockPosition()));
            for (int i = 0; i < 60 && w.getServer().computeOnServer(s -> BackroomsDims.isBackrooms(me(s).level())); i++) c.waitTicks(10);
            Ach.check(w, "you_got_out", "untouchable", "speedrun");
            check(!Ach.earned().contains("back_again"), "back before they were");
            w.getServer().runOnServer(s -> check(!Tally.of(me(s)).has("trip.ticks") && !Tally.of(me(s)).has("visit.ticks"), "the visit goes on outside"));
            go(c, w, "level0", "back_again");
            go(c, w, "offices 1", "office_hours");
            go(c, w, "studio", "off_air");
            go(c, w, "basement", "downstairs");
            go(c, w, "water_damage", "mind_the_water");
            go(c, w, "poolrooms", "chlorine");
            go(c, w, "deep_pools");
            check(!Ach.earned().contains("deep_end"), "the deep end on the main floor");
            w.getServer().runOnServer(s -> { int k = net.lal.backrooms.pools.Poolrooms.stack(me(s).level()).count; me(s).teleportTo(me(s).getX(), net.lal.backrooms.pools.Floors.walk(k, net.lal.backrooms.pools.Floors.stack(k).length - 1) + 1, me(s).getZ()); });
            c.waitTicks(30);
            Ach.check(w, "deep_end");
            go(c, w, "liminal_home", "home_sweet_home");
            go(c, w, "level_fun", "smile");
            go(c, w, "level_64bit", "sixty_four_bit");
            go(c, w, "parking_lot", "park_anywhere");
            go(c, w, "parking_lot ouroboros_sector", "under_construction");
            go(c, w, "parking_lot fabled_sector", "three_hundred_years");
            go(c, w, "parking_lot corridors");                                                         // (to the door that says push)
            check(!Ach.earned().contains("push_bar"), "the Corridors, from outside the door");
            w.getServer().runOnServer(s -> { me(s).setNoGravity(true); me(s).teleportTo(me(s).getX(), net.lal.backrooms.level1.halls.Passages.BASE + 2, me(s).getZ()); });
            c.waitTicks(30);
            Ach.check(w, "push_bar");
            w.getServer().runOnServer(s -> me(s).setNoGravity(false));
            go(c, w, "pipe_dreams", "pipe_dreams");
            w.getServer().runOnServer(s -> { me(s).setNoGravity(true); me(s).teleportTo(me(s).getX(), net.lal.backrooms.pipes.Maze.floorY(net.lal.backrooms.pipes.Maze.DEPTHS - 2) + 1, me(s).getZ()); });
            c.waitTicks(30);
            check(!Ach.earned().contains("as_far_as_they_go"), "one floor short of the deepest");
            w.getServer().runOnServer(s -> me(s).teleportTo(me(s).getX(), net.lal.backrooms.pipes.Maze.floorY(net.lal.backrooms.pipes.Maze.DEPTHS - 1) + 1, me(s).getZ()));
            c.waitTicks(30);
            Ach.check(w, "as_far_as_they_go");
            w.getServer().runOnServer(s -> me(s).setNoGravity(false));
            go(c, w, "motion", "motion_picture");
            w.getServer().runOnServer(s -> me(s).teleportTo(net.lal.backrooms.level94.Level94.level(s), net.lal.backrooms.level94.MotionPlan.CASTLE_X + .5, net.lal.backrooms.level94.MotionCastle.TOP + 2, net.lal.backrooms.level94.MotionPlan.CASTLE_Z + .5, Set.of(), 0, 0, false));
            for (int i = 0; i < 40 && !Ach.earned().contains("glass_mountain"); i++) c.waitTicks(10);
            Ach.check(w, "glass_mountain");
            go(c, w, "fisher_mill", "grist");
            go(c, w, "potholes", "uneven_ground");
            go(c, w, "dreamworld", "sweet_dreams");
            check(!Ach.earned().contains("secret_level") && !Ach.earned().contains("tourist"), "not yet: " + Ach.earned());
            for (String[] k : new String[][]{{"lattice", "white_out"}, {"clock", "ten_past"}, {"collective", "secret_level"}}) {
                w.getServer().runOnServer(s -> {
                    var L = s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, Identifier.fromNamespaceAndPath("backrooms", k[0])));
                    me(s).teleportTo(L, .5, 90, .5, Set.of(), 0, 0, false);
                });
                for (int i = 0; i < 30 && !Ach.earned().contains(k[1]); i++) { w.getServer().runOnServer(s -> { me(s).resetFallDistance(); me(s).setHealth(20); }); c.waitTicks(5); }
                Ach.check(w, k[1]);
            }
            Ach.check(w, "all_secrets", "tourist");
            // time: kept in all, and for this visit only
            go(c, w, "level0");
            w.getServer().runOnServer(s -> { Tally t = Tally.of(me(s)); t.set("level0.ticks", 11970); t.set("visit.ticks", 23960); t.set("ticks", 719950); });
            check(!Ach.earned().contains("humming"), "ten minutes before they were up");
            c.waitTicks(80);
            Ach.check(w, "humming", "still_here", "too_comfortable");
            // on foot: the last of it really walked
            w.getServer().runOnServer(s -> { Tally t = Tally.of(me(s)); t.set("level0.walked", 99900); t.set("visit.level0_walked", 999900); });
            for (int turn = 0; turn < 8 && !Ach.earned().contains("lost_count"); turn++) {
                int a = turn * 90;
                w.getServer().runOnServer(s -> me(s).teleportTo(me(s).level(), me(s).getX(), me(s).getY(), me(s).getZ(), Set.of(), a, 0, false));
                c.getInput().holdKeyFor(o -> o.keyUp, 30);
            }
            Ach.check(w, "mono_yellow", "lost_count");
            // dying ends the visit, and spoils an untouched trip
            w.getServer().runOnServer(s -> { me(s).removeAllEffects(); me(s).hurtServer(me(s).level(), me(s).damageSources().fellOutOfWorld(), 1000); });
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { Tally t = Tally.of(me(s)); check(!t.has("visit.ticks") && t.get("trip.deaths") >= 1 && t.get("ticks") > 719000, "after dying: " + t.get("visit.ticks") + ", " + t.get("trip.deaths") + ", " + t.get("ticks")); });
        } finally { Feats.anyone = true; }
    }
}
