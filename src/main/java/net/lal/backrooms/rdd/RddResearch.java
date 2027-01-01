package net.lal.backrooms.rdd;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Research towards the Reality Displacement Device. Each player has a research level (0-3): you can only craft a tier's parts once
 * you've analysed its schematic in a research computer (and the tier before it). Schematics and reports turn up on the benches of
 * abandoned labs (tier 1 in Level 0, tier 2 in the Fisher Mill, tier 3 in the Potholes), with terminals to read and, in the Potholes,
 * containment units holding Reality Fragments.
 */
public final class RddResearch {
    private RddResearch() {}

    public static final AttachmentType<Integer> LEVEL = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_research"),
            b -> b.persistent(Codec.INT).initializer(() -> 0).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

    public static int level(Player p) {
        Integer v = p.getAttached(LEVEL);
        return v == null ? 0 : v;
    }

    /** A lab bench with whatever was left on it: search it once for a paper (now and then the schematic). */
    public static class Bench extends HorizontalDirectionalBlock {
        public static final IntegerProperty TIER = IntegerProperty.create("tier", 1, 3);
        public static final BooleanProperty SEARCHED = BooleanProperty.create("searched");
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 15, 16);

        public Bench(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TIER, 1).setValue(SEARCHED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, TIER, SEARCHED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel s)) return InteractionResult.SUCCESS;
            if (state.getValue(SEARCHED)) {
                player.sendOverlayMessage(Component.translatable("rdd.backrooms.bench_empty"));
                return InteractionResult.SUCCESS;
            }
            int tier = state.getValue(TIER);
            // the schematic is more likely the fewer you've found; otherwise a report or a log
            boolean schematic = s.getRandom().nextFloat() < (level(player) < tier ? 0.45f : 0.15f);
            ItemStack loot = schematic ? new ItemStack(Rdd.SCHEMATICS[tier - 1]) : Rdd.document(RddDocs.randomLore(tier, s.getRandom()));
            player.getInventory().placeItemBackInInventory(loot, net.minecraft.util.Prediction.SERVER_ONLY);
            s.setBlock(pos, state.setValue(SEARCHED, true), Block.UPDATE_ALL);
            s.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 0.9f);
            player.sendOverlayMessage(Component.translatable(schematic ? "rdd.backrooms.found_schematic" : "rdd.backrooms.found_paper"));
            return InteractionResult.SUCCESS;
        }
    }

    /** A terminal left running: read it. */
    public static class Terminal extends HorizontalDirectionalBlock {
        public static final IntegerProperty DOC = IntegerProperty.create("doc", 0, 15);

        public Terminal(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DOC, 3));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, DOC);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide() && Rdd.client != null) Rdd.client.openDocument(RddDocs.clamp(state.getValue(DOC)), true);
            return InteractionResult.SUCCESS;
        }
    }

    /** The research computer: use a schematic on it, and stay by it while it works through it. */
    public static class Computer extends HorizontalDirectionalBlock {
        public Computer(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(net.minecraft.world.item.Items.PAPER)) { if (player instanceof ServerPlayer sp) CellReports.ask(sp, pos, stack); return InteractionResult.SUCCESS; }
            int tier = Rdd.schematicTier(stack);
            if (tier == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (player instanceof ServerPlayer sp) analyse(sp, pos, tier);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide())
                player.sendOverlayMessage(Component.translatable("rdd.backrooms.research_level", level(player)));
            return InteractionResult.SUCCESS;
        }
    }

    /** A containment unit in the classified facility: a few Reality Fragments in it. */
    public static class Containment extends HorizontalDirectionalBlock {
        public static final IntegerProperty CHARGES = IntegerProperty.create("charges", 0, 3);

        public Containment(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CHARGES, 3));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, CHARGES);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel s)) return InteractionResult.SUCCESS;
            int c = state.getValue(CHARGES);
            if (c == 0) {
                player.sendOverlayMessage(Component.translatable("rdd.backrooms.containment_empty"));
                return InteractionResult.SUCCESS;
            }
            ItemStack f = new ItemStack(Rdd.REALITY_FRAGMENT);
            player.getInventory().placeItemBackInInventory(f, net.minecraft.util.Prediction.SERVER_ONLY);
            s.setBlock(pos, state.setValue(CHARGES, c - 1), Block.UPDATE_ALL);
            s.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 0.6f);
            s.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.01);
            return InteractionResult.SUCCESS;
        }
    }

    public static final Block LAB_BENCH = register("rdd_lab_bench", Bench::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block TERMINAL = register("rdd_terminal", Terminal::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 6));
    public static final Block CONTAINMENT = register("rdd_containment_unit", Containment::new,
            indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 4 + 3 * s.getValue(Containment.CHARGES)));
    public static final Block RESEARCH_COMPUTER = register("rdd_research_computer", Computer::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).strength(3.5f).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 5));

    // ---------------------------------------------------------------- analysis

    private record Job(BlockPos pos, int tier, int[] left) {}

    private static final Map<UUID, Job> JOBS = new HashMap<>();

    static void analyse(ServerPlayer p, BlockPos pos, int tier) {
        int have = level(p);
        if (have >= tier) {
            p.sendOverlayMessage(Component.translatable("rdd.backrooms.already_researched", Component.translatable("rdd.backrooms.tier." + tier)));
            return;
        }
        if (have < tier - 1) {
            p.sendOverlayMessage(Component.translatable("rdd.backrooms.research_needs", Component.translatable("rdd.backrooms.tier." + (tier - 1))));
            return;
        }
        JOBS.put(p.getUUID(), new Job(pos.immutable(), tier, new int[]{RddConfig.get().researchSeconds * 20}));
        p.level().playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.5f, 1.8f);
        p.sendOverlayMessage(Component.translatable("rdd.backrooms.analysing"));
    }

    /** Something in a cell, looked into for a report. */
    static void study(ServerPlayer p, BlockPos pos, int doc) {
        JOBS.put(p.getUUID(), new Job(pos.immutable(), doc, new int[]{RddConfig.get().researchSeconds * 20}));
        p.level().playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.5f, 1.8f);
        p.sendOverlayMessage(Component.translatable("rdd.backrooms.analysing"));
    }

    public static void tick(MinecraftServer server) {
        if (JOBS.isEmpty()) return;
        JOBS.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Job j = e.getValue();
            if (p == null || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(j.pos)) > 36 || !(p.level().getBlockState(j.pos).is(RESEARCH_COMPUTER) || j.tier >= CellReports.FIRST && p.level().getBlockEntity(j.pos) instanceof net.lal.backrooms.gate.GateMachine)) {
                if (p != null) p.sendOverlayMessage(Component.translatable("rdd.backrooms.analysis_interrupted"));
                return true;
            }
            int left = --j.left[0];
            if (left % 20 == 0 && left > 0) {
                int total = RddConfig.get().researchSeconds * 20;
                p.sendOverlayMessage(Component.translatable("rdd.backrooms.analysing_pct", 100 - left * 100 / total));
                ((ServerLevel) p.level()).playSound(null, j.pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.2f, 1.6f + p.getRandom().nextFloat() * 0.3f);
            }
            if (left > 0) return false;
            if (j.tier >= CellReports.FIRST) CellReports.done(p, j.pos, j.tier);
            else unlock(p, j.tier);
            return true;
        });
    }

    public static void unlock(ServerPlayer p, int tier) {
        if (level(p) >= tier) return;
        p.setAttached(LEVEL, tier);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.7f);
        p.sendSystemMessage(Component.translatable("rdd.backrooms.research_complete", Component.translatable("rdd.backrooms.tier." + tier)));
    }

    public static void clear() {
        JOBS.clear();
    }

    public static void init() {}
}
