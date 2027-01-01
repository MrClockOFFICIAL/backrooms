package net.lal.backrooms.fun;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Somebody else down here: tired, behind a barricade, glad of the company and not going to say so. Talks, swaps things, points once towards a door that is one. Stays put; runs if a Hunter gets a look in. */
public class PartypooperEntity extends PathfinderMob {
    /** Who has been pointed the way this time, and what they've been told. */
    private final Set<UUID> told = new HashSet<>();
    private int said, quiet, running;
    public boolean gaveMask;

    public PartypooperEntity(EntityType<? extends PartypooperEntity> t, Level l) { super(t, l); setPersistenceRequired(); }

    public static AttributeSupplier.Builder createAttributes() { return createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, .3); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canUsePortal(boolean passengers) { return false; }
    public boolean running() { return running > 0; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel L)) return;
        if (quiet > 0) quiet--;
        if (tickCount % 10 == 0) {
            PartygoerEntity h = null;
            for (PartygoerEntity g : L.getEntitiesOfClass(PartygoerEntity.class, new AABB(blockPosition()).inflate(16), g -> g.kind() == PartygoerEntity.HUNTER)) if (g.hasLineOfSight(this) && (h == null || g.distanceTo(this) < h.distanceTo(this))) h = g;
            if (h != null) {
                if (running == 0) say(null, "Go. Go, go, go!");
                running = 160;
                Vec3 d = position().subtract(h.position());
                for (int t = 0; t < 12; t++) {
                    BlockPos b = FunDirector.spot(L, blockPosition(), 12, 30, random);
                    if (b != null && (t > 8 || Vec3.atCenterOf(b).subtract(position()).dot(d) > 0) && getNavigation().moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 1.15)) break;
                }
            }
        }
        if (running > 0 && --running == 0) {                                                       // got away; not coming back here
            if (L.getNearestPlayer(this, 20) != null) running = 40; else discard();
        }
    }

    private void say(ServerPlayer to, String line) {
        level().playSound(null, blockPosition(), FunSounds.POOPER, getSoundSource(), .8f, .95f + random.nextFloat() * .1f);
        if (to != null) to.sendOverlayMessage(Component.literal(line));
        else for (Player p : level().players()) if (p instanceof ServerPlayer s && p.distanceTo(this) < 16) s.sendOverlayMessage(Component.literal(line));
    }

    @Override
    public boolean hurtServer(ServerLevel L, DamageSource s, float n) {
        if (s.getEntity() instanceof ServerPlayer p && quiet == 0) { quiet = 30; say(p, "Oi. I've got enough of that out there."); }
        return super.hurtServer(L, s, n);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer p) || !(level() instanceof ServerLevel L)) return InteractionResult.SUCCESS;
        if (quiet > 0) return InteractionResult.SUCCESS;
        quiet = 24;
        getLookControl().setLookAt(p);
        if (swap(L, p, p.getMainHandItem())) return InteractionResult.SUCCESS;
        if (told.add(p.getUUID())) {
            String way = way(L, blockPosition());
            say(p, way == null ? "No idea where the door is from here. Sorry." : "There's a real door " + way + ". Plain. Quiet. Nothing cheerful near it.");
            swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            return InteractionResult.SUCCESS;
        }
        say(p, LINES.get(Math.floorMod(FunPlan.mix(getUUID().getLeastSignificantBits(), said / LINES.size()) + said * 17L, LINES.size())));
        said++;
        return InteractionResult.SUCCESS;
    }

    /** One thing for another. False if they've no use for it. */
    private boolean swap(ServerLevel L, ServerPlayer p, ItemStack s) {
        ItemStack out;
        String line;
        int n = 1;
        if (s.is(FunItems.INVITATION)) {
            if (gaveMask) { out = new ItemStack(SanityItems.ALMOND_WATER, 3); line = "Another one with a name on. I'll burn it. Here."; }
            else { gaveMask = true; out = new ItemStack(FunItems.MASK); line = "Give me that. You won't want it. Take the spare mask; it's good for ten minutes of smoke."; }
        } else if (s.is(FunItems.PRESENT)) { out = new ItemStack(SanityItems.ALMOND_WATER, 2); line = "Don't open it. I'll see to it. Drink something that isn't pink."; }
        else if (s.is(FunItems.TICKET)) { out = new ItemStack(Lights.BATTERY, 2); line = "Ticket. Good. Batteries do?"; }
        else if (s.is(FunItems.KAZOO)) { out = new ItemStack(FunItems.MAP); line = "I'll take that before you blow it. Here, I drew this. Mostly right."; }
        else if (FUELLED.contains(s.getItem()) && s.getCount() >= 2) { n = 2; out = new ItemStack(SanityItems.CRACKERS); line = "You weren't going to eat that. Tell me you weren't. Crackers."; }
        else return false;
        s.shrink(n);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.TRADED, p, "partypooper");
        FunThings.give(p, out);
        say(p, line);
        return true;
    }

    private static final List<Item> FUELLED = List.of(FunItems.RAVE_FUEL, FunItems.PUNCH, FunItems.CAKE, FunItems.CUPCAKE, FunItems.SWEETS, FunItems.COOKIE, FunItems.CRISPS, FunItems.PIZZA, FunItems.STAINED);
    private static final String[] EIGHTHS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

    /** The way to the nearest real exit, to the nearest eighth of a turn. */
    public static String way(ServerLevel L, BlockPos from) {
        List<BlockPos> at = Fun.locate(L, "exit", from);
        if (at.isEmpty()) return null;
        double d = Math.toDegrees(Math.atan2(-(at.get(0).getX() - from.getX()), at.get(0).getZ() - from.getZ()));
        return EIGHTHS[Math.floorMod(Math.round((float) d / 45), 8)] + " of here";
    }

    /** What's left of a camp nobody is in any more. */
    static void leaveMask(ServerLevel L, BlockPos at) {
        ItemEntity e = new ItemEntity(L, at.getX() + .5, at.getY() + .2, at.getZ() + .5, new ItemStack(FunItems.MASK));
        e.setUnlimitedLifetime();
        e.setDeltaMovement(0, 0, 0);
        L.addFreshEntity(e);
    }

    /** [DEFAULT] Mine, on the brief's subjects; not yet read by the author. */
    public static final List<String> LINES = List.of(
            "Keep your voice down.", "Sit. Not on that. That's holding the door.", "They smile because they can't do anything else with it.", "If one waves, wave back and walk the other way.",
            "Never follow one into a room. Never. I don't care how friendly.", "The ones that hold still are worse than the ones that run.", "Look at it. Keep looking at it. It gets bored before you do. Usually.",
            "Break line of sight, count to ten, don't run. They hear running.", "Corners. They like corners.", "They can't come through a real door. I've watched them try to look at one.",
            "Somebody told me they used to be guests. I stopped talking to that somebody.", "Smoke hangs. So don't be tall.", "Get under it. On your knees if you have to. Nobody's watching. Well.",
            "If your feet start going somewhere, sit down.", "I lost an hour in the smoke once. I was wearing a hat when I came out.", "The mask's only good for so long. You'll taste it when it goes.",
            "Don't eat the cake.", "I mean it about the cake.", "It isn't jam.", "Anything that colour isn't food.", "You'll feel wonderful for a minute. Then you'll feel what it cost.",
            "The more you have, the less it does, and the further off they smell it.", "I had a cupcake my first week. I still think about it. That's how you know.", "Pink drink, bad drink. Easy to remember.",
            "Real doors are boring. Look for boring.", "If there's a balloon near it, it's not a way out.", "If the sign's cheerful, it's lying.", "A real one's in a dull corner with the lights off. Like me.",
            "I found one, you know. Stood in front of it an hour. Somebody still in here owes me a torch.", "Bottom of the ball pits, some of them go somewhere. Take a big breath.", "Something's in the ball pits. It's never bothered me. It's never not been there, either.",
            "Dev went in to get his shoe back. That was the last I saw of either.", "There were four of us. We drew straws for who'd do the map.", "Priya could tell them apart by the way they walked. She'd have liked you.",
            "Sam stopped being scared. That was the first sign.", "He signed the card. I saw the card. It had his handwriting on it.", "I don't do birthdays any more.", "What's the date? No. Don't tell me.",
            "Have you got anyone waiting? Good. Think about them, not the music.", "The song's got no words. If you start hearing words, leave.", "When all the lights come on at once, get behind something and stay there.",
            "The walls say your name sometimes. They ask around.", "If you find a present with your name on it, you don't have to open it.", "The kitchen's further in. I went once. I'm not hungry now.",
            "I sleep in shifts. Both of them are mine.", "I'm not coming with you. Nothing personal. I know this wall.", "You're all right. Now go away before they notice you're here.");
}
