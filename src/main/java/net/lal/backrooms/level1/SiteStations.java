package net.lal.backrooms.level1;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Where the work goes on, in every cell of the Ouroboros Sector: each floor has its hammering posts, its drill, its saw, its torch, a
 * compressor and generator, a yard where things get dropped, and a ventilation hum, each at a fixed spot (worked out from the world's
 * seed and the cell, so it's the same on every visit and for every player). The server only says where they are; the client works out what
 * each is doing from the game's clock, so the site carries on the same whether or not anybody's near.
 */
public final class SiteStations {
    /** Stations are sent for every Ouroboros cell this many cells from the player. */
    private static final int REACH = 1;
    private static final Map<UUID, List<SiteStation>> sent = new HashMap<>();

    /** How likely a floor is to have a post of this type (the work posts are on about half of them; a floor always has its hum). */
    private static double presence(int type) {
        return switch (type) {
            case SiteKinds.ST_PLANT -> 0.7;
            case SiteKinds.ST_YARD -> 0.8;
            default -> 0.55;
        };
    }

    /** The stations of one cell on one floor. */
    public static List<SiteStation> cell(ServerLevel L, Level1Builder b, int i, int j, int f) {
        List<SiteStation> out = new ArrayList<>();
        int y = Level1Builder.floorY(f), x0 = i * Level1Builder.CELL, z0 = j * Level1Builder.CELL;
        for (int s = 0; s < SiteKinds.ST_COUNT; s++) {
            int salt = f * 16 + s;
            // (not every floor has every post, but every cell has each of them on at least one floor, so no sector is missing a whole kind of work)
            boolean sure = f == Math.min(Level1Builder.FLOORS - 1, (int) (b.unit(i, j * 31 + s, 724) * Level1Builder.FLOORS));
            if (s != SiteKinds.ST_HUM && !sure && b.unit(i, j * 31 + salt, 720) > presence(s)) continue;
            for (int t = 0; t < 24; t++) {
                int x = x0 + 3 + (int) (b.unit(i * 7 + t, j * 31 + salt, 721) * (Level1Builder.CELL - 6)), z = z0 + 3 + (int) (b.unit(i * 11 + t, j * 31 + salt, 722) * (Level1Builder.CELL - 6));
                BlockPos at = new BlockPos(x, y, z);
                if (!L.isLoaded(at)) break;                                                           // it'll come once it's there
                if (L.getBlockState(at).isAir() && L.getBlockState(at.above()).isAir() && !L.getBlockState(at.below()).isAir()) {
                    out.add(new SiteStation((int) (b.hash(i * 3 + f, j * 5 + s, 723) & 0x7fffffff), s, x, y, z));
                    break;
                }
            }
        }
        return out;
    }

    /** All the stations round a spot: the built cells of the Ouroboros Sector within reach. */
    public static List<SiteStation> around(ServerLevel L, double px, double pz) {
        Level1Builder b = Level1.builder(L);
        int ci = Level1Builder.cellOf(px), cj = Level1Builder.cellOf(pz);
        List<SiteStation> out = new ArrayList<>();
        Level1.Data d = Level1.Data.get(L);
        for (int i = ci - REACH; i <= ci + REACH; i++)
            for (int j = cj - REACH; j <= cj + REACH; j++) {
                if (!b.ouroboros(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24) || !d.hasCell(i, j)) continue;
                for (int f = 0; f < Level1Builder.FLOORS; f++) out.addAll(cell(L, b, i, j, f));
            }
        return out;
    }

    /** Every few seconds: each player whose list has changed (or who hasn't had one) is sent it. */
    public static void sync(ServerLevel L) {
        sent.keySet().removeIf(id -> L.getPlayerByUUID(id) == null);
        for (ServerPlayer p : L.players()) {
            List<SiteStation> now = around(L, p.getX(), p.getZ());
            if (now.equals(sent.get(p.getUUID()))) continue;
            sent.put(p.getUUID(), now);
            ServerPlayNetworking.send(p, new SiteStationsPayload(now));
        }
    }

    public static void forget(UUID id) {
        sent.remove(id);
    }

    private SiteStations() {}
}
