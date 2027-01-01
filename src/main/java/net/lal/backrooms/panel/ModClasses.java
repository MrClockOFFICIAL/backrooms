package net.lal.backrooms.panel;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The mod's own classes, one after another, without loading any of them: how the panel finds what there is instead of keeping lists. */
final class ModClasses {
    private ModClasses() {}

    /** This reads a couple of thousand small files: not on the server's thread. (What's only for the game's screen, and mixins, are passed over.) */
    static void each(Consumer<ClassModel> go) {
        var roots = new java.util.LinkedHashSet<Path>(FabricLoader.getInstance().getModContainer(BackroomsMod.MOD_ID).orElseThrow().getRootPaths());
        if (roots.stream().noneMatch(r -> Files.isDirectory(r.resolve("net/lal/backrooms")))) try {                // (run from its source, classes and data are in two folders)
            roots.add(Path.of(BackroomsMod.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (java.net.URISyntaxException | RuntimeException e) { BackroomsMod.LOGGER.warn("[panel] can't find the mod's classes: {}", e.toString()); }
        for (Path root : roots) {
            Path from = root.resolve("net/lal/backrooms");
            if (!Files.isDirectory(from)) continue;
            try (var files = Files.walk(from)) {
                for (Path f : files.filter(q -> q.toString().endsWith(".class") && !q.toString().contains("client") && !q.toString().contains("mixin")).toList()) go.accept(ClassFile.of().parse(Files.readAllBytes(f)));
            } catch (IOException e) { BackroomsMod.LOGGER.warn("[panel] can't look through the mod: {}", e.toString()); }
        }
    }
}
