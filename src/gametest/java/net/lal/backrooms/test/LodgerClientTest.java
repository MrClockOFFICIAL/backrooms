package net.lal.backrooms.test;

import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.Locale;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.lodger.Lodger;
import net.lal.backrooms.lodger.LodgerConfig;
import net.lal.backrooms.lodger.LodgerEntity;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Lodger: photographs of every pose, hands and feet on the ceiling in every pose, and the rules that let a player avoid it (lit panels,
 * cover, a ceiling too high, ceilings without tiles, the dodge, the stare), the flashlight, and its sounds and subtitles.
 */
public class LodgerClientTest implements FabricClientGameTest {
    private int shot = 1500;
    private static final int W = 3200, H = 1800;                       // twice 1600 x 900: deviceScaleFactor 2

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        LodgerConfig cfg = LodgerConfig.get();
        soundsAndSubtitles();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("difficulty normal");
            server.runCommand("time set 6000");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            BlockPos spot = server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                var p = s.getPlayerList().getPlayers().get(0);
                BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 3);
                // (a spot with open floor beside it to dodge to: Level 0's layouts vary, and the dodge needs somewhere to step)
                for (int t = 0; t < 200 && !roomy(L0, s, at); t++) at = Level0Dimension.randomSpot(L0, p.getRandom(), 3);
                net.lal.backrooms.BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
                return at;
            });
            ctx.waitTicks(80);
            System.out.println("[lodger] standing at " + spot);
            cfg.lingerSeconds = 99999;
            cfg.stareLimitSeconds = 0;                              // no freezing while we photograph it
            cfg.warnSeconds = 1.5;

            // ---------------------------------------------------------------- the model, every pose: hands and feet on the ceiling
            LodgerEntity e = place(ctx, server, spot, 7);
            ctx.waitTicks(20);
            contactChecks(ctx, server, e);

            // ---------------------------------------------------------------- photographs
            ctx.waitTicks(10);
            fly(server, e, 3.6, -0.0, 0);                          // from the side, level with it
            snap(ctx, "lodger_side");
            below(server, e, 3.5);
            snap(ctx, "lodger_below");
            head(server, e);
            snap(ctx, "lodger_head_closeup");
            // crawling: it comes towards a player who is far off
            server.runOnServer(x -> e.discard());
            LodgerEntity e2 = place(ctx, server, spot, 12.5);
            double keepFollow = cfg.followDistance; cfg.followDistance = 2;
            float top = 0;
            boolean shot1 = false;
            for (int i = 0; i < 40; i++) {
                tpLook(server, e2);
                ctx.waitTicks(2);
                top = Math.max(top, e2.speedNow);
                if (!shot1 && i > 4 && e2.speedNow > 0.04f) { snap(ctx, "lodger_crawling"); shot1 = true; }
            }
            cfg.followDistance = keepFollow;
            System.out.printf(Locale.ROOT, "[lodger] top crawl speed %.3f blocks/tick, photographed %s%n", top, shot1);
            check(shot1 && top > 0.04f, "the Lodger isn't crawling towards a distant player");

            // the warning: directly over the player, jaw open (a long warning so we can photograph it)
            cfg.warnSeconds = 60;
            tp(server, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, null);
            ctx.waitTicks(5);
            server.runOnServer(s -> { double c = ceil(s, spot); e2.setState(LodgerEntity.CREEP); e2.setPos(spot.getX() + 0.5, c - e2.getBbHeight(), spot.getZ() + 0.5); });
            ctx.waitTicks(40);
            if (e2.state() != LodgerEntity.WARN) server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                StringBuilder b = new StringBuilder("[lodger] no warning: it is at " + e2.position() + ", the player at " + p.position() + ", ceiling " + ceil(s, spot) + "; over the spot:");
                for (int y = 0; y < 8; y++) b.append(' ').append(p.level().getBlockState(spot.above(y)).getBlock().getName().getString());
                System.out.println(b);
            });
            check(e2.state() == LodgerEntity.WARN, "the Lodger didn't give its warning over a player standing under it, state " + e2.state());
            below(server, e2, 0.5);
            snap(ctx, "lodger_warning_from_below");
            fly(server, e2, 3.2, 0, 0);
            snap(ctx, "lodger_warning_side");
            server.runOnServer(s -> e2.discard());

            // the dodge: it drops, and misses a player who steps two blocks aside
            cfg.warnSeconds = 1.5;
            LodgerEntity d = place(ctx, server, spot, 7);
            tp(server, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, null);
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p resistance 99999 4 true");
            ctx.waitTicks(5);
            server.runOnServer(s -> { double c = ceil(s, spot); d.setState(LodgerEntity.CREEP); d.setPos(spot.getX() + 0.5, c - d.getBbHeight(), spot.getZ() + 0.5); });
            int t = 0;
            while (t < 120 && d.state() != LodgerEntity.WARN) { ctx.waitTicks(2); t += 2; }
            check(d.state() == LodgerEntity.WARN, "no warning before the dodge test");
            Vec3 aside = server.computeOnServer(s -> openAside(s, spot, 3.2));
            check(aside != null, "no open floor two or three blocks aside to dodge to");
            tp(server, aside.x, aside.y, aside.z, null);       // steps out of the way
            t = 0;
            while (t < 120 && d.state() != LodgerEntity.FLOOR) { ctx.waitTicks(1); t++; }
            check(d.state() == LodgerEntity.FLOOR && d.misses == 1 && d.grabs == 0, "it should have missed and landed on the floor: state " + d.state() + " misses " + d.misses + " grabs " + d.grabs);
            double floorY = d.getY();
            check(Math.abs(floorY - spot.getY()) < 0.6, "it didn't land on the floor, y " + floorY + " floor " + spot.getY());
            tpLook(server, d);
            ctx.waitTicks(8);
            snap(ctx, "lodger_landed_crouched_after_a_miss");
            ctx.waitTicks(100);
            check(d.isRemoved() || d.state() == LodgerEntity.CLIMB, "after lying on the floor it should climb back up");
            server.runCommand("gamemode creative @p");

            // a flashlight held on it: it recoils and skitters off
            LodgerEntity f = place(ctx, server, spot, 6);
            server.runCommand("give @p backrooms:flashlight");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                var p = player(s);
                var inv = p.getInventory();
                for (int k = 0; k < 9; k++) if (inv.getItem(k).is(Lights.FLASHLIGHT)) inv.setSelectedSlot(k);
                Lights.setOn(p.getMainHandItem(), true);
            });
            int tf = 0;
            while (tf < 200 && f.state() != LodgerEntity.FLEE) {
                tpLook(server, f);
                ctx.waitTicks(4); tf += 4;
            }
            check(f.state() == LodgerEntity.FLEE && f.repelled > 0, "a flashlight didn't drive it off");
            ctx.waitTicks(40);
            tpLook(server, f);
            snap(ctx, "lodger_fleeing_from_the_light");
            ctx.waitTicks(100);
            check(f.isRemoved(), "it should be gone after fleeing");
            server.runOnServer(s -> { Lights.setOn(player(s).getMainHandItem(), false); });
            System.out.println("[lodger] flashlight drove it off");

            rules(ctx, server, spot);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ the rules

    private void rules(ClientGameTestContext ctx, TestServerContext server, BlockPos spot) {
        LodgerConfig cfg = LodgerConfig.get();
        cfg.lingerSeconds = 1;                                         // it should come at once, if it can
        cfg.warnSeconds = 1.5;
        cfg.stareLimitSeconds = 99999;
        server.runCommand("gamemode survival @p");
        server.runCommand("effect give @p resistance 99999 4 true");
        tp(server, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, null);
        // 1. under a lit panel: it can't get overhead, so it never drops
        LodgerEntity a = place(ctx, server, spot, 6);
        BlockPos panel = server.computeOnServer(s -> {
            ServerLevel L = Level0Dimension.level(s);
            double c = ceil(s, spot);
            BlockPos at = BlockPos.containing(spot.getX() + 0.5, c, spot.getZ() + 0.5);          // a lit panel right over the player's head
            L.setBlock(at, BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), 3);
            return at;
        });
        server.runOnServer(s -> a.setState(LodgerEntity.CREEP));
        ctx.waitTicks(200);
        check(a.drops == 0 && a.state() != LodgerEntity.WARN && a.state() != LodgerEntity.FALL, "it dropped on a player standing under a lit panel");
        check(a.isAlive() && Math.hypot(a.getX() - (panel.getX() + 0.5), a.getZ() - (panel.getZ() + 0.5)) > 0.9, "it crossed under a lit panel: at " + a.position());
        System.out.println("[lodger] kept out from under a lit panel, waited at " + a.position());
        server.runOnServer(s -> {
            ServerLevel L = Level0Dimension.level(s);
            L.setBlock(panel, BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState(), 3);
            a.discard();
        });
        // 2. under cover (a table, a landing, a doorway's lintel): it hangs above and waits
        LodgerEntity b = place(ctx, server, spot, 6);
        server.runOnServer(s -> {
            ServerLevel L = Level0Dimension.level(s);
            L.setBlock(new BlockPos(spot.getX(), spot.getY() + 2, spot.getZ()), Blocks.OAK_PLANKS.defaultBlockState(), 3);       // 'a table' two blocks over their head
        });
        server.runOnServer(s -> {
            double c = ceil(s, spot);
            b.setState(LodgerEntity.CREEP);
            b.setPos(spot.getX() + 0.5, c - b.getBbHeight(), spot.getZ() + 0.5);
        });
        ctx.waitTicks(100);
        check(b.drops == 0 && b.state() == LodgerEntity.CREEP, "it dropped through cover: state " + b.state() + " drops " + b.drops);
        System.out.println("[lodger] hangs above cover and waits");
        server.runOnServer(s -> { Level0Dimension.level(s).setBlock(new BlockPos(spot.getX(), spot.getY() + 2, spot.getZ()), Blocks.AIR.defaultBlockState(), 3); b.discard(); });
        // 3. a ceiling too high (the limit is the config's, here lowered under the room's height)
        double oldMax = cfg.maxDropCeiling;
        cfg.maxDropCeiling = 1;
        LodgerEntity c = place(ctx, server, spot, 6);
        server.runOnServer(s -> {
            double cc = ceil(s, spot);
            c.setState(LodgerEntity.CREEP);
            c.setPos(spot.getX() + 0.5, cc - c.getBbHeight(), spot.getZ() + 0.5);
        });
        ctx.waitTicks(100);
        check(c.drops == 0 && c.state() == LodgerEntity.CREEP, "it dropped from a ceiling above its limit: state " + c.state());
        System.out.println("[lodger] won't drop from a ceiling above the limit");
        cfg.maxDropCeiling = oldMax;
        server.runOnServer(s -> c.discard());
        // 4. a ceiling without tiles: it won't go under it
        LodgerEntity g = place(ctx, server, spot, 8);
        server.runOnServer(s -> {
            ServerLevel L = Level0Dimension.level(s);
            double cc = ceil(s, spot);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                L.setBlock(new BlockPos(spot.getX() + dx, (int) cc, spot.getZ() + dz), Blocks.STONE_BRICKS.defaultBlockState(), 3);
        });
        server.runOnServer(s -> g.setState(LodgerEntity.CREEP));
        ctx.waitTicks(200);
        double gd = Math.hypot(g.getX() - (spot.getX() + 0.5), g.getZ() - (spot.getZ() + 0.5));
        check(g.drops == 0 && gd > 3.0, "it followed onto a ceiling without tiles: " + gd + " from the player, drops " + g.drops);
        System.out.printf(Locale.ROOT, "[lodger] stayed off a ceiling without tiles (%.1f blocks off)%n", gd);
        server.runOnServer(s -> {
            ServerLevel L = Level0Dimension.level(s);
            double cc = ceil(s, spot);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                L.setBlock(new BlockPos(spot.getX() + dx, (int) cc, spot.getZ() + dz), BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState(), 3);
            g.discard();
        });
        // 5. looked at, it freezes; stare long enough and it comes anyway
        cfg.lingerSeconds = 99999;
        cfg.stareLimitSeconds = 4;
        LodgerEntity h = place(ctx, server, spot, 11);
        tpLook(server, h);                                           // the stare has to be in force before the start position is taken, or it takes a step first
        ctx.waitTicks(4);
        Vec3 p0 = h.position();
        for (int i = 0; i < 8; i++) {
            tpLook(server, h);
            ctx.waitTicks(5);
        }
        double moved = h.position().distanceTo(p0);
        check(moved < 0.05 && h.stareFrozen, "it moved while being looked at: " + moved);
        for (int i = 0; i < 24; i++) {
            tpLook(server, h);
            ctx.waitTicks(5);
        }
        double moved2 = h.position().distanceTo(p0);
        System.out.printf(Locale.ROOT, "[lodger] stare test: start %s now %s player %s state %d frozen %s%n", p0, h.position(), server.computeOnServer(s -> player(s).position()), h.state(), h.stareFrozen);
        check(moved2 > 0.5, "it never came after a long stare: " + moved2);
        System.out.printf(Locale.ROOT, "[lodger] froze while watched (%.2f), came after the stare limit (%.2f)%n", moved, moved2);
        server.runOnServer(s -> h.discard());
    }

    // ------------------------------------------------------------------------------------------------------------------ the model

    private void contactChecks(ClientGameTestContext ctx, TestServerContext server, LodgerEntity e) {
        float[][] modes = {{0, 0, 0}, {1, 0.07f, 0}, {2, 0, 20}, {4, 0, 30}, {5, 0.09f, 0}, {6, 0.09f, 30}};
        for (float[] m : modes) {
            float worst = -99, best = 99, belly = 0;
            int phases = m[1] > 0 ? 40 : 1;
            int onGround = 99;
            for (int i = 0; i < phases; i++) {
                int fi = i;
                float[] tips = ctx.computeOnClient(mc -> {
                    var ent = mc.level.getEntity(e.getId());
                    var renderer = (net.lal.backrooms.lodger.client.LodgerRenderer) (Object) mc.getEntityRenderDispatcher().getRenderer(ent);
                    var st = renderer.createRenderState();
                    st.mode = (int) m[0];
                    st.speed = m[1];
                    st.stateAge = (int) m[2];
                    st.ageInTicks = 100;
                    st.crawl = fi / (float) 40;
                    renderer.model().setupAnim(st);
                    float[] t = renderer.model().measureTips().clone();
                    return new float[]{t[0], t[1], t[2], t[3], renderer.model().bellyY()};
                });
                if (i == 0) System.out.printf(Locale.ROOT, "[lodger]   mode %d tips hand r %.1f l %.1f foot r %.1f l %.1f belly %.1f%n", (int) m[0], tips[0], tips[1], tips[2], tips[3], tips[4]);
                int near = 0;
                for (int k = 0; k < 4; k++) {
                    worst = Math.max(worst, tips[k]);
                    if (Math.abs(tips[k] - 25.7f) < 2.2f) near++;
                    if (m[1] == 0) best = Math.min(best, tips[k]);
                }
                if (near < 2 && m[1] > 0) System.out.printf(Locale.ROOT, "[lodger]   few limbs, frame %d: %.1f %.1f %.1f %.1f%n", fi, tips[0], tips[1], tips[2], tips[3]);
                onGround = Math.min(onGround, near);
                belly = Math.max(belly, tips[4]);
            }
            System.out.printf(Locale.ROOT, "[lodger] pose mode %d speed %.2f: lowest tip %.2f (ground 24), highest-below-ground belly %.2f, fewest limbs on the ceiling %d%n", (int) m[0], m[1], worst, belly, onGround);
            check(worst < 27.6f, "a hand or foot goes through the ceiling in mode " + (int) m[0] + ": tip at " + worst);
            check(belly < 25.0f, "the body touches the ceiling in mode " + (int) m[0] + ": " + belly);
            if (m[0] == 0 || m[0] == 2) check(best > 22.4f && worst < 27.6f, "a hand or foot isn't on the ceiling in mode " + (int) m[0] + ": from " + best + " to " + worst);
            if (m[1] > 0) check(onGround >= 2, "fewer than two limbs on the ceiling while crawling (mode " + (int) m[0] + "): " + onGround);
        }
    }

    // ------------------------------------------------------------------------------------------------------------------ sounds

    private void soundsAndSubtitles() {
        String[] ids = {"click", "creak", "tap", "dust", "breath", "jaw", "thud", "debris", "gasp", "scramble", "clack", "flee", "hiss", "shriek"};
        JsonObject sounds = JsonParser.parseReader(new InputStreamReader(LodgerClientTest.class.getResourceAsStream("/assets/backrooms/sounds.json"))).getAsJsonObject();
        JsonObject lang = JsonParser.parseReader(new InputStreamReader(LodgerClientTest.class.getResourceAsStream("/assets/backrooms/lang/en_us.json"))).getAsJsonObject();
        for (String id : ids) {
            String key = "ambient.backrooms.lodger." + id;
            check(sounds.has(key), "sounds.json has no " + key);
            var o = sounds.getAsJsonObject(key);
            check(o.has("subtitle") && lang.has(o.get("subtitle").getAsString()), "no subtitle for " + key);
            int n = o.getAsJsonArray("sounds").size();
            check(n >= 4, key + " has only " + n + " takes");
            for (var el : o.getAsJsonArray("sounds")) {
                String name = el.isJsonObject() ? el.getAsJsonObject().get("name").getAsString() : el.getAsString();
                check(LodgerClientTest.class.getResource("/assets/backrooms/sounds/" + name.substring("backrooms:".length()) + ".ogg") != null, "missing file for " + name);
            }
            var ev = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", key));
            check(ev.isPresent(), "no sound event " + key);
        }
        System.out.println("[lodger] " + ids.length + " sounds, every one with 4+ takes and a subtitle");
    }

    // ------------------------------------------------------------------------------------------------------------------ helpers

    /** Moves the player the way a command does (with a packet, so the client follows), optionally turning to face a point. */
    private static void tp(TestServerContext server, double x, double y, double z, Vec3 face) {
        String f = face == null ? "" : String.format(Locale.ROOT, " facing %.3f %.3f %.3f", face.x, face.y, face.z);
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %.3f %.3f %.3f%s", x, y, z, f));
    }

    /** Turns the player to face it without moving them. */
    private static void tpLook(TestServerContext server, LodgerEntity e) {
        Vec3 c = e.getBoundingBox().getCenter();
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 as @p at @s run tp @s ~ ~ ~ facing %.3f %.3f %.3f", c.x, c.y, c.z));
    }

    /** A spot on the floor about d blocks from the spot with clear air above it up to the ceiling, or null. */
    /** A spot with floor to dodge to and long clear lines on several sides (so a Lodger can be placed on the ceiling with a way to the player). */
    private static boolean roomy(ServerLevel L, net.minecraft.server.MinecraftServer s, BlockPos at) {
        if (openAside(s, at, 3.2) == null) return false;
        int open = 0;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            if (lineOpen(L, at, new Vec3(at.getX() + 0.5 + Math.cos(a) * 11, at.getY(), at.getZ() + 0.5 + Math.sin(a) * 11))) open++;
        }
        return open >= 2;
    }

    private static Vec3 openAside(net.minecraft.server.MinecraftServer s, BlockPos spot, double d) {
        ServerLevel L = Level0Dimension.level(s);
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8;
            double x = spot.getX() + 0.5 + Math.cos(a) * d, z = spot.getZ() + 0.5 + Math.sin(a) * d;
            boolean clear = true;
            for (int dy = 0; dy <= 3 && clear; dy++) for (double ox : new double[]{-0.4, 0.4}) for (double oz : new double[]{-0.4, 0.4})
                if (!L.getBlockState(BlockPos.containing(x + ox, spot.getY() + dy, z + oz)).getCollisionShape(L, BlockPos.containing(x + ox, spot.getY() + dy, z + oz)).isEmpty()) clear = false;
            if (clear && !L.getBlockState(BlockPos.containing(x, spot.getY() - 1, z)).isAir()) return new Vec3(x, spot.getY(), z);
        }
        return null;
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return Level0Dimension.level(s).players().get(0);
    }

    private static double ceil(net.minecraft.server.MinecraftServer s, BlockPos spot) {
        return LodgerEntity.ceilingAt(Level0Dimension.level(s), spot.getX() + 0.5, spot.getZ() + 0.5, spot.getY() + 1);
    }

    /** Summons one on the ceiling {@code dist} blocks from the spot (the player stands at the spot). */
    private LodgerEntity place(ClientGameTestContext ctx, TestServerContext server, BlockPos spot, double dist) {
        double old = LodgerConfig.get().followDistance;
        LodgerConfig.get().followDistance = dist;
        tp(server, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, null);
        ctx.waitTicks(4);
        LodgerEntity e = null;
        for (int tries = 0; tries < 120 && e == null; tries++) {
            LodgerConfig.get().followDistance = dist * (tries < 40 ? 1 : tries < 80 ? 0.75 : 0.55);
            e = server.computeOnServer(s -> {
                var L = Level0Dimension.level(s);
                var p = player(s);
                for (LodgerEntity x : L.getEntitiesOfClass(LodgerEntity.class, p.getBoundingBox().inflate(80))) x.discard();
                LodgerEntity n = Lodger.summon(L, p);
                System.out.println("[lodger] place try: summon=" + (n != null) + " noCeil=" + Lodger.noCeil + " blocked=" + Lodger.blocked + (n != null ? " open=" + lineOpen(L, spot, n.position()) : ""));
                if (n != null && !lineOpen(L, spot, n.position())) { n.discard(); return null; }
                return n;
            });
        }
        LodgerConfig.get().followDistance = old;
        check(e != null, "no Lodger could be placed on the ceiling with a clear way to the player");
        ctx.waitTicks(10);
        LodgerEntity le = e;
        double gap = server.computeOnServer(s -> {
            double c = LodgerEntity.ceilingAt(le.level(), le.getX(), le.getZ(), le.getY());
            return c - (le.getY() + le.getBbHeight());
        });
        System.out.printf(Locale.ROOT, "[lodger] gap between the top of its body and the ceiling: %.3f%n", gap);
        check(Math.abs(gap) < 0.15, "the Lodger hangs off the ceiling: gap " + gap);
        return e;
    }

    /** True if the ceiling is open tile, unlit, and the air clear all the way between the spot (head height) and the point. */
    private static boolean lineOpen(ServerLevel L, BlockPos spot, Vec3 to) {
        double fx = spot.getX() + 0.5, fz = spot.getZ() + 0.5;
        double len = Math.hypot(to.x - fx, to.z - fz);
        for (double k = 0; k <= len; k += 0.4) {
            double x = fx + (to.x - fx) * k / len, z = fz + (to.z - fz) * k / len;
            for (double ox : new double[]{-0.45, 0, 0.45}) for (double oz : new double[]{-0.45, 0, 0.45}) {
                for (int dy = 1; dy <= 2; dy++) {
                    BlockPos q = BlockPos.containing(x + ox, spot.getY() + dy, z + oz);
                    if (!L.getBlockState(q).getCollisionShape(L, q).isEmpty()) return false;
                }
                double c = LodgerEntity.ceilingAt(L, x + ox, z + oz, spot.getY() + 1);
                if (Double.isNaN(c)) return false;
                var st = L.getBlockState(BlockPos.containing(x + ox, c, z + oz));
                if (!LodgerEntity.isTile(st) || LodgerEntity.isLit(st)) return false;
            }
        }
        return true;
    }

    /** The camera (the player, flying) {@code d} blocks from it, level with its middle, looking at it. */
    private void fly(TestServerContext server, LodgerEntity e, double d, double dy, double yaw) {
        Vec3 c = e.getBoundingBox().getCenter();
        server.runCommand("effect give @p slow_falling 99999 0 true");
        tp(server, c.x + d, c.y + dy - 1.62, c.z, c);
    }

    private void below(TestServerContext server, LodgerEntity e, double d) {
        Vec3 c = e.getBoundingBox().getCenter();
        tp(server, c.x + d, c.y - 3.05, c.z, c);
    }

    private void head(TestServerContext server, LodgerEntity e) {
        double yaw = Math.toRadians(e.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 headAt = e.position().add(0, e.getBbHeight() * 0.35, 0).add(forward.scale(0.75));
        Vec3 cam = headAt.add(forward.scale(1.1)).add(0, -0.5, 0);
        server.runCommand("effect give @p slow_falling 99999 0 true");
        tp(server, cam.x, cam.y - 1.62, cam.z, headAt);
    }

    private void snap(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(3);
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
