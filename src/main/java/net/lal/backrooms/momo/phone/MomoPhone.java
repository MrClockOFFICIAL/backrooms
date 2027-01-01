package net.lal.backrooms.momo.phone;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The link to Mobile Networks, all by reflection (that mod's licence forbids copying or bundling it, and nothing here is compiled against it). Her texts go in as a
 * chat with a profile named "momo" that takes replies (the phone mod's own operator chat), so she appears in Messages with her name and picture and the player can
 * answer; the player's answers are read back by watching that chat. This class is only ever loaded through {@link PhoneSupport}, when the phone mod is installed.
 * Anything that does not fit throws, and {@link PhoneSupport} turns her phone features off with one warning.
 */
final class MomoPhone {
    private MomoPhone() {}

    /** The phone mod calls a group of profiles a "server" and wants its id to be a UUID: hers is a fixed one of our own, so she never mixes with a player's data centre. */
    static final String SERVER = UUID.nameUUIDFromBytes("backrooms-momo".getBytes()).toString();
    static final String NAME = "momo";
    /** Shown in her first text (the phone mod's own numbers are 1 to 9 digits, so hers is only ever text). */
    static final String NUMBER = "(131) 513 1519";

    private static Method service, db, stage, createProfile, profiles, sendOperator, list, page, chatOf;
    private static Field dirty;
    private static Method profileName, profileId, chatId, pageMessages, msgSender, msgText, msgSeq;
    private static volatile String profile;

    /** The last text a player sent her (a hook for tests and for later stages). */
    static volatile String lastPlayerText = "";

    private static Method find(Class<?> c, String name, int n) throws NoSuchMethodException {
        for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == n) {
            m.setAccessible(true);
            return m;
        }
        throw new NoSuchMethodException(c.getName() + "." + name + "/" + n);
    }

    static void link() throws Exception {
        Class<?> mn = Class.forName("com.nathan.mobilenetworks.MessagesNetwork");
        service = find(mn, "service", 1);
        Class<?> svc = Class.forName("com.nathan.mobilenetworks.MessagesNetwork$Service");
        db = find(svc, "db", 0);
        dirty = svc.getDeclaredField("dirty");
        dirty.setAccessible(true);
        Class<?> repo = Class.forName("com.nathan.mobilenetworks.messages.MessageRepository");
        stage = find(repo, "stage", 2);
        createProfile = find(repo, "createProfile", 6);
        profiles = find(repo, "profiles", 1);
        sendOperator = find(repo, "sendOperator", 5);
        list = find(repo, "list", 4);
        page = find(repo, "page", 6);
        Class<?> prof = Class.forName("com.nathan.mobilenetworks.messages.MessageModel$Profile");
        profileName = prof.getMethod("name");
        profileId = prof.getMethod("id");
        chatId = Class.forName("com.nathan.mobilenetworks.messages.MessageModel$Chat").getMethod("id");
        Class<?> tp = Class.forName("com.nathan.mobilenetworks.messages.MessageModel$ThreadPage");
        pageMessages = tp.getMethod("messages");
        Class<?> msg = Class.forName("com.nathan.mobilenetworks.messages.MessageModel$Message");
        msgSender = msg.getMethod("sender");
        msgText = msg.getMethod("text");
        msgSeq = msg.getMethod("sequence");
    }

    private static Object repo(MinecraftServer s) throws Exception {
        return db.invoke(service.invoke(null, s));
    }

    /** Her profile id, made (with her picture) the first time. */
    private static synchronized String profile(MinecraftServer s) throws Exception {
        if (profile != null) return profile;
        Object repo = repo(s);
        for (Object p : (List<?>) profiles.invoke(repo, SERVER)) if (NAME.equals(profileName.invoke(p))) return profile = (String) profileId.invoke(p);
        Object token = stage.invoke(repo, SERVER, avatar());
        Object p = createProfile.invoke(repo, SERVER, SERVER, NAME, token, false, 64);
        return profile = (String) profileId.invoke(p);
    }

    /** Her picture: {@code config/backrooms_momo_avatar.jpg} if a player put one there, else the one in the mod. */
    private static byte[] avatar() throws Exception {
        Path over = FabricLoader.getInstance().getConfigDir().resolve("backrooms_momo_avatar.jpg");
        if (Files.isRegularFile(over)) return Files.readAllBytes(over);
        try (InputStream in = MomoPhone.class.getResourceAsStream("/assets/backrooms/momo_phone/avatar.jpg")) {
            if (in == null) throw new IllegalStateException("her picture is missing from the mod");
            return in.readAllBytes();
        }
    }

    /** Sends the player a text from her (null: her first-contact line, adding her contact). Returns what was sent. */
    static String send(ServerPlayer p, String line) throws Exception {
        return send(p, line, false);
    }

    /** {@code voice}: a voicemail transcript. */
    static String send(ServerPlayer p, String line, boolean voice) throws Exception {
        MinecraftServer s = p.level().getServer();
        PhoneState st = PhoneState.get(s);
        PhoneState.Player me = st.of(p.getUUID());
        boolean first = !me.revealed;
        if (me.used == null) me.used = new java.util.HashSet<>();
        if (line == null) {
            LineBank.Line l = LineBank.get().pick("first_contact", LineBank.Mix.DEFAULT, new java.util.Random(), me.used, null, PhoneSupport::switchOn);
            line = l != null ? l.text() : FIRST.get(0);
        }
        line = LineBank.fill(line, java.util.Map.of("name", LineBank.misspell(p.getGameProfile().name().toLowerCase(), new java.util.Random())));
        if (!first) line = PhoneSlots.corrupt(p, me, line, voice);
        if (voice) line = PhoneCalls.transcript(line);
        Object chat = sendOperator.invoke(repo(s), SERVER, profile(s), p.getUUID().toString(), line, true);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.MOMO, p, "text");
        if (first) chat = sendOperator.invoke(repo(s), SERVER, profile(s), p.getUUID().toString(), NUMBER, true);  // her number, so it can be texted back later
        me.chat = (String) chatId.invoke(chat);
        if (!me.revealed) me.revealedAt = System.currentTimeMillis();
        me.revealed = true;
        me.sent += first ? 2 : 1;
        me.herLast = s.overworld().getGameTime();
        if (line.contains("freak")) me.saidFreak = true;
        PhoneSlots.spend(me);
        st.save();
        notice(p, me);
        PhoneBuzz.arrived(p, false);
        return line;
    }

    private static Method toPlayer, unread;
    private static java.lang.reflect.Constructor<?> smsNotice, banner;

    private static void linkNotices() throws Exception {
        if (banner != null) return;
        toPlayer = find(Class.forName("com.nathan.mobilenetworks.ModNetwork"), "sendToPlayer", 2);
        unread = find(Class.forName("com.nathan.mobilenetworks.messages.MessageRepository"), "unread", 1);
        smsNotice = Class.forName("com.nathan.mobilenetworks.MessagesNetwork$SmsNoticePayload").getDeclaredConstructor(int.class, boolean.class);
        smsNotice.setAccessible(true);
        java.lang.reflect.Constructor<?> b = Class.forName("com.nathan.mobilenetworks.PhoneCalls$CallNotificationPayload").getDeclaredConstructor(String.class, String.class, boolean.class);
        b.setAccessible(true);
        banner = b;
    }

    /** Tells the phone something came: the phone's own notice with its sound, or on silent just the count. */
    private static void notice(ServerPlayer p, PhoneState.Player me) throws Exception {
        MinecraftServer s = p.level().getServer();
        if (!me.silent) {
            Object svc = service.invoke(null, s);
            @SuppressWarnings("unchecked") Set<UUID> d = (Set<UUID>) dirty.get(svc);
            d.add(p.getUUID());                                                              // so the phone buzzes at the next notice tick
            return;
        }
        linkNotices();
        int n = (Integer) unread.invoke(repo(s), p.getUUID().toString());
        toPlayer.invoke(null, p, smsNotice.newInstance(n, false));
        if (n > 0) banner(p, NAME, n + (n == 1 ? " new message" : " new messages"));
    }

    /** A plain entry in her chat that is not something she wrote ("Missed call"): no noise, never broken. */
    static void note(ServerPlayer p, String text) throws Exception {
        MinecraftServer s = p.level().getServer();
        sendOperator.invoke(repo(s), SERVER, profile(s), p.getUUID().toString(), text, true);
        linkNotices();
        toPlayer.invoke(null, p, smsNotice.newInstance((Integer) unread.invoke(repo(s), p.getUUID().toString()), false));
    }

    /** One of the phone's own banners, without a sound. */
    static void banner(ServerPlayer p, String title, String text) throws Exception {
        linkNotices();
        toPlayer.invoke(null, p, banner.newInstance(title, text, false));
    }

    /** Reads what the players with her contact have written to her since last time. */
    static void poll(MinecraftServer s) throws Exception {
        PhoneState st = PhoneState.get(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            PhoneState.Player me = st.players.get(p.getUUID().toString());
            if (me == null || !me.revealed || me.chat.isEmpty()) continue;
            Object tp = page.invoke(repo(s), p.getUUID().toString(), me.chat, 0, false, Map.of(), Set.of());
            boolean changed = false;
            for (Object m : (List<?>) pageMessages.invoke(tp)) {
                int seq = (Integer) msgSeq.invoke(m);
                String sender = (String) msgSender.invoke(m);
                if (seq <= me.seen) continue;
                me.seen = seq;
                changed = true;
                if (sender.startsWith("p:")) continue;                                       // her own
                me.received++;
                lastPlayerText = (String) msgText.invoke(m);
                PhoneReplies.onPlayerText(p, lastPlayerText);
            }
            if (changed) st.save();
        }
    }

    /** Her first-contact lines for now (the short ones of the line bank's first section); the full bank comes with her writing. */
    static final List<String> FIRST = List.of("hi", "saw you", "hello {name}", "found your number", ":)");

    // ------------------------------------------------------------------ her other uses of the player's chats

    private static Method sendPrivate, sumId, sumPeer, sumName, sumOperator, msgCreated;

    private static void linkChats() throws Exception {
        if (sumId != null) return;
        Class<?> repo = Class.forName("com.nathan.mobilenetworks.messages.MessageRepository");
        sendPrivate = find(repo, "sendPrivate", 3);
        Class<?> sum = Class.forName("com.nathan.mobilenetworks.messages.MessageModel$Summary");
        sumId = sum.getMethod("id");
        sumPeer = sum.getMethod("peer");
        sumName = sum.getMethod("name");
        sumOperator = sum.getMethod("operator");
        msgCreated = Class.forName("com.nathan.mobilenetworks.messages.MessageModel$Message").getMethod("created");
    }

    /** A candidate quote: a message from one of the player's own chats with another player. */
    record Quote(String chat, String friend, boolean mine, String text, long at, String key) {}

    /** What the player's own chats (with other players only: never operator, bank or app chats, never hers) hold from the last days, as candidates. */
    static java.util.List<Quote> quotes(ServerPlayer p, PhoneState.Player me) throws Exception {
        linkChats();
        MinecraftServer s = p.level().getServer();
        String uid = p.getUUID().toString();
        Map<String, String> names = new java.util.HashMap<>();
        for (ServerPlayer o : s.getPlayerList().getPlayers()) names.put(o.getUUID().toString(), o.getGameProfile().name());
        java.util.List<Quote> out = new java.util.ArrayList<>();
        long cutoff = Math.max(System.currentTimeMillis() - net.lal.backrooms.momo.config.MomoConfig.get().phone.readChatsDays * 86400000L, me.revealedAt);
        for (Object sm : (List<?>) list.invoke(repo(s), uid, names, Set.copyOf(names.keySet()), 0)) {
            if ((Boolean) sumOperator.invoke(sm)) continue;                                  // operator, bank and app chats are never quoted
            String id = (String) sumId.invoke(sm);
            String peer = String.valueOf(sumPeer.invoke(sm));
            if (id.equals(me.chat) || peer.equals(uid) || peer.equals("null") || peer.isEmpty()) continue;
            String friend = String.valueOf(sumName.invoke(sm));
            if (friend.length() >= 30 || friend.isBlank()) continue;                         // an id, not a name
            Object tp = page.invoke(repo(s), uid, id, 0, false, names, Set.copyOf(names.keySet()));
            for (Object m : (List<?>) pageMessages.invoke(tp)) {
                long at = (Long) msgCreated.invoke(m);
                String txt = (String) msgText.invoke(m);
                String sender = (String) msgSender.invoke(m);
                if (at < cutoff || txt == null) continue;
                String c = ReplyLogic.clean(txt);
                if (c.split(" ").length < 3 || c.matches(".*\\d{4,}.*") || txt.contains("http") || txt.contains("www.")) continue;
                String[] w = c.split(" ");
                if (w.length > 12) c = String.join(" ", java.util.Arrays.copyOf(w, 12)) + "...";
                boolean mine = sender.equals(uid) || sender.endsWith(uid);
                out.add(new Quote(id, friend, mine, c, at, id + "#" + msgSeq.invoke(m)));
            }
        }
        return out;
    }

    private static String ago(long at) {
        long mins = Math.max(0, (System.currentTimeMillis() - at) / 60000);
        if (mins < 2) return "just now";
        if (mins < 60) return mins + " minutes ago";
        if (mins < 120) return "an hour ago";
        if (mins < 1440) return mins / 60 + " hours ago";
        return mins < 2880 ? "yesterday" : mins / 1440 + " days ago";
    }

    /** One of her lines quoting something from the player's own chats, or null (no candidate, or nothing she has not already used). */
    static String quote(ServerPlayer p, PhoneState.Player me) throws Exception {
        java.util.List<Quote> all = new java.util.ArrayList<>();
        for (Quote q : quotes(p, me)) if (!me.quoted.contains(q.key())) all.add(q);
        if (all.isEmpty()) return null;
        Quote q = all.get(new java.util.Random().nextInt(all.size()));
        Map<String, String> slots = new java.util.HashMap<>(Map.of("name", p.getGameProfile().name().toLowerCase(), "friend", q.friend().toLowerCase(), "ago", ago(q.at())));
        slots.put(q.mine() ? "you_said" : "they_said", q.text());
        LineBank.Line l = LineBank.get().pick("your_other_chats", LineBank.Mix.DEFAULT, new java.util.Random(), me.used, x -> false, PhoneSupport::switchOn, slots.keySet());
        if (l == null) return null;
        me.quoted.add(q.key());
        return LineBank.fill(l.text(), slots);
    }

    /** What she writes as a friend while a Still Life with that friend's face stands near the player. */
    static final String[] BESIDE = {"im like two rooms over", "wait i think i see you", "thats me standing there. come say hi", "why are you walking the other way", "im right here. im just not talking",
            "come over here i dont want to shout", "ill wait here for you", "yeah thats me", "i can see you from here", "stay there ill come to you"};

    /** She texts the player as one of their friends, in their chat with that friend, with one of her written lines. Returns the friend's name, or null. */
    static String impersonate(ServerPlayer p, PhoneState.Player me) throws Exception {
        linkChats();
        MinecraftServer s = p.level().getServer();
        String uid = p.getUUID().toString();
        Map<String, String> names = new java.util.HashMap<>();
        for (ServerPlayer o : s.getPlayerList().getPlayers()) names.put(o.getUUID().toString(), o.getGameProfile().name());
        java.util.List<Object[]> friends = new java.util.ArrayList<>();
        for (Object sm : (List<?>) list.invoke(repo(s), uid, names, Set.copyOf(names.keySet()), 0)) {
            if ((Boolean) sumOperator.invoke(sm)) continue;
            String peer = String.valueOf(sumPeer.invoke(sm));
            if (peer.equals(uid) || peer.equals("null") || peer.isEmpty() || peer.equals(me.chat)) continue;
            friends.add(new Object[]{peer, sumName.invoke(sm)});
        }
        if (friends.isEmpty()) return null;
        Object[] f = friends.get(new java.util.Random().nextInt(friends.size()));
        // one of them is standing near the player, or something that looks like them is
        java.util.UUID near = net.lal.backrooms.stilllife.StillLifeDirector.friendNear(p, 40);
        boolean beside = false;
        if (near != null) for (Object[] q : friends) if (q[0].equals(near.toString())) { f = q; beside = true; }
        String line = beside ? BESIDE[new java.util.Random().nextInt(BESIDE.length)] : PhoneSlots.line(p, me, "pretending_to_be_your_friend", PhoneSlots.mix(), false, false);
        if (line == null) return null;
        sendPrivate.invoke(repo(s), (String) f[0], uid, line);
        Object svc = service.invoke(null, s);
        @SuppressWarnings("unchecked") Set<UUID> d = (Set<UUID>) dirty.get(svc);
        d.add(p.getUUID());
        return (String) f[1];
    }
}
