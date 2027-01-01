package net.lal.backrooms.lattice;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

/**
 * The black block: a pure-black cube with a thin pale line along every edge, hanging a block above the ground in the Dreamworld. Only
 * someone who has walked the whole route to it can see it at all (the server simply never tells anyone else it exists); it hums
 * faintly within about ten blocks, the light round it seems to dim, and the hum stops as you reach it. Touch it and you are in the Lattice.
 */
public class LatticeCoreEntity extends Mob {
    public LatticeCoreEntity(EntityType<? extends LatticeCoreEntity> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPersistenceRequired();
        setSilent(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return LatticeRoute.qualified(player);
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof net.minecraft.server.level.ServerLevel L)) return;
        for (ServerPlayer p : new java.util.ArrayList<>(L.players())) {
            if (p.isSpectator() || !LatticeRoute.qualified(p)) continue;
            double d = p.distanceTo(this);
            if (d < 1.4) {
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(net.lal.backrooms.LevelSounds.LATTICE_HUM.location(), SoundSource.AMBIENT));
                p.removeEffect(MobEffects.DARKNESS);
                p.sendOverlayMessage(Component.literal(""));
                net.lal.backrooms.LevelLinks.by(p, Lattice.BLOCK);
                Lattice.enter(p);
            } else if (d < 10) {
                if (tickCount % 120 == 0) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(net.lal.backrooms.LevelSounds.LATTICE_HUM), SoundSource.AMBIENT, p.getX(), p.getY(), p.getZ(), 0.7f, 1f, p.getRandom().nextLong()));
                if (d < 6) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false));        // the light round it seems to thin
            }
        }
    }
}
