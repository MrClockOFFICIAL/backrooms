package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Locator;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaDen;
import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.rdd.Lore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.RandomSource;

/** /backrooms locate always finds somewhere; Momo and Oosna fight when near; Momo kills passive mobs; Lattice papers exist. */
public class LocateRivalryClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p resistance 99999 255 true");

            // ---- papers
            List<ItemStack> got = new ArrayList<>();
            server.computeOnServer(s -> { Lore.pick(Lore.LATTICE, RandomSource.create(1), got); return 0; });
            check(got.size() == 1, "Lore.pick(lattice) found no paper");
            System.out.println("[locate] papers total " + server.computeOnServer(s -> Lore.count()));

            // ---- named places: always an answer, even before anything is built
            for (String w : new String[]{"oosna", "oosna_entrance", "momo_den"}) {
                List<Locator.Place> pl = server.computeOnServer(s -> Locator.find(s, w, BackroomsDims.LEVEL0, BlockPos.ZERO));
                System.out.println("[locate] " + w + " -> " + pl);
                check(!pl.isEmpty(), "locate " + w + " found nothing");
            }
            BlockPos door = server.computeOnServer(s -> OosnaDen.doorSpot(Lattice.level(s).getSeed()));
            check(server.computeOnServer(s -> Locator.find(s, "oosna", BackroomsDims.LEVEL0, BlockPos.ZERO)).getFirst().pos().equals(door), "oosna locate is not the den door");

            // ---- the seek-ahead: in Level 0, nothing recorded, it builds outward until a crawl hole is written down
            server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 25);
                BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
                return 0;
            });
            ctx.waitTicks(60);
            int before = server.computeOnServer(s -> Landmarks.get(s).all("crawl_hole").size() + Landmarks.get(s).all("torn_wall").size());
            boolean started = server.computeOnServer(s -> Locator.startSeek(s.getPlayerList().getPlayers().get(0)));
            check(started, "seek did not start in Level 0");
            int after = before;
            for (int t = 0; t < 120 && after == before; t++) {
                ctx.waitTicks(40);
                after = server.computeOnServer(s -> Landmarks.get(s).all("crawl_hole").size() + Landmarks.get(s).all("torn_wall").size());
            }
            System.out.println("[locate] ways into the mill recorded: " + before + " -> " + after);
            check(after > before, "the seek never produced a way into the mill");

            // ---- Momo hunts a passive mob (on open ground: fourteen clear blocks to the east, so a wall can't hide the pig; both start well over
            //      five blocks from the player, because a stalking Momo who finds herself nearer than that, unseen, leaves at once)
            boolean open = server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                for (int t = 0; t < 3000; t++) {
                    BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 25);
                    boolean clear = true;
                    for (int dx = 0; dx <= 14 && clear; dx++)
                        for (int dz = -1; dz <= 1 && clear; dz++)
                            clear = L0.getBlockState(at.offset(dx, 0, dz)).getCollisionShape(L0, at.offset(dx, 0, dz)).isEmpty() && L0.getBlockState(at.offset(dx, 1, dz)).getCollisionShape(L0, at.offset(dx, 1, dz)).isEmpty()
                                    && !L0.getBlockState(at.offset(dx, -1, dz)).isAir();
                    if (clear) { BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0); return true; }
                }
                return false;
            });
            check(open, "no open ground for the pig");
            // (wait until the ground there ticks: just after a jump across the level nothing on it moves, she least of all)
            boolean ticking = false;
            for (int t = 0; t < 60 && !ticking; t++) {
                ctx.waitTicks(20);
                ticking = server.computeOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    ServerLevel L0 = (ServerLevel) p.level();
                    return L0.isPositionEntityTicking(p.blockPosition()) && L0.isPositionEntityTicking(p.blockPosition().east(14));
                });
                if (ticking) System.out.println("[rival] the ground ticks after " + (t + 1) * 20 + " ticks");
            }
            check(ticking, "the ground never started to tick");
            // (first: put down four blocks away, out of sight, she does not stay to hunt anything)
            MomoEntity[] near = new MomoEntity[1];
            server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                near[0] = MomoEntities.MOMO.create(L0, EntitySpawnReason.COMMAND);
                near[0].snapTo(p.getX() + 4, p.getY(), p.getZ(), 90, 0);
                L0.addFreshEntity(near[0]);
                near[0].begin(p, net.lal.backrooms.momo.ai.MomoState.STALKING);
                return 0;
            });
            ctx.waitTicks(30);
            System.out.println("[rival] four blocks away: " + server.computeOnServer(s -> {
                String r = "outcome " + near[0].outcome + ", state " + near[0].brainState() + ", removed " + near[0].isRemoved();
                near[0].discard();
                return r;
            }));
            server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos b = p.blockPosition();
                MomoEntity m = MomoEntities.MOMO.create(L0, EntitySpawnReason.COMMAND);
                m.snapTo(b.getX() + 13.5, b.getY(), b.getZ() + 0.5, 90, 0);
                L0.addFreshEntity(m);
                m.begin(p, net.lal.backrooms.momo.ai.MomoState.STALKING);
                near[0] = m;
                return 0;
            });
            server.runCommand("execute as @p at @p run summon minecraft:pig ~9 ~ ~ {NoAI:1b}");
            ctx.waitTicks(20);
            System.out.println("[rival] after spawn: " + server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                StringBuilder sb = new StringBuilder();
                for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(p.blockPosition()).inflate(40)))
                    sb.append(e.getType().toShortString()).append("@").append((int) e.distanceTo(p)).append(" hp=").append(((net.minecraft.world.entity.LivingEntity) e).getHealth()).append(" prey=").append(net.lal.backrooms.momo.MomoRivalry.isPrey(e)).append("; ");
                return sb.toString();
            }));
            for (int t = 0; t < 18; t++) {
                ctx.waitTicks(10);
                System.out.println("[rival] " + server.computeOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    MomoEntity m = near[0];
                    return "age " + m.tickCount + " state " + m.brainState() + " outcome " + m.outcome + " removed " + m.isRemoved() + " at " + String.format("%.1f %.1f %.1f", m.getX() - p.getX(), m.getY() - p.getY(), m.getZ() - p.getZ())
                            + " observed " + m.isObservedNow() + " frozen " + m.isFrozen() + " tactic " + m.tactic + " walking " + !m.getNavigation().isDone() + " | player alive " + p.isAlive() + " hp " + p.getHealth() + " spectator " + p.isSpectator() + " yaw " + p.getYRot();
                }));
            }
            int pigs = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                return p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(p.blockPosition()).inflate(40), e -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("pig")).size();
            });
            System.out.println("[rival] pigs left after Momo: " + pigs);
            check(pigs == 0, "Momo did not kill the pig");

            // ---- Momo and Oosna fight when near
            server.computeOnServer(s -> {
                ServerLevel L = Lattice.level(s);
                Lattice.ensureAround(L, door.getX(), door.getZ(), 3);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(p, L, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, -90);
                return 0;
            });
            ctx.waitTicks(60);
            MomoEntity[] foe = new MomoEntity[1];
            float hp = server.computeOnServer(s -> {
                ServerLevel L = Lattice.level(s);
                var o = L.getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).getFirst();
                MomoEntity m = MomoEntities.MOMO.create(L, EntitySpawnReason.COMMAND);
                foe[0] = m;
                m.snapTo(o.getX() + 3, o.getY(), o.getZ(), 90, 0);
                L.addFreshEntity(m);
                m.begin(s.getPlayerList().getPlayers().get(0), net.lal.backrooms.momo.ai.MomoState.STALKING);
                return m.getHealth();
            });
            ctx.waitTicks(30);
            ctx.waitTicks(170);
            int momos = server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(MomoEntity.class, new AABB(door).inflate(60)).size());
            float hp2 = server.computeOnServer(s -> foe[0].getHealth());                     // (kept after she is gone: leaving is not the same as losing)
            int oosnas = server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).size());
            System.out.println("[rival] Momo hp " + hp + " -> " + hp2 + " (momos left " + momos + ", outcome " + foe[0].outcome + "), Oosnas " + oosnas);
            check(oosnas == 1, "Oosna should still be there");
            check(hp2 < hp, "Momo took no harm from Oosna");
        }
    }
}
