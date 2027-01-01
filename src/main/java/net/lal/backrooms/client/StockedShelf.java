package net.lal.backrooms.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.lal.backrooms.level0.Goods;
import net.lal.backrooms.level0.SupplyShelfBlock;
import net.minecraft.client.Minecraft;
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
 * Level 0's supply shelving: the plain model is only the boards. This adds the uprights (at each end of a run and every second block along it), the braces on its ends,
 * the rubbish, and whatever {@link Goods} its block entity says stand on it, each a little crooked in its own way and some fallen over.
 */
public final class StockedShelf {
    private StockedShelf() {}

    private static final Map<String, ExtraModelKey<BlockStateModel>> MODELS = new HashMap<>();

    public static void init() {
        for (String n : List.of("supply_shelf_post", "supply_shelf_end", "supply_shelf_junk_0", "supply_shelf_junk_1")) MODELS.put(n, ExtraModelKey.create(() -> n));
        for (Goods g : Goods.values()) { MODELS.put(g.id, ExtraModelKey.create(() -> g.id)); if (g.own) MODELS.put("bad_" + g.id, ExtraModelKey.create(() -> "bad " + g.id)); }
        ModelLoadingPlugin.register(plugin -> {
            MODELS.forEach((n, key) -> plugin.addModel(key, SimpleUnbakedExtraModel.blockStateModel(Identifier.fromNamespaceAndPath("backrooms", "block/" + (n.startsWith("supply") ? "" : "goods/") + n))));
            plugin.modifyBlockModelAfterBake().register((model, ctx) -> ctx.state().is(SupplyShelfBlock.SHELF) ? new Shelf(model) : model);
        });
    }

    /** One of the pieces, stood somewhere: turned about its own foot ({@code tip} lays it down first), moved, then turned with the shelf. In blocks. */
    private static void stand(QuadEmitter out, String name, float x, float y, float z, float yaw, boolean tip, Direction way, BlockAndTintGetter l, BlockPos p, BlockState s, RandomSource r) {
        BlockStateModel m = Minecraft.getInstance().getModelManager().getModel(MODELS.get(name));
        if (m == null) return;
        float c = (float) Math.cos(yaw), n = (float) Math.sin(yaw);
        out.pushTransform(q -> {
            for (int v = 0; v < 4; v++) {
                float a = q.x(v) - .5f, b = q.y(v), d = q.z(v) - .5f;
                if (tip) { float t = b - .14f; b = a + .0985f; a = -t; }
                float u = a * c + d * n + x - .5f, w = -a * n + d * c + z - .5f;
                for (Direction k = way; k != Direction.NORTH; k = k.getCounterClockWise()) { float t = u; u = -w; w = t; }
                q.pos(v, u + .5f, b + y, w + .5f);
            }
            q.cullFace(null);
            return true;
        });
        m.emitQuads(out, l, p, s, r, d -> false);
        out.popTransform();
    }

    private record Shelf(BlockStateModel boards) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> out) { boards.collectParts(random, out); }

        @Override
        public Material.Baked particleMaterial() { return boards.particleMaterial(); }

        @Override
        public int materialFlags() { return boards.materialFlags(); }

        /** It depends on what is on it and what is beside it. */
        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) { return null; }

        @Override
        public void emitQuads(QuadEmitter out, BlockAndTintGetter l, BlockPos p, BlockState s, RandomSource r, Predicate<Direction> cull) {
            boards.emitQuads(out, l, p, s, r, cull);
            Direction f = s.getValue(SupplyShelfBlock.FACING), low = f.getCounterClockWise(), high = f.getClockWise();                      // its left and right as it faces north: west and east
            boolean first = !same(l, p.relative(low), f), last = !same(l, p.relative(high), f), even = ((f.getAxis() == Direction.Axis.Z ? p.getX() : p.getZ()) & 1) == 0;
            if (first || (low.getAxisDirection() == Direction.AxisDirection.NEGATIVE) == even) stand(out, "supply_shelf_post", .5f + (first ? .0475f : 0), 0, .5f, 0, false, f, l, p, s, r);
            if (last) stand(out, "supply_shelf_post", 1.4525f, 0, .5f, 0, false, f, l, p, s, r);
            if (first) stand(out, "supply_shelf_end", .502f, 0, .5f, 0, false, f, l, p, s, r);
            if (last) stand(out, "supply_shelf_end", 1.49f, 0, .5f, 0, false, f, l, p, s, r);
            if (!(l.getBlockEntityRenderData(p) instanceof byte[] on)) return;
            boolean clear = true;
            for (int i = 0; i < SupplyShelfBlock.PLACES; i++) {
                Goods g = Goods.of(on[i]);
                if (g == null) continue;
                int column = i % SupplyShelfBlock.ACROSS, row = i / SupplyShelfBlock.ACROSS % SupplyShelfBlock.DEEP, board = i / (SupplyShelfBlock.ACROSS * SupplyShelfBlock.DEEP);
                if (board == 0) clear = false;
                float a = OldPaper.roll(p.getX(), p.getY() * 32 + i, p.getZ(), 91), b = OldPaper.roll(p.getX(), p.getY() * 32 + i, p.getZ(), 92), c = OldPaper.roll(p.getX(), p.getY() * 32 + i, p.getZ(), 93);
                float yaw = (a - .5f) * (g.kind == Goods.Kind.BOX ? .3f : 1.5f) + (row == 1 ? (float) Math.PI : 0);
                boolean tip = g.kind == Goods.Kind.CAN && c < .06f;
                stand(out, (Goods.bad(on[i]) ? "bad_" : "") + g.id, SupplyShelfBlock.COLUMN[column] / 16 + (b - .5f) * .03f, SupplyShelfBlock.BOARD[board] / 16 + .0005f, SupplyShelfBlock.ROW[row] / 16 + (c - .5f) * .12f,
                        tip ? (float) Math.PI / 2 + (a - .5f) * .5f : yaw, tip, f, l, p, s, r);
            }
            if (clear && on[SupplyShelfBlock.PLACES] > 0) stand(out, "supply_shelf_junk_" + (on[SupplyShelfBlock.PLACES] - 1), .5f, 0, .5f, 0, false, f, l, p, s, r);
        }

        private static boolean same(BlockAndTintGetter l, BlockPos p, Direction f) { BlockState s = l.getBlockState(p); return s.is(SupplyShelfBlock.SHELF) && s.getValue(SupplyShelfBlock.FACING).getAxis() == f.getAxis(); }
    }
}
