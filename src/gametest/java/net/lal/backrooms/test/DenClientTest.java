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
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.FullGeneratorBlock;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.fisher_mill.BloodDecalBlock;
import net.lal.backrooms.fisher_mill.BloodPieces;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillBones;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.fisher_mill.MomoDenChestBlock;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.fisher_mill.SlidingDoorBlock;
import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
import net.lal.backrooms.fisher_mill.SlimeWalkerEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Fisher Mill's basement (muddy, and dry), Momo's den (the door, blood, hoard,
 * nest, momolings, the padlocked chest and what happens when you rob it, the den's items),
 * and the Full Backrooms Generator.
 */
public class DenClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 160;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.mind.Deception.legacy = true;          // her old, predictable answers: these check her basics
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = true;   // these check the alpha Level 0 layout
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.fisher_mill.FisherMillPortal.inPlace = true;   // the mill built over the hole, in the test world
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty normal");
            server.runCommand("gamemode survival @p");
            for (String id : new String[]{"entity.momoling.squeak", "entity.momoling.hurt", "entity.momoling.angry"})
                check(ctx.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", id)) != null),
                        "sound not loaded: " + id);

            // ---- a mill, with its basements and its den
            BlockPos gen = new BlockPos(5000, 0, 5000);
            tp(ctx, server, 5000.5, 1, 4990.5, 0, 0);
            FisherMillGenerator.Mill mill = server.computeOnServer(s -> FisherMillGenerator.generate(lvl(s), gen, Direction.WEST, RandomSource.create()));
            check(mill != null, "no mill");
            int b1 = mill.min().getY() - FisherMillGenerator.BH;
            BlockPos lo = mill.basementMin(), hi = new BlockPos(mill.max().getX(), mill.min().getY() - 1, mill.max().getZ());
            int[] c = server.computeOnServer(s -> {
                int mud = 0, water = 0, moss = 0, hanging = 0, posters = 0, lit = 0;
                for (BlockPos q : BlockPos.betweenClosed(lo, hi)) {
                    var st = lvl(s).getBlockState(q);
                    if (q.getY() == b1 && st.is(net.lal.backrooms.fisher_mill.MillBlocks.MUD)) mud++;
                    else if (st.is(Blocks.WATER)) water++;
                    else if (st.is(BackroomsMod.MOSS_DRAPE)) moss++;
                    else if (st.is(BackroomsMod.HANGING_MOSS)) hanging++;
                    else if (st.is(BackroomsMod.MOMO_POSTER)) posters++;
                    else if (st.is(BackroomsMod.INDUSTRIAL_LAMP) && st.getValue(net.lal.backrooms.fisher_mill.IndustrialLampBlock.LIT)) lit++;
                }
                return new int[]{mud, water, moss, hanging, posters, lit};
            });
            System.out.printf(Locale.ROOT, "[den-test] basements: %d mud, %d water, %d moss on the walls, %d hanging, %d pictures of her, %d lamps lit%n",
                    c[0], c[1], c[2], c[3], c[4], c[5]);
            check(c[0] > 1200 && c[0] < 4500, "the basement should be muddy only in some parts");          // [ANSWER 25 Dec]
            check(c[1] == 0, "the basement is flooded");
            check(c[2] > 80 && c[3] > 15, "not enough moss");
            // painted block, damp, and no brick any more [ANSWER 25 Dec]; and rooms, not just columns
            int[] w = server.computeOnServer(s -> {
                int plain = 0, brick = 0, gens = 0, shelves = 0;
                for (BlockPos q : BlockPos.betweenClosed(lo, hi)) {
                    var st = lvl(s).getBlockState(q);
                    if (st.is(BackroomsMod.FISHER_MILL_MOSSY_BRICK) || st.is(BackroomsMod.FISHER_MILL_BRICK)) brick++;
                    else if (st.is(net.lal.backrooms.fisher_mill.MillBlocks.DAMP)) plain++;
                    else if (q.getY() > b1 && st.is(BackroomsMod.MACHINES.get(net.lal.backrooms.fisher_mill.MachineBlock.Kind.GENERATOR))) gens++;
                    else if (q.getY() > b1 && (st.is(BackroomsMod.MACHINES.get(net.lal.backrooms.fisher_mill.MachineBlock.Kind.SHELF))
                            || st.is(BackroomsMod.MACHINES.get(net.lal.backrooms.fisher_mill.MachineBlock.Kind.PIPE_SHELF)))) shelves++;
                }
                return new int[]{plain, brick, gens, shelves};
            });
            System.out.printf(Locale.ROOT, "[den-test] basement walls: %d damp painted block, %d brick (%.0f%%); %d supply closets, %d generator rooms, %d generators, %d shelves%n",
                    w[0], w[1], 100.0 * w[1] / (w[0] + w[1]), mill.basementClosets(), mill.basementGeneratorRooms(), w[2], w[3]);
            check(w[0] > 10000 && w[1] == 0, "the basement should be damp painted block, with no brick left");
            check(mill.basementClosets() >= 1 && mill.basementGeneratorRooms() >= 1 && w[2] >= 6 && w[3] >= 10, "the muddy basement needs its closets and generator rooms");
            // rooms and corridors, low places (2 and 3 high), and you can walk to nearly all of it
            int[] plan = server.computeOnServer(s -> basementPlan(lvl(s), mill, b1, Path.of("screenshots", String.format("%02d_basement_floor_plan.png", shot))));
            shot++;
            System.out.printf(Locale.ROOT, "[den-test] muddy basement plan: %d open columns (%d of them 2 high, %d 3 high), %d wall, %d furnished; %d of %d open columns reachable from the stairs (%d%%)%n",
                    plan[0], plan[1], plan[2], plan[3], plan[4], plan[5], plan[0], plan[5] * 100 / Math.max(1, plan[0]));
            check(plan[3] > 2500, "the muddy basement should have walls, not be open");
            check(plan[1] + plan[2] > 30, "the muddy basement should have its low places");
            check(plan[5] * 100 >= plan[0] * 90, "too much of the muddy basement is cut off");
            // and another mill's, to show they differ
            FisherMillGenerator.Mill mill2 = server.computeOnServer(s -> FisherMillGenerator.generate(lvl(s), new BlockPos(5000, 0, 5600), Direction.WEST, RandomSource.create()));
            check(mill2 != null, "no second mill");
            int b1b = mill2.min().getY() - FisherMillGenerator.BH;
            server.computeOnServer(s -> basementPlan(lvl(s), mill2, b1b, Path.of("screenshots", String.format("%02d_basement_floor_plan_2.png", shot))));
            shot++;
            check(c[4] >= 4 && c[4] <= 10, "pictures of Momo should be rare but there");
            check(c[5] == 0, "a lamp works down there");
            int leaks = server.computeOnServer(s -> {
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(lo, hi))
                    if ((q.getX() == lo.getX() || q.getX() == hi.getX() || q.getZ() == lo.getZ() || q.getZ() == hi.getZ())
                            && !lvl(s).getBlockState(q).isSolidRender()) n++;
                return n;
            });
            check(leaks == 0, leaks + " holes in the basement's outside wall");
            // you can walk down there from the way in
            boolean[] down = server.computeOnServer(s -> reachesBasements(lvl(s), mill, b1, mill.denDoor().door().north()));
            System.out.printf(Locale.ROOT, "[den-test] walking from the crawl hole: basement %s, Momo's door %s%n", down[0], down[1]);
            check(down[0], "the basement can't be reached");
            check(down[1], "you can't get to Momo's door through the basement's rooms");

            // ---- the den
            var door = mill.denDoor();
            check(server.computeOnServer(s -> lvl(s).getBlockState(door.door()).getValue(SlidingDoorBlock.VARIANT)) == SlidingDoorBlock.DEN_SHEET,
                    "the den door doesn't say PLEASE NO DONT OPEN");
            BlockPos chest = mill.denChest();
            BlockPos doorAt = mill.denDoor().door();                          // the den: behind its door, 22 x 19
            AABB den = new AABB(doorAt.getX() - 10, doorAt.getY(), doorAt.getZ() + 2, doorAt.getX() + 13, doorAt.getY() + 5, doorAt.getZ() + 21);
            Direction chestFace = server.computeOnServer(s -> lvl(s).getBlockState(chest).getValue(MomoDenChestBlock.FACING));
            int[] d = server.computeOnServer(s -> {
                int blood = 0, hoard = 0, nest = 0, graffiti = 0;
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(den.minX, den.minY, den.minZ), BlockPos.containing(den.maxX, den.maxY, den.maxZ))) {
                    var st = lvl(s).getBlockState(q);
                    if (st.is(BackroomsMod.BLOOD_STAIN)) blood++;
                    else if (st.is(BackroomsMod.MOMO_HOARD)) hoard++;
                    else if (st.is(BackroomsMod.MOMO_NEST)) nest++;
                    else if (st.is(BackroomsMod.GRAFFITI_DECAL) || BackroomsMod.FISHER_MILL_GRAFFITI.contains(st.getBlock())) graffiti++;
                }
                return new int[]{blood, hoard, nest, graffiti};
            });
            var lings = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(MomolingEntity.class, den.inflate(4)));
            double minH = lings.stream().mapToDouble(m -> m.getBbHeight()).min().orElse(0), maxH = lings.stream().mapToDouble(m -> m.getBbHeight()).max().orElse(0);
            System.out.printf(Locale.ROOT, "[den-test] den: %d blood stains, %d piles of hoard, %d of nest, %d graffiti; %d momolings %.2f to %.2f blocks tall%n",
                    d[0], d[1], d[2], d[3], lings.size(), minH, maxH);
            check(d[0] >= 20 && d[1] >= 20 && d[2] == 9, "the den is missing its blood, hoard or nest");
            check(d[3] == 0, "graffiti in Momo's den");
            // steel shelving, pipes, clutter, and walls that aren't just a box
            int[] fit = server.computeOnServer(s -> {
                int shelves = 0, pipes = 0, junk = 0, inner = 0;
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(den.minX, den.minY, den.minZ), BlockPos.containing(den.maxX - 1, den.maxY, den.maxZ - 1))) {
                    var st = lvl(s).getBlockState(q);
                    if (st.is(BackroomsMod.STEEL_SHELVING) && st.getValue(net.lal.backrooms.fisher_mill.SteelShelvingBlock.PART) == 0) shelves++;
                    else if (st.is(BackroomsMod.RUSTED_PIPE)) pipes++;
                    else if (st.getBlock() instanceof net.lal.backrooms.fisher_mill.MachineBlock || st.is(BackroomsMod.FISHER_MILL_DEBRIS)) junk++;
                    if (q.getY() == doorAt.getY() + 1 && (st.is(net.lal.backrooms.fisher_mill.MillBlocks.DAMP) || st.is(BackroomsMod.FISHER_MILL_CONCRETE) || st.is(BackroomsMod.FISHER_MILL_BRICK) || st.is(BackroomsMod.FISHER_MILL_MOSSY_CONCRETE) || st.is(BackroomsMod.FISHER_MILL_MOSSY_BRICK)))
                        inner++;                                       // wall inside the den's outline
                }
                return new int[]{shelves, pipes, junk, inner};
            });
            System.out.printf(Locale.ROOT, "[den-test] den: %d steel shelving units, %d pipe blocks, %d bits of clutter, %d columns of wall standing inside its outline%n", fit[0], fit[1], fit[2], fit[3]);
            check(fit[0] >= 3 && fit[1] >= 30 && fit[2] >= 25, "the den needs its shelving, pipes and clutter");
            check(fit[3] >= 40, "the den's walls should have some shape to them");
            // the blood: lots of different stains, of different sizes, off the block grid, and no stain twice within 12 blocks
            int[] bl = server.computeOnServer(s -> {
                java.util.Map<Integer, List<BlockPos>> byPiece = new java.util.HashMap<>();
                java.util.Set<Integer> offsets = new java.util.HashSet<>();
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(den.minX, den.minY, den.minZ), BlockPos.containing(den.maxX, den.maxY, den.maxZ))) {
                    var st = lvl(s).getBlockState(q);
                    if (!st.is(BackroomsMod.BLOOD_STAIN)) continue;
                    byPiece.computeIfAbsent(BloodPieces.pieceOf(st.getValue(BloodDecalBlock.TILE)), k -> new ArrayList<>()).add(q.immutable());
                    offsets.add(st.getValue(BloodDecalBlock.OFFSET));
                }
                int multi = 0, tooClose = 0;
                for (var e : byPiece.entrySet()) {
                    int[] p = BloodPieces.PIECES[e.getKey()];
                    if (p[0] * p[1] > 1) multi++;
                    List<BlockPos> qs = e.getValue();
                    for (int i = 0; i < qs.size(); i++)
                        for (int j = i + 1; j < qs.size(); j++) {
                            double dd = Math.sqrt(qs.get(i).distSqr(qs.get(j)));
                            if (dd > 2.9 && dd < FisherMillGenerator.BLOOD_REPEAT_GAP - 1.5) tooClose++;      // blocks of one stain are within 1.5 of each other
                        }
                }
                return new int[]{byPiece.size(), offsets.size(), multi, tooClose};
            });
            System.out.printf(Locale.ROOT, "[den-test] blood: %d different stains of the 50 (%d of them bigger than a block), at %d different offsets; %d repeats too close%n",
                    bl[0], bl[2], bl[1], bl[3]);
            check(bl[0] >= 20 && bl[2] >= 5 && bl[1] >= 5, "the den should have lots of different blood stains, of different sizes, off the block grid");
            check(bl[3] == 0, "the same blood stain within 12 blocks of itself");
            // the dead: slumped against the walls, lying where they crawled, and in pieces
            List<BlockPos> dead = server.computeOnServer(s -> {
                List<BlockPos> l = new ArrayList<>();
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(den.minX, doorAt.getY(), den.minZ), BlockPos.containing(den.maxX, doorAt.getY(), den.maxZ))) if (lvl(s).getBlockState(q).is(MillBlocks.BONES)) l.add(q.immutable());
                return l;
            });
            int[] bones = server.computeOnServer(s -> {
                int[] n = new int[4];
                for (BlockPos q : dead) {
                    var st = lvl(s).getBlockState(q);
                    int k = st.getValue(MillBones.KIND);
                    n[k < MillBones.SITTING ? 0 : k < MillBones.CRAWLING ? 1 : 2]++;
                    if (k < MillBones.SITTING && !lvl(s).getBlockState(q.relative(st.getValue(MillBlocks.FACING).getOpposite())).isSolidRender() || !st.getCollisionShape(lvl(s), q).isEmpty()) n[3]++;
                }
                return n;
            });
            System.out.printf(Locale.ROOT, "[den-test] the dead: %d slumped against walls, %d lying, %d pieces%n", bones[0], bones[1], bones[2]);
            check(bones[0] >= 5 && bones[1] >= 1 && bones[2] >= 6, "the den is short of skeletons");
            check(bones[3] == 0, "a skeleton leaning on nothing, or in the way");
            check(lings.size() >= 6 && lings.size() <= 9, "momolings: wrong number");
            check(minH >= 0.24 && maxH <= 1.26, "momolings should be a quarter of a block to 1.25 blocks tall");
            check(lings.stream().noneMatch(MomolingEntity::isAngry) && lings.stream().allMatch(m -> m.getTarget() == null), "momolings should be passive");
            check(server.computeOnServer(s -> lvl(s).getBlockState(chest).getValue(MomoDenChestBlock.LOCKED)), "the den chest isn't locked");

            // the door opens
            server.runOnServer(s -> SlidingDoorBlock.slide(lvl(s), door.door()));
            check(server.computeOnServer(s -> lvl(s).getBlockState(door.open()).is(BackroomsMod.SLIDING_DOOR)), "the den door won't open");

            // photos (night vision, it's black down there)
            hud(ctx, false);
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            BlockPos dd = door.door();
            look(ctx, server, dd.getX() - 0.5, dd.getY(), dd.getZ() - 4.5, Vec3.atCenterOf(dd).add(-0.5, 0.8, 0));
            server.runOnServer(s -> SlidingDoorBlock.slide(lvl(s), door.open()));
            snap(ctx, sp, "den_door");
            server.runOnServer(s -> SlidingDoorBlock.slide(lvl(s), door.door()));
            look(ctx, server, dd.getX() - 0.5, dd.getY(), dd.getZ() + 2.5, Vec3.atCenterOf(chest).add(0, 0.5, 0));
            snap(ctx, sp, "den_inside");
            BlockPos chestCam = chest.relative(chestFace, 3).relative(chestFace.getClockWise());
            look(ctx, server, chestCam.getX() + 0.5, chestCam.getY(), chestCam.getZ() + 0.5, Vec3.atCenterOf(chest));
            snap(ctx, sp, "den_chest_and_nest");
            // a shelving unit, and the shape of the place from one corner
            Vec3[] shelfView = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(den.minX, doorAt.getY(), den.minZ), BlockPos.containing(den.maxX, doorAt.getY(), den.maxZ))) {
                    var st = lvl(s).getBlockState(q);
                    if (!st.is(BackroomsMod.STEEL_SHELVING) || st.getValue(net.lal.backrooms.fisher_mill.SteelShelvingBlock.PART) != 0) continue;
                    Direction out = st.getValue(net.lal.backrooms.fisher_mill.SteelShelvingBlock.FACING);
                    for (int dist = 4; dist >= 2; dist--) {
                        BlockPos cam = q.relative(out, dist).relative(out.getCounterClockWise());
                        if (passable(lvl(s), cam) && passable(lvl(s), cam.above()))
                            return new Vec3[]{Vec3.atBottomCenterOf(cam), Vec3.atCenterOf(q.relative(out.getCounterClockWise())).add(0, 0.9, 0).relative(out.getCounterClockWise(), -0.5)};
                    }
                }
                return null;
            });
            if (shelfView != null) { look(ctx, server, shelfView[0].x, shelfView[0].y, shelfView[0].z, shelfView[1]); snap(ctx, sp, "den_steel_shelving"); }
            look(ctx, server, dd.getX() + 9.5, dd.getY(), dd.getZ() + 3.5, new Vec3(dd.getX() - 4, dd.getY() + 1.5, dd.getZ() + 14));
            snap(ctx, sp, "den_shape");
            // the den's own ambience
            for (String id : new String[]{"ambient.backrooms.den", "ambient.backrooms.den.rustle", "ambient.backrooms.den.drip", "ambient.backrooms.den.creak",
                    "ambient.backrooms.den.musicbox", "ambient.backrooms.den.hum", "ambient.backrooms.den.breath"})
                check(ctx.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", id)) != null),
                        "sound not loaded: " + id);
            tp(ctx, server, chestCam.getX() + 0.5, chestCam.getY(), chestCam.getZ() + 0.5, 0, 0);    // by her chest: deep in the den
            ctx.waitTicks(25);
            // every sound of the mill, the den and the thing in the mud is there to play, with its files, and an occasional one plays beside you, not off at the middle of the world
            String wrong = ctx.computeOnClient(mc -> {
                StringBuilder no = new StringBuilder();
                for (var e : net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT) {
                    String id = e.location().getPath();
                    if (!e.location().getNamespace().equals("backrooms") || !id.contains("backrooms.mill") && !id.contains("backrooms.den") && !id.contains("slime_") && !id.contains("momos_bell") && !id.contains("old_medicine")) continue;
                    var set = mc.getSoundManager().getSoundEvent(e.location());
                    if (set == null || set.getWeight() == 0) no.append(id).append(' ');
                }
                var it = net.lal.backrooms.client.LevelAmbience.near(mc, net.lal.backrooms.LevelSounds.DEN_RUSTLE, net.minecraft.util.RandomSource.create(), 3, 0, 0);
                double far = new Vec3(it.getX(), it.getY(), it.getZ()).distanceTo(mc.player.getEyePosition());
                return no + (it.isRelative() || far > 3.5 ? "an occasional sound played " + far + " blocks off" : "");
            });
            check(wrong.isEmpty(), "sounds missing or misplaced: " + wrong);
            var inDen = ctx.computeOnClient(mc -> net.lal.backrooms.client.LevelAmbience.current());
            BlockPos outside = mill.at(138, 1 - FisherMillGenerator.BH, 62);
            tp(ctx, server, outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5, 0, 0);
            ctx.waitTicks(25);
            var inBasement = ctx.computeOnClient(mc -> net.lal.backrooms.client.LevelAmbience.current());
            System.out.printf(Locale.ROOT, "[den-test] ambience: in the den -> %s, out in the basement by the stairs -> %s%n", inDen, inBasement);
            check(inDen == net.lal.backrooms.client.LevelAmbience.Place.DEN, "the den should have its own ambience");
            check(inBasement != net.lal.backrooms.client.LevelAmbience.Place.DEN, "the den's ambience shouldn't play out in the basement");
            if (!lings.isEmpty()) {
                // the biggest of them, from a few steps off and then up close
                MomolingEntity one = lings.stream().max(java.util.Comparator.comparingDouble(e -> e.getBbHeight())).get();
                server.runOnServer(s -> one.setNoAi(true));
                Vec3 m = one.position();
                look(ctx, server, m.x + 2.5, m.y, m.z + 3, m.add(0, 0.4, 0));
                snap(ctx, sp, "den_momolings");
                server.runOnServer(s -> {
                    one.setNoAi(true);
                    one.setYRot(0); one.setYHeadRot(0); one.setYBodyRot(0);    // facing south, at the camera
                });
                ctx.waitTicks(4);
                Vec3 o = one.position();
                Vec3 face = new Vec3(0.25, 0, 1.3);
                look(ctx, server, o.x + face.x, o.y, o.z + face.z, o.add(0, one.getBbHeight() * 0.7, 0));
                snap(ctx, sp, "den_momoling_closeup");
                server.runOnServer(s -> one.setNoAi(false));
            }
            for (BlockPos q : dead) {                                       // each of them, from in front
                double[] v = server.computeOnServer(s -> {
                    var st = lvl(s).getBlockState(q);
                    int k = st.getValue(MillBones.KIND);
                    if (k >= MillBones.CRAWLING && shotBones > 9) return null;
                    Direction f = st.getValue(MillBlocks.FACING);
                    for (double far : new double[]{2.6, 2, 1.5}) for (double side : new double[]{.9, -.9, 0}) {
                        double x = q.getX() + .5 + f.getStepX() * far + f.getClockWise().getStepX() * side, z = q.getZ() + .5 + f.getStepZ() * far + f.getClockWise().getStepZ() * side;
                        BlockPos stand = BlockPos.containing(x, q.getY(), z);
                        if (lvl(s).getBlockState(stand).getCollisionShape(lvl(s), stand).isEmpty() && passable(lvl(s), stand.above())) return new double[]{x, z};
                    }
                    return null;
                });
                if (v == null) continue;
                look(ctx, server, v[0], q.getY(), v[1], Vec3.atCenterOf(q));
                snap(ctx, sp, "den_dead_" + shotBones++);
            }
            // the whole den, from the nest end looking back at the door
            look(ctx, server, chest.getX() + 0.5, chest.getY() + 1, chest.getZ() - 0.5, Vec3.atCenterOf(dd).add(0, -0.5, 0));
            snap(ctx, sp, "den_from_the_nest");
            BlockPos wallCam = server.computeOnServer(s -> {                // the wall with the most blood on it, from 3 blocks off
                BlockPos best = null;
                int most = 0;
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(den.minX, chest.getY(), den.minZ), BlockPos.containing(den.maxX, chest.getY(), den.maxZ))) {
                    var st = lvl(s).getBlockState(q.above());
                    if (!st.is(BackroomsMod.BLOOD_STAIN)) continue;
                    Direction out = st.getValue(BloodDecalBlock.FACING);
                    int n = 0;
                    for (int k = -3; k <= 3; k++) for (int y = 0; y <= 3; y++) if (lvl(s).getBlockState(q.relative(out.getClockWise(), k).above(y)).is(BackroomsMod.BLOOD_STAIN)) n++;
                    if (n > most && passable(lvl(s), q.relative(out, 3)) && passable(lvl(s), q.relative(out, 3).above())) { most = n; best = q.above().immutable(); }
                }
                return best;
            });
            if (wallCam != null) {
                Direction out = server.computeOnServer(s -> lvl(s).getBlockState(wallCam).getValue(BloodDecalBlock.FACING));
                BlockPos cam = wallCam.relative(out, 3).below();
                look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(wallCam).add(0, 0.6, 0));
                snap(ctx, sp, "den_blood_wall");
            }
            // a lineup outside the door: momolings from a quarter of a block to a block, and Momo herself
            BlockPos row = dd.north(5);
            server.runOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(row.offset(-5, 0, -6), row.offset(5, 2, 1)))
                    lvl(s).setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                double[] hs = {0.25, 0.4, 0.55, 0.75};
                for (int i = 0; i < hs.length; i++) {
                    MomolingEntity e = MomoEntities.MOMOLING.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    e.setNoAi(true);
                    e.setHeightBlocks(hs[i]);
                    e.setPos(row.getX() - 3.5 + i * 1.6, row.getY(), row.getZ() + 0.5);
                    e.setYRot(180); e.setYHeadRot(180); e.setYBodyRot(180);
                    e.addTag("lineup");
                    lvl(s).addFreshEntity(e);
                }
                MomoEntity m = MomoEntities.MOMO.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                m.setNoAi(true);
                m.setPos(row.getX() + 3.3, row.getY(), row.getZ() + 0.5);
                m.setYRot(180); m.setYHeadRot(180); m.setYBodyRot(180);
                m.addTag("lineup");
                lvl(s).addFreshEntity(m);
            });
            look(ctx, server, row.getX() + 0.5, row.getY(), row.getZ() - 4.5, new Vec3(row.getX() + 0.5, row.getY() + 0.7, row.getZ() + 0.5));
            snap(ctx, sp, "momolings_lineup");
            look(ctx, server, row.getX() - 2.2, row.getY(), row.getZ() - 1.4, new Vec3(row.getX() - 2.4, row.getY() + 0.3, row.getZ() + 0.5));
            snap(ctx, sp, "momolings_lineup_low");
            clearStill(server);
            look(ctx, server, mill.min().getX() + 40.5, b1 + 1, mill.min().getZ() + 30.5, new Vec3(mill.min().getX() + 70, b1 + 1.5, mill.min().getZ() + 60));
            snap(ctx, sp, "basement_muddy");
            for (var kind : new net.lal.backrooms.fisher_mill.MachineBlock.Kind[]{net.lal.backrooms.fisher_mill.MachineBlock.Kind.GENERATOR, net.lal.backrooms.fisher_mill.MachineBlock.Kind.SHELF,
                    net.lal.backrooms.fisher_mill.MachineBlock.Kind.BOILER}) {
                Vec3[] view = server.computeOnServer(s -> roomView(lvl(s), player(s), lo.atY(b1 + 1), hi.atY(b1 + 1), BackroomsMod.MACHINES.get(kind)));
                if (view == null) { System.out.println("[den-test] no view of a " + kind); continue; }
                look(ctx, server, view[0].x, view[0].y, view[0].z, view[1]);
                snap(ctx, sp, switch (kind) { case GENERATOR -> "basement_generator_room"; case SHELF -> "basement_supply_closet"; default -> "basement_equipment_room"; });
            }
            // a hallway: a long straight run, walled both sides
            Vec3[] hall = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(lo.offset(4, 0, 4).atY(b1 + 1), hi.offset(-30, 0, -4).atY(b1 + 1))) {
                    boolean ok = true;
                    for (int i = 0; i < 16 && ok; i++) {
                        BlockPos hc = q.east(i);
                        ok = SlimeWalkerEntity.headroom(lvl(s), hc) >= 4 && SlimeWalkerEntity.headroom(lvl(s), hc.north()) >= 4 && SlimeWalkerEntity.headroom(lvl(s), hc.south()) >= 4
                                && !passable(lvl(s), hc.north(2).above()) && !passable(lvl(s), hc.south(2).above());
                    }
                    if (ok) return new Vec3[]{Vec3.atBottomCenterOf(q.west(4)), Vec3.atCenterOf(q.east(30)).add(0, 1, 0)};
                }
                return null;
            });
            if (hall != null) { look(ctx, server, hall[0].x, hall[0].y, hall[0].z, hall[1]); snap(ctx, sp, "basement_hallway"); }
            // a crawlspace: two blocks high, seen from the open floor beside it
            Vec3[] crawl = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(lo.offset(3, 0, 3).atY(b1 + 1), hi.offset(-3, 0, -3).atY(b1 + 1))) {
                    if (SlimeWalkerEntity.headroom(lvl(s), q) != 2) continue;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BlockPos cam = q.relative(dir, 4);
                        boolean clear = true;
                        for (int i = 1; i <= 4 && clear; i++) clear = SlimeWalkerEntity.headroom(lvl(s), q.relative(dir, i)) >= (i == 1 ? 2 : 4);
                        if (clear) return new Vec3[]{Vec3.atBottomCenterOf(cam), Vec3.atCenterOf(q).add(0, 0.3, 0)};
                    }
                }
                return null;
            });
            if (crawl != null) { look(ctx, server, crawl[0].x, crawl[0].y, crawl[0].z, crawl[1]); snap(ctx, sp, "basement_crawlspace"); }
            BlockPos poster = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(lo, hi))
                    if (q.getY() > b1 && lvl(s).getBlockState(q).is(BackroomsMod.MOMO_POSTER)) return q.immutable();
                return null;
            });
            if (poster != null) {
                Direction f = server.computeOnServer(s -> lvl(s).getBlockState(poster).getValue(net.lal.backrooms.fisher_mill.WallDecalBlock.FACING));
                BlockPos cam = poster.relative(f, 2).below();
                look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(poster));
                snap(ctx, sp, "basement_momo_picture");
            }
            hud(ctx, true);

            // ---- the lock: bare fists only, five punches
            BlockPos atChest = chest.relative(chestFace);
            tp(ctx, server, atChest.getX() + 0.5, atChest.getY(), atChest.getZ() + 0.5, chestFace.getOpposite().toYRot(), 30);
            server.runOnServer(s -> {
                player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
                MomoDenChestBlock.punch(lvl(s).getBlockState(chest), lvl(s), chest, player(s));
            });
            check(server.computeOnServer(s -> lvl(s).getBlockState(chest).getValue(MomoDenChestBlock.HITS)) == 0, "a stick shouldn't do anything to the lock");
            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            for (int k = 0; k < MomoDenChestBlock.PUNCHES - 1; k++) server.runOnServer(s -> MomoDenChestBlock.punch(lvl(s).getBlockState(chest), lvl(s), chest, player(s)));
            check(server.computeOnServer(s -> lvl(s).getBlockState(chest).getValue(MomoDenChestBlock.LOCKED)), "the lock broke too easily");
            server.runOnServer(s -> MomoDenChestBlock.punch(lvl(s).getBlockState(chest), lvl(s), chest, player(s)));
            check(!server.computeOnServer(s -> lvl(s).getBlockState(chest).getValue(MomoDenChestBlock.LOCKED)), "five punches didn't knock the lock off");

            // ---- open it: her treasures, then five seconds, then her, hunting (even though this is her first encounter with them)
            long opened = server.computeOnServer(s -> {
                player(s).setHealth(20);
                net.lal.backrooms.momo.encounter.EncounterTracker.get(lvl(s)).setEncounters(player(s).getUUID(), 0);
                lvl(s).getBlockState(chest).useWithoutItem(lvl(s), player(s), new BlockHitResult(Vec3.atCenterOf(chest), chestFace, chest, false));
                return lvl(s).getGameTime();
            });
            ctx.waitTicks(4);
            var loot = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(chest).inflate(3)).stream()
                    .map(e -> e.getItem().getItem()).toList());
            check(loot.contains(FisherMillItems.MOMOS_BELL) && loot.contains(FisherMillItems.WALL_CHALK) && loot.contains(FisherMillItems.LOST_COMPASS), "the den chest is missing its treasures");
            server.runCommand("kill @e[type=item]");
            ctx.waitTicks(60);
            // (by the server's own clock: when it has fallen behind, it runs far more than 60 ticks here to catch up. How old she is says when she came.)
            long[] seen = server.computeOnServer(s -> {
                var here = lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive());
                long now = lvl(s).getGameTime();
                return new long[]{now - opened, here.isEmpty() ? -1 : now - here.getFirst().tickCount - opened, net.lal.backrooms.fisher_mill.MomoDen.dueFor(player(s).getUUID()) - now};
            });
            System.out.println("[den-test] " + seen[0] + " server ticks after the chest: Momo came at " + seen[1] + ", due in " + seen[2]);
            check(seen[1] < 0 || seen[1] >= net.lal.backrooms.fisher_mill.MomoDen.GRACE - 1, "she came before the five seconds were up: " + seen[1] + " ticks after the chest");
            if (seen[1] < 0) {
                check(seen[2] >= 0, "she isn't coming at all");
                server.runOnServer(s -> net.lal.backrooms.fisher_mill.MomoDen.hurry(lvl(s).getGameTime()));      // (she'd come within 3 minutes; not wait for it)
            }
            ctx.waitTicks(10);
            var momos = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()));
            check(!momos.isEmpty() && momos.getFirst().isHunting(), "Momo didn't come for the thief");
            var angry = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(MomolingEntity.class, den.inflate(8)));
            check(angry.stream().allMatch(MomolingEntity::isAngry), "the momolings didn't turn");
            double lingSpeed = angry.getFirst().getAttributeValue(Attributes.MOVEMENT_SPEED), momoSpeed = momos.getFirst().getAttributeValue(Attributes.MOVEMENT_SPEED);
            System.out.printf(Locale.ROOT, "[den-test] Momo came hunting; %d momolings angry (speed %.2f against her %.2f)%n", angry.size(), lingSpeed, momoSpeed);
            check(lingSpeed < momoSpeed * 0.6, "momolings should be much slower than her");

            // Momo's bell sends her away and settles them
            server.runOnServer(s -> {
                player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FisherMillItems.MOMOS_BELL));
                player(s).getMainHandItem().use(lvl(s), player(s), InteractionHand.MAIN_HAND);
            });
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).size()) == 0, "the bell didn't send her away");
            check(server.computeOnServer(s -> lvl(s).getEntitiesOfClass(MomolingEntity.class, den.inflate(8)).stream().noneMatch(MomolingEntity::isAngry)),
                    "the bell didn't settle the momolings");

            // an angry momoling nips: 1 HP
            MomolingEntity ling = angry.getFirst();
            server.runOnServer(s -> {
                player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player(s).setHealth(20);
                player(s).getFoodData().setFoodLevel(17);                       // no healing back up while we count
                player(s).getFoodData().setSaturation(0);
                ling.anger(player(s));
                // bring it to an open spot right beside the player (where the player is it can surely reach)
                BlockPos at = player(s).blockPosition();
                BlockPos spot = null;
                for (int r = 1; r <= 3 && spot == null; r++)                        // the nearest open spot round the player (furniture can be in the way)
                    for (BlockPos q : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r)))
                        if (lvl(s).getBlockState(q).getCollisionShape(lvl(s), q).isEmpty() && lvl(s).getBlockState(q.above()).getCollisionShape(lvl(s), q.above()).isEmpty()
                                && !lvl(s).getBlockState(q.below()).getCollisionShape(lvl(s), q.below()).isEmpty() && !q.equals(at)) {
                            spot = q.immutable();
                            break;
                        }
                if (spot == null) spot = at;
                ling.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            });
            float hp = 20;
            for (int t = 0; t < 200 && hp >= 20; t += 5) {
                ctx.waitTicks(5);
                hp = server.computeOnServer(s -> player(s).getHealth());
                if (t % 40 == 0) System.out.println("[den-test] bite: " + server.computeOnServer(s -> String.format(Locale.ROOT,
                        "dist %.2f, angry %s, target %s, alive %s, ling at %s, player at %s, mode %s, sees %s, age %d, in %s, player in %s",
                        ling.distanceTo(player(s)), ling.isAngry(), ling.getTarget() == null ? "none" : ling.getTarget().getName().getString(), ling.isAlive(),
                        ling.blockPosition().toShortString(), player(s).blockPosition().toShortString(), player(s).gameMode(),
                        ling.hasLineOfSight(player(s)), ling.tickCount, lvl(s).getBlockState(ling.blockPosition()), lvl(s).getBlockState(player(s).blockPosition()))));
            }
            System.out.printf(Locale.ROOT, "[den-test] bitten by a momoling: health 20 -> %.1f%n", hp);
            check(hp >= 18.9f && hp <= 19.1f, "a momoling's bite should take 1 HP");

            // wall chalk marks a wall
            BlockPos markAt = server.computeOnServer(s -> {
                BlockPos face = doorAt.south().east(3);                        // the den's front wall, beside its door
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(face).add(0, 0, -0.5), Direction.NORTH, face, false);
                player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FisherMillItems.WALL_CHALK));
                lvl(s).setBlock(face.north(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                new ItemStack(FisherMillItems.WALL_CHALK).useOn(new UseOnContext(player(s), InteractionHand.MAIN_HAND, hit));
                return face.north();
            });
            check(server.computeOnServer(s -> lvl(s).getBlockState(markAt).is(BackroomsMod.CHALK_MARK)), "the chalk didn't mark the wall");

            // ---- the blob in the muddy basement, and the thing inside it
            for (String id : new String[]{"entity.slime_blob.heartbeat", "entity.slime_blob.burst", "entity.slime_blob.melt", "entity.slime_walker.ambient",
                    "entity.slime_walker.hurt", "entity.slime_walker.death", "entity.slime_walker.step"})
                check(ctx.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", id)) != null),
                        "sound not loaded: " + id);
            // ---- down in the basement, now and then Momo trails you at about 20 blocks, and never comes for you
            {
                BlockPos stand = mill.blobs().getLast().east(3);
                server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d", stand.getX(), stand.getY(), stand.getZ()));
                ctx.waitTicks(10);
                check(server.computeOnServer(s -> net.lal.backrooms.fisher_mill.FisherMills.inBasement(lvl(s), player(s))), "the muddy basement doesn't count as a basement");
                server.runOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> true).forEach(e -> e.discard()));
                MomoEntity shadow = server.computeOnServer(s -> net.lal.backrooms.momo.spawn.MomoSpawner.trail(lvl(s), player(s)));
                check(shadow != null, "nowhere in the basement for her to trail from");
                double lo2 = 99, hi2 = 0, sum = 0;
                int n = 0;
                boolean hunted = false;
                for (int t = 0; t < 300 && shadow.isAlive(); t += 5) {
                    ctx.waitTicks(5);
                    double gap = server.computeOnServer(s -> (double) shadow.distanceTo(player(s)));
                    lo2 = Math.min(lo2, gap);
                    hi2 = Math.max(hi2, gap);
                    sum += gap;
                    n++;
                    hunted |= shadow.isAlive() && shadow.brainState() == net.lal.backrooms.momo.ai.MomoState.HUNTING;
                }
                System.out.printf(Locale.ROOT, "[den-test] Momo trailing in the basement: %.1f to %.1f blocks off (about %.1f), for %d s, hunted: %s%n", lo2, hi2, sum / Math.max(1, n), n / 4, hunted);
                check(!hunted, "trailing Momo came for the player");
                check(lo2 >= 8 && sum / Math.max(1, n) > 12 && sum / Math.max(1, n) < 32, "she didn't keep her distance");
                server.runOnServer(s -> shadow.discard());
            }
            check(mill.blobs().size() == FisherMillGenerator.BLOBS, "there should be five blobs in the muddy basement, not " + mill.blobs().size());
            // (they're spread across the basement, further apart than the test's view distance: go and look at each)
            int allBlobs = 0;
            for (BlockPos bp : mill.blobs()) {
                tp(ctx, server, bp.getX() + 0.5, mill.min().getY() + 1, bp.getZ() + 0.5, 0, 0);
                ctx.waitTicks(30);
                boolean there = server.computeOnServer(s -> {
                    var e = lvl(s).getEntitiesOfClass(SlimeBlobEntity.class, new AABB(bp).inflate(2));
                    return e.size() == 1 && e.getFirst().isGrown() && bp.getY() == b1 + 1 && SlimeWalkerEntity.headroom(lvl(s), bp) >= 4;
                });
                if (there) allBlobs++;
            }
            double apart = Double.MAX_VALUE;
            for (BlockPos p1 : mill.blobs()) for (BlockPos p2 : mill.blobs()) if (p1 != p2) apart = Math.min(apart, Math.sqrt(p1.distSqr(p2)));
            System.out.printf(Locale.ROOT, "[den-test] %d blobs beating in the muddy basement, at least %.0f blocks apart%n", allBlobs, apart);
            check(allBlobs == FisherMillGenerator.BLOBS, "the blobs aren't all there");
            BlockPos blobAt = mill.blobs().getFirst();
            tp(ctx, server, blobAt.getX() + 0.5, mill.min().getY() + 1, blobAt.getZ() + 0.5, 0, 0);          // (back to the first)
            ctx.waitTicks(30);
            var blobs = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(SlimeBlobEntity.class, new AABB(blobAt).inflate(2)));
            check(blobs.size() == 1 && blobs.getFirst().isGrown(), "the blob isn't there");
            SlimeBlobEntity blob = blobs.getFirst();
            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            // it doesn't take hurt from anything else
            server.runOnServer(s -> blob.hurtServer(lvl(s), lvl(s).damageSources().generic(), 50));
            check(server.computeOnServer(s -> blob.isAlive() && lvl(s).getEntitiesOfClass(SlimeWalkerEntity.class, new AABB(blobAt).inflate(6)).isEmpty()),
                    "the blob should only burst for a punch");
            // photos: the blob, swollen on a beat and between beats
            hud(ctx, false);
            Direction open = server.computeOnServer(s -> {
                for (Direction dir : Direction.Plane.HORIZONTAL) {          // a clear straight run out from it, full height
                    boolean clear = true;
                    for (int i = 2; i <= 6 && clear; i++) clear = SlimeWalkerEntity.headroom(lvl(s), blobAt.relative(dir, i)) >= 4;
                    if (clear) return dir;
                }
                return Direction.NORTH;
            });
            BlockPos camAt = blobAt.relative(open, 4);
            look(ctx, server, camAt.getX() + 0.5, camAt.getY(), camAt.getZ() + 0.5, Vec3.atBottomCenterOf(blobAt).add(0, 0.4, 0));
            snap(ctx, sp, "basement_blob");
            BlockPos close = blobAt.relative(open, 2).relative(open.getClockWise());
            look(ctx, server, close.getX() + 0.5, close.getY(), close.getZ() + 0.5, Vec3.atBottomCenterOf(blobAt).add(0, 0.3, 0));
            snap(ctx, sp, "basement_blob_close");
            hud(ctx, true);

            // punch it: the thing comes out
            tp(ctx, server, camAt.getX() + 0.5, camAt.getY(), camAt.getZ() + 0.5, 0, 0);
            server.runOnServer(s -> {
                player(s).setHealth(20);
                blob.hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 1);
            });
            ctx.waitTicks(3);
            var walkers = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(SlimeWalkerEntity.class, new AABB(blobAt).inflate(6)));
            check(blob.isSplitting() && walkers.size() == 1 && walkers.getFirst().isClimbingOut(), "punching the blob should burst it, and the thing should start to climb out");
            server.runOnServer(s -> blob.hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 1));
            Vec3 cameUp = server.computeOnServer(s -> walkers.getFirst().position());
            ctx.waitTicks(SlimeWalkerEntity.CLIMB - 8);
            check(server.computeOnServer(s -> walkers.getFirst().position().distanceTo(cameUp) < 0.6 && lvl(s).getEntitiesOfClass(SlimeWalkerEntity.class, new AABB(blobAt).inflate(6)).size() == 1),
                    "it shouldn't move until it's out, and a burst blob can't be burst again");
            SlimeWalkerEntity walker = walkers.getFirst();
            double wSpeed = walker.getAttributeValue(Attributes.MOVEMENT_SPEED), wDmg = walker.getAttributeValue(Attributes.ATTACK_DAMAGE);
            System.out.printf(Locale.ROOT, "[den-test] the blob burst: the thing is out (hitbox %.1f tall, drawn 4; speed %.2f, %.0f damage, %.0f health; Momo: 0.32, 8, 150)%n",
                    walker.getBbHeight(), wSpeed, wDmg, walker.getMaxHealth());
            check(wSpeed < 0.32 && wDmg < 8 && walker.getMaxHealth() < 150, "it should be slower and weaker than Momo");
            // photos of it (held still)
            server.runOnServer(s -> walker.setNoAi(true));
            ctx.waitTicks(2);
            hud(ctx, false);
            Vec3 wp = walker.position();
            BlockPos far = blobAt.relative(open, 6);
            look(ctx, server, far.getX() + 0.5, far.getY(), far.getZ() + 0.5, wp.add(0, 2.2, 0));
            server.runOnServer(s -> { walker.setYRot(open.toYRot()); walker.setYHeadRot(open.toYRot()); walker.setYBodyRot(open.toYRot()); });
            ctx.waitTicks(3);
            snap(ctx, sp, "basement_blob_thing");
            BlockPos sideAt = blobAt.relative(open, 4).relative(open.getClockWise(), 1);
            look(ctx, server, sideAt.getX() + 0.5, sideAt.getY(), sideAt.getZ() + 0.5, wp.add(0, 3.2, 0));
            snap(ctx, sp, "basement_blob_thing_up");
            hud(ctx, true);
            // it comes for you
            server.runOnServer(s -> { walker.setNoAi(false); walker.setTarget(player(s)); player(s).setHealth(20); });
            tp(ctx, server, camAt.getX() + 0.5, camAt.getY(), camAt.getZ() + 0.5, 0, 0);
            float hp2 = 20;
            int t2 = 0;
            for (; t2 < 400 && hp2 >= 20; t2 += 5) {
                ctx.waitTicks(5);
                hp2 = server.computeOnServer(s -> player(s).getHealth());
            }
            System.out.printf(Locale.ROOT, "[den-test] it caught up and hit after %d ticks: health 20 -> %.1f%n", t2, hp2);
            check(hp2 < 20 && hp2 >= 14.9f, "the thing should hit for 5");

            // get away from it: two minutes, and it melts down into a new blob where it is
            server.runOnServer(s -> player(s).setHealth(20));
            BlockPos hide = server.computeOnServer(s -> {                    // on the ground floor above it: out of sight, but near enough that it keeps ticking
                for (int r = 0; r < 20; r++)
                    for (BlockPos q : BlockPos.betweenClosed(blobAt.offset(-r, 0, -r).atY(mill.min().getY() + 1), blobAt.offset(r, 0, r).atY(mill.min().getY() + 1)))
                        if (standable(lvl(s), q)) return q.immutable();
                return blobAt.atY(mill.min().getY() + 1);
            });
            tp(ctx, server, hide.getX() + 0.5, hide.getY(), hide.getZ() + 0.5, 0, 0);
            server.runOnServer(s -> walker.setLostTicks(SlimeWalkerEntity.GIVE_UP - 40));
            ctx.waitTicks(30);
            check(walker.isAlive(), "it gave up too soon");
            ctx.waitTicks(30);
            Vec3 meltAt = walker.position();
            var melted = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(SlimeBlobEntity.class, new AABB(BlockPos.containing(meltAt)).inflate(2)));
            check(!walker.isAlive() && melted.size() == 1 && !melted.getFirst().isGrown(), "it should melt into a new blob when it loses you");
            SlimeBlobEntity reborn = melted.getFirst();
            check(reborn.home().equals(blobAt), "the new blob should remember the first one's spot");
            ctx.waitTicks(SlimeWalkerEntity.MELT + 10);
            check(reborn.isGrown(), "the melted blob should finish forming");
            System.out.printf(Locale.ROOT, "[den-test] lost it: it melted into a new blob %.0f blocks from the first, beating in %d ticks%n",
                    Math.sqrt(meltAt.distanceToSqr(Vec3.atBottomCenterOf(blobAt))), SlimeWalkerEntity.MELT);

            // burst that one and kill what comes out: a new blob starts growing back at the first one's spot
            tp(ctx, server, reborn.getX() + 3, reborn.getY(), reborn.getZ(), 90, 0);
            server.runOnServer(s -> reborn.hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 1));
            ctx.waitTicks(3);
            var second = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(SlimeWalkerEntity.class, new AABB(BlockPos.containing(meltAt)).inflate(6)));
            check(second.size() == 1, "the new blob should burst too");
            ctx.waitTicks(SlimeBlobEntity.SPLIT + 4);
            check(!reborn.isAlive(), "a burst blob should sink away");
            server.runOnServer(s -> second.getFirst().hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 500));
            ctx.waitTicks(25);
            var regrow = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(SlimeBlobEntity.class, new AABB(blobAt).inflate(1)));
            check(!second.getFirst().isAlive() && regrow.size() == 1 && regrow.getFirst().grownFraction() < 0.05f,
                    "killing it should start a new blob growing where the first one was");
            float before = regrow.getFirst().grownFraction();
            server.runOnServer(s -> regrow.getFirst().hurtServer(lvl(s), lvl(s).damageSources().playerAttack(player(s)), 1));
            check(regrow.getFirst().isAlive(), "a blob that's still growing can't be burst");
            System.out.printf(Locale.ROOT, "[den-test] killed it: a new blob is growing back at the first one's spot (%.0f%% grown; %d ticks to go)%n",
                    100 * before, SlimeBlobEntity.REGROW);
            server.runCommand("kill @e[type=item]");

            // ---- it crouches to get into low places after you: a tunnel two blocks high off an open floor
            BlockPos tun = new BlockPos(7000, 100, 7000);
            tp(ctx, server, tun.getX() + 0.5, tun.getY() + 1, tun.getZ() - 8.5, 0, 0);
            server.runOnServer(s -> {
                var stone = Blocks.SMOOTH_STONE.defaultBlockState();
                var wall = BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState();
                for (int x = -14; x <= 22; x++)
                    for (int z = -10; z <= 10; z++) {
                        lvl(s).setBlock(tun.offset(x, -1, z), stone, Block.UPDATE_CLIENTS);
                        for (int y = 0; y <= 5; y++) lvl(s).setBlock(tun.offset(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                // the tunnel runs east from x 0: 3 wide (z -1..1), 2 high, roofed and walled
                for (int x = 0; x <= 22; x++)
                    for (int z = -2; z <= 2; z++)
                        for (int y = 0; y <= 2; y++) {
                            boolean inside = Math.abs(z) <= 1 && y <= 1;
                            if (!inside) lvl(s).setBlock(tun.offset(x, y, z), wall, Block.UPDATE_CLIENTS);
                        }
                // and a doorway three high a little way off, for it to stoop under
                for (int z = 4; z <= 10; z++) for (int y = 0; y <= 4; y++) lvl(s).setBlock(tun.offset(-6, y, z), wall, Block.UPDATE_CLIENTS);
                for (int z = 6; z <= 7; z++) for (int y = 0; y <= 2; y++) lvl(s).setBlock(tun.offset(-6, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            });
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> SlimeWalkerEntity.headroom(lvl(s), tun.offset(10, 0, 0))) == 2, "the tunnel should be two blocks high");
            // you, hiding in the tunnel; it, out on the open floor
            server.runOnServer(s -> { player(s).setHealth(20); player(s).getFoodData().setFoodLevel(17); player(s).getFoodData().setSaturation(0); });
            tp(ctx, server, tun.getX() + 9.5, tun.getY(), tun.getZ() + 0.5, 90, 0);
            server.runOnServer(s -> { player(s).resetFallDistance(); player(s).setHealth(20); });
            SlimeWalkerEntity crawler = server.computeOnServer(s -> {
                SlimeWalkerEntity e = MomoEntities.SLIME_WALKER.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                e.snapTo(tun.getX() - 8.5, tun.getY(), tun.getZ() + 0.5, -90, 0);
                e.setHome(tun.offset(-8, 0, 0));
                e.setTarget(player(s));
                lvl(s).addFreshEntity(e);
                return e;
            });
            boolean crouchedIn = false, entered = false;
            float hp3 = 20;
            int t3 = 0;
            for (; t3 < 600 && hp3 > 16; t3 += 5) {
                ctx.waitTicks(5);
                hp3 = server.computeOnServer(s -> player(s).getHealth());
                if (crawler.getX() > tun.getX() + 1) { entered = true; crouchedIn |= crawler.isCrouched(); }
            }
            System.out.printf(Locale.ROOT, "[den-test] the tunnel: it crouched (%.1f high) and came in after you: %s, hit you after %d ticks (health 20 -> %.1f)%n",
                    SlimeWalkerEntity.CROUCHED.height(), entered && crouchedIn, t3, hp3);
            check(entered && crouchedIn, "it should crouch down and come into the tunnel");
            check(hp3 <= 16, "it should reach you in the tunnel");
            // back out in the open it stands up again
            server.runOnServer(s -> { crawler.setTarget(null); crawler.snapTo(tun.getX() - 8.5, tun.getY(), tun.getZ() + 0.5, -90, 0); crawler.getNavigation().stop(); });
            tp(ctx, server, tun.getX() - 8.5, tun.getY() + 6, tun.getZ() - 9.5, 0, 0);
            ctx.waitTicks(30);
            check(!crawler.isCrouched(), "it should stand back up when there's room");
            // photos: crouched at the tunnel mouth, and stooping under the doorway
            hud(ctx, false);
            server.runOnServer(s -> { crawler.setNoAi(true); crawler.snapTo(tun.getX() + 1.2, tun.getY(), tun.getZ() + 0.5, -90, 0);
                crawler.setYHeadRot(-90); crawler.setYBodyRot(-90); });
            ctx.waitTicks(1);
            server.runOnServer(s -> crawler.setPose(net.minecraft.world.entity.Pose.CROUCHING));
            ctx.waitTicks(25);
            look(ctx, server, tun.getX() - 4.5, tun.getY(), tun.getZ() + 2.5, new Vec3(tun.getX() + 1.2, tun.getY() + 1.0, tun.getZ() + 0.5));
            snap(ctx, sp, "thing_crouching_into_tunnel");
            look(ctx, server, tun.getX() - 2.5, tun.getY(), tun.getZ() - 3.5, new Vec3(tun.getX() + 1.2, tun.getY() + 0.9, tun.getZ() + 0.5));
            snap(ctx, sp, "thing_crouching_side");
            server.runOnServer(s -> { crawler.setPose(net.minecraft.world.entity.Pose.STANDING);
                crawler.snapTo(tun.getX() - 5.5, tun.getY(), tun.getZ() + 7.0, -90, 0); crawler.setYHeadRot(-90); crawler.setYBodyRot(-90); });
            ctx.waitTicks(25);
            look(ctx, server, tun.getX() + 1.5, tun.getY(), tun.getZ() + 4.5, new Vec3(tun.getX() - 5.5, tun.getY() + 1.6, tun.getZ() + 7));
            snap(ctx, sp, "thing_stooping_doorway");
            hud(ctx, true);
            server.runOnServer(s -> crawler.discard());

            // ---- the Full Backrooms Generator: 97 / 3 (Fisher Mills come from Level 0's own crawl holes now)
            int[] kinds = new int[3];
            RandomSource rr = RandomSource.create(42);
            for (int k = 0; k < 100000; k++) kinds[FullGeneratorBlock.roll(rr).ordinal()]++;
            System.out.printf(Locale.ROOT, "[den-test] full generator rolls: Level 0 %.2f%%, poolrooms %.2f%%, Fisher Mill %.2f%%%n",
                    kinds[0] / 1000.0, kinds[1] / 1000.0, kinds[2] / 1000.0);
            check(Math.abs(kinds[0] - 97000) < 600 && Math.abs(kinds[1] - 3000) < 350 && kinds[2] == 0, "the odds are off");
            // one Level 0 section, for photos of her babies out under the lights
            BlockPos at0 = new BlockPos(9000, 0, 9000);
            tp(ctx, server, at0.getX() + 0.5, 1, at0.getZ() + 0.5, 0, 0);
            // (a big open hall, so there's room to stand back)
            BlockPos hallSpawn = server.computeOnServer(s -> net.lal.backrooms.BackroomsGenerator.generate(lvl(s), at0, RandomSource.create(7), true).spawn);
            check(hallSpawn != null, "no Level 0 section");
            tp(ctx, server, hallSpawn.getX() + 0.5, hallSpawn.getY(), hallSpawn.getZ() + 0.5, 0, 0);
            ctx.waitTicks(10);
            {
                Vec3 me = server.computeOnServer(s -> player(s).position());
                Vec3 look = server.computeOnServer(s -> player(s).getLookAngle().multiply(1, 0, 1).normalize());
                Vec3 side = new Vec3(look.z, 0, -look.x);
                float yaw = (float) Math.toDegrees(Math.atan2(look.x, -look.z));
                // a momoling on its own, close up
                Vec3 spot = me.add(look.scale(1.25));
                spawnStill(server, MomoEntities.MOMOLING, spot.x, me.y, spot.z, yaw, 0.75);
                Vec3 cam = me.add(look.scale(0.05)).add(side.scale(0.35));
                look(ctx, server, cam.x, me.y, cam.z, spot.add(0, 0.45, 0));
                hud(ctx, false);
                snap(ctx, sp, "momoling_level0");
                clearStill(server);
                // Momo with her momolings round her feet
                Vec3 her = me.add(look.scale(3.2));
                spawnStill(server, MomoEntities.MOMO, her.x, me.y, her.z, yaw, 0);
                double[][] kids = {{-1.1, -0.6, 0.6}, {1.0, -0.7, 0.45}, {-0.5, -1.3, 0.3}, {0.6, -1.4, 0.7}, {1.7, 0.1, 0.55}, {-1.8, 0.2, 0.4}};
                for (double[] kd : kids) {
                    Vec3 p = her.add(side.scale(kd[0])).add(look.scale(kd[1]));
                    spawnStill(server, MomoEntities.MOMOLING, p.x, me.y, p.z, yaw + (float) (kd[0] * 12), kd[2]);
                }
                ctx.waitTicks(3);
                look(ctx, server, me.x, me.y, me.z, her.add(0, 0.7, 0));
                snap(ctx, sp, "momo_and_momolings");
                Vec3 low = me.add(look.scale(1.0)).add(side.scale(-0.9));
                look(ctx, server, low.x, me.y, low.z, her.add(side.scale(0.3)).add(0, 0.6, 0));
                snap(ctx, sp, "momo_and_momolings_close");
                clearStill(server);
                // the blob and the thing that comes out of it, out under the lights
                Vec3 blobSpot = me.add(look.scale(2.8)).add(side.scale(-0.9));
                Vec3 thingSpot = me.add(look.scale(3.6)).add(side.scale(1.0));
                spawnStill(server, MomoEntities.SLIME_BLOB, blobSpot.x, me.y, blobSpot.z, yaw, 0);
                spawnStill(server, MomoEntities.SLIME_WALKER, thingSpot.x, me.y, thingSpot.z, yaw + 20, 0);
                ctx.waitTicks(3);
                Vec3 back = me.add(look.scale(-0.8));
                look(ctx, server, back.x, me.y, back.z, me.add(look.scale(4)).add(0, 1.4, 0));
                snap(ctx, sp, "blob_and_thing_level0");
                Vec3 nearBlob = me.add(look.scale(0.6));
                look(ctx, server, nearBlob.x, me.y, nearBlob.z, blobSpot.add(0, 0.4, 0));
                snap(ctx, sp, "blob_level0_close");
                look(ctx, server, me.x, me.y, me.z, thingSpot.add(0, 2.6, 0));
                snap(ctx, sp, "thing_level0_up");
                hud(ctx, true);
                clearStill(server);
            }

            // ---- the full generator: 5 x 5 sections, 1000 x 1000 (the middle one forced to a mill, the next to the poolrooms, for the test)
            BlockPos gridAt = new BlockPos(20100, 0, 20100);
            tp(ctx, server, gridAt.getX() + 0.5, 1, gridAt.getZ() + 0.5, 0, 0);
            long t0 = System.nanoTime();
            // nothing under the sections that would leave the poolrooms no room (a staircase down, a basement)
            net.lal.backrooms.BackroomsGenerator.noStairs = true;
            boolean wasNever = net.lal.backrooms.Level0Basement.never;
            net.lal.backrooms.Level0Basement.never = true;
            String gridMsg;
            try {
                gridMsg = server.computeOnServer(s -> FullGeneratorBlock.generateGrid(lvl(s), gridAt,
                        i -> i == 0 ? FullGeneratorBlock.Kind.FISHER_MILL : i == 1 ? FullGeneratorBlock.Kind.POOLROOMS : FullGeneratorBlock.Kind.LEVEL0, player(s)));
            } finally {
                net.lal.backrooms.BackroomsGenerator.noStairs = false;
                net.lal.backrooms.Level0Basement.never = wasNever;
            }
            var grid = FullGeneratorBlock.lastGrid;
            int tx = Math.floorDiv(gridAt.getX(), net.lal.backrooms.BackroomsGenerator.TILE), tz = Math.floorDiv(gridAt.getZ(), net.lal.backrooms.BackroomsGenerator.TILE);
            int tilesBuilt = server.computeOnServer(s -> {
                var tiles = net.lal.backrooms.BackroomsTiles.get(lvl(s));
                int n = 0;
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (tiles.has(tx + dx, tz + dz)) n++;
                return n;
            });
            System.out.printf(Locale.ROOT, "[den-test] full generator: %d sections (%d in the 5x5 around it), %d with the poolrooms, %d with a mill, in %.1f s: \"%s\"%n",
                    grid.size(), tilesBuilt, grid.stream().filter(g -> g == FullGeneratorBlock.Kind.POOLROOMS).count(),
                    grid.stream().filter(g -> g == FullGeneratorBlock.Kind.FISHER_MILL).count(), (System.nanoTime() - t0) / 1e9, gridMsg);
            check(grid.size() == 25 && tilesBuilt == 25, "the full generator should build 5 x 5 sections");
            check(grid.get(0) == FullGeneratorBlock.Kind.FISHER_MILL && grid.get(1) == FullGeneratorBlock.Kind.POOLROOMS, "the full generator didn't build what it rolled");
            // all the same floor, joined up
            check(server.computeOnServer(s -> {
                var tiles = net.lal.backrooms.BackroomsTiles.get(lvl(s));
                Integer y0 = tiles.floorY(tx, tz);
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (!y0.equals(tiles.floorY(tx + dx, tz + dz))) return false;
                return true;
            }), "the sections aren't all on one floor");
            ctx.waitTicks(10);
            hud(ctx, false);
            BlockPos p = server.computeOnServer(s -> player(s).blockPosition());
            BlockPos hole = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-45, -1, -45), p.offset(45, 2, 45)))
                    if (lvl(s).getBlockState(q).is(BackroomsMod.CRAWL_HOLE)) return q.immutable();
                return null;
            });
            check(hole != null, "no crawl hole into the mill");
            look(ctx, server, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, Vec3.atCenterOf(hole));
            snap(ctx, sp, "full_generator_fisher_mill_hole");
            hud(ctx, true);
            System.out.println("[den-test] all checks passed");
        }
    }

    /** Walks the mill from the inner crawl hole (steps, stairs, drops; water counts as floor) and says whether it gets to the basement, and to {@code goal}. */
    private static boolean[] reachesBasements(ServerLevel level, FisherMillGenerator.Mill m, int b1, BlockPos goal) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
        BlockPos start = m.innerHole().east();
        seen.add(start);
        todo.add(start);
        boolean one = false;
        while (!todo.isEmpty() && !(one && seen.contains(goal))) {
            BlockPos p = todo.poll();
            if (p.getY() == b1 + 1) one = true;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (n.getX() <= m.min().getX() || n.getX() >= m.max().getX() || n.getZ() <= m.min().getZ() || n.getZ() >= m.max().getZ()) continue;
                if (n.getY() > m.min().getY() + 2) continue;                     // only the ground floor and below
                BlockPos to = null;
                if (standable(level, n)) to = n;
                else if (standable(level, n.above()) && passable(level, p.above(2))) to = n.above();
                else if (passable(level, n) && passable(level, n.above())) {
                    BlockPos q = n.below();
                    while (q.getY() > b1 && passable(level, q) && !standable(level, q)) q = q.below();
                    if (standable(level, q)) to = q;
                }
                if (to != null && seen.add(to)) todo.add(to);
            }
        }
        return new boolean[]{one, seen.contains(goal)};
    }

    /**
     * Draws the muddy basement's floor plan from the world, 5 pixels a block: walls dark, open floor
     * sand, 3-high places tan, 2-high crawlspaces orange, furniture brown, the stairwell blue, Momo's
     * den red, lamps yellow, blobs white. Returns {open, 2-high, 3-high, wall, furnished, reachable}.
     */
    private static int[] basementPlan(ServerLevel level, FisherMillGenerator.Mill m, int b1, Path out) {
        int x0 = m.min().getX(), z0 = m.min().getZ(), w = m.max().getX() - x0 + 1, d = m.max().getZ() - z0 + 1, k = 5;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w * k, d * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
        int open = 0, low2 = 0, low3 = 0, wall = 0, furn = 0;
        boolean[][] walk = new boolean[w][d];
        var den = new AABB(m.denChest()).inflate(15, 2, 14);
        for (int x = 0; x < w; x++)
            for (int z = 0; z < d; z++) {
                BlockPos p = new BlockPos(x0 + x, b1 + 1, z0 + z);
                var a = level.getBlockState(p);
                int rgb;
                boolean solid1 = !passable(level, p) && !(a.getBlock() instanceof net.lal.backrooms.fisher_mill.MachineBlock) && !a.is(BackroomsMod.RUSTED_CHEST);
                if (solid1 || !passable(level, p.above()) && !(a.getBlock() instanceof net.lal.backrooms.fisher_mill.MachineBlock)) { rgb = 0x3a3a3c; wall++; }
                else {
                    int h = 0;
                    while (h < 6 && passable(level, p.above(h))) h++;
                    if (a.getBlock() instanceof net.lal.backrooms.fisher_mill.MachineBlock || a.is(BackroomsMod.RUSTED_CHEST)) { rgb = 0x8a6a48; furn++; }
                    else if (h <= 2) { rgb = 0xe0893a; low2++; }
                    else if (h == 3) { rgb = 0xc9b27a; low3++; }
                    else rgb = 0xe8dcb0;
                    open++;
                    walk[x][z] = h >= 2 && passable(level, p) ;
                    for (int y = 1; y <= 6; y++) {
                        var top = level.getBlockState(p.above(y));
                        if (top.is(BackroomsMod.INDUSTRIAL_LAMP) && top.getValue(net.lal.backrooms.fisher_mill.IndustrialLampBlock.LIT)) rgb = 0xffe14a;
                    }
                }
                if (den.contains(Vec3.atCenterOf(p))) rgb = blend(rgb, 0xb02020);
                if (x >= 140 && z >= 59 && z <= 65) rgb = blend(rgb, 0x3060c0);
                for (int a2 = 0; a2 < k; a2++) for (int b2 = 0; b2 < k; b2++) img.setRGB(x * k + a2, z * k + b2, rgb);
            }
        for (BlockPos bp : m.blobs()) {
            int cx = (bp.getX() - x0) * k + k / 2, cz = (bp.getZ() - z0) * k + k / 2;
            for (int a2 = -6; a2 <= 6; a2++) for (int b2 = -4; b2 <= 4; b2++)
                if (a2 * a2 / 36.0 + b2 * b2 / 16.0 <= 1 && cx + a2 >= 0 && cz + b2 >= 0 && cx + a2 < w * k && cz + b2 < d * k) img.setRGB(cx + a2, cz + b2, 0xffffff);
        }
        // how much can you walk to, from the foot of the stairs
        BlockPos start = m.at(139, 0, 62);
        int reach = 0;
        boolean[][] seen = new boolean[w][d];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        int sx = start.getX() - x0, sz = start.getZ() - z0;
        if (sx >= 0 && sz >= 0 && sx < w && sz < d && walk[sx][sz]) { seen[sx][sz] = true; q.add(new int[]{sx, sz}); }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            reach++;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int nx = c[0] + dir.getStepX(), nz = c[1] + dir.getStepZ();
                if (nx < 0 || nz < 0 || nx >= w || nz >= d || seen[nx][nz] || !walk[nx][nz]) continue;
                seen[nx][nz] = true;
                q.add(new int[]{nx, nz});
            }
        }
        // anything open you can't walk to (furniture you can't pass counts as blocking, so the den behind its door is excluded)
        int walkable = 0;
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (walk[x][z]) walkable++;
        try {
            java.nio.file.Files.createDirectories(out.getParent());
            javax.imageio.ImageIO.write(img, "png", out.toFile());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        return new int[]{walkable, low2, low3, wall, furn, reach};
    }

    private static int blend(int a, int b) {
        int r = ((a >> 16 & 255) + (b >> 16 & 255)) / 2, g = ((a >> 8 & 255) + (b >> 8 & 255)) / 2, bl = ((a & 255) + (b & 255)) / 2;
        return r << 16 | g << 8 | bl;
    }

    /** Puts a still (no AI) Momo or momoling down for a photo, facing {@code yaw}; a momoling {@code height} blocks tall. */
    private static void spawnStill(TestServerContext server, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type,
                                   double x, double y, double z, float yaw, double height) {
        server.runOnServer(s -> {
            var e = type.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            e.setNoAi(true);
            if (e instanceof MomolingEntity m) m.setHeightBlocks(height);
            e.setPos(x, y, z);
            e.setYRot(yaw);
            e.setYHeadRot(yaw);
            e.setYBodyRot(yaw);
            e.addTag("lineup");
            lvl(s).addFreshEntity(e);
        });
    }

    /** A spot to stand and look at one of {@code block} in the muddy basement: 2 to 4 blocks off, a clear line of sight, and the most of its kind in view. */
    private static Vec3[] roomView(ServerLevel level, ServerPlayer pl, BlockPos lo, BlockPos hi, Block block) {
        Vec3[] best = null;
        int bestScore = 0, looked = 0;
        for (BlockPos q : BlockPos.betweenClosed(lo, hi)) {
            if (!level.getBlockState(q).is(block) || looked++ > 400) continue;
            Vec3 target = Vec3.atCenterOf(q);
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) < 3) continue;
                    BlockPos st = q.offset(dx, 0, dz);
                    if (!standable(level, st)) continue;
                    Vec3 eye = new Vec3(st.getX() + 0.5, st.getY() + 1.62, st.getZ() + 0.5);
                    var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, target, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, pl));
                    if (!hit.getBlockPos().equals(q)) continue;
                    int score = 0;
                    for (BlockPos n : BlockPos.betweenClosed(q.offset(-3, 0, -3), q.offset(3, 0, 3))) if (level.getBlockState(n).is(block)) score++;
                    if (score > bestScore) { bestScore = score; best = new Vec3[]{new Vec3(st.getX() + 0.5, st.getY(), st.getZ() + 0.5), target}; }
                }
        }
        return best;
    }

    /** Takes the photo models away without a puff of death particles. */
    private static void clearStill(TestServerContext server) {
        server.runOnServer(s -> lvl(s).getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Entity.class),
                e -> e.entityTags().contains("lineup")).forEach(net.minecraft.world.entity.Entity::discard));
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        var st = level.getBlockState(p);
        if (st.getBlock() instanceof SlidingDoorBlock && !st.getValue(SlidingDoorBlock.STUCK)) return true;
        var shape = st.getCollisionShape(level, p);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.1;
    }

    private static boolean standable(ServerLevel level, BlockPos p) {
        return passable(level, p) && passable(level, p.above()) && (!passable(level, p.below()) || level.getBlockState(p.below()).is(Blocks.WATER));
    }

    private static void hud(ClientGameTestContext ctx, boolean shown) {
        ctx.runOnClient(mc -> {
            if (mc.gui.hud.isHidden() == shown) mc.gui.hud.toggle();
        });
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerLevel lvl(MinecraftServer s) {
        return s.overworld();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private static int shotBones;

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
