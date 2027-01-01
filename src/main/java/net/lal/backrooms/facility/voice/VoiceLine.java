package net.lal.backrooms.facility.voice;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.lal.backrooms.facility.TalkEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** With Simple Voice Chat installed, a voice near an open intercom comes out of the others on its line. Only that mod ever loads this class. */
public final class VoiceLine implements VoicechatPlugin {
    @Override public String getPluginId() { return "backrooms_intercoms"; }
    @Override public void registerEvents(EventRegistration r) { r.registerEvent(MicrophonePacketEvent.class, VoiceLine::spoke); }

    private static void spoke(MicrophonePacketEvent e) {
        VoicechatConnection from = e.getSenderConnection();
        if (from == null || !(from.getPlayer().getPlayer() instanceof ServerPlayer by)) return;
        VoicechatServerApi api = e.getVoicechat();
        Set<UUID> told = new HashSet<>();
        for (TalkEntity t : TalkEntity.outOf(by.level(), by.getEyePosition())) {
            Vec3 at = Vec3.atCenterOf(t.getBlockPos());
            var packet = e.getPacket().locationalSoundPacketBuilder().position(api.createPosition(at.x, at.y, at.z)).distance((float) TalkEntity.HEARD).build();
            for (ServerPlayer p : ((ServerLevel) t.getLevel()).players()) {
                if (p == by || !p.position().closerThan(at, TalkEntity.HEARD) || !told.add(p.getUUID())) continue;
                VoicechatConnection to = api.getConnectionOf(p.getUUID());
                if (to != null) api.sendLocationalSoundPacketTo(to, packet);
            }
        }
    }
}
