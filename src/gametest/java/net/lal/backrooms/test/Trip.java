package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.lal.backrooms.Ahead;

/** /backrooms and /backrooms go load the ground first: waits until the player is there. */
final class Trip {
    private Trip() {}

    static void arrive(ClientGameTestContext ctx, TestServerContext server) {
        for (int t = 0; t < 1300; t++) {
            if (server.computeOnServer(s -> s.getPlayerList().getPlayers().stream().noneMatch(Ahead::waiting))) return;
            ctx.waitTick();
        }
        throw new AssertionError("still on the way after 1300 ticks");
    }
}
