package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioDock;
import net.lal.backrooms.studio.StudioFigure;
import net.lal.backrooms.studio.StudioLevels;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.lal.backrooms.studio.StudioNoise;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioRegions;
import net.lal.backrooms.studio.StudioRender;
import net.lal.backrooms.studio.StudioVisitors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What the Studio's newer rooms do: steps that come back, the live microphone, lamps, tape decks, the shutters and the one that leads elsewhere, and who looks up at the Rigging. */
public class StudioWorkingRoomsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    private record Found(StudioRender R, StudioRender.Room q) {}

    private static Found find(ServerLevel L, int level, Predicate<Found> want) {
        for (int n = 0; n < 300; n++) {
            StudioRender R = StudioRegions.region(L, level, 40 + n % 16, 40 + n / 16);
            for (StudioRender.Room q : R.rooms) if (want.test(new Found(R, q))) return new Found(R, q);
        }
        return null;
    }

    private static BlockPos at(StudioRender R, int x, int y, int z) {
        return StudioRegions.world(R, new BlockPos(x, y, z));
    }

    private static void use(ServerLevel L, ServerPlayer p, BlockPos b) {
        L.getBlockState(b).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
    }

    private static BlockPos put(StudioRender R, StudioRender.Room q, String name) {
        for (StudioRender.Put s : R.puts) if (s.room() == q.s.id && s.name().equals(name)) return at(R, s.x(), s.y(), s.z());
        return null;
    }

    private static void go(ClientGameTestContext ctx, TestSingleplayerContext sp, Found f, double x, double y, double z, float yaw, float pitch) {
        sp.getServer().runOnServer(s -> {
            ServerLevel L = Studio.level(s);
            BlockPos b = at(f.R, (int) x, 0, (int) z);
            Studio.ensureAround(L, f.R.level, b.getX(), b.getZ(), 1);
            me(s).teleportTo(L, b.getX() + 0.5, StudioLevels.floor(f.R.level) + y, b.getZ() + 0.5, Set.of(), yaw, pitch, true);
        });
        ctx.waitTicks(30);
        sp.getConnection().waitForChunksRender();
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> me(s).setGameMode(GameType.CREATIVE));

            // --- a foley room: every step comes back, a second late
            Found foley = server.computeOnServer(s -> find(Studio.level(s), 1, f -> f.q.s.kind == Kind.FOLEY));
            go(ctx, sp, foley, foley.q.x0 + foley.q.w / 2, foley.q.base + 1, foley.q.z0 + foley.q.d / 2, 0, 20);
            int before = StudioNoise.stepsBack;
            for (int k = 0; k < 4; k++) {
                boolean on = k % 2 == 0;
                ctx.getInput().holdKeyFor(o -> on ? o.keyUp : o.keyDown, 12);
            }
            int early = StudioNoise.stepsBack - before;
            ctx.waitTicks(40);
            int back = StudioNoise.stepsBack - before;
            check(back >= 3, "only " + back + " steps came back");
            ctx.waitTicks(40);
            check(StudioNoise.stepsBack - before == back, "the copies are copied");
            System.out.println("[studio-rooms] steps back " + early + " then " + back);

            // --- a radio booth: nothing while the sign is off; with it lit, the speakers near, and the Still Lifes come
            Found radio = server.computeOnServer(s -> find(Studio.level(s), 1, f -> f.q.s.kind == Kind.RADIO && f.q.w > 5 && f.q.d > 5));
            StudioNoise.sign = 0;
            go(ctx, sp, radio, radio.q.x0 + 2, radio.q.base + 1, radio.q.z0 + 2, 0, 10);
            ctx.waitTicks(15);
            int sent = StudioNoise.broadcast;
            noise(sp);
            check(StudioNoise.broadcast == sent, "it goes out with the sign off");
            StudioNoise.sign = 1;
            ctx.waitTicks(15);
            String lit = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                BlockPos b = put(radio.R, radio.q, "on_air");
                if (b == null) return "no sign";
                if (!L.getBlockState(b).is(StudioProps.get("on_air_lit"))) return "the sign is " + L.getBlockState(b);
                for (Direction d : Direction.Plane.HORIZONTAL) for (int k = 8; k > 4; k--) {                         // one to hear it, out in whatever is next door
                    BlockPos o = BlockPos.containing(me(s).position()).relative(d, k * 2);
                    if (!L.getBlockState(o).isAir() || !L.getBlockState(o.above()).isAir()) continue;
                    StillLifeEntity e = net.lal.backrooms.stilllife.StillLives.TYPE.create(L, EntitySpawnReason.COMMAND);
                    e.snapTo(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
                    L.addFreshEntity(e);
                    return null;
                }
                return "nowhere for it";
            });
            check(lit == null, "radio: " + lit);
            ctx.waitTicks(5);
            int called = StudioNoise.called;
            noise(sp);
            check(StudioNoise.broadcast > sent, "nothing goes out");
            check(StudioNoise.called > called, "nobody comes");
            ctx.takeScreenshot("room_radio_live");
            StudioNoise.sign = 0;
            ctx.waitTicks(15);
            check(server.computeOnServer(s -> Studio.level(s).getBlockState(put(radio.R, radio.q, "on_air")).is(StudioProps.get("on_air"))), "the sign stays lit");
            StudioNoise.sign = -1;

            // --- the lighting store: a lamp on, and off again
            Found lamps = server.computeOnServer(s -> find(Studio.level(s), 1, f -> f.q.s.kind == Kind.LAMPS));
            go(ctx, sp, lamps, lamps.q.x0 + lamps.q.w / 2, lamps.q.base + 1, lamps.q.z0 + lamps.q.d / 2, 0, 10);
            String lamp = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                int n = 0;
                for (StudioRender.Put q : lamps.R.puts) {
                    if (q.room() != lamps.q.s.id || !q.name().startsWith("lamp_rack") && !q.name().startsWith("stage_lamp")) continue;
                    boolean on = q.name().endsWith("_on");
                    String base = q.name().replace("_on", "");
                    BlockPos b = at(lamps.R, q.x(), q.y(), q.z());
                    if (!L.getBlockState(b).is(StudioProps.get(q.name()))) return q + " is " + L.getBlockState(b);
                    use(L, me(s), b.above());                                                                          // by its top, as you would
                    if (!L.getBlockState(b).is(StudioProps.get(on ? base : base + "_on")) || !L.getBlockState(b.above()).is(StudioProps.get(on ? base : base + "_on"))) return q + " does not switch";
                    if (n++ == 3) { use(L, me(s), b); if (!L.getBlockState(b).is(StudioProps.get(q.name()))) return q + " does not switch back"; }
                }
                return n > 5 ? null : "only " + n + " lamps";
            });
            check(lamp == null, "lamps: " + lamp);
            ctx.waitTicks(10);
            ctx.takeScreenshot("room_lamps_on");

            // --- tape decks have a tape in them, now and then
            Found dupe = server.computeOnServer(s -> find(Studio.level(s), 1, f -> f.q.s.kind == Kind.DUPE && f.q.w * f.q.d > 100));
            go(ctx, sp, dupe, dupe.q.x0 + dupe.q.w / 2, dupe.q.base + 1, dupe.q.z0 + dupe.q.d / 2, 0, 10);
            int[] tapes = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                int n = 0, got = 0;
                for (StudioRender.Put q : dupe.R.puts) if (q.room() == dupe.q.s.id && q.name().startsWith("deck_wall")) {
                    me(s).getInventory().clearContent();
                    use(L, me(s), at(dupe.R, q.x(), q.y(), q.z()));
                    n++;
                    if (!me(s).getInventory().isEmpty()) got++;
                }
                return new int[]{n, got};
            });
            System.out.println("[studio-rooms] tapes in " + tapes[1] + " of " + tapes[0] + " decks");
            check(tapes[0] > 15 && tapes[1] < tapes[0] / 5, "tapes in " + tapes[1] + " of " + tapes[0]);

            // --- the mastering suite: nothing to hear
            Found master = server.computeOnServer(s -> find(Studio.level(s), 1, f -> f.q.s.kind == Kind.MASTER));
            go(ctx, sp, master, master.q.x0 + master.q.w / 2 + 2, master.q.base + 1, master.q.z0 + master.q.d / 2 + 2, 0, 0);
            ctx.waitTicks(120);
            String on = ctx.computeOnClient(mc -> net.lal.backrooms.client.LevelAmbience.studioOn());
            check(on.isEmpty(), "in the mastering suite: " + on);

            // --- behind the backlot's houses, and the foley room's shoes
            Found lot = server.computeOnServer(s -> find(Studio.level(s), 1, f -> f.q.s.kind == Kind.LOT));
            boolean ax = lot.q.w > lot.q.d;
            go(ctx, sp, lot, lot.q.x0 + 2, lot.q.base + 2, lot.q.z0 + 2, ax ? -72 : -18, 0);
            ctx.takeScreenshot("room_lot_behind");
            StudioRender.Put shoe = foley.R.puts.stream().filter(q -> q.room() == foley.q.s.id && q.name().startsWith("shoes")).findFirst().orElse(null);
            if (shoe != null) {
                go(ctx, sp, foley, shoe.x() + shoe.f().getStepX() * 3, foley.q.base + 1, shoe.z() + shoe.f().getStepZ() * 3, shoe.f().getOpposite().toYRot(), 28);
                ctx.takeScreenshot("room_foley_shoes");
            }

            // --- the shutters
            Found[] docks = server.computeOnServer(s -> new Found[]{find(Studio.level(s), 1, f -> f.q.s.kind == Kind.DOCK && f.R.bays.stream().anyMatch(b -> b.what() == 2) && f.R.bays.stream().anyMatch(b -> b.what() == 1))});
            Found dock = docks[0];
            check(dock != null, "no dock with one that leads anywhere");
            for (int what = 0; what < 3; what++) {
                int w = what;
                StudioRender.Bay b = dock.R.bays.stream().filter(q -> q.what() == w).findFirst().orElseThrow();
                Direction f = b.f();
                go(ctx, sp, dock, b.x() + f.getStepX() * 6, 1, b.z() + f.getStepZ() * 6, f.getOpposite().toYRot(), 0);
                if (w == 0) ctx.takeScreenshot("room_dock_shut");
                boolean open = server.computeOnServer(s -> {
                    BlockPos in = at(dock.R, b.x() + f.getStepX() * 2, 1, b.z() + f.getStepZ() * 2);
                    use(Studio.level(s), me(s), in.above());
                    return Studio.level(s).getBlockState(in).isAir() && Studio.level(s).getBlockState(in.above()).isAir();
                });
                check(open == (w > 0), "bay " + b + (open ? " opens" : " stays shut"));
                ctx.waitTicks(10);
                ctx.takeScreenshot("room_dock_bay" + w);
                if (w < 2) continue;
                for (int k = 0; k < 40; k++) ctx.waitTicks(5);                                                     // (the other end is made meanwhile)
                int gone = StudioDock.gone;
                Vec3 from = server.computeOnServer(s -> me(s).position());
                ctx.getInput().holdKeyFor(o -> o.keyUp, 40);
                ctx.waitTicks(10);
                Vec3 to = server.computeOnServer(s -> me(s).position());
                check(StudioDock.gone == gone + 1 && to.distanceTo(from) > 128, "nothing happens in it: " + from + " to " + to + ", " + (StudioDock.gone - gone));
                String where = server.computeOnServer(s -> { StudioRender.Room q = StudioRegions.room(Studio.level(s), me(s).blockPosition()); return q == null ? "nowhere" : q.s.kind + ""; });
                check(where.equals("DOCK"), "it comes out in " + where);
                ctx.takeScreenshot("room_dock_elsewhere_in");
                ctx.getInput().holdKeyFor(o -> o.keyDown, 45);                                                     // out backwards, and in again
                ctx.waitTicks(10);
                Vec3 out = server.computeOnServer(s -> me(s).position());
                check(out.distanceTo(to) > 2 && out.distanceTo(to) < 20, "no way out of the other bay: " + to + " to " + out);
                ctx.takeScreenshot("room_dock_elsewhere");
                ctx.getInput().holdKeyFor(o -> o.keyUp, 45);
                ctx.waitTicks(10);
                Vec3 again = server.computeOnServer(s -> me(s).position());
                check(again.distanceTo(from) > 100, "it takes you back");
                System.out.println("[studio-rooms] shutter: " + from + " > " + to + " > " + again);
            }

            // --- somebody looks up
            Found rig = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                for (int n = 0; n < 60; n++) { StudioRender R = StudioRegions.region(L, 1, 40 + n % 8, 40 + n / 8); if (R.rig != null && R.rig.under.size() > 1) return new Found(R, null); }
                return null;
            });
            StudioVisitors.force = StudioFigure.LOOKING;
            boolean seen = false;
            List<int[]> walk = rig.R.rig.walk;
            for (int k = 0; k < walk.size() && !seen; k += 9) {
                int[] c = walk.get(k);
                go(ctx, sp, rig, c[0], StudioRender.WALK + 1, c[1], 0, -80);                                        // not looking down, while they come
                seen = server.computeOnServer(s -> StudioVisitors.figure(me(s)) != null);
            }
            check(seen, "nobody is ever down there: " + StudioVisitors.why + ", " + rig.R.rig.under + ", " + walk.size() + " of walk");
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                Vec3 d = StudioVisitors.figure(p).position().add(0, 1.8, 0).subtract(p.getEyePosition());
                p.teleportTo(Studio.level(s), p.getX(), p.getY(), p.getZ(), Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))), true);
            });
            int fov = ctx.computeOnClient(mc -> mc.options.fov().get());
            ctx.runOnClient(mc -> mc.options.fov().set(30));
            ctx.waitTicks(12);
            ctx.takeScreenshot("rigging_looking_up");
            ctx.runOnClient(mc -> mc.options.fov().set(fov));
            check(server.computeOnServer(s -> StudioVisitors.figure(me(s)) != null), "gone before you have seen them: " + StudioVisitors.went);
            server.runOnServer(s -> me(s).teleportTo(Studio.level(s), me(s).getX(), me(s).getY(), me(s).getZ(), Set.of(), me(s).getYRot() + 180, -20, true));
            ctx.waitTicks(15);
            check(server.computeOnServer(s -> StudioVisitors.figure(me(s)) == null) && StudioVisitors.went.equals("looked away"), "still there: " + StudioVisitors.went);
        } finally {
            StudioNoise.sign = -1;
            StudioVisitors.force = -1;
        }
    }

    /** A noise where the player is: what a block breaking makes. */
    private static void noise(TestSingleplayerContext sp) {
        sp.getServer().runOnServer(s -> {
            ServerPlayer p = me(s);
            Studio.level(s).playSound(p, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.WOODEN_TRAPDOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
        });
    }
}
