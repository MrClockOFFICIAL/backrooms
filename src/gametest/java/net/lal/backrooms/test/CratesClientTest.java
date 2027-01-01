package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.halls.Crates;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.lal.backrooms.level1.halls.HallItems;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.HallsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

/** The crates: they come out of sight and go out of sight, open slowly by hand and fast with a crowbar, and hurt only whoever reaches in without looking. */
public class CratesClientTest implements FabricClientGameTest {
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static Crates.Inside crate(ServerLevel L, BlockPos p, int look, int size, ItemStack... in) {
        L.removeBlock(p, false);
        L.setBlock(p, Crates.CRATE.defaultBlockState().setValue(Crates.LOOK, look).setValue(Crates.SIZE, size).setValue(HallBlocks.FACING, Direction.WEST), Block.UPDATE_ALL);
        Crates.Inside c = (Crates.Inside) L.getBlockEntity(p);
        c.filled = in.length > 0;
        for (int i = 0; i < in.length; i++) c.setItem(i, in[i]);
        return c;
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = Crates.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(8); mc.options.fov().set(60); });
            BlockPos at = w.getServer().computeOnServer(s -> {
                ServerPlayer p = player(s);
                Level1.enter(p);
                ServerLevel L = Level1.level(s);
                Level1.buildAround(L, 0, 0, 1);
                p.setGameMode(GameType.SURVIVAL);
                for (int x = 0; x < 90; x++) for (int z = 0; z < 90; z++) {                                   // a clear stretch of floor
                    BlockPos q = new BlockPos(x, Halls.floorY(3), z);
                    boolean ok = Level1.hall(L, q);
                    for (int a = -4; a <= 3 && ok; a++) for (int b = -2; b <= 2 && ok; b++) ok = L.getBlockState(q.offset(a, 0, b)).isAir() && L.getBlockState(q.offset(a, 1, b)).isAir() && !L.getBlockState(q.offset(a, -1, b)).isAir();
                    if (ok) return q;
                }
                return null;
            });
            check(at != null, "nowhere clear");

            // coming: never where it can be seen, 8 to 24 off, on this floor, at most three; and going, only when nobody can see and nobody's near
            w.getServer().runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel L = Level1.level(s);
                HallsConfig cfg = HallsConfig.get();
                int put = 0, old = Crates.came;
                for (int t = 0; t < 40; t++) {
                    p.teleportTo(L, at.getX() + .5, at.getY(), at.getZ() + .5, Set.of(), t * 47 % 360, 0, false);
                    int most = cfg.crateMost;
                    cfg.crateMost = 1000;
                    BlockPos b = Crates.come(L, p);
                    cfg.crateMost = most;
                    if (b == null) continue;
                    put++;
                    double d = Math.sqrt(b.distToCenterSqr(p.getX(), b.getY() + .5, p.getZ()));
                    check(d >= 7 && d <= 25.5 && b.getY() - at.getY() <= 1 && b.getY() >= at.getY(), "a crate " + d + " away, at " + b);
                    check(!Crates.seen(L, b), "a crate came in plain sight");
                }
                System.out.println("[crates] " + put + " of 40 tries, " + (Crates.came - old) + " crates");
                check(put >= 20, "only " + put + " of 40 came");
                check(Crates.come(L, p) == null, "more than three near");
                p.teleportTo(L, at.getX() + .5, at.getY() + 20 * 0, at.getZ() + .5, Set.of(), 0, 0, false);
            });
            c.waitTicks(100);
            c.takeScreenshot(TestScreenshotOptions.of("crates_came").withSize(1280, 800));
            BlockPos opened = w.getServer().computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-26, -2, -26), at.offset(26, 4, 26))) if (Level1.level(s).getBlockEntity(q) instanceof Crates.Inside i && !Level1.level(s).getBlockState(q.above()).is(Crates.CRATE)) { i.open(Level1.level(s), player(s), true); return q.immutable(); }
                throw new AssertionError("no crate to open");
            });
            int left = w.getServer().computeOnServer(s -> {
                HallsConfig.get().crateUnseen = 5;
                ServerPlayer p = player(s);
                BlockPos far = at.offset(0, -36, 0);
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(Level1.level(s), far.getX() + .5, far.getY(), far.getZ() + .5, Set.of(), 0, 0, false);
                Crates.Inside mine = crate(Level1.level(s), at, 0, 1, new ItemStack(HallItems.ROBOT));                // one of a player's own
                Crates.paused = false;
                HallsConfig.get().crateSeconds = HallsConfig.get().crateSecondsGild = 0;
                return Crates.came;
            });
            c.waitTicks(220);
            w.getServer().runOnServer(s -> {
                Crates.paused = true;
                HallsConfig.set(new HallsConfig());
                System.out.println("[crates] " + left + " came, " + Crates.went + " went");
                check(Crates.went == left, left + " came, but " + Crates.went + " went");
                check(Level1.level(s).getBlockState(at).is(Crates.CRATE), "a player's own crate went");
                player(s).teleportTo(Level1.level(s), opened.getX() + .5, opened.getY() + .1, opened.getZ() + .5, Set.of(), 0, 0, false);
            });
            c.waitTicks(20);
            Ach.check(w, "didnt_see_that");
            w.getServer().runOnServer(s -> {
                Level1.level(s).removeBlock(at, false);
                ServerPlayer p = player(s);
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(Level1.level(s), at.getX() - 1.7, at.getY(), at.getZ() + .5, Set.of(), -90, 32, false);
                ServerLevel L = Level1.level(s);
                crate(L, at, 0, 1, new ItemStack(HallItems.FLASK, 3), new ItemStack(HallItems.SHARDS, 2), new ItemStack(HallItems.ROBOT));
                crate(L, at.offset(1, 0, 0), 1, 2, new ItemStack(HallItems.BANDAGE));
                crate(L, at.offset(1, 0, 1), 3, 2, new ItemStack(HallItems.BANDAGE));
                crate(L, at.offset(1, 1, 0), 2, 1, new ItemStack(HallItems.BANDAGE));
                crate(L, at.offset(0, 0, 1), 5, 0, new ItemStack(HallItems.BANDAGE));
                crate(L, at.offset(1, 0, -1), 4, 2, new ItemStack(HallItems.BANDAGE));
            });
            c.waitTicks(20);
            c.takeScreenshot(TestScreenshotOptions.of("crates_shut").withSize(1280, 800));

            // by hand it takes a while; with the key held
            c.getInput().holdKey(o -> o.keyUse);
            c.waitTicks(20);
            check(!w.getServer().computeOnServer(s -> Level1.level(s).getBlockState(at).getValue(HallBlocks.OPEN)), "open in a second, by hand");
            for (int t = 0; t < 100 && !w.getServer().computeOnServer(s -> Level1.level(s).getBlockState(at).getValue(HallBlocks.OPEN)); t++) c.waitTick();
            c.getInput().releaseKey(o -> o.keyUse);
            check(w.getServer().computeOnServer(s -> Level1.level(s).getBlockState(at).getValue(HallBlocks.OPEN)), "never opened by hand");
            c.waitTicks(3);
            float before = w.getServer().computeOnServer(s -> { player(s).closeContainer(); player(s).removeAllEffects(); player(s).setHealth(20); return player(s).getHealth(); });
            w.getServer().runOnServer(s -> { ServerLevel L = Level1.level(s); crate(L, at, 0, 1, new ItemStack(HallItems.FLASK, 3), new ItemStack(HallItems.SHARDS, 2), new ItemStack(HallItems.ROBOT)).open(L, player(s), false); player(s).teleportTo(L, at.getX() - .9, at.getY(), at.getZ() + .5, Set.of(), -90, 48, false); });
            c.waitTicks(10);
            c.takeScreenshot(TestScreenshotOptions.of("crates_open").withSize(1280, 800));

            w.getServer().runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel L = Level1.level(s);
                // crouching to look first: no harm. Not looking: cut
                Crates.Inside c1 = (Crates.Inside) L.getBlockEntity(at);
                p.setShiftKeyDown(true); c1.used(L, p); p.setShiftKeyDown(false); c1.used(L, p);
                check(p.getHealth() == before && !p.hasEffect(HallItems.BLEEDING), "cut, having looked");
                check(p.containerMenu != p.inventoryMenu, "nothing to take from");
                p.closeContainer();
                Crates.Inside c2 = crate(L, at, 0, 1, new ItemStack(HallItems.SHARDS));
                c2.open(L, p, false); c2.used(L, p);
                check(p.getHealth() < before && p.hasEffect(HallItems.BLEEDING), "not cut, not having looked");
                p.closeContainer();
                new ItemStack(HallItems.BANDAGE).finishUsingItem(L, p);
                check(!p.hasEffect(HallItems.BLEEDING), "bandaged, and still bleeding");
                p.setInvulnerableTime(0);
                Crates.Inside c3 = crate(L, at, 0, 1, new ItemStack(HallItems.NITROGEN)), c4;
                float h = p.getHealth();
                c3.open(L, p, false); c3.used(L, p);
                check(p.getTicksFrozen() > 100 && p.getHealth() < h, "not frozen");
                p.closeContainer(); p.setTicksFrozen(0);
                c4 = crate(L, at, 0, 1, new ItemStack(HallItems.JAR));
                c4.open(L, p, false); c4.used(L, p);
                p.closeContainer();
                check(!L.getEntitiesOfClass(AreaEffectCloud.class, new net.minecraft.world.phys.AABB(at).inflate(3)).isEmpty(), "no fumes");
                for (var e : L.getEntitiesOfClass(AreaEffectCloud.class, new net.minecraft.world.phys.AABB(at).inflate(3))) e.discard();
                p.removeAllEffects(); p.setHealth(20); p.setInvulnerableTime(0);
                // the crowbar: two pulls, and a little of it gone
                ItemStack bar = new ItemStack(Level1Items.CROWBAR);
                p.setItemInHand(InteractionHand.MAIN_HAND, bar);
                Crates.Inside c5 = crate(L, at, 0, 1, new ItemStack(HallItems.ROBOT));
                c5.used(L, p); c5.used(L, p);
                check(L.getBlockState(at).getValue(HallBlocks.OPEN) && bar.getDamageValue() == 1, "the crowbar's no quicker");
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                // explosives: carefully, nothing; carelessly, up it goes, and the building's still there
                Crates.Inside c6 = crate(L, at, 0, 1, new ItemStack(HallItems.CHARGE));
                c6.open(L, p, true);
                check(L.getBlockState(at).is(Crates.CRATE), "went off, opened with care");
                Crates.Inside c7 = crate(L, at.offset(-2, 0, 1), 0, 1, new ItemStack(HallItems.CHARGE));
                float hh = p.getHealth();
                s.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);                                   // (explosions hurt nobody in Peaceful)
                p.setInvulnerableTime(0);
                c7.open(L, p, false);
                check(!L.getBlockState(at.offset(-2, 0, 1)).is(Crates.CRATE), "still there after going off");
                check(p.getHealth() < hh, "went off and hurt nobody: " + hh + " to " + p.getHealth() + ", " + p.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(at.offset(-2, 0, 1))) + " away");
                check(!L.getBlockState(at.offset(-2, -1, 1)).isAir(), "a hole in the floor");
                p.setHealth(20); p.removeAllEffects();
                // the backpack keeps what's put in it, and won't go in itself
                ItemStack bag = new ItemStack(HallItems.BACKPACK);
                p.setItemInHand(InteractionHand.MAIN_HAND, bag);
                bag.use(L, p, InteractionHand.MAIN_HAND);
                p.containerMenu.getSlot(3).set(new ItemStack(HallItems.TOY, 2));
                int hot = 27 + 27 + p.getInventory().getSelectedSlot();
                p.containerMenu.clicked(hot, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, p);
                check(p.containerMenu.getCarried().isEmpty() && p.getMainHandItem() == bag, "the open backpack was picked up");
                p.closeContainer();
                bag.use(L, p, InteractionHand.MAIN_HAND);
                check(p.containerMenu.getSlot(3).getItem().is(HallItems.TOY) && p.containerMenu.getSlot(3).getItem().getCount() == 2, "what was in the backpack is gone");
                p.closeContainer();
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });

            // what's in them, by sector, against the odds
            w.getServer().runOnServer(s -> {
                var r = net.minecraft.util.RandomSource.create(5);
                for (int sector = 0; sector < 5; sector++) System.out.println("[crates] sector " + sector + ": " + java.util.Arrays.toString(Crates.odds(r, sector, 20000)));
                int[] a = Crates.odds(r, 0, 20000);
                check(Math.abs(a[1] / 20000. - .12) < .015 && a[2] > 50 && a[2] < 160, "harmful " + a[1] + ", explosive " + a[2] + " of 20000");
            });

            // the shelves in the warehouse
            BlockPos shelf = w.getServer().computeOnServer(s -> {
                ServerLevel L = Level1.level(s);
                BlockPos g = Level1.findSector(L, 1, at).getFirst();
                Level1.buildAround(L, g.getX(), g.getZ(), 1);
                var m = Level1.builder(L).halls.region(Math.floorDiv(g.getX(), Halls.CELL), Math.floorDiv(g.getZ(), Halls.CELL)).marks;
                BlockPos u = m.getOrDefault("under", java.util.List.of()).stream().min(java.util.Comparator.comparingDouble(q -> q.distSqr(g))).orElse(null);
                if (u == null) return null;
                Level1.buildAround(L, u.getX(), u.getZ(), 1);
                boolean x = L.getBlockState(u.west()).getValue(HallBlocks.AXIS) == Direction.Axis.X;
                ServerPlayer p = player(s);
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(L, u.getX() + (x ? -1.5 : 5.2), u.getY(), u.getZ() + (x ? 5.2 : -1.5), Set.of(), x ? -160 : 70, 14, false);
                System.out.println("[crates] shelves " + m.getOrDefault("shelf", java.util.List.of()).size() + ", " + m.get("under").size() + " with one under; photo of " + u);
                return u;
            });
            check(shelf != null, "no crate under a shelf");
            c.waitTicks(200);
            c.takeScreenshot(TestScreenshotOptions.of("crates_shelf").withSize(1280, 800));
            // low, looking under it; then a hand in: always something worth having
            w.getServer().runOnServer(s -> {
                ServerLevel L = Level1.level(s);
                boolean x = L.getBlockState(shelf.west()).getValue(HallBlocks.AXIS) == Direction.Axis.X;
                player(s).teleportTo(L, shelf.getX() + (x ? .5 : 3.4), shelf.getY() - 1, shelf.getZ() + (x ? 3.4 : .5), Set.of(), x ? 180 : 90, 0, false);
                Crates.Inside b = (Crates.Inside) L.getBlockEntity(shelf);
                b.fill(L);
                int n = 0;
                for (ItemStack i : b.seen()) if (!i.isEmpty()) n++;
                check(n >= 2 && !b.seen().stream().anyMatch(i -> i.is(HallItems.SHARDS) || i.is(HallItems.JAR) || i.is(HallItems.NITROGEN) || i.is(HallItems.CHARGE)), "the one under the shelf isn't worth it: " + b.seen());
            });
            c.waitTicks(30);
            c.takeScreenshot(TestScreenshotOptions.of("crates_under").withSize(1280, 800));
        } finally { Crates.paused = false; }
    }
}
