package net.lal.backrooms.test;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.panel.Creatures;
import net.lal.backrooms.panel.People;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.client.Link;
import net.lal.backrooms.panel.client.PanelScreen;
import net.lal.backrooms.panel.client.ScareFilm;
import net.lal.backrooms.panel.api.PanelNet;
import net.lal.backrooms.rdd.Papers;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.scare.client.Scares;
import net.lal.backrooms.vitals.Vitals;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The panel's Players and Creatures: every bar can be set and put back, everything known of a player is what's so, and creatures do as they're told. */
public class PanelPeopleClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private ClientGameTestContext c;
    private TestSingleplayerContext w;

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void go(net.minecraft.server.MinecraftServer s) { s.getCommands().performPrefixedCommand(me(s).createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS), "backrooms go level0"); }

    /** Asks as somebody of a rank; the error, if there is one, under "error". */
    private CompoundTag ask(Rank r, String op, Object... a) {
        CompoundTag[] got = new CompoundTag[1];
        w.getServer().runOnServer(s -> {
            ServerPlayer p = me(s);
            PanelApi.ask(new PanelApi.Caller(s, "Test", p.getUUID(), r, p, p.createCommandSourceStack()), PanelNet.VERSION, op, Link.args(a), (e, d) -> { got[0] = d == null ? new CompoundTag() : d; if (!e.isEmpty()) got[0].putString("error", e); });
        });
        for (int t = 0; t < 200 && got[0] == null; t++) c.waitTick();
        check(got[0] != null, op + " was never answered");
        return got[0];
    }

    private CompoundTag ok(String op, Object... a) { CompoundTag d = ask(Rank.ADMIN, op, a); check(d.getStringOr("error", "").isEmpty(), op + ": " + d.getStringOr("error", "")); return d; }

    private void undo() {
        long id = ok("log", "n", 20).getListOrEmpty("entries").compoundStream().filter(q -> q.getBooleanOr("undo", false)).findFirst().orElseThrow().getLongOr("id", 0);
        ok("log.undo", "id", id);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
            w = world;
            w.getConnection().waitForChunksRender();
            PanelClientTest.allow(w.getServer(), true);
            w.getServer().runOnServer(s -> {
                go(s);
                me(s).setGameMode(GameType.CREATIVE);
                me(s).getInventory().add(new net.minecraft.world.item.ItemStack(net.lal.backrooms.sanity.SanityItems.CRACKERS, 5));
            });
            c.waitTicks(60);
            String id = w.getServer().computeOnServer(s -> me(s).getUUID().toString());

            // Every bar there is: set, seen in the sheet, put back
            for (People.Bar b : People.bars()) {
                float was = w.getServer().computeOnServer(s -> b.get().apply(me(s))), want = b.most() * .4f;
                ok("player.set", "id", id, "bar", b.id(), "value", (double) want);
                float is = w.getServer().computeOnServer(s -> b.get().apply(me(s)));
                check(Math.abs(is - want) <= Math.max(1.5f, b.most() * .03f), b.id() + " set to " + want + " is " + is);
                undo();
                is = w.getServer().computeOnServer(s -> b.get().apply(me(s)));
                check(Math.abs(is - was) <= Math.max(1.5f, b.most() * .03f), b.id() + " taken back to " + was + " is " + is);
            }
            check(ask(Rank.VIEWER, "player.set", "id", id, "bar", "sanity", "value", 1.0).getStringOr("error", "").equals("refused"), "a viewer set somebody's sanity");
            check(ask(Rank.MODERATOR, "player.feat", "id", id, "feat", "root").getStringOr("error", "").equals("refused"), "a moderator gave an achievement");
            check(ask(Rank.VIEWER, "creature.clear").getStringOr("error", "").equals("refused"), "a viewer removed the creatures");

            // Feeling, papers, achievements, and what's in their pockets
            ok("momo.set", "id", id, "score", "affection", "value", 55.0);
            double love = w.getServer().computeOnServer(s -> Bonds.get(s).score(me(s).getUUID(), Bonds.Score.AFFECTION, s.overworld().getGameTime()));
            check(Math.abs(love - 55) < 1, "her affection was set to 55 and is " + love);
            ok("player.papers", "id", id);
            CompoundTag d = ok("player.sheet", "id", id);
            check(d.getIntOr("papers", 0) == d.getIntOr("papersOf", -1), "not every paper read: " + d.getIntOr("papers", 0));
            undo();
            check(w.getServer().computeOnServer(s -> Papers.read(me(s)).size()) == 0, "the papers weren't forgotten again");
            check(d.getListOrEmpty("carries").compoundStream().anyMatch(q -> q.getStringOr("item", "").contains("crackers") && q.getIntOr("n", 0) == 5), "the crackers aren't in the sheet");
            String feat = d.getListOrEmpty("feats").compoundStream().filter(q -> !q.getBooleanOr("done", false)).findFirst().orElseThrow().getStringOr("id", "");
            ok("player.feat", "id", id, "feat", feat);
            check(ok("player.sheet", "id", id).getListOrEmpty("feats").compoundStream().anyMatch(q -> q.getStringOr("id", "").equals(feat) && q.getBooleanOr("done", false)), feat + " wasn't given");
            undo();
            check(ok("player.sheet", "id", id).getListOrEmpty("feats").compoundStream().noneMatch(q -> q.getStringOr("id", "").equals(feat) && q.getBooleanOr("done", false)), feat + " wasn't taken back");
            long few = ask(Rank.VIEWER, "player.sheet", "id", id).getListOrEmpty("feats").size(), many = d.getListOrEmpty("feats").size();
            check(few < many, "a viewer sees the hidden achievements: " + few + " of " + many);

            // Creatures: what they're told to be, stopped, kept away
            var kinds = ok("creatures").getListOrEmpty("kinds").compoundStream().toList();
            check(kinds.stream().anyMatch(k -> k.getStringOr("id", "").equals("oosna")) && ask(Rank.VIEWER, "creatures").getListOrEmpty("kinds").compoundStream().noneMatch(k -> k.getStringOr("id", "").equals("oosna")), "secret creatures: shown to the wrong ones");
            String a = ok("creature.spawn", "kind", "animation", "option", "variant", "choice", 7).getStringOr("id", "");
            check(w.getServer().computeOnServer(s -> me(s).level().getEntity(java.util.UUID.fromString(a)) instanceof AnimationEntity e && e.getVariant() == 7), "the animation isn't number 8");
            ok("creature.still", "id", a);
            check(ok("creatures").getListOrEmpty("l").compoundStream().anyMatch(q -> q.getStringOr("id", "").equals(a) && q.getBooleanOr("still", false)), "it isn't stopped");
            ok("creature.allow", "kind", "animation", "on", false);
            boolean came = w.getServer().computeOnServer(s -> { var e = net.lal.backrooms.level94.Level94Entities.ANIMATION.create(me(s).level(), net.minecraft.world.entity.EntitySpawnReason.EVENT); e.setPos(me(s).position()); return me(s).level().addFreshEntity(e); });
            check(!came, "a kind that was turned off turned up");
            ok("creature.spawn", "kind", "animation");
            undo();
            undo();
            check(w.getServer().computeOnServer(Creatures::off).isEmpty(), "the kind is still turned off");
            ok("creature.clear");
            check(ok("creatures").getListOrEmpty("l").isEmpty(), "there are creatures left");

            // What's been happening
            w.getServer().runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).kill(me(s).level()); });
            c.waitTicks(30);
            check(ok("doings").getListOrEmpty("l").compoundStream().anyMatch(q -> q.getStringOr("kind", "").equals("death")), "a death wasn't written down");
            c.runOnClient(mc -> mc.player.respawn());
            c.waitTicks(40);
            net.lal.backrooms.BackroomsMod.LOGGER.warn("[test] a wall was mended");
            check(ok("warnings").getListOrEmpty("l").compoundStream().anyMatch(q -> q.getStringOr("what", "").contains("a wall was mended")), "a warning in the log isn't among the warnings");

            // On the screen
            w.getServer().runOnServer(s -> { go(s); me(s).setGameMode(GameType.CREATIVE); });
            c.waitTicks(60);
            c.getInput().resizeWindow(1600, 900);
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(30);
            c.takeScreenshot("panel_overview");
            PanelClientTest.click(c, "tab:players");
            c.waitTicks(30);
            c.takeScreenshot("panel_players");
            // the sanity slider, dragged: told once, when it's let go of
            float before = w.getServer().computeOnServer(s -> Sanity.get(me(s)));
            int[] at = PanelClientTest.spot(c, "bar:sanity");
            c.getInput().setCursorPos(at[0], at[1]);
            c.waitTick();
            c.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
            c.waitTicks(2);
            check(w.getServer().computeOnServer(s -> Sanity.get(me(s))) == before, "the slider set it before it was let go of");
            c.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            c.waitTicks(20);
            float now = w.getServer().computeOnServer(s -> Sanity.get(me(s)));
            check(now > 40 && now < 60, "the middle of the sanity slider gave " + now);
            for (String q : new String[]{"Carrying", "Progress", "Momo"}) { PanelClientTest.click(c, "part:" + q); c.waitTicks(5); c.takeScreenshot("panel_players_" + q.toLowerCase()); }
            PanelClientTest.click(c, "tab:creatures");
            c.waitTicks(20);
            w.getServer().runOnServer(s -> me(s).setGameMode(GameType.CREATIVE));
            PanelClientTest.click(c, "kind:animation");
            c.waitTicks(5);
            PanelClientTest.click(c, "creatures:spawn");
            c.waitTicks(30);
            String one = ok("creatures").getListOrEmpty("l").compoundStream().filter(q -> q.getStringOr("kind", "").equals("animation")).findFirst().orElseThrow().getStringOr("id", "");
            PanelClientTest.click(c, "loaded:" + one);
            c.waitTicks(5);
            c.takeScreenshot("panel_creatures");
            // Its jumpscare, a step at a time, and nobody dies of it
            PanelClientTest.click(c, "creatures:steps");
            c.waitTicks(5);
            check(c.computeOnClient(mc -> mc.gui.screen() instanceof ScareFilm && Scares.active()), "its jumpscare isn't playing");
            for (int i = 0; i < 12; i++) { c.getInput().pressKey(InputConstants.KEY_RIGHT); c.waitTick(); }
            check(Scares.frozenAt == 600, "twelve steps come to " + Scares.frozenAt + " ms");
            c.waitTicks(3);
            c.takeScreenshot("panel_scare_step");
            c.getInput().pressKey(InputConstants.KEY_ESCAPE);
            c.waitTicks(10);
            check(!Scares.active() && Scares.frozenAt < 0, "the jumpscare didn't end");
            check(c.computeOnClient(mc -> mc.gui.screen() instanceof PanelScreen), "the panel didn't come back after it");
            check(w.getServer().computeOnServer(s -> me(s).isAlive()), "it killed them");
            c.takeScreenshot("panel_after_scare");
        }
    }
}
