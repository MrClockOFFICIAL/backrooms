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
