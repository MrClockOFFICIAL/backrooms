package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.lal.backrooms.clock.TownPlan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What the hour does to the streets and houses: lamps, locks, curtains and the four gates. Only near players; the rest catches up when somebody comes. */
public final class TownNight {
    private TownNight() {}

    private static final int LIT = 1, LOCKED = 2, DRAWN = 4;
    private static final Map<Integer, Integer> done = new HashMap<>();
    private static final Map<Long, Boolean> lampsDone = new HashMap<>();

    static void stop() { done.clear(); lampsDone.clear(); }


    public static boolean dark(double h) { return h >= 18.5 || h < 6.2; }
    public static boolean night(double h) { return h >= 21 || h < 6; }
    public static boolean shut(double h) { return h >= 21 || h < 6; }

    /** Whether you could walk in at this hour: homes by day, shops and offices while they're open. */
    public static boolean open(TownPlan.Type t, double h) {
        return switch (t) {
            case POLICE, HOSPITAL_HOUSE, FIRE, HOTEL, BUSES, GLASSHOUSE, SHELL, FRAME, FOUNDATIONS, SITE, CEMETERY, FIELD, PLAYGROUND, BANDSTAND, RAIL_YARD -> true;
            case PUB -> h >= 11 && h < 23;
            case BAKERY -> h >= 6 && h < 17;
            case DINER -> h >= 6 && h < 21;
            case THEATRE -> h >= 10 && h < 23;
            case SHOP, CORNER_SHOP, MARKET_HALL -> h >= 8 && h < 19;
            case TOWN_HALL, COURT, BANK, OFFICES, SCHOOL_HOUSE, LIBRARY, POST, CLOCK_WORKS, FACTORY, WAREHOUSE, WORKS_SHED, CLINIC -> h >= 7.8 && h < 18;
            case HEADQUARTERS, BARRACKS, MOTOR_POOL, STORES, BUNKER, WATCHTOWER -> h >= 6 && h < 21;
            default -> h >= 7 && h < 21;
        };
    }

    private static int state(TownLives t, Lot l, double h) {
        TownPlan p = t.plan;
        boolean home = TownFolk.home(l.type()) && l.type() != TownPlan.Type.BARRACKS, open = open(l.type(), h);
        int s = open ? 0 : LOCKED;
        if (!home) return s | (open || p.unit(l.id(), 0, 80) < .12 ? LIT : 0);
        if (dark(l)) return s | DRAWN;
        boolean up = h >= 17.8 && h < 22.6 + p.unit(l.id(), TownTime.day(t.L), 81) * .6 || h >= 5.2 && h < 7.6 || p.unit(l.id(), TownTime.day(t.L), 82) < .06;
        boolean trade = l.type() == TownPlan.Type.SHOP || l.type() == TownPlan.Type.CORNER_SHOP || l.type() == TownPlan.Type.PUB || l.type() == TownPlan.Type.DINER || l.type() == TownPlan.Type.BAKERY;
        if (up || trade && open) s |= LIT;
        if (!trade && (h >= 20 || h < 7)) s |= DRAWN;
        return s;
    }

    private static final Set<Integer> mourning = new HashSet<>();
    private static boolean dark(Lot l) { return mourning.contains(l.id()); }

    static void tick(ServerLevel L) {
        TownLives t = TownLives.now;
        if (t == null || t.folk == null) return;
        long now = L.getGameTime();
        double h = t.hour();
        boolean thirteen = TownThirteen.on(L);
        if (thirteen) flicker(L, t.plan);
        else if (now % 10 == 0) lamps(L, t.plan, dark(h) || now < TownOdd.lampsUntil);
        if (now % 40 == 3) {
            mourning.clear();
            long day = TownTime.day(L);
            for (TownData.Dead x : TownData.get(L).s.dead) if (day - x.day <= 3 && x.household >= 0) mourning.add(x.household / 8);
        }
        if (now % 20 == 5) gates(L, h);
        int left = 2;
        if (now % 4 != 0) return;
        List<Lot> l = new ArrayList<>();
        Set<Integer> in = new HashSet<>();
        for (ServerPlayer p : L.players()) for (int dx = -96; dx <= 96; dx += 64) for (int dz = -96; dz <= 96; dz += 64) for (Lot o : t.plan.lotsIn(p.getBlockX() + dx, p.getBlockZ() + dz)) if (in.add(o.id())) l.add(o);
        done.keySet().removeIf(i -> !in.contains(i));
        ServerPlayer p0 = L.players().isEmpty() ? null : L.players().get(0);
        if (p0 != null) l.sort(java.util.Comparator.comparingDouble(o -> p0.distanceToSqr(o.cx(), p0.getY(), o.cz())));
        for (Lot o : l) {
            int s = state(t, o, h);
            if (done.getOrDefault(o.id(), -1) == s) continue;
            if (!L.hasChunksAt(o.x0(), o.z0(), o.x1(), o.z1())) continue;
            set(L, o, s);
            done.put(o.id(), s);
            if (--left == 0) break;
        }
    }

    /** Gives a whole building its state for the hour. */
    static void set(ServerLevel L, Lot o, int s) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int top = TownPlan.Y + 32;
        for (int x = o.x0(); x <= o.x1(); x++) for (int z = o.z0(); z <= o.z1(); z++) for (int y = TownPlan.Y; y < top; y++) {
            BlockState b = L.getBlockState(m.set(x, y, z)), n = b;
            if (b.isAir()) continue;
            Block k = b.getBlock();
            if (k instanceof TownBlocks.HouseLamp || k instanceof TownBlocks.WallLamp) n = b.setValue(BlockStateProperties.LIT, (s & LIT) != 0);
            else if (k instanceof TownBlocks.Curtain) n = b.setValue(TownBlocks.Curtain.DRAWN, (s & DRAWN) != 0);
            else if (k instanceof TownBlocks.Door && outer(o, x, z)) { n = b.setValue(TownBlocks.Door.LOCKED, (s & LOCKED) != 0); if ((s & LOCKED) != 0 && L.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(m).inflate(.5)).isEmpty()) n = n.setValue(TownBlocks.Door.OPEN, false); }
            if (n != b) L.setBlock(m, n, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static boolean outer(Lot o, int x, int z) { return x <= o.x0() + 3 || x >= o.x1() - 3 || z <= o.z0() + 3 || z >= o.z1() - 3; }

    /** The thirteenth hour's lamps: guttering, one here and one there. */
    private static void flicker(ServerLevel L, TownPlan p) {
        if (net.lal.backrooms.panel.PanelConfig.steady()) return;
        for (ServerPlayer q : L.players()) {
            List<TownPlan.Lamp> l = p.lampsIn(q.getBlockX(), q.getBlockZ());
            if (l.isEmpty() || L.getRandom().nextInt(3) != 0) continue;
            TownPlan.Lamp k = l.get(L.getRandom().nextInt(l.size()));
            BlockPos b = new BlockPos(k.x(), TownPlan.Y + 3, k.z());
            BlockState s = L.hasChunkAt(b) ? L.getBlockState(b) : null;
            if (s == null || !(s.getBlock() instanceof TownBlocks.Lamp)) continue;
            L.setBlock(b, s.setValue(TownBlocks.Lamp.LIT, !s.getValue(TownBlocks.Lamp.LIT) && L.getRandom().nextInt(3) != 0), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            lampsDone.remove(b.asLong());
        }
    }

    private static void lamps(ServerLevel L, TownPlan p, boolean on) {
        Set<Long> in = new HashSet<>();
        for (ServerPlayer q : L.players()) for (int dx = -128; dx <= 128; dx += 64) for (int dz = -128; dz <= 128; dz += 64) for (TownPlan.Lamp l : p.lampsIn(q.getBlockX() + dx, q.getBlockZ() + dz)) {
            BlockPos b = new BlockPos(l.x(), TownPlan.Y + 3, l.z());
            if (!in.add(b.asLong()) || lampsDone.getOrDefault(b.asLong(), !on) == on || !L.hasChunkAt(b)) continue;
            BlockState s = L.getBlockState(b);
            if (s.getBlock() instanceof TownBlocks.Lamp && s.getValue(TownBlocks.Lamp.LIT) != on) L.setBlock(b, s.setValue(TownBlocks.Lamp.LIT, on), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            lampsDone.put(b.asLong(), on);
        }
        lampsDone.keySet().retainAll(in);
    }

    /** The little door in a gate: which gate's is open, till when, and when somebody last knocked. */
    private static int wicket = -1;
    private static long until, knocked;

    /** Somebody knocks at a shut gate: the policeman there looks who it is. He lets in anyone the town has nothing against. */
    static void knock(ServerLevel L, ServerPlayer p, BlockPos b) {
        long now = L.getGameTime();
        if (now >= knocked && now - knocked < 40) return;
        knocked = now;
        L.playSound(null, b, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, .8f, .6f);
        if (TownThirteen.on(L)) return;                                                              // nobody comes
        boolean out = TownPlan.far(p.getX(), p.getZ()) > TownPlan.WALL, bad = TownLaw.isWanted(p) || TownData.get(L).of(p.getUUID()).town < 0;
        String s = bad ? "Six o'clock. Same as everybody. Rather less as everybody, in your case." : out ? "Do you know what time it is? I do. In you come, quickly." : "Out? Now? It's your watch. Knock when you want to come in.";
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Through the gate: \"" + s + "\""));
        if (bad) return;
        wicket = Math.abs(b.getZ()) > Math.abs(b.getX()) ? b.getZ() < 0 ? 0 : 2 : b.getX() > 0 ? 1 : 3;
        until = now + 160;
        gates(L, 0);
    }

    private static void gates(ServerLevel L, double h) {
        int s = shut(h) ? 0 : 1;
        for (ServerPlayer p : L.players()) for (int i = 0; i < 4; i++) {
            int gx = i == 1 ? 620 : i == 3 ? -620 : 0, gz = i == 0 ? -620 : i == 2 ? 620 : 0;
            if (Math.abs(p.getX() - gx) > 110 || Math.abs(p.getZ() - gz) > 110 || !L.hasChunkAt(new BlockPos(gx, TownPlan.Y, gz))) continue;
            boolean did = false;
            for (BlockPos b : BlockPos.betweenClosed(gx - 10, TownPlan.Y, gz - 10, gx + 10, TownPlan.Y + 18, gz + 10)) {
                BlockState o = L.getBlockState(b);
                if (!(o.getBlock() instanceof TownBlocks.Gate)) continue;
                boolean open = s == 1 || i == wicket && L.getGameTime() < until && b.getY() < TownPlan.Y + 3 && Math.abs(i % 2 == 0 ? b.getX() : b.getZ()) <= 1;
                if (o.getValue(TownBlocks.Gate.OPEN) != open) { L.setBlock(b, o.setValue(TownBlocks.Gate.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); did = true; }
            }
            if (did) L.playSound(null, gx, TownPlan.Y + 4, gz, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 4f, .5f);
        }
    }

    /** Forget what was set: everything near is looked at again. */
    static void again() { wicket = -1; until = knocked = 0; done.clear(); lampsDone.clear(); }
}
