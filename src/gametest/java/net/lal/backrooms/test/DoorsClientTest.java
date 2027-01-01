package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.facility.DoorBlock;
import net.lal.backrooms.facility.DoorConfig;
import net.lal.backrooms.facility.DoorEntity;
import net.lal.backrooms.facility.DoorItem;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.Facility;
import net.lal.backrooms.facility.Tough;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The industrial doors: every kind put up facing every way, opened, shut, turned round half way, powered, locked, blocked, blown up and taken down; and pictures of them. */
public class DoorsClientTest implements FabricClientGameTest {
    private ClientGameTestContext c;
    private TestServerContext server;
    private static final BlockPos AT = new BlockPos(400, 120, 400);
    private final List<String> wrong = new ArrayList<>();

    static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private <T> T on(Function<ServerLevel, T> f) { return server.computeOnServer(s -> f.apply(s.overworld())); }

    private static ServerPlayer me(ServerLevel L) { return L.getServer().getPlayerList().getPlayers().getFirst(); }

    /** Every kind there's a model for (or those in DOORS). */
    static List<DoorKind> kinds() {
        String only = System.getenv().getOrDefault("DOORS", "");
        return DoorKind.ALL.stream().filter(k -> DoorKind.class.getResource("/assets/backrooms/meshes/gate/door_" + k.id() + ".bin") != null && (only.isEmpty() || k.id().matches(only))).toList();
    }

    private void floor() { server.runOnServer(s -> { for (BlockPos p : BlockPos.betweenClosed(AT.offset(-14, -1, -14), AT.offset(14, 10, 14))) s.overworld().setBlock(p, p.getY() < AT.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2); }); }

    /** Puts one up with its item, as a player facing that way would. */
    private DoorEntity place(ServerLevel L, DoorKind k, Direction looking, ItemStack st) {
        ServerPlayer p = me(L);
        p.snapTo(AT.getX() + .5 - looking.getStepX() * 5, AT.getY(), AT.getZ() + .5 - looking.getStepZ() * 5, looking.toYRot(), 20);
        p.setItemInHand(InteractionHand.MAIN_HAND, st);
        BlockPos floor = AT.below();
        st.getItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, .5, 0), Direction.UP, floor, false)));
        return DoorBlock.door(L, AT);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode creative @p");
            server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d 180 10", AT.getX(), AT.getY(), AT.getZ() + 8));
            c.waitTicks(20);
            for (DoorKind k : kinds()) {
                String at = k.id();
                try { all(k); } catch (AssertionError x) { wrong.add(at + ": " + x.getMessage()); System.out.println("[doors] WRONG " + at + ": " + x.getMessage()); }
                System.out.println("[doors] " + at + " done");
            }
            try { once(); } catch (AssertionError x) { wrong.add(x.getMessage()); }
            photos(sp);
            check(wrong.isEmpty(), String.join("; ", wrong));
        }
    }

    // ---- each kind -----------------------------------------------------------------------------------------------------------------

    private void all(DoorKind k) {
        for (Direction f : Direction.Plane.HORIZONTAL) {
            floor();
            int left = on(L -> { ItemStack st = new ItemStack(Facility.door(k), 2); me(L).setGameMode(GameType.SURVIVAL); DoorEntity d = place(L, k, f, st); int n = st.getCount(); me(L).setGameMode(GameType.CREATIVE); return d == null ? -1 : n; });
            check(left == 1, "facing " + f.getOpposite() + ": it wasn't put up, or cost " + (2 - left));
            String bad = on(L -> {
                DoorEntity d = DoorBlock.door(L, AT);
                if (d.kind() != k && !d.kind().equals(k)) return "it's a " + d.kind().id();
                if (d.facing() != f.getOpposite()) return "it faces " + d.facing();
                int n = 0;
                for (BlockPos p : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 7, 7))) if (L.getBlockState(p).is(Facility.DOOR)) n++;
                if (n != (k.w() + 2) * (k.h() + 1)) return n + " cells";
                for (int v = 0; v < k.h(); v++) for (int u = 1; u <= k.w(); u++) if (k.style() != DoorKind.Style.VAULT && L.getBlockState(DoorBlock.cell(d.getBlockPos(), d.facing(), u, v)).getCollisionShape(L, BlockPos.ZERO.above(500)) == null) return "?";
                return solid(L, d);
            });
            check(bad.isEmpty(), "facing " + f.getOpposite() + ": " + bad);
        }
        // the whole way open, watched tick by tick
        BlockPos m = on(L -> DoorBlock.door(L, AT).getBlockPos().immutable());
        int total = DoorConfig.get().ticks(k), took = 0;
        check(on(L -> door(L, m).ask(true, DoorEntity.By.HAND)) == null, "it won't open");
        double last = 0, most = 0;
        for (; took < total * 3 && on(L -> door(L, m).motion().at) < 1; took++) {
            c.waitTick();
            double now = on(L -> door(L, m).motion().at);
            most = Math.max(most, now - last);
            check(now >= last - 1e-9, "it went backwards while opening");
            last = now;
            String s = on(L -> solid(L, door(L, m)));
            check(s.isEmpty(), "part open: " + s);
        }
        check(Math.abs(took - total) <= Math.max(4, total * .2), "it took " + took + " ticks to open, not " + total);
        check(most < 3.0 / total * 1.6, "it jumped: " + most + " in a tick");
        check(on(L -> k.covered(false, 1).isEmpty()), "it doesn't open all the way");
        check(on(L -> way(L, door(L, m))), "there's no way through it when it's open");
        // it shuts, and is turned round half way
        on(L -> door(L, m).ask(false, DoorEntity.By.HAND));
        for (int i = 0; i < total * 2 && on(L -> door(L, m).motion().at) > .5; i++) c.waitTick();
        on(L -> door(L, m).ask(true, DoorEntity.By.HAND));
        double at = on(L -> door(L, m).motion().at), v = on(L -> door(L, m).motion().speed);
        for (int i = 0; i < 12; i++) {
            c.waitTick();
            double[] q = on(L -> new double[]{door(L, m).motion().at, door(L, m).motion().speed});
            check(Math.abs(q[0] - at) < 3.0 / total * 1.6 && Math.abs(q[1] - v) < 6.0 / total, "turned round, it jumped from " + at + " to " + q[0]);
            at = q[0]; v = q[1];
        }
        for (int i = 0; i < total * 2 && on(L -> door(L, m).motion().at) < 1; i++) c.waitTick();
        check(on(L -> door(L, m).motion().at) == 1, "turned round, it never opened again");
        // the client has kept up
        c.waitTicks(3);
        double there = c.computeOnClient(mc -> ((DoorEntity) mc.level.getBlockEntity(m)).motion().at);
        check(there == 1, "the client has it " + there + " open");
        on(L -> door(L, m).ask(false, DoorEntity.By.HAND));
        for (int i = 0; i < total * 2 && on(L -> door(L, m).motion().moving()); i++) c.waitTick();
        c.waitTicks(2);
        check(on(L -> solid(L, door(L, m)).isEmpty() && !L.getBlockState(m).getValue(DoorBlock.OPEN)), "it isn't shut again");
        // taken down by any part of it, with the right tool and the wrong one
        int[] drops = {drop(k, Items.DIAMOND_PICKAXE, 0, k.h()), drop(k, Items.IRON_PICKAXE, k.w(), 0)};
        check(drops[0] == 1, "a diamond pickaxe got " + drops[0] + " doors");
        check(drops[1] == 0, "an iron pickaxe got " + drops[1] + " doors");
    }

    private static DoorEntity door(ServerLevel L, BlockPos m) { return (DoorEntity) L.getBlockEntity(m); }

    /** Breaks one of its cells in survival. Returns how many door items come of it (with what's written on it), or -1 if some of it's left. */
    private int drop(DoorKind k, net.minecraft.world.item.Item tool, int u, int v) {
        floor();
        return on(L -> {
            DoorEntity d = place(L, k, Direction.NORTH, new ItemStack(Facility.door(k)));
            d.write("TEST DOOR", "", false);
            ServerPlayer p = me(L);
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
            p.gameMode.destroyBlock(DoorBlock.cell(d.getBlockPos(), d.facing(), u, v));
            p.setGameMode(GameType.CREATIVE);
            for (BlockPos q : BlockPos.betweenClosed(AT.offset(-7, 0, -7), AT.offset(7, 7, 7))) if (L.getBlockState(q).is(Facility.DOOR)) return -1;
            int n = 0;
            for (ItemEntity e : L.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(12))) {
                if (e.getItem().is(Facility.door(k)) && String.valueOf(e.getItem().getComponents()).contains("TEST DOOR")) n += e.getItem().getCount();
                e.discard();
            }
            return n;
        });
    }

    /** Whether what's solid is just what its leaves cover: points all over the opening, in its middle. */
    private static String solid(ServerLevel L, DoorEntity d) {
        DoorKind k = d.kind();
        double at = d.motion().at;
        List<double[]> r = new ArrayList<>(k.covered(d.lift(), at));
        r.addAll(k.fixed());
        for (int a = 0; a < k.w() * 5; a++) for (int b = 0; b < k.h() * 5; b++) {
            double x = (a + .5) / 5, y = (b + .5) / 5;
            boolean near = r.stream().anyMatch(q -> Math.abs(x - q[0]) < .01 || Math.abs(x - q[2]) < .01 || Math.abs(y - q[1]) < .01 || Math.abs(y - q[3]) < .01), in = r.stream().anyMatch(q -> x > q[0] && x < q[2] && y > q[1] && y < q[3]);
            if (near) continue;
            Direction t = DoorBlock.right(d.facing());
            Vec3 p = Vec3.atBottomCenterOf(d.getBlockPos()).add(t.getStepX() * (x - .5), y, t.getStepZ() * (x - .5));
            BlockPos q = BlockPos.containing(p);
            boolean is = L.getBlockState(q).getCollisionShape(L, q).toAabbs().stream().anyMatch(z -> z.move(q).contains(p));
            if (is != in) return String.format(Locale.ROOT, "%.2f open, at %.1f across and %.1f up it's %s", at, x, y, is ? "solid and shouldn't be" : "not solid and should be");
        }
        return "";
    }

    /** Whether somebody could walk through the middle of it. */
    private static boolean way(ServerLevel L, DoorEntity d) {
        Vec3 m = d.middle();
        return L.noCollision(new AABB(m.x - .3, d.getBlockPos().getY() + .3, m.z - .3, m.x + .3, d.getBlockPos().getY() + 1.8, m.z + .3)) && L.getBlockState(d.getBlockPos()).getValue(DoorBlock.OPEN);
    }

    // ---- things that are the same for all of them ------------------------------------------------------------------------------------

    private void once() {
        DoorKind k = DoorKind.of("bolted_2x2");
        floor();
        BlockPos m = on(L -> { L.setBlock(AT.offset(1, 2, 0), Blocks.STONE.defaultBlockState(), 3); DoorEntity no = place(L, k, Direction.NORTH, new ItemStack(Facility.door(k))); check(no == null, "it was put up where there's no room"); L.removeBlock(AT.offset(1, 2, 0), false); return place(L, k, Direction.NORTH, new ItemStack(Facility.door(k))).getBlockPos().immutable(); });
        // redstone, at the frame
        BlockPos side = on(L -> DoorBlock.cell(m, door(L, m).facing(), 0, 1).relative(DoorBlock.right(door(L, m).facing()), -1));
        on(L -> L.setBlock(side, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
        c.waitTicks(60);
        check(on(L -> door(L, m).motion().at) == 1, "redstone didn't open it");
        check("powered".equals(on(L -> door(L, m).ask(false, DoorEntity.By.HAND))), "it could be shut by hand while it was powered");
        on(L -> L.removeBlock(side, false));
        c.waitTicks(60);
        check(on(L -> door(L, m).motion().at) == 0, "it didn't shut when the power went");
        // locked
        on(L -> { door(L, m).lock(true); return 0; });
        check("locked".equals(on(L -> door(L, m).ask(true, DoorEntity.By.HAND))) && "locked".equals(on(L -> door(L, m).ask(true, DoorEntity.By.PANEL))), "it opened though it's locked");
        on(L -> L.setBlock(side, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
        c.waitTicks(60);
        check(on(L -> door(L, m).motion().at) == 1, "redstone didn't open it when it was locked");
        on(L -> { L.removeBlock(side, false); door(L, m).lock(false); return 0; });
        c.waitTicks(60);
        // somebody in the way
        on(L -> door(L, m).ask(true, DoorEntity.By.HAND));
        c.waitTicks(40);
        on(L -> { var pig = EntityTypes.PIG.create(L, EntitySpawnReason.COMMAND); Vec3 q = door(L, m).middle(); pig.snapTo(q.x, m.getY(), q.z, 0, 0); pig.setNoAi(true); L.addFreshEntity(pig); return door(L, m).ask(false, DoorEntity.By.HAND); });
        boolean buzzed = false;
        double low = 1;
        for (int i = 0; i < 40; i++) { c.waitTick(); buzzed |= on(L -> door(L, m).blocked()); low = Math.min(low, on(L -> door(L, m).motion().at)); }
        check(buzzed && low > .1 && on(L -> door(L, m).motion().at) == 1, "it didn't stop for a pig: " + buzzed + " " + low);
        DoorConfig.get().crush = true;
        on(L -> door(L, m).ask(false, DoorEntity.By.HAND));
        c.waitTicks(60);
        DoorConfig.get().crush = false;
        check(on(L -> L.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new AABB(m).inflate(6)).stream().allMatch(p -> p.getHealth() < p.getMaxHealth() || !p.isAlive())) && on(L -> door(L, m).motion().at) == 0, "set to crush, it didn't");
        on(L -> { L.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new AABB(m).inflate(6)).forEach(e -> e.discard()); return 0; });
        // saved half way, it goes on
        on(L -> door(L, m).ask(true, DoorEntity.By.HAND));
        c.waitTicks(16);
        double half = on(L -> door(L, m).motion().at);
        double back = on(L -> { DoorEntity d = door(L, m); var t = d.saveWithFullMetadata(L.registryAccess()); BlockState s = d.getBlockState(); L.removeBlockEntity(m); L.setBlockEntity(net.minecraft.world.level.block.entity.BlockEntity.loadStatic(m, s, t, L.registryAccess())); return door(L, m).motion().at; });
        check(half > 0 && half < 1 && back == half, "half way: " + half + ", loaded again: " + back);
        c.waitTicks(50);
        check(on(L -> door(L, m).motion().at) == 1, "it didn't finish what it was doing");
        on(L -> door(L, m).ask(false, DoorEntity.By.HAND));
        c.waitTicks(50);
        // blown up: it holds, and what's behind it is unharmed
        String blown = on(L -> {
            Direction f = door(L, m).facing();
            List<BlockPos> glass = new ArrayList<>();
            for (int u = 1; u <= 2; u++) for (int v = 0; v < 2; v++) glass.add(DoorBlock.cell(m, f, u, v).relative(f.getOpposite()));
            for (BlockPos p : glass) L.setBlock(p, Blocks.GLASS.defaultBlockState(), 2);
            Vec3 q = door(L, m).middle().add(f.getStepX() * 2, 0, f.getStepZ() * 2);
            for (int i = 0; i < 4; i++) L.explode(null, q.x, q.y, q.z, 8, Level.ExplosionInteraction.TNT);
            if (DoorBlock.door(L, m) == null) return "the door is gone";
            for (BlockPos p : DoorBlock.cells(m, f, k)) if (!L.getBlockState(p).is(Facility.DOOR)) return "a piece is gone";
            for (BlockPos p : glass) if (!L.getBlockState(p).is(Blocks.GLASS)) return "the glass behind it broke";
            BlockState s = L.getBlockState(m);
            if (!s.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE) || !s.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE) || !s.is(Tough.PROOF) || !Tough.holds(s)) return "it isn't in the tags";
            if (s.getPistonPushReaction() != net.minecraft.world.level.material.PushReaction.IMMOVEABLE) return "a piston can move it";
            return "";
        });
        check(blown.isEmpty(), blown);
        System.out.println("[doors] the rest done");
    }

    // ---- pictures ----------------------------------------------------------------------------------------------------------------------

    private void photos(TestSingleplayerContext sp) {
        if (System.getenv("NO_PHOTOS") != null) return;
        server.runCommand("gamemode spectator @p");
        for (DoorKind k : kinds()) {
            floor();
            BlockPos m = on(L -> {
                for (int x = -12; x <= 12; x++) for (int y = 0; y < 8; y++) L.setBlock(AT.offset(x, y, 0), (k.style() == DoorKind.Style.CHEVRON ? Blocks.STONE_BRICKS : k.style() == DoorKind.Style.FACILITY ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE).defaultBlockState(), 2);
                BlockPos q = AT.offset(-((k.w() - 1) / 2), 0, 0);
                DoorEntity d = DoorItem.put(L, q, Direction.SOUTH, k, new ItemStack(Facility.door(k)));
                return d.getBlockPos().immutable();
            });
            Vec3 mid = on(L -> door(L, m).middle());
            double back = 1.3 + Math.max(k.w(), k.h()) * 1.05;
            server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 160 4", mid.x + back * .36, AT.getY() + k.h() * .5 - 1.3, mid.z + back));
            sp.getConnection().waitForChunksRender(false, 1200);
            c.waitTicks(12);
            shot(k.id() + "_shut");
            on(L -> door(L, m).ask(true, DoorEntity.By.HAND));
            int n = DoorConfig.get().ticks(k);
            boolean film = System.getenv("FILM") != null && (k.w() == k.h() || k.w() == 1);      // (hundreds of pictures: the game ran out of memory taking them beside another)
            for (int i = 0; i < n + 6; i++) {
                c.waitTick();
                if (film && i % 2 == 0) shot("film/" + k.id() + String.format("_%03d", i));
                if (Math.abs(on(L -> door(L, m).motion().at) - .5) < .06 && !k.id().equals(half)) { half = k.id(); shot(k.id() + "_half"); }
            }
            shot(k.id() + "_open");
            on(L -> door(L, m).ask(false, DoorEntity.By.HAND));
            for (int i = 0; i < n + 14; i++) { c.waitTick(); if (film && i % 2 == 0) shot("film/" + k.id() + String.format("_%03d", 200 + i)); }
        }
    }

    private String half = "";

    private void shot(String n) {
        c.computeOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); return 0; });
        int f = n.lastIndexOf('/');
        c.takeScreenshot(TestScreenshotOptions.of(n.substring(f + 1)).withSize(960, 640).disableCounterPrefix().withDestinationDir(Path.of("screenshots/doors" + (f < 0 ? "" : "/" + n.substring(0, f)))));
    }
}
