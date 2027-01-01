package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Locator;
import net.lal.backrooms.Strata;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.offices.Offices;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioLevels;
import net.lal.backrooms.studio.StudioRegions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/** What the two locate tests share: every suggested thing of a level is found, is built where it says, is what it says, and has room to stand. */
final class LocateAll {
    private LocateAll() {}

    /** Things that are only written down once something is built (or that a world may have none of near by): missing is not a failure. */
    private static final List<String> MAY_MISS = List.of("way_in", "stairwell_up", "hatch_up", "lift", "hole", "manhole", "walkway", "plant_rooms", "service_tunnels", "undercroft", "dark_deep", "deep_basin", "stairs_to_nowhere", "iron_door", "rotten_patch", "your_room");

    static void run(ClientGameTestContext ctx, List<String> levels) {
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        List<String> bad = new ArrayList<>();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String level : levels) {
                List<String> all = Locator.things(level, false);
                if (all.stream().distinct().count() != all.size()) bad.add(level + ": a word twice");
                for (String secret : List.of("front_door", "glass_floor", "hollow_suburb", "red_street", "exit", "lodger")) if (all.contains(secret)) bad.add(level + " suggests " + secret);
                for (String t : all) {
                    String said = server.computeOnServer(s -> one(s, level, t));
                    System.out.println("[locate] " + level + " " + t + ": " + said);
                    if (said.startsWith("BAD") || said.startsWith("none") && !MAY_MISS.contains(t)) bad.add(level + " " + t + ": " + said);
                    ctx.waitTicks(1);
                }
            }
        }
        if (!bad.isEmpty()) throw new AssertionError(bad.size() + " wrong: " + String.join(" | ", bad));
    }

    private static String one(MinecraftServer s, String level, String t) {
        Locator.Lvl lv = Locator.level(level);
        BlockPos from = switch (level) { case "poolrooms" -> new BlockPos(40, 160, 40); case "studio" -> new BlockPos(40, Strata.STUDIO_FLOOR + 1, 40); case "offices" -> new BlockPos(40, Offices.y(2) + 1, 40);
            case "liminal_home" -> new BlockPos(40, Home.y(net.lal.backrooms.home.HomePlan.GROUND) + 1, 40); case "basement" -> new BlockPos(40, Strata.BASEMENT_FLOOR + 1, 40); case "water_damage" -> new BlockPos(40, Strata.WATER_FLOOR + 1, 40); default -> new BlockPos(10, 65, 10); };
        long a = System.nanoTime();
        List<Locator.Place> l = Locator.findThing(s, level, t, lv.dim(), from);
        long b = System.nanoTime();
        if (l.isEmpty()) return "none in " + (b - a) / 1_000_000 + " ms";
        Locator.Place f = l.get(0);
        if (t.equals("way_in") || f.go() != null && !f.dim().equals(Poolrooms.KEY)) return "ok (" + f.what() + ")";
        ServerLevel L = s.getLevel(f.dim());
        String name = "";
        if (level.equals("poolrooms")) Poolrooms.ensureAt(L, f.pos());
        if (level.equals("liminal_home")) Home.ensureAt(L, f.pos());
        if (level.equals("offices") && Strata.at(f.pos().getY()) == Strata.OFFICES) Offices.ensureAt(L, f.pos());
        if (level.equals("studio")) Studio.ensureAround(L, StudioLevels.of(f.pos().getY()), f.pos().getX(), f.pos().getZ(), 0);
        BlockPos at = Locator.settle(L, level, f.pos());
        long c = System.nanoTime();
        String time = " " + (b - a) / 1_000_000 + " + " + (c - b) / 1_000_000 + " ms, " + (int) Math.sqrt(f.pos().distSqr(from)) + " blocks";
        if (!L.getBlockState(at).getCollisionShape(L, at).isEmpty() || !L.getBlockState(at.above()).getCollisionShape(L, at.above()).isEmpty())
            return "BAD no room to stand at " + at + ": " + L.getBlockState(at).getBlock() + " / " + L.getBlockState(at.above()).getBlock() + time;
        if (L.getBlockState(at).getFluidState().isEmpty() && L.getBlockState(at.below()).getCollisionShape(L, at.below()).isEmpty() && L.getBlockState(at.below(2)).getCollisionShape(L, at.below(2)).isEmpty()) return "BAD nothing underfoot at " + at + time;
        switch (level) {
            case "poolrooms" -> {
                name = Poolrooms.areaOf(L, at);
                String flat = name.toLowerCase(java.util.Locale.ROOT).replace("'", "").replace(' ', '_');
                boolean older = net.lal.backrooms.pools.DeckFloors.THINGS.contains(t);
                String want = t.equals("undercroft_floor") ? "undercroft" : t.equals("deep_floor") ? "the_deep" : t;
                if (!older && !flat.contains(want)) return "BAD it is " + name + " at " + at + time;
            }
            case "studio" -> {
                StudioRegions.ROOMS.forEach((w, k) -> {});
                var q = StudioRegions.room(L, at);
                if (StudioRegions.ROOMS.containsKey(t) && (q == null || q.s.kind != StudioRegions.ROOMS.get(t))) return "BAD it is " + (q == null ? "no room" : q.s.kind) + " at " + at + time;
                name = q == null ? "" : q.s.kind.name();
            }
            case "offices" -> name = Strata.at(at.getY()) == Strata.OFFICES ? Offices.where(L, at) : "";
            case "liminal_home" -> name = Home.where(L, at);
            case "basement" -> name = net.lal.backrooms.layers.LayerPlaces.basement(L, at);
            case "parking_lot" -> {
                int C = net.lal.backrooms.level1.Level1Builder.CELL * 3;
                if (t.equals("pipe_area")) { if (!net.lal.backrooms.level1.Level1.builder(L).pipes(Math.floorDiv(at.getX(), C), Math.floorDiv(at.getZ(), C))) return "BAD no Pipe Area there" + time; }
                else if (Locator.SECTORS.contains(t)) { if (net.lal.backrooms.level1.Level1.sector(L, at.getX(), at.getZ()) != Locator.SECTORS.indexOf(t)) return "BAD wrong sector" + time; }
                else if (Locator.SETTLEMENTS.contains(t)) { var base = net.lal.backrooms.level1.halls.Bases.of(L).at(at.getX(), at.getY(), at.getZ(), 12); if (base == null || base.group() != Locator.SETTLEMENTS.indexOf(t)) return "BAD it is " + base + " at " + at + time; }
                else {                                                               // (from right beside it, the nearest there is should be there)
                    net.lal.backrooms.level1.Level1.buildAround(L, (int) (at.getX()), (int) (at.getZ()), 0);
                    String want = t.equals("corridors") ? "hall_push_door" : t.equals("lift") ? "lift_door" : t.equals("cloth") ? "hall_cloth" : "crate";
                    boolean there = false;
                    for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, -1, -6), at.offset(6, 4, 6))) there |= net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(L.getBlockState(q).getBlock()).getPath().contains(want);
                    if (!there) return "BAD no " + want + " near " + at + time;
                } }
            default -> { }
        }
        return "ok " + name + " " + at.toShortString() + time;
    }
}
