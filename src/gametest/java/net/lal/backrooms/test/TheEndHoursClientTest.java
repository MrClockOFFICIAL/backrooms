package net.lal.backrooms.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.shop.EndBlocks;
import net.lal.backrooms.shop.EndProps;
import net.lal.backrooms.shop.EndShop;
import net.lal.backrooms.shop.EndShop.Shop;
import net.lal.backrooms.shop.EndShops;
import net.lal.backrooms.shop.client.EndClient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The End Is Near, as time goes by: each player's own sign, the letter on the floor, closing time row by row, the stockroom and what's in it (once), opening again, and what you hear. */
public class TheEndHoursClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        TheEndClientTest.quiet();
        signs();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"time set 6000", "difficulty peaceful", "gamemode creative @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("execute as @p at @p run backrooms go level0 the_end_is_near");
            boolean there = false;
            for (int i = 0; i < 300 && !there; i++) { ctx.waitTicks(20); there = server.computeOnServer(q -> rec(q) != null); }
            check(there, "go didn't get there");
            Shop s = server.computeOnServer(q -> rec(q).shop(level(q)));
            int y0 = server.computeOnServer(q -> rec(q).y0());
            UUID me = server.computeOnServer(q -> player(q).getUUID());
            ctx.waitTicks(60);
            // 1. the clock runs while somebody's in, and only then
            int a = server.computeOnServer(q -> rec(q).left());
            ctx.waitTicks(40);
            int b = server.computeOnServer(q -> rec(q).left()), seen = ctx.computeOnClient(mc -> EndClient.left(EndShop.screen(s, y0)));
            check(b < a && b > a - 120, "the countdown went from " + a + " to " + b);
            check(Math.abs(seen - b) < 60, "the screen says " + seen + ", the shop " + b);
            String on = ctx.computeOnClient(mc -> EndClient.on());
            check(on.contains("room") && on.contains("air") && on.contains("hum") && !on.contains("sign"), "heard while open: " + on);
            check(server.computeOnServer(q -> EndShops.lit(level(q), player(q).blockPosition())), "Momo could come in while the lights are on");
            // 2. the sign, theirs alone; and the letter on the floor, for them, once
            UUID other = new UUID(1, 2);
            String mine = "";
            for (int i = 0; i < 200 && !mine.contains(" -"); i++) mine = server.computeOnServer(q -> EndShops.turn(rec(q), "Tester", me, RandomSource.create(q.overworld().getRandom().nextLong()), false));
            check(mine.contains(" -"), "no letter ever fell");
            int k = Integer.parseInt(mine.substring(mine.lastIndexOf(" -") + 2));
            String theirs = server.computeOnServer(q -> EndShops.reads(rec(q), other));
            check(theirs.equals(EndShops.SIGN), "somebody else reads " + theirs);
            for (int i = 0; i < 100 && !ctx.computeOnClient(mc -> EndClient.state(EndShop.sign(s, y0)) != null && EndClient.state(EndShop.sign(s, y0)).fallen() == k); i++) ctx.waitTick();
            BlockPos on2 = EndShops.under(s, y0, EndShops.SIGN, k);
            TheEndClientTest.view(ctx, sp, server, s, y0, 61, 16, 0, -8, "end_sign_fallen");
            stand(ctx, server, on2.above());
            int had = letters(server);
            use(server, on2, Direction.UP);
            check(letters(server) == had + 1, "the letter wasn't picked up");
            use(server, on2, Direction.UP);
            check(letters(server) == had + 1, "it was picked up twice");
            // 3. what works: the till, the phone
            BlockPos phone = EndShop.screen(s, y0).relative(s.right());
            stand(ctx, server, s.at(y0, EndShop.DESK_U + 1, 1, EndShop.DESK_V - 2));
            use(server, phone, Direction.UP);
            check("phone_off".equals(server.computeOnServer(q -> EndProps.name(level(q).getBlockState(phone)))), "the phone didn't come off its hook");
            ctx.waitTicks(30);
            check(ctx.computeOnClient(mc -> EndClient.on()).contains("hold"), "no hold music");
            use(server, phone, Direction.UP);
            // 4. the stockroom's door is locked from this side
            BlockPos door = s.at(y0, EndShop.DOOR_U, 1, EndShop.BACK);
            stand(ctx, server, s.at(y0, EndShop.DOOR_U, 1, EndShop.BACK - 2));
            use(server, door, s.look().getOpposite());
            check("door".equals(name(server, door)), "the staff door opened while the shop's open");
            stand(ctx, server, s.at(y0, EndShop.DOOR_U, 1, EndShop.BACK + 2));
            use(server, door, s.look());
            check("door_open".equals(name(server, door)), "it doesn't open from inside the stockroom");
            use(server, door, s.look());
            // 5. closing time
            stand(ctx, server, s.at(y0, 20, 1, 30));
            int rows = server.computeOnServer(q -> EndShop.rows(level(q), s, y0).size());
            server.runOnServer(q -> EndShops.left(level(q), rec(q), 10));
            ctx.waitTicks(90);
            check(ctx.computeOnClient(mc -> EndClient.lastSaid) == EndShops.LAST, "the last announcement wasn't made: " + ctx.computeOnClient(mc -> EndClient.lastSaid));
            boolean order = true, half = false;
            for (int i = 0; i < 80 && server.computeOnServer(q -> rec(q).phase()) != EndShops.CLOSED; i++) {
                String lit = server.computeOnServer(q -> lit(level(q), s, y0));
                order &= !lit.contains("10");                                                         // (a lit row in front of a dark one)
                if (!half && lit.lastIndexOf('0') >= lit.length() / 2) { half = true; TheEndClientTest.view(ctx, sp, server, s, y0, 20, 8, 0, -4, "end_closing"); }
                ctx.waitTicks(10);
            }
            check(order, "the lights didn't go front to back");
            check(server.computeOnServer(q -> rec(q).phase()) == EndShops.CLOSED, "it never closed");
            String dark = server.computeOnServer(q -> lit(level(q), s, y0));
            check(dark.length() == rows && !dark.contains("1"), "lights still on: " + dark);
            check("door_open".equals(name(server, door)), "the stockroom's still shut");
            check(!server.computeOnServer(q -> EndShops.lit(level(q), player(q).blockPosition())), "Momo still stays out once it is closed");
            TheEndClientTest.view(ctx, sp, server, s, y0, 18, 28, 0, -10, "end_closed");
            on = ctx.computeOnClient(mc -> EndClient.on());
            check(on.contains("sign") && !on.contains("air") && !on.contains("hum") && !on.contains("music"), "heard once closed: " + on);
            // 6. the stockroom: each thing once
            BlockPos book = find(server, s, y0, "rack_last"), board = find(server, s, y0, "noticeboard"), desk = find(server, s, y0, "desk_manager"), sw = find(server, s, y0, "switch");
            check(book != null && board != null && desk != null && sw != null, "the stockroom's missing something: " + book + board + desk + sw);
            stand(ctx, server, s.at(y0, 30, 1, 59));
            TheEndClientTest.view(ctx, sp, server, s, y0, 27, 59, -60, 5, "end_stockroom");
            int[] n = {papers(server), tapes(server)};
            use(server, book, s.look());
            check(papers(server) == n[0] + 1 && "rack".equals(name(server, book)), "The Last Book");
            use(server, book, s.look());
            use(server, board, s.look());
            use(server, board, s.look());
            check(papers(server) == n[0] + 2, "the noticeboard's note: " + (papers(server) - n[0]));
            for (int i = 0; i < 4; i++) use(server, desk, s.look().getOpposite());
            check(papers(server) == n[0] + 4 && tapes(server) == n[1] + 1, "the manager's desk: " + (papers(server) - n[0]) + " papers, " + (tapes(server) - n[1]) + " tapes");
            int l0 = stockLit(server, s, y0);
            use(server, sw, s.look());
            int l1 = stockLit(server, s, y0);
            check(l0 != l1, "the light switch does nothing");
            use(server, sw, s.look());
            // 7. nobody there for five minutes: open again, but what was taken stays taken
            stand(ctx, server, s.at(y0, 25, 1, -8));
            ctx.waitTicks(5);
            server.runOnServer(q -> EndShops.empty(EndShops.Data.get(level(q)).at(s.tx(), s.tz()), 6000));
            ctx.waitTicks(10);
            check(server.computeOnServer(q -> { var r = EndShops.Data.get(level(q)).at(s.tx(), s.tz()); return r.phase() == EndShops.OPEN && r.left() > 11000 && r.took(EndShops.BOOK) && r.took(EndShops.TAPE); }), "it didn't open again");
            check(!server.computeOnServer(q -> lit(level(q), s, y0)).contains("0") && "door".equals(name(server, door)) && "rack".equals(name(server, book)), "it isn't as it was");
            System.out.println("[end] hours ok");
        }
    }

    /** What the sign comes to say, over a great many changes. */
    private static void signs() {
        RandomSource r = RandomSource.create(7);
        Set<String> all = new HashSet<>();
        var rec = new java.util.concurrent.atomic.AtomicInteger();
        for (String w : List.of(EndShops.SIGN, "THE END IS HERE", "THE END IS NEAR YOU", "THE END WAS NEAR", "THE END IS MRCLOCK_01")) {
            double last = -99;
            for (int k = 0; k < w.length(); k++) { double x = EndShops.across(w, k); check(x > last, w + " overlaps"); last = x; if (w.charAt(k) != ' ') check(EndBlocks.Letter.GLYPHS.indexOf(w.charAt(k)) >= 0, "no letter " + w.charAt(k)); }
            check(Math.abs(EndShops.across(w, 0) + EndShops.wide(w, 0) / -2 + 0) < 12 && last < 12, w + " is too wide");
            all.add(w);
        }
    }

    private static ServerLevel level(MinecraftServer q) { return Level0Dimension.level(q); }

    private static ServerPlayer player(MinecraftServer q) { return q.getPlayerList().getPlayers().get(0); }

    private static EndShops.Rec rec(MinecraftServer q) { return player(q).level() instanceof ServerLevel l && l == level(q) ? EndShops.inside(l, player(q).blockPosition()) : null; }

    private static String name(TestServerContext server, BlockPos p) { return server.computeOnServer(q -> String.valueOf(EndProps.name(level(q).getBlockState(p)))).replaceFirst("^es_", ""); }

    private static String lit(ServerLevel l, Shop s, int y0) {
        StringBuilder b = new StringBuilder();
        for (List<BlockPos> row : EndShop.rows(l, s, y0)) b.append(l.getBlockState(row.get(0)).getValue(EndBlocks.Troffer.LIT) ? '1' : '0');
        return b.toString();
    }

    private static int stockLit(TestServerContext server, Shop s, int y0) {
        return server.computeOnServer(q -> { int n = 0; for (int u = 1; u < EndShop.STOCK1; u++) for (int v = EndShop.BACK + 1; v < EndShop.D - 1; v++) { var b = level(q).getBlockState(s.at(y0, u, EndShop.LOW + 1, v)); if (b.is(EndBlocks.TROFFER) && b.getValue(EndBlocks.Troffer.LIT)) n++; } return n; });
    }

    private static BlockPos find(TestServerContext server, Shop s, int y0, String what) {
        return server.computeOnServer(q -> { for (int u = 1; u < EndShop.STOCK1; u++) for (int v = EndShop.BACK + 1; v < EndShop.D - 1; v++) for (int dy = 1; dy <= 3; dy++) if (what.equals(EndProps.name(level(q).getBlockState(s.at(y0, u, dy, v))))) return s.at(y0, u, dy, v); return null; });
    }

    private static void stand(ClientGameTestContext ctx, TestServerContext server, BlockPos p) { TheEndClientTest.tp(ctx, server, p.getX() + .5, p.getY(), p.getZ() + .5, 0, 0); }

    private static void use(TestServerContext server, BlockPos p, Direction side) {
        server.runOnServer(q -> player(q).gameMode.useItemOn(player(q), level(q), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), side, p, false)));
        // (the letter on the floor goes through the event the client's click would)
        server.runOnServer(q -> { if (EndProps.name(level(q).getBlockState(p)) == null) net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(player(q), level(q), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), side, p, false)); });
    }

    private static int count(TestServerContext server, java.util.function.Predicate<ItemStack> of) {
        return server.computeOnServer(q -> { int n = 0; var v = player(q).getInventory(); for (int i = 0; i < v.getContainerSize(); i++) if (of.test(v.getItem(i))) n += v.getItem(i).getCount(); return n; });
    }

    private static int letters(TestServerContext server) { return count(server, i -> i.is(EndBlocks.LETTER.asItem())); }

    private static int papers(TestServerContext server) { return count(server, i -> i.is(net.lal.backrooms.rdd.Rdd.document(0).getItem())); }

    private static int tapes(TestServerContext server) { return count(server, i -> i.is(net.lal.backrooms.cassette.Cassettes.shopTape().getItem())); }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
}
