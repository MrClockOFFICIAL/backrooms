package net.lal.backrooms.test;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.BehavioralMemory;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.momo.mind.Bonds.Score;
import net.lal.backrooms.momo.mind.Bonds.Type;
import net.lal.backrooms.momo.mind.Deception;
import net.lal.backrooms.momo.mind.MindConfig;
import net.lal.backrooms.momo.mind.Personality;
import net.lal.backrooms.momo.mind.Tactic;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

/** Momo's hidden relationship with each player: scores, drift, grudges, types that hold before they change, saving, and what the type changes. */
public class MomoBondsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void near(double a, double b, String msg) {
        check(Math.abs(a - b) < 0.05, msg + ": " + a + ", expected " + b);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(MomoBondsClientTest::scores);
            server.runOnServer(MomoBondsClientTest::types);
            server.runOnServer(MomoBondsClientTest::world);
            server.runOnServer(MomoBondsClientTest::tactics);
            server.runCommand("momo relation @p");
            server.runCommand("momo relation @p set affection 40");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                near(Bonds.get(s).score(p.getUUID(), Score.AFFECTION, s.overworld().getGameTime()), 40, "/momo relation set");
                System.out.println("[bonds] " + Bonds.describe(p).replace("\n", " | "));
            });
            System.out.println("[bonds] ok");
        }
    }

    private static void scores(MinecraftServer s) {
        Bonds b = new Bonds();
        UUID u = UUID.randomUUID();
        double day = 24000;
        b.set(u, Score.AFFECTION, 80, 0);
        b.set(u, Score.RESPECT, -40, 0);
        near(b.score(u, Score.AFFECTION, (long) (20 * day)), 40, "half-life of 20 days");
        near(b.score(u, Score.RESPECT, (long) (20 * day)), -20, "negative scores drift up");
        long t = (long) (20 * day);
        b.add(u, Score.AFFECTION, 500, "test", t);
        near(b.score(u, Score.AFFECTION, t), 100, "scores stop at 100");
        b.grudge(u, 30, "robbed", t);
        near(b.score(u, Score.AFFECTION, t), MomoConfig.get().relationship.grudgeAffectionCap, "a grudge pulls affection down to its cap");
        b.add(u, Score.AFFECTION, 60, "sweet talk", t);
        near(b.score(u, Score.AFFECTION, t), MomoConfig.get().relationship.grudgeAffectionCap, "no sweet-talking past a grudge");
        near(b.grudge(u, t + (long) (20 * day)), 10, "a grudge fades by one a day, not by half-lives");
        b.appease(u, 10, "sorry", t + (long) (20 * day));
        near(b.grudge(u, t + (long) (20 * day)), 0, "made up for");
        b.add(u, Score.AFFECTION, 30, "gift", t + (long) (20 * day));
        check(b.score(u, Score.AFFECTION, t + (long) (20 * day)) > 30, "affection rises again once it's over");
        // saved and read back
        b.stamp(u, "x", 77);
        var json = Bonds.TYPE.codec().encodeStart(JsonOps.INSTANCE, b).getOrThrow();
        Bonds c = Bonds.TYPE.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        long n = t + (long) (20 * day);
        for (Score k : Score.values()) near(c.score(u, k, n), b.score(u, k, n), "saved " + k);
        check(c.stamp(u, "x") == 77 && c.of(u).recent().equals(b.of(u).recent()), "stamps or reasons lost in saving");
        System.out.println("[bonds] scores, drift, grudge and saving ok");
    }

    private static void types(MinecraftServer s) {
        check(Bonds.fits(50, 0, 0, 0) == Type.FRIEND && Bonds.fits(50, 60, 0, 0) == Type.PET && Bonds.fits(-30, 60, 0, 0) == Type.PREY
                && Bonds.fits(0, 0, 60, 0) == Type.RIVAL && Bonds.fits(-60, 0, 60, 0) == Type.ENEMY && Bonds.fits(80, 0, 0, 90) == Type.OBSESSION
                && Bonds.fits(-80, 0, 0, 90) == Type.OBSESSION && Bonds.fits(5, 5, 5, 5) == Type.STRANGER, "the table of types is wrong");
        long hold = MomoConfig.get().relationship.typeHoldTicks;
        Bonds b = new Bonds();
        UUID u = UUID.randomUUID();
        b.set(u, Score.AFFECTION, 60, 0);
        check(b.update(u, 0) == null && b.update(u, hold / 2) == null && b.of(u).type() == Type.STRANGER, "she became a friend at once");
        Type[] ch = b.update(u, hold);
        check(ch != null && ch[1] == Type.FRIEND, "never became a friend");
        // friend to enemy: not in one jump
        b.set(u, Score.AFFECTION, -80, hold);
        b.set(u, Score.RESPECT, 80, hold);
        check(b.update(u, hold) == null && b.of(u).type() == Type.FRIEND, "one bad moment flipped her");
        b.update(u, 2 * hold);
        check(b.of(u).type() == Type.STRANGER, "friend went straight to " + b.of(u).type());
        b.update(u, 2 * hold);
        b.update(u, 3 * hold);
        check(b.of(u).type() == Type.ENEMY, "then enemy, not " + b.of(u).type());
        System.out.println("[bonds] types hold, and change a step at a time");
    }

    private static void world(MinecraftServer s) {
        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
        Bonds b = Bonds.get(s);
        long now = s.overworld().getGameTime();
        b.forget(p.getUUID());
        Bonds.event(p, "played_too_hood", 1, 6000);
        double a = b.score(p.getUUID(), Score.AFFECTION, now);
        near(a, 8, "Too Hood");
        check(!Bonds.event(p, "played_too_hood", 1, 6000), "the cooldown didn't hold");
        near(b.score(p.getUUID(), Score.AFFECTION, now), 8, "counted twice");
        Bonds.foundPlace(p, "somewhere");
        Bonds.foundPlace(p, "somewhere");
        near(b.score(p.getUUID(), Score.RESPECT, now), 3, "a place counts once");
        Bonds.event(p, "den_robbed");
        check(b.grudge(p.getUUID(), now) == 40 && b.score(p.getUUID(), Score.AFFECTION, now) < 0, "robbing the den left no grudge");
        // hitting her, for real
        double before = b.score(p.getUUID(), Score.AFFECTION, now);
        MomoEntity m = MomoEntities.MOMO.create(s.overworld(), EntitySpawnReason.EVENT);
        m.snapTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0);
        s.overworld().addFreshEntity(m);
        m.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(p), 1);
        check(b.score(p.getUUID(), Score.AFFECTION, now) < before - 5, "hitting her changed nothing");
        m.discard();
        MomoConfig.get().relationship.enabled = false;
        Bonds.event(p, "den_robbed");
        check(b.grudge(p.getUUID(), now) == 40 && Bonds.type(p) == Type.STRANGER, "switched off, it still counts");
        MomoConfig.get().relationship.enabled = true;
        b.forget(p.getUUID());
        System.out.println("[bonds] world events ok");
    }

    private static void tactics(MinecraftServer s) {
        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
        Bonds b = Bonds.get(s);
        BehavioralMemory mem = BehavioralMemory.get(s);
        long now = s.overworld().getGameTime();
        boolean legacy = Deception.legacy;
        double odd = MindConfig.get().purposelessChance;
        Deception.legacy = false;
        MindConfig.get().purposelessChance = 0;
        MomoEntity m = MomoEntities.MOMO.create(s.overworld(), EntitySpawnReason.EVENT);
        m.snapTo(p.getX() + 8, p.getY(), p.getZ(), 0, 0);
        Map<Type, Map<Tactic, Integer>> all = new EnumMap<>(Type.class);
        for (Type t : Type.values()) {
            b.forceType(p.getUUID(), t, now);
            Map<Tactic, Integer> n = new EnumMap<>(Tactic.class);
            for (int i = 0; i < 6000; i++) {      // (with 1,500 the pet and the stranger came out too close about one time in a hundred)
                mem.forget(p.getUUID());
                m.personality().now = Personality.Disposition.WATCHFUL;
                n.merge(Deception.decide(Deception.Moment.APPROACHED, m, p, true), 1, Integer::sum);
            }
            all.put(t, n);
            System.out.println("[bonds] approached, " + t.id() + ": " + n);
        }
        int hunt = all.get(Type.STRANGER).getOrDefault(Tactic.HUNT, 0);
        check(all.get(Type.FRIEND).getOrDefault(Tactic.HUNT, 0) < hunt * 0.6 && all.get(Type.FRIEND).getOrDefault(Tactic.HUNT, 0) > 0, "a friend should be hunted less, never never");
        check(all.get(Type.PREY).getOrDefault(Tactic.HUNT, 0) > hunt * 1.4, "prey should be hunted more");
        check(all.get(Type.PET).getOrDefault(Tactic.STEP_TOWARD, 0) > all.get(Type.STRANGER).getOrDefault(Tactic.STEP_TOWARD, 0) * 1.3, "she should come closer to a pet");
        // hunts that would have started: fewer for a friend; and never one her progression doesn't allow
        int f = 0, e = 0;
        b.forceType(p.getUUID(), Type.FRIEND, now);
        for (int i = 0; i < 2000; i++) if (Bonds.tempered(true, true, p, s.overworld().getRandom())) f++;
        b.forceType(p.getUUID(), Type.PREY, now);
        for (int i = 0; i < 2000; i++) if (Bonds.tempered(false, false, p, s.overworld().getRandom())) e++;
        check(f > 550 && f < 850 && e == 0, "friend hunts " + f + "/2000, prey hunts before she hunts at all " + e);
        Deception.legacy = legacy;
        MindConfig.get().purposelessChance = odd;
        m.discard();
        mem.forget(p.getUUID());
        b.forget(p.getUUID());
        System.out.println("[bonds] the type changes what she does");
    }
}
