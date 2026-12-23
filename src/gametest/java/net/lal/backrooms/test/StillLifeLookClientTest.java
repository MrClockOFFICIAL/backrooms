package net.lal.backrooms.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.stilllife.StillLifeCommands;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.stilllife.StillLives;
import net.lal.backrooms.stilllife.StillSkin;
import net.lal.backrooms.stilllife.StillSkins;
import net.lal.backrooms.stilllife.StillTraits;
import net.lal.backrooms.stilllife.client.StillTextures;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** How Still Lifes look: the conversion of every kind of skin, fifty of them no two alike, and pictures of each beside the person it was copied from. */
public class StillLifeLookClientTest implements FabricClientGameTest {
    private static void ok(boolean b, String what) { if (!b) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        traits();
        ctx.runOnClient(mc -> { skins(); model(mc); });
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : List.of("gamerule doMobSpawning false", "gamemode spectator @p", "time set 6000", "effect give @p night_vision 99999 0 true",
                    "fill 80 149 80 110 149 110 minecraft:yellow_terracotta", "fill 80 150 110 110 158 110 minecraft:smooth_sandstone", "tp @p 95.5 150 88.5 0 0", "fill 104 150 80 104 158 110 minecraft:smooth_sandstone", "fill 84 150 80 84 158 110 minecraft:smooth_sandstone")) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            ctx.waitTicks(40);
            // each skin beside what it becomes
            List<String> all = StillSkins.SHIPPED.stream().map(s -> StillSkins.SHIP + s.name()).toList();
            for (int page = 0; page * 5 < all.size(); page++) {
                int from = page * 5;
                server.runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    for (int i = 0; i < 5 && from + i < all.size(); i++) {
                        StillLifeCommands.put(p, new Vec3(99.5 - i * 2.4, 150, 96), all.get(from + i), 0, 180);
                        StillLifeCommands.put(p, new Vec3(98.4 - i * 2.4, 150, 96), all.get(from + i), 4001 + from + i, 180);
                    }
                });
                server.runCommand("tp @p 94.1 149.9 91.3 0 5");
                snap(ctx, "stilllife_pairs_" + page);
                clear(server);
            }
            // fifty of the same person
            for (int row = 0; row < 5; row++) {
                int n = row;
                server.runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    for (int i = 0; i < 10; i++) StillLifeCommands.put(p, new Vec3(101.6 - i * 1.6, 150, 97), StillSkins.SHIP + "office_shirt_tie", 100 + n * 10 + i, 180);
                });
                server.runCommand("tp @p 94.4 149.9 91.4 0 6");
                snap(ctx, "stilllife_sheet_" + row);
                clear(server);
            }
            // how they stand and go
            int[] poses = {StillLifeEntity.WAVE, StillLifeEntity.REACH, StillLifeEntity.BOTH_OUT, StillLifeEntity.BELLY, StillLifeEntity.BOW, StillLifeEntity.SIT, StillLifeEntity.DANCE, StillLifeEntity.TYPE, StillLifeEntity.POUR, StillLifeEntity.MOP};
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                for (int i = 0; i < poses.length; i++) StillLifeCommands.put(p, new Vec3(101.6 - i * 1.6, 150, 97), all.get(i), 900 + i, 200).stand(poses[i]);
            });
            server.runCommand("tp @p 94.4 149.9 91.4 0 6");
            snap(ctx, "stilllife_poses");
            clear(server);
        }
    }

    static void clear(TestServerContext server) { server.runOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().get(0); for (StillLifeEntity e : p.level().getEntitiesOfClass(StillLifeEntity.class, p.getBoundingBox().inflate(60))) e.discard(); }); }

    static void snap(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(16);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(2200, 1000));
    }

    /** Two to four strong features each, no two the same, always the same for the same seed, and never past standing in a room. */
    private static void traits() {
        Set<String> seen = new HashSet<>();
        for (int i = 1; i <= 5000; i++) {
            StillTraits t = StillTraits.of(i, i % 7 == 0, 1), u = StillTraits.of(i, i % 7 == 0, 1);
            ok(t.print().equals(u.print()) && t.strong.equals(u.strong), "seed " + i + " is not always the same");
            ok(t.strong.size() >= 2 && t.strong.size() <= 4, "seed " + i + " has " + t.strong.size() + " strong features");
            ok(seen.add(t.print()), "seed " + i + " is the same as another");
            ok(t.height() >= 24 && t.height() <= StillTraits.MAX_HEIGHT + 0.5, "seed " + i + " is " + t.height() + " tall: " + t.strong);
            for (int a = 0; a < 2; a++) ok(t.arm[a] >= 0.8 && t.arm[a] <= 2.7 && t.leg[a] >= 0.5 && t.leg[a] <= 1.9 && t.arm[a] * 10 + (t.fist[a] - 1) * 4 <= t.hip() + 12 * t.body, "seed " + i + " has a limb through the floor");
            if (i % 7 == 0) for (StillTraits.Strong s : t.strong) ok(!s.face(), "a skin without a face was given one");
        }
        for (double much : new double[]{0.2, 1.5}) for (int i = 1; i < 800; i++) { float h = StillTraits.of(i, false, much).height(); ok(h > 22 && h < 46, "extremeness " + much + ", seed " + i + ": " + h); }
    }

    /** What is bare and what is worn on the mod's own people, from how they were drawn, not from what the conversion thinks. */
    private static void known(String n, StillSkin s) {
        if (List.of("black_suit", "red_grin", "blank_eyes", "solid_black").contains(n)) return;
        int legs = 0, body = 0, hands = 0;
        for (int side = 0; side < 2; side++) {
            for (int y = 0; y < 12; y++) for (int x = 0; x < 16; x++) if (s.skin[(side * 32 + 20 + y) * 64 + side * 16 + x]) legs++;
            for (int x = 0; x < (s.slim ? 14 : 16); x++) if (s.skin[(side * 32 + 31) * 64 + (side == 0 ? 40 : 32) + x]) hands++;
        }
        for (int y = 0; y < 12; y++) for (int x = 0; x < 24; x++) if (s.skin[(20 + y) * 64 + 16 + x]) body++;
        int all = s.slim ? 28 : 32;
        ok(legs == (n.equals("office_blouse") ? 128 : n.equals("musician") ? 1 : 0), n + ": " + legs + " pixels of the legs count as bare");
        ok(body == (n.equals("office_blouse") || n.equals("white_top") ? 2 : 0), n + ": " + body + " pixels of the body count as bare");
        ok(hands == (n.equals("cleaner") || n.equals("figure_in_black") ? 0 : all), n + ": " + hands + " of " + all + " pixels of the hands count as bare");
    }

    /** A part twice as long has its own piece of the skin drawn twice as long, not repeated; and two heads never share a surface, however they turn. */
    private static void model(net.minecraft.client.Minecraft mc) {
        var m = new net.lal.backrooms.stilllife.client.StillLifeModel(mc.getEntityModels().bakeLayer(net.lal.backrooms.stilllife.client.StillLifeModel.WIDE));
        int stretched = 0, heads = 0, off = 0, third = 0;
        for (int seed = 1; seed < 1500; seed++) {
            var st = new net.lal.backrooms.stilllife.client.StillLifeState();
            StillTraits t = st.traits = StillTraits.of(seed, false, 1);
            m.setupAnim(st);
            var r = m.root();
            for (int i = 0; i < 2; i++) {
                ok(r.getChild(i == 0 ? "right_arm" : "left_arm").yScale == t.arm[i] && r.getChild(i == 0 ? "right_leg" : "left_leg").yScale == t.leg[i], "seed " + seed + ": a limb is not stretched as far as it is long");
                if (t.arm[i] > 1.8) stretched++;
            }
            ok(r.getChild("body").yScale == t.body, "seed " + seed + ": the body is not stretched");
            var h = r.getChild("head");
            ok(h.xScale == t.head, "seed " + seed + ": the head is not the size it should be");
            if (Math.abs(t.headX) > 1.5) { off++; ok(Math.abs(h.x - t.headX) < 0.01, "seed " + seed + ": a head that is off to one side went back"); }
            if (t.twoHeads) {
                heads++;
                var g = r.getChild("head2");
                ok(g.visible && Math.abs(g.xScale - h.xScale) > 0.005 && (Math.abs(g.x - h.x) > 0.3 || Math.abs(g.z - h.z) > 0.3), "seed " + seed + ": two heads in the same place would flicker");
            }
            if (t.thirdArm) third++;
        }
        ok(stretched > 20 && heads > 20 && off > 20 && third > 5, "too few to tell: " + stretched + " long arms, " + heads + " with two heads, " + off + " heads to one side, " + third + " third arms");
    }

    /** Every pixel that is worn stays as it was; what is skin becomes putty; and the same goes in and the same comes out. */
    private static void skins() {
        int k = StillSkin.K;
        for (StillSkins.Shipped q : StillSkins.SHIPPED) {
            StillSkin s = StillTextures.skin(StillSkins.SHIP + q.name());
            ok(s != null && s.slim == q.slim(), q.name() + " did not load, or has the wrong arms");
            StillTraits t = StillTraits.of(77, s.faceless, 1);
            int[] a = s.convert(t, 0.03), b = s.convert(t, 0.03);
            ok(java.util.Arrays.equals(a, b), q.name() + " is not always the same");
            int worn = 0, putty = 0;
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
                boolean face = x >= 8 && x < 16 && y >= 8 && y < 16;
                if (face && !s.faceless) continue;
                boolean same = true;
                for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) if (a[(y * k + j) * 64 * k + x * k + i] != s.px[y * 64 + x]) same = false;
                if (s.skin[y * 64 + x]) { putty++; ok(!same, q.name() + ": skin at " + x + "," + y + " was left as it was"); }
                else { worn++; ok(same, q.name() + ": clothing at " + x + "," + y + " was changed"); }
            }
            ok(worn > 1000, q.name() + ": hardly anything counts as worn");
            ok(s.faceless || putty > 60, q.name() + ": no skin was found (" + putty + ")");
            known(q.name(), s);
            // smooth: next to no difference between neighbours, whatever was drawn there
            int big = 0;
            for (int y = 0; y < 64 * k; y++) for (int x = 1; x < 64 * k; x++) if (s.skin[y / k * 64 + x / k] && s.skin[y / k * 64 + (x - 1) / k] && !(x / k >= 8 && x / k < 16 && y / k >= 8 && y / k < 16) && x / k / 4 == (x - 1) / k / 4 && Math.abs((a[y * 64 * k + x] >> 8 & 255) - (a[y * 64 * k + x - 1] >> 8 & 255)) > 14) big++;
            ok(big == 0, q.name() + ": " + big + " sharp edges are left in the bare skin");
            int[] w = s.clothes(q.slim());
            for (int i = 0; i < 4096; i++) if (w[i] != 0) ok(w[i] == s.px[i] && !s.skin[i], q.name() + ": the outfit is not what was worn");
        }
        ok(StillTextures.skin(StillSkins.SHIP + "solid_black").faceless && !StillTextures.skin(StillSkins.SHIP + "blank_eyes").faceless, "which skin has a face");
    }
}
