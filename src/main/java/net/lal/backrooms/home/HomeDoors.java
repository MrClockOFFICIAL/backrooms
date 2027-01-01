package net.lal.backrooms.home;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Strata;
import net.lal.backrooms.offices.OfficePlan;
import net.lal.backrooms.offices.Offices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.DoorBlock;

/** The glowing doors between the Office Floors and Liminal Home, and the Front Door. */
public final class HomeDoors {
    public static final net.lal.backrooms.LevelLinks.Link GLOWING = net.lal.backrooms.LevelLinks.way("glowing_door", "offices", "liminal_home", "A white door with light under it", () -> "about 1 suitable office in 60; back, " + net.lal.backrooms.LevelLinks.oneIn(HomeConfig.get().wayBack) + " house sections", true);
    public static final net.lal.backrooms.LevelLinks.Link FRONT = net.lal.backrooms.LevelLinks.way("front_door", "liminal_home", "overworld", "The Front Door", () -> net.lal.backrooms.LevelLinks.oneIn(HomeConfig.get().frontDoor) + " sections", false).hidden();

    private HomeDoors() {}

    /** "x|y|z|yaw": where on the Office Floors somebody came in from, for the door they arrive by. */
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "home_came_from"), b -> b.persistent(Codec.STRING).copyOnDeath());

    /** On the player's own side: when they opened the Front Door, for the white they go through. */
    public static volatile long white;

    public static void init() {}

    /** Somebody opened a glowing door; {@code low} is its lower half. */
    static void through(ServerLevel L, BlockPos low, ServerPlayer p) {
        if (Ahead.waiting(p)) return;
        L.playSound(null, low, HomeSounds.GLOW_DOOR, SoundSource.BLOCKS, .8f, 1f);
        Direction in = L.getBlockState(low).getValue(DoorBlock.FACING).getOpposite();                 // (it was hung facing into its wall)
        BlockPos at = low.relative(in);
        if (Home.in(L)) {
            if (Home.area(L, at).kind == HomePlan.Kind.DEEP_DOOR) deeper(L, at, p); else { net.lal.backrooms.LevelLinks.by(p, GLOWING); back(L, low, p); }
            return;
        }
        p.setAttached(CAME_FROM, at.getX() + "|" + at.getY() + "|" + at.getZ() + "|" + (int) in.toYRot());
        net.lal.backrooms.LevelLinks.by(p, GLOWING);
        // each door leads to an office of its own; there's one in every eight sections by eight
        int S = HomePlan.S, i = Math.floorDiv(low.getX(), 640) * 8, j = Math.floorDiv(low.getZ(), 640) * 8;
        enter(p, i, j);
    }

    /** Into the office of a section, by its glowing door. */
    public static void enter(ServerPlayer p, int i, int j) {
        ServerLevel H = Home.level(p.level().getServer());
        if (H == null) return;
        int[] at = Home.arrival(H, i, j);
        if (at == null) return;
        Ahead.when(p, H, Ahead.Area.cell(i, j, HomePlan.S), () -> {
            for (int k = -1; k < 2; k++) Home.ensure(H, HomePlan.GROUND + k, i, j);
            p.fallDistance = 0;
            BackroomsDims.send(p, H, at[0] + .5, at[1], at[2] + .5, at[3]);
        });
    }

    /** The Basement Door: another house just like this one, one floor down again. (Its ground floor, a long way off: the numbers go round.) */
    private static void deeper(ServerLevel H, BlockPos at, ServerPlayer p) {
        int S = HomePlan.S, i = Math.floorDiv(at.getX(), S) + 97, j = Math.floorDiv(at.getZ(), S), k = HomePlan.GROUND;
        HomePlan q = HomePlan.of(H.getSeed(), k, i, j);
        BlockPos in = null;
        for (HomePlan.Kind want : new HomePlan.Kind[]{HomePlan.Kind.BASEMENT, HomePlan.Kind.HALL, HomePlan.Kind.LIVING}) for (HomePlan.Area a : q.areas) if (in == null && a.kind == want) in = Home.clear(q, a);
        for (HomePlan.Area a : q.areas) if (in == null) in = Home.clear(q, a);
        if (in == null) return;
        BlockPos to = new BlockPos(i * S + in.getX(), Home.y(k) + 1, j * S + in.getZ());
        Ahead.when(p, H, Ahead.Area.cell(i, j, S), () -> {
            Home.ensureAt(H, to);
            p.fallDistance = 0;
            BackroomsDims.send(p, H, to.getX() + .5, to.getY(), to.getZ() + .5, p.getYRot());
        });
    }

    /** Back to the Office Floors: by the door you arrived by, to the spot you left; by any other, to somewhere up there. */
    private static void back(ServerLevel H, BlockPos low, ServerPlayer p) {
        ServerLevel L0 = Level0Dimension.level(H.getServer());
        if (L0 == null) return;
        int S = HomePlan.S;
        boolean arrival = HomePlan.nook(Home.floorAt(low.getY()), Math.floorDiv(low.getX(), S), Math.floorDiv(low.getZ(), S));
        String from = p.getAttached(CAME_FROM);
        BlockPos to;
        float yaw = p.getYRot();
        if (arrival && from != null) {
            String[] q = from.split("\\|");
            to = new BlockPos(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]));
            yaw = Integer.parseInt(q[3]);
        } else {
            long h = HomePlan.mix(L0.getSeed(), low.getX(), low.getY(), low.getZ(), 0xBAC4L);
            int f = Math.floorMod(h, Strata.OFFICE_COUNT), i = Math.floorDiv(low.getX(), OfficePlan.S) + Math.floorMod(h >>> 8, 9) - 4, j = Math.floorDiv(low.getZ(), OfficePlan.S) + Math.floorMod(h >>> 16, 9) - 4;
            int[] c = OfficePlan.coreSection(L0.getSeed(), i, j), o = OfficePlan.coreAt(L0.getSeed(), c[0], c[1]);
            to = new BlockPos(c[0] * OfficePlan.S + o[0] + 12, Offices.y(f) + 1, c[1] * OfficePlan.S + o[1] + 11);
        }
        float turn = yaw;
        Ahead.when(p, L0, Ahead.Area.cell(Math.floorDiv(to.getX(), OfficePlan.S), Math.floorDiv(to.getZ(), OfficePlan.S), OfficePlan.S), () -> {
            Offices.ensureAt(L0, to);
            p.removeAttached(CAME_FROM);
            p.fallDistance = 0;
            BackroomsDims.send(p, L0, to.getX() + .5, to.getY(), to.getZ() + .5, turn);
        });
    }

    /** The Front Door [ANSWER 23 Dec]: a real way out, as Level 0's Exit is. */
    static void leave(ServerLevel L, BlockPos at, ServerPlayer p) {
        L.playSound(null, at, net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, .8f, .9f);
        p.removeAttached(CAME_FROM);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.USED_EXIT, p, "front_door");
        net.lal.backrooms.LevelLinks.by(p, FRONT);
        net.lal.backrooms.level0.ExitDoors.getOut(p, at);
    }
}
