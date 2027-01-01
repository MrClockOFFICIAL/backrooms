package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunBlocks;
import net.lal.backrooms.fun.FunDirector;
import net.lal.backrooms.fun.FunExits;
import net.lal.backrooms.fun.FunPlan;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.fun.PartypooperEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoorBlock;

/** What Level Fun promises: a Hunter can be lost, the Baker keeps to its Kitchen, there are more of them further in, a false exit never lets you out, and the Partypooper runs. */
public class LevelFunRulesClientTest implements FabricClientGameTest {
    private static final int S = FunPlan.S;

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static void go(MinecraftServer s, BlockPos b) {
        Fun.ensureAt(Fun.level(s), b);
        me(s).teleportTo(Fun.level(s), b.getX() + .5, b.getY(), b.getZ() + .5, Set.of(), 0, 0, false);
    }

    private static void clear(ServerLevel L) { for (PartygoerEntity g : FunDirector.all(L)) g.discard(); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        double[] come = FunDirector.COME;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            FunDirector.paused = true;
            StringBuilder said = new StringBuilder();
            int[] h = server.computeOnServer(s -> LevelFunGoersClientTest.hall(Fun.level(s), 0, 0));
            BlockPos a = new BlockPos(h[0], Fun.FLOOR + 1, h[1]), b = a.offset(8 * FunPlan.DX[h[2]], 0, 8 * FunPlan.DZ[h[2]]);
            server.runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 100000, 9)); go(s, a); });
            ctx.waitTicks(20);

            // out of its sight for ten seconds and more, and it gives up
            server.runOnServer(s -> FunDirector.spawn(Fun.level(s), 2, b, 5).alert(me(s)));
            ctx.waitTicks(10);
            // it guesses where you went for two seconds, so it can run after you and see you again: every time it does, the ten seconds start over
            server.runOnServer(s -> check(FunDirector.all(Fun.level(s)).get(0).mood == PartygoerEntity.Mood.HUNT, "it isn't after me"));
            String mood = null;
            int unseen = 0, again = 0;
            boolean away = false;
            for (int t = 0; t < 400 && mood == null; t++) {
                if (!away) {
                    check(server.computeOnServer(s -> {
                        ServerLevel L = Fun.level(s);
                        for (int n = 0; n < 200; n++) { BlockPos q = FunDirector.spot(L, a, 44, 58, L.getRandom()); if (q != null && !FunDirector.visible(L, me(s), q)) { go(s, q); return true; } }
                        return false;
                    }), "nowhere to get away to");
                    away = true;
                    unseen = 0;
                }
                ctx.waitTicks(5);
                int now = server.computeOnServer(s -> {
                    var l = FunDirector.all(Fun.level(s));
                    if (l.isEmpty()) return 2;
                    return l.get(0).mood != PartygoerEntity.Mood.HUNT ? 3 : l.get(0).sees(me(s)) ? 1 : 0;
                });
                if (now >= 2) mood = now == 2 ? "gone" : "gave up";
                else if (now == 1) { away = false; again++; }
                else unseen += 5;
                check(unseen <= 300, "it can't be lost: " + unseen + " ticks out of its sight and still after me");
            }
            check(mood != null, "it can't be lost: it found me " + again + " times");
            server.runOnServer(s -> clear(Fun.level(s)));
            mood += " after " + unseen + " ticks out of sight, found me again " + again + " times";
            said.append("lost it (").append(mood).append("); ");

            // the Baker
            int[] k = server.computeOnServer(s -> {
                ServerLevel L = Fun.level(s);
                BlockPos at = Fun.locate(L, "kitchen", new BlockPos(0, 65, 0)).get(0);
                Fun.ensureAt(L, at);
                FunPlan p = Fun.plan(L, at);
                Room m = Fun.room(L, at);
                go(s, at);
                return new int[]{p.i * S + m.x0, p.j * S + m.z0, p.i * S + m.x1, p.j * S + m.z1, at.getX(), at.getZ()};
            });
            ctx.waitTicks(20);
            server.runOnServer(s -> { ServerLevel L = Fun.level(s); BlockPos at = new BlockPos(k[4], Fun.FLOOR + 1, k[5]); PartygoerEntity g = FunDirector.spawn(L, 3, FunDirector.within(L, at, Fun.room(L, at), L.getRandom()), 4); g.alert(me(s)); });
            ctx.waitTicks(30);
            server.runOnServer(s -> { ServerLevel L = Fun.level(s); BlockPos out = null; for (int t = 0; t < 200 && out == null; t++) out = FunDirector.spot(L, me(s).blockPosition(), 26, 40, L.getRandom()); if (out != null) go(s, out); });
            for (int t = 0; t < 10; t++) {
                ctx.waitTicks(20);
                server.runOnServer(s -> { for (PartygoerEntity g : FunDirector.all(Fun.level(s))) check(g.getX() > k[0] - 6 && g.getX() < k[2] + 7 && g.getZ() > k[1] - 6 && g.getZ() < k[3] + 7, "the Baker left its Kitchen: " + g.position()); });
            }
            server.runOnServer(s -> clear(Fun.level(s)));
            said.append("the Baker stayed; ");

            // more of them further in, and never more than there should be
            FunDirector.COME = new double[]{1, 1, 1, 1, 1};
            int[] most = new int[2];
            for (int q = 0; q < 2; q++) {
                int d = q == 0 ? 40 : 900, w = q;
                BlockPos mid = new BlockPos(32 + d, Fun.FLOOR + 1, 32);
                server.runOnServer(s -> { ServerLevel L = Fun.level(s); clear(L); for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Fun.ensureAt(L, mid.offset(i * S, 0, j * S)); go(s, mid); });
                ctx.waitTicks(20);
                BlockPos at = server.computeOnServer(s -> { ServerLevel L = Fun.level(s); BlockPos o = null; for (int t = 0; t < 300 && o == null; t++) o = FunDirector.spot(L, mid, 0, 30, L.getRandom()); check(o != null, "no hall near " + mid); go(s, o); return o; });
                ctx.waitTicks(20);
                FunDirector.paused = false;
                for (int t = 0; t < 14; t++) { ctx.waitTicks(20); most[w] = Math.max(most[w], server.computeOnServer(s -> (int) FunDirector.all(Fun.level(s)).stream().filter(g -> g.kind() != 3).count())); }
                FunDirector.paused = true;
                check(server.computeOnServer(s -> FunPlan.step(at.getX(), at.getZ())) == (q == 0 ? 1 : 5), "not where I meant to be");
            }
            server.runOnServer(s -> clear(Fun.level(s)));
            check(most[0] <= 1 && most[1] >= 2 && most[1] > most[0], "near the door " + most[0] + ", deep in " + most[1]);
            said.append(most[0]).append(" near the door, ").append(most[1]).append(" deep in; ");

            // sixteen false exits: still in Level Fun after every one
            List<BlockPos> fakes = server.computeOnServer(s -> { List<BlockPos> l = new java.util.ArrayList<>(); for (int c = 0; c < 12 && l.size() < 16; c++) for (BlockPos f : Fun.locate(Fun.level(s), "fake_exit", new BlockPos(c * 700, 65, c * 300))) if (l.size() < 16 && !l.contains(f)) l.add(f); return l; });
            java.util.EnumSet<FunExits.Fake> kinds = java.util.EnumSet.noneOf(FunExits.Fake.class);
            for (BlockPos f : fakes) {
                server.runOnServer(s -> {
                    ServerLevel L = Fun.level(s);
                    go(s, f);
                    BlockPos d = null;
                    for (BlockPos c : BlockPos.betweenClosed(f.offset(-1, 0, -1), f.offset(1, 0, 1))) if (L.getBlockState(c).is(FunBlocks.DOOR_EXIT)) d = c.immutable();
                    check(d != null, "no door at a false exit " + f);
                    kinds.add(FunExits.fake(L.getSeed(), d));
                    FunExits.open(L, d, L.getBlockState(d).getValue(DoorBlock.FACING), me(s));
                });
                ctx.waitTicks(12);
                server.runOnServer(s -> check(Fun.in(me(s).level()), "a false exit let me out: " + f));
            }
            ctx.waitTicks(100);
            server.runOnServer(s -> { check(Fun.in(me(s).level()), "a false exit let me out in the end"); ServerPlayer p = me(s); check(!p.level().getBlockState(p.blockPosition().above()).isSuffocating(p.level(), p.blockPosition().above()), "a false exit left me in a wall"); });
            said.append(fakes.size()).append(" false exits of ").append(kinds.size()).append(" kinds; ");

            // it runs from a Hunter
            server.runOnServer(s -> { ServerLevel L = Fun.level(s); clear(L); go(s, a); });
            ctx.waitTicks(20);
            server.runOnServer(s -> { ServerLevel L = Fun.level(s); FunDirector.pooper(L, b); FunDirector.spawn(L, 2, a.offset(14 * FunPlan.DX[h[2]], 0, 14 * FunPlan.DZ[h[2]]), 7).show = true; });
            boolean ran = false;
            for (int t = 0; t < 10 && !ran; t++) { ctx.waitTicks(5); ran = server.computeOnServer(s -> Fun.level(s).getEntitiesOfClass(PartypooperEntity.class, me(s).getBoundingBox().inflate(60)).stream().anyMatch(PartypooperEntity::running)); }
            check(ran, "the Partypooper stood there");
            // the settings do what they say, and never is never
            server.runOnServer(s -> {
                net.lal.backrooms.fun.FunConfig c = new net.lal.backrooms.fun.FunConfig(), was = net.lal.backrooms.fun.FunConfig.get();
                check(new String(java.nio.file.Files.exists(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("backrooms_level_fun.json")) ? "y" : "n").equals("y"), "no settings file");
                c.exit = c.camp = c.playRoom = c.musicRoom = c.kitchen = c.smoke = 0;
                c.steps = new int[]{10, 20, 30, 40};
                net.lal.backrooms.fun.FunConfig.set(c);
                try {
                    check(FunPlan.step(900.5, 32.5) == 5 && FunPlan.step(32 + 25, 32) >= 2, "the steps didn't move");
                    for (int i = 30; i < 42; i++) for (int j = 30; j < 42; j++) {
                        FunPlan p = FunPlan.of(Fun.level(s).getSeed(), i, j);
                        for (Room m : p.rooms) check(m.kind != Kind.CAMP && m.kind != Kind.PLAY && m.kind != Kind.MUSIC && m.kind != Kind.KITCHEN, "still a " + m.kind + " with it off");
                        check(p.exits.stream().noneMatch(FunPlan.Exit::real), "still a real exit with them off");
                        check(net.lal.backrooms.fun.FunSmoke.source(p) == null, "still smoke with it off");
                    }
                } finally { net.lal.backrooms.fun.FunConfig.set(was); }
            });
            System.out.println("[rules] " + said + "the Partypooper ran");
        } finally {
            FunDirector.paused = false;
            FunDirector.COME = come;
        }
    }
}
