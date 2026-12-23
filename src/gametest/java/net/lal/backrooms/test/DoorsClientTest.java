package net.lal.backrooms.test;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;

import javax.imageio.ImageIO;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The mod's doors that swing: the knob is on the edge away from the hinge, and they look right from both sides, open and shut. */
public class DoorsClientTest implements FabricClientGameTest {
    static final List<String> DOORS = List.of("minecraft:oak_door", "backrooms:studio_door", "backrooms:studio_door_fire", "backrooms:po_door");

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        // the game's doors are hinged on the picture's left, so whatever is the knob has to be on its right
        knob("st/door_bottom", "st/door_top");
        knob("po/cub_bottom", "po/cub_top");
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("time set noon");
            server.runCommand("gamemode spectator @p");
            BlockPos o = server.computeOnServer(s -> {
                ServerLevel L = s.overworld();
                BlockPos b = new BlockPos(0, 150, 0);
                for (int x = -2; x < 20; x++) for (int z = -8; z < 9; z++) L.setBlock(b.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int d = 0; d < DOORS.size(); d++) {
                    Block k = BuiltInRegistries.BLOCK.getValue(Identifier.parse(DOORS.get(d)));
                    for (int i = 0; i < 2; i++) {
                        BlockState s0 = k.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, i == 0 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT)
                                .setValue(DoorBlock.OPEN, false);
                        for (int open = 0; open < 2; open++) {
                            BlockPos at = b.offset(d * 4 + i * 2, 0, open * 5 - 2);
                            BlockState st = s0.setValue(DoorBlock.OPEN, open == 1);
                            L.setBlock(at, st.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2 | 16);
                            L.setBlock(at.above(), st.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2 | 16);
                        }
                    }
                }
                return b;
            });
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            shot(ctx, sp, "doors_front", o.getX() + 7.5, 151.2, -9.5, 0, 8);
            shot(ctx, sp, "doors_back", o.getX() + 7.5, 151.2, 11.5, 180, 8);
            shot(ctx, sp, "doors_studio", o.getX() + 7, 150.4, -6.5, 0, 6);
        }
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, double x, double y, double z, float yaw, float pitch) {
        sp.getServer().runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(s.overworld(), x, y, z, Set.of(), yaw, pitch, false));
        ctx.waitTicks(10);
        sp.getConnection().waitForChunksRender();
        ctx.waitTicks(10);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900));
    }

    /** The odd spot out in the strip down each side of a door, near its middle, is the knob: on the right, and not on the left. */
    private static void knob(String bottom, String top) {
        double l = 0, r = 0;
        for (String t : List.of(bottom, top)) try (var in = DoorsClientTest.class.getResourceAsStream("/assets/backrooms/textures/block/" + t + ".png")) {
            BufferedImage im = ImageIO.read(in);
            int w = im.getWidth(), h = im.getHeight();
            for (int y = 0; y < h; y++) {
                boolean middle = t.equals(bottom) ? y < h / 4 : y >= h * 7 / 8;
                if (!middle) continue;
                l = Math.max(l, off(im, w / 10 + 2, w / 4, y, w / 2));
                r = Math.max(r, off(im, w * 3 / 4, w - w / 10 - 2, y, w / 2));
            }
        } catch (java.io.IOException e) { throw new AssertionError(e); }
        System.out.printf("[doors] %s: left %.0f, right %.0f%n", bottom, l, r);
        if (r < 30 || l > r / 2) throw new AssertionError(bottom + " has its knob on the hinge side: left " + l + ", right " + r);
    }

    private static double off(BufferedImage im, int x0, int x1, int y, int plain) {
        int p = im.getRGB(plain, y) >> 8 & 255;
        double m = 0;
        for (int x = x0; x < x1; x++) m = Math.max(m, Math.abs((im.getRGB(x, y) >> 8 & 255) - p));
        return m;
    }
}
