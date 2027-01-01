package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Entities;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.level1.SurvivorEntity;
import net.lal.backrooms.level1.client.TalkScreen;
import net.lal.backrooms.level1.halls.Bases;
import net.lal.backrooms.level1.halls.Garden;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.lal.backrooms.level1.halls.HallItems;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Patrols;
import net.lal.backrooms.level1.halls.Region;
import net.lal.backrooms.level1.halls.Settlements;
import net.lal.backrooms.level1.halls.Talk;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/** The people of the settlements: that they're there, talk, trade, mend, put you up, give jobs, mind being hit; that nothing comes in; the cloths; and a patrol that walks somebody home. */
public class SettlersClientTest implements FabricClientGameTest {
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static void check(boolean b, String what) { if (!b) throw new AssertionError(what); }
    private static List<SurvivorEntity> all(ServerLevel L, Bases.Base a) { return L.getEntitiesOfClass(SurvivorEntity.class, new AABB(a.x(), a.y() - 1, a.z(), a.x() + Bases.W, a.y() + 5, a.z() + Bases.D), e -> e.isAlive()); }
    private static SurvivorEntity one(ServerLevel L, Bases.Base a, int does) { return all(L, a).stream().filter(e -> e.does() == does).findFirst().orElseThrow(() -> new AssertionError("nobody does " + does + " at " + a)); }

    private static String said(ClientGameTestContext c) {
        c.waitTicks(4);
        return c.computeOnClient(mc -> mc.gui.screen() instanceof TalkScreen t ? t.talk().words() + " " + t.talk().answers() : "nothing");
    }

    /** Asks one of them something, next to them, and gives what they say. */
    private static String ask(ClientGameTestContext c, TestSingleplayerContext w, Bases.Base a, int does, String what) {
        w.getServer().runOnServer(s -> { SurvivorEntity e = one(Level1.level(s), a, does); player(s).teleportTo(Level1.level(s), e.getX(), e.getY(), e.getZ() + 1.6, Set.of(), 180, 5, false); Settlements.talk(player(s), e, what); });
        String t = said(c);
        System.out.println("[settlers] " + what + ": " + t);
        return t;
    }

    /** The floor about somebody, from above: # is in the way, P them, W whoever is coming. */
    private static String ground(ServerPlayer p, SurvivorEntity e) {
        BlockPos m = p.blockPosition();
        ServerLevel L = Level1.level(p.level().getServer());
        var odd = new java.util.TreeSet<String>();
        StringBuilder b = new StringBuilder();
        for (int z = -16; z <= 16; z++) {
            b.append("\n");
            for (int x = -26; x <= 26; x++) {
                BlockPos q = m.offset(x, 0, z);
                var low = L.getBlockState(q);
                double h = Math.max(low.getCollisionShape(L, q).max(net.minecraft.core.Direction.Axis.Y), 0), up = Math.max(L.getBlockState(q.above()).getCollisionShape(L, q.above()).max(net.minecraft.core.Direction.Axis.Y), 0);
                if (h > 0 && Math.abs(x) < 13) odd.add(low.getBlock().getDescriptionId());
                b.append(x == 0 && z == 0 ? 'P' : e != null && e.blockPosition().equals(q) ? 'W' : up > 0 ? '#' : h > .7 ? 'n' : h > 0 ? '-' : L.getBlockState(q.below()).getCollisionShape(L, q.below()).isEmpty() ? 'o' : '.');
            }
        }
        return b + "\n" + odd;
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            Level1.noEvents = Level1.noSmilers = Level1.noWorkers = true;
            c.getInput().resizeWindow(1280, 716);
            c.runOnClient(mc -> { mc.options.renderDistance().set(5); mc.options.fov().set(75); });
            Bases.Base[] at = new Bases.Base[3];
            for (int g = 0; g < 3; g++) {
                int G = g;
                Bases.Base a = at[g] = w.getServer().computeOnServer(s -> {
                    s.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                    if (G == 0) Level1.enter(player(s));
                    Bases.Base b = Bases.of(Level1.level(s)).nearest(G, 0, 0);
                    Level1.buildAround(Level1.level(s), (int) (b.x() + 31), (int) (b.z() + 13), 1);
                    player(s).setGameMode(GameType.CREATIVE);
                    player(s).teleportTo(Level1.level(s), b.x() + 31.5, b.y(), b.z() + 23.5, Set.of(), 180, 4, false);
                    return b;
                });
                c.waitTicks(300);
                int n = w.getServer().computeOnServer(s -> all(Level1.level(s), a).size());
                System.out.println("[settlers] " + n + " at " + a);
                check(n >= 8 && n <= 14, n + " people at " + a);
                w.getServer().runOnServer(s -> { var b = at[G]; System.out.printf("[settlers] at %s, floor %d%n", player(s).position(), b.y()); player(s).teleportTo(Level1.level(s), b.x() + 31.5, b.y(), b.z() + 23.5, Set.of(), 180, 4, false); });    // (they came before the floor did)
                c.waitTicks(30);
                c.takeScreenshot(TestScreenshotOptions.of("people_" + g));
                String hello = ask(c, w, a, g == 1 ? SurvivorEntity.TRADER : g == 2 ? SurvivorEntity.MEDIC : SurvivorEntity.LEADER, "hello");
                check(hello.contains("talk:"), "they say nothing: " + hello);
                c.waitTicks(20);
                c.takeScreenshot(TestScreenshotOptions.of("talk_" + g));
                c.runOnClient(mc -> mc.gui.setScreen(null));
            }
            // the Ward: mended
            w.getServer().runOnServer(s -> { ServerPlayer p = player(s); p.setGameMode(GameType.SURVIVAL); p.setHealth(6); p.addEffect(new MobEffectInstance(HallItems.BLEEDING, 600)); p.addEffect(new MobEffectInstance(Level1Items.HYDROLITIS, 6000)); Garden.set(p, .6); });
            ask(c, w, at[2], SurvivorEntity.MEDIC, "heal");
            w.getServer().runOnServer(s -> { ServerPlayer p = player(s); check(p.getHealth() == p.getMaxHealth() && !p.hasEffect(HallItems.BLEEDING) && !p.hasEffect(Level1Items.HYDROLITIS) && Garden.gone(p) == 0, "not mended"); });
            // a job: things to bring; what's asked for is brought
            for (int t = 0; t < 40; t++) {
                String j = w.getServer().computeOnServer(s -> { ServerPlayer p = player(s); p.setAttached(Settlements.JOB, ""); Settlements.talk(p, one(Level1.level(s), at[2], SurvivorEntity.MEDIC), "job"); return p.getAttachedOrCreate(Settlements.JOB); });
                if (t == 0) System.out.println("[settlers] job " + j + ": " + said(c));
                if (!j.contains("cloth")) break;
            }
            check(!ask(c, w, at[2], SurvivorEntity.MEDIC, "give").contains("That's the lot"), "for nothing");
            w.getServer().runOnServer(s -> { for (var i : new net.minecraft.world.item.Item[]{HallItems.BANDAGE, net.lal.backrooms.sanity.SanityItems.ALMOND_WATER, HallItems.FLASK}) for (int k = 0; k < 3; k++) player(s).getInventory().add(new ItemStack(i)); });
            check(ask(c, w, at[2], SurvivorEntity.MEDIC, "give").contains("That's the lot"), "not taken");
            check(w.getServer().computeOnServer(s -> Settlements.standing(player(s), 2)) == 8, "standing after a job");
            // the Even Trade: goods, and a bunk that's paid for
            w.getServer().runOnServer(s -> { player(s).teleportTo(Level1.level(s), at[1].x() + 31.5, at[1].y(), at[1].z() + 23.5, Set.of(), 180, 4, false); });
            c.waitTicks(160);
            w.getServer().runOnServer(s -> { player(s).getInventory().clearContent(); player(s).getInventory().add(new ItemStack(Level1Items.SCRAP_ALLOY, 16)); });
            check(ask(c, w, at[1], SurvivorEntity.TRADER, "bunk").startsWith("Done"), "no bunk");
            check(w.getServer().computeOnServer(s -> player(s).getInventory().countItem(Level1Items.SCRAP_ALLOY)) == 13, "it costs something else");
            w.getServer().runOnServer(s -> { SurvivorEntity e = one(Level1.level(s), at[1], SurvivorEntity.TRADER); Settlements.talk(player(s), e, "trade"); check(e.getOffers().size() == 9, "offers " + e.getOffers().size()); });
            c.waitTicks(30);
            c.takeScreenshot(TestScreenshotOptions.of("trade"));
            check(c.computeOnClient(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen), "no trading");
            c.runOnClient(mc -> mc.player.closeContainer());
            c.waitTicks(5);
            BlockPos bed = w.getServer().computeOnServer(s -> { Region g = Level1.builder(Level1.level(s)).halls.region(at[1].ri() * 3, at[1].rj() * 3); BlockPos b = g.marks.get("bunk").get(2); player(s).teleportTo(Level1.level(s), b.getX() + .5, b.getY(), b.getZ() + 3.2, Set.of(), 180, 30, false); return b; });
            c.waitTicks(5);
            w.getServer().runOnServer(s -> { var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(bed), net.minecraft.core.Direction.UP, bed, false); player(s).gameMode.useItemOn(player(s), Level1.level(s), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, hit); });
            c.waitTicks(20);
            check(w.getServer().computeOnServer(s -> player(s).isSleeping()), "can't sleep in it");
            c.takeScreenshot(TestScreenshotOptions.of("asleep"));
            c.waitTicks(140);
            check(w.getServer().computeOnServer(s -> !player(s).isSleeping() && player(s).getRespawnConfig() != null && player(s).getRespawnConfig().respawnData().pos().closerThan(bed, 3)), "it isn't where you'd wake");
            // nothing comes in
            w.getServer().runOnServer(s -> { ServerLevel L = Level1.level(s); SmilerEntity m = Level1Entities.SMILER.create(L, EntitySpawnReason.EVENT); m.snapTo(at[1].x() + 40.5, at[1].y(), at[1].z() + 17.5, 0, 0); L.addFreshEntity(m); });
            c.waitTicks(10);
            check(w.getServer().computeOnServer(s -> Level1.level(s).getEntitiesOfClass(SmilerEntity.class, new AABB(at[1].middle()).inflate(60), m -> Bases.in(m) != null).isEmpty()), "a Smiler inside");
            // hit one: they mind
            w.getServer().runOnServer(s -> { SurvivorEntity e = one(Level1.level(s), at[1], SurvivorEntity.GUARD); player(s).teleportTo(Level1.level(s), e.getX(), e.getY(), e.getZ() + 1.5, Set.of(), 180, 5, false); e.hurtServer(Level1.level(s), s.overworld().damageSources().playerAttack(player(s)), 1); check(e.angry() && Settlements.standing(player(s), 1) == -10, "nobody minds"); });
            c.waitTicks(100);
            check(w.getServer().computeOnServer(s -> player(s).getHealth() < player(s).getMaxHealth()), "they don't hit back");
            // a cloth
            w.getServer().runOnServer(s -> { player(s).setGameMode(GameType.CREATIVE); player(s).heal(20); player(s).teleportTo(Level1.level(s), at[0].x() + 31.5, at[0].y(), at[0].z() + 23.5, Set.of(), 180, 4, false); });
            c.waitTicks(100);
            BlockPos cloth = w.getServer().computeOnServer(s -> {
                ServerLevel L = Level1.level(s);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (BlockPos p : Level1.builder(L).halls.region((at[0].ri() + i) * 3, (at[0].rj() + j) * 3).marks.getOrDefault("cloth 0", List.of())) {
                    Level1.buildAround(L, (int) (p.getX()), (int) (p.getZ()), 1);
                    var d = L.getBlockState(p).getValue(HallBlocks.FACING);
                    player(s).teleportTo(L, p.getX() + .5 + d.getStepX() * 2.6, p.getY(), p.getZ() + .5 + d.getStepZ() * 2.6, Set.of(), d.getOpposite().toYRot(), 18, false);
                    return p;
                }
                throw new AssertionError("no cloth");
            });
            c.waitTicks(200);
            c.takeScreenshot(TestScreenshotOptions.of("cloth"));
            w.getServer().runOnServer(s -> { var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(cloth), net.minecraft.core.Direction.UP, cloth, false); player(s).getInventory().clearContent(); player(s).gameMode.useItemOn(player(s), Level1.level(s), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, hit); });
            System.out.println("[settlers] note: " + said(c));
            c.waitTicks(10);
            c.takeScreenshot(TestScreenshotOptions.of("note"));
            c.runOnClient(mc -> { var t = ((TalkScreen) mc.gui.screen()).talk(); mc.gui.setScreen(null); net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new Talk.Say(t.who(), t.at(), "take")); });
            c.waitTicks(10);
            check(w.getServer().computeOnServer(s -> !Level1.level(s).getBlockState(cloth).getValue(HallBlocks.FULL) && player(s).getInventory().countItem(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER) == 1), "nothing taken");
            c.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new Talk.Say(-1, cloth, "fill")));
            c.waitTicks(10);
            check(w.getServer().computeOnServer(s -> Level1.level(s).getBlockState(cloth).getValue(HallBlocks.FULL) && Settlements.standing(player(s), 0) == 2), "nothing left");
            // a patrol, from a floor up and some way off
            Bases.Base a = at[0];
            w.getServer().runOnServer(s -> {
                ServerLevel L = Level1.level(s);
                int f = a.f() + 1, x = a.x() + 31, z = a.z() + 13;
                BlockPos from = Level1.builder(L).halls.stairs(new BlockPos(x + 130, Halls.floorY(f), z), f);
                check(from != null, "nowhere to start");
                Level1.buildAround(L, (int) (from.getX()), (int) (from.getZ()), 2);
                player(s).teleportTo(L, from.getX() + .5, from.getY(), from.getZ() + .5, Set.of(), 0, 0, false);
            });
            c.waitTicks(200);
            int t = 0;
            for (int one = 0; one < 5; one++) {                                                               // (from five places: some have a wall in the way)
                w.getServer().runOnServer(s -> Patrols.dismiss());
                check(w.getServer().computeOnServer(s -> { for (int k = 0; k < 30; k++) if (Patrols.send(Level1.level(s), player(s), a)) return true; return false; }), "none set out");
                for (t = 0; t < 90 && !w.getServer().computeOnServer(s -> Patrols.state(player(s))).startsWith("1"); t++) {
                    if (t % 10 == 0) System.out.println("[settlers] coming, " + t + " s: " + w.getServer().computeOnServer(s -> Patrols.state(player(s)) + "; " + Patrols.tell(player(s))));
                    c.waitTicks(20);
                }
                if (t >= 90) System.out.println("[settlers] the ground: " + w.getServer().computeOnServer(s -> ground(player(s), Patrols.first(player(s))) + Patrols.reach(player(s))));
                System.out.println("[settlers] patrol after " + t + " s: " + w.getServer().computeOnServer(s -> Patrols.state(player(s))));
                check(w.getServer().computeOnServer(s -> Patrols.state(player(s))).startsWith("1"), "they never came");
            }
            w.getServer().runOnServer(s -> { SurvivorEntity e = Patrols.first(player(s)); player(s).teleportTo(Level1.level(s), player(s).getX(), player(s).getY(), player(s).getZ(), Set.of(), (float) Math.toDegrees(Math.atan2(player(s).getX() - e.getX(), e.getZ() - player(s).getZ())), 5, false); });
            c.waitTicks(100);
            c.takeScreenshot(TestScreenshotOptions.of("patrol_met"));
            w.getServer().runOnServer(s -> Settlements.talk(player(s), Patrols.first(player(s)), "come"));
            c.waitTicks(5);
            c.runOnClient(mc -> mc.gui.setScreen(null));
            check(w.getServer().computeOnServer(s -> Patrols.state(player(s))).startsWith("2"), "they won't: " + w.getServer().computeOnServer(s -> Patrols.state(player(s))));
            int homes = Patrols.home;
            for (t = 0; t < 600 && Patrols.home == homes; t++) {
                int T = t;
                w.getServer().runOnServer(s -> {
                    SurvivorEntity e = Patrols.first(player(s));
                    if (e == null) return;
                    double yaw = Math.toRadians(e.yBodyRot);
                    if (e.distanceTo(player(s)) > 5) player(s).teleportTo(Level1.level(s), e.getX(), e.getY() + .1, e.getZ(), Set.of(), e.yBodyRot, 10, false);
                    if (T % 20 == 0) System.out.println("[settlers] " + T / 2 + " s: " + Patrols.state(player(s)) + " at " + e.blockPosition().toShortString());
                });
                c.waitTicks(10);
                if (t == 40) c.takeScreenshot(TestScreenshotOptions.of("patrol_leading"));
            }
            System.out.println("[settlers] home after " + t / 2 + " s");
            c.takeScreenshot(TestScreenshotOptions.of("patrol_home"));
            check(Patrols.home > homes, "they never got there: " + w.getServer().computeOnServer(s -> Patrols.state(player(s))));
        }
    }
}
