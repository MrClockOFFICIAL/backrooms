package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.facility.Facility;
import net.lal.backrooms.facility.Reinforced;
import net.lal.backrooms.facility.Tough;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The reinforced blocks: how long they take, what they drop, that nothing blows them up or shoves them, glass that joins, sealed rooms, the simple door, and a recipe for each; and photos. */
public class ReinforcedClientTest implements FabricClientGameTest {
    private static final BlockPos AT = new BlockPos(600, 150, 600);
    private static final Set<String> SOFT = Set.of("cinder_block", "padded_wall", "padded_wall_slab", "sandbags", "sandbag_slab");
    private ClientGameTestContext c;
    private TestServerContext server;
    private final List<String> wrong = new ArrayList<>();

    private void check(boolean b, String why) { if (!b) { wrong.add(why); System.out.println("[reinforced] WRONG " + why); } }
    private <T> T on(Function<ServerLevel, T> f) { return server.computeOnServer(s -> f.apply(s.overworld())); }
    private static ServerPlayer me(ServerLevel L) { return L.getServer().getPlayerList().getPlayers().getFirst(); }
    private static String id(Block b) { return BuiltInRegistries.BLOCK.getKey(b).getPath(); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            server = sp.getServer();
            floor();
            for (String s : new String[]{"time set 6000", "gamerule spawn_mobs false", "gamemode creative @p", String.format(Locale.ROOT, "tp @p %d %d %d 180 10", AT.getX(), AT.getY(), AT.getZ() + 6)}) server.runCommand(s);
            c.waitTicks(10);
            System.out.println("[reinforced] " + Reinforced.ALL.size() + " blocks");
            each();
            recipes();
            strong();
            glass();
            rooms();
            doors();
            models();
            if (System.getenv("NO_PHOTOS") == null) photos();
            if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " wrong: " + String.join("; ", wrong.subList(0, Math.min(8, wrong.size()))));
        }
    }

    private void floor() {
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(AT.offset(-26, -1, -26), AT.offset(26, 12, 12))) L.setBlock(p, (p.getY() < AT.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2); return 0; });
    }

    /** What each is, how long it takes, and what it leaves. */
    private void each() {
        for (Block b : Reinforced.ALL) {
            String why = on(L -> {
                ServerPlayer m = me(L);
                BlockState s = b.defaultBlockState();
                String n = id(b);
                boolean powder = b instanceof ConcretePowderBlock, tough = !SOFT.contains(n) && !powder;
                if (tough != (s.is(Tough.REINFORCED) || s.is(Tough.PROOF))) return n + ": wrong tag";
                if (tough && s.getPistonPushReaction() != PushReaction.IMMOVEABLE) return n + ": a piston moves it";
                if (b.asItem() == Items.AIR || !Facility.ITEMS.contains(b.asItem())) return n + ": no item";
                if (n.contains("_wall") && !n.startsWith("padded") && !s.is(net.minecraft.tags.BlockTags.WALLS)) return n + ": not in the walls tag";
                BlockPos p = AT.above(4);
                L.setBlock(p, s, 2);
                m.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                m.setOnGround(true);
                m.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                float iron = s.getDestroyProgress(m, L, p);
                boolean drops = Block.getDrops(s, L, p, null, m, m.getMainHandItem()).stream().anyMatch(i -> i.is(b.asItem()));
                m.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_PICKAXE));
                boolean stone = m.hasCorrectToolForDrops(s);
                float slow = s.getDestroyProgress(m, L, p);
                m.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
                float obsidian = Blocks.OBSIDIAN.defaultBlockState().getDestroyProgress(m, L, p);
                m.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                m.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                L.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                if (!drops) return n + ": it doesn't drop itself";
                if (tough && stone) return n + ": a stone pickaxe is enough";
                if (tough && Math.abs(iron / obsidian - 1) > .15) return n + ": with iron it takes " + obsidian / iron + " as long as obsidian with diamond";
                if (tough && slow > iron / 3) return n + ": too quick with stone";
                return "";
            });
            check(why.isEmpty(), why);
        }
    }

    private void recipes() {
        String none = on(L -> {
            Set<String> made = new HashSet<>();
            for (var r : L.getServer().getRecipeManager().getRecipes()) for (var d : r.value().display()) for (ItemStack i : d.result().resolveForStacks(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(L))) made.add(BuiltInRegistries.ITEM.getKey(i.getItem()).toString());
            StringBuilder q = new StringBuilder();
            for (Block b : Reinforced.ALL) if (!made.contains("backrooms:" + id(b)) && !Reinforced.CONCRETE.contains(b)) q.append(id(b)).append(' ');
            return q.toString();
        });
        check(none.isEmpty(), "no recipe for " + none);
        // powder sets in water, as Minecraft's does
        BlockPos p = AT.offset(5, 0, 0);
        on(L -> { L.setBlock(p, Reinforced.POWDER.get(3).defaultBlockState(), 3); L.setBlock(p.east(), Blocks.WATER.defaultBlockState(), 3); return 0; });
        c.waitTicks(4);
        check(on(L -> L.getBlockState(p).is(Reinforced.CONCRETE.get(3))), "the powder didn't set in water");
        floor();
    }

    /** TNT, a wither's and a dragon's way with blocks, and an Enderman's. */
    private void strong() {
        String s = on(L -> {
            List<Block> all = Reinforced.ALL.stream().filter(b -> !SOFT.contains(id(b)) && !(b instanceof ConcretePowderBlock) && !(b instanceof DoorBlock)).toList();
            StringBuilder q = new StringBuilder();
            for (int i = 0; i < all.size(); i++) L.setBlock(AT.offset(i % 20 - 10, 0, -(i / 20)), all.get(i).defaultBlockState(), 2);
            for (int k = 0; k < 6; k++) L.explode(null, AT.getX() - 8 + k * 3, AT.getY() + 1.6, AT.getZ() - 3, 6, Level());
            for (int i = 0; i < all.size(); i++) {
                BlockState b = L.getBlockState(AT.offset(i % 20 - 10, 0, -(i / 20)));
                if (!b.is(all.get(i))) q.append(id(all.get(i))).append(" blew up; ");
                if (!b.is(net.minecraft.tags.BlockTags.WITHER_IMMUNE) || !b.is(net.minecraft.tags.BlockTags.DRAGON_IMMUNE)) q.append(id(all.get(i))).append(" isn't proof against the Wither and the dragon; ");
                if (b.is(net.minecraft.tags.BlockTags.ENDERMAN_HOLDABLE)) q.append(id(all.get(i))).append(" can be carried off; ");
            }
            return q.toString();
        });
        check(s.isEmpty(), s);
        floor();
    }
    private static net.minecraft.world.level.Level.ExplosionInteraction Level() { return net.minecraft.world.level.Level.ExplosionInteraction.TNT; }

    /** Put by hand it joins its own kind on every side, and lets go again. */
    private void glass() {
        for (Block b : List.of(Reinforced.GLASS, Reinforced.WIRED, Reinforced.FROSTED, Reinforced.TINTED, Reinforced.ARMOURED, Reinforced.WINDOW)) {
            String w = on(L -> {
                for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) L.setBlock(AT.offset(x, y, 0), b.defaultBlockState(), 3);
                BlockState m = L.getBlockState(AT.offset(1, 1, 0)), k = L.getBlockState(AT);
                for (Direction d : Direction.values()) {
                    if (m.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d)) != (d.getAxis() != Direction.Axis.Z)) return "its middle one isn't joined right, " + d;
                    if (k.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d)) != (d == Direction.UP || d == Direction.EAST)) return "its corner isn't joined right, " + d;
                }
                L.removeBlock(AT.offset(2, 1, 0), false);
                if (L.getBlockState(AT.offset(1, 1, 0)).getValue(BlockStateProperties.EAST)) return "it goes on being joined to nothing";
                return "";
            });
            check(w.isEmpty(), id(b) + ": " + w);
            floor();
        }
        check(on(L -> Reinforced.TINTED.defaultBlockState().getLightDampening() == 15 && Reinforced.GLASS.defaultBlockState().getLightDampening() == 0), "the wrong glass lets light through");
    }

    /** A room of the best is sealed; one ordinary or merely reinforced block and it isn't. */
    private void rooms() {
        BlockPos in = AT.offset(0, 2, -4);
        check(on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(in.offset(-3, -2, -3), in.offset(3, 2, 3)))
                if (Math.abs(p.getX() - in.getX()) == 3 || Math.abs(p.getZ() - in.getZ()) == 3 || Math.abs(p.getY() - in.getY()) == 2) L.setBlock(p, (p.getX() % 2 == 0 ? Reinforced.BULKHEAD : p.getZ() % 2 == 0 ? Reinforced.SCRAP : Reinforced.ARMOURED).defaultBlockState(), 2);
            return Tough.sealed(L, in);
        }), "a room of bulkheads, scrap alloy and armoured glass isn't sealed");
        check(!on(L -> { L.setBlock(in.offset(3, 0, 0), Reinforced.PLATE.defaultBlockState(), 2); return Tough.sealed(L, in); }), "a room with a plain steel plate in it counts as sealed");
        floor();
    }

    /** By hand and by redstone; creatures take it for an iron one. */
    private void doors() {
        BlockPos p = AT;
        on(L -> { BlockState s = Reinforced.DOOR.defaultBlockState(); L.setBlock(p, s, 3); L.setBlock(p.above(), s.setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3); L.setBlock(p.offset(3, 1, 0), Reinforced.HATCH.defaultBlockState(), 3); return 0; });
        on(L -> { for (BlockPos q : new BlockPos[]{p, p.offset(3, 1, 0)}) L.getBlockState(q).useWithoutItem(L, me(L), new BlockHitResult(Vec3.atCenterOf(q), Direction.SOUTH, q, false)); return 0; });
        check(on(L -> L.getBlockState(p).getValue(DoorBlock.OPEN) && L.getBlockState(p.above()).getValue(DoorBlock.OPEN) && L.getBlockState(p.offset(3, 1, 0)).getValue(BlockStateProperties.OPEN)), "they don't open by hand");
        on(L -> { L.getBlockState(p).useWithoutItem(L, me(L), new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false)); L.setBlock(p.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3); return 0; });
        c.waitTicks(3);
        check(on(L -> L.getBlockState(p).getValue(DoorBlock.OPEN)), "the door doesn't open by redstone");
        check(!on(L -> DoorBlock.isWoodenDoor(L.getBlockState(p))), "creatures can open it");
        floor();
    }

    /** Every state of every block has a model, on the client. */
    private void models() {
        String none = c.computeOnClient(mc -> {
            StringBuilder q = new StringBuilder();
            var set = mc.getModelManager().getBlockStateModelSet();
            var miss = set.missingModel();
            for (Block b : Reinforced.ALL) for (BlockState s : b.getStateDefinition().getPossibleStates()) if (set.get(s) == miss) { q.append(id(b)).append(' '); break; }
            return q.toString();
        });
        check(none.isEmpty(), "no model for " + none);
    }

    private void photos() {
        // a wall of everything whole, three courses each; then the shapes; then glass with something behind it
        on(L -> {
            List<Block> full = Reinforced.ALL.stream().filter(b -> !(b instanceof StairBlock || b instanceof SlabBlock || b instanceof WallBlock || b instanceof IronBarsBlock || b instanceof DoorBlock || b instanceof ConcretePowderBlock) && b != Reinforced.HATCH && b != Reinforced.GRATING && !(b instanceof Reinforced.Joined)).toList();
            for (int i = 0; i < full.size(); i++) for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) L.setBlock(AT.offset(i % 12 * 2 - 12 + x, i / 12 * 2 + y, -4), full.get(i).defaultBlockState(), 2);
            return 0;
        });
        shot("reinforced_wall", 0, 1.2, 7.5, 180, -7);
        floor();
        on(L -> {
            int i = 0;
            for (Block[] s : new Block[][]{{Reinforced.BRICKS}, {Reinforced.STONE_BRICKS}, {Reinforced.CINDER}, {Reinforced.CONCRETE.get(7)}, {Reinforced.RIVETED}, {Reinforced.DIAMOND}, {Reinforced.CAUTION}, {Reinforced.BULKHEAD}, {Reinforced.SCRAP}}) {
                int k = Reinforced.ALL.indexOf(s[0]), x = i++ * 3 - 13;
                L.setBlock(AT.offset(x, 0, -3), s[0].defaultBlockState(), 3);
                L.setBlock(AT.offset(x, 0, -2), Reinforced.ALL.get(k + 1).defaultBlockState(), 3);
                L.setBlock(AT.offset(x + 1, 0, -2), Reinforced.ALL.get(k + 2).defaultBlockState(), 3);
                for (int y = 0; y < 2; y++) for (int z = 0; z < 2; z++) { BlockPos p = AT.offset(x + 1 - z, y + (z == 1 ? 1 : 0), -4); L.setBlock(p, Reinforced.ALL.get(k + 3).defaultBlockState(), 3); }
            }
            for (BlockPos p : BlockPos.betweenClosed(AT.offset(-14, 0, -5), AT.offset(14, 3, -2))) L.setBlock(p, Block.updateFromNeighbourShapes(L.getBlockState(p), L, p), 3);
            return 0;
        });
        shot("reinforced_shapes", 0, 2.2, 5.5, 180, 14);
        floor();
        on(L -> {
            for (int x = -14; x <= 14; x++) for (int y = 0; y < 5; y++) L.setBlock(AT.offset(x, y, -9), (y == 0 ? Blocks.DARK_OAK_PLANKS : x % 3 == 0 ? Reinforced.CONCRETE.get(4) : Reinforced.CONCRETE.get(3)).defaultBlockState(), 2);
            int i = 0;
            for (Block b : List.of(Reinforced.GLASS, Reinforced.WIRED, Reinforced.FROSTED, Reinforced.TINTED, Reinforced.ARMOURED, Reinforced.WINDOW)) {
                for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) L.setBlock(AT.offset(i * 4 - 12 + x, y, -5), b.defaultBlockState(), 3);
                if (b != Reinforced.WINDOW) for (int x = 0; x < 3; x++) L.setBlock(AT.offset(i * 4 - 12 + x, 0, -2), Reinforced.ALL.get(Reinforced.ALL.indexOf(b) + 1).defaultBlockState(), 3);
                i++;
            }
            for (BlockPos p : BlockPos.betweenClosed(AT.offset(-14, 0, -2), AT.offset(14, 0, -2))) L.setBlock(p, Block.updateFromNeighbourShapes(L.getBlockState(p), L, p), 3);
            return 0;
        });
        shot("reinforced_glass", -.5, 1.6, 5, 180, 6);
        floor();
        on(L -> {
            for (int x = -8; x <= 8; x++) for (int y = 0; y < 4; y++) L.setBlock(AT.offset(x, y, -5), Reinforced.CONCRETE.get(8).defaultBlockState(), 2);
            for (int d : new int[]{-5, 3}) { BlockState s = Reinforced.DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.OPEN, d > 0); L.setBlock(AT.offset(d, 1, -5), s.setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2); L.setBlock(AT.offset(d, 0, -5), s, 2); }
            for (int x = -2; x <= 1; x++) for (int y = 0; y < 3; y++) L.setBlock(AT.offset(x, y, -5), Reinforced.BARS.defaultBlockState(), 3);
            for (int x = -8; x <= 8; x++) for (int z = -4; z <= -1; z++) { if (x < -5) L.setBlock(AT.offset(x, 0, z), Reinforced.SANDBAGS.defaultBlockState(), 2); if (x > 4) L.setBlock(AT.offset(x, 2, z), Reinforced.GRATING.defaultBlockState(), 2); }
            for (int y = 0; y < 3; y++) L.setBlock(AT.offset(5, y, 0), Reinforced.BEAM.defaultBlockState(), 2);
            for (int x = 5; x <= 8; x++) L.setBlock(AT.offset(x, 3, 0), Reinforced.BEAM.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X), 2);
            L.setBlock(AT.offset(-3, 0, -2), Reinforced.HATCH.defaultBlockState(), 2); L.setBlock(AT.offset(-2, 0, -2), Reinforced.HATCH.defaultBlockState().setValue(BlockStateProperties.OPEN, true), 2);
            for (BlockPos p : BlockPos.betweenClosed(AT.offset(-3, 0, -5), AT.offset(2, 3, -5))) L.setBlock(p, Block.updateFromNeighbourShapes(L.getBlockState(p), L, p), 3);
            return 0;
        });
        shot("reinforced_openings", 0, 1.8, 5, 180, 8);
    }

    private void shot(String n, double x, double y, double z, int yaw, int pitch) {
        server.runCommand("gamemode spectator @p");
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %d %d", AT.getX() + .5 + x, AT.getY() + y, AT.getZ() + z, yaw, pitch));
        c.waitTicks(30);
        c.computeOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); return 0; });
        c.takeScreenshot(TestScreenshotOptions.of(n).disableCounterPrefix().withDestinationDir(Path.of("screenshots/doors")).withSize(1200, 640));
    }
}
