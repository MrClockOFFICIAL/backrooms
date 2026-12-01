package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Kind;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.SupplyBoxBlock;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.client.SanityHud;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Level 0's new parts: the new wallpapers and districts (cubicle farms, zigzag halls, atriums),
 * the stockrooms and their supply boxes, sanity (it drains in the backrooms, Almond Water
 * brings it back, it hurts at zero, it recovers outside, and the meter shows), and the
 * basement under a section, walked down into from the floor above.
 */
public class Level0ClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 300;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = true;   // these check the alpha Level 0 layout
        net.lal.backrooms.sanity.Sanity.paused = false;
        net.lal.backrooms.client.MomoJumpscare.paused = true;   // its sanity photos without a face in them   // this one tests it
        MomoConfig.get().spawnChance = 0;
        Level0Basement.never = false;
        BacteriaConfig.get().spawnChance = 0;
        checkPlans();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode creative @p");

            // four sections, one in each new theme, far apart; the first two with stockrooms and a basement
            String[] themes = {"Cubicle farm", "Zigzags", "Atriums", "Water damage"};
            Kind[] want = {Kind.CUBICLES, Kind.ZIGZAG, Kind.ATRIUM, null};
            List<Layout> built = new ArrayList<>();
            for (int i = 0; i < themes.length; i++) {
                int ti = themeIndex(themes[i]);
                Kind wantK = want[i];
                Layout L = null;
                for (int attempt = 0; attempt < 4; attempt++) {
                    BlockPos gen = new BlockPos((20 + 3 * (i * 4 + attempt)) * BackroomsGenerator.TILE + 100, 0, 20 * BackroomsGenerator.TILE + 100);
                    tp(ctx, server, gen.getX() + 0.5, 1, gen.getZ() + 0.5, 0, 0);
                    BackroomsGenerator.forceTheme = ti;
                    BackroomsGenerator.forceStockrooms = i < 2;
                    Level0Basement.force = i < 2;
                    final int seed = 11 + i * 10 + attempt;
                    try {
                        L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(seed), false));
                    } finally {
                        BackroomsGenerator.forceTheme = -1;
                        BackroomsGenerator.forceStockrooms = false;
                        Level0Basement.force = false;
                    }
                    Layout l = L;
                    if (want[i] == null || l.districts.stream().anyMatch(d -> d.kind() == wantK)) break;
                }
                Layout l = L;
                check(want[i] == null || l.districts.stream().anyMatch(d -> d.kind() == wantK), themes[i] + ": no " + want[i] + " district");
                check(l.theme.name().equals(themes[i]), "section is " + l.theme.name() + ", not " + themes[i]);
                built.add(L);
                ctx.waitTicks(20);
                System.out.printf(Locale.ROOT, "[level0] %s section at %s: districts %s; supply boxes %d; basement %s%n", themes[i], L.origin,
                        L.districts.stream().map(d -> d.kind().name().toLowerCase(Locale.ROOT)).toList(), L.supplyBoxes,
                        L.basement == null ? "none" : "at y " + L.basement.floorY() + ", " + L.basement.lights() + " bulbs, " + L.basement.machines() + " machines, " + L.basement.boxes() + " boxes");
            }
            Layout cub = built.get(0), zig = built.get(1), atr = built.get(2), wet = built.get(3);

            // the new wallpapers are what's on the walls
            for (int i = 0; i < 4; i++) {
                Layout L = built.get(i);
                var paper = BackroomsMod.WALLPAPERS.get(BackroomsGenerator.THEMES[themeIndex(themes[i])].paper());
                int n = server.computeOnServer(s -> count(s.overworld(), L, st -> st.is(paper), 2, 3));
                System.out.printf(Locale.ROOT, "[level0] %s: %d blocks of %s at head height%n", themes[i], n, paper);
                check(n > 2000, themes[i] + ": its wallpaper isn't up");
            }
            // cubicle partitions: wallpaper two high under a full ceiling
            int parts = server.computeOnServer(s -> {
                int n = 0;
                for (var d : cub.districts) {
                    if (d.kind() != Kind.CUBICLES) continue;
                    for (int x = d.x0(); x <= d.x1(); x++)
                        for (int z = d.z0(); z <= d.z1(); z++) {
                            BlockPos q = cub.origin.offset(x, 2, z);
                            if (BackroomsMod.isWallpaper(s.overworld().getBlockState(q)) && s.overworld().getBlockState(q.above()).isAir()
                                    && cub.ceil[x][z] >= 3) n++;
                        }
                }
                return n;
            });
            System.out.println("[level0] cubicle partition blocks (two high, open above): " + parts);
            check(parts > 30, "no cubicle partitions");

            // the stockrooms: shelving and supply boxes; open some, and Almond Water comes out
            for (Layout L : List.of(cub, zig)) {
                int boxes = server.computeOnServer(s -> count(s.overworld(), L, st -> st.is(BackroomsMod.SUPPLY_BOX), 1, 1));
                int shelves = server.computeOnServer(s -> count(s.overworld(), L, st -> st.is(BackroomsMod.STEEL_SHELVING), 1, 2));
                System.out.printf(Locale.ROOT, "[level0] stockroom at %s: %d supply boxes, %d shelving blocks%n", L.origin, boxes, shelves);
                check(boxes >= 4, "too few supply boxes: " + boxes);
                check(shelves >= 8, "too few shelves: " + shelves);
            }
            List<BlockPos> boxes = server.computeOnServer(s -> find(s.overworld(), cub, st -> st.is(BackroomsMod.SUPPLY_BOX), 1));
            BlockPos firstBox = boxes.getFirst();
            // a photo of a stockroom, before any box is opened
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            server.runCommand("gamemode spectator @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            var stock = cub.districts.stream().filter(d -> d.kind() == Kind.STOCKROOMS).findFirst().orElseThrow();
            BlockPos box = boxes.stream().filter(b -> stock.contains(b.getX() - cub.origin.getX(), b.getZ() - cub.origin.getZ())).findFirst().orElse(firstBox);
            BlockPos cam = server.computeOnServer(s -> openSpotNear(s.overworld(), box, 3, 5));
            look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(box).add(0, 0.6, 0));
            snap(ctx, sp, "stockroom");
            int[] opened = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                int water = 0, items = 0, n = 0;
                for (BlockPos b : boxes) {
                    if (n >= 10) break;
                    n++;
                    BlockState st = lv.getBlockState(b);
                    st.useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
                    check(lv.getBlockState(b).getValue(SupplyBoxBlock.OPEN), "the box didn't open");
                    for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, new AABB(b).inflate(1.5))) {
                        items += e.getItem().getCount();
                        if (e.getItem().is(SanityItems.ALMOND_WATER)) water += e.getItem().getCount();
                    }
                    for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, new AABB(b).inflate(1.5))) if (!b.equals(box)) e.discard();
                }
                // and a second go at one gives nothing more
                BlockPos b = boxes.get(1);
                int before = lv.getEntitiesOfClass(ItemEntity.class, new AABB(b).inflate(1.5)).size();
                lv.getBlockState(b).useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
                int after = lv.getEntitiesOfClass(ItemEntity.class, new AABB(b).inflate(1.5)).size();
                return new int[]{n, items, water, after - before};
            });
            System.out.printf(Locale.ROOT, "[level0] opened %d supply boxes: %d items, %d of them Almond Water; opening one again gave %d more%n",
                    opened[0], opened[1], opened[2], opened[3]);
            check(opened[2] > 0, "no Almond Water in " + opened[0] + " boxes");
            check(opened[3] == 0, "an opened box gave more loot");
            look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(box).add(0, 0.6, 0));
            snap(ctx, sp, "supply_box_opened");

            // photos of the new districts and wallpapers
            districtShot(ctx, sp, server, cub, Kind.CUBICLES, "cubicle_farm");
            districtShot(ctx, sp, server, zig, Kind.ZIGZAG, "zigzag_halls");
            var atd = atr.districts.stream().filter(q -> q.kind() == Kind.ATRIUM).max(java.util.Comparator.comparingInt(q -> (q.x1() - q.x0()) * (q.z1() - q.z0()))).orElseThrow();
            int amx = (atd.x0() + atd.x1()) / 2, amz = (atd.z0() + atd.z1()) / 2;
            System.out.printf(Locale.ROOT, "[level0] atrium %s: ceiling %d in the middle, %d round the edge%n", atd, atr.ceil[amx][amz], atr.ceil[atd.x0() + 1][amz]);
            check(atr.ceil[amx][amz] >= BackroomsGenerator.HIGH, "the atrium's middle isn't high");
            BlockPos aCam = atr.origin.offset(atd.x0() + 1, 1, amz + 1);
            look(ctx, server, aCam.getX() + 0.5, aCam.getY(), aCam.getZ() + 0.5, Vec3.atCenterOf(atr.origin.offset(atd.x1() - 3, 6, amz)));
            snap(ctx, sp, "atrium");
            districtShot(ctx, sp, server, wet, null, "water_damage");

            // the basement: down the stairs from the floor above, and all of it reachable from their foot
            for (Layout L : List.of(cub, zig)) {
                var b = L.basement;
                check(b != null, "no basement under " + L.origin);
                Direction dir = b.down();
                BlockPos top = L.origin.offset(b.stairX(), 1, b.stairZ()).relative(dir, -1);
                BlockPos foot = L.origin.offset(b.stairX(), 0, b.stairZ()).relative(dir, Level0Basement.DEPTH + 2).atY(b.floorY() + 1);
                boolean[] walks = server.computeOnServer(s -> new boolean[]{
                        walk(s.overworld(), top, top, 16, q -> q.getY() == b.floorY() + 1),
                        walk(s.overworld(), foot, foot, 16, q -> q.getY() == L.origin.getY() + 1)});
                int floorBlocks = server.computeOnServer(s -> {
                    int n = 0;
                    for (int x = 0; x < BackroomsGenerator.SIZE; x++)
                        for (int z = 0; z < BackroomsGenerator.SIZE; z++)
                            if (s.overworld().getBlockState(new BlockPos(L.origin.getX() + x, b.floorY(), L.origin.getZ() + z)).is(BackroomsMod.BASEMENT_FLOOR)) n++;
                    return n;
                });
                int reach = server.computeOnServer(s -> flood(s.overworld(), foot, L));
                int open = 0;
                for (int x = 0; x < BackroomsGenerator.SIZE; x++)
                    for (int z = 0; z < BackroomsGenerator.SIZE; z++) if (b.plan().airTop[x][z] >= 2) open++;
                Integer layer = server.computeOnServer(s -> BackroomsTiles.get(s.overworld()).floorAt(L.tileX, L.tileZ, b.floorY() + 1));
                System.out.printf(Locale.ROOT, "[level0] basement under %s at y %d: stair %s from %s down %s, back up %s; %d floor blocks, %d of %d open columns walkable from the foot of the stair%n",
                        L.origin, b.floorY(), dir, top, walks[0], walks[1], floorBlocks, reach, open);
                check(walks[0] && walks[1], "can't walk the basement stair");
                check(floorBlocks > 30000, "the basement isn't there");
                check(reach >= open * 9 / 10, "much of the basement can't be reached");
                check(layer != null && layer == b.floorY(), "the basement isn't registered as a floor");
                check(b.lights() >= 6 && b.machines() >= 10, "the basement is bare");
            }
            var b = cub.basement;
            Direction dir = b.down();
            BlockPos top = cub.origin.offset(b.stairX(), 1, b.stairZ()).relative(dir, -2);
            look(ctx, server, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, Vec3.atCenterOf(top.relative(dir, 11).atY(b.floorY() + 1)));
            snap(ctx, sp, "basement_stairs_top");
            BlockPos foot = cub.origin.offset(b.stairX(), 0, b.stairZ()).relative(dir, Level0Basement.DEPTH + 4).atY(b.floorY() + 1);
            look(ctx, server, foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, Vec3.atCenterOf(foot.relative(dir, -6).above(4)));
            snap(ctx, sp, "basement_stairs_foot");
            // the basement itself: a hallway with pipes, and a room with machines (night vision on, then as it really is)
            BlockPos hall = server.computeOnServer(s -> basementView(s.overworld(), cub, true));
            BlockPos room = server.computeOnServer(s -> basementView(s.overworld(), cub, false));
            for (BlockPos[] v : new BlockPos[][]{{hall, null}, {room, null}}) {
                if (v[0] == null) continue;
                BlockPos at = v[0];
                Vec3 target = server.computeOnServer(s -> furthestView(s.overworld(), at));
                look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, target);
                snap(ctx, sp, v[0] == hall ? "basement_hallway" : "basement_room");
            }
            BlockPos puddle = server.computeOnServer(s -> {
                for (BlockPos q : find(s.overworld(), cub, st -> st.is(BackroomsMod.BASEMENT_PUDDLE), b.floorY() - cub.origin.getY() + 1))
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        if (standable(s.overworld(), q.relative(d, 2)) && standable(s.overworld(), q.relative(d, 1))) return q.relative(d, 2).immutable();
                return null;
            });
            if (puddle != null) {
                BlockPos at = server.computeOnServer(s -> {
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        if (s.overworld().getBlockState(puddle.relative(d, -2)).is(BackroomsMod.BASEMENT_PUDDLE)) return puddle.relative(d, -2);
                    return puddle;
                });
                look(ctx, server, puddle.getX() + 0.5, puddle.getY(), puddle.getZ() + 0.5, Vec3.atBottomCenterOf(at));
                snap(ctx, sp, "basement_puddle");
            }
            server.runCommand("effect clear @p minecraft:night_vision");
            if (hall != null) {
                Vec3 target = server.computeOnServer(s -> furthestView(s.overworld(), hall));
                look(ctx, server, hall.getX() + 0.5, hall.getY(), hall.getZ() + 0.5, target);
                snap(ctx, sp, "basement_hallway_dark");
            }

            // sanity: it drains in Level 0, Almond Water restores it, it hurts at zero, and it comes back outside
            ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            BlockPos lit = server.computeOnServer(s -> litSpot(s.overworld(), wet));
            Vec3 litView = server.computeOnServer(s -> furthestView(s.overworld(), lit));
            look(ctx, server, lit.getX() + 0.5, lit.getY(), lit.getZ() + 0.5, litView.add(0, 0.4, 0));
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                Sanity.set(p, 100);
                p.getFoodData().setFoodLevel(17);
                p.getFoodData().setSaturation(0);
            });
            ctx.waitTicks(120);
            float drained = server.computeOnServer(s -> Sanity.get(s.getPlayerList().getPlayers().getFirst()));
            String place = server.computeOnServer(s -> Sanity.place(s.overworld(), s.getPlayerList().getPlayers().getFirst()).name());
            boolean meter = ctx.computeOnClient(mc -> SanityHud.visible());
            float clientSees = ctx.computeOnClient(mc -> Sanity.get(mc.player));
            System.out.printf(Locale.ROOT, "[level0] in %s for 6 s: sanity 100 -> %.2f (the client sees %.2f); meter showing %s%n", place, drained, clientSees, meter);
            check(place.equals("LEVEL0"), "not in Level 0: " + place);
            check(drained < 100 && drained > 95, "sanity didn't drain gently: " + drained);
            check(meter, "the sanity meter isn't showing");
            check(Math.abs(clientSees - drained) < 1.5f, "the client doesn't see the player's sanity");
            server.runOnServer(s -> Sanity.set(s.getPlayerList().getPlayers().getFirst(), 30));
            ctx.waitTicks(40);
            snap(ctx, sp, "sanity_meter");
            float drunk = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                Sanity.set(p, 15);
                ItemStack bottle = new ItemStack(SanityItems.ALMOND_WATER);
                ItemStack left = bottle.finishUsingItem(s.overworld(), p);
                check(left.is(net.minecraft.world.item.Items.GLASS_BOTTLE) || p.getInventory().contains(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE)),
                        "no empty bottle left over");
                return Sanity.get(p);
            });
            System.out.printf(Locale.ROOT, "[level0] a bottle of Almond Water: sanity 15 -> %.1f%n", drunk);
            check(drunk >= 49 && drunk <= 51, "Almond Water should restore 35: " + drunk);
            server.runCommand("difficulty easy");
            float hp0 = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                Sanity.set(p, 0);
                p.getFoodData().setFoodLevel(17);                    // too hungry to heal
                p.getFoodData().setSaturation(0);
                return p.getHealth();
            });
            ctx.waitTicks(220);
            float hp1 = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth());
            server.runCommand("difficulty peaceful");
            System.out.printf(Locale.ROOT, "[level0] at zero sanity for 11 s: health %.1f -> %.1f%n", hp0, hp1);
            check(hp1 < hp0, "zero sanity didn't hurt");
            tp(ctx, server, 60.5, -60, 60.5, 0, 0);                 // out on the grass
            server.runOnServer(s -> Sanity.set(s.getPlayerList().getPlayers().getFirst(), 50));
            ctx.waitTicks(110);
            float outside = server.computeOnServer(s -> Sanity.get(s.getPlayerList().getPlayers().getFirst()));
            System.out.printf(Locale.ROOT, "[level0] outside for 5.5 s: sanity 50 -> %.2f%n", outside);
            check(outside > 51, "sanity didn't recover outside");
            server.runCommand("gamemode creative @p");
            System.out.println("[level0] done");
        }
    }

    // ---------------------------------------------------------------- plans

    /** Many plans: every new kind of district turns up, stockrooms come with boxes, and everything is still reachable. */
    private static void checkPlans() {
        int seeds = 120;
        int[] kinds = new int[Kind.values().length];
        int stockSections = 0, boxes = 0;
        for (int seed = 0; seed < seeds; seed++) {
            int c = BackroomsGenerator.CELLS / 2;
            Layout L = BackroomsGenerator.plan(RandomSource.create(1000 + seed), false, c, c);
            for (var d : L.districts) kinds[d.kind().ordinal()]++;
            if (L.districts.stream().anyMatch(d -> d.kind() == Kind.STOCKROOMS)) { stockSections++; boxes += L.supplyBoxes; }
        }
        StringBuilder sb = new StringBuilder();
        for (Kind k : Kind.values()) sb.append(k.name().toLowerCase(Locale.ROOT)).append('=').append(kinds[k.ordinal()]).append(' ');
        System.out.printf(Locale.ROOT, "[level0] %d plans: %s; sections with stockrooms %d (%.1f supply boxes each)%n",
                seeds, sb.toString().trim(), stockSections, boxes / (double) Math.max(1, stockSections));
        for (Kind k : new Kind[]{Kind.CUBICLES, Kind.ZIGZAG, Kind.ATRIUM, Kind.STOCKROOMS}) check(kinds[k.ordinal()] >= 5, "too few " + k);
        check(stockSections >= seeds / 4 && stockSections <= seeds * 3 / 4, "stockrooms should be in about half the sections: " + stockSections);
        check(boxes >= stockSections * 3, "stockrooms are short of boxes");
    }

    // ---------------------------------------------------------------- helpers

    private static int themeIndex(String name) {
        for (int i = 0; i < BackroomsGenerator.THEMES.length; i++) if (BackroomsGenerator.THEMES[i].name().equals(name)) return i;
        throw new AssertionError("no theme " + name);
    }

    private static int count(ServerLevel lv, Layout L, java.util.function.Predicate<BlockState> what, int dy0, int dy1) {
        int n = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < BackroomsGenerator.SIZE; x++)
            for (int z = 0; z < BackroomsGenerator.SIZE; z++)
                for (int dy = dy0; dy <= dy1; dy++)
                    if (what.test(lv.getBlockState(p.set(L.origin.getX() + x, L.origin.getY() + dy, L.origin.getZ() + z)))) n++;
        return n;
    }

    private static List<BlockPos> find(ServerLevel lv, Layout L, java.util.function.Predicate<BlockState> what, int dy) {
        List<BlockPos> out = new ArrayList<>();
        for (int x = 0; x < BackroomsGenerator.SIZE; x++)
            for (int z = 0; z < BackroomsGenerator.SIZE; z++) {
                BlockPos q = L.origin.offset(x, dy, z);
                if (what.test(lv.getBlockState(q))) out.add(q);
            }
        return out;
    }

    private static boolean passable(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p).getCollisionShape(lv, p).isEmpty();
    }

    private static boolean standable(ServerLevel lv, BlockPos p) {
        return passable(lv, p) && passable(lv, p.above()) && !passable(lv, p.below());
    }

    /** An open spot (feet) a few blocks from {@code at}, on the same floor, with a clear line to it. */
    private static BlockPos openSpotNear(ServerLevel lv, BlockPos at, int dMin, int dMax) {
        for (int d = dMax; d >= dMin; d--)
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                BlockPos q = BlockPos.containing(at.getX() + 0.5 + Math.cos(a) * d, at.getY(), at.getZ() + 0.5 + Math.sin(a) * d);
                if (!standable(lv, q) || !lv.getBlockState(q.above(2)).isAir()) continue;
                var hit = lv.clip(new net.minecraft.world.level.ClipContext(Vec3.atCenterOf(q).add(0, 1.1, 0), Vec3.atCenterOf(at),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(at)) return q;
            }
        return at.above();
    }

    /** A photo inside a district of this kind (or anywhere open, for null): from near a corner, looking across it. */
    private void districtShot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Layout L, Kind kind, String name) {
        var d = kind == null ? L.districts.stream().filter(q -> q.kind() != Kind.HALLWAY).max(java.util.Comparator.comparingInt(q -> (q.x1() - q.x0()) * (q.z1() - q.z0()))).orElseThrow()
                : L.districts.stream().filter(q -> q.kind() == kind).max(java.util.Comparator.comparingInt(q -> (q.x1() - q.x0()) * (q.z1() - q.z0()))).orElseThrow();
        int cx = (d.x0() + d.x1()) / 2, cz = (d.z0() + d.z1()) / 2;
        BlockPos cam = null;
        for (int r = 0; r < 20 && cam == null; r++)
            for (int[] c : new int[][]{{d.x0() + 1 + r, d.z0() + 1 + r}, {d.x1() - 1 - r, d.z1() - 1 - r}, {d.x0() + 1 + r, d.z1() - 1 - r}, {d.x1() - 1 - r, d.z0() + 1 + r}})
                if (L.airTop[c[0]][c[1]] >= 3 && L.extras.stream().noneMatch(e -> e[0] == c[0] && e[2] == c[1])) { cam = L.origin.offset(c[0], 1, c[1]); break; }
        if (cam == null) cam = L.origin.offset(cx, 1, cz);
        BlockPos at = cam;
        double up = kind == Kind.ATRIUM ? 5 : 1.4;
        look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Vec3.atCenterOf(L.origin.offset(cx, 1, cz)).add(0, up, 0));
        snap(ctx, sp, name);
    }

    /** A spot in the basement: in a hallway under its pipes, or in a room by a machine. */
    private static BlockPos basementView(ServerLevel lv, Layout L, boolean hallway) {
        var b = L.basement;
        int y = b.floorY() + 1;
        RandomSource r = RandomSource.create(7);
        for (int t = 0; t < 20000; t++) {
            int x = 10 + r.nextInt(BackroomsGenerator.SIZE - 20), z = 10 + r.nextInt(BackroomsGenerator.SIZE - 20);
            BlockPos q = new BlockPos(L.origin.getX() + x, y, L.origin.getZ() + z);
            if (!standable(lv, q) || b.plan().airTop[x][z] < 4) continue;
            if (hallway) {
                int pipes = 0;
                for (int k = -3; k <= 3; k++)
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        if (lv.getBlockState(q.relative(d, Math.abs(k)).above(3)).is(BackroomsMod.RUSTED_PIPE)) pipes++;
                if (pipes >= 6) return q;
            } else {
                int machines = 0;
                for (BlockPos m : BlockPos.betweenClosed(q.offset(-5, 0, -5), q.offset(5, 0, 5)))
                    if (lv.getBlockState(m).getBlock() instanceof net.lal.backrooms.fisher_mill.MachineBlock) machines++;
                if (machines >= 2) return q;
            }
        }
        return null;
    }

    /** Where to look from here: the horizontal direction with the longest clear view. */
    private static Vec3 furthestView(ServerLevel lv, BlockPos at) {
        Vec3 eye = Vec3.atBottomCenterOf(at).add(0, 1.62, 0), best = eye.add(1, 0, 0);
        double far = -1;
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8;
            Vec3 to = eye.add(Math.cos(a) * 60, 0, Math.sin(a) * 60);
            var hit = lv.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
            double d = hit.getLocation().distanceTo(eye);
            if (d > far) { far = d; best = to; }
        }
        return best.add(0, -0.4, 0);
    }

    /** A lit open spot on a section's floor. */
    private static BlockPos litSpot(ServerLevel lv, Layout L) {
        for (int x = 20; x < BackroomsGenerator.SIZE - 20; x++)
            for (int z = 20; z < BackroomsGenerator.SIZE - 20; z++) {
                BlockPos q = L.origin.offset(x, 1, z);
                if (L.light[x][z] > 0 && L.airTop[x][z] >= 3 && standable(lv, q)) return q;
            }
        return L.spawn;
    }

    /** How many basement columns can be walked to from {@code start}, on the basement floor. */
    private static int flood(ServerLevel lv, BlockPos start, Layout L) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
        seen.add(start);
        q.add(start);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                int x = n.getX() - L.origin.getX(), z = n.getZ() - L.origin.getZ();
                if (x < 0 || z < 0 || x >= BackroomsGenerator.SIZE || z >= BackroomsGenerator.SIZE) continue;
                // passable at the feet and head (machines, boxes and puddles aside: you go round or over them)
                boolean open = (passable(lv, n) || L.basement.plan().airTop[x][z] >= 2) && passable(lv, n.above());
                if (open && seen.add(n)) q.add(n);
            }
        }
        return seen.size();
    }

    /** Walks like a player: along, down drops of up to three, up one block only by stairs; true if it gets somewhere {@code goal} likes. */
    private static boolean walk(ServerLevel lv, BlockPos start, BlockPos around, int r, java.util.function.Predicate<BlockPos> goal) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
        seen.add(start);
        q.add(start);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (goal.test(p)) return true;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (Math.abs(n.getX() - around.getX()) > r || Math.abs(n.getZ() - around.getZ()) > r) continue;
                BlockPos to = null;
                if (standable(lv, n)) to = n;
                else if (standable(lv, n.above()) && passable(lv, p.above(2)) && lv.getBlockState(n).getBlock() instanceof StairBlock) to = n.above();
                else if (passable(lv, n) && passable(lv, n.above()))
                    for (int k = 1; k <= 3 && to == null; k++) {
                        if (!passable(lv, n.below(k - 1))) break;
                        if (standable(lv, n.below(k))) to = n.below(k);
                    }
                if (to != null && seen.add(to)) q.add(to);
            }
        }
        return false;
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
