package net.lal.backrooms.level1;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Level 1: an endless concrete parking garage, a few floors deep, reached down a stairwell found (rarely)
 * in Level 0's basement-less sections, through a steel door at its foot. It's warm down here (27
 * degrees), and now and then the heat spikes to 50; the puddles steam off into a thick grey fog; and
 * every few minutes the power goes and the tubes die, all at once, for half a minute or so. You get
 * thirsty ({@link Thirst}). The stairwells' doors back up to Level 0 are on their back walls, here and
 * there. The garage is built a cell at a time around wherever anyone is ({@link Level1Builder}).
 */
public final class Level1 {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level1"));
    /** "dimension|x|y|z|yaw": where you came down from, to go back to. */
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level1_came_from"), b -> b.persistent(Codec.STRING));
    public static final float COOL = 27, HOT = 50;
    /** Scrap Alloy a car gives before it's stripped. */
    public static final int SCRAP_PER_CAR = 3;
    public static final int BUILD_RADIUS = 2;
    /** Test hooks. */
    public static volatile boolean noEvents, pauseBuilding, noWorkers, noSmilers;
    /** How much rarer the heat spikes and fog are, and the blackouts, than they were (1.15): twenty times, and five times. */
    public static final long WEATHER_RARITY = 20, BLACKOUT_RARITY = 5;

    /** Smilers: at most this many near one player, and in all; the chance (per player, every two seconds) of one coming, in the dark and in a blackout. */
    public static final int MAX_SMILERS_NEAR = 2, MAX_SMILERS = 6;
    public static final float SMILER_CHANCE = 0.06f, SMILER_CHANCE_BLACKOUT = 0.3f;
    /** How many workers can be about near one player, in the Ouroboros Sector. */
    public static final int MAX_WORKERS = 7;

    private static Level1Builder building;
    private static long nextFog = -1, fogStart, fogEnd, nextHeat = -1, heatStart, heatEnd, nextBlackout = -1, blackoutEnd;
    private static boolean blackout;
    /** The tubes the blackout has put out, to light again after; and ones in chunks that weren't loaded when it ended. */
    private static final Set<Long> darkened = new HashSet<>(), relight = new HashSet<>();
    /** Test hook: how many blackouts, heat spikes and fogs there've been. */
    public static int blackouts, heatSpikes, fogs;
    /** The client's last idea of the heat, for the puddles' steam (set by the client, read by the puddles there). */
    public static volatile float clientHeat = COOL, clientFog;

    private Level1() {}

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Level1Payload.TYPE, Level1Payload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SitePayload.TYPE, SitePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SiteStationsPayload.TYPE, SiteStationsPayload.CODEC);
        Level1Blocks.init();
        Level1Items.init();
        Level1Entities.init();
        Level1Sounds.init();
        Level1Decor.init();
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static Level1Builder builder(ServerLevel L) {
        if (building == null || building.level() != L) building = new Level1Builder(L, L.getSeed() ^ 0x1L);
        return building;
    }

    /** Test hook: builds every cell within this many cells of (x, z) now. */
    public static Level1Builder buildAround(ServerLevel L, int x, int z, int radius) {
        Level1Builder b = builder(L);
        Data d = Data.get(L);
        int ci = Level1Builder.cellOf(x), cj = Level1Builder.cellOf(z);
        for (int i = ci - radius; i <= ci + radius; i++)
            for (int j = cj - radius; j <= cj + radius; j++)
                if (!d.hasCell(i, j)) {
                    b.buildCell(i, j);
                    d.addCell(i, j);
                }
        return b;
    }

    private static int[] nextCell(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (ServerPlayer p : L.players()) {
            int ci = Level1Builder.cellOf(p.getX()), cj = Level1Builder.cellOf(p.getZ());
            for (int i = ci - BUILD_RADIUS; i <= ci + BUILD_RADIUS; i++)
                for (int j = cj - BUILD_RADIUS; j <= cj + BUILD_RADIUS; j++) {
                    if (d.hasCell(i, j)) continue;
                    double dx = (i + 0.5) * Level1Builder.CELL - p.getX(), dz = (j + 0.5) * Level1Builder.CELL - p.getZ();
                    double dist = dx * dx + dz * dz;
                    if (dist < bd) { bd = dist; best = new int[]{i, j}; }
                }
        }
        return best;
    }

    // ------------------------------------------------------------------ getting there and back

    /** The steel stairwell door: down into Level 1 from anywhere else; back up, from Level 1. */
    public static void useDoor(ServerLevel level, ServerPlayer player, BlockPos door, BlockState state) {
        if (level.dimension() == KEY) {
            leave(player);
            return;
        }
        Direction out = state.getValue(DecorBlock.FACING);
        BlockPos front = door.relative(out);
        player.setAttached(CAME_FROM, level.dimension().identifier() + "|" + front.getX() + "|" + front.getY() + "|" + front.getZ() + "|" + (int) out.toYRot());
        enter(player);
    }

    /** Where you come out: in front of one of the first stairwell's doors, on any floor. */
    public static BlockPos arrival(ServerLevel L, int floor) {
        int[] sw = builder(L).stairwell(0, 0);
        return new BlockPos(sw[0] + 3, Level1Builder.floorY(floor), sw[1] + 8);
    }

    /** Into Level 1, out of a stairwell door, on a floor picked at random (the garage is built round it the first time). */
    public static boolean enter(ServerPlayer player) {
        ServerLevel L = level(player.level().getServer());
        if (L == null) {
            player.sendOverlayMessage(Component.literal("The door opens onto bare concrete. Nothing behind it."));
            return false;
        }
        Data d = Data.get(L);
        if (!d.built()) {
            long t0 = System.nanoTime();
            buildAround(L, 0, 0, 1);
            d.setBuilt();
            BackroomsMod.LOGGER.info("The Parking Lot: built round the first stairwell in {} ms; the rest goes up around you as you go", (System.nanoTime() - t0) / 1_000_000);
        }
        BlockPos at = arrival(L, player.getRandom().nextInt(Level1Builder.FLOORS));
        L.playSound(null, at, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.8f);
        if (Thirst.get(player) < 60) Thirst.set(player, 60);
        BackroomsDims.send(player, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
        L.playSound(null, at, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.8f);
        player.sendOverlayMessage(Component.literal("Concrete, pillars, the buzz of the tubes; warm, damp air. The Parking Lot. Floor "
                + "ABCD".charAt(Level1Builder.floorOf(at.getY())) + "."));
        return true;
    }

    /** Back up the stairs, to where you came down (or somewhere in Level 0). */
    public static void leave(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        String s = player.getAttached(CAME_FROM);
        ServerLevel to = null;
        BlockPos at = null;
        float yaw = player.getYRot();
        if (s != null) {
            String[] p = s.split("\\|");
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(p[0])));
            at = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
            if (p.length > 4) yaw = Integer.parseInt(p[4]);
        }
        if (to == null) {
            to = Level0Dimension.level(server);
            if (to == null) to = server.overworld();
            at = to.dimension() == BackroomsDims.LEVEL0 ? Level0Dimension.randomSpot(to, player.getRandom(), 25) : to.getRespawnData().pos();
        }
        player.removeAttached(CAME_FROM);
        BackroomsDims.send(player, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw);
        player.sendOverlayMessage(Component.literal("Up the stairs, through the door. The yellow hum again, and it's cooler."));
    }

    // ------------------------------------------------------------------ the cars' scrap

    /** Pries Scrap Alloy off a dead car: one piece by hand, two with a crowbar; three goes in all and it's stripped. */
    public static void pryScrap(ServerLevel L, Player player, BlockPos origin, boolean crowbar) {
        Data d = Data.get(L);
        int taken = d.scrapTaken(origin);
        if (taken >= SCRAP_PER_CAR) {
            player.sendOverlayMessage(Component.literal("Stripped. There's nothing left on it that'll come off."));
            return;
        }
        int n = Math.min(crowbar ? 2 : 1, SCRAP_PER_CAR - taken);
        d.setScrapTaken(origin, taken + n);
        ItemStack s = new ItemStack(Level1Items.SCRAP_ALLOY, n);
        if (!player.getInventory().add(s)) player.spawnAtLocation(L, s);
        if (crowbar) {
            ItemStack bar = player.getMainHandItem().is(Level1Items.CROWBAR) ? player.getMainHandItem() : player.getOffhandItem();
            bar.hurtAndBreak(1, player, bar == player.getMainHandItem() ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
        }
        if (L.getRandom().nextInt(6) == 0) {                                     // and in the glovebox, now and then, a key fob (to some other car)
            ItemStack fob = new ItemStack(Level1Items.KEY_FOB);
            if (!player.getInventory().add(fob)) player.spawnAtLocation(L, fob);
            player.sendOverlayMessage(Component.literal("Under the seat, a key fob. Not for this car."));
            return;
        }
        L.playSound(null, origin, net.lal.backrooms.Snd.ANVIL_PLACE, SoundSource.BLOCKS, 0.4f, crowbar ? 1.4f : 1.8f);
        player.sendOverlayMessage(Component.literal(crowbar
                ? "The crowbar bites under a panel and it tears off: " + n + " Scrap Alloy. Light, grey, very hard. Not steel."
                : "A loose panel comes away in your hands: Scrap Alloy. Light, grey, very hard. Not steel. The rest won't budge by hand."));
    }

    // ------------------------------------------------------------------ the heat, the fog, the blackouts

    /** How hot it is, 27 to 50 degrees. */
    public static float temperature(long now) {
        return COOL + (HOT - COOL) * ramp(now, heatStart, heatEnd, 300);
    }

    /**
     * The temperature in one spot: the level's (27, or up to 50 in a heat spike), plus the room's own
     * (each 16-block stretch is a little warmer or cooler than the next), plus the sector's (the Gothic
     * Sector's vaults are cooler, the Ouroboros Sector's machines warmer), a little cooler a floor down.
     */
    public static float temperatureAt(ServerLevel L, BlockPos p) {
        if (net.lal.backrooms.pipes.PipeDreams.in(L)) return net.lal.backrooms.pipes.Dangers.temperature(L, p);
        if (L.dimension() != KEY) return 21;
        Level1Builder b = builder(L);
        int x = p.getX(), z = p.getZ();
        float off = (float) (b.unit(Math.floorDiv(x, 16), Math.floorDiv(z, 16) * 3 + Level1Builder.floorOf(p.getY()), 90) - 0.5) * 3;
        off += switch (sector(L, x, z)) {
            case 1 -> -1.5f;
            case 2 -> -2.5f;
            case 3 -> 2.5f;
            case 4 -> 1f;
            default -> 0f;
        };
        off -= 0.4f * Level1Builder.floorOf(p.getY());
        return temperature(L.getGameTime()) + off;
    }

    /** Which sector a spot is in: 0 the garage (the Aquila Sector), 1 Gild, 2 Gothic, 3 Ouroboros, 4 Fabled. */
    public static int sector(ServerLevel L, int x, int z) {
        Level1Builder b = builder(L);
        if (b.fabled(x, z)) return 4;
        if (b.ouroboros(x, z)) return 3;
        if (b.gothic(x, z)) return 2;
        if (b.gild(x, z)) return 1;
        return 0;
    }

    /** The nearest few cells of a sector, built or not: by their stairwells. */
    public static java.util.List<BlockPos> findSector(ServerLevel L, int sector, BlockPos from) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        int C = Level1Builder.CELL, ci = Math.floorDiv(from.getX(), C), cj = Math.floorDiv(from.getZ(), C), f = Math.clamp(Level1Builder.floorOf(from.getY()), 0, Level1Builder.FLOORS - 1);
        for (int q = 0; q <= 60 && out.isEmpty(); q++) for (int i = ci - q; i <= ci + q; i++) for (int j = cj - q; j <= cj + q; j++)
            if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) == q && sector(L, i * C + C / 2, j * C + C / 2) == sector) {
                int[] s = builder(L).stairwell(i, j);
                out.add(new BlockPos(s[0] + 3, Level1Builder.floorY(f), s[1] + 8));
            }
        out.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(from)));
        return out;
    }

    /** A light switch: every light within r blocks, on this floor, off (or back on, unless it's dead for good). Returns how many changed. */
    public static int switchLights(ServerLevel L, BlockPos at, int r, boolean on) {
        int n = 0, f = Level1Builder.floorOf(at.getY()), y = Level1Builder.floorY(f) + 4;
        Level1Builder b = builder(L);
        for (int x = at.getX() - r; x <= at.getX() + r; x++)
            for (int z = at.getZ() - r; z <= at.getZ() + r; z++) {
                if (!Level1Builder.isLightSpot(x, z)) continue;
                BlockPos q = new BlockPos(x, y, z);
                BlockState s = L.getBlockState(q);
                if (!(s.getBlock() instanceof Level1Blocks.Tube)) continue;
                boolean want = on && !b.deadTube(x, y, z) && !blackout;
                if (s.getValue(Level1Blocks.Tube.LIT) != want) {
                    L.setBlock(q, s.setValue(Level1Blocks.Tube.LIT, want), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        return n;
    }

    /** How thick the fog is, 0 to 1. */
    public static float fog(long now) {
        return ramp(now, fogStart, fogEnd, 200);
    }

    public static boolean blackout() {
        return blackout;
    }

    private static float ramp(long now, long start, long end, int edge) {
        if (now < start || now >= end) return 0;
        float in = (now - start) / (float) edge, out = (end - now) / (float) edge;
        return Math.clamp(Math.min(in, out), 0, 1);
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        long now = L.getGameTime();
        boolean anyone = !L.players().isEmpty();
        if (anyone && Data.get(L).built() && !pauseBuilding) {
            Data d = Data.get(L);
            Level1Builder b = builder(L);
            if (!b.busy()) {
                int[] c = nextCell(L, d);
                if (c != null && net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.cell(c[0], c[1], Level1Builder.CELL))) b.startCell(c[0], c[1]);
            }
            if (b.busy()) {
                int[] c = b.current();
                if (b.run(10_000_000L)) d.addCell(c[0], c[1]);
            }
            if (now % 20 == 0)                                                   // cells built before the stair fix: their stairwells' headroom
                for (ServerPlayer p : L.players()) {
                    int ci = Level1Builder.cellOf(p.getX()), cj = Level1Builder.cellOf(p.getZ());
                    for (int i = ci - 1; i <= ci + 1; i++)
                        for (int j = cj - 1; j <= cj + 1; j++)
                            if (d.hasCell(i, j) && !d.hasHeadroom(i, j) && !(b.busy() && b.current()[0] == i && b.current()[1] == j) && b.headroom(i, j))
                                d.addHeadroom(i, j);
                }
        }
        RandomSource r = L.getRandom();
        if (nextFog < 0) {
            nextFog = now + (3600 + r.nextInt(3600)) * WEATHER_RARITY;
            nextHeat = now + (4800 + r.nextInt(4800)) * WEATHER_RARITY;
            nextBlackout = now + (3600 + r.nextInt(4800)) * BLACKOUT_RARITY;
        }
        if (anyone && !noEvents) {
            if (now >= nextHeat && now >= heatEnd) startHeat(L, 900 + r.nextInt(900));
            if (now >= nextFog && now >= fogEnd) startFog(L, 1200 + r.nextInt(600));
            if (now >= nextBlackout && !blackout) startBlackout(L, 400 + r.nextInt(600));
        }
        if (heatEnd > 0 && now == heatEnd && r.nextInt(4) == 0 && now >= fogEnd) startFog(L, 900 + r.nextInt(600));   // the puddles, steamed off
        if (blackout) {
            if (now >= blackoutEnd) endBlackout(L);
            else if (now % 40 == 0) for (ServerPlayer p : L.players()) darken(L, p.blockPosition());
        }
        if (now % 100 == 0 && !relight.isEmpty()) relightPending(L);
        if (anyone && now % 40 == 0 && !noWorkers) workers(L);
        if (anyone && now % 40 == 0 && !noSmilers) smilers(L);
        if (anyone && now % 20 == 7) SiteStations.sync(L);                                   // where the construction site's work goes on, for each player
        float temp = temperature(now), fog = fog(now);
        if (now % 20 == 0)
            for (ServerPlayer p : server.getPlayerList().getPlayers())
                Thirst.second(p.level(), p, p.level() == L, p.level() == L ? temperatureAt(L, p.blockPosition()) : temp, fog);
        if (now % 10 == 0)
            for (ServerPlayer p : L.players())
                ServerPlayNetworking.send(p, new Level1Payload(Thirst.get(p), temperatureAt(L, p.blockPosition()), fog, blackout, sector(L, p.getBlockX(), p.getBlockZ())));
    }

    /** The Ouroboros Sector's workers: kept at work round anyone in it, and gone once nobody's near. */
    public static void workers(ServerLevel L) {
        Level1Builder b = builder(L);
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || !b.ouroboros(p.getBlockX(), p.getBlockZ())) continue;
            if (L.getEntitiesOfClass(WorkerEntity.class, p.getBoundingBox().inflate(40, 8, 40)).size() >= MAX_WORKERS) continue;
            int f = Level1Builder.floorOf(p.getY()), y = Level1Builder.floorY(f);
            int cx = Level1Builder.cellOf(p.getX()) * Level1Builder.CELL, cz = Level1Builder.cellOf(p.getZ()) * Level1Builder.CELL;
            for (int t = 0; t < 30; t++) {
                int x = cx + r.nextInt(Level1Builder.CELL), z = cz + r.nextInt(Level1Builder.CELL);
                if (Math.hypot(x - p.getX(), z - p.getZ()) < 8) continue;
                BlockPos at = new BlockPos(x, y, z);
                boolean scaffold = L.getBlockState(at.above(2)).is(Level1Blocks.SCAFFOLD) && L.getBlockState(at.above(3)).isAir() && L.getBlockState(at.above(4)).isAir();
                if (!scaffold && !(L.getBlockState(at).isAir() && L.getBlockState(at.above()).isAir() && !L.getBlockState(at.below()).isAir())) continue;
                if (!scaffold && r.nextInt(3) == 0) continue;                     // (a little likelier up on the scaffolds)
                WorkerEntity w = Level1Entities.WORKER.create(L, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
                if (w == null) return;
                double wy = scaffold ? y + 3 : y;
                w.snapTo(x + 0.5, wy, z + 0.5, r.nextFloat() * 360, 0);
                if (scaffold) w.putOnScaffold();
                L.addFreshEntity(w);
                break;
            }
        }
        List<WorkerEntity> all = new ArrayList<>();
        for (net.minecraft.world.entity.Entity e : L.getAllEntities()) if (e instanceof WorkerEntity w) all.add(w);
        for (WorkerEntity w : all)
            if (L.getNearestPlayer(w, 72) == null || !b.ouroboros(w.getBlockX(), w.getBlockZ())) w.discard();
    }

    /** Somewhere with no light at all, 14 to 30 blocks from a player and on their floor: now and then, a Smiler. */
    public static void smilers(ServerLevel L) {
        RandomSource r = L.getRandom();
        List<SmilerEntity> all = new ArrayList<>();
        for (net.minecraft.world.entity.Entity e : L.getAllEntities()) if (e instanceof SmilerEntity s) all.add(s);
        for (SmilerEntity s : all) if (L.getNearestPlayer(s, 80) == null) s.discard();
        if (all.size() >= MAX_SMILERS) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            if (r.nextFloat() >= (blackout ? SMILER_CHANCE_BLACKOUT : SMILER_CHANCE)) continue;
            if (L.getEntitiesOfClass(SmilerEntity.class, p.getBoundingBox().inflate(48, 8, 48)).size() >= MAX_SMILERS_NEAR) continue;
            int y = Level1Builder.floorY(Level1Builder.floorOf(p.getY()));
            for (int t = 0; t < 16; t++) {
                double a = r.nextDouble() * Math.PI * 2, d = 14 + r.nextDouble() * 16;
                BlockPos at = new BlockPos((int) Math.floor(p.getX() + Math.cos(a) * d), y, (int) Math.floor(p.getZ() + Math.sin(a) * d));
                if (!spawnable(L, at)) continue;
                SmilerEntity s = Level1Entities.SMILER.create(L, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
                if (s == null) return;
                s.snapTo(at.getX() + 0.5, y, at.getZ() + 0.5, r.nextFloat() * 360, 0);
                L.addFreshEntity(s);
                smilersSpawned++;
                break;
            }
        }
    }

    /** Room for a Smiler, and no light there at all. */
    public static boolean spawnable(ServerLevel L, BlockPos at) {
        return L.isLoaded(at) && L.getBlockState(at).isAir() && L.getBlockState(at.above()).isAir() && L.getBlockState(at.above(2)).isAir()
                && !L.getBlockState(at.below()).getCollisionShape(L, at.below()).isEmpty()
                && L.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at) <= 1 && L.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at.above()) <= 1;
    }

    /** The nearest dead car (its front left block) within r blocks, on this floor, or null. */
    public static BlockPos nearestCar(ServerLevel L, BlockPos at, int r) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-r, 0, -r), at.offset(r, 1, r))) {
            BlockState s = L.getBlockState(q);
            if (!(s.getBlock() instanceof Level1Blocks.Car c)) continue;
            BlockPos o = c.origin(q, s);
            double d = o.distSqr(at);
            if (d < bd) { bd = d; best = o.immutable(); }
        }
        return best;
    }

    /** Test hook: how many Smilers have come. */
    public static int smilersSpawned;

    public static void startHeat(ServerLevel L, int ticks) {
        long now = L.getGameTime();
        heatStart = now;
        heatEnd = now + ticks;
        nextHeat = heatEnd + (4800 + L.getRandom().nextInt(4800)) * WEATHER_RARITY;
        heatSpikes++;
        for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal("The air goes thick and hot, all at once. The concrete's warm to the touch."));
    }

    public static void startFog(ServerLevel L, int ticks) {
        long now = L.getGameTime();
        fogStart = now;
        fogEnd = now + ticks;
        nextFog = fogEnd + (3600 + L.getRandom().nextInt(3600)) * WEATHER_RARITY;
        fogs++;
        for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal("The puddles are steaming. A grey fog rolls in, low and thick."));
    }

    public static void startBlackout(ServerLevel L, int ticks) {
        long now = L.getGameTime();
        blackout = true;
        blackoutEnd = now + ticks;
        nextBlackout = blackoutEnd + (3600 + L.getRandom().nextInt(4800)) * BLACKOUT_RARITY;
        blackouts++;
        for (ServerPlayer p : L.players()) {
            darken(L, p.blockPosition());
            L.playSound(null, p.blockPosition(), LevelSounds.LEVEL1_POWER_DOWN, SoundSource.AMBIENT, 1.5f, 1.0f);
        }
    }

    public static void endBlackout(ServerLevel L) {
        blackout = false;
        for (long k : darkened) {
            BlockPos p = BlockPos.of(k);
            if (L.isLoaded(p)) light(L, p);
            else relight.add(k);
        }
        darkened.clear();
        for (ServerPlayer p : L.players()) L.playSound(null, p.blockPosition(), LevelSounds.LEVEL1_POWER_UP, SoundSource.AMBIENT, 1.2f, 1.0f);
    }

    private static void light(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        if ((s.is(Level1Blocks.TUBE) || s.is(Level1Blocks.PANEL_LIGHT)) && !builder(L).deadTube(p.getX(), p.getY(), p.getZ())) L.setBlock(p, s.setValue(Level1Blocks.Tube.LIT, true), Block.UPDATE_CLIENTS);
    }

    private static void relightPending(ServerLevel L) {
        for (var it = relight.iterator(); it.hasNext(); ) {
            BlockPos p = BlockPos.of(it.next());
            if (L.isLoaded(p)) {
                light(L, p);
                it.remove();
            }
        }
    }

    /** Puts out the tubes within 48 blocks of here, on every floor. */
    private static void darken(ServerLevel L, BlockPos c) {
        int R = 48;
        for (int x = c.getX() - R; x <= c.getX() + R; x++)
            for (int z = c.getZ() - R; z <= c.getZ() + R; z++) {
                if (!Level1Builder.isLightSpot(x, z)) continue;
                for (int f = 0; f < Level1Builder.FLOORS; f++) {
                    BlockPos p = new BlockPos(x, Level1Builder.floorY(f) + 4, z);
                    if (!L.isLoaded(p)) continue;
                    BlockState s = L.getBlockState(p);
                    if ((s.is(Level1Blocks.TUBE) || s.is(Level1Blocks.PANEL_LIGHT)) && s.getValue(Level1Blocks.Tube.LIT)) {
                        L.setBlock(p, s.setValue(Level1Blocks.Tube.LIT, false), Block.UPDATE_CLIENTS);
                        darkened.add(p.asLong());
                    }
                }
            }
    }

    /** For tests and the curious. */
    public static String debug(ServerLevel L) {
        long now = L.getGameTime();
        return "temp " + temperature(now) + " fog " + fog(now) + " blackout " + blackout + " darkened " + darkened.size() + " cells " + Data.get(L).cellCount()
                + " blackouts " + blackouts + " heat " + heatSpikes + " fogs " + fogs;
    }

    public static void clear() {
        building = null;
        nextFog = nextHeat = nextBlackout = -1;
        fogStart = fogEnd = heatStart = heatEnd = blackoutEnd = 0;
        blackout = false;
        darkened.clear();
        relight.clear();
    }

    // ------------------------------------------------------------------ what's been built, and stripped

    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level1"), Data::new, CODEC, null);
        private final List<String> entries;
        private Set<Long> cells;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }

        public boolean built() {
            return entries.contains("built");
        }

        void setBuilt() {
            if (!built()) {
                entries.add("built");
                setDirty();
            }
        }

        private Set<Long> cells() {
            if (cells == null) {
                cells = new HashSet<>();
                for (String e : entries)
                    if (e.startsWith("cell|")) {
                        String[] s = e.split("\\|");
                        cells.add(key(Integer.parseInt(s[1]), Integer.parseInt(s[2])));
                    }
            }
            return cells;
        }

        private static long key(int i, int j) {
            return ((long) i << 32) | (j & 0xffffffffL);
        }

        public boolean hasCell(int i, int j) {
            return cells().contains(key(i, j));
        }

        public int cellCount() {
            return cells().size();
        }

        void addCell(int i, int j) {
            if (cells().add(key(i, j))) {
                entries.add("cell|" + i + "|" + j);
                setDirty();
            }
        }

        /** Regions that are a Pipe Area. */
        public boolean hasPipes(int ri, int rj) { return entries.contains("pipes|" + ri + "|" + rj); }

        void addPipes(int ri, int rj) {
            if (hasPipes(ri, rj)) return;
            entries.add("pipes|" + ri + "|" + rj);
            setDirty();
        }

        /** Cells whose stairwells have had their headroom opened (Beta 1.0.01). */
        public boolean hasHeadroom(int i, int j) {
            return entries.contains("head|" + i + "|" + j);
        }

        void addHeadroom(int i, int j) {
            entries.add("head|" + i + "|" + j);
            setDirty();
        }

        private static String scrapKey(BlockPos p) {
            return "scrap|" + p.getX() + "|" + p.getY() + "|" + p.getZ() + "|";
        }

        public int scrapTaken(BlockPos car) {
            String k = scrapKey(car);
            for (String e : entries) if (e.startsWith(k)) return Integer.parseInt(e.substring(k.length()));
            return 0;
        }

        void setScrapTaken(BlockPos car, int n) {
            String k = scrapKey(car);
            entries.removeIf(e -> e.startsWith(k));
            entries.add(k + n);
            setDirty();
        }
    }
}
