package net.lal.backrooms.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.Strata;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.panel.client.MapPage;
import net.lal.backrooms.panel.client.PanelScreen;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The levels from the side: Level 0's strata where they are, the staircase's steps as they're counted, a click on a floor, and a cut along a line. */
public class PanelSideClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private ClientGameTestContext c;

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static MapPage page(net.minecraft.client.Minecraft mc) { return (MapPage) ((PanelScreen) mc.gui.screen()).page(); }

    private void settle(String what) {
        c.waitTicks(5);
        for (int t = 0; t < 1200; t++) { if (c.computeOnClient(mc -> page(mc).drawn())) { c.waitTicks(6); return; } c.waitTick(); }
        throw new AssertionError("never finished drawing: " + what);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            PanelClientTest.allow(w.getServer(), true);
            w.getServer().runOnServer(s -> {
                // Level 0's floors, by the map, where the strata are
                var L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                for (String word : new String[]{"level0", "offices", "studio", "basement", "water_damage"}) for (MapSource.Floor f : Maps.of(word).floors(L)) {
                    String is = net.lal.backrooms.LevelLinks.word(L, f.y0() + 1);
                    check(is.equals(word), word + "'s " + f.title() + " (y " + f.y0() + ") is in " + is);
                    is = net.lal.backrooms.LevelLinks.word(L, f.y1());
                    check(is.equals(word), word + "'s " + f.title() + " goes up to y " + f.y1() + ", which is in " + is);
                    if (word.equals("offices")) check(Math.floorMod(f.y0() - Strata.OFFICE_FLOOR, Strata.OFFICE_PITCH) <= 1, "an office floor at y " + f.y0());
                }
                me(s).setGameMode(GameType.CREATIVE);
                s.getCommands().performPrefixedCommand(me(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS), "backrooms go level0");
            });
            c.waitTicks(80);
            c.getInput().resizeWindow(1600, 900);
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(20);
            PanelClientTest.click(c, "tab:map");
            c.runOnClient(mc -> page(mc).put("level0", 5, 0, 0, 2));
            settle("level0");
            c.runOnClient(mc -> page(mc).side(true));
            settle("level0's side");
            c.takeScreenshot("panel_side_level0");
            PanelClientTest.click(c, "side:studio:1");
            settle("the studio");
            check(c.computeOnClient(mc -> page(mc).atLevel()).equals("studio") && c.computeOnClient(mc -> page(mc).seen()[3]) == 1, "a click on the Studio's middle level went to " + c.computeOnClient(mc -> page(mc).atLevel()));
            c.takeScreenshot("panel_side_clicked");
            double[] at = w.getServer().computeOnServer(s -> new double[]{me(s).getX(), me(s).getZ()});
            c.runOnClient(mc -> { page(mc).put("level0", 5, at[0], at[1], 2); page(mc).cut(new int[]{(int) at[0] - 120, (int) at[1], (int) at[0] + 120, (int) at[1] + 20}); });
            settle("a cut");
            c.takeScreenshot("panel_side_cut");
            c.runOnClient(mc -> mc.gui.setScreen(null));
            for (String word : new String[]{"parking_lot", "fisher_mill", "poolrooms", "liminal_home", "potholes", "level_64bit"}) {
                w.getServer().runOnServer(s -> s.getCommands().performPrefixedCommand(me(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS), "backrooms go " + word));
                c.waitTicks(word.equals("fisher_mill") ? 200 : 100);
                if (word.equals("level_64bit")) {
                    w.getServer().runOnServer(s -> s.getCommands().performPrefixedCommand(me(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS), "backrooms go level_64bit 12345"));
                    c.waitTicks(60);
                }
                c.getInput().pressKey(InputConstants.KEY_F8);
                c.waitTicks(20);
                PanelClientTest.click(c, "tab:map");
                c.runOnClient(mc -> { page(mc).put(word, 0, 0, 0, 2); page(mc).side(true); });
                settle(word + "'s side");
                if (word.equals("level_64bit")) {
                    c.waitTicks(30);
                    CompoundTag d = c.computeOnClient(mc -> page(mc).stair());
                    String told = d.getListOrEmpty("players").getCompoundOrEmpty(0).getStringOr("step", ""), is = w.getServer().computeOnServer(s -> Columns.number(me(s)).text());
                    check(told.equals(is), "the staircase says step " + told + ", it's " + is);
                    check(d.getListOrEmpty("columns").size() > 0 && d.getIntOr("high", 0) - d.getIntOr("low", 0) == 2048, "the column is " + d.getIntOr("low", 0) + " to " + d.getIntOr("high", 0));
                }
                c.takeScreenshot("panel_side_" + word);
                c.runOnClient(mc -> { page(mc).side(false); mc.gui.setScreen(null); });
                c.waitTicks(5);
            }
        }
    }
}
