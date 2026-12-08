package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaVariant;
import net.lal.backrooms.client.DeathJumpscareClient;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.level94.Level94Entities;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.scare.DeathJumpscares;
import net.lal.backrooms.scare.JumpscarePayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * The death jumpscares: killed by Momo, each kind of Bacteria, an Animation, the Fisher Mill
 * Lifeform or the blob, the killer lunges up into your face on your screen, screaming, over the
 * death screen; then it cuts to black. Momolings don't do it. Photos of each at the moment it fills
 * the screen, and a short run of frames of each for a GIF.
 */
public class JumpscareClientTest implements FabricClientGameTest {
    private static final int W = 1280, H = 720;

    record Killer(String name, EntityType<? extends Entity> type, int variant) {}

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doImmediateRespawn false");
            server.runCommand("tp @p 0.5 -60 0.5 0 0");

            List<Killer> killers = new ArrayList<>();
            killers.add(new Killer("momo", MomoEntities.MOMO, 0));
            for (BacteriaVariant v : BacteriaVariant.values()) killers.add(new Killer("bacteria_" + v.id, BacteriaEntities.BACTERIA, v.ordinal()));
            killers.add(new Killer("animation", Level94Entities.ANIMATION, 0));
            killers.add(new Killer("fisher_mill_lifeform", MomoEntities.SLIME_WALKER, 0));
            killers.add(new Killer("blob", MomoEntities.SLIME_BLOB, 0));

            for (Killer k : killers) {
                server.runCommand("gamemode survival @a");
                server.runCommand("effect clear @a");
                DeathJumpscares.lastSent = null;
                Entity killer = server.computeOnServer(s -> {
                    Entity e = k.type().create(lvl(s), EntitySpawnReason.COMMAND);
                    if (e instanceof BacteriaEntity b) b.setVariant(BacteriaVariant.values()[k.variant()]);
                    if (e instanceof AnimationEntity a) a.setVariant(k.variant());
                    if (e instanceof Mob m) m.setNoAi(true);
                    e.snapTo(0.5, -60, 4.5, 180, 0);
                    lvl(s).addFreshEntity(e);
                    return e;
                });
                ctx.waitTicks(2);
                server.runOnServer(s -> player(s).hurtServer(lvl(s), lvl(s).damageSources().mobAttack((net.minecraft.world.entity.LivingEntity) killer), 1000f));
                ctx.waitTicks(3);
                JumpscarePayload sent = DeathJumpscares.lastSent;
                check(sent != null && sent.entity().endsWith(":" + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(k.type()).getPath()),
                        k.name() + ": no jumpscare sent (" + sent + ")");
                check(ctx.computeOnClient(mc -> DeathJumpscareClient.active()), k.name() + ": the jumpscare isn't playing");
                // frames: the lunge and the hold, frozen at set moments so the pictures are steady
                long[] at = new long[30];
                for (int f = 0; f < at.length; f++) at[f] = 30 + f * (k.type() == MomoEntities.SLIME_WALKER ? 170 : 75);            // the whole thing, lunge to the cut to black
                for (int f = 0; f < at.length; f++) {
                    long ms = at[f];
                    ctx.runOnClient(mc -> DeathJumpscareClient.frozenAt = ms);
                    ctx.waitTicks(1);
                    ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "%s_%02d", k.name(), f)).disableCounterPrefix()
                            .withDestinationDir(Path.of("screenshots/jumpscare")));
                }
                ctx.runOnClient(mc -> DeathJumpscareClient.frozenAt = 600);
                ctx.waitTicks(1);
                ctx.takeScreenshot(TestScreenshotOptions.of("jumpscare_" + k.name()).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
                ctx.runOnClient(mc -> DeathJumpscareClient.frozenAt = -1);
                System.out.println("[scare-test] killed by " + k.name() + ": jumpscare " + sent.entity() + " (variant " + sent.variant() + ")");
                // back up again
                server.runOnServer(s -> killer.discard());
                ctx.waitTicks(40);
                ctx.runOnClient(mc -> { if (mc.player != null && mc.player.isDeadOrDying()) mc.player.respawn(); });
                ctx.waitTicks(30);
                ctx.runOnClient(mc -> mc.gui.setScreen(null));
                server.runCommand("tp @p 0.5 -60 0.5 0 0");
                ctx.waitTicks(10);
            }
            // a momoling doesn't do it
            DeathJumpscares.lastSent = null;
            Entity ling = server.computeOnServer(s -> {
                Entity e = MomoEntities.MOMOLING.create(lvl(s), EntitySpawnReason.COMMAND);
                e.snapTo(0.5, -60, 3.5, 180, 0);
                lvl(s).addFreshEntity(e);
                return e;
            });
            server.runCommand("gamemode survival @a");
            server.runOnServer(s -> player(s).hurtServer(lvl(s), lvl(s).damageSources().mobAttack((net.minecraft.world.entity.LivingEntity) ling), 1000f));
            ctx.waitTicks(3);
            check(DeathJumpscares.lastSent == null, "a momoling jumpscared");
            System.out.println("[scare-test] killed by a momoling: no jumpscare (as it should be)");
        }
    }

    private static ServerLevel lvl(MinecraftServer s) {
        return s.overworld();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
