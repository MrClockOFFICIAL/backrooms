package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.cassette.Broadcasts;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.cassette.IntercomInput;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.momo.mind.PhonkRage;
import net.lal.backrooms.momo.mind.Tactic;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Phonk on the PA with her in the room: she likes them less, walks straight at the panel and breaks it. Any other tape leaves her as she was. */
public class MomoPhonkClientTest implements FabricClientGameTest {
    private static final BlockPos O = new BlockPos(2000, 70, 2000), PANEL = O.offset(0, 1, 6);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("execute in backrooms:level0 run tp @p 2003.5 71 2011.5 90 0");
            ctx.waitTicks(40);
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                for (int x = -1; x <= 22; x++) for (int z = -1; z <= 13; z++) for (int y = 0; y <= 5; y++) {
                    boolean wall = x == -1 || x == 22 || z == -1 || z == 13;
                    Block b = y == 0 ? BackroomsMod.LEVEL0_CARPET : y == 5 ? BackroomsMod.LEVEL0_CEILING_TILE : wall ? BackroomsMod.WALLPAPER_DOTS : Blocks.AIR;
                    L.setBlock(O.offset(x, y, z), b.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            });
            server.runCommand("execute in backrooms:level0 run tp @p 2003.5 71 2011.5 90 0");
            ctx.waitTicks(10);
            server.runOnServer(s -> play(s, "Slow Piano"));
            ctx.waitTicks(45);
            server.runOnServer(s -> {
                check((her(s) == null || her(s).tactic != Tactic.SILENCE_IT) && PhonkRage.broken == 0, "she went for a piano tape: " + (her(s) == null ? "gone" : her(s).tactic));
                Broadcasts.stopPanel(PANEL);
                if (her(s) != null) her(s).discard();
            });
            double was = server.computeOnServer(MomoPhonkClientTest::affection);
            server.runOnServer(s -> play(s, "MIDNIGHT PHONK vol 3"));
            int t = 0;
            while (t < 400 && server.computeOnServer(s -> PhonkRage.broken) == 0) {
                int at = t;
                if (t % 20 == 0) server.runOnServer(s -> System.out.println("[phonk] " + at + ": " + (her(s) == null ? "gone" : her(s).brainState() + " " + her(s).tactic + " at " + her(s).position().subtract(O.getX(), O.getY(), O.getZ()) + " " + her(s).outcome + " " + her(s).getNavigation().isDone() + " target " + her(s).targetPlayer() + " hears " + Broadcasts.near(player(s), 24) + " of " + Broadcasts.playing())));
                ctx.waitTicks(10);
                t += 10;
                if (server.computeOnServer(s -> her(s) == null)) break;
            }
            int took = t;
            server.runOnServer(s -> {
                check(PhonkRage.broken == 1, "she never got to it; doing " + (her(s) == null ? "nothing, gone" : her(s).tactic + " at " + her(s).blockPosition()));
                check(!Broadcasts.panelPlaying(PANEL), "it is still playing");
                check(!s.getLevel(BackroomsDims.LEVEL0).getBlockState(PANEL).is(IntercomInput.PANEL), "the panel isn't broken");
                check(affection(s) < was, "phonk cost nothing: " + was + " -> " + affection(s));
                System.out.println("[phonk] broken after " + took + " ticks, affection " + was + " -> " + affection(s));
            });
        }
    }

    private static void play(MinecraftServer s, String title) {
        ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
        L.setBlock(PANEL, IntercomInput.PANEL.defaultBlockState().setValue(IntercomInput.Panel.FACING, Direction.EAST), Block.UPDATE_ALL);
        MomoEntity m = MomoEntities.MOMO.create(L, EntitySpawnReason.COMMAND);
        m.snapTo(O.getX() + 20.5, O.getY() + 1, O.getZ() + 1.5, 90, 0);
        L.addFreshEntity(m);
        m.begin(player(s), MomoState.OBSERVING);
        Broadcasts.startPanel(s, PANEL, new Cassettes.Tape(Cassettes.Tape.newId(), "song", "backrooms", "test", title, "", "", "ogg", 0, 200, 0));
    }

    private static MomoEntity her(MinecraftServer s) {
        var all = s.getLevel(BackroomsDims.LEVEL0).getEntities(MomoEntities.MOMO, e -> e.isAlive());
        return all.isEmpty() ? null : all.getFirst();
    }

    private static double affection(MinecraftServer s) {
        return Bonds.get(s).score(player(s).getUUID(), Bonds.Score.AFFECTION, s.overworld().getGameTime());
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
