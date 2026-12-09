package net.lal.backrooms.clock;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.lattice.OosnaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Oosna loose in the overworld after coming through the Clock RDD [ANSWER 9 Dec]: he hunts players, grabs and kills mobs (the OosnaBrain does that),
 * breaks every block in his way except obsidian, crying obsidian, bedrock, reinforced deepslate and the mod's alloy blocks, and starts fires, calls
 * lightning and roars. He cannot be killed; only a sealed room of those blocks stops him. All numbers are [DEFAULT]s.
 */
public final class OosnaRaid {
    private OosnaRaid() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(OosnaRaid::tick);
    }

    /** The blocks he cannot break. */
    public static boolean protectedBlock(BlockState s) {
        if (s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN) || s.is(Blocks.BEDROCK) || s.is(Blocks.REINFORCED_DEEPSLATE)) return true;
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return id.getNamespace().equals("backrooms") && id.getPath().contains("alloy");
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 4 != 0) return;
        for (ServerLevel L : server.getAllLevels()) {
            if (L.players().isEmpty()) continue;
            for (OosnaEntity o : L.getEntitiesOfClass(OosnaEntity.class, new AABB(-30000, -64, -30000, 30000, 400, 30000), x -> x.rampage && x.isAlive())) raid(L, o);
        }
    }

    public static void raid(ServerLevel L, OosnaEntity o) {
        long t = L.getGameTime();
        // breaking what is in the way: a block either side of him, ahead, and over his head
        Vec3 f = Vec3.directionFromRotation(0, o.getYRot());
        int broken = 0;
        for (int dy = 0; dy < 4 && broken < 14; dy++)
            for (int dx = -1; dx <= 1 && broken < 14; dx++)
                for (int dz = -1; dz <= 1 && broken < 14; dz++) {
                    BlockPos p = BlockPos.containing(o.getX() + f.x * 1.2 + dx, o.getY() + dy, o.getZ() + f.z * 1.2 + dz);
                    BlockState s = L.getBlockState(p);
                    if (s.isAir() || protectedBlock(s) || s.getDestroySpeed(L, p) < 0) continue;
                    L.destroyBlock(p, false, o);
                    broken++;
                }
        if (t % 60 < 4) L.playSound(null, o.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3f, 0.5f + o.getRandom().nextFloat() * 0.2f);
        if (t % 140 < 4 && o.getRandom().nextBoolean()) {                                         // lightning near him
            LightningBolt b = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(L, EntitySpawnReason.TRIGGERED);
            if (b != null) {
                b.setPos(o.getX() + o.getRandom().nextInt(31) - 15, o.getY(), o.getZ() + o.getRandom().nextInt(31) - 15);
                L.addFreshEntity(b);
            }
        }
        if (t % 20 < 4)                                                                           // and fires where he walks
            for (int i = 0; i < 3; i++) {
                BlockPos p = BlockPos.containing(o.getX() + o.getRandom().nextInt(13) - 6, o.getY(), o.getZ() + o.getRandom().nextInt(13) - 6);
                if (L.getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(L, p, net.minecraft.core.Direction.UP)) L.setBlock(p, BaseFireBlock.getState(L, p), 11);
            }
    }
}
