package net.lal.backrooms.facility.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.DoorBlock;
import net.lal.backrooms.facility.DoorFx;
import net.lal.backrooms.facility.DoorItem;
import net.lal.backrooms.facility.Facility;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class FacilityClient {
    private FacilityClient() {}

    /** How much the picture's shaking, and what's left of it. */
    private static float shake, shakeO;

    public static void init() {
        Renderers.blockEntity(Facility.DOOR_TYPE, c -> new DoorRenderer());
        Renderers.blockEntity(Facility.BOX_TYPE, c -> new BoxRenderer<>());
        Renderers.blockEntity(Facility.KEYPAD_TYPE, c -> new BoxRenderer<>());
        Renderers.blockEntity(Facility.READER_TYPE, c -> new BoxRenderer<>());
        Renderers.blockEntity(Facility.LOCKDOWN_TYPE, c -> new LockdownRenderer());
        ClientPlayNetworking.registerGlobalReceiver(BoxNet.Card.TYPE, (w, x) -> x.client().gui.setScreen(new CardScreen(w)));
        Renderers.blockEntity(Facility.LAMP_TYPE, c -> new BeaconRenderer());
        Renderers.blockEntity(Facility.SHUTTER_TYPE, c -> new ShutterRenderer());
        Renderers.blockEntity(Facility.HATCH_TYPE, c -> new HatchRenderer());
        Renderers.blockEntity(Facility.FRAME_TYPE, c -> new FrameRenderer());
        Renderers.blockEntity(Facility.CELL_TYPE, c -> new CellRenderer());
        Renderers.blockEntity(Facility.WATCH_TYPE, c -> new WatchRenderer());
        Renderers.blockEntity(Facility.MONITOR_TYPE, c -> new MonitorRenderer());
        ClientTickEvents.END_CLIENT_TICK.register(Feeds::tick);
        Renderers.blockEntity(Facility.SIGN_TYPE, c -> new SignRenderer());
        ClientPlayNetworking.registerGlobalReceiver(BoxNet.Sign.TYPE, (w, x) -> x.client().gui.setScreen(new SignScreen(w)));
        ClientPlayNetworking.registerGlobalReceiver(BoxNet.Pad.TYPE, (d, x) -> KeypadScreen.told(x.client(), d.data()));
        ClientPlayNetworking.registerGlobalReceiver(BoxNet.Write.TYPE, (w, x) -> x.client().gui.setScreen(new WordsScreen(w)));
        ClientTickEvents.END_CLIENT_TICK.register(FacilityClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(WearRenderer::tick);
        WearRenderer.init();
        DoorFx.going = DoorLoops::moving;
        ClientTickEvents.END_CLIENT_TICK.register(DoorLoops::tick);
        DoorFx.shake = (at, much) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) shake = Math.max(shake, much * (float) Math.max(0, 1 - mc.player.position().distanceTo(at) / 9));
        };
    }

    private static void tick(Minecraft mc) {
        shakeO = shake;
        shake = shake < .01f ? 0 : shake * .72f;
        if (mc.player == null || mc.level == null) return;
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack st = mc.player.getItemInHand(h);
            if (st.getItem() instanceof net.lal.backrooms.facility.CellKit && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                var s = net.lal.backrooms.facility.CellKit.spot(new BlockPlaceContext(mc.player, h, st, hit));
                if (taken(mc.level, s.box())) return;
                int c = s.room() ? 0x5CD65C : 0xE0483C;
                try (var g = mc.collectPerTickGizmos()) { Gizmos.cuboid(s.box(), GizmoStyle.strokeAndFill(0xFF000000 | c, 2, 0x18000000 | c)); }
                return;
            }
            if (!(st.getItem() instanceof DoorItem d) || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) continue;
            DoorItem.Spot s = d.spot(new BlockPlaceContext(mc.player, h, st, hit));
            int c = s.room() ? 0x5CD65C : 0xE0483C;
            AABB all = new AABB(DoorBlock.cell(s.main(), s.facing(), 0, 0)).minmax(new AABB(DoorBlock.cell(s.main(), s.facing(), d.kind.w() + 1, d.kind.h())));
            if (taken(mc.level, all)) return;
            try (var g = mc.collectPerTickGizmos()) {
                AABB in = new AABB(s.main()).minmax(new AABB(DoorBlock.cell(s.main(), s.facing(), d.kind.w(), d.kind.h() - 1)));
                Gizmos.cuboid(all, GizmoStyle.strokeAndFill(0xFF000000 | c, 2, 0x22000000 | c));
                Gizmos.cuboid(in, GizmoStyle.stroke(0xFF000000 | c, 2));
            }
            return;
        }
    }

    /** Whether a door, a shutter or a big frame stands in there already: no outline then, or it hangs over the door you've just put up and moves about with your eyes. */
    public static boolean taken(net.minecraft.world.level.Level l, AABB box) {
        for (var p : net.minecraft.core.BlockPos.betweenClosed(box.deflate(.01))) {
            var b = l.getBlockState(p);
            if (b.is(Facility.DOOR) || b.is(Facility.SHUTTER) || b.is(Facility.FRAME)) return true;
        }
        return false;
    }

    /** {yaw, pitch} to add to the camera this frame, in degrees. */
    public static float[] offset(float pt) {
        float v = shakeO + (shake - shakeO) * pt;
        if (v <= 0) return new float[]{0, 0};
        double t = System.nanoTime() / 1e9 * 47;
        return new float[]{(float) Math.sin(t) * v * .5f, (float) Math.sin(t * 1.31 + 1) * v * .7f};
    }
}
