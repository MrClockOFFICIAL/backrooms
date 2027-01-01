package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.*;
import net.lal.backrooms.facility.BoxEntity;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.DoorConfig;
import net.lal.backrooms.facility.DoorEntity;
import net.lal.backrooms.facility.DoorItem;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.Facility;
import net.lal.backrooms.facility.KeypadEntity;
import net.lal.backrooms.facility.Keycard;
import net.lal.backrooms.facility.LockdownEntity;
import net.lal.backrooms.facility.Opener;
import net.lal.backrooms.facility.ReaderEntity;
import net.lal.backrooms.facility.Wear;
import net.lal.backrooms.facility.client.BoxRenderer;
import net.lal.backrooms.facility.client.SignScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What goes with the doors: wear, airlocks, lockdowns, cards. FAC=regex runs only some parts. */
public class FacilityClientTest implements FabricClientGameTest {
    private static final BlockPos A = new BlockPos(600, 120, 600), B = A.offset(0, 0, -8);
    private ClientGameTestContext c;
    private TestServerContext server;

    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }
    private <T> T on(Function<ServerLevel, T> f) { return server.computeOnServer(s -> f.apply(s.getLevel(where))); }
    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> where = net.minecraft.world.level.Level.OVERWORLD;
    private static ServerPlayer me(ServerLevel L) { return L.getServer().getPlayerList().getPlayers().getFirst(); }
    private static Opener door(ServerLevel L, BlockPos p) { return (Opener) L.getBlockEntity(p); }
    private double open(BlockPos p) { return on(L -> door(L, p).motion().at); }
    private String ask(BlockPos p, boolean o) { return on(L -> door(L, p).ask(o, Opener.By.HAND)); }

    private void hang(BlockPos p, Direction f, net.minecraft.world.item.Item i) {
        check(on(L -> { hold(L, new ItemStack(i)); BlockPos w = p.relative(f.getOpposite()); click(L, w, f); hold(L, ItemStack.EMPTY); return L.getBlockEntity(p) != null; }), i + " can't be put on the wall at " + p);
    }

    private static void hold(ServerLevel L, ItemStack s) { me(L).setItemInHand(InteractionHand.MAIN_HAND, s); }
    private static net.minecraft.world.InteractionResult click(ServerLevel L, BlockPos p, Direction f) {
        ServerPlayer m = me(L);
        return m.getMainHandItem().getItem().useOn(new UseOnContext(m, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p).relative(f, .5), f, p, false)));
    }

    private void use(BlockPos p, boolean sneak) {
        on(L -> { ServerPlayer m = me(L); m.setShiftKeyDown(sneak); L.getBlockState(p).useWithoutItem(L, m, new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false)); m.setShiftKeyDown(false); return 0; });
        c.waitTicks(3);
    }

    private void link(BlockPos... ps) { on(L -> { hold(L, new ItemStack(Facility.LINK_TOOL)); for (BlockPos p : ps) click(L, p, Direction.SOUTH); hold(L, ItemStack.EMPTY); return 0; }); c.waitTicks(3); }
    private void key(BlockPos p, int k) { c.runOnClient(mc -> ClientPlayNetworking.send(new BoxNet.Key(p, k))); c.waitTicks(3); }
    private void close() { c.waitTicks(2); c.runOnClient(mc -> { if (mc.gui.screen() != null) mc.gui.setScreen(null); }); c.waitTicks(2); }
    private String lamp(BlockPos p) { return c.computeOnClient(mc -> BoxRenderer.lamp((BoxEntity) mc.level.getBlockEntity(p), mc.level.getGameTime() / 60 * 60)); }
    private void stand(double x, double y, double z, float yaw, float pitch) { server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", where.identifier(), x, y, z, yaw, pitch)); c.waitTicks(8); }

    private void shot(String n) {
        if (System.getenv("NO_PHOTOS") != null) return;
        c.runOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        c.waitTicks(4);
        c.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).withDestinationDir(Path.of("/home/user/tools-run/shots/doors")).disableCounterPrefix());
    }

    private static net.minecraft.world.level.block.Block block(String n) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", n)); }

    private void room() {
        on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(A.offset(-10, -1, -18), A.offset(14, 7, 10))) L.setBlock(p, (p.getY() < A.getY() ? Blocks.STONE : p.getZ() == A.getZ() || p.getZ() == B.getZ() ? Blocks.POLISHED_ANDESITE : Blocks.AIR).defaultBlockState(), 2);
            for (BlockPos p : new BlockPos[]{A, B}) DoorItem.put(L, p, Direction.SOUTH, DoorKind.of("bolted_2x2"), new ItemStack(Facility.door(DoorKind.of("bolted_2x2"))));
            return 0;
        });
        stand(A.getX() + 1, A.getY(), A.getZ() + 5, 180, 0);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        String only = System.getenv().getOrDefault("FAC", ".*");
        java.util.Map<String, Runnable> parts = new java.util.LinkedHashMap<>();
        parts.put("wear", this::wear);
        parts.put("airlock", this::airlock);
        parts.put("lockdown", this::lockdown);
        parts.put("cards", this::cards);
        parts.put("lights", this::lights);
        parts.put("fittings", this::fittings);
        parts.put("lodger", this::lodger);
        parts.put("cameras", this::cameras);
        parts.put("frames", this::frames);
        parts.put("cell", this::cell);
        parts.put("intercoms", this::intercoms);
        parts.put("everything", this::everything);
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            server = sp.getServer();
            for (String s : new String[]{"time set 6000", "gamerule spawn_mobs false", "gamemode creative @p", String.format(Locale.ROOT, "tp @p %d %d %d", A.getX(), A.getY(), A.getZ() + 5)}) server.runCommand(s);
            c.waitTicks(20);
            StringBuilder bad = new StringBuilder();
            for (var e : parts.entrySet()) {
                if (!e.getKey().matches(only)) continue;
                room();
                try { e.getValue().run(); System.out.println("[facility] " + e.getKey() + " fine"); }
                catch (AssertionError x) { bad.append(' ').append(e.getKey()).append(": ").append(x.getMessage()).append(';'); System.out.println("[facility] WRONG " + e.getKey() + ": " + x.getMessage() + " at " + x.getStackTrace()[1]); }
                close();
            }
            check(bad.isEmpty(), bad.toString());
        }
    }

    /** All of it in one place, down in the Parking Lot: then a lockdown and one of its blackouts in the same tick. */
    private void everything() {
        close();
        where = net.lal.backrooms.level1.Level1.KEY;
        try {
            stand(A.getX() + 1, A.getY(), A.getZ() + 5, 180, 0);
            c.waitTicks(40);
            room();
            BlockPos k = A.offset(4, 1, 1), r = A.offset(3, 1, 1), bat = A.offset(6, 0, 1), red = A.offset(5, 3, 1), strip = A.offset(2, 4, 1), exit = A.offset(0, 3, 1);
            BlockPos cam = A.offset(-6, 3, -1), m = A.offset(7, 1, 1), sh = A.offset(-8, 0, 0), h = A.offset(-5, 0, 6), d = A.offset(3, 0, 8), fr = A.offset(20, 0, 0), ce = A.offset(-26, 0, 0), sign = A.offset(-3, 1, 1);
            link(A, B);
            hang(k, Direction.SOUTH, Facility.LOCKDOWN.asItem());
            hang(r, Direction.SOUTH, Facility.READER.asItem());
            on(L -> { hold(L, new ItemStack(Facility.BATTERY_BLOCK)); click(L, bat.north(), Direction.SOUTH); hold(L, ItemStack.EMPTY); return 0; });
            hang(red, Direction.SOUTH, Facility.RED_BEACON.asItem());
            hang(strip, Direction.SOUTH, Facility.STRIP_LIGHT.asItem());
            hang(exit, Direction.SOUTH, Facility.EXIT_SIGN.asItem());
            hang(cam, Direction.NORTH, Facility.WATCH.asItem());
            on(L -> {
                for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) L.setBlock(m.offset(x, y, 0), Facility.MONITOR.defaultBlockState(), 3);
                for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) ((MonitorEntity) L.getBlockEntity(m.offset(x, y, 0))).one(true);
                for (BlockPos p : BlockPos.betweenClosed(sh, sh.offset(2, 3, 0))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                hold(L, new ItemStack(Facility.SHUTTER_ITEM)); click(L, sh.offset(1, 4, 0), Direction.DOWN);
                L.setBlock(h.below(), Blocks.AIR.defaultBlockState(), 3); L.setBlock(h, Facility.HATCH.defaultBlockState(), 3);
                for (int i = 0; i < 4; i++) L.setBlock(d.east(i), Facility.DUCT.defaultBlockState(), 3);
                L.setBlock(d.west(), Facility.GRATE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.WEST), 3);
                hold(L, Facility.SIGNS.get(SignBlock.Style.values()[0]).with("SECTOR 4")); click(L, sign.north(), Direction.SOUTH); hold(L, ItemStack.EMPTY);
                ((BatteryEntity) L.getBlockEntity(bat)).charge(BatteryEntity.full());
                return 0;
            });
            link(m.above(), cam);
            BlockPos fk = frame(fr, 5, 5, FrameEntity.Way.LIFT, DoorKind.Style.BOLTED);
            press(fk, new ItemStack(block("steel_plate").asItem(), 25));
            check(on(L -> L.getBlockEntity(fr) instanceof FrameEntity), "no panels in the big frame");
            CellEntity cell = on(L -> {
                for (BlockPos p : BlockPos.betweenClosed(ce.offset(-3, -1, -13), ce.offset(9, 8, 6))) L.setBlock(p, (p.getY() < ce.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
                CellEntity e = CellKit.build(L, new CellKit.Spot(ce, Direction.NORTH, true), me(L));
                for (BlockPos p : BlockPos.betweenClosed(ce, ce.offset(6, 5, -10))) if (L.getBlockEntity(p) instanceof KeypadEntity q) q.keep("4821");
                e.look();
                return e;
            });
            check(cell.sealed(), "the cell lacks " + cell.missing());
            Vec3 mid = Vec3.atBottomCenterOf(ce.offset(3, 1, -7));
            server.runCommand(String.format(Locale.ROOT, "execute in %s run summon backrooms:partygoer %.1f %.1f %.1f {PersistenceRequired:1b}", where.identifier(), mid.x, mid.y, mid.z));
            BlockPos drum = sh.above(3);
            for (BlockPos p : new BlockPos[]{A, B, drum, h, fr}) link(k, p);
            int n = on(L -> ((LockdownEntity) L.getBlockEntity(k)).linked());
            check(n == 5, n + " of 5 things are joined to the lockdown: " + on(L -> { StringBuilder s = new StringBuilder(); for (BlockPos p : new BlockPos[]{A, B, drum, h, fr}) s.append(((Opener) L.getBlockEntity(p)).held()).append(' ').append(L.getBlockState(p)).append("; "); return s; }));
            close();
            ask(A, true); ask(fr, true); ask(drum, true);
            c.waitTicks(150);
            check(open(A) == 1 && open(fr) == 1 && open(drum) == 1, "before it, open: door " + open(A) + " frame " + open(fr) + " shutter " + open(drum));
            stand(A.getX() + 3.5, A.getY(), A.getZ() + 6.8, 180, -4);
            shot("facility_before");
            // both at once
            on(L -> { net.lal.backrooms.level1.Level1.startBlackout(L, 900); ((Opener) L.getBlockEntity(k)).ask(true, Opener.By.HAND); return 0; });
            c.waitTicks(20);
            check(on(L -> net.lal.backrooms.level1.Level1.blackout() && ((LockdownEntity) L.getBlockEntity(k)).on()), "not both on");
            check(c.computeOnClient(mc -> net.lal.backrooms.level1.client.Level1Client.blackout()), "the client doesn't know of the blackout");
            for (BlockPos p : new BlockPos[]{red, strip, exit}) check(lit(p), "a light went out: " + at(p));
            long made = net.lal.backrooms.facility.client.Feeds.made;
            shot("facility_lockdown");
            c.waitTicks(130);
            check(open(A) == 0 && open(B) == 0 && open(fr) == 0 && open(drum) == 0 && open(h) == 0, "still open: " + open(A) + " " + open(B) + " " + open(fr) + " " + open(drum) + " " + open(h));
            for (BlockPos p : new BlockPos[]{A, B, drum, fr}) check("lockdown".equals(ask(p, true)), at(p) + " opens in the lockdown: " + ask(p, true));
            on(L -> { hold(L, new ItemStack(Facility.CARDS.getLast())); return 0; });
            use(r, false);
            c.waitTicks(40);
            check(open(A) == 0, "the highest card opened a door in the lockdown");
            on(L -> { hold(L, ItemStack.EMPTY); return 0; });
            check(net.lal.backrooms.facility.client.Feeds.made > made, "no pictures on the screens");
            shot("facility_shut");
            check(on(L -> { ((CellEntity) L.getBlockEntity(cell.getBlockPos())).look(); return ((CellEntity) L.getBlockEntity(cell.getBlockPos())).sealed(); }), "the cell came open");
            check(on(L -> L.getEntitiesOfClass(net.lal.backrooms.fun.PartygoerEntity.class, new AABB(Vec3.atLowerCornerOf(ce.offset(0, 0, -10)), Vec3.atLowerCornerOf(ce.offset(7, 6, 1)))).size()) == 1, "what's in the cell got out");
            // the battery gives out in the dark
            on(L -> { ((BatteryEntity) L.getBlockEntity(bat)).charge(0); return 0; });
            c.waitTicks(25);
            check(!lit(strip) && !lit(exit), "lights with an empty battery in a blackout");
            on(L -> { ((BatteryEntity) L.getBlockEntity(bat)).charge(BatteryEntity.full() / 2); return 0; });
            c.waitTicks(25);
            check(lit(strip) && lit(exit), "charged again, they stay dark");
            // and both over
            on(L -> { net.lal.backrooms.level1.Level1.endBlackout(L); ((Opener) L.getBlockEntity(k)).ask(false, Opener.By.HAND); return 0; });
            c.waitTicks(20);
            check(!on(L -> ((LockdownEntity) L.getBlockEntity(k)).on()), "it can't be lifted");
            for (BlockPos p : new BlockPos[]{A, drum, fr}) check(ask(p, true) == null, at(p) + " is still held");
            c.waitTicks(150);
            check(open(A) == 1 && open(fr) == 1 && open(drum) == 1, "afterwards, open: door " + open(A) + " frame " + open(fr) + " shutter " + open(drum));
        } finally {
            where = net.minecraft.world.level.Level.OVERWORLD;
        }
    }

    private void wear() {
        BlockPos w = A.offset(6, 1, 0);
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(4, 0, 0), A.offset(9, 4, 0))) L.setBlock(p, block("riveted_steel").defaultBlockState(), 2); return 0; });
        on(L -> { L.explode(null, w.getX() + .5, w.getY() + .5, w.getZ() + 2.5, 4, net.minecraft.world.level.Level.ExplosionInteraction.TNT); return 0; });
        c.waitTicks(5);
        check(on(L -> L.getBlockState(w).is(block("riveted_steel"))), "the blast broke it");
        check(on(L -> Wear.on(L, w, Direction.SOUTH) != 0), "the blast left no scorching");
        c.waitTicks(3);
        check(c.computeOnClient(mc -> Wear.on(mc.level, w, Direction.SOUTH) != 0), "the client wasn't told of it");
        on(L -> { for (int i = 0; i < 8; i++) { Wear.mark(L, w.offset(1, 0, 0), Direction.SOUTH, 0, 1); Wear.mark(L, w.offset(2, 0, 0), Direction.SOUTH, 1, 1); Wear.mark(L, A.offset(0, 1, 0), Direction.SOUTH, 0, 1); Wear.mark(L, A.offset(1, 0, 0), Direction.SOUTH, 1, 1); } return 0; });
        stand(A.getX() + 5, A.getY(), A.getZ() + 5, 180, 0);
        shot("wear");
        on(L -> { hold(L, new ItemStack(Facility.STEEL_INGOT)); click(L, w, Direction.SOUTH); hold(L, ItemStack.EMPTY); return 0; });
        check(on(L -> Wear.on(L, w, Direction.SOUTH) == 0), "a steel ingot didn't mend it");
    }

    private void airlock() {
        BlockPos la = A.offset(0, 3, 1), lb = B.offset(0, 3, 1);
        hang(la, Direction.SOUTH, Facility.STATUS.asItem());
        hang(lb, Direction.SOUTH, Facility.STATUS.asItem());
        link(A, B);
        check(on(L -> door(L, A).other() == door(L, B) && door(L, B).other() == door(L, A)), "the tool didn't make an airlock of them");
        check(ask(A, true) == null, "the first door won't open");
        c.waitTicks(45);
        check(open(A) == 1 && lamp(la).equals("lamp_g") && lamp(lb).equals("lamp_r"), "open " + open(A) + ", lights " + lamp(la) + " " + lamp(lb));
        stand(A.getX() + 1, A.getY(), A.getZ() + 6, 180, -3);
        shot("airlock_one");
        check(ask(B, true) == null, "the second won't take being asked");
        int both = 0, t = 0;
        boolean amber = false;
        for (; t < 240 && open(B) < 1; t++) { if (open(A) > 0 && open(B) > 0) both++; c.waitTick(); amber |= c.computeOnClient(mc -> ((Opener) mc.level.getBlockEntity(B)).cycling()); }
        check(both == 0, "both were open at once for " + both + " ticks");
        check(open(B) == 1 && open(A) == 0, "it didn't go round: " + open(A) + " " + open(B));
        check(amber, "the client wasn't told it's going round");
        check(t > 60, "it went round in " + t + " ticks");
        // something in the way of the first
        ask(A, true); c.waitTicks(200);
        check(open(A) == 1, "it didn't go back round");
        on(L -> { var pig = net.minecraft.world.entity.EntityTypes.PIG.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND); pig.setNoAi(true); pig.snapTo(A.getX() + 1, A.getY(), A.getZ() + .5); pig.addTag("inway"); L.addFreshEntity(pig); return 0; });
        ask(B, true); c.waitTicks(90);
        check(open(B) == 0, "the second opened though the first was blocked");
        on(L -> { L.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new AABB(A).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard); return 0; });
        c.waitTicks(120);
        on(L -> { L.getBlockEntity(A); return 0; });
        link(A, B);
        check(on(L -> door(L, A).other() == null), "the tool didn't undo it");
        ask(A, true); ask(B, true); c.waitTicks(60);
        check(open(A) == 1 && open(B) == 1, "undone, they still work as one");
    }

    private void lockdown() {
        BlockPos k = A.offset(5, 1, 1);
        hang(k, Direction.SOUTH, Facility.LOCKDOWN.asItem());
        link(k, A, B);
        check(on(L -> ((LockdownEntity) L.getBlockEntity(k)).linked() == 2), "the tool didn't join both doors to it");
        ask(A, true); c.waitTicks(50);
        check(open(A) == 1, "it won't open");
        use(k, false);
        check(!on(L -> ((LockdownEntity) L.getBlockEntity(k)).on()), "the cover didn't stop the first press");
        c.waitTicks(10);
        stand(A.getX() + 5.5, A.getY(), A.getZ() + 3, 180, 0);
        shot("lockdown_cover");
        use(k, false);
        check(on(L -> ((LockdownEntity) L.getBlockEntity(k)).on()), "the button did nothing");
        c.waitTicks(28);
        check(open(A) == 0, "the open door hasn't slammed: " + open(A));
        check("lockdown".equals(ask(A, true)) && "lockdown".equals(ask(B, true)), "a door opens in a lockdown");
        on(L -> { L.setBlock(A.offset(0, 3, 0), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); return 0; });
        c.waitTicks(40);
        check(open(A) == 0, "redstone opened it in a lockdown");
        on(L -> { L.setBlock(A.offset(0, 3, 0), Blocks.POLISHED_ANDESITE.defaultBlockState(), 3); L.setBlock(k.above(), block("steel_plate").defaultBlockState(), 3); return 0; });
        check(on(L -> L.hasNeighborSignal(k.below())), "no signal out of it");
        use(k, false);
        if (on(L -> ((LockdownEntity) L.getBlockEntity(k)).on())) use(k, false);
        check(!on(L -> ((LockdownEntity) L.getBlockEntity(k)).on()), "it can't be lifted");
        c.waitTicks(40);
        check(open(A) == 0, "it opened by itself afterwards");
        check(ask(A, true) == null, "it's still held");
        c.waitTicks(50);
        // redstone starts one; breaking the control lets go
        on(L -> { L.setBlock(k.below(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); return 0; });
        c.waitTicks(30);
        check(on(L -> ((LockdownEntity) L.getBlockEntity(k)).on()) && open(A) == 0, "a signal didn't start one");
        on(L -> { L.removeBlock(k.below(), false); L.removeBlock(k, false); return 0; });
        c.waitTicks(5);
        check(!on(L -> door(L, A).held()), "with the control gone the doors are still held");
    }

    private net.minecraft.world.level.block.state.BlockState at(BlockPos p) { return on(L -> L.getBlockState(p)); }
    private boolean lit(BlockPos p) { return at(p).getValue(LampBlock.LIT); }

    /** Emergency lights, what feeds them, and signs. */
    private void lights() {
        BlockPos bat = A.offset(9, 0, 1), red = A.offset(5, 1, 1), strip = A.offset(6, 3, 1), cage = A.offset(8, 2, 1), exit = A.offset(1, 3, 1), amber = A.offset(4, 0, 3);
        check(on(L -> { hold(L, new ItemStack(Facility.BATTERY_BLOCK)); click(L, bat.north(), Direction.SOUTH); hold(L, ItemStack.EMPTY); return L.getBlockEntity(bat) instanceof BatteryEntity; }), "no battery cabinet");
        hang(red, Direction.SOUTH, Facility.RED_BEACON.asItem());
        hang(strip, Direction.SOUTH, Facility.STRIP_LIGHT.asItem());
        hang(cage, Direction.SOUTH, Facility.CAGED_LIGHT.asItem());
        hang(exit, Direction.SOUTH, Facility.EXIT_SIGN.asItem());
        hang(amber, Direction.UP, Facility.AMBER_BEACON.asItem());
        c.waitTicks(5);
        check(on(L -> ((BatteryEntity) L.getBlockEntity(bat)).lamps()) == 5, "the battery took on " + on(L -> ((BatteryEntity) L.getBlockEntity(bat)).lamps()) + " lights, not 5");
        for (BlockPos p : new BlockPos[]{red, strip, cage, exit, amber}) check(!lit(p), "a light's on with an empty battery");
        on(L -> { ((BatteryEntity) L.getBlockEntity(bat)).charge(BatteryEntity.full() / 2); return 0; });
        c.waitTicks(3);
        for (BlockPos p : new BlockPos[]{red, strip, cage, exit, amber}) check(lit(p), "a light's off with the battery at half: " + at(p));
        check(at(bat).getValue(BatteryBlock.CHARGE) >= 2, "its gauge doesn't show half");
        BlockPos y = A.offset(-3, 1, 1), r = A.offset(-5, 1, 1), g = A.offset(-3, 3, 1), t = A.offset(-5, 3, 1);
        int n = 0;
        for (BlockPos p : new BlockPos[]{y, r, g, t}) {
            SignBlock.Style st = SignBlock.Style.values()[n++];
            String words = SignBlock.READY.stream().filter(w -> w.style() == st).findFirst().orElseThrow().text();
            on(L -> { hold(L, Facility.SIGNS.get(st).with(words)); click(L, p.north(), Direction.SOUTH); hold(L, ItemStack.EMPTY); return 0; });
            c.waitTicks(2);
            check(on(L -> L.getBlockEntity(p) instanceof SignBlock.Entity e && String.join("|", e.lines()).equals(words)), "a " + st + " sign lost its words");
        }
        close();
        use(y, true);
        check(c.computeOnClient(mc -> mc.gui.screen() instanceof SignScreen), "no screen for a sign's words");
        shot("sign_screen");
        c.runOnClient(mc -> ClientPlayNetworking.send(new BoxNet.Sign(y, "ROOM 12|KEEP OUT")));
        close();
        check(on(L -> String.join("|", ((SignBlock.Entity) L.getBlockEntity(y)).lines())).equals("ROOM 12|KEEP OUT"), "a sign can't be written on");
        stand(A.getX() - 3, A.getY(), A.getZ() + 4.5, 180, -8);
        shot("signs");
        server.runCommand("time set 18000");
        stand(A.getX() + 6.5, A.getY(), A.getZ() + 5.5, 180, 0);
        shot("lights");
        server.runCommand("time set 6000");
        use(bat, false);
        check(!lit(red) && !lit(exit), "switched off, the lights burn on");
        on(L -> { L.setBlock(red.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); return 0; });
        c.waitTicks(3);
        check(lit(red) && !lit(strip), "redstone doesn't light the one it's beside");
        on(L -> { L.removeBlock(red.above(), false); return 0; });
        use(bat, false);
        c.waitTicks(2);
        check(lit(red), "it can't be switched on again");
        int was = on(L -> ((BatteryEntity) L.getBlockEntity(bat)).charge());
        c.waitTicks(45);
        check(on(L -> ((BatteryEntity) L.getBlockEntity(bat)).charge()) < was, "it doesn't run down");
        on(L -> { L.removeBlock(bat, false); return 0; });
        c.waitTicks(3);
        check(!lit(red) && !lit(cage), "with no battery the lights burn on");
    }

    /** Shutters, hatches, ducts and grates. */
    private void fittings() {
        // a shutter over a gap three wide and three high
        BlockPos o = A.offset(5, 0, 0);
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(o, o.offset(2, 3, 0))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 3); hold(L, new ItemStack(Facility.SHUTTER_ITEM)); return click(L, o.offset(1, 4, 0), Direction.DOWN); });
        c.waitTicks(3);
        BlockPos m = o.above(3);
        check(on(L -> L.getBlockEntity(m) instanceof ShutterEntity e && e.w() == 3 && e.h() == 3), "the shutter isn't 3 by 3: " + at(m));
        check(on(L -> L.noCollision(new AABB(o).inflate(-.1))), "an open shutter's in the way");
        use(m, false);
        stand(o.getX() + 1.5, o.getY(), o.getZ() + 4.5, 180, -5);
        c.waitTicks(8);
        shot("shutter_half");
        c.waitTicks(60);
        check(open(m) == 0, "it won't come down: " + open(m));
        check(!on(L -> L.noCollision(new AABB(o).inflate(-.1))), "a shut shutter's not in the way");
        check(on(L -> Tough.holds(L.getBlockState(o))), "a creature could break it");
        shot("shutter_shut");
        on(L -> { L.setBlock(m.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); return 0; });
        c.waitTicks(90);
        check(open(m) == 1, "redstone doesn't raise it");
        on(L -> { L.setBlock(m.above(), Blocks.POLISHED_ANDESITE.defaultBlockState(), 3); return 0; });
        c.waitTicks(90);
        check(open(m) == 0, "it stays up without the signal");
        on(L -> { L.removeBlock(o.offset(1, 1, 0), false); return 0; });
        c.waitTicks(2);
        for (BlockPos p : BlockPos.betweenClosed(o, o.offset(2, 3, 0))) { BlockPos q = p.immutable(); check(at(q).isAir(), "part of the shutter's left at " + q); }

        // a hatch: the wheel has to be held
        BlockPos h = A.offset(-4, 1, 4);
        on(L -> { L.setBlock(h.below(), Blocks.AIR.defaultBlockState(), 3); L.setBlock(h, Facility.HATCH.defaultBlockState(), 3); return 0; });
        c.waitTicks(2);
        check(on(L -> { var e = (HatchEntity) L.getBlockEntity(h); e.used(me(L)); return e.motion().want; }), "the wheel won't start");
        c.waitTicks(15);
        check(on(L -> { var e = (HatchEntity) L.getBlockEntity(h); return !e.motion().want && !L.getBlockState(h).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN); }), "let go, the wheel went on turning");
        c.waitTicks(40);
        for (int i = 0; i < 12; i++) { on(L -> { ((HatchEntity) L.getBlockEntity(h)).used(me(L)); return 0; }); c.waitTicks(4); }
        stand(h.getX() + 2.5, h.getY() + 1.2, h.getZ() + 3, 140, 38);
        c.waitTicks(40);
        check(open(h) == 1, "held, it doesn't open: " + open(h));
        shot("hatch_open");
        use(h, false);
        c.waitTicks(80);
        check(open(h) == 0, "it won't shut");
        shot("hatch_shut");
        check(on(L -> Tough.PROOF != null && L.getBlockState(h).is(Tough.PROOF)), "the hatch isn't proof");

        // ducts: a bend and a T, crawled through
        BlockPos d = A.offset(2, 0, 7);
        on(L -> { for (int i = 0; i < 5; i++) L.setBlock(d.east(i), Facility.DUCT.getStateForPlacement(new net.minecraft.world.item.context.BlockPlaceContext(me(L), InteractionHand.MAIN_HAND, new ItemStack(Facility.DUCT), new BlockHitResult(Vec3.atCenterOf(d.east(i)), Direction.EAST, d.east(i), false))), 3);
            L.setBlock(d.offset(2, 0, 1), Facility.DUCT.defaultBlockState(), 3); L.setBlock(d.west(), Facility.GRATE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.WEST), 3); return 0; });
        c.waitTicks(3);
        check(at(d.east(2)).getValue(DuctBlock.OPEN.get(Direction.SOUTH)) && at(d.east(2)).getValue(DuctBlock.OPEN.get(Direction.WEST)) && !at(d.east(2)).getValue(DuctBlock.OPEN.get(Direction.NORTH)), "no T: " + at(d.east(2)));
        check(!at(d.east(1)).getValue(DuctBlock.OPEN.get(Direction.UP)), "a duct's open at the top");
        stand(d.getX() - 2.5, d.getY(), d.getZ() + 3.5, -140, 20);
        shot("ducts");
        net.minecraft.world.InteractionResult[] w = new net.minecraft.world.InteractionResult[1];
        BlockPos q = d.west();
        for (int i = 0; i < 4; i++) {
            check(!on(L -> DuctBlock.mouth(L, q, Direction.WEST)), "it's open with " + (4 - i) + " screws in");
            on(L -> { hold(L, new ItemStack(net.lal.backrooms.level1.Level1Items.CROWBAR)); w[0] = L.getBlockState(q).useItemOn(me(L).getMainHandItem(), L, me(L), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(q), Direction.WEST, q, false)); hold(L, ItemStack.EMPTY); return 0; });
        }
        check(at(q).getValue(GrateBlock.SCREWS) == 0, "the crowbar left screws in");
        use(q, false);
        check(at(q).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN), "unscrewed, it won't open");
        shot("grate_open");
        server.runCommand("gamemode survival @p");
        stand(d.getX() - 1.5, d.getY(), d.getZ() + .5, -90, 0);
        c.getInput().holdKey(o2 -> o2.keyShift);
        c.waitTicks(4);
        c.getInput().holdKey(o2 -> o2.keyUp);
        c.waitTicks(70);
        c.getInput().releaseKey(o2 -> o2.keyUp);
        c.getInput().releaseKey(o2 -> o2.keyShift);
        double x = on(L -> me(L).getX());
        shot("in_the_duct");
        server.runCommand("gamemode creative @p");
        check(x > d.getX() + .8, "they can't crawl in: x " + x + " of " + d.getX());
    }

    private void cards() {
        BlockPos r = A.offset(4, 1, 1), pad = A.offset(5, 1, 1), prog = A.offset(-3, 0, 2);
        hang(r, Direction.SOUTH, Facility.READER.asItem());
        on(L -> { L.setBlock(prog, Facility.PROGRAMMER.defaultBlockState(), 3); hold(L, new ItemStack(Facility.CARDS.get(0), 3)); return 0; });
        use(prog, false);
        check(c.computeOnClient(mc -> mc.gui.screen() instanceof net.lal.backrooms.facility.client.CardScreen), "the programmer's screen didn't open");
        c.takeScreenshot(TestScreenshotOptions.of("card_programmer").withSize(1280, 720).withDestinationDir(Path.of("/home/user/tools-run/shots/doors")).disableCounterPrefix());
        c.runOnClient(mc -> ClientPlayNetworking.send(new BoxNet.Card(prog, 2, "Night shift", "Pump house")));
        c.waitTicks(3); close();
        ItemStack two = on(L -> { for (int i = 0; i < 36; i++) { ItemStack s = me(L).getInventory().getItem(i); if (s.is(Facility.CARDS.get(2))) return s.copy(); } return ItemStack.EMPTY; });
        check(!two.isEmpty() && Keycard.base(two).equals("Pump house") && two.getHoverName().getString().equals("Night shift"), "the card wasn't written: " + two);
        check("card".equals(guard()), "the door opens by hand though there's a reader");
        on(L -> { hold(L, two.copy()); return 0; });
        use(r, false);
        c.waitTicks(45);
        check(open(A) == 1, "the card didn't open it");
        c.waitTicks(170);
        check(open(A) == 0, "it didn't shut again");
        // a higher level wanted
        on(L -> { hold(L, ItemStack.EMPTY); return 0; });
        use(r, true);
        check(c.computeOnClient(mc -> mc.gui.screen() instanceof net.lal.backrooms.facility.client.ReaderScreen), "the reader's screen didn't open");
        key(r, ReaderEntity.UP); key(r, ReaderEntity.UP);
        c.takeScreenshot(TestScreenshotOptions.of("card_reader").withSize(1280, 720).withDestinationDir(Path.of("/home/user/tools-run/shots/doors")).disableCounterPrefix());
        close();
        check(on(L -> ((ReaderEntity) L.getBlockEntity(r)).least()) == 3, "it isn't set to level 3");
        on(L -> { hold(L, two.copy()); return 0; });
        use(r, false); c.waitTicks(30);
        check(open(A) == 0, "a level 2 card opened a level 3 reader");
        key(r, ReaderEntity.DOWN); close();
        // somebody else's card
        ItemStack theirs = Keycard.make(5, UUID.randomUUID(), "Somebody", "", "");
        on(L -> { hold(L, theirs.copy()); return 0; });
        use(r, false); c.waitTicks(30);
        check(open(A) == 0, "a stranger's card opened it");
        use(r, true); close();
        use(r, false); c.waitTicks(45);
        check(open(A) == 1, "added, their card still doesn't work");
        c.waitTicks(170);
        // a card and then a code
        hang(pad, Direction.SOUTH, Facility.KEYPAD.asItem());
        use(pad, false);
        for (String s : new String[]{"4821", "4821"}) { for (char q : s.toCharArray()) key(pad, q - '0'); key(pad, KeypadEntity.ENTER); }
        close();
        key(r, ReaderEntity.BOTH); close();
        use(pad, false); for (char q : "4821".toCharArray()) key(pad, q - '0'); key(pad, KeypadEntity.ENTER); close(); c.waitTicks(25);
        check(open(A) == 0, "the code alone opened it");
        on(L -> { hold(L, two.copy()); return 0; });
        use(r, false); c.waitTicks(25);
        check(open(A) == 0, "the card alone opened it");
        use(pad, false); for (char q : "4821".toCharArray()) key(pad, q - '0'); key(pad, KeypadEntity.ENTER); close(); c.waitTicks(45);
        check(open(A) == 1, "card and code together didn't open it");
        stand(A.getX() + 5, A.getY(), A.getZ() + 3, 180, 8);
        shot("reader_and_keypad");
    }

    /** What a hand gets told at the front. */
    private String guard() { on(L -> { hold(L, ItemStack.EMPTY); return 0; }); use(A, false); c.waitTicks(30); return open(A) == 0 ? "card" : "open"; }

    /** The Lodger goes through a duct in a wall, but not past a grate that's screwed on. */
    private void lodger() {
        BlockPos in = A.offset(4, 5, 1), out = A.offset(4, 5, -1);
        on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(A.offset(-10, 6, -7), A.offset(14, 6, 7))) L.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(A.offset(-10, 0, 0), A.offset(14, 5, 0))) L.setBlock(p, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
            for (int z = 1; z >= -1; z--) L.setBlock(A.offset(4, 5, z), Facility.DUCT.defaultBlockState(), 3);
            L.setBlock(out.north(), Facility.GRATE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.NORTH), 3);
            return 0;
        });
        server.runCommand("gamemode survival @p");
        server.runCommand("effect give @p minecraft:resistance 600 4 true");
        stand(A.getX() + 4.5, A.getY(), A.getZ() - 4, 180, 0);
        java.util.function.Supplier<Integer> go = () -> on(L -> {
            for (var e : L.getEntities(net.lal.backrooms.lodger.LodgerEntities.LODGER, e -> true)) e.discard();
            var e = new net.lal.backrooms.lodger.LodgerEntity(net.lal.backrooms.lodger.LodgerEntities.LODGER, L);
            e.setPos(in.getX() + .5, in.getY(), in.getZ() + 2.5);
            L.addFreshEntity(e);
            return e.getId();
        });
        int a = go.get();
        c.waitTicks(20);
        on(L -> { ((net.lal.backrooms.lodger.LodgerEntity) L.getEntity(a)).setState(net.lal.backrooms.lodger.LodgerEntity.CREEP); return 0; });
        c.waitTicks(140);
        check(on(L -> !(L.getEntity(a) instanceof net.lal.backrooms.lodger.LodgerEntity e) || e.ducts == 0), "it got into a duct with its grate screwed on");
        on(L -> { L.setBlock(out.north(), L.getBlockState(out.north()).setValue(GrateBlock.SCREWS, 0).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, true), 3); return 0; });
        int b = go.get();
        c.waitTicks(20);
        on(L -> { ((net.lal.backrooms.lodger.LodgerEntity) L.getEntity(b)).setState(net.lal.backrooms.lodger.LodgerEntity.CREEP); return 0; });
        String r = "";
        for (int i = 0; i < 90; i++) {
            c.waitTicks(5);
            r = on(L -> L.getEntity(b) instanceof net.lal.backrooms.lodger.LodgerEntity e ? e.ducts + " " + e.position() + " state " + e.state() + " health " + e.getHealth() : "gone");
            if (r.startsWith("1") && on(L -> L.getEntity(b).getZ()) < A.getZ() - 1.5) break;
        }
        String at = r;
        check(on(L -> L.getEntity(b) instanceof net.lal.backrooms.lodger.LodgerEntity e && e.ducts > 0 && e.getZ() < A.getZ() - 1), "it didn't come through the duct: " + at);
        on(L -> { L.getEntity(b).discard(); for (BlockPos p : BlockPos.betweenClosed(A.offset(-10, 6, -7), A.offset(14, 6, 7))) L.removeBlock(p, false); return 0; });
        server.runCommand("effect clear @p");
        server.runCommand("gamemode creative @p");
    }

    /** Cameras and their screens. */
    private void cameras() {
        BlockPos cam = A.offset(-6, 3, -1), two = A.offset(10, 4, -4), m = A.offset(6, 1, 1);
        on(L -> {
            for (int i = 0; i < 9; i++) L.setBlock(A.offset(-7 + i * 2, 0, -5), (i % 3 == 0 ? Blocks.BOOKSHELF : i % 3 == 1 ? Blocks.OAK_FENCE : Blocks.LANTERN).defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(A.offset(8, 5, -6), A.offset(12, 5, -2))) L.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) L.setBlock(m.offset(x, y, 0), Facility.MONITOR.defaultBlockState(), 3);
            for (int x = 0; x < 2; x++) L.setBlock(m.offset(4 + x, 0, 0), Facility.MONITOR.defaultBlockState(), 3);
            return 0;
        });
        hang(cam, Direction.NORTH, Facility.WATCH.asItem());
        hang(two, Direction.DOWN, Facility.WATCH.asItem());
        link(m.above(), cam);
        check(on(L -> ((MonitorEntity) L.getBlockEntity(m.above())).cams().size()) == 1, "a camera can't be linked to a screen");
        link(two, m.above());
        for (int y = 0; y < 2; y++) for (int x = 0; x < 2; x++) link(m.offset(x, y, 0), m.offset(x + 1, y, 0));
        for (int x = 0; x < 3; x++) link(m.offset(x, 0, 0), m.offset(x, 1, 0));
        // the last joins undo what the first made (a pair already joined comes apart), so say it plainly
        on(L -> { for (int x = 0; x < 3; x++) for (int y = 0; y < 2; y++) ((MonitorEntity) L.getBlockEntity(m.offset(x, y, 0))).one(true); return 0; });
        c.waitTicks(3);
        var w = on(L -> { var q = ((MonitorEntity) L.getBlockEntity(m.offset(2, 0, 0))).wall(); return q.w() + "x" + q.h() + " " + q.mind().getBlockPos().equals(m.above()) + " " + q.mind().cams().size(); });
        check(w.equals("3x2 true 2"), "six screens made one are " + w);
        link(m.offset(4, 0, 0), two);
        on(L -> { ((MonitorEntity) L.getBlockEntity(m.offset(5, 0, 0))).cams().add(new BlockPos(9000, 100, 9000)); ((MonitorEntity) L.getBlockEntity(m.offset(5, 0, 0))).one(false); return 0; });
        String[] who = {"summon zombie %d %d %d {NoAI:1b,PersistenceRequired:1b}", "summon cow %d %d %d {NoAI:1b,PersistenceRequired:1b}"};
        server.runCommand(String.format(Locale.ROOT, who[0], A.getX() - 5, A.getY(), A.getZ() - 4));
        server.runCommand(String.format(Locale.ROOT, who[1], A.getX() - 3, A.getY(), A.getZ() - 5));
        server.runCommand(String.format(Locale.ROOT, who[0], A.getX() + 10, A.getY(), A.getZ() - 6));
        use(m, false);
        check(on(L -> ((MonitorEntity) L.getBlockEntity(m.above())).shown(L.getGameTime())) == 0, "a click doesn't go on to the next camera");
        stand(m.getX() + 2.6, m.getY() - 1, m.getZ() + 5, 180, 2);
        c.waitTicks(60);
        long made = net.lal.backrooms.facility.client.Feeds.made;
        check(made > 3, "no pictures: " + made);
        check(net.lal.backrooms.facility.client.Feeds.live == 2, "live: " + net.lal.backrooms.facility.client.Feeds.live);
        shot("monitors");
        stand(m.getX() + 1.5, m.getY() - .6, m.getZ() + 2.3, 180, 0);
        c.waitTicks(20);
        check(net.lal.backrooms.facility.client.Feeds.figures > 20, "nobody on camera: " + net.lal.backrooms.facility.client.Feeds.figures);
        shot("monitor_big");
        long n0 = net.lal.backrooms.facility.client.Feeds.made, w0 = net.lal.backrooms.facility.client.Feeds.workerNanos, m0 = net.lal.backrooms.facility.client.Feeds.mainNanos;
        c.waitTicks(200);
        long n = net.lal.backrooms.facility.client.Feeds.made - n0;
        System.out.printf(Locale.ROOT, "[facility] cameras: %d pictures in 200 ticks from %d cameras; %.1f ms of the worker each; %.3f ms of the main thread a tick%n", n, net.lal.backrooms.facility.client.Feeds.live,
                (net.lal.backrooms.facility.client.Feeds.workerNanos - w0) / 1e6 / Math.max(1, n), (net.lal.backrooms.facility.client.Feeds.mainNanos - m0) / 1e6 / 200);
        c.runOnClient(mc -> mc.player.setYRot(0));
        c.waitTicks(20);
        long q0 = net.lal.backrooms.facility.client.Feeds.made;
        c.waitTicks(40);
        check(net.lal.backrooms.facility.client.Feeds.made - q0 <= 1, "pictures are made with nobody looking");
        use(m, true);
        check(on(L -> ((MonitorEntity) L.getBlockEntity(m.above())).round()), "they won't come round by themselves");
        use(cam, false);
        check(!on(L -> ((WatchEntity) L.getBlockEntity(cam)).pans()), "a camera won't stop panning");
        stand(cam.getX() + 2.5, cam.getY() - 2.4, cam.getZ() - 3, 40, -18);
        shot("camera");
        server.runCommand("kill @e[type=!player]");
    }

    /** Intercoms: a line between two rooms. */
    private void intercoms() {
        BlockPos a = A.offset(4, 1, 1), b = B.offset(4, 1, 1), far = B.offset(8, 1, 1);
        for (BlockPos p : new BlockPos[]{a, b, far}) hang(p, Direction.SOUTH, Facility.TALK.asItem());
        link(a, b);
        check(on(L -> ((TalkEntity) L.getBlockEntity(a)).others().size()) == 1, "two won't go on one line");
        stand(a.getX() + .5, A.getY(), a.getZ() + 1.8, 180, 0);
        java.util.function.Function<BlockPos, java.util.List<String>> said = p -> on(L -> java.util.List.copyOf(((TalkEntity) L.getBlockEntity(p)).said));
        c.runOnClient(mc -> mc.player.connection.sendChat("anyone there"));
        c.waitTicks(8);
        check(said.apply(b).isEmpty(), "it picks up with nobody holding it");
        use(a, false);
        check(at(a).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "held, its light's off");
        shot("intercom");
        c.runOnClient(mc -> mc.player.connection.sendChat("door four is open"));
        c.waitTicks(8);
        check(said.apply(b).equals(java.util.List.of("door four is open")), "the other end said " + said.apply(b));
        check(said.apply(far).isEmpty(), "one that's not on the line said it too");
        c.waitTicks(245);
        check(!at(a).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "the line stays open");
        link(far, a);
        check(on(L -> ((TalkEntity) L.getBlockEntity(b)).others().size()) == 2, "a third won't join the line");
    }

    /** A frame of somebody's own round an opening, its panels in. Its bottom left block. */
    private BlockPos frame(BlockPos at, int w, int h, FrameEntity.Way way, DoorKind.Style style) {
        on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(w + 2, h + 2, 18))) L.setBlock(p, (p.getY() < at.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, 0, 0), at.offset(w + 2, h + 2, 0))) if (p.getX() < at.getX() || p.getX() >= at.getX() + w || p.getY() >= at.getY() + h) L.setBlock(p, block("steel_bulkhead").defaultBlockState(), 2);
            for (int u = 0; u < w; u++) L.setBlock(at.offset(u, -1, 0), block("steel_bulkhead").defaultBlockState(), 2);
            L.setBlock(at.offset(w, 1, 0), Facility.FRAME_CONTROL.defaultBlockState(), 3);
            FrameControl.Entity e = (FrameControl.Entity) L.getBlockEntity(at.offset(w, 1, 0));
            e.look(way, style);
            return 0;
        });
        c.waitTicks(2);
        return at.offset(w, 1, 0);
    }

    private void press(BlockPos p, ItemStack st) {
        on(L -> { ServerPlayer m = me(L); m.setItemInHand(InteractionHand.MAIN_HAND, st); var h = new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false); if (st.isEmpty()) L.getBlockState(p).useWithoutItem(L, m, h); else L.getBlockState(p).useItemOn(st, L, m, InteractionHand.MAIN_HAND, h); return 0; });
        c.waitTicks(2);
    }

    /** Doors in frames of somebody's own size. */
    private void frames() {
        BlockPos at = new BlockPos(700, 120, 600);
        server.runCommand("gamemode survival @p");
        stand(at.getX() + 2.5, at.getY(), at.getZ() + 6, 180, -10);
        BlockPos k = frame(at, 5, 5, FrameEntity.Way.SIDEWAYS, DoorKind.Style.BOLTED);
        stand(at.getX() + 2.5, at.getY(), at.getZ() + 6, 180, -10);
        ItemStack plates = new ItemStack(block("steel_plate").asItem(), 20);
        press(k, plates);
        check(at(at).isAir() && on(L -> ((FrameControl.Entity) L.getBlockEntity(k)).plates()) == 20, "20 plates were enough for 25 blocks");
        press(k, new ItemStack(block("steel_plate").asItem(), 20));
        check(on(L -> L.getBlockEntity(at) instanceof FrameEntity e && e.w() == 5 && e.h() == 5), "no panels in a 5 by 5 frame: " + at(at));
        check(on(L -> me(L).getMainHandItem().getCount()) == 15, "it took more plates than it needed");
        check(on(L -> !L.noCollision(new AABB(at.offset(2, 2, 0)).inflate(-.2)) && Tough.holds(L.getBlockState(at))), "shut, it can be walked through");
        shot("frame_5x5_shut");
        press(k, ItemStack.EMPTY);
        c.waitTicks(48);
        shot("frame_5x5_half");
        double half = open(at);
        check(half > .1 && half < .95, "half way it's at " + half);
        c.waitTicks(60);
        check(open(at) == 1 && on(L -> L.noCollision(new AABB(at.offset(2, 2, 0)).inflate(-.1))), "open, it's in the way: " + open(at));
        on(L -> { L.setBlock(k.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); return 0; });
        // the redstone block isn't proof: that breaks the frame, and it all comes down
        c.waitTicks(30);
        check(at(at).isAir(), "the frame's broken and the panels are still up");
        int back = on(L -> L.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(12)).stream().filter(e -> e.getItem().is(block("steel_plate").asItem())).mapToInt(e -> e.getItem().getCount()).sum());
        check(back == 25, "of the door's 25 plates there are " + back);
        server.runCommand("kill @e[type=item]");
        server.runCommand("gamemode creative @p");
        // too small, too big, a hole in it
        for (int[] z : new int[][]{{4, 6, 0}, {17, 5, 1}, {6, 13, 2}}) {
            BlockPos q = frame(at, z[0], z[1], FrameEntity.Way.LIFT, DoorKind.Style.BLAST);
            check(on(L -> FrameControl.find(L, q, Direction.SOUTH)) instanceof String, "a " + z[0] + " by " + z[1] + " opening's taken");
            on(L -> { for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(20, 16, 8))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 2); return 0; });
        }
        // every way of opening, and every style
        int[][] sizes = {{7, 5}, {8, 7}, {9, 6}, {16, 12}};
        for (int i = 0; i < 4; i++) {
            FrameEntity.Way way = FrameEntity.Way.values()[(i + 1) % 4];
            int w = sizes[i][0], h = sizes[i][1];
            BlockPos q = frame(at, w, h, way, DoorKind.Style.values()[i]);
            stand(at.getX() + w / 2.0, at.getY(), at.getZ() + 3 + w * .72, 180, -h * 1.6f);
            press(q, new ItemStack(block("steel_plate").asItem()));
            check(on(L -> L.getBlockEntity(at) instanceof FrameEntity e && e.w() == w && e.h() == h), "no " + w + " by " + h + " " + way);
            c.waitTicks(5);
            shot("frame_" + way.name().toLowerCase(Locale.ROOT) + "_shut");
            if (way == FrameEntity.Way.TWO_STAGE) {
                BlockPos d = at.offset(w / 2, 0, 0);
                use(d, false);
                c.waitTicks(40);
                check(on(L -> L.noCollision(new AABB(d).inflate(-.1)) && !L.noCollision(new AABB(d.east()).inflate(-.1))), "the small door won't open by itself");
                shot("frame_two_stage_small");
            }
            press(q, ItemStack.EMPTY);
            c.waitTicks((int) (26 + (way == FrameEntity.Way.SPLIT ? h / 2.0 : way == FrameEntity.Way.SIDEWAYS ? w / 2.0 : h) * 11) + (way == FrameEntity.Way.TWO_STAGE ? 20 : 0));
            shot("frame_" + way.name().toLowerCase(Locale.ROOT) + "_half");
            c.waitTicks(260);
            check(open(at) == 1, way + " won't open: " + open(at));
            check(on(L -> L.noCollision(new AABB(at.offset(1, 0, 0)).minmax(new AABB(at.offset(w - 2, h - 1, 0))).inflate(-.1))), way + ": something's in the way when it's open");
            on(L -> { for (BlockPos p : BlockPos.betweenClosed(at.offset(-3, 0, 0), at.offset(w + 2, h + 2, 0))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 2); return 0; });
            server.runCommand("kill @e[type=item]");
        }
        stand(A.getX() + 1, A.getY(), A.getZ() + 5, 180, 0);
    }

    /** The containment cell: from the kit, what it asks for, what it keeps in, the reports. */
    private void cell() {
        BlockPos at = new BlockPos(760, 100, 600);
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, -1, -14), at.offset(8, -1, 8))) L.setBlock(p, Blocks.STONE.defaultBlockState(), 2); return 0; });
        stand(at.getX() + .5, at.getY(), at.getZ() + 5, 180, 20);
        server.runCommand("gamemode survival @p");
        // the kit wants its materials
        java.util.function.Supplier<Boolean> up = () -> on(L -> {
            ServerPlayer m = me(L);
            var u = new net.minecraft.world.item.context.UseOnContext(L, m, InteractionHand.MAIN_HAND, m.getMainHandItem(), new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, .5, 0), Direction.UP, at.below(), false));
            return m.getMainHandItem().useOn(u).consumesAction();
        });
        on(L -> { me(L).getInventory().clearContent(); me(L).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Facility.CELL_KIT)); return 0; });
        check(!up.get() && at(at).isAir(), "the kit built a cell out of nothing");
        int had = on(L -> { int n = 0; for (var e : CellKit.needs().entrySet()) for (int k = e.getValue(); k > 0; k -= 64) { me(L).getInventory().add(new ItemStack(e.getKey(), Math.min(64, k))); n += Math.min(64, k); } return n; });
        System.out.println("[facility] the cell kit takes " + CellKit.needs());
        on(L -> { for (int y = 0; y < 1; y++) L.setBlock(at.offset(0, y, 3), Blocks.STONE.defaultBlockState(), 2); return 0; });
        stand(at.getX() + .5, at.getY() + 1, at.getZ() + 3.4, 180, 40);
        shot("cell_kit_outline");
        on(L -> { for (int y = 0; y < 1; y++) L.setBlock(at.offset(0, y, 3), Blocks.AIR.defaultBlockState(), 2); return 0; });
        check(up.get(), "the kit won't build with all of it");
        c.waitTicks(3);
        check(on(L -> { int n = 0; for (var e : CellKit.needs().keySet()) n += me(L).getInventory().countItem(e); return n; }) == 0, "it didn't take what it's made of (" + had + ")");
        check(on(L -> me(L).getInventory().countItem(Facility.CELL_KIT)) == 0, "the kit's still there");
        server.runCommand("gamemode creative @p");
        CellKit.Spot s = new CellKit.Spot(at.offset(-3, 0, 0), Direction.NORTH, true);
        BlockPos control = at.offset(-2, 2, -6);
        java.util.function.Supplier<CellEntity> cell = () -> on(L -> { CellEntity e = (CellEntity) L.getBlockEntity(control); if (e != null) e.look(); return e; });
        check(cell.get() != null, "no control in it: " + at(control));
        check(cell.get().missing().equals(java.util.EnumSet.of(CellEntity.Need.LOCK)), "before there's a code it lacks " + cell.get().missing());
        stand(at.getX() + .5, at.getY() + 1, at.getZ() - 6.5, 90, 0);
        c.waitTicks(5);
        shot("cell_control_no_code");
        on(L -> { ((KeypadEntity) L.getBlockEntity(at.offset(1, 2, -3))).keep("4821"); return 0; });
        check(cell.get().sealed(), "all in place, it lacks " + cell.get().missing());
        // one thing out at a time
        Object[][] out = {{at.offset(0, 4, -7), CellEntity.Need.LIGHT}, {at.offset(-2, 4, -9), CellEntity.Need.CAMERA}, {at.offset(-3, 2, -8), CellEntity.Need.WALLS}};
        for (Object[] o : out) {
            BlockPos p = (BlockPos) o[0];
            BlockState b = at(p);
            on(L -> { L.setBlock(p, Blocks.AIR.defaultBlockState(), 2); return 0; });
            check(cell.get().missing().contains(o[1]), "without its " + o[1] + " (" + b + ") it's missing " + cell.get().missing());
            on(L -> { L.setBlock(p, b, 2); return 0; });
        }
        check(cell.get().sealed(), "put back, it lacks " + cell.get().missing());
        c.waitTicks(5);
        shot("cell_control_sealed");
        stand(at.getX() + 7.5, at.getY(), at.getZ() + 5.5, 145, -8);
        shot("cell_outside");
        on(L -> { for (int x = 5; x < 7; x++) L.setBlock(at.offset(x, 0, -7), Blocks.STONE.defaultBlockState(), 2); return 0; });
        stand(at.getX() + 6.5, at.getY() + 1, at.getZ() - 6.5, 90, 4);
        // what it keeps, and what it doesn't
        Vec3 mid = Vec3.atBottomCenterOf(at.offset(0, 1, -7));
        String[] kinds = {"smiler", "animation", "bacteria", "still_life", "partygoer", "momoling"};
        for (String k : kinds) {
            server.runCommand(String.format(Locale.ROOT, "summon backrooms:%s %.1f %.1f %.1f", k, mid.x, mid.y, mid.z));
            c.waitTicks(3);
            var e = on(L -> cell.get() == null ? null : cell.get().inside(L).stream().findFirst().orElse(null));
            check(e != null, "no " + k + " in it");
            if (e == null) continue;
            check(cell.get().held() == 1, k + " isn't counted");
            on(L -> { e.teleportTo(at.getX() + 6.5, at.getY(), at.getZ() + 3.5); e.discard(); return 0; });
            check(on(L -> !e.isRemoved() && cell.get().inside(L).contains(e)), k + " got out of it");
            if (k.equals("smiler")) { on(L -> { ((net.lal.backrooms.level1.SmilerEntity) e).vanish(); return 0; }); c.waitTicks(20); check(!e.isRemoved(), "the smiler vanished out of it"); }
            if (k.equals("animation") || k.equals("partygoer")) { stand(at.getX() + 5.6, at.getY() + 1, at.getZ() - 6.5, 90, 0); shot("cell_window_" + k); }
            server.runCommand("kill @e[type=backrooms:" + k + "]");
            c.waitTicks(25);
            server.runCommand("kill @e[type=item]");
            check(on(L -> cell.get().inside(L).isEmpty()), "/kill doesn't get " + k + " out of it");
        }
        check(on(L -> { var z = new net.lal.backrooms.level1.SmilerEntity(net.lal.backrooms.level1.Level1Entities.SMILER, L); z.setPos(at.getX() + 5.5, at.getY(), at.getZ() + 3.5); L.addFreshEntity(z); z.discard(); return z.isRemoved(); }), "outside the cell, a smiler can't leave either");
        // Momo: there while she's watched, gone when she isn't
        server.runCommand(String.format(Locale.ROOT, "summon backrooms:momo %.1f %.1f %.1f", mid.x, mid.y, mid.z));
        stand(at.getX() + .5, at.getY(), at.getZ() + 6, 0, 0);
        c.waitTicks(45);
        check(on(L -> cell.get().inside(L).isEmpty()), "Momo's still in it with nobody looking");
        // the report
        BlockPos pc = at.offset(6, 0, 2);
        on(L -> { L.setBlock(pc, net.lal.backrooms.rdd.RddResearch.RESEARCH_COMPUTER.defaultBlockState(), 3); return 0; });
        stand(at.getX() + 5.5, at.getY(), at.getZ() + 4.5, 180, 30);
        press(pc, new ItemStack(net.minecraft.world.item.Items.PAPER, 2));
        check(on(L -> me(L).getMainHandItem().getCount()) == 2, "it took paper with nothing to write about");
        server.runCommand(String.format(Locale.ROOT, "summon backrooms:animation %.1f %.1f %.1f", mid.x, mid.y, mid.z));
        c.waitTicks(3);
        cell.get();
        press(pc, new ItemStack(net.minecraft.world.item.Items.PAPER, 2));
        c.waitTicks(net.lal.backrooms.rdd.RddConfig.get().researchSeconds * 20 + 10);
        int doc = net.lal.backrooms.rdd.CellReports.kind("animation");
        check(on(L -> { for (int i = 0; i < me(L).getInventory().getContainerSize(); i++) { ItemStack t = me(L).getInventory().getItem(i); if (t.is(net.lal.backrooms.rdd.Rdd.DOCUMENT_ITEM) && java.util.Objects.equals(t.get(net.lal.backrooms.rdd.Rdd.DOCUMENT), doc)) return true; } return false; }), "no report on the animation");
        for (String k : net.lal.backrooms.rdd.CellReports.kinds()) {
            check(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", k)), "a report on " + k + ", which isn't a creature");
            check(net.lal.backrooms.rdd.RddDocs.get(net.lal.backrooms.rdd.CellReports.kind(k)).pages().size() >= 1, "nothing in the report on " + k);
        }
        // the log knows who opened the door
        BlockPos outer = at.offset(-1, 1, 0);
        on(L -> { L.getBlockState(outer).useWithoutItem(L, me(L), new BlockHitResult(Vec3.atCenterOf(outer), Direction.SOUTH, outer, false)); return 0; });
        c.waitTicks(5);
        List<String> log = cell.get().log();
        check(log.stream().anyMatch(q -> q.contains("\tdoor\t")) && log.stream().anyMatch(q -> q.contains("\tin\t")) && log.stream().anyMatch(q -> q.contains("\tout\t")) && log.stream().anyMatch(q -> q.contains("\tsealed\t")), "the log's " + log);
        server.runCommand("kill @e[type=!player]");
        stand(A.getX() + 1, A.getY(), A.getZ() + 5, 180, 0);
    }
}
