package net.lal.backrooms.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.studio.StudioTapes;
import net.minecraft.util.RandomSource;

/** A private build (gradle's -PprivateTapes) puts its music in the Studio's tapes folder, and it is found there on cassettes; an ordinary build brings none. */
public class PackedTapesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        Path in = FabricLoader.getInstance().getModContainer("backrooms").flatMap(m -> m.findPath(StudioTapes.PACKED)).orElse(null);
        if (in == null) { System.out.println("[packed] an ordinary build: no music in it"); return; }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create(); var files = Files.list(in)) {
            sp.getConnection().waitForChunksRender();
            List<Path> all = files.toList();
            for (int t = 0; t < 60 && StudioTapes.found().tapes().size() < all.size(); t++) ctx.waitTicks(5);
            var f = StudioTapes.found();
            for (var t : f.tapes()) System.out.println("[packed] " + t.artist() + " - " + t.title() + ", " + t.file().seconds() + " s");
            if (f.tapes().size() < all.size() || !f.skipped().isEmpty()) throw new AssertionError(all.size() + " packed, " + f.tapes().size() + " found, not used: " + f.skipped());
            for (Path p : all) if (Files.mismatch(p, StudioTapes.folder().resolve(p.getFileName().toString())) != -1) throw new AssertionError(p + " came out different");
            RandomSource r = RandomSource.create(4);
            int mine = 0;
            for (int n = 0; n < 2000; n++) if ("found".equals(Cassettes.tapeOf(StudioTapes.roll(r)).service())) mine++;
            System.out.println("[packed] " + mine + " of 2000 cassettes in the Studio have it");
            if (mine < 800 || mine > 1200) throw new AssertionError("not about half: " + mine);
        } catch (java.io.IOException e) { throw new AssertionError(e); }
    }
}
