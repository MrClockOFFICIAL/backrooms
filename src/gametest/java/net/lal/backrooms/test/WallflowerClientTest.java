package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.Wallflowers;
import net.lal.backrooms.collective.WallflowerEntity;
import net.lal.backrooms.collective.CollectiveConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The Wallflower: it hides as a block (a wall's pillar or a framed photograph), wakes when someone comes close, and its touch kills with a jumpscare.
 */
public class WallflowerClientTest implements FabricClientGameTest {
    private int shot = 970;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode survival @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            // stand somewhere in the cell
            BlockPos spot = server.computeOnServer(s -> {
                // in the wards: wide corridors, well lit, with plain walls on both sides
                var g = Collective.gen(Collective.level(s));
                for (int d = 0; d < 20; d++) for (int x = -d; x <= d; x++) for (int z = -d; z <= d; z++)
                    if (g.area(x, z) == net.lal.backrooms.collective.plan.Gen.Area.WARD) return Collective.spotNear(Collective.level(s), x * 256 + 40, z * 256 + 40);
                return null;
            });
            check(spot != null, "no floor found in the cell");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %d %d %d", spot.getX(), spot.getY(), spot.getZ()));
            ctx.waitTicks(20);
            // the real roll, as it's made in play: how often there's somewhere for it to stand at all
            for (int t = 0; t < 40 && !server.computeOnServer(s -> { for (int a = -48; a <= 48; a += 16) for (int b = -48; b <= 48; b += 16) if (!Collective.level(s).hasChunkAt(spot.offset(a, 0, b))) return false; return true; }); t++) ctx.waitTicks(10);
            int could = server.computeOnServer(s -> { int n = 0; for (int i = 0; i < 40; i++) if (Wallflowers.find(Collective.level(s), spot, 28, 48, Collective.level(s).getRandom()) != null) n++; return n; });
            System.out.println("[wallflower] somewhere to hide 28 to 48 blocks off, " + could + " times of 40, at " + spot.toShortString());
            check(could >= 20, "it can hardly ever find anywhere to hide: " + could + " times of 40");
            // the spawn roll: it comes disguised, far off
            Wallflowers.photoOdds = Wallflowers.doorOdds = 1_000_000; Wallflowers.castOdds = 0;                                   // a pillar of the wall, for the creep
            // (the real spawn roll puts it 28 to 48 blocks off, outside the built area: place one 8 to 14 blocks off by the same routine)
            WallflowerEntity w = server.computeOnServer(s -> {
                var L = Collective.level(s);
                // a hiding place the player can actually see from where they stand (not round a corner), or the test can't tell watching from not watching
                Wallflowers.Look look = null;
                for (int i = 0; i < 80 && look == null; i++) {
                    var cand = Wallflowers.find(L, spot, 6, 12, L.getRandom());
                    if (cand == null) continue;
                    var from = new net.minecraft.world.phys.Vec3(spot.getX() + 0.5, spot.getY() + 1.62, spot.getZ() + 0.5);
                    var c0 = cand.cells().get(0);
                    var to = new net.minecraft.world.phys.Vec3(c0.getX() + 0.5, c0.getY() + 1.0, c0.getZ() + 0.5);
                    var hit = L.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, L.players().get(0)));
                    if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 0.8) look = cand;
                }
                if (look == null) return null;
                WallflowerEntity e = net.lal.backrooms.collective.CollectiveEntities.WALLFLOWER.create(L, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
                BlockPos c = look.cells().get(0);
                e.snapTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0, 0);
                L.addFreshEntity(e);
                e.setDisguise(look);
                return e;
            });
            check(w != null, "no hiding place found near the player");
            check(w != null, "no Wallflower entity");
            BlockPos at = server.computeOnServer(s -> w.placed().get(0));
            check(w.isDisguised(), "it was not disguised");
            boolean pillar = !(server.computeOnServer(s -> Collective.level(s).getBlockState(at)).getBlock() instanceof net.lal.backrooms.collective.CollectiveBlocks.Photo);
            boolean there = server.computeOnServer(s -> !Collective.level(s).getBlockState(at).isAir());
            check(there, "its disguise block is not in the world");
            System.out.println("[wallflower] hiding at " + at + " as " + server.computeOnServer(s -> Collective.level(s).getBlockState(at)));
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("effect give @p resistance 99999 255 true");     // a teleport can land you inside a wall: don't suffocate
            // a photo of it as a wall, then close up
            server.runCommand("execute in backrooms:collective as @p run rotate @s facing entity @e[type=backrooms:wallflower,limit=1] eyes");   // face it from where you stand (a known clear floor)
            ctx.waitTicks(20);
            ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of("970_wallflower_hiding").withSize(1600, 900).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("screenshots")));
            if (!pillar) {
                // (the creep and the forms are for pillars only)
            } else {
                // it creeps while you look away, and freezes again when you look
                BlockPos from = at;
                float away = server.computeOnServer(s -> { var pl = s.getPlayerList().getPlayers().get(0); var d = w.position().subtract(pl.position()); return (float) (Math.toDegrees(Math.atan2(-d.x, d.z)) + 180.0); });
                server.runCommand("execute in backrooms:collective as @p run rotate @s " + away + " 0");                                    // turn your back on it (you are six blocks off, facing it)
                ctx.waitTicks(2);
                double d0 = server.computeOnServer(s -> w.distanceToSqr(s.getPlayerList().getPlayers().get(0)));
                ctx.waitTicks(60);                                                       // not long enough to reach you (it wakes within three blocks)
                System.out.println("[wallflower] away state: " + server.computeOnServer(s -> w.debug(s.getPlayerList().getPlayers().get(0)) + " yaw " + s.getPlayerList().getPlayers().get(0).getYRot() + " look " + s.getPlayerList().getPlayers().get(0).getLookAngle() + " to " + w.getBoundingBox().getCenter().subtract(s.getPlayerList().getPlayers().get(0).getEyePosition())));
                int f1 = server.computeOnServer(s -> w.form());
                double d1 = server.computeOnServer(s -> w.distanceToSqr(s.getPlayerList().getPlayers().get(0)));
                System.out.println("[wallflower] looking away: form " + f1 + ", distance^2 " + (int) d0 + " -> " + (int) d1);
                check(f1 == WallflowerEntity.CROUCH && d1 < d0, "it did not creep toward a player who looked away");
                server.runCommand("execute in backrooms:collective as @p run rotate @s facing entity @e[type=backrooms:wallflower,limit=1] eyes");
                ctx.waitTicks(30);
                System.out.println("[wallflower] state: " + server.computeOnServer(s -> w.debug(s.getPlayerList().getPlayers().get(0))));
                System.out.println("[wallflower] debug: " + server.computeOnServer(s -> {
                    var pl = s.getPlayerList().getPlayers().get(0);
                    var to = w.getBoundingBox().getCenter().subtract(pl.getEyePosition());
                    return "dot " + pl.getLookAngle().dot(to.normalize()) + " dist " + to.length() + " los " + pl.hasLineOfSight(w) + " clip " + w.level().clip(new net.minecraft.world.level.ClipContext(pl.getEyePosition(), w.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, pl)).getType() + "@" + w.level().clip(new net.minecraft.world.level.ClipContext(pl.getEyePosition(), w.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, pl)).getBlockPos() + " eye " + pl.getEyePosition() + " cell " + w.blockPosition() + " air " + w.level().getBlockState(w.blockPosition()).isAir() + "/" + w.level().getBlockState(w.blockPosition().above()).isAir() + " dim " + pl.level().dimension().identifier() + " yaw " + pl.getYRot();
                }));
                int f2 = server.computeOnServer(s -> w.form());
                System.out.println("[wallflower] looking at it: form " + f2);
                check(f2 == WallflowerEntity.HIDDEN, "it did not freeze when looked at");
                // stills of its forms
                WallflowerEntity.hold = true;
                for (int form : new int[] {WallflowerEntity.CROUCH, WallflowerEntity.AWAKE}) {
                    server.runOnServer(s -> w.testForm(form));
                    double wx = server.computeOnServer(s -> w.getX()), wy = server.computeOnServer(s -> w.getY()), wz = server.computeOnServer(s -> w.getZ());
                    String n = form == WallflowerEntity.CROUCH ? "crouched" : "awake";
                    shotAt(ctx, sp, server, wx + 2.6, wy + 0.2, wz - 2.6, new Vec3(wx, wy + 1.4, wz), "wallflower_" + n + "_front");
                    shotAt(ctx, sp, server, wx - 2.6, wy + 0.2, wz + 2.6, new Vec3(wx, wy + 1.4, wz), "wallflower_" + n + "_back");
                }
                double ux = server.computeOnServer(s -> w.getX()), uy = server.computeOnServer(s -> w.getY()), uz = server.computeOnServer(s -> w.getZ());
                server.runOnServer(s -> w.testForm(WallflowerEntity.CROUCH));
                shotAt(ctx, sp, server, ux + 2.4, uy, uz - 2.4, new Vec3(ux, uy + 1.2, uz), "wallflower_folded");
                server.runOnServer(s -> w.testForm(WallflowerEntity.AWAKE));
                for (int i = 0; i < 6; i++) {                                        // getting up
                    ctx.waitTicks(4);
                    ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_wallflower_unfold_%d", shot++, i)).withSize(960, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
                }
                for (String as : new String[] {"lh_armchair_grey", "lh_toilet"}) {      // and as the furniture, creeping
                    server.runOnServer(s -> {
                        BlockPos b = w.blockPosition();
                        w.testForm(WallflowerEntity.CROUCH);
                        w.setDisguise(new Wallflowers.Look(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "col_cast_" + as)).defaultBlockState(), java.util.List.of(b), w.wall()));
                    });
                    shotAt(ctx, sp, server, ux + 1.8, uy, uz - 1.8, new Vec3(ux, uy + .7, uz), "wallflower_as_" + as);
                    server.runOnServer(s -> w.testForm(WallflowerEntity.CROUCH));
                    ctx.waitTicks(5);
                    shotAt(ctx, sp, server, ux + 1.8, uy, uz - 1.8, new Vec3(ux, uy + .7, uz), "wallflower_as_" + as + "_creeping");
                }
                WallflowerEntity.hold = false;
                server.runOnServer(s -> { w.testForm(WallflowerEntity.CROUCH); w.refreeze(); });
                check(w.form() == WallflowerEntity.HIDDEN, "it could not freeze back into a wall");
            }
            BlockPos cur = server.computeOnServer(s -> w.blockPosition());
            // it wakes when you come close and the block goes
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %d %d %d", cur.getX(), cur.getY(), cur.getZ() + 2));
            ctx.waitTicks(10);
            System.out.println("[wallflower] wake state: " + server.computeOnServer(s -> w.debug(s.getPlayerList().getPlayers().get(0)) + " player " + s.getPlayerList().getPlayers().get(0).position() + " alive " + s.getPlayerList().getPlayers().get(0).isAlive() + " dim " + s.getPlayerList().getPlayers().get(0).level().dimension().identifier() + " entity " + w.position() + " dist2 " + w.distanceToSqr(s.getPlayerList().getPlayers().get(0))));
            check(!server.computeOnServer(s -> w.isDisguised()), "it did not wake when someone stood next to it");
            check(server.computeOnServer(s -> Collective.level(s).getBlockState(cur).isAir()), "its disguise stayed behind when it woke");
            ctx.waitTicks(10);
            shotAt(ctx, sp, server, cur.getX() + 0.5, cur.getY(), cur.getZ() + 0.5 - 2.5, new Vec3(w.getX(), w.getY() + 1.2, w.getZ()), "wallflower_awake");
            // and it kills
            server.runCommand("effect clear @p resistance");
            ctx.waitTicks(200);
            boolean dead = server.computeOnServer(s -> !s.getPlayerList().getPlayers().get(0).isAlive());
            System.out.println("[wallflower] player dead after 10 s: " + dead + ", jumpscare " + net.lal.backrooms.scare.DeathJumpscares.lastSent
                    + ", message " + server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getCombatTracker().getDeathMessage().getString()));
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void shotAt(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, double x, double y, double z, Vec3 at, String name) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
