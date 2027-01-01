package net.lal.backrooms.level1;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Level 1's wall fittings. Most do something when you use them, if not much: a thermostat shows the
 * room's temperature (it's the only way to read it), a light switch puts the lights near it out, a fire
 * alarm rings (and something might come to see), an intercom hisses, a keypad refuses you, a call box
 * rings and rings. The rest just hang there.
 */
public final class Level1Decor {
    private Level1Decor() {}

    /** A thermostat: the room's temperature, live, on a little amber read-out; in Celsius or Fahrenheit, half and half. */
    public static class Thermostat extends DecorBlock.Ghost {
        public static final BooleanProperty FAHRENHEIT = BooleanProperty.create("fahrenheit");
        public static final IntegerProperty HUNDREDS = IntegerProperty.create("hundreds", 0, 1), TENS = IntegerProperty.create("tens", 0, 9),
                ONES = IntegerProperty.create("ones", 0, 9);

        public Thermostat(BlockBehaviour.Properties p) {
            super(p, 3, 4, 15, 13, 12, 16);
            registerDefaultState(defaultBlockState().setValue(FAHRENHEIT, false).setValue(HUNDREDS, 0).setValue(TENS, 2).setValue(ONES, 7));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(FAHRENHEIT, HUNDREDS, TENS, ONES);
        }

        /** Whether one here reads in Fahrenheit: half of them, by where they are. */
        public static boolean fahrenheitAt(BlockPos p) {
            return Math.floorMod(p.getX() * 73 + p.getY() * 31 + p.getZ() * 19, 2) == 1;
        }

        public static int reading(float celsius, boolean f) {
            return Math.max(0, Math.min(199, Math.round(f ? celsius * 9 / 5 + 32 : celsius)));
        }

        public static BlockState show(BlockState s, int value) {
            return s.setValue(HUNDREDS, value / 100).setValue(TENS, value / 10 % 10).setValue(ONES, value % 10);
        }

        public static int shown(BlockState s) {
            return s.getValue(HUNDREDS) * 100 + s.getValue(TENS) * 10 + s.getValue(ONES);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, 5 + level.getRandom().nextInt(40));
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
            BlockState now = show(state, reading(Level1.temperatureAt(level, pos), state.getValue(FAHRENHEIT)));
            if (now != state) level.setBlock(pos, now, Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, 60);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                boolean f = state.getValue(FAHRENHEIT);
                int v = reading(Level1.temperatureAt(server, pos), f);
                server.setBlock(pos, show(state, v), Block.UPDATE_CLIENTS);
                server.playSound(null, pos, Level1Sounds.THERMOMETER, SoundSource.BLOCKS, 0.4f, 1.3f);
                player.sendOverlayMessage(Component.literal("The thermostat reads " + v + (f ? "°F." : "°C.")
                        + (v >= (f ? 104 : 40) ? " It's set to 21, for what that's worth." : "")));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A light switch: flick it and the lights near it go out (or come back). */
    public static class LightSwitch extends DecorBlock.Ghost {
        public static final BooleanProperty ON = BooleanProperty.create("on");

        public LightSwitch(BlockBehaviour.Properties p) {
            super(p, 6, 4, 15.4, 10, 10, 16);
            registerDefaultState(defaultBlockState().setValue(ON, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ON);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                boolean on = !state.getValue(ON);
                server.setBlock(pos, state.setValue(ON, on), Block.UPDATE_CLIENTS);
                server.playSound(null, pos, Level1Sounds.SWITCH, SoundSource.BLOCKS, 0.8f, on ? 1.1f : 0.9f);
                int n = Level1.switchLights(server, pos, 7, on);
                player.sendOverlayMessage(Component.literal(n == 0 ? "Click. Nothing happens." : on ? "Click. The lights flicker back on." : "Click. The lights round here go out."));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A fire alarm pull station: it rings, loud, for a few seconds, and then resets itself. Things in the dark hear it. */
    public static class FireAlarm extends DecorBlock.Ghost {
        public static final BooleanProperty PULLED = BooleanProperty.create("pulled");

        public FireAlarm(BlockBehaviour.Properties p) {
            super(p, 5, 4, 14, 11, 12, 16);
            registerDefaultState(defaultBlockState().setValue(PULLED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PULLED);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                if (state.getValue(PULLED)) {
                    player.sendOverlayMessage(Component.literal("It's already ringing."));
                    return InteractionResult.SUCCESS;
                }
                server.setBlock(pos, state.setValue(PULLED, true), Block.UPDATE_CLIENTS);
                server.playSound(null, pos, Level1Sounds.ALARM, SoundSource.BLOCKS, 3.0f, 1.0f);
                server.scheduleTick(pos, this, 120);
                player.sendOverlayMessage(Component.literal("The bell rings out across the whole floor. Then, somewhere in the dark, something else is moving."));
                for (SmilerEntity s : server.getEntitiesOfClass(SmilerEntity.class, new AABB(pos).inflate(48))) { s.setTarget(player); s.rush(); }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
            if (state.getValue(PULLED)) level.setBlock(pos, state.setValue(PULLED, false), Block.UPDATE_CLIENTS);
        }
    }

    /** A breaker box: open it, shut it. Every breaker inside's tripped. */
    public static class BreakerBox extends DecorBlock.Ghost {
        public static final BooleanProperty OPEN = BooleanProperty.create("open");

        public BreakerBox(BlockBehaviour.Properties p) {
            super(p, 3, 2, 13.5, 13, 14, 16);
            registerDefaultState(defaultBlockState().setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPEN);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                boolean open = !state.getValue(OPEN);
                server.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_CLIENTS);
                server.playSound(null, pos, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 1.2f);
                if (open) player.sendOverlayMessage(Component.literal("Every breaker in it is tripped, and none of them will go back."));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** The rest: something to press, or just something on the wall. */
    public static class Fitting extends DecorBlock.Ghost {
        public enum Kind { BUTTON, INTERCOM, KEYPAD, CLOCK, VALVE, CALL_BOX, VENT, EMERGENCY_LIGHT, METER, EXTINGUISHER }

        private final Kind kind;

        public Fitting(BlockBehaviour.Properties p, Kind kind, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(p, x0, y0, z0, x1, y1, z1);
            this.kind = kind;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            RandomSource r = server.getRandom();
            String msg = switch (kind) {
                case BUTTON -> {
                    server.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 1.0f, 0.7f);
                    server.playSound(null, pos.relative(net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r), 24), Level1Sounds.BUZZ, SoundSource.BLOCKS, 2.0f, 1.0f);
                    yield r.nextBoolean() ? "Somewhere far off, a buzzer sounds. Nothing else." : "You press it. Nothing happens. You press it again.";
                }
                case INTERCOM -> {
                    server.playSound(null, pos, Level1Sounds.STATIC, SoundSource.BLOCKS, 1.0f, 0.9f + r.nextFloat() * 0.2f);
                    yield r.nextInt(4) == 0 ? "Static, and under it, for a moment, something like breathing." : "Nothing but static.";
                }
                case KEYPAD -> {
                    server.playSound(null, pos, Level1Sounds.KEYPAD, SoundSource.BLOCKS, 0.8f, 1.0f);
                    yield "You tap in a code. It beeps twice: ERR.";
                }
                case CLOCK -> "It stopped at 3:17. Every clock down here did.";
                case VALVE -> {
                    server.playSound(null, pos, net.lal.backrooms.LevelSounds.LEVEL1_LEAK, SoundSource.BLOCKS, 1.0f, 1.2f);
                    yield "The wheel turns a quarter, and the pipes hiss. Then it sticks.";
                }
                case CALL_BOX -> {
                    server.playSound(null, pos, Level1Sounds.RING, SoundSource.BLOCKS, 1.0f, 1.0f);
                    yield "It rings, and rings. Nobody picks up.";
                }
                case EMERGENCY_LIGHT -> "Its battery's dead.";
                case METER -> "The dials aren't moving, but the room's warm, and the lights are on.";
                case EXTINGUISHER -> "The tag's dated a year that hasn't happened yet.";
                case VENT -> "Warm air, faintly, and a smell of dust.";
            };
            player.sendOverlayMessage(Component.literal(msg));
            return InteractionResult.SUCCESS;
        }
    }

    private static BlockBehaviour.Properties props(MapColor c, net.minecraft.world.level.block.SoundType s) {
        return indestructible(c, s).noOcclusion().noCollision();
    }

    private static Block fitting(String name, Fitting.Kind kind, MapColor c, net.minecraft.world.level.block.SoundType s, double x0, double y0, double z0, double x1, double y1, double z1) {
        return register(name, p -> new Fitting(p, kind, x0, y0, z0, x1, y1, z1), props(c, s));
    }

    public static final Block THERMOSTAT = register("l1_thermostat", Thermostat::new, props(MapColor.SAND, SoundType.STONE));
    public static final Block LIGHT_SWITCH = register("l1_light_switch", LightSwitch::new, props(MapColor.SNOW, SoundType.STONE));
    public static final Block FIRE_ALARM = register("l1_fire_alarm", FireAlarm::new, props(MapColor.COLOR_RED, SoundType.METAL));
    public static final Block BREAKER_BOX = register("l1_breaker_box", BreakerBox::new, props(MapColor.METAL, SoundType.METAL));
    public static final Block PUSH_BUTTON = fitting("l1_push_button", Fitting.Kind.BUTTON, MapColor.COLOR_YELLOW, SoundType.METAL, 5, 5, 12.6, 11, 11, 16);
    public static final Block INTERCOM = fitting("l1_intercom", Fitting.Kind.INTERCOM, MapColor.SNOW, SoundType.STONE, 4, 3, 14.2, 12, 13, 16);
    public static final Block KEYPAD = fitting("l1_keypad", Fitting.Kind.KEYPAD, MapColor.COLOR_BLACK, SoundType.METAL, 5, 3, 14.7, 11, 13, 16);
    public static final Block CLOCK = fitting("l1_clock", Fitting.Kind.CLOCK, MapColor.SNOW, SoundType.STONE, 2, 2, 14.6, 14, 14, 16);
    public static final Block WALL_VENT = fitting("l1_wall_vent", Fitting.Kind.VENT, MapColor.METAL, SoundType.METAL, 1, 3, 15.2, 15, 13, 16);
    public static final Block VALVE = fitting("l1_valve", Fitting.Kind.VALVE, MapColor.COLOR_RED, SoundType.METAL, 4, 4, 12.4, 12, 12, 16);
    public static final Block EMERGENCY_LIGHT = fitting("l1_emergency_light", Fitting.Kind.EMERGENCY_LIGHT, MapColor.SNOW, SoundType.STONE, 1, 6, 11, 15, 12, 16);
    public static final Block METER = fitting("l1_meter", Fitting.Kind.METER, MapColor.METAL, SoundType.METAL, 3, 2, 13.8, 13, 14, 16);
    public static final Block EXTINGUISHER = fitting("l1_extinguisher", Fitting.Kind.EXTINGUISHER, MapColor.COLOR_RED, SoundType.METAL, 5.5, 0, 11, 11, 14, 16);
    public static final Block CALL_BOX = fitting("l1_call_box", Fitting.Kind.CALL_BOX, MapColor.COLOR_YELLOW, SoundType.METAL, 4, 2, 13, 12, 15, 16);

    public static final List<Block> ALL = List.of(THERMOSTAT, LIGHT_SWITCH, FIRE_ALARM, BREAKER_BOX, PUSH_BUTTON, INTERCOM, KEYPAD, CLOCK, WALL_VENT, VALVE, EMERGENCY_LIGHT,
            METER, EXTINGUISHER, CALL_BOX);

    /** Everything here that hangs on a wall. */
    public static final java.util.Set<Block> FITTINGS = java.util.Set.of(THERMOSTAT, LIGHT_SWITCH, FIRE_ALARM, BREAKER_BOX, PUSH_BUTTON, INTERCOM, KEYPAD, CLOCK, WALL_VENT, VALVE, EMERGENCY_LIGHT, METER, EXTINGUISHER, CALL_BOX);

    public static void init() {}
}
