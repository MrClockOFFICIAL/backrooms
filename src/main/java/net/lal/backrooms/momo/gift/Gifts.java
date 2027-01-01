package net.lal.backrooms.momo.gift;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.camp.CampGear;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.BondEvents;
import net.lal.backrooms.momo.mind.Bonds;
import net.lal.backrooms.momo.phone.LineBank;
import net.lal.backrooms.momo.phone.PhoneSounds;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * She leaves things for people: on the floor a little way ahead, on a shelf, by a sleeping bag, at the end of a hall. Some are what they look like and some are not,
 * and how often depends on what she thinks of them; nothing about a gift shows which it is. The other way round, food, Almond Water or a flower dropped near her or in
 * her den is gone when they next look, and she remembers it. Works with or without the phone mod: her messages about it are {@link BondEvents.Listener#gift}.
 */
public final class Gifts extends SavedData {
    public enum Kind {
        WATER(30), CRACKERS(18), BATTERY(14), CHLORINE(8), NOTE(16), DRAWING(8), PHOTO(4), TOOTH(3), HAIR(4);

        final String id = name().toLowerCase(Locale.ROOT);
        final int weight;

        Kind(int w) { weight = w; }

        public String id() { return id; }

        /** What it is, plainly. */
        ItemStack item() {
            return switch (this) {
                case WATER -> new ItemStack(SanityItems.ALMOND_WATER);
                case CRACKERS -> new ItemStack(SanityItems.CRACKERS);
                case BATTERY -> new ItemStack(net.lal.backrooms.lights.Lights.BATTERY);
                case CHLORINE -> new ItemStack(net.lal.backrooms.pools.PoolItems.CHLORINE_TABLETS);
                case NOTE -> new ItemStack(GiftItems.NOTE);
                case PHOTO -> new ItemStack(GiftItems.PHOTO);
                case TOOTH -> new ItemStack(GiftItems.TOOTH);
                case HAIR -> new ItemStack(GiftItems.HAIR);
                case DRAWING -> ItemStack.EMPTY;
            };
        }

        /** In her messages. */
        public String said() {
            return switch (this) { case WATER -> "bottle of almond water"; case CHLORINE -> "tub of tablets"; case HAIR -> "little something"; case PHOTO -> "picture"; default -> id; };
        }

        public static Kind of(String s) {
            for (Kind k : values()) if (k.id.equals(s)) return k;
            return null;
        }
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> FLOWERS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.withDefaultNamespace("flowers"));
    public static final List<String> TRAPS = List.of("real", "bait", "poison", "edge", "empty");

    /** One gift lying somewhere. {@code place}: where it is in her words, always true. */
    public record Given(BlockPos pos, String dim, String owner, String kind, String trap, String place, long at, int state) {
        static final Codec<Given> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Given::pos), Codec.STRING.fieldOf("dim").forGetter(Given::dim),
                Codec.STRING.fieldOf("owner").forGetter(Given::owner), Codec.STRING.fieldOf("kind").forGetter(Given::kind), Codec.STRING.fieldOf("trap").forGetter(Given::trap),
                Codec.STRING.fieldOf("place").forGetter(Given::place), Codec.LONG.fieldOf("at").forGetter(Given::at), Codec.INT.fieldOf("state").forGetter(Given::state)).apply(i, Given::new));

        public Kind what() { return Kind.of(kind); }

        Given with(int s) { return new Given(pos, dim, owner, kind, trap, place, at, s); }
    }

    /** {@link Given#state}: untouched; they came close; and walked on (she has noticed). */
    private static final int LEFT = 0, NEAR = 1, PASSED = 2;

    private final List<Given> out = new ArrayList<>();
    private static final SavedDataType<Gifts> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_gifts"), Gifts::new,
            Given.CODEC.listOf().xmap(l -> { Gifts g = new Gifts(); g.out.addAll(l); return g; }, g -> List.copyOf(g.out)), null);

    private static final Random RNG = new Random();
    /** Test hooks. */
    public static Given last;
    public static int baited, offered;

    public Gifts() {}

    public static Gifts get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public List<Given> all() { return List.copyOf(out); }

    public static void init() {
        GiftItems.init();
        ServerTickEvents.END_SERVER_TICK.register(Gifts::tick);
    }

    // ---------------------------------------------------------------- what, and whether it is a trap

    /** How likely a gift is what it looks like. */
    public static double realChance(Bonds.Type t, double affection) {
        MomoConfig.Relationship c = MomoConfig.get().relationship;
        String k = t == Bonds.Type.OBSESSION && affection < 0 ? "obsession_low" : t.id();
        return c.giftReal.getOrDefault(k, 0.5);
    }

    private static boolean fits(Kind k, String trap) {
        return switch (trap) {
            case "poison" -> k == Kind.WATER || k == Kind.CRACKERS;
            case "empty" -> k == Kind.WATER || k == Kind.NOTE;
            case "bait", "edge" -> k != Kind.DRAWING;
            default -> true;
        };
    }

    public static String pickTrap(Kind k, Bonds.Type t, double affection, Random r) {
        MomoConfig.Relationship c = MomoConfig.get().relationship;
        if (k == Kind.DRAWING || r.nextDouble() < realChance(t, affection)) return "real";
        List<String> can = new ArrayList<>();
        for (String s : c.giftTraps) if (TRAPS.contains(s) && !s.equals("real") && fits(k, s) && (c.giftPoison || !s.equals("poison"))) can.add(s);
        return can.isEmpty() ? "real" : can.get(r.nextInt(can.size()));
    }

    private static Kind pickKind(ServerPlayer p) {
        Bonds.Bond b = Bonds.get(p.level().getServer()).of(p.getUUID());
        Map<Kind, Integer> w = new LinkedHashMap<>();
        for (Kind k : Kind.values()) w.put(k, k.weight);
        if (!b.stamps.containsKey("slept")) w.remove(Kind.PHOTO);                                  // she can only have it from when they slept
        if (p.level().dimension().identifier().getPath().equals("poolrooms")) w.merge(Kind.CHLORINE, 20, Integer::sum);
        int n = RNG.nextInt(w.values().stream().mapToInt(x -> x).sum());
        for (var e : w.entrySet()) if ((n -= e.getValue()) < 0) return e.getKey();
        return Kind.WATER;
    }

    // ---------------------------------------------------------------- where

    private static boolean open(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        return s.getCollisionShape(L, p).isEmpty() && s.getFluidState().isEmpty();
    }

    private static boolean ground(ServerLevel L, BlockPos below) {
        return !L.getBlockState(below).getCollisionShape(L, below).isEmpty();
    }

    /** The places a player could walk to from here, and how far each is. Never loads a chunk. */
    static Map<BlockPos, Integer> walk(ServerLevel L, BlockPos from, int max, int cells) {
        Map<BlockPos, Integer> seen = new LinkedHashMap<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        BlockPos start = from;
        for (int i = 0; i < 4 && !ground(L, start.below()); i++) start = start.below();
        q.add(start);
        seen.put(start, 0);
        while (!q.isEmpty() && seen.size() < cells) {
            BlockPos a = q.poll();
            int d = seen.get(a);
            if (d >= max) continue;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos b = a.relative(dir);
                if (!L.isLoaded(b)) continue;
                BlockPos to = null;
                if (open(L, b) && open(L, b.above())) {
                    for (int dy = 0; dy <= 2 && to == null; dy++) if (ground(L, b.below(dy + 1))) to = b.below(dy);
                        else if (!open(L, b.below(dy + 1))) break;
                } else if (open(L, b.above()) && open(L, b.above(2)) && open(L, a.above(2)) && ground(L, b)) to = b.above();
                if (to != null && seen.putIfAbsent(to, d + 1) == null) q.add(to);
            }
        }
        return seen;
    }

    /** How far down it goes beside this cell (blocks fallen, plus deep water); 0 if there is no drop. */
    static int drop(ServerLevel L, BlockPos cell) {
        int most = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos b = cell.relative(dir);
            if (!open(L, b) || !open(L, b.above())) continue;
            int n = 0;
            BlockPos at = b.below();
            while (n < 24 && L.getBlockState(at).getCollisionShape(L, at).isEmpty()) { n++; at = at.below(); }
            most = Math.max(most, n);
        }
        return most;
    }

    public static final int EDGE = 4;

    private static boolean sees(ServerLevel L, ServerPlayer p, BlockPos at) {
        Vec3 to = Vec3.atCenterOf(at), eye = p.getEyePosition();
        if (to.subtract(eye).normalize().dot(p.getLookAngle()) < 0.2) return false;
        return L.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    private static boolean free(ServerLevel L, BlockPos p, GiftItems.GiftBlock b) {
        return L.getBlockState(p).isAir() && b.defaultBlockState().canSurvive(L, p);
    }

    /** A spot for a gift: where the player is likely to walk next, by a wall or on something, out of their sight. Null if there is none. */
    static BlockPos spot(ServerLevel L, ServerPlayer p, Kind kind, boolean edge) {
        GiftItems.GiftBlock block = GiftItems.BLOCKS.get(kind);
        Map<BlockPos, Integer> cells = walk(L, p.blockPosition(), 34, 3500);
        Vec3 ahead = p.getLookAngle().multiply(1, 0, 1).normalize();
        BlockPos best = null;
        double bs = -1e9;
        for (int need = 8; need >= 3 && best == null; need -= 5) {                                 // close by only where there is nowhere else
            for (var e : cells.entrySet()) {
                BlockPos c = e.getKey();
                int d = e.getValue();
                if (d < need) continue;
                int walls = 0;
                for (Direction dir : Direction.Plane.HORIZONTAL) if (!cells.containsKey(c.relative(dir)) && ground(L, c.relative(dir))) walls++;
                double s = RNG.nextDouble() * 5 - Math.abs(d - 14) * 0.3 + Math.min(walls, 3) * 1.5;
                Vec3 way = Vec3.atCenterOf(c).subtract(p.position()).multiply(1, 0, 1).normalize();
                s += 4 * way.dot(ahead);
                if (s + 14 < bs) continue;
                if (edge) {
                    if (!free(L, c, block) || drop(L, c) < EDGE || sees(L, p, c)) continue;
                } else {
                    BlockPos on = c;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {                             // a shelf, a table or a ledge beside the way
                        BlockPos t = c.relative(dir).above();
                        if (!cells.containsKey(t) && free(L, t, block) && RNG.nextInt(3) > 0) { on = t; s += 4; break; }
                    }
                    if (!free(L, on, block)) continue;
                    if (near(L, on, 3, CampGear.SLEEPING_BAG) != null) s += 6;
                    if (sees(L, p, on)) continue;
                    c = on;
                }
                if (s > bs) { bs = s; best = c.immutable(); }
            }
        }
        return best;
    }

    /** For a drawing: a wall beside the way, at eye height or below. */
    private static BlockPos wall(ServerLevel L, ServerPlayer p, Direction[] facing) {
        List<BlockPos> cells = new ArrayList<>();
        for (var e : walk(L, p.blockPosition(), 30, 2500).entrySet()) if (e.getValue() >= 6) cells.add(e.getKey());
        java.util.Collections.shuffle(cells, RNG);
        for (BlockPos c : cells) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = RNG.nextBoolean() ? c.above() : c, w = at.relative(d);
            if (L.getBlockState(at).isAir() && L.getBlockState(w).isCollisionShapeFullBlock(L, w) && !sees(L, p, at)) { facing[0] = d.getOpposite(); return at.immutable(); }
        }
        return null;
    }

    private static BlockPos near(ServerLevel L, BlockPos at, int r, Block what) {
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r))) if (L.isLoaded(q) && L.getBlockState(q).is(what)) return q.immutable();
        return null;
    }

    /** Where it is, as she would put it; only ever what is so. */
    static String place(ServerLevel L, ServerPlayer p, BlockPos at) {
        if (near(L, at, 3, CampGear.SLEEPING_BAG) != null) return "by the sleeping bag";
        boolean stairs = false, water = false, door = false, ladder = false;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(3, 1, 3))) {
            if (!L.isLoaded(q)) continue;
            BlockState s = L.getBlockState(q);
            if (s.getBlock() instanceof StairBlock) stairs = true;
            else if (s.getBlock() instanceof net.minecraft.world.level.block.LadderBlock) ladder = true;
            else if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) door = true;
            else if (s.getFluidState().is(net.minecraft.tags.FluidTags.WATER) && !s.is(GiftItems.BLOCKS.get(Kind.WATER))) water = true;
        }
        if (ladder) return "by the ladder";
        if (stairs) return "by the stairs";
        if (door) return "by the door";
        if (water) return "by the water";
        double dx = at.getX() + 0.5 - p.getX(), dz = at.getZ() + 0.5 - p.getZ();
        String way = Math.abs(dx) > 2 * Math.abs(dz) ? dx > 0 ? "east" : "west" : Math.abs(dz) > 2 * Math.abs(dx) ? dz > 0 ? "south" : "north" : (dz > 0 ? "south" : "north") + (dx > 0 ? "east" : "west");
        return "a little way " + way + " of you";
    }

    // ---------------------------------------------------------------- leaving one

    /** Leaves a gift for this player now. {@code kind}, {@code trap}: null for her own choice. Null if there was no place for it. */
    public static Given leave(ServerPlayer p, Kind kind, String trap) {
        ServerLevel L = p.level();
        MinecraftServer s = L.getServer();
        Bonds b = Bonds.get(s);
        long now = s.overworld().getGameTime();
        Bonds.Type type = Bonds.type(p);
        if (kind == null) kind = trap == null || trap.equals("real") ? pickKind(p) : trap.equals("empty") && RNG.nextInt(3) == 0 ? Kind.NOTE : trap.equals("poison") && RNG.nextInt(3) == 0 ? Kind.CRACKERS : Kind.WATER;
        if (trap == null) trap = pickTrap(kind, type, b.score(p.getUUID(), Bonds.Score.AFFECTION, now), RNG);
        if (!fits(kind, trap)) return null;
        Direction[] face = {Direction.from2DDataValue(RNG.nextInt(4))};
        BlockPos at = kind == Kind.DRAWING ? wall(L, p, face) : spot(L, p, kind, trap.equals("edge"));
        if (at == null && trap.equals("edge")) return null;
        if (at == null) return null;
        GiftItems.GiftBlock block = GiftItems.BLOCKS.get(kind);
        int pose = kind == Kind.DRAWING ? RNG.nextInt(5) : RNG.nextInt(2);
        L.setBlock(at, block.defaultBlockState().setValue(GiftItems.GiftBlock.FACING, face[0]).setValue(GiftItems.GiftBlock.POSE, pose), Block.UPDATE_ALL);
        if (!(L.getBlockEntity(at) instanceof GiftItems.GiftEntity e)) return null;
        e.trap = trap;
        e.owner = p.getUUID().toString();
        if (kind == Kind.WATER) b.stamp(p.getUUID(), "gift_water", now);
        if (kind == Kind.NOTE) e.text = trap.equals("empty") ? "made you look" : note(p, b, now);
        e.setChanged();
        Given g = new Given(at, L.dimension().identifier().toString(), e.owner, kind.id, trap, place(L, p, at), now, LEFT);
        Gifts all = get(s);
        all.out.add(g);
        all.setDirty();
        last = g;
        return g;
    }

    private static boolean gaveWater(Bonds.Bond b) {
        return b.stamps.containsKey("gift_water");
    }

    /** One of her notes that is true for this player. */
    private static String note(ServerPlayer p, Bonds b, long now) {
        Bonds.Bond bond = b.of(p.getUUID());
        Set<String> seen = new HashSet<>(bond.places.stream().filter(x -> x.startsWith("note|")).toList());
        Map<String, String> slots = new HashMap<>(Map.of("name", p.getGameProfile().name().toLowerCase(Locale.ROOT), "time", "an hour"));
        boolean slept = bond.stamps.containsKey("slept"), gave = !bond.firstGift.isEmpty(), alone = p.level().getServer().getPlayerList().getPlayerCount() < 2;
        LineBank.Line l = LineBank.get().pickNote(RNG, seen, x -> x.condition().isEmpty() && (slept || !x.text().contains("sleep")) && (net.lal.backrooms.momo.phone.PhoneSupport.active() || !x.text().contains("text me")) && (gaveWater(bond) || !x.text().contains("bottle i gave you")) && (gave || !x.text().contains("thank you for the water"))
                && !x.text().contains("yesterday") && (!alone || !x.text().contains("your friend was here")) && (bond.counts.containsKey("spared_momolings") || !x.text().contains("kind to the momolings")),
                x -> true, slots.keySet(), new LineBank.Audience(bond.type().id(), t -> false));
        if (l == null) return ":)";
        bond.places.removeIf(x -> x.startsWith("note|"));
        bond.places.addAll(seen);
        b.setDirty();
        return LineBank.fill(l.text(), slots);
    }

    // ---------------------------------------------------------------- picking one up

    static void take(ServerLevel L, BlockPos pos, ServerPlayer p) {
        BlockState state = L.getBlockState(pos);
        if (!(state.getBlock() instanceof GiftItems.GiftBlock block) || !(L.getBlockEntity(pos) instanceof GiftItems.GiftEntity e)) return;
        Kind k = block.kind;
        ItemStack item = k.item();
        boolean hers = !e.owner.isEmpty();
        switch (k) {
            case WATER -> {
                if (e.trap.equals("empty")) item = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                else if (hers) item.set(GiftItems.FROM_HER, e.trap.equals("poison") ? -1 - RNG.nextInt(1 << 30) : RNG.nextInt(1 << 30));
            }
            case CRACKERS -> { if (hers) item.set(GiftItems.FROM_HER, e.trap.equals("poison") ? -1 - RNG.nextInt(1 << 30) : RNG.nextInt(1 << 30)); }
            case NOTE -> item.set(GiftItems.NOTE_TEXT, e.text.isEmpty() ? ":)" : e.text);
            case CHLORINE -> item.setCount(2);
            default -> { }
        }
        String trap = e.trap, owner = e.owner;
        L.setBlock(pos, (state.getValue(GiftItems.GiftBlock.WATERLOGGED) ? net.minecraft.world.level.block.Blocks.WATER : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), Block.UPDATE_ALL);
        L.playSound(null, pos, PhoneSounds.TAKE, SoundSource.BLOCKS, 0.7f, 0.9f + RNG.nextFloat() * 0.2f);
        if (!p.getInventory().add(item)) p.drop(item, false, null);
        if (!hers) return;
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.MOMO, p, e.trap.equals("real") ? "gift" : "trap");
        Gifts all = get(L.getServer());
        Given g = null;
        for (Given x : all.out) if (x.pos.equals(pos) && x.dim.equals(L.dimension().identifier().toString())) g = x;
        if (g == null) g = new Given(pos, L.dimension().identifier().toString(), owner, k.id, trap, "", 0, LEFT);
        all.out.remove(g);
        all.setDirty();
        boolean own = owner.equals(p.getUUID().toString());
        if (!own) {
            try {
                ServerPlayer first = L.getServer().getPlayerList().getPlayer(UUID.fromString(owner));
                if (first != null) tell(first, "given_away", g, p.getGameProfile().name().toLowerCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) { }
        }
        if (trap.equals("bait")) bait(L, p);
        if (trap.equals("bait") || trap.equals("empty") || trap.equals("edge")) Bonds.event(p, "fell_for_it", 1, 200);
        if (own && !trap.equals("poison")) tell(p, trap, g, "");                                    // of poison she says nothing until it's drunk
    }

    /** She was waiting. */
    private static void bait(ServerLevel L, ServerPlayer p) {
        baited++;
        if (net.lal.backrooms.fisher_mill.WardCandleBlock.wardNear(L, p.blockPosition())) return;
        Bonds.Type t = Bonds.type(p);
        MomoState as = t == Bonds.Type.PREY || t == Bonds.Type.ENEMY || RNG.nextInt(3) == 0 ? MomoState.HUNTING : MomoState.STALKING;
        for (MomoEntity m : L.getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(48), m -> m.isAlive() && m.targetPlayer() == p)) return;      // she already is
        if (MomoSpawner.hasRoomFor(L, p)) MomoSpawner.spawnMomo(L, p, as, true);
    }

    private static void tell(ServerPlayer p, String stage, Given g, String other) {
        if (BondEvents.listener != null) BondEvents.listener.gift(p, stage, g, other);
    }

    /** Something of hers has been eaten or drunk. True if she had put something in it (and it does what that does, instead of any good). */
    public static boolean spiked(ItemStack stack, ServerPlayer p) {
        Integer v = stack.get(GiftItems.FROM_HER);
        if (v == null || v >= 0) return false;
        if (stack.is(SanityItems.ALMOND_WATER)) p.addEffect(new MobEffectInstance(net.lal.backrooms.level1.Level1Items.HYDROLITIS, 1200, 0));
        else p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600, 1));
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 240, 0));
        Bonds.event(p, "fell_for_it", 1, 200);
        tell(p, "poison", new Given(p.blockPosition(), "", p.getUUID().toString(), stack.is(SanityItems.ALMOND_WATER) ? "water" : "crackers", "poison", "", 0, LEFT), "");
        return true;
    }

    // ---------------------------------------------------------------- time

    private static void tick(MinecraftServer s) {
        if (s.getTickCount() % 20 != 17 || !Bonds.on()) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!p.isSpectator() && p.isAlive() && p.level().dimension().identifier().getNamespace().equals(BackroomsMod.MOD_ID)) offerings(p);
        if (!MomoConfig.get().relationship.gifts) return;
        long now = s.overworld().getGameTime();
        if (s.getTickCount() % 100 == 17) for (ServerPlayer p : s.getPlayerList().getPlayers()) due(p, now);
        if (s.getTickCount() % 40 == 17) watch(s, now);
    }

    /** One every half hour to an hour of play, and then only if she feels like it: to friends, pets and the ones she can't leave alone; now and then to the rest. */
    private static void due(ServerPlayer p, long now) {
        if (p.isSpectator() || p.isCreative() || !p.isAlive() || !MomoSpawner.inBackrooms(p.level(), p)) return;
        MomoConfig.Relationship c = MomoConfig.get().relationship;
        Bonds b = Bonds.get(p.level().getServer());
        Bonds.Bond bond = b.of(p.getUUID());
        Long next = bond.stamps.get("gift_next");
        long wait = (long) ((c.giftMinutesMin + RNG.nextDouble() * Math.max(0, c.giftMinutesMax - c.giftMinutesMin)) * 1200);
        if (next == null) { b.stamp(p.getUUID(), "gift_next", now + wait); return; }
        if (now < next) return;
        double want = switch (Bonds.type(p)) { case FRIEND, PET, OBSESSION -> 1; case PREY, ENEMY -> 0.5; case RIVAL -> 0.4; case STRANGER -> 0.2; };
        if (b.score(p.getUUID(), Bonds.Score.AFFECTION, now) > 60) want = 1;
        boolean yes = RNG.nextDouble() < want;
        Given g = yes ? leave(p, null, null) : null;
        b.stamp(p.getUUID(), "gift_next", yes && g == null ? now + 1200 : now + wait);              // no good place here: again in a minute
        if (g != null && RNG.nextInt(100) < 45) tell(p, "left", g, "");
    }

    /** Somebody walks up to one and leaves it; and nothing lies about for ever. */
    private static void watch(MinecraftServer s, long now) {
        Gifts all = get(s);
        for (int i = all.out.size() - 1; i >= 0; i--) {
            Given g = all.out.get(i);
            ServerLevel L = null;
            for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().toString().equals(g.dim)) L = l;
            if (L == null || !L.isLoaded(g.pos)) continue;
            if (!(L.getBlockState(g.pos).getBlock() instanceof GiftItems.GiftBlock)) { all.out.remove(i); all.setDirty(); continue; }
            ServerPlayer p = null;
            for (ServerPlayer q : L.players()) if (q.getUUID().toString().equals(g.owner)) p = q;
            double d = p == null ? 1e9 : Math.sqrt(p.blockPosition().distSqr(g.pos));
            if (g.state == LEFT && d < 7) all.set(i, g.with(NEAR));
            else if (g.state == NEAR && d > 28 && !g.kind.equals("drawing")) { all.set(i, g.with(PASSED)); if (p != null) tell(p, "ignored", g, ""); }
            boolean anyone = false;
            for (ServerPlayer q : L.players()) if (q.blockPosition().distSqr(g.pos) < 40 * 40) anyone = true;
            if (now - g.at > 3 * 24000L && !anyone && !g.kind.equals("drawing")) { L.setBlock(g.pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); all.out.remove(i); all.setDirty(); }
        }
    }

    private void set(int i, Given g) {
        out.set(i, g);
        setDirty();
    }

    // ---------------------------------------------------------------- what they leave for her

    /** Almond Water, something to eat, or a flower. */
    static String offering(ItemStack s) {
        if (s.is(SanityItems.ALMOND_WATER)) return "almond water";
        if (s.is(FLOWERS)) return "flower";
        return s.has(DataComponents.FOOD) ? "food" : null;
    }

    static int offerings(ServerPlayer p) {
        ServerLevel L = p.level();
        int took = 0;
        for (ItemEntity it : L.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(24))) {
            if (it.getAge() < 40 || !(it.getOwner() instanceof ServerPlayer from) || from != p) continue;
            String what = offering(it.getItem());
            if (what == null) continue;
            boolean her = !L.getEntitiesOfClass(MomoEntity.class, it.getBoundingBox().inflate(6), MomoEntity::isAlive).isEmpty();
            if (!her && near(L, it.blockPosition(), 7, BackroomsMod.DEN_CHEST) == null && near(L, it.blockPosition(), 7, BackroomsMod.MOMO_NEST) == null) continue;
            boolean watched = false;
            for (ServerPlayer q : L.players()) if (sees(L, q, it.blockPosition())) watched = true;
            if (watched) continue;                                                                 // not while anyone looks
            it.discard();
            offered++;
            took++;
            Bonds b = Bonds.get(L.getServer());
            Bonds.Bond bond = b.of(p.getUUID());
            long now = L.getServer().overworld().getGameTime();
            Bonds.event(p, "gave_her_something");
            b.appease(p.getUUID(), MomoConfig.get().relationship.grudgeApology, "a gift", now);
            if (bond.firstGift.isEmpty()) { bond.firstGift = what; b.setDirty(); }
            tell(p, "to_her", new Given(it.blockPosition(), "", p.getUUID().toString(), what, "real", "", now, LEFT), what);
        }
        return took;
    }
}
