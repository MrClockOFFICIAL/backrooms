package net.lal.backrooms.cassette;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Cassettes: blank ones, and ones burned at a research computer. A burned tape remembers what's on it for good: its own id, where
 * it came from (an audio file from the cassettes folder, or a link to a track on Spotify, YouTube or Apple Music), its title and
 * artist, how long it runs, and when it was burned. A tape burned from a file plays that file; one burned from a link only stores
 * the link (nothing is downloaded from those services), and plays back as tape hiss.
 */
public final class Cassettes {
    private Cassettes() {}

    /** What's on a burned tape. kind: "file" or "link"; service: file, spotify, youtube, apple_music. */
    public record Tape(String id, String kind, String service, String source, String title, String artist, String hash, String ext,
                       long size, int seconds, long burnedAt) {
        public static final Codec<Tape> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Tape::id), Codec.STRING.fieldOf("kind").forGetter(Tape::kind),
                Codec.STRING.fieldOf("service").forGetter(Tape::service), Codec.STRING.fieldOf("source").forGetter(Tape::source),
                Codec.STRING.fieldOf("title").forGetter(Tape::title), Codec.STRING.optionalFieldOf("artist", "").forGetter(Tape::artist),
                Codec.STRING.optionalFieldOf("hash", "").forGetter(Tape::hash), Codec.STRING.optionalFieldOf("ext", "").forGetter(Tape::ext),
                Codec.LONG.optionalFieldOf("size", 0L).forGetter(Tape::size), Codec.INT.optionalFieldOf("seconds", 0).forGetter(Tape::seconds),
                Codec.LONG.optionalFieldOf("burned_at", 0L).forGetter(Tape::burnedAt)).apply(i, Tape::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tape> STREAM = ByteBufCodecs.fromCodecWithRegistries(CODEC);

        public boolean playable() {
            return kind.equals("song") || kind.equals("file") && !hash.isEmpty();
        }

        public static String newId() {
            return UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
        }

        public Tape titled(String t, String a) {
            return new Tape(id, kind, service, source, t, a, hash, ext, size, seconds, burnedAt);
        }

        public void write(CompoundTag t, String prefix) {
            t.putString(prefix + "id", id);
            t.putString(prefix + "kind", kind);
            t.putString(prefix + "service", service);
            t.putString(prefix + "source", source);
            t.putString(prefix + "title", title);
            t.putString(prefix + "artist", artist);
            t.putLong(prefix + "size", size);
            t.putInt(prefix + "seconds", seconds);
            t.putLong(prefix + "burned", burnedAt);
        }
    }

    public static final DataComponentType<Tape> TAPE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "tape"),
            DataComponentType.<Tape>builder().persistent(Tape.CODEC).networkSynchronized(Tape.STREAM).build());

    static Item item(String id, java.util.function.Function<Item.Properties, Item> make, Item.Properties p) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id));
        p = p.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.backrooms." + id + ".desc").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(p.setId(key)));
    }

    /** A burned cassette: its label is its title, and its tooltip says where it came from. */
    public static class TapeItem extends Item {
        public TapeItem(Properties p) {
            super(p);
        }

        @Override
        public Component getName(ItemStack stack) {
            Tape t = stack.get(TAPE);
            return t == null ? super.getName(stack) : Component.translatable("item.backrooms.cassette.named", t.title());
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, TooltipDisplay display, java.util.function.Consumer<Component> out, TooltipFlag flag) {
            Tape t = stack.get(TAPE);
            if (t == null) return;
            if (!t.artist().isEmpty()) out.accept(Component.literal(t.artist()).withStyle(ChatFormatting.GRAY));
            out.accept(Component.translatable("cassette.backrooms.service." + t.service()).withStyle(ChatFormatting.DARK_GRAY));
            if (t.seconds() > 0) out.accept(Component.literal(String.format("%d:%02d", t.seconds() / 60, t.seconds() % 60)).withStyle(ChatFormatting.DARK_GRAY));
            out.accept(Component.literal("#" + t.id()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static final Item BLANK = item("blank_cassette", Item::new, new Item.Properties().stacksTo(16));
    public static final Item CASSETTE = item("cassette", TapeItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final Item WALKMAN = item("walkman", Walkman::new, new Item.Properties().stacksTo(1));
    public static final Item BOOMBOX = item("boombox", p -> new Walkman(p, true), new Item.Properties().stacksTo(1));

    // ---------------------------------------------------------------- found in the backrooms

    /** One container in this many has a cassette in it; one cassette found in this many has a backrooms song on it. */
    public static int CHEST_ODDS = 25, SONG_ODDS = 8;
    /** Test hook: cassettes put in containers (blank, with a song). */
    public static int foundBlank, foundSong;

    /** Now and then, a cassette among what a container holds. */
    public static void maybe(net.minecraft.util.RandomSource r, List<ItemStack> out) {
        if (r.nextInt(RARE_ODDS) == 0) {                                      // stupidly rare: one of the tapes found nowhere else
            out.add(tapeOnly(COMMON_TAPE_ONLY + r.nextInt(TAPE_ONLY.length - COMMON_TAPE_ONLY)));
            foundRare++;
            return;
        }
        if (r.nextInt(CHEST_ODDS) != 0) return;
        if (r.nextInt(SONG_ODDS) == 0) {
            out.add(song(r));
            foundSong++;
        } else {
            out.add(new ItemStack(BLANK));
            foundBlank++;
        }
    }

    /** The PA's songs, as found on old tapes. */
    static final String[] SONG_TITLES = {"All That Follows Is True", "Furnished Dead End", "Old Home Not Yet Built", "Still Life", "Sealed Away",
            "Furniture Lament", "Pipes", "Childishly Fresh Eyes", "Heavenly Windows", "Into Each Other's Eyes", "Warm Nights"};

    /** Songs only ever found on tapes (never on the PA): the file (sounds/music/), title, artist, seconds. Already a little worn (distorted, faint static). */
    public static String[][] TAPE_ONLY = {{"tape_christian_dior_denim_flow", "Christian Dior Denim Flow",
            "Kanye West feat. Kid Cudi, Pusha T, John Legend, Lloyd Banks & Ryan Leslie", "423", "denim_flow"},
            {"tape_ye_like_that_remix", "LIKE THAT (Remix)", "Ye", "185", "like_that"},
            {"tape_king_von_armed_and_dangerous", "Armed & Dangerous", "King Von", "124", "armed_and_dangerous"},
            {"tape_gucci_mane_too_hood", "Too Hood", "Gucci Mane feat. Ciara", "216", "too_hood"}};
    /** The tape-only songs found with the others (the rest are the very rare ones; now all of them are). */
    static final int COMMON_TAPE_ONLY = 0;
    /** One container in this many has one of the very rare tapes instead (each as likely as the others). */
    public static int RARE_ODDS = 1000;
    /** Test hook. */
    public static int foundRare;

    /** A found tape with a song on it: one of the PA's (any but the one that's off the air, heavy with static) or one of the tape-only ones. */
    public static ItemStack song(net.minecraft.util.RandomSource r) {
        int pa = 0;
        for (int w : net.lal.backrooms.Intercoms.WEIGHT) if (w > 0) pa++;
        int k = r.nextInt(pa + COMMON_TAPE_ONLY);
        if (k >= pa) return tapeOnly(k - pa);
        int t;
        do t = r.nextInt(net.lal.backrooms.Intercoms.TRACKS.length); while (net.lal.backrooms.Intercoms.WEIGHT[t] == 0);
        return songTape(t);
    }

    public static ItemStack songTape(int track) {
        return burned(new Tape(Tape.newId(), "song", "backrooms", "intercom_" + net.lal.backrooms.Intercoms.TRACKS[track], SONG_TITLES[track], "",
                "", "ogg", 0, net.lal.backrooms.Intercoms.LENGTH[track] / 20, 0));
    }

    public static ItemStack tapeOnly(int i) {
        String[] s = TAPE_ONLY[i];
        ItemStack t = burned(new Tape(Tape.newId(), "song", "backrooms", s[0], s[1], s[2], "", "ogg", 0, Integer.parseInt(s[3]), 0));
        // a tape like no other: its own shell and label
        t.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(List.of(), List.of(), List.of(s[4]), List.of()));
        t.set(DataComponents.RARITY, i < COMMON_TAPE_ONLY ? Rarity.RARE : Rarity.EPIC);
        return t;
    }

    /** The music of The End Is Near: only ever in the manager's desk there [ANSWER 24 Dec]. */
    public static ItemStack shopTape() {
        ItemStack t = burned(new Tape(Tape.newId(), "song", "backrooms", "shop_thank_you_for_shopping", "Thank You for Shopping", "", "", "ogg", 0, SHOP_SECONDS, 0));
        t.set(DataComponents.RARITY, Rarity.RARE);
        return t;
    }

    private static final int SHOP_SECONDS = 96;

    /** A tape of everything that comes with the mod and can be on one. */
    public static List<ItemStack> recorded() {
        List<ItemStack> l = new java.util.ArrayList<>();
        for (int t = 0; t < net.lal.backrooms.Intercoms.TRACKS.length; t++) if (net.lal.backrooms.Intercoms.WEIGHT[t] > 0) l.add(songTape(t));
        l.add(shopTape());
        for (int t = 0; t < tapeOnlyCount(); t++) l.add(tapeOnly(t));
        return l;
    }

    /** Which of the very rare tapes this is; null if it's not one. */
    public static String rare(ItemStack s) {
        Tape t = s.is(CASSETTE) ? tapeOf(s) : null;
        return t != null && t.service().equals("backrooms") && rareTapes().contains(t.source()) ? t.source() : null;
    }

    /** The very rare tapes there are. */
    public static List<String> rareTapes() { List<String> l = new java.util.ArrayList<>(); for (int i = COMMON_TAPE_ONLY; i < TAPE_ONLY.length; i++) l.add(TAPE_ONLY[i][0]); return l; }

    public static int tapeOnlyCount() {
        return TAPE_ONLY.length;
    }

    public static boolean isTape(ItemStack s) {
        return s.is(BLANK) || s.is(CASSETTE);
    }

    public static Tape tapeOf(ItemStack s) {
        return s.is(CASSETTE) ? s.get(TAPE) : null;
    }

    /** A burned cassette holding this. */
    public static ItemStack burned(Tape t) {
        ItemStack s = new ItemStack(CASSETTE);
        s.set(TAPE, t);
        return s;
    }

    /** What the computer's screen shows of its drive: empty, a blank, a burned tape (and what's on it), or a burn under way. */
    public static void describe(CompoundTag t, ItemStack cassette, int burnTick, int burnLength, Tape burning) {
        t.putString("drive", cassette.isEmpty() ? "empty" : cassette.is(BLANK) ? "blank" : "burned");
        Tape tape = tapeOf(cassette);
        if (tape != null) tape.write(t, "tape_");
        t.putInt("burnTick", burnTick);
        t.putInt("burnLength", burnLength);
        if (burning != null) t.putString("burning", burning.title());
        CassetteLibrary.describe(t);
    }

    public static void init() {
        CassetteLibrary.init();
        TapeNet.init();
        Broadcasts.init();
        IntercomInput.init();
    }
}
