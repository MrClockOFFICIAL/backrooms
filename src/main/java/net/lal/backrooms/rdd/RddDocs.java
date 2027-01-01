package net.lal.backrooms.rdd;

import java.util.List;

/** What the research papers, logs and terminals say. Index into ALL; the first three are the schematics. */
public final class RddDocs {
    private RddDocs() {}

    public record Doc(int tier, String title, List<String> pages) {}

    public static final List<Doc> ALL = withLore(List.of(
            // 0-2: the schematics (analysed in a research computer to unlock a tier)
            new Doc(1, "Schematic: Rudimentary Displacement Assembly", List.of(
                    "PROJECT THRESHOLD - BUILD SHEET R-1\n\nRing: nine across, nine high, one thick. Twenty-seven slabs of whatever holds. A copper-wound MAGNET on each diagonal. The CORE goes at the top.",
                    "GENERATOR, COOLANT PUMP, LIGHT and TERMINAL. Hose and cable between them; it doesn't matter which way round, as long as it all joins up.\n\nFuel in one, water in the other. It drinks as much as it burns.",
                    "Field notes: it will not hold itself. Four needles and four people watching them is best. We have never had four people.\n\nWhen the light goes red, leave.")),
            new Doc(2, "Schematic: Intermediate Displacement Assembly", List.of(
                    "PROJECT THRESHOLD - BUILD SHEET I-2\n\nSame ring, same nine across. Swap each piece for its laboratory counterpart. The machine runs at the tier of its weakest piece.",
                    "The needles sit wider in their bands and drift slower. It reaches two more places than the first one did.\n\nWe did not choose the places. We found the settings by leaving it on.",
                    "Do not pull the switch on an open ring. Shut it first. Everyone knows this now. There is a new wall.")),
            new Doc(3, "Schematic: Advanced Displacement Assembly", List.of(
                    "CLASSIFIED - BUILD SHEET A-3\n\nPrecision ring, precision magnets, a core that doesn't whine. It will go anywhere the person at the panel has already been. Nobody can explain how it knows.",
                    "Reality Fragments are kept in the containment units on this level. Each unit holds a few. Take what you need; the units are no longer monitored.",
                    "If it does burst: mend what burnt, start it with the hole still there, steady it, and seal it from the panel. Something will be out by then. Do that part first.")),
            // 3+: things lying about
            new Doc(1, "Lab Report 0-14: First Light", List.of(
                    "We ran the scrap coils at forty percent for the first time today. The opening filled with a colour none of us agreed on.\n\nMorrow says it was yellow. It was not yellow when I looked.",
                    "The core whined for the whole run and kept whining after we cut the power. It stopped when we left the room.")),
            new Doc(1, "Experiment Log: R-1 Runs 3-9", List.of(
                    "RUN 3 - sync failure at 22s. Coil C (north-east) out of phase.\nRUN 4 - power failure. Generator out of coal.\nRUN 5 - rift 14 seconds. Carpet smell.\nRUN 6 - core instability, abort.",
                    "RUN 7 - rift 90 seconds. Saw a hallway. Fluorescent hum audible on our side.\nRUN 8 - Hale burned his hand on the regulator.\nRUN 9 - rift opened. Nobody wanted to go first.")),
            new Doc(1, "Memo: On The Humming", List.of(
                    "To all staff. The humming you hear after a shift is the lights in this building. It is not following you home. Please stop filing reports about it.\n\n- Facilities")),
            new Doc(2, "Industrial Survey: Mill Site B", List.of(
                    "The mill's floor loads easily take the reinforced frame. Power was the problem: the old generators choked on anything but coal. The industrial units burn lava cleanly.",
                    "We tested the reinforced cable over sixty metres of run. No loss worth measuring. Rubber from kelp and slime; do not ask the quartermaster where the slime came from.")),
            new Doc(2, "Experiment Log: I-2 Calibration", List.of(
                    "Calibration attempt 11: we asked for the yellow rooms. We got the yellow rooms.\nAttempt 12: we asked for the yellow rooms. We got the yellow rooms, but further along.\nAttempt 13: the far side was already open when we switched on.")),
            new Doc(2, "Shift Note", List.of(
                    "If the regulator starts sparking during sync, stand back from the frame. It bites. It has not killed anyone yet, but it has put two of us on the floor.")),
            new Doc(3, "Containment Record: Fragments", List.of(
                    "Item: Reality Fragment.\nDescription: a sliver of somewhere else. Weighs slightly more when nobody is holding it.\nStorage: containment units only.",
                    "Fragments are needed for the quantum regulator, the stabilised core and the high-capacity generator. Seven to a machine. Count them twice.")),
            new Doc(3, "Director's Log, Final Entry", List.of(
                    "The advanced assembly works. Every run lands where we ask. That should have been the end of the project.\n\nIt was not. We keep finding the rift already open on the other side, waiting, with the lights on.")),
            new Doc(3, "Terminal: Facility Status", List.of(
                    "> STATUS\nPOWER ........ AUX\nCONTAINMENT .. NOMINAL\nPERSONNEL .... 0\nRIFTS OPEN ... 0\n\n> LAST ENTRY\n\"Leave the lights on for whoever comes next.\"")),
            // 12+: the survey crews' notes, found in The Collective (tier 0: not lab loot)
            new Doc(0, "Survey Note 1: Arrival", List.of(
                    "The rift dropped us in a concrete hall bigger than the hangar back home. No echo of the machine behind us. Hale paced the hall: four hundred and ten metres and still no far wall.",
                    "We are calling it the Collective, because that is what is painted over the first door we found. Nobody painted it. The paint is the same age as the concrete.")),
            new Doc(0, "Survey Note 2: The Codes", List.of(
                    "Every sector has a code stencilled near its doorways. A letter and a number. They repeat, but never next to each other.\n\nWe have started a map by code. It does not close. Sector C-7 borders itself.")),
            new Doc(0, "Survey Note 3: Construction", List.of(
                    "Board-marked concrete, poured in place. Tie holes, cold joints, honest work. Somebody built this properly.",
                    "Morrow found a section of wall still damp from the pour. There are no forms. There is no crew. We went back the next day and the corridor beyond it was longer.")),
            new Doc(0, "Survey Note 4: The Wards", List.of(
                    "A hospital corridor, yellow paint, sunlight through the windows. There is no sun here. The light is warm on your hand anyway.\n\nThe beds were made. Someone had folded the corners.")),
            new Doc(0, "Survey Note 5: Lights", List.of(
                    "The bulbs are wired back to nothing. We cut a wire to check. It stayed lit.\n\nSome of them fail as you walk under them and come back when you've gone. Do not walk the dark sections alone.")),
            new Doc(0, "Survey Note 6: The Plaza", List.of(
                    "Up the long stairs there is a plaza under a grey sky. Towers like drums on stalks. A round pit in the middle with steps down to a grate.\n\nWe lowered a lamp. The rope ran out. The lamp is still lit down there.")),
            new Doc(0, "Survey Note 7: Ways Out", List.of(
                    "The stairwells that go up and up end at a steel door. Through it: yellow wallpaper, carpet, the hum. Level 0.\n\nThat makes this underneath the yellow rooms. Or the yellow rooms are on top of this. Hale says it does not matter which.")),
            new Doc(0, "Survey Note 8: Last", List.of(
                    "We are leaving the camp set up. Cots, lamps, the maps. If you are reading this, you came in the way we did, by mistake.",
                    "Find a stairwell going up. Do not sleep in the tunnels. Do not take the staircase that turns back into itself.\n\nThe Collective is still building. We think it is building for someone.")),
            // 20: the build guide (its own book; never found lying about). A page "[img:name]" shows a blueprint picture.
            new Doc(-1, "RDD Build Guide", List.of(
                    "A REALITY DISPLACEMENT DEVICE makes a hole you can walk through. Tier 1 goes to Level 0. Better ones go further, and to places you've already been.\n\nIt has to be held open. Four needles, one computer, and you.",
                    "[img:rdd_tier1]",
                    "1. THE RING. 27 ring slabs, a magnet on each diagonal, the core at the top. Leave the middle empty.\n\n2. BOLT IT DOWN. A column of scaffolding eight high each side, one empty block away from the ring. A bolted foot before and behind each column, and before and behind the ring either side of the way in. It won't start without them.",
                    "3. THE REST. A generator, a coolant pump, a warning light and a computer. Join them all to the ring with cable, or let them touch. The generator and the pump are two blocks wide.\n\nA ramp helps. So does a coil tower each side, joined on: the FIELD needle drifts half as fast.",
                    "4. FILL IT. Fuel in the generator. Water in the pump. Click either one to see how long is left.\n\nThe computer tells you what's missing, and where.",
                    "5. RUN IT. Pick where to go and when it shuts. Press Start. Then bring POWER, FIELD, COOLING and ALIGNMENT into their green bands. They drift. Push them back.\n\nWhen all four are steady, press Open and hold them.",
                    "6. GO. Walk in. The hole at the other end stays as long as this one does.\n\nWith nobody at the computer, only trust the shorter timers. The ones marked \"stay with it\" need somebody holding the needles.",
                    "7. WHEN IT GOES WRONG. Needles outside their bands put STRAIN on the ring. At 100 the lights go red, and you have seven seconds.\n\nNever switch it off while it's open. Close it first.",
                    "8. AFTERWARDS. The hole stays, and things come out of it. Mend what burnt out (copper, iron or gold, by tier), start the machine again, steady it, and press Seal it.",
                    "[img:rdd_tier2]",
                    "BETTER PARTS. The computer keeps a research bar. Every trip fills it, every new level fills it more, and so do samples: use something you brought back on the computer. Each kind counts once.",
                    "[img:rdd_tier3]",
                    "The computer also burns cassettes and shows cameras: Tapes, on its screen. Put a tape in by using it on the computer. Sneak and click to take it out."))));

    /** The survey notes about the code on no wall: numbered far past the rest, so that papers can go on being added. The first two are the same everywhere; then one for each letter, and one for each figure. */
    public static final int CLUES = 100000;
    private static final List<Doc> CLUE = clues();

    private static List<Doc> clues() {
        List<Doc> out = new java.util.ArrayList<>(List.of(
                new Doc(0, "Survey Note 9: The Grid", List.of(
                        "I was wrong about the codes. They do close. Go east and the letter goes up one: A, B, C, as far as H, and then it's A again. Go south and the figure does the same, nought to seven.\n\nEach area is two hundred and fifty-six metres a side. So you always know where you are, if you can find a sign.",
                        "Morrow asked who numbers a building that way. Someone who expected to lose their place in it.")),
                new Doc(0, "Survey Note 10: Sixty-three", List.of(
                        "Eight letters, eight figures: sixty-four. We have sixty-three on the wall chart. Hale has checked it three times.\n\nOne isn't on any wall. The area is there. You walk through it. The concrete where the sign should be has never been painted.",
                        "It comes round every eight areas, like the others. Hale and I each took a line through one, to get half of it."))));
        for (int k = 0; k < 8; k++) {
            StringBuilder b = new StringBuilder();
            for (int n = 0; n < 8; n++) b.append(n == 0 ? "" : ", ").append(n == k ? "nothing" : String.valueOf((char) ('A' + n)));
            out.add(new Doc(0, "Survey Note 11: Hale, Going East", List.of("Eight areas, two kilometres, straight east.\n\n" + b + ".\n\nI looked at every wall in the one with nothing.", "There was a door in there that I didn't try. It was only a door. White, the kind you'd have at home.")));
        }
        for (int k = 0; k < 8; k++) {
            StringBuilder b = new StringBuilder();
            for (int n = 0; n < 8; n++) b.append(n == 0 ? "" : ", ").append(n == k ? "nothing" : String.valueOf(n));
            out.add(new Doc(0, "Survey Note 12: Morrow, Going South", List.of("Same again, southward. I called them out and nobody wrote them down but me.\n\n" + b + ".", "It was warmer in the one with nothing. I could smell carpet.")));
        }
        return List.copyOf(out);
    }

    /** A document by its number. */
    public static Doc get(int i) {
        if (CellReports.has(i)) return CellReports.get(i);
        i = clamp(i);
        return i >= CLUES ? CLUE.get(i - CLUES) : ALL.get(i);
    }

    /** The schematics are documents 0-2 (tier 1-3); the rest of a tier's documents, for loot. */
    /** A safe index into ALL (anything out of range reads the nearest document there is). */
    public static int clamp(int i) {
        if (CellReports.has(i)) return i;
        if (i >= CLUES && i < CLUES + CLUE.size()) return i;
        return Math.max(0, Math.min(ALL.size() - 1, i));
    }

    /** The papers found about the place, after the build guide. */
    static List<Doc> withLore(List<Doc> base) {
        List<Doc> all = new java.util.ArrayList<>(base);
        all.addAll(Lore.docs());
        return List.copyOf(all);
    }

    /** Which document the build guide is. */
    public static final int GUIDE = 20;

    public static int randomLore(int tier, net.minecraft.util.RandomSource r) {
        java.util.List<Integer> pick = new java.util.ArrayList<>();
        for (int i = 3; i < ALL.size(); i++) if (ALL.get(i).tier() == tier) pick.add(i);
        return pick.get(r.nextInt(pick.size()));
    }
}
