package net.lal.backrooms.test;

import java.lang.reflect.Method;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.momo.phone.PhoneOrdering;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** Nothing can be ordered in the backrooms (needs the phone mod: -PwithPhone; skips without it). Manny's summon is cancelled there and works in the overworld. */
public class PhoneOrderingClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static int manny(ServerPlayer p) {
        return p.level().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(p.blockPosition()).inflate(64),
                e -> e.getClass().getName().equals("com.nathan.mobilenetworks.MannyNpc")).size();
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Class<?> deals;
        try {
            Class.forName("com.nathan.mobilenetworks.MessagesNetwork");
            deals = Class.forName("com.nathan.mobilenetworks.MannyDeals");
        } catch (ClassNotFoundException e) {
            System.out.println("[phone] ordering test skipped: Mobile Networks is not installed");
            return;
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            String report = server.computeOnServer(s -> {
                try {
                    Class.forName("com.nathan.mobilenetworks.MannyDeals");
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    Method summon = deals.getMethod("summon", ServerPlayer.class);
                    p.teleportTo(s.getLevel(BackroomsDims.LEVEL0), 8.5, 80, 8.5, Set.of(), 0f, 0f, false);
                    int before = PhoneOrdering.blocked;
                    summon.invoke(null, p);
                    check(PhoneOrdering.blocked > before, "Manny's summon was not blocked in the backrooms");
                    check(manny(p) == 0, "Manny appeared in the backrooms");
                    p.teleportTo(s.overworld(), 8.5, 80, 8.5, Set.of(), 0f, 0f, false);
                    int mid = PhoneOrdering.blocked;
                    summon.invoke(null, p);
                    check(PhoneOrdering.blocked == mid, "the overworld summon was blocked");
                    return "ok";
                } catch (Throwable t) {
                    return "FAIL " + (t.getCause() != null ? t.getCause() : t);
                }
            });
            check(report.equals("ok"), report);
            System.out.println("[phone] ordering ok");
        }
    }
}
