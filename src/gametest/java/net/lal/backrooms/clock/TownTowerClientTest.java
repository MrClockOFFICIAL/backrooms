package net.lal.backrooms.clock;

import static net.lal.backrooms.clock.TownPeopleClientTest.L;
import static net.lal.backrooms.clock.TownPeopleClientTest.me;
import static net.lal.backrooms.clock.TownPeopleClientTest.meet;
import static net.lal.backrooms.clock.TownPeopleClientTest.time;
import static net.lal.backrooms.clock.TownPeopleClientTest.tp;
import static net.lal.backrooms.clock.TownPeopleClientTest.until;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.clock.TownFolk.Person;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The tower can be climbed all the way; the keeper has the key; the lost second hand keeps the thirteenth hour away for seven nights and is taken back. And the commands, the papers, what the town leaves lying about. */
public class TownTowerClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static final TownCanvas[] GRID = new TownCanvas[16];

    private static BlockState at(int x, int y, int z) { return GRID[(x + 32 >> 4) * 4 + (z + 32 >> 4)].get(x, y, z); }

    /** The game's own or the town's (this is before there's a world, so no tags yet; {@link #runTest} checks the tag once there is one). */
    private static boolean ladder(BlockState s) { return s.is(Blocks.LADDER) || s.is(TownBlocks.get("brass_ladder")); }

    private static boolean open(int x, int y, int z) { BlockState s = at(x, y, z); return s.getBlock() instanceof TownBlocks.Door || ladder(s) || s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(); }

    private static boolean stand(int x, int y, int z) { return open(x, y, z) && open(x, y + 1, z) && (!open(x, y - 1, z) || ladder(at(x, y, z)) || ladder(at(x, y - 1, z))); }

    /** Everywhere you can walk or climb to from the hall's door. */
    static Set<BlockPos> climb(long seed) {
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) { TownCanvas d = new TownCanvas(); TownGen.draw(d, TownPlan.of(seed), i * 16 - 32, j * 16 - 32); GRID[i * 4 + j] = d; }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(new BlockPos(0, TownPlan.Y, -16));
        seen.add(q.peek());
        while (!q.isEmpty()) {
            BlockPos b = q.poll();
            int x = b.getX(), y = b.getY(), z = b.getZ();
            if (ladder(at(x, y, z))) for (int k : new int[]{1, -1}) if (stand(x, y + k, z) && seen.add(b.above(k))) q.add(b.above(k));
            if (ladder(at(x, y - 1, z)) && seen.add(b.below())) q.add(b.below());
            for (Direction o : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -1; dy--) {
                BlockPos t = b.relative(o).above(dy);
                if (Math.abs(t.getX()) > 20 || Math.abs(t.getZ()) > 20 || t.getY() < TownPlan.Y - 1 || !stand(t.getX(), t.getY(), t.getZ()) || dy == 1 && !open(x, y + 2, z) || dy == -1 && !open(t.getX(), y + 1, t.getZ()) || !seen.add(t)) continue;
                q.add(t);
            }
        }
        return seen;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        for (long seed : new long[]{1234, 7}) {
            Set<BlockPos> s = climb(seed);
            int top = s.stream().mapToInt(BlockPos::getY).max().orElse(0);
            boolean keeper = s.contains(new BlockPos(4, TownTower.KEEPER, 4)), clock = s.stream().anyMatch(b -> b.getY() == TownTower.CLOCK && Math.max(Math.abs(b.getX()), Math.abs(b.getZ())) < 10),
                    secret = s.stream().anyMatch(b -> b.getY() == TownTower.SECRET && b.distSqr(TownTower.SPINDLE) <= 2), bells = s.stream().anyMatch(b -> b.getY() == TownTower.BELLS && Math.abs(b.getX()) < 9), out = s.stream().anyMatch(b -> b.getY() == TownTower.BELLS && Math.max(Math.abs(b.getX()), Math.abs(b.getZ())) == 15);
            System.out.println("[tower] seed " + seed + ": " + s.size() + " cells, up to " + (top - TownPlan.Y) + "; keeper " + keeper + ", clock room " + clock + ", behind the Twelve " + secret + ", bells " + bells + ", balcony " + out);
            check(keeper && clock && secret && bells && out, "the tower can't be climbed, seed " + seed + ", stuck at " + (top - TownPlan.Y));
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p minecraft:resistance infinite 5 true");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(6); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            tp(server, new BlockPos(4, TownTower.KEEPER, 4));
            server.runCommand("gamerule advance_time true");
            time(server, 10);
            check(until(ctx, server, 1200, s -> TownLives.of(L(s)) != null && TownLives.now.folk != null), "the town's people were never worked out");
            sp.getConnection().waitForChunksRender(false, 2400);
            ctx.waitTicks(20);

            // the keeper, the key, the axle
            check(server.computeOnServer(s -> TownBlocks.get("brass_ladder").defaultBlockState().is(net.minecraft.tags.BlockTags.CLIMBABLE)), "nobody can climb a brass ladder");
            String r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                ServerPlayer p = me(s);
                Person q = TownLives.now.folk.all.stream().filter(o -> o != null && o.job.equals("keeper")).findFirst().orElseThrow();
                BlockPos door = null;
                for (BlockPos b : BlockPos.betweenClosed(-5, TownTower.SECRET, -12, 5, TownTower.SECRET, -6)) if (L.getBlockState(b).getBlock() instanceof TownBlocks.Door) door = b.immutable();
                if (door == null) return "no door behind the Twelve";
                if (TownTalk.key(L, door, p)) return "it opens for anybody";
                p.addItem(new ItemStack(TownTalk.SECOND_HAND));
                ClockManEntity c = meet(L, p, q);
                if (c == null) return "the keeper's not in";
                TownTalk.talk(p, c, "second");
                if (!TownTalk.key(L, door, p)) return "the keeper's key doesn't fit";
                if (!p.getInventory().hasAnyMatching(i -> i.is(TownTalk.SECOND_HAND))) return "the keeper kept the hand";
                BlockPos at = TownTower.SPINDLE;
                if (!L.getBlockState(at).is(TownWorks.SPINDLE)) return "no axle at " + at.toShortString();
                for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(TownTalk.SECOND_HAND)) { ItemStack st = p.getInventory().getItem(i).copy(); p.getInventory().setItem(i, ItemStack.EMPTY); p.setItemInHand(InteractionHand.MAIN_HAND, st); break; }
                p.teleportTo(L, .5, TownTower.SECRET, -8.5, Set.of(), 180, 20, false);
                p.gameMode.useItemOn(p, L, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
                long day = TownTime.day(L);
                int due = 0;
                for (long d = day + 1; d <= day + 7; d++) if (TownThirteen.due(L, d)) due++;
                return (L.getBlockState(at).getValue(TownWorks.SpindleBlock.FITTED) ? "fitted" : "not fitted") + ", until day " + (TownData.get(L).s.mended - day) + " from now, thirteens in the next seven nights " + due + ", still held " + p.getInventory().hasAnyMatching(i -> i.is(TownTalk.SECOND_HAND));
            });
            System.out.println("[tower] " + r);
            check(r.startsWith("fitted, until day 8") && r.endsWith("nights 0, still held false"), r);
            ctx.waitTicks(20);
            check(ctx.computeOnClient(mc -> mc.gui.screen() == null), "still talking to somebody a floor away");
            shot(ctx, "tower_behind_twelve");
            tp(server, new BlockPos(8, TownTower.CLOCK, 8));
            server.runOnServer(s -> { me(s).setYRot(135); me(s).connection.teleport(8.5, TownTower.CLOCK, 8.5, 135, -25); });
            ctx.waitTicks(40);
            shot(ctx, "tower_clock_room");
            server.runOnServer(s -> me(s).connection.teleport(10.5, TownTower.BELLS, 9.5, 130, -5));
            ctx.waitTicks(30);
            shot(ctx, "tower_bells");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(14); mc.options.broadcastOptions(); });
            server.runOnServer(s -> me(s).connection.teleport(14.5, TownTower.BELLS, -14.5, 215, 30));
            ctx.waitTicks(400);
            shot(ctx, "tower_balcony");
            server.runOnServer(s -> me(s).connection.teleport(-7.5, TownTower.KEEPER, 5.5, -60, 8));
            ctx.waitTicks(40);
            shot(ctx, "tower_keeper");
            server.runOnServer(s -> me(s).connection.teleport(8.5, TownPlan.Y, 8.5, 135, -30));
            ctx.waitTicks(60);
            shot(ctx, "tower_hall");
            server.runCommand("gamemode spectator @p");
            server.runOnServer(s -> me(s).connection.teleport(6.5, TownTower.FACE - 6, -52.5, 8, -4));
            ctx.waitTicks(80);
            shot(ctx, "tower_second_hand");
            server.runCommand("gamemode survival @p");
            tp(server, new BlockPos(0, TownTower.SECRET, -9));
            server.runOnServer(s -> { s.clockManager().setTotalTicks(TownTime.clock(s), L(s).getDefaultClockTime() + 24000L * 8); TownLives.moved(L(s)); });
            check(until(ctx, server, 200, s -> !TownData.get(L(s)).s.handOut && !L(s).getBlockState(TownTower.SPINDLE).getValue(TownWorks.SpindleBlock.FITTED)), "after the seventh night they should take it back");
            BlockPos plinth = server.computeOnServer(s -> TownWorks.plinth(TownLives.now.plan));
            tp(server, plinth.offset(3, 0, 0));
            check(until(ctx, server, 300, s -> L(s).getBlockState(plinth).is(TownWorks.HAND)), "it isn't back on its plinth: " + server.computeOnServer(s -> L(s).getBlockState(plinth).toString()));
            System.out.println("[tower] after seven nights it's back under the Base");

            // the crates of parts, enough in the town for the ring; and the papers
            int[] n = server.computeOnServer(s -> {
                int crates = 0, papers = 0, chunks = 0;
                Set<String> hard = new java.util.TreeSet<>();
                Set<BlockState> all = new HashSet<>();
                TownPlan p = TownLives.now.plan;
                TownCanvas d = new TownCanvas();
                for (int cx = -40; cx < 40; cx++) for (int cz = -40; cz < 40; cz++) {
                    if (Math.hypot(cx * 16 + 8, cz * 16 + 8) > 600 || (cx + cz & 1) != 0) continue;
                    TownGen.draw(d, p, cx * 16, cz * 16);
                    chunks++;
                    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = TownPlan.Y; y < TownPlan.Y + 12; y++) { BlockState b = d.get(cx * 16 + x, y, cz * 16 + z); if (b.is(TownWorks.CRATE)) crates++; else if (b.is(ClockBlocks.PAPER)) papers++; }
                    for (int x = 0; x < 16; x += 3) for (int z = 0; z < 16; z += 2) for (int y = TownWorks.SPRING - 2; y < TownPlan.Y + 30; y++) { BlockState b = d.get(cx * 16 + x, y, cz * 16 + z); all.add(b); }
                }
                BlockPos up = me(s).blockPosition().above(2);
                BlockState was = L(s).getBlockState(up);
                for (BlockState b : all) if (!b.isAir()) { L(s).setBlock(up, b, 18); if (L(s).getBlockState(up).getBlock() == b.getBlock() && !(b.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) && b.getDestroyProgress(me(s), L(s), up) <= 0) hard.add(b.getBlock().toString()); }
                L(s).setBlock(up, was, 18);
                System.out.println("[tower] " + all.size() + " states in the town, " + hard.size() + " kinds can't be broken");
                hard.forEach(b -> System.out.println("[tower] can't be broken: " + b));
                return new int[]{crates, papers, chunks, hard.size()};
            });
            System.out.println("[tower] in half the town's chunks: " + n[0] + " crates of parts, " + n[1] + " loose papers, " + n[2] + " chunks");
            check(n[0] >= 4, "not enough parts lying about to mend the ring: " + n[0]);
            check(n[3] == 0, n[3] + " kinds of block in the town can't be broken");
            check(n[1] > n[2] * .08 && n[1] < n[2] * .5, "loose papers: " + n[1] + " in " + n[2] + " chunks");
            r = server.computeOnServer(s -> {
                ServerLevel L = L(s);
                ServerPlayer p = me(s);
                BlockPos b = p.blockPosition().offset(1, 0, 0);
                p.getInventory().clearContent();
                L.setBlock(b, TownWorks.CRATE.defaultBlockState(), 3);
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false);
                p.gameMode.useItemOn(p, L, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                int a = p.getInventory().countItem(ClockRdd.PART);
                p.gameMode.useItemOn(p, L, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
                return a + " parts, then " + (p.getInventory().countItem(ClockRdd.PART) - a);
            });
            System.out.println("[tower] a crate: " + r);
            check(r.equals("2 parts, then 0") || r.equals("3 parts, then 0"), "a crate of parts: " + r);

            // the commands, and every place they know
            int found = server.computeOnServer(s -> {
                int k = 0;
                for (String t : TownFind.things()) { if (TownFind.find(L(s), t, me(s).blockPosition()).isEmpty()) System.out.println("[tower] nowhere: " + t); else k++; }
                return k * 1000 + TownFind.things().size();
            });
            System.out.println("[tower] places /backrooms locate knows: " + found / 1000 + " of " + found % 1000);
            check(found / 1000 == found % 1000 && found % 1000 > 30, "locate can't find them all: " + found / 1000 + " of " + found % 1000);
            String who = server.computeOnServer(s -> TownLives.now.folk.all.stream().filter(o -> o != null && !o.child).findFirst().orElseThrow().name());
            for (String c : List.of("backrooms clock", "backrooms clock time", "backrooms clock time 14.5", "backrooms clock resident " + who, "backrooms locate clock tower")) {
                boolean ok = server.computeOnServer(s -> { int[] res = {-1}; s.getCommands().performPrefixedCommand(me(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER).withCallback((a, b) -> res[0] = a ? b : 0), c); return res[0] > 0; });
                System.out.println("[tower] /" + c + ": " + ok);
                check(ok, "/" + c + " doesn't work");
            }
            check(server.computeOnServer(s -> Math.abs(TownTime.hour(L(s)) - 14.5) < .3), "the time command didn't set the time");
            server.runCommand("gamemode creative @p");
            tp(server, new BlockPos(0, TownPlan.Y, -300));
            ctx.waitTicks(10);
            server.runOnServer(s -> s.getCommands().performPrefixedCommand(me(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), "backrooms clock thirteen"));
            check(server.computeOnServer(s -> TownThirteen.near(L(s))), "the thirteen command does nothing");
            server.runOnServer(s -> TownThirteen.end(L(s)));
        }
    }
}
