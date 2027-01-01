package net.lal.backrooms.panel;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Kits;
import net.lal.backrooms.TabLayout;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.cassette.TapeNet;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddDocs;
import net.lal.backrooms.studio.StudioTapes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** Items, papers, tapes and kits: what there is of them, and handing them out. */
final class Things {
    private Things() {}

    /** What a tape the panel plays goes by. */
    static final String TAPE = "panel";

    static void init() {
        PanelApi.op("items", Rank.MODERATOR, "Every item, block, paper and tape in the mod.", (w, a) -> {
            ListTag l = new ListTag();
            for (var i : BuiltInRegistries.ITEM) {
                var id = BuiltInRegistries.ITEM.getKey(i);
                if (!id.getNamespace().equals(BackroomsMod.MOD_ID) || i == TabLayout.HEADER || i == TabLayout.GAP || i instanceof BlockItem q && net.lal.backrooms.studio.StudioProps.hidden(q.getBlock())) continue;
                add(l, i instanceof BlockItem ? "block" : "item", id.getPath(), Search.name(i.getName(i.getDefaultInstance()).getString(), id.getPath()), TabLayout.byName(id.getPath()).label);
            }
            for (int d = 0; d < Lore.FIRST + Lore.count(); d++) {
                RddDocs.Doc q = RddDocs.get(d);
                add(l, "paper", "" + d, q.title(), d >= Lore.FIRST ? Search.paper(Lore.placeOf(d)) : "The Reality Displacement Device");
            }
            for (ItemStack s : tapes()) { Cassettes.Tape t = Cassettes.tapeOf(s); add(l, "tape", key(t), t.title(), t.artist().isEmpty() ? "Tapes" : t.artist()); }
            CompoundTag d = new CompoundTag();
            d.put("items", l);
            return d;
        });
        PanelApi.op("item.give", Rank.MODERATOR, "Gives somebody {n} of something: {kind} is item, block, paper or tape. To {player}, or to yourself.", (w, a) -> {
            ItemStack s = stack(a.getStringOr("kind", "item"), a.getStringOr("id", ""));
            ServerPlayer p = whom(w, a);
            int n = Math.clamp(a.getIntOr("n", 1), 1, s.getMaxStackSize() * 36);
            hand(w, p, List.of(s.copyWithCount(n)), n == 1 ? s.getHoverName().getString() : n + " x " + s.getHoverName().getString());
            return new CompoundTag();
        });
        PanelApi.op("paper", Rank.VIEWER, "What a paper says ({id}: its number).", (w, a) -> {
            int d = number(a.getStringOr("id", ""), w);
            CompoundTag t = new CompoundTag();
            t.putString("title", RddDocs.get(d).title());
            t.putString("place", d >= Lore.FIRST ? Search.paper(Lore.placeOf(d)) : "");
            ListTag l = new ListTag();
            for (String s : RddDocs.get(d).pages()) l.add(StringTag.valueOf(s));
            t.put("pages", l);
            return t;
        });
        PanelApi.op("tape.play", Rank.MODERATOR, "Plays a tape ({id}) to whoever asks, and nobody else.", (w, a) -> {
            ServerPlayer p = self(w);
            Cassettes.Tape t = Cassettes.tapeOf(stack("tape", a.getStringOr("id", "")));
            if (!ServerPlayNetworking.canSend(p, TapeNet.Play.TYPE)) throw new PanelApi.Refused("Your game can't play tapes.");
            ServerPlayNetworking.send(p, new TapeNet.Play(TAPE, t, 0, TapeNet.OWN, p.getId(), 1));
            return new CompoundTag();
        });
        PanelApi.op("tape.stop", Rank.MODERATOR, "Stops the tape the panel is playing you.", (w, a) -> {
            if (ServerPlayNetworking.canSend(self(w), TapeNet.Volume.TYPE)) ServerPlayNetworking.send(self(w), new TapeNet.Volume(TAPE, 0));
            return new CompoundTag();
        });
        PanelApi.op("kits", Rank.MODERATOR, "The kits there are, and what's in each.", (w, a) -> {
            ListTag l = new ListTag();
            Kits.all().forEach((name, all) -> {
                CompoundTag t = new CompoundTag();
                t.putString("name", name);
                t.putBoolean("own", Kits.own(name));
                ListTag q = new ListTag();
                for (ItemStack s : all) {
                    CompoundTag i = new CompoundTag();
                    i.putString("id", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
                    i.putString("title", s.getHoverName().getString());
                    i.putInt("n", s.getCount());
                    q.add(i);
                }
                t.put("items", q);
                l.add(t);
            });
            CompoundTag d = new CompoundTag();
            d.put("kits", l);
            return d;
        });
        PanelApi.op("kit.give", Rank.MODERATOR, "Gives a kit ({name}) to {player}, or to yourself.", (w, a) -> {
            String name = a.getStringOr("name", "");
            List<ItemStack> l = Kits.all().get(name);
            if (l == null) throw new PanelApi.Refused("There's no such kit.");
            hand(w, whom(w, a), l, "the kit " + name);
            return new CompoundTag();
        });
        PanelApi.op("kit.save", Rank.ADMIN, "Keeps everything you're carrying as a kit called {name}.", (w, a) -> {
            String name = a.getStringOr("name", "").strip();
            if (name.isEmpty() || name.length() > 40) throw new PanelApi.Refused("Give it a name, of 40 letters at most.");
            if (name.equals(Kits.SURVIVAL) || name.equals(Kits.GENERATORS)) throw new PanelApi.Refused("That one comes with the mod.");
            List<ItemStack> l = new ArrayList<>();
            var in = self(w).getInventory();
            for (int i = 0; i < in.getContainerSize(); i++) if (!in.getItem(i).isEmpty()) l.add(in.getItem(i).copy());
            if (l.isEmpty()) throw new PanelApi.Refused("You aren't carrying anything.");
            List<ItemStack> was = Kits.keep(name, l);
            PanelLog.add(w, "items", "Kept the kit " + name, was == null ? "" : was.size() + " things", l.size() + " things", () -> Kits.keep(name, was));
            return new CompoundTag();
        });
        PanelApi.op("kit.delete", Rank.ADMIN, "Forgets a kit an admin has made ({name}).", (w, a) -> {
            String name = a.getStringOr("name", "");
            if (!Kits.own(name)) throw new PanelApi.Refused("There's no kit like that to forget.");
            List<ItemStack> was = Kits.keep(name, null);
            PanelLog.add(w, "items", "Forgot the kit " + name, was.size() + " things", "", () -> Kits.keep(name, was));
            return new CompoundTag();
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> Kits.open(s.registryAccess()));
    }

    private static void add(ListTag l, String kind, String id, String title, String group) {
        CompoundTag t = new CompoundTag();
        t.putString("k", kind);
        t.putString("i", id);
        t.putString("t", title);
        t.putString("g", group);
        l.add(t);
    }

    /** Every tape: the mod's, and whatever's in the folder of music on the computer the world is on. */
    private static List<ItemStack> tapes() { List<ItemStack> l = new ArrayList<>(Cassettes.recorded()); l.addAll(StudioTapes.shelf()); return l; }

    static void tapes(java.util.function.BiConsumer<String, String> out) { for (ItemStack s : tapes()) { Cassettes.Tape t = Cassettes.tapeOf(s); out.accept(key(t), t.title()); } }

    private static String key(Cassettes.Tape t) { return t.source().isEmpty() ? t.hash() : t.source(); }

    private static int number(String id, PanelApi.Caller w) {
        int d;
        try { d = Integer.parseInt(id); } catch (NumberFormatException e) { d = -1; }
        if (d < 0 || d >= Lore.FIRST + Lore.count() || !w.rank().secrets() && (d < Lore.FIRST || Secrets.place(Lore.placeOf(d)))) throw new PanelApi.Refused("There's no such paper.");
        return d;
    }

    static ItemStack stack(String kind, String id) {
        if (kind.equals("paper")) {
            try { int d = Integer.parseInt(id); if (d >= 0 && d < Lore.FIRST + Lore.count()) return Rdd.document(d); } catch (NumberFormatException e) { /* (isn't one) */ }
        } else if (kind.equals("tape")) {
            for (ItemStack s : tapes()) if (key(Cassettes.tapeOf(s)).equals(id)) return s;
        } else {
            Identifier q = Identifier.tryParse(id.contains(":") ? id : BackroomsMod.MOD_ID + ":" + id);
            if (q != null && q.getNamespace().equals(BackroomsMod.MOD_ID) && BuiltInRegistries.ITEM.containsKey(q)) return new ItemStack(BuiltInRegistries.ITEM.getValue(q));
        }
        throw new PanelApi.Refused("There's no such thing.");
    }

    static ServerPlayer self(PanelApi.Caller w) {
        if (w.player() == null) throw new PanelApi.Refused("Only a player can do that.");
        return w.player();
    }

    private static ServerPlayer whom(PanelApi.Caller w, CompoundTag a) { return a.getStringOr("player", "").isEmpty() ? self(w) : Actions.player(w, a, "player"); }

    private static void hand(PanelApi.Caller w, ServerPlayer p, List<ItemStack> all, String what) {
        for (ItemStack one : all) for (int left = one.getCount(); left > 0; ) {
            ItemStack s = one.copyWithCount(Math.min(left, one.getMaxStackSize()));
            left -= s.getCount();
            if (!p.getInventory().add(s) || !s.isEmpty()) if (!s.isEmpty()) p.spawnAtLocation((ServerLevel) p.level(), s);
        }
        var id = p.getUUID();
        PanelLog.add(w, "items", "Gave " + what + " to " + Actions.name(p), "", what, () -> {
            ServerPlayer q = w.server().getPlayerList().getPlayer(id);
            if (q == null) throw new PanelApi.Refused("They aren't here any more.");
            for (ItemStack s : all) q.getInventory().clearOrCountMatchingItems(z -> ItemStack.isSameItemSameComponents(z, s), false, s.getCount(), q.inventoryMenu.getCraftSlots());
            q.inventoryMenu.broadcastChanges();
        });
    }
}
