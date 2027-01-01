package net.lal.backrooms.test;

import java.util.Set;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.achieve.Feats;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownData;
import net.lal.backrooms.clock.TownLaw;
import net.lal.backrooms.clock.TownOdd;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownThirteen;
import net.lal.backrooms.clock.TownWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The clock town's achievements, each earned by what earns it: given up to the police, shot at in the Base, the chest, the bunker, the shed, something off, and the thirteenth hour. */
public class AchievementsTownClientTest implements FabricClientGameTest {
    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void to(TestSingleplayerContext w, Function<ServerLevel, Vec3> where) {
        w.getServer().runOnServer(s -> { ServerLevel L = ClockDimension.level(s); Vec3 v = where.apply(L); me(s).teleportTo(L, v.x, v.y, v.z, Set.of(), 0, 0, false); });
    }

    private static void until(ClientGameTestContext c, TestSingleplayerContext w, int seconds, String... ids) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < seconds * 2 && !Ach.earned().containsAll(Set.of(ids)); i++) c.waitTicks(10);
        System.out.println("[ach-town] " + String.join(", ", ids) + ": " + (System.currentTimeMillis() - t) / 1000 + " s, at " + w.getServer().computeOnServer(s -> me(s).blockPosition().toShortString()));
        Ach.check(w, ids);
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        c.getInput().resizeWindow(320, 180);
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Feats.anyone = false;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runCommand("gamerule doMobSpawning false");
            w.getServer().runCommand("execute in backrooms:clock run time set 6000");
            c.runOnClient(mc -> { mc.options.renderDistance().set(4); mc.options.simulationDistance().set(5); });
            w.getServer().runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000000, 4)); });
            // in the street, at noon
            to(w, L -> new Vec3(TownPlan.px(1, 300) + .5, TownPlan.Y + 1, TownPlan.pz(1, 300) + .5));
            until(c, w, 30, "ten_past");
            c.waitTicks(100);
            w.getServer().runOnServer(s -> TownOdd.forced = TownOdd.LAMPS);
            until(c, w, 5, "somethings_off");
            // wanted, and crouched there without moving: they come, and take you in
            w.getServer().runOnServer(s -> TownLaw.wantPlayer(ClockDimension.level(s), me(s)));
            c.getInput().holdKey(o -> o.keyShift);
            until(c, w, 90, "i_surrender", "do_not_pass_go");
            c.getInput().releaseKey(o -> o.keyShift);
            w.getServer().runOnServer(s -> TownLaw.forgive(me(s)));
            // the Base: the chest won't open without the key, and will with it
            BlockPos chest = w.getServer().computeOnServer(s -> net.lal.backrooms.clock.TownLook.stores(ClockDimension.level(s)));
            to(w, L -> Vec3.atBottomCenterOf(chest).add(0, 1, 0));
            c.waitTicks(40);
            for (boolean key : new boolean[]{false, true}) {
                w.getServer().runOnServer(s -> {
                    ServerLevel L = ClockDimension.level(s);
                    if (!L.getBlockState(chest).is(Blocks.CHEST)) throw new AssertionError("no chest at " + chest + ": " + L.getBlockState(chest));
                    me(s).setItemInHand(InteractionHand.MAIN_HAND, key ? new ItemStack(TownLaw.KEY) : ItemStack.EMPTY);
                    me(s).gameMode.useItemOn(me(s), L, me(s).getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(chest), Direction.UP, chest, false));
                    me(s).closeContainer();
                });
                c.waitTicks(5);
                if (!key && Ach.earned().contains("key_holder")) throw new AssertionError("without the key");
            }
            Ach.check(w, "key_holder");
            // out in its yard, till somebody shoots
            to(w, L -> new Vec3(TownPlan.px(TownPlan.BASE, 520) + .5, TownPlan.Y + 1, TownPlan.pz(TownPlan.BASE, 520) + .5));
            until(c, w, 120, "trespasser");
            w.getServer().runOnServer(s -> TownLaw.forgive(me(s)));
            // the bunker, and the shed at the end of the tunnels
            to(w, L -> Vec3.atBottomCenterOf(TownWorks.deep(TownPlan.of(L), 0).atY(TownWorks.BUNKER)));
            until(c, w, 20, "bunker");
            to(w, L -> Vec3.atBottomCenterOf(TownWorks.deep(TownPlan.of(L), 1).atY(TownWorks.TUNNEL)));
            until(c, w, 20, "the_shed");
            // the thirteenth hour: not for who comes in the middle of it, nor who leaves; for who's there for all of it
            for (int k = 0; k < 2; k++) {
                boolean stays = k == 1;
                to(w, L -> new Vec3(TownPlan.px(1, 300) + .5, TownPlan.Y + 1, TownPlan.pz(1, 300) + .5));
                c.waitTicks(20);
                w.getServer().runOnServer(s -> TownThirteen.begin(ClockDimension.level(s), false));
                c.waitTicks(40);
                if (!stays) {
                    w.getServer().runOnServer(s -> me(s).teleportTo(s.overworld(), 0, 80, 0, Set.of(), 0, 0, false));
                    c.waitTicks(30);
                    to(w, L -> new Vec3(TownPlan.px(1, 300) + .5, TownPlan.Y + 1, TownPlan.pz(1, 300) + .5));
                    c.waitTicks(20);
                }
                w.getServer().runOnServer(s -> TownData.get(ClockDimension.level(s)).s.thirteenLeft = 5);
                c.waitTicks(30);
                if (stays) Ach.check(w, "one_too_many");
                else if (Ach.earned().contains("one_too_many")) throw new AssertionError("they weren't there for all of it");
            }
        } finally { Feats.anyone = true; }
    }
}
