package net.lal.backrooms.clock;

import static net.lal.backrooms.clock.TownPeopleClientTest.L;
import static net.lal.backrooms.clock.TownPeopleClientTest.me;
import static net.lal.backrooms.clock.TownPeopleClientTest.time;
import static net.lal.backrooms.clock.TownPeopleClientTest.tp;
import static net.lal.backrooms.clock.TownPeopleClientTest.until;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** Day, night and the thirteenth hour: lamps, locks, curtains and gates; the small wrong things; all of them still, the Hourless, and what keeps it off you. */
public class TownNightClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    /** Lamps, front doors and curtains round the player: lit/all, locked/all, drawn/all. */
    private static String look(ServerLevel L, ServerPlayer p) {
        int lit = 0, lamps = 0, locked = 0, doors = 0, drawn = 0, curtains = 0;
        for (TownPlan.Lamp l : TownPlan.of(L).lampsIn(p.getBlockX(), p.getBlockZ())) {
            BlockState b = L.getBlockState(new BlockPos(l.x(), TownPlan.Y + 3, l.z()));
            if (b.getBlock() instanceof TownBlocks.Lamp) { lamps++; if (b.getValue(TownBlocks.Lamp.LIT)) lit++; }
        }
        for (Lot l : TownPlan.of(L).lotsIn(p.getBlockX(), p.getBlockZ())) {
            if (!TownFolk.home(l.type()) || List.of(TownPlan.Type.SHOP, TownPlan.Type.CORNER_SHOP, TownPlan.Type.PUB, TownPlan.Type.DINER, TownPlan.Type.BAKERY).contains(l.type()) || l.type().yard() || !L.hasChunksAt(l.x0(), l.z0(), l.x1(), l.z1())) continue;
            for (BlockPos b : BlockPos.betweenClosed(l.x0(), TownPlan.Y, l.z0(), l.x1(), TownPlan.Y + 8, l.z1())) {
                BlockState s = L.getBlockState(b);
                if (s.getBlock() instanceof TownBlocks.Curtain) { curtains++; if (s.getValue(TownBlocks.Curtain.DRAWN)) drawn++; }
            }
            for (TownCanvas.Mark m : TownLives.now.folk.marks.get(l.id())) if (m.kind() == TownCanvas.DOOR && L.getBlockState(m.at()).getBlock() instanceof TownBlocks.Door) { doors++; if (L.getBlockState(m.at()).getValue(TownBlocks.Door.LOCKED)) locked++; }
        }
        return lit + "/" + lamps + " " + locked + "/" + doors + " " + drawn + "/" + curtains;
    }

    private static double part(String r, int i) { String[] a = r.split(" ")[i].split("/"); return Integer.parseInt(a[1]) == 0 ? -1 : Double.parseDouble(a[0]) / Integer.parseInt(a[1]); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        double minutes = ClockConfig.get().thirteenthMinutes;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamerule immediate_respawn true");
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> mc.options.renderDistance().set(8));
            BlockPos home = server.computeOnServer(s -> { for (Lot l : TownPlan.of(L(s)).lots) if (l.type() == TownPlan.Type.TERRACE) return new BlockPos(l.doorX(), TownPlan.Y, l.doorZ()).relative(l.front(), 4); return null; });
            tp(server, home);
            server.runCommand("gamerule advance_time true");
            time(server, 10);
            check(until(ctx, server, 1200, s -> TownLives.of(L(s)) != null && TownLives.now.folk != null), "the town's people were never worked out");

            // 1. by day open, lamps out; by night lit, locked and drawn
            for (double h : new double[]{10, 22.9}) {
                time(server, h);
                ctx.waitTicks(10);
                int from = server.computeOnServer(s -> s.getTickCount());
                until(ctx, server, 400, s -> s.getTickCount() - from >= 400);
                String r = server.computeOnServer(s -> look(L(s), me(s)));
                System.out.println("[night] at " + h + ": lamps lit, front doors locked, curtains drawn: " + r);
                check(part(r, 0) >= 0 && part(r, 1) >= 0 && part(r, 2) >= 0, "no lamps, doors or curtains to see by " + home.toShortString() + ": " + r);
                if (h == 10) check(part(r, 0) == 0 && part(r, 1) == 0 && part(r, 2) == 0, "by day: " + r);
                else check(part(r, 0) > .9 && part(r, 1) > .9 && part(r, 2) > .9, "by night: " + r);
            }
            // the gate at the XII
            for (double h : new double[]{23, 12}) {
                tp(server, new BlockPos(0, TownPlan.Y, -590));
                time(server, h);
                int from = server.computeOnServer(s -> s.getTickCount());
                until(ctx, server, 200, s -> s.getTickCount() - from >= 200);
                int[] n = server.computeOnServer(s -> { int o = 0, a = 0; for (BlockPos b : BlockPos.betweenClosed(-10, TownPlan.Y, -630, 10, TownPlan.Y + 18, -610)) if (L(s).getBlockState(b).getBlock() instanceof TownBlocks.Gate) { a++; if (L(s).getBlockState(b).getValue(TownBlocks.Gate.OPEN)) o++; } return new int[]{o, a}; });
                System.out.println("[night] the gate at " + h + ": " + n[0] + " of " + n[1] + " open");
                check(n[1] > 0 && n[0] == (h == 23 ? 0 : n[1]), "the gate at " + h + ": " + n[0] + " of " + n[1]);
                if (h != 23) continue;
                // the policeman there lets you through if the town has nothing against you
                int[] k = server.computeOnServer(s -> {
                    BlockPos g = null;
                    for (BlockPos b : BlockPos.betweenClosed(0, TownPlan.Y, -630, 0, TownPlan.Y, -610)) if (L(s).getBlockState(b).getBlock() instanceof TownBlocks.Gate) g = b.immutable();
                    TownData.Known me = TownData.get(L(s)).of(me(s).getUUID());
                    me.town = -30;
                    TownNight.knock(L(s), me(s), g);
                    int a = L(s).getBlockState(g).getValue(TownBlocks.Gate.OPEN) ? 1 : 0;
                    me.town = 0;
                    TownNight.again();
                    TownNight.knock(L(s), me(s), g);
                    return new int[]{a, L(s).getBlockState(g).getValue(TownBlocks.Gate.OPEN) ? 1 : 0, TownLives.now.folk.all.stream().anyMatch(q -> q != null && TownLives.now.where(q).stop().why().equals("gate")) ? 1 : 0};
                });
                System.out.println("[night] knocking at the gate: hated " + k[0] + ", liked " + k[1] + ", somebody on it " + k[2]);
                check(k[0] == 0 && k[1] == 1 && k[2] == 1, "the little door in the gate: " + k[0] + " " + k[1] + " " + k[2]);
            }

            // 2. now and then they all stop and look up, and somebody is in two places
            tp(server, new BlockPos(9, TownPlan.Y, -120));
            time(server, 12.2);
            check(until(ctx, server, 1500, s -> TownLives.round(L(s), me(s), 40, c -> c.resident >= 0 && !c.tunnel && c.act != ClockManEntity.SLEEP && c.tickCount > 10).size() >= 6), "nobody about at noon");
            server.runOnServer(s -> TownOdd.fire(L(s), me(s), 0, L(s).getGameTime()));
            int up = server.computeOnServer(s -> s.getTickCount());
            until(ctx, server, 30, s -> s.getTickCount() - up >= 5);
            String r = server.computeOnServer(s -> { var l = TownLives.round(L(s), me(s), 40, c -> c.resident >= 0 && !c.tunnel && c.act != ClockManEntity.SLEEP && c.tickCount > 10); l.stream().filter(c -> c.mode() != ClockManEntity.LOOK_UP).forEach(c -> System.out.println("[night] not looking up: " + c.act + " mode " + c.mode() + " at " + c.position() + " age " + c.tickCount)); return l.stream().filter(c -> c.mode() == ClockManEntity.LOOK_UP).count() + "/" + l.size(); });
            System.out.println("[night] all looking up: " + r);
            check(Double.parseDouble(r.split("/")[0]) / Integer.parseInt(r.split("/")[1]) > .85, "they should all look up at once: " + r);

            // 3. how often it strikes thirteen: never the first night or the second, never two running, about one in twenty
            r = server.computeOnServer(s -> {
                TownData d = TownData.get(L(s));
                long first = d.s.notes.getOrDefault("first", 0), keep = d.s.thirteenDay;
                int n = 0, run = 0;
                long last = -9;
                if (TownThirteen.due(L(s), first) || TownThirteen.due(L(s), first + 1)) return "on the first night";
                for (long k = first + 2; k < first + 20002; k++) if (TownThirteen.due(L(s), k)) { n++; if (last == k - 1) run++; last = k; d.s.thirteenDay = k; }
                d.s.thirteenDay = keep;
                return n + " of 20000, " + run + " running";
            });
            System.out.println("[night] thirteen: " + r);
            int n = r.startsWith("on") ? -1 : Integer.parseInt(r.split(" ")[0]);
            check(n > 800 && n < 1100 && r.endsWith(" 0 running"), "one night in twenty: " + r);

            // 4. it strikes; they stop where they are and face the tower, the clock stands at midnight
            ClockConfig.get().thirteenthMinutes = 4;
            server.runCommand("gamemode survival @p");
            tp(server, new BlockPos(9, TownPlan.Y, -300));
            time(server, 23.8);
            ctx.waitTicks(40);
            float in = 0;
            server.runOnServer(s -> { me(s).teleportTo(L(s), 9.5, TownPlan.Y, -299.5, Set.of(), 2, 0, false); TownThirteen.begin(L(s), true); });
            check(server.computeOnServer(s -> TownThirteen.near(L(s)) && !TownThirteen.on(L(s))), "it should strike first");
            check(until(ctx, server, 1500, s -> TownThirteen.on(L(s))), "the strikes never ended");
            long at = server.computeOnServer(s -> L(s).getDefaultClockTime());
            ctx.waitTicks(30);
            shot(ctx, "thirteen_street");
            float[] was = ctx.computeOnClient(mc -> new float[]{mc.player.getYRot(), mc.player.getXRot()});
            ctx.runOnClient(mc -> { mc.player.setYRot(180); mc.player.setXRot(-38); });
            ctx.waitTicks(3);
            shot(ctx, "thirteen_moon");
            ctx.runOnClient(mc -> { mc.player.setYRot(was[0]); mc.player.setXRot(was[1]); });
            ctx.waitTicks(3);
            r = server.computeOnServer(s -> { var l = TownLives.round(L(s), me(s), 90, c -> c.resident >= 0); return l.stream().filter(c -> c.mode() == ClockManEntity.STILL).count() + "/" + l.size() + " still, the clock " + (L(s).getDefaultClockTime() - at) + " on, hour " + TownTime.hour(L(s)); });
            System.out.println("[night] thirteen o'clock: " + r);
            check(r.contains("the clock 0 on") && r.contains("hour 0.0"), "the clock should stand at midnight: " + r);
            check(r.split("/")[0].equals(r.split("/")[1].split(" ")[0]), "everyone should stand still: " + r);

            // 5. what walks: it comes; it passes somebody who stands still facing the tower; it kills somebody who doesn't
            check(until(ctx, server, 1500, s -> TownThirteen.walker() != null), "nothing came");
            server.runOnServer(s -> { ClockManEntity c = TownThirteen.walker(); c.teleportTo(9.5, TownPlan.Y, -280.5); });
            check(server.computeOnServer(s -> TownThirteen.safe(me(s))), "standing still, facing the tower, and not taken for one of them");
            boolean[] close = {false};
            for (int i = 0; i < 60; i++) {
                int t0 = server.computeOnServer(s -> s.getTickCount());
                until(ctx, server, 10, s -> s.getTickCount() - t0 >= 10);
                double d = server.computeOnServer(s -> TownThirteen.walker() == null ? 99.0 : (double) TownThirteen.walker().distanceTo(me(s)));
                if (d < 4 && !close[0]) { close[0] = true; shot(ctx, "thirteen_close"); }
                check(server.computeOnServer(s -> me(s).isAlive() && me(s).getHealth() == 20), "it took somebody who was standing as they stand");
            }
            System.out.println("[night] it came and looked: " + close[0] + ", and left you be");
            check(close[0], "it should come and look");
            // behind a shut front door
            r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                ServerPlayer p = me(s);
                Lot l = TownPlan.of(L).lotsIn(p.getBlockX(), p.getBlockZ()).stream().filter(o -> TownFolk.home(o.type()) && !o.type().yard()).findFirst().orElseThrow();
                for (int x = l.x0() >> 4; x <= l.x1() >> 4; x++) for (int z = l.z0() >> 4; z <= l.z1() >> 4; z++) L.getChunk(x, z);
                var in2 = l.front().getOpposite();
                p.teleportTo(L, l.doorX() + .5 + in2.getStepX() * 3, l.y(), l.doorZ() + .5 + in2.getStepZ() * 3, Set.of(), 0, 0, false);
                boolean shut = TownThirteen.can(L, p);
                BlockPos door = null;
                for (TownCanvas.Mark m : TownLives.now.folk.marks.get(l.id())) if (m.kind() == TownCanvas.DOOR && L.getBlockState(m.at()).getBlock() instanceof TownBlocks.Door) door = m.at();
                if (door == null) return "no door on " + l.type();
                L.setBlock(door, L.getBlockState(door).setValue(TownBlocks.Door.OPEN, true), 2);
                boolean open = TownThirteen.can(L, p);
                L.setBlock(door, L.getBlockState(door).setValue(TownBlocks.Door.OPEN, false), 2);
                return "indoors, shut: it can " + shut + "; open: it can " + open;
            });
            System.out.println("[night] " + r);
            check(r.equals("indoors, shut: it can false; open: it can true"), r);
            check(!server.computeOnServer(s -> { me(s).teleportTo(L(s), 0.5, TownPlan.Y - 14, -200.5, Set.of(), 0, 0, false); return TownThirteen.can(L(s), me(s)); }), "it shouldn't come down below");
            // out of doors, looking the other way
            server.runOnServer(s -> { me(s).teleportTo(L(s), 9.5, TownPlan.Y, -299.5, Set.of(), 180, 0, false); ClockManEntity c = TownThirteen.walker(); if (c != null) c.teleportTo(9.5, TownPlan.Y, -285.5); });
            check(until(ctx, server, 1600, s -> !me(s).isAlive() || me(s).level() != L(s)), "it should have had you");
            System.out.println("[night] out of doors, looking away: it had you");
            ctx.waitTicks(20);

            // 6. it strikes one, and they carry on
            check(until(ctx, server, 2000, s -> me(s).isAlive()), "you never woke");
            server.runOnServer(s -> TownThirteen.end(L(s)));
            tp(server, new BlockPos(9, TownPlan.Y, -300));
            ctx.waitTicks(100);
            r = server.computeOnServer(s -> "hour " + String.format("%.2f", TownTime.hour(L(s))) + ", walker " + (TownThirteen.walker() != null) + ", still " + TownLives.round(L(s), me(s), 90, c -> c.mode() == ClockManEntity.STILL).size());
            System.out.println("[night] afterwards: " + r);
            check(r.startsWith("hour 1.0") && r.contains("walker false") && r.endsWith("still 0"), "it should be one o'clock and nobody the wiser: " + r);
        } finally {
            ClockConfig.get().thirteenthMinutes = minutes;
        }
    }
}
