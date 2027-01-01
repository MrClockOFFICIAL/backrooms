package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.facility.DoorItem;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.DoorSounds;
import net.lal.backrooms.facility.Facility;
import net.lal.backrooms.facility.Keycard;
import net.lal.backrooms.facility.Opener;
import net.lal.backrooms.facility.Reinforced;
import net.lal.backrooms.facility.Tough;
import net.lal.backrooms.facility.client.DoorLoops;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The doors and the reinforced blocks together: how each is made, that each has its sound, one wall of everything with everything let loose on it, a blast, and a bunker to look at. TOG=regex runs some. */
public class DoorsTogetherClientTest implements FabricClientGameTest {
    private static final BlockPos A = new BlockPos(600, 120, 600);
    private ClientGameTestContext c;
    private TestServerContext server;
    private final List<String> wrong = new ArrayList<>();

    private void check(boolean b, String why) { if (!b) { wrong.add(why); System.out.println("[together] WRONG " + why); } }
    private <T> T on(Function<ServerLevel, T> f) { return server.computeOnServer(s -> f.apply(s.overworld())); }
    private static ServerPlayer me(ServerLevel L) { return L.getServer().getPlayerList().getPlayers().getFirst(); }
    private static Opener door(ServerLevel L, BlockPos p) { return (Opener) L.getBlockEntity(p); }
    private void stand(double x, double y, double z, float yaw, float pitch) { server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch)); c.waitTicks(8); }
    private static Block block(String n) { return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("backrooms", n)); }
    private static void hang(ServerLevel L, BlockPos main, Direction f, String kind) { DoorItem.put(L, main, f, DoorKind.of(kind), new ItemStack(Facility.door(DoorKind.of(kind)))); }

    private void shot(String folder, String n) {
        if (System.getenv("NO_PHOTOS") != null) return;
        c.runOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        c.waitTicks(4);
        c.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).withDestinationDir(Path.of("/home/user/tools-run/shots/" + folder)).disableCounterPrefix());
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        c = ctx;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        String only = System.getenv().getOrDefault("TOG", ".*");
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            server = sp.getServer();
            for (String s : new String[]{"time set 6000", "gamerule spawn_mobs false", "gamemode creative @p", String.format(Locale.ROOT, "tp @p %d %d %d", A.getX(), A.getY(), A.getZ() + 5)}) server.runCommand(s);
            c.waitTicks(20);
            on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(-22, -1, -22), A.offset(26, 14, 22))) L.setBlock(p, (p.getY() < A.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2); return 0; });
            var parts = new java.util.LinkedHashMap<String, Runnable>();
            parts.put("made", this::made);
            parts.put("whole", this::whole);
            parts.put("sounds", this::sounds);
            parts.put("room", this::room);
            parts.put("wall", this::wall);
            parts.put("bunker", this::bunker);
            parts.put("clip", this::clip);
            for (var e : parts.entrySet()) if (e.getKey().matches(only)) { int n = wrong.size(); e.getValue().run(); if (wrong.size() == n) System.out.println("[together] " + e.getKey() + " fine"); }
            if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " wrong: " + String.join("; ", wrong.subList(0, Math.min(8, wrong.size()))));
        }
    }

    /** Everything can be made, its recipe is in the book, and a door keeps its words when its style's changed. */
    private void made() {
        server.runOnServer(s -> {
            Set<Item> makes = new HashSet<>();
            Set<Identifier> learnt = s.getAdvancements().getAllAdvancements().stream().map(a -> a.id()).filter(i -> i.getPath().startsWith("recipes/")).collect(Collectors.toSet());
            int n = 0;
            for (RecipeHolder<?> r : s.getRecipeManager().getRecipes()) {
                Identifier id = r.id().identifier();
                if (!id.getNamespace().equals("backrooms")) continue;
                for (var d : r.value().display()) {
                    ItemStack out = d.result().resolveForFirstStack(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(s.overworld()));
                    makes.add(out.getItem());
                    if (!Facility.ITEMS.contains(out.getItem())) continue;
                    n++;
                    check(learnt.contains(Identifier.fromNamespaceAndPath("backrooms", "recipes/facility/" + id.getPath())), id.getPath() + " is never learnt");
                }
            }
            System.out.println("[together] " + n + " ways of making " + Facility.ITEMS.size() + " things");
            Set<String> none = new TreeSet<>();
            for (Item i : Facility.ITEMS) if (!makes.contains(i) && !(i instanceof Keycard) && !BuiltInRegistries.ITEM.getKey(i).getPath().matches("[a-z_]+_reinforced_concrete(_stairs|_slab|_wall)?")) none.add(BuiltInRegistries.ITEM.getKey(i).getPath());
            check(none.isEmpty(), "can't be made: " + none);
            for (DoorKind k : DoorKind.ALL) {
                if (k.style() == DoorKind.Style.BOLTED || k.style() == DoorKind.Style.VAULT) continue;
                Item dye = switch (k.style()) { case BLAST -> item("black_dye"); case BULKHEAD -> item("red_dye"); case CHEVRON -> item("brown_dye"); default -> item("gray_dye"); };
                ItemStack from = new ItemStack(Facility.door(DoorKind.of("bolted_" + k.size())));
                CompoundTag t = new CompoundTag();
                t.putString("line1", "ROOM 9");
                from.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                var in = new SmithingRecipeInput(ItemStack.EMPTY, from, new ItemStack(dye));
                ItemStack out = s.getRecipeManager().getRecipeFor(RecipeType.SMITHING, in, s.overworld()).map(r -> r.value().assemble(in)).orElse(ItemStack.EMPTY);
                check(out.is(Facility.door(k)), "a bolted " + k.size() + " door and a dye don't make " + k.id() + " but " + out);
                check(out.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("line1", "").equals("ROOM 9"), k.id() + " lost its words");
            }
        });
    }

    private static Item item(String n) { return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(n)); }

    /** Each has its name, its model and its drop. */
    private void whole() {
        List<String> bad = c.computeOnClient(mc -> {
            List<String> l = new ArrayList<>();
            for (Item i : Facility.ITEMS) {
                Identifier id = BuiltInRegistries.ITEM.getKey(i);
                String d = i.getDescriptionId();
                if (!net.minecraft.locale.Language.getInstance().has(d)) l.add(id.getPath() + " has no name (" + d + ")");
                if (mc.getResourceManager().getResource(id.withPath("items/" + id.getPath() + ".json")).isEmpty()) l.add(id.getPath() + " has no model");
            }
            return l;
        });
        check(bad.isEmpty(), "" + bad);
    }

    /** Every sound's there, as far-carrying as the server thinks; a door makes the right ones, in order, and hums only while it goes. */
    private void sounds() {
        List<String> bad = c.computeOnClient(mc -> {
            List<String> l = new ArrayList<>();
            Set<String> have = mc.getSoundManager().getAvailableSounds().stream().filter(i -> i.getNamespace().equals("backrooms") && i.getPath().startsWith("doors.")).map(i -> i.getPath().substring(6)).collect(Collectors.toCollection(TreeSet::new));
            Set<String> want = new TreeSet<>(DoorSounds.ALL.keySet());
            for (String n : want) {
                var e = mc.getSoundManager().getSoundEvent(Identifier.fromNamespaceAndPath("backrooms", "doors." + n));
                if (e == null) { l.add("no " + n); continue; }
                var s = e.getSound(net.minecraft.util.RandomSource.create(1));
                if (mc.getResourceManager().getResource(s.getPath()).isEmpty()) l.add(n + " has no file");
                if (s.getAttenuationDistance() != (int) DoorSounds.ALL.get(n).getRange(1)) l.add(n + " carries " + s.getAttenuationDistance() + ", not " + DoorSounds.ALL.get(n).getRange(1));
                if (e.getSubtitle() instanceof net.minecraft.network.chat.Component q && q.getString().startsWith("subtitles.")) l.add(n + " has no subtitle");
            }
            have.removeAll(want);
            if (!have.isEmpty()) l.add("never used: " + have);
            return l;
        });
        check(bad.isEmpty(), "" + bad);
        for (String kind : new String[]{"bolted_3x3", "bulkhead_4x4", "facility_1x2", "vault_4x4"}) {
            DoorKind k = DoorKind.of(kind);
            on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(-3, 0, 0), A.offset(8, 7, 0))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 2); hang(L, A, Direction.SOUTH, kind); DoorSounds.LAST.clear(); return 0; });
            stand(A.getX() + 1, A.getY(), A.getZ() + 6, 180, 0);
            on(L -> door(L, A).ask(true, Opener.By.HAND));
            boolean[] heard = {false};
            for (int i = 0; i < 90; i++) { c.waitTick(); heard[0] |= c.computeOnClient(mc -> DoorLoops.heard() > 0); }
            check(heard[0], kind + " makes no sound on its way");
            check(c.computeOnClient(mc -> DoorLoops.heard()) == 0, kind + " goes on sounding when it's stopped");
            List<String> up = on(L -> { var l = List.copyOf(DoorSounds.LAST); DoorSounds.LAST.clear(); return l; });
            on(L -> door(L, A).ask(false, Opener.By.HAND));
            c.waitTicks(100);
            List<String> down = on(L -> List.copyOf(DoorSounds.LAST));
            String drive = k.style() == DoorKind.Style.BULKHEAD ? "hydraulic" : "motor", bolt = "bolt_" + k.style().id();
            check(order(up, "start_" + drive, bolt, k.w() >= 3 ? "seal_big" : "seal_small", "stop_" + kind), kind + " opening: " + up);
            check(up.stream().filter(bolt::equals).count() == DoorSounds.bolts(k), kind + " has " + up.stream().filter(bolt::equals).count() + " bolts, not " + DoorSounds.bolts(k));
            check(order(down, "slam_" + kind, bolt, "last_" + drive), kind + " shutting: " + down);
            check(k.big() == up.contains("beep"), kind + "'s warning: " + up);
        }
        check(DoorSounds.version("slam_bolted_4x4", 5, 0, false).equals("slam_bolted_4x4"), "near");
        check(DoorSounds.version("slam_bolted_4x4", 5, 0, true).equals("slam_bolted_4x4_hall"), "in a hall");
        check(DoorSounds.version("slam_bolted_4x4", 40, 0, true).equals("slam_bolted_4x4_far"), "far off");
        check(DoorSounds.version("slam_bolted_4x4", 5, 1, false).equals("slam_bolted_4x4_far"), "through a wall");
        Vec3 here = Vec3.atCenterOf(A.offset(1, 1, 3)), there = Vec3.atCenterOf(A.offset(1, 1, -3));
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(-3, 0, 0), A.offset(8, 7, 0))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 2); hang(L, A, Direction.SOUTH, "bolted_2x2"); return 0; });
        check(on(L -> DoorSounds.walls(L, here, there)) == 1, "a shut door doesn't muffle anything");
        on(L -> door(L, A).ask(true, Opener.By.HAND));
        c.waitTicks(40);
        check(on(L -> DoorSounds.walls(L, here, there)) == 0, "an open door muffles");
        on(L -> { L.setBlock(A.offset(1, 1, -2), Blocks.STONE.defaultBlockState(), 2); return 0; });
        check(on(L -> DoorSounds.walls(L, here, there)) == 1, "a wall doesn't muffle");
        // what's lined: nothing's heard through lead, and half as far through padding
        for (String b : new String[]{"stone", "padded_wall", "lead_lined_panel"}) {
            on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(1, 0, -3), A.offset(1, 7, 0))) L.setBlock(p, p.getZ() == A.getZ() - 2 ? (b.equals("stone") ? Blocks.STONE : block(b)).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2); return 0; });
            var left = on(L -> net.lal.backrooms.facility.Tough.quiet(L, Vec3.atCenterOf(A.offset(1, 0, 3)), Vec3.atCenterOf(A.offset(1, 0, -5))));
            check(left == (b.equals("stone") ? 1 : b.equals("padded_wall") ? .5 : 0), "through " + b + " " + left + " of a noise is left");
            check(on(L -> net.lal.backrooms.bacteria.BacteriaNoise.hear(L, new net.lal.backrooms.bacteria.BacteriaNoise.Event(L.getGameTime(), 1, Vec3.atCenterOf(A.offset(1, 0, 3)), 28, net.lal.backrooms.bacteria.BacteriaNoise.Kind.WORLD, null), Vec3.atCenterOf(A.offset(1, 0, -5)), L.getRandom()) != null) == b.equals("stone"), "a noise of 28 from 8 blocks off, through " + b);
        }
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(-3, 0, -3), A.offset(8, 7, 0))) L.setBlock(p, Blocks.AIR.defaultBlockState(), 2); return 0; });
    }

    /** The hall to hear them in. */
    private void room() {
        server.runCommand("execute as @p run backrooms audio room");
        c.waitTicks(20);
        BlockPos at = on(L -> me(L).blockPosition());
        check(at.getY() > A.getY() + 25, "no listening room: " + at);
        int n = on(L -> { int k = 0; for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, 0, -8), at.offset(90, 0, 0))) if (L.getBlockEntity(p) instanceof net.lal.backrooms.facility.DoorEntity) k++; return k; });
        check(n == net.lal.backrooms.facility.ListeningRoom.doors().size(), n + " doors in the listening room, not " + net.lal.backrooms.facility.ListeningRoom.doors().size());
        stand(at.getX() + 6, at.getY() + 1, at.getZ() + 4, 215, 4);
        shot("doors", "listening_room");
        for (var s : DoorKind.Style.values()) check(net.lal.backrooms.AudioTest.sounds("doors_" + s.id()).size() > 6, "too few to hear of " + s);
    }

    private static boolean order(List<String> l, String... want) {
        int at = 0;
        for (String s : l) if (at < want.length && s.equals(want[at])) at++;
        return at == want.length;
    }

    /** Every block of the family in one box with a door of each style, everything that hunts let loose round it, somebody inside; and then a blast. */
    private void wall() {
        List<Block> all = Reinforced.ALL.stream().filter(b -> b.defaultBlockState().is(Tough.REINFORCED) || b.defaultBlockState().is(Tough.PROOF)).filter(b -> b.defaultBlockState().isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)).toList();
        BlockPos lo = A.offset(-8, 0, -14), hi = A.offset(20, 5, 0);
        on(L -> {
            int i = 0;
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
                boolean edge = p.getX() == lo.getX() || p.getX() == hi.getX() || p.getZ() == lo.getZ() || p.getZ() == hi.getZ() || p.getY() == hi.getY();
                L.setBlock(p, edge ? all.get(i++ % all.size()).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
            int x = -6;
            for (String k : new String[]{"facility_2x2", "bolted_2x2", "chevron_2x2", "bulkhead_2x2", "blast_2x2", "vault_3x3"}) { hang(L, A.offset(x, 0, 0), Direction.SOUTH, k); x += 4; }
            return 0;
        });
        server.runCommand("gamemode survival @p");
        server.runCommand("effect give @p minecraft:resistance infinite 4 true");
        stand(A.getX() + 5, A.getY(), A.getZ() - 6, 0, 0);
        var was = on(L -> { var m = new java.util.HashMap<BlockPos, BlockState>(); for (BlockPos p : BlockPos.betweenClosed(lo, hi)) m.put(p.immutable(), L.getBlockState(p)); return m; });
        int n = 0;
        for (String e : new String[]{"momo", "bacteria", "oosna", "slime_walker", "partygoer", "still_life", "smiler", "deathmoth", "animated_king", "robo_man", "lodger"}) {
            boolean there = on(L -> BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.fromNamespaceAndPath("backrooms", e)));
            check(there, "there's no " + e);
            for (int i = 0; i < 2 && there; i++) server.runCommand(String.format(Locale.ROOT, "summon backrooms:%s %d %d %d", e, A.getX() - 6 + n++ % 13 * 2, A.getY(), A.getZ() + 3 + i * 3));
        }
        for (int i = 0; i < 2; i++) server.runCommand(String.format(Locale.ROOT, "summon minecraft:wither %d %d %d", A.getX() + 4 + i * 8, A.getY() + 8, A.getZ() + 8));
        for (int k = 0; k < 15; k++) {
            c.waitTicks(40);
            List<String> in = on(L -> L.getEntitiesOfClass(LivingEntity.class, new AABB(Vec3.atLowerCornerOf(lo), Vec3.atLowerCornerOf(hi)).deflate(1.3), q -> !(q instanceof ServerPlayer) && q.isAlive()).stream().map(Entity::toString).toList());
            check(in.isEmpty(), "inside: " + in);
            if (!in.isEmpty()) break;
        }
        same(was, "the creatures");
        server.runCommand("kill @e[type=!player]");
        c.waitTicks(5);
        // a blast at each door, somebody close behind it
        server.runCommand(String.format(Locale.ROOT, "summon minecraft:cow %d %d %d {NoAI:1b}", A.getX() + 3, A.getY(), A.getZ() - 2));
        on(L -> { for (int x = -4; x <= 18; x += 4) L.explode(null, A.getX() + x + .5, A.getY() + 1.2, A.getZ() + 1.8, 9, Level.ExplosionInteraction.TNT); return 0; });
        c.waitTicks(10);
        same(was, "the blast");
        // (the game itself takes 1 off anybody in range, whatever is between: so nothing of any blast may reach them, and no more than that 1 be lost)
        String hurt = on(L -> {
            var cows = L.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, new AABB(A).inflate(30));
            if (cows.size() != 1) return cows.size() + " cows left";
            var q = cows.getFirst(); StringBuilder s = new StringBuilder();
            for (int x = -4; x <= 18; x += 4) {
                float f = net.minecraft.world.level.ServerExplosion.getSeenPercent(new Vec3(A.getX() + x + .5, A.getY() + 1.2, A.getZ() + 1.8), q);
                if (f > 0) s.append(" the one at ").append(x).append(" reached ").append(f);
            }
            if (q.getMaxHealth() - q.getHealth() > 1) s.append(" lost ").append(q.getMaxHealth() - q.getHealth());
            return s.toString();
        });
        check(hurt.isEmpty(), "the blast went through:" + hurt);
        server.runCommand("kill @e[type=!player]");
        server.runCommand("effect clear @p");
        server.runCommand("gamemode creative @p");
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(A.offset(-22, -1, -2), A.offset(26, 3, 14))) if (p.getZ() > A.getZ()) L.setBlock(p, (p.getY() < A.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), 2); return 0; });
        server.runCommand("kill @e[type=item]");
        stand(A.getX() + 6.5, A.getY() + 1, A.getZ() + 12, 180, 0);
        c.waitTicks(100);                                                                                            // (the smoke)
        shot("reinforced", "wall_of_everything");
        on(L -> { for (BlockPos p : BlockPos.betweenClosed(lo, hi)) L.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16); return 0; });
    }

    private void same(java.util.Map<BlockPos, BlockState> was, String who) {
        Set<String> gone = on(L -> { Set<String> l = new TreeSet<>(); was.forEach((p, s) -> { if (L.getBlockState(p).getBlock() != s.getBlock()) l.add(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath()); }); return l; });
        check(gone.isEmpty(), who + " broke " + gone);
    }

    /** A bunker out of both parts, to see that they belong together. */
    /** All six styles side by side, opened and slammed, a picture every other tick (shots/clip; made into a GIF by hand). */
    private void clip() {
        String[] kinds = {"facility_3x3", "bolted_3x3", "chevron_3x3", "bulkhead_3x3", "blast_3x3", "vault_3x3"};
        BlockPos[] at = new BlockPos[kinds.length];
        on(L -> {
            for (BlockPos p : BlockPos.betweenClosed(A.offset(-22, -1, -8), A.offset(26, 12, 16))) {
                int y = p.getY() - A.getY(), z = p.getZ() - A.getZ();
                L.setBlock(p, (y < 0 ? block("steel_plate") : z == 0 && y < 11 ? block("light_gray_reinforced_concrete") : z < 0 && y == 5 ? block("steel_plate") : z == -8 && y < 11 ? block("steel_plate") : Blocks.AIR).defaultBlockState(), 2);
            }
            for (int i = 0; i < kinds.length; i++) hang(L, at[i] = A.offset(-6 + i % 3 * 6, i < 3 ? 6 : 0, 0), Direction.SOUTH, kinds[i]);
            return 0;
        });
        server.runCommand("gamemode spectator @p");
        stand(A.getX() + .5, A.getY() + 3.3, A.getZ() + 9.2, 180, 0);
        c.runOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        c.waitTicks(40);
        for (int f = 0; f < 110; f++) {
            boolean open = f == 4, shut = f == 58;
            if (open || shut) on(L -> { for (BlockPos p : at) ((net.lal.backrooms.facility.Opener) L.getBlockEntity(p)).ask(open, net.lal.backrooms.facility.Opener.By.HAND); return 0; });
            c.waitTicks(2);
            if (System.getenv("NO_PHOTOS") == null) c.takeScreenshot(TestScreenshotOptions.of(String.format("c%03d", f)).withSize(1080, 720).withDestinationDir(Path.of("/home/user/tools-run/shots/clip")).disableCounterPrefix());
        }
        for (BlockPos p : at) check(on(L -> ((net.lal.backrooms.facility.Opener) L.getBlockEntity(p)).motion().at) == 0, "not shut at the end of the clip: " + p);
        server.runCommand("gamemode creative @p");
    }

    private void bunker() {
        on(L -> {
            BlockState base = block("steel_plate").defaultBlockState(), band = block("riveted_steel").defaultBlockState(), hazard = block("caution_steel").defaultBlockState(), wall = block("gray_reinforced_concrete").defaultBlockState(), brick = block("reinforced_stone_bricks").defaultBlockState(), floor = block("diamond_plate").defaultBlockState();
            for (BlockPos p : BlockPos.betweenClosed(A.offset(-9, -1, -14), A.offset(13, 7, 0))) {
                int x = p.getX() - A.getX(), y = p.getY() - A.getY(), z = p.getZ() - A.getZ();
                boolean out = x == -9 || x == 13 || z == 0 || z == -14;
                BlockState s = y < 0 ? floor : y == 7 ? base : out ? y == 0 ? hazard : y == 6 ? band : Math.floorMod(x + (z == 0 || z == -14 ? 0 : z), 6) == 0 ? base : wall : z == -7 ? brick : Blocks.AIR.defaultBlockState();
                L.setBlock(p, s, 2);
            }
            hang(L, A.offset(0, 0, 0), Direction.SOUTH, "bulkhead_4x4");
            hang(L, A.offset(-7, 0, -7), Direction.SOUTH, "bolted_2x2");
            hang(L, A.offset(1, 0, -7), Direction.SOUTH, "vault_3x3");
            hang(L, A.offset(8, 0, -7), Direction.SOUTH, "facility_2x2");
            for (BlockPos p : BlockPos.betweenClosed(A.offset(8, 1, 0), A.offset(11, 3, 0))) L.setBlock(p, block("observation_window").defaultBlockState(), 3);
            return 0;
        });
        String at = "%d %d %d";
        BiSet put = (x, y, z, b) -> server.runCommand(String.format(Locale.ROOT, "setblock " + at + " backrooms:%s", A.getX() + x, A.getY() + y, A.getZ() + z, b));
        put.set(7, 2, 1, "door_panel_box[facing=south]");
        put.set(-3, 2, 1, "stencil_sign_yellow[facing=south]{words:\"SECTOR 4\"}");
        for (int x : new int[]{-3, 3, 10}) put.set(x, 6, -6, "emergency_bulkhead_light[facing=down,lit=true]");
        put.set(-3, 3, -6, "facility_exit_sign[facing=south,lit=true]");
        put.set(6, 3, -6, "red_beacon[facing=south,lit=true]");
        c.waitTicks(10);
        stand(A.getX() + 2.5, A.getY() + 1, A.getZ() + 13, 180, 2);
        shot("reinforced", "bunker_outside");
        on(L -> door(L, A).ask(true, Opener.By.HAND));
        c.waitTicks(80);
        stand(A.getX() + 2.5, A.getY(), A.getZ() + 7, 180, 0);
        shot("reinforced", "bunker_open");
        stand(A.getX() + 2.5, A.getY(), A.getZ() - 1, 180, 0);
        shot("reinforced", "bunker_inside");
    }

    private interface BiSet { void set(int x, int y, int z, String b); }
}
