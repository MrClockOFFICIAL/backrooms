package net.lal.backrooms;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.potholes.PotholesData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The backrooms' dimensions. Level 0 and the poolrooms under it share one ({@link #LEVEL0}); the
 * Fisher Mill has its own ({@link #FISHER_MILL}), reached by crawl holes knocked through Level 0's walls;
 * the Potholes have theirs ({@link PotholesData#DIMENSION}), reached through Potholes Generators
 * and the sewer grates in the mills' flooded basements.
 *
 * <p>Each player remembers where they were when they first stepped into the backrooms from the
 * outside world (their <i>return point</i>), so {@code /backrooms exit} can take them home.
 */
public final class BackroomsDims {
    public static final ResourceKey<Level> LEVEL0 = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level0"));
    public static final ResourceKey<Level> FISHER_MILL = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "fisher_mill"));

    /** "dimension|x|y|z": where the player came into the backrooms from. */
    public static final AttachmentType<String> RETURN_POINT = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "return_point"), b -> b.persistent(Codec.STRING));

    private BackroomsDims() {}

    public static void init() {}

    public static boolean isBackrooms(ResourceKey<Level> dim) {
        return dim == LEVEL0 || dim == FISHER_MILL || dim == PotholesData.DIMENSION || dim == net.lal.backrooms.level94.Level94.KEY
                || dim == net.lal.backrooms.level1.Level1.KEY
                || dim == net.lal.backrooms.pools.Poolrooms.KEY
                || dim == net.lal.backrooms.collective.Collective.KEY
                || dim == net.lal.backrooms.dreamworld.Dreamworld.KEY
                || dim == net.lal.backrooms.lattice.Lattice.KEY
                || dim == net.lal.backrooms.home.Home.KEY
                || dim == net.lal.backrooms.fun.Fun.KEY
                || dim == net.lal.backrooms.longstair.LongStair.KEY
                || dim == net.lal.backrooms.pipes.PipeDreams.KEY
                || dim == net.lal.backrooms.clock.ClockDimension.KEY;
    }

    /** Every level there is, by its id: each dimension's name, and the two that are inside Level 0's. A new level goes here, and the achievements for all of them follow. */
    public static final java.util.Set<String> LEVELS = new java.util.LinkedHashSet<>(java.util.List.of("level0", "offices", "studio", "level1", "poolrooms", "pipe_dreams", "fisher_mill", "potholes",
            "level94", "dreamworld", "liminal_home", "level_fun", "level_64bit", "collective", "lattice", "clock"));
    /** The secret ones [ANSWER 30 Dec]. */
    public static final java.util.Set<String> SECRET = new java.util.LinkedHashSet<>(java.util.List.of("collective", "lattice", "clock"));

    /** A dimension's id, without the mod's own. */
    public static String id(ResourceKey<Level> dim) { return dim.identifier().getPath(); }

    public static boolean isBackrooms(Level level) {
        return isBackrooms(level.dimension());
    }

    /** The backrooms dimension's level, or null if this world doesn't have it (an old world, a test without the datapack). */
    public static ServerLevel level(MinecraftServer server, ResourceKey<Level> dim) {
        return server.getLevel(dim);
    }

    /** What to call a dimension, for messages. */
    public static String name(ResourceKey<Level> dim) {
        if (dim == LEVEL0) return "Level 0";
        if (dim == FISHER_MILL) return "the Fisher Mill";
        if (dim == PotholesData.DIMENSION) return "the Potholes";
        if (dim == net.lal.backrooms.level94.Level94.KEY) return "Motion";
        if (dim == net.lal.backrooms.level1.Level1.KEY) return "the Parking Lot";
        if (dim == net.lal.backrooms.pools.Poolrooms.KEY) return "the Poolrooms";
        if (dim == net.lal.backrooms.collective.Collective.KEY) return "The Collective";
        if (dim == net.lal.backrooms.dreamworld.Dreamworld.KEY) return "the Dreamworld";
        if (dim == net.lal.backrooms.lattice.Lattice.KEY) return "the Lattice";
        if (dim == net.lal.backrooms.clock.ClockDimension.KEY) return "the Clock Dimension";
        if (dim == net.lal.backrooms.home.Home.KEY) return "Liminal Home";
        if (dim == net.lal.backrooms.fun.Fun.KEY) return net.lal.backrooms.fun.Fun.NAME;
        if (dim == net.lal.backrooms.longstair.LongStair.KEY) return net.lal.backrooms.longstair.LongStair.NAME;
        if (dim == net.lal.backrooms.pipes.PipeDreams.KEY) return net.lal.backrooms.pipes.PipeDreams.NAME;
        if (dim == Level.OVERWORLD) return "the Overworld";
        if (dim == Level.NETHER) return "the Nether";
        if (dim == Level.END) return "the End";
        return dim.identifier().toString();
    }

    /** Remember where this player is, if they're stepping in from outside the backrooms (and haven't a return point already set from this trip). */
    public static void noteEntry(Player player) {
        if (isBackrooms(player.level())) return;
        BlockPos p = player.blockPosition();
        player.setAttached(RETURN_POINT, player.level().dimension().identifier() + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ());
    }

    /** Takes a player out of the backrooms, to where they came in from (or the world's spawn). Returns where they went. */
    public static String leave(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        String rp = player.getAttached(RETURN_POINT);
        ServerLevel to = server.overworld();
        BlockPos at = null;
        if (rp != null) {
            String[] p = rp.split("\\|");
            ServerLevel l = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(p[0])));
            if (l != null) {
                to = l;
                at = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
            }
        }
        if (at == null) at = to.getRespawnData().pos();
        player.teleportTo(to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), player.getYRot(), 0, false);    // [links: the caller says]
        player.removeAttached(RETURN_POINT);
        return name(to.dimension());
    }

    /** Teleports a player somewhere in a (possibly other) level, noting where they came from if this is their way in. */
    public static void send(Player player, ServerLevel to, double x, double y, double z, float yaw) {
        if (player.level().dimension() == net.lal.backrooms.lattice.Lattice.KEY && to.dimension() != net.lal.backrooms.lattice.Lattice.KEY
                && net.lal.backrooms.lattice.Lattice.trapped(player)) return;           // no way out for anyone but creative players and operators
        if (BackroomsReset.busy && isBackrooms(to)) {                       // closed while it's being made over
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The way in won't open. The backrooms are being made over; try again in a moment."));
            return;
        }
        if (isBackrooms(to)) noteEntry(player);
        player.teleportTo(to, x, y, z, java.util.Set.of(), yaw, 0, false);    // [links: the caller says]
    }
}
