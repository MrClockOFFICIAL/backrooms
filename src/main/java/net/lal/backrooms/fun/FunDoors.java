package net.lal.backrooms.fun;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.home.Home;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/** The painted door between Liminal Home and Level Fun, the Entrance Room's double doors, and the doors that say EXIT. */
public final class FunDoors {
    public static final net.lal.backrooms.LevelLinks.Link BIRTHDAY = net.lal.backrooms.LevelLinks.way("birthday_door", "liminal_home", "level_fun", "The painted door in a Birthday room", "some Birthday rooms", true);

    private FunDoors() {}

    /** "x|y|z|yaw": where in Liminal Home somebody came in from. */
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "fun_came_from"), b -> b.persistent(Codec.STRING).copyOnDeath());
    /** How long the double doors have to be held without a ticket, in ticks. */
    public static volatile int HOLD = 200;
    /** Who is holding them: {since when, last time, door}. */
    private static final Map<UUID, long[]> HOLDING = new HashMap<>();

    public static void init() {}

    static void clear() { HOLDING.clear(); }

    private static BlockPos low(BlockState s, BlockPos pos) { return s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos; }

    // ------------------------------------------------------------------ in and out of the Entrance Room

    /** Into an Entrance Room (numbered from the first, 0 0), by its painted door. */
    public static void enter(ServerPlayer p, int ai, int aj) {
        ServerLevel F = Fun.level(p.level().getServer());
        if (F == null || Ahead.waiting(p)) return;
        int i = ai * FunPlan.APART, j = aj * FunPlan.APART, S = FunPlan.S;
        Ahead.when(p, F, Ahead.Area.cell(i, j, S), () -> {
            Fun.ensure(F, i, j);
            p.fallDistance = 0;
            BackroomsDims.send(p, F, i * S + 32.5, Fun.FLOOR + 1, j * S + 46.5, 180);
        });
    }

    /** Which Entrance Room a Birthday room's door leads to: each has its own. */
    public static int[] entranceOf(long seed, int k, int i, int j) {
        long h = FunPlan.mix(seed, k, i, j, 0xB1D7);
        return new int[]{(int) Math.floorMod(h, 801L) - 400, (int) Math.floorMod(h >>> 20, 801L) - 400};
    }

    static final class Painted extends DoorBlock {
        Painted(BlockBehaviour.Properties p) { super(BlockSetType.OAK, p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (!(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel L)) return InteractionResult.SUCCESS;
            BlockPos low = low(s, pos);
            if (Ahead.waiting(sp)) return InteractionResult.SUCCESS;
            L.playSound(null, low, FunSounds.DOOR, SoundSource.BLOCKS, .9f, 1f);
            if (Fun.in(L)) { home(L, sp); return InteractionResult.SUCCESS; }
            if (s.is(FunBlocks.DOOR_BACKSTAGE)) { FunWays.in(sp, "studio", low.asLong()); return InteractionResult.SUCCESS; }
            if (!Home.in(L)) return InteractionResult.SUCCESS;
            BlockPos at = p.blockPosition();
            p.setAttached(CAME_FROM, at.getX() + "|" + at.getY() + "|" + at.getZ() + "|" + (int) (p.getYRot() + 180));
            int S = net.lal.backrooms.home.HomePlan.S;
            int[] e = entranceOf(L.getSeed(), Home.floorAt(low.getY()), Math.floorDiv(low.getX(), S), Math.floorDiv(low.getZ(), S));
            net.lal.backrooms.LevelLinks.by(sp, BIRTHDAY);
            enter(sp, e[0], e[1]);
            return InteractionResult.SUCCESS;
        }
    }

    /** Back to the Birthday room you came from, or into Liminal Home's first office if you didn't. */
    static void home(ServerLevel F, ServerPlayer p) {
        ServerLevel H = Home.level(F.getServer());
        String from = p.getAttached(CAME_FROM);
        if (H == null) return;
        if (from == null) { net.lal.backrooms.LevelLinks.by(p, BIRTHDAY); net.lal.backrooms.home.HomeDoors.enter(p, 0, 0); return; }
        String[] q = from.split("\\|");
        BlockPos to = new BlockPos(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]));
        int S = net.lal.backrooms.home.HomePlan.S;
        Ahead.when(p, H, Ahead.Area.cell(Math.floorDiv(to.getX(), S), Math.floorDiv(to.getZ(), S), S), () -> {
            Home.ensureAt(H, to);
            p.removeAttached(CAME_FROM);
            p.fallDistance = 0;
            net.lal.backrooms.LevelLinks.by(p, BIRTHDAY);
            BackroomsDims.send(p, H, to.getX() + .5, to.getY(), to.getZ() + .5, Integer.parseInt(q[3]));
        });
    }

    // ------------------------------------------------------------------ the double doors

    /** Locked from the Entrance Room's side: a ticket opens them; so does pulling long enough, which can be heard a long way. From the other side they just open. They don't stay open. */
    static final class Grand extends DoorBlock {
        Grand(BlockBehaviour.Properties p) { super(BlockSetType.OAK, p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (!(l instanceof ServerLevel L)) return InteractionResult.SUCCESS;
            BlockPos low = low(s, pos);
            if (s.getValue(OPEN)) { swing(L, low, false); return InteractionResult.SUCCESS; }
            if (p.getZ() < low.getZ() + .5) { swing(L, low, true); return InteractionResult.SUCCESS; }
            if (FunItems.take(p, FunItems.TICKET)) { L.playSound(null, low, FunSounds.CLUNK, SoundSource.BLOCKS, 1f, 1f); swing(L, low, true); return InteractionResult.SUCCESS; }
            pull(L, low, p);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void tick(BlockState s, ServerLevel L, BlockPos pos, RandomSource r) {
            if (!s.getValue(OPEN)) return;
            if (L.hasNearbyAlivePlayer(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 2.5)) L.scheduleTick(pos, this, 20); else swing(L, low(s, pos), false);
        }

        @Override
        protected void neighborChanged(BlockState s, Level l, BlockPos p, Block b, net.minecraft.world.level.redstone.Orientation o, boolean m) {}
    }

    /** One pull; the game sends one every few ticks while the button is held. */
    public static void pull(ServerLevel L, BlockPos low, Player p) {
        long now = L.getGameTime();
        long[] h = HOLDING.get(p.getUUID());
        if (h == null || now - h[1] > 12 || h[2] != low.getZ()) HOLDING.put(p.getUUID(), h = new long[]{now, now, low.getZ()});
        long before = h[1] - h[0], held = now - h[0];
        h[1] = now;
        if (held == 0 || before / 30 != held / 30) L.playSound(null, low, FunSounds.RATTLE, SoundSource.BLOCKS, .6f + held / 300f, .9f + L.getRandom().nextFloat() * .15f);
        if (held < HOLD) return;
        HOLDING.remove(p.getUUID());
        L.playSound(null, low, FunSounds.FORCED, SoundSource.BLOCKS, 4f, 1f);
        swing(L, low, true);
        FunThings.noise(L, low.north(3), 80, p);
    }

    /** Both halves of both doors. */
    static void swing(ServerLevel L, BlockPos low, boolean open) {
        for (int q = -1; q <= 1; q++) for (int y = 0; y < 2; y++) {
            BlockPos a = low.offset(q, y, 0);
            BlockState s = L.getBlockState(a);
            if (s.is(FunBlocks.DOOR_GRAND) && s.getValue(DoorBlock.OPEN) != open) L.setBlock(a, s.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        L.playSound(null, low, FunSounds.DOOR, SoundSource.BLOCKS, 1f, open ? .8f : .7f);
        if (open) L.scheduleTick(low, FunBlocks.DOOR_GRAND, 160);
    }

    // ------------------------------------------------------------------ EXIT

    static final class Out extends DoorBlock {
        Out(BlockBehaviour.Properties p) { super(BlockSetType.IRON, p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel L) FunExits.open(L, low(s, pos), s.getValue(FACING), sp);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void tick(BlockState s, ServerLevel L, BlockPos pos, RandomSource r) { FunExits.shut(L, low(s, pos)); }

        @Override
        protected void neighborChanged(BlockState s, Level l, BlockPos p, Block b, net.minecraft.world.level.redstone.Orientation o, boolean m) {}
    }
}
