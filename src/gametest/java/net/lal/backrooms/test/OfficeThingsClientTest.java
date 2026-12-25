package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.LightSwitchBlock;
import net.lal.backrooms.Locator;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.offices.OfficeBlocks;
import net.lal.backrooms.offices.OfficeConfig;
import net.lal.backrooms.offices.OfficeProps;
import net.lal.backrooms.offices.OfficeThings;
import net.lal.backrooms.offices.Offices;
import net.lal.backrooms.offices.client.OfficeAmbience;
import net.lal.backrooms.sanity.SanityItems;
import net.lal.backrooms.stilllife.StillLifeDirector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What there is to use on the Office Floors, who can turn up there, how they sound, and where locate says things are. */
public class OfficeThingsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static void put(ServerLevel L, String n, BlockPos at) {
        var parts = OfficeProps.spec(n).parts();
        for (int k = 0; k < parts.size(); k++) L.setBlock(at.offset(net.lal.backrooms.studio.StudioProps.offset(parts.get(k), Direction.NORTH)), OfficeProps.state(n, Direction.NORTH, k), Block.UPDATE_CLIENTS);
    }

    /** Uses a block, at so many sixteenths along it and up it. */
    private static void use(ServerLevel L, ServerPlayer p, BlockPos at, double x, double y) {
        L.getBlockState(at).useWithoutItem(L, p, new BlockHitResult(new Vec3(at.getX() + x / 16, at.getY() + y / 16, at.getZ() + .1), Direction.NORTH, at, false));
    }

    private static int count(ServerPlayer p, net.minecraft.world.item.Item i) { return p.getInventory().countItem(i); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            OfficeConfig c = OfficeConfig.get();
            c.phoneMinutes = c.printerMinutes = c.farSoundMinutes = 0;
            net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
            net.lal.backrooms.sanity.Sanity.paused = true;
            server.runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); Offices.enter(me(s), 0); });
            ctx.waitTicks(60);
            sp.getConnection().waitForChunksRender();
            // a bare patch of the corridor to put things in
            BlockPos o = server.computeOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                check(p.level() == L && Offices.in(L, p.getY()), "not on the Office Floors: " + p.position());
                return p.blockPosition();
            });
            BlockPos at = o.offset(2, 0, 0);
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                Offices.Data d = Offices.Data.get(L);
                // the cooler: a few drinks, then empty
                put(L, "cooler", at);
                Thirst.add(p, -60);
                double was = Thirst.get(p);
                for (int k = 0; k < c.coolerDrinks; k++) { check(OfficeProps.name(L.getBlockState(at)).equals("cooler"), "empty after " + k); use(L, p, at, 8, 8); }
                check(Thirst.get(p) > was + c.coolerThirst * c.coolerDrinks - 2, "thirst: " + was + " to " + Thirst.get(p));
                check(OfficeProps.name(L.getBlockState(at)).equals("cooler_empty"), "still full");
                was = Thirst.get(p);
                use(L, p, at, 8, 8);
                check(Thirst.get(p) <= was, "drank from an empty one");
                // the machine: once
                put(L, "vending_on", at);
                use(L, p, at, 8, 8);
                use(L, p, at, 8, 8);
                check(count(p, SanityItems.CRACKERS) == 1, "crackers: " + count(p, SanityItems.CRACKERS));
                // drawers: some have a paper, once each
                c.papers = 1;
                put(L, "files_a", at);
                p.getInventory().clearContent();
                use(L, p, at, 8, 8);
                use(L, p, at, 8, 8);
                int papers = count(p, net.lal.backrooms.rdd.Rdd.document(0).getItem());
                check(papers == 1, "papers in a drawer: " + papers);
                System.out.println("[officethings] the paper: " + p.getInventory().getItem(0).getHoverName().getString());
                // a phone, rung and picked up
                put(L, "desk_crt_blue", at);
                OfficeThings.rung = 0;
            });
            BlockPos rang = server.computeOnServer(s -> {
                ServerPlayer p = me(s);
                p.teleportTo(Level0Dimension.level(s), at.getX() - 9.5, at.getY(), at.getZ() + .5, Set.of(), -90, 0, false);
                BlockPos q = null;
                for (int k = 0; k < 60 && !at.equals(q); k++) { OfficeThings.clear(); q = OfficeThings.ring(Level0Dimension.level(s), p); }
                return q;
            });
            check(at.equals(rang), "the phone didn't ring: " + rang);
            ctx.waitTicks(100);
            check(OfficeThings.rung >= 1 && OfficeThings.ringing(at), "rings: " + OfficeThings.rung);
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                for (int k = 0; k < 3; k++) { OfficeThings.line = k; use(L, p, at, 24, 13); }
                OfficeThings.line = -1;
                check(!OfficeThings.ringing(at), "still ringing");
                // the copier: a page comes out
                p.teleportTo(L, at.getX() - 1.5, at.getY(), at.getZ() + 2.5, Set.of(), 0, 0, false);
                OfficeThings.printed = 0;
                put(L, "copier", at);
                use(L, p, at, 8, 8);
            });
            ctx.waitTicks(110);
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                int lying = L.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(4)).size() + count(p, net.lal.backrooms.rdd.Rdd.document(0).getItem()) - 1;
                check(OfficeThings.printed == 1 && lying == 1, "pages: " + OfficeThings.printed + ", there: " + lying);
                // a computer that still works
                c.workingComputer = 1;
                put(L, "desk_crt_login", at);
                use(L, p, at, 8, 14);
            });
            ctx.waitTicks(20);
            String screen = ctx.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName());
            check(screen.equals("DesktopScreen"), "the screen is " + screen);
            ctx.takeScreenshot("things_desktop");
            ctx.waitTicks(60);
            ctx.runOnClient(mc -> mc.gui.setScreen(null));
            ctx.waitTicks(5);
            // the document, a little longer every time somebody has been gone
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                put(L, "desk_left_on", at);
                p.teleportTo(L, at.getX() + 1, at.getY(), at.getZ() - 1.4, Set.of(), 0, 32, false);
            });
            ctx.waitTicks(50);
            ctx.takeScreenshot("things_document_1");
            server.runOnServer(s -> me(s).teleportTo(Level0Dimension.level(s), at.getX() - 12, at.getY(), at.getZ() + .5, Set.of(), 0, 0, false));
            ctx.waitTicks(260);
            check("desk_left_on_2".equals(server.computeOnServer(s -> OfficeProps.name(Level0Dimension.level(s).getBlockState(at)))), "the document hasn't grown");
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                for (int k = 0; k < 8; k++) OfficeThings.longer(L, at);
                check("desk_left_on_6".equals(OfficeProps.name(L.getBlockState(at))), "how it ends: " + OfficeProps.name(L.getBlockState(at)));
                p.teleportTo(L, at.getX() + 1, at.getY(), at.getZ() - 1.4, Set.of(), 0, 32, false);
            });
            ctx.waitTicks(30);
            ctx.takeScreenshot("things_document_6");
            // the switches there are, and what one does: this floor's lights near it and not the next floor's
            String lights = server.computeOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                int S = net.lal.backrooms.offices.OfficePlan.S, i = Math.floorDiv(o.getX(), S), j = Math.floorDiv(o.getZ(), S), n = 0;
                Offices.ensure(L, 1, i, j);
                BlockPos sw = null;
                int best = 0;
                for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
                    BlockPos q = new BlockPos(i * S + x, Offices.y(0) + 2, j * S + z);
                    if (!L.getBlockState(q).is(BackroomsMod.LIGHT_SWITCH)) continue;
                    n++;
                    int k = lit(L, q, 0);
                    if (k > best) { best = k; sw = q; }
                }
                check(n > 0 && sw != null, "switches: " + n + ", by lights: " + best);
                int over = lit(L, sw, 7), done = LightSwitchBlock.switchRoom(L, sw, false);
                check(done >= best && lit(L, sw, 0) == 0 && lit(L, sw, 7) == over, "switched " + done + " of " + best + "; over it " + over + " and then " + lit(L, sw, 7));
                LightSwitchBlock.switchRoom(L, sw, true);
                return n + " switches; one turns off " + done;
            });
            System.out.println("[officethings] " + lights);
            // who comes here
            String who = server.computeOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Level0Dimension.level(s);
                check(net.lal.backrooms.momo.spawn.MomoSpawner.inBackrooms(L, p), "Momo doesn't know the place");
                int S = net.lal.backrooms.offices.OfficePlan.S, i = Math.floorDiv(o.getX(), S), j = Math.floorDiv(o.getZ(), S), spots = 0, desks = 0;
                for (int k = 0; k < 12; k++) {
                    var q = StillLifeDirector.officeSpot(L, 0, i, j, p.getRandom());
                    if (q == null) continue;
                    spots++;
                    if (q.stance() >= 0) desks++;
                    check(Offices.floorAt(q.at().y) == 0, "a spot off the floor: " + q.at());
                }
                check(spots > 6, "spots for a Still Life: " + spots);
                int secs = 0;
                for (int a = 0; a < 100; a++) for (int b = 0; b < 100; b++) if (StillLifeDirector.officeSection(L.getSeed(), 2, a, b)) secs++;
                check(secs > 170 && secs < 340, "sections with one, of 10000: " + secs);
                double cl = net.lal.backrooms.lodger.LodgerEntity.ceilingAt(L, p.getX(), p.getZ(), p.getEyeY());
                int tiles = 0;
                for (int k = 0; k < 40 && tiles == 0; k++) { var e = net.lal.backrooms.lodger.Lodger.summon(L, p); if (e != null) { tiles++; check(Math.abs(e.getY() + e.getBbHeight() - Offices.y(0) - 4) < 1.2, "the Lodger is at " + e.getY()); e.discard(); } }
                check(tiles > 0, "no ceiling for the Lodger; over the player " + cl);
                return spots + " spots, " + desks + " at a desk, a drawer or the like; " + secs + " of 10000 sections";
            });
            System.out.println("[officethings] " + who);
            // how it sounds: tubes, then none
            ctx.waitTicks(60);
            String sound = ctx.computeOnClient(mc -> OfficeAmbience.on());
            check(sound.contains("hum") && !sound.contains("dark"), "with the lights on: " + sound);
            server.runOnServer(s -> LightSwitchBlock.switchRoom(Level0Dimension.level(s), me(s).blockPosition(), false));
            server.runOnServer(s -> { ServerLevel L = Level0Dimension.level(s); for (BlockPos q : BlockPos.betweenClosed(me(s).blockPosition().offset(-9, 0, -9), me(s).blockPosition().offset(9, 5, 9))) LightPanelBlock.setSwitched(L, q.immutable(), false); });
            ctx.waitTicks(60);
            String off = ctx.computeOnClient(mc -> OfficeAmbience.on());
            check(!off.contains("hum") && off.contains("dark"), "with the lights off: " + off);
            // where things are
            StringBuilder found = new StringBuilder();
            for (String thing : Offices.THINGS) {
                String line = server.computeOnServer(s -> {
                    long t = System.nanoTime();
                    var l = Locator.findThing(s, "offices", thing, BackroomsDims.LEVEL0, me(s).blockPosition());
                    long ms = (System.nanoTime() - t) / 1_000_000;
                    check(ms < 2500, thing + " took " + ms + " ms");
                    if (!l.isEmpty()) check(Offices.in(Level0Dimension.level(s), l.get(0).pos().getY()) || thing.endsWith("_up") || thing.equals("lift"), thing + " is at " + l.get(0).pos());
                    return thing + (l.isEmpty() ? " none" : " " + (int) Math.sqrt(l.get(0).pos().distSqr(me(s).blockPosition()))) + " (" + ms + " ms); ";
                });
                found.append(line);
            }
            System.out.println("[officethings] located, blocks away: " + found);
            for (String must : new String[]{"core", "the_department", "open_plan"}) check(!found.toString().contains(must + " none"), "not found: " + must);
            server.runCommand("execute as @p at @s run backrooms go offices 3");
            Trip.arrive(ctx, server);
            check(server.computeOnServer(s -> Offices.floorAt(me(s).getY())) == 2, "go offices 3");
        }
    }

    private static int lit(ServerLevel L, BlockPos q, int up) {
        int n = 0;
        for (BlockPos b : BlockPos.betweenClosed(q.offset(-LightSwitchBlock.RADIUS, up, -LightSwitchBlock.RADIUS), q.offset(LightSwitchBlock.RADIUS, up + 4, LightSwitchBlock.RADIUS))) {
            BlockState s = L.getBlockState(b);
            if ((s.is(OfficeBlocks.TROFFER) || s.is(OfficeBlocks.TROFFER_FLICKER)) && s.getValue(LightPanelBlock.LIT)) n++;
        }
        return n;
    }
}
