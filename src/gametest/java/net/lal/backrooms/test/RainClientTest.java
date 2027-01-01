package net.lal.backrooms.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.SkyCover;
import net.lal.backrooms.facility.DoorBlock;
import net.lal.backrooms.facility.DoorEntity;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.Facility;
import net.lal.backrooms.facility.Reinforced;
import net.lal.backrooms.facility.client.DoorRenderer;
import net.lal.backrooms.gate.client.GateMesh;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The rain stops at our blocks, in new ground and old; and no scratch or dent on a door hangs in the air beside its leaf. */
public class RainClientTest implements FabricClientGameTest {
    /** These change shape, so the game's rule has no answer for them (and the grating is thin). The ones it can't rain on (the mill's things, the long stair's steps) are left off. */
    private static final Set<String> BY_HAND = Set.of("backrooms:industrial_door", "backrooms:roller_shutter", "backrooms:frame_panel", "backrooms:steel_grating");
    private static final BlockPos AT = new BlockPos(400, 120, 400);
    private final List<String> wrong = new ArrayList<>();
    private ClientGameTestContext c;
    private TestServerContext server;

    private <T> T on(java.util.function.Function<ServerLevel, T> f) { return server.computeOnServer(s -> f.apply(s.overworld())); }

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
            list();
            roofs();
            marks();
            photos(sp);
            if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
        }
    }

    /** Every block of ours the game's old rule calls solid is on the list, and no others. */
    @SuppressWarnings("deprecation")
    private void list() {
        TreeSet<String> want = on(L -> {
            TreeSet<String> l = new TreeSet<>(BY_HAND);
            for (Block b : BuiltInRegistries.BLOCK) {
                String id = BuiltInRegistries.BLOCK.getKey(b).toString();
                if (id.startsWith(BackroomsMod.MOD_ID + ":") && !b.defaultBlockState().is(BlockTags.LEAVES) && b.getStateDefinition().getPossibleStates().stream().anyMatch(s -> s.isSolid())) l.add(id);
            }
            return l;
        });
        try { Files.write(Path.of("solid_blocks.txt"), want); } catch (IOException x) { throw new RuntimeException(x); }
        TreeSet<String> is = on(L -> {
            TreeSet<String> l = new TreeSet<>();
            for (Block b : BuiltInRegistries.BLOCK) {
                String id = BuiltInRegistries.BLOCK.getKey(b).toString();
                if (id.startsWith(BackroomsMod.MOD_ID + ":") && b.defaultBlockState().is(BlockTags.BLOCKS_MOTION_NO_LEAVES)) l.add(id);
            }
            return l;
        });
        System.out.println("[rain] " + want.size() + " blocks of ours are solid, " + is.size() + " on the list");
        // what stops rain also smothers whoever's inside it: nothing may that lets a player in
        List<String> smother = on(L -> {
            List<String> l = new ArrayList<>();
            var who = net.minecraft.world.phys.shapes.CollisionContext.of(L.getServer().getPlayerList().getPlayers().getFirst());
            BlockPos at = new BlockPos(0, 200, 0);
            for (Block b : BuiltInRegistries.BLOCK) if (BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("backrooms")) for (var st : b.getStateDefinition().getPossibleStates())
                if (st.isSuffocating(L, at) && !Block.isShapeFullBlock(st.getCollisionShape(L, at, who))) { l.add(BuiltInRegistries.BLOCK.getKey(b).toString()); break; }
            return l;
        });
        System.out.println("[rain] smother a player they let in: " + smother);
        if (!smother.isEmpty()) wrong.add("these let a player in and smother them: " + smother);
        if (!want.equals(is)) wrong.add("run tools/make_rain_tag.py on solid_blocks.txt: " + want.size() + " should be on the list, " + is.size() + " are");
    }

    private List<Block> reinforced() { return Reinforced.ALL; }

    /** A roof of each: the game, on both sides, finds it the highest thing there. And again in a chunk with the old map. */
    private void roofs() {
        int y = AT.getY() + 6;
        List<Block> all = reinforced();
        on(L -> { for (int i = 0; i < all.size(); i++) { L.setBlock(roof(i).atY(y - 1), Blocks.STONE.defaultBlockState(), 2 | 16); L.setBlock(roof(i).atY(y), all.get(i).defaultBlockState(), 2 | 16); } return 0; });
        c.waitTicks(10);
        for (int i = 0; i < all.size(); i++) {
            BlockPos p = roof(i);
            String n = BuiltInRegistries.BLOCK.getKey(all.get(i)).getPath();
            int there = on(L -> L.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ())), here = c.computeOnClient(mc -> mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()));
            if (there != y + 1 || here != y + 1) wrong.add("rain goes through " + n + " (" + there + ", " + here + ")");
        }
        boolean old = on(L -> {
            BlockPos p = roof(0);
            var ch = L.getChunkAt(p);
            var map = ch.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING);
            map.setRawData(ch, Heightmap.Types.MOTION_BLOCKING, new long[map.getRawData().length]);                    // as a world saved before the list has it: nothing there
            boolean low = L.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) < y;
            return low && SkyCover.measure(L, ch) && L.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) == y + 1;
        });
        if (!old) wrong.add("old ground isn't measured again");
        on(L -> { for (int i = 0; i < all.size(); i++) for (int d = 0; d < 2; d++) L.setBlock(roof(i).atY(y - d), Blocks.AIR.defaultBlockState(), 2 | 16); return 0; });
        System.out.println("[rain] " + all.size() + " roofs looked at");
    }

    private static BlockPos roof(int i) { return AT.offset(-20 + i % 20 * 2, 0, -30 + i / 20 * 2); }

    // ---- the marks on doors

    private DoorEntity door(ServerLevel L, DoorKind k, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 8, 5))) L.setBlock(p, (p.getY() < at.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2 | 16);
        ServerPlayer p = L.getServer().getPlayerList().getPlayers().getFirst();
        p.snapTo(at.getX() + .5, at.getY(), at.getZ() + 5.5, 180, 20);
        ItemStack st = new ItemStack(Facility.door(k), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, st);
        st.getItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, .5, 0), Direction.UP, at.below(), false)));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return DoorBlock.door(L, at);
    }

    /** Over every part of every mark: is there steel of the same leaf right behind it? */
    private void marks() {
        int doors = 0, points = 0;
        for (DoorKind k : DoorKind.ALL) {
            if (k.style() == DoorKind.Style.VAULT || DoorKind.class.getResource("/assets/backrooms/meshes/gate/door_" + k.id() + ".bin") == null) continue;
            for (int turn = 0; turn < 3; turn++) {                                                                     // (each spot in the world has marks of its own)
                BlockPos at = AT.offset(turn, 0, turn * 2);
                BlockPos m = on(L -> { DoorEntity d = door(L, k, at); return d == null ? null : d.getBlockPos(); });
                if (m == null) { wrong.add(k.id() + " wasn't put up"); continue; }
                c.waitTicks(3);
                doors++;
                boolean first = turn == 0;
                int[] r = c.computeOnClient(mc -> {
                    if (!(mc.level.getBlockEntity(m) instanceof DoorEntity e)) return new int[]{0, 0, 0, 0};
                    GateMesh mesh = GateMesh.of("door_" + k.id(), true);
                    Map<float[], Boolean> all = DoorRenderer.marksOn(e);
                    int n = 0, bad = 0;
                    for (var x : all.entrySet()) {
                        float[] q = x.getKey();
                        int s = q.length / 3;
                        float mx = 0, my = 0;
                        for (int i = 0; i < s; i++) { mx += q[i * 3] / s; my += q[i * 3 + 1] / s; }
                        for (int i = 0; i < s; i++) for (float t : new float[]{.1f, .5f, .97f}) { n++; if (!steel(mesh, x.getValue(), mx + (q[i * 3] - mx) * t, my + (q[i * 3 + 1] - my) * t, q[2], .012f)) bad++; }
                    }
                    int air = 0;
                    StringBuilder where = new StringBuilder();
                    for (var x : DoorRenderer.lettersOn(e).entrySet()) for (int dx = -1; dx < 2; dx += 2) for (int dy = -1; dy < 2; dy += 2) {
                        float[] q = x.getKey();
                        if (!steel(mesh, x.getValue(), q[0] + dx * q[3] * .7f, q[1] + dy * q[4] * .8f, q[2], .05f) || q[2] > .5f && before(mesh, x.getValue(), q[0] + dx * q[3] * .7f, q[1] + dy * q[4] * .8f, q[2])) { air++; where.append(String.format(Locale.ROOT, " (%.2f %.2f)", q[0], q[1])); }
                    }
                    if (air > 0 && first) System.out.println("[rain] " + k.id() + ": corners of letters with nothing close behind:" + where);
                    return new int[]{all.size(), n, bad, air};
                });
                points += r[1];
                if (r[3] > 0) wrong.add(k.id() + ": " + r[3] + " corners of letters hang in the air");
                if (r[0] == 0) wrong.add(k.id() + ": no marks at all");
                if (r[2] > 0) wrong.add(k.id() + ": " + r[2] + " of " + r[1] + " places on its marks have nothing behind them");
            }
        }
        // the outline of where a door would go: not over one that's up, and still there on open ground
        boolean[] o = c.computeOnClient(mc -> new boolean[]{net.lal.backrooms.facility.client.FacilityClient.taken(mc.level, new net.minecraft.world.phys.AABB(AT.offset(1, 0, 4)).inflate(1)),
                net.lal.backrooms.facility.client.FacilityClient.taken(mc.level, new net.minecraft.world.phys.AABB(AT.offset(0, 0, 9)).inflate(1))});
        if (!o[0] || o[1]) wrong.add("the outline: over a door hidden " + o[0] + ", on open ground hidden " + o[1]);
        System.out.println("[rain] " + doors + " doors, " + points + " places on their marks looked at");
    }

    /** Is something of the leaf in front of it (looking at the door's front)? */
    private static boolean before(GateMesh mesh, boolean second, float x, float y, float z) {
        for (float d = .02f; d < .3f; d += .02f) if (steel(mesh, second, x, y, z + d, .0101f)) return true;
        return false;
    }

    private static boolean steel(GateMesh mesh, boolean second, float x, float y, float z, float near) {
        for (GateMesh.Group g : mesh.groups) {
            String n = g.name();
            if (n.equals("still") || n.startsWith("amber") || n.startsWith("clamp") || n.startsWith("pin") || n.startsWith("wheel") || n.endsWith("b") != second) continue;
            for (int f = 0; f < g.lit().length; f++) {
                float[] a = g.at();
                int v = f * 28;
                if (Math.abs(g.normal()[f * 3 + 2]) < .999f || Math.abs(a[v + 2] - z) > near) continue;
                boolean plus = true, minus = true;
                for (int c = 0; c < 4; c++) {
                    int i = v + c * 7, j = v + (c + 1) % 4 * 7;
                    float s = (a[j] - a[i]) * (y - a[i + 1]) - (a[j + 1] - a[i + 1]) * (x - a[i]);
                    if (s < -1e-3f) plus = false;
                    if (s > 1e-3f) minus = false;
                }
                if (plus || minus) return true;
            }
        }
        return false;
    }

    // ---- pictures

    private void photos(TestSingleplayerContext sp) {
        if (System.getenv("NO_PHOTOS") != null) return;
        // the same three doors half open, close to
        for (String id : new String[]{"chevron_3x3", "bulkhead_3x3", "bolted_3x3"}) {
            DoorKind k = DoorKind.ALL.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
            BlockPos m = on(L -> door(L, k, AT).getBlockPos());
            server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 170 0", AT.getX() + .1, AT.getY() + .2, AT.getZ() + 4.2));
            sp.getConnection().waitForChunksRender(false, 1200);
            c.waitTicks(10);
            on(L -> { ((DoorEntity) L.getBlockEntity(m)).ask(true, DoorEntity.By.HAND); return 0; });
            for (int i = 0; i < 200 && on(L -> ((DoorEntity) L.getBlockEntity(m)).motion().at) < .5; i++) c.waitTick();
            shot("marks_" + id + "_half");
        }
        // a shed of reinforced blocks in the rain, from inside
        server.runCommand(String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d minecraft:plains", AT.getX() - 24, AT.getY() - 4, AT.getZ() - 24, AT.getX() + 24, AT.getY() + 16, AT.getZ() + 24));
        on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(AT.offset(-14, -1, -14), AT.offset(14, 10, 14))) L.setBlock(p, (p.getY() < AT.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2 | 16);
            Block[] roof = {Reinforced.CONCRETE.get(8), Reinforced.PLATE, Reinforced.GLASS, Reinforced.GRATING, Reinforced.BRICKS, Reinforced.DIAMOND};
            for (int x = -6; x < 6; x++) for (int z = -5; z <= 5; z++) L.setBlock(AT.offset(x, 5, z), roof[(x + 6) / 2].defaultBlockState(), 2 | 16);
            for (int x : new int[]{-6, 5}) for (int z : new int[]{-5, 5}) for (int y = 0; y < 5; y++) L.setBlock(AT.offset(x, y, z), Reinforced.CONCRETE.get(8).defaultBlockState(), 2 | 16);
            return 0;
        });
        server.runCommand("weather rain");
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 180 -2", AT.getX() + .0, (double) AT.getY(), AT.getZ() + 4.5));
        sp.getConnection().waitForChunksRender(false, 1200);
        c.waitTicks(140);
        List<Integer> there = on(L -> shed(L)), here = c.computeOnClient(mc -> shed(mc.level));
        System.out.println("[rain] the shed's roof, x from -6: server " + there + ", client " + here);
        if (there.stream().anyMatch(h -> h != AT.getY() + 6) || here.stream().anyMatch(h -> h != AT.getY() + 6)) wrong.add("it rains in the shed: server " + there + ", client " + here);
        shot("rain_inside");
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 145 -4", AT.getX() + 9.0, AT.getY() + 1.5, AT.getZ() + 13.0));
        c.waitTicks(20);
        shot("rain_outside");
    }

    private static List<Integer> shed(net.minecraft.world.level.Level l) {
        List<Integer> h = new ArrayList<>();
        for (int z = -5; z <= 5; z += 5) for (int x = -6; x < 6; x++) h.add(l.getHeight(Heightmap.Types.MOTION_BLOCKING, AT.getX() + x, AT.getZ() + z));
        return h;
    }

    private void shot(String n) {
        c.computeOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); return 0; });
        c.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rain")));
    }
}
