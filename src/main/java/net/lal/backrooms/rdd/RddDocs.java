package net.lal.backrooms.rdd;

import java.util.List;

/** What the research papers, logs and terminals say. Index into ALL; the first three are the schematics. */
public final class RddDocs {
    private RddDocs() {}

    public record Doc(int tier, String title, List<String> pages) {}

    public static final List<Doc> ALL = withLore(List.of(
            // 0-2: the schematics (analysed in a research computer to unlock a tier)
            new Doc(1, "Schematic: Rudimentary Displacement Assembly", List.of(
                    "PROJECT THRESHOLD - BUILD SHEET R-1\n\nFrame: 7 wide, 9 tall, one block thick. Leave a 5 x 7 opening; you will want to walk through it.\n\nCOILS at the four corners of the frame. CORE in the middle of the top bar.",
                    "REGULATOR against the frame, any side.\nCONTROL ASSEMBLY and COMPUTER no further than 4 blocks from the frame.\nGENERATOR fed through insulated cable to the regulator.\n\nFuel: coal, charcoal. Expect it to eat a lot of both.",
                    "Field notes: the scrap coils wear. Keep iron ingots by the machine; a worn part mends with one. A burnt-out part does nothing until mended.\n\nDo not stand in the opening during synchronisation. Do not touch the frame when it hums.")),
            new Doc(2, "Schematic: Intermediate Displacement Assembly", List.of(
                    "PROJECT THRESHOLD - BUILD SHEET I-2\n\nSame frame, same opening. Swap each part for its reinforced counterpart; the machine runs at the tier of its weakest part.\n\nParts two generations apart will not talk to each other.",
                    "Industrial generators take coal blocks and lava as well as coal.\n\nThe reinforced coils hold their phase about twice as long. Synchronisation faults dropped from one run in four to one in twelve.",
                    "Calibration remains unreliable. The far side drifts. We have been told to stop writing down where it drifts to.")),
            new Doc(3, "Schematic: Advanced Displacement Assembly", List.of(
                    "CLASSIFIED - BUILD SHEET A-3\n\nPrecision coils, quantum regulation, a perfectly stabilised core. With all of it in place the machine does not miss.\n\nHigh-capacity generators accept bottled Almond Water. Nobody here can explain why that works.",
                    "Reality Fragments are kept in the containment units on this level. Each unit holds a few. Take what you need; the units are no longer monitored.",
                    "Activation in fifteen seconds. The rift holds for ten minutes. The other side holds for longer than that.")),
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
                    "Find a stairwell going up. Do not go down into the timber tunnels. Do not take the staircase that turns back into itself.\n\nThe Collective is still building. We think it is building for someone.")),
            // 20: the build guide (its own book; never found lying about). A page "[img:name]" shows a blueprint picture.
            new Doc(-1, "RDD Build Guide", List.of(
                    "A REALITY DISPLACEMENT DEVICE opens a way between the overworld and Level 0 (1 block there is 12 here).\n\nYou need: research (analyse a schematic at a research computer), the parts of one tier, two electromagnetic towers, wire, and fuel.\n\nThe next pages are the blueprints. Turn the page.",
                    "[img:rdd_tier1]",
                    "1. THE RING. Build an upright 9 x 9 ring of Frame Casing (27 blocks), a Displacement Coil on each of its four diagonals, the Reality Core at the top middle. Leave the middle open (37 blocks of air): you walk through it.\n\nIt can face any way. Sink its bottom row into the floor if you like.",
                    "2. POWER. Put the Power Regulator against the ring. Put the Generator near it, and run floor wire from the regulator to the generator.\n\n3. TOWERS. Stand an Electromagnetic Tower on each side of the ring, within 3 blocks of it, and wire both to the regulator.",
                    "4. CONTROL. Place the Control Assembly and the Computer Tower within 4 blocks of the ring. Put the Research Monitor on top of the computer and the keyboard beside it.\n\n5. OPTIONAL: the cradle, 8 Ring Frames, on both faces of the ring beside its second row (columns 2, 3, 7, 8). A quarter fewer malfunctions.",
                    "6. RUN IT. Fuel the generator. Click the monitor to start the computer. In RDD CONTROL switch it on, then raise POWER (stages need 1, 34 and 67%) and match the FIELD to it.\n\nDIAGNOSTICS says what's wrong if it won't start. All parts must be the same tier, or one apart.",
                    "[img:rdd_tier2]",
                    "TIER 2 is built the same way with reinforced parts: Reinforced Frame Casing, Reinforced Coils, Stabilized Core, Intermediate Regulator and Control, Industrial Generator and Computer.\n\nThe industrial generator burns coal, coal blocks and lava. Synchronisation fails far less.",
                    "[img:rdd_tier3]",
                    "TIER 3: Precision Casing, Advanced Coils, the Perfectly Stabilized Core, Quantum Regulator, Precision Control, High-Capacity Generator and Advanced Computer.\n\nIt takes coal blocks, lava, or bottled Almond Water. With every part in place it does not miss."))));

    /** The schematics are documents 0-2 (tier 1-3); the rest of a tier's documents, for loot. */
    /** A safe index into ALL (anything out of range reads the nearest document there is). */
    public static int clamp(int i) {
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
