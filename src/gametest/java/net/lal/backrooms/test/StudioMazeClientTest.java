package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.lal.backrooms.studio.StudioBuilder;
import net.lal.backrooms.studio.StudioConfig;
import net.lal.backrooms.studio.StudioMaze;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The redesigned Studio's maze and rooms. First without a world, over many seeds: every room reached on foot, block by block; the share of dead ends and of loops, exits, sightlines;
 * each room's main features; every object with its wall or floor; cables joined up. Then in a world: old ground joined to new, build time, a room of each kind photographed.
 */
public class StudioMazeClientTest implements FabricClientGameTest {
    private static final int S = StudioRender.S;

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static boolean through(BlockState s) {
        return s.is(StudioProps.DOOR) || s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    /** Everywhere you can walk to from a cell: feet at y, one block up or down at a time. */
    private static boolean[] walk(StudioRender R, int x0, int y0, int z0) {
        boolean[] seen = new boolean[S * S * 16];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x0, y0, z0});
        seen[(x0 * S + z0) * 16 + y0 + 2] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -1; dy--) {
                int x = c[0] + d.getStepX(), y = c[1] + dy, z = c[2] + d.getStepZ();
                if (x < 0 || z < 0 || x >= S || z >= S || y < -1 || y > 11) continue;
                int k = (x * S + z) * 16 + y + 2;
                if (seen[k] || !stands(R, x, y, z)) continue;
                if (dy == 1 && !through(R.get(c[0], c[1] + 2, c[2])) || dy == -1 && !through(R.get(x, y + 2, z))) continue;
                seen[k] = true;
                q.add(new int[]{x, y, z});
            }
        }
        return seen;
    }

    private static boolean stands(StudioRender R, int x, int y, int z) {
        return through(R.get(x, y, z)) && through(R.get(x, y + 1, z)) && !through(R.get(x, y - 1, z));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        StudioConfig cfg = new StudioConfig();
        StudioConfig.set(cfg);
        Studio.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            System.out.println("[studio-maze] " + server.computeOnServer(s -> onPaper(cfg)));
            inWorld(ctx, sp, server);
        }
    }

    private static final List<String> WRONG = new ArrayList<>();

    /** Everything that is wrong, all of it at once, rather than the first thing. */
    private static void note(boolean ok, String msg) {
        if (!ok) WRONG.add(msg);
    }

    /** (One region in four with a strange room, or there would be too few to look at.) */
    private static StudioMaze.Params every(int n) {
        StudioMaze.Params p = new StudioMaze.Params();
        p.strangeEvery = 2;
        p.level = n % 3;
        if (n % 4 == 1) p.hatch = 10;
        p.rig = n % 5 < 2;
        if (p.rig && p.level < 2) p.ladder = 6;
        return p;
    }

    private static String onPaper(StudioConfig cfg) {
        Map<Kind, Integer> kinds = new EnumMap<>(Kind.class);
        Map<String, Integer> things = new TreeMap<>(), features = new TreeMap<>();
        int regions = 90, rooms = 0, gaps = 0, dead = 0, branches = 0, extra = 0, links = 0, sight = 0, special = 0, tiles = 0, carpets = 0, cables = 0, speakers = 0, edge = 0;
        long plan = 0, render = 0;
        for (int n = 0; n < regions; n++) {
            long t0 = System.nanoTime();
            StudioMaze m = new StudioMaze(9000L + n * 77, n % 7 - 3, n % 5 - 2, every(n), n % 2 == 0 ? new int[]{5} : new int[0], null, null, new int[]{2, n % 4 == 0 ? 1 : 0, n % 9 == 0 ? 1 : 0});
            long t1 = System.nanoTime();
            StudioRender R = new StudioRender(m, cfg);
            long t2 = System.nanoTime();
            if (n >= 5) { plan += t1 - t0; render += t2 - t1; }
            String at = " (region " + n + ")";
            note(m.connected(), "the plan isn't joined up" + at);
            dead += m.deadBranches; branches += m.branches; extra += m.extra; links += m.links;
            sight = Math.max(sight, m.longestSight);
            // on foot, in blocks, from the first room
            BlockPos start = R.stand(R.rooms.get(0));
            boolean[] seen = walk(R, start.getX(), start.getY(), start.getZ());
            for (StudioRender.Room q : R.rooms) {
                BlockPos p = R.stand(q);
                String who = q.s.kind + " " + q.s.id + " at " + q.x0 + ", " + q.z0 + " step " + q.base + " " + q.features + at;
                note(p != null, "nowhere to stand in " + who);
                if (p == null) continue;
                boolean got = false;
                for (int x = q.x0; x < q.x0 + q.w && !got; x++) for (int z = q.z0; z < q.z0 + q.d && !got; z++) got = seen[(x * S + z) * 16 + q.base + 1 + 2];
                note(got, "can't be walked to: " + who);
                for (StudioRender.Gap g : q.gaps) {                                  // and every one of its ways out from inside it
                    if (g.x() >= S || g.z() >= S) continue;
                    note(seen[(g.x() * S + g.z()) * 16 + 1 + 2], "a way out you can't reach at " + g + " of " + who);
                }
                rooms++;
                gaps += q.gaps.size();
                kinds.merge(q.s.kind, 1, Integer::sum);
                for (String f : new java.util.HashSet<>(q.features)) features.merge(f, 1, Integer::sum);
                speakers += q.speakers.size();
                int miss = 0;
                for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) {
                    if (R.get(x, q.base + q.h + 1, z).is(StudioBlocks.TILE_MISSING)) miss++;
                    if (R.get(x, q.base + 1, z).is(StudioProps.CABLE)) cables++;
                }
                switch (q.s.kind) {
                    case CARPET -> { if (n % 3 == 1) carpets++; if (n % 3 == 1) tiles += miss; note(n % 3 == 0 || every(n).rig || (n % 3 == 1 ? miss >= 1 && miss <= 3 : miss == 0), miss + " tiles missing in " + who); note(R.get(p.getX(), q.base, p.getZ()).is(StudioBlocks.CARPET), "no carpet in " + who); }
                    case ANTENNA -> note(q.features.contains("partition") && q.features.contains("red window") && q.features.contains("dim window"), "an antenna hall without its partitions or windows: " + who);
                    case VHS -> note(q.speakers.size() >= 5, "a ring of only " + q.speakers.size() + ": " + who);
                    case SPEAKER -> note(q.speakers.size() >= 2, "a speaker room with " + q.speakers.size() + ": " + who);
                    case DRUM -> note(q.features.contains("drums"), "no drum kit in " + who);
                    case PIANO -> note(q.features.contains("piano"), "no piano in " + who);
                    case ECHO -> note(q.speakers.size() == 1, "an echo chamber with " + q.speakers.size() + " speakers: " + who);
                    case ARCHIVE -> note(q.features.contains("shelves"), "an archive with no shelves: " + who);
                    case REPAIR -> note(q.features.contains("bench"), "no bench in " + who);
                    case ORCHESTRA -> note(q.features.contains("orchestra"), "hardly a chair in " + who);
                    case SET -> note(q.features.contains("set") && q.features.contains("camera"), "no set, or no camera, in " + who);
                    case THEATRE -> note(q.features.contains("seats"), "hardly a seat in " + who);
                    case AIRCON -> note(q.features.contains("aircon"), "hardly an air conditioner in " + who);
                    case CLOCKS -> note(q.features.contains("clocks"), "hardly a clock in " + who);
                    case LONE -> note(q.features.contains("lone"), "no microphone in " + who);
                    case CHAIRS -> note(q.features.contains("chairs"), "hardly a chair in " + who);
                    case FOLEY -> { note(q.features.contains("trays") && q.features.contains("nowhere"), "a foley room without its trays or its door: " + who); if (q.features.contains("shoes")) things.merge("+shoes", 1, Integer::sum); }
                    case MASTER -> note(q.features.contains("monitors") && R.get(q.x0 + q.w / 2, q.base + 1, q.z0 + q.d / 2).is(StudioProps.get("mastering_chair")), "no chair in the middle, or nothing for it to face: " + who);
                    case DUPE -> note(q.features.contains("decks"), "hardly a cassette deck in " + who);
                    case RADIO -> note(q.features.contains("live") && q.features.contains("sign"), "no microphone, or no sign, in " + who);
                    case DOCK -> note(q.features.contains("shutters"), "a dock with " + R.bays.size() + " shutters: " + who);
                    case LOT -> note(q.features.contains("street"), "hardly a house on " + who);
                    case HATCH -> note(R.get(q.x0 + 3, q.base, q.z0 + 3).equals(StudioRender.LADDER), "no hatch in " + who);
                    case COPY -> {
                        int same = 0, all = 0;
                        for (int i = 0; i < 7; i++) for (int j = 0; j < (q.s.alongX ? q.d : q.w); j++) for (int y = 0; y <= q.h; y++) {
                            int x = q.x0 + (q.s.alongX ? i : j), z = q.z0 + (q.s.alongX ? j : i);
                            all++;
                            if (R.get(x, y, z).getBlock() == R.get(2 * q.x0 + q.w - 1 - x, y, 2 * q.z0 + q.d - 1 - z).getBlock()) same++;
                        }
                        note(same == all, (all - same) + " blocks of the copy are not like yours: " + who);
                        for (int i = 0; i < 7; i++) for (int j = 0; j < (q.s.alongX ? q.d : q.w); j++) {
                            int a = q.s.darkHigh ? 8 + i : i, x = q.x0 + (q.s.alongX ? a : j), z = q.z0 + (q.s.alongX ? j : a);
                            note(!seen[(x * S + z) * 16 + 3], "you can walk into the copy: " + who);
                        }
                    }
                    case LONG -> {
                        boolean ax = q.s.alongX;                                      // no lamp in the last stretch
                        int len = ax ? q.w : q.d;
                        for (int i = 0; i < 14; i++) for (int j = 0; j < (ax ? q.d : q.w); j++) {
                            int along = q.s.darkHigh ? len - 1 - i : i;
                            if (n % 3 != 2) note(R.get(q.x0 + (ax ? along : j), q.base + q.h + 1, q.z0 + (ax ? j : along)).getLightEmission() == 0, "a light at the dark end of " + who);
                        }
                        note(len >= 48 && len <= 96, "a long hall " + len + " long");
                    }
                    default -> {}
                }
                if (q.s.kind != Kind.LONG && q.s.kind != Kind.STAIR && !q.s.kind.small()) edge++;
            }
            for (int a = 0; a < 32; a++) for (int c = 0; c < 32; c++) { things.merge("node " + Math.min(0, m.owner[a][c]), 1, Integer::sum); }
            for (StudioRender.Special s : R.specials) {
                special++;
                note(seen[((s.x() + s.f().getStepX()) * S + s.z() + s.f().getStepZ()) * 16 + 3], "a door out that can't be reached at " + s + at);
            }
            if (every(n).rig) {                                                         // the Rigging: from its ladder, all of the walk
                note(R.rig != null, "no Rigging" + at);
                if (R.rig != null) {
                    java.util.Set<Long> on = new java.util.HashSet<>(), got = new java.util.HashSet<>();
                    for (int[] c : R.rig.walk) on.add(c[0] * 1000L + c[1]);
                    java.util.ArrayDeque<Long> q2 = new java.util.ArrayDeque<>();
                    for (Direction d : Direction.Plane.HORIZONTAL) { long c = (R.rig.up.getX() + d.getStepX()) * 1000L + R.rig.up.getZ() + d.getStepZ(); if (on.contains(c) && got.add(c)) q2.add(c); }
                    while (!q2.isEmpty()) { long c = q2.poll(); for (long o : new long[]{c + 1, c - 1, c + 1000, c - 1000}) if (on.contains(o) && got.add(o)) q2.add(o); }
                    note(got.size() == on.size() && on.size() > 60, "the walk is in pieces, " + got.size() + " of " + on.size() + at);
                    BlockPos u = R.rig.up;
                    for (int y = u.getY(); y <= StudioRender.WALK; y++) note(R.get(u.getX(), y, u.getZ()).is(StudioRender.LADDER.getBlock()), "a gap in the ladder at " + y + at);
                    if (every(n).ladder >= 0) {
                        note(R.rig.on != null, "no ladder on up" + at);
                        boolean near = false;
                        if (R.rig.on != null) for (Direction d : Direction.Plane.HORIZONTAL) near |= got.contains((R.rig.on.getX() + d.getStepX()) * 1000L + R.rig.on.getZ() + d.getStepZ());
                        note(near, "the ladder on up can't be reached" + at);
                    }
                    int open = 0;
                    for (StudioRender.Room q : R.rig.under) for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) if (R.get(x, q.base + q.h + 1, z).isAir() && R.get(x, 13, z).isAir()) open++;
                    note(open > 60, "only " + open + " blocks of ceiling open under it" + at);
                }
            }
            for (StudioRender.Put p : R.puts) {
                things.merge(p.name(), 1, Integer::sum);
                if (p.name().equals("nothing") || p.name().equals("locked") || p.name().equals("desk") || p.name().equals("cabinet")) continue;
                var spec = p.name().equals("switch") || p.name().equals("vent") ? null : StudioProps.spec(p.name());
                boolean onWall = spec == null || spec.group().startsWith("wall");
                if (onWall) {
                    BlockState behind = R.get(p.x() - p.f().getStepX(), p.y(), p.z() - p.f().getStepZ());
                    note(behind.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), p + " hangs on " + behind + at);
                }
                if (spec != null && (spec.group().equals("floor") || spec.group().equals("speaker") || spec.group().equals("wall0")))
                    note(!R.get(p.x(), p.y() - 1, p.z()).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(), p + " stands on nothing" + at);
                if (p.name().startsWith("outlet")) note(p.y() - (p.room() < 0 ? 0 : R.rooms.get(p.room()).base) == 1, "a socket that isn't near the floor: " + p);
                if (spec != null) for (int k = 0; k < spec.parts().size(); k++) {
                    BlockPos o = StudioProps.offset(spec.parts().get(k), p.f());
                    note(R.get(p.x() + o.getX(), p.y() + o.getY(), p.z() + o.getZ()).equals(StudioProps.state(p.name(), p.f(), k)), "part " + k + " of " + p + " is gone" + at);
                }
            }
            for (int x = 1; x < S - 1; x++) for (int z = 1; z < S - 1; z++) for (int y = 0; y <= 2; y++) {        // a cable's end always meets another's, or a speaker
                BlockState c = R.get(x, y, z);
                if (!c.is(StudioProps.CABLE)) continue;
                int ways = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (!c.getValue(StudioProps.Cable.side(d))) continue;
                    ways++;
                    BlockState o = R.get(x + d.getStepX(), y, z + d.getStepZ());
                    note(StudioProps.isSpeaker(o) || (o.is(StudioProps.CABLE) && o.getValue(StudioProps.Cable.side(d.getOpposite()))), "a cable that ends at " + o + at);
                }
                note(ways >= 2, "a loose end of cable" + at);
            }
        }
        for (String w : WRONG.subList(0, Math.min(40, WRONG.size()))) System.out.println("[studio-maze] WRONG " + w);
        double d = dead / (double) branches, l = extra / (double) links;
        String out = String.format(Locale.ROOT, "%d regions, %d rooms, %.2f ways out each, dead ends %.3f, loops %.3f, longest sightline %d, %d doors out, plan %.1f ms, blocks %.1f ms%n  kinds %s%n  features %s%n  things %s%n  speakers %d, cable %d, %.2f tiles missing a carpet room",
                regions, rooms, gaps / (double) rooms, d, l, sight, special, plan / 1e6 / (regions - 5), render / 1e6 / (regions - 5), kinds, features, things, speakers, cables, tiles / (double) carpets);
        System.out.println("[studio-maze] " + out);
        check(WRONG.isEmpty(), WRONG.size() + " things wrong, first: " + (WRONG.isEmpty() ? "" : WRONG.get(0)));
        check(d > 0.18 && d < 0.32, "dead ends " + d);
        check(l > 0.08 && l < 0.22, "loops " + l);
        check(gaps / (double) rooms < 3 && gaps / (double) rooms >= 1, "ways out of a room " + gaps / (double) rooms);
        check(sight <= cfg.sightline, "you can see " + sight + " blocks outside the long halls");
        for (Kind k : Kind.values()) check(kinds.getOrDefault(k, 0) > 0, "no " + k + " in " + regions + " regions");
        for (String f : new String[]{"stage", "well", "gallery", "mirror", "wrecked", "niche", "pillar", "ring", "window", "cage", "empty"}) check(features.getOrDefault(f, 0) > 0, "no " + f + " anywhere");
        for (String t : new String[]{"poster_sun", "on_air_lit", "outlet", "outlet_plug", "xlr", "thermostat", "fire_alarm", "whiteboard_word", "sofa", "clothes_rail", "mirror_bulbs", "cage_gate", "mic", "headphones", "foam", "antenna", "antenna_bent", "placard", "fan",
                "fan_big", "rack", "rack_full", "speaker_pole", "speaker_column", "speaker_open", "desk", "exit_sign", "extinguisher", "breaker_box", "locked", "chair", "paper"}) check(things.getOrDefault(t, 0) > 0, "no " + t + " anywhere");
        check(kinds.get(Kind.CARPET) > kinds.get(Kind.ANTENNA) * 2 && kinds.get(Kind.SPEAKER) > kinds.get(Kind.LONG) * 2 && kinds.get(Kind.VHS) < kinds.get(Kind.ANTENNA), "common rooms aren't, or rare ones are: " + kinds);
        for (String t : new String[]{"drum_kit", "grand_piano", "tape_shelf_1", "workbench", "pegboard", "podium", "music_stand", "tv_camera", "set_window", "theatre_seat_up", "ac_tower", "ac_split", "poster_air", "poster_oval", "album_wall", "guitar",
                "neon_note", "tapestry", "diffuser", "sign_studio_a", "poster_wide", "patch_bay", "light_box", "dartboard"}) check(things.getOrDefault(t, 0) > 0, "no " + t + " anywhere");
        check(features.getOrDefault("curtain", 0) > kinds.get(Kind.THEATRE) / 2, "theatres without a stage: " + features);
        check(kinds.get(Kind.CARPET) > kinds.get(Kind.THEATRE) * 4, "theatres aren't rare: " + kinds);
        // ground planned before the new rooms is made exactly as it was: the same settings saved, and nothing new in it
        String before = "3,40,0.22,0.12,1.0,32.0,25.0,30.0,4.0,5.0,1.0,3.0";
        StudioMaze.Params was = StudioMaze.Params.load(before);
        check(was.gen == 1 && StudioMaze.Params.load(new StudioMaze.Params().save()).gen == 3, "old and new plans can't be told apart");
        long h = 0;
        for (int n = 0; n < 6; n++) {
            StudioMaze m = new StudioMaze(9000L + n * 77, n % 7 - 3, n % 5 - 2, StudioMaze.Params.load(before), n % 2 == 0 ? new int[]{5} : new int[0], null, null, new int[]{2, 0, 0});
            StudioRender R = new StudioRender(m, cfg);
            for (StudioRender.Room q : R.rooms) check(q.s.kind.ordinal() <= Kind.CAGE.ordinal(), "a " + q.s.kind + " in old ground");
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) for (int y = -1; y < 12; y++) h = h * 31 + R.get(x, y, z).toString().hashCode();
        }
        check(h == 0xa2094b80b9964b04L, "ground planned before 23 Dec comes out differently: " + Long.toHexString(h));
        System.out.println("[studio-maze] old ground comes to " + Long.toHexString(h));
        // and so is ground planned between then and the three levels
        String between = "3,24,0.25,0.15,1.0,32.0,25.0,30.0,4.0,5.0,1.0,3.0,16.0,5.0,2";
        long g = 0;
        for (int n = 0; n < 12; n++) {
            StudioMaze m = new StudioMaze(9000L + n * 77, n % 7 - 3, n % 5 - 2, StudioMaze.Params.load(between), n % 2 == 0 ? new int[]{5} : new int[0], null, null, new int[]{2, 0, 0});
            StudioRender R = new StudioRender(m, cfg);
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) for (int y = -2; y < 14; y++) g = g * 31 + R.get(x, y, z).toString().hashCode();
        }
        System.out.println("[studio-maze] ground from 23 Dec comes to " + Long.toHexString(g));
        check(g == 0x20cb46020e6a365aL, "ground planned before the three levels comes out otherwise: " + Long.toHexString(g));
        check(things.get("poster_sun") < things.get("poster_gig") * 2, "the smiling sun isn't rare");
        return "ok";
    }

    private void inWorld(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        // some ground from before, then the new all round it: the old blocks stay, and nothing opens on to nothing where they meet
        String seams = server.computeOnServer(s -> {
            ServerLevel L = Studio.level(s);
            Studio.oldStyle = true;
            int oi = 40, oj = 40;
            for (int i = oi - 12; i < oi + 5; i++) for (int j = oj - 3; j < oj + 5; j++) L.getChunk(i * 2, j * 2);       // (so that making the ground itself is not counted)
            long t0 = System.nanoTime();
            for (int i = oi; i < oi + 2; i++) for (int j = oj; j < oj + 2; j++) Studio.ensure(L, i, j);
            for (int i = oi - 12; i < oi - 6; i++) for (int j = oj; j < oj + 2; j++) Studio.ensure(L, i, j);
            double was = (System.nanoTime() - t0) / 1e6 / 16;
            Studio.oldStyle = false;
            long before = hash(L, oi, oj);
            long t = System.nanoTime();
            int n = 0;
            for (int i = oi - 3; i < oi + 5; i++) for (int j = oj - 3; j < oj + 5; j++) if (!Studio.Data.get(L).has(i, j)) { Studio.ensure(L, i, j); n++; }
            double ms = (System.nanoTime() - t) / 1e6 / n;
            check(before == hash(L, oi, oj), "building beside old cells changed them");
            int doors = 0;
            for (int side = 0; side < 4; side++) for (int k = 0; k < 64; k++) for (int y = 1; y <= 4; y++) {          // just outside the old square: wall, or a door
                int x = oi * 32 + (side == 0 ? -1 : side == 1 ? 64 : k), z = oj * 32 + (side == 2 ? -1 : side == 3 ? 64 : k);
                int ix = x + (side == 0 ? 1 : side == 1 ? -1 : 0), iz = z + (side == 2 ? 1 : side == 3 ? -1 : 0);
                BlockState out = L.getBlockState(new BlockPos(x, StudioBuilder.FY + y, z)), in = L.getBlockState(new BlockPos(ix, StudioBuilder.FY + y, iz));
                if (out.is(StudioProps.DOOR)) { if (y == 1) doors++; check(in.isAir(), "a door on to an old wall"); }
                else if (in.isAir()) check(!out.isAir(), "a hole between old and new at " + x + ", " + z);
            }
            check(doors >= 4, "only " + doors + " doors between old and new");
            // on foot from an old room into the new ground
            int[] R = {oi * 32 + 16, oj * 32 + 16};
            BlockPos from = Studio.builder(L).arrival(oi, oj);
            BlockPos to = Studio.builder(L).arrival(oi - 2, oj);
            check(StudioRegions.room(L, to) != null && StudioRegions.room(L, from) == null, "arrivals are in the wrong ground");
            int steps = far(L, from, to);
            check(steps > 0, "the new ground can't be walked to from the old");
            return String.format(Locale.ROOT, "seams: %d doors, %d steps from an old room to a new one; %.1f ms a cell (%.1f before the redesign)", doors, steps, ms, was);
        });
        System.out.println("[studio-maze] " + seams);
        // one of each kind of room, from the corner that sees most of it
        ctx.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            mc.options.fov().set(75);
        });
        List<String> done = new ArrayList<>();
        for (Kind k : Kind.values()) for (int which = 0; which < (k.small() || k.strange() || k == Kind.JUNCTION ? 1 : 2); which++) {
            int w = which;
            double[] v = server.computeOnServer(s -> view(Studio.level(s), k, w));
            if (v == null) continue;
            shot(ctx, sp, server, "maze_" + k.name().toLowerCase(Locale.ROOT) + "_" + which, v[0], v[1], v[2], (float) v[3], (float) v[4]);
            done.add(k.name());
        }
        double[] hall = server.computeOnServer(s -> {
            ServerLevel L = Studio.level(s);
            StudioRender R = StudioRegions.region(L, 20, 20);
            for (StudioMaze.End e : R.maze.ends) if (e.kind() >= 1 && e.kind() <= 3) {
                Direction out = e.back() == 0 ? Direction.WEST : e.back() == 1 ? Direction.EAST : e.back() == 2 ? Direction.NORTH : Direction.SOUTH;
                int x = 20 * S + e.a() * 4 + 2, z = 20 * S + e.b() * 4 + 2;
                Studio.ensureAround(L, x, z, 1);
                return new double[]{x + 0.5 + out.getStepX() * 3, StudioBuilder.FY + 1, z + 0.5 + out.getStepZ() * 3, out.getOpposite().toYRot(), 4};
            }
            return null;
        });
        if (hall != null) shot(ctx, sp, server, "maze_dead_end", hall[0], hall[1], hall[2], (float) hall[3], (float) hall[4]);
        System.out.println("[studio-maze] photographed " + done);
        for (String thing : new String[]{"strange_room", "orchestra_hall", "television_set", "theatre"}) {
            server.runCommand("execute as @p at @s run backrooms go studio " + thing);
            Trip.arrive(ctx, server);
            ctx.waitTicks(20);
            String in = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var q = StudioRegions.room(Studio.level(s), p.blockPosition());
                return q == null ? "nowhere, at " + p.blockPosition() : q.s.kind.name();
            });
            System.out.println("[studio-maze] go studio " + thing + ": " + in);
            check(switch (thing) { case "strange_room" -> !in.startsWith("nowhere") && Kind.valueOf(in).strange(); case "orchestra_hall" -> in.equals("ORCHESTRA"); case "television_set" -> in.equals("SET"); default -> in.equals("THEATRE"); }, "go studio " + thing + " leads to " + in);
        }
    }

    private static int cfgStrange() { return StudioConfig.get().strangeRooms; }

    /** Eyes in the corner of a room of a kind, looking across it: {x, y, z, yaw, pitch}. */
    private static double[] view(ServerLevel L, Kind k, int which) {
        int nth = which;
        for (int n = 0; n < 40; n++) {
            int rx = 20 + n % 6, rz = 20 + n / 6;
            if (k.strange()) {                                                           // the nearest region with that one
                int hit = -1;
                for (int f = 0; f < 6400 && hit < 0; f++) if (StudioMaze.strange(L.getSeed() ^ 0x57D10L, 30 + f % 80, 20 + f / 80, cfgStrange()) == k) hit = f;
                if (hit < 0 || n > 0) return null;
                rx = 30 + hit % 80;
                rz = 20 + hit / 80;
            }
            StudioRender R = StudioRegions.region(L, rx, rz);
            for (StudioRender.Room q : R.rooms) {
                if (q.s.kind != k || which-- > 0) continue;
                BlockPos best = null;
                double far = -1;
                boolean lengthways = k == Kind.LONG;
                for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) {
                    if (R.room(x, z) != q || !stands(R, x, q.base + 1, z) || !R.get(x, q.base + 1, z).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) continue;
                    double d = Math.hypot(x - q.x0 - q.w / 2.0, z - q.z0 - q.d / 2.0);
                    if (lengthways) {
                        int i = q.s.alongX ? (q.s.darkHigh ? x - q.x0 : q.x0 + q.w - 1 - x) : q.s.darkHigh ? z - q.z0 : q.z0 + q.d - 1 - z, j = q.s.alongX ? z - q.z0 : x - q.x0;
                        d = 100 - i - Math.abs(j - 5);
                    }
                    if (!lengthways) d += open(R, q, x, z) * 1.5;
                    if (d > far) { far = d; best = new BlockPos(x, q.base + 1, z); }
                }
                if (best == null) continue;
                if (k == Kind.COPY) { BlockPos st = R.stand(q); best = st == null ? best : st; }
                if (k.hall() && nth == 1) best = new BlockPos(2 * q.x0 + q.w - 1 - best.getX(), best.getY(), 2 * q.z0 + q.d - 1 - best.getZ());      // (from the other end, over people's heads)
                BlockPos w = StudioRegions.world(R, best);
                Studio.ensureAround(L, w.getX(), w.getZ(), k == Kind.LONG ? 3 : 1);
                double tx = q.x0 + q.w / 2.0, tz = q.z0 + q.d / 2.0;
                float yaw = (float) Math.toDegrees(Math.atan2(-(tx - best.getX() - 0.5), tz - best.getZ() - 0.5));
                System.out.println("[studio-maze] " + k + " " + q.features + " step " + q.base + " speakers " + q.speakers.size() + " at " + w);
                return new double[]{w.getX() + 0.5, w.getY() + (k.hall() ? 4.5 : 0), w.getZ() + 0.5, yaw, k.small() ? 14 : k.hall() ? 22 : 5};
            }
        }
        return null;
    }

    /** How freely you see across a room from somewhere, at eye height: the mean of a fan of looks, and nothing right in front. */
    private static double open(StudioRender R, StudioRender.Room q, int x, int z) {
        double yaw = Math.atan2(q.z0 + q.d / 2.0 - z - 0.5, q.x0 + q.w / 2.0 - x - 0.5), sum = 0, least = 99;
        for (int a = -5; a <= 5; a++) {
            double dx = Math.cos(yaw + a * 0.13), dz = Math.sin(yaw + a * 0.13), t = 1;
            for (; t < 24; t += 0.5) {
                int px = (int) Math.floor(x + 0.5 + dx * t), pz = (int) Math.floor(z + 0.5 + dz * t);
                if (px < q.x0 || pz < q.z0 || px >= q.x0 + q.w || pz >= q.z0 + q.d || !R.get(px, q.base + 2, pz).isAir()) break;
            }
            sum += t;
            least = Math.min(least, t);
        }
        return sum / 11 + Math.min(least, 5);
    }

    private static long hash(ServerLevel L, int oi, int oj) {
        long h = 0;
        for (int x = oi * 32; x < oi * 32 + 64; x++) for (int z = oj * 32; z < oj * 32 + 64; z++) for (int y = StudioBuilder.FY - 2; y <= StudioBuilder.FY + 13; y++)
            h = h * 31 + net.minecraft.world.level.block.Block.getId(L.getBlockState(new BlockPos(x, y, z)));
        return h;
    }

    static int far(ServerLevel L, BlockPos from, BlockPos to) {
        java.util.HashMap<BlockPos, Integer> seen = new java.util.HashMap<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(from);
        seen.put(from, 0);
        while (!q.isEmpty()) {
            BlockPos c = q.poll();
            if (c.equals(to)) return seen.get(c);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -1; dy--) {
                BlockPos p = c.relative(d).above(dy);
                if (Math.abs(p.getX() - from.getX()) > 150 || Math.abs(p.getZ() - from.getZ()) > 150 || seen.containsKey(p)) continue;
                if (!through(L.getBlockState(p)) || !through(L.getBlockState(p.above())) || through(L.getBlockState(p.below()))) continue;
                seen.put(p, seen.get(c) + 1);
                q.add(p);
            }
        }
        return -1;
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name, double x, double y, double z, float yaw, float pitch) {
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.getAbilities().flying = pitch == 22;
            p.onUpdateAbilities();
            p.teleportTo(Studio.level(s), x, y, z, Set.of(), yaw, pitch, false);
        });
        ctx.waitTicks(50);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1200, 675).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }
}
