package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LightSwitchBlock;
import net.lal.backrooms.SupplyBoxBlock;
import net.lal.backrooms.achieve.Feats;
import net.lal.backrooms.achieve.Tally;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MillLayout;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.momo.gift.Gifts;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.vitals.Vitals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The achievements no other test comes to: eating and drinking, mind and thirst, her presents, the light switch, dying at once, the car park's heat, its workers, its landmarks, and climbing. */
public class AchievementsThingsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static ItemStack item(String id) { return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("backrooms", id))); }

    private static void no(String id, String why) { check(!Ach.earned().contains(id), id + " " + why); }

    private static void go(ClientGameTestContext c, TestSingleplayerContext w, String where) {
        w.getServer().runCommand("execute as @p at @p run backrooms go " + where);
        Trip.arrive(c, w.getServer());
        c.waitTicks(20);
    }

    /** So many ticks of the server's, however slow it is. */
    private static void pass(ClientGameTestContext c, TestSingleplayerContext w, int ticks) {
        int until = w.getServer().computeOnServer(MinecraftServer::getTickCount) + ticks;
        while (w.getServer().computeOnServer(MinecraftServer::getTickCount) < until) c.waitTicks(2);
    }

    private static void eat(TestSingleplayerContext w, String id) {
        w.getServer().runOnServer(s -> { me(s).setItemInHand(InteractionHand.MAIN_HAND, item(id)); me(s).getMainHandItem().finishUsingItem(me(s).level(), me(s)); me(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); });
    }

    /** Somewhere else in the same place, as if on foot: no further than anyone walks between two looks. */
    private static void step(TestSingleplayerContext w, double x, double y, double z, float yaw) { w.getServer().runOnServer(s -> me(s).teleportTo(me(s).level(), x, y, z, Set.of(), yaw, 0, false)); }

    @Override
    public void runTest(ClientGameTestContext c) {
        c.getInput().resizeWindow(320, 180);
        net.lal.backrooms.Level0Dimension.paused = true;
        Sanity.paused = Thirst.paused = Vitals.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        Level1.noEvents = Level1.noSmilers = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Feats.anyone = false;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> me(s).setGameMode(GameType.SURVIVAL));
            go(c, w, "level0");
            // killed at once, by something that wanted to be seen
            w.getServer().runOnServer(s -> {
                var m = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("backrooms", "deathmoth")).create(me(s).level(), EntitySpawnReason.COMMAND);
                m.setPos(me(s).position());
                me(s).hurtServer(me(s).level(), me(s).damageSources().mobAttack((net.minecraft.world.entity.LivingEntity) m), 1000);
            });
            c.waitTicks(10);
            Ach.check(w, "let_me_out", "scene_stealer");
            w.getServer().runOnServer(s -> check(Tally.of(me(s)).all("killers").equals(Set.of("deathmoth")), "killed by " + Tally.of(me(s)).all("killers")));
            c.waitTicks(80);
            c.runOnClient(mc -> { if (mc.player.isDeadOrDying()) mc.player.respawn(); mc.gui.setScreen(null); });
            c.waitTicks(40);
            go(c, w, "level0");
            w.getServer().runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000000, 4)); });

            for (String[] f : new String[][]{{"almond_water", "almond_water"}, {"puddle_water", "bad_idea"}, {"bad_can_soup", "gone_off"}, {"lf_rave_fuel", "rave_fuel"}}) { eat(w, f[0]); c.waitTicks(3); Ach.check(w, f[1]); }
            w.getServer().runOnServer(s -> { me(s).removeAllEffects(); me(s).addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.get(Identifier.fromNamespaceAndPath("backrooms", "hydrolitis")).orElseThrow(), 200)); });
            c.waitTicks(3);
            Ach.check(w, "hydrolitis");
            w.getServer().runOnServer(s -> { me(s).removeAllEffects(); me(s).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000000, 4)); });
            // the pipe, really made at a table
            w.getServer().runOnServer(s -> {
                CraftingMenu m = new CraftingMenu(5, me(s).getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(me(s).level(), me(s).blockPosition()));
                for (int k : new int[]{1, 4, 7}) m.getSlot(k).set(item("scrap_alloy"));
                check(!m.getSlot(0).getItem().isEmpty(), "no pipe out of three scraps");
                m.quickMoveStack(me(s), 0);
            });
            c.waitTicks(3);
            Ach.check(w, "arts_and_crafts");

            // mind, thirst and breath
            w.getServer().runOnServer(s -> Sanity.set(me(s), 24));
            pass(c, w, 15);
            Ach.check(w, "losing_it");
            w.getServer().runOnServer(s -> Sanity.set(me(s), 80));
            pass(c, w, 15);
            no("hold_it_together", "from 24");
            w.getServer().runOnServer(s -> Sanity.set(me(s), 9));
            pass(c, w, 15);
            w.getServer().runOnServer(s -> Sanity.set(me(s), 76));
            pass(c, w, 15);
            Ach.check(w, "hold_it_together");
            w.getServer().runOnServer(s -> Thirst.set(me(s), 0));
            pass(c, w, 40);
            w.getServer().runOnServer(s -> Thirst.set(me(s), 60));
            pass(c, w, 15);
            no("on_empty", "after two seconds");
            w.getServer().runOnServer(s -> Thirst.set(me(s), 0));
            pass(c, w, 1230);
            no("on_empty", "still dry");
            w.getServer().runOnServer(s -> Thirst.set(me(s), 60));
            pass(c, w, 15);
            Ach.check(w, "on_empty");
            w.getServer().runOnServer(s -> { Thirst.set(me(s), 0); Sanity.set(me(s), 0); Vitals.paused = false; Vitals.set(me(s), 0); });
            pass(c, w, 11);
            Ach.check(w, "out_of_breath", "out_of_hand");
            w.getServer().runOnServer(s -> { Thirst.set(me(s), 100); Sanity.set(me(s), 100); Vitals.set(me(s), 100); Vitals.paused = true; });

            // a supply box of each size
            for (SupplyBoxBlock.Size z : SupplyBoxBlock.Size.values()) {
                no("every_size", "before all of them");
                w.getServer().runOnServer(s -> {
                    ServerLevel L = me(s).level();
                    BlockPos at = me(s).blockPosition().above(20);
                    for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, 0, -3), at.offset(3, 3, 3))) L.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    for (Block b : BuiltInRegistries.BLOCK) if (b instanceof SupplyBoxBlock x && x.size == z) { x.put(L, at, Direction.NORTH, Block.UPDATE_ALL); break; }
                    L.getBlockState(at).useWithoutItem(L, me(s), new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
                });
            }
            Ach.check(w, "every_size");

            // her presents
            for (String[] g : new String[][]{{"real", "teachers_pet"}, {"empty", "dont_trust_it"}}) {
                w.getServer().runOnServer(s -> {
                    Gifts.Given at = null;
                    for (int i = 0; i < 60 && at == null; i++) at = Gifts.leave(me(s), Gifts.Kind.WATER, g[0]);
                    check(at != null, "nowhere for a present");
                    ServerLevel L = me(s).level();
                    L.getBlockState(at.pos()).useWithoutItem(L, me(s), new BlockHitResult(Vec3.atCenterOf(at.pos()), Direction.UP, at.pos(), false));
                });
                c.waitTicks(3);
                Ach.check(w, g[1]);
            }

            // the lights, turned off by them, and a minute in the dark
            BlockPos dark = w.getServer().computeOnServer(s -> {
                ServerLevel L = me(s).level();
                BlockPos o = me(s).blockPosition();
                for (BlockPos q : BlockPos.betweenClosed(o.offset(-2, -1, -2), o.offset(2, 4, 2))) {
                    boolean shell = q.getY() == o.getY() - 1 || q.getY() == o.getY() + 4 || Math.abs(q.getX() - o.getX()) == 2 || Math.abs(q.getZ() - o.getZ()) == 2;
                    L.setBlock(q, shell ? BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
                L.setBlock(o.above(3), BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), Block.UPDATE_ALL);
                BlockPos b = o.offset(1, 1, 0);
                L.setBlock(b, BackroomsMod.LIGHT_SWITCH.defaultBlockState().setValue(LightSwitchBlock.WIRED, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                me(s).teleportTo(o.getX() + .5, o.getY(), o.getZ() + .5);
                return b.immutable();
            });
            pass(c, w, 20);
            w.getServer().runOnServer(s -> { ServerLevel L = me(s).level(); L.getBlockState(dark).useWithoutItem(L, me(s), new BlockHitResult(Vec3.atCenterOf(dark), Direction.UP, dark, false)); });
            pass(c, w, 600);
            no("lights_out", "after half a minute");
            pass(c, w, 640);
            Ach.check(w, "lights_out");

            // flights in a house: up one storey at a time, and not by being sent
            go(c, w, "liminal_home");
            w.getServer().runOnServer(s -> { me(s).setNoGravity(true); Tally.of(me(s)).set("flights", 18); });
            int home = w.getServer().computeOnServer(s -> Home.floorAt(me(s).getY()));
            double[] at = w.getServer().computeOnServer(s -> new double[]{me(s).getX(), me(s).getY(), me(s).getZ()});
            pass(c, w, 20);
            for (int k = 1; k <= 14 && !Ach.earned().contains("too_many_stairs"); k++) { step(w, at[0], at[1] + k * 2.5, at[2], 0); pass(c, w, 10); }
            System.out.println("[ach-things] from floor " + home + " to " + w.getServer().computeOnServer(s -> Home.floorAt(me(s).getY()) + ", " + Tally.of(me(s)).get("flights") + " flights"));
            Ach.check(w, "too_many_stairs");

            // the staircase: a thousand steps up, once round it, and twenty-one times
            go(c, w, "level_64bit");
            pass(c, w, 20);
            w.getServer().runOnServer(s -> { Tally.of(me(s)).set("stairs.up", 960); Tally.of(me(s)).set("visit.stairs_hi", 0); });
            for (int k = 0; k < 40 && !Ach.earned().contains("same_stairs"); k++) {
                w.getServer().runOnServer(s -> { me(s).setHealth(20); LongStairClientTest.step(me(s), 4); });
                pass(c, w, 10);
                if (k == 4) { no("one_step_at_a_time", "too soon"); no("same_stairs", "not round it yet"); }
            }
            System.out.println("[ach-things] steps: " + w.getServer().computeOnServer(s -> Tally.of(me(s)).get("stairs.up") + ", round " + Tally.of(me(s)).get("visit.stairs_lo") + " to " + Tally.of(me(s)).get("visit.stairs_hi")));
            Ach.check(w, "one_step_at_a_time", "same_stairs");
            no("twenty_one", "after one");
            w.getServer().runOnServer(s -> { Tally t = Tally.of(me(s)); t.set("visit.stairs", t.get("visit.stairs") + 20 * 72); });
            w.getServer().runOnServer(s -> LongStairClientTest.step(me(s), 4));
            pass(c, w, 12);
            Ach.check(w, "twenty_one");

            // the mill: up its floors
            go(c, w, "fisher_mill");
            BlockPos o = w.getServer().computeOnServer(s -> FisherMills.get(FisherMillPortal.millLevel(s)).origin(me(s).blockPosition()));
            step(w, o.getX() + 60.5, o.getY() + 1.2, o.getZ() + 60.5, 0);
            pass(c, w, 20);
            for (int k = 1; k <= MillLayout.FLOORS * 2; k++) {
                step(w, o.getX() + 60.5, o.getY() + 1.2 + k * 2.5, o.getZ() + 60.5, 0);
                pass(c, w, 10);
                if (k == 16) no("up_the_tower", "on the ninth floor");
                if (k == 19) Ach.check(w, "up_the_tower");
            }
            BlockPos top = w.getServer().computeOnServer(s -> {
                for (int x = 5; x < MillLayout.W; x += 5) for (int z = 5; z < MillLayout.D; z += 5) { BlockPos q = o.offset(x, 1 + (MillLayout.FLOORS - 1) * MillLayout.FH, z); if (FisherMills.get(FisherMillPortal.millLevel(s)).inRoom(q)) return q; }
                return null;
            });
            check(top != null, "no room on the fifteenth floor");
            step(w, top.getX() + .5, top.getY() + .2, top.getZ() + .5, 0);
            pass(c, w, 20);
            Ach.check(w, "fifteen_floors");
            w.getServer().runOnServer(s -> me(s).setNoGravity(false));

            // the car park: a heat spike, stayed through; not one they came in on, nor one they left
            go(c, w, "parking_lot");
            w.getServer().runOnServer(s -> Level1.startHeat(Level1.level(s), 60));
            pass(c, w, 20);
            no("heatstroke", "in the middle of it");
            pass(c, w, 60);
            Ach.check(w, "heatstroke");
            // a landmark, kept in view
            keepLooking(c, w);
            // its top floor
            w.getServer().runOnServer(s -> me(s).setNoGravity(true));
            double[] car = w.getServer().computeOnServer(s -> new double[]{me(s).getX(), me(s).getZ()});
            step(w, car[0], Halls.floorY(Halls.TOP) + 1, car[1], 0);
            pass(c, w, 15);
            Ach.check(w, "top_floor_parking");
            w.getServer().runOnServer(s -> me(s).setNoGravity(false));
            // five minutes with no worker's hand on them; and one, that starts it again
            go(c, w, "parking_lot ouroboros_sector");
            w.getServer().runOnServer(s -> { me(s).addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 4)); Tally.of(me(s)).set("visit.overtime", 5900); me(s).removeEffect(MobEffects.RESISTANCE); me(s).hurtServer(me(s).level(), me(s).damageSources().generic(), 1); });
            pass(c, w, 120);
            no("overtime", "after being hurt");
            w.getServer().runOnServer(s -> Tally.of(me(s)).set("visit.overtime", 5960));
            pass(c, w, 60);
            Ach.check(w, "overtime");
            go(c, w, "parking_lot corridors");
            w.getServer().runOnServer(s -> { me(s).setNoGravity(true); me(s).teleportTo(me(s).getX(), net.lal.backrooms.level1.halls.Passages.BASE + 2, me(s).getZ()); Tally.of(me(s)).set("visit.corridors", 11960); });
            pass(c, w, 60);
            Ach.check(w, "safe_room");
        } finally { Feats.anyone = true; Level1.noEvents = Level1.noSmilers = Sanity.paused = Thirst.paused = Vitals.paused = false; }
    }

    /** Beside a landmark, to and fro with their eyes on it; and turned away, it starts again. */
    private static void keepLooking(ClientGameTestContext c, TestSingleplayerContext w) {
        go(c, w, "parking_lot aquila_sector");
        BlockPos mark = null;
        for (int t = 0; t < 40 && mark == null; t++) {
            mark = w.getServer().computeOnServer(s -> {
                ServerPlayer p = me(s);
                int ri = Math.floorDiv(p.getBlockX(), Halls.SIZE), rj = Math.floorDiv(p.getBlockZ(), Halls.SIZE);
                for (int i = ri - 1; i <= ri + 1; i++) for (int j = rj - 1; j <= rj + 1; j++) {
                    var g = Level1.builder(p.level()).halls.ready(i * 3, j * 3);
                    if (g != null) for (String k : List.of("coloured", "table")) for (BlockPos q : g.marks.getOrDefault(k, List.of())) if (q.getY() == Halls.floorY(0)) return q.immutable();
                }
                return null;
            });
            c.waitTicks(10);
        }
        check(mark != null, "no landmark about");
        BlockPos m = mark;
        // the side of it with the most room
        w.getServer().runOnServer(s -> { me(s).teleportTo(m.getX() + 4.5, m.getY() + 1, m.getZ() + .5); });
        c.waitTicks(40);
        int[] way = w.getServer().computeOnServer(s -> {
            ServerLevel L = me(s).level();
            for (Direction d : Direction.Plane.HORIZONTAL) for (int off = -1; off <= 1; off++) {
                boolean free = true;
                for (int k = 2; k < 9 && free; k++) for (int y = 0; y < 2 && free; y++) free = L.getBlockState(m.relative(d, k).relative(d.getClockWise(), off).above(y)).getCollisionShape(L, m).isEmpty();
                if (free) return new int[]{d.getStepX(), d.getStepZ(), d.getClockWise().getStepX() * off, d.getClockWise().getStepZ() * off, (int) d.getOpposite().toYRot()};
            }
            return null;
        });
        check(way != null, "no room round the landmark at " + m);
        for (int k = 0; k < 60 && !Ach.earned().contains("keep_looking"); k++) {
            int far = k % 2 == 0 ? 3 : 8;
            step(w, m.getX() + way[0] * far + way[2] + .5, m.getY() + .1, m.getZ() + way[1] * far + way[3] + .5, way[4]);
            pass(c, w, 10);
            if (k == 20) no("keep_looking", "after a hundred blocks");
        }
        Ach.check(w, "keep_looking");
    }
}
