package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.facility.CellEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What the lab writes about a creature kept in a containment cell: a report for each kind, what it does and what it's afraid of. Give a research computer
 * within {@link #RANGE} blocks of a sealed cell a sheet of paper, and stay by it. They're numbered far past the other papers and don't count among them,
 * so nobody has to catch everything to have read everything.
 */
public final class CellReports {
    private CellReports() {}

    public static final int FIRST = 200000, RANGE = 32;

    private static final Map<String, RddDocs.Doc> ALL = new LinkedHashMap<>();
    private static final List<String> KINDS;

    /** (Only ever added to at the end: the number's in the paper.) */
    static {
        add("bacteria", "Subject A: the Tall Black One", "It listens. We ran a tap in the next room for an hour and it stood facing the tap for an hour.\n\nIt doesn't see well. It fits through a gap two blocks high by folding up. It has never once turned up anywhere. It walks.",
                "It isn't afraid of us. It gives up on us, which is different. Stand still, say nothing, and it goes on looking in the wrong place.\n\nWhen it leaves, don't move yet. It has left like that before.");
        add("momoling", "Subject B: Small", "Harmless. Squeaks. Goes under things.\n\nTechnician Oyelaran took a button off it, to see. It bit him. It then followed him round the cell for eleven minutes, biting.", "Afraid of: being picked up, and the hoover.\n\nNote: something taps on the outside of the wall at night, low down. We gave the button back.");
        add("slime_blob", "Subject C: the Beating One", "It beats, about once a second. It doesn't move, eat, or mind.\n\nNothing we did hurt it. Then somebody punched it.", "See Subject D.");
        add("slime_walker", "Subject D: What Was In It", "Four blocks tall, three legs, no face. Slow. It doesn't stop being slow and it doesn't stop.\n\nUnder a low ceiling it crouches and comes in anyway.", "Not afraid of anything. It can lose interest: out of its sight for two minutes, or a good forty blocks off, and it lies down where it is and becomes Subject C.\n\nKilling it takes longer and gets you the same thing.");
        add("animation", "Subject E: Points", "It stood and looked at me. It has nothing to look with. It came nearer and looked again.\n\nHale says there were three looks before it ran at the glass. He was counting. I wasn't.", "Mornings. We turned the lights up slowly, the way a morning does, and it went and stood in the corner with its back to us.\n\nDon't hit it. It takes that as the third look.");
        add("robo_man", "Subject F: the Guard", "It raises an arm, says its piece, once, and waits to see if you'll go. If you go, that's that.\n\nIt has chosen a spot in the cell and is guarding it.", "Afraid of nothing. It's the only thing we've had in here that gives fair warning, and I've started saying good morning to it.");
        add("deathmoth", "Subject G: the Moth", "Goes round the lamp. Goes round the lamp. If you're under the lamp, it comes for you, and you'll cough for a day.\n\nThe eyes on the wings aren't eyes.", "Daylight. And it can't leave a bright light alone, which isn't fear, but you can use it: put the light where you aren't.");
        add("animated_king", "Subject H: His Majesty", "He says he's delighted. He says the room's charming. He has asked each of us, by name, whether we'd care to learn a little game.\n\nWe hadn't told him our names.", "Afraid of: we asked him. He laughed for a while.\n\nNobody is to play the game.");
        add("ouroboros_worker", "Subject I: Maintenance", "It took a block out of the wall, looked at it, and put it back. It tried, anyway. It can't get these out. It has been trying since Tuesday.\n\nIt doesn't know we're here.", "Afraid of nothing, and not dangerous unless you're standing where it's about to be.\n\nI think we should let it go. It has work to do.");
        add("smiler", "Subject J: Teeth", "Lights off: eyes and a smile, at the far end. I looked down to write that. When I looked up it was nearer.\n\nIt's only near when you aren't looking.", "LIGHT. Any light. It can't leave in here, so it puts its face to the wall and shakes.\n\nThe torch stays on the hook by the door. The torch does not go home with anybody.");
        add("clock_man", "Subject K: Gentleman, Round", "Polite. Asked the time. We told him. He was very relieved.\n\nHe's got somewhere to be, and he's told us where, and when, and he's late.", "He won't say. He looks at the clock. When it got to twelve he counted under his breath, and when it stopped at twelve he sat down.\n\nThis isn't a creature. Somebody open the door.");
        add("still_life", "Subject L: Copy", "It stands the way a person stands, if you'd had it described to you.\n\nThere are four sorts and you can't tell by looking. The one we've got copied my cough.", "A shut door. That's all. It always knows where you are, and it won't open a door.\n\nIt isn't afraid. We are. Count the staff before you go home.");
        add("lodger", "Subject M: Upstairs", "We put a tiled ceiling in for it, which was a kindness, and it was a mistake.\n\nIt waits right over you. You get dust first, then a creak.", "A bright light, and being hit. It goes back up quickly for either.\n\nIt won't move while you look at it. It also won't leave. Check the ducts: it can't undo a screw.");
        add("partygoer", "Subject N: Guest", "It waved.\n\nIt has put a paper hat on the camera.", "Afraid of nobody coming.\n\nIt doesn't hurt its own. Kitchen says it's something in the red icing. Nobody's volunteered to find out what else is in it.");
        add("wallflower", "Subject O: Wall", "Cell empty. Logged as an escape, 09:10.\n\n09:40. There are 188 blocks in that cell. I've counted them twice. There should be 187.", "It minds being stared at. That isn't the same as being afraid of it. Don't stare.\n\nIf it has just missed you, you've got a minute or two before it's a wall again.");
        KINDS = List.copyOf(ALL.keySet());
    }

    private static void add(String kind, String title, String... pages) { ALL.put(kind, new RddDocs.Doc(0, title, List.of(pages))); }

    static boolean has(int doc) { return doc >= FIRST && doc < FIRST + KINDS.size(); }
    static RddDocs.Doc get(int doc) { return ALL.get(KINDS.get(doc - FIRST)); }
    public static List<String> kinds() { return KINDS; }

    /** The report on a creature's kind, or -1. */
    public static int of(LivingEntity e) { return kind(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()); }
    public static int kind(String k) { int i = KINDS.indexOf(k); return i < 0 ? -1 : FIRST + i; }

    /** Paper given to a research computer. */
    public static boolean ask(ServerPlayer p, BlockPos at, ItemStack st) {
        if (!st.is(Items.PAPER)) return false;
        List<LivingEntity> l = new ArrayList<>(CellEntity.near((ServerLevel) p.level(), at, RANGE));
        if (l.isEmpty()) { p.sendOverlayMessage(Component.translatable("cell.backrooms.nothing")); return true; }
        l.sort(Comparator.comparingInt(e -> of(e) < 0 ? 2 : Papers.hasRead(p, of(e)) ? 1 : 0));                         // a kind they've not read about first
        LivingEntity e = l.getFirst();
        if (of(e) < 0) { p.sendOverlayMessage(Component.translatable("cell.backrooms.person", e.getType().getDescription())); return true; }
        st.consume(1, p);
        RddResearch.study(p, at, of(e));
        return true;
    }

    /** It's done: whether that kind's still being kept, and if so the paper. */
    static void done(ServerPlayer p, BlockPos at, int doc) {
        if (CellEntity.near((ServerLevel) p.level(), at, RANGE).stream().noneMatch(e -> of(e) == doc)) { p.sendOverlayMessage(Component.translatable("cell.backrooms.gone")); return; }
        p.getInventory().placeItemBackInInventory(Rdd.document(doc), net.minecraft.util.Prediction.SERVER_ONLY);
        p.sendOverlayMessage(Component.translatable("cell.backrooms.report", Component.literal(get(doc).title())));
    }
}
