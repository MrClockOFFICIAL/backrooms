package net.lal.backrooms.longstair;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** What the admin panel shows of the staircase: its shafts, and which step everybody is on. */
public final class StairView {
    private StairView() {}

    /** Steps somebody is moved by each time they're moved: how many times a shaft has gone round is its base over this. */
    public static final long ROUND = Columns.SHIFT * 2L;

    public static CompoundTag of(ServerLevel L) {
        CompoundTag d = new CompoundTag();
        d.putInt("low", LongStair.MIN_Y);
        d.putInt("high", LongStair.MIN_Y + LongStair.HIGH);
        d.putInt("edge", Columns.EDGE);
        d.putInt("shift", Columns.SHIFT);
        d.putInt("room", LongStair.ROOM_H);
        d.putInt("turn", LongStair.TURN);
        d.putDouble("noReturn", StairConfig.get().noReturn);
        ListTag c = new ListTag(), p = new ListTag();
        for (Columns.Column q : Columns.Data.get(L).columns.values()) {
            CompoundTag t = new CompoundTag();
            t.putInt("id", q.id);
            t.putString("base", q.base.text());
            t.putString("round", rounds(q.base));
            c.add(t);
        }
        for (ServerPlayer s : L.players()) p.add(player(s));
        d.put("columns", c);
        d.put("players", p);
        return d;
    }

    /** One player's: the same number, from the same place, as they're shown themselves. */
    public static CompoundTag player(ServerPlayer s) {
        CompoundTag t = new CompoundTag();
        Num n = Columns.number(s);
        Columns.Column q = Columns.of(s);
        t.putString("id", s.getUUID().toString());
        t.putString("name", s.getGameProfile().name());
        t.putDouble("y", s.getY());
        t.putString("step", n == null ? "" : n.text());
        t.putString("turns", n == null ? "" : String.format(java.util.Locale.ROOT, "%,d", n.n() / LongStair.TURN));
        t.putString("rounds", q == null ? "" : rounds(q.base));
        t.putInt("column", q == null ? 0 : q.id);
        t.putBoolean("over", n != null && !n.real());
        t.putBoolean("lost", Ends.lost(s));
        return t;
    }

    private static String rounds(Num base) { return String.format(java.util.Locale.ROOT, "%,d", Math.abs(base.n() / ROUND)); }
}
