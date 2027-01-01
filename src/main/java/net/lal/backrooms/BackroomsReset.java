package net.lal.backrooms;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

/**
 * /backrooms reset: every backrooms level, wiped and made fresh. Everyone inside is sent back out; every
 * record of what's been built (Level 0's sections, the Parking Lot's cells, the poolrooms, Motion, the
 * Potholes, the Fisher Mills, the rifts' links, Momo's encounters) is forgotten; and once the levels' chunks
 * have gone quiet, every chunk ever saved in them is deleted, so the next one in finds them built new. While
 * that's happening, nobody can get in.
 */
public final class BackroomsReset {
    private BackroomsReset() {}

    /** Whether a reset is under way (and the backrooms are closed). */
    public static volatile boolean busy;
    private static List<ServerLevel> pending = new ArrayList<>();
    private static int waited;
    /** Test hook: how many chunks the last reset deleted. */
    public static int lastWiped;

    private static List<SavedDataType<? extends SavedData>> types() {
        return List.of(BackroomsTiles.TYPE, net.lal.backrooms.level1.Level1.Data.TYPE, net.lal.backrooms.pools.Poolrooms.Data.TYPE,
                net.lal.backrooms.level94.Level94.Data.TYPE, net.lal.backrooms.potholes.PotholesData.TYPE, net.lal.backrooms.fisher_mill.FisherMills.TYPE,
                net.lal.backrooms.fisher_mill.FisherMillPortal.Links.TYPE, net.lal.backrooms.momo.encounter.EncounterTracker.TYPE, Rifts.Links.TYPE, Intercoms.Data.TYPE, net.lal.backrooms.collective.Collective.Data.TYPE,
                net.lal.backrooms.dreamworld.Dreamworld.Data.TYPE, net.lal.backrooms.clock.TownData.TYPE, net.lal.backrooms.home.Home.Data.TYPE, net.lal.backrooms.fun.Fun.Data.TYPE, net.lal.backrooms.longstair.Columns.Data.TYPE, net.lal.backrooms.pipes.Dangers.Data.TYPE);
    }

    /** What's written down about the ground in Level 0's dimension, all its layers: gone with its chunks, or it would be taken for built and stay empty. */
    private static List<SavedDataType<? extends SavedData>> level0Types() {
        return List.of(BackroomsTiles.TYPE, net.lal.backrooms.studio.Studio.Data.TYPE, net.lal.backrooms.layers.Layers.Data.TYPE_BASEMENT, net.lal.backrooms.layers.Layers.Data.TYPE_WATER,
                net.lal.backrooms.offices.Offices.Data.TYPE, net.lal.backrooms.stilllife.StillLifeDirector.Had.TYPE, net.lal.backrooms.bacteria.BacteriaNests.TYPE);
    }

    private static void ground(MinecraftServer server, ServerLevel L) {
        if (L == null) return;
        for (var t : level0Types()) fresh(L, t);
        net.lal.backrooms.studio.Studio.clear();
        net.lal.backrooms.offices.OfficeThings.clear();
    }

    private static <T extends SavedData> void fresh(ServerLevel L, SavedDataType<T> type) {
        if (L.getDataStorage().get(type) == null) return;
        T t = type.constructor().get();
        L.getDataStorage().set(type, t);
        t.setDirty();
    }

    /** Starts a reset. Returns how many players were sent out. */
    public static int start(MinecraftServer server) {
        int out = 0;
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers()))
            if (BackroomsDims.isBackrooms(p.level())) {
                LevelLinks.by(p, LevelLinks.RESET);
                BackroomsDims.leave(p);
                p.sendSystemMessage(Component.literal("The walls fold away like paper, and you're standing outside again. The backrooms are being made over.").withStyle(ChatFormatting.GRAY));
                out++;
            }
        for (ServerLevel L : server.getAllLevels())
            if (BackroomsDims.isBackrooms(L) || L == server.overworld())
                for (var t : types()) fresh(L, t);
        ground(server, Level0Dimension.level(server));
        for (ServerLevel L : server.getAllLevels()) if (BackroomsDims.isBackrooms(L)) Landmarks.forget(server, L.dimension().identifier().toString());
        // what each part keeps in memory
        Ahead.clear();
        Level0Dimension.clear();
        net.lal.backrooms.level94.Level94.clear();
        net.lal.backrooms.lattice.Lattice.clear();
        net.lal.backrooms.level1.Level1.clear();
        net.lal.backrooms.pools.Poolrooms.clear();
        net.lal.backrooms.home.Home.clear();
        net.lal.backrooms.fun.Fun.clear();
        net.lal.backrooms.longstair.Columns.clear();
        net.lal.backrooms.pipes.PipeDreams.clear();
        net.lal.backrooms.offices.Offices.clear();
        net.lal.backrooms.potholes.LotGen.forget();
        net.lal.backrooms.potholes.DustStorm.clear();
        net.lal.backrooms.camp.Camps.clear();
        net.lal.backrooms.lights.Lights.clear();
        pending = new ArrayList<>();
        for (ServerLevel L : server.getAllLevels()) if (BackroomsDims.isBackrooms(L)) pending.add(L);
        waited = 0;
        lastWiped = 0;
        busy = true;
        return out;
    }

    /**
     * /backrooms level0 reset confirm [ANSWER 16 Dec: both as two commands]: only Level 0 is made over (its sections, kept in its own saved data, and every chunk saved
     * in it); the other levels, the layers under it and Momo's records stay. Returns how many players were sent out, or -1 if this world has no Level 0.
     */
    public static int startLevel0(MinecraftServer server) {
        ServerLevel L0 = Level0Dimension.level(server);
        if (L0 == null) return -1;
        int out = 0;
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers()))
            if (p.level() == L0) {
                LevelLinks.by(p, LevelLinks.RESET);
                BackroomsDims.leave(p);
                p.sendSystemMessage(Component.literal("The walls fold away like paper, and you're standing outside again. Level 0 is being made over.").withStyle(ChatFormatting.GRAY));
                out++;
            }
        var style = BackroomsTiles.get(L0).style();                             // it's made over in the style the world has
        ground(server, L0);
        BackroomsTiles.get(L0).setStyle(style);
        Landmarks.forget(server, L0.dimension().identifier().toString());
        Ahead.clear();
        Level0Dimension.clear();
        pending = new ArrayList<>(List.of(L0));
        waited = 0;
        lastWiped = 0;
        busy = true;
        return out;
    }

    /** Once a tick: when a level's chunks have all unloaded (or after half a minute anyway), delete every chunk saved for it. */
    public static void tick(MinecraftServer server) {
        if (!busy) return;
        waited++;
        for (var it = pending.iterator(); it.hasNext(); ) {
            ServerLevel L = it.next();
            if (L.getChunkSource().getLoadedChunksCount() > 0 && waited < 600) continue;
            lastWiped += wipe(server, L);
            it.remove();
        }
        if (pending.isEmpty()) {
            busy = false;
            BackroomsMod.LOGGER.info("Backrooms reset: {} chunks deleted", lastWiped);
            for (ServerPlayer p : server.getPlayerList().getPlayers())
                if (server.getPlayerList().isOp(p.nameAndId()))
                    p.sendSystemMessage(Component.literal("The backrooms are fresh again (" + lastWiped + " chunks wiped). They'll be built anew as people come in.").withStyle(ChatFormatting.GOLD));
        }
    }

    private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    /** Deletes every chunk saved in this level's region files. */
    private static int wipe(MinecraftServer server, ServerLevel L) {
        L.getChunkSource().save(true);                                         // everything saved and written out first, so it's all in the files
        L.getChunkSource().chunkMap.synchronize(true).join();
        Path dir = DimensionType.getStorageFolder(L.dimension(), server.getWorldPath(LevelResource.ROOT)).resolve("region");
        if (!Files.isDirectory(dir)) return 0;
        int n = 0;
        var chunkMap = L.getChunkSource().chunkMap;
        try (var files = Files.list(dir)) {
            for (Path f : files.toList()) {
                Matcher m = REGION.matcher(f.getFileName().toString());
                if (!m.matches()) continue;
                int rx = Integer.parseInt(m.group(1)), rz = Integer.parseInt(m.group(2));
                byte[] header = new byte[4096];
                try (RandomAccessFile raf = new RandomAccessFile(f.toFile(), "r")) {
                    if (raf.length() < 4096) continue;
                    raf.readFully(header);
                }
                for (int i = 0; i < 1024; i++) {
                    int off = ((header[i * 4] & 0xff) << 16) | ((header[i * 4 + 1] & 0xff) << 8) | (header[i * 4 + 2] & 0xff);
                    if (off == 0) continue;
                    chunkMap.write(new ChunkPos(rx * 32 + (i & 31), rz * 32 + (i >> 5)), (CompoundTag) null);
                    n++;
                }
            }
            chunkMap.synchronize(true).join();
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Backrooms reset: couldn't read {}", dir, e);
        }
        return n;
    }

    public static void clear() {
        busy = false;
        pending = new ArrayList<>();
    }
}
