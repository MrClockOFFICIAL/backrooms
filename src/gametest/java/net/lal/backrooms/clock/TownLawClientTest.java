package net.lal.backrooms.clock;

import static net.lal.backrooms.clock.TownPeopleClientTest.L;
import static net.lal.backrooms.clock.TownPeopleClientTest.me;
import static net.lal.backrooms.clock.TownPeopleClientTest.meet;
import static net.lal.backrooms.clock.TownPeopleClientTest.time;
import static net.lal.backrooms.clock.TownPeopleClientTest.tp;
import static net.lal.backrooms.clock.TownPeopleClientTest.until;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.clock.TownFolk.Person;
import net.lal.backrooms.clock.TownPlan.Type;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** The town's law, its Base, its traffic, and Momo in its streets. */
public class TownLawClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    private static Person any(String job) { return TownLives.now.folk.all.stream().filter(o -> o != null && o.job.equals(job) && !o.child).findFirst().orElseThrow(); }

    /** One of them, stood where we want them. */
    private static ClockManEntity stand(ServerLevel L, Person q, double x, double z) {
        L.getChunk(BlockPos.containing(x, TownPlan.Y, z));
        ClockManEntity c = TownLives.now.live.get(q.id);
        if (c != null) { c.discard(); TownLives.now.live.remove(q.id); }
        return TownLives.now.put(q, new TownDay.Where(TownLives.now.where(q).stop(), TownLives.now.folk.roads.way((int) x, (int) z, (int) x + 1, (int) z), 0, false, x, TownPlan.Y, z, -1));
    }

    private static void heal(TestServerContext server) { server.runOnServer(s -> { me(s).setHealth(20); me(s).removeAllEffects(); }); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        int cell = ClockConfig.get().cellTicks;
        ClockConfig.get().cellTicks = 240;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode survival @p");
            ctx.runOnClient(mc -> mc.options.renderDistance().set(6));
            BlockPos street = new BlockPos(9, TownPlan.Y, -400);
            tp(server, street);
            server.runCommand("gamerule advance_time true");
            time(server, 10);
            check(until(ctx, server, 1200, s -> TownLives.of(L(s)) != null && TownLives.now.folk != null), "the town's people were never worked out");
            ctx.waitTicks(20);

            // 1. striking somebody: they're hurt, they run, whoever's by runs, you're wanted, they think the worse of you
            String r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                ServerPlayer p = me(s);
                List<Person> two = TownLives.now.folk.all.stream().filter(o -> o != null && o.job.equals("office") && !o.child).limit(2).toList();
                if (two.size() < 2) two = TownLives.now.folk.all.stream().filter(o -> o != null && !o.child && !o.job.equals("police") && !o.job.equals("soldier")).limit(2).toList();
                ClockManEntity a = stand(L, two.get(0), 10.5, -402.5), b = stand(L, two.get(1), 9.5, -407.5);
                a.hurtServer(L, L.damageSources().playerAttack(p), 5);
                long now = L.getGameTime();
                String o = "wanted=" + TownLaw.isWanted(p) + " health=" + a.getHealth() + " ran=" + (a.panicUntil > now) + " other=" + (b.panicUntil > now) + " view=" + TownData.get(L).view(p.getUUID(), two.get(0).id).score + " town=" + TownTalk.town(p);
                a.discard();
                b.discard();
                TownLaw.forgive(p);
                return o;
            });
            System.out.println("[law] struck: " + r);
            check(r.contains("wanted=true"), "striking a resident should make you wanted: " + r);
            check(!r.contains("health=20.0"), "residents should be mortal: " + r);
            check(r.contains("ran=true") && r.contains("other=true"), "they should run, and whoever saw it: " + r);
            check(r.contains("view=-") && r.contains("town=-"), "they should think the worse of you: " + r);

            // 2. wanted: an officer comes, tases you, and you're in a cell at the station; then you're let out in front of it
            server.runOnServer(s -> { stand(L(s), any("police"), 9.5, -390.5); TownLaw.wantPlayer(L(s), me(s)); });
            check(until(ctx, server, 900, s -> me(s).getHealth() < 20 || TownLaw.isHeld(me(s))), "the police never got to you");
            r = server.computeOnServer(s -> "health " + me(s).getHealth());
            check(until(ctx, server, 900, s -> TownLaw.isHeld(me(s))), "tased, and never arrested");
            r += server.computeOnServer(s -> { var l = TownLaw.indoors(L(s), me(s)); return ", in " + (l == null ? "the street" : l.type()) + " at " + me(s).blockPosition().toShortString(); });
            System.out.println("[law] arrested: " + r);
            check(r.contains("in POLICE"), "the cell should be at the police station: " + r);
            check(!r.startsWith("health 20.0"), "the taser should hurt a little: " + r);
            check(until(ctx, server, 500, s -> !TownLaw.isHeld(me(s))), "never let out");
            ctx.waitTicks(4);
            check(server.computeOnServer(s -> TownLaw.indoors(L(s), me(s)) == null), "let out, but not outside");

            // 3. crouching still is a surrender
            heal(server);
            tp(server, street);
            ctx.waitTicks(10);
            ctx.getInput().holdKey(o -> o.keyShift);
            server.runOnServer(s -> { stand(L(s), any("police"), 9.5, -372.5); TownLaw.wantPlayer(L(s), me(s)); });
            check(until(ctx, server, 900, s -> TownLaw.isHeld(me(s))), "you gave yourself up and nobody came");
            float hp = server.computeOnServer(s -> me(s).getHealth());
            ctx.getInput().releaseKey(o -> o.keyShift);
            System.out.println("[law] gave yourself up: health " + hp);
            check(hp == 20, "somebody who gives themselves up shouldn't be tased: " + hp);
            until(ctx, server, 500, s -> !TownLaw.isHeld(me(s)));

            // 4. the Base: one bell, then they shoot; the last of your health, and your things are in the locked chest, which opens for the key
            heal(server);
            BlockPos in = server.computeOnServer(s -> {
                TownPlan p = TownLives.now.plan;
                for (double d = 500; d < 590; d += 3) for (double a = 296; a < 304; a += 1) {
                    int x = (int) (Math.sin(Math.toRadians(a)) * d), z = (int) (-Math.cos(Math.toRadians(a)) * d);
                    if (TownLaw.base(x, z) && TownLaw.base(x + 8, z) && p.lotsIn(x, z).stream().noneMatch(l -> x > l.x0() - 3 && x < l.x1() + 10 && z > l.z0() - 3 && z < l.z1() + 3)) return new BlockPos(x, TownPlan.Y, z);
                }
                return null;
            });
            check(in != null, "nowhere to stand inside the Base");
            server.runCommand("effect give @p minecraft:resistance infinite 5 true");
            server.runOnServer(s -> { ServerPlayer p = me(s); L(s).getChunk(in); p.teleportTo(L(s), in.getX() + .5, in.getY(), in.getZ() + .5, Set.of(), 0, 0, false); p.getInventory().clearContent(); p.addItem(new ItemStack(Items.DIAMOND, 7)); });
            ctx.waitTicks(20);
            server.runOnServer(s -> { stand(L(s), any("soldier"), in.getX() + 6.5, in.getZ() + .5); me(s).setHealth(4); });
            check(until(ctx, server, 900, s -> { me(s).setHealth(4); return me(s).getInventory().isEmpty(); }), "the soldiers never fired: " + server.computeOnServer(s -> TownLaw.trespassTicks(me(s)) + " ticks inside, soldiers " + TownLives.round(L(s), me(s), 48, c -> c.job() == Occupation.SOLDIER).size()));
            r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                String o = "";
                for (TownCanvas.Mark m : TownLaw.marks(L, Type.STORES, "locker")) if (L.getBlockEntity(m.at()) instanceof ChestBlockEntity c) for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(Items.DIAMOND)) {
                    ServerPlayer p = me(s);
                    var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(m.at()), net.minecraft.core.Direction.UP, m.at(), false);
                    var no = net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, L, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(TownLaw.KEY));
                    var yes = net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, L, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                    o = c.getItem(i).getCount() + " diamonds locked up at " + m.at().toShortString() + ", without the key " + no + ", with it " + yes;
                }
                return o;
            });
            System.out.println("[law] the Base: " + r);
            check(r.startsWith("7 diamonds") && r.contains("without the key Fail") && r.contains("with it Pass"), "the locked chest: " + r);
            int keys = server.computeOnServer(s -> { int n = 0, k = 0; for (Person q : TownLives.now.folk.all) if (q != null && q.job.equals("soldier")) { n++; if (TownLives.now.plan.unit(q.id, 0, 73) < .25) k++; } return n * 1000 + k; });
            System.out.println("[law] soldiers " + keys / 1000 + ", with a key " + keys % 1000);
            check(keys % 1000 > 0 && keys % 1000 < keys / 1000 / 2, "about one soldier in four should have the key");

            // 5. cars, and a bus that's where its timetable says, and takes you along
            server.runOnServer(s -> { me(s).getInventory().clearContent(); TownLaw.forgive(me(s)); });
            time(server, 9);
            tp(server, new BlockPos(9, TownPlan.Y, -250));
            check(until(ctx, server, 1200, s -> cars(s).stream().filter(c -> !c.bus()).count() >= 3), "no cars came");
            double[] was = server.computeOnServer(s -> cars(s).stream().filter(c -> !c.bus()).mapToDouble(c -> c.far).toArray());
            ctx.waitTicks(60);
            double[] is = server.computeOnServer(s -> cars(s).stream().filter(c -> !c.bus()).mapToDouble(c -> c.far).toArray());
            System.out.println("[law] cars at " + java.util.Arrays.toString(was) + ", then " + java.util.Arrays.toString(is));
            check(!java.util.Arrays.equals(was, is), "the cars should be driving");
            BlockPos stop = server.computeOnServer(s -> {
                TownPlan p = TownLives.now.plan;
                TownCars.Due d = TownCars.due(p, TownCars.clock(L(s)), 0);
                double f = d.far() % TownCars.roundLength(p);
                for (TownCars.Leg g : TownCars.round(p)) { if (f < g.length) { double[] a = g.at(f); return BlockPos.containing(a[0], TownPlan.Y, a[1]); } f -= g.length; }
                return null;
            });
            check(stop != null, "the bus is due nowhere");
            server.runCommand("gamemode creative @p");
            tp(server, stop.offset(0, 12, 0));
            server.runOnServer(s -> me(s).getAbilities().flying = true);
            boolean came = until(ctx, server, 1200, s -> cars(s).stream().anyMatch(CarEntity::bus));
            if (!came) { tp(server, stop.offset(90, 12, 0)); ctx.waitTicks(60); tp(server, stop.offset(0, 12, 0)); came = until(ctx, server, 900, s -> cars(s).stream().anyMatch(CarEntity::bus)); }
            check(came, "no bus where one is due, " + stop.toShortString());
            r = server.computeOnServer(s -> { CarEntity b = cars(s).stream().filter(CarEntity::bus).findFirst().orElseThrow(); me(s).teleportTo(b.getX(), b.getY() + 1, b.getZ()); return b.blockPosition().toShortString() + (me(s).startRiding(b) ? " aboard" : " no room"); });
            check(r.endsWith("aboard"), "you can't get on the bus: " + r);
            BlockPos on = server.computeOnServer(s -> me(s).blockPosition());
            check(until(ctx, server, 900, s -> me(s).blockPosition().distManhattan(on) > 25), "the bus never moved off with you");
            double off = server.computeOnServer(s -> { CarEntity b = (CarEntity) me(s).getVehicle(); TownCars.Due d = TownCars.due(TownLives.now.plan, TownCars.clock(L(s)), b.number); double f = b.far; for (TownCars.Leg g : TownCars.round(TownLives.now.plan)) { if (g == b.leg) break; f += g.length; } double n = TownCars.roundLength(TownLives.now.plan), e = Math.abs(d.far() - f) % n; return Math.min(e, n - e); });
            System.out.println("[law] the bus: got on at " + r + ", rode on, and it's " + String.format("%.1f", off) + " blocks from its timetable");
            check(off < 12, "the bus is " + off + " blocks out");
            server.runOnServer(s -> me(s).stopRiding());

            // 6. Momo: she follows only if she was hunting you; the residents run, the police go for her
            for (boolean hunting : new boolean[]{false, true}) {
                server.runCommand("execute in minecraft:overworld run tp @p 0 120 0");
                ctx.waitTicks(20);
                server.runOnServer(s -> {
                    ServerPlayer p = me(s);
                    ServerLevel o = s.overworld();
                    o.getEntities(MomoEntities.MOMO, x -> true).forEach(e -> e.discard());
                    MomoEntity m = MomoEntities.MOMO.create(o, EntitySpawnReason.COMMAND);
                    m.setPos(p.getX() + 5, p.getY(), p.getZ());
                    m.setNoGravity(true);
                    o.addFreshEntity(m);
                    if (hunting) m.begin(p, MomoState.HUNTING);
                    ClockDimension.enter(p, o, p.blockPosition());
                });
                ctx.waitTicks(60);
                int n = server.computeOnServer(s -> L(s).getEntities(MomoEntities.MOMO, x -> true).size());
                System.out.println("[law] Momo, " + (hunting ? "hunting" : "not hunting") + " you when you left: " + n + " in the town");
                check(n == (hunting ? 1 : 0), hunting ? "a hunting Momo should follow you through the crack" : "she shouldn't follow if she wasn't hunting");
            }
            server.runOnServer(s -> L(s).getEntities(MomoEntities.MOMO, x -> true).forEach(e -> e.discard()));
            tp(server, street);
            ctx.waitTicks(20);
            server.runOnServer(s -> {
                ServerLevel L = L(s);
                Person civ = TownLives.now.folk.all.stream().filter(o -> o != null && !o.child && !o.job.equals("police") && !o.job.equals("soldier")).findFirst().orElseThrow();
                stand(L, civ, 9.5, -412.5);
                stand(L, any("police"), 9.5, -394.5);
                MomoEntity m = MomoEntities.MOMO.create(L, EntitySpawnReason.COMMAND);
                m.setPos(9.5, TownPlan.Y, -403.5);
                L.addFreshEntity(m);
                who = civ.id;
            });
            check(until(ctx, server, 200, s -> { ClockManEntity c = TownLives.now.live.get(who); return c == null || c.panicUntil > L(s).getGameTime(); }), "civilians should flee Momo");
            check(until(ctx, server, 600, s -> { var l = L(s).getEntities(MomoEntities.MOMO, x -> true); return l.isEmpty() || l.get(0).getHealth() < l.get(0).getMaxHealth(); }), "the police should hurt Momo or drive her off");
            System.out.println("[law] Momo in the street: they ran, and the police went for her");
        } finally {
            ClockConfig.get().cellTicks = cell;
        }
    }

    private static volatile int who;

    private static List<CarEntity> cars(net.minecraft.server.MinecraftServer s) { return L(s).getEntitiesOfClass(CarEntity.class, me(s).getBoundingBox().inflate(150, 80, 150), c -> c.isAlive()); }
}
