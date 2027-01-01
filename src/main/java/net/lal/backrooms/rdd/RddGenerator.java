package net.lal.backrooms.rdd;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A generator: fuel goes in (by hand), burns down into its store of power, which the machine draws on through the cable. */
public class RddGenerator extends BlockEntity {
    /** Power waiting in unburnt fuel, and power ready to use. */
    int fuel, buffer;

    public RddGenerator(BlockPos pos, BlockState state) {
        this(Rdd.GENERATOR, pos, state);
    }

    protected RddGenerator(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Whether it's to be seen and heard going. */
    protected boolean going(boolean burning) {
        return burning;
    }

    public int tier() {
        return getBlockState().getBlock() instanceof RddBlocks.PartOf p ? p.tier() : 1;
    }

    public int capacity() {
        return RddConfig.get().generatorBuffer[tier() - 1];
    }

    public int buffer() {
        return buffer;
    }

    /** How much power one of these is worth to this generator, or 0 if it won't burn it. */
    public int value(ItemStack s) {
        RddConfig c = RddConfig.get();
        int t = tier();
        if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) return c.coal;
        if (t >= 2 && s.is(Items.COAL_BLOCK)) return c.coalBlock;
        if (t >= 2 && s.is(Items.LAVA_BUCKET)) return c.lava;
        if (t >= 3 && s.is(SanityItems.ALMOND_WATER)) return c.almondWater;
        return 0;
    }

    public boolean accepts(ItemStack s) {
        return value(s) > 0;
    }

    /** One at a time (or the whole stack, crouching), while there's room for it. */
    public void feed(ItemStack s, Player player) {
        int v = value(s), room = capacity() * 2 - fuel;
        if (v <= 0) return;
        int n = player.isShiftKeyDown() ? Math.min(s.getCount(), room / v) : (room >= v ? 1 : 0);
        if (n <= 0) {
            player.sendOverlayMessage(Component.translatable("rdd.backrooms.fuel_full"));
            return;
        }
        for (int i = 0; i < n; i++) {
            ItemStack left = s.is(Items.LAVA_BUCKET) ? new ItemStack(Items.BUCKET) : s.is(SanityItems.ALMOND_WATER) ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY;
            s.consume(1, player);
            if (!left.isEmpty() && true) player.getInventory().placeItemBackInInventory(left, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        fuel += n * v;
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5f, 0.8f + 0.1f * tier());
        player.sendOverlayMessage(describe());
    }

    public Component describe() {
        return Component.translatable("rdd.backrooms.generator_status", buffer, capacity(), fuel);
    }

    /** Tops up the store directly (commands and tests). */
    public void charge(int n) {
        buffer = Math.min(capacity(), buffer + n);
        setChanged();
    }

    /** What it holds, to be put into another. */
    public int[] store() { return new int[]{fuel, buffer}; }
    public void store(int[] had) { fuel = had[0]; buffer = had[1]; setChanged(); }

    /** Takes up to n from the store; returns how much it got. */
    public int draw(int n) {
        int got = Math.min(n, buffer);
        buffer -= got;
        if (got > 0) setChanged();
        return got;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RddGenerator g) {
        int cap = g.capacity(), out = RddConfig.get().generatorOutput[g.tier() - 1];
        boolean burning = g.fuel > 0 && g.buffer < cap;
        if (burning) {
            int n = Math.min(out, Math.min(g.fuel, cap - g.buffer));
            g.fuel -= n;
            g.buffer += n;
            g.setChanged();
            if (level.getGameTime() % 80 == 0) level.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 0.7f);
        }
        boolean going = g.going(burning);
        if (state.getValue(RddBlocks.Generator.LIT) != going && level.getGameTime() % 10 == 0)
            level.setBlock(pos, state.setValue(RddBlocks.Generator.LIT, going), Block.UPDATE_CLIENTS);
        if (burning && level instanceof ServerLevel s && level.getGameTime() % 15 == 0)
            s.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 1, 0.1, 0, 0.1, 0.01);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("fuel", fuel);
        out.putInt("buffer", buffer);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fuel = in.getIntOr("fuel", 0);
        buffer = in.getIntOr("buffer", 0);
    }
}
