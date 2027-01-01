package net.lal.backrooms.client;

import java.util.List;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.lal.backrooms.level0.HomeBlocks;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The patterned rug: however many blocks of it lie side by side, they are drawn as one rug, with its border and its fringe round the outside.
 * Its picture is a rug of three blocks by three; each quarter of a block takes the piece of it that suits which sides are open.
 */
public final class LaidRug {
    private LaidRug() {}

    private static final float TOP = .45f / 16;

    public static void init() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, ctx) -> {
            if (!ctx.state().is(HomeBlocks.RUG)) return model;
            var bake = ctx.baker().materials();
            return new Rug(model, bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0/rug_laid")), () -> "laid rug"),
                    bake.get(new Material(Identifier.fromNamespaceAndPath("backrooms", "block/level0/candle")), () -> "rug fringe"));
        }));
    }

    private record Rug(BlockStateModel plain, Material.Baked rug, Material.Baked thread) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> out) { plain.collectParts(random, out); }

        @Override
        public Material.Baked particleMaterial() { return plain.particleMaterial(); }

        @Override
        public int materialFlags() { return plain.materialFlags(); }

        /** It depends on what lies beside it. */
        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) { return null; }

        @Override
        public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cull) {
            boolean w = open(level, pos, Direction.WEST), e = open(level, pos, Direction.EAST), n = open(level, pos, Direction.NORTH), s = open(level, pos, Direction.SOUTH);
            for (int i = 0; i < 2; i++)
                for (int j = 0; j < 2; j++) {
                    float x = i * .5f, z = j * .5f;
                    int col = (i == 0 ? w : e) ? i * 2 : 1, row = (j == 0 ? n : s) ? j * 2 : 1;
                    top(out, x, z, x + .5f, z + .5f, (col + x) / 3, (row + z) / 3, .5f / 3);
                }
            // its thickness, and the fringe on the two ends
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!open(level, pos, d)) continue;
                out.square(d, 0, 0, 1, TOP, 0);
                for (int v = 0; v < 4; v++) out.uv(v, .34f + .3f * (v / 2), v == 0 || v == 3 ? .004f : .012f);
                out.color(-1, -1, -1, -1).materialBake(rug, MutableQuadView.BAKE_NORMALIZED);
                out.emit();
                if (d.getAxis() != Direction.Axis.Z) continue;
                for (int k = 0; k < 20; k++) {
                    float r = OldPaper.roll(pos.getX() * 20 + k, pos.getY(), pos.getZ(), 71 + d.ordinal());
                    if (r < .12f) continue;                                                              // some are gone
                    float at = (k + .5f) / 20, lean = (r - .5f) * .035f, len = (.55f + .5f * r) / 16, a = d == Direction.NORTH ? 0 : 1, b = a + d.getStepZ() * len;
                    float[][] c = {{at - .011f + lean, b}, {at - .011f, a}, {at + .011f, a}, {at + .011f + lean, b}};
                    if (d == Direction.SOUTH) c = new float[][]{c[1], c[0], c[3], c[2]};
                    for (int v = 0; v < 4; v++) out.pos(v, c[v][0], .10f / 16, c[v][1]).uv(v, .2f + .05f * (v / 2), v == 0 || v == 3 ? .2f : .3f).color(v, 0xFFD8CCB0);
                    out.materialBake(thread, MutableQuadView.BAKE_NORMALIZED);
                    out.emit();
                }
            }
        }

        private void top(QuadEmitter out, float x0, float z0, float x1, float z1, float u, float t, float size) {
            float[][] c = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
            for (int v = 0; v < 4; v++) out.pos(v, c[v][0], TOP, c[v][1]).uv(v, u + (v < 2 ? .0005f : size - .0005f), t + (v == 0 || v == 3 ? .0005f : size - .0005f)).color(v, -1);
            out.materialBake(rug, MutableQuadView.BAKE_NORMALIZED);
            out.emit();
        }

        private static boolean open(BlockAndTintGetter level, BlockPos pos, Direction d) { return !level.getBlockState(pos.relative(d)).is(HomeBlocks.RUG); }
    }
}
