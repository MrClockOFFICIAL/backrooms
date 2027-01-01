package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * The papers each player has read, kept with them (through death too): the stories they've found parts of, and how far
 * through each they are. Shown by /backrooms papers.
 */
public final class Papers {
    private Papers() {}

    public static final AttachmentType<List<Integer>> READ = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "papers_read"),
            b -> b.persistent(Codec.INT.listOf()).initializer(List::of).copyOnDeath());

    public static List<Integer> read(ServerPlayer p) {
        List<Integer> v = p.getAttached(READ);
        return v == null ? List.of() : v;
    }

    public static boolean hasRead(ServerPlayer p, int doc) {
        return read(p).contains(doc);
    }

    /** They've opened this paper: remember it, and the first time, tell them where it fits. */
    public static void opened(ServerPlayer p, int doc) {
        if (doc < Lore.FIRST || hasRead(p, doc)) return;
        List<Integer> v = new ArrayList<>(read(p));
        v.add(doc);
        p.setAttached(READ, List.copyOf(v));
        if (doc >= CellReports.FIRST) return;                                    // (a report on something in a cell isn't one of the papers)
        net.lal.backrooms.momo.mind.Bonds.event(p, "read_paper");
        net.lal.backrooms.achieve.Sets.read(p, doc);
        String series = Lore.seriesOf(doc);
        if (series != null) {
            List<Integer> parts = Lore.SERIES.get(series);
            long have = parts.stream().filter(v::contains).count();
            p.sendOverlayMessage(Component.literal(series + ": part " + (parts.indexOf(doc) + 1) + " of " + parts.size()
                    + (have == parts.size() ? ". You have the whole story." : " (" + have + " of " + parts.size() + " found)")).withStyle(ChatFormatting.GOLD));
        } else {
            long have = v.stream().filter(d -> d >= Lore.FIRST).count();
            p.sendOverlayMessage(Component.literal("A new paper (" + have + " of " + Lore.count() + " read)").withStyle(ChatFormatting.GRAY));
        }
    }

    /** What /backrooms papers says: how many read, each story's progress, and what's left on each level. */
    public static Component summary(ServerPlayer p) {
        List<Integer> v = read(p);
        long total = v.stream().filter(d -> d >= Lore.FIRST).count();
        MutableComponent out = Component.literal("=== Papers: " + total + " of " + Lore.count() + " read ===").withStyle(ChatFormatting.GOLD);
        out.append(Component.literal("\nStories:").withStyle(ChatFormatting.YELLOW));
        for (Map.Entry<String, List<Integer>> e : Lore.SERIES.entrySet()) {
            long have = e.getValue().stream().filter(v::contains).count();
            StringBuilder marks = new StringBuilder();
            for (int d : e.getValue()) marks.append(v.contains(d) ? "■" : "□");
            out.append(Component.literal("\n  " + (have == 0 ? "???" : e.getKey()) + "  " + marks + "  " + have + "/" + e.getValue().size())
                    .withStyle(have == e.getValue().size() ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        }
        Map<String, int[]> places = new TreeMap<>();
        for (int i = 0; i < Lore.count(); i++) {
            String at = Lore.placeOf(Lore.FIRST + i);
            int[] c = places.computeIfAbsent(at.startsWith("shop_") ? "shop" : at, k -> new int[2]);
            c[1]++;
            if (v.contains(Lore.FIRST + i)) c[0]++;
        }
        out.append(Component.literal("\nFound on each level:").withStyle(ChatFormatting.YELLOW));
        for (var e : places.entrySet())
            out.append(Component.literal("\n  " + (hidden(e.getKey()) && e.getValue()[0] == 0 ? "???" : placeName(e.getKey())) + ": " + e.getValue()[0] + "/" + e.getValue()[1]).withStyle(ChatFormatting.WHITE));
        return out;
    }

    /** Places nobody is told about: "???" until you've read something from there. */
    private static boolean hidden(String place) {
        return switch (place) {
            case Lore.COLLECTIVE, Lore.LATTICE, Lore.CLOCK, Lore.WATER, Lore.BASEMENT, "shop" -> true;
            default -> false;
        };
    }

    static String placeName(String place) {
        return switch (place) {
            case Lore.LEVEL0 -> "Level 0";
            case Lore.MILL -> "The Fisher Mill";
            case Lore.POTHOLES -> "The Potholes";
            case Lore.LEVEL1 -> "The Parking Lot";
            case Lore.POOLS -> "The Poolrooms";
            case Lore.MOTION -> "Motion";
            case Lore.DREAM -> "The Dreamworld";
            case Lore.STUDIO -> "The Abandoned Studio";
            case Lore.OFFICES -> "The Office Floors";
            case Lore.HOME -> "Liminal Home";
            case Lore.STAIR -> "Level 9223372036854775807";
            case Lore.COLLECTIVE -> "The Collective";
            case Lore.LATTICE -> "The Lattice";
            case Lore.CLOCK -> "The Clock Dimension";
            case Lore.WATER -> "Water Damage";
            case Lore.BASEMENT -> "The Basement";
            case "shop" -> "The End Is Near";
            case Lore.FUN -> net.lal.backrooms.fun.Fun.NAME;
            case Lore.PIPES -> net.lal.backrooms.pipes.PipeFind.NAME;
            case Lore.CAMP -> "Camps";
            default -> place;
        };
    }

    public static void init() {}
}
