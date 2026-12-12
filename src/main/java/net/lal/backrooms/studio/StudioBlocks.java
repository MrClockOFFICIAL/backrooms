package net.lal.backrooms.studio;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Abandoned Studio's blocks (tools/make_studio.py), and the Hollow Suburb's and Red Street's. All indestructible. */
public final class StudioBlocks {
    private StudioBlocks() {}

    private static Block cube(String n, MapColor c, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> s) {
        return register(n, Block::new, indestructible(c, s));
    }

    public static final Block WALL = cube("studio_wall", MapColor.SNOW, BlockSoundSets.STONE);
    public static final Block WALL_BASE = cube("studio_wall_base", MapColor.SNOW, BlockSoundSets.STONE);
    public static final Block WALL_RAIL = cube("studio_wall_rail", MapColor.SNOW, BlockSoundSets.STONE);
    public static final Block FLOOR = cube("studio_floor", MapColor.WOOD, BlockSoundSets.WOOD);
    public static final Block CEILING = cube("studio_ceiling", MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.STONE);
    public static final Block LIGHT = register("studio_light", Block::new, indestructible(MapColor.SNOW, BlockSoundSets.STONE).lightLevel(s -> 14));
    public static final Block SPEAKER = register("studio_speaker", Facing::new, indestructible(MapColor.COLOR_BLACK, BlockSoundSets.WOOD));
    public static final Block CABINET = register("studio_cabinet", Cabinet::new, indestructible(MapColor.METAL, BlockSoundSets.METAL));
    public static final Block DESK = register("studio_desk", Desk::new, indestructible(MapColor.COLOR_BLACK, BlockSoundSets.WOOD));

    /** The mixing desk: use it with a burned tape and the tape plays through the room's speakers; use it again (any hand) to stop it. A loud tape can set a speaker squealing. */
    public static class Desk extends Block {
        public Desk(net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected net.minecraft.world.InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state,
                net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player,
                net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            if (!net.lal.backrooms.cassette.Cassettes.isTape(stack)) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof net.minecraft.server.level.ServerLevel s) {
                if (net.lal.backrooms.cassette.Broadcasts.panelPlaying(pos)) {
                    net.lal.backrooms.cassette.Broadcasts.stopPanel(pos);
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The desk clicks off."));
                } else {
                    var t = net.lal.backrooms.cassette.Cassettes.tapeOf(stack);
                    if (t == null) player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The tape is blank."));
                    else {
                        net.lal.backrooms.cassette.Broadcasts.startDesk(s.getServer(), pos, t);
                        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Faders up. \"" + t.title() + "\" comes out of every speaker."));
                    }
                }
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
                net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
            if (!level.isClientSide() && net.lal.backrooms.cassette.Broadcasts.panelPlaying(pos)) {
                net.lal.backrooms.cassette.Broadcasts.stopPanel(pos);
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The desk clicks off."));
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
            return net.minecraft.world.InteractionResult.PASS;
        }
    }
    /** What a bottomless pit (KIND 0) or the Red Street's tunnel (KIND 1) is made of: black you fall into. */
    public static final Block VOID = register("studio_void", Void::new, indestructible(MapColor.COLOR_BLACK, BlockSoundSets.STONE));

    public static final Block SUB_WALL = cube("sub_wall", MapColor.SAND, BlockSoundSets.WOOD);
    public static final Block SUB_ROOF = cube("sub_roof", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block SUB_GRASS = cube("sub_grass", MapColor.GRASS, BlockSoundSets.GRASS);
    public static final Block SUB_PATH = cube("sub_path", MapColor.STONE, BlockSoundSets.STONE);
    public static final Block SUB_ROAD = cube("sub_road", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block SUB_ROAD_LINE = cube("sub_road_line", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block SUB_PAVEMENT = cube("sub_pavement", MapColor.STONE, BlockSoundSets.STONE);
    public static final Block SUB_CARPET = cube("sub_carpet", MapColor.COLOR_GREEN, BlockSoundSets.WOOL);
    public static final Block SUB_TRIM = cube("sub_trim", MapColor.SNOW, BlockSoundSets.WOOD);

    public static final Block STREET_WALL = cube("street_wall", MapColor.CRIMSON_NYLIUM, BlockSoundSets.WOOD);
    public static final Block STREET_ROOF = cube("street_roof", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block STREET_GRASS = cube("street_grass", MapColor.CRIMSON_NYLIUM, BlockSoundSets.GRASS);
    public static final Block STREET_PATH = cube("street_path", MapColor.CRIMSON_NYLIUM, BlockSoundSets.STONE);
    public static final Block STREET_ROAD = cube("street_road", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block STREET_ROAD_LINE = cube("street_road_line", MapColor.COLOR_BLACK, BlockSoundSets.STONE);
    public static final Block STREET_PAVEMENT = cube("street_pavement", MapColor.CRIMSON_NYLIUM, BlockSoundSets.STONE);
    public static final Block STREET_CARPET = cube("street_carpet", MapColor.CRIMSON_NYLIUM, BlockSoundSets.WOOL);
    public static final Block STREET_TRIM = cube("street_trim", MapColor.CRIMSON_NYLIUM, BlockSoundSets.WOOD);
    public static final Block STREET_STAR = register("street_star", Block::new, indestructible(MapColor.COLOR_BLACK, BlockSoundSets.GLASS).lightLevel(s -> 10).emissiveRendering(s -> true));
    public static final Block STREET_LEAVES = register("street_leaves", Block::new, indestructible(MapColor.COLOR_RED, BlockSoundSets.GRASS).lightLevel(s -> 6).emissiveRendering(s -> true));

    public static void init() {}

    /** A block with a front (speakers, cabinets). */
    public static class Facing extends HorizontalDirectionalBlock {
        public Facing(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }
    }

    /** A metal two-door cabinet: now and then (about one in four) it holds a paper about the studio; each holds at most one, taken once. */
    public static class Cabinet extends Facing {
        public Cabinet(BlockBehaviour.Properties props) {
            super(props);
        }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                net.minecraft.world.phys.BlockHitResult hit) {
            if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return net.minecraft.world.InteractionResult.SUCCESS;
            BlockPos low = level.getBlockState(pos.below()).is(this) ? pos.below() : pos;
            Studio.Data d = Studio.Data.get(sl);
            String key = "paper|" + low.getX() + "|" + low.getY() + "|" + low.getZ();
            long h = sl.getSeed() ^ (low.getX() * 0x9E3779B97F4A7C15L) ^ (low.getZ() * 0xC2B2AE3D27D4EB4FL);
            h ^= h >>> 29;
            h *= 0xBF58476D1CE4E5B9L;
            h ^= h >>> 32;
            if (d.hasKey(key) || Math.floorMod(h, 4L) != 0) {
                sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal(d.hasKey(key) ? "Nothing else in here." : "Empty. A few dead batteries."));
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
            d.addKey(key);
            java.util.List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
            net.lal.backrooms.rdd.Lore.pick(net.lal.backrooms.rdd.Lore.STUDIO, sl.getRandom(), out);
            for (net.minecraft.world.item.ItemStack st : out) if (!sp.getInventory().add(st)) sp.spawnAtLocation(sl, st);
            sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal("A paper, folded small, behind the cables."));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    /** Black you can walk into: KIND 0 a bottomless pit, 1 the Red Street's tunnel. */
    public static class Void extends Block {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 1);

        public Void(BlockBehaviour.Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(KIND, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(KIND);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected void entityInside(BlockState s, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier fx, boolean precise) {
            if (e instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                if (s.getValue(KIND) == 0) Studio.fall(sp);
                else Studio.tunnel(sl, sp);
            }
        }
    }
}
