package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.BoxBlock;
import net.lal.backrooms.facility.BoxEntity;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.DoorConfig;
import net.lal.backrooms.facility.DoorEntity;
import net.lal.backrooms.facility.DoorItem;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.Facility;
import net.lal.backrooms.facility.KeypadEntity;
import net.lal.backrooms.facility.client.BoxRenderer;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The panel, the keypad and the linking tool: joining, locking, codes set and tried, the lockout, the way out from inside, who may break what, and that a code is never told to a client. */
public class DoorBoxesClientTest implements FabricClientGameTest {
    private static final BlockPos AT = new BlockPos(400, 120, 400);
    private static final String CODE = "73194";
    private ClientGameTestContext c;
    private TestServerContext server;

    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }
    private <T> T on(Function<ServerLevel, T> f) { return server.computeOnServer(s -> f.apply(s.overworld())); }
    private static ServerPlayer me(ServerLevel L) { return L.getServer().getPlayerList().getPlayers().getFirst(); }
    private static DoorEntity door(ServerLevel L) { return (DoorEntity) L.getBlockEntity(AT); }
    private double open() { return on(L -> door(L).motion().at); }

    /** Puts a thing on the wall by hand; {@code p} is where it goes. */
    private void hang(BlockPos p, Direction f, net.minecraft.world.item.Item i) {
        check(on(L -> {
            ServerPlayer m = me(L);
            m.setShiftKeyDown(false);
            m.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i));
            BlockPos w = p.relative(f.getOpposite());
            i.useOn(new UseOnContext(m, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(w).relative(f, .5), f, w, false)));
            m.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return L.getBlockEntity(p) instanceof BoxEntity;
        }), "it can't be put on the wall at " + p);
    }

    private void use(BlockPos p, boolean sneak) {
        on(L -> { ServerPlayer m = me(L); m.setShiftKeyDown(sneak); L.getBlockState(p).useWithoutItem(L, m, new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false)); m.setShiftKeyDown(false); return 0; });
        c.waitTicks(3);
    }

    /** Presses buttons as the screen does. */
    private void type(BlockPos p, String s) {
        for (char q : s.toCharArray()) { int k = q == 'E' ? KeypadEntity.ENTER : q == 'C' ? KeypadEntity.CLEAR : q - '0'; c.runOnClient(mc -> ClientPlayNetworking.send(new BoxNet.Key(p, k))); c.waitTick(); }
        c.waitTicks(2);
    }

    private void shut() { on(L -> door(L).ask(false, DoorEntity.By.OTHER)); c.waitTicks(60); check(open() == 0, "it didn't shut"); }
    private void close() { c.waitTicks(2); c.runOnClient(mc -> { if (mc.gui.screen() != null) mc.gui.setScreen(null); }); c.waitTicks(2); }
    private String lamp(BlockPos p) { return c.computeOnClient(mc -> BoxRenderer.lamp((BoxEntity) mc.level.getBlockEntity(p), mc.level.getGameTime() / 10 * 10)); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            server = sp.getServer();
            for (String s : new String[]{"time set 6000", "gamerule spawn_mobs false", "gamemode creative @p", String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 5", AT.getX() + 1., AT.getY(), AT.getZ() + 3.5)}) server.runCommand(s);
            c.waitTicks(20);
            on(L -> {
                for (BlockPos p : BlockPos.betweenClosed(AT.offset(-12, -1, -10), AT.offset(14, 7, 10))) L.setBlock(p, (p.getY() < AT.getY() ? Blocks.STONE : p.getZ() == AT.getZ() ? Blocks.POLISHED_ANDESITE : Blocks.AIR).defaultBlockState(), 2);
                return DoorItem.put(L, AT, Direction.SOUTH, DoorKind.of("bolted_2x2"), new ItemStack(Facility.door(DoorKind.of("bolted_2x2"))));
            });
            server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 5", AT.getX() + 1., AT.getY(), AT.getZ() + 3.5));
            c.waitTicks(5);
            BlockPos panel = AT.offset(4, 1, 1), pad = AT.offset(-3, 1, 1), back = AT.offset(4, 1, -1), backPad = AT.offset(-3, 1, -1), far = AT.offset(11, 1, 1);

            // a panel: joined by itself, works the door, locks it
            hang(panel, Direction.SOUTH, Facility.PANEL.asItem());
            hang(back, Direction.NORTH, Facility.PANEL.asItem());
            check(on(L -> ((BoxEntity) L.getBlockEntity(panel)).door() == door(L) && ((BoxEntity) L.getBlockEntity(back)).door() == door(L)), "a panel didn't join itself to the door");
            c.waitTicks(3);
            check(lamp(panel).equals("lamp_r"), "shut, its light is " + lamp(panel));
            use(panel, false);
            c.waitTicks(3);
            check(lamp(panel).equals("lamp_a"), "moving, its light is " + lamp(panel));
            c.waitTicks(50);
            check(open() == 1 && lamp(panel).equals("lamp_g"), "the panel didn't open it: " + open() + " " + lamp(panel));
            use(panel, false);
            c.waitTicks(60);
            check(open() == 0, "the panel didn't shut it");
            use(panel, true);
            check(on(L -> door(L).locked()), "sneaking with an empty hand didn't lock it");
            use(panel, false);
            use(back, false);
            c.waitTicks(20);
            check(open() == 0, "it opened though it's locked");
            use(back, true);
            check(!on(L -> door(L).locked()), "it can't be unlocked from the other side");
            // redstone at the panel
            on(L -> L.setBlock(panel.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
            c.waitTicks(60);
            check(open() == 1, "power at the panel didn't open it");
            on(L -> L.removeBlock(panel.above(), false));
            c.waitTicks(60);
            check(open() == 0, "it didn't shut when the panel's power went");
            // too far to join itself; the linking tool does it
            hang(far, Direction.SOUTH, Facility.PANEL.asItem());
            check(on(L -> ((BoxEntity) L.getBlockEntity(far)).door() == null), "a panel seven blocks off joined itself");
            on(L -> { ServerPlayer m = me(L); ItemStack t = new ItemStack(Facility.LINK_TOOL); m.setItemInHand(InteractionHand.MAIN_HAND, t); for (BlockPos p : new BlockPos[]{far, AT}) t.getItem().useOn(new UseOnContext(m, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false))); m.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); return 0; });
            check(on(L -> ((BoxEntity) L.getBlockEntity(far)).door() == door(L)), "the linking tool didn't join it");

            // the keypad: until it has a code the door is as any other
            hang(pad, Direction.SOUTH, Facility.KEYPAD.asItem());
            check(on(L -> ((BoxEntity) L.getBlockEntity(pad)).door() == door(L) && me(L).getUUID().equals(((KeypadEntity) L.getBlockEntity(pad)).owner())), "the keypad isn't joined, or isn't mine");
            use(pad, false);
            check(screen(), "no screen opened");
            shot("keypad_new");
            type(pad, "12E");
            check(!on(L -> ((KeypadEntity) L.getBlockEntity(pad)).ready()), "it took a code of two digits");
            type(pad, CODE + "E" + "99999E");
            check(!on(L -> ((KeypadEntity) L.getBlockEntity(pad)).ready()), "it took two codes that aren't the same");
            type(pad, CODE + "E" + CODE + "E");
            check(on(L -> ((KeypadEntity) L.getBlockEntity(pad)).ready()), "it took no code");
            c.waitTicks(30);
            check(!screen(), "the screen stayed open");
            secret(pad);
            // from in front it wants the code; from behind it doesn't
            on(L -> { me(L).snapTo(AT.getX() + 1, AT.getY(), AT.getZ() + 3.5, 180, 5); return 0; });
            use(AT, false);
            use(panel, false);
            c.waitTicks(10);
            check(open() == 0, "it opened from in front without its code");
            use(panel, true);
            check(!on(L -> door(L).locked()) || on(L -> door(L).owner().equals(me(L).getUUID())), "it was locked past its keypad");
            on(L -> { door(L).lock(false); return 0; });
            use(back, false);
            c.waitTicks(40);
            check(open() == 1, "it didn't open from inside");
            c.waitTicks(140);
            check(open() == 0, "opened from inside, it stayed open");
            // the right code, and how long it stays
            use(pad, false);
            type(pad, CODE);
            shot("keypad_typed");
            type(pad, "E");
            shot("keypad_granted");
            c.waitTicks(40);
            check(open() == 1, "the right code didn't open it");
            c.waitTicks(145);
            check(open() == 0, "it didn't shut by itself after the code");
            // wrong ones, and the lockout
            use(pad, false);
            type(pad, "1111E2222E");
            check(!on(L -> ((KeypadEntity) L.getBlockEntity(pad)).out()), "locked out after two");
            type(pad, "3333E");
            check(on(L -> ((KeypadEntity) L.getBlockEntity(pad)).out()), "not locked out after three");
            shot("keypad_lockout");
            type(pad, CODE + "E");
            c.waitTicks(30);
            check(open() == 0, "it took the code while it was locked out");
            close();
            c.waitTicks((int) (DoorConfig.get().keypadLockoutSeconds * 20));
            use(pad, false);
            type(pad, CODE + "E");
            c.waitTicks(40);
            check(open() == 1, "it didn't answer again after the lockout");
            c.waitTicks(150);
            // toggling, and redstone ignored
            use(pad, false);
            key(pad, KeypadEntity.MODE);
            key(pad, KeypadEntity.REDSTONE);
            type(pad, CODE + "E");
            c.waitTicks(200);
            check(open() == 1, "set to stay, it shut by itself");
            use(pad, false);
            type(pad, CODE + "E");
            c.waitTicks(60);
            check(open() == 0, "the code didn't shut it again");
            on(L -> L.setBlock(panel.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3));
            c.waitTicks(40);
            check(open() == 0, "redstone opened it though its owner said not to");
            on(L -> L.removeBlock(panel.above(), false));
            // a keypad behind too
            hang(backPad, Direction.NORTH, Facility.KEYPAD.asItem());
            use(backPad, false);
            type(backPad, "8080E8080E");
            use(back, false);
            c.waitTicks(20);
            check(open() == 0, "with a keypad on that side too it opened from inside without a code");
            // changing it
            close();
            use(pad, true);
            type(pad, CODE + "E" + "246810E246810E");
            c.waitTicks(30);
            use(pad, false);
            type(pad, CODE + "E");
            c.waitTicks(20);
            check(open() == 0, "the old code still works");
            type(pad, "246810E");
            c.waitTicks(50);
            check(open() == 1, "the new code doesn't work");
            close();
            // somebody else's: it can't be broken, nor its door
            String no = on(L -> {
                ServerPlayer m = me(L);
                KeypadEntity k = (KeypadEntity) L.getBlockEntity(pad);
                try { var f = KeypadEntity.class.getDeclaredField("owner"); f.setAccessible(true); f.set(k, UUID.randomUUID()); f.set(L.getBlockEntity(backPad), k.owner()); } catch (Exception e) { return e.toString(); }
                L.getServer().getPlayerList().deop(m.nameAndId());
                boolean op = m.createCommandSourceStack().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
                if (op) return "still an operator, so it couldn't be tried";
                m.setGameMode(GameType.SURVIVAL);
                m.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
                m.gameMode.destroyBlock(pad);
                m.gameMode.destroyBlock(AT.above());
                m.setGameMode(GameType.CREATIVE);
                m.gameMode.destroyBlock(pad);
                m.gameMode.destroyBlock(AT);
                m.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                return L.getBlockEntity(pad) == null ? "somebody else broke the keypad" : door(L) == null ? "somebody else broke its door" : "";
            });
            System.out.println("[boxes] protection: " + (no.isEmpty() ? "held" : no));
            check(no.isEmpty() || no.startsWith("still"), no);
            // the operator's way round a forgotten code
            on(L -> { ((KeypadEntity) L.getBlockEntity(pad)).reset(); return 0; });
            check(!on(L -> ((KeypadEntity) L.getBlockEntity(pad)).ready()), "it wasn't reset");
            // blown up
            check(on(L -> { for (int i = 0; i < 3; i++) L.explode(null, pad.getX() + .5, pad.getY() + .5, pad.getZ() + 1.5, 7, net.minecraft.world.level.Level.ExplosionInteraction.TNT); return L.getBlockEntity(pad) != null && L.getBlockEntity(panel) != null; }), "a box was blown off the wall");
            // a facility door brings its panel, and takes it away again; nothing's dropped twice
            on(L -> {
                for (BlockPos p : BlockPos.betweenClosed(AT.offset(-12, -1, -10), AT.offset(14, 7, 10))) if (L.getBlockState(p).getBlock() instanceof BoxBlock || p.getZ() != AT.getZ()) L.setBlock(p, (p.getY() < AT.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
                L.removeBlock(AT, false);
                for (BlockPos p : BlockPos.betweenClosed(AT.offset(-12, -1, 0), AT.offset(14, 7, 0))) L.setBlock(p, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
                for (int x = 0; x <= 2; x++) for (int y = 0; y < 3; y++) L.setBlock(AT.offset(x - 1, y, 0), Blocks.AIR.defaultBlockState(), 2);
                ServerPlayer m = me(L);
                ItemStack st = new ItemStack(Facility.door(DoorKind.of("facility_1x2")));
                m.snapTo(AT.getX() + .5, AT.getY(), AT.getZ() + 4, 180, 5);
                m.setItemInHand(InteractionHand.MAIN_HAND, st);
                st.getItem().useOn(new UseOnContext(m, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(AT.below()).add(0, .5, 0), Direction.UP, AT.below(), false)));
                m.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                return 0;
            });
            BlockPos own = AT.offset(2, 1, 1);
            check(on(L -> L.getBlockEntity(own) instanceof BoxEntity b && b.given() && b.door() == door(L)), "a facility door didn't bring its panel");
            c.waitTicks(10);
            shot("facility_with_panel");
            int left = on(L -> {
                ServerPlayer m = me(L);
                L.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(16)).forEach(e -> e.discard());
                m.setGameMode(GameType.SURVIVAL);
                m.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                m.gameMode.destroyBlock(AT);
                m.setGameMode(GameType.CREATIVE);
                return L.getBlockEntity(own) != null ? -1 : L.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(16)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            });
            check(left == 1, "taking down a facility door left " + left + " items (or its panel)");
            photos();
        }
    }

    private boolean screen() { return c.computeOnClient(mc -> mc.gui.screen() != null && mc.gui.screen().getClass().getSimpleName().equals("KeypadScreen")); }
    private void key(BlockPos p, int k) { c.runOnClient(mc -> ClientPlayNetworking.send(new BoxNet.Key(p, k))); c.waitTicks(3); }

    /** The code is nowhere the client can see, nor in an item. */
    private void secret(BlockPos pad) {
        String kept = on(L -> L.getBlockEntity(pad).saveWithFullMetadata(L.registryAccess()).toString());
        check(kept.contains("hash") && !kept.contains(CODE), "the code itself is saved, or nothing is");
        String hash = on(L -> L.getBlockEntity(pad).saveWithFullMetadata(L.registryAccess()).getStringOr("hash", "?"));
        String client = c.computeOnClient(mc -> mc.level.getBlockEntity(pad).saveWithFullMetadata(mc.level.registryAccess()).toString());
        check(!client.contains(hash) && !client.contains(CODE), "the client knows the code: " + client);
        String sent = on(L -> L.getBlockEntity(pad).getUpdateTag(L.registryAccess()).toString());
        check(!sent.contains("hash") && !sent.contains("salt") && !sent.contains("owner"), "sent to clients: " + sent);
        String item = on(L -> {
            var o = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, L.registryAccess());
            var e = L.getBlockEntity(pad);
            e.saveCustomOnly(o);
            e.removeComponentsFromTag(o);
            return o.buildResult().toString();
        });
        check(!item.contains("hash") && !item.contains("salt"), "in the item: " + item);
    }

    private void photos() {
        on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(AT.offset(-12, 0, -10), AT.offset(14, 7, 10))) L.setBlock(p, (p.getZ() == AT.getZ() ? Blocks.POLISHED_ANDESITE : Blocks.AIR).defaultBlockState(), 2);
            DoorItem.put(L, AT, Direction.SOUTH, DoorKind.of("bolted_1x2"), new ItemStack(Facility.door(DoorKind.of("bolted_1x2"))));
            return 0;
        });
        hang(AT.offset(2, 1, 1), Direction.SOUTH, Facility.PANEL.asItem());
        hang(AT.offset(3, 1, 1), Direction.SOUTH, Facility.KEYPAD.asItem());
        server.runCommand("gamemode spectator @p");
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 178 6", AT.getX() + 2.9, AT.getY() + .05, AT.getZ() + 2.5));
        c.waitTicks(20);
        shot("boxes_near");
    }

    private void shot(String n) {
        c.computeOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); return 0; });
        boolean s = c.computeOnClient(mc -> mc.gui.screen() != null);
        var o = TestScreenshotOptions.of(n).disableCounterPrefix().withDestinationDir(Path.of("screenshots/doors"));
        c.takeScreenshot(s ? o : o.withSize(960, 640));
    }
}
