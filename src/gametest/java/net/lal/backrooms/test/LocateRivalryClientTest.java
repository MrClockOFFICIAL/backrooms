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
        net.lal.backrooms.client.MomoJumpscare.paused = true;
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
            int before = server.computeOnServer(s -> Landmarks.get(s).all("crawl_hole").size());
            boolean started = server.computeOnServer(s -> Locator.startSeek(s.getPlayerList().getPlayers().get(0)));
            check(started, "seek did not start in Level 0");
            int after = before;
            for (int t = 0; t < 120 && after == before; t++) {
                ctx.waitTicks(40);
                after = server.computeOnServer(s -> Landmarks.get(s).all("crawl_hole").size());
            }
            System.out.println("[locate] crawl holes recorded: " + before + " -> " + after);
            check(after > before, "the seek never produced a crawl hole");

            // ---- Momo hunts a passive mob (on open ground: ten clear blocks to the east, so a wall can't hide the pig)
            server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                for (int t = 0; t < 400; t++) {
                    BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 25);
                    boolean clear = true;
                    for (int dx = 0; dx <= 10 && clear; dx++)
                        for (int dz = -1; dz <= 1 && clear; dz++)
                            clear = L0.getBlockState(at.offset(dx, 0, dz)).getCollisionShape(L0, at.offset(dx, 0, dz)).isEmpty() && L0.getBlockState(at.offset(dx, 1, dz)).getCollisionShape(L0, at.offset(dx, 1, dz)).isEmpty()
                                    && !L0.getBlockState(at.offset(dx, -1, dz)).isAir();
                    if (clear) { BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0); break; }
                }
                return 0;
            });
            ctx.waitTicks(40);
            server.computeOnServer(s -> {
                ServerLevel L0 = Level0Dimension.level(s);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos b = p.blockPosition();
                MomoEntity m = MomoEntities.MOMO.create(L0, EntitySpawnReason.COMMAND);
                m.snapTo(b.getX() + 4, b.getY(), b.getZ(), 90, 0);
                L0.addFreshEntity(m);
                m.begin(p, net.lal.backrooms.momo.ai.MomoState.STALKING);
                return 0;
            });
            server.runCommand("execute as @p at @p run summon minecraft:pig ~6 ~ ~");
            ctx.waitTicks(20);
            System.out.println("[rival] after spawn: " + server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                StringBuilder sb = new StringBuilder();
                for (var e : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(p.blockPosition()).inflate(40)))
                    sb.append(e.getType().toShortString()).append("@").append((int) e.distanceTo(p)).append(" hp=").append(((net.minecraft.world.entity.LivingEntity) e).getHealth()).append(" prey=").append(net.lal.backrooms.momo.MomoRivalry.isPrey(e)).append("; ");
                return sb.toString();
            }));
            ctx.waitTicks(180);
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
            float hp = server.computeOnServer(s -> {
                ServerLevel L = Lattice.level(s);
                var o = L.getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).getFirst();
                MomoEntity m = MomoEntities.MOMO.create(L, EntitySpawnReason.COMMAND);
                m.snapTo(o.getX() + 3, o.getY(), o.getZ(), 90, 0);
                L.addFreshEntity(m);
                m.begin(s.getPlayerList().getPlayers().get(0), net.lal.backrooms.momo.ai.MomoState.STALKING);
                return m.getHealth();
            });
            ctx.waitTicks(30);
            ctx.waitTicks(170);
            int momos = server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(MomoEntity.class, new AABB(door).inflate(60)).size());
            float hp2 = server.computeOnServer(s -> {
                var l = Lattice.level(s).getEntitiesOfClass(MomoEntity.class, new AABB(door).inflate(60));
                return l.isEmpty() ? -1f : l.getFirst().getHealth();
            });
            int oosnas = server.computeOnServer(s -> Lattice.level(s).getEntitiesOfClass(OosnaEntity.class, new AABB(door).inflate(60)).size());
            System.out.println("[rival] Momo hp " + hp + " -> " + hp2 + " (momos left " + momos + "), Oosnas " + oosnas);
            check(oosnas == 1, "Oosna should still be there");
            check(momos == 0 || hp2 < hp, "Momo took no harm from Oosna");
        }
    }
}
