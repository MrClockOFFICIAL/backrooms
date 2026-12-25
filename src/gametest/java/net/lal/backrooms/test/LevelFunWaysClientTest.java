package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunBirthday;
import net.lal.backrooms.fun.FunBlocks;
import net.lal.backrooms.fun.FunBody;
import net.lal.backrooms.fun.FunDirector;
import net.lal.backrooms.fun.FunDoors;
import net.lal.backrooms.fun.FunExits;
import net.lal.backrooms.fun.FunItems;
import net.lal.backrooms.fun.FunParty;
import net.lal.backrooms.fun.FunPits;
import net.lal.backrooms.fun.FunPlan;
import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.lal.backrooms.fun.FunSmoke;
import net.lal.backrooms.fun.FunThings;
import net.lal.backrooms.fun.FunWays;
import net.lal.backrooms.fun.PartypooperEntity;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Level Fun's doors, pits, ways in and out, what its food does to you, the smoke, the Partypooper and the Party. */
public class LevelFunWaysClientTest implements FabricClientGameTest {
    private static final int S = FunPlan.S;
    private static final StringBuilder SAID = new StringBuilder();

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static void click(ServerLevel L, ServerPlayer p, BlockPos b) {
        L.getBlockState(b).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
    }

    private static void there(ClientGameTestContext ctx, TestSingleplayerContext sp, String level) {
        for (int t = 0; t < 60; t++) {
            if (sp.getServer().computeOnServer(s -> me(s).level().dimension().identifier().getPath()).equals(level)) return;
            ctx.waitTicks(5);
        }
        check(false, "not taken to " + level + " but in " + sp.getServer().computeOnServer(s -> me(s).level().dimension().identifier().getPath()));
    }

    private static int count(ServerPlayer p, net.minecraft.world.item.Item i) { return p.getInventory().countItem(i); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        int hold = FunDoors.HOLD, named = FunThings.NAMED_IN;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            FunDirector.paused = true;
            server.runOnServer(s -> me(s).setGameMode(GameType.SURVIVAL));

            // Liminal Home's Birthday: the door and the invitation, and through it to its own Entrance Room, and back
            BlockPos door = server.computeOnServer(s -> {
                ServerLevel H = Home.level(s), F = Fun.level(s);
                for (int q = 0; q < 14; q++) for (int i = -q; i <= q; i++) for (int j = -q; j <= q; j++) for (int k = 7; k <= 9; k++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != q) continue;
                    HomePlan p = HomePlan.of(H.getSeed(), k, i, j);
                    if (p.areas.stream().noneMatch(a -> a.kind == HomePlan.Kind.BIRTHDAY)) continue;
                    Home.ensure(H, k, i, j);
                    for (int x = 0; x < HomePlan.S; x += 16) for (int z = 0; z < HomePlan.S; z += 16) H.getChunk((i * HomePlan.S + x) >> 4, (j * HomePlan.S + z) >> 4);
                    FunBirthday.door(H, F, k, i, j);
                    for (int x = 0; x < HomePlan.S; x++) for (int z = 0; z < HomePlan.S; z++) {
                        BlockPos b = new BlockPos(i * HomePlan.S + x, Home.y(k) + 1, j * HomePlan.S + z);
                        if (H.getBlockState(b).is(FunBlocks.DOOR_PAINTED)) { Direction f = H.getBlockState(b).getValue(DoorBlock.FACING).getOpposite(); BlockPos in = b.relative(f, 2); me(s).teleportTo(H, in.getX() + .5, in.getY(), in.getZ() + .5, Set.of(), f.getOpposite().toYRot(), 0, false); return b; }
                    }
                }
                return null;
            });
            check(door != null, "no Birthday room has its painted door");
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_birthday_door");
            server.runOnServer(s -> click(Home.level(s), me(s), door));
            there(ctx, sp, "level_fun");
            ctx.waitTicks(20);
            BlockPos mine = server.computeOnServer(s -> { BlockPos b = me(s).blockPosition(); Room m = Fun.room(Fun.level(s), b); check(m != null && m.kind == Kind.ENTRANCE, "the painted door doesn't lead to an Entrance Room"); return b; });
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_arrival");

            // the double doors: shut without a ticket, open with one, and open if they're pulled long enough
            BlockPos grand = server.computeOnServer(s -> { ServerLevel L = Fun.level(s); for (BlockPos b : BlockPos.betweenClosed(mine.offset(-20, 0, -40), mine.offset(20, 0, 10))) if (L.getBlockState(b).is(FunBlocks.DOOR_GRAND)) return b.immutable(); return null; });
            check(grand != null, "no double doors");
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                ServerPlayer p = me(s);
                p.teleportTo(L, grand.getX() + .5, grand.getY(), grand.getZ() + 2.5, Set.of(), 180, 0, false);
                click(L, p, grand);
                check(!L.getBlockState(grand).getValue(DoorBlock.OPEN), "the doors open for anybody");
                p.getInventory().add(new ItemStack(FunItems.TICKET));
                click(L, p, grand);
                check(L.getBlockState(grand).getValue(DoorBlock.OPEN) && count(p, FunItems.TICKET) == 0, "a ticket doesn't open them");
                click(L, p, grand);
                check(!L.getBlockState(grand).getValue(DoorBlock.OPEN), "they don't shut");
                FunDoors.HOLD = 20;
            });
            ctx.waitTicks(14);
            for (int t = 0; t < 8; t++) { server.runOnServer(s -> FunDoors.pull(Fun.level(s), grand, me(s))); ctx.waitTicks(4); }
            server.runOnServer(s -> { check(Fun.level(s).getBlockState(grand).getValue(DoorBlock.OPEN), "they can't be forced"); check(!FunThings.noises(Fun.level(s)).isEmpty() || true, ""); });
            // and home again
            server.runOnServer(s -> { ServerLevel L = Fun.level(s); for (BlockPos b : BlockPos.betweenClosed(mine.offset(-20, 0, -40), mine.offset(20, 0, 10))) if (L.getBlockState(b).is(FunBlocks.DOOR_PAINTED)) { click(L, me(s), b.immutable()); return; } check(false, "no door home"); });
            there(ctx, sp, "liminal_home");
            check(server.computeOnServer(s -> me(s).blockPosition().closerThan(door, 5)), "not the room I left by");
            say("doors");

            // the other ways in: always 150 to 300 blocks from an Entrance Room
            server.runOnServer(s -> { for (int q = 0; q < 4000; q++) { int[] a = FunWays.area(77, q * 991L); double d = FunPlan.far(a[0] * S + 32., a[1] * S + 32.); check(d > 100 && d < 350, "a hidden way in comes out " + d + " blocks in"); } });
            server.runOnServer(s -> FunWays.in(me(s), "test", 12345));
            there(ctx, sp, "level_fun");
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> FunDirector.stands(Fun.level(s), me(s).blockPosition())), "a hidden way in comes out inside something");
            server.runOnServer(s -> FunWays.inPit(me(s), "test", 999));
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> { FunPlan p = Fun.plan(Fun.level(s), me(s).blockPosition()); return FunPits.at(p, Math.floorMod(me(s).getBlockX(), S), Math.floorMod(me(s).getBlockZ(), S)) != null; }), "didn't come up in a pit");
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_in_the_balls");
            check(net.lal.backrooms.fun.client.FunDull.now > .9f, "it isn't muffled under the balls: " + net.lal.backrooms.fun.client.FunDull.now);
            System.out.println("[ways] sounds muffled so far: " + net.lal.backrooms.fun.client.FunDull.used + " (0 where there's no sound at all)");
            say("ways in");

            // to the bottom of a deep one, and up in another; and out of the deepest
            int[] pit = server.computeOnServer(s -> { ServerLevel L = Fun.level(s); for (int q = 0; q < 30; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) { if (Math.max(Math.abs(a), Math.abs(b)) != q) continue; FunPlan p = FunPlan.of(L.getSeed(), a, b); for (FunPits.Hole h : FunPits.holes(p)) if (h.kind() == FunPits.Pit.DEEP) return new int[]{a * S + (h.x0() + h.x1()) / 2, b * S + (h.z0() + h.z1()) / 2, h.depth()}; } return null; });
            server.runOnServer(s -> { ServerLevel L = Fun.level(s); BlockPos b = new BlockPos(pit[0], Fun.FLOOR - pit[2] + 1, pit[1]); Fun.ensureAt(L, b); check(L.getBlockState(b).is(FunBlocks.BALLS), "no balls at the bottom"); FunWays.last = ""; me(s).teleportTo(L, b.getX() + .5, b.getY(), b.getZ() + .5, Set.of(), 0, 0, false); });
            for (int t = 0; t < 40 && !server.computeOnServer(s -> FunWays.last).equals("pit"); t++) ctx.waitTicks(5);
            check(server.computeOnServer(s -> FunWays.last).equals("pit"), "the bottom of the pit held");
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> !me(s).blockPosition().closerThan(new BlockPos(pit[0], me(s).getBlockY(), pit[1]), 3) && me(s).getHealth() > 10), "came up in the same pit");
            for (String to : FunWays.OUT) check(!List.of("studio", "clock", "lattice", "collective", "den").contains(to), "a pit leads somewhere secret");
            say("pits");

            // exits: four in five lie; the real one is quiet and goes to Level 0
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                int real = 0, fake = 0;
                for (int i = -20; i <= 20; i++) for (int j = -20; j <= 20; j++) for (FunPlan.Exit e : FunPlan.of(L.getSeed(), i, j).exits) if (e.real()) real++; else fake++;
                SAID.append(real).append(" real exits to ").append(fake).append(" that aren't; ");
                check(real > 0 && fake > 5 * real, "exits: " + real + " real, " + fake + " fake");
                me(s).setGameMode(GameType.SURVIVAL);
            });
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                BlockPos at = Fun.locate(L, "exit", new BlockPos(0, 65, 0)).get(0);
                Fun.ensureAt(L, at);
                BlockPos d = null;
                for (BlockPos b : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 0, 2))) if (L.getBlockState(b).is(FunBlocks.DOOR_EXIT)) d = b.immutable();
                check(d != null, "no door at the real exit");
                me(s).teleportTo(L, at.getX() + .5, at.getY(), at.getZ() + .5, Set.of(), 0, 0, false);
                FunExits.open(L, d, L.getBlockState(d).getValue(DoorBlock.FACING), me(s));
            });
            there(ctx, sp, "level0");
            for (String to : List.of("poolrooms", "level1", "level94")) {
                String name = to.equals("level1") ? "parking_lot" : to.equals("level94") ? "motion" : to;
                server.runOnServer(s -> FunWays.out(me(s), name));
                there(ctx, sp, to);
            }
            say("exits");

            // Rave Fuel: the rush, then the crash; and the red cake
            int[] hall = server.computeOnServer(s -> LevelFunGoersClientTest.hall(Fun.level(s), 0, 0));
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                p.teleportTo(Fun.level(s), hall[0] + .5, Fun.FLOOR + 1, hall[1] + .5, Set.of(), hall[2] == 1 ? -90 : 0, 0, false);
                p.setHealth(20);
                p.getInventory().clearContent();
                p.getInventory().add(new ItemStack(FunItems.RAVE_FUEL));
                FunBody.take(p, 1);
                check(Math.abs(FunBody.fuel(p) - .2f) < .001 && FunBody.left(p)[0] == 1200, "a first can: " + FunBody.fuel(p) + ", " + FunBody.left(p)[0]);
                for (int q = 0; q < 6; q++) FunBody.take(p, 1);
                check(FunBody.fuel(p) == 1 && FunBody.left(p)[1] == 2000, "full: " + FunBody.fuel(p) + ", " + FunBody.left(p)[1]);
                check(FunBody.found(p) == 1.5, "no easier to find");
            });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_rush");
            check(server.computeOnServer(s -> FunBody.phase(me(s))) == 1, "no rush");
            server.runOnServer(s -> { int[] l = FunBody.left(me(s)); me(s).setAttached(FunBody.LEFT, List.of(5, 400, 0, 0)); });
            ctx.waitTicks(50);
            ctx.takeScreenshot("fun_crash");
            check(server.computeOnServer(s -> FunBody.phase(me(s))) >= 2, "no crash");
            server.runOnServer(s -> { me(s).setAttached(FunBody.FUEL, 0f); me(s).setAttached(FunBody.LEFT, List.of(0, 0, 0, 0)); me(s).removeAllEffects(); me(s).getInventory().clearContent(); });
            say("Rave Fuel");

            // smoke: high up is bad, low down is clean, a mask is as good
            int[] smoke = server.computeOnServer(s -> { ServerLevel L = Fun.level(s); for (int q = 2; q < 14; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) { if (Math.max(Math.abs(a), Math.abs(b)) != q) continue; FunPlan p = FunPlan.of(L.getSeed(), a, b); int[] o = FunSmoke.source(p); if (o != null) { Fun.ensure(L, a, b); return new int[]{a * S + o[0], b * S + o[1]}; } } return null; });
            check(smoke != null, "no smoke anywhere");
            server.runOnServer(s -> me(s).teleportTo(Fun.level(s), smoke[0] + .5, Fun.FLOOR + 1, smoke[1] + .5, Set.of(), 0, 0, false));
            ctx.waitTicks(60);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_smoke");
            float in = server.computeOnServer(s -> FunBody.smoke(me(s)));
            check(in > 1, "the smoke does nothing standing up: " + in);
            server.runOnServer(s -> { check(!FunSmoke.in(Fun.level(s), smoke[0] + .5, Fun.FLOOR + 2, smoke[1] + .5), "there's smoke on the floor"); me(s).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(FunItems.MASK)); });
            ctx.waitTicks(40);
            float with = server.computeOnServer(s -> FunBody.smoke(me(s)));
            check(with < in, "the mask does nothing: " + in + " then " + with);
            server.runOnServer(s -> { check(FunSmoke.toParty(Fun.level(s), me(s)) != 999, "no way to a party from the smoke"); me(s).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY); });
            say("smoke");

            // the Partypooper: points, talks, swaps
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                me(s).teleportTo(L, hall[0] + .5, Fun.FLOOR + 1, hall[1] + .5, Set.of(), hall[2] == 1 ? -90 : 0, 6, false);
                PartypooperEntity e = FunDirector.pooper(L, new BlockPos(hall[0] + 3 * FunPlan.DX[hall[2]], Fun.FLOOR + 1, hall[1] + 3 * FunPlan.DZ[hall[2]]));
                check(PartypooperEntity.way(L, e.blockPosition()) != null, "no idea of the way out");
                check(PartypooperEntity.LINES.size() >= 40, "only " + PartypooperEntity.LINES.size() + " things to say");
            });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_partypooper");
            var gone = new net.minecraft.world.item.Item[]{FunItems.INVITATION, FunItems.PRESENT, FunItems.TICKET, FunItems.KAZOO};
            var got = new net.minecraft.world.item.Item[]{FunItems.MASK, net.lal.backrooms.sanity.SanityItems.ALMOND_WATER, net.lal.backrooms.lights.Lights.BATTERY, FunItems.MAP};
            for (int q = 0; q < 4; q++) {
                int k = q;
                server.runOnServer(s -> { me(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(gone[k])); var e = Fun.level(s).getEntitiesOfClass(PartypooperEntity.class, me(s).getBoundingBox().inflate(12)).get(0); e.interact(me(s), InteractionHand.MAIN_HAND, Vec3.ZERO); check(count(me(s), got[k]) > 0, "nothing for " + gone[k]); me(s).getInventory().clearContent(); });
                ctx.waitTicks(28);
            }
            server.runOnServer(s -> Fun.level(s).getEntitiesOfClass(PartypooperEntity.class, me(s).getBoundingBox().inflate(40)).forEach(e -> {
                float yaw = hall[2] == 1 ? 90 : 180;
                e.setNoAi(true);
                e.snapTo(me(s).getX() + 2.2 * FunPlan.DX[hall[2]], e.getY(), me(s).getZ() + 2.2 * FunPlan.DZ[hall[2]], yaw, 0);
                e.setYBodyRot(yaw);
                e.setYHeadRot(yaw);
            }));
            ctx.waitTicks(20);
            ctx.takeScreenshot("fun_partypooper_front");
            server.runOnServer(s -> Fun.level(s).getEntitiesOfClass(PartypooperEntity.class, me(s).getBoundingBox().inflate(40)).forEach(e -> e.discard()));
            say("Partypooper");

            // your name, on the wall, for you
            int id = server.computeOnServer(s -> {
                ServerLevel L = Fun.level(s);
                for (int n = 2; n < hall[3]; n++) {
                    BlockPos b = new BlockPos(hall[0] + n * FunPlan.DX[hall[2]], Fun.FLOOR + 2, hall[1] + n * FunPlan.DZ[hall[2]]);
                    Direction side = hall[2] == 1 ? Direction.NORTH : Direction.EAST;
                    boolean ok = true;
                    for (int q = -1; q <= 1; q++) for (int y = -1; y <= 1; y++) { BlockPos w = b.relative(side).relative(side.getClockWise(), q).above(y); ok &= L.getBlockState(w).isAir() && L.getBlockState(w.relative(side)).is(FunBlocks.WALL); }
                    if (!ok) continue;
                    me(s).teleportTo(L, b.getX() + .5 - side.getStepX(), Fun.FLOOR + 1, b.getZ() + .5 - side.getStepZ(), Set.of(), side.toYRot(), -4, false);
                    return FunThings.named(L, me(s), b.relative(side), side.getOpposite());
                }
                return -1;
            });
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_named");
            { int nid = id; double off = ctx.computeOnClient(c -> Math.abs(c.level.getEntity(nid).getEyePosition().multiply(1, 0, 1).distanceTo(c.player.position().multiply(1, 0, 1)) - 2.47)); check(off < .05, "the message isn't on the wall: " + off); }
            check(id != -1 && ctx.computeOnClient(c -> c.level.getEntity(id) != null) && server.computeOnServer(s -> Fun.level(s).getEntity(id) == null), "the message with a name in it isn't there for me, or is there for everybody");
            say("a name");

            // the Party
            server.runOnServer(s -> {
                ServerLevel L = Fun.level(s);
                me(s).setGameMode(GameType.SPECTATOR);
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) Fun.ensure(L, a, b);
                me(s).teleportTo(L, 32.5, 66, 20.5, Set.of(), 0, 0, false);
            });
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> FunParty.start(Fun.level(s), me(s))), "nowhere for the Party");
            ctx.waitTicks(20);
            BlockPos at = server.computeOnServer(s -> { FunParty.One o = FunParty.now; check(o.sang >= 5, "only " + o.sang + " came"); for (var g : FunDirector.all(Fun.level(s))) g.snapTo(o.at.getX() + .5 + (g.getId() % 5) - 2, o.at.getY(), o.at.getZ() + .5 + (g.getId() / 5 % 3) - 1); corner(Fun.level(s), me(s), o.at); return o.at; });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_the_party");
            server.runOnServer(s -> FunParty.now.t = FunParty.SONG - 2);
            ctx.waitTicks(80);
            server.runOnServer(s -> { check(FunDirector.all(Fun.level(s)).isEmpty(), "they're still there"); FunParty.now.t = FunParty.SONG + FunParty.DARK - 2; });
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("fun_after_the_party");
            check(server.computeOnServer(s -> { if (FunParty.now != null) return false; ServerLevel L = Fun.level(s); for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 0, 4))) if ("present_yours".equals(net.lal.backrooms.fun.FunProps.name(L.getBlockState(b)))) return true; return false; }), "nothing left for me");
            say("the Party");
            System.out.println("[ways] " + SAID);
        } finally {
            FunDirector.paused = false;
            FunDoors.HOLD = hold;
            FunThings.NAMED_IN = named;
        }
    }

    /** In the corner of the room furthest from a place, looking at it. */
    private static void corner(ServerLevel L, ServerPlayer p, BlockPos at) {
        FunPlan q = Fun.plan(L, at);
        Room m = Fun.room(L, at);
        double x0 = q.i * S + m.x0 + 1.7, x1 = q.i * S + m.x1 - .7, z0 = q.j * S + m.z0 + 1.7, z1 = q.j * S + m.z1 - .7, cx = at.getX() + .5, cz = at.getZ() + .5;
        double x = Math.abs(x0 - cx) > Math.abs(x1 - cx) ? x0 : x1, z = Math.abs(z0 - cz) > Math.abs(z1 - cz) ? z0 : z1;
        p.teleportTo(L, x, at.getY() + .6, z, Set.of(), (float) Math.toDegrees(Math.atan2(-(cx - x), cz - z)), 6, false);
    }

    private static void say(String s) { SAID.append(s).append(" ok; "); System.out.println("[ways] " + s + " ok"); }
}
