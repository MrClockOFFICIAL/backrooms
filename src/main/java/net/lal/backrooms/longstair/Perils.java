package net.lal.backrooms.longstair;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.phys.Vec3;

/** What the staircase does to people: cold and heat, gusts (always warned of), lightning, the lightness you feel in the mist, and falling. */
public final class Perils {
    public static final net.lal.backrooms.LevelLinks.Link FELL = net.lal.backrooms.LevelLinks.way("stairs_fall", "level_64bit", "level0", "Falling a long way: you wake up", "always", false);

    private Perils() {}

    private static final Identifier FLOAT = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "stair_mist");
    /** Ticks of falling after which it takes you: the void in the middle to Level 0, the white outside to your death. */
    public static final int FALL = 300;

    private static final class One { int air, still; boolean fallen; int strike; Vec3 at; Num was; }

    private static final Map<UUID, One> WHO = new HashMap<>();
    /** Test hooks: people the middle has taken; and lightning, which strikes at the next chance. */
    public static int taken, strikes;
    public static boolean strikeNow;

    static void init() { ServerTickEvents.END_SERVER_TICK.register(Perils::tick); }

    static void clear() { WHO.clear(); }

    private static void tick(MinecraftServer s) {
        ServerLevel L = LongStair.level(s);
        for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) {
            if (L == null || p.level() != L) { if (WHO.remove(p.getUUID()) != null) light(p, 0); continue; }
            One o = WHO.computeIfAbsent(p.getUUID(), k -> new One());
            boolean free = p.isCreative() || p.isSpectator() || !p.isAlive();
            Num n = Columns.number(p);
            if (n == null) continue;
            boolean room = room(p);
            long now = L.getGameTime();
            double mist = room ? 0 : Mist.at(n, now) * StairConfig.get().mist;
            if (now % 10 == 0) light(p, free ? 0 : mist);
            if (free) { o.air = 0; continue; }
            if (now % 20 == 0) heat(L, p, Climate.degrees(n, room, now));
            if (!room) { wind(p, n, now); lightning(L, p, o, n); }
            fall(L, p, o);
        }
    }

    static boolean room(ServerPlayer p) { return p.getX() < LongStair.ROOM_END && p.getY() > -3 && p.getY() < LongStair.ROOM_H; }

    /** How thick the mist is where somebody is, 0 to 1, if they're on the staircase: thirst, hunger and stamina go by it. */
    public static double mist(ServerPlayer p) {
        if (!LongStair.in(p.level()) || room(p)) return 0;
        Num n = Columns.number(p);
        return n == null ? 0 : Mist.at(n, p.level().getGameTime()) * StairConfig.get().mist;
    }

    /** What being there does to your mind, a second: little in the Starting Room, more the further out, and a great deal behind the doors. */
    public static float sanity(ServerPlayer p) {
        int k = Doors.place(p.getX(), p.getZ());
        if (k >= 0) return k == Doors.GLITCH ? -.9f : k == Doors.CHAMBER ? -.45f : k == Doors.OWN ? -.1f : -.3f;
        Num n = Columns.number(p);
        return n == null || room(p) ? -.05f : -.05f - .12f * (float) n.depth();
    }

    /** What thirst is multiplied by there. */
    public static float thirst(ServerPlayer p) {
        if (!LongStair.in(p.level())) return 1;
        Num n = Columns.number(p);
        double t = n == null ? 15 : Climate.degrees(n, room(p), p.level().getGameTime());
        return (float) ((1 + 2 * Math.clamp((t - 35) / 150, 0, 1)) * (1 - .85 * mist(p)));
    }

    // ------------------------------------------------------------------ mist

    private static void light(ServerPlayer p, double m) {
        set(p.getAttribute(Attributes.GRAVITY), -.38 * m);
        set(p.getAttribute(Attributes.JUMP_STRENGTH), .08 * m);
    }

    private static void set(AttributeInstance a, double v) {
        if (a == null) return;
        AttributeModifier was = a.getModifier(FLOAT);
        v = Math.round(v * 50) / 50.;
        if (was == null ? v == 0 : was.amount() == v) return;
        a.removeModifier(FLOAT);
        if (v != 0) a.addTransientModifier(new AttributeModifier(FLOAT, v, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    // ------------------------------------------------------------------ cold and heat

    /** Once a second. The cold frosts you over as powder snow does (leather keeps it off) and only hurts far up; the heat makes you slow and thirsty, and past 400 degrees now and then burns. */
    private static void heat(ServerLevel L, ServerPlayer p, double t) {
        t = 15 + (t - 15) * StairConfig.get().temperature;
        if (t < -4 && p.canFreeze()) {
            int full = p.getTicksRequiredToFreeze(), most = t < -45 ? full + 20 : (int) (full * Math.clamp((-4 - t) / 40, .15, .95));
            if (p.getTicksFrozen() < most) p.setTicksFrozen(Math.min(most, p.getTicksFrozen() + 40 + (int) Math.min(30, -t / 3)));
            else p.setTicksFrozen(most + 40);                                            // (it thaws two a tick)
        }
        if (t > 120) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, false, false));
        if (t > 400 && L.getGameTime() % 100 == 0 && p.getHealth() > 4) p.hurtServer(L, L.damageSources().hotFloor(), 1);        // (never the last of it)
    }

    // ------------------------------------------------------------------ wind and lightning

    private static void wind(ServerPlayer p, Num n, long now) {
        int g = Climate.gust(n, now);
        if (g < Climate.WARN || p.isShiftKeyDown() || inLift(p)) return;
        double a = Climate.way(n, now - g), f = Climate.force(n) * StairConfig.get().gusts;
        p.push(Math.cos(a) * f, 0, Math.sin(a) * f);
        p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }

    public static boolean inLift(ServerPlayer p) { return !p.level().getBlockState(BlockPos.containing(p.getX(), p.getY() + 3.2, p.getZ())).isAir(); }

    /** In an electrical storm: sparks where it's going to strike for a second and a half, then it does. */
    private static void lightning(ServerLevel L, ServerPlayer p, One o, Num n) {
        if (o.strike > 0) {
            if (o.was == null || Math.abs((double) o.was.minus(n)) > 400 || Math.abs(o.at.y - p.getY()) > 200) { o.strike = 0; return; }   // (they've been moved)
            L.sendParticles(ParticleTypes.ELECTRIC_SPARK, o.at.x, o.at.y + .3, o.at.z, 6, .5, .3, .5, .1);
            if (--o.strike > 0) return;
            strikes++;
            for (int i = 0; i < 90; i++) L.sendParticles(ParticleTypes.ELECTRIC_SPARK, o.at.x + Math.sin(i * .9) * .4, o.at.y + i * .3, o.at.z + Math.cos(i * 1.3) * .4, 1, .05, .05, .05, 0);
            L.sendParticles(ParticleTypes.END_ROD, o.at.x, o.at.y + .4, o.at.z, 30, .3, .3, .3, .25);
            L.playSound(null, o.at.x, o.at.y, o.at.z, StairSounds.CRACK, SoundSource.WEATHER, 4, 1);
            L.playSound(null, o.at.x, o.at.y, o.at.z, StairSounds.THUNDER, SoundSource.WEATHER, 8, .95f);
            for (LivingEntity e : L.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(o.at, 4, 4, 4))) if (!(e instanceof ServerPlayer q && q.isCreative())) e.hurtServer(L, L.damageSources().lightningBolt(), 4);
            return;
        }
        if (!strikeNow && (!StairConfig.get().lightning || Climate.weather(n) != Climate.Weather.ELECTRIC || p.getRandom().nextInt(180) != 0)) return;
        strikeNow = false;
        Columns.Column c = Columns.of(p);
        if (c == null) return;
        int k = LongStair.under(p.getY()) + p.getRandom().nextInt(17) - 8;
        o.at = LongStair.middle(k).add(c.x(), 0, c.z());
        o.was = n;
        o.strike = 30;
        L.playSound(null, o.at.x, o.at.y, o.at.z, StairSounds.CHARGE, SoundSource.WEATHER, 1.4f, 1);
    }

    // ------------------------------------------------------------------ falling

    private static void fall(ServerLevel L, ServerPlayer p, One o) {
        Columns.Column c = Columns.of(p);
        if (p.onGround() || c == null || p.isPassenger() || p.isInWater() || p.onClimbable() || p.isFallFlying() || (o.still = p.getKnownMovement().y > -.4 ? o.still + 1 : 0) > 12) {
            if (o.fallen) ServerPlayNetworking.send(p, new StairNet.Ride(5, Num.ZERO, Num.ZERO, 0, 0));
            o.air = 0;
            o.fallen = false;
            return;
        }
        o.air++;
        if (o.air == FALL - 120) { o.fallen = true; ServerPlayNetworking.send(p, new StairNet.Ride(4, Num.ZERO, Num.ZERO, L.getGameTime(), 120)); }
        if (o.air < FALL) return;
        o.air = 0;
        o.fallen = false;
        if (Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < LongStair.RO + 1) become(p);
        else p.hurtServer(L, L.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
    }

    /** The void in the middle: you wake up in Level 0, and something of you hasn't. */
    private static void become(ServerPlayer p) {
        int own = StairConfig.get().ownWorld;
        if (ownNext || own > 0 && p.getRandom().nextInt(own) == 0) {
            ownNext = false;
            Num n = Columns.number(p);
            p.resetFallDistance();
            p.setDeltaMovement(Vec3.ZERO);
            light(p, 0);
            leapt(p);
            Doors.enter((ServerLevel) p.level(), p, Doors.OWN, n == null ? Num.ZERO : n);
            ServerPlayNetworking.send(p, new StairNet.Ride(5, Num.ZERO, Num.ZERO, 0, 0));
            taken++;
            return;
        }
        leapt(p);
        wake(p);
        taken++;
    }

    /** Test hook: the next one falls into a place made from their own world. */
    public static boolean ownNext;

    /** Off into the middle after twenty-one turns: it counts once they've woken up. */
    private static void leapt(ServerPlayer p) {
        var t = net.lal.backrooms.achieve.Tally.of(p);
        if ((t.get("visit.stairs_hi") - t.get("visit.stairs_lo")) / LongStair.TURN >= 21) t.set("visit.leapt", 1);
    }

    /** In Level 0, with something of them gone. */
    static void wake(ServerPlayer p) {
        ServerLevel to = Level0Dimension.level(p.level().getServer());
        if (to == null) return;
        BlockPos at = Level0Dimension.randomSpot(to, p.getRandom(), 25);
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        light(p, 0);
        net.lal.backrooms.LevelLinks.by(p, FELL);
        BackroomsDims.send(p, to, at.getX() + .5, at.getY(), at.getZ() + .5, p.getRandom().nextFloat() * 360);
        p.resetFallDistance();
        if (net.lal.backrooms.achieve.Tally.of(p).has("visit.leapt")) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.STAIRCASE, p, "leapt");
        Sanity.set(p, Math.min(Sanity.get(p), Math.max(12, Sanity.get(p) - 45)));
        ItemStack page = page(p);
        if (!p.getInventory().add(page)) p.drop(page, false, null);
        ServerPlayNetworking.send(p, new StairNet.Ride(5, Num.ZERO, Num.ZERO, 0, 0));
    }

    private static final String[] PAGES = {
            "I'm writing this down before it goes. My name is %s.\n\nThere is a hall with a wooden floor, and forty-one coats on the hooks. I know every coat. I have never been there.",
            "The rooms are the right size now. I counted the windows from the inside: nine. There were eight when I was a child.\n\nSomebody lives there. They sign things %s.",
            "If you find this, I'm %s, and I left the light on in the room at the end.\n\nIt has a green door. I painted it. I don't remember a brush.",
            "A yard, with a wall round it, and snow that doesn't get any deeper. I stood there for all of one winter.\n\nI've never seen that place. It's my writing.\n\n%s"};

    /** A folded page in your own voice, about a place you've never been. */
    static ItemStack page(ServerPlayer p) {
        String name = p.getGameProfile().name();
        ItemStack s = new ItemStack(Items.WRITTEN_BOOK);
        s.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Folded page"), name, 0,
                List.of(Filterable.passThrough(Component.literal(PAGES[p.getRandom().nextInt(PAGES.length)].formatted(name)))), true));
        s.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace("paper"));
        s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        return s;
    }
}
