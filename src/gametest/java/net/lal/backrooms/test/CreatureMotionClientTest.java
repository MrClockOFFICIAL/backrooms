package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.collective.WallflowerEntity;
import net.lal.backrooms.lodger.LodgerEntity;
import net.minecraft.world.phys.AABB;

/** [ANSWER 16 Dec] A Lodger made by /summon picks a player and works; the Wallflower's walk is smooth (no frame-to-frame jumps); each creature has its own seeded gait. */
public class CreatureMotionClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @s run summon backrooms:lodger ~4 ~ ~");
            server.runCommand("execute as @p at @s run summon backrooms:wallflower ~-4 ~ ~");
            ctx.waitTicks(40);
            String lodger = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                var l = p.level().getEntitiesOfClass(LodgerEntity.class, new AABB(p.blockPosition()).inflate(60));
                if (l.isEmpty()) return "gone";
                LodgerEntity e = l.get(0);
                return "state " + e.state() + " target " + (e.targetId() != null);
            });
            System.out.println("[creature] summoned Lodger: " + lodger);
            if (lodger.equals("gone") || !lodger.endsWith("true")) throw new AssertionError("the summoned Lodger did not take a player: " + lodger);

            int wid = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                var l = p.level().getEntitiesOfClass(WallflowerEntity.class, new AABB(p.blockPosition()).inflate(60));
                if (l.isEmpty()) return -1;
                l.get(0).testForm(WallflowerEntity.AWAKE);
                return l.get(0).getId();
            });
            if (wid < 0) throw new AssertionError("no summoned Wallflower");
            ctx.waitTicks(5);
            float[] worst = ctx.computeOnClient(mc -> {
                var ent = mc.level.getEntity(wid);
                var r = (net.lal.backrooms.collective.client.WallflowerRenderer) (Object) mc.getEntityRenderDispatcher().getRenderer(ent);
                float[] prev = null, mx = new float[6];
                for (int i = 0; i < 160; i++) {
                    var st = r.createRenderState();
                    st.form = 2;
                    st.seed = 0.37f;
                    st.walkAnimationSpeed = 0.5f;
                    st.walkAnimationPos = i * 0.15f;
                    st.ageInTicks = 100 + i;
                    r.model().setupAnim(st);
                    float[] cur = r.model().pose();
                    if (prev != null) for (int q = 0; q < 6; q++) mx[q] = Math.max(mx[q], Math.abs(cur[q] - prev[q]));
                    prev = cur;
                }
                return mx;
            });
            System.out.printf("[creature] wallflower largest frame-to-frame change: leg %.3f shin %.3f arm %.3f head %.3f roll %.3f bob %.3f%n", worst[0], worst[1], worst[2], worst[3], worst[4], worst[5]);
            for (int q = 0; q < 5; q++) if (worst[q] > 0.12f) throw new AssertionError("the Wallflower's motion jumps (part " + q + " changes " + worst[q] + " rad in one frame)");
            // the Lodger's limbs and body glide when its state changes (stalking to warning, warning to fleeing, falling to the floor)
            int lid = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                var l = p.level().getEntitiesOfClass(LodgerEntity.class, new AABB(p.blockPosition()).inflate(60));
                return l.isEmpty() ? -1 : l.get(0).getId();
            });
            if (lid < 0) throw new AssertionError("the summoned Lodger is gone");
            int[][] changes = {{0, 2}, {2, 6}, {3, 4}, {1, 0}};
            for (int[] ch : changes) {
                float[] jump = ctx.computeOnClient(mc -> {
                    var r = (net.lal.backrooms.lodger.client.LodgerRenderer) (Object) mc.getEntityRenderDispatcher().getRenderer(mc.level.getEntity(lid));
                    float[] prev = null;
                    float wTip = 0, wBody = 0;
                    for (int age = 0; age <= 20; age++) {
                        var st = r.createRenderState();
                        st.prevMode = ch[0];
                        st.mode = ch[1];
                        st.stateAge = age;
                        st.seed = 0.5f;
                        st.speed = 0f;
                        st.ageInTicks = 100 + age;
                        r.model().setupAnim(st);
                        float[] tips = r.model().measureTips().clone();
                        float belly = r.model().bellyY();
                        if (prev != null) {
                            for (int q = 0; q < 4; q++) wTip = Math.max(wTip, Math.abs(tips[q] - prev[q]));
                            wBody = Math.max(wBody, Math.abs(belly - prev[4]));
                        }
                        prev = new float[] {tips[0], tips[1], tips[2], tips[3], belly};
                    }
                    return new float[] {wTip, wBody};
                });
                System.out.printf("[creature] lodger %d to %d: largest one-tick move of a fingertip or toe %.2f px, of the belly %.2f px%n", ch[0], ch[1], jump[0], jump[1]);
                if (jump[0] > 6f || jump[1] > 3f) throw new AssertionError("the Lodger jumps changing state " + ch[0] + " to " + ch[1] + ": " + jump[0] + " px, belly " + jump[1] + " px");
            }
            // two creatures with different seeds do not move alike
            float[] a = ctx.computeOnClient(mc -> poseAt(mc, wid, 0.1f)), b = ctx.computeOnClient(mc -> poseAt(mc, wid, 0.9f));
            if (Math.abs(a[0] - b[0]) < 1e-4 && Math.abs(a[2] - b[2]) < 1e-4) throw new AssertionError("two different seeds move identically");
            System.out.println("[creature] different seeds give different gaits");
        }
    }

    private static float[] poseAt(net.minecraft.client.Minecraft mc, int wid, float seed) {
        var r = (net.lal.backrooms.collective.client.WallflowerRenderer) (Object) mc.getEntityRenderDispatcher().getRenderer(mc.level.getEntity(wid));
        var st = r.createRenderState();
        st.form = 2;
        st.seed = seed;
        st.walkAnimationSpeed = 0.5f;
        st.walkAnimationPos = 9f;
        st.ageInTicks = 200;
        r.model().setupAnim(st);
        return r.model().pose();
    }
}
