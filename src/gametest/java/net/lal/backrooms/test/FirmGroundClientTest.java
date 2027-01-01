package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.Arrival;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.LevelLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Somebody sent to ground that's only just been made stands on it: their own game has to know of it before they start falling. */
public class FirmGroundClientTest implements FabricClientGameTest {
    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    @Override
    public void runTest(ClientGameTestContext c) {
        StringBuilder bad = new StringBuilder();
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> mc.options.renderDistance().set(5));
            String[] words = {"level0", "basement", "water_damage", "studio", "offices"};
            int[] ys = {1, -399, -599, -199, 352};
            int n = 0;
            for (GameType g : new GameType[]{GameType.CREATIVE, GameType.SURVIVAL}) for (int k = 0; k < 4; k++) for (int i = 0; i < words.length; i++) {
                int x = 40 + 400 * n, z = 40, y = ys[i], f = i;
                n += i == words.length - 1 ? 1 : 0;                                                            // (one under another, as somebody going down through them would)
                boolean[] sent = {false};
                w.getServer().runOnServer(s -> {
                    me(s).setGameMode(g);
                    me(s).getAbilities().flying = false;
                    me(s).getAbilities().invulnerable = g == GameType.CREATIVE;
                    me(s).onUpdateAbilities();
                    Arrival.send(me(s), s.getLevel(BackroomsDims.LEVEL0), words[f], new BlockPos(x, y, z), false, LevelLinks.COMMAND, q -> sent[0] = q);
                });
                for (int t = 0; t < 1200 && !sent[0]; t++) c.waitTick();
                double y0 = w.getServer().computeOnServer(s -> me(s).getY()), low = y0;
                StringBuilder how = new StringBuilder();
                for (int t = 0; t < 50; t++) {
                    double sy = w.getServer().computeOnServer(s -> me(s).getY()), cy = c.computeOnClient(mc -> mc.player.getY());
                    String under = c.computeOnClient(mc -> mc.level.getBlockState(BlockPos.containing(mc.player.getX(), y0 - .5, mc.player.getZ())).getBlock().getDescriptionId().substring(6)),
                            real = w.getServer().computeOnServer(s -> me(s).level().getBlockState(BlockPos.containing(me(s).getX(), y0 - .5, me(s).getZ())).getBlock().getDescriptionId().substring(6));
                    if (t < 8 || t % 10 == 0) how.append(String.format(" %d:%.2f/%.2f %s/%s", t, sy, cy, real, under));
                    low = Math.min(low, Math.min(sy, cy));
                    c.waitTick();
                }
                double end = w.getServer().computeOnServer(s -> me(s).getY());
                System.out.println("[firm] " + g + " " + words[i] + " at " + x + ": sent " + sent[0] + " to " + y0 + ", lowest " + low + ", then " + end + (low < y0 - .2 ? how : ""));
                if (!sent[0] || end < y0 - 3) bad.append(g).append(' ').append(words[i]).append(" at ").append(x).append(": from ").append(y0).append(" to ").append(end).append("; ");
                w.getServer().runOnServer(s -> me(s).setHealth(me(s).getMaxHealth()));
            }
        }
        if (!bad.isEmpty()) throw new AssertionError(bad.toString());
    }
}
