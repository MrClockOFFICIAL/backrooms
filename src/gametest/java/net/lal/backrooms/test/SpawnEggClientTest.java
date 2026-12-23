package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.SpawnEggs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

/** Every mob the mod adds has a spawn egg, and each egg really spawns its mob. */
public class SpawnEggClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            String r = sp.getServer().computeOnServer(server -> {
                var p = server.getPlayerList().getPlayers().get(0);
                var L = (net.minecraft.server.level.ServerLevel) p.level();
                StringBuilder bad = new StringBuilder();
                int n = 0;
                for (var egg : SpawnEggs.ALL) {
                    n++;
                    if (!(egg instanceof SpawnEggItem se)) { bad.append(egg).append(" not an egg;"); continue; }
                    var type = net.minecraft.world.item.component.TypedEntityData.getType(new ItemStack(egg));
                    if (type == null) { bad.append(egg).append(" no type;"); continue; }
                    var e = type.create(L, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
                    if (e == null) bad.append(type).append(" cannot be created;");
                }
                return n + (bad.length() == 0 ? " ok" : " " + bad);
            });
            System.out.println("[spawn-eggs] " + r);
            if (!r.startsWith("17 ok")) throw new AssertionError(r);
        }
    }
}
