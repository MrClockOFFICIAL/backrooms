package net.lal.backrooms.potholes;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.potholes.plan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Potholes [ANSWER 30 Dec: redone completely]: one endless lot under a roof, the same for everybody, worked out by {@link Lot} and written
 * by {@link LotGen}. Every way in comes out at a place of its own ({@link Lot#arrival}), always the same one, so friends can follow.
 */
public final class Potholes {
    /** Where you stand on the road. */
    public static final int FLOOR = Lot.ROAD + 1;
    static final String REBUILT = "rebuilt 1.3";
    /** Test hook: how many files the once-only clearing took away. */
    public static int cleared;

    public static ServerLevel level(MinecraftServer s) { return s.getLevel(PotholesData.DIMENSION); }
    public static Lot lot(ServerLevel any) { return LotGen.of(any.getServer().getLevel(PotholesData.DIMENSION) instanceof ServerLevel L ? L.getSeed() : any.getSeed()); }

    /** Where the {@code n}th way in lets you out, and the manhole beside it that goes back. */
    public static BlockPos spawnOf(ServerLevel any, int n) { Lot.Spot s = lot(any).arrival(n); return new BlockPos(s.x(), FLOOR, s.z()); }
    public static BlockPos exitOf(ServerLevel any, int n) { return spawnOf(any, n).east(3); }

    /** The rare manholes and the one you came by, whichever is nearest. */
    public static BlockPos wayOut(ServerLevel L, BlockPos from) {
        BlockPos best = nearest(L, "manhole", from);
        for (int i = 0, n = PotholesData.get(L).count(); i < n; i++) if (exitOf(L, i).distSqr(from) < best.distSqr(from)) best = exitOf(L, i);
        return best;
    }

    /** What {@code /backrooms locate potholes} can look for. */
    public static final List<String> THINGS = List.of("manhole", "sinkhole", "roadworks", "flooded_lot", "obelisk_field", "hollow_obelisk", "older_road", "ladder");

    public static BlockPos nearest(ServerLevel any, String thing, BlockPos from) {
        Lot lot = lot(any);
        int cell = thing.equals("manhole") || thing.equals("stair_shaft") ? 1024 : thing.equals("ladder") ? Lot.NODE : Lot.AREA;
        int ci = Math.floorDiv(from.getX(), cell), cj = Math.floorDiv(from.getZ(), cell);
        BlockPos best = null;
        for (int d = 0, stop = 24; d <= stop; d++) for (int i = ci - d; i <= ci + d; i++) for (int j = cj - d; j <= cj + d; j++) {
            if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) != d) continue;
            for (int[] q : at(lot, thing, i, j, from)) {
                BlockPos at = new BlockPos(q[0], q[1], q[2]);
                if (best == null || at.distSqr(from) < best.distSqr(from)) best = at;
                stop = Math.min(stop, d + 1);                                                 // (the next ring may still have a nearer one)
            }
        }
        return best;
    }

    private static List<int[]> at(Lot lot, String thing, int i, int j, BlockPos from) {
        int mx = i * Lot.AREA + 128, mz = j * Lot.AREA + 128;
        List<int[]> out = new java.util.ArrayList<>();
        switch (thing) {
            case "manhole", "stair_shaft" -> { for (Lot.Spot s : lot.spots(i, j)) if (s.what() == (thing.equals("manhole") ? Lot.What.MANHOLE : Lot.What.SHAFT)) out.add(new int[]{s.x(), FLOOR, s.z()}); }
            case "sinkhole" -> { Lot.Sink s = lot.sink(i, j); if (s != null) out.add(new int[]{s.x(), FLOOR, s.z()}); }
            case "roadworks" -> { Lot.Site w = lot.site(i, j); if (w != null) out.add(new int[]{w.x() + (w.turned() ? 10 : 0), FLOOR, w.z() + (w.turned() ? 0 : 10)}); }
            case "flooded_lot" -> { if (lot.kind(i, j) == Lot.Kind.FLOOD) out.add(new int[]{mx, FLOOR, mz}); }
            case "obelisk_field" -> { if (lot.kind(i, j) == Lot.Kind.FIELD) out.add(new int[]{mx, FLOOR, mz}); }
            case "older_road" -> { if ((j & 1) == 0) out.add(new int[]{mx, Lot.OLD + 1, lot.oldRoad(j / 2, mx)}); }
            case "ladder" -> { Lot.Node n = lot.node(i, j); if (n != null && n.up() == Lot.Up.LADDER) out.add(new int[]{n.x() + 1, FLOOR, n.z()}); }
            case "hollow_obelisk" -> {
                for (Lot.Obelisk o : lot.obelisks(i * Lot.AREA, j * Lot.AREA, i * Lot.AREA + 255, j * Lot.AREA + 255)) if (o.hollow()) {
                    int[] m = ObeliskRooms.doorstep(o);
                    out.add(new int[]{m[0], FLOOR, m[1]});
                }
            }
            default -> { }
        }
        return out;
    }

    // ---------------------------------------------------------------- old worlds

    /** For tests: as if this world had been made before the redo. */
    public static void pretendOld(MinecraftServer s) { PotholesData.get(s).notes().remove(REBUILT); PotholesData.get(s).setDirty(); }

    /** [ANSWER 30 Dec] An old world's Potholes are cleared once, before anyone's in them. The ways in are kept. Nothing else is touched. */
    static void rebuildOnce(MinecraftServer server) {
        LotGen.forget();
        ServerLevel L = level(server);
        if (L == null) return;
        PotholesData d = PotholesData.get(server);
        if (d.notes().contains(REBUILT)) return;
        if (L.getChunkSource().getLoadedChunksCount() > 0) {
            BackroomsMod.LOGGER.warn("The Potholes are in use: they will be rebuilt the next time this world is opened");
            return;
        }
        java.nio.file.Path root = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(PotholesData.DIMENSION, server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
        int n = 0;
        for (String sub : new String[]{"region", "entities", "poi"}) {
            java.nio.file.Path dir = root.resolve(sub);
            if (!java.nio.file.Files.isDirectory(dir)) continue;
            try (var files = java.nio.file.Files.list(dir)) {
                for (java.nio.file.Path f : files.toList()) {
                    String name = f.getFileName().toString();
                    if (!name.endsWith(".mca") && !name.endsWith(".mcc")) continue;
                    java.nio.file.Files.delete(f);
                    n++;
                }
            } catch (java.io.IOException e) {
                BackroomsMod.LOGGER.warn("Couldn't clear the old Potholes: {}", dir, e);
                return;
            }
        }
        if (n > 0) net.lal.backrooms.Landmarks.forget(server, PotholesData.DIMENSION.identifier().toString());
        d.notes().add(REBUILT);
        if (n > 0) d.notes().add("cleared");
        d.setDirty();
        cleared = n;
        if (n > 0) BackroomsMod.LOGGER.info("The Potholes were rebuilt ({} old files cleared)", n);
    }

    /** Somebody who was in there when they were cleared: put where the way they came by now comes out (each old lot was 4,096 blocks on from the last). */
    private static void joined(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel L) || L.dimension() != PotholesData.DIMENSION) return;
        PotholesData d = PotholesData.get(L);
        if (!d.notes().contains("cleared") || d.notes().contains("moved " + p.getUUID())) return;
        d.notes().add("moved " + p.getUUID());
        d.setDirty();
        BlockPos at = spawnOf(L, Math.max(0, Math.min(d.count() - 1, Math.floorDiv(p.getBlockX(), 4096))));
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0f, false);    // [links: stays in the level]
    }

    public static void init() {
        LotBlocks.init();
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.CHUNK_GENERATOR, net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "potholes"), LotGen.CODEC);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Potholes::rebuildOnce);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, x, server) -> joined(h.player));
    }

    private Potholes() {}
}
