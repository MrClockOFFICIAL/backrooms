package net.lal.backrooms.momo.phone;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/** Her messages make a noise in the world, at the player: anyone near hears it, and so does she. Or not, with the phone on silent (sneak and use it). */
final class PhoneBuzz {
    private PhoneBuzz() {}

    /** Test hooks: noises made, and how many Momos heard the last one. */
    static int made, heard;

    static boolean isPhone(ItemStack s) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("mobilenetworks:mobile_phone");
    }

    static boolean silent(ServerPlayer p) {
        PhoneState.Player me = PhoneState.get(p.level().getServer()).players.get(p.getUUID().toString());
        return me != null && me.silent;
    }

    static void init() {
        // sneaking with the phone in hand and using it: silent on or off (the phone itself has no such setting)
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!player.isSecondaryUseActive() || !isPhone(player.getItemInHand(hand)) || !MomoConfig.get().phone.enabled) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) {
                if (!PhoneSupport.active()) return InteractionResult.PASS;
                toggle(p);
            }
            return InteractionResult.SUCCESS;
        });
    }

    static boolean toggle(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        PhoneState st = PhoneState.get(s);
        PhoneState.Player me = st.of(p.getUUID());
        me.silent = !me.silent;
        me.silentSince = me.silent ? s.overworld().getGameTime() : 0;
        st.save();
        PhoneFx.send(p, "silent", me.silent ? 1 : 0);
        p.sendOverlayMessage(Component.literal(me.silent ? "Phone on silent" : "Phone sound on").withStyle(ChatFormatting.GRAY));
        return me.silent;
    }

    /** One of her messages (or calls) has just arrived on this player's phone. */
    static void arrived(ServerPlayer p, boolean call) {
        MomoConfig.Phone c = MomoConfig.get().phone;
        if (!c.buzz) return;
        if (silent(p)) {
            if (isPhone(p.getItemInHand(InteractionHand.MAIN_HAND)) || isPhone(p.getItemInHand(InteractionHand.OFF_HAND))) PhoneFx.send(p, "vibrate", call ? 40 : 14);
            return;
        }
        ServerLevel L = (ServerLevel) p.level();
        made++;
        L.playSound(null, p.getX(), p.getY() + 0.9, p.getZ(), call ? PhoneSounds.RING : PhoneSounds.BUZZ, SoundSource.PLAYERS, (float) (c.buzzVolume * (call ? 1.5 : 1)), 1);
        heard = noise(p, c.buzzHearing * (call ? 1.25 : 1) * (L.dimension() == net.lal.backrooms.pools.Poolrooms.KEY ? 1.5 : 1));      // the poolrooms carry it
    }

    /** She hears it from this far: she knows where it came from, and any hiding place she was walking to is dropped for it. */
    static int noise(ServerPlayer p, double range) {
        int n = 0;
        long now = p.level().getGameTime();
        for (MomoEntity m : p.level().getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(range), e -> e.isAlive() && e.distanceTo(p) <= range)) {
            m.memory.rememberPlayer(p.position(), now);
            if (m.targetPlayer() == p) {
                m.lurkTarget = null;
                m.lostSightTicks = 0;
                if (m.tactic == net.lal.backrooms.momo.mind.Tactic.INVESTIGATE) m.tacticPos = p.position();
            }
            n++;
        }
        return n;
    }
}
