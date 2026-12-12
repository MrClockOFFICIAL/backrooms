package net.lal.backrooms.lattice;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Oosna: the one thing in the Lattice that lives. His entity type, his sounds, and the thread of wind that leads to his den: every two
 * seconds a player in the Lattice is told how far the den is and which way, and the client bends the hollow wind to match
 * (see OosnaClient).
 */
public final class Oosna {
    private Oosna() {}

    public static final EntityType<OosnaEntity> TYPE;
    public static final SoundEvent BREATH = sound("entity.backrooms.oosna.breath"), HUM = sound("entity.backrooms.oosna.hum"),
            NOTICE = sound("entity.backrooms.oosna.notice"), FLINCH = sound("entity.backrooms.oosna.flinch"),
            BARS = sound("entity.backrooms.oosna.bars"), TWITCH = sound("entity.backrooms.oosna.twitch"),
            PANT = sound("entity.backrooms.oosna.pant"), GROWL = sound("entity.backrooms.oosna.growl"), STRAIN = sound("entity.backrooms.oosna.strain"),
            LASH = sound("entity.backrooms.oosna.lash"), GRAB = sound("entity.backrooms.oosna.grab"), RELEASE = sound("entity.backrooms.oosna.release"),
            SLITHER = sound("entity.backrooms.oosna.slither"), CRAWL = sound("entity.backrooms.oosna.crawl");

    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "oosna"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(OosnaEntity::new, MobCategory.MISC).sized(0.6f, 3.0f).eyeHeight(2.7f).clientTrackingRange(12).build(key));
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    /** Which way, and how far (blocks), to the den. */
    public record Scent(int distance, float dx, float dz) implements CustomPacketPayload {
        public static final Type<Scent> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "oosna_scent"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Scent> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Scent::distance, ByteBufCodecs.FLOAT, Scent::dx, ByteBufCodecs.FLOAT, Scent::dz, Scent::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(TYPE, OosnaEntity.createAttributes());
        PayloadTypeRegistry.clientboundPlay().register(Scent.TYPE, Scent.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel L = Lattice.level(server);
            if (L == null || L.players().isEmpty() || L.getGameTime() % 40 != 0) return;
            double[] den = OosnaDen.centre(L.getSeed());
            for (ServerPlayer p : L.players()) {
                double dx = den[0] - p.getX(), dz = den[1] - p.getZ(), d = Math.sqrt(dx * dx + dz * dz);
                ServerPlayNetworking.send(p, new Scent((int) d, d < 1e-3 ? 0 : (float) (dx / d), d < 1e-3 ? 0 : (float) (dz / d)));
            }
        });
    }
}
