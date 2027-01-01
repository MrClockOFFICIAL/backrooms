package net.lal.backrooms;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.potholes.ObeliskItems;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.PotholesGeneratorBlock;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * The backrooms' commands.
 * <ul>
 * <li>{@code /backroomshelp [commands|levels|creatures|survival|items]}: what the commands do, and advice and hints;</li>
 * <li>{@code /backrooms}: noclip into a random part of Level 0;</li>
 * <li>{@code /backrooms exit}: back to where you came into the backrooms from;</li>
 * <li>{@code /backrooms where}: which level you're in, how you're holding up, and the nearest way on or out;</li>
 * <li>{@code /backrooms locate [kind]}: the nearest level teleporter (crawl hole, sewer grate, manhole, generator);</li>
 * <li>{@code /backrooms hint}: a random hint;</li>
 * <li>{@code /backrooms sanity}: your sanity; {@code /backrooms sanity set <0-100> [players]} (operators);</li>
 * <li>{@code /backrooms go <level0|poolrooms|fisher_mill|potholes>} (operators): straight to any level;</li>
 * <li>{@code /backrooms kit} and {@code /backrooms generators} (operators): supplies, and every generator block.</li>
 * </ul>
 */
public final class BackroomsCommands {
    private BackroomsCommands() {}

    static final String[] HINTS = {
            "In the Parking Lot, hold a flashlight to a wall outlet: it still works, and the battery charges right up.",
            "The dead cars in the Parking Lot are made of some odd alloy. A crowbar gets more of it off than your hands do.",
            "When the heat spikes in the Parking Lot, the puddles steam into fog. Both make you thirsty, fast.",
            "The pillars in the Parking Lot tell you which floor you're on: A at the bottom, D at the top.",
            "Almond Water steadies your mind: +35 sanity. Stockrooms in Level 0 have boxes of it.",
            "If Momo is at the end of a hallway, keep looking at her. She can't move while you watch.",
            "A Ward Candle keeps Momo away from the spot it burns on, and from anyone sheltering by it.",
            "Momo's Bell sends her away, and settles her momolings.",
            "The dark eats your sanity faster. Stay under the lights, or carry Sodium Embers.",
            "Pitfalls drop a long way. Watch the floor in the darker districts.",
            "The poolrooms are under Level 0. Look for a hole in the floor with a spiral stair down it.",
            "Some of Level 0's walls have been torn open. Behind them is the Fisher Mill. It smells of old flour, and the way in never stays open.",
            "Under the Fisher Mill there is a muddy basement. Something is set in its floor, and there is a draught from it.",
            "Don't punch the white blobs in the muddy basement unless you're ready to run. Sprint: the Lifeform is nearly as fast as Momo.",
            "Fisher Mill's Disease makes your view shake. Old Medicine helps.",
            "In the Potholes, a Wayfinding Shard points to the manhole out.",
            "About one obelisk in ten in the Potholes is hollow. Climb to the top: there's a reliquary up there.",
            "A Humming Stone shows you everything alive nearby, through the walls.",
            "A Hollow Feather lets you drop into the deepest pothole without a scratch.",
            "Lost? /backrooms where tells you which level you're in and the nearest way on.",
            "/backrooms locate finds the nearest torn wall, sewer grate, manhole or generator, and says where it goes. It builds Level 0 ahead if it has to, and also finds momo_den, level0, fisher_mill, motion, parking_lot, potholes and poolrooms.",
            "/backrooms exit takes you back to where you came in, if you've had enough.",
            "Level 0 goes on forever: walk towards its edge and more of it is built ahead of you.",
            "A section with a stair going down in its floor has a basement. It's rarer than the poolrooms.",
            "Now and then an outlet in Level 0 trembles, as if something's scratching behind it. Punch it if you dare.",
            "Somewhere in Level 0 there's a mint-green door with a round window. It goes to Motion, somewhere sunny. Don't stay out after dark.",
            "In Motion, the milk vans parked by the roads have Almond Milk: it clears every effect off you, like milk, and steadies your mind.",
            "In Motion you can fill a glass bottle with Almond Water from the fountain in the square where you arrive.",
            "In the Potholes, when the wind drops and the street lamps start going out, a dust storm is coming: get 4+ blocks down a hole, or inside a hollow obelisk, fast. If the road creaks, move.",
            "The houses in Motion have kitchens, parlours, bedrooms and bathrooms. Check the hutches and chests of drawers: Tin Whistles, Film Splicers, Pocket Sunbeams.",
            "Motion's castle stands on a mountain of glass you can only see up close. A path winds up round the outside. Its gate is barred by day and open at night. The coffers in its great hall are worth the climb.",
            "Supply boxes open once. Check them all; one in five hundred holds a Potholes Generator.",
            "Supply boxes sometimes hold a flashlight, or batteries for one. Sneak and use the flashlight with a battery on you to change it.",
            "Shine a flashlight on an Animation for two seconds and it gives up and fades away.",
            "The Fisher Mill's rusted chests sometimes hold an old lantern: hold it to light your way, or set it down.",
    };

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("backroomshelp")
                .executes(c -> help(c, "commands"))
                .then(Commands.argument("topic", StringArgumentType.word())
                        .suggests(((net.lal.backrooms.ServerSuggestion) (srv, c, b) -> { for (String t : List.of("commands", "levels", "creatures", "survival", "items")) b.suggest(t); return b.buildFuture(); }).toBrigadier())
                        .executes(c -> help(c, StringArgumentType.getString(c, "topic")))));

        d.register(Commands.literal("backroomskit").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> give(c, "10 crackers and 10 Almond Water",
                new ItemStack(SanityItems.CRACKERS, 10), new ItemStack(SanityItems.ALMOND_WATER, 10))));

        var root = Commands.literal("backrooms").executes(c -> {
            if (!op(c.getSource())) {
                c.getSource().sendFailure(Component.literal("Only operators can noclip on command. Find your own way in: build a Reality Displacement Device, or look for a flickering wall deep in an old mineshaft. They say sand and gravel swallow people, too."));
                return 0;
            }
            return noclip(c);
        });
        root.then(Commands.literal("exit").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (!BackroomsDims.isBackrooms(p.level())) {
                c.getSource().sendFailure(Component.literal("You're not in the backrooms."));
                return 0;
            }
            LevelLinks.by(p, LevelLinks.COMMAND);
            String to = BackroomsDims.leave(p);
            c.getSource().sendSuccess(() -> Component.literal("You wake up, back in " + to + ". Was it a dream?"), false);
            return 1;
        }));
        root.then(Commands.literal("where").executes(BackroomsCommands::where));
        root.then(net.lal.backrooms.panel.PanelCommands.tree());
        root.then(Commands.literal("tapes").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))   // your own music
                .then(Commands.literal("list").executes(c -> tapes(c.getSource(), net.lal.backrooms.studio.StudioTapes.found(), false)))
                .then(Commands.literal("reload").executes(c -> {
                    var from = c.getSource();
                    net.lal.backrooms.studio.StudioTapes.reload().thenAcceptAsync(f -> tapes(from, f, true), from.getServer());
                    return 1;
                })));
        root.then(Commands.literal("level1").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))   // the Parking Lot: the places made after pictures; and going over it for holes
                .then(Commands.literal("shot").then(Commands.argument("picture", StringArgumentType.word()).suggests((c, b) -> { for (String k : net.lal.backrooms.level1.halls.Halls.PICTURES) b.suggest(k); return b.buildFuture(); }).executes(BackroomsCommands::shot)))
                .then(Commands.literal("validate").executes(c -> overlook(c, 200)).then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(16, 1500)).executes(c -> overlook(c, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "radius"))))));
        root.then(Commands.literal("papers").executes(c -> {                         // the papers you've read, and the stories
            var who = c.getSource().getPlayerOrException();
            c.getSource().sendSuccess(() -> net.lal.backrooms.rdd.Papers.summary(who), false);
            return 1;
        }));
        root.then(Commands.literal("locate").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .executes(c -> locate(c, "any"))
                .then(Commands.argument("kind", StringArgumentType.word())
                        .suggests(((net.lal.backrooms.ServerSuggestion) (srv, c, b) -> { b.suggest("any"); for (String k : Teleporters.KINDS.keySet()) b.suggest(k); for (Locator.Lvl l : Locator.LEVELS) if (!l.secret()) b.suggest(l.word()); b.suggest("momo_den"); b.suggest("levels"); return b.buildFuture(); }).toBrigadier())
                        .executes(c -> locate(c, StringArgumentType.getString(c, "kind")))
                        .then(Commands.argument("thing", StringArgumentType.word())
                                .suggests(((net.lal.backrooms.ServerSuggestion) (srv, c, b) -> {
                                    String lv = StringArgumentType.getString(c, "kind");
                                    Locator.Lvl l = Locator.level(lv);
                                    if (l != null && !l.secret()) for (String t : Locator.things(lv, false)) b.suggest(t);
                                    return b.buildFuture();
                                }).toBrigadier())
                                .executes(c -> locateThing(c, StringArgumentType.getString(c, "kind"), StringArgumentType.getString(c, "thing"))))));
        root.then(net.lal.backrooms.clock.TownFind.commands());
        root.then(Commands.literal("hint").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            String h = HINTS[c.getSource().getLevel().getRandom().nextInt(HINTS.length)];
            c.getSource().sendSuccess(() -> Component.literal("Hint: " + h).withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }));
        root.then(Commands.literal("sanity").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    float s = Sanity.get(p);
                    c.getSource().sendSuccess(() -> Component.literal(String.format("Sanity: %.0f / 100 (%s)", s, sanityWord(s))), false);
                    return Math.round(s);
                })
                .then(Commands.literal("set").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0, 100))
                                .executes(c -> setSanity(c, List.of(c.getSource().getPlayerOrException())))
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(c -> setSanity(c, List.copyOf(EntityArgument.getPlayers(c, "players"))))))));
        var go = Commands.literal("go").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS));
        for (String where : List.of("level0", "poolrooms", "deep_pools", "studio", "basement", "water_damage", "hollow_suburb", "red_street", "parking_lot", "fisher_mill", "potholes", "motion", "dreamworld", "liminal_home", "level_fun")) {
            var node = Commands.literal(where).executes(c -> go(c, where));
            if (Locator.level(where) != null)                                          // /backrooms go <level> <thing>
                node.then(Commands.argument("thing", StringArgumentType.word())
                        .suggests(((net.lal.backrooms.ServerSuggestion) (srv, c, b) -> { for (String t : Locator.things(where, false)) b.suggest(t); return b.buildFuture(); }).toBrigadier())
                        .executes(c -> goThing(c, where, StringArgumentType.getString(c, "thing"))));
            go.then(node);
        }
        go.then(Commands.literal("level1").executes(c -> go(c, "parking_lot")));
        go.then(Commands.literal("pipe_dreams").executes(c -> net.lal.backrooms.pipes.PipeDreams.enter(c.getSource().getPlayerOrException()) ? 1 : 0));
        var stair = Commands.literal("level_64bit").executes(c -> go64(c, (Long) null));
        for (String t : List.of("way_in", "starting_room", "top", "predatory_door")) stair.then(Commands.literal(t).executes(c -> go64(c, t)));
        go.then(stair.then(Commands.argument("step", com.mojang.brigadier.arguments.LongArgumentType.longArg()).executes(c -> go64(c, com.mojang.brigadier.arguments.LongArgumentType.getLong(c, "step")))));
        go.then(Commands.literal("offices").executes(c -> go(c, "offices")).then(Commands.argument("floor", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, Strata.OFFICE_COUNT))
                .executes(c -> go(c, "offices" + com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "floor")))));
        go.then(Commands.literal("dream_hole").executes(c -> {
            return goWord(c, "dream_hole");
        }));
        for (int i = 0; i < net.lal.backrooms.dreamworld.DreamLayout.AREAS; i++) {
            final int area = i;
            go.then(Commands.literal("dream_" + net.lal.backrooms.dreamworld.DreamLayout.IDS[i]).executes(c -> {
                return goWord(c, "dream_" + net.lal.backrooms.dreamworld.DreamLayout.IDS[area]);
            }));
        }
        // Secret places are typed, never suggested: one word argument with no suggestions handles them.
        go.then(Commands.argument("secret", StringArgumentType.word()).executes(c -> goSecret(c, StringArgumentType.getString(c, "secret")))
                .then(Commands.argument("thing", StringArgumentType.word()).executes(c -> goThing(c, StringArgumentType.getString(c, "secret"), StringArgumentType.getString(c, "thing")))));
        root.then(go);
        root.then(Commands.literal("kit").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> give(c, "a survival kit", Kits.survival().toArray(ItemStack[]::new)))
                .then(Commands.argument("name", StringArgumentType.greedyString())
                        .suggests(((net.lal.backrooms.ServerSuggestion) (srv, c, b) -> { for (String k : Kits.all().keySet()) b.suggest(k); return b.buildFuture(); }).toBrigadier())
                        .executes(c -> {
                            String k = StringArgumentType.getString(c, "name");
                            var l = Kits.all().get(k);
                            if (l == null) { c.getSource().sendFailure(Component.literal("There's no kit called " + k + ". There's " + String.join(", ", Kits.all().keySet()) + ".")); return 0; }
                            return give(c, "the kit " + k, l.toArray(ItemStack[]::new));
                        })));
        root.then(Commands.literal("storm").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerLevel ph = c.getSource().getServer().getLevel(PotholesData.DIMENSION);
            if (ph == null || ph.players().isEmpty()) {
                c.getSource().sendFailure(Component.literal("Nobody's in the Potholes for a storm to roll over."));
                return 0;
            }
            if (net.lal.backrooms.potholes.DustStorm.phase() != net.lal.backrooms.potholes.DustStorm.Phase.NONE) {
                net.lal.backrooms.potholes.DustStorm.stop(ph);
                c.getSource().sendSuccess(() -> Component.literal("The dust storm dies away."), true);
                return 1;
            }
            net.lal.backrooms.potholes.DustStorm.start(ph, net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(ph.getRandom()));
            c.getSource().sendSuccess(() -> Component.literal("A dust storm is coming. (Again to stop it.)"), true);
            return 1;
        }));
        root.then(Commands.literal("studio_song").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            ServerLevel st = net.lal.backrooms.studio.Studio.level(c.getSource().getServer());
            if (st == null || net.lal.backrooms.studio.StudioSong.here(st).isEmpty()) {
                c.getSource().sendFailure(Component.literal("Nobody's in the Studio to play it to."));
                return 0;
            }
            if (net.lal.backrooms.studio.StudioSong.playing()) {
                net.lal.backrooms.studio.StudioSong.stop(st);
                c.getSource().sendSuccess(() -> Component.literal("The song stops."), true);
                return 1;
            }
            net.lal.backrooms.studio.StudioSong.start(st);
            c.getSource().sendSuccess(() -> Component.literal("Do You Like Air Conditioning, on every speaker in the Studio. (Again to stop it. Nothing hunts you in Creative or on Peaceful.)"), true);
            return 1;
        }));
        root.then(Commands.literal("loosen").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(BackroomsCommands::loosen));
        root.then(Commands.literal("generators").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)).executes(c -> give(c, "every generator", Kits.generators().toArray(ItemStack[]::new))));
        root.then(Commands.literal("reset").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal("This wipes every backrooms level clean: everything built in them, everything left there, every record of them. "
                            + "Anyone inside is sent out. They'll be built fresh as people come in. To go ahead: /backrooms reset confirm").withStyle(ChatFormatting.RED), false);
                    return 0;
                })
                .then(Commands.literal("confirm").executes(c -> {
                    if (BackroomsReset.busy) {
                        c.getSource().sendFailure(Component.literal("A reset's already under way."));
                        return 0;
                    }
                    int n = BackroomsReset.start(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Resetting the backrooms" + (n > 0 ? " (" + n + (n == 1 ? " player" : " players") + " sent out)" : "")
                            + ". They're closed until it's done.").withStyle(ChatFormatting.GOLD), true);
                    return 1;
                })));
        root.then(Commands.literal("poolfog").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("thick").executes(c -> poolFog(c.getSource(), net.lal.backrooms.pools.PoolFog.Kind.THICK)))
                .then(Commands.literal("chlorine").executes(c -> poolFog(c.getSource(), net.lal.backrooms.pools.PoolFog.Kind.CHLORINE)))
                .then(Commands.literal("stop").executes(c -> poolFog(c.getSource(), null))));
        root.then(Commands.literal("audio").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("test").then(Commands.argument("place", StringArgumentType.word())
                        .suggests(((net.lal.backrooms.ServerSuggestion) (srv, c, b) -> { for (String k : AudioTest.PLACES.keySet()) b.suggest(k); return b.buildFuture(); }).toBrigadier())
                        .executes(c -> {
                            String place = StringArgumentType.getString(c, "place");
                            if (!AudioTest.PLACES.containsKey(place)) {
                                c.getSource().sendFailure(Component.literal("No such place: " + place + ". Try " + String.join(", ", AudioTest.PLACES.keySet()) + "."));
                                return 0;
                            }
                            int n = AudioTest.start(c.getSource().getPlayerOrException(), place);
                            if (n == 0) {
                                c.getSource().sendFailure(Component.literal(place + " has no sounds registered."));
                                return 0;
                            }
                            c.getSource().sendSuccess(() -> Component.literal("Playing " + n + " sounds of " + place + ", each cut after " + (place.startsWith("doors") ? 4 : 8) + " seconds. /backrooms audio stop to end it.").withStyle(ChatFormatting.GOLD), false);
                            return n;
                        })))
                .then(Commands.literal("room").executes(c -> {
                    String no = net.lal.backrooms.facility.ListeningRoom.build(c.getSource().getPlayerOrException());
                    if (no != null) { c.getSource().sendFailure(Component.literal(no)); return 0; }
                    c.getSource().sendSuccess(() -> Component.literal("The smallest and the biggest door of each style. Use them; stand off along the hall (a gold line every 16 blocks); go round the left end to be behind them.").withStyle(ChatFormatting.GOLD), false);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(c -> {
                    boolean was = AudioTest.stop(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.literal(was ? "Audio test stopped." : "No audio test is running."), false);
                    return was ? 1 : 0;
                })));
        root.then(Commands.literal("level0").requires(Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("reset")
                        .executes(c -> {
                            c.getSource().sendSuccess(() -> Component.literal("This wipes only Level 0: everything built in it and left there. Other levels are untouched. Anyone inside is sent out. To go ahead: /backrooms level0 reset confirm").withStyle(ChatFormatting.RED), false);
                            return 0;
                        })
                        .then(Commands.literal("confirm").executes(c -> {
                            if (BackroomsReset.busy) {
                                c.getSource().sendFailure(Component.literal("A reset's already under way."));
                                return 0;
                            }
                            int n = BackroomsReset.startLevel0(c.getSource().getServer());
                            if (n < 0) {
                                c.getSource().sendFailure(Component.literal("This world has no Level 0."));
                                return 0;
                            }
                            c.getSource().sendSuccess(() -> Component.literal("Making Level 0 over" + (n > 0 ? " (" + n + (n == 1 ? " player" : " players") + " sent out)" : "") + ". The backrooms are closed until it's done.").withStyle(ChatFormatting.GOLD), true);
                            return 1;
                        })))
                .then(styles())
                .then(Commands.literal("validate").executes(c -> validate(c, 0))
                        .then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 3)).executes(c -> validate(c, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "radius")))))
                .then(Commands.literal("defaults").executes(c -> {
                    net.lal.backrooms.level0.L0Config.resetToDefaults();
                    c.getSource().sendSuccess(() -> Component.literal("Level 0's weights are back to the defaults (config/backrooms_level0.json). Areas already built stay as they are; /backrooms level0 reset confirm rebuilds them.").withStyle(ChatFormatting.GOLD), true);
                    return 1;
                })));
        d.register(root);
    }

    /** /backrooms level0 style [rooms|open|hybrid]: what this world's Level 0 is built like from now on. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> styles() {
        var out = Commands.literal("style").executes(c -> {
            ServerLevel L = Level0Dimension.level(c.getSource().getServer());
            if (L == null) return 0;
            c.getSource().sendSuccess(() -> Component.literal("Level 0's style in this world: " + BackroomsTiles.get(L).style().name().toLowerCase(java.util.Locale.ROOT) + " (rooms, open or hybrid)."), false);
            return 1;
        });
        for (net.lal.backrooms.level0.L0Style s : net.lal.backrooms.level0.L0Style.values()) {
            String name = s.name().toLowerCase(java.util.Locale.ROOT);
            out.then(Commands.literal(name).executes(c -> {
                ServerLevel L = Level0Dimension.level(c.getSource().getServer());
                if (L == null) {
                    c.getSource().sendFailure(Component.literal("This world has no Level 0."));
                    return 0;
                }
                BackroomsTiles.get(L).setStyle(s);
                c.getSource().sendSuccess(() -> Component.literal("New parts of Level 0 will be built in the " + name + " style. What's built already stays as it is, with a plain wall and a doorway or two where the two meet. To have it all in the new style: /backrooms level0 reset confirm (that wipes Level 0).").withStyle(ChatFormatting.GOLD), true);
                return 1;
            }));
        }
        return out;
    }

    /** /backrooms level0 validate [radius]: looks for holes in the sections round you. */
    private static int validate(CommandContext<CommandSourceStack> c, int radius) {
        ServerLevel L = Level0Dimension.level(c.getSource().getServer());
        if (L == null || c.getSource().getLevel() != L) {
            c.getSource().sendFailure(Component.literal("Only in Level 0."));
            return 0;
        }
        BackroomsTiles tiles = BackroomsTiles.get(L);
        BlockPos at = BlockPos.containing(c.getSource().getPosition());
        int tx = Math.floorDiv(at.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(at.getZ(), BackroomsGenerator.TILE), seen = 0;
        List<net.lal.backrooms.level0.L0Check.Fault> found = new java.util.ArrayList<>();
        for (int x = tx - radius; x <= tx + radius; x++)
            for (int z = tz - radius; z <= tz + radius; z++) {
                Integer y = tiles.floorY(x, z);
                if (y == null || !tiles.hasFloor(x, z, y)) continue;
                seen++;
                found.addAll(net.lal.backrooms.level0.L0Check.standing(L, x, z, y));
            }
        int n = seen;
        c.getSource().sendSuccess(() -> Component.literal(found.isEmpty() ? "Looked at " + n + (n == 1 ? " section" : " sections") + ": nothing wrong with them."
                : "Looked at " + n + (n == 1 ? " section" : " sections") + ": " + found.size() + " to look at.").withStyle(found.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.GOLD), false);
        for (var f : found.subList(0, Math.min(10, found.size()))) c.getSource().sendSuccess(() -> Component.literal("  " + f.what() + " at " + f.at().toShortString()), false);
        return n;
    }

    static boolean op(CommandSourceStack src) {
        return Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS).test(src);
    }

    private static ItemStack stack(ItemLike i) {
        return new ItemStack(i);
    }

    static String sanityWord(float s) {
        return s >= 80 ? "steady" : s >= 60 ? "uneasy" : s >= 40 ? "rattled" : s >= 20 ? "slipping" : s > 0 ? "coming apart" : "gone";
    }

    // ------------------------------------------------------------------ /backroomshelp

    private static int help(CommandContext<CommandSourceStack> c, String topic) {
        if (!op(c.getSource())) {
            MutableComponent out = Component.literal("=== The backrooms ===").withStyle(ChatFormatting.GOLD);
            for (String l : List.of(
                    "If you're unlucky enough to noclip out of reality, you end up in the backrooms: endless, empty, humming, and not empty at all.",
                    "There's a way in, if you want one: build a Reality Displacement Device. Research its schematic first (lab benches in Level 0's abandoned laboratories), then build the ring.",
                    "Some of the old mineshafts have a patch of wall that flickers yellow. And people buried in sand or gravel don't always suffocate: sometimes they wake up on damp carpet.",
                    "Inside, one block is twelve out here. Keep your sanity up. Don't stay in the dark.",
                    "/backrooms where: which level you're in, and how you're holding up.",
                    "Everything else, you'll have to find out for yourself."))
                out.append(Component.literal("\n" + l).withStyle(ChatFormatting.WHITE));
            c.getSource().sendSuccess(() -> out, false);
            return 1;
        }
        List<String> lines = switch (topic) {
            case "levels" -> List.of(
                    "Level 0 (its own dimension, with the poolrooms): endless yellow rooms in ten themes. It's built ahead of you as you walk. Look out for stockrooms (supplies), pitfalls, staircases to other floors, and the rare basement.",
                    "The Poolrooms: under a hole in Level 0's floor, down a spiral stair. White tile, water, and a dark level below. The Bacteria live here.",
                    "The deep poolrooms (their own dimension): through the glowing doorway at the bottom of the deepest pool there (or /backrooms go deep_pools). Endless: one great floor of pool halls, tunnels, vaults, terraces and corridors, with walkways above some of it and other floors below, darker the deeper you go. Stairs, ladders, slides and waterfalls you can swim join them. Somewhere, a ladder up to a manhole is the way out.",
                    "The Parking Lot (Level 1, its own dimension): down a concrete stairwell found now and then in Level 0, through the steel door at the bottom (or /backrooms go parking_lot). An endless parking garage, four floors deep: pillars, buzzing tubes, puddles, dead cars. Hot, and hotter in the heat spikes; the puddles steam into fog; the power goes out now and then. You get thirsty there. Stairwell doors lead back up.",
                    "The Fisher Mill (its own dimension): through a wall that has been torn open in Level 0 (or, in older ground, a crawl hole low in one). A torn wall caves in behind you. Fifteen dark floors, five stairs, a muddy basement, and Momo's den.",
                    "Motion (its own dimension): through an odd mint-green door, found now and then on a wall in Level 0 (or /backrooms go motion). One big town of cream houses round a fountain of Almond Water, then green hills that never end, all hand-made like a toy; milk vans of Almond Milk, water towers, and a castle on a mountain of glass that you can only see up close. Safe by day. At dusk the sirens wail once, and the Animations come out.",
                    "The Potholes (its own dimension, ultra rare): through a Potholes Generator, or the sewer grate under the flooded basement's water. Endless broken road under a roof 50 up, and obelisks, some hollow.");
            case "creatures" -> List.of(
                    "Momo: watches from the end of hallways, stalks you, then hunts. Look at her and she freezes. Lights die around her. Ward Candles and her bell keep her off.",
                    "Momolings: Momo's little ones, in her den. Rob the den and they get angry, and she comes.",
                    "The Bacteria (Level 0): tall, black and thin-limbed. It hears far better than it sees, and it can crawl where you can.",
                    "The Animations (Motion, at night only): tall, thin green figures with a square, faceless head and pointed limbs, gliding about without a sound. One that sees you stands and stares. It comes a little closer and stares again. After the third time it shrieks and runs at you, and hits hard; go right up to one and it won't wait. At sunrise they vanish.",
                    "The blob (muddy basement): white, pulsing like a heartbeat. Harmless, until you punch it.",
                    "The Fisher Mill Lifeform: what climbs out of the blob. Four blocks tall, three legs, nearly as fast as Momo. It crouches to follow you into low spaces.");
            case "survival" -> List.of(
                    "Watch your sanity (bottom left). It drains in the backrooms, faster in the dark and near creatures; it recovers outside.",
                    "Below 60 you hear things; below 40 the view sways; below 35 you see Momo where she isn't; below 20, darkness and nausea; at 0 it hurts.",
                    "Almond Water (+35) and Stillwater Vials (+25) bring it back. Supply boxes and reliquaries hold them.",
                    "In the Parking Lot, watch your thirst too: heat and fog dry you out. Almond Water (+40) and Almond Milk (+30) quench it; puddle water does too, but gives you Hydrolitis.",
                    "Keep a light: Sodium Embers last forever. Mark your way with Wall Chalk.",
                    "Hint: " + HINTS[c.getSource().getLevel().getRandom().nextInt(HINTS.length)]);
            case "items" -> List.of(
                    "Almond Water (+35 sanity), Crackers, Wall Chalk (marks walls), Ward Candle (keeps Momo away), Momo's Bell (sends her off), Old Medicine (for Fisher Mill's Disease).",
                    "From the Potholes' reliquaries: Wayfinding Shard (points to the way out), Humming Stone (shows everything alive nearby), Stillwater Vial (+25 sanity, night vision), Hollow Feather (slow falling), Sodium Ember (a light that never goes out).",
                    "Generators: Backrooms Generator (a section of Level 0), Full Backrooms Generator (5 x 5 sections), Poolrooms Generator, Fisher Mill Generator (a crawl hole), Potholes Generator, Parking Lot Generator.",
                    "From the Parking Lot: Scrap Alloy (pried off the dead cars), crafted into an Alloy Pipe (a weapon) or a Crowbar (opens the padlocked lockers, and gets more scrap off a car). Outlets there recharge a flashlight. Puddle Water: drinkable, but don't.");
            default -> List.of(
                    "/backrooms: noclip into a random part of Level 0.",
                    "/backrooms exit: back to where you came in from.",
                    "/backrooms where: which level you're in, how you're holding up, and the nearest way on or out.",
                    "/backrooms papers: the papers you've read, and how much of each story you've found.",
                    "/backrooms locate [any|crawl_hole|sewer_grate|manhole|door|generator]: the nearest level teleporter: where it is, which way, and where it goes.",
                    "/backrooms locate <level> [thing] and /backrooms go <level> [thing]: a level's way in, or a room, stair or door in it (level0: pit_grid, long_hall, showroom, crawl_ladder, upper_stair...; fisher_mill: momo_den; dreamworld: its areas). Level 0 builds outward to look if none exists yet.",
                    "/backrooms hint: a random hint.",
                    "/backroomskit: 10 crackers and 10 Almond Water.",
                    "/backrooms sanity: how you're holding up. (Operators: /backrooms sanity set <0-100> [players].)",
                    "(Everything but /backroomshelp's basics, /backrooms where and /backrooms papers is for operators only.) /backrooms reset: wipes every backrooms level and builds it fresh.",
                    "Operators: /backrooms go <level0|poolrooms|deep_pools|parking_lot|fisher_mill|potholes|motion>, /backrooms kit, /backrooms generators, /backrooms loosen (the outlet you're looking at), /backrooms storm (a dust storm in the Potholes), /momo ..., /bacteria ...",
                    "More: /backroomshelp levels | creatures | survival | items");
        };
        MutableComponent out = Component.literal("=== The backrooms: " + topic + " ===").withStyle(ChatFormatting.GOLD);
        for (String l : lines) out.append(Component.literal("\n" + l).withStyle(ChatFormatting.WHITE));
        c.getSource().sendSuccess(() -> out, false);
        return 1;
    }

    // ------------------------------------------------------------------ /backrooms

    /** Noclip: a random part of Level 0. */
    private static int noclip(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (c.getSource().getPlayer() != null) LevelLinks.by(c.getSource().getPlayer(), LevelLinks.COMMAND);
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel L0 = Level0Dimension.level(c.getSource().getServer());
        if (L0 == null) {
            c.getSource().sendFailure(Component.literal("This world has no Level 0 dimension."));
            return 0;
        }
        int tx = p.getRandom().nextInt(51) - 25, tz = p.getRandom().nextInt(51) - 25;
        if (!Ahead.when(p, L0, Ahead.Area.tile(tx, tz), () -> {
            BlockPos at = Level0Dimension.spotIn(L0, tx, tz, p.getRandom());
            BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getRandom().nextFloat() * 360);
            c.getSource().sendSuccess(() -> Component.literal("You noclipped out of reality..."), false);
        })) p.sendOverlayMessage(Component.literal("The ground feels thin..."));
        return 1;
    }

    /** What a command does when it gets there (it can fail like any command). */
    private interface Go {
        int run() throws CommandSyntaxException;
    }

    /** Goes at once if the ground there is loaded; else says so, and goes as soon as it is (see {@link Ahead}). Returns the command's result (1 if it's on its way). */
    private static int whenLoaded(CommandContext<CommandSourceStack> c, ServerPlayer p, ServerLevel to, Ahead.Area area, Go go) throws CommandSyntaxException {
        if (to == null || area == null) return go.run();
        int[] out = {1};
        CommandSyntaxException[] failed = {null};
        boolean now = Ahead.when(p, to, area, () -> {
            try {
                out[0] = go.run();
            } catch (CommandSyntaxException e) {
                failed[0] = e;
            }
        });
        if (failed[0] != null) throw failed[0];
        if (!now) c.getSource().sendSuccess(() -> Component.literal("On the way..."), false);
        return out[0];
    }

    private static int setSanity(CommandContext<CommandSourceStack> c, List<ServerPlayer> players) {
        float v = FloatArgumentType.getFloat(c, "value");
        for (ServerPlayer p : players) Sanity.set(p, v);
        c.getSource().sendSuccess(() -> Component.literal("Set sanity to " + Math.round(v) + " for " + players.size() + (players.size() == 1 ? " player." : " players.")), true);
        return players.size();
    }

    private static int give(CommandContext<CommandSourceStack> c, String what, ItemStack... stacks) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        for (ItemStack s : stacks) if (!p.getInventory().add(s.copy())) p.spawnAtLocation((ServerLevel) p.level(), s.copy());
        c.getSource().sendSuccess(() -> Component.literal("Gave you " + what + "."), false);
        return 1;
    }

    private static int shot(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel L = net.lal.backrooms.level1.Level1.level(c.getSource().getServer());
        String k = StringArgumentType.getString(c, "picture");
        if (L == null || !net.lal.backrooms.level1.halls.Halls.PICTURES.contains(k)) { c.getSource().sendFailure(Component.literal("There's no picture " + k + ". There are: " + String.join(", ", net.lal.backrooms.level1.halls.Halls.PICTURES))); return 0; }
        boolean here = p.level() == L;
        int S = net.lal.backrooms.level1.halls.Halls.SIZE, ri = here ? Math.floorDiv(p.getBlockX(), S) : 0, rj = here ? Math.floorDiv(p.getBlockZ(), S) : 0;
        var h = net.lal.backrooms.level1.Level1.builder(L).halls;
        var s = k.startsWith("11") ? h.passages.picture(k, here ? Math.floorDiv(p.getBlockX(), net.lal.backrooms.level1.Level1Builder.CELL) : 0, here ? Math.floorDiv(p.getBlockZ(), net.lal.backrooms.level1.Level1Builder.CELL) : 0) : h.picture(k, ri, rj);
        if (s == null) { c.getSource().sendFailure(Component.literal("There's nowhere like that near here.")); return 0; }
        net.lal.backrooms.level1.Level1.buildAround(L, Math.floorDiv((int) Math.floor(s.x()), net.lal.backrooms.level1.Level1Builder.CELL), Math.floorDiv((int) Math.floor(s.z()), net.lal.backrooms.level1.Level1Builder.CELL), 1);
        p.teleportTo(L, s.x(), s.y(), s.z(), java.util.Set.of(), s.yaw(), s.pitch(), true);
        c.getSource().sendSuccess(() -> Component.literal("Picture " + k + (s.fov() > 0 ? " (taken with a field of view of " + s.fov() + ")." : ".")), false);
        return 1;
    }

    private static int overlook(CommandContext<CommandSourceStack> c, int r) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (p.level().dimension() != net.lal.backrooms.level1.Level1.KEY) { c.getSource().sendFailure(Component.literal("You're not in the Parking Lot.")); return 0; }
        var from = c.getSource();
        from.sendSuccess(() -> Component.literal("Going over it..."), false);
        net.lal.backrooms.level1.Level1.builder(p.level()).halls.validate(p.blockPosition(), r).thenAcceptAsync(l -> from.sendSuccess(() -> Component.literal(l.getFirst() + ": " + (l.size() == 1 ? "nothing wrong." : l.size() - 1 + " wrong. " + String.join("; ", l.subList(1, Math.min(l.size(), 7))))), false), from.getServer());
        return 1;
    }

    private static int where(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel lv = (ServerLevel) p.level();
        Sanity.Place place = Sanity.place(lv, p);
        String level = net.lal.backrooms.pipes.PipeDreams.in(lv) ? net.lal.backrooms.pipes.PipeFind.where(lv, p.blockPosition()) : net.lal.backrooms.longstair.LongStair.in(lv) ? net.lal.backrooms.longstair.Columns.where(p) : net.lal.backrooms.fun.Fun.in(lv) ? net.lal.backrooms.fun.Fun.where(lv, p.blockPosition()) : net.lal.backrooms.home.Home.in(lv) ? net.lal.backrooms.home.Home.where(lv, p.blockPosition()) : net.lal.backrooms.offices.Offices.in(lv, p.getY()) ? net.lal.backrooms.offices.Offices.where(lv, p.blockPosition()) : switch (place) {
            case LEVEL0 -> net.lal.backrooms.shop.EndShops.inside(lv, p.blockPosition()) != null ? net.lal.backrooms.shop.EndShop.TITLE + ", in Level 0" : "Level 0";
            case BASEMENT -> "Level 0's basement" + (Strata.isLevel0Dim(lv) && Strata.at(p.getY()) == Strata.BASEMENT ? ", " + net.lal.backrooms.layers.LayerPlaces.basement(lv, p.blockPosition()) : "");
            case POOLROOMS -> "the Poolrooms";
            case MILL -> "the Fisher Mill";
            case DEN -> "Momo's den";
            case POTHOLES -> "the Potholes";
            case WATER_DAMAGE -> "Level 0.11, Water Damage";
            default -> lv.dimension() == net.lal.backrooms.pools.Poolrooms.KEY ? "the Deep Poolrooms: " + net.lal.backrooms.pools.Poolrooms.areaOf(lv, p) : BackroomsDims.isBackrooms(lv) ? "somewhere in " + BackroomsDims.name(lv.dimension()) + " (between places)" : BackroomsDims.name(lv.dimension());
        };
        StringBuilder sb = new StringBuilder("You're in " + level + ".");
        if (!op(c.getSource())) {}
        else if (lv.dimension() == BackroomsDims.LEVEL0) {
            int tx = Math.floorDiv(p.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(p.getBlockZ(), BackroomsGenerator.TILE);
            int n = 0;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (BackroomsTiles.get(lv).has(tx + dx, tz + dz)) n++;
            sb.append(" Section ").append(tx).append(", ").append(tz).append(" (").append(BackroomsGenerator.themeAt(lv.getSeed(), p.getBlockX(), p.getBlockZ()).name())
                    .append("); ").append(n).append(" of the 25 sections round here are built.");
            FisherMillPortal.Links links = FisherMillPortal.Links.get(lv.getServer());
            BlockPos best = null;
            for (int i = 0; i < links.count(); i++)
                if (links.outerDim(i) == lv.dimension() && (best == null || links.outerPos(i).distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) best = links.outerPos(i);
            if (best != null && best.distSqr(p.blockPosition()) < 1000 * 1000)
                sb.append(" The nearest way into the Fisher Mill is ").append(ObeliskItems.describe(p.blockPosition(), best)).append(".");
        } else if (lv.dimension() == net.lal.backrooms.level1.Level1.KEY) {
            sb.append(' ').append(net.lal.backrooms.level1.Level1.where(lv, p));
        } else if (lv.dimension() == PotholesData.DIMENSION) {
            sb.append(" The nearest manhole out is ").append(ObeliskItems.describe(p.blockPosition(), net.lal.backrooms.potholes.Potholes.wayOut(lv, p.blockPosition()))).append(".");
        } else if (lv.dimension() == BackroomsDims.FISHER_MILL) {
            FisherMillPortal.Links links = FisherMillPortal.Links.get(lv.getServer());
            BlockPos best = null;
            int mill = Math.floorDiv(p.getBlockX() + FisherMillPortal.SPACING / 2, FisherMillPortal.SPACING);
            boolean torn = mill >= 0 && mill < links.count() && links.isTorn(mill);
            if (torn) sb.append(" The way in has caved in").append(links.grate(mill) == null ? "." : "; the sewer grate out is " + ObeliskItems.describe(p.blockPosition(), links.grate(mill)) + ".");
            for (int i = 0; i < links.count(); i++)
                if (best == null || links.inner(i).distSqr(p.blockPosition()) < best.distSqr(p.blockPosition())) best = links.inner(i);
            if (best == null) {
                FisherMills mills = FisherMills.get(lv);
                best = mills.nearestHole(p.blockPosition());
            }
            if (best != null && !torn) sb.append(" The crawl hole out is ").append(ObeliskItems.describe(p.blockPosition(), best)).append(".");
        }
        float s = Sanity.get(p);
        sb.append(String.format(" Sanity %.0f (%s).", s, sanityWord(s)));
        if (BackroomsDims.isBackrooms(lv)) sb.append(p.getAttached(BackroomsDims.RETURN_POINT) != null ? " /backrooms exit takes you back." : "");
        c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
        return 1;
    }

    /** The nearest level teleporter (of a kind, or any), and the next few after it. */
    private static int locate(CommandContext<CommandSourceStack> c, String kind) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel lv = (ServerLevel) p.level();
        List<net.minecraft.world.level.block.Block> only = null;
        if (kind.equals("levels")) return locateLevels(c, p, lv);
        if (Locator.level(kind) != null) return locateThing(c, kind, "way_in");
        if (Locator.isPlace(kind)) return locatePlace(c, p, lv, kind);
        if (!kind.equals("any")) {
            only = Teleporters.KINDS.get(kind);
            if (only == null) {
                c.getSource().sendFailure(Component.literal("No such kind: " + kind + ". Try any, " + String.join(", ", Teleporters.KINDS.keySet()) + "."));
                return 0;
            }
        }
        List<Teleporters.Found> found = new java.util.ArrayList<>(Teleporters.find(lv, p.blockPosition(), only));
        if (lv.dimension() == BackroomsDims.LEVEL0 && (only == null || only.contains(BackroomsMod.CRAWL_HOLE)))
            for (Teleporters.Found f : Locator.recordedCrawlHoles(lv.getServer(), lv.dimension()))          // the ones the generator wrote down, however far
                if (found.stream().noneMatch(x -> x.pos().equals(f.pos()))) found.add(f);
        found.sort(java.util.Comparator.comparingDouble(f -> f.pos().distSqr(p.blockPosition())));
        String what = kind.equals("any") ? "level teleporter" : kind.replace('_', ' ');
        if (found.isEmpty() && lv.dimension() == BackroomsDims.LEVEL0 && (only == null || only.contains(BackroomsMod.CRAWL_HOLE)) && Locator.startSeek(p)) {
            c.getSource().sendSuccess(() -> Component.literal("None built yet. Building Level 0 outward from here until a way into the Fisher Mill turns up; it will be reported when it does.").withStyle(ChatFormatting.GOLD), false);
            return 1;
        }
        if (found.isEmpty()) {
            c.getSource().sendFailure(Component.literal("No " + what + " anywhere near, in " + BackroomsDims.name(lv.dimension()) + "."
                    + (lv.dimension() == BackroomsDims.LEVEL0 ? " Try walking on: look for a wall that has been torn open." : "")));
            return 0;
        }
        MutableComponent out = Component.literal("Nearest " + what + ": ").withStyle(ChatFormatting.GOLD);
        for (int i = 0; i < Math.min(4, found.size()); i++) {
            Teleporters.Found f = found.get(i);
            if (i == 1) out.append(Component.literal("\nAlso:").withStyle(ChatFormatting.GRAY));
            BlockPos q = f.pos();
            String at = q.getX() + " " + q.getY() + " " + q.getZ();
            out.append(Component.literal((i == 0 ? "" : "\n - ") + f.what() + ", " + ObeliskItems.describe(p.blockPosition(), q) + " ")
                    .withStyle(i == 0 ? ChatFormatting.WHITE : ChatFormatting.GRAY));
            out.append(Component.literal("[" + at + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                    .withClickEvent(new net.minecraft.network.chat.ClickEvent.SuggestCommand("/tp @s " + at))
                    .withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal("Click to fill in a /tp there")))));
        }
        c.getSource().sendSuccess(() -> out, false);
        return found.size();
    }

    /** A named place (Momo's den, a level's way in, and the typed-only secret ones): always answered. */
    private static int locatePlace(CommandContext<CommandSourceStack> c, ServerPlayer p, ServerLevel lv, String word) {
        List<Locator.Place> found = Locator.find(lv.getServer(), word, lv.dimension(), p.blockPosition());
        if (found.isEmpty()) {
            if (Locator.PUBLIC.contains(word) && lv.dimension() == BackroomsDims.LEVEL0 && Locator.startSeek(p)) {
                c.getSource().sendSuccess(() -> Component.literal("Not found yet. Building outward; the way will be reported when one turns up.").withStyle(ChatFormatting.GOLD), false);
                return 1;
            }
            c.getSource().sendFailure(Component.literal("Nothing to point to for " + word + " from here, in " + BackroomsDims.name(lv.dimension()) + "."));
            return 0;
        }
        return showPlaces(c, p, lv, word, found);
    }

    private static int showPlaces(CommandContext<CommandSourceStack> c, ServerPlayer p, ServerLevel lv, String label, List<Locator.Place> found) {
        MutableComponent out = Component.literal("Nearest " + label.replace('_', ' ') + ": ").withStyle(ChatFormatting.GOLD);
        for (int i = 0; i < Math.min(4, found.size()); i++) {
            Locator.Place f = found.get(i);
            BlockPos q = f.pos();
            String at = q.getX() + " " + q.getY() + " " + q.getZ();
            boolean same = f.dim() == lv.dimension(), step = f.go() != null && f.go().startsWith("level_64bit ");          // (a step of the endless staircase has a number, not a place)
            String click = f.go() != null ? "/backrooms go " + f.go() : same ? "/tp @s " + at : "/backrooms go " + (f.dim() == BackroomsDims.FISHER_MILL ? "fisher_mill" : "oosna");
            out.append(Component.literal((i == 0 ? "" : "\n - ") + f.what() + (step ? "" : ", ") + (step ? "" : same ? ObeliskItems.describe(p.blockPosition(), q) : "in " + BackroomsDims.name(f.dim())) + " ")
                    .withStyle(i == 0 ? ChatFormatting.WHITE : ChatFormatting.GRAY));
            out.append(Component.literal(step ? "[go there]" : "[" + at + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN)
                    .withClickEvent(new net.minecraft.network.chat.ClickEvent.SuggestCommand(click))));
        }
        c.getSource().sendSuccess(() -> out, false);
        return found.size();
    }

    /** {@code /backrooms locate <level> [thing]}: a room, stair, door or way in, in a level. Level 0's are written down as they're built, and built ahead if none is. */
    private static int locateThing(CommandContext<CommandSourceStack> c, String level, String thing) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel lv = (ServerLevel) p.level();
        if (Locator.level(level) == null || !Locator.things(level, true).contains(thing)) {
            c.getSource().sendFailure(Component.literal("No such thing in " + level + ": " + thing + ". Try " + String.join(", ", Locator.things(level, false)) + "."));
            return 0;
        }
        List<Locator.Place> found = Locator.findThing(lv.getServer(), level, thing, lv.dimension(), p.blockPosition());
        String label = level.replace('_', ' ') + (thing.equals("way_in") ? "" : " " + thing);
        String kind = level.equals("level0") ? Locator.l0Kind(thing) : null;
        if (found.isEmpty() && kind != null && lv.dimension() == BackroomsDims.LEVEL0 && Locator.startSeek(p, kind, false)) {
            c.getSource().sendSuccess(() -> Component.literal("None built yet. Building Level 0 outward from here until one turns up; it will be reported when it does.").withStyle(ChatFormatting.GOLD), false);
            return 1;
        }
        if (found.isEmpty()) {
            c.getSource().sendFailure(Component.literal("None found for " + label + (kind != null ? ". Stand in Level 0 and it will build outward to look." : ".")));
            return 0;
        }
        return showPlaces(c, p, lv, label, found);
    }

    /** {@code /backrooms locate levels}: the nearest way into every level that isn't a secret, one line each. */
    private static int locateLevels(CommandContext<CommandSourceStack> c, ServerPlayer p, ServerLevel lv) {
        MutableComponent out = Component.literal("Ways into the levels:").withStyle(ChatFormatting.GOLD);
        int n = 0;
        for (Locator.Lvl l : Locator.LEVELS) {
            if (l.secret()) continue;
            List<Locator.Place> f = Locator.findThing(lv.getServer(), l.word(), "way_in", lv.dimension(), p.blockPosition());
            out.append(Component.literal("\n" + l.word().replace('_', ' ') + ": ").withStyle(ChatFormatting.WHITE));
            if (f.isEmpty()) { out.append(Component.literal("none known (try /backrooms go " + l.go() + ")").withStyle(ChatFormatting.GRAY)); continue; }
            BlockPos q = f.get(0).pos();
            n++;
            out.append(Component.literal(f.get(0).what() + ", " + (f.get(0).dim() == lv.dimension() ? ObeliskItems.describe(p.blockPosition(), q) : "in " + BackroomsDims.name(f.get(0).dim())) + " [" + q.getX() + " " + q.getY() + " " + q.getZ() + "]").withStyle(ChatFormatting.GRAY));
        }
        c.getSource().sendSuccess(() -> out, false);
        return n;
    }

    /** The typed-only levels for {@code /backrooms go}. */
    private static int goSecret(CommandContext<CommandSourceStack> c, String where) throws CommandSyntaxException {
        if (where.equals("collective") || where.equals("lattice")) return go(c, where);
        if (where.equals("clock")) return goClock(c);                 // the Clock Dimension: also typed only
        if (where.equals("oosna")) return goOosna(c);                 // typed only, never suggested (the Lattice is secret)
        c.getSource().sendFailure(Component.literal("Unknown place: " + where));
        return 0;
    }

    /** {@code /backrooms go <level> <thing>}: to the nearest of it (Level 0's are built ahead if none yet), or to the level's own way in. */
    private static int goThing(CommandContext<CommandSourceStack> c, String level, String thing) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Locator.Lvl l = Locator.level(level);
        if (l == null) {
            c.getSource().sendFailure(Component.literal("Unknown place: " + level));
            return 0;
        }
        if (!Locator.things(level, true).contains(thing)) {
            c.getSource().sendFailure(Component.literal("No such thing in " + level + ": " + thing + ". Try " + String.join(", ", Locator.things(level, false)) + "."));
            return 0;
        }
        if (level.equals("level_64bit")) return go64(c, thing);
        if (thing.equals("way_in")) return l.secret() ? goSecret(c, l.go()) : go(c, l.go());
        var server = c.getSource().getServer();
        List<Locator.Place> found = Locator.findThing(server, level, thing, p.level().dimension(), p.blockPosition());
        String kind = level.equals("level0") ? Locator.l0Kind(thing) : null;
        if (found.isEmpty() && kind != null) {
            if (p.level().dimension() != BackroomsDims.LEVEL0) {
                return go(c, "level0", () -> goThing(c, level, thing));                 // from inside it, once there
            }
            if (Locator.startSeek(p, kind, true)) {
                c.getSource().sendSuccess(() -> Component.literal("None built yet. Building Level 0 outward; you'll be taken there when one turns up.").withStyle(ChatFormatting.GOLD), false);
                return 1;
            }
        }
        if (found.isEmpty()) {
            c.getSource().sendFailure(Component.literal("None found for " + level + " " + thing + "."));
            return 0;
        }
        Locator.Place f = found.get(0);
        if (f.go() != null && f.dim() != net.lal.backrooms.pools.Poolrooms.KEY) return f.go().equals("oosna") ? goOosna(c) : l.secret() && !f.go().equals("studio") ? goSecret(c, f.go()) : goWord(c, f.go());
        ServerLevel to = server.getLevel(f.dim());
        if (to == null) {
            c.getSource().sendFailure(Component.literal("This world has no " + BackroomsDims.name(f.dim()) + "."));
            return 0;
        }
        return whenLoaded(c, p, to, Arrival.area(to, level, f.pos()), () -> {
            BlockPos at = Arrival.ground(to, level, f.pos());
            LevelLinks.by(p, LevelLinks.COMMAND);
            BackroomsDims.noteEntry(p);
            BackroomsDims.send(p, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
            return 1;
        });
    }

    /** A {@code go} word typed through a code path ("dream_village_hills", "hollow_suburb", ...). */
    private static int goWord(CommandContext<CommandSourceStack> c, String word) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel D = net.lal.backrooms.dreamworld.Dreamworld.level(c.getSource().getServer());
        if (word.equals("dream_hole")) {
            var cfg = net.lal.backrooms.dreamworld.DreamConfig.get();
            return whenLoaded(c, p, D, Ahead.Area.around(cfg.craterX - cfg.craterRadius * 3 / 4, cfg.craterZ, 80), () -> sendToWord(c, word));
        }
        if (word.startsWith("dream_")) {
            int area = net.lal.backrooms.dreamworld.DreamLayout.byName(word.substring(6));
            return whenLoaded(c, p, D, area < 0 ? null : dreamArea(area), () -> sendToWord(c, word));
        }
        return go(c, word);
    }

    /** The ground built round the way into an area of the Dreamworld. */
    private static Ahead.Area dreamArea(int area) {
        var a = net.lal.backrooms.dreamworld.DreamLayout.arrival(area);
        return Ahead.Area.around(a.x(), a.z(), 80);
    }

    private static int sendToWord(CommandContext<CommandSourceStack> c, String word) throws CommandSyntaxException {
        if (word.equals("dream_hole")) {
            if (!net.lal.backrooms.dreamworld.Dreamworld.sendToHole(c.getSource().getPlayerOrException())) {
                c.getSource().sendFailure(Component.literal("This world has no Dreamworld."));
                return 0;
            }
            return 1;
        }
        if (word.startsWith("dream_")) {
            int area = net.lal.backrooms.dreamworld.DreamLayout.byName(word.substring(6));
            if (area < 0 || !net.lal.backrooms.dreamworld.Dreamworld.sendToArea(c.getSource().getPlayerOrException(), area)) {
                c.getSource().sendFailure(Component.literal("This world has no such dream area."));
                return 0;
            }
            return 1;
        }
        return 0;
    }

    /** Operators: the outlet you're looking at (or the nearest, within 8 blocks) turns loose: something's behind it now. */
    private static int loosen(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel lv = (ServerLevel) p.level();
        BlockPos best = null;
        var hit = p.pick(8, 1, false);
        if (hit instanceof net.minecraft.world.phys.BlockHitResult bh && lv.getBlockState(bh.getBlockPos()).is(BackroomsMod.WALL_OUTLET)) best = bh.getBlockPos();
        if (best == null)
            for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-8, -4, -8), p.blockPosition().offset(8, 4, 8)))
                if (lv.getBlockState(q).is(BackroomsMod.WALL_OUTLET) && (best == null || q.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) best = q.immutable();
        if (best == null) {
            c.getSource().sendFailure(Component.literal("No outlet within 8 blocks."));
            return 0;
        }
        lv.setBlock(best, lv.getBlockState(best).setValue(OutletBlock.LOOSE, true), net.minecraft.world.level.block.Block.UPDATE_ALL);
        lv.scheduleTick(best, BackroomsMod.WALL_OUTLET, 10);
        BlockPos at = best;
        c.getSource().sendSuccess(() -> Component.literal("The outlet at " + at.toShortString() + " is loose now. Watch it. Then punch it."), false);
        return 1;
    }

    /** Operators: straight to a level. */
    /** Operator test aid: stand in front of Oosna's cage door (the den is built as you arrive). */
    private static int goClock(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (net.lal.backrooms.clock.ClockDimension.level(c.getSource().getServer()) == null) {
            c.getSource().sendFailure(Component.literal("This world has no Clock Dimension."));
            return 0;
        }
        BackroomsDims.noteEntry(p);
        net.lal.backrooms.clock.ClockDimension.enter(p, p.level(), p.blockPosition());
        return 1;
    }

    private static int goOosna(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel L = net.lal.backrooms.lattice.Lattice.level(c.getSource().getServer());
        if (L == null) {
            c.getSource().sendFailure(Component.literal("This world has no Lattice."));
            return 0;
        }
        BlockPos at = net.lal.backrooms.lattice.OosnaDen.doorSpot(L.getSeed());
        return whenLoaded(c, p, L, Ahead.Area.around(at.getX(), at.getZ(), 56), () -> {
            net.lal.backrooms.lattice.Lattice.ensureAround(L, at.getX(), at.getZ(), 3);
            LevelLinks.by(p, LevelLinks.COMMAND);
            BackroomsDims.noteEntry(p);
            BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90);
            return 1;
        });
    }

    /** The Starting Room, or a step of the staircase by its number. */
    private static int go64(CommandContext<CommandSourceStack> c, String thing) throws CommandSyntaxException {
        if (thing.equals("top")) return go64(c, net.lal.backrooms.longstair.Num.TOP.n());
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel S = net.lal.backrooms.longstair.LongStair.level(c.getSource().getServer());
        if (!thing.equals("predatory_door") || S == null) return go64(c, (Long) null);
        var n = net.lal.backrooms.longstair.Deco.nearestDoor(S, net.lal.backrooms.longstair.Columns.of(p), p.getY());
        return n == null ? go64(c, (Long) null) : go64(c, n.plus(-3).n());
    }

    private static int go64(CommandContext<CommandSourceStack> c, Long step) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (net.lal.backrooms.longstair.LongStair.level(c.getSource().getServer()) == null) {
            c.getSource().sendFailure(Component.literal("This world has no " + net.lal.backrooms.longstair.LongStair.NAME + "."));
            return 0;
        }
        LevelLinks.by(p, LevelLinks.COMMAND);
        if (step == null) net.lal.backrooms.longstair.LongStair.enter(p);
        else {
            net.lal.backrooms.longstair.Num n = new net.lal.backrooms.longstair.Num(0, step);
            net.lal.backrooms.longstair.Columns.go(p, n.compareTo(net.lal.backrooms.longstair.Num.TOP) > 0 ? net.lal.backrooms.longstair.Num.TOP : n, null);
        }
        return 1;
    }

    private static int go(CommandContext<CommandSourceStack> c, String where) throws CommandSyntaxException {
        return go(c, where, null);
    }

    /** To a level, once the ground there is loaded ({@link Ahead}); then {@code after}, if given. */
    private static int go(CommandContext<CommandSourceStack> c, String where, Go after) throws CommandSyntaxException {
        if (c.getSource().getPlayer() != null) LevelLinks.by(c.getSource().getPlayer(), LevelLinks.COMMAND);
        ServerPlayer p = c.getSource().getPlayerOrException();
        var server = c.getSource().getServer();
        ServerLevel L0 = Level0Dimension.level(server);
        if (L0 == null) return goNow(c, where, 0, 0);                                    // (says so)
        RandomSource r = p.getRandom();
        int x = 0, z = 0;                                                               // a section, or a spot
        ServerLevel to = L0;
        Ahead.Area area = null;
        switch (where) {
            case "level0" -> area = Ahead.Area.tile(x = r.nextInt(51) - 25, z = r.nextInt(51) - 25);
            case "poolrooms" -> {
                for (int t = 0; t < 30; t++) {
                    x = r.nextInt(81) - 40;
                    z = r.nextInt(81) - 40;
                    if (!BackroomsTiles.get(L0).has(x, z)) break;
                }
                area = Ahead.Area.tile(x, z);
            }
            case "fisher_mill", "mill" -> {
                x = r.nextInt(81) - 40;
                z = r.nextInt(81) - 40;
                if (FisherMillPortal.Links.get(server).count() == 0) area = Ahead.Area.tile(x, z);
            }
            case "deep_pools" -> {
                to = net.lal.backrooms.pools.Poolrooms.level(server);
                area = new Ahead.Area(-net.lal.backrooms.pools.PoolBuilder.CELL, -net.lal.backrooms.pools.PoolBuilder.CELL, net.lal.backrooms.pools.PoolBuilder.CELL - 1, net.lal.backrooms.pools.PoolBuilder.CELL - 1);
            }
            case "basement", "water_damage" -> area = Ahead.Area.tile(0, 0);
            case "studio" -> area = Ahead.Area.around(16, 16, 80);
            case "offices", "offices1", "offices2", "offices3", "offices4", "offices5", "offices6" -> {
                BlockPos at = net.lal.backrooms.offices.Offices.arrival(L0, 0);
                area = Ahead.Area.around(at.getX(), at.getZ(), 80);
            }
            case "level_fun" -> {
                to = net.lal.backrooms.fun.Fun.level(server);
                area = Ahead.Area.cell(0, 0, net.lal.backrooms.fun.FunPlan.S);
            }
            case "liminal_home" -> {
                to = net.lal.backrooms.home.Home.level(server);
                area = Ahead.Area.cell(0, 0, net.lal.backrooms.home.HomePlan.S);
            }
            case "hollow_suburb" -> area = new Ahead.Area(net.lal.backrooms.studio.Studio.SUBURB_X, 0, net.lal.backrooms.studio.Studio.SUBURB_X + 96, 44);
            case "red_street" -> area = new Ahead.Area(net.lal.backrooms.studio.Studio.STREET_X - 16, -48, net.lal.backrooms.studio.Studio.STREET_X + 120, 48);
            case "parking_lot" -> {
                to = net.lal.backrooms.level1.Level1.level(server);
                area = new Ahead.Area(-net.lal.backrooms.level1.Level1Builder.CELL, -net.lal.backrooms.level1.Level1Builder.CELL, 2 * net.lal.backrooms.level1.Level1Builder.CELL - 1, 2 * net.lal.backrooms.level1.Level1Builder.CELL - 1);
            }
            case "motion" -> {
                to = net.lal.backrooms.level94.Level94.level(server);
                area = new Ahead.Area(-96, -96, 95, 95);
            }
            case "dreamworld" -> {
                to = net.lal.backrooms.dreamworld.Dreamworld.level(server);
                area = dreamArea(net.lal.backrooms.dreamworld.DreamLayout.HILLS);
            }
            case "lattice" -> {
                to = net.lal.backrooms.lattice.Lattice.level(server);
                area = Ahead.Area.around(24.5, 6.5, 40);
            }
            case "collective" -> {
                to = net.lal.backrooms.collective.Collective.level(server);
                x = r.nextInt(4000) - 2000;
                z = r.nextInt(4000) - 2000;
                area = Ahead.Area.around(x, z, 64);
            }
            default -> {}
        }
        int fx = x, fz = z;
        return whenLoaded(c, p, to, area, () -> {
            int n = goNow(c, where, fx, fz);
            return n == 0 || after == null ? n : after.run();
        });
    }

    private static int goNow(CommandContext<CommandSourceStack> c, String where, int x, int z) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        var server = c.getSource().getServer();
        ServerLevel L0 = Level0Dimension.level(server);
        RandomSource r = p.getRandom();
        if (L0 == null) {
            c.getSource().sendFailure(Component.literal("This world has no backrooms dimensions."));
            return 0;
        }
        switch (where) {
            case "level0" -> {
                BlockPos at = Level0Dimension.spotIn(L0, x, z, r);
                BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
            }
            case "poolrooms" -> {
                // a fresh section, a little way out, with the poolrooms opened up under it
                for (int t = 0; t < 30; t++) {
                    int tx = t == 0 ? x : r.nextInt(81) - 40, tz = t == 0 ? z : r.nextInt(81) - 40;
                    if (BackroomsTiles.get(L0).has(tx, tz)) continue;
                    BlockPos at = new BlockPos(tx * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2, 65, tz * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2);
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(L0, at, r, false);
                    if (L == null || L.spawn == null) continue;
                    PoolroomsGenerator.Plan P = PoolroomsGenerator.generate(L0, L.spawn, r);
                    if (P == null) continue;
                    BlockPos land = P.centre.atY(P.walkway + 1);
                    for (int[] f : P.features) if (f[0] == PoolroomsGenerator.F_SPIRAL_FOOT) { land = P.world(f[1], P.walkway + 1, f[2]); break; }
                    BackroomsDims.send(p, L0, land.getX() + 0.5, land.getY(), land.getZ() + 0.5, 0);
                    break;
                }
            }
            case "fisher_mill", "mill" -> {
                FisherMillPortal.Links links = FisherMillPortal.Links.get(server);
                if (links.count() == 0) {
                    // a crawl hole into a new mill, in a new section of Level 0
                    BlockPos at = new BlockPos(x * BackroomsGenerator.TILE + 100, 65, z * BackroomsGenerator.TILE + 100);
                    FullGeneratorBlock.generate(L0, at, FullGeneratorBlock.Kind.FISHER_MILL, null);
                }
                if (links.count() == 0) {
                    c.getSource().sendFailure(Component.literal("Couldn't find room for a mill."));
                    return 0;
                }
                BlockPos in = links.inner(r.nextInt(links.count())).east();
                BackroomsDims.send(p, FisherMillPortal.millLevel(server), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, net.minecraft.core.Direction.EAST.toYRot());
            }
            case "deep_pools" -> {
                if (!net.lal.backrooms.pools.Poolrooms.enter(p)) {
                    c.getSource().sendFailure(Component.literal("This world has no poolrooms dimension."));
                    return 0;
                }
            }
            case "basement", "water_damage" -> {
                if (!net.lal.backrooms.layers.Layers.enter(p, where.equals("basement") ? net.lal.backrooms.layers.Layers.BASEMENT : net.lal.backrooms.layers.Layers.WATER)) {
                    c.getSource().sendFailure(Component.literal("This world has no " + (where.equals("basement") ? "Basement." : "Water Damage layer.")));
                    return 0;
                }
            }
            case "offices", "offices1", "offices2", "offices3", "offices4", "offices5", "offices6" -> net.lal.backrooms.offices.Offices.enter(p, where.length() > 7 ? where.charAt(7) - '1' : 0);
            case "level_fun" -> net.lal.backrooms.fun.FunDoors.enter(p, 0, 0);
            case "liminal_home" -> net.lal.backrooms.home.HomeDoors.enter(p, 0, 0);
            case "studio" -> {
                if (!net.lal.backrooms.studio.Studio.enter(p)) {
                    c.getSource().sendFailure(Component.literal("This world has no Abandoned Studio."));
                    return 0;
                }
            }
            case "hollow_suburb", "red_street" -> {
                net.minecraft.server.level.ServerLevel SL = net.lal.backrooms.studio.Studio.level(p.level().getServer());
                if (SL == null) {
                    c.getSource().sendFailure(Component.literal("This world has no Abandoned Studio."));
                    return 0;
                }
                net.minecraft.core.BlockPos at = where.equals("red_street") ? net.lal.backrooms.studio.Studio.builder(SL).street(0) : net.lal.backrooms.studio.Studio.builder(SL).suburb();
                BackroomsDims.send(p, SL, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, where.equals("red_street") ? -90 : 180);
            }
            case "parking_lot" -> {
                if (!net.lal.backrooms.level1.Level1.enter(p)) {
                    c.getSource().sendFailure(Component.literal("This world has no Parking Lot."));
                    return 0;
                }
            }
            case "lattice" -> {
                if (!net.lal.backrooms.lattice.Lattice.enter(p)) {
                    c.getSource().sendFailure(Component.literal("This world has no Lattice."));
                    return 0;
                }
            }
            case "dreamworld" -> {
                if (!net.lal.backrooms.dreamworld.Dreamworld.enter(p)) {
                    c.getSource().sendFailure(Component.literal("This world has no Dreamworld."));
                    return 0;
                }
            }
            case "collective" -> {
                if (!net.lal.backrooms.collective.Collective.enter(p, x, z)) {
                    c.getSource().sendFailure(Component.literal("This world has no Collective."));
                    return 0;
                }
            }
            case "motion" -> {
                if (!net.lal.backrooms.level94.Level94.enter(p)) {
                    c.getSource().sendFailure(Component.literal("This world has no Motion."));
                    return 0;
                }
            }
            case "potholes" -> {
                ServerLevel ph = server.getLevel(PotholesData.DIMENSION);
                PotholesData data = PotholesData.get(server);
                int index;
                if (data.count() > 0) index = r.nextInt(data.count());
                else {
                    index = data.nextIndex();
                    data.add(p.level().dimension(), p.blockPosition());
                }
                BackroomsDims.noteEntry(p);
                PotholesGeneratorBlock.enter(ph, index, p);
            }
            default -> { return 0; }
        }
        c.getSource().sendSuccess(() -> Component.literal("Off to " + where + "."), false);
        return 1;
    }

    /** The player's own tapes: what is in their folder, and what can't be used and why. */
    private static int tapes(net.minecraft.commands.CommandSourceStack from, net.lal.backrooms.studio.StudioTapes.Found f, boolean fresh) {
        StringBuilder b = new StringBuilder(fresh ? "Looked again. " : "");
        b.append(f.tapes().isEmpty() ? "No tapes of your own. Put .mp3, .ogg or .wav files in config/backrooms_studio_tapes, then use /backrooms tapes reload."
                : f.tapes().size() + (f.tapes().size() == 1 ? " tape of your own:" : " tapes of your own:"));
        int n = 0;
        for (var t : f.tapes()) {
            if (++n > 30) { b.append("\n  and ").append(f.tapes().size() - 30).append(" more"); break; }
            int s = t.file().seconds();
            b.append("\n  ").append(t.artist().isEmpty() ? "" : t.artist() + " - ").append(t.title()).append(String.format(java.util.Locale.ROOT, " (%d:%02d)", s / 60, s % 60));
        }
        for (String k : f.skipped()) b.append("\n  Not used: ").append(k);
        from.sendSuccess(() -> Component.literal(b.toString()), false);
        return f.tapes().size();
    }

    /** One of the poolrooms' fogs, now, on the floor you are on; null: none. */
    private static int poolFog(net.minecraft.commands.CommandSourceStack src, net.lal.backrooms.pools.PoolFog.Kind k) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (p.level().dimension() != net.lal.backrooms.pools.Poolrooms.KEY) {
            src.sendFailure(Component.literal("Only in the poolrooms."));
            return 0;
        }
        boolean was = net.lal.backrooms.pools.PoolFog.stop(p.level(), p);
        if (k != null) net.lal.backrooms.pools.PoolFog.start(p.level(), p, k, true);
        src.sendSuccess(() -> Component.literal(k == null ? was ? "The fog on this floor is clearing." : "There is no fog on this floor." : (k == net.lal.backrooms.pools.PoolFog.Kind.THICK ? "A thick fog" : "A chlorine leak") + " on this floor, in ten seconds or so.").withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
