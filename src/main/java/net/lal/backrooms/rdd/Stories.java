package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.List;

/**
 * The stories and the rest of the papers (written in tools/stories_*.py, made into this by tools/make_stories.py: edit those,
 * not this): six serial stories found a part at a time across the levels, the Department of Spatial Research's hidden history,
 * Momo's story (nobody agrees), and more about every level.
 */
final class Stories {
    private Stories() {}

    static List<Lore.Entry> all() {
        List<Lore.Entry> all = new ArrayList<>();
        all.addAll(part0());
        all.addAll(part1());
        all.addAll(part2());
        all.addAll(part3());
        return List.copyOf(all);
    }

    private static List<Lore.Entry> part0() {
        return List.of(
            new Lore.Entry("level0", "Ruth's Diary, Part 1", new String[]{
                "My name is Ruth Okafor. I'm writing that first because I've noticed I don't say it out loud anymore, and I'm afraid of what happens to a name nobody says.\n\nI came through a wall in a car park stairwell. One step, and the concrete was wallpaper. The hum started and hasn't stopped.",
                "Things I know: the carpet is wet near the walls and dry in the middle. The lights are brighter on the floors above. There are boxes in some rooms with crackers in them, and bottles of something sweet that makes the hum easier to bear.",
                "Things I don't know: why the rooms move when I'm not looking. Why I keep hearing someone breathing on the other side of the wall I'm leaning on."}, "Ruth's Diary"),
            new Lore.Entry("fisher_mill", "Ruth's Diary, Part 2", new String[]{
                "Crawled through a hole in the wallpaper, low down, like a mouse hole. It went on longer than the wall was thick. Came out in a mill.\n\nBrick, rust, machines as big as houses. Flour on everything, old and grey. It smells like a bakery that burned down a long time ago.",
                "There are pictures taped to the walls in the basement. The same woman, over and over. Long black hair. A smile that's too wide.\n\nI didn't touch them. Somebody had written NO across one in marker, pressing so hard the pen went through the paper. I took that as advice."}, "Ruth's Diary"),
            new Lore.Entry("level1", "Ruth's Diary, Part 3", new String[]{
                "A stairwell in the yellow rooms went down and kept going down, and at the bottom there was a steel door and on the other side a car park. Concrete pillars with letters on them. Dead cars. Puddles that never dry.\n\nI found a man here. He wouldn't tell me his name. He said names attract things.",
                "He showed me how to pry metal off the cars with a crowbar, and which puddles you can drink from (none of them, he said, but some are less bad). He laughed at nothing, then stopped, and listened, and said \"lights off,\" and turned his torch off.",
                "In the dark, down the row of cars, something was smiling. Just teeth. Then nothing. He didn't laugh again after that. In the morning he was gone and his crowbar was by my head."}, "Ruth's Diary"),
            new Lore.Entry("poolrooms", "Ruth's Diary, Part 4", new String[]{
                "The pools. Everybody in the camps talks about the pools like they're heaven. White tile, clean water, warm light.\n\nThey're not heaven. They're a waiting room. Everything is clean because nobody has ever been here, and nothing has ever been anything but waiting.",
                "I swam for an hour today. Floated on my back under a skylight that shows no sky. For the first time in weeks I wasn't afraid.\n\nThat's what frightened me, in the end. I got out, dried off with my own shirt, and went looking for a door. You can't stay somewhere that makes you stop being afraid. That's how it keeps you."}, "Ruth's Diary"),
            new Lore.Entry("motion", "Ruth's Diary, Part 5", new String[]{
                "Green hills. Little houses on top of every hill like a child drew them. A sky so blue it hurts. I cried when I came through the mint door. I thought I was home.\n\nThere's a siren pole by the fountain. At dusk it wails, one long time, and then it's night.",
                "The people who live here aren't people. They're like something a child drew. Tall and thin and green, a square head with no face on it, arms that go down to points. In the day they don't exist. At night they come out of the cellars and look for anyone who's outside.",
                "I spent the night in a bathtub with the door locked, listening to them giggle on the lawn. Then they stopped, and that was worse. In the morning there were thin scratches all down the window."}, "Ruth's Diary"),
            new Lore.Entry("collective", "Ruth's Diary, Part 6", new String[]{
                "I don't know how I got here. I was walking down a corridor in the yellow rooms and the wallpaper ended and the walls were concrete, and they didn't end.\n\nIt's so big. Halls you could fly a plane down. Stairs that go up for an hour. A plaza with drums on poles and a grey sky.",
                "I hear crying here. Far off, always behind a wall. I've followed it for three days. It's never closer.\n\nLast night I realised I recognised the voice. Not who it is. How it sounds. It sounds like me, the first night, in the yellow rooms, before I knew there was almond water.",
                "If you find this, my name is Ruth Okafor. Say it out loud for me."}, "Ruth's Diary"),
            new Lore.Entry("level0", "Night Shift Log, Station 4 (1)", new String[]{
                "DSR STATION 4 - NIGHT SHIFT LOG\nTechnician: I. Brandt\n\nNight 1. Took over from Morrow at 2200. Twelve camera feeds, nine working. The others show a corridor that isn't on any plan. Morrow says ignore those. She says they're \"spares.\"",
                "0310. Feed 6, the long corridor north of the stockrooms. Someone standing at the end of it. Too tall. Hair over the face.\n\n0311. Gone. Rewound the tape. Nothing on the tape. Logged it anyway. Morrow said logging it is how you keep your job."}, "Night Shift, Station 4"),
            new Lore.Entry("level0", "Night Shift Log, Station 4 (2)", new String[]{
                "Night 4. The thermostat in the station reads 21. Then it reads MOMO. Then 21. I wrote down the times. 0142, 0230, 0231, 0405.\n\nEach time, a feed went dark for a second. Different feed each time. Plotted them on the station map. They're getting closer to Station 4.",
                "0405. The thermostat by the door reads MOMO and stays reading MOMO.\n\nI don't move for an hour. When it goes back to 21, there's a smear on the glass of the station door. At about the height of my head. From the outside."}, "Night Shift, Station 4"),
            new Lore.Entry("level0", "Night Shift Log, Station 4 (3)", new String[]{
                "Night 9. Asked to be moved to days. Request denied. \"Night shift has the best retention,\" says the rota. I don't want to know what that means.\n\nFeeds 2 and 7 show her standing still. Just standing, both feeds, at the same moment, two hundred metres apart.",
                "I've started talking to the cameras. Saying good evening. Saying what I'm doing. It helps.\n\n0250. I said good evening to Feed 6 and the figure at the end of the corridor tilted its head, like a bird does, when you whistle at it."}, "Night Shift, Station 4"),
            new Lore.Entry("level0", "Night Shift Log, Station 4 (4)", new String[]{
                "Night 14. The PA played a song tonight that isn't on the playlist. A woman singing, very quiet, no words. The intercom log shows nothing was broadcast.\n\nEvery feed went to her. Every single one. Standing in twelve different corridors, all at once, facing the camera.",
                "I counted the momolings on Feed 3 at 0300: four. At 0302: seven. At 0305 Feed 3 was showing the inside of Station 4. Showing me, from behind, writing this.\n\nI didn't turn round. I'm not going to turn round."}, "Night Shift, Station 4"),
            new Lore.Entry("level0", "Night Shift Log, Station 4 (5)", new String[]{
                "[The last page is in a different hand.]\n\nStation 4 found unmanned at 0600 handover. Log complete to Night 19. Technician Brandt's chair facing the monitors. Coffee warm.\n\nAll twelve feeds working for the first time since the station opened. All twelve showing empty corridors.",
                "The thermostat reads 21.\n\nRecommend Station 4 be closed. Recommend nobody watch the feeds at night. Recommend we stop pretending the cameras are for us.\n\n- M. Morrow"}, "Night Shift, Station 4"),
            new Lore.Entry("level0", "The Cartographer: First Sheet", new String[]{
                "Every place can be mapped. That was my job, before. Underground car parks, hospitals, the tunnels under a university. I am very good at it.\n\nRule one: count your steps. Rule two: chalk every turn. Rule three: when the map stops making sense, the map is wrong, not the place.",
                "Day 6. Rule three is wrong.\n\nI chalked an arrow on a pillar and walked a square, four times ninety degrees, one hundred steps a side. The arrow was not there. A different pillar was. It had my chalk arrow on it, pointing the other way."}, "The Cartographer"),
            new Lore.Entry("potholes", "The Cartographer: The Lot", new String[]{
                "New sheet. A car park without cars, without walls, without an end. Asphalt full of craters. A roof fifty metres up held up by nothing. Lamps on poles that buzz and die.\n\nFinally, somewhere I can see across. I'll measure it from the obelisks.",
                "Measured. Two thousand and forty-eight metres a side, exactly. A round number. Natural places aren't round numbers.\n\nThe obelisks are hollow. Inside one I found a room of glyphs, a shrine, and a sheet of paper like this one, in my handwriting, dated eleven years from now."}, "The Cartographer"),
            new Lore.Entry("potholes", "The Cartographer: The Storm", new String[]{
                "Dust storm. You hear it first, a roar from the far side of the lot like a train. Then the lamps go one by one, nearest last.\n\nI sheltered in a pothole with my coat over my head. Sand in my teeth, my ears, my map.",
                "When it cleared, every crater I had mapped had moved. Not much. A few metres each. All in the same direction, as if the whole floor had been breathed on.\n\nI've stopped mapping the craters. I map the obelisks now. The obelisks don't move. I think they're what holds the rest of it down."}, "The Cartographer"),
            new Lore.Entry("level1", "The Cartographer: Letters on Pillars", new String[]{
                "The car park is the most honest place I've been. Pillars on a grid. Letters for floors. A, B, C, D. Every forty-eight metres a stairwell.\n\nExcept some sectors aren't car park. One is a warehouse full of gold-painted crates. One is vaulted stone, like a cathedral, with columns.",
                "And one is still being built. Scaffolding. Welding sparks. Workers in hard hats with no faces, hammering at nothing, building the next part of the car park.\n\nI asked one what they were building. It turned its blank head toward me and kept hammering. That was its answer, I think. They're building everything. They're building the map before I can draw it."}, "The Cartographer"),
            new Lore.Entry("collective", "The Cartographer: Sector Codes", new String[]{
                "Here, the place labels itself. Stencilled on the concrete: a letter and a number. A1, C7, H3. I thought I'd finally found a building that wanted to be mapped.\n\nSector C7 borders C7. Sector B2 borders itself on all four sides. There are eight letters and eight numbers. There are more than sixty-four sectors.",
                "I've stopped walking in straight lines. I go where the halls are, like water does.\n\nThe best map of this place isn't a map. It's a list of the things I was afraid of, in the order I was afraid of them. That list gets me home. I mean back to camp. I don't use the other word any more."}, "The Cartographer"),
            new Lore.Entry("collective", "The Cartographer: Last Sheet", new String[]{
                "I've found the edge. A void. The floor just stops, and below is grey fog, and the walls on either side go down into it forever and up into it forever.\n\nI sat at the edge and drew the only honest map I have ever made. It is a single line. On one side I wrote HERE. On the other side, nothing.",
                "Somebody has to stop trying. I'm leaving my sheets in the camp by the Endless Hall for whoever comes next.\n\nCount your steps, chalk your turns. And when the map stops making sense: the map is right. You're the thing that's wrong. Be kind to yourself about it."}, "The Cartographer"),
            new Lore.Entry("camp", "Letters to Theo (1)", new String[]{
                "Theo,\n\nIf you are reading this you're in a camp, and that means you're being careful, and that means I'm so proud of you.",
                "It's Mum. I came through after you. The police said runaway. I said you'd never run from me without your inhaler. They didn't find your inhaler. I did, on the floor of the stairwell at Gran's flats, next to a wall that was warmer than the others.",
                "I'm leaving these everywhere I go. Stay where there's almond water. Don't go near the woman. Don't eat anything you didn't open yourself.\n\nI'm coming. Wherever you are, I'm coming."}, "Letters to Theo"),
            new Lore.Entry("level0", "Letters to Theo (2)", new String[]{
                "Theo,\n\nI found a stockroom with crackers and I thought of you complaining about crackers. I'd give anything to hear you complain about crackers.",
                "I asked a man at a camp if he'd seen a boy, thirteen, skinny, freckles, Spurs shirt. He said lots of kids end up here. He said most of them end up with her.",
                "He meant Momo. He said she takes the young ones, keeps them, raises them. He said the little grey things in her den were children once.\n\nHe's wrong. I don't care what he says. He's wrong. I've seen the little ones. They're not you. None of them are you."}, "Letters to Theo"),
            new Lore.Entry("fisher_mill", "Letters to Theo (3)", new String[]{
                "Theo,\n\nI went into her den. I'm sorry. I know what I said.\n\nIt's a nest. Clothes, shoes, toys, blankets, hundreds of them, all piled up and shaped into a bowl. A children's coat with a name tape in it. Not yours.",
                "The little ones watched me from the shelves. They didn't move. They just watched. I put the coat back exactly where I found it.\n\nOn the wall there's a photo, a polaroid, a boy asleep in the nest. His face is turned away. He has a Spurs shirt on. There are so many Spurs shirts in the world, love. There are so many.",
                "I'm going to find her and ask her."}, "Letters to Theo"),
            new Lore.Entry("camp", "Letters to Theo (4)", new String[]{
                "Theo,\n\nI found her. Or she found me. She stood at the end of the corridor and I walked toward her and she didn't run and she didn't come at me. She waited.\n\nUp close her eyes are wet. Not tears. Just wet, like a bird's.",
                "I asked her if she had my son. She tilted her head. Then she turned and walked away down the corridor, slowly, looking back every few steps, the way a dog does when it wants you to follow.\n\nI'm following. I'm leaving this one in the camp by the red door in case I'm wrong. If I'm wrong, Theo, I'm sorry. If I'm right, I'll see you soon."}, "Letters to Theo"),
            new Lore.Entry("motion", "Letters to Theo (5)", new String[]{
                "[Written in pencil, in a child's handwriting, on the back of a Motion visitor's pamphlet.]\n\nMum,\n\nI found all your letters. Some of them twice. I'm OK. There's a family here in a hill house who let me stay in their cellar at night. They're not a real family but they're nice.",
                "I never saw the lady with the hair. Someone at a camp told me you went with her.\n\nI'm going to wait here by the fountain. It's got almond water in it. When the siren plays the happy song I'll check the fountain, every day.",
                "Love Theo. P.S. I don't need my inhaler here. I don't think anyone breathes here really."}, "Letters to Theo"),
            new Lore.Entry("poolrooms", "The Lifeguard's Log (1)", new String[]{
                "Lifeguard's log. Station: unknown. Shift: unending.\n\nI was a lifeguard. I suppose I still am. I found the chair and the whistle and the red float and I put them on and I felt like myself.\n\nNobody swims here. Somebody should still watch the water.",
                "Rules for the pool:\nNo running. (There's nobody to run.)\nNo diving in the shallow end. (There is no shallow end. It's all deep, eventually.)\nAlways swim with a buddy. (I'll be your buddy. Wave if you can see me.)"}, "The Lifeguard's Log"),
            new Lore.Entry("poolrooms", "The Lifeguard's Log (2)", new String[]{
                "Day ?. I've been walking the halls. The rooms change as you go deeper. White tile and skylights first. Then arched tunnels with water to your ankles. Then terraces, pool after pool, stepping down.\n\nThen the dark waterpark. Slides that go up into nothing. Hot tubs bubbling with nobody in them. A sign that says CLOSED FOR SEASON. Which season?",
                "I blew the whistle in the dark waterpark, just to hear it. It echoed for a full minute.\n\nThen, very far away, someone blew a whistle back."}, "The Lifeguard's Log"),
            new Lore.Entry("poolrooms", "The Lifeguard's Log (3)", new String[]{
                "Followed the whistle. Down a slide, into blue water. Blue tile instead of white. Everything glows from under the water, like an aquarium with no fish.\n\nThere's a grotto with a waterfall, and past that a hall so tall the ceiling is lost. Columns. Pools set into the floor like stained glass. A cathedral for water.",
                "At the far end a chair. A lifeguard's chair, higher than mine, its paint peeled down to wood.\n\nNobody in it. A whistle on the seat. Warm, as if somebody had just put it down. I left mine next to it."}, "The Lifeguard's Log"),
            new Lore.Entry("poolrooms", "The Lifeguard's Log (4)", new String[]{
                "Something in the deep pools. Not a person. I see it under the surface sometimes, long and pale, moving the way a dropped sheet moves when it sinks.\n\nIt never comes up. I don't think it can. I think it's like me. It's watching the water.",
                "I've drawn a line on the tile with chlorine tablets, a white line at the edge of the deep end. I've told myself if I ever cross it, I'm not coming back.\n\nSome nights I sit on the line with my feet in the water, and the pale thing comes and rests just under my feet, and we watch the water together."}, "The Lifeguard's Log"),
            new Lore.Entry("poolrooms", "The Lifeguard's Log (5)", new String[]{
                "Last entry. Someone came through today. A girl, soaked, frightened, from the yellow rooms. She thought I was a ghost. I suppose I am.\n\nI gave her my float and my goggles and the last of my almond water and I walked her to the stairwell and told her not to stop until the carpet was dry.",
                "That's what the job was, all along. Not watching the water. Watching for the ones who come in.\n\nI'm going to sit in the high chair in the cathedral now. There's a whistle on the seat. If you're reading this, and you're scared, blow a whistle anywhere in the pools. Somebody will blow one back."}, "The Lifeguard's Log"),
            new Lore.Entry("collective", "Field Recordings: Tape 1", new String[]{
                "TRANSCRIPT, CASSETTE 1, SIDE A. Labelled: \"CRYING - C3 - DO NOT ERASE\"",
                "[00:00] Hiss. Footsteps on concrete.\n[00:41] A voice (the recordist, male): \"There. Hear it?\"\n[00:44] Crying, very faint. A woman or a child. Behind walls.\n[01:30] Recordist: \"It's been going forty minutes. Same distance. I've walked three hundred metres toward it.\"",
                "[02:12] Crying stops.\n[02:13] Recordist: \"No. No, keep going.\"\n[02:20] Crying resumes. It is now on the tape from the left. The recordist's microphone is pointed right.\n[02:25] Recordist, very quiet: \"That's behind me.\"\n[02:26] Tape ends."}, "Field Recordings"),
            new Lore.Entry("collective", "Field Recordings: Tape 2", new String[]{
                "TRANSCRIPT, CASSETTE 2. Labelled: \"CRYING - WARDS\"",
                "[00:00] Recordist: \"Wards. Hospital beds, all made. Sunlight from nowhere. Crying from inside the walls.\"\n[00:58] The crying is closer on this tape. Sobbing, then a long shaky breath.\n[01:40] A second voice crying, further off. The two don't overlap. When one breathes in, the other sobs.",
                "[03:02] Recordist: \"It's not one person. Or it's one person in two places. It's taking turns.\"\n[03:30] Recordist: \"I'm putting the recorder down. I'm going to leave it running and walk away and see if it gets closer when I'm gone.\"\n[03:31-29:45] Crying, steadily closer. No footsteps.\n[29:46] Something close to the microphone breathes in. Tape ends."}, "Field Recordings"),
            new Lore.Entry("fisher_mill", "Field Recordings: Tape 3", new String[]{
                "TRANSCRIPT, CASSETTE 3. Labelled: \"MILL BASEMENT - PICTURE\"\n\n[00:00] Recordist: \"One of her pictures. Printed, taped to the brick. I'm going to hit it. I want to know what the sound is.\"\n[00:09] A slap of a hand on paper.\n[00:10] A cry. Very close. Not from the picture. From all around it.",
                "[00:24] Recordist, breathing hard: \"It's not a scream. Everyone says scream. It's crying. Someone crying because something's been taken.\"\n[00:40] Recordist: \"She knows I did it now. They say she comes. Not straight away. When she likes.\"\n[00:52] Recordist: \"I'm going to wait for her. I want her on tape.\"",
                "[00:53-45:00] Silence, water dripping. At 44:12, three soft footsteps. Tape ends."}, "Field Recordings"),
            new Lore.Entry("collective", "Field Recordings: Tape 4", new String[]{
                "TRANSCRIPT, CASSETTE 4. No label. Found in a camp by a recorder with no batteries.",
                "[00:00] Crying. Close, not muffled. Recorded from the same room.\n[00:30] It's the recordist. He is the one crying.\n[01:15] Recordist: \"I played the tapes back. All of them. The crying is me. It's my voice, all of it, from before. From today. From later.\"",
                "[02:00] Recordist: \"The place records us. Plays us back down the halls. Every time someone cries in here, it keeps it. That's what we're following. Ourselves.\"\n[02:40] Recordist: \"Or that's what it wants me to think. So I stop following.\"\n[03:10] Tape ends."}, "Field Recordings"),
            new Lore.Entry("collective", "Field Recordings: Tape 5", new String[]{
                "TRANSCRIPT, CASSETTE 5. Labelled in a different hand: \"FOR WHOEVER FINDS THE OTHERS\"\n\n[00:00] A woman's voice: \"I found his tapes and his recorder. Not him.\"\n[00:20] \"I listened to all of them. I don't think it's him crying. And I don't think it's her.\"",
                "[00:45] \"I think it's this place. I think it's lonely, and it learned how to cry by listening to us.\"\n[01:10] \"If you hear it, don't follow it. Don't run from it either. Say something back. Anything. Say you're here.\"\n[01:30] A pause. Far off, the crying stops.\n[01:45] \"See?\" Tape ends."}, "Field Recordings"),
            new Lore.Entry("level0", "Threshold File 1: Founding", new String[]{
                "DEPARTMENT OF SPATIAL RESEARCH - FOUNDING MEMORANDUM (EXTRACT)\n\nFollowing the incidents at the Hollins Street car park, the Department is established to study \"non-contiguous architecture\": spaces entered from ordinary buildings that cannot be found again from outside.",
                "Funding: discretionary. Oversight: none listed.",
                "Objectives:\n1. Map the space designated LEVEL 0.\n2. Establish whether persons entering it can be recovered.\n3. Establish whether the space can be entered deliberately.\n\nA handwritten note in the margin: \"Objective 3 first. If we can open it, we can close it.\""}, "Project Threshold Files"),
            new Lore.Entry("level0", "Threshold File 2: The First Crossing", new String[]{
                "FIELD REPORT 001. Researchers present: Hale, Morrow, Brandt, Osei.\n\nThe rudimentary assembly opened at 14:06 on the fourth attempt. Through the frame: carpet, yellow wallpaper, the hum. Osei went through on a rope. Rope went slack at eleven metres.",
                "Osei walked back through at 14:31, rope coiled over his shoulder, perfectly calm. He said he had been gone \"about a minute.\"\n\nHe had a bottle in his hand. Almond water, though none of us knew that yet. He said a woman on the other side had given it to him. He could not describe her face. He said she had \"very kind hair.\""}, "Project Threshold Files"),
            new Lore.Entry("fisher_mill", "Threshold File 3: Expansion", new String[]{
                "MEMO: SITE ACQUISITIONS\n\nWith the reinforced assembly, crossings are reliable. The Department now operates three sites: laboratories in Level 0, an industrial station in a disused mill reached from Level 0's walls, and a classified facility in the obelisks of the open lot below.",
                "None of these sites were built by us. All three already had our logo on the doors when we arrived.",
                "Brandt asked at the briefing who put the logos there. The Director said \"we did, later.\" Nobody laughed.\n\nThe mill's basement is off limits to all staff from this date. Reason not given. A list of the staff who had been down there is attached. It is blank."}, "Project Threshold Files"),
            new Lore.Entry("potholes", "Threshold File 4: The Advanced Assembly", new String[]{
                "CLASSIFIED - FACILITY LOG, OBELISK 3\n\nThe advanced assembly does not miss. We ask for a place and it opens on that place. We ask for the yellow rooms and we get the yellow rooms, the exact room, every time.",
                "Hale asked it for home. For her own kitchen. It opened on her kitchen.",
                "Her kitchen was in the yellow rooms. Same wallpaper, same hum, her own fridge magnets on the wall. Her coat on the hook.\n\nShe closed the rift herself and did not speak for the rest of the shift. The next day she filed a single request: that the advanced assembly be dismantled. Request denied."}, "Project Threshold Files"),
            new Lore.Entry("collective", "Threshold File 5: The Fall", new String[]{
                "FINAL DIRECTIVE (UNSIGNED)\n\nAll personnel are to return to the overworld by the nearest assembly. All assemblies are to be left powered. Do not dismantle. Do not destroy. Leave the lights on.",
                "Notes appended by unknown hands:\n\n\"The assemblies weren't opening doors. They were teaching it where the doors were.\"\n\n\"It knows our kitchens now.\"",
                "\"Leave the lights on for whoever comes next. It will keep sending people. Let them find the papers. Let them know they aren't the first.\""}, "Project Threshold Files"),
            new Lore.Entry("level0", "DSR Personnel Notice", new String[]{
                "NOTICE TO ALL STAFF\n\n1. Do not bring personal photographs into Level 0. Photographs left unattended have been found later in the supply boxes, with additional people in them.\n2. Do not name the woman in reports. Use \"SUBJECT M\".\n3. If you hear your own voice on the PA, report to medical."}, null),
            new Lore.Entry("level0", "On Almond Water", new String[]{
                "DSR CHEMISTRY - INTERIM REPORT\n\nComposition: water, trace almond oil, sugars, and a compound we cannot identify that degrades within an hour of the bottle leaving Level 0.\n\nEffects: calm, focus, a sense of being \"looked after.\" Restores the subjective state staff call \"being yourself.\"",
                "Source: unknown. Bottles appear in supply boxes overnight. The boxes are not restocked by us.\n\nRecommendation: drink it. Do not ask who is leaving it. One researcher who asked was given, the next morning, a bottle with her name written on it in very careful handwriting."}, null),
            new Lore.Entry("level0", "The Intercom Program", new String[]{
                "MEMO: PUBLIC ADDRESS\n\nThe PA system in Level 0 predates the Department. It plays music: slow, warm, half-remembered songs. We have catalogued ten.\n\nMorale improves when it plays. Disappearances drop by a third when it plays. We do not know who chose the songs.",
                "Experiment: a cassette deck wired into a panel. Staff may play their own tapes over the PA.\n\nResults: morale improved further. One unexpected effect: playing certain songs is associated with sightings of SUBJECT M standing quite still, at a distance, for the length of the song. She does not approach. Staff describe her as \"listening.\""}, null),
            new Lore.Entry("fisher_mill", "Incident Report: Lifeform B-7", new String[]{
                "INCIDENT REPORT, MILL BASEMENT 2\n\nA researcher struck one of the white masses in the muddy basement (the \"blobs\") with a shovel, to take a sample.\n\nThe mass split. Something climbed out of it, upward, for longer than the mass was tall. Four metres. Three legs. No face. Slime from head to foot.",
                "It did not chase him. It stood in the doorway of the room he was in and groaned, a low sludgy sound, for nine hours.\n\nHe was recovered at shift change. He has asked that his name be removed from this report. He says it heard his name, when someone shouted it, and it has been saying it ever since, very slowly."}, null),
            new Lore.Entry("potholes", "Obelisk Survey Notes", new String[]{
                "OBELISK SURVEY - GENERAL OBSERVATIONS\n\nThe obelisks of the open lot are hollow. Inside each: a stair, rooms of carved glyphs, small shrines with relics. Ember lamps that never burn down.",
                "The glyphs repeat across obelisks but never in the same order. Hale believed they were directions. \"Not where to go,\" she wrote. \"What to do when you get there.\"",
                "Relics recovered: a feather that slows a fall, a stone that hums near living things, a vial of water that is never quite empty, a shard that points toward the nearest way out.\n\nNone of them are ours. Some of them have our inventory numbers on them already."}, null),
            new Lore.Entry("level1", "DSR Memo: The Parking Lot Survey", new String[]{
                "LEVEL 1 - SURVEY SUMMARY\n\nA multi-storey car park on a forty-eight metre grid, four floors, lettered A to D. Pillars, ducts, sprinkler pipes. Cars, all dead, all different, none with plates.\n\nHazards: fog that comes and goes, heat that spikes without warning, blackouts. In blackouts: Smilers.",
                "Sectors that are not car park: a gilded warehouse (crates of supplies, old gold paint), vaulted stone halls (cold, ringing), a construction zone where faceless workers are still building, and an old wooden quarter lit by neon.",
                "The workers do not respond to staff. One researcher handed a worker a sandwich. The worker put it in a crate, sealed the crate, and wrote her name on it."}, null),
            new Lore.Entry("poolrooms", "DSR Survey: The Pools Below", new String[]{
                "THE POOLROOMS - DEEP SURVEY\n\nBelow the pools under Level 0 there is more pool. And below that, more. We have catalogued twelve kinds of space: eight white, four blue. The blue spaces are deeper and very quiet.",
                "Nothing hunts here. That was the first thing the survey team noticed. Nothing hunts, nothing hurts, nothing changes.",
                "And yet the team's psychologist recommended limiting time in the pools to two hours.\n\n\"People don't want to leave,\" she wrote. \"Not because they're trapped. Because they've stopped wanting anything. That's worse.\""}, null),
            new Lore.Entry("motion", "DSR Memo: Motion", new String[]{
                "DESIGNATION: MOTION (formerly LEVEL 94)\n\nReached through mint-green doors that appear in Level 0's walls. A bright, hilly, hand-made world, like a toy town, with rows of cream houses, hills that never end and a castle on a mountain of glass.",
                "By day: safe. Almond water in the fountain. Milk vans with their keys in.",
                "By night: the Animations. Tall green figures, thin as a drawing, with square heads, no faces, and no hands or feet. They glide. One that sees you will stand and stare. It will come a little closer, and stare again. Do not be there for the third time.\n\nRule: be inside before the dusk siren. It wails once. There is no second one."}, null),
            new Lore.Entry("collective", "DSR Memo: First Contact With The Collective", new String[]{
                "INITIAL ASSESSMENT - LOCATION \"COLLECTIVE\"\n\nReached only by accident: a misfiring rudimentary assembly, or a concrete stair-shaft standing in the open lot. The way out is stairwells that climb to steel doors opening into Level 0.",
                "Brutalist. Endless. Concrete poured in place, every tie-hole honest. Somebody built this with care.",
                "The survey team reports that sectors appear to be built in the time it takes to walk away from them. They report damp concrete, fresh, with no forms and no crew.\n\nHale's annotation: \"The Mill was old when we found it. The pools were old. This is new. This is the newest thing in the backrooms. We are watching it be made.\""}, null),
            new Lore.Entry("camp", "Recovered: Department Badge", new String[]{
                "[A laminated DSR staff badge, threaded on a shoelace. The photo has been scratched out. On the back, in ballpoint:]\n\nTo whoever finds this: I worked for them. I know what they did. They didn't make this place, but they taught it to reach further. Every assembly we built was a door it could use.",
                "I'm sorry. If it helps: it's not angry. I don't think it knows how to be. It's just building, and it builds what it's seen. We showed it kitchens and offices and car parks and pools.\n\nShow it something better, if you can. Be kind in here. It's watching to see what we are."}, null),
            new Lore.Entry("level0", "Thermostat Calibration Log", new String[]{
                "MAINTENANCE LOG - THERMOSTATS, LEVEL 0\n\nUnit 114: reads 21. OK.\nUnit 115: reads 21. OK.\nUnit 116: reads MOMO. Replaced.\nUnit 116 (new): reads MOMO. Replaced.\nUnit 116 (new): reads 21. OK.",
                "Unit 116, next morning: reads 21. A second thermostat has been installed beside it, in the same model. Not by maintenance. It reads MOMO.\n\nMaintenance has stopped replacing thermostats that read MOMO. Maintenance asks that staff stop reporting them. \"She's just letting you know she's in the building.\""}, null),
            new Lore.Entry("level0", "The Momo Inquiry: Interview 1", new String[]{
                "DSR INQUIRY INTO SUBJECT M - INTERVIEW 1\nInterviewee: a wanderer, eleven months in Level 0.\n\nQ: Describe her.\nA: Tall. Thin. Hair down past her waist, black, wet looking. A face like a bird's, if a bird was trying to be a person. The eyes stick out. The smile goes too far.",
                "Q: Did she harm you?\nA: She watched me for a week. Every corridor I turned into, she was at the end of it. Then one day I fell and cut my leg and couldn't walk, and she stood over me all night.\nQ: And?\nA: And in the morning there was almond water by my hand and she was gone. That's all. Write that down. That's all she did."}, "The Momo Inquiry"),
            new Lore.Entry("fisher_mill", "The Momo Inquiry: Interview 2", new String[]{
                "INTERVIEW 2\nInterviewee: a former DSR technician, mill station.\n\nQ: Describe her.\nA: Fast. You don't see her move. You see her somewhere else. She hunts. She waits until you're used to her watching and then she stops watching and starts running.",
                "Q: Why do you think she hunts?\nA: Ask the people who went into her den. Ask the people who hit her pictures. She doesn't come for no reason. Nobody listens to that part. She always comes for a reason.\nQ: What reason did you give her?\nA: [No answer recorded.]"}, "The Momo Inquiry"),
            new Lore.Entry("camp", "The Momo Inquiry: Interview 3", new String[]{
                "INTERVIEW 3\nInterviewee: a child, approximately nine, found in a camp.\n\nQ: Have you seen the lady?\nA: Mm hm. She's sad.\nQ: How do you know she's sad?\nA: She cries in the big concrete place. Everybody can hear her. They think it's scary. It's not scary, it's just sad.",
                "Q: Are you scared of her?\nA: No. You're not supposed to touch her pictures. Or take her stuff. If you don't do that she just looks at you.\nQ: Does she ever talk?\nA: She hums. When the music's on. She moves her head like this. [Interviewee nods in rhythm.]"}, "The Momo Inquiry"),
            new Lore.Entry("collective", "The Momo Inquiry: Interview 4", new String[]{
                "INTERVIEW 4\nInterviewee: Dr. E. Hale, retired. Recorded at her request.\n\nQ: What is Subject M?\nA: The wrong question. Ask what she's for.",
                "Q: What is she for?\nA: The building needs someone to keep the doors. To notice who comes in. To make sure nobody gets too comfortable, or too lost. She's a warden. Or she's a mother. Or she's a smoke alarm. Depends what you've done.\nQ: Is she human?",
                "A: She was something that was looked at for a very long time by people who were frightened. That's how you make a monster. It's also how you make a saint."}, "The Momo Inquiry"),
            new Lore.Entry("fisher_mill", "Where the Photographs Came From", new String[]{
                "Nobody knows who took her photographs. They turn up framed in the concrete tunnels, and printed and taped to the Mill's basement walls. Always her. Six poses that I've counted.\n\nOne with her tongue out. I've only ever heard of that one being found twice. One of the people who found it took it down. She came for him that night.",
                "A theory from a camp: they're not photographs of her. They're photographs she took. Of herself. Because nobody else would.\n\nAnother theory: every time you look at one, she knows where you are. Hitting one is just making sure."}, null),
            new Lore.Entry("fisher_mill", "Inventory of the Den", new String[]{
                "[Pencil, hurried.]\n\nThe den. Behind the basement door with the blood on it. I counted what's in the nest before I lost my nerve:",
                "41 shoes, none matching. 12 coats, children's sizes. 1 wedding dress. 7 torches, all switched off. 3 DSR badges. A teddy bear with one eye sewn back on in black thread. Very neat stitches.",
                "And on the steel shelves: things she's been given, I think. Cans of food, unopened. Ward candles, unlit. A Walkman with a tape in it.\n\nThere's a chest at the back with a lock. I didn't open it. People say there's a bell inside that sends her away. People say the bell is why she's angry."}, null),
            new Lore.Entry("camp", "Three Stories About Momo", new String[]{
                "Told at camps, written down here so they don't get lost.\n\nONE. She was a researcher who stayed too long. The building wore her down into what it needed: something that walks the halls and never sleeps.\n\nTWO. She was always here. The building grew around her the way a shell grows around a snail.",
                "THREE. She's not one woman. Every time someone in the backrooms is frightened of being watched, a little more of her is made. She's what all of us are scared of, standing in one place so we can see it.",
                "The old man who told me the third one said that's why she looks different to different people. Some see the bird. Some see the woman from before, the old face. Both are her."}, null),
            new Lore.Entry("level0", "Sighting Log, Corridor 7", new String[]{
                "Sighting log kept by a camp in Level 0. Different handwriting each line.\n\nDay 3: end of corridor 7, watching. Didn't move.\nDay 4: same. Closer? Hard to say.\nDay 6: she was turned away from us. Watching something else. Couldn't see what.\nDay 9: gone when we looked. Thermostat read her name.",
                "Day 11: Ana walked right up to her. She walked off, slow, looked back. Ana followed. Ana didn't come back.\nDay 12: she's back at the end of corridor 7. Ana's scarf is round her wrist.\nDay 13: we're moving camp."}, null),
            new Lore.Entry("level0", "On the Momolings", new String[]{
                "They're small. Grey-skinned, big-eyed, from knee-high to waist-high. They live in her den and sometimes in the walls; one came out of a loose outlet once, which I'd have said was impossible.\n\nThey squeak. They follow her like ducklings.",
                "Leave them be and they leave you be. Take something from the den and they turn on you at once, every one of them, chittering.\n\nShe doesn't. She waits. Five seconds or three minutes, nobody can say. That's what people find hardest. The little ones are angry. She's patient."}, null),
            new Lore.Entry("motion", "She Was Listening", new String[]{
                "I never believed the camp stories. Then I put a tape in the PA panel. An old song, one my brother used to play in the car.\n\nOne of the times I played it, she came. Not near me. Thirty feet off, in the middle of the room, in plain sight.",
                "She didn't come for me. She just stood there and moved her head to the beat. A bit stiff, a bit jerky, like she was learning how. The lights pulsed along with the song like they were breathing.\n\nWhen the song ended she was gone. I played it again. She didn't come back. I think it's not about the song. I think it's about whether she wants to."}, null),
            new Lore.Entry("collective", "Why She Cries", new String[]{
                "Everyone in the Collective hears the crying. Every quarter of an hour, give or take, from somewhere you can't quite place.\n\nPeople say it's her. I'm not so sure. I've heard it while she was standing in front of me, quite still, not making a sound.",
                "And yet when somebody hits one of her pictures, the crying comes from right there. From the picture. From the wall around it.\n\nSo maybe it isn't her. Maybe it's whoever she was before. Or whoever is in the pictures with her, that we can't see."}, null),
            new Lore.Entry("poolrooms", "She Never Comes Here", new String[]{
                "In all my time in the pools I have never seen her. Not once. Nobody I've met has.\n\nTheory: she can't. Water. Or the light. Or the calm.",
                "Better theory: she doesn't need to. The pools keep people on their own. Nobody needs watching here, because nobody is going anywhere.\n\nShe only goes where people are still trying to leave. If you see her, it means you're still trying. Hold on to that."}, null),
            new Lore.Entry("level0", "The Two Faces", new String[]{
                "Something strange. Half the camps describe her one way: a long neck, a bird's body, plucked and grey, little folded stubs for wings, bird feet with long claws. A face sculpted out of a nightmare.\n\nThe other half describe her the old way: a woman, thin, long hair, a wide smile, pale eyes that glow in the dark.",
                "We used to argue about which was right. Then two of us saw her together, standing side by side. One saw the bird. One saw the woman.\n\nWhatever she is, she isn't one thing. She's whatever the building thinks you'll believe."}, null),
            new Lore.Entry("fisher_mill", "Momo's Bell", new String[]{
                "A small brass bell, found in the locked chest in her den. The tag on it reads: RING ONCE. NEVER TWICE.\n\nRing it once and she goes. Turns and walks away, whatever she was doing.",
                "Nobody I've spoken to knows what happens if you ring it twice. Several people know someone who tried.\n\nWard candles keep her at a distance. The bell sends her off. Neither of them makes her forget."}, null),
            new Lore.Entry("camp", "Child's Drawing", new String[]{
                "[Crayon on the back of a DSR form. A tall black scribble with a long neck and two big round eyes, holding hands with a small figure. Underneath, in a child's writing:]\n\nME AND THE TALL LADY. SHE WALKED ME TO THE DOOR.",
                "[On the other side, in an adult's hand:]\n\nFound in the camp by the red door, under a sleeping bag. The camp had been empty a week. No child has been reported with this camp.\n\nThe door it mentions is a stairwell door. The steel kind, that goes up. Back to Level 0."}, null),
            new Lore.Entry("level1", "She Doesn't Come Down Here", new String[]{
                "I've been in the car park two months. Smilers in the dark, workers in the scaffold, fog, heat. No Momo. Not a hair.\n\nA worker drew her in the dust once, on a car bonnet, with one finger. Long hair, long neck. Then it drew a line through her.",
                "I don't know if that means \"she's not allowed here\" or \"she was here and was stopped\" or \"she's coming.\"\n\nI've started sleeping in the stairwells. Halfway between floors, on the landings. It's the only place I sleep well."}, null),
            new Lore.Entry("level0", "Twelve Floors, Field Notes", new String[]{
                "Floors in the yellow rooms, as far as I've found them:\n\nThe bottom floors are cramped: offices, cubicles, partitions. The middle floors open out into halls and pillar rooms. Near the top, the ceilings rise until some rooms are three floors tall, with balconies looking down.",
                "Holes in the floor: step round them. They drop you to the floor below and that floor never has the same room under the hole twice.\n\nThe stairs between floors are rare. When you find one, mark it. You won't find it again from the other end."}, null),
            new Lore.Entry("level0", "Flickering Wallpaper", new String[]{
                "Some wallpaper flickers. Not the lights. The wallpaper. Like a television between channels.\n\nIf you press your hand on it, your hand goes through. If you walk into it, you're somewhere else.",
                "Every time I've gone through, I've come out in the car park: concrete, pillars, dead cars, the smell of oil.\n\nSomeone told me flickering wallpaper is where Level 0 is thinnest. Where the walls haven't finished deciding what they are."}, null),
            new Lore.Entry("level0", "The Stockrooms", new String[]{
                "Most of the yellow rooms are empty. But every so often a section is full of stockrooms: shelves, cardboard, supply boxes stacked to the ceiling.\n\nCrackers. Almond water. Batteries, if you're lucky. Wall chalk. Once, a flashlight with a fresh battery in it.",
                "Take what you need. Leave some for whoever comes next.\n\nThe boxes refill. Not while you watch. Come back in a few days and there'll be crackers again, and almond water, and once, in a box I emptied myself, a note in my own handwriting that said \"thank you.\""}, null),
            new Lore.Entry("level0", "The Basement Stairs", new String[]{
                "Some sections have a stairwell going down. Down is wrong. Down is a basement where the wallpaper has gone grey and stained and the carpet is wet all the way through.\n\nThe lights are fewer. Some don't work. Some work and you wish they didn't.",
                "Somebody painted arrows on the basement walls. They all point back to the stairs.\n\nThe ones that don't are older. Fainter. They point further in. I didn't follow them. I don't think whoever painted them came back to paint the new ones."}, null),
            new Lore.Entry("fisher_mill", "Fisher Flour Mill: A History", new String[]{
                "A brass plate by the mill's main stair: FISHER FLOUR MILL, EST. 1911.\n\nFifteen floors. Roller mills, purifiers, sifters, packing, bins, the drive floor at the top with its great wheels and belts.",
                "No Fisher family ever owned a mill like it, as far as anyone can find. The flour in the bins is real. It's very old.\n\nSomething happened here. The shift ledgers stop mid-shift, the last line written across the page diagonally. The asbestos doors are taped shut from the inside."}, null),
            new Lore.Entry("fisher_mill", "Disease Notice", new String[]{
                "NOTICE: FISHER MILL SICKNESS\n\nStaff spending long periods in the mill report shaking, coughing, a heaviness in the arms. Symptoms worsen near the taped asbestos doors.\n\nTreatment: old medicine, found in first-aid tins in the mill's offices. It tastes like chalk and copper. It works.",
                "Do not enter the taped areas without a respirator. Do not tear the tape. The tape is not to keep the air in.\n\nThe tape is not to keep the air in."}, null),
            new Lore.Entry("potholes", "The Lot at Night", new String[]{
                "There's no night in the Potholes. There's no day either. Just the lamps, the roof, the dust.\n\nBut the lamps go out in a wave sometimes, from one side of the lot to the other, and back. Like something very large walking across the roof.",
                "A dust storm is worse. You hear it first. Find a pothole, or better, an obelisk, and get inside.\n\nPeople who wait out a storm in the open say the dust has voices in it. Not words. Just the sound people make when they're trying to stay quiet."}, null),
            new Lore.Entry("level1", "The Smilers", new String[]{
                "In the car park, in the dark, in the blackouts: a smile. Just the smile. Teeth in a curve, floating at head height. Sometimes two eyes above them.\n\nThey don't come out in light. Keep a light. A flashlight, a glow stick, a road flare. Charge the flashlight at the outlets on the pillars.",
                "If the blackout catches you with no light: don't run. Smilers like running. Walk, slowly, with your hand on the wall, toward the nearest stairwell.\n\nIf one is right in front of you, close your eyes. They giggle when you can't see them. That's how you know where they are."}, null),
            new Lore.Entry("level1", "The Workers", new String[]{
                "In the Ouroboros sector the car park isn't finished. Scaffolds, half-poured floors, cement mixers. Workers in dusty overalls and yellow hard hats.\n\nThey have no faces. Just smoke where a face should be.",
                "They don't hurt anyone. They hammer, they saw, they weld. They carry things that aren't there and put them down where something will be.",
                "If you stand still long enough, they'll build around you. I watched a man do it on purpose once. When they'd finished he was standing in a new wall, with a door just his size, and he walked out of the car park through it and was never seen again."}, null),
            new Lore.Entry("level1", "Puddle Water", new String[]{
                "Don't drink the puddles. Everyone says it. Nobody listens, because the thirst in the car park is worse than anywhere.\n\nPuddle water makes you sick. A slow sickness: hydrolitis, the camp doctors call it. You feel full of water that isn't yours.",
                "Almond water fixes it. So does time. So does lying down in a stairwell and waiting.\n\nIn a heat spike the puddles steam. People say if you breathe the steam you hear what the water heard. Engines. Voices. A car door, very far away, slamming shut."}, null),
            new Lore.Entry("poolrooms", "The Slides", new String[]{
                "In the pools there are slides. Proper ones, like a waterpark, plastic and tile.\n\nThey don't go down. Not always. Some go up. You sit at the bottom and push off and slide upward, through the dark, and come out on a level of the pools you've never seen.",
                "The slides are the quickest way between the pool levels. They are also the only things in the pools that make a sound, a long wet rushing noise.\n\nIf you hear one when nobody's on it, someone has just arrived. Go and say hello. They'll be frightened."}, null),
            new Lore.Entry("motion", "Motion: Rules of the Town", new String[]{
                "Pinned to the noticeboard outside the fountain plaza:\n\n1. The siren wails once, at dusk. Go inside.\n2. When it stops, lock the door.\n3. Do not answer the door at night, even if it knocks politely.",
                "4. The milk vans have keys in them. Bring the van back.\n5. The castle keeps its gate shut by day. If you find it open, it is too late to be out. Do not stay for dinner.\n6. If one is standing on the hill looking at your house, do not look back. Bedrooms are upstairs for a reason."}, null),
            new Lore.Entry("motion", "The Castle on the Glass", new String[]{
                "North of the town in Motion there's a castle with nothing under it. Walk closer and you can see the mountain it stands on. It's glass. A path goes up round the outside.\n\nInside: a throne room, a great hall with long tables laid for a feast nobody eats.",
                "The feast is plastic. Everything in the castle is plastic, or painted wood, like a stage set.\n\nBut the chair at the head of the table is warm. And there's a name card at every place setting. They're names of people I've met in the backrooms. One of them is mine."}, null),
            new Lore.Entry("motion", "Cellars in the Hills", new String[]{
                "Some of the hills in Motion have doors in their sides. Wooden doors, round tops, like a hobbit house.\n\nBehind them: cellars. Preserves on shelves, barrels, a cold stone smell.",
                "This is where the Animations go in the day. Not every cellar. You can tell the ones they use: the jars are all empty and the floor is covered in little round holes, in pairs, as if someone had walked across it on two sharp sticks.",
                "The cellars they don't use are the safest places in Motion at night. Nobody knows why they don't use them. Maybe something else does."}, null),
            new Lore.Entry("collective", "The Plaza", new String[]{
                "Up the long stairs in the Collective, past the void, there's a plaza under an actual sky. Grey, flat, no sun, but a sky.\n\nTowers stand around it like drums on stalks. In the middle, a round pit, steps spiralling down to a grate.",
                "I lowered a lamp into the grate on a rope. Forty metres, sixty, eighty. The rope ran out. The lamp was still lit, far down, swinging.\n\nThen the lamp stopped swinging. Something below had taken hold of it, very gently, the way you'd take a cup somebody offered you."}, null),
            new Lore.Entry("camp", "How to Make a Camp", new String[]{
                "Pick a dead end. One way in is better than two.\n\nTripwire across the way in, with cans on it. A sleeping bag, a stash box, a light that doesn't need power: ember lamps, glow sticks, candles.",
                "Leave a note for the next person. Every camp in the backrooms has a note in it. That's the real rule. The tripwires are for the things. The notes are for us.\n\nWe're all walking the same halls. Somebody has to leave the lights on."}, null),
            new Lore.Entry("level0", "Counting the Lights", new String[]{
                "I decided to count the ceiling lights between two doorways. Forty-one. I went back to check and it was forty-three.\n\nI counted again, slower, touching each tile. Forty-one.",
                "The lights were the same. I was the one that was different, I think. I don't count in the open any more.\nI count in doorways, where there is only ever one number."}, null),
            new Lore.Entry("level0", "Room Index Cards", new String[]{
                "DSR FIELD STANDARD 4: every room entered must be carded. Name the room by its wallpaper and its dominant sound.\n\nExample: CHEVRON / TUBE BUZZ / 3 DOORS.",
                "Rooms are not to be re-carded. If a room you carded does not match its card on a second visit, do not correct the card.\n\nStart a second card. Staple them. File both."}, null),
            new Lore.Entry("level0", "The Hum, Taken to a Tuning Fork", new String[]{
                "Technician Osei brought a fork to Corridor 3 and struck it against the wall. The lights answered within a quarter tone.\n\nNothing in the walls is tuned to anything. Whatever sets the pitch is somewhere we haven't walked.",
                "Addendum: the pitch drifts upward about a semitone a year. Nobody has said what happens at the top of the scale.\nOsei has been asked to stop bringing the fork."}, null),
            new Lore.Entry("level0", "Carpet Wear Survey", new String[]{
                "The carpet is worn in lines. Narrow, straight, soft grey paths from doorway to doorway, in sections where nobody has been.\n\nWe measured one. It is shoulder-width. It bends round furniture that isn't there any more.",
                "The worn lines in a room always meet at one corner. Every room. A man in a dead room's corner, facing in.\nWe stopped measuring."}, null),
            new Lore.Entry("level0", "NOTICE: Wallpaper", new String[]{
                "NOTICE TO ALL PERSONNEL\n\nWallpaper is not to be peeled, scratched, written on or sampled.",
                "Where wallpaper has been removed, the wall beneath is the same wallpaper.\n\nWhere THAT has been removed, the wall is the same wallpaper.\nDo not remove the wallpaper."}, null),
            new Lore.Entry("level0", "A Stranger's Directions", new String[]{
                "She was standing in a doorway when I found her, and she gave me directions without being asked.\n\n\"Left at the third doorway. Under the humming one. Past the room with the chair. You'll know the room.\"",
                "I found the room with the chair. It was exactly where she said, and the chair was warm.\n\nI never saw her again, but I've told other people her directions. They work for them too. I don't know where they lead."}, null),
            new Lore.Entry("level0", "Switch Wiring Study", new String[]{
                "Of 112 wall switches tested in Section B, eleven turned a light on or off. We labelled these WORKING.\n\nThe remaining 101 did nothing, anywhere, at any time. They are not broken. They're drawn.",
                "Each working switch controls a light in the next room, never its own. If you flip one and hear nothing, walk into the next room.\nIt will be lit, and a small amount warmer."}, null),
            new Lore.Entry("level0", "Floor Seven: The Atrium", new String[]{
                "I walked out onto a balcony on the seventh floor and the room under me went down for four more.\n\nA woman had left a lamp on the edge. It was on, and its cord ran off into the air.",
                "I threw a cracker over the rail. I counted eleven before I heard it land, and what I heard was soft.\n\nIf you fall, you fall into carpet. People have walked away from it. They don't talk about the landing, only the long part before."}, null),
            new Lore.Entry("level0", "Memo: Stray Furniture", new String[]{
                "Furniture in Level 0 is found at angles. Desks half in walls. A sofa with one arm in the wallpaper.\n\nStaff are reminded: do not attempt to pull furniture free. The wall will not release it, and it is not the furniture that is stuck.",
                "It has been suggested the furniture was moved in before the walls were finished. Please do not circulate this suggestion.\nThe walls are finished. The walls were always finished."}, null),
            new Lore.Entry("level0", "Lost and Found Tag", new String[]{
                "A paper tag on a ring of keys, found on a desk in a dead room. Handwritten:\n\nKEYS. FOUND IN THE PLACE I LOST THEM. I did not lose them here.",
                "I have tried the keys on every door I've passed. They fit none.\n\nBut when I hold them, they're a little heavier every day. I think each door they don't fit is added to the ring."}, null),
            new Lore.Entry("level0", "Pitfall Safety Bulletin", new String[]{
                "SAFETY BULLETIN 22\n\nHoles in the floor: the ceiling of the floor beneath is cut open directly under each one.\n\nDo not jump after a dropped item. It has already landed, and you will land on top of it.",
                "A pitfall always lands you in a room you have not been in. Never one you have.\n\nIf you find yourself landing in a room you recognise, stop moving and tell someone. Do not say which room."}, null),
            new Lore.Entry("level0", "The Outlet That Moved", new String[]{
                "There was an outlet on the wall of my camp room at about waist height. I used it for three days.\n\nOn the fourth, it was shoulder height, and a little loose. I'd have bet my cracker ration it wasn't there at all, the day before.",
                "It shook when I leaned on the wall. I stopped leaning on the wall.\n\nSomething small was inside it. I could hear it breathing against the plastic. Please, if you find one that shakes, leave it alone."}, null),
            new Lore.Entry("level0", "Low Doorways", new String[]{
                "A quarter of the doorways in Level 0 are two blocks high instead of three. A tall man ducks.\n\nThe thing about the low ones is that the Bacteria do go through them, but they have to go down on their knees to do it, and they are slow and loud about it. Anything lower than that, they can't.",
                "Camp where there's a low doorway. Take the tall rooms to travel, the low rooms to sleep.\n\nStaff of the Department were told to carry this card. Most of us shrank an inch in the first year, and were relieved."}, null),
            new Lore.Entry("level0", "Crown Molding", new String[]{
                "The molding where the wall meets the ceiling, a plain white strip. I measured the width of it in different rooms.\n\nIt is exactly the width of my hand, in every room.",
                "I measured it with a ruler. Not my hand. The ruler said four and a half inches, every time.\n\nI'd hold my hand against it, and my hand was four and a half inches. Rooms don't fit hands. I have not told anyone this."}, null),
            new Lore.Entry("level0", "Things I Do Each Morning", new String[]{
                "(torn list, tacked inside a sleeping-bag camp)\n\n1. Check the exit. Same exit.\n2. Eat one cracker. Drink one almond water.\n3. Say my name aloud.",
                "4. Say my sister's name.\n5. Say what day it is, whether it is or not.\n6. Check the exit again.\n\nIf any of these feels wrong, don't do the rest. Pack up and move on."}, null),
            new Lore.Entry("poolrooms", "Lifeguard Schedule", new String[]{
                "POOL STAFF ROTA (laminated, pinned up by a chair on a tall white stand)\n\nOPEN: all hours. CLOSED: never.",
                "Chair 1: Jan. Chair 2: Jan. Chair 3: Jan.\n\nThere is one name on the rota, and the chairs are all occupied, by the same neat folded towel."}, null),
            new Lore.Entry("poolrooms", "Tile Count", new String[]{
                "The tiles in the white poolrooms are small, glossy, six inches square. I counted the tiles along one wall of a long hall.\n\nFour hundred and eight. I counted the opposite wall. Four hundred and eight.",
                "I counted the same wall a week later, after I had slept. Four hundred and nine.\n\nIt's the only thing in the whole place I've ever seen grow, and it was one tile."}, null),
            new Lore.Entry("poolrooms", "Water Temperature", new String[]{
                "A wall thermometer in the shallow pool reads 82 degrees. It has read 82 in every pool I've looked at.\n\nI had a pocket thermometer. It said 82.",
                "I put my hand in. It was the same temperature as my hand, which is not 82.\n\nThe water is whatever you are. That's why it's so easy to stay."}, null),
            new Lore.Entry("poolrooms", "Shower Timer", new String[]{
                "SHOWERS: PUSH BUTTON. WATER RUNS 30 SECONDS.\n\n(The button has been pushed so many times the paint's worn off. Someone has written under it, in dry marker:)",
                "It runs 30 seconds. Then a pause. Then it runs again, and the same drip repeats.\n\nDon't wait for it to finish. It doesn't finish. It's very nice, that's the problem."}, null),
            new Lore.Entry("poolrooms", "The Drain Is Not for You", new String[]{
                "NOTICE (on a white-tiled pillar near a large drain)\n\nDeep drains are for water only. Do not climb into a drain. Do not lower a rope into a drain.",
                "Do not shout into a drain.\n\nThe reason for that last one is not complicated. It shouts back, a half-second late, in your voice, and it's saying something you haven't said yet."}, null),
            new Lore.Entry("poolrooms", "Blue Levels", new String[]{
                "The deep poolrooms are a different blue: night blue, the colour of a screen that is off.\n\nYou can walk in the drowned halls if you keep to the pillars. The water between them is warm, and goes down farther than the light.",
                "Don't go in without someone holding the rope.\n\nPeople who go in don't scream. They go in slowly, and with their eyes open, and with a look like they've remembered something nice."}, null),
            new Lore.Entry("poolrooms", "A Note on the Slides", new String[]{
                "The long waterslides go up, as well as down, if you sit at the bottom and push.\n\nI've been up four times. Each time I came out onto a level I hadn't been on, and each time there was a towel waiting.",
                "The towels are always dry, always folded, always my size.\n\nThe fifth time, the towel had my name embroidered on the corner. I took the stairs down after that."}, null),
            new Lore.Entry("poolrooms", "Canal Diving Rules", new String[]{
                "RULES FOR THE CANALS (stencilled, peeling)\n\n1. No diving.\n2. No running.\n3. No holding your breath.",
                "(The third rule has been crossed out, and a second hand has written beside it:)\n\nYou'll want to. Don't. The air down there is fine. It's the other thing about it."}, null),
            new Lore.Entry("poolrooms", "Locker 14", new String[]{
                "A locker key on a wrist strap, found in a tiled changing room. The locker number is 14.\n\nInside Locker 14: a towel, a pair of goggles, a bag of chlorine tablets, and a paper note.",
                "The note says: \"If you've found this, take the goggles. The rest is yours too. I'm not coming back for it.\nI have been here so long that I am starting to feel at home, and that's why I'm leaving.\""}, null),
            new Lore.Entry("poolrooms", "The Clock Over the Pool", new String[]{
                "A large wall clock over a pool in the dark waterpark. The hands are stopped at 3:15.\n\nI wound it. I set it. It ran for a whole minute and then it was 3:15 again.",
                "At 3:15 the PA says: \"Adult swim.\" Nobody swims. It's a joke, I think, a good one.\n\nOr it's a request. Either way the pool is empty. Either way the water has just been disturbed."}, null),
            new Lore.Entry("poolrooms", "Lifebuoys", new String[]{
                "There's a lifebuoy on every pillar in the arched tunnels. White ring, red stripes, a coil of rope.\n\nI tied one to myself and walked a long channel. At the end the rope was pulled tight, and I looked back and it went on without me.",
                "I cut it. It didn't spring back.\n\nThe rope was still taut in my hand, pulled from the far end by something that had a very good grip, and wanted me to follow it down."}, null),
            new Lore.Entry("poolrooms", "Wrong Depth Markers", new String[]{
                "The depth markers along the pool's edge: 3 FT, 4 FT, 5 FT, 6 FT.\n\nI walked in. It's 3 feet at 3 FT. It's 4 feet at 4 FT. It's 5 feet at 5 FT.",
                "At 6 FT I stopped. The marker said 6.\n\nThe water was up to my ankles. I'm telling you it's not a trick of the light. The markers weren't lying. The pool was."}, null),
            new Lore.Entry("poolrooms", "Echo Study", new String[]{
                "DSR acoustics, Pool Hall A. A clap is returned in 1.4 seconds. In Pool Hall B, 0.2 seconds. In the arched tunnels, never.\n\nIn the shaft rooms, it returns before you clap.",
                "Do not clap in the shaft rooms. We did. It was a very small sound and the first one came, by our log, a measurable moment before our hands met.\n\nSomeone on the other side wanted very much to be heard."}, null),
            new Lore.Entry("poolrooms", "Towels", new String[]{
                "There are towels in every changing room. Fresh, folded, white. A stack of ten.\n\nI took one. I took it away and it was a little damp when I got to camp. In the morning there was one more at the foot of my bag.",
                "I counted my towels. Nine. I went to the changing room. The stack was ten.\n\nI don't know whose I took. I think of them as a loan."}, null),
            new Lore.Entry("poolrooms", "Manhole Cover", new String[]{
                "At the top of the long ladder on the first white level, there's a round metal manhole cover set into the ceiling.\n\nOn the underside: stamped letters, HOLLINS ST. WATER BOARD.",
                "It lifts. You come up through a floor, into a dry room with carpet, and the light there buzzes.\n\nI stood a long time with my hand on the rim of the hole, smelling chlorine on my sleeves. It's a comfort that the way out is so ordinary. It's also the worst part."}, null),
            new Lore.Entry("level1", "Sector Names", new String[]{
                "Painted on the wall by a stairwell: AQUILA SECTOR. It was on a plate, riveted, years old.\n\nSomeone had scratched under it: \"That is what the sign says. It is not what this is called.\"",
                "We have heard four other names for this garage, from four different people. All four are certain.\n\nWe use Aquila because it was written down first."}, null),
            new Lore.Entry("level1", "Pillar Letters", new String[]{
                "Each pillar has a letter painted on it: A, B, C or D, in white, a foot high.\n\nA is on the lowest floor. D is the top. Climbing from A to D I counted 61 steps up. Coming down from D to A, 59.",
                "Two steps is not much. It's what I notice about it. Somebody leaves two steps behind, every time.\n\nIf you ever find a pillar lettered E, do not mention it to anyone. Just go back down."}, null),
            new Lore.Entry("level1", "Heat Notice", new String[]{
                "NOTICE: ELEVATED TEMPERATURE\n\nDuring heat events the garage can reach 50 degrees for up to ninety seconds. Drink before it starts. Do not touch metal.",
                "Cars are the worst. The alloy takes the heat and keeps it. Someone leaned on a bonnet in a spike and left a print of her hand on it.\n\nIt's still there. When the spike comes, it glows."}, null),
            new Lore.Entry("level1", "Blackout Procedure", new String[]{
                "When the lights go out, remain where you are. Do not run. Do not turn on a flashlight until the count of thirty.\n\nHold something solid. A pillar. A pipe. A car.",
                "The count of thirty is not for the dark. It's for the Smilers. They find the first light, and anything standing next to it.\n\nCount aloud, quietly. Not to the end. Stop at twenty-nine, and wait."}, null),
            new Lore.Entry("level1", "Scrap Alloy", new String[]{
                "The cars are not any metal we know. We scraped a bonnet, got twelve grams of it, and the lab hasn't called it back.\n\nIt rings if you tap it. Not a car ring: a bell ring. Very clean, very long.",
                "The alloy is warm in the middle of a cold spell. It is cold in the middle of a hot one.\n\nIt does the opposite. We'd call that a joke, if there were anyone else here to laugh."}, null),
            new Lore.Entry("level1", "Ticket Stub", new String[]{
                "A paper ticket, found in the ashtray of a dead car. Printed:\n\nENTRY 06:12. LEVEL: ?",
                "There is no pay machine on any floor that takes this ticket. I have looked. There's a barrier at the top of every ramp, and it's always up.\n\nBut the stub is stamped with today's date. Every day I've picked it up. It has been today for a long time."}, null),
            new Lore.Entry("level1", "Pay Station", new String[]{
                "On the second floor, a pay station: a grey metal box with a screen and a slot for coins. It was lit.\n\nThe screen said: AMOUNT DUE: 1 CRACKER.",
                "I put one in the slot. It went through. The screen said: THANK YOU. DRIVE SAFELY.\n\nOut of the dark behind me, a long way off, an engine turned over. Just once. And then it stopped, as if it was satisfied."}, null),
            new Lore.Entry("level1", "Hydrolitis", new String[]{
                "MEDICAL NOTE\n\nPuddle water in the garage tastes of copper and coins. It satisfies thirst. It satisfies it too well.",
                "Hydrolitis: the condition where the body stops asking for water. You feel full. You go on being full while the body dries out.\n\nIf you have drunk from a puddle, drink almond water as well. Not instead. As well."}, null),
            new Lore.Entry("level1", "Fire Alarm Pulls", new String[]{
                "Red alarm pulls on pillars on every floor. Do not pull them.\n\nI know what you're thinking. I thought it too. It's an alarm, nothing could be worse than a loud noise in a dead place.",
                "The Smilers come to the alarm. In the time it takes to run to the stairs, they come in fives and sixes, and they're very fast.\n\nI pulled one. Somebody else is alive because I did. Please don't ask me about that."}, null),
            new Lore.Entry("level1", "How Thirsty", new String[]{
                "My thirst here is faster than it ought to be. Mostly one drink every twelve seconds, if I'm counting, and I am.\n\nIt's worse in fog, much worse in the heat. In the full heat I was thirsty before I'd put the bottle down.",
                "Keep almond water on you. If you're alone, ration it by floor: the first on A, the second on B.\n\nThe thing I keep thinking is: who set the rate? Somebody must have, deliberately, to the second."}, null),
            new Lore.Entry("level1", "Key Fob", new String[]{
                "A black key fob on the dashboard of a car with no doors. The button on it clicks.\n\nI pressed it. Somewhere, a car went beep-beep. Not near. Not far. Just somewhere on the floor.",
                "I followed the beeps for twenty minutes. At the end there was a car, flat, grey, perfectly clean.\nIts boot was open. Inside, in the boot: a child's seat, empty. Buckled in."}, null),
            new Lore.Entry("level1", "Visiting the Fabled Sector", new String[]{
                "It is rare, and it is behind a wall. Wooden planks, ochre plaster, a gate with no handle.\n\nYou knock. If anyone's there, they open a slot in the door and look at your hands. They are looking for almond water. They're looking for burns.",
                "If your hands are clean they let you in. The rule inside is: no running, no shouting, no lying about what you've seen.\n\nI stayed three days. The food is bad. I have never felt so safe in my life, and I left on the fourth because it was starting to feel like the only safe place."}, null),
            new Lore.Entry("level1", "Stairs", new String[]{
                "The stairs between floors turn back on themselves in the middle. You can see the landing above and below at the same time.\n\nI took them up thirty times in a row, to see if I'd get dizzy. I didn't. But I got to the top and it was the second floor again.",
                "The stairs are the only part of the garage that will let you sit and think. If you're feeling hunted, sit on a landing.\n\nThe landing is one place the Smilers don't like to wait. I don't know why. I try not to."}, null),
            new Lore.Entry("level1", "Charging Outlets", new String[]{
                "There are outlets on the pillars. They work. The power doesn't flicker, and it never trips.\n\nI charged my flashlight at one for an hour and a half. It was warm and full, and the outlet was cold. It wasn't pulling from the wall.",
                "I put my hand over the socket and felt a very faint breath going in, not out.\n\nSomeone, somewhere, was being drained a bit. I'd like it to be the building. I'm going to keep thinking it's the building."}, null),
            new Lore.Entry("level1", "Gothic Sector: A Visitor's Account", new String[]{
                "Behind a doorway I'd passed ten times, the garage turned into a cathedral. Round columns, vaulted ceilings, a floor of dark stone.\n\nThe walls had been arched and then filled in. The arches were still there, bricked up, smooth, with the grain of the mortar showing.",
                "I put my ear to one. There was a congregation in there. I could hear the pews creak, and a whisper of a response.\n\nI went round it. I'm not certain there was an in."}, null),
            new Lore.Entry("level1", "Gild Sector: The Warehouse", new String[]{
                "A sector of grey racking and cold light. Boxes on shelves to the ceiling, all labelled, none with a word I knew.\n\nThe Gild is where the garage keeps what it doesn't need. A whole floor of spares.",
                "I found a shelf of nothing but steering wheels. Row on row. Each one a different size.\n\nOne of them was the right size for me. I held it, and for a second I knew exactly where I was driving."}, null),
            new Lore.Entry("fisher_mill", "Shift Ledger: Rolling Floor", new String[]{
                "FISHER FLOUR MILL. ROLLING FLOOR, 2ND SHIFT.\n\nRolls checked 6:00, 8:00, 10:00. Grind steady. Hands: 11 present, 11 working. Flour 41 sacks.",
                "Rolls checked 12:00. Grind steady. Hands: 12 present.\n\n(There is no twelfth name in the hand column. The twelve is written large and sure, in a different ink.)"}, null),
            new Lore.Entry("fisher_mill", "Boiler Room Notes", new String[]{
                "The boiler is cold and has been for decades, but the gauge reads 90 pounds. I rapped the glass. It dropped to nothing, then climbed back.\n\nThere's a handwritten tag on the valve: DO NOT RELIEVE. HE IS ASLEEP.",
                "I didn't relieve it. I don't know who \"he\" is and I don't think it's a person.\n\nIf you hear the boiler tick, as if cooling, tiptoe. It's a way of breathing out."}, null),
            new Lore.Entry("fisher_mill", "Roller Maintenance", new String[]{
                "MAINTENANCE CARD: ROLLER STAND 14\n\nAdjust gap weekly. Oil bearings. Check for foreign matter between rolls.",
                "Foreign matter this week: one button, one tooth, a child's mitten, a wedding ring, flour.\n\nThe rolls were still turning, softly, and they didn't have a motor. We put the items in an envelope and left it."}, null),
            new Lore.Entry("fisher_mill", "The Sifter Floor", new String[]{
                "The sifters are tall wooden boxes on the twelfth floor, hanging from the ceiling on rods. They sway, a little, on their own.\n\nIn each of them, a sieve of silk. And in each sieve, a very fine, very white powder that isn't flour.",
                "It doesn't smell. It doesn't taste of anything. It piles up in a corner as if from a long time of sifting, and the corner has a footprint in it.\n\nA child's. Walking toward the sifter."}, null),
            new Lore.Entry("fisher_mill", "Canteen Menu", new String[]{
                "FISHER FLOUR MILL CANTEEN, WEEK OF 3RD\n\nMon: bread, dripping, tea. Tue: bread, cheese, tea. Wed: bread, tea.",
                "Thu: bread. Fri: tea.\nSat: the same as the rest of us.\nSun: (a blank line, then, in pencil) WE WERE NEVER ASKED."}, null),
            new Lore.Entry("fisher_mill", "Safety Poster", new String[]{
                "A poster, tin, riveted to the wall by the main stair.\n\nKEEP YOUR HANDS FROM THE ROLLS. KEEP YOUR HAIR UNDER YOUR CAP. KEEP YOUR EYES ON YOUR WORK.",
                "Below, in smaller print: IF YOU HEAR YOUR NAME CALLED FROM THE DRIVE FLOOR, DO NOT ANSWER. THE DRIVE FLOOR IS LOCKED.\n\nI read it twice. I'd been hearing my name for an hour and I hadn't known what the sound was."}, null),
            new Lore.Entry("fisher_mill", "Union Notice", new String[]{
                "NOTICE TO ALL HANDS\n\nThe management regrets that the wages for the month cannot be paid in coin.",
                "They will be paid in kind.\n\nBelow, in pen, in a different hand: the kind is on the drive floor, and so is the management."}, null),
            new Lore.Entry("fisher_mill", "Boarded Windows", new String[]{
                "The windows are boarded from inside. That's the first thing you see: every pane, floor after floor, nailed over with planks.\n\nThe planks are wet on the outside. I mean wet from the outside: someone, or something, has been leaning on them in the rain.",
                "I levered a plank. A grey light fell in on a white yard, a gate, a wall. There was no one in it.\n\nI put the plank back. The nails went in easily, into the same holes. It had been done many times before."}, null),
            new Lore.Entry("fisher_mill", "Flooded Basement Log", new String[]{
                "Flooded basement, second level. Water to the knee, black and still. Light goes in about a yard and stops.\n\nThere are pipes along the roof that drip steadily in a rhythm. Count it and you find it isn't random: it's the same twelve beats.",
                "Tap along and the water answers at the end of the room. Very faintly, a flat, even tapping, back.\n\nI stopped when it started tapping on its own, between my beats."}, null),
            new Lore.Entry("fisher_mill", "A Lunch Pail", new String[]{
                "A tin lunch pail on a rail by a stairwell. Open. Inside: a heel of bread, a folded cloth, a sealed envelope.\n\nThe envelope is addressed in a young hand: TO MY FATHER, MR FISHER, THE DRIVE FLOOR.",
                "I didn't open it. I left it where it was.\n\nWhen I came back in the morning, the envelope had gone, and the lunch pail was full and warm."}, null),
            new Lore.Entry("fisher_mill", "Drive Floor", new String[]{
                "The top floor is the drive floor: giant wheels and belts, thirty feet across, in the dark. They don't turn. You can feel they want to.\n\nThe belts hang in the air, tight, going down through the floors, to every roller in the mill.",
                "This is how all of it works, from the one place. It's powered by a single big wheel, and one idea.\n\nNobody's ever found the idea. That's what the drive floor is for."}, null),
            new Lore.Entry("fisher_mill", "Taped Doors: Second Inspection", new String[]{
                "The asbestos doors, taped from the inside. DSR inspected them again today.\n\nThe tape has moved. It had been pasted over the seam on the left. Now it's over the seam on the right.",
                "The tape is on the inside. We have to ask who has been in there. Whoever it is, they're keeping the door shut against us, and they're taking care of it, as one takes care of a thing one is proud of.\n\nRecommendation: leave it."}, null),
            new Lore.Entry("fisher_mill", "A Dust Respirator", new String[]{
                "Rusted chest. Inside: a canvas dust respirator, still in its paper. The paper says: ISSUED TO ALL HANDS. WEAR AT ALL TIMES.\n\nI wore it for an hour in the basement. The shaking stopped. I felt, if I'm honest, less like I was being thought about.",
                "I think it's not the mask. I think it's the idea of the mask: someone cared enough to hand them out.\n\nWhen I took it off in the daylight of the stairwell, the shaking started again. I've put it back on."}, null),
            new Lore.Entry("fisher_mill", "Ward Candle: How It Burns", new String[]{
                "A Ward Candle burns without smoke. The flame is white at the tip, and it doesn't flicker when you walk.\n\nIt will keep something small and angry out of the circle of light, for about as long as you can stand to look at it.",
                "The wax is grey. When the candle burns down there's a small leftover knot in the dish, the shape of a closed fist.\n\nI keep them. I think the fists are counting something. I don't know what."}, null),
            new Lore.Entry("fisher_mill", "Heartbeat in the Mud", new String[]{
                "In the muddy basement, a sound. Slow, wet, patient. Like a heartbeat heard through a wall.\n\nIt comes from a low white shape in the corner, spread out, wide as a table. It rises when I step close, and falls when I step back.",
                "I stood next to it for ten minutes. It matched my pulse after the first few, so I changed my breathing.\n\nIt matched that too. Politely. I'm still wondering who's matching whom."}, null),
            new Lore.Entry("potholes", "Pothole Depth Probe", new String[]{
                "We lowered a weighted line into the nearest pothole. Four hundred feet of it. It went slack at three hundred and ten.\n\nWe pulled it up. The weight was gone. The line had been cut cleanly, and the end was wet.",
                "Potholes are not holes in the ground. They are holes in the idea of ground.\n\nWe recommend not throwing things into them. Please. They are not hungry. They are just very, very good at keeping what they're given."}, null),
            new Lore.Entry("potholes", "Obelisk Heights", new String[]{
                "OBELISK SURVEY, SHEET 2\n\nHeights measured by theodolite: 38, 51, 54, 62, 77, 140, 190 feet. Widths vary.\n\nOf the first hundred measured, one in ten was hollow.",
                "We have not found two obelisks of the same dimensions. We have found two that, from certain angles, are the same person's.\n\n(Note by Brandt: \"That isn't scientific. I know. Leave it in.\")"}, null),
            new Lore.Entry("potholes", "The Ladders", new String[]{
                "The hollow obelisks have iron ladders on the inside, bolted in, bright with use. The rungs are worn smooth in the middle.\n\nSomeone has been going up and down these ladders for a very long time.",
                "I climbed one. Forty rungs. At the top: a small round room with a window slit and a stone bench.\n\nThe bench was warm. I sat for a while. I wanted to stay. I took the ladder down because the ladder was so inviting."}, null),
            new Lore.Entry("potholes", "Wayfinding Shard", new String[]{
                "A fragment of grey glass the size of a thumb. Held up to the light it points: a very faint blue arrow floats inside it.\n\nIt points to the nearest manhole out, whichever way you turn.",
                "It doesn't point to home. I tried. It doesn't point anywhere else I tried, either.\n\nA shard is, I decided, a form of kindness. I'm not sure whose."}, null),
            new Lore.Entry("potholes", "Humming Stone", new String[]{
                "A stone in the shape of an egg, found in a shrine room. It hums one note, constant, below hearing and above feeling.\n\nIf you hold it, you stop being afraid of the dust. If you put it down, you remember being afraid.",
                "It hums louder near other stones. A pair of them, set a few yards apart, make a chord.\n\nIt is a terrible comfort. When the chord resolves, the walls move a little closer in."}, null),
            new Lore.Entry("potholes", "Stillwater Vial", new String[]{
                "A vial of water that doesn't move. You can shake it: the water stays level. You can tip it: it stays level.\n\nIt cures a fever, a cut, a mood. It does not cure sadness, but makes it lighter to carry.",
                "I drank the vial. It was the quietest I have ever felt.\n\nWhen it was gone I was sitting very still, and it took me a long time to stand up. I walked in a straight line until the dark."}, null),
            new Lore.Entry("potholes", "Hollow Feather", new String[]{
                "A white feather as long as an arm, perfectly hollow. It weighs nothing at all.\n\nIf you drop it, it doesn't fall: it drifts upward, tilting, until it hits the roof, and then it stays there, held.",
                "There are hundreds of them under the roof of the lot, in drifts, in the dark. They were dropped by hundreds of people.\n\nI put mine up there last month. I still know which one it is."}, null),
            new Lore.Entry("potholes", "Sodium Ember", new String[]{
                "A coal that burns orange-white and does not consume itself. It gives off a flat hot light, like a sodium street lamp.\n\nI've held one in my bare hand and I wasn't burned. It was the most comfortable thing I've ever held.",
                "It makes the dust storm part around you. In a storm, hold one up and the dust goes away in a ring.\n\nDon't hold it too long. It makes you want to go back to a street you used to live on."}, null),
            new Lore.Entry("potholes", "Storm Warning", new String[]{
                "A STORM'S COMING. YOU'LL KNOW BY THE LIGHT. IT GOES FLAT AND BROWN.\n\nFour hundred and twenty blocks thick, they say, and quick: twenty-five a second.",
                "There is nothing to do against it but be inside something. An obelisk, a pillar's lee, a pothole if you've nerve.\n\nI was caught in one. I lay down with my head on my arms. The dust sang through my sleeves. It said a word, a ringing syllable, over and over, and I'm afraid I know what it was."}, null),
            new Lore.Entry("potholes", "The Lamps", new String[]{
                "The lamps in the lot are sodium: orange, buzzing, on tall poles. There's one every thirty yards.\n\nThey don't light the floor. They light a circle, and the dark stands at the edge of it, waiting.",
                "When the lamps go out in a wave, from one side to the other, stay where you are. Don't walk toward the dark.\n\nThe wave comes back. The thing that walked across the roof turns round at the far wall, and it passes over again."}, null),
            new Lore.Entry("potholes", "How High Is the Roof", new String[]{
                "The roof is fifty blocks above the floor. We know because we measured it with a kite.\n\nThe kite went up to forty-nine and touched. It spun, caught on something, and was pulled up flat against the dark and held there.",
                "We let go of the string. Someone had taken it.\n\nAt night a person came down the string, very lightly, sweeping the dust, and put the kite back in my hand, folded."}, null),
            new Lore.Entry("potholes", "Pillars at Twenty", new String[]{
                "Pillars of concrete, four by four, about every twenty blocks. They go up into the dark, and there's no knowing where they join the roof.\n\nPainted on the base of each, a number. I recorded eight hundred of them. The numbers go up, and they go up, and they do not repeat.",
                "I tried to find number one. I walked for eleven days. The numbers kept going down in the direction I walked, but the pillars were always getting bigger.\n\nI think one is a very long way away. I think it's the size of a city."}, null),
            new Lore.Entry("potholes", "Classified: Facility Access", new String[]{
                "CLASSIFIED. DSR EYES ONLY.\n\nThe classified facility is accessed through hollow obelisks of height 77 feet or more. There is a steel door at the bottom, painted yellow.",
                "Staff must not remove research from the site. Staff must not remove themselves from the site, except by authorised route.\n\n(Handwritten: \"The site's authorised route is the way we came. The way we came is gone.\")"}, null),
            new Lore.Entry("potholes", "Strange Rooms", new String[]{
                "Inside some obelisks: rooms with no purpose. A shrine of stacked stones. A room whose walls are covered in glyphs, in a hand like a child's.\n\nA room that's upside down: the furniture is stuck to the ceiling and the floor is plaster. A room full of embers, glowing, quiet.",
                "I stayed in the ember room for a day. The embers were pleasant. They gave off a smell I knew from childhood.\n\nI came out reluctantly. It wasn't until later I realised the embers had been in the shape of a house."}, null),
            new Lore.Entry("potholes", "Sanity Drain", new String[]{
                "Measured sanity loss in the open Potholes is 0.2 a second. Not fast. A long afternoon will do it.\n\nIt's lower in an obelisk, much lower in a shrine room, lowest by a lit lamp.",
                "It's no use fighting it. You have to have things around you that tell you who you are.\n\nI carry a photograph. It's a photograph of someone I don't remember. That's good enough."}, null),
            new Lore.Entry("potholes", "The Stair-Shaft", new String[]{
                "There's a concrete stair-shaft on the asphalt in one place, alone. A square hatch with a rail and a door, going down.\n\nIt goes down a flight, and a flight, and a flight. I counted to three hundred steps and my light had stopped reaching the walls.",
                "I came back up. I wasn't followed. Something down there simply hadn't noticed me yet.\n\nI wrote down where the shaft was and then I burned the note. Some places want a map you can't have."}, null),
            new Lore.Entry("motion", "The Town Plan", new String[]{
                "A folded plan of the town, found in a letterbox. A street grid, eight by eight, with a plaza in the middle and a castle in the north-east.\n\nStreets named for months. Houses numbered, but only one side of the street: the other side is hills.",
                "The plan is accurate. I walked it end to end. Everything is exactly where it says, down to the lamp-posts.\n\nThe only thing it doesn't show is me. I was standing on the corner of May and Fifth, and the plan, I swear, had been drawn for a person with a different name."}, null),
            new Lore.Entry("motion", "The Siren", new String[]{
                "At dusk the siren: one long note, rising, falling away. It comes from the poles at the corners of the plaza.\n\nYou have until it finishes to get indoors.",
                "By the time the last of it dies, the streets are empty. The houses all have a light on in an upstairs window.\n\nI have been in town at night exactly once. The light in my window was on when I came down the stairs, and it was not my lamp."}, null),
            new Lore.Entry("motion", "Calliope", new String[]{
                "By day, the steam calliope plays in the plaza: three or four tunes on a loop, bright, a little flat.\n\nI stood by it for two hours with a pencil and wrote down the tunes. They don't repeat in an order I could find.",
                "The order is the order I would have chosen. Every time, the very next tune was the one I'd been wanting.\n\nI don't know what to feel about that. I kept standing there. It played one more, and then, politely, nothing."}, null),
            new Lore.Entry("motion", "The Fountain in the Plaza", new String[]{
                "The plaza fountain runs Almond Water. A bronze figure holds a jug, and the jug pours into a wide basin.\n\nIt isn't free. You'd think it was free. But the basin has coins in it, and a note in a small hand: \"Leave what you'd want found.\"",
                "I dropped in a cracker. I felt very silly.\n\nAt night I looked out and the basin was full of crackers. Hundreds. And a woman in the plaza was stacking them in rows, with her back to me."}, null),
            new Lore.Entry("motion", "Billboard", new String[]{
                "A billboard at the town's edge: a smiling family, a big car, a white road. The headline: WE'RE ALL GOING SOMEWHERE.\n\nThe family is faded. The sun's been on it for a hundred years, though the sun has never been the sun here.",
                "Up close, the people have no features. Just smiles painted in a row, on four ovals.\n\nI turned round to check the road behind me. It was the road in the picture, and I could see the big car in the distance, coming."}, null),
            new Lore.Entry("motion", "Milk Vans", new String[]{
                "Cream-coloured milk vans in the streets. Full size, engines off, doors shut. Bottles in the crates, gone sour.\n\nOn the side: THE DAY'S BEST, DELIVERED.",
                "You can't drive them. I tried. They don't turn over, and the doors, when they open, open on a back seat full of fresh straw.\n\nOne morning I counted fourteen vans. The next morning, eleven. I don't know who needs the milk."}, null),
            new Lore.Entry("motion", "House Rules", new String[]{
                "A framed sampler in a front hall. Cross-stitch, red on cream:\n\nIN BY DARK. OUT BY LIGHT. EAT WHAT YOU'RE GIVEN. NEVER WATCH THE WINDOWS.",
                "Below, a second line, in a different thread, lower down, not framed:\n\nAND DON'T ASK WHO LIVES UP THE STAIRS."}, null),
            new Lore.Entry("motion", "Gate Guards", new String[]{
                "Two Robo-Men stand at the castle gate by day, in tin plate, with a lamp for a head and no eyes.\n\nYou can walk up to nine feet. At nine feet, one raises a hand. That's the warning. Stop where you are.",
                "A heartbeat, a count of fifty, and it hits. It hits hard.\n\nAt night they stand down. The gate goes up. I'd go in by night, if the night weren't what it is."}, null),
            new Lore.Entry("motion", "The Animated King", new String[]{
                "In the throne room the King sits in front of the throne, not on it. He's a cartoon: a smiling round thing with a crown that doesn't quite sit.\n\nHe's very polite. He asks if you'd like to play a game. I said yes. I regret it, but I'd do it again.",
                "There are three rooms to the game. I won't say what's in them. You can't lose and walk away.\n\nHe is not cruel. When it's over he says \"good game\" in a voice like a child's. That's the part that I can't forget."}, null),
            new Lore.Entry("motion", "Deathmoths", new String[]{
                "At night, pale moths the size of a cat come for the lights. They're males. We don't know what that means, only that someone said it first.\n\nThey go for whatever's brightest: the plaza lamp, your flashlight, a candle, your face.",
                "Put your light out and they go. They'd rather not stay.\n\nThey leave a dust on whatever they touch. It's grey and fine. I've seen the dust in my hair for a week."}, null),
            new Lore.Entry("motion", "Clay Weather", new String[]{
                "Some mornings it rains clay. Soft pink-grey flakes, like sleet that's forgotten what it is, falling very slowly and doing no harm.\n\nIt makes the town look new-made. Good days, we call them.",
                "They smell like a potter's shed. Children, if there were children, would make things from them.\n\nI made a small figure of someone. It was dry by noon and I put it on a sill. In the evening, it was facing out."}, null),
            new Lore.Entry("motion", "Snowstos", new String[]{
                "The other weather. A warning first: the light goes the colour of milk, and a cold wind runs down the street ahead of it.\n\nThen, snow of a kind. Large, slow, grey-white, drifting. It makes you heavy. It makes you sick. It makes you cold in your bones.",
                "Under a roof, you're fine. Out in the open, it'll take your legs.\n\nIt doesn't settle. It falls and it's gone, but it takes the cold with it, and brings it round again on the next gust. I was ill three days after."}, null),
            new Lore.Entry("motion", "The Hole in the Hill", new String[]{
                "In the outer hills, a vast round crater, terraced, with houses sunk into its slopes. The rings steepen into a shaft.\n\nNobody I've met has been down it on purpose. I hadn't. I stood at the rim and it was so quiet. I leaned.",
                "The sky at the bottom is the sky of somewhere else. It's brighter. It's the blue of a good day.\n\nThey say if you fall far enough, you wake up in a field and the wind is on your face and nothing, at all, wants you."}, null),
            new Lore.Entry("motion", "The Funhouse", new String[]{
                "Under the mountain, below the castle, a funhouse: mirrors, a spinning tunnel, a room of balls, a crawl space, a hall of long arches.\n\nYou find it by a ladder. You go down, and the music stops, and the grin on the sign above the first door gets wider.",
                "There's a studio at the centre: a miniature of the town on a table, perfect, to scale. Little houses, little lamp-posts, a little castle.\n\nI leaned in to see the little plaza. There was a little figure on the steps, looking up at me. It was waving."}, null),
            new Lore.Entry("motion", "The Tin Whistle", new String[]{
                "A tin whistle, left on the arm of a bench in the plaza. Cheap, dented, warm from a pocket.\n\nI blew it. It played one note, the town's note, the one the siren falls to.",
                "Every curtain on the street moved, one after another, very gently, as though someone had turned to look.\n\nI put it down and left it. When I came back it was on the other arm of the bench, and a little warmer."}, null),
            new Lore.Entry("dreamworld", "DSR: Observations, First Visit", new String[]{
                "DSR SURVEY, DAY 1. Fixed daylight. No weather. No sky body visible. Shadows fall at about ten in the morning, from nowhere.\n\nNo fauna. No birds. No insects. No sound but a far-off chime every half minute or so.",
                "Sanity: stable. Mood: improved. Appetite: normal. Sleep: not required.\n\nRecommend immediate quarantine of the area until the cause of the improvement is understood. (Signed Hale. Underlined: improvement.)"}, null),
            new Lore.Entry("dreamworld", "Village Hills", new String[]{
                "Soft green hills with cream houses on them. Red-tiled roofs. A road that goes up over each hill and down the other side.\n\nThe houses are unlocked. Inside, nothing: a table, a window, a chair that's been pushed back as if someone's just got up.",
                "I sat in the chair. It was the right height. Through the window, the same hill I'd just come over, and the road.\n\nI don't know how long I sat. When I stood, my legs were stiff, and the light was just the same."}, null),
            new Lore.Entry("dreamworld", "The Slits", new String[]{
                "A slit is a gap in a wall, one block wide, in a wall three blocks thick. You find them at the ends of things: a hill, a platform, a corridor.\n\nYou go through sideways. It's tight, and the stone is cool and smooth, and then you're somewhere else.",
                "There's no door, no handle, no light. Just a gap that's there when you need to leave.\n\nI came back and looked for the one I'd used. It had gone. The wall was whole, as though it had never been anything else."}, null),
            new Lore.Entry("dreamworld", "Sky Platform", new String[]{
                "A long white platform in the sky with no edge rail. Blue on every side, down as well as up.\n\nIt's very wide. A person who's lost can walk for an hour and still not see the end. At the end, a slit.",
                "If you fall off, you don't die. You land somewhere gentler, in grass, with a headache.\n\nFourteen people fell, in our group. Fourteen woke up in fourteen different places. We all felt the same: it was a mercy, and a little insulting."}, null),
            new Lore.Entry("dreamworld", "The Cornflower Corridor", new String[]{
                "A long corridor of white plaster with blue trim, and one tall window after another down its length, with white curtains lifting.\n\nA breeze blows through it, always from behind you, so you walk with it, never against.",
                "I walked it for a day. It was the happiest I'd been.\n\nAt the end of it was a wooden room with a table. On the table: a bowl of cornflowers, fresh. I counted the petals. I'd rather not say."}, null),
            new Lore.Entry("dreamworld", "Lonely Houses", new String[]{
                "A flat plain of short grass with houses standing on it a long way apart. Each has a single lit window.\n\nYou walk toward one and it doesn't get closer until you stop looking. Then it's just there, on the other side of the lawn.",
                "I knocked. The door opened on its own and a very kind voice said \"Come in,\" from a room I hadn't seen.\n\nIt was dark inside. I'm told that's where the loneliness comes from: it isn't theirs. It's ours."}, null),
            new Lore.Entry("dreamworld", "The Poppy Line", new String[]{
                "A single line of red poppies, running dead straight from one side of the world to the other. Either side: short green grass.\n\nThe line is a block wide. I followed it for eleven hours. It was the best walk of my life.",
                "It never bends. It never gets thinner. The poppies are all open, all facing the same way, all at the same height.\n\nAt the end, a slit. I didn't go through. I turned round and walked back along it, all eleven hours, to see if it was as good the second time. It was."}, null),
            new Lore.Entry("dreamworld", "Overgrown Halls", new String[]{
                "Great halls of stone, grown over with moss and ivy and small white flowers. The roofs are gone. Light falls through in long bars.\n\nEverything is damp and soft. There are stairs that go up to nothing and arches that open on more arches.",
                "I found a book on a stone shelf, wet, unreadable. I put it back and the shelf closed over it, softly, like a mouth.\n\nI like these halls the best. I don't want to say why."}, null),
            new Lore.Entry("dreamworld", "Wind Farm City", new String[]{
                "A city of tall white turbines, turning slowly. Hundreds, standing between low white buildings, in neat rows.\n\nThe wind is steady. The turbines don't make a sound. They turn and turn, the shadow of each blade crossing the road at a measured pace.",
                "There are no cables. Nothing is connected to anything. I walked under one and put my hand on its tower. It was warm, like a person's back.\n\nIt was turning for no one. It seemed to me that was the whole point of it."}, null),
            new Lore.Entry("dreamworld", "The Chime", new String[]{
                "Every thirty seconds or so, a chime. A single clear note, high and soft, from very far off.\n\nIt comes from a different direction each time. We tried to triangulate. We got a point in the sky, every time, a different point.",
                "The chime isn't a bell. It's the sound of something being put down gently.\n\nSometimes I hear it and I think: it's someone telling me it's all right. Sometimes I hear it and I think: someone just finished."}, null),
            new Lore.Entry("dreamworld", "Nothing Is Here", new String[]{
                "(a wanderer's note, pinned under a stone)\n\nThere are no creatures here. I've looked. I've waited. I've stood very still on a hill for a whole day.",
                "I wanted something to come. I'd have taken Momo. I'd have taken a Smiler. I'd have taken a voice.\n\nNothing came. It was the loneliest place I've ever been, and also the safest. I think that's the trap."}, null),
            new Lore.Entry("dreamworld", "DSR Memo: Quarantine Lifted", new String[]{
                "MEMO. To all staff. The quarantine of the bright place is lifted.\n\nNo harm has been recorded. No harm has been recorded in 41 visits. Staff may visit by request.",
                "Staff are asked not to request.\n\n(In pencil beneath: \"Of the 41, 36 did not come back to work. They were not missing. They had just decided to stay a bit longer.\")"}, null),
            new Lore.Entry("dreamworld", "The Hole in Motion", new String[]{
                "A wanderer's account, in blue ink.\n\nI jumped. I'd made up my mind and I jumped, down the shaft in the hills, and I woke on a green hill with the sun on my face.",
                "I'd been so tired. It was so quiet. I wanted to stay.\n\nBut there was a gap in a wall, one block wide, and something told me I should go through it, so I did. I'm not sure, even now, who was right."}, null),
            new Lore.Entry("dreamworld", "DSR: On the Improvement", new String[]{
                "We have been unable to explain the improvement in mood. We checked for gas, for light, for sound, for pollen. Nothing.\n\nOur best guess is that the place has no one in it who wants anything from you.",
                "We think that's what rest is.\n\nIt is therefore the single most dangerous place we have ever surveyed, and we would not close it for the world."}, null),
            new Lore.Entry("dreamworld", "What I Left Behind", new String[]{
                "I took nothing with me when I came here. I mean it. I'd put it all down at the door: my pack, my names, my promises.\n\nI'm writing this on the back of a poppy petal. It's the only paper there is.",
                "If you find it, don't pick it up. Leave it where it is. It's the only thing I've left, and I'd like it to stay put.\n\nIf you must, read the other side. It says: it was worth it."}, null),
            new Lore.Entry("collective", "Sector Codes", new String[]{
                "Stencilled by doorways: a letter and a number. G-14. N-3. R-40.\n\nEvery sector has one. They're the same in every room of the sector, and they don't repeat in the next.",
                "We have mapped codes for six weeks. They don't read as coordinates: G-14 has no neighbour called G-13.\n\nThe codes appear to have been given in the order the sectors were thought of."}, null),
            new Lore.Entry("collective", "Survey Note: Chalk", new String[]{
                "SURVEY NOTE 31. Chalk marks are made on concrete only. A mark lasts nine days.\n\nThe chalk is white. After nine days a mark does not fade. It is simply not there.",
                "Marks made on the survey's third day were gone by the twelfth. Yet our route home still bore our arrows, going back.\n\nWe did not make those arrows. Our hands are the right size, though."}, null),
            new Lore.Entry("collective", "Camp B-7: The Inventory", new String[]{
                "Surveyors' camp at sector B-7. Cots, 6. Lamps, 4. Map board, 1. Tins of peaches, 31. Sets of notes, 9.\n\nThe notes are in the hand of the survey chief. They begin in clear ink and end in a smaller and smaller hand.",
                "The last set is four lines, and one line is a single word, and the word is HOME.\n\nThe cots are all made. The lamps are all trimmed. Nobody has slept in the camp in a long time and it is kept like a hotel."}, null),
            new Lore.Entry("collective", "The Hall of Doors", new String[]{
                "A corridor the length of a sector, all steel doors, left and right. Each has a number plate and a small window.\n\nWe opened forty. Thirty-eight were blank concrete. One was a room far too big, with a chair in the middle and a window onto a field.",
                "The last was a door to the same corridor, from the inside, at the far end, coming back.\n\nI took the field. I'm told I came back an hour later with my boots wet. I don't remember it at all."}, null),
            new Lore.Entry("collective", "The Pillar Hall", new String[]{
                "A hall of square concrete pillars, sixteen high, repeating into the haze in every direction. Slots of daylight fall between them.\n\nYou can walk a very long way in it. It's easy to lose a day. It's easy to lose a reason.",
                "I counted the pillars in one row until I had to sit down. I'd counted four thousand.\n\nThe daylight was the same afternoon. The row was the same row. I think I walked in a circle the size of a country."}, null),
            new Lore.Entry("collective", "The Cistern", new String[]{
                "A hall of giant round columns, twenty high, standing in a floor of shallow water. The drains tick. The emergency lights are red.\n\nIt looks like it has been used for a purpose. It looks like it has been drained and filled many times.",
                "There's a mark on every column at the same height, about six feet up. A high-water line.\n\nThe water is a few inches deep. That line isn't. I walked to the middle and listened for the tide."}, null),
            new Lore.Entry("collective", "The Vats", new String[]{
                "Steel walls, steel floor, a hall you could park aircraft in. Two rows of round vats, each one full to the brim and dead still.\n\nNothing in here is running. Put your palm on the floor and you'll feel something that is.",
                "I walked the grating over the top of them and counted eleven. On the way back I counted twelve.\n\nThe twelfth one's rim was still warm, and its water was still going round."}, null),
            new Lore.Entry("collective", "The Void Bridges", new String[]{
                "In the void sectors there's no floor. Railed bridges run across grey fog from tower to tower, and the towers rise from a bottom nobody has seen.\n\nThe bridges are all one width. They cross at every height, in every direction.",
                "I stood in the middle of one with the fog all round me.\n\nI heard someone say my name, from below. I asked who it was. It said \"Nobody. I'm only the bottom.\""}, null),
            new Lore.Entry("collective", "The Grate", new String[]{
                "At the centre of the cylinder plaza, a sunken ring of steps goes down to a round iron grate.\n\nThe DSR lowered a lamp on a line, eighty metres, through the bars. The line went slack. Then, very gently, it was taken hold of.",
                "It was not pulled. Whatever held it simply held. It held until the line was let go.\n\nWe drew it up in the morning. The lamp was lit. It had a new smell on it, like a kitchen where something good had just been put away."}, null),
            new Lore.Entry("collective", "Paintings", new String[]{
                "In the tunnels, framed photographs hang on the concrete. A woman, thin, in profile, in a dark room. A bird in a dark room. A pair of eyes.\n\nThey've been hung level, with brass picture-lights, by someone who measured.",
                "Don't touch them. If you must, don't strike them. A frame struck sets something crying, far off, and she'll come for you.\n\nDon't ask who put them up. Whoever it was wanted you to look at her. That is all I know."}, null),
            new Lore.Entry("collective", "The Stairwell That Turns Back", new String[]{
                "A stair that goes up to a landing, and up to a landing, and up. I climbed ten floors. At the top there was the bottom.\n\nIt was the same stair. The same chip in the same step. The same pencilled arrow, which I'd drawn.",
                "Another stair, in another sector, is the opposite: it goes down, and then up, and you come out at the top of the stair you're standing on.\n\nThe ones that lead out have a steel door at the top. They are rare. When I found one I wept."}, null),
            new Lore.Entry("collective", "I Have Been Here Eleven Days", new String[]{
                "(scrap, written on the back of a survey form)\n\nI have been here eleven days. I think. The lights are on in the corridors and off in the halls. I sleep in the corridors.\n\nI have eaten the last of my crackers. I have found tins in a camp. They were mine.",
                "I think the place is learning me. The corridors are getting my kind of wallpaper. The doors are my doors.\n\nI came through a rift. It's gone. If you're reading this, tell the others it isn't a place. It's a habit."}, null),
            new Lore.Entry("collective", "It Knows Our Kitchens", new String[]{
                "We found a kitchen. A real one: table, stove, kettle, a lamp over the sink.\n\nIt was Brandt's. I mean it was Brandt's kitchen: the one from his flat on Hollins Street, down to the cup rings on the table.",
                "He sat down at it and wouldn't speak. After an hour he said, quietly, \"It's right. It's all right. Even the kettle.\"\n\nThe building doesn't copy. It remembers. It remembers things that happened to us before we got here."}, null),
            new Lore.Entry("collective", "Builders' Archive: Index", new String[]{
                "ARCHIVE INDEX, VOLUME 1 (found in a steel cabinet, labelled in a clean typeface)\n\nDoors: seen. Stairs: seen. Halls: seen. Kitchens: seen. Rooms with a chair and a window: seen, often.",
                "Faces: seen, not yet understood. Voices: seen, not yet understood. Hunger: seen.\n\nFear: seen. Being found: not yet seen. (A later hand has written beside it: \"Soon.\")"}, null),
            new Lore.Entry("collective", "The Newest Thing", new String[]{
                "(a surveyor, on a cassette, transcribed)\n\nIt isn't old. That's what gets me. You expect a ruin. It's all wet paint. It's all new concrete.",
                "It's being poured now. Somewhere behind us, someone's pouring it, and the shuttering is coming off, and it's still green.\n\nIt's not angry. It's just building. And it builds what it has seen, and it has seen us."}, null),
            new Lore.Entry("lattice", "A Name, Written on the Plate", new String[]{
                "The plate under my boot has no number on it. It has a word. Five letters, cut in by something that was not a tool: OOSNA.\n\nI do not know if it is a name or a place or a warning. I said it aloud once, to see. The wind changed its pitch. I have not said it since.",
                "I have found it three more times, always where a number should be. Once the letters were worn nearly smooth. Whoever cut them had stood there a long time. Or something had.",
                "If I had to say what it is, I would say it is the thing the beams are arranged around. I cannot tell you why I think that. I think it because I stopped feeling the walk was going anywhere, and started feeling it was going *around*."}, null),
            new Lore.Entry("lattice", "Heard Secondhand", new String[]{
                "I was told about Oosna by a man I met on a white beam. He did not give his name. He gave hers, or his, or its, and then he stopped, as if the rest were behind a door.\n\nHe said: it was a person, once, or most of one. He said: the other part is not a thing I have a word for.",
                "I asked what it could do. He said nobody who knew had stayed to say. He said the beams hold when it is near, and the wind goes quiet, and that is all anyone agrees on. He said some of the quiet is a kindness and some is not, and you do not get told which.",
                "I asked if it was a god. He laughed, not unkindly. He said: half. He said half is worse.\n\nThen he walked on into the fog, and I did not follow, and I have been standing on this beam since, listening for the wind to go quiet."}, null),
            new Lore.Entry("lattice", "Demigod", new String[]{
                "The word came to me on the fourth day and I have not been able to put it down. A demigod. Not a god that has stooped to be among us. The other way round: something that was one of us and was lifted, or lifted itself, and stopped halfway.",
                "That is why it is kept. You do not cage a god. You cannot. You cage the half that is still close enough to touch.",
                "I do not think the cage is for our sake. I do not think it is for its. I think it is a courtesy, between powers, and the bars are only the part of it we can see."}, null),
            new Lore.Entry("lattice", "Notes on the Lair", new String[]{
                "It isn't a cave. It's beams, hundreds of them, crowded together in one dark knot you can see from a long way off through the haze. You go in by the hole in the roof. I didn't find another way.\n\nInside there are rooms. Somebody planned them. They're much too tall for us, and they're exactly tall enough for him.",
                "I looked for a name. A maker's mark, a date, a joke behind a door, the things people leave. There's nothing. Whoever did this took care about it."}, null),
            new Lore.Entry("lattice", "She Does Not Like It Here", new String[]{
                "Momo does not come into the Lattice. I have watched for her and she has never come. I used to think she could not.\n\nI think now that she will not. There is a thing in the fog that she is afraid of, and the thing is not me. When the wind goes quiet she goes with it. Away. I do not know how I know this.",
                "Someone told me she and Oosna have a history. I asked what kind. He said the kind where neither of them has ever once been wrong about the other."}, null),
            new Lore.Entry("lattice", "A Rivalry", new String[]{
                "There are two of them. I mean two like there are two hands. One lives in the long corridors and wants to be looked at. One lives in the beams and wants not to be, and has been looked at ever since.\n\nThey have never met in a way I could describe. They know exactly where the other is.",
                "I have a theory about the wind. When the Lattice goes quiet it is Oosna listening for her. When the walls of Level 0 go quiet, it is her listening for him. If they ever did meet, I think it would not be quiet.",
                "I think that is the point of the bars."}, null),
            new Lore.Entry("lattice", "DSR Field Note: Oosna", new String[]{
                "DSR LATTICE SURVEY, ENTRY 9.\n\nSubject designated OOSNA by the plates. Humanoid, partly. Two tentacles from the upper back. Left arm ends in a stub. Does not attack. Does not respond to speech. Responds to being looked at.",
                "Recommend no contact. Recommend no weapons. Recommend we stop sending people who do not come back with reports.",
                "Appended by Hale: I asked what the opposite number was, in Level 0. I was told to stop asking. I have stopped asking. I have started counting how many times the thermostats say a name."}, null),
            new Lore.Entry("lattice", "What the Wind Says", new String[]{
                "The wind in the Lattice is not wind. There is no air in motion. It is a sound with the shape of wind, and it has a pitch, and the pitch moves.\n\nI wrote down where it moved. It rises when I walk toward the place where the plates are most worn. It falls when I walk away. It is a compass, and it points at the one thing here that has not left.",
                "If you follow it far enough it goes so low you stop hearing it and start feeling it in your teeth. I turned back there. I am told some do not."}, null),
            new Lore.Entry("lattice", "The Obelisk Is the Cage", new String[]{
                "I had always thought the Potholes' obelisks were hollow because they were unfinished. I was wrong. They are hollow because something was expected to live in them.\n\nOut here the beams are the obelisk's bones. You walk on its skeleton. And at the centre of it there is a room, and the room has bars, and the bars face the only way in.",
                "There is no key. I looked. The door in the cage's ring is just a door. Whatever keeps him in is not a lock, and I think it is not him either."}, null),
            new Lore.Entry("lattice", "On Not Being Hurt", new String[]{
                "I threw a bone at the cage. It was a stupid thing to do. I do not know why I did it. It went between the bars and he did not turn his head. It stopped in the air a hand from his face and then it fell, and it fell slowly.\n\nHe did not do that. I know he did not. He was looking at me the whole time.",
                "Afterwards the wind came back and it was a different pitch. I have not thrown anything since."}, null),
            new Lore.Entry("lattice", "Two Doors", new String[]{
                "There are two doors I know of that are not for us. One is in the corridors of Level 0, in the carpet, in the wall at floor level where the bones of a person would be: a crawl hole. The other is here.",
                "Between them is a distance and I do not think either of them has ever crossed it. I think that is the arrangement. I think everything we have seen is the arrangement holding."}, null),
            new Lore.Entry("lattice", "She Hunts, He Waits", new String[]{
                "She hunts everything that moves and will not be told what to leave alone: the deer, the cattle, the little things in the Potholes. They go quiet in her corridors and are gone. She is not hungry. It is a way of saying something.\n\nHe waits. That is all he does. He has waited so long that waiting has a weight, and the beams lean toward it.",
                "They are saying the same thing, I think, in different languages. I think what they are saying is: this one is mine."}, null),
            new Lore.Entry("lattice", "If They Meet", new String[]{
                "The only account of them near each other I could find is a single line scratched on a plate: IF SHE COMES HE WILL TEAR THE BARS. And under it, in another hand, smaller: IF HE COMES SHE WILL TEAR THE WALLS.\n\nNeither line says what happens after. I would like to think it is because nobody who read the plates was left to write it.",
                "I have been wondering which of them the bars are really for."}, null),
            new Lore.Entry("lattice", "A Sound Like a Held Breath", new String[]{
                "Down on the lowest beam, where the Lattice stops being a place and starts being an idea of one, I heard something that was not the wind. It was a voice, and it was kind, and it said one word, and the word was not in any language.\n\nI wrote down how it felt rather than what it said. It felt like being counted.",
                "I went back up. I do not think it minded. I think it had finished."}, null),
            new Lore.Entry("lattice", "Seen From the Den's Door", new String[]{
                "I stood in the cage's ring and he lifted his head. It took a long time. Hair over his face, his hands open, the tentacles low on the floor like cables that had been laid and forgotten.\n\nHe did not look at me. He looked at the place just behind my left shoulder, where a person would stand if a person had been following me. I turned. There was no one.",
                "I do not think it was me he was waiting for. I think I was only the first thing to come through the door in a very long time that was not her."}, null),
            new Lore.Entry("lattice", "Do Not Open the Alloy", new String[]{
                "There is a block in the den's chest that is not from here. Grey, riveted, with something inside it that hums. Someone has stencilled on the lid: SHIELDED. ANOMALOUS. ALLOY. Under that, in a worse hand: DO NOT.",
                "I did not. But I held it, and it was warm, and what is inside it turned toward me. I put it back. I think it is a seam, and I think there is somewhere flat and grey and quiet on the other side of it, and I think the things in that place are not quite people either."}, null),
            new Lore.Entry("clock", "Crossing Report 1: The Tear", new String[]{
                "DEPARTMENT OF SPATIAL RESEARCH\nCrossing Report 1. We came out under a wall as high as a house of ten floors, beneath a very large XII.\n\nIn front of us, a road, dead straight. At the end of it, a tower with a lit face. It was ten past nine by the tower and ten past nine by my watch, which had been stopped for a year.",
                "The tear stayed open behind us. A round person with a dial for a face came along the pavement, read us from top to bottom, and said, \"Visitors. By the Twelve. As usual.\"\n\nWe have not been told by whom it is usual."}, null),
            new Lore.Entry("clock", "I Was Not Alone Here", new String[]{
                "I came through and waited for the thing that comes for you. There's always one. I stood with my back to the big wall and I waited a good hour.\n\nA bus went by. Somebody watered a window box. A bell struck, and forty people came out of forty doors and went to work.",
                "I've been in seven of these places and I never cried in one till then. It was the window box."}, null),
            new Lore.Entry("clock", "DSR Field Note: The Lie of the Land", new String[]{
                "FIELD NOTE. It is not a suburb, as first reported. It is a whole town, round, about twelve hundred and fifty paces from wall to wall.\n\nTwelve avenues run in to the tower like the marks on a dial. Streets go round between them in rings.",
                "If you know the time you know where you are. If you know where you are you can very nearly tell the time. Two of our party have stopped carrying maps. One has stopped carrying a compass. I have asked them both not to get comfortable."}, null),
            new Lore.Entry("clock", "DSR Field Note: Population", new String[]{
                "HEAD COUNT. Sat on a bench in the plaza with a clicker from six in the morning until nine at night.\n\nJust under nine hundred. Did it again the next day: the same, less one. There was a funeral at two. Did it again a week later: the same as the first day. Somebody had got off a bus with a suitcase.",
                "I asked the clerk at the Town Hall what happens if two die at once. She said, \"Then it's a busy bus.\""}, null),
            new Lore.Entry("clock", "A Visitor's Day One", new String[]{
                "06:00 The lamps go out. All of them, on the stroke.\n08:00 Everybody leaves the house.\n12:00 Everybody eats soup.\n17:00 Everybody goes home.\n19:00 The lamps come on.\n21:00 A sound like one very long zip. That was every door in town being locked.\n\nI was on the wrong side of the zip."}, null),
            new Lore.Entry("clock", "A Visitor's Day Three", new String[]{
                "They've started asking me things. \"What's it like where you come from?\" I said we've clocks too, but they don't agree.\n\nThe cashier put down my change. She asked, very gently, how anybody ever met anybody.",
                "I said sometimes you just wait. She thought about that. Then she came round the counter and patted my arm, the way you'd do for somebody who has had bad news."}, null),
            new Lore.Entry("clock", "Do Not Hurt Them", new String[]{
                "A WARNING, to whoever comes through after me.\n\nDo not hit one. I know you will want to. They are slow to fear and they look like toys. Do not.",
                "I struck one on my second day, to see if it was hollow. The street emptied in seconds, and every door shut at once. Within the hour the police had found me.\n\nThey are not hollow. It looked at me the whole time it was falling."}, null),
            new Lore.Entry("clock", "Taken to the Holding Cell", new String[]{
                "They took me into a white building with an iron door. A police officer stood very still in front of me and said, \"Please wait here,\" and the cell door closed.\n\nIt was not cruel. They gave me a blanket. They brought a tray.",
                "I waited. Hours went by. I heard every one of them struck. Then a different officer opened the door and handed me my things, folded, and said, \"You are released.\"\n\nI asked what I had been guilty of. It said, \"Nothing now.\""}, null),
            new Lore.Entry("clock", "DSR Memo: Who Runs It", new String[]{
                "MEMO. We've been asked who is in charge.\n\nThere's a Mayor. He says the Council is. The Council says the Clerk is. The Clerk says it depends what time it is.\n\nThere's an army, which says nothing, behind a fence, very politely. There's a man in the tower who greases a wheel.",
                "Our finding: nobody runs it. It runs. They all just happen to be standing near it."}, null),
            new Lore.Entry("clock", "The Bunker Door", new String[]{
                "Under the military base there is a locked iron door, and behind it a room that is not on any plan I have seen.\n\nI did not get in. One in four soldiers carries a key, but you do not ask one for it.",
                "I asked a soldier what was behind the door. It said, \"The things we do not need to look at.\" Then it saluted, which I took for a dismissal."}, null),
            new Lore.Entry("clock", "DSR Field Note: The Brass Ring", new String[]{
                "FIELD NOTE, REVISED. Earlier notes told crews to look for a ring of brass, and said that with it you could step across from anywhere. A good many people went looking.\n\nWe've now had one on the bench for a year. It's a ring. It's brass. It opens nothing.",
                "Whatever it once did, it has stopped doing. The way in is the tear and only the tear. If anyone offers to sell you a ring, buy it if you like it."}, null),
            new Lore.Entry("clock", "Memoir of a Cashier: My First Week", new String[]{
                "I came on the bus, like anybody who isn't born here. I had a suitcase. I don't know who packed it. Everything in it fitted.\n\nThere was a house with a warm kettle and a card with my name on it, and a shop with a gap behind the till exactly as wide as I am.",
                "By Friday I knew everyone's change by heart. By Sunday I couldn't have told you what the road had looked like, on the way in. I've asked the driver. He says, \"Straight.\""}, null),
            new Lore.Entry("clock", "Memoir of a Postal Worker", new String[]{
                "They told me the mail would never stop. It has not.\n\nThe letters come in on the hour and go out on the hour. Half are addressed to people who have not lived here for many days. I deliver those too.",
                "Once I delivered a letter to a house that had no one in it. It sat in the box for six hours. In the seventh a hand reached out and took it, and I did not see whose.\n\nI did not look. It is not my business to look."}, null),
            new Lore.Entry("clock", "Memoir: The Suitcase", new String[]{
                "Everybody who came by bus has kept their suitcase. We don't talk about it, but look on top of the wardrobes.\n\nMine has a label. It's been rubbed out and written over, more than once, and what's there now is this address.",
                "I held it up to the lamp the other night to read what's underneath. It's this address. So is the one under that."}, null),
            new Lore.Entry("clock", "Memoir of a Teacher", new String[]{
                "I teach the hours. One to twelve, forwards. We don't do them backwards; it upsets the little ones.\n\nA girl at the back asked what's past the wall. I said fields. She said, \"And then?\" I said more fields. She said, \"And then what time is it?\"",
                "I've taught for longer than I can say and nobody had ever asked me that. I let them go four minutes early. There was a complaint."}, null),
            new Lore.Entry("clock", "Memoir of a Firefighter, Retired", new String[]{
                "In all my time there was one fire. A chip pan, in the Eight, a Thursday. We were there in ninety seconds. The kettle in the next room hadn't boiled.\n\nIt's the finest thing I ever did. They gave me a clock. I had eleven. I put it with the others.",
                "I still wake at the bell. I'm down the stairs with one boot on before I remember. My wife leaves the other boot by the door. She's never said anything about it."}, null),
            new Lore.Entry("clock", "Memoir of a Medic", new String[]{
                "Bent bars, dropped seconds, a child with a button in the works. That's most days. You straighten, you oil, you say \"there we are\".\n\nWhen it's the other thing, there's nothing to straighten. We stop the ward clock and send somebody to tell the house. They always know. They've been looking at the window.",
                "Once a visitor came in cut across the hand. It ran out of him and he wasn't even frightened. \"It does that,\" he said. \"It stops by itself.\" I've thought about that more than about anything I was taught."}, null),
            new Lore.Entry("clock", "Memoir of a Cook", new String[]{
                "There are twelve dishes. I have made each of them eight thousand times.\n\nDo not mistake me. I do not tire of them. A soup is a soup. It cannot be better than itself.",
                "Once, a stranger asked for a thing I had never made. It described it with its hands. I tried.\n\nIt was not good. The stranger ate all of it and wept, and then left a coin. I keep the coin in my apron. I do not know what it was for."}, null),
            new Lore.Entry("clock", "Memoir of a Librarian", new String[]{
                "Four thousand books and I've read them all, some of them twice, waiting for eight o'clock.\n\nNearly all are about clocks. Three aren't. One's about a mill. One's about a sea. One is about somebody tall and white with long black hair, and it's been read so often it falls open at the drawing.",
                "I don't have a card for who borrowed it. I've put it on the high shelf. It's never there in the morning. It's always back on the table, open."}, null),
            new Lore.Entry("clock", "Memoir: What My Mother Told Me", new String[]{
                "My mother said: be on time, wash your dial, don't put your hands anywhere you'd need them back from.\n\nAnd she said: if you ever wake in the night standing up, and you're in the kitchen and you don't know why, don't fret about it. Go back to bed.",
                "\"Has it happened to you?\" I said. She said, \"Eat your toast.\""}, null),
            new Lore.Entry("clock", "Memoir of a Soldier", new String[]{
                "There are no wars here. There are walls, and I stand at them.\n\nI was told to watch the gate. I watch the gate. I have not been told what comes through it, so I watch for everything.",
                "In my four hundredth hour a Late One crossed the fence. I sounded the bell. It stopped and looked at me, and I raised the rifle, and it did not run.\n\nI did not fire. I do not know why. I have written it in the log as a lapse."}, null),
            new Lore.Entry("clock", "Memoir of a Police Officer", new String[]{
                "I have arrested eleven of the Late and none of my own.\n\nIt is not that we are better behaved. It is that when one of us is angry it goes quiet and stands in a corner until it passes.",
                "The Late ones are not like that. They shout. They swing. They run toward the very things we run away from.\n\nI do not dislike them for it. It is merely that they make the town louder, and the town had been so quiet before."}, null),
            new Lore.Entry("clock", "Memoir of a Lamp Keeper", new String[]{
                "On at seven, off at six. People think there's a switch. There is. I'm the one who stands next to it.\n\nThey'll take anywhere in town but the Eleven. I've run new cable out there four times. They glow a bit, like somebody remembering something, and then they think better of it.",
                "One night in a great while I put my hand on the pole at midnight and it's stone cold, and the glass is burning grey. I don't know what I do then. I've asked my wife. She says I've never mentioned it."}, null),
            new Lore.Entry("clock", "Memoir: The Day We All Looked Up", new String[]{
                "It was ten to three. I was carrying eggs. I stopped, and I looked up, and there was nothing there but sky, and it was the most important sky I ever saw.\n\nThen I was carrying eggs again. Everybody on the street was just then starting to walk.",
                "I counted the eggs. I had a dozen. I went home and counted them again. There's nothing wrong with the eggs."}, null),
            new Lore.Entry("clock", "Memoir of a Builder", new String[]{
                "I've worked on the Eleven all my life and my father did before me. You start at the front. Everyone starts at the front. Door, windows, a nice bit of moulding.\n\nThen you go round the back to do the rest, and it's five o'clock.",
                "I've put up two hundred fronts. Lovely, every one. Some of them have curtains now. We didn't hang any curtains."}, null),
            new Lore.Entry("clock", "Shopping List", new String[]{
                "bread (the plain)\nfour eggs\none spool of thread, grey\na new spring for the kitchen clock\nthe good salt\n\nand, if there is any, something to read that is not about us"}, null),
            new Lore.Entry("clock", "School Note to Parents", new String[]{
                "Dear Parents,\n\nPlease make sure your child has ELEVEN sharp pencils and ONE spare.\n\nSome of the children have been drawing the same person. It's very tall and has been left without a face. Please don't be cross with them. They each say a different child drew it first.",
                "We've used the backs of the drawings for sums."}, null),
            new Lore.Entry("clock", "Note on the Fridge", new String[]{
                "We are out of milk. I have gone to the market.\n\nIf the lights come on all at once, do not go outside. Stay by the stove.\n\nIf someone knocks and it is not a neighbor, do not answer.\n\nBack at hour eleven."}, null),
            new Lore.Entry("clock", "Posted Work Schedule", new String[]{
                "MARKET. Week of the Fourth Chime.\n\nHours 7-12: till (Dessa)\nHours 12-17: stock (Pell)\nHours 17-19: sweep (Whoever is free)\nHour 19: lamps. Close.\n\nNote: if a Late One asks for credit, give it. Do not record it."}, null),
            new Lore.Entry("clock", "Ledger Page", new String[]{
                "Sold: 14 loaves, 6 jars, 1 hat.\nTaken: 2 coins by a Late One, who asked after.\nBorrowed: 1 lamp (from the corner).\nReturned: nothing.\n\nNote: the hat was a police cap. I do not remember how it got on the shelf."}, null),
            new Lore.Entry("clock", "Letter to a Sibling", new String[]{
                "Dear Tilly,\n\nI'm well. The house is warm. The new people next door are quiet, and they put their lamp out at half past ten on the dot.",
                "You asked if I remember the farm. I remember the bus. I remember you waving, and I can see your hat, but when I try to look at what was behind you there's only field, the same bit of field, over and over like wallpaper.\n\nWrite soon. Say what colour the door was.\n\nNed"}, null),
            new Lore.Entry("clock", "Lost and Found Notice", new String[]{
                "HELD AT THE POST OFFICE:\n1 glove (left)\n1 glove (left)\n1 glove (left)\n1 umbrella, never opened\n1 letter, addressed to \"Whoever You Are By Now\"\n1 left hand, minute, brass, 4 in. Somebody must be missing this\n1 suitcase, locked. It's been on the shelf for nine years and it's still warm"}, null),
            new Lore.Entry("clock", "The Bell Below", new String[]{
                "FOR THE RECORD. After the tower struck twelve last night a bell answered it, faint, a long way down. It was a beat behind.\n\nThe Keeper says it's an echo. I asked off what. He said, \"Off the bottom.\"\n\nWe've agreed to go with echo."}, null),
            new Lore.Entry("clock", "The Road Out", new String[]{
                "There's a road past the VI gate that goes to a farm, and past the farm, and past another farm. I walked it all one day to see where it went.\n\nIt didn't go anywhere. It wasn't lost or crooked, it just had nothing at the end of it, for as long as I had legs.",
                "I turned round at noon. I could still see the tower. I could still read it. I don't think I'd have liked to go far enough that I couldn't."}, null),
            new Lore.Entry("clock", "Cul-de-sac Meeting Minutes", new String[]{
                "Minutes. The residents of the end of the street, with the circle.\n\n1. The lamp at the center is too bright. Motion to dim it. Carried.\n2. A Late One has been sleeping on the lawn. Motion to leave it be. Carried.",
                "3. The children want to know why the street is a circle. Nobody could say. Motion to tell them \"because it is.\" Carried.\n\nAdjourned at hour seventeen. Refreshments: none."}, null),
            new Lore.Entry("clock", "Recipe Card: The Soup", new String[]{
                "THE SOUP.\n\nOne pot. Water to the line.\nTwo roots, one leaf, a pinch of the good salt.\nStir twelve times and listen.\n\nIf it hums, it is done. If it does not hum, start again."}, null),
            new Lore.Entry("clock", "Library Slip", new String[]{
                "DUE: twelve days ago.\nBORROWER: a Late One, no name given.\nTITLE: \"The Sea.\"\n\nReturned late. Sandy. A pressed flower fell out. We have kept the flower. We do not know what it is."}, null),
            new Lore.Entry("clock", "Note Under a Door", new String[]{
                "Mrs. Pallet,\n\nI know it's you moving my milk bottle. I put it on the left. In the morning it's on the right.",
                "I sat up to catch you. At about midnight I must have nodded off on my feet. When I came to I was at the window, and the bottle was on the right, and so was the plant, and so was the chair I'd been sitting in.\n\nIf it isn't you, would you knock?\n\nNo. 9"}, null),
            new Lore.Entry("clock", "Do Not Stand in the Seam", new String[]{
                "A seam is a crack in a wall that is not a wall.\n\nIf you see one, do not stand in it. A Late One may come through. Or you may go through, and then you are the Late One somewhere.\n\nWe do not know what is on the other side. We have chosen not to."}, null),
            new Lore.Entry("clock", "Police Incident Report: A Late One", new String[]{
                "INCIDENT. 11:06, Market Avenue. A visitor struck a baker. Baker stopped. Witnesses: nine, all of whom ran, all of whom were able to give the time.\n\nThe visitor was asked to crouch down and stay still. The visitor did not. The visitor was tasered at 11:09 beside the cabbages.",
                "Released after a spell, belongings returned. Funeral tomorrow at two. The visitor asked if they could come. The family said they'd rather they didn't. Then the mother said yes."}, null),
            new Lore.Entry("clock", "Holding Cell Rules", new String[]{
                "HOLDING CELL, POSTED RULES.\n\n1. The detained are fed twice.\n2. The detained are not struck.\n3. The detained are released when the hours say so, not before.",
                "4. Belongings are kept in the locker, returned in full.\n5. Please do not ask the officer what you did. It will tell you. You will not like the answer."}, null),
            new Lore.Entry("clock", "Base Log: The Fence", new String[]{
                "FENCE LOG, the Ten.\n04:00 Nothing.\n09:00 Nothing.\n11:20 A visitor put one hand on the fence, to see. Bell. Visitor went away.\n11:21 Visitor's hat came over the fence. Not known why.\n11:40 Hat put in the locker.\n16:00 Visitor came back for the hat. Bell.",
                "22:00 Nothing. Quiet. They say it's always quiet."}, null),
            new Lore.Entry("clock", "Locker Key Inventory", new String[]{
                "KEYS TO THE LOCKER. One man in four has one. This is so that nobody knows which.\n\nKey 1: Sgt. Leverett\nKey 2: Whitlock\nKey 3: Keyes (we've all made the joke)\nKey 4: lost, found, lost",
                "IN THE LOCKER: what visitors had on them when we had to be firm. Two swords. A great many torches. Bread. A small tin whistle that nobody's allowed to blow."}, null),
            new Lore.Entry("clock", "Warning Bell Procedure", new String[]{
                "BASE PROCEDURE.\n\n1. A Late One enters the line. Sound the bell.\n2. A second bell, if it stays. Raise rifles.\n3. A third, if it stays. Fire.\n\nThe bell is a courtesy. It is how we say: please go. Most go."}, null),
            new Lore.Entry("clock", "Military Incident Report: The Tall White Woman", new String[]{
                "INCIDENT. 15:12. A visitor ran in at the XII gate and all the way to the plaza without stopping. That was how we knew there'd be something behind.\n\nShe came down the middle of the avenue. She was tall, with black hair in front of her. Buses braked. A bus has never braked.",
                "Police engaged by the bank. We engaged by the fountain. Four hundred rounds. She looked at the men one at a time, as if she'd be asked about them later. Then she wasn't there, and the tower struck a quarter past, on time."}, null),
            new Lore.Entry("clock", "Welcome Card, Bus Depot", new String[]{
                "WELCOME TO THE TOWN\n\nYou've a house. It's the one with the kettle on.\nYou've a job. You'll know it when you see the gap.\nYou've neighbours. They've been told your name.\n\nIf you remember anything about before, there's a box by the door you can put it in.",
                "(The box is quite small.)"}, null),
            new Lore.Entry("clock", "By-Laws of the Town, Abridged", new String[]{
                "1. Be on time.\n2. If you can't be on time, be early, and stand outside.\n3. Doors are locked at nine.\n4. No striking of persons, clocks or matches in the library.\n5. No whistling a tune with more than twelve notes.\n6. Nobody's to go up the tower without saying.\n7. Nobody's to go down a manhole.",
                "8. (This by-law has been withdrawn. Please don't ask what it was.)"}, null),
            new Lore.Entry("clock", "Maintenance Log: Tunnel B", new String[]{
                "TUNNEL B, second level. Crew of four.\n\nLamps: three out, replaced.\nValves: two stuck, one freed, one freed itself.\nWater: a puddle. It was running uphill. Left it.",
                "At the far stairs Ellery put his ear on the floor and said there's a tune in it. We all had a go. It isn't a tune. It's only very big and very regular. But we all walked back in step, and nobody could stop."}, null),
            new Lore.Entry("clock", "Guard Note: The Hiding Rooms", new String[]{
                "Note to the tunnel guard.\n\nThere are small rooms off the passage. They are for the maintenance crews, to rest.\n\nIf a Late One goes into one, let it. If it goes in and crouches, leave it. We do not look in. We have never looked in.",
                "It is not that we are kind. It is that, if we found one, we would have to arrest it, and that would be a sad day for everyone."}, null),
            new Lore.Entry("clock", "The Works Collects", new String[]{
                "NOTICE from the Clock-Parts Works.\n\nWhen somebody's stopped, their clock stays in the house and their name goes on the stone. We don't take anything. We want that understood, because there's been talk.\n\nWhat the Works collects on a Friday is brass. If you've brass you don't want, put it out by eight.",
                "Please stop putting out things that are still going."}, null),
            new Lore.Entry("clock", "A Visitor's Night, With Counting", new String[]{
                "I counted because everybody here counts.\n\nNine. Ten. Eleven. Twelve. I had my hand on the light. Then one more, lower than the others and cracked down the middle, and it went on a long time after it had finished.",
                "Mr. Tock from downstairs was on the landing. He was facing the wall. It is the wall the tower is behind.\n\nI said his name. I waved a hand where he keeps his eyes. He was as still as a coat.",
                "I went back in and shut the door, and I sat with my back to it until I heard one strike, ordinary. Then I heard him go down and say good night to somebody."}, null),
            new Lore.Entry("clock", "Instructions, Written on a Bus Ticket", new String[]{
                "if it goes to thirteen\n\nin. door shut. not locked, SHUT\n\nif you cant get in: stop. look at the tower. dont look at anything else. look at the tower like you love it\n\ndown is all right too. it doesnt like the machines",
                "dont run dont run dont run"}, null),
            new Lore.Entry("clock", "Unsigned, From the Low Town", new String[]{
                "You asked what it looks like. It looks like us from a long way off.\n\nThen it takes a step, and the step is too long. It has nothing on its face. We all have our two hands on our faces, quarter to and on the hour. It has a clean plate.",
                "I think it goes about looking for a time that would suit it.\n\nYes, I remember. I am the only one who does. They look at me kindly and say I should sleep more."}, null),
            new Lore.Entry("clock", "Keeper's Log, Loose Leaf", new String[]{
                "06:00. Greased the great wheel.\n07:00. Greased the great wheel.\nWind from the VII. Pendulum true.",
                "Asked again by the Council whether the clock is right. Told them it is right. Told them what I always tell them, that a clock with two hands is right to the minute, and what happens inside the minute is its own affair.\n\nThe seconds do not go anywhere. They are not shown, that is all. They must be piling up somewhere."}, null),
            new Lore.Entry("clock", "Army Receipt No. 1", new String[]{
                "RECEIVED from the Tower, one (1) hand, second, red, 9 ft.\nREASON: it was noticed that with it on, nights were of the proper length.",
                "TO BE KEPT below the Base.\nIF REMOVED: fetch back. Allow seven nights so as not to be seen hurrying.\n\nSigned for by the General, who asks that nobody ask."}, null),
            new Lore.Entry("clock", "DSR Field Note: The Plan of the Town", new String[]{
                "It is round, one thousand and a quarter blocks from wall to wall, and it is a clock face.\n\nTwelve districts, twelve avenues, and the hours painted where they should be. The tower's shadow has nothing to do with it. Light runs down whichever avenue the hands point at, and so does the traffic.",
                "Practical use: if you are lost, find out what time it is and follow the cars. If you are more lost than that, go towards the ticking."}, null),
            new Lore.Entry("clock", "DSR Field Note: Under the Street", new String[]{
                "There are tunnels fourteen blocks down and they are only tunnels. There are more under those.\n\nUnder all of it is the other thing. Our survey called it the Works, because the crews do. Wheels three times the height of a house. Walks between them a yard and a half wide.",
                "They cross the walks on a beat. Stand and count before you step. It never changes, except on the nights we were told not to be out, when it runs about two and a half times as fast.\n\nAt the very bottom there is a spring. We did not find who winds it."}, null),
            new Lore.Entry("clock", "Standing Orders, Lower Level", new String[]{
                "STANDING ORDERS, LOWER LEVEL. Not to be left lying about.\n\n1. The generator is kept EMPTY. A machine that can't run can't be asked to.\n2. All three breakers stay DOWN.\n3. Nobody touches the lever. It is a lever. It has no other uses.",
                "4. If it is running, you will not need telling. You will hear it in the mess hall.\n5. It stops by itself after half a minute. Do not look through it for longer than that. It is only grass."}, null),
            new Lore.Entry("clock", "DSR Field Note: How Far Down", new String[]{
                "We were told there was one level of tunnel. We have now counted eight.\n\nThe first two are swept, lit and guarded. After the third nobody has painted the numbers in a long while. After the fourth the concrete gives out and it's brick, and older than the town says it is.",
                "From the sixth down it is brass and gaslight, and most of the gas is off. We met no one. The wheels on the walls were turning.\n\nThe town was put on top of this. I don't believe the people who live there know that."}, null),
            new Lore.Entry("clock", "Work Sheet, Third Level Crew", new String[]{
                "Mon. Lamps, third level. Changed 9.\nTue. Lamps, third level. Changed the same 9.\nWed. Went down to the fourth for a valve. Didn't care for it.",
                "Thu. Asked the foreman who looks after the ones below. He said the ones below.\nFri. Lamps, third level."}, null),
            new Lore.Entry("clock", "School Exercise: My Street", new String[]{
                "MY STREET by Pim, aged 9 days\n\nMy street is number 3. There are 22 doors. The bus goes past at 8 and I go on it.\n\nMy best friend is Dora Fusee. My second best friend is the clock.",
                "One day we all looked up. I do not know why. Miss says it was a nice day for it.\n\n(See me about your sevens. Otherwise very punctual.)"}, null),
            new Lore.Entry("clock", "Notice at the Cemetery", new String[]{
                "FUNERALS are the day after, at two.\nFamily stand nearest. Neighbours behind. Visitors may come, and should not say it was quick.",
                "The clock on the stone is set by the family and does not go. Please do not wind it. People have wound them."}, null),
            new Lore.Entry("clock", "To Whoever Has the Room", new String[]{
                "The key sticks. Lift it.\n\nYou'll hear them through the wall, all of them, all at once, on the hour. You get so you can't sleep without it. That's when you should think about whether you're staying.",
                "They'll ask you to do things. A letter, a fence. Do them. It's the nicest I've ever been treated, and I've been home since."}, null),
            new Lore.Entry("clock", "Bus Drivers: Standing Orders", new String[]{
                "1. Four buses. Every half hour. To the second.\n2. If you are early, wait. If you are late, you are not, because you never are.\n3. Do not ring the bell for fun.",
                "4. If the engine stops at night by itself and the lights stay on, face front.\n5. There is no rule 5."}, null),
            new Lore.Entry("clock", "Memoir: The Town Before the Hands", new String[]{
                "My great aunt kept a boarding house in the Low Town, and it was old when she got it. She used to say the tower was put up in the middle of a town that was already round.\n\n\"Round what?\" we'd ask her.\n\nShe'd point at the floor with her stick, and then she'd find she had the potatoes to do."}, null),
            new Lore.Entry("clock", "Bus Timetable, Torn", new String[]{
                "ROUTE 2, ROUND THE SECOND RING\nLeaves the depot on the hour and the half.\n\nMarket .......... :04\nSchool .......... :08\nHospital ........ :12\nWorkshops ....... :16\nStation ......... :20\nLow Town ........ :24",
                "(the rest is torn off, but somebody has written on what's left) it's all the same bus. look at the dent"}, null),
            new Lore.Entry("clock", "Memoir of a Bus Conductor", new String[]{
                "I've gone round more than anyone who ever lived, except the hands.\n\nYou get to know people by their stops. The lady at Hospital gets off at Parks on a Sunday and gets on at Parks an hour later, and she's always left something there. Flowers, I suppose. She has a seat. Nobody else sits in it.",
                "I was four seconds late once. It was my shoe. I've had letters."}, null),
            new Lore.Entry("clock", "Rooms to Let", new String[]{
                "TO LET. Third floor back, in the One. Bed, chair, basin, clock. Quiet house.\n\nThe light of the big hand comes through the window once an hour and goes across the wall and out by the door. Previous tenant said it was like having a visitor.",
                "No pets. No music after ten. No measuring the walls. Previous tenant measured the walls."}, null),
            new Lore.Entry("clock", "The Queue", new String[]{
                "There's a queue outside the bank on Mondays and I join it. I don't have any business at the bank.\n\nIt's orderly. You stand a yard from the next person, and somebody says it looks like holding off, and somebody says it does. Then you're at the front, and you go round to the back again.",
                "I met my husband in it. He didn't have any business there either."}, null),
            new Lore.Entry("clock", "Letter from the Foundry", new String[]{
                "Dear Mum,\n\nThey've put me on teeth. You pour one, you file it, you hang it on the hook, and a man comes for it with a barrow. Three hundred teeth a day and I've never seen the wheel.",
                "I asked the man with the barrow what it's for. He said, \"For when one breaks.\" I said how often's that. He looked at all the hooks, and he looked at me, and he said they've never sent one back up.\n\nYour Clegg"}, null),
            new Lore.Entry("clock", "Notes on the Noise", new String[]{
                "Put a glass to the floor of any cellar and you'll hear it. I've done all the cellars on our side of the street.\n\nIt goes thoom, and then nothing for as long as it takes to be worried, and then thoom.\n\nI timed it against the tower. It doesn't match. I timed it against me. It does."}, null),
            new Lore.Entry("clock", "Memoir of a Clerk at the Town Hall", new String[]{
                "I keep the Book of Minutes. One line for every minute, and what happened in it. Mostly it says \"Nothing\", and I'm proud of that.",
                "There's a night in the spring of my second year when the page goes from midnight to one minute past, as it should. But between the two lines there's a mark where the pen has rested. A great blot, right through to the board, as though I'd leaned on it for a very long time.\n\nI ruled a neat box round it. It looks intentional now."}, null),
            new Lore.Entry("clock", "A Crowded Morning", new String[]{
                "Eight o'clock in the Twelve. You want to see it once. The tower goes, and the doors all open like one door.\n\nThey come down the steps in time, not marching, nobody's told them to. Hats, bags, somebody's lunch. Every one of them says good morning to every other one.",
                "I stood in the middle with my hands in my pockets and four hundred people went round me like water round a post, and each of them said, \"Morning.\"\n\nI've been lonely in some very empty places. It took that to make me notice."}, null),
            new Lore.Entry("clock", "Growing Up", new String[]{
                "I was born on a Tuesday and by Friday I could reach the table. It's quick, here. My mother has a mark on the door frame for every breakfast.\n\nThey say in other places it takes years. I don't see how you'd stand it. You'd forget what you were in the middle of.",
                "I'm eleven days old and I start at the bakery on Monday. I've got a hat."}, null),
            new Lore.Entry("clock", "Notice: Births", new String[]{
                "BORN, to Mr. and Mrs. Pinion of the Eight, a girl, at 04:10. Both keeping good time.\n\nNeighbours are asked to call in the usual order. Please bring something round.",
                "The Town Hall reminds new parents that a child's first word is generally the time, and not to be hurt if it isn't \"mama\". It'll be \"ten past\"."}, null),
            new Lore.Entry("clock", "Notice: Housing", new String[]{
                "HOUSE OFFERED. No. 14, the Six. Two up, two down. Leans a little.\n\nThe clock in the hall has been stopped out of respect, and may be started again by the new tenant on the first morning. It is polite to say the last tenant's name when you do it.\n\nTheir name was Hob. He liked the window open."}, null),
            new Lore.Entry("clock", "Postcard, Never Sent", new String[]{
                "(A picture of the tower. On the back:)\n\nIt's nice here. You'd laugh. Everybody knows what time it is and they TELL you.\n\nI keep looking for the catch. There's got to be one. I've been to the shops, I've been in the park. I had tea with a judge.",
                "I'm going to stay up tonight and see what they're all so careful about."}, null),
            new Lore.Entry("clock", "The Market on the One", new String[]{
                "Go early. Go for seven. By a minute past seven it's all there and by a minute to twelve it's all gone, and there's not a leaf on the ground.\n\nHats, eggs, springs, fish (it's a wind-up fish, but it's well made). A man sells maps of the town. They're all the same map. It's never needed changing.",
                "At the end there's a stall with nothing on it and a woman behind it. She's there every week. She does all right."}, null),
            new Lore.Entry("clock", "A Lamplighter of the Avenue", new String[]{
                "They light themselves now, all at once. My father did it with a pole, all down the Three and back up the Four, and he said he could feel when one was sulking.\n\nI still go out with the pole. I walk along underneath them at seven and I lift it, just as each one comes on. I've got it nearly perfect.",
                "The children think it's me. I've not said that it's me. I've not said it isn't."}, null),
            new Lore.Entry("clock", "What Sleeps Beneath", new String[]{
                "Below the drains there's soldiers. Below the soldiers it's dark. Below the dark it's brick, and then it's brass, and it's warm.\n\nNobody's sleeping there. That's what I'd tell the little ones if they asked. It's the opposite of asleep. It's the only thing in this town that has never once stopped to look at the time."}, null),
            new Lore.Entry("clock", "Rumour: The Wall", new String[]{
                "They say the wall was built to keep the fields out. Look at the doors in it. They bar on our side.\n\nThey say it was built to be numbered, and somebody had to put the numbers on something.",
                "My cousin's a mason, and he says it isn't built at all. No courses, no joints. He says it's one piece, and it goes down as far as he could dig, and it was turning."}, null),
            new Lore.Entry("clock", "The Ones Who Stayed on the Bus", new String[]{
                "Sometimes a newcomer won't get off. The driver waits a minute, which is a great deal for him. Then he shuts the door and goes on round.",
                "They're not made to. They go round, and look out at everybody, and round. Then one day there's a Tuesday and a nice smell from the bakery and they pick up the case and step down as if they'd only just got here.\n\nI went round for eleven days. It was the bread."}, null));
    }

    private static List<Lore.Entry> part1() {
        return List.of(
            new Lore.Entry("clock", "Census Form", new String[]{
                "NAME: Digby Umber\nHOURS: all of them\nOCCUPATION: gate (VI)\nIN HOUSEHOLD: 3\nDOES ANYONE IN THE HOUSEHOLD REMEMBER ANYTHING THEY SHOULDN'T? no\nDOES ANYONE IN THE HOUSEHOLD SAY THAT THEY DO? my nan\nWHAT DOES SHE SAY? she says to stay in"}, null),
            new Lore.Entry("clock", "Delivery Notes", new String[]{
                "No. 3: leave with neighbour\nNo. 5: leave with neighbour\nNo. 7: is the neighbour\nNo. 11: a big house, a butler. He signs for it with one letter. It's never the same letter\nNo. 11, the shed: DO NOT LEAVE AT THE SHED. He watched me all the way back to the gate\nNo. 13: there's no 13. There's a gap in the hedge"}, null),
            new Lore.Entry("clock", "Traveller: Things I've Been Told", new String[]{
                "That the tower has always been there. That the tower's new.\n\nThat the soldiers are guarding us. That they're guarding it. That they're guarding it from us.\n\nThat you can't see the hands' light on your own skin. (You can. It's warm.)",
                "That if you're out after nine you'd better have a good reason, and that if you're out on some nights there isn't one."}, null),
            new Lore.Entry("clock", "Letter: I Miss the Noise", new String[]{
                "Dear Nettie,\n\nThe farm's all right. You'd like the quiet. I don't. You can see the tower from the top field but the bell gets here late, after it's come all the way across, and by the time it says noon it isn't.",
                "I had my dinner at the wrong time for a month and nobody noticed. Nobody at all. I stood in the yard and cried, Nettie, over a potato.\n\nI'm coming back on the Thursday bus."}, null),
            new Lore.Entry("clock", "Memoir: The Keeper Before Last", new String[]{
                "I took him his dinner when I was a boy. Two hundred steps, and the soup had to be hot.\n\nHe was a tall man, for one of us. He'd stand at the back of the Twelve with his ear on the wood. \"They've left something out,\" he'd say. \"You can hear where it was.\"",
                "One day I went up and the soup from the day before was still on the step. They gave the job to somebody else, who was shorter. Nobody ever told me what they did with his chair."}, null),
            new Lore.Entry("clock", "A Lesson", new String[]{
                "Class, who keeps the time?\nTHE KEEPER, MISS.\nAnd what does the time keep?\nUS, MISS.\nAnd how many hours has it?\nTWELVE, MISS.\nAnd how many is that, Fern?\nTwelve, miss.\nThen why did you hold your hands behind your back, Fern?"}, null),
            new Lore.Entry("clock", "Skipping Verse", new String[]{
                "One for the oven and two for the bed,\nThree for the hat on your grandfather's head,\nFour for the lamp and five for the door,\nSix for the soup and there's always more.\nSeven, eight, nine, turn the key,\nTen, eleven, look at me,\nTwelve for the wall, and stand up straight,",
                "(the last line's been rubbed off the pavement. It's rubbed off every time)"}, null),
            new Lore.Entry("clock", "Why We Face the Wall", new String[]{
                "We don't. I've asked everyone in the building.\n\nBut look at the wallpaper. In every flat, on the wall that's nearest the tower, there's a place about so wide where the pattern has gone dull, as if somebody had stood close to it. A great many times.",
                "Mine's got two. One's lower down. I haven't any children."}, null),
            new Lore.Entry("clock", "Memoir of the Old Guard", new String[]{
                "I was posted under the Ten for thirty weeks. It's not a bad billet. Dry. You guard a box. The box has a lid and the lid has a bar and the bar has me.\n\nIt's red, what's in it. I shouldn't know that. There's a gap.",
                "It twitches. Sixty to the minute, never stops, like a dog dreaming. I got so I couldn't sleep off duty because it wasn't there."}, null),
            new Lore.Entry("clock", "Order: The Usual Business", new String[]{
                "ORDER to the watch.\n\nIt's been put back again. We don't know by whom. The people upstairs will have a run of good nights.\n\nLeave it be for the seven. We're not monsters. Then the ladder party goes up, by the back, in soft boots, and it comes home.",
                "If anyone asks, you're cleaning the face."}, null),
            new Lore.Entry("clock", "A Child's Drawing, Captioned", new String[]{
                "THIS IS MY HOUSE\nTHIS IS MY MUM SHE IS LOOKING AT THE WALL\nTHIS IS MY DAD HE IS LOOKING AT THE WALL\nTHIS IS ME I AM LOOKING AT THE WALL\nTHIS IS THE WINDOW\nTHIS IS WHO IS LOOKING AT US",
                "(On the back, in ink: Very neat. Who's this last one? He hasn't got his hands on.)"}, null),
            new Lore.Entry("clock", "Memoir: The Night I Missed", new String[]{
                "I had a fever and slept through. In the morning my sister asked if I'd slept well, and I said like a stone, and she said, \"We all did.\"\n\nBut her slippers were wet. There was a wet mark from the front door to where she'd stood, and none going back.",
                "I dried them on the stove and I didn't say. That's how you love people, here."}, null),
            new Lore.Entry("clock", "Police Note: Reports of a Tall Shape", new String[]{
                "NOTE TO THE SERGEANT. That's the fourth this year. Always a visitor. Always \"very tall\", \"no face\", \"after midnight\".\n\nI've told them all what I'm supposed to tell them. Twelve strikes and then morning.\n\nI'll only say, sir, that my boots were by the bed when I went to sleep, and I woke with them on."}, null),
            new Lore.Entry("clock", "A Soldier's Doubt", new String[]{
                "They say it's a weapon. I've carried it. It takes four, and it hums in your teeth.\n\nIf it's a weapon why does it only want to go up?",
                "You set it on the floor and by morning it's turned itself, a quarter inch, towards the tower. Every night. We turn it back. I'd like to be told what we're doing. I'd like it if anybody who told me could look at me while they did."}, null),
            new Lore.Entry("clock", "Letter: To My Father", new String[]{
                "Dad,\n\nThey've given me your lamp and your round. I found your notebook under the seat. It's all times, and then there's one page that's not.\n\nYou've written \"it only wants to know the way home, and so would you.\" And then the times again.",
                "I don't know what that's about. I've left it in the book. I've put a biscuit in the tin, like you did, and I haven't asked who eats it.\n\nRollo"}, null),
            new Lore.Entry("clock", "DSR Field Note: The Folk Themselves", new String[]{
                "FIELD NOTE. They aren't wound up. We looked for a key, a keyhole, a spring. There's none. Please stop putting this in reports.\n\nThey eat and they sleep. They're born small. They're frightened of the usual things and one unusual one.",
                "They count under their breath when they're worried. When they're happy they lose count. I've seen it twice. It's worth coming all this way for."}, null),
            new Lore.Entry("clock", "Memoir of a Librarian: What the Books Don't Say", new String[]{
                "A schoolboy asked me for a book about the hour after twelve. I said, \"One. It's called One. Aisle four.\"\n\nHe said, \"No. The other one.\"\n\nI've been a librarian all my life and I have never been so tempted to say there was no such book, because there is, and I've had to move it."}, null),
            new Lore.Entry("clock", "The Little Shelf on the Six", new String[]{
                "There's a shelf in the wall by the canal steps. It's got a candle on it, and a cup, and a hand off a clock. You're meant to go by without looking. Everyone does, and there's always a new candle.\n\nI asked the woman who sweeps there. She said it's for one of theirs who went up a ladder and didn't come down the same.",
                "I said did he die? She said, \"Would that need a candle every night?\""}, null),
            new Lore.Entry("clock", "Traveller: The Funeral at Two", new String[]{
                "I didn't know him. He'd sold me a hat. But at two o'clock the whole street shut and it seemed wrong to stand there, so I went with them.\n\nThey walk to the Seven. There's a stone with a clock in it, and it's going, and somebody in the family opens the glass and puts one finger on it.",
                "That's all. Nobody says anything. Then they all look at their own watches, and go back, and nobody's late."}, null),
            new Lore.Entry("clock", "Rumour: The Glass Room", new String[]{
                "Hedda at the canteen says there's a room under the Ten with a window in it, and it isn't a window to outside.\n\nShe says there's one of us behind it. Well. She says it was.",
                "She says it was caught the only way you could, by a man who stood quite still and let it come. She says they've put a clock where it can see it, to be kind, and they had to take it away again."}, null),
            new Lore.Entry("clock", "Rumour: The Second Keeper's Ladder", new String[]{
                "The back of the Twelve's got a door. No handle. You'd only find it if you'd been told, and nobody's been told, so I couldn't say how everybody knows.\n\nThe key was lost with the Second Keeper.",
                "I don't believe that. You don't lose a key in this town. You put it somewhere, and then you make sure people think you haven't."}, null),
            new Lore.Entry("clock", "Lamp Rhyme", new String[]{
                "Lamp, lamp, stay yellow for me,\nYellow at one and yellow at three.\nLamp, lamp, if you go grey,\nI'll shut my door and look the right way.\n\n(Chalked on the wall by the school, low down.)"}, null),
            new Lore.Entry("clock", "DSR Note: On the Two Names", new String[]{
                "NOTE. An earlier party wrote that these people pray to a tall thing with tentacles. We've been here a month, and we've asked in every district.\n\nThey've never heard of him. We drew a picture. One lady said, \"Poor soul, he's got no hands.\"",
                "We believe the earlier party had walked a long way through the Lattice first, and was tired. Struck from the record."}, null),
            new Lore.Entry("clock", "Memoir: A Grey Light", new String[]{
                "I only saw it because I'd got up for a glass of water, and I only got up because I'm not from here.\n\nAll the lamps were grey. A car had stopped in the road with its door open and the driver looking over his shoulder, with his face to the tower.",
                "Something was walking up between the houses and trying the doors. Not hard. The way you'd try them if you'd lost your key. I got under the table. I'm not proud. I heard our door handle go down, and stop, and come up."}, null),
            new Lore.Entry("clock", "A Medic's Note", new String[]{
                "ADMITTED: a visitor, 03:00, found sitting in a coal hole with the lid on.\n\nPulse fast. Breathing, a lot of it. No wounds. Asked to be put in a room with no windows.",
                "Asked us, over and over, what time it was. We told him. He asked if we were sure. We've never been asked that before, and Nurse Bezel had to go and sit down."}, null),
            new Lore.Entry("clock", "Notice: Founders' Day", new String[]{
                "FOUNDERS' DAY, in the plaza, at noon.\n\nThe Mayor will start a clock. The band will play the tune. There'll be twelve sorts of cake.\n\nA minute's silence will be kept for the Second Keeper, who gave the town so much of his time.",
                "Last year the silence ran over. This year somebody will be in charge of it."}, null),
            new Lore.Entry("clock", "Notice: Gate Hours", new String[]{
                "THE GATES (XII, III, VI, IX)\nOpen at six. Shut at nine.\n\nIf you find yourself outside after nine, walk to the nearest gate and wait by it. You'll be let in at six. You won't be asked.\n\nDo not call up to the gateman. He's facing in."}, null),
            new Lore.Entry("clock", "Memoir of a Farmer", new String[]{
                "I've the first farm past the VI. Two fields, a barn, a horse that knows what day it is.\n\nWe bring it all in by cart. People in town think it comes from the market. I've had it said to my face, over a crate of my own carrots, \"You ought to try the market.\"",
                "It's good land. It goes on for ever. I've only ever needed the two fields."}, null),
            new Lore.Entry("clock", "Cart List, Thursday", new String[]{
                "12 sacks flour\n40 doz. eggs\n9 churns\n1 crate pears, hard\n1 pig (visiting)\n1 grandmother, to be set down at the Hospital, back by five\n1 letter for \"the little one at the bakery\"\n\n(Gateman's hand:) all in order. Pig says good morning"}, null),
            new Lore.Entry("clock", "The Light From the Rim", new String[]{
                "If you sleep in a hayloft two miles out you'll see it: a glow on the clouds with a slow bright bit going round in it, like somebody stirring.\n\nMy grandfather used to tell the time by the clouds. He'd lick a finger and hold it up, but that was for show.",
                "There was a night he took us all down to the cellar, and he hung his coat over the window. He said there was a storm. It was the stillest night I can remember."}, null),
            new Lore.Entry("clock", "What Is in Crate 7", new String[]{
                "Crate 7 has been in the warehouse since before the warehouse. It's on every list. It's on this list.\n\nIt's been signed for eleven times. Nobody's signed it out.\n\nRufus says he put his ear on it and it was ticking. I said Rufus, you're ticking. He went very quiet, and he's moved to nights."}, null),
            new Lore.Entry("clock", "Grocer's Memo", new String[]{
                "Staff please note:\n\nThe visitors like the red apples. Let them take one. They don't have the right money and we wouldn't know what to do with it.\n\nIf one's crying in the tins, leave it alone for five minutes, then ask if it's found everything.",
                "Whoever has been putting the clocks in with the cheese: it isn't funny, and it's upset the cheese."}, null),
            new Lore.Entry("clock", "Nobody Comes by Air", new String[]{
                "A visitor asked if anything ever flies over. Birds, I said. He said no, bigger. I said geese.\n\nHe told me that where he's from there are houses that go up in the sky with people in, having their dinner.\n\nI've been back to my window all week. I don't think I'd like it. But I've moved my chair."}, null),
            new Lore.Entry("clock", "The Low Road", new String[]{
                "Behind the canal there's a stair that goes down to a grating. The lads dare each other. You go down, you touch it, you come up.\n\nIt's warm. That's all there is to it. It's warm and it breathes, out for a bit, and then in.",
                "One of ours put his hand through and pulled it back so quick he sat down. He said something had gone by. He said it hadn't been going for him. It had just been going."}, null),
            new Lore.Entry("clock", "A Cook's Note: Pie", new String[]{
                "To whoever's on after me.\n\nCut it in twelve. You'll have one over. I don't know how. I've cut it in twelve in front of witnesses.\n\nDon't eat it. Don't give it to anybody. Put it out on the back step at closing, with a fork. In the morning the plate's clean, and it's been washed."}, null),
            new Lore.Entry("clock", "Hospital Supply Slip", new String[]{
                "WANTED:\nOil, light, 2 cans\nBandage (for visitors), 1 roll\nHat pins\nA new clock for Ward 4. This one frightens Mr. Ambler\nA screen for Ward 4, so Mr. Ambler can't see where the clock was"}, null),
            new Lore.Entry("clock", "Quartermaster: Boots", new String[]{
                "BOOTS, black: 120 pair.\nBOOTS, soft, felt soles: 4 pair.\n\nQuery from above: why have we four pair of felt boots?\nReply: for the ladder party, sir.\nQuery: what ladder party?\nReply: quite right, sir."}, null),
            new Lore.Entry("clock", "Parts Go Up", new String[]{
                "Every Friday a man comes with a barrow for whatever we've made. Wheels, pins, a chain, once a thing like a fish-hook as long as a bed.\n\nHe goes in at the foot of the tower and he comes out with an empty barrow.",
                "I've done the sum. I've been here a good while and I've done it carefully. It would have to be full to the top, ten times over. I asked him where it all goes. He said, \"Up.\" He was looking down."}, null),
            new Lore.Entry("clock", "Letter: The Hand Goes Over", new String[]{
                "Dear Ivy,\n\nOur new flat is on the Four, on the corner, so we get it both ways. The big hand comes along the avenue once an hour, all lit up, and there's a sort of grinding in the road, and the buses go with it like ducks.",
                "Baby won't sleep until it's gone by. Then she's off. I lie there and count how long till the next one, and then of course I know exactly how long.\n\nCome and stay. Come on a Tuesday. We don't have them but I live in hope."}, null),
            new Lore.Entry("clock", "A Child's Question", new String[]{
                "Why does the clock have a face if it hasn't got a mouth?\n\n(Answer, in red:) So that nobody can ask it.\n\n(Under that, in pencil:) it has it opens at night"}, null),
            new Lore.Entry("clock", "Notice: The Canal", new String[]{
                "THE CANAL runs under the wall at the Six and comes in again at the Six. This has been looked into.\n\nBathing: no.\nBoats: no.\nDropping things in to see if they come round again: they do. Please stop. It took all morning to get the piano out."}, null),
            new Lore.Entry("clock", "Soldier's Log: A Quiet One", new String[]{
                "00:00 Tower strikes. Counted.\n00:00 Counted again, since I'd lost my place.\n00:01 All quiet.\n\n(In the margin, small:) Why have I written midnight twice. Why's my tea cold. I'd only just poured it."}, null),
            new Lore.Entry("clock", "Traveller: I Followed the Barrow", new String[]{
                "I followed the brass barrow, because I wanted to see where it went.\n\nHe left it at the foot of the stairs and took off his cap. There's a hatch there. He tipped the lot in. It went down for a long while. I listened. It never hit anything. After a bit the sound just joined in with the rest.",
                "He put his cap back on and he saw me. \"Feeding time,\" he said, and winked, and all the way home I tried to decide if it was a joke."}, null),
            new Lore.Entry("clock", "DSR Field Note: Supply", new String[]{
                "FIELD NOTE. Earlier reports of flying supply ships are withdrawn. The officer had been looking at the sun behind a church tower, except that it isn't a church.\n\nFood comes in by cart. Brass is made in the Four. People come on the bus.\n\nWe've traced the food and the brass. We haven't traced the bus."}, null),
            new Lore.Entry("clock", "Note: What We Do with the Empty Crates", new String[]{
                "Beds. Hutches. A very good boat, which we weren't allowed to keep.\n\nHester's lad put four of them end to end in the Eleven and lived in it for a week. He said it was more finished than the houses."}, null),
            new Lore.Entry("clock", "Memoir of a Builder: The Timber", new String[]{
                "It's already cut when it gets here. It's already got the pencil marks on it, where to saw, in my writing.\n\nI don't remember measuring it. I used to think about that. Now I check the marks, and they're right, and I saw."}, null),
            new Lore.Entry("clock", "Slip, Pinned to a Bun", new String[]{
                "FOR THE NIGHT WATCHMAN.\n\nOne bun. One flask.\nIf it goes on longer than it should, there's a second bun under the first.\nDon't look for who left it. Somebody left them for me."}, null),
            new Lore.Entry("clock", "Rumour: The House That's Finished", new String[]{
                "There's one in the Eleven that's got a back. Everyone who works out there knows somebody who's seen it.\n\nYou go in and there's a hall and a stair and a table laid. It's all done properly, skirting, everything. The lamps work.",
                "Nobody's ever found it twice, and it isn't because it moves. Nothing moves here. It's because nobody's ever wanted to go in and find out who'd finished it."}, null),
            new Lore.Entry("clock", "Police Report: Standing in the Road", new String[]{
                "REPORT. 06:01. A visitor came to the desk and said that at midnight all the constables on the Three were standing in the road with their backs to her, and that she'd asked every one of them for help.\n\nEntered in the book. Tea given.",
                "I was one of the constables on the Three. I'd like it noted that I'd have helped. I'd like that put down somewhere."}, null),
            new Lore.Entry("clock", "Case File: The Door on the Eight", new String[]{
                "CASE 114. Mr. Copperfield of the Eight says his front door was tried in the night. He heard the handle go down and come up.\n\nNo footprints. A long scuff on the path, then nothing for four yards, then another long scuff.\n\nHe's been told it was the wind. He's asked us to come and say that again at midnight."}, null),
            new Lore.Entry("clock", "Night Patrol Notes", new String[]{
                "PATROL. Nine till six. Two of us on foot, one in the car.\n\n21:00 Doors locked. All together. Nice sound.\n23:15 A visitor, under a lamp. Asked its business. It said it was counting. We said carry on.\n03:00 Cat. Asked its business.\n05:58 Quiet. The lamps hum before they go out. If there's two of you, you can do it in thirds."}, null),
            new Lore.Entry("clock", "Taser Log", new String[]{
                "TASER LOG. One entry this week.\n\nHour 8: subject struck a lamp. Subject warned. Subject struck again. Subject tasered.",
                "Subject was a Late One, a tall wanderer. It looked at me with something that was not anger. It said, \"I only wanted to see if it was real.\"\n\nIt was released at two. I was told it left by the same crack it came in."}, null),
            new Lore.Entry("clock", "Missing Lamp Report", new String[]{
                "REPORT. A streetlamp in the Eleven. The pole's there. The glass is there. We were told there'd be a light in it.\n\nThe builders say it was lit at the opening, with a band and a ribbon, and it stayed on for the whole tune.",
                "Officer's note: stood under it an hour. You do get the feeling it's trying."}, null),
            new Lore.Entry("clock", "Officer Notes: The End of the Street", new String[]{
                "The cul-de-sac at the end of Willow is the quietest street in the town.\n\nNothing happens there. Nobody drives. The lamp at the center burns the whole night through and nobody has ever been seen to light it.",
                "I patrol it twice an hour. I always stop at the circle, where the road turns back on itself. It is a very good place to stand and think.\n\nI have never reached a conclusion. It does not feel like a place for conclusions."}, null),
            new Lore.Entry("clock", "Armoury Inventory", new String[]{
                "ARMOURY, the Ten.\nRifles: 80\nRounds: 12,000\nBells: 4\nHelmets: 120\nLong box, red cloth, lid barred: 1 (EMPTY)\n\n(Below, in another hand:) empty since when?\n(Below, in a third:) don't write that down. fetch a ladder"}, null),
            new Lore.Entry("clock", "Order: Sentries", new String[]{
                "TO ALL SENTRIES.\n\n1. On the stroke of twelve you will be facing the tower.\n2. I am aware you'll be facing it anyway.\n3. I'd like it to have been an order.\n\nCapt. Morrow"}, null),
            new Lore.Entry("clock", "Motor Pool Log", new String[]{
                "Truck 1: runs.\nTruck 2: runs. Horn sticks at noon.\nTruck 3: won't start. It was running when it was parked. It was running when the driver got out. There's a pair of gloves on the seat and he hasn't been back for them.\nTruck 4: used for the ladder. Tyres muffled. Wash the red off before Thursday."}, null),
            new Lore.Entry("clock", "A Soldier's Letter Home", new String[]{
                "Dear all,\n\nIt's a good posting. The food's hot. We guard a hut with nothing in it, and there's a lift in the floor of the nothing.",
                "There's something down there that isn't ours. It's got levers. It hasn't been run since before the Captain. He told us what'd happen if anyone tried, and all it was is, \"You'd be gone, and I'd have to write to your mother.\"\n\nSo I'm writing first. I haven't tried it.\n\nFergus"}, null),
            new Lore.Entry("clock", "Recipe: Six O'Clock Loaf", new String[]{
                "Flour, a stone. Water, warm. Salt. A little of yesterday's.\n\nSet it at midnight and go to bed.\n\nIf you set it on a night when it's risen twice as high as it should by one, don't sell it. There's nothing wrong with it. It's only had longer than anybody else."}, null),
            new Lore.Entry("clock", "A Child's Diary", new String[]{
                "I am 12 days old. I got new shoes.\n\nI saw a visitor and she had FIVE FINGERS on each hand like a pair of gloves.\n\nMum said never stay up. I said why. She said because I said. I said what happens. She said NOTHING HAPPENS, that is what is so awful about it.",
                "Then she gave me a jam one."}, null),
            new Lore.Entry("clock", "Garden Note", new String[]{
                "The sunflowers don't follow the sun. They follow the big hand. You can hear them creak round, about ten past.\n\nI put one in a pot in the shed to see what it would do in the dark. In the morning it was bent right over with its face against the wall.",
                "I've moved it back out. I said sorry to it."}, null),
            new Lore.Entry("clock", "Bus Day", new String[]{
                "We don't have birthdays, those of us that came by bus. We have bus day. You go down to the depot, and they let you sit in the seat.\n\nI went on my own this year. The driver switched the engine on for me, just so it'd shake.",
                "I shut my eyes. For a second I nearly had it. There was a kitchen. There was somebody in it with their back to me, and they were just about to turn round."}, null),
            new Lore.Entry("clock", "Note: The Cars", new String[]{
                "Please, whoever is driving the blue car: slow down.\n\nIt does not hurt anyone. But it is the only thing in this town that goes fast, and the children run to the window to watch, and then they are sad when it has gone.",
                "Also: please, the car should stop for the child on Third. The child does not look both ways. It looks at the car."}, null),
            new Lore.Entry("clock", "Signs, to Be Put Up This Week", new String[]{
                "OPEN.\nSHUT.\nBACK AT TEN. (Do not put this up unless you'll be back at ten.)\nPLEASE DON'T ASK FOR A BAKER'S DOZEN.\nMIND THE STEP.\nMIND THE OTHER STEP.\nVISITORS WELCOME. (The one we had fell down. Someone's put it back with better nails.)"}, null),
            new Lore.Entry("clock", "Complaint: The Lamp on the Corner", new String[]{
                "To the Neighborhood Committee.\n\nThe lamp on the corner is too bright. It shines into my bedroom and I cannot sleep.\n\nI have asked it to dim. It has not.",
                "Reply from the Committee: we have asked it. It says it cannot. It says it is not a lamp.\n\nWe have decided to hang a curtain."}, null),
            new Lore.Entry("clock", "Pool Rules", new String[]{
                "THE POOL, behind the Estate.\n\n1. No running.\n2. No diving.\n3. No touching the water after the chime.\n4. If you see a face under the water, it is not yours. Do not wave.",
                "5. If the water is warm, leave. If it is cold, leave faster."}, null),
            new Lore.Entry("clock", "Inscription on a Park Bench", new String[]{
                "In memory of the one who sat here and is stopped.\n\nIt came every day at hour ten and watched the pond.\n\nIt did not say anything. It did not need to. We sat beside it and we all watched the pond together, and it was the best part of the day."}, null),
            new Lore.Entry("clock", "The Chime Sheet", new String[]{
                "THE CHIME. Posted by the Town Hall.\n\nOne at one, and so on up.\nAt twelve, twelve.\nThe bell weighs four tons. It was cast in one pour, and it was cracked before it was hung. The crack only sounds on some nights.\n\nThe ringer is deaf. That was in the advertisement."}, null),
            new Lore.Entry("clock", "Hat Repair Notice", new String[]{
                "HATS MENDED. Hour 8 to 16.\n\nPolice caps, helmets, hard hats, chef's hats, visors, berets, flats.\n\nBring your hat and your reason. We do not ask what happened to it. We only sew.",
                "Note: a hat is not a thing you can lose. It is a thing that comes off. Please come in and let us put it back."}, null),
            new Lore.Entry("clock", "Weather Note", new String[]{
                "RAIN, 14:00 to 14:25. Everybody was indoors by 13:59.\n\nFOG on the canal till nine. The big hand came through it all lit up and you could see the whole beam, from the tower to the wall, solid as a plank.\n\nSNOW: once. It came down in the ordinary way, but everyone will tell you it landed on the beat."}, null),
            new Lore.Entry("clock", "Traveller: Day Seven", new String[]{
                "I've got a favourite café. I've got a usual. A man I don't know asked after my knee.\n\nI came to find out what was wrong with this place, and I've been here a week and I've only found out what was wrong with me.\n\nI'm on the list for a room."}, null),
            new Lore.Entry("clock", "Traveller: The Cashier and the Sea", new String[]{
                "A cashier asked me, quietly, what the sea was.\n\nI said: a great deal of water, moving. It said: how much? I said: more than you could count. It said: and it does not stop?",
                "I said: it never stops. It looked at me for a long time. Then it said, \"That sounds terribly tiring,\" and gave me my change.\n\nI think it was joking. I think it was the first joke I have heard in this place."}, null),
            new Lore.Entry("clock", "Traveller: I Brought a Gift", new String[]{
                "I brought a small clock with a face, a real one, with hands that move.\n\nI gave it to a child. It held it for a very long time. Then it said, \"It is so small.\"\n\nI said it was a clock. It said, \"It is a person.\" And it put it gently down and would not touch it again."}, null),
            new Lore.Entry("clock", "Traveller: I Left", new String[]{
                "I went back up the avenue to the Twelve with my bag. They said goodbye. All of them, one at a time, by name, all the way up.\n\nAt the gate Marnie from the bakery gave me a loaf and told me the time. I said thank you. She said, \"No, take it. You'll want it.\"",
                "It's on my kitchen table, back home. It's still warm. All my clocks agree with it."}, null),
            new Lore.Entry("clock", "Traveller: Second Crossing", new String[]{
                "I came back.\n\nThe town was the same. The lamps were the same. But a baker I had met on my first visit looked at me and said, \"You have changed.\"\n\nI said, \"I have been away three days.\" It said, \"We have been here forty thousand hours.\" And it handed me a loaf, warm, and said, \"Welcome, Late One.\""}, null),
            new Lore.Entry("clock", "DSR Recommendation: Leave Them Be", new String[]{
                "RECOMMENDATION. That nobody be sent.\n\nThey aren't hostile, or a resource, or a mystery we've any right to. They're nine hundred people who get up at the same time.\n\nSomething in the arrangement is wrong, and most of them don't know it, and the ones who do have asked us not to go on about it.",
                "Counter-recommendation (field staff, unsigned): then at least tell people to shut the door."}, null),
            new Lore.Entry("clock", "Notice: Library Hours", new String[]{
                "THE LIBRARY is open from eight until six.\n\nBooks may be kept for twelve days. There's one book out at present that's been out for longer. If you've got it, you needn't bring it back. We'd only like to know how it ends."}, null),
            new Lore.Entry("clock", "Notice: Hats", new String[]{
                "HATS, so that everybody knows:\nPolice, blue. Fire, red. Post, grey. Builders, yellow. Cooks, white and tall. Army, green, and don't touch it.",
                "Please don't swap. Two people swapped in the spring, for a joke, and went to each other's homes for their tea. It was three days before either of the wives said anything, and then it was only that he'd improved."}, null),
            new Lore.Entry("clock", "Notice: Quiet After Ten", new String[]{
                "Residents are asked to keep quiet after ten.\n\nThis includes pianos, mangles, and Mr. Swingle.\n\nIf you hear anybody walking on the roof with a very long gap between the steps, please do not bang on the ceiling with a broom."}, null),
            new Lore.Entry("clock", "Notice: Things to Report", new String[]{
                "PLEASE REPORT:\na bus that's early\na lamp that's grey\na clock that's wrong (a WHOLE HOUSE of clocks that are wrong: walk, don't run, to the station)\nyourself, if you see yourself\n\nPLEASE DO NOT REPORT:\nwhat the visitors tell you they saw at night"}, null),
            new Lore.Entry("clock", "Notice: To New Arrivals", new String[]{
                "You will be asked to join something. It's best to choose early. There is:",
                "the choir (Monday)\nthe other choir (Monday, for people who've fallen out with the choir)\nbowls\nthe Society for Walking Round\nthe Society for Walking Round the Other Way (three members, meets after dark)"}, null),
            new Lore.Entry("clock", "About the Thing in the Beams", new String[]{
                "A visitor told us that before you get here you've to go past somebody in a cage who's got no one to talk to.\n\nWe've had a whip-round. There's a scarf, and some biscuits, and a clock with a good loud tick.",
                "If you're going back that way, would you take it to him? Nobody here's ever been. We don't like to think of him not knowing what time it is."}, null),
            new Lore.Entry("clock", "DSR Field Note: Momo in the Clock Dimension", new String[]{
                "DSR Field Note. Subject: MOMO.\n\nConfirmed: she follows a crossing party through a seam. She has been seen walking the town's roads at an even pace, never running, and she has never been seen to eat.",
                "The residents flee. The soldiers fire. Neither slows her. Any resident she comes near does not get up again.\n\nNote: she does not appear to hunt the residents. They are simply in her way. Advise all field staff to cross alone, and not to be hunted."}, null),
            new Lore.Entry("clock", "Traveller: She Followed Me In", new String[]{
                "I stepped through the crack and I knew, before I turned, that she was behind me.\n\nYou do not hear her. You feel the air go thin. I turned and she was standing in the road, tall and white, and the whole street was already running.",
                "She did not look at them. She looked at me. I ran into a house and shut the door, and through the window I watched the clock guys scatter like leaves.\n\nShe stood there a long time. Then she walked away. I do not know why. I have not stopped shaking."}, null),
            new Lore.Entry("clock", "Police Report: The White Woman at the Hospital", new String[]{
                "INCIDENT. 17:20. The hospital, the Three.\n\nA tall white figure entered by the front doors. Staff and patients ran. Two did not. Two were stopped.\n\nOfficers attended. Tasers were drawn. The figure did not seem to notice them.",
                "She walked the length of the ward and out through the rear wall, as if it were not there.\n\nNote: the Late One she was following was found in the cellar, alive and unhurt. It would not speak. We gave it tea."}, null),
            new Lore.Entry("clock", "Memoir: Everyone Ran", new String[]{
                "I was at the till when I heard the shout. \"She is on the One!\"\n\nI did not stop to think. I dropped the coins and ran, and so did every customer, and the shop was empty in the time it takes to say it.",
                "I hid in the cold room with the cheese. I counted to four hundred. When I came out, the street was quiet and a lamp lay broken on the road.\n\nWe do not know her name. We say \"the White Woman.\" We say it very softly, in case."}, null),
            new Lore.Entry("clock", "Soldier's Log: Four Hundred Rounds, Again", new String[]{
                "LOG. She was here again, behind a visitor, as she always is. Fire opened at forty paces from the fence.\n\nShe stops for it. I'll say that. She doesn't fall down, but she stops, and it lets whoever it is get through a door.",
                "So that's what we're for. I'd wondered. I've put it in the log as \"Engaged. Some effect.\""}, null),
            new Lore.Entry("clock", "A Child's Rhyme", new String[]{
                "Who is tall and who is white,\nwho walks the road in the long night?\nDo not run, do not hide,\nshe knows where the quiet ones abide.",
                "(Teacher's note: the children chant this at the skipping rope. We have asked them to stop. They are not unkind. They are afraid, and a rhyme makes it small.)"}, null),
            new Lore.Entry("clock", "Note: What to Do About the White Woman", new String[]{
                "Pinned up in the bakery, the One.\n\nIF SHE COMES: let the visitor in first. She's after them, not us. Then shut the door. Then you can be frightened.\n\nDon't throw rolls at her. Barnaby threw rolls. We were all very proud of him, and we never want to see it again."}, null),
            new Lore.Entry("studio", "Session Log, Live Room B", new String[]{
                "SESSION LOG\nLive Room B. Booked by the hour.\n\n19:00  Load in. Four of them, no names on the sheet.\n19:40  Levels. Drums first. Kick is fine. Kick is very fine.\n20:15  They want the room tone on its own. I roll for ninety seconds of nothing.",
                "20:17  Playback of the room tone has a count-in on it. Someone counting to four, quietly, before the nothing starts.\n20:18  Nobody in the room was counting. I asked. They looked at the speakers, not at me.\n20:30  Session ended early. They left the kit up. They did not come back for it."}, null),
            new Lore.Entry("studio", "Engineer's Notes: The Hum", new String[]{
                "Not the fan. I stopped the fans on Tuesday and it is still there. Not the lights, I went round with a meter. Not the desk, the desk was off at the wall.\n\nIt is a note. About a low B flat, a hair sharp. It sits under everything I record and I cannot notch it out without taking the room with it.",
                "Wednesday: I think the speakers are making it. Not playing it, making it, the way a glass sings if you wet a finger. I put a hand on the big pair in the control room. They are warm. They have been off since Monday."}, null),
            new Lore.Entry("studio", "Booking Sheet, Week 41", new String[]{
                "MON  Rehearsal 1   - cancelled\nTUE  Rehearsal 2   - cancelled\nWED  Live Room A   - the Four (again)\nTHU  Live Room A   - the Four (again)\nFRI  Live Room A   - the Four (again)",
                "Note in the margin, different pen:\nThe Four have paid for the rest of the year. In cash. They have never been seen to arrive.\nPlease stop booking over them. The rooms do not like it."}, null),
            new Lore.Entry("studio", "A Letter from the Band", new String[]{
                "Dear whoever keeps the keys,\n\nWe are sorry about the mirrors. We did not break them. They were like that when we got in, and the room on the other side of the glass was already ruined, and already had the lights on.",
                "We played to it, in the end. We could not think what else to do. It seemed rude not to.\n\nIt clapped. Not loudly. One pair of hands, a long way off. We have not recorded since.\n\nWith love and apologies,\nthe band"}, null),
            new Lore.Entry("studio", "Maintenance: Ceiling Fans", new String[]{
                "Fans in Rooms 3, 4 and 7 turn the wrong way for the season. Reversed the switch. Next day they had turned back.\n\nFan in the long rehearsal hall runs with the breaker off. I watched it for twenty minutes. It does not seem to know.",
                "Do not stand under the long hall fan when it slows. It slows when something is about to be said.\nSigned off by nobody."}, null),
            new Lore.Entry("studio", "Speaker Cabinet Inventory", new String[]{
                "Black two-ways, pole mount: 6\nBlack two-ways, floor: 14\nBlack subs, stacked pairs: 3\nSpare drivers: 0\n\nCount by the door does not match count by the desk. The desk count is higher. It has been higher every week. Nobody has bought speakers.",
                "Added in pencil: one of the subs faces the door now. It did not, yesterday. I turned it back. It is facing the door."}, null),
            new Lore.Entry("studio", "The Street Under the Stage", new String[]{
                "Told to me by the man who tuned the pianos.\n\nUnder the big stage there is a door nobody has the key for. It is not locked. It is just that nobody has ever wanted to open it enough.",
                "He opened it once. A street, at night. Wooden houses, a fire hydrant, a sky full of stars, and a red light that came from nowhere he could see.\n\nHe said the road went one way, to a tunnel, and that he walked it. He said when he came out of the tunnel he was at the start again, and he did not say how many times he did that."}, null),
            new Lore.Entry("studio", "Notes on the Street: Houses", new String[]{
                "Someone's pencil, on the back of a booking sheet.\n\nLoop 1: the door of the third house on the left is open.\nLoop 2: the second on the right. The third on the left is shut.\nLoop 3: the first on the left. A lit window with someone in it.",
                "Loop 6: only one lamp working.\n\nIt is always one house. It is never the same house. If you stop looking for the pattern, there is a door open.\n\nGo in. Do not run. Keep your footsteps quiet; they are too loud there."}, null),
            new Lore.Entry("studio", "Test Tone", new String[]{
                "To whoever plays the test tone through the big speakers at night:\n\nI know it is you. I recorded the room with every machine switched off and the tone is on the tape. 1 kHz, steady, then a click, then someone counting in.",
                "It is a good count-in. Steady. Professional.\n\nI only ask that you stop doing it while I am in the booth. It is very hard to mix with somebody listening."}, null),
            new Lore.Entry("studio", "Fire Door Checklist", new String[]{
                "Stage door, rear corridor: OK. Opens onto the stair.\nStage door, east corridor: OK. Opens onto the stair.\nStage door, the one at the end of the back corridor with no sign: not checked.",
                "Reminder: a stage door marked EXIT always goes up. A door without the sign goes somewhere else, and goes there once. Do not use the unsigned door to test it. Do not send an intern."}, null),
            new Lore.Entry("offices", "Memo: Floor Numbering", new String[]{
                "MEMO\nTo: All floors\nRe: Floor numbering\n\nThere are six floors. Staff who have been given a desk on another floor should come back to one of the six and ask again.\n\nThirteen is a painting error."}, null),
            new Lore.Entry("offices", "Memo: Lights on Five and Six", new String[]{
                "MEMO\nTo: All floors\nRe: Lights, 5 and 6\n\nLights on the upper floors are off to save power. They will go back on when the upper floors are in use.\n\nPlease stop reporting that they are in use."}, null),
            new Lore.Entry("offices", "Printed Email: The Smell", new String[]{
                "From: Facilities\nTo: Floor 4\nSubject: RE: RE: RE: carpet\n\nWe came up and looked. It is damp. We could not find what it is damp from. There is no pipe above it.",
                "We put a fan on it.\n\nWhen we came back for the fan the carpet was dry and the fan was wet."}, null),
            new Lore.Entry("offices", "Printed Email: Who Is Printing", new String[]{
                "From: Copy Room\nTo: Everyone\nSubject: Who is printing\n\nSomebody keeps sending jobs to the copier by the lifts at night. One page each time.\n\nI kept a few. They are all this email."}, null),
            new Lore.Entry("offices", "Out of Office", new String[]{
                "AUTOMATIC REPLY\n\nThank you for your message. I am out of the office.\n\nI have been out of the office since Monday. I went out by the stairs. I will reply when I find the car park.",
                "If it is urgent, please contact my desk. Someone is sitting at it."}, null),
            new Lore.Entry("offices", "Performance Review", new String[]{
                "PERFORMANCE REVIEW\n\nAttendance: Perfect\nPunctuality: Perfect\nLeaves desk: No\nGets on with others: Has not been seen to blink\n\nManager's comments:\nA quiet member of the team. Always facing the right way when I come in.",
                "Goals for next year:\n1. Speak up in meetings\n2. Learn everyone's faces\n3. Stop wearing mine\n\nSigned: (the same signature, twice)"}, null),
            new Lore.Entry("offices", "Evacuation Plan", new String[]{
                "IN CASE OF FIRE\n\nFloors 1 to 6: use the stairs. Do not use the lifts.\nFloors 7 to 11: stay where you are.\nFloor 12: there is no fire.",
                "Assembly point: outside.\n\n(Under this, in pencil: WHERE)\n\n(Under that, in a different pencil: follow the green ones, they mean well)"}, null),
            new Lore.Entry("offices", "Agenda, Weekly Meeting", new String[]{
                "AGENDA\n\n1. Apologies\n2. Last week's minutes\n3. The empty chair\n4. Any other business\n5. Apologies\n6. Last week's minutes\n7. The empty chair",
                "8. Any other business\n9. Apologies\n10. Last week's minutes\n11. The empty chair has been taken\n12. Close the door"}, null),
            new Lore.Entry("offices", "Three Sticky Notes", new String[]{
                "(yellow) water cooler man coming thursday\n\n(yellow) which thursday\n\n(pink) he came. he filled them all. nobody let him in"}, null),
            new Lore.Entry("offices", "Note on a Desk", new String[]{
                "If you're reading this you came up from the yellow rooms. So did I. It's better here. There's water, and the lights are the right colour.",
                "Don't stay long enough to pick a desk. I picked one by the window for the rain.\n\nIt took me a week to notice the rain is always on the same second."}, null),
            new Lore.Entry("offices", "Lift Log", new String[]{
                "LIFT 2, ENGINEER'S LOG\n\nCalled out: stops at floors with nobody waiting.\n\nTested up and down forty times. Fault confirmed, about one run in nine.",
                "Rode it to see. The doors opened on 4. Nobody there. They stayed open about as long as it takes someone to walk in.\n\nThen it closed and it was slower going down.\n\nNo fault found."}, null),
            new Lore.Entry("offices", "Mail Room, Returned", new String[]{
                "RETURN TO SENDER\n\nReason (tick one):\n[ ] Moved away\n[ ] Not known here\n[ ] Refused\n[x] Other",
                "The name on this envelope is on a desk on three. We put it on the desk. It was back in the slot in the morning, opened, with a reply in it, to you."}, null),
            new Lore.Entry("offices", "Someone's Way Out", new String[]{
                "Exits I have tried:\nEXIT by the lifts, a wall\nEXIT past reception, a cupboard\nEXIT on two, the same cupboard\nEXIT over the window, a window",
                "The only door I ever felt wind under had no sign over it. Top floor, by the stairs. I didn't have a torch so I went back for one.\n\nI've been round that floor nine times now."}, null),
            new Lore.Entry("home", "Shopping List", new String[]{
                "milk\nbread\neggs\nlightbulbs (the round ones)\nmore lightbulbs\nbirthday candles\nmilk\ncarpet cleaner\nsomething for the smell\nmilk"}, null),
            new Lore.Entry("home", "Note on the Fridge", new String[]{
                "Back soon.\nDinner's in the oven.\n\nDon't wait up, and don't wait downstairs.\n\nx"}, null),
            new Lore.Entry("home", "Child's Drawing", new String[]{
                "(Crayon. A house with a red roof and a yellow sun. It has one door, four windows, and stairs. The stairs start at the door and go up the wall, over the roof, and off the top of the paper.)",
                "(On the back, in the same crayon:)\n\nMY HOUSE\nby me\n\n(Under it somebody else has written the date, then crossed it out, then written it again.)"}, null),
            new Lore.Entry("home", "Estate Agent's Sheet", new String[]{
                "A WARM AND WELCOMING FAMILY HOME\n\nBedrooms: 3\n(crossed out) 4\n(crossed out) 11\n(crossed out) ask\n\nBathrooms: yes\nGarage: yes, but not for a car",
                "Original carpets throughout.\nLight, airy, and quiet at all hours.\n\nViewing recommended. Please let us know when you have finished viewing.\n\nWe have two people still viewing."}, null),
            new Lore.Entry("home", "Chore Chart", new String[]{
                "MONDAY: dishes\nTUESDAY: bins\nWEDNESDAY: hoover upstairs\nTHURSDAY: hoover the other upstairs\nFRIDAY: dishes\nSATURDAY: check the doors\nSUNDAY: rest\n\n(There is a column for names. It has gold stars in it, one for every day, and no names.)"}, null),
            new Lore.Entry("home", "Birthday Card", new String[]{
                "(A cake on the front, with a number on it that has been picked off.)\n\nHappy Birthday!\n\nWe hope you like it here.\n\nLove from all of us",
                "(There are eleven lines under that for people to sign. Nobody has, but the pen has been pressed to each of them.)"}, null),
            new Lore.Entry("home", "Babysitter's Note", new String[]{
                "Hi! Hope you had a nice evening. All quiet here.\n\nThey had their tea at six and a bath and were in bed for half seven. One story. The little one asked for the hall light on so I left it.\n\nThere was one thing I wanted to ask about. You said two children, and I put"}, null),
            new Lore.Entry("home", "Heating Engineer's Card", new String[]{
                "SORRY WE MISSED YOU\n\nWe called to look at your: furnace\nWe could not find: the bottom of the stairs\n\n[ ] We will call again\n[x] We are still here"}, null),
            new Lore.Entry("home", "Letter to a Neighbour", new String[]{
                "Hello, we're at number 9.\n\nI don't want to be a nuisance, but could whoever has the television on keep it down after eleven? It comes through the wall by our bed.\n\nI came round to ask in person and it's our front room."}, null),
            new Lore.Entry("home", "List by the Phone", new String[]{
                "Doctor\nSchool\nMum and Dad (new number)\nMum and Dad (old number)\nUs\n\nIF IT RINGS LET IT RING"}, null),
            new Lore.Entry("home", "Page from a Diary", new String[]{
                "Moved the sofa today. The carpet under it is the same colour as the rest, no dents, like it had never been stood on.\n\nCounted the bedrooms while I had the energy. I'm going to count them again in the morning.",
                "Morning. Counted them again.\n\nI've made up the extra bed. It seemed rude not to."}, null),
            new Lore.Entry("home", "Instructions for the House", new String[]{
                "Welcome! Please make yourself at home.\n\n- The fan in the big room is on a switch by the door.\n- The hot tap is the cold tap.\n- Bins go out on Tuesday. Leave them in the hall.\n- If you hear the washer, that's just the washer.",
                "- You are very welcome to use any of the beds that are cold.\n\n- When you leave, use the front door.\n- Please tell us if you find the front door."}, null),
            new Lore.Entry("home", "Tape Measure Notes", new String[]{
                "Living room, inside: 5.2 by 4.1\nKitchen, inside: 3.6 by 4.1\nHall: 1.1 wide\n\nHouse, outside:\n\n(The rest of the page is blank. The pencil is still in the fold.)"}, null),
            new Lore.Entry("water", "Diary, First Week", new String[]{
                "Day 1. We came down the stairs because the carpet upstairs was starting to feel wrong. Down here it is warm and yellow and there are beds. Someone left beds. I took the one by the wall.\n\nDay 2. The man with the cough says the water is a long way off. I can hear it somewhere under the floor, a long way off.",
                "Day 4. Counted the rooms. Eleven that have a door. We have a rota for the lamp.\n\nDay 6. Nobody can say who made the beds. They were made when we came."}, null),
            new Lore.Entry("water", "Diary, the Wet Floor", new String[]{
                "The carpet is damp at the edges now. I keep telling myself it is the air.\n\nWe moved the beds toward the middle, where it is dry. The man with the cough said that is backwards, the dry is at the edges, the water is in the middle. We moved them back.",
                "Woke up with my hand hanging over the side of the bed. The back of it was wet. Not the floor under it. Just the hand."}, null),
            new Lore.Entry("water", "Note Left on a Bed", new String[]{
                "To whoever has this bed next:\n\nThe quilt is not mine. It was like this when I got here, and it goes dark on the underside when you are not looking at it. Do not turn it over.\n\nThe lamp works if you leave the cord alone. It does not like to be moved."}, null),
            new Lore.Entry("water", "Rota", new String[]{
                "LAMP (hall)   M: Ines   T: Ines   W: Paulo   T: Paulo   F: nobody   S: nobody   S: nobody\nWATER CHECK   every morning, ankle, knee, mark the wall",
                "Wall marks, in pencil:\n  MON  at the skirting\n  TUE  one hand up\n  WED  two hands up\n  THU  (rubbed out)\nPaulo says the wall is lying. Paulo says the water went down on Thursday and the wall just does not know yet."}, null),
            new Lore.Entry("water", "Who Painted the Arrows", new String[]{
                "It was one of us. Nobody will say which, so I think it was all of us a bit, on different days, in the black paint from the storeroom.\n\nThe first arrow was easy. It pointed to the stairs. Everyone agreed on the stairs.",
                "The second person to paint pointed the other way, and said later they had not meant to. Their hand did it. They said the stairs had not been where they thought.\n\nI crossed it out. Someone crossed out my crossing out."}, null),
            new Lore.Entry("water", "Note on an Arrow", new String[]{
                "IF THE ARROW LOOKS BACKWARDS, IT IS NOT YOU.\n\nWalk away from it, count to thirty, turn round. If it has changed, it has changed. Do not argue with it.\nIf it has not changed, turn it off with your eyes and go the way it points."}, null),
            new Lore.Entry("water", "Diary, the Cough", new String[]{
                "He stopped coughing on the third night and we all thought it was good news.\n\nHe went to sit in the lounge with the mouldy paper and the lamp that is still lit. He said it was nice. He said he did not mind the smell.",
                "We found him there in the morning, sitting up, hands folded, the paper above his head grown into a soft green. He looked rested.\n\nWe did not move him. We closed the door. It does not stay closed."}, null),
            new Lore.Entry("water", "A List of Things in the Boxes", new String[]{
                "Box 1: rags. Rags. Rags. A shoe.\nBox 2: rags, wet.\nBox 3: a child's drawing of a long corridor with a door at the end. The door is drawn very carefully. Behind it, nothing, in pencil, pressed hard.",
                "Box 4: tins, no labels, all heavy, none of them water.\nBox 5: more rags. Someone has folded them."}, null),
            new Lore.Entry("water", "Diary, Last Entry I Could Read", new String[]{
                "The ceiling came down in the long room last night. We heard it as a soft long sound, like a person lying down.\n\nIn the morning the others were gone. All the beds made, the lamp lit, a line of wet footprints from every bed to the stairs. And one set coming back.",
                "I have stayed. Someone ought to keep the lamp."}, null),
            new Lore.Entry("water", "Stairs, Written on the Wall", new String[]{
                "UP IS DRIER.\nUP IS DRIER.\nUP IS DRIER.\n(and underneath, in a different hand, very small)\nthe stairs only go up if you walk like you are going to"}, null),
            new Lore.Entry("level0", "Trader's Hours", new String[]{
                "Met a man in the yellow today. Said his name was Baylin. Said it like I should know it.\n\n\"Whattup mud.\" That was all, then he opened his coat and it was full of bottles. Almond water, two emeralds. I had two.",
                "He had other things in there too. Weed, mostly, in little baggies, and the whole coat smelled like it. I did not ask. He saw me looking and said, \"Dank, mud. Real dank.\"\n\nHe stood in the hall for a while like he was waiting for a bus. Then he was not there."}, null),
            new Lore.Entry("level0", "Receipt, Pencil", new String[]{
                "BAYLIN, as told to me:\n almond water ... 2 emeralds\n seeds (4) ..... 1 emerald\n weed (one bud) ... 2 emeralds\n a joint ......... 1 emerald\n\nHe changes what he has every day. Never the water.",
                "Bought a joint. Lit it on the long hall and took a few hits. My hands stopped shaking by the third door. I don't say it was the weed. I say the hands stopped."}, null),
            new Lore.Entry("level0", "He Does Not Stay", new String[]{
                "If you meet Baylin, do not follow him.\n\nHe is there about a quarter of an hour. He sells, he talks about nothing, and when he has had enough of the room he walks off, and the walls on that side are the same walls as before.",
                "Nobody has ever seen him come in. I think he is just where the door was."}, null),
            new Lore.Entry("level0", "What Baylin Said", new String[]{
                "\"It helps, mud. You spark a joint, the hum gets farther away. Your head gets quiet. Get baked, get calm.\"\n\nI said I had a head that was quiet enough, thanks.\n\n\"Not for long.\"",
                "He is right that the hum got farther away. He is wrong about the quiet. Something farther away does not stop. It only stops being yours to deal with."}, null),
            new Lore.Entry("level0", "Green Smell", new String[]{
                "Smelled something in the carpet near the long corridor. Not damp. Weed. Somebody had been smoking a joint here not long ago, and the smell had soaked into the carpet like a stain.\n\nI followed it eleven rooms. There was a roach on the floor, the burnt end of a joint no bigger than a fingernail, still warm.",
                "I took it as a sign that someone is still living this way. Warm things are good."}, null),
            new Lore.Entry("level0", "Sanity Log, Smoke", new String[]{
                "Day 3. Sanity felt like a full cup, edge to edge. Smoked a joint. For a minute the cup was bigger. Stoned, a little, and glad of it.\n\nDay 4. The cup was bigger again. Then smaller than before. The minute costs more than a minute.",
                "Day 5. I will keep the weed for the hours when the hum is at its worst, and not otherwise.\n\nIt steadies me. I am sure of that. I am only not sure what it is taking for the steadying."}, null),
            new Lore.Entry("level0", "Do Not Overdo It", new String[]{
                "Too much weed and you stop feeling it. You have to hit the bong harder to feel the same. Your tolerance climbs. Then the walls get thin, and the sounds in them get close, and some are not yours.\n\nI heard my own step behind me, a little late, like I was following myself.",
                "Rest a day. It comes back down. Mostly."}, null),
            new Lore.Entry("level0", "I Don't Think It Helps", new String[]{
                "They say weed helps the sanity. I tried it on purpose, with a notebook and a bong.\n\nBefore: nervous. During: baked, not nervous. After: nervous, hungry, and sure I had missed a door.\n\nIt does not help. It moves the nerves to later. Later is where the lights are."}, null),
            new Lore.Entry("level0", "Mark on the Third Door", new String[]{
                "Somebody has scratched a small X into the third door of the long hall. Not to mark it. To say they were here.\n\nI added my own below it. A smaller X.\n\nWhen I came back it was gone and the first X was bigger."}, null),
            new Lore.Entry("level0", "Tile Count, Again", new String[]{
                "Floor tiles, one room: 144. Ceiling tiles, same room: 143.\n\nOne tile of the ceiling is missing and I cannot find the gap. I have looked up for an hour and every tile is there."}, null),
            new Lore.Entry("level0", "Quiet Hall", new String[]{
                "There is a hall where the hum stops. I think it is the hum holding its breath.\n\nDo not speak in it. The first time I coughed the whole hall coughed back, a little later, from the wrong side."}, null),
            new Lore.Entry("level0", "A Short List of Safe Things", new String[]{
                "1. A lit fluorescent tube, steady.\n2. Carpet that is slightly damp. It means it is the old carpet.\n3. Almond water.\n4. Your own step.\n\nCross out the fourth if you can hear it twice."}, null),
            new Lore.Entry("level0", "Outlet Notes", new String[]{
                "Outlets in the walls that hum. Do not plug anything in unless it is a flashlight. A flashlight takes it gladly.\n\nDo not plug in a second flashlight in the same room. The first one knows."}, null),
            new Lore.Entry("level0", "The Man in the Next Room", new String[]{
                "He is always in the next room. If I step in, he is in the next one.\n\nHe does not run. He walks at my speed, exactly, a door ahead.\n\nI have started to feel responsible for him."}, null),
            new Lore.Entry("level0", "Hum Frequency", new String[]{
                "Measured the hum with a coin dropped in a glass. It is somewhere around a low B.\n\nTonight it was a B flat. Please, if you are reading this and you have an instrument, tell me it is just the pipes."}, null),
            new Lore.Entry("level0", "On Being Followed by a Light", new String[]{
                "Each time I turn, a tube two rooms back is on and the others are not.\n\nI tested it. I walked backwards for twenty minutes. The one light stayed exactly two rooms behind.\n\nIt was not following me. It was keeping me."}, null),
            new Lore.Entry("level0", "Almond Water", new String[]{
                "It is the only thing that tastes the same here as anywhere. Everything else has a second taste, like the room.\n\nKeep a bottle for the hour you think you may be someone else."}, null),
            new Lore.Entry("level0", "Corridor Etiquette", new String[]{
                "If you meet another person, say nothing for three seconds. Then nod.\n\nIf they nod before the three seconds are up, it is not a person."}, null),
            new Lore.Entry("level0", "The Stain", new String[]{
                "A brown stain on the wallpaper the shape of a hand. Not a handprint. A hand: five fingers, relaxed, as if resting.\n\nIt was lower yesterday."}, null),
            new Lore.Entry("level0", "Overheard", new String[]{
                "Two voices behind a wall. One said, \"He is not ready yet.\" The other said, \"He will be.\"\n\nI knocked. Both stopped. After a while one of them knocked back, three times, slowly, to show me how."}, null),
            new Lore.Entry("level0", "Fire Exit Sign", new String[]{
                "There is a green EXIT sign over a door. It has been lit for six days.\n\nThe door opens onto the same hall. I have tried it nine times. The hall is not quite the same each time, and I think I am slowly being given a better one."}, null),
            new Lore.Entry("level0", "Note to Whoever Moves the Chairs", new String[]{
                "Please stop.\n\nI do not mind the rooms with chairs. I mind that they were facing the wall when I left and now they are facing me."}, null),
            new Lore.Entry("level0", "Bong Water", new String[]{
                "Found a glass bong standing on a carpet in the middle of a hall, upright, not a drop spilled. The water in it was green and the bowl was still packed.\n\nTook one rip. The hum went to the other end of the building. Put it back where I found it, because it felt like somebody's."}, null),
            new Lore.Entry("level0", "Munchies", new String[]{
                "Nobody tells you. You smoke a joint down here and an hour later you would kill for a cracker.\n\nKeep crackers on you. Keep almond water on you. A stoned person at the end of a long hall with nothing to eat is the kind of person the walls like."}, null),
            new Lore.Entry("level0", "Dust", new String[]{
                "The dust on the carpet is the only clean thing. It shows where people have walked. Mine ends in the middle of a room.\n\nI found no other prints leaving."}, null),
            new Lore.Entry("level0", "A Warning About Counting", new String[]{
                "Do not count the doors in a hall that has an even number. It will have an odd one when you come back.\n\nDo not count the doors in a hall that has an odd number either."}, null),
            new Lore.Entry("level0", "Thirst", new String[]{
                "You will be more thirsty here than you should be. It is the dry air, or the lights, or the fact that no one is breathing near you.\n\nDrink before you want to."}, null),
            new Lore.Entry("level0", "Letter I Did Not Send", new String[]{
                "Dear Mum,\n\nThe job is fine. The flat is yellow. Everyone here is quiet and kind and tired.\n\nI will be home soon.\n\nI keep writing \"soon\". I think it is the only word I have left that is still mine."}, null),
            new Lore.Entry("level1", "Roach in the Ashtray", new String[]{
                "Somebody left a joint roach in the ashtray of the third car on the ramp. Still warm. The whole car smelled of weed.\n\nThe headlights of that car were on. The engine was cold. The seat was set for a very short person."}, null),
            new Lore.Entry("level1", "Parking Rules", new String[]{
                "Do not park where the paint is fresh. Do not read the numbers on the pillars aloud. Do not trust an empty bay with a puddle in it.\n\nThe attendant's booth has no attendant. It still gives change."}, null),
            new Lore.Entry("level1", "Heat Spike", new String[]{
                "The pipes in the Parking Lot get hot all at once, like a held breath. Stay by a pillar. Stay low. It passes in under a minute.\n\nThe cars tick for a long time after."}, null),
            new Lore.Entry("level1", "Level Ticket", new String[]{
                "A parking ticket, stamped with a time that has not happened yet.\n\nPay at the machine on the next floor down. I tried. The machine asked me for a number I did not have, and then thanked me anyway."}, null),
            new Lore.Entry("level1", "Alarm Without a Car", new String[]{
                "A car alarm is going off two floors down. It has been going for eleven hours.\n\nI checked. There is no car. There is a little patch of oil, still wet, in the shape of a bay."}, null),
            new Lore.Entry("level1", "Water in the Gutters", new String[]{
                "Do not drink what runs along the lowest lane. It looks clear. It is not.\n\nIf you do, lie still and let it pass."}, null),
            new Lore.Entry("poolrooms", "Tile Rule", new String[]{
                "Never run on the tiles. They are wetter than the water.\n\nNever wear your goggles for more than an hour. After that you start to see what is under the surface even when you have taken them off."}, null),
            new Lore.Entry("poolrooms", "Lane Lines", new String[]{
                "The lane lines on the pool floor were painted by someone who did not understand what a lane was for.\n\nThey run into the walls. They run through the walls."}, null),
            new Lore.Entry("poolrooms", "Sound of Swimmers", new String[]{
                "In the blue rooms you can hear swimmers. Splashes, a laugh, a whistle.\n\nThere is nobody in the water. Do not whistle back."}, null),
            new Lore.Entry("poolrooms", "Chlorine", new String[]{
                "The smell is so strong you stop noticing it. That is when it is working.\n\nI keep a handkerchief with me so I can still smell my own pocket."}, null),
            new Lore.Entry("fisher_mill", "Shift Board", new String[]{
                "The shift board at the mill lists names and hours. Mine is on it. The hours are for tomorrow, and the next day, and every day.\n\nSomebody has put a small tick beside tomorrow."}, null),
            new Lore.Entry("fisher_mill", "Pipe in the Locker", new String[]{
                "Opened a locker and found a small clay pipe, packed with weed, never lit, and a rolled joint beside it. A note with it: \"For the long shift. Do not tell the foreman.\"\n\nI did not light either. I put them back. I left a note of my own: \"The foreman knows.\""}, null),
            new Lore.Entry("fisher_mill", "Machine Hum", new String[]{
                "Not the hum of the Yellow. This one has a rhythm. Eight beats, rest, eight beats, rest.\n\nCount along if you must. Do not clap."}, null),
            new Lore.Entry("fisher_mill", "Lamps", new String[]{
                "The mill lamps are warm and orange and they make you want to sit. Do not sit. Walk. Sitting here lasts a very long time."}, null),
            new Lore.Entry("potholes", "Dust Wall Notice", new String[]{
                "When you see the brown wall on the horizon, you have about two minutes. Find a hole in the ground, any hole, and get your face in your sleeve.\n\nIt goes over in about ten. It does not know you are there. It only thinks you are in the way."}, null),
            new Lore.Entry("potholes", "The Floor Is Honest", new String[]{
                "In the Potholes you can see where the floor has given way. That is the nice thing about it. Everywhere else the floor lies."}, null),
            new Lore.Entry("potholes", "Counting Holes", new String[]{
                "I counted four hundred and twelve holes between the culvert and the fence. A hole is a good place to wait for dust.\n\nI have not been back to count. I do not want to be a number one higher."}, null),
            new Lore.Entry("motion", "Town Rules", new String[]{
                "In Motion, nothing is ever finished. The houses are drawn to the edge and then they stop.\n\nDo not go to the edge. It is only paint, but it is deep paint."}, null),
            new Lore.Entry("motion", "Hill Song", new String[]{
                "Somebody sings on the hills at dusk. The words change with the wind. I learned two lines before I realised they were about me."}, null),
            new Lore.Entry("motion", "Siren", new String[]{
                "When the siren sounds, go indoors. Do not look out.\n\nIf somebody knocks on a window, count five. Then, if they are still knocking, it is a person."}, null),
            new Lore.Entry("level0", "Stub", new String[]{
                "Found the roach of a joint on the carpet, smoked down to the paper. It was still warm.\n\nSomeone had been in this room a minute before me and had not stepped on the carpet again after. The nap was undisturbed. There was only the stub, sitting on top of it like it had been put down from above."}, null),
            new Lore.Entry("camp", "Camp Rules", new String[]{
                "1. One person on the lamp at a time.\n2. Nobody sleeps while the rope is slack.\n3. The weed stays in the tin by the door. A little, if you must (a toke, not a bowl), and only after the watch is changed.\n4. If a visitor says his name is Baylin, give him a bottle and let him go."}, null),
            new Lore.Entry("level0", "Field Note: Listening", new String[]{
                "It does not chase what it can't place. I watched one stop in a corridor for four minutes because a door somewhere clicked. It stood with its head on one side and did not breathe, and neither did I.\n\nWalking is nothing to it. I walked past a junction it was standing beyond and it never turned.",
                "A sprint turned it. I know because I did it by accident. Fifteen, twenty blocks of carpet and it was suddenly very interested in my corridor.\n\nIt didn't run at me. It came slowly, and stopped often, and listened again. Quiet beats fast. Always."}, null),
            new Lore.Entry("level0", "Do Not Run", new String[]{
                "Written on the back of a ceiling tile.\n\nRunning is loud. Jumping is louder. Tile and concrete are louder than carpet. Wading is loudest of all, so stay out of the wet rooms when you can hear it.",
                "A wall halves how far a sound goes. Two walls, you are mostly safe. But it will know SOMEWHERE, and it will come to the somewhere.",
                "If you have to move, crouch. If you have to open a door, open it slowly and hold the handle until it clicks. If you have to eat, eat in a corner with your back to a wall and chew slowly.\n\nEating is quiet. Almost nothing is as quiet as that."}, null),
            new Lore.Entry("level0", "Corner", new String[]{
                "I thought it was a coat stand. Round the corner at the end of the hall there was something tall and thin, a little way in, with its head at the very edge of the wall.\n\nI looked at it for an hour. It looked at nothing. Then I understood it was looking at the hall, at me, one eye's worth of it, just around the edge.",
                "I backed up. It did not come. It stayed exactly where it was until I was out of sight, and then I think it went on watching the place where I had been.\n\nIt is patient. Patience is the worst thing about it."}, null),
            new Lore.Entry("level0", "The Black Film", new String[]{
                "Where it has been the floor goes dull, as if someone had breathed on a dark window. A thin black film, a few blocks of it, like mould. If you step on it it does nothing. In a day it is paler. In two it is gone.\n\nSo the film means it was here lately. Lately is not the same as now. But it is close.",
                "There are places where the film is thick and goes on and on, and there is one spot in the middle where somebody fell. I will not say who. The ones who fell are where it comes back to.\n\nDo not go and look at the middle of the film. I did."}, null),
            new Lore.Entry("level0", "Calls", new String[]{
                "I counted the calls over three nights. There are two kinds.\n\nThe long one, from far off, goes up, then holds, then comes down, and you feel it in your chest before your ears. It happens once, and then nothing for a minute or two, and the quiet afterwards is worse.",
                "The other kind is short and wrong. It stops half way, as if something has put a hand over its mouth.\n\nThe first time I thought it was somebody crying. Then I heard it again, exactly the same, and I knew people never cry exactly the same twice. It is a copy, and it has only ever heard it once."}, null),
            new Lore.Entry("level0", "Letter, Unsent", new String[]{
                "Marta,\n\nSomething knocks. Three knocks on the wall of the room where I sleep, and then it waits. I did not knock back.",
                "My neighbour did. The next night he was not there. His door was open and the carpet outside it was dull and black in a long smear, as if something had stood there a long time.",
                "So I have decided what I do. I stay quiet. I breathe through my nose. I keep to the carpet and away from the tile. If it knocks I let it knock.\n\nIt cannot get into anything lower than two blocks. I measured the vent in the east wall: one block. I am going to live in the vent.\n\nTell Dad I am fine."}, null),
            new Lore.Entry("basement", "Pull the Chain", new String[]{
                "There is a light on a cord every so often, and the cord has a little chain, and you pull it.\n\nDo not leave one on behind you. I am not saying why. I am saying what I do."}, null),
            new Lore.Entry("basement", "Pier Eleven", new String[]{
                "The brick rooms are called the Vaults by whoever labelled them. Each pier has a number painted low down, in white, by someone who was not in a hurry.\n\nI stood at eleven for an hour to be sure it was not moving. It was not. I still went the other way."}, null),
            new Lore.Entry("basement", "Dry", new String[]{
                "It is dry down here. After the damp floors above, that should be a comfort.\n\nDry is quieter. Your steps do not splash. Neither do anyone else's."}, null),
            new Lore.Entry("basement", "Low Ceilings", new String[]{
                "Four blocks, never five. I have measured it with a stick, and with my hand, and with my head.\n\nAnything taller than a person has to stoop here. I think about that more than I should.",
                "Something moves in the panelled rooms without stooping."}, null),
            new Lore.Entry("basement", "Inventory, Boiler Room", new String[]{
                "BOILER, one. Out of use.\nPIPES, many. Out of use.\nCHAIN, one, hanging. In use.\n\nSomeone has been through with a pencil and ticked the boiler twice."}, null),
            new Lore.Entry("basement", "The Figure", new String[]{
                "In the long service passage, far down, there was a person standing very still, lit from nowhere.\n\nI raised my light. Nobody. I lowered it. Nobody. It is when I stopped looking that I heard it breathe in."}, null),
            new Lore.Entry("basement", "Stairs Down", new String[]{
                "Every flight down is longer than the last. I counted, to keep from thinking.\n\nAt the bottom, the air is warmer and smells of a swimming pool that has been shut a long time."}, null),
            new Lore.Entry("basement", "Unfinished", new String[]{
                "Some rooms were never finished. The concrete is poured and bare, and the forms are still in the walls, little round holes in rows.\n\nNobody finished them. I would like to know why they stopped."}, null),
            new Lore.Entry("studio", "The Assistant (1)", new String[]{
                "First day. I'm the assistant, which means cables. The engineer is called Wren and has not looked up yet.\n\nThere's a reel missing, reel nine. My job is to find it. Wren says it's in the building.",
                "I asked how big the building is.\n\nWren turned a knob that isn't connected to anything and said, \"Three.\""}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (2)", new String[]{
                "Not in the tape archive. I did every shelf. Reels one to eight are there, then a gap exactly one reel wide, then ten.\n\nThe gap has no dust in it. Everything else does.",
                "Ten is labelled in my handwriting. I started on Monday."}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (3)", new String[]{
                "Took the stairs down to the middle level. Same corridor. Same crack in the same door. Different smell, warmer, like the back of a television.\n\nFound a control room with the desk switched on. All the faders were up except nine."}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (4)", new String[]{
                "I pushed up fader nine.\n\nIt was this room. It was me, breathing, and the chair, and the small click the fader makes when it reaches the top.",
                "Then it was me saying \"hello?\"\n\nI hadn't said it yet. I did then. I'm sorry, it just seemed like the thing to do."}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (5)", new String[]{
                "Went back up to tell Wren. Couldn't find the room. Found a room with the same desk and the same coat on the chair.\n\nThe coat had a badge on it. ASSISTANT."}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (6)", new String[]{
                "Bottom level. It's colder and the corridors are longer and I've stopped finding cups.\n\nI climbed a ladder to get my bearings and came out on the walkways over the ceilings. You can see down into the rooms from there, all of them, lit like little sets.",
                "In one of them somebody was looking for something on a shelf. They were very thorough.\n\nI watched them do every reel."}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (7)", new String[]{
                "There was somebody else up on the walkways. Tall. Very thin. All black, no shine on them at all, like a gap.\n\nThey weren't looking at me. They were looking down at the person with the shelf, the way I was.\n\nI came down the ladder with my eyes shut."}, "The Assistant"),
            new Lore.Entry("studio", "The Assistant (8)", new String[]{
                "Found it. Reel nine. It was in the machine the whole time, in the first control room, already threaded.\n\nI'm in Wren's chair. I'll wait here until somebody comes to take it.",
                "There's a new assistant starting today. I can hear them in the corridor. They sound nice.\n\nI'm going to tell them it's in the building."}, "The Assistant"),
            new Lore.Entry("studio", "Sign by the Stairs: Levels", new String[]{
                "YOU ARE ON THE\n\n[ ] TOP LEVEL\n[ ] MIDDLE LEVEL\n[ ] BOTTOM LEVEL\n\n(All three have been ticked. The ticks are in the same pen.)"}, null),
            new Lore.Entry("studio", "How to Tell Which Level", new String[]{
                "Top: the clocks are fast.\nMiddle: the clocks are right.\nBottom: there are no clocks. If you find one down there, don't wind it."}, null),
            new Lore.Entry("studio", "Stairwell Etiquette", new String[]{
                "Keep to the left going down.\nKeep to the left going up.\n\nIf you meet somebody who is also keeping to your left, stop and let them finish."}, null),
            new Lore.Entry("studio", "Foley Room: Prop List", new String[]{
                "Gravel tray, 1\nWet gravel tray, 1\nShoes, gents, 14 single\nShoes, ladies, 9 single\nDoor in a frame, 1\nCelery, 3",
                "Notes:\nCelery is for bones.\nThe door in a frame is locked. We never had a key made because it's only for the sound.\n\nSomeone has been knocking on it from the side with no room."}, null),
            new Lore.Entry("studio", "Foley Cue Sheet, Reel 4", new String[]{
                "00:12  Footsteps, wood\n00:31  Footsteps, carpet\n00:44  Door\n00:46  Coat taken off\n01:02  Sits\n01:30  Footsteps, carpet",
                "Director's note: who is walking at 01:30? He's sat down at 01:02. He's still sat down. Look at the picture.\n\nFoley's note: I just do what I see."}, null),
            new Lore.Entry("studio", "Foley: Footsteps", new String[]{
                "The trick is you wear their shoes. You watch them walk and you walk with them until you can't tell who's leading.\n\nI did a man in a corridor for six hours. When they cut the picture I kept going. He'd taught me the way."}, null),
            new Lore.Entry("studio", "Mastering Suite, House Rules", new String[]{
                "1. No shoes.\n2. No talking while the lathe is down.\n3. We do not make it louder.\n4. If the meter moves and you can't hear why, write down the time and leave.",
                "(A list of times, in a column. They get closer together. The last one has no ink in it, only the dent.)"}, null),
            new Lore.Entry("studio", "Mastering Notes, Side B", new String[]{
                "Track 1: fine\nTrack 2: bright, tamed it\nTrack 3: fine\nTrack 4: this is not on the tape they gave me\nTrack 5: as above\nTrack 6: as above, and it's good"}, null),
            new Lore.Entry("studio", "Run-Out Groove", new String[]{
                "People scratch little messages in the run-out. \"Cut by so-and-so.\" \"For Mum.\"\n\nI've got one here from this room that says TURN AROUND. It's cut very neatly.\n\nIt's on the side you can only read with your back to the door."}, null),
            new Lore.Entry("studio", "Tape Duplication: Order Form", new String[]{
                "Customer: (blank)\nTitle: (blank)\nQuantity: 500\nMaster supplied: YES\n\nOperator's note: master is silence. Checked it twice.",
                "Ran the 500. Spot-checked one in fifty.\n\nCopies 50 to 450, silence. Copy 500 has a person on it asking how many more there are."}, null),
            new Lore.Entry("studio", "Duplication Room, Fault Report", new String[]{
                "Bank 3, deck 7 records when nothing's been sent to it.\n\nEngineer attended. Unplugged deck 7. Deck 7 continued.\n\nEngineer has asked for the tape. We've asked him not to play it in the van."}, null),
            new Lore.Entry("studio", "Copies of Copies", new String[]{
                "Each time you copy a tape you lose a bit off the top and gain a bit of hiss. By the tenth it's all hiss with a song in it somewhere.\n\nI've got a tenth here. The song's gone.\n\nSomebody in the hiss knows my name, though they've lost a bit off the top."}, null),
            new Lore.Entry("studio", "Radio Booth: Running Order", new String[]{
                "0:00  Station ident\n0:05  Good evening\n0:06  Weather\n0:07  Weather\n0:08  Weather",
                "Producer's note: we don't have a window. Where is he getting the weather?\n\nAnswer, other hand: he's been right every night."}, null),
            new Lore.Entry("studio", "Dead Air", new String[]{
                "Rule of radio is you never leave it empty. Four seconds and people think something's wrong.\n\nI left it empty for four seconds once, to see.\n\nOn the fifth, somebody filled it. They did a good job. They sounded like me on a better day."}, null),
            new Lore.Entry("studio", "Listener's Letter", new String[]{
                "Dear programme,\n\nI enjoy your show. I have it on all night. I don't own a radio, it's just very clear from here.\n\nCould you please play the one you played before the one you played when I came in?"}, null),
            new Lore.Entry("studio", "Lighting Store: Bulb Count", new String[]{
                "500 W: 40\n1 K: 22\n2 K: 11\n5 K: 2\n\nBulbs that are warm: 3\n\nNone of them is in a lamp."}, null),
            new Lore.Entry("studio", "Gel Swatches", new String[]{
                "103  Straw\n201  Daylight\n106  Red\n181  Deep blue\n000  (no colour, still in the book)\n\nDo not use 000 on people. It comes up beautifully and then they won't come out of it."}, null),
            new Lore.Entry("studio", "The Follow Spot", new String[]{
                "There's a follow spot in the lighting store that isn't plugged in. I walked past it six times with a trolley.\n\nOn the seventh I noticed it was pointing at the door. I had not left it pointing at the door.\n\nI walked slowly. It was very smooth. Whoever's on it is a professional."}, null),
            new Lore.Entry("studio", "Loading Dock: Deliveries", new String[]{
                "MON  One piano\nTUE  One piano\nWED  One piano\nTHU  One piano\nFRI  Asked the driver how many pianos. He said it's the same piano."}, null),
            new Lore.Entry("studio", "Dock Door, Do Not Raise", new String[]{
                "THIS DOOR IS NOT TO BE RAISED\n\nThere is a lorry backed up to it. It has been backed up to it for as long as I've worked here. The engine's running.\n\n(Underneath:) I looked under the gap. There aren't any wheels."}, null),
            new Lore.Entry("studio", "Packing Slip", new String[]{
                "1 of 1\n\nCONTENTS: ONE (1) ROOM, FURNISHED\nTHIS WAY UP\nKEEP DRY\n\nReceived in good condition by: (the signature goes off the edge of the paper and carries on along the crate)"}, null),
            new Lore.Entry("studio", "Backlot: Street, Exterior", new String[]{
                "SCENE 14. EXT. STREET. NIGHT.\n\nA street. It could be anywhere. All the front doors are shut.\n\nNOTE: they're only fronts. There is nothing behind them but scaffold and sandbags.",
                "NOTE: tell whoever's putting the lights on upstairs to stop. There isn't an upstairs."}, null),
            new Lore.Entry("studio", "Backlot: Continuity", new String[]{
                "Take 1: door shut\nTake 2: door shut\nTake 3: door shut\nTake 4: door open\n\nNobody's allowed to touch the set between takes. I've asked. They all say they didn't.\n\nWe're using take 4. It looks more lived in."}, null),
            new Lore.Entry("studio", "Painted Sky", new String[]{
                "Whoever did the sky on the backlot was good. You forget it's a wall.\n\nI leaned a ladder on it to touch up a cloud. Took me half a tin before I saw the cloud had been somewhere else when I set the ladder up."}, null),
            new Lore.Entry("studio", "Rigging: Safety Card", new String[]{
                "WORKING AT HEIGHT\n\n- Clip on.\n- Tools on a lanyard.\n- Do not step off the walkway. The ceiling is only tiles.\n- Do not run.\n- If the walkway is shaking and you are not walking, stand still and let it pass."}, null),
            new Lore.Entry("studio", "Rigger's Note: Weight", new String[]{
                "Every bar up here's been weighed. It's painted on them. 120. 80. 200.\n\nThere's one on the bottom level that says 1 PERSON. There's nothing hung from it.\n\nIt's pulled right down on its chains, though, like there is."}, null),
            new Lore.Entry("studio", "Up Here", new String[]{
                "It's the only place in the building you can hear all of it at once. Every room, very small, like a shop full of radios.\n\nIf you stay long enough one of them stops, and you know which one it is, because it's the one you left."}, null),
            new Lore.Entry("studio", "The One in Black", new String[]{
                "Theatre people wear black so you don't see them move the furniture. You learn not to look. It's manners.\n\nThere's one up in the rigging who's very good at it. Too thin. Too tall for the rails.\n\nI've started finding furniture moved."}, null),
            new Lore.Entry("studio", "Drum Room Mic Plan", new String[]{
                "1  Kick in\n2  Kick out\n3  Snare top\n4  Snare bottom\n5  Overhead L\n6  Overhead R\n7  Room\n8  Room, facing the wall",
                "8 is the one you want. Don't ask me why. Everything on 8 is half a beat ahead."}, null),
            new Lore.Entry("studio", "Piano Tuner's Invoice", new String[]{
                "To: tuning one grand piano\nA was at 440. All other notes were also at A.\n\nTuned it. Came back Thursday as arranged. All A again.\n\nNo charge for the second visit. I think it's happier."}, null),
            new Lore.Entry("studio", "Piano Room, Middle C", new String[]{
                "Middle C sticks. If you press it, it stays down, and about a minute later it comes up on its own.\n\nI've been putting a coin on it. In the morning the coin's been moved to the next note along. Whoever it is, they're learning a scale."}, null),
            new Lore.Entry("studio", "Echo Chamber: Instructions", new String[]{
                "You put a speaker at one end and a microphone at the other and you get the sound of the room.\n\nDecay time: 6 seconds.\n\nIf you clap, count. If you get to seven and it's still going, someone in there is clapping back."}, null),
            new Lore.Entry("studio", "Echo Chamber, Pencilled on the Wall", new String[]{
                "I said my name and it came back lower.\n\nI said it lower and it came back right."}, null),
            new Lore.Entry("studio", "Tape Archive: Shelf Marks", new String[]{
                "A  Masters\nB  Safeties\nC  Outtakes\nD  Outtakes we should not have kept\nE  Silence, good\nF  Silence, other"}, null),
            new Lore.Entry("studio", "Archive Loan Slip", new String[]{
                "Item: E-114, Silence, good (90 min)\nBorrowed by: Control 2\nReturned: yes\nCondition: used\n\nArchivist's note: it isn't silent now. They've left something in it. Moved to F."}, null),
            new Lore.Entry("studio", "Instrument Store: Sign Out", new String[]{
                "Violin, 1. Out.\nViolin, 1. Out.\nCello, 1. Out.\nDouble bass, 1. Walked.\n\n(Someone has queried \"walked\". Someone has initialled it.)"}, null),
            new Lore.Entry("studio", "Repair Bench Tickets", new String[]{
                "#31 Amp. Hums. Fixed.\n#32 Amp. Hums. Fixed.\n#33 Amp. Doesn't hum. Customer wants it to hum again. Says it's lonely."}, null),
            new Lore.Entry("studio", "Repair Bench, a Note", new String[]{
                "Took the back off a speaker that wouldn't stop talking. No amp in it. No cone. Just the cloth on the front and an empty box.\n\nI put the back on again. It said thank you."}, null),
            new Lore.Entry("studio", "Orchestra Hall: Seating Plan", new String[]{
                "Strings, left\nBrass, right\nPercussion, rear\nConductor, centre\nAudience, none\n\n(One chair has been drawn in by hand, at the very back, facing away.)"}, null),
            new Lore.Entry("studio", "Orchestra Hall: Tuning Up", new String[]{
                "You know the sound an orchestra makes before it starts, all of them finding the same note.\n\nIt does that in there. It's lovely. I sat and waited for them to start.\n\nI don't think they've found it yet. I think they'd stop if they did."}, null),
            new Lore.Entry("studio", "Television Set: Call Sheet", new String[]{
                "ON SET 07:00\nHOST ............ TBC\nGUEST ........... TBC\nAUDIENCE ........ PRESENT\n\nFloor manager's note: warm up audience.\n\nFloor manager's note: can't. They're cold as anything."}, null),
            new Lore.Entry("studio", "Applause Sign", new String[]{
                "It lights up when you stop talking. That's all it does. It's not wired to the desk.\n\nI read it a shopping list and got a very warm response."}, null),
            new Lore.Entry("studio", "Theatre: Prompt Book", new String[]{
                "ACT ONE\n(Lights up. A sofa, a lamp, a door.)\n\nA person enters. They look at the audience.\n\nPERSON: Oh. There's somebody in.",
                "(They exit.)\n\nThis is the whole of Act One. It has been performed every night. Tonight's PERSON is whoever is reading this."}, null),
            new Lore.Entry("studio", "Seat Ticket, Row F", new String[]{
                "ADMIT ONE\nRow F, Seat 11\n\nLatecomers will be seated.\nEveryone else has been seated.\n\nPlease do not wake them."}, null),
            new Lore.Entry("studio", "Speaker Room, Do Not Sit", new String[]{
                "Everybody wants to sit in the middle where the sound's right.\n\nThere's a mark on the floor there from the last chair. Four little dents, and two more in front of them, side by side, where someone's knees were."}, null),
            new Lore.Entry("studio", "The Carpeted Rooms", new String[]{
                "They put carpet up the walls so nothing comes back at you.\n\nYou don't know how much you lean on hearing yourself until it's gone. I held on to the door the first time.\n\nBy the end of the week I'd stopped talking altogether. Nobody noticed. I hadn't, either."}, null),
            new Lore.Entry("studio", "Vocal Booth, Take List", new String[]{
                "Take 1  flat\nTake 2  sharp\nTake 3  good but breathy\nTake 4  perfect\nTake 5  perfect\nTake 6  perfect",
                "Take 7  she says she's only done the three"}, null),
            new Lore.Entry("studio", "Control Room Window", new String[]{
                "Two panes with a gap between them, set at an angle, so you don't get reflections.\n\nThen who's that?"}, null),
            new Lore.Entry("studio", "Talkback", new String[]{
                "There's a red button on the desk. You hold it and the people in the room can hear you.\n\nIt works the other way round if they've got a button too. I've been all over that room. I can't find their button. They're always very polite on it."}, null),
            new Lore.Entry("studio", "Green Room Rider", new String[]{
                "PLEASE PROVIDE:\n\n- 4 chairs\n- 4 towels (white)\n- 4 waters (still)\n- 1 mirror, covered\n- 1 extra towel, for the mirror"}, null),
            new Lore.Entry("studio", "Equipment Cage: Padlock", new String[]{
                "The cage is locked from the inside. I know how it looks.\n\nThere's only microphones in there. Forty or so, on stands, all at mouth height, all pointed at the padlock.\n\nI've gone back to whispering on that corridor."}, null),
            new Lore.Entry("studio", "Antenna Hall Survey", new String[]{
                "Forest of aerials, floor to ceiling. None of them goes anywhere. No cable at the bottom.\n\nI had a pocket radio with me with no batteries in.\n\nIt was a good concert."}, null),
            new Lore.Entry("studio", "The Long Hall", new String[]{
                "Paced it. 40 steps going. 40 steps back.\n\nPaced it with the lights off. 40 steps going. I'm still coming back. I'm writing this against the wall."}, null),
            new Lore.Entry("studio", "The Room of Air Conditioners", new String[]{
                "Somebody has collected them. They're stacked up like bricks, all sizes, all running, nothing in there to keep cool.\n\nI counted twenty. When I went to write it down, one of them turned over a little louder, like a dog when you say its name."}, null),
            new Lore.Entry("studio", "The Same Room Twice", new String[]{
                "I found a room that's a copy of the one before it. The scuff on the skirting. The cup, same level of tea.\n\nOne difference. In the second one the tea was hot.\n\nI didn't stay to find out which of us was the copy."}, null),
            new Lore.Entry("studio", "A Room Full of Clocks", new String[]{
                "Forty-one clocks and they all agree to the second. I checked them against my watch and my watch is wrong.\n\nI set it. It's a relief, honestly. I've not felt this on time in years.",
                "It's been ten to four since I got here. I'm sure that's right."}, null),
            new Lore.Entry("studio", "One Speaker, Big Room", new String[]{
                "Huge room. White. Nothing in it but one speaker, right in the middle, about knee high.\n\nI walked round it. It turned.\n\nNo. I walked round it and I was always in front of it. That's not the same thing. I'd like it to be the same thing."}, null),
            new Lore.Entry("studio", "Chairs, All Facing", new String[]{
                "The room with the chairs. They all face one corner. Nothing in the corner.\n\nI sat in one, just to see what they were looking at.\n\nYou can see the door from there. You can see whoever comes in and what they do. I'd never have guessed we look like that."}, null),
            new Lore.Entry("studio", "The People Who Stand Still", new String[]{
                "They look wrong the way a drawing's wrong. An arm set too low. A face put on straight, on a head that isn't.\n\nThey don't move while you're watching. I've been watching this one since lunch.",
                "I've got to blink, is the thing. It's been very patient. It's been so patient it's got its hand on the paper."}, null),
            new Lore.Entry("studio", "Wardrobe Notes", new String[]{
                "Whoever keeps taking costumes off the rail, please sign for them.\n\nYou've had the grey suit, the yellow dress, two coats and a hat. You've got good taste, and you've put the shoes on the wrong feet every time."}, null),
            new Lore.Entry("studio", "Poster Paste Recipe", new String[]{
                "Flour, water, a bit of sugar. Brush it on, poster up, brush it over.\n\nThey were bare walls when I started this corridor. I've done one side.\n\nI've just got to the end and looked back, and somebody's done the other. All the bands on that side are playing tonight."}, null),
            new Lore.Entry("studio", "Lost Cassette", new String[]{
                "LOST\nOne cassette, no label, no case.\n\nIf found please DO NOT play it to check.\n\nIf played please come to the front desk and tell us, slowly, who you are."}, null),
            new Lore.Entry("studio", "Cassette Label, Handwritten", new String[]{
                "SIDE A: rehearsal\nSIDE B: rehearsal, but they know you're there"}, null),
            new Lore.Entry("studio", "Television with a Person on It", new String[]{
                "Every old set in this place shows the same thing: a room, from the corner, with somebody standing in it with their back to you.\n\nI waved. They waved.\n\nThey were a bit late. I've decided it's a delay on the line."}, null),
            new Lore.Entry("studio", "Ceiling Fan, a Reminder", new String[]{
                "The fans on the bottom level turn the other way.\n\nIt's nothing to worry about. It just means the air is being pulled up and not pushed down.\n\nHold on to your papers. This one was on the ceiling."}, null),
            new Lore.Entry("studio", "Fire Drill Report", new String[]{
                "Alarm sounded: 14:00\nBuilding clear: 14:03\nHead count: 31\n\nStaff on site today: 6\n\nA very good turnout."}, null),
            new Lore.Entry("studio", "Last Session Fee", new String[]{
                "INVOICE\n\nStudio time ....... 1 hour\nTape .............. 1 reel\nMusicians ......... 4\nMusicians who left  3\n\nBALANCE DUE: 1"}, null),
            new Lore.Entry("poolrooms", "The Leak (1)", new String[]{
                "JOB SHEET\nFault: water loss, about a bucket an hour\nLocation: Roof Pools\n\nI do pools. I've done pools for twenty years. You find the crack, you dry it, you fill it, you go home.",
                "Dye test on the big one by the skylights. A drop of red by the wall. It went straight down, like it knew the way."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (2)", new String[]{
                "Upper Pools. The dye's come through. It's in a gutter no wider than my hand, thin and pink, going somewhere.\n\nFollowed it past a cafe with the lights on. Two cups out. I didn't touch them. I'm working."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (3)", new String[]{
                "Main Pools. Here's what's bothering me. A bucket an hour goes out of the roof. I measured what's coming in down here and it's two.\n\nYou can't lose one and find two. Somebody's adding."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (4)", new String[]{
                "Took the lift. It's tiled inside. There's a drain in the floor of it.\n\nIt stopped between floors and I heard water go past, all round, for longer than it should have. Then the doors opened and the corridor was bone dry."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (5)", new String[]{
                "Lower Pools. A whole floor with the water let out. Steps, ladders, lane lines, all of it standing about in the air with nothing to be for.\n\nThe dye goes straight across the bottom in a line. It isn't following the slope.",
                "There are wet footprints next to it. Bare. They go where the line goes. They're about my size."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (6)", new String[]{
                "Undercroft. Knee deep and dark and warm. I've stopped using the dye. The water's pink on its own now.\n\nEvery arch looks like the last. I tied my tape measure to a column and walked until it ran out. It ran out at the column."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (7)", new String[]{
                "The Deep. I didn't know a ceiling could be that far off indoors. I turned the torch up and it got tired before it got there.\n\nYou can hear the leak from here. It's not a drip. It's a pour."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (8)", new String[]{
                "Found a little one. No lights, no lanes, no depth marks. Old tile, hand-cut, not one of them square. A pool somebody made because there wasn't one yet.\n\nAll of it comes here. Every floor. It runs in down the walls without a sound.",
                "And it isn't getting any fuller."}, "The Leak"),
            new Lore.Entry("poolrooms", "The Leak (9)", new String[]{
                "JOB SHEET\nFault: found\nRepair: none made\n\nIt isn't leaking. It's being poured. There's something under this that needs it kept full, and everyone upstairs is just what's left over.",
                "Left the red dye on the side, with the cap off, in case the next one needs to find their way.\n\nTime on site: (a long line)"}, "The Leak"),
            new Lore.Entry("poolrooms", "Floor Guide, by the Lift", new String[]{
                "R  Roof Pools\nU  Upper Pools\nM  Main Pools\nL  Lower Pools\nC  Undercroft\nD  Deep\n\nBathers are asked to press one button only.\nIf the lift asks you a question, the answer is M."}, null),
            new Lore.Entry("poolrooms", "Roof Pools: Weather", new String[]{
                "It's a roof. You'd think there'd be weather.\n\nThere's light, and it comes from above, and it's the colour of ten in the morning. I've been here through the night. It was ten in the morning all night."}, null),
            new Lore.Entry("poolrooms", "Skylight Cleaner's Note", new String[]{
                "Cleaned the inside. The dirt was on the outside.\n\nWent to find the ladder to the outside. There's no hatch. There's no outside, I think. I think the dirt is on the next one's inside."}, null),
            new Lore.Entry("poolrooms", "Upper Pools: Balcony", new String[]{
                "Leaned over the rail and there was a pool under me with a balcony round it, and someone leaning over the rail.\n\nI dropped a coin to see how far. They flinched. Then I heard one land behind me."}, null),
            new Lore.Entry("poolrooms", "Lower Pools: Lights", new String[]{
                "Lights on this floor run at two-thirds. It's not a fault.\n\nAt full, you can see the bottom. We had complaints about the bottom."}, null),
            new Lore.Entry("poolrooms", "Undercroft Rules", new String[]{
                "- No diving\n- No shoes\n- No lamps\n- If your feet can't find the floor, stop looking for it"}, null),
            new Lore.Entry("poolrooms", "Depth of the Deep", new String[]{
                "DEPTH MARKS, NORTH WALL\n\n1.0\n2.0\n4.0\n8.0\n16\nYES"}, null),
            new Lore.Entry("poolrooms", "Atrium", new String[]{
                "Six floors with a hole through the middle and water at the bottom like a coin.\n\nShout down it. Go on. Wait.\n\nYou'll get it back floor by floor. Six of them. I got seven. The last one didn't shout, it just said it, close to my ear, to be helpful."}, null),
            new Lore.Entry("poolrooms", "Diving Tower Notice", new String[]{
                "DIVING TOWER\n\n1 m   open\n3 m   open\n5 m   open\n10 m  open\n20 m  open\n\nThere is no 20 m board. If you are standing on it, please walk back the way you came. Do not look for the edge."}, null),
            new Lore.Entry("poolrooms", "Scores", new String[]{
                "9.5\n9.0\n9.5\n9.5\n\n(Four cards, face down on a wet bench. A fifth, held up, on the other side of the pool, by nobody. It says 10.)"}, null),
            new Lore.Entry("poolrooms", "The Terraced Cascade", new String[]{
                "Each pool spills over into the next one down. You can lie in any of them and feel it go over your shoulders.\n\nI moved down one when it got cold. Then again. It's always warmer in the next one.\n\nI can't see the top any more. It's lovely here."}, null),
            new Lore.Entry("poolrooms", "Spiral River", new String[]{
                "You lie back and it takes you round. Down a bit each time.\n\nI passed a man going the same way. We nodded. I passed him again a while after. He'd got older. We nodded."}, null),
            new Lore.Entry("poolrooms", "Bridge Hall", new String[]{
                "Bridges at every height, going across. I picked one and met nobody.\n\nLooked up from the middle. Feet, on the one above, stopped where I'd stopped.\n\nI took a step. They're very well mannered, they waited till I'd finished."}, null),
            new Lore.Entry("poolrooms", "Escalator Atrium, Out of Order", new String[]{
                "OUT OF ORDER\nPlease walk.\n\n(On the back:)\nIt isn't out of order. We turned it off. It was only going down, both of them were, and they kept arriving empty and going back for more."}, null),
            new Lore.Entry("poolrooms", "Water Wall", new String[]{
                "It comes down like a sheet of glass, three floors of it, and you can put your arm through.\n\nI put my arm through. Someone shook my hand. Firm. Dry."}, null),
            new Lore.Entry("poolrooms", "Water Tower Gauge", new String[]{
                "The tank has a glass strip up the side so you can read the level.\n\nFULL\n3/4\n1/2\n1/4\n\nIt's at a half. There's a hand flat against the glass at a quarter, the way you'd wait for a bus."}, null),
            new Lore.Entry("poolrooms", "Spiral Stair Hall", new String[]{
                "Went up it. Got to where I started.\n\nCame down it. Got to where I started.\n\nI've left my towel on the third step to see which of us moves."}, null));
    }

    private static List<Lore.Entry> part2() {
        return List.of(
            new Lore.Entry("poolrooms", "Mosaic, a Description", new String[]{
                "A big picture in little tiles on the atrium floor. Blue, mostly. A figure swimming.\n\nYou only see it from the top. From the bottom you're standing on it and it's just colours.",
                "I went up and looked again. It's got further. It'll be at the steps by the weekend."}, null),
            new Lore.Entry("poolrooms", "Aqueduct Hall", new String[]{
                "A river overhead, on arches, crossing a room to get to another room.\n\nThere's a drip about halfway. It falls on the same tile every time, and that tile is worn down like a doorstep."}, null),
            new Lore.Entry("poolrooms", "Flume Hub Height Chart", new String[]{
                "YOU MUST BE THIS TALL TO RIDE\n--------------------\n\n(The line is at 1.2 m. There is a second line, at 2.6 m, in the same paint.)\n\nYOU MUST NOT BE THIS TALL"}, null),
            new Lore.Entry("poolrooms", "Flume, Blue", new String[]{
                "Count while you're in it, so you know. I counted nine the first time.\n\nEleven the second.\n\nThere was a bend on the third I didn't recognise and somebody in it, sat up, holding the sides, saying \"is it my turn yet?\""}, null),
            new Lore.Entry("poolrooms", "Spectator Hall", new String[]{
                "Rows and rows of seats, all wet.\n\nNot splashed. Wet from being sat in."}, null),
            new Lore.Entry("poolrooms", "Gala Programme", new String[]{
                "SWIMMING GALA\n\n1. 50 m Freestyle\n2. 50 m Backstroke\n3. 50 m Underwater\n4. 50 m Underwater\n5. 50 m Underwater\n6. Roll call"}, null),
            new Lore.Entry("poolrooms", "Underwater Ballroom", new String[]{
                "It's got chandeliers. They work.\n\nEverything in there moves slowly, even you. I thought I could hear a waltz but it was only my heart, in three.\n\nThere are marks on the floor where people have turned. All in pairs. None of them's very deep, except the ones by the door."}, null),
            new Lore.Entry("poolrooms", "Dance Card", new String[]{
                "1. Waltz ....... M.\n2. Waltz ....... M.\n3. Slow ........ M.\n4. Slower ...... M.\n5. Hold breath . M.\n6. Last ........ (wet through, can't read)"}, null),
            new Lore.Entry("poolrooms", "Synchronised Theatre", new String[]{
                "Eight swimmers. Every arm at the same time. You've never seen anything like it.\n\nI clapped. All eight looked at me at the same time."}, null),
            new Lore.Entry("poolrooms", "The Reflecting Hall", new String[]{
                "Don't walk in it. It's a finger deep and perfectly still and it's got the whole ceiling in it.\n\nI leaned over. There was the ceiling, the lamps, the columns. No me.\n\nI stood up very carefully so as not to disturb whoever that wasn't."}, null),
            new Lore.Entry("poolrooms", "Fountain Plaza, Coins", new String[]{
                "Emptied the fountain. Count as follows:\n\nCoins: 212\nButtons: 9\nKeys: 1\n\nThe key's for a locker. The locker has a towel in it and a note: \"make another one.\""}, null),
            new Lore.Entry("poolrooms", "Greenhouse Pool, Watering", new String[]{
                "Do not water the plants. They're in a greenhouse with a pool in it.\n\nDo not prune the plants. The one at the back was pruned in spring and it's been sulking.\n\nDo not turn your back on the one at the back."}, null),
            new Lore.Entry("poolrooms", "Rooftop Bar List", new String[]{
                "Almond Water, still\nAlmond Water, sparkling\nAlmond Water, from the pool\nTab: please settle up before you leave\n\n(Nobody has settled up.)"}, null),
            new Lore.Entry("poolrooms", "Night Pool", new String[]{
                "They keep it dark on purpose. Lights under the water only. You look down at your own legs and they're the brightest thing in the room.\n\nI had my legs up on the side when I saw how many there were."}, null),
            new Lore.Entry("poolrooms", "Hotel Pool: Guest Notice", new String[]{
                "WELCOME\n\nPool hours: 7 till 10\nTowels: at reception\nReception: at your hotel\n\nWe do hope you are staying at a hotel."}, null),
            new Lore.Entry("poolrooms", "Room Key Card", new String[]{
                "ROOM 000\n\nCheckout is at eleven.\n\nYou have been checked out. Someone very like you came down at eleven with your bag."}, null),
            new Lore.Entry("poolrooms", "Gymnasium Pool", new String[]{
                "Wall bars, ropes, a vaulting horse, and instead of a floor, water.\n\nI'll tell you what gets me. The ropes are wet right up to the ceiling."}, null),
            new Lore.Entry("poolrooms", "Water Polo, Final Score", new String[]{
                "WHITE CAPS   4\nBLUE CAPS    4\n\nExtra time:\nWHITE CAPS   4\nBLUE CAPS    0\n\n(It isn't that Blue lost the goals. It's that there's no Blue.)"}, null),
            new Lore.Entry("poolrooms", "The Flooded Floor", new String[]{
                "All of it's under. Desks, doors, a coat stand. Up to the shin and flat as paper.\n\nYou can tell where people have walked, because the water hasn't closed up yet."}, null),
            new Lore.Entry("poolrooms", "The Dry Floor", new String[]{
                "Someone pulled the plug on an entire floor.\n\nYou climb down the ladder into the deep end and stand there with your hands in your pockets and it's fine, it's just a room.\n\nThen you hear it being filled. Not here. Next door. They're doing them in order."}, null),
            new Lore.Entry("poolrooms", "Grand Cistern", new String[]{
                "Three hundred columns. I counted by touching each one.\n\nTwo were warm."}, null),
            new Lore.Entry("poolrooms", "Underwater Tunnel, Glass Cleaner", new String[]{
                "I clean the tunnel. Glass over your head, water over the glass.\n\nThere's always a smear I can't shift. I scrub and scrub and it's still there.",
                "It's on the other side. I worked that out today, when it scrubbed back."}, null),
            new Lore.Entry("poolrooms", "The Blue Arches", new String[]{
                "Arch, arch, arch, all blue, all the same, like looking into a mirror with a mirror behind you.\n\nI went through twelve and came to one with my shoes under it. I'd been carrying my shoes."}, null),
            new Lore.Entry("poolrooms", "Porthole Pool", new String[]{
                "Round windows, just under the waterline. I put my face up to one.\n\nIt's a room. Yellow walls. Someone was sat on the carpet, looking up at the round light in their ceiling.\n\nI knocked. They got up and moved along."}, null),
            new Lore.Entry("poolrooms", "Round White Hall", new String[]{
                "No corners. You don't notice how much you like corners.\n\nI put my back to the wall to feel safe and followed it round, and followed it round, and I never came to the door I used."}, null),
            new Lore.Entry("poolrooms", "Grotto", new String[]{
                "It's pretend rock. You can see the join.\n\nThe little lights are pretend stars. The drip's a pump.\n\nI can't find what's doing the breathing, though. It's ever so well done."}, null),
            new Lore.Entry("poolrooms", "Hammam, Order of Service", new String[]{
                "1. Warm room\n2. Hot room\n3. Hotter room\n4. Lie down\n5. The attendant will wash your back\n\nWe do not employ an attendant."}, null),
            new Lore.Entry("poolrooms", "Ice Bath Log", new String[]{
                "Name / Time in / Time out\n\nR.    09:00   09:02\nR.    09:10   09:13\nR.    09:20   09:31\nR.    09:40"}, null),
            new Lore.Entry("poolrooms", "Sauna Row", new String[]{
                "Six doors. Little window in each. Five are fogged up.\n\nSomeone's drawn a smile in the fog on the third. From the inside. The eyes came later, when I'd already said hello."}, null),
            new Lore.Entry("poolrooms", "Spa Labyrinth", new String[]{
                "Treatment rooms, all the same: a bed, a candle, a bowl of round stones.\n\nTake a stone with you and put one down at each turn. That's what I did.\n\nI've got more stones now than I started with."}, null),
            new Lore.Entry("poolrooms", "Spa Menu", new String[]{
                "Warm Stone ............ 30 min\nWarm Stone, Deep ...... 60 min\nCold Stone ............ until found"}, null),
            new Lore.Entry("poolrooms", "Splash Pad", new String[]{
                "Jets come up out of the floor. They go in a pattern. Children work it out in about a minute and run between them.\n\nI watched it all day and worked it out. It isn't a pattern for missing you. It's a pattern for where you'll stand."}, null),
            new Lore.Entry("poolrooms", "Hydrotherapy, Patient Card", new String[]{
                "Complaint: stiff knee\nTreatment: water, warm, daily\n\nWeek 1: easier\nWeek 2: much easier\nWeek 3: bends both ways\nDischarged"}, null),
            new Lore.Entry("poolrooms", "Pool Cafe: Specials", new String[]{
                "SOUP OF THE DAY\nTepid\n\nSANDWICHES\nPlease choose from the floor of the display\n\nCHILDREN'S MENU\nWe are out of children's menus"}, null),
            new Lore.Entry("poolrooms", "Pool Cafe: Receipt", new String[]{
                "2 TEA\n1 TOAST\nTABLE 4\n\nTHANK YOU, HOPE TO SEE YOU BOTH AGAIN\n\n(I'm on my own. I've been on my own for weeks. The other cup's empty.)"}, null),
            new Lore.Entry("poolrooms", "Elevator Lobby", new String[]{
                "I pressed the button and both arrows lit up.\n\nIt came. It was full. Everybody was in their swimming things, dripping, looking at the numbers.\n\n\"Next one,\" I said. They all shook their heads."}, null),
            new Lore.Entry("poolrooms", "Lift, Little Drain", new String[]{
                "Why's there a drain in the floor of the lift?\n\nIt's for the water.\n\nWhat water?\n\nYou'll want to stand on the bench."}, null),
            new Lore.Entry("poolrooms", "Pipe Organ Room", new String[]{
                "Whoever built the plumbing had a sense of humour, or a religion.\n\nWhen the pumps change over, the pipes play. Two notes. Then a long one you feel in your teeth.\n\nI've started standing up for it. It seemed wrong not to."}, null),
            new Lore.Entry("poolrooms", "Lifeguard Tower Room", new String[]{
                "Best view in the place. You can see every lane.\n\nI found the last one's notebook. A mark for every swimmer in and a mark for every swimmer out.\n\nIt balanced every day for years. The last page is all \"in\"."}, null),
            new Lore.Entry("poolrooms", "Pool Shop: Stock", new String[]{
                "Goggles ........ 12\nGoggles, left .. 1\nArmbands ....... 6\nArmbands, long . 6\nCaps ........... 30\nNoseclips ...... 2, returned, still warm"}, null),
            new Lore.Entry("poolrooms", "The First Pool", new String[]{
                "I'd heard there was one. Before the lanes and the lights, before anyone thought of white tile. Just a hole somebody lined.\n\nIt's small. It's down where there's nobody to show it to.",
                "I got in. It fits one person exactly. I don't want to say how I know it was me it fits."}, null),
            new Lore.Entry("poolrooms", "Plaster Tunnel", new String[]{
                "Rough white plaster, like the inside of an egg. No tile at all. You bend to get through.\n\nThere are fingermarks in it from when it was wet. All the way along. All going the way I was going."}, null),
            new Lore.Entry("poolrooms", "Light Well", new String[]{
                "A shaft with glass on all sides. You look in from your floor and see straight into the others.\n\nEveryone's got a face at the glass. I thought they were reflections, until I sneezed and they all looked at me."}, null),
            new Lore.Entry("poolrooms", "Crawlspace Between Floors", new String[]{
                "There's a gap between one floor's ceiling and the next one's floor. High enough for a person on their elbows.\n\nI found a blanket in there, and a candle end, and a list of footsteps. Whose, and when, and what sort of mood they were in.\n\nI'm on it. \"Lost. Being brave.\""}, null),
            new Lore.Entry("poolrooms", "A Hole in the Deck", new String[]{
                "CAUTION: DROP\n\nIt's deep water at the bottom. It's quite safe. It's actually rather fun.\n\nWhat isn't on the sign is the ladder back up is on another floor, and the other floor's on another day."}, null),
            new Lore.Entry("poolrooms", "Pool Ladder Through the Ceiling", new String[]{
                "Chrome ladder. Comes up out of the water, goes on up, through a round hole in the ceiling, into the next pool.\n\nI climbed it and came up in the water. For a moment I didn't know which way I'd been going.\n\nI still don't. My ears popped twice."}, null),
            new Lore.Entry("poolrooms", "Plunge Shaft", new String[]{
                "You take a breath at the top and swim down and there's another pool. That's all it is. People do it all the time.\n\nHalfway there's a ledge. Someone's left a chair on it."}, null),
            new Lore.Entry("poolrooms", "Six Floors, One Bucket", new String[]{
                "I filled a bucket on the roof and carried it down, floor by floor, to see if the water was the same.\n\nRoof: tastes of nothing.\nUpper: tastes of nothing.\nMain: tastes of chlorine.\nLower: the bucket's lighter.\nUndercroft: the bucket's warm.",
                "I didn't taste it at the Deep. It had started tipping toward the pool on its own, like a dog that knows it's nearly home."}, null),
            new Lore.Entry("poolrooms", "Lost Child Announcement", new String[]{
                "Would the parents of a small child in a yellow costume please come to the Upper Pools.\n\nWould the parents of a small child in a yellow costume please come to the Main Pools.\n\nWould the parents of a small child in a yellow costume please stay where they are. It is coming to you."}, null),
            new Lore.Entry("offices", "Temp Work (1)", new String[]{
                "The agency said two weeks, light admin, ask for whoever's on reception.\n\nThere was nobody on reception. There was a badge with TEMP on it and a desk with a chair pulled out. So I sat down."}, "Temp Work"),
            new Lore.Entry("offices", "Temp Work (2)", new String[]{
                "Day three. The work is an in-tray. I read each page, I initial it, I put it in the out-tray.\n\nThis morning the in-tray had my initials on every sheet already. I did them again underneath. It seemed to be what was wanted."}, "Temp Work"),
            new Lore.Entry("offices", "Temp Work (3)", new String[]{
                "I asked the person two desks along where the canteen was. They've got a lovely jumper on. They didn't turn round.\n\nI went over to ask again. They'd got someone else's face on. It was on quite well.",
                "I ate at my desk. I'm going to keep eating at my desk."}, "Temp Work"),
            new Lore.Entry("offices", "Temp Work (4)", new String[]{
                "Day nine. I took the lift to go home. It let me off on four. I took it again. Four.\n\nI walked up a floor and it was four, with the carpet gone. I'm going to stop counting them. It upsets the lift."}, "Temp Work"),
            new Lore.Entry("offices", "Temp Work (5)", new String[]{
                "I've found something. Past the glass offices, in a plain wall, there's a white front door. A house door. Brass knob, mat and everything.\n\nThere's light under it, the yellow sort, like when you're small and in bed and they're still up downstairs.",
                "Two weeks is up today anyway. I've left the badge on the desk.\n\nWhoever's next: the jumper one likes it if you say good morning."}, "Temp Work"),
            new Lore.Entry("home", "Temp Work (6)", new String[]{
                "It's a house. That's all it is. It's carpet and lamps and a fan going round. I said hello and nobody said it back and it was the nicest nobody I've had in weeks.\n\nI slept on a sofa with my coat over me."}, "Temp Work"),
            new Lore.Entry("home", "Temp Work (7)", new String[]{
                "I've been looking for the kitchen from this morning. I've found nine others. One had a sandwich in the fridge, cut in triangles.\n\nI initialled the plate. Then I felt daft and washed it up."}, "Temp Work"),
            new Lore.Entry("home", "Temp Work (8)", new String[]{
                "There's a little office in this house. Desk, chair pulled out, in-tray. The white door's on the wall behind it, with that light under it. It's a cold sort of light from this side.\n\nI could go back. It'd be Monday.",
                "There was one sheet in the tray. It said: \"Thank you for all your work. We'd like to make you permanent.\"\n\nI've put it in the out-tray. I haven't initialled it."}, "Temp Work"),
            new Lore.Entry("offices", "Vacant Floor: To Let", new String[]{
                "TO LET\nOPEN PLAN, 40,000 SQ FT\n\nCarpet: yes\nCeiling: yes\nEnds: on request"}, null),
            new Lore.Entry("offices", "Phone Points", new String[]{
                "There's a phone point in the floor every six feet, right across the empty part. Hundreds. No desks.\n\nI plugged one phone in, in the middle, to see if the line was live.\n\nAll of them rang."}, null),
            new Lore.Entry("offices", "Dents in the Carpet", new String[]{
                "You can see where the desks were. Four dents each. Rows and rows.\n\nI walked down between them like you would. I said excuse me at one point. I don't know what to. There were two extra dents by the chair ones, though, and they were fresh."}, null),
            new Lore.Entry("offices", "Cubicle Rules", new String[]{
                "1. Walls are for privacy. Do not look over.\n2. If somebody looks over yours, smile.\n3. If they keep looking, they are not standing up. Do not work out how tall that makes them."}, null),
            new Lore.Entry("offices", "Photo Frame, Desk 114", new String[]{
                "Every desk's got a frame with a picture in it. A family on a beach, squinting.\n\nIt's the same family. It's the same beach. On each desk they're a step nearer the camera.\n\nI'm at 114. I can count their teeth. I'm not going to 115."}, null),
            new Lore.Entry("offices", "Swear Jar", new String[]{
                "SWEAR JAR\n20p a time\n\n(There's 20p in it, and a slip: \"Sorry. It was right behind me.\")"}, null),
            new Lore.Entry("offices", "Filing: How It Works", new String[]{
                "A to F: people who work here\nG to M: people who worked here\nN to S: people who will\nT to Z: correspondence"}, null),
            new Lore.Entry("offices", "My File", new String[]{
                "I looked myself up. You would.\n\nOne sheet. Name, height, start date. Start date's today. I've been here a month.",
                "Under \"reason for leaving\" somebody's written \"didn't\" and gone over it a few times, thinking about something else."}, null),
            new Lore.Entry("offices", "Glass Offices: Blinds", new String[]{
                "Please leave the blinds open. We've had complaints that people feel shut out.\n\nPlease leave the blinds closed. We've had complaints that people feel looked at.\n\nThere's nobody in the glass offices. Please decide about the blinds."}, null),
            new Lore.Entry("offices", "Handprint", new String[]{
                "There's a handprint on the inside of the glass, up near the ceiling.\n\nCleaner does it every night. I asked her. She says she doesn't mind, it's company. She says it's always a left."}, null),
            new Lore.Entry("offices", "Corridor of Doors", new String[]{
                "Door. Door. Door. Door. All the way down, both sides, all shut, a number on each and no handle on some.\n\nI knocked on them as I went by. Just for the rhythm.\n\nBy the end I was hearing it knocked back, one door behind. By the very end it was one door in front."}, null),
            new Lore.Entry("offices", "Door List, East Corridor", new String[]{
                "401  Store\n402  Store\n403  Meeting\n404  Not found\n405  Store\n406  Do not store"}, null),
            new Lore.Entry("offices", "Service Corridor", new String[]{
                "This is the bit you're not meant to see. Bare block, pipes, one light in three.\n\nThe walls sweat. If you put your ear to them you can hear the office on the other side, typing. There isn't an office on the other side. I've been round."}, null),
            new Lore.Entry("offices", "Meeting Room 2, Booking", new String[]{
                "09:00  Booked\n10:00  Booked\n11:00  Booked\n12:00  Booked\n13:00  Booked\n\nBooked by: Meeting Room 3"}, null),
            new Lore.Entry("offices", "Minutes", new String[]{
                "Present: Nine\nApologies: None\n\n1. It was agreed.\n2. It was agreed again, louder.\n3. Someone asked who had joined the call. There was no call. It was agreed not to ask.",
                "Actions:\nAll: do not use the chair at the end\nAll: do not move the chair at the end"}, null),
            new Lore.Entry("offices", "Whiteboard, Do Not Wipe", new String[]{
                "(copied off a whiteboard, in case)\n\nQ1 -> Q2 -> Q3 -> Q4 -> Q5\n\n\"grow the space\"\n\"who is it for\"\n\"WHO IS IT FOR\"\n\n(then a circle, gone round and round until the pen ran out)"}, null),
            new Lore.Entry("offices", "Pillar Hall", new String[]{
                "They took everything out except what was holding it up. Pillars every few steps, off into the dark.\n\nI found a coat hung on one, and I was glad, and then I found the same coat on the next. It's following along to be friendly. That's how I've decided to take it."}, null),
            new Lore.Entry("offices", "Interior Offices, Rent", new String[]{
                "No windows. Cheaper that way.\n\nSomeone's drawn one, with a marker, quite well. Curtains. A hill. A tree.\n\nThere's a second drawing beside it, newer. Same hill, same tree. Somebody under it."}, null),
            new Lore.Entry("offices", "Things in the Wrong Place", new String[]{
                "- A sink, waist high, in a corridor, no pipes\n- A step, up, in the middle of a flat floor\n- A door eight inches wide\n- A light switch on the ceiling\n- Me"}, null),
            new Lore.Entry("offices", "Dark Offices", new String[]{
                "The bulbs aren't dead. I got up and checked one. It was loose, a quarter turn.\n\nThey all are. Somebody's gone round this whole part with a ladder, unscrewing every one just enough.\n\nI tightened mine. I heard the ladder being moved."}, null),
            new Lore.Entry("offices", "Damp Report, West Side", new String[]{
                "Carpet: lifting\nTiles: down\nWall: soft\nSmell: like a cellar\n\nRecommendation: do not fix. It's stopped spreading. It stopped when it got to the desk with the plant. We think it likes the plant."}, null),
            new Lore.Entry("offices", "Break Room Notice", new String[]{
                "YOUR MOTHER DOES NOT WORK HERE\n\nPlease wash up your own mug.\n\n(Under it, in small careful letters:)\nShe does. She started Tuesday. She says you look thin."}, null),
            new Lore.Entry("offices", "Fridge Audit", new String[]{
                "Milk, in date\nMilk, in date\nYoghurt, \"MARTIN\"\nSandwich, \"NOT MARTIN\"\nJar, no label, do not open\nJar, no label, opened\n\nMartin isn't on the staff list. He's on the rota."}, null),
            new Lore.Entry("offices", "Vending Machine, a Warning", new String[]{
                "B4 gives you what you ask for.\nC2 gives you what's in C3.\nD1 takes your money and says thank you out loud.\n\nNobody presses E5. It isn't lit up. It's just always a bit warm when you go past."}, null),
            new Lore.Entry("offices", "Copy Room: Test Page", new String[]{
                "Test page.\nTest page.\nTest page.\nTest page.\nTest pgae.\nTest page.\nCan you see this one\nTest page."}, null),
            new Lore.Entry("offices", "Photocopy of a Hand", new String[]{
                "(A photocopy of a hand, palm down, very black and white. Somebody has written on it:)\n\nFound on the glass this morning. Not mine. I've tried mine against it.\n\nIt's got a line too many. I don't mean fingers. I mean it's longer in the lifeline than the hand is."}, null),
            new Lore.Entry("offices", "Training Room: Slide 12", new String[]{
                "SLIDE 12\nWhat to do if a colleague does not blink\n\n- Stay calm\n- Keep talking\n- Keep your eyes on them\n- Your eyes will get tired\n- This is normal\n\nSLIDE 13\n(there is no slide 13)"}, null),
            new Lore.Entry("offices", "Training Certificate", new String[]{
                "THIS IS TO CERTIFY THAT\n\n.......................\n\nHAS COMPLETED\n\n\"SITTING CORRECTLY\"\n\nwith distinction.",
                "(It has been stapled to the back of a chair. The chair's got a dent in it like someone's still very much at it.)"}, null),
            new Lore.Entry("offices", "Mail Room: Pigeonholes", new String[]{
                "Every slot's got a name. I sorted a whole sack to be useful.\n\nLast letter had my name on. There was a slot for it. New label, tape still shiny.",
                "The letter just said \"You'll be wanting somewhere to put these.\""}, null),
            new Lore.Entry("offices", "Reception: Visitor Book", new String[]{
                "Name / Seeing / In / Out\n\nA. ____ / whoever is here / 09:00 /\nB. ____ / whoever is here / 09:20 /\nC. ____ / A or B / 10:15 /\nD. ____ / nobody, thanks / 10:16 / 10:17"}, null),
            new Lore.Entry("offices", "Reception Bell", new String[]{
                "PLEASE RING FOR ATTENTION\n\n(The word FOR has been crossed out and NOT TO GET written over it.)"}, null),
            new Lore.Entry("offices", "Server Room: Label", new String[]{
                "RACK A  mail\nRACK B  files\nRACK C  phones\nRACK D  not ours\nRACK E  not ours either, but D seems fond of it\n\nIf D stops, turn E off and on. Say sorry first."}, null),
            new Lore.Entry("offices", "Server Log", new String[]{
                "02:00  user logged in\n02:00  user logged in\n02:00  user logged in\n02:01  too many users\n02:01  please form a line\n02:14  thank you"}, null),
            new Lore.Entry("offices", "Executive Office", new String[]{
                "Big desk. Real wood. A window, with a view of rain.\n\nSat in the chair. It's still warm, they always say that, don't they, only this was warm the way a car seat is when it's been set for you.\n\nIt went up a bit. It knew my height."}, null),
            new Lore.Entry("offices", "Note Under the Blotter", new String[]{
                "To my successor,\n\nThe top drawer sticks. The view is a recording. Never sign anything on a Thursday.\n\nYou'll be asked if you want the lights on. There isn't a wrong answer, there's just one they like."}, null),
            new Lore.Entry("offices", "Archive Box, Contents", new String[]{
                "BOX 88\n1. Papers, various\n2. Papers, various\n3. A stapler, full\n4. A key to box 89",
                "BOX 89\n1. Papers, various\n2. A key to box 88\n3. A photograph of whoever's opening the box, from above"}, null),
            new Lore.Entry("offices", "Hatch in the Ceiling", new String[]{
                "You get up through a cupboard in the yellow rooms. A ladder, a tile, and then you're pushing your head up through an office floor like a mole.\n\nThere was somebody at a desk, back to me. I said sorry.\n\nThey'd put a \"wet floor\" sign by the hatch before I'd got my knees up. I never saw them move."}, null),
            new Lore.Entry("offices", "Where the Floor's Gone", new String[]{
                "The floor's fallen in, over by the cubes. A desk went with it. You can look down and see it on the floor below, the right way up, chair tucked in.\n\nI dropped down after it. Didn't hurt a bit. That's what's bothering me, really. I'm not a light man."}, null),
            new Lore.Entry("offices", "The Department", new String[]{
                "Every desk the same. I don't mean the same make. Same mug, same coat, same pen on the same line of the same letter, all half finished.\n\nI sat down at one to rest my feet and I'd got the pen in my hand before I noticed. It's a good letter. I know how it goes."}, null),
            new Lore.Entry("offices", "One Computer On", new String[]{
                "Dark floor, miles of it, one screen lit.\n\nThere was a document open with a single line and the cursor after it.\n\n\"I'll be back in a minute, don't close this.\"",
                "I waited a minute. It typed a full stop."}, null),
            new Lore.Entry("offices", "Six Exits", new String[]{
                "Followed the green signs. The first five go to walls.\n\nI've started to think they're not for us. You put a sign up where you want somebody to stop."}, null),
            new Lore.Entry("offices", "Leaving Card", new String[]{
                "SORRY YOU'RE LEAVING!\n\nAll the best - Jan\nGood luck!! - Post Room\nIt won't be the same - Lift 2\nWe'll keep your chair as it is - Everyone",
                "(There's a space in the middle for the name. It's been left for you to do.)"}, null),
            new Lore.Entry("offices", "Post-it on a Lift Button", new String[]{
                "(pink) floor 5 is fine. it's the going to it\n\n(pink) don't talk to the mirror, it's started finishing my sentences\n\n(yellow) there isn't a mirror in lift 1"}, null),
            new Lore.Entry("offices", "Window Seat", new String[]{
                "The rain runs down, there's a car park, there's a street lamp. I waved at the car park for something to do.\n\nA car flashed its lights. Then, very slowly, the next one along. Then the next. They're coming to the end of the row. It's the row that points at the building."}, null),
            new Lore.Entry("offices", "Printed Email: Welcome Lunch", new String[]{
                "From: Floor 3 Social\nTo: You\nSubject: Welcome lunch!!\n\nWe've saved you a seat! We've saved you all the seats. We've been sat in the others since we heard.\n\nRSVP not needed. We can see you reading this."}, null),
            new Lore.Entry("home", "House Sitting (1)", new String[]{
                "Dear house sitter,\n\nThank you so much for doing this! It's only for the weekend.\n\nPlants: a cup each. Post: on the side. Cat: she comes and goes.\n\nMake yourself at home. We've left the lights on for you."}, "House Sitting"),
            new Lore.Entry("home", "House Sitting (2)", new String[]{
                "Dear both,\n\nAll fine here! Watered the plants. There were four on the list and I've done sixteen, I hope that's right. They all looked thirsty.\n\nHaven't seen the cat but the bowl's been licked."}, "House Sitting"),
            new Lore.Entry("home", "House Sitting (3)", new String[]{
                "Dear both,\n\nI know you said the weekend. I'm happy to stay on. I just wondered if you could say which weekend.\n\nPost's still coming. I've put it with the rest. I've had to move into the second dining room."}, "House Sitting"),
            new Lore.Entry("home", "House Sitting (4)", new String[]{
                "Dear both,\n\nFound the cat! She was asleep on a warm patch on the landing. She's grey. She let me stroke her.\n\nI went to put it on the calendar and there's a photo there of you two and the cat. She's ginger."}, "House Sitting"),
            new Lore.Entry("home", "House Sitting (5)", new String[]{
                "Dear both,\n\nI've stopped watering them. They were doing better than I was.\n\nThe grey cat brought me something. It's a door key. She put it on my slipper and sat back to see what I'd do. It doesn't fit anything yet, but she keeps looking down the hall."}, "House Sitting"),
            new Lore.Entry("home", "House Sitting (6)", new String[]{
                "Dear house sitter,\n\nThank you so much for doing this! It's only for the weekend.\n\nPlants: they'll tell you. Post: burn it. Cat: do as she says.\n\nI've left the lights on for you. I've left the key on your slipper."}, "House Sitting"),
            new Lore.Entry("home", "Note by the Light Switch", new String[]{
                "UP is on.\nDOWN is off.\nMIDDLE is the room above.\n\nPlease leave in the middle, she's reading."}, null),
            new Lore.Entry("home", "Ceiling Fan Warranty", new String[]{
                "Your fan has three speeds:\n\nSLOW\nSLOWER\nAS IT WAS WHEN YOU CAME IN\n\nThis fan is guaranteed for the life of the house."}, null),
            new Lore.Entry("home", "Television Guide", new String[]{
                "6:00  News\n6:30  A room\n7:00  A room (repeat)\n7:30  A room, with someone in it\n8:00  Film: \"The Blue Screen\"\n10:00 A room\nClose"}, null),
            new Lore.Entry("home", "Tape with No Label", new String[]{
                "Put a tape on. It was a birthday, ages ago. Everybody waving at the camera.\n\nI kept rewinding it because it made me happy. About the tenth time I noticed they stop waving when I press stop. Not when the tape stops. Just before. When I reach for it."}, null),
            new Lore.Entry("home", "Remote Control", new String[]{
                "IF FOUND, please return to the arm of the green sofa.\n\n(There are five green sofas. There's a remote on the arm of each. There's a note under each remote. They all say \"not this one\".)"}, null),
            new Lore.Entry("home", "Recipe, Sunday Roast", new String[]{
                "1 chicken\nPotatoes, enough\nCarrots\nGravy\n\nLay the table for the number of people there are.\nCount again.\nLay one more.\n\nServe hot. Leave the kitchen until the chairs have stopped."}, null),
            new Lore.Entry("home", "Leftovers", new String[]{
                "(on a strip of tape on a box)\n\nSOUP\nmade Sunday\neat by Sunday\n\n(It's Sunday. I've checked four calendars. It's a nice soup.)"}, null),
            new Lore.Entry("home", "Kitchen Drawer", new String[]{
                "- string\n- batteries, flat\n- batteries, warm\n- keys, 30, to other houses\n- a candle shaped like a 7\n- takeaway menu, \"WE DELIVER INSIDE\""}, null),
            new Lore.Entry("home", "Takeaway Menu", new String[]{
                "WE DELIVER INSIDE\n\n1. Rice\n2. Noodles\n3. The usual\n\nPlease tell the driver which floor.\nPlease tell the driver he can come out now."}, null),
            new Lore.Entry("home", "Tap Water", new String[]{
                "Runs cold for ages and then runs warm. Not hot. Warm.\n\nI let it go over my hand and thought, that's nice, that's just the same as me. Then I turned it off a bit fast."}, null),
            new Lore.Entry("home", "Place Cards", new String[]{
                "(Six little folded cards.)\n\nGRANDAD\nMUM\nDAD\nYOU\nYOU\nYOU"}, null),
            new Lore.Entry("home", "Bedroom Door, Child's Sign", new String[]{
                "KEEP OUT\nNO GROWN UPS\nNO MONSTERS\n\n(under it)\nok SOME monsters"}, null),
            new Lore.Entry("home", "Under the Bed", new String[]{
                "I had a look, like you do. Dust, a sock, a board game.\n\nI lay down there a while. It's a good place to think. You see everybody's feet.\n\nI should say there weren't any feet. I just mean, you'd see them. I waited till I would've."}, null),
            new Lore.Entry("home", "The Beds Upstairs", new String[]{
                "All made. Corners tucked in like a hospital. I've tried nine.\n\nThere's always a dip, though, and it's always been slept in on the side I'd choose."}, null),
            new Lore.Entry("home", "Bathroom Mirror, in Steam", new String[]{
                "(Copied down before it faded.)\n\nBACK IN 5\n\nIt hadn't faded when I'd finished my bath. It said BACK IN 4."}, null),
            new Lore.Entry("home", "Bath Night", new String[]{
                "There's a tide mark on the bath that's higher than the bath."}, null),
            new Lore.Entry("home", "Washing Machine Manual, p. 12", new String[]{
                "YOUR MACHINE MAY START BY ITSELF.\nThis is a feature.\n\nYOUR MACHINE MAY CONTAIN CLOTHES.\nThese are yours.\n\nYOUR MACHINE MAY CONTAIN CLOTHES YOU HAVE NOT WORN YET.\nDo not iron."}, null),
            new Lore.Entry("home", "Odd Socks", new String[]{
                "I pair socks to calm down. There's always one over.\n\nIn this house there's two over, and they match, and they're small, and they're damp, and I'd rather hoover for a bit."}, null),
            new Lore.Entry("home", "Airing Cupboard", new String[]{
                "Warmest spot in the house. I sat in there with the door to.\n\nIt's got pencil marks on the frame, heights, with dates. One child, going up nicely, year on year, up past the shelf, past the top of the frame, and on across the ceiling."}, null),
            new Lore.Entry("home", "Sunroom", new String[]{
                "Glass all round and it's bright out, that warm sort of late bright. You can't see anything through it. It's just light.\n\nI had a nap in the wicker chair and got a bit of colour on one side. The side away from the window."}, null),
            new Lore.Entry("home", "Home Theatre, House Rules", new String[]{
                "Shoes off. Phones off.\n\nIf the film has your house in it, stay to the end. It's rude to leave before you do."}, null),
            new Lore.Entry("home", "Attic Boxes", new String[]{
                "XMAS\nXMAS\nBABY CLOTHES\nPHOTOS\nPHOTOS (NOT US)\nXMAS\nDO NOT DROP\nDO NOT STACK\nDO NOT ANSWER"}, null),
            new Lore.Entry("home", "Photo Album, Captions Only", new String[]{
                "\"The new house!\"\n\"The garden\"\n\"The new new house\"\n\"Us in the hall\"\n\"The hall\"\n\"The hall\"\n\"The hall\"\n\"Us, waving, from the far end\""}, null),
            new Lore.Entry("home", "Garage", new String[]{
                "There's an oil stain and a workbench and a light on a pull and no car. There's not a big door, either. There's a wall where the big door would be.\n\nThe oil's wet."}, null),
            new Lore.Entry("home", "Decorator's Quote", new String[]{
                "To strip and paper: 1 room ......... 80\nTo strip and paper: the next ....... 80\nTo strip and paper: the next ....... 80\n\nNotes: customer keeps saying it's nearly done. I can hear someone papering ahead of me. They're quicker."}, null),
            new Lore.Entry("home", "Under the Wallpaper", new String[]{
                "You strip it off and there's another under it, and another, and they're all somebody's idea of cheerful.\n\nSeventh one down someone had written on the plaster. A date, a name, and \"we were happy here, please be careful with it.\"\n\nI put it all back as best I could."}, null),
            new Lore.Entry("home", "Basement Steps", new String[]{
                "Sixteen down to the first basement. Sixteen to the next. I did it four times, then I stood there and listened.\n\nIt's still a house. Somebody's got a rumpus room down here with a dartboard. It just gets harder to believe in upstairs."}, null),
            new Lore.Entry("home", "The Furnace", new String[]{
                "It ticks as it cools down. It's always cooling down.\n\nI put my hand on it and felt it catch, deep inside, and all the vents in the house breathed out at once. A door shut, upstairs, gently. I expect that's the draught."}, null),
            new Lore.Entry("home", "Dartboard Scores", new String[]{
                "ME      180  180  180\nYOU     (blank)\n\nYour go."}, null),
            new Lore.Entry("home", "Indoor Street", new String[]{
                "You open a cupboard and there's a street in there. Front doors, brick, little lamps, and carpet where the road goes. A ceiling, higher up than a ceiling should be.\n\nIt's teatime on it. All the curtains are lit.",
                "I walked right along it looking for my number. I knew when I'd found it. Somebody had left the porch light on."}, null),
            new Lore.Entry("home", "Neighbourhood Watch", new String[]{
                "THIS IS A NEIGHBOURHOOD WATCH AREA\n\nIf you see anything unusual on the street, please tell a neighbour.\n\nIf you see a neighbour, please tell someone."}, null),
            new Lore.Entry("home", "Great Room", new String[]{
                "You come through an ordinary little door and it goes up and up. Gallery round the top. One fan, so far off you can't hear it.\n\nI said \"wow\", quietly, and it came back \"wow\", quietly, from the gallery. A bit late, and a bit like it was being nice."}, null),
            new Lore.Entry("home", "The Stairs That Don't Stop", new String[]{
                "Up on the right, down on the left. Same landing, same little table, same lamp.\n\nI put a biscuit on the table so I'd know. Next landing, a biscuit. I'd have been cross but the next one had a bite out of it."}, null),
            new Lore.Entry("home", "Black Doorway", new String[]{
                "There's a doorway with nothing in it. I don't mean an empty room. I shone my torch and it was like shining it at a wall that was a long way off and not there.\n\nI shut the door. There wasn't a door. I went and got a door."}, null),
            new Lore.Entry("home", "Carpet Dunes", new String[]{
                "The carpet goes up into hills. Real ones, over your head. Same beige, same pile. Somebody's hoovered them in stripes.\n\nI got to the top of one and could see more. There was one lamp out there, on, standing in a dip, next to an armchair. I'd have gone, but I'd got nothing for my feet."}, null),
            new Lore.Entry("home", "Party Invitation", new String[]{
                "YOU ARE INVITED\n\nTo: My birthday\nWhen: You'll see\nWhere: The room with the balloons\nBring: Nothing",
                "Please come. The cake's been lit for ages and I can't blow it out till someone's here to sing."}, null),
            new Lore.Entry("home", "Model Home", new String[]{
                "There's a model house on a table. Doll's house, sort of, only perfect. Tiny lamps, tiny fan going round.\n\nI found the room I was in. There's a tiny table in it with a house on.",
                "I bent down for a closer look and felt the light change behind me, like somebody very big had bent down too."}, null),
            new Lore.Entry("home", "Someone's Christmas", new String[]{
                "Tree's up. Lights on. One present under it, my name on the tag, in my mum's writing.\n\nI haven't opened it. I sat with it for an hour. It's not ticking or anything. It's warm. It purrs a bit if you hold it."}, null),
            new Lore.Entry("home", "Upside-Down Room", new String[]{
                "Sofa on the ceiling, rug, lamp, the lot. All neat. I had to walk round the light.\n\nIt was only when I looked up at the coffee table that I saw the cup on it. Full. Steaming. Falling up."}, null),
            new Lore.Entry("home", "The Door in the Basement", new String[]{
                "Right down at the bottom there's a door that's not the same as the others. It's older. It's got bolts on it, on this side, big ones, all done up.\n\nSomeone's stuck a child's drawing on it, at child height. It's the house. There's one more floor on it than there ought to be. That floor's all scribbled in."}, null),
            new Lore.Entry("home", "Note on the Mat", new String[]{
                "Knocked but there was no answer.\nKnocked but there was no answer.\nKnocked but there was no answer.\nKnocked and\n\n(it's torn there, very straight, along a fold)"}, null),
            new Lore.Entry("basement", "Notes on the Stairs (1)", new String[]{
                "Sam,\n\nThe floor went and you went with it and I heard you land and swear, so I know you're all right.\n\nI'm in the dry bit above you. I can't find where I was. I'm going to find the stairs. STAY THERE.\n\nEdie"}, "Notes on the Stairs"),
            new Lore.Entry("basement", "Notes on the Stairs (3)", new String[]{
                "Sam,\n\nGot your note! It was on the bottom step like you said. You weren't.\n\nI waited all night. I pulled every light on. I'm leaving this and some crackers, and I'm going to do the next stairs along in case we've muddled them.",
                "E."}, "Notes on the Stairs"),
            new Lore.Entry("basement", "Notes on the Stairs (5)", new String[]{
                "Sam,\n\nThe crackers were gone, so you're near. And you left the packet folded up small in the crack of the step, which is such a you thing to do that I sat down and cried.\n\nSame stairs. Noon. I'll shout. You shout back.",
                "P.S. how are you telling noon?"}, "Notes on the Stairs"),
            new Lore.Entry("basement", "Notes on the Stairs (7)", new String[]{
                "Sam,\n\nI shouted and you shouted back. It was you. It said \"Edie, I'm here,\" just like you say it, from the bottom.\n\nI was halfway down when I found your note about not shouting.",
                "I've gone back up. It's still going. It's very good. It's saying it's got the crackers."}, "Notes on the Stairs"),
            new Lore.Entry("basement", "Panelled Rooms", new String[]{
                "Wood panelling, floor to ceiling, like a club for men with pipes.\n\nEvery panel's a door if you're frightened enough. I pressed about sixty. One pressed back."}, null),
            new Lore.Entry("basement", "Behind the Panelling", new String[]{
                "There's a gap behind it. Two hands wide.\n\nI know because there was a knothole and I put my light to it, and there was a wall, and a bit of dust, and then an eye's worth of nothing where somebody had just stopped being in the way of the wall."}, null),
            new Lore.Entry("basement", "Vault Numbers", new String[]{
                "12, 13, 14, 14, 15, 19.\n\nI went back to find where 16 to 18 had got to. I went back again.\n\nI think you have to be counted for them to turn up, and I think you have to stand still to be counted, and I'm not going to do that."}, null),
            new Lore.Entry("basement", "Bricklayer's Mark", new String[]{
                "Brickies sign the last brick. A thumbprint in the mortar.\n\nEvery pier's got one. Same thumb, all through the Vaults. Hundreds and hundreds. You'd think it was one man and he'd been down here for ever.\n\nThe mortar on this one's soft."}, null),
            new Lore.Entry("basement", "Pour Record", new String[]{
                "POUR 1: set\nPOUR 2: set\nPOUR 3: set, cracked, filled\nPOUR 4: set, short by one worker's weight\n\nWe've not found Collins. We've stopped looking under things. We're going to call this section finished."}, null),
            new Lore.Entry("basement", "Holes in Rows", new String[]{
                "The little round holes in the bare concrete are from the ties that held the boards. Every wall's got them. It's just how it's done.\n\nThey whistle a bit. If you put your thumb over one, the note changes.\n\nIf you put your thumb over two, there's a third you're not covering that goes quiet to be polite."}, null),
            new Lore.Entry("basement", "Workshop, Tool Board", new String[]{
                "Somebody's drawn round every tool in pencil so you can see where it goes.\n\nHammer. Saw. Pliers. Square. Then there's a big one, bottom right, long, with five short bits at the end. No hook. Nothing hung there.\n\nI put the hammer back on its shape and left."}, null),
            new Lore.Entry("basement", "Grindstone", new String[]{
                "It was turning when I came in. Only just. The way a wheel does when someone's taken their hand off and stepped back to let you look."}, null),
            new Lore.Entry("basement", "Closet Stock Card", new String[]{
                "BARREL 1: nails\nBARREL 2: rope\nBARREL 3: water, drinkable\nBARREL 4: do not lift lid\nBARREL 4: do not lift lid\nBARREL 4: he's fine, he likes it, do not lift lid"}, null),
            new Lore.Entry("basement", "Pull-Chain Lamps", new String[]{
                "They sway. All of them, a tiny bit, in turn, down the room and back. Like someone's walking along with a hand up.\n\nI stood under one and put my hand round the chain to hold it still. It was very gently pulled out of my fingers."}, null),
            new Lore.Entry("basement", "Forty Watts", new String[]{
                "One bulb does about eight paces. After that you're in the brown bit between, and after that you're in the next one's.\n\nIt's the brown bits you learn. I know them all now. There's one that's nine paces. It wasn't always."}, null),
            new Lore.Entry("basement", "Soft Floor", new String[]{
                "MIND THE BOARDS\n\nDark patch, three paces across, looks wet and isn't. It'll take a cat. It won't take you.\n\nYou land in the wet and it doesn't hurt. I'm only telling you because it's quiet about it. You don't get a creak. It waits till you're in the middle."}, null),
            new Lore.Entry("basement", "The Iron Door", new String[]{
                "Big iron thing at the bottom of a stair. Goes one way. You're through, it shuts, and when you turn round it's a wall, and it's an old wall, with old cobwebs on.\n\nI knocked anyway. Somebody on the other side said \"engaged\"."}, null),
            new Lore.Entry("basement", "Four Steps", new String[]{
                "Found stairs. I could've kissed them. One, two, three, four, wall.\n\nNot blocked up. Just finished. Somebody built four stairs and thought, that'll do them."}, null),
            new Lore.Entry("basement", "Stairs Up", new String[]{
                "There's a way up from here, and it isn't to where you came from.\n\nI got my head level with the top. It's got foam on the walls and there was a red light on over a door.\n\nIt went off when I breathed in. I think I'd ruined something."}, null),
            new Lore.Entry("basement", "What Stoops", new String[]{
                "I'd heard it had to bend down to get about in here. That's true. I've seen the marks along the ceiling.\n\nWhat nobody says is the marks go through the low doorways, too. All neat. Like it'd folded."}, null),
            new Lore.Entry("basement", "Passage, 60 Metres", new String[]{
                "Long straight passage, light at each end and none in the middle.\n\nYou'll see a person at the other end. You raise a hand. They raise a hand. You think, oh, a mirror.\n\nSet off, though. See if they do. Mine sat down to wait."}, null),
            new Lore.Entry("basement", "Meter Reading", new String[]{
                "Units used last visit: 004\nUnits used this visit: 004\n\nIt's in credit. It says we're owed one night."}, null),
            new Lore.Entry("basement", "Rat Man's Report", new String[]{
                "Traps set: 20\nTraps sprung: 20\nRats: 0\n\nEvery one had a bit of thread in it. Grey. Good quality. I laid it all out end to end and I've got most of a sleeve."}, null),
            new Lore.Entry("basement", "Three Knocks", new String[]{
                "If you hear it on the pipes, three and a gap, three and a gap, it's a person. They've been told to do that.\n\nIf you hear it with no gap, that's still a person. There's just something keeping them company."}, null),
            new Lore.Entry("basement", "Chalk by the Last Lamp", new String[]{
                "GOT THIS FAR. 6 LAMPS.\nGOT THIS FAR. 6 LAMPS.\nGOT THIS FAR. 7 LAMPS, SOMEONE'S PUT ONE UP. THANK YOU.\nIT'S NOT A LAMP"}, null),
            new Lore.Entry("water", "Notes on the Stairs (2)", new String[]{
                "Edie,\n\nI'm all right! Landed in water. Lost a shoe. It's all wallpaper down here and it's coming off in sheets.\n\nThere's arrows painted on the walls. I'm following them. If they get to stairs I'll leave this on the bottom step.",
                "Sam"}, "Notes on the Stairs"),
            new Lore.Entry("water", "Notes on the Stairs (4)", new String[]{
                "Edie,\n\nFound your crackers. Didn't find you. I ate them by the stairs and I had a good listen and it's just drips.\n\nThere's another set of stairs further on. I'll go between. We'll be going between at the same time, won't we. One of us stop.",
                "I'll stop. S."}, "Notes on the Stairs"),
            new Lore.Entry("water", "Notes on the Stairs (6)", new String[]{
                "Edie,\n\nDON'T SHOUT. Please. If you've got this first, don't shout.\n\nI've been hearing you since yesterday. You keep saying \"stay there, I'm coming down\" and I got up to meet you and it was coming from the deep end.",
                "It's got your voice. It hasn't got your stairs right, though. It's three too many."}, "Notes on the Stairs"),
            new Lore.Entry("water", "Notes on the Stairs (8)", new String[]{
                "Edie,\n\nHere's what we do. No shouting. Knock. Three, then a gap. It can't do the gap. I tried it, it just runs on.\n\nI can hear you now. Three and a gap. You're about ten steps up.",
                "(The rest is in a different hand, dry, very neat.)\n\nGot him. We're going up. If you can hear us calling, we aren't."}, "Notes on the Stairs"),
            new Lore.Entry("water", "The Damp Edge", new String[]{
                "It starts at the skirting. A brown line, hardly there. You think, somebody should see to that.\n\nBy the next room it's at your knee and by the next you've stopped seeing it, because there isn't any wall that's not it."}, null),
            new Lore.Entry("water", "Peeling", new String[]{
                "It comes away from the top and bows down over you.\n\nI've been pressing it back as I go. It's no use, I know. It just seems sad to leave them all leaning out like that, like they're trying to hear."}, null),
            new Lore.Entry("water", "Mould, a Map", new String[]{
                "Black dots on the plaster. If you go cross-eyed it's a coast. Bays and islands.\n\nI copied a bit down, to pass the time. Then I found the same bit two rooms on, with a small neat cross on it.\n\nI'm standing where the cross is."}, null),
            new Lore.Entry("water", "The Core", new String[]{
                "Past the mould it's only concrete, streaked, and black water an inch deep that you can't hear yourself walk in.\n\nI dropped a coin in on purpose. I heard it hit. I heard it picked up."}, null),
            new Lore.Entry("water", "Sump", new String[]{
                "All the floors tilt a hair. You wouldn't know. Put a marble down and you would.\n\nI followed a marble. It took me all day. It went through eleven rooms and dropped off a step into a deep square hole, and it was a long, long time before I stopped listening for it."}, null),
            new Lore.Entry("water", "Sump Pump Tag", new String[]{
                "DO NOT SWITCH OFF\n\nLAST SWITCHED OFF: (date gone)\nBY: (name gone)\nWHY: (it just says \"sorry\")"}, null),
            new Lore.Entry("water", "Arrow, Upside Down", new String[]{
                "They all point to the stairs. I've tested nine and nine were good.\n\nThe tenth points down at the floor. It's the same paint. It's the same hand. It's the only one they've gone over twice."}, null),
            new Lore.Entry("water", "Paint Tin", new String[]{
                "(The label off a tin.)\n\nGLOSS WHITE, EXTERIOR\nCovers 12 sq m\n\n(On the back, pencil:)\nTwo more tins. If I do one arrow a room I'll run out before I run out of rooms. Going to start doing one every other. Sorry if you're in an other."}, null),
            new Lore.Entry("water", "Straw Bed", new String[]{
                "Someone made up a bed. It's soaked right through. They've still turned the corner down.\n\nThere was a candle by it and I lit it. It showed me the wardrobe, and how the wardrobe's door has got scratches at the bottom. Low. On the outside, thank God.\n\nThen I thought about that."}, null),
            new Lore.Entry("water", "Wardrobe", new String[]{
                "Two coats, one dress, swollen shut. I had to put my foot on it.\n\nAt the back there's a second lot of hangers. Child size. All pushed along to one end to make room for someone to stand."}, null),
            new Lore.Entry("water", "Rain Indoors", new String[]{
                "Joists showing, plaster down, and it rains in there. I timed it. Ten minutes on, two off.\n\nIn the two minutes off you can hear someone on the floor above, walking to wherever the bucket is."}, null),
            new Lore.Entry("water", "Things That Float", new String[]{
                "- a door\n- a shoe, not mine\n- a chair, politely\n- the pages of a book, all the pages, in order"}, null),
            new Lore.Entry("water", "Things That Don't", new String[]{
                "- a cork"}, null),
            new Lore.Entry("water", "The Film", new String[]{
                "It's so thin it's only a shine. You can walk on it all day and stay dry.\n\nBut look at it from low down. There's a line in it, like the wake off a boat, coming along ever so slowly from the other end of the room, and there's nothing at the front of it."}, null),
            new Lore.Entry("water", "Surveyor: Load", new String[]{
                "Ceiling: sodden\nFloor: sound\nWalls: standing out of habit\n\nIf you must sneeze, sneeze into the middle of the room."}, null),
            new Lore.Entry("water", "Water Level, Pencilled", new String[]{
                "(Marks on a door frame, each with a time.)\n\n8:00\n9:00\n10:00\n11:00\n12:00\n\n(They go down. The lowest one's level with the floor, and next to it: \"it's only making room.\")"}, null),
            new Lore.Entry("water", "Boil It First", new String[]{
                "Boil it. Let it stand. Boil it again.\n\nIf there's a skin on it, that's normal. If the skin's got a crease in it like a palm, tip it back where you got it and say you're sorry to have troubled it."}, null),
            new Lore.Entry("water", "Rotten Boards, From Below", new String[]{
                "There's a dry square of ceiling, three across, with a bright edge. Every so often a person comes through it.\n\nI've put a mattress down. It's wet, but it's a thought."}, null),
            new Lore.Entry("water", "One Light Working", new String[]{
                "There's one good ceiling light left on this side. We all sort of live round it. You nod at each other.\n\nI counted us last night while everyone was asleep. Then I counted the shadows. We've got one that's just come for the light."}, null),
            new Lore.Entry("water", "Wallpaper Pattern", new String[]{
                "It's little stripes, and if you look close every stripe's a tiny row of arrows.\n\nThey always were. It's in every room I've ever been in, up above. I just never wondered what they were pointing at till I got under it."}, null),
            new Lore.Entry("water", "Dry Socks", new String[]{
                "One pair. Kept them in a tin in my shirt for eleven days. Didn't need them. I just liked knowing.\n\nI've left them on the third step up, on the dry bit. They're yours if you've got that far. Put them on and don't look back at the water. It does this thing where it looks sorry."}, null),
            new Lore.Entry("fun", "Scout Report, 1", new String[]{
                "Tall. Yellow, like old candles. Smile doesn't move when the rest does.\n\nThis one waved at me for four minutes. I waved back. It seemed to like that.\n\nStays about ten steps ahead. If I stop, it stops.",
                "(A drawing: a long thin figure in a paper hat, one arm up. An arrow to the hand: \"too many joints?\" An arrow to the hat: \"elastic goes all the way round. no gap\")\n\nDid not follow it. Wanted to. Note that down: WANTED TO."}, null),
            new Lore.Entry("fun", "Scout Report, 2", new String[]{
                "A different sort. No hat.\n\nI never saw it move. I saw it at the end of the hall, and I saw it by the arcade machine, and I saw it at the door.\n\nStared at it until my eyes ran. It was gone when I wiped them.",
                "(A drawing: an empty hall, very carefully done. In the corner, half a face.)\n\nI'd finished the hall before I noticed that."}, null),
            new Lore.Entry("fun", "Scout Report, 3", new String[]{
                "Hat torn. Runs.\n\nHeard me on the vinyl from two rooms off. Didn't hear Dev, on carpet, in socks, right next to it.\n\nIt waited round a corner. I know because I'd stopped to tie my shoe and it leaned out to see what was keeping me.",
                "(No drawing. A smear, and the rest of the page folded very small.)"}, null),
            new Lore.Entry("fun", "My Diary, Day 1", new String[]{
                "I came through a door in somebody's house, and now there is no house.\n\nIt smells of icing and warm carpet. There is music but I can't find it. I have half a bottle of water. I am going to stay calm.",
                "Slept under a table. Woke up with the cloth tucked in round me.\n\nI don't like that. I don't like that at all."}, null),
            new Lore.Entry("fun", "My Diary, Day 4", new String[]{
                "Ran out of water, so I had some of the punch. Just a cup.\n\nIt's actually nice?\n\nWalked for hours after and didn't get tired. Tomorrow I'll find the way out.",
                "They aren't so bad if you wave.\n\nOne of them saved me a chair!"}, null),
            new Lore.Entry("fun", "My Diary, day ???", new String[]{
                "BEST DAY!!! We played and played!!\n\nI was looking for something but I forgot what!!! It can't have been important!!!!\n\nTHERE'S CAKE",
                "everyone knows my name\n\neveryone knows my name\n\nits going to be somebodys birthday = )"}, null),
            new Lore.Entry("fun", "Party Planning List", new String[]{
                "[x] balloons\n[x] more balloons\n[x] cake\n[x] the other cake\n[x] music (ask it to stay on)\n[x] chairs, one each",
                "[x] chairs, one extra\n[x] lock front door\n[x] unlock front door\n[  ] guests\n[  ] guests\n[  ] guests"}, null),
            new Lore.Entry("fun", "Birthday Card", new String[]{
                "(A balloon on the front, with a face.)\n\nHAPPY BIRTHDAY!\n\nWe didn't know how old, so we put them all on.\n\nfrom all of us = )"}, null),
            new Lore.Entry("fun", "Birthday Card, Already Signed", new String[]{
                "Many happy returns!\n\nWith love from\nDev\nSam\neveryone\neveryone\neveryone",
                "(Under the last name there's a line, and nothing on it. A pen has been left in the card.)\n\n= )"}, null),
            new Lore.Entry("fun", "Kitchen Order Sheet", new String[]{
                "Sugar ............ 40 sacks\nIcing, green ..... 40 tubs\nIcing, purple .... 40 tubs\nCandles .......... all\nFilling .......... have plenty\nFlour ............ 1 bag",
                "Flour ............ (crossed out)\n\nNote from the oven: nobody has asked what's in it. Keep it that way. Big smiles!"}, null),
            new Lore.Entry("fun", "Doors, a Short List", new String[]{
                "A door that lets you out:\n- grey, plain\n- sign lit, nothing else is\n- no music. Listen for a whole minute\n- nothing for a party anywhere near it",
                "A door that doesn't:\n- it's pleased to see you\n\nThat's the whole list. I got it wrong eleven times. I've still got most of my fingers, so there's that."}, null),
            new Lore.Entry("fun", "About the Smoke", new String[]{
                "It comes in through the cracks up high and it stays up high. Waist down is clean.\n\nFirst your eyes. Then you can't turn round fast enough. Then you're walking, and it feels like your own idea.",
                "It isn't your own idea.\n\nGet low, stay low, and if there's somebody with you, hold on to their belt."}, null),
            new Lore.Entry("fun", "Safety Rules for the Play Area", new String[]{
                "1. Socks on.\n2. No food in the ball pit.\n3. One at a time on the slide.\n4. A grown-up must be able to see the bottom.",
                "5. If you can't see the bottom, that's a different pit.\n6. Do not hold hands with anybody you can't see.\n7. Have fun!"}, null),
            new Lore.Entry("fun", "Party Schedule", new String[]{
                "2:00  Guests arrive\n2:15  Games\n3:00  Cake\n3:30  Presents\n4:00  Games\n4:15  Cake",
                "4:30  Guests arrive\n4:45  Games\n5:00  Cake\n\n(It goes on down the sheet in the same handwriting, and over the back, and there's a second sheet.)"}, null),
            new Lore.Entry("fun", "Note Under a Tablecloth", new String[]{
                "if you're under here too, stay.\n\nthey lay the table every hour or so. they look at the chairs, not under. count the feet and don't come out till you've counted them going away",
                "i counted nine in and eight out\n\ni'm going to wait a bit"}, null),
            new Lore.Entry("fun", "Lost Property", new String[]{
                "Left behind. Please claim!\n\n- 1 torch, works\n- 2 left shoes\n- 1 key, house\n- 1 wedding ring (in cake)\n- 1 rucksack, name inside",
                "- 1 phone. It rings. We let it.\n\nIf nobody comes by the end of the party, it's ours = )"}, null),
            new Lore.Entry("shop_book", "The Last Book", new String[]{
                "THE LAST BOOK\n\nThere is one copy.\n\nYou're holding it, so there are none left on the shelf.",
                "Chapter One\n\nA book ends because somebody stopped. It isn't finished. It's only that the next page is the back cover.",
                "A shop ends the same way. One evening a person switches off the lights, front to back, as they've done every night for twelve years.\n\nThen in the morning nobody comes.",
                "The lights don't know that. They were only told to go off.\n\nThe shelves don't know it either. A shelf with nothing on it is still waiting for the delivery.",
                "Chapter Two\n\nThere was a boy who hated endings. He'd read up to the last page and put the book back.\n\nHe had four hundred books he'd nearly read.",
                "He told himself that as long as he never turned the page, everyone in them was still all right. Still in the kitchen. Still on the train.\n\nHe was quite right, you know.",
                "He's an old man now, or he would be, on the next page.",
                "Chapter Three\n\nThis chapter was left out. You didn't miss much. It was mostly about you.",
                "Chapter Four\n\nPeople ask what's near. They see the sign and they look over their shoulder.\n\nIt doesn't say what it's near to.",
                "You've walked past it perhaps a dozen times now, in one place or another. It's never once been in a hurry.\n\nIt's very polite. It holds the door.",
                "Chapter Five\n\nIf you've read this far, the lights are off, and you waited for them.\n\nMost people don't. Most people hear the announcement and go and look for the exit.",
                "So thank you. It's nice when somebody stays to the end.",
                "(The next page has been cut out, very neatly, close to the spine.)",
                "(So has the last one.)"}, null),
            new Lore.Entry("shop_board", "Staff Rota, Final Week", new String[]{
                "FINAL WEEK\n(every name is crossed out in red)\n\nMon  Dale, Priya, Tom\nTue  Dale, Priya\nWed  Priya, Tom\nThu  Priya\nFri  Priya\nSat  Priya\nSun  ______",
                "(Under Sunday, in biro:)\n\nwho's closing up?\n\n(and in different biro:)\n\nsomeone always does"}, null),
            new Lore.Entry("shop_board", "Note on the Noticeboard", new String[]{
                "To everyone,\n\nWhoever keeps moving the letters on the front sign, please stop. I put them back to our name every night and every morning it says the other thing.\n\nI counted. We never had that many E's.",
                "P.S. The one at the back is fine. Leave the one at the back. I don't think it comes off."}, null),
            new Lore.Entry("shop_desk_0", "Stock Clearance Memo", new String[]{
                "TO: Store manager\nRE: Clearance\n\nAll stock to be marked final sale. All fixtures to be tagged and sold. Shelving, tables, lighting, tills.",
                "Anything not sold by the last day will be collected.\n\nPlease don't be alarmed if the van is late. Please wait with the fixtures until it comes."}, null),
            new Lore.Entry("shop_desk_1", "Unsent Letter, Manager's Desk", new String[]{
                "I keep saying it's the last day and I keep having to come in.\n\nNobody's bought anything since the books went. They walk round. They read the sign. They're very quiet and very polite, and they never use the doors.",
                "Tonight I'll let the clock run right down and see. I've always gone home with a minute left on it. I don't know why. You get a feeling.\n\nIf it's nothing, I'll post this tomorrow."}, null),
            new Lore.Entry("stair", "Step Log", new String[]{
                "Day 1. 4,000 up. Knees fine.\nDay 3. 11,500. Marked every hundredth step with chalk. Going back down to check: the marks are there. Good.\nDay 9. 40,000.",
                "Day ? 212,000. Took a lift from a landing. It said 212,000 when I got in. I'll keep that as my number.\n\nIt says 8,114,902,377 now. I'm writing it out in full because the pencil needs the exercise.\n\nNo chalk marks here. No reason there would be."}, null),
            new Lore.Entry("stair", "Step Log, Another Hand", new String[]{
                "I found this log on a landing and I'm carrying it on. The last person was tidy. I'll try to be.\n\n8,114,902,377. No sign of them. Pack was sitting up against the wall as if it had been told to wait.",
                "8,114,960,000. Slept twice.\n8,115,000,000. I had a small party. Crackers.\n8,115,000,001. It's the same as the last one."}, null),
            new Lore.Entry("stair", "Flight Notes", new String[]{
                "Flight 1, straight down the middle. 22 minutes, whole battery. Never saw the bottom. Turned back at half, landed on fumes.\n\nFlight 2, straight up. 19 minutes. Same.",
                "Flight 3, down. 11 minutes. Picture went grey, then the picture was of me, from above, looking at the controller.\n\nFlight 4. 4 minutes.\n\nFlight 5. It won't leave my hand. The rotors turn. It just doesn't want to."}, null),
            new Lore.Entry("stair", "For Whoever's Behind Me", new String[]{
                "I can hear you. You're about two turns down and you stop whenever I stop, so I expect you think I'm the echo.\n\nI've left you half the water and the good socks.",
                "I'm not going to wait. I did wait, for the last one, and we were very polite to each other for a week and it was worse.\n\nGo at your own pace. Stay off the outside edge when the noise starts."}, null),
            new Lore.Entry("stair", "About the Doors", new String[]{
                "There are no doors on this staircase.\n\nI want you to read that again, because in a day or so you're going to see one, and it'll be a nice one. Mine had a brass letterbox. It was the door of the flat above the bakery.",
                "Look at the bottom of it. There ought to be light, or dark, or a draught. There ought to be a gap.\n\nPut the back of your hand near the handle, not on it. A handle should be cold."}, null),
            new Lore.Entry("stair", "Sums", new String[]{
                "One step a second, no sleep.\n\n60 a minute. 3,600 an hour. 86,400 a day. Call it 31 and a half million a year.\n\nTop is nine quintillion and something. Nine, and eighteen more figures.",
                "Divide.\n\n292 thousand million years. Check it. Same again.\n\nThe sun's got about five thousand million in it.\n\nha\n\nha ha. All right. After lunch, then."}, null),
            new Lore.Entry("stair", "Lift, Again", new String[]{
                "The lifts used to take me back. One in every four or five, the doors would open and there'd be the big grey floor and I'd walk about on something flat for an hour, for the pleasure of it.\n\nI've ridden sixty-one since the long one.",
                "Sixty-two.\n\nI don't think it's further away. I think it's stopped being one of the places there are."}, null),
            new Lore.Entry("stair", "Afterwards", new String[]{
                "I fell. I'd like to be clear about that, because everyone is so careful with me now.\n\nYou stop being frightened after the first few minutes. There's nothing going past you to be frightened of. Then you hear people walking. Hundreds of them, all wearing your shoes.",
                "There's a town now with a clock that's always at ten past four. I know where every drain is.\n\nI've never been there. People have started to say they have."}, null),
            new Lore.Entry("stair", "Kit List", new String[]{
                "Rope, 60 m. (No.)\nRope, 200 m. (No.)\nLamp. Spare lamp.\nSomething for the cold. Something for the heat. The same day.\nCrampons: yes, above the ice.",
                "Crossed out in another pen: *Companion.*\n\nWritten under it: *Sing instead.*"}, null),
            new Lore.Entry("stair", "The Step That Moved", new String[]{
                "I've been watching the one eleven above me for an hour.\n\nIt goes up a hand's width and leans, like somebody trying to see past you in a cinema. Then it goes back. It makes a sound like a millstone when it does.",
                "It never does it when I'm near. I've tried creeping.\n\nI think it's manners."}, null),
            new Lore.Entry("stair", "Weather", new String[]{
                "Snow this morning. Indoors.\n\nIt comes down the shaft quite slowly and lands on the steps and stays there, and on the step I'm sitting on there's none, in the shape of me, and on the next one down there's none either, in the same shape.",
                "I moved over. I've left it the warm side."}, null),
            new Lore.Entry("stair", "Postcard, Not Sent", new String[]{
                "Dear all,\n\nHaving a lovely climb. The view is white. The food is crackers. I am up to a number I can't say out loud, so I've been calling it Gerald.",
                "Gerald and four.\nGerald and five.\n\nDon't wait up."}, null),
            new Lore.Entry("pipes", "Pressure Log", new String[]{
                "Gauge 1: 4. Gauge 2: 4. Gauge 3: 4.\nGauge 4: 11. Told them.\n\nNext shift:\nGauge 1: 4. Gauge 2: 4. Gauge 3: 4.\nGauge 4 is on the floor over there."}, null),
            new Lore.Entry("pipes", "Work Order", new String[]{
                "JOB: find where the hot line starts.\n\nNOTES: Followed it 2 hrs. It goes left, left, left, left. There are no four lefts down here that make a square. I measured.\n\nSTATUS: line is hot. Start not found. Please assign to somebody I don't like."}, null),
            new Lore.Entry("pipes", "Rules for the Low Tunnel", new String[]{
                "1. One at a time.\n2. Hat on. You will still hit your head.\n3. Say \"coming through\" at both ends.\n4. If somebody says it back, wait for them to come out.\n5. Don't wait longer than ten minutes."}, null),
            new Lore.Entry("pipes", "Lagging", new String[]{
                "Whoever wrapped the big pipe did a lovely job. Every joint tucked, every strap the same way round.\n\nI've been walking beside it for a day and a half and I haven't found where they changed their mind, or ran out, or stopped for lunch."}, null),
            new Lore.Entry("pipes", "Three Knocks", new String[]{
                "We agreed: three knocks on the pipe means \"I'm all right.\"\n\nI did mine at six. Got three back. Good.\n\nAt seven Dell came round the corner and said sorry, he'd lost his hammer around lunchtime."}, null),
            new Lore.Entry("pipes", "Fuse Box Instructions", new String[]{
                "IF THE LIGHTS GO:\nStand still. Count to twenty. Let your eyes get used to it.\nGo along the wall, not down the middle.\nPull the handle DOWN then UP.\n\n(in pencil) if your eyes are used to it and there are teeth, forget the wall"}, null),
            new Lore.Entry("pipes", "Shopping List", new String[]{
                "batteries\nbatteries\nsomething for the burn\ngloves, the thick ones\nbatteries\na door. just a normal door that goes to a kitchen"}, null),
            new Lore.Entry("pipes", "About the Yellow Stripes", new String[]{
                "A person asked me why there are parking bays down here with no way to drive in.\n\nI said there must have been a way once.\n\nThey asked why the bicycle's wet up to the seat but the water's only to your ankles.\n\nI've stopped taking questions."}, null),
            new Lore.Entry("pipes", "Dive Plan", new String[]{
                "Down through the round hole. Follow the string left. One breath to the first pillar, one breath back.",
                "Dive 1. Pillar. Boxes behind the second shutter. Came back.\nDive 2. Got a box. Came back.\nDive 3. The string goes further than I tied it. Came back.\n\nNot doing a dive 4. Leaving the string."}, null),
            new Lore.Entry("pipes", "Steam, for Beginners", new String[]{
                "It rattles. Then it stops rattling. Then it goes.\n\nPeople think the quiet bit means it's finished. The quiet bit is it breathing in."}, null),
            new Lore.Entry("pipes", "Valve Tags", new String[]{
                "V-114 open\nV-115 open\nV-116 open. leave open\nV-117 shut. I shut it. I am writing down that I shut it\nV-117 open"}, null),
            new Lore.Entry("pipes", "To the Digging Crew", new String[]{
                "You've dug out a tunnel that's already got a tunnel in it.\n\nSomebody has propped the roof, somebody has put the lamps up, and the earth on the heap by the machine is still wet. If you're ahead of me, slow down. I've got your thermos."}, null),
            new Lore.Entry("pipes", "Flour", new String[]{
                "Found flour on the ledge. A clean line of it, like it had come out of a seam.\n\nIt's colder there, and quiet, and the brick's a different brick.\n\nI like it better than here. That's what bothers me about it."}, null),
            new Lore.Entry("pipes", "Napkin", new String[]{
                "if you walk with one hand on the pipe you can't get lost\nif you walk with one hand on the pipe you can't get lost\nif you walk with one hand on the pipe\n\now"}, null),
            new Lore.Entry("pipes", "Shift Handover", new String[]{
                "Quiet night. Two lamps out behind me, so I changed them. Two lamps out behind me, so I changed them.\n\nI've left you the ladder. I've stopped changing them. They're only ever the ones I've already walked past."}, null),
            new Lore.Entry("level1", "So You've Arrived", new String[]{
                "WELCOME TO THE HABITABLE ZONE\n\nIt's called that because you can live in it. It doesn't say how well.\n\n1. Sit down for a minute.\n2. Drink something out of a bottle. Not out of the floor.\n3. Read the rest of this.",
                "FINDING YOUR WAY\n\nThe letters on the pillars are true. A is the top. H is the bottom.\n\nThe numbers are true too, as far as they go. Don't lean on them.\n\nExit signs: no.",
                "PICK ONE THING\n\nWalk toward something that isn't like the rest. A red pillar. A table. A bit of our cloth. A car with its door open.\n\nKeep your eyes on it the whole way and you'll get there.",
                "If it isn't getting any closer, it's further off than you thought. Don't argue with it. Pick a different one.\n\nIf you put down something of your own, you can walk back to that as well. Nobody's sure why it works. It works.",
                "IF THE LIGHTS GO\n\nStand still. They come back.\n\nIf you see teeth, put your light on them.\n\nCome and find us. Someone's always got the stove on."}, null),
            new Lore.Entry("level1", "Notice: Mess Rota", new String[]{
                "Mon  Pell (beans)\nTue  Yusra (beans, but good)\nWed  Dov\nThu  NOT DOV\nFri  Hollis\nSat  whatever the crates say\n\nWhoever keeps writing \"the garage\" under Sunday, please stop."}, null),
            new Lore.Entry("level1", "The Crate Book, 1", new String[]{
                "Forty-one crates this week and I've still got nine fingers, so here is what I know.\n\nThey come when you're not looking. Not when you're away: when you're not looking. I turned round to sneeze once."}, "The Crate Book"),
            new Lore.Entry("level1", "The Crate Book, 2", new String[]{
                "WHAT THEY SAY ON THEM\n\nRATIONS mostly is.\nMEDICAL might be.\nPARTS is the best word in the world.\nKEEP: well, I did.\nNOT YET. I open these. I just open them slowly."}, "The Crate Book"),
            new Lore.Entry("level1", "The Crate Book, 3", new String[]{
                "Get right down and LOOK before you reach.\n\nGlass doesn't move. Cold ones smoke a bit. The jars are the ones you smell before you see, and by then you've smelled them.\n\nIf there's a red stick with a string in it, shut the lid as if it were asleep."}, "The Crate Book"),
            new Lore.Entry("level1", "The Crate Book, 4", new String[]{
                "There are shelves in the big room four high. Sometimes, under the bottom one, right at the back, there's one more that nobody's counted.\n\nI'm not telling you how I know, and I'm not telling you which arm."}, "The Crate Book"),
            new Lore.Entry("level1", "Patrol Log: Third Team", new String[]{
                "Out: Corin, Ife, Brandt, Quill, me.\n\nBay 12. Bay 13. Bay 14. Bay 14. Bay 15.\n\nBrandt says I wrote it down twice. I'm holding the pencil. I wrote it down once each time."}, "Patrol Log"),
            new Lore.Entry("level1", "Patrol Log: Second Team", new String[]{
                "Lights went at the ramp. Did as we're told and stood still.\n\nCounted heads in the dark by touching shoulders. Six.\n\nCounted again when they came back on. Five, which is right.\n\nNot discussing it till we're home."}, "Patrol Log"),
            new Lore.Entry("level1", "Patrol Log: First Team", new String[]{
                "Found somebody sat under one of our cloths, on D. Hadn't touched the food. Thought it was somebody's.\n\nTold them it was. Told them it was theirs.\n\nTook the long way back so they could stop crying before we got to the gate."}, "Patrol Log"),
            new Lore.Entry("level1", "Patrol Log: Night Team", new String[]{
                "Double doors, green sign, where there was a wall on Tuesday.\n\nPast them it's narrow and it's cream-coloured and there's a carpet, and after a bit you notice you've been walking on your toes.\n\nWe went as far as the chair. We didn't sit in the chair. We came back."}, "Patrol Log"),
            new Lore.Entry("level1", "Counting House: Prices", new String[]{
                "TODAY\n\n1 water ....... 3 alloy\n1 tin ......... 2 alloy\n2 batteries ... 1 water\n1 flashlight .. 4 alloy, 1 battery\n1 rucksack .... 8 alloy, 1 robot",
                "YARN, ANY COLOUR\nask. Please. Please ask.\n\nROBOTS\ngood price. No, I don't know what they do. They look at you. That's what you're paying for.\n\nCREDIT\nis a word."}, null),
            new Lore.Entry("level1", "Counting House: Lost and Found", new String[]{
                "Found: one glove. One glove. One glove. (Not a set.)\n\nFound: a set of keys to a car. We have about four thousand cars. Good luck.\n\nLost: Tuesday. Reward."}, null),
            new Lore.Entry("level1", "Ward Notes: The Green Place", new String[]{
                "Patient walked in with ivy round both wrists, very happy.\n\nHad been there \"for lunch\". Could not say which lunch.\n\nNot hungry, not thirsty. Knees stiff. Asked why we keep it so dark in here.",
                "They all describe it the same way. Sun. Birds. A nice place to sit.\n\nUnder half an hour, no harm that I can find. After that it's slow going: first they stop wanting things, then they stop wanting to leave.",
                "It fades if you get them out. It fades faster under my lamp. I don't know what's in my lamp.",
                "Went to see for myself, with a rope on.\n\nThere are bushes along one wall, shoulder high. Some of them are standing in quite natural ways.\n\nOne had its hand up, like you do for a taxi.\n\nI've asked people to stop picking the flowers."}, null),
            new Lore.Entry("level1", "Ward Notes: Puddles", new String[]{
                "DO NOT DRINK IT.\n\nI've drawn a puddle, with a line through it. I've drawn a person drinking the puddle, with a line through them as well.\n\nIf you've already drunk it, come in. Nobody will say anything. I might say something."}, null),
            new Lore.Entry("level1", "Wrong Floor, 1", new String[]{
                "I only came down to get my car.\n\nI've got the ticket. I've got the floor written on my hand. I've been walking along this row for what must be an hour and I have not once walked past the lift."}, "Wrong Floor"),
            new Lore.Entry("level1", "Wrong Floor, 2", new String[]{
                "None of the cars are anybody's. No plates. One's got a child's shoe on the back seat, one of the good ones with a buckle. I shut the door again quietly.\n\nI'm on D. My hand says D."}, "Wrong Floor"),
            new Lore.Entry("level1", "Wrong Floor, 3", new String[]{
                "Slept against a pillar. When I woke there was a crowbar next to me, on the ground, pointing at my head like the hand of a clock.\n\nIt wasn't there before. I'd have lain on it.\n\nI've decided it's a present."}, "Wrong Floor"),
            new Lore.Entry("level1", "Wrong Floor, 4", new String[]{
                "RATIONS, it said, on the side of the box. It took me ages. I bent two of my fingers and I didn't care.\n\nPeaches. Four tins of peaches, in straw, like eggs.",
                "I ate them with my hands. I said thank you out loud. Something a long way off went quiet, as if it had been listening to somebody else and stopped."}, "Wrong Floor"),
            new Lore.Entry("level1", "Wrong Floor, 5", new String[]{
                "I've been going toward the same light since I ate. It's a perfectly ordinary light.\n\nIt hasn't got any bigger.\n\nI'm going to go toward something else and see if that hurts its feelings."}, "Wrong Floor"),
            new Lore.Entry("level1", "Wrong Floor, 6", new String[]{
                "Green cloth on a pillar. No: yellow. The yellow you see on roadworks. Tied by a PERSON. With a KNOT.\n\nThere was a note. I read the note eleven times. It said how many pillars.\n\nIt was more than that. But it was the right way."}, "Wrong Floor"),
            new Lore.Entry("level1", "Wrong Floor, 7", new String[]{
                "They had a stove on.\n\nA woman in a ridiculous coat gave me a bowl of beans and didn't ask me anything. There were lights on a string, like at a wedding.\n\nAfter a while somebody asked me what floor I'd parked on. I showed them my hand. They all laughed, and then so did I.",
                "I'm on the Thursday rota."}, "Wrong Floor"),
            new Lore.Entry("level1", "The Fabled Rooms: A Label", new String[]{
                "From a card in a brass frame:\n\nThese rooms were here before the concrete, or were put here to look as if they had been.\n\nThe panelling is oak. The tiles are laid by hand. Nobody has found the hand.",
                "The windows are leaded, and lit from behind. Behind them is a wall. Behind the wall is more wall.\n\nVisitors sometimes ask what the scenes in the windows are of. We ask them what they saw, and write it down. No two so far.",
                "Please don't touch the case at the end.\n\nIt isn't locked. We'd just rather it was your decision."}, null),
            new Lore.Entry("level1", "Under a Cloth", new String[]{
                "To whoever's next,\n\nI took the water and left the tin. Then I came back for the tin. Then I came back and left you half my biscuits, because of the tin.\n\nIt's that way. You're nearly there. Everyone's always nearly there, but you actually are."}, null),
            new Lore.Entry("level1", "Under Another Cloth", new String[]{
                "count the pillars on your left\nif you get a different number to the note, the note's right\nif you get the same number as the note, go careful"}, null),
            new Lore.Entry("clock", "Round the Dial: XII", new String[]{
                "I've been given the whole round, all twelve, while Lionel's off with his foot. I'll write it down so he knows what I did.\n\nThe Twelve. Town Hall, court, bank, police. All the letters are to each other. I carried one across the road from the court to the police and waited, and carried the answer back. It said \"Noted.\"",
                "Everyone up here walks as if there's a string in their hat."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: I", new String[]{
                "The One. You can smell it from the ring road, bread and then cheese and then hats.\n\nNo letters for the stalls. They just tell me things to tell people. I've eleven messages in my head and one of them's a recipe.\n\nGave Mrs. Pocket the wrong one. She took it very well. She's going to try it with leeks."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: II", new String[]{
                "The Two. School. I'm to go at ten past, not at the hour, or you get caught in the children.\n\nI got caught in the children. They come up to my knee, and by Friday they'll be up to my belt, and next month they'll be delivering this.",
                "One asked if I'd a letter for him. I hadn't. I gave him a receipt. He's going to frame it."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: III", new String[]{
                "The Three. Hospital. They've a room there full of cogs, floor to ceiling, all going, and people sit in front of it and get better. Nobody knows why it works. I sat down for five minutes with Lionel, for his foot.\n\nHe says it's no better. But he says it's no worse at exactly the same rate."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: IIII", new String[]{
                "They paint it with four sticks here, not the other way. I asked the foreman. He said it balances. I said balances what? He pointed at the Eight, right across town.\n\nI delivered a parcel that weighed nothing at all. He signed for it with both hands."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: V", new String[]{
                "The Five. That's us. Post office, buses, fire. I delivered a letter to our own front desk. It had to go in the bag, and out of the door, and back in.\n\nThere's a pigeonhole on the end with no name on. It's always got one letter in it. I've been told not to look and I haven't looked. It's been there so long that the wood's gone paler round it."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: VI", new String[]{
                "The Six. Bring a hand for the walls, the pavement's not to be trusted. Everything leans in to listen.\n\nThere's an old party by the canal who gets no post. I stop anyway. Today they held my sleeve and said, \"Do you count them, at night?\" I said I'm asleep, at night.",
                "They let go of my sleeve. They said, \"That's right. You are.\""}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: VII", new String[]{
                "The Seven. Ducks. I ate my sandwich by the bandstand.\n\nYou'd not think a cemetery gets post. It does. The families write, and I'm to put them behind the stones, face in, and next week they're gone. The gardener says he doesn't touch them.",
                "All the clocks there are stopped but no two at the same time. It's the only place in the town where you're allowed to be any time you like."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: VIII", new String[]{
                "The Eight. Lawns. Forty-one identical drives, and a dog at every one that knows I'm coming, since I come when I come.\n\nAt number 30 nobody answered. The door was open. Every clock in the house said something different. I counted nine. None of them was right, and then, one after another, they were.",
                "I left the post on the mat and I walked. I didn't run. You're meant to walk."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: IX", new String[]{
                "The Nine. You go round to the side.\n\nA butler took it off me with a pair of tongs. I had a good look past him: big lawn, combed; big pool; a garden shed with a better lock on it than the house has.",
                "He saw me look. He said, \"Mowers.\" I said, \"How many?\" He said, \"Good afternoon,\" and it was, it was exactly noon."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: X", new String[]{
                "The Ten. You ring the bell and stand on the white line and hold it up over your head.\n\nThere's a slot. You put it in, and it comes out again with half the words cut out, and you take it back to whoever sent it.",
                "My brother-in-law's in there. I shouted \"Happy bus day, Kester!\" Somebody shouted back, \"Can't say!\" It was him, though."}, "Round the Dial"),
            new Lore.Entry("clock", "Round the Dial: XI", new String[]{
                "Last one. The Eleven. There's one letter in the bag and it's to a number that isn't built.\n\nIt's got a front. I put it through the flap. I heard it land, on boards, and then I walked round the side to have a look, and there wasn't any floor. There was grass. There wasn't any letter.",
                "Lionel says there always is one and he always posts it. He says you get used to the sound. That's the round. My feet hurt. It was a lovely day."}, "Round the Dial"),
            new Lore.Entry("clock", "Police Report: The Matter of Mr. Edieson", new String[]{
                "REPORT, 16:40, Market Avenue. Concerning Mr. A. Edieson, of the Nine, who is known to us.\n\nMr. Edieson was seen at the corner with a visitor by the collar. He'd sold the visitor a way home and it was a drawing of a door. He was going through the visitor's pockets for the rest.",
                "The visitor said, \"Let go, she's right behind me.\" Mr. Edieson said he'd heard that one.\n\nShe was right behind him.\n\nShe didn't look at the visitor. She took Mr. Edieson by one ankle and walked back up the avenue with him, all the way, past the bank, past the Town Hall. He was shouting prices.",
                "Four constables were present. We drew. I'd like to say we were slow because of the crowd.\n\nThey went out by the tear at 16:52. His hat's in the locker. Nobody's been in for it."}, null),
            new Lore.Entry("clock", "Property of A. Edieson, to Be Returned", new String[]{
                "Found in the cellar at the Nine. Owners please call at the station:",
                "31 wedding rings\n4 lamps, still attached to some pavement\nA child's kite\nThe blind man's other shoe\nA jar of minutes, sold as minutes (sand)\nDeeds to nine houses in the Eleven, each sold six times\n1 list headed WHO I OWE. It's blank. He'd ruled the lines"}, null),
            new Lore.Entry("clock", "Overheard in the Slow Hand: Edieson", new String[]{
                "\"I'm not saying it's right.\"\n\n\"Nobody said it's right.\"\n\n\"By the ankle, though.\"\n\n\"He put my mother out in the road, in the wet, over a week's rent. After nine. He stood at the window and watched her knock.\"\n\n(A bit of quiet.)",
                "\"All the same. All that way on his back.\"\n\n\"It's a good straight avenue.\"\n\n\"She held a door for a pram, did you hear? With him in the other hand.\"\n\n\"She never.\"\n\n\"That's what I heard.\""}, null),
            new Lore.Entry("clock", "House to Let, the Nine", new String[]{
                "TO LET, owing to the previous tenant having been taken up the avenue.\n\nEleven rooms. Pool. Large cellar, now empty, now aired.\n\nThere are ten long marks in the drive where somebody held on. The gardener's raked it twice. They're lower down than the gravel."}, null),
            new Lore.Entry("clock", "The Keeper's Boy, 1", new String[]{
                "I got the job! I'm to carry the grease. It's two hundred and something steps. I'm not supposed to say how many until I'm asked and he won't ask.",
                "The faces are glass and you can walk about behind them. The numbers are backwards from inside. I waved at my mum. She couldn't have seen. She waved back, though, it was ten o'clock and she'd said she would."}, "The Keeper's Boy"),
            new Lore.Entry("clock", "The Keeper's Boy, 2", new String[]{
                "Today, the big wheel. It goes click and then you've got time to think, and click.\n\nI asked why there's a hole in the middle of the shaft, behind the hands, when there's nothing in it. It's square and very clean and there's red in the corners.",
                "He said, \"For the draught.\" There isn't any draught. I put my hand in front of it."}, "The Keeper's Boy"),
            new Lore.Entry("clock", "The Keeper's Boy, 3", new String[]{
                "There's a cupboard behind the Twelve with no key. When I grease the hinge (you have to grease a hinge, even if it never opens) the grease is gone the next week.\n\nSo it opens. I said that to him. He sat down on the bucket.\n\n\"You're a noticing boy,\" he said. \"I was a noticing boy. Try to have a hobby.\""}, "The Keeper's Boy"),
            new Lore.Entry("clock", "The Keeper's Boy, 4", new String[]{
                "Boots on the back stair in the night. I stay over on Fridays. Four of them, going very soft, and something long wrapped up in a cloth, and somebody whispering \"Mind the paint.\"\n\nI lay there. I thought they were bringing something. But they were heavier going down.",
                "In the morning I said it to him. He said, \"That was seven, then.\" He looked very tired. He said, \"Seven's not bad.\""}, "The Keeper's Boy"),
            new Lore.Entry("clock", "The Keeper's Boy, 5", new String[]{
                "Fell asleep on the bell floor. When I woke up I was standing. The old man was next to me, standing, with his nose about an inch off the inside of the glass and his eyes open. The bell was still moving but there wasn't any sound left in it.\n\nI thought: that's a lot of swinging for twelve.",
                "Then it was morning and I was in my bed. I've got bell grease all up one arm. I haven't washed it. I want to look at it for a bit."}, "The Keeper's Boy"),
            new Lore.Entry("clock", "The Keeper's Boy, 6", new String[]{
                "He's retired. I'm Keeper. He gave me the can and the cap, and at the door he said, \"What do you listen for?\"\n\nI said, \"What's been left out.\"\n\nHe shook my hand. I've put an advert in for a boy. I've asked for one who doesn't notice things. I know what I'll get."}, "The Keeper's Boy"),
            new Lore.Entry("clock", "Kester's Letters, 1", new String[]{
                "Dear Hazel,\n\nThey read these so I can't say what I do. I can say it's indoors. I can say it's down. I can say that it's a hut on top and you wouldn't look at it twice.\n\nThey cut out what they don't like, so if there's a hole in this, wave to me through it.",
                "K."}, "Kester's Letters"),
            new Lore.Entry("clock", "Kester's Letters, 2", new String[]{
                "Dear Hazel,\n\nYou asked is it boring. It's a room with a machine in it that nobody runs. I dust it. It's got a fuel hatch and I dust that. It's got three big switches on three different walls, and somebody a long time ago has painted 1 and 2 and 3, and I dust the paint.\n\nI'm surprised they left that in.",
                "K."}, "Kester's Letters"),
            new Lore.Entry("clock", "Kester's Letters, 3", new String[]{
                "Dear Hazel,\n\nThey left that in because the lad who does the cutting-out has been moved, on account of asking what it's for.",
                "The Sergeant says it was here before the town was. He says it only goes the one way. He says if you started it they'd hear it in the Four, and you'd have about as long as it takes to boil an egg badly before the whole barracks was on the stairs.\n\nI don't know why he told me. I think he thinks about it too.",
                "K."}, "Kester's Letters"),
            new Lore.Entry("clock", "Kester's Letters, 4", new String[]{
                "Dear Hazel,\n\nThere's a visitor's coat on a hook down here. Nobody's moved it. It's got a train ticket in the pocket, from a place, to a place. I looked at it on my break.\n\nI never knew there was a *from*. I got off the bus and I'd always only got off the bus.",
                "Do you ever wonder what's at the other end of it?\n\nK."}, "Kester's Letters"),
            new Lore.Entry("clock", "Kester's Letters, 5", new String[]{
                "Dear Hazel,\n\nNo, I shan't. I've thought about it. I had my hand on the big lever and it was cold and it fitted.\n\nBut it only goes the one way, and you're here, and it's Mum's bus day on Friday.",
                "I've dusted it and I've left the coat where it was. I turned the ticket round, so it's facing the door, in case whoever it was wants it in a hurry.\n\nPut the kettle on. Kester"}, "Kester's Letters"),
            new Lore.Entry("clock", "The Late Shift, 1", new String[]{
                "I don't sleep like the rest do. I never have. The doctor says it's a bent pivot. So I took the night desk at the hotel, and I thought I'd keep a book.\n\nFirst night. Nobody came. At midnight I must have been standing up to stretch, because that's how I found myself. One guest complaint, Room 6: \"Why did you ALL stop?\"",
                "Room 6 is a visitor. I've written: Noted."}, "The Late Shift"),
            new Lore.Entry("clock", "The Late Shift, 2", new String[]{
                "Nine ordinary nights. I've been marking them, a tick for each one that adds up.\n\nI do it with candles. I light one at eleven and it's down to the ring by six. A candle can't be polite about it.\n\nNinth night, same as the others. I'm nearly disappointed."}, "The Late Shift"));
    }

    private static List<Lore.Entry> part3() {
        return List.of(
            new Lore.Entry("clock", "The Late Shift, 3", new String[]{
                "This morning the candle was a good half inch under the ring.\n\nSo either it's a bad candle, or it burned for a bit that I wasn't at.",
                "Room 2 was a visitor. I asked how they'd slept. They said, \"I had the door shut and I had it locked and I sat against it.\" They'd put the wardrobe there as well. I said was there a noise? They said, \"It tried yours first.\""}, "The Late Shift"),
            new Lore.Entry("clock", "The Late Shift, 4", new String[]{
                "I've got thirty candles down in the book now. Two were short.\n\nI asked in the other hotels, as a joke, who else gets short candles. They laughed. One of them came after me into the street and asked how short."}, "The Late Shift"),
            new Lore.Entry("clock", "The Late Shift, 5", new String[]{
                "I left myself a letter. It said: IF YOU CAN READ THIS, WRITE BACK. I put it on the desk with a pencil.",
                "In the morning it was as I'd left it. But somebody had come up to the outside of the glass and breathed, or not breathed, I don't know what you'd call it, there was a round clean patch as if a plate had been pressed there. It was a good foot above my head.\n\nIt hadn't come in. I'd been facing the tower. I always am. I wonder if that's manners or luck."}, "The Late Shift"),
            new Lore.Entry("clock", "The Late Shift, 6", new String[]{
                "Seven good candles in a row. Then an eighth. Then a short one.\n\nI worked back. Before the seven good ones, a visitor had been in with red paint on their gloves, up to the elbow, and they'd asked for a bath and slept like a child. They tipped me a minute.",
                "I didn't ask. I wrote it in the book. If you're reading the book: I think somebody can do something about it. I think it's you lot. I don't think it's ever for long."}, "The Late Shift"),
            new Lore.Entry("clock", "Fern's Book: Day 1", new String[]{
                "Fern Quarterman. 04:10. Two pounds and one ounce, and a good loud tick.\n\nFirst word: \"Quarter\".\nSecond word: \"past\".\n\nHer father cried. He says it was the light."}, "Fern's Book"),
            new Lore.Entry("clock", "Fern's Book: Day 6", new String[]{
                "Up to the table. Lost her first hat. Doesn't like peas.\n\nShe asked why the bath water goes round when it goes out. I said it's going home. She waited by the plug for it to come back."}, "Fern's Book"),
            new Lore.Entry("clock", "Fern's Book: Day 13", new String[]{
                "She's stopped asking why. They do, at about that age. One day it's why, why, why, and the next day it's ten past.\n\nI was cross with it when she did it. I'd give a good deal for one more."}, "Fern's Book"),
            new Lore.Entry("clock", "Fern's Book: Day 20", new String[]{
                "Moved into the flat on the Four, with a job and a kettle. She came for her tea and she was on time.\n\nAt the door she stopped with one arm in her coat and she said, \"Mum. Why do we all face that way?\"\n\nI held on to her so hard that I bent a hand."}, "Fern's Book"),
            new Lore.Entry("clock", "Slow Hand: Rules of the House", new String[]{
                "THE SLOW HAND\n1. This clock is five minutes fast. That's on purpose.\n2. Don't fix it. (A visitor fixed it. We had people here till five past.)\n3. No singing the one about the Keeper's wife.\n4. No arguments about whether it was yesterday.\n5. Time, gentlemen, means it."}, null),
            new Lore.Entry("clock", "Programme: The Theatre, Tonight", new String[]{
                "TONIGHT, as every night, at EIGHT.\n\nTHE MAN WHO WAS NEARLY LATE\nA play in three acts.\n\nAct 1. He can't find his hat.\nAct 2. He finds his hat.\nAct 3. (We've been asked not to print Act 3. You've all seen it. Please don't gasp.)"}, null),
            new Lore.Entry("clock", "Review: The Man Who Was Nearly Late", new String[]{
                "I've now seen it four hundred times.\n\nMr. Garrick is still very fine as the Hat Seller. The tension in the second act, as the minute hand went to fifty-nine, was such that a lady in the circle had to be fanned.",
                "But last night, I'll swear, he looked for the hat somewhere else first. Just for a moment. Under the chair. I've not slept."}, null),
            new Lore.Entry("clock", "Card from the Diner", new String[]{
                "SOUP (from 12)\nPIE (until it's gone, which is 13 minutes)\nEGGS, 3 minutes\nEGGS, 4 minutes (by arrangement, please give a day's notice)\nOIL, light or dark\nTEA\nTEA, for visitors (hot, don't ask us, they like it)"}, null),
            new Lore.Entry("clock", "Minutes: The Society for Walking Round the Other Way", new String[]{
                "Present: three. It was dark.\n\nWe set off from the Three at ten and went against the hands as far as the One. It felt much as usual, but a lamp blinked.",
                "Mr. Ambler says that he feels younger. Miss Tarry says that she feels sick. The treasurer says that he met himself coming the other way, and they both raised their hats.\n\nNext meeting: earlier."}, null),
            new Lore.Entry("clock", "Notice: Lost Dog", new String[]{
                "LOST, in the Eight. A dog. Answers to HALF PAST.\n\nSmall, brown, barks on the quarters. He was seen going into the pipe by the ring road, following a noise.\n\nREWARD: he can have his chair back. We shouldn't have moved his chair."}, null),
            new Lore.Entry("clock", "Found Dog", new String[]{
                "Re: Half Past.\n\nHe came back up out of a manhole at the Six, eleven days on, not a mark on him, very clean, brushed. Somebody'd given him a collar. It's brass. It's got no name on it but it's very well made.\n\nHe doesn't bark on the quarters any more. He looks at the floor and wags."}, null),
            new Lore.Entry("clock", "A Note Left Under the Great Wheel", new String[]{
                "To anyone down here.\n\nCount it. Don't look at the wheel, look at your feet and count it. It's the same every time. I've gone over it forty times and it's the same every time.",
                "If you ever come and it's fast, sit down. Sit with your back to the wall in one of the arches and don't try. Don't be proud. It's fast for a bit and then it remembers itself."}, null),
            new Lore.Entry("clock", "The Bottom", new String[]{
                "I got to the bottom.\n\nThere's a drum down there as big as a church, and there's a spring in it, coiled up, black, each turn of it as thick as a door. There isn't a key. I walked all round it for half a day, looking for where a key would go.",
                "It's letting go. It does it very slowly. I put a chalk mark on it and I sat and I ate my lunch, and by the end of lunch the mark had moved by about a crumb.\n\nI worked out how much there is left. I'm not going to write it down. They've got a bakery up there."}, null),
            new Lore.Entry("clock", "Pencilled on a Pipe, Fifth Level", new String[]{
                "I've been drawing arrows for three hours. I have just found an arrow. It isn't one of mine. It's got the same chalk, and it's pointing at where I've come from.\n\nUnder it, it says GO ON THEN."}, null),
            new Lore.Entry("clock", "Crew Joke, Second Level", new String[]{
                "Q. How many of us does it take to change a lamp?\nA. Four. One to hold it, one to turn it, and two to say you're not to go past the red door.\n\nQ. What's past the red door?\nA. That's the joke."}, null),
            new Lore.Entry("clock", "Crew Notice: The Third Stair", new String[]{
                "From today NOBODY goes past the third stair.\n\nI know it's only pipes. I know there's nobody down there. That's my point. Nobody's down there and last week somebody'd oiled it."}, null),
            new Lore.Entry("clock", "Butler's Book", new String[]{
                "07:00 Curtains.\n07:30 The Master's paper, ironed.\n08:00 The Master.\n11:00 A visitor on the lawn. One observed it from the window until it felt observed.\n14:00 A visitor at the shed. One asked if one could help it. One could not.",
                "20:00 The party. One has never discovered whose it is. One announces them all by name, and they all look pleased."}, null),
            new Lore.Entry("clock", "Invitation", new String[]{
                "You are invited, at EIGHT, to\nTHE PARTY\nat the big house with all the lights.\n\nDress: yes.\n\n(On the back:) I've been to this every night for as long as I've lived here and I still haven't met the host. If you find out, I'm the one by the fern."}, null),
            new Lore.Entry("clock", "Pool Notice, the Eight", new String[]{
                "To the visitor who's been in our pool:\n\nWe don't mind. We didn't know what it was for. We'd been keeping it tidy.\n\nWe watched from upstairs. Would you do the one again where you hold your knees? The children have asked."}, null),
            new Lore.Entry("clock", "A Child's List of What Visitors Have", new String[]{
                "hair\nteeth, a lot, they show you them to be NICE\nno lid\nthey leak when they're sad\nfive on each\nthey don't know what time it is!!!\nthey are warm like a kettle\none of them gave me a stone from the outside. it isn't any time at all"}, null),
            new Lore.Entry("clock", "Doctor's Card", new String[]{
                "NAME: Mr. Ambler\nCOMPLAINT: hears a tick\nEXAMINED: yes, so do I\nNAME: Mr. Ambler, again\nCOMPLAINT: hears a gap in the tick\nEXAMINED: moved him to a bed that faces the other way. He'd turned it back by morning. It took two porters to move that bed"}, null),
            new Lore.Entry("clock", "Obituary: Mr. Osbert Mudge", new String[]{
                "MUDGE, Osbert, of the Seven. Stopped at 15:20 on his own bench, with bread in his hand.\n\nHe fed the ducks for forty-one weeks and never named one of them, as he said it wasn't his place.\n\nAt the funeral there were thirty-one people and nineteen ducks. They walked behind. They were on time."}, null),
            new Lore.Entry("clock", "From a Newcomer to the Last One", new String[]{
                "Dear whoever had this house,\n\nI've got your kettle and your view. They told me your name when I started the clock, and I said it, as you're supposed to.\n\nYou'd left a list by the bed. \"Bread. Lamp oil. Tell Una.\" I did the first two.",
                "I found Una. I told her you'd meant to tell her. She sat down on the step for a bit, and then she said, \"Well. He took his time.\""}, null),
            new Lore.Entry("clock", "Works Notice: The Big Hand", new String[]{
                "Would whoever is doing it please stop leaving shoes on the avenue for the big hand to go over.\n\nIt is only light and it doesn't press them. It's just embarrassing for the buses."}, null),
            new Lore.Entry("clock", "Bus Depot: Lost Property", new String[]{
                "2 umbrellas\n1 trombone\nA birdcage, door open\nA seat. One of our seats. Somebody handed in one of our own seats\nA photograph of the depot, with everybody in it waving at whoever's taking it. That's all of us. We've counted. There's nobody left over to have held the camera"}, null),
            new Lore.Entry("clock", "Constable Plumb, 1", new String[]{
                "My notebook. Private. Sergeant says write down everything and I asked did he mean everything and he said, \"Within reason.\"\n\n08:00 Man running. Asked him why. Late. Let him go.\n08:01 Same man, running back. Hat.\n08:02 Same man. We nodded."}, "Constable Plumb"),
            new Lore.Entry("clock", "Constable Plumb, 2", new String[]{
                "Saw Mrs. Halfpenny at the fish stall at 11:15 and said good morning.\n\nWalked straight up to the plaza, didn't stop. 11:16, Mrs. Halfpenny on the bench by the fountain, with no fish.",
                "Said good morning. She said, \"We've not met.\" I've known her since I was four days old. I went back to the stall. She was there. She had the fish."}, "Constable Plumb"),
            new Lore.Entry("clock", "Constable Plumb, 3", new String[]{
                "I asked the Sergeant what you do about somebody who's in two places.\n\nHe said, \"Which one's got the shopping?\" I said the one at the stall. He said, \"Then that's her.\"",
                "I said what's the other one, then? He shut the office door. He said, \"Plumb, it'll be on a bench. It's always on a bench. Tip your hat to it, and don't tell it the time.\""}, "Constable Plumb"),
            new Lore.Entry("clock", "Constable Plumb, 4", new String[]{
                "14:40, plaza. There was somebody on the bench. It was in uniform, my height, my number on its collar.\n\nIt looked pleased to see me.",
                "I tipped my hat. It tipped its hat. It said, \"Excuse me, Constable, have you got the ti—\" and I said, \"Lovely weather,\" and I kept on walking. I walked right round the second ring. I'm not proud of the speed."}, "Constable Plumb"),
            new Lore.Entry("clock", "Constable Plumb, 5", new String[]{
                "I've asked to be moved to nights. They're surprised. Nobody asks for nights.\n\nI'd sooner know where I am when I'm somewhere.\n\n(A line in the same handwriting, a little neater:) So would I."}, "Constable Plumb"),
            new Lore.Entry("clock", "Home by Friday: Monday", new String[]{
                "Dear Sam,\n\nYou won't believe where I am so I won't say. I'm fine. They've a hotel and I'm paying for it by telling the manager about rain.\n\nI'll be home by Friday. All I've got to do is go back the way I came."}, "Home by Friday"),
            new Lore.Entry("clock", "Home by Friday: Wednesday", new String[]{
                "Dear Sam,\n\nI mended somebody's fence and now I'm in the choir. I don't know either.\n\nI walked up to the wall today to check it's still there, the way back. It is. It hums a bit. I said, \"Friday.\" A lady waiting for the bus said, \"Very good day for it.\""}, "Home by Friday"),
            new Lore.Entry("clock", "Home by Friday: Friday", new String[]{
                "Dear Sam,\n\nChoir's on Monday. It'd be rude.\n\nThey've put my name on the board at the baker's, for my usual. I've never been on a board. I lived on our road for eleven years, Sam, and that man never once got my name right."}, "Home by Friday"),
            new Lore.Entry("clock", "Home by Friday: Some Friday", new String[]{
                "Dear Sam,\n\nI had a dream about our kitchen and I couldn't see the clock in it. I looked everywhere. You were laughing at me.\n\nI've got a hat now. It suits me. I said good morning to forty people today before I'd thought about it, and I knew it was ten to nine, and I hadn't looked."}, "Home by Friday"),
            new Lore.Entry("clock", "Home by Friday: The Last One", new String[]{
                "Sam,\n\nThere was a night that went on too long. I won't tell you about it. I was under a table with a chair leg in my hand, and I thought, clear as anything, *what time is it at home?* I didn't know. I'd stopped knowing.",
                "I'm at the wall. I've my own coat on. There's a baker here and he's giving me a loaf and he says it's one minute to.\n\nPut the light on."}, "Home by Friday"),
            new Lore.Entry("clock", "School Report", new String[]{
                "PUPIL: Pim Tockley. AGE: 16 days.\n\nHOURS: Excellent.\nMINUTES: Excellent.\nSECONDS: We don't do seconds. Pim has been asked not to ask.\nDRAWING: Vivid. We've put them in the drawer.\nCONDUCT: Looks out of the window at the tower as though it owed him something."}, null),
            new Lore.Entry("clock", "Homework: What I Did at the Weekend", new String[]{
                "We went to the country. We went out of the gate and Dad said mind the step but there was no step.\n\nThere was a cow. It didn't know what time it was. I told it.\n\nThen I couldn't hear the bell and I felt all loose. Mum held my hand and Dad held my hand. Then we came home and I could hear it, and I was tight again."}, null),
            new Lore.Entry("clock", "Farm Note: The Horse", new String[]{
                "The horse won't go past the third hedge. She's stood there and she looks at the grass on the other side of it.\n\nIt's the same grass. That's what she doesn't like, I think. It's the same grass, the same dock leaf, and the same stone, and there's a horse a long way off, by a hedge, looking."}, null),
            new Lore.Entry("clock", "The Barn at Second Field", new String[]{
                "If you're caught outside when the gate's shut you can have the loft. Everybody does. There's a blanket and there's a lamp.\n\nIf you hear the bell from there, count it. If you don't like what you get, don't fret, it's never come out to the farms. It gets as far as the wall and it goes along it, and along it, with one hand on the stones."}, null),
            new Lore.Entry("clock", "Gate Log, IX", new String[]{
                "06:00 Opened. Fog.\n06:05 Milk in.\n09:20 A visitor out, whistling.\n11:00 A visitor out, not whistling.\n16:00 First visitor in, with flowers.\n21:00 Shut.\n21:04 Knocking. It isn't in my orders to open.\n21:30 Knocking.",
                "06:00 Opened. There was a hat and a bunch of flowers put down very tidily, side by side. And a visitor asleep on them. Gave tea."}, null),
            new Lore.Entry("clock", "Court Notes", new String[]{
                "CASE: The Town against a Visitor.\nCHARGE: Taking eleven clocks from eleven houses.\nPLEA: \"They were just on the wall.\"\nMR. JUSTICE CROWNOVER asked the Visitor to imagine that somebody had come to its house and taken everything it knew.",
                "The Visitor put all eleven back. It hung one the wrong way up. They've left it. They say that it's got character."}, null),
            new Lore.Entry("clock", "Letter to the Town Hall", new String[]{
                "Sirs,\n\nI wish to complain that my house has been looked at.\n\nI don't mean by a person. I was in the bath. I had the feeling you get if someone reads over your shoulder. I turned round and it was the tower.",
                "It was twenty-five past, so the hands were pointing straight at me. I can see there's nothing to be done but I wanted it written down.\n\nE. Featherby (Miss)"}, null),
            new Lore.Entry("clock", "Reply from the Town Hall", new String[]{
                "Dear Miss Featherby,\n\nYour letter was received at 09:12.\n\nYou'll be glad to hear that the matter has been looked into, and by the same party.\n\nWe suggest a blind."}, null),
            new Lore.Entry("clock", "The Unfinished: Site Rules", new String[]{
                "1. Hats.\n2. Go in by the front. There's only the front.\n3. Do not lean on the front.\n4. If you're asked who it's for, say \"a family\".\n5. Do not wave back."}, null),
            new Lore.Entry("clock", "The Curtains on Plot 40", new String[]{
                "Dear foreman,\n\nThere's curtains gone up in 40. It's a front. There's a prop and a sandbag behind it and that's all.\n\nI went round and looked. The curtains are hung on nothing, on the inside, that's to say on the outside, at the back. They're nice. They're a little yellow check.",
                "They were drawn when I got there. They weren't drawn when I went round."}, null),
            new Lore.Entry("clock", "The Lamps in the Eleven, Again", new String[]{
                "Cable: good. Pole: good. Glass: good.\n\nI dug down to see what's the matter. Two feet down there's gravel, and then there's a plate, and then there's a gap. I got my light to it. There wasn't anything underneath. I don't mean a hole. All over the rest of town there's something going round under there. Here there isn't.",
                "It's as if they'd laid the table and never sent the dinner."}, null),
            new Lore.Entry("clock", "Hospital: The Cog Room", new String[]{
                "VISITORS TO THE COG ROOM please:\nsit on the chairs, not the cogs\ndon't try to work out which one's driving\nstay as long as you like\n\nIf you've begun to nod in time you may be better. Ask a nurse. If the nurse is nodding too, ask another nurse."}, null),
            new Lore.Entry("clock", "A Porter's Tip", new String[]{
                "If you're ever on nights in the Three, and the lifts stop, and it's quiet like cotton wool, and you're the sort who's still able to notice: get in the linen room. It's got a door and it's got no window.",
                "I'm not the sort. I only know because there's a visitor who works in the kitchen, and I found her there with a hundred sheets on, holding the handle."}, null),
            new Lore.Entry("clock", "Fire Station Bell Test", new String[]{
                "12:00 Test. Good.\n12:00 Test. Good.\n12:00 Test. Good.\n\nRemark: the drill book asks for a test at midnight as well, once a year. It's always the new boy who does it. We've found that he never remembers if he did."}, null),
            new Lore.Entry("clock", "The Cat at the Library", new String[]{
                "There's a cat. It came in on a visitor's shoulder and it stayed.\n\nIt sleeps through every bell. It's the only thing in town that's ever been late, and it doesn't know. People come in just to look at it. Mr. Prompt sat with it for an hour and then he undid his top button."}, null),
            new Lore.Entry("clock", "Cat, Continued", new String[]{
                "We've noticed something about the cat.\n\nEvery so often in the morning it's on top of the highest shelf, puffed up like a brush, and all the books are off the one below. It's facing the big window. It won't come down for fish.",
                "It's the only one in the building with the sense to have been frightened, and it can't tell us of what."}, null),
            new Lore.Entry("clock", "A Prayer, Sort Of", new String[]{
                "Let me be on time. Let me be home by nine. Let the soup be hot and the bed be made.\n\nLet there be twelve. Let there only be twelve.\n\nLet whoever isn't home yet find a door, and let whoever's behind it open, just the once, even though they won't."}, null),
            new Lore.Entry("clock", "Advert: Candles", new String[]{
                "CANDLES. Plain, straight, marked at every hour, by E. Oilcan of the Six.\n\nI don't ask what they're for. I sell a great many. Buy two. If they don't match in the morning, come and have a cup of tea with me."}, null),
            new Lore.Entry("clock", "Advert: Piano Lessons", new String[]{
                "PIANO, taught at home in the Two. Beginners welcome.\n\nWe learn all the notes from one to twelve. Yes, I know that there are supposed to be more. There's a black one at the end I've had taken out."}, null),
            new Lore.Entry("clock", "Advert: Lonely", new String[]{
                "GENTLEMAN, of the Five, regular habits, own teeth (gears), would like to meet a lady for walks round the second ring.\n\nMust be prompt. Need not be too prompt. I've been on time all my life and I should like, once, to be waited for."}, null),
            new Lore.Entry("clock", "Answer to the Above", new String[]{
                "Dear Gentleman of the Five,\n\nI'll be at the bandstand at three. I'm going to come at four minutes past.\n\nI've never done it before. I've been practising in the hall. I hope you'll be cross."}, null),
            new Lore.Entry("clock", "The Bandstand, Four Minutes Past", new String[]{
                "(Scratched inside the rail with a pin)\n\nSHE CAME AT FIVE PAST\n\n(and under that, a different pin)\n\nI GOT NERVOUS"}, null),
            new Lore.Entry("clock", "Soldier's Note: The Bell", new String[]{
                "You ring it once and they stop. That's most of them.\n\nYou ring it twice and they put their hands up, or they've put their hands up already.",
                "It's the ones that look at the bell instead of at you. Those are the ones who've come for something. They've got a map. They've always got a map. It's never right, and I've never known what to say to them, because it's never as wrong as it ought to be."}, null),
            new Lore.Entry("clock", "Canteen Board, the Ten", new String[]{
                "MON stew\nTUE stew\nWED visitors' bread (confiscated)\nTHU stew\nFRI fish (clockwork)\nSAT stew\nSUN whatever's in the locker that won't keep"}, null),
            new Lore.Entry("clock", "Statement of a Private", new String[]{
                "We were told to take a clock down to the room with the window, so it would have something to look at.\n\nI hung it up. I turned round. It had come right up to the glass, quite quietly, that thing on its shoulders all smooth and shining, and I could see the clock in it. It bent down. It was so careful.",
                "Then it started to shake. We've taken the clock away. We don't talk about it, but Vane goes down on his break and sits with it, facing the other way."}, null),
            new Lore.Entry("clock", "Private Vane's Excuse", new String[]{
                "SIR,\n\nI was in the window room as it is quiet and I can write my letters.\n\nI don't look at it, sir. I know the drill. You face the tower. I can feel where it is through any wall, we all can.",
                "It sat down, sir. It sat with its back against the glass, same as me. We were back to back. I read it my letter from home. I'd like not to be moved."}, null),
            new Lore.Entry("clock", "Survey: The Hands", new String[]{
                "Went up in the hills beyond the VI with a glass to look at the hands.",
                "The short one's light is yellower. It takes a whole hour to go from one avenue to the next, and there's a crowd goes with it, all day, all the shops opening as it comes. You could live your whole life walking with it, twelve streets a day, and it would always be the busy part.\n\nI met a man who does. He sells pies."}, null),
            new Lore.Entry("clock", "A Wager", new String[]{
                "I, Cosmo Dialby, bet Rollo Strike one hat that I can stay awake until morning and remember it.\n\n(Below:) I did it. I was awake the whole time. I remember it perfectly. Midnight, and then morning. Hat please. C.D.\n\n(Below:) Then why've you written on your arm? R.S."}, null),
            new Lore.Entry("clock", "On Cosmo Dialby's Arm (Copied Down by R.S.)", new String[]{
                "NOT THE WIND\nIT'S ASKING\nDON'T TELL IT\nIT DOESN'T KNOW WHAT IT"}, null),
            new Lore.Entry("clock", "Tailor's Note", new String[]{
                "A visitor's asked for trousers. I measured. I measured again. They've got joints *halfway*.\n\nI've made them as if for a table and hoped for the best. He was very decent about it. He cried a bit at the pockets."}, null),
            new Lore.Entry("clock", "Notice at the Bank", new String[]{
                "We regret that we can't accept:\nbuttons\nvisitors' money\nIOUs from Mr. Edieson\ntime already spent\n\nAccounts will be brought up to date on the stroke. If you've found that you've more in there than you put in, please say. It's happened on a few nights and we can't make the books close."}, null),
            new Lore.Entry("clock", "Mayor's Speech, Draft", new String[]{
                "Friends! What a year. What twelve months. What a number twelve is.\n\n(cross out)\n\nFriends! Another year has gone by, and all of it was accounted for.\n\n(cross out)",
                "Friends! We are all here. (Check this on the day.)"}, null),
            new Lore.Entry("clock", "Statement: The Visitor Who Rang", new String[]{
                "A visitor climbed our tower in the daytime with nobody's leave and went right round the balcony and waved at everybody. We all waved.\n\nThen he leaned out and he put his hand on the big hand and *hung on*.",
                "It took him from ten past to twenty-five past. He let go over the school roof. The children gave him marks. Eight, eight, nine. The police gave him two hours."}, null),
            new Lore.Entry("clock", "The Man with the Pram", new String[]{
                "Every day at three he goes round the pond with a pram. I looked in it once to be nice. There's a clock in it, a kitchen one, wrapped up in a shawl.\n\nHe said, \"She only sleeps if I keep moving.\"",
                "I've got no business writing this down. I only want somebody to know that I said she was beautiful, and she was, she had a painted rose on."}, null),
            new Lore.Entry("clock", "Hourly Special", new String[]{
                "AT THE CORNER SHOP, the Eight\n\n1 o'clock: string\n2 o'clock: more string\n3 o'clock: tins\n4 o'clock: we don't know what these are, a visitor left them\n5 o'clock: shut\nEvery hour: a kind word"}, null),
            new Lore.Entry("clock", "White Woman: What We Do Now", new String[]{
                "Agreed at a meeting of the One and the Two:\n\nShe only comes after somebody. So if one of them comes through that gate at a run, open your door. Never mind who it is. Never mind if it's after nine.\n\nIt was put to the vote. Mr. Edieson, by letter, was against. It was carried.",
                "(In pencil:) that was the week before"}, null),
            new Lore.Entry("clock", "White Woman: A Child Saw", new String[]{
                "She went by our window and I was meant to be under the bed but I wasn't.\n\nShe walks like a bird. She had all her hair in front. She stopped and she looked at our clock through the glass. I think she liked it. She put her head on one side when it ticked.",
                "Then somebody shouted and she remembered what she was doing."}, null),
            new Lore.Entry("clock", "White Woman: The Avenue, After", new String[]{
                "STREET CLEANING, Market Avenue, 17:00.\n\nFeathers, black, long: 6\nStraw\nOne roll, thrown\nScratches in the kerb by the bank, in threes, as long as my arm\nOne line, straight, from the corner to the wall, where something was pulled",
                "We've scrubbed. It comes up when it rains, the line. The buses go round it. I don't think they know that they do."}, null),
            new Lore.Entry("clock", "Visitors' Book, the Hotel", new String[]{
                "\"Lovely. Very punctual.\"\n\"Bed good. Lamp good. What WAS that?\"\n\"Stayed one night. Stayed another. What year is it?\"\n\"The breakfast came at eight, to the second, while I was hiding in the wardrobe. It was brought to the wardrobe. Five stars.\""}, null),
            new Lore.Entry("clock", "Pharmacy Label", new String[]{
                "ONE DROP, on waking.\nIf you wake in the wrong room: two drops.\nIf you wake standing up: it isn't a matter for drops."}, null),
            new Lore.Entry("clock", "Letter to an Old Friend", new String[]{
                "Dear Agnes,\n\nYou asked if I ever think about before. Before what, I nearly put, and then I sat here and I couldn't get any further.\n\nI remember being on the bus. I remember it was warm. I remember thinking, quite clearly, \"I must remember this,\" and I do, I remember thinking it.",
                "I just don't know which thing I meant."}, null),
            new Lore.Entry("clock", "The Wrong House", new String[]{
                "I'm next door to it. It isn't always the same house. This week it was number 18.\n\nYou go past and the ticking's wrong. All of them, all through the house, in a sort of scramble. The door's open. The family are standing in the garden in their slippers, not saying anything.",
                "It goes off after a bit. They go in and shut the door. She told me later that there'd been one more chair at the table, pulled out."}, null),
            new Lore.Entry("clock", "Library Notice: Drawer 13", new String[]{
                "There are twelve drawers in the card index.\n\nIf you find that you've got a thirteenth open, please shut it, and don't read the cards. They're only names. Yes, I know. Mine as well."}, null),
            new Lore.Entry("clock", "For the One Who Finds This", new String[]{
                "I hid this in the Six, behind the loose stone, because I won't know I wrote it.\n\nI don't have long. I can hear it two streets over. I woke up. I don't know why I woke up, I've got my nose on the wallpaper and all of them are standing round me like coats.",
                "Oh, it's sad. Nobody ever said that it was sad. It's going from door to door like a boy who's been sent out to ask what the time is, and nobody will"}, null),
            new Lore.Entry("clock", "Chalked on the Bakery Step", new String[]{
                "to whoever has been washing the plate:\n\nthank you\n\n(and underneath, in long thin letters that start at the pavement and finish above the door:)\n\nIS IT NOW"}, null),
            new Lore.Entry("clock", "Traveller: What to Pack", new String[]{
                "Bring: a coat, a book, good manners.\nDon't bring: a bell. A sword you can't explain. Anyone who's after you.\n\nYou'll be asked for the time, a lot. They know it. It's how they say hello.",
                "There's more than one way home. I've used the one I came in by. A fellow I met had used the other, and he said it was quicker, but he said it with no eyebrows."}, null),
            new Lore.Entry("clock", "Rumour: The Estate", new String[]{
                "They say there's a gentleman in the Nine who goes to his shed after supper and he's in the barracks for the cards by ten. That's right across the Ten's fence. He's never been seen on the road.\n\nHis butler says he's in the garden. His boots say otherwise. I clean them. It's not garden, it's brick dust."}, null),
            new Lore.Entry("clock", "Last Page of a Notebook", new String[]{
                "I counted it all. Lamps, doors, steps, buses, teeth on the great wheel. It all comes out even. It all goes into twelve.\n\nEverything here goes into twelve except for me.",
                "They've kept me a place at supper, though. Every night. I looked at the table just now. There's twelve chairs at it, and they've gone and fetched a stool."}, null),
            new Lore.Entry("clock", "Children's Game: Edieson", new String[]{
                "You need one Edieson and one Lady and everybody else.\n\nEdieson goes round and he says, \"Buy a door! Buy a door!\" and you've all got to say, \"Not today!\"\n\nThen the Lady comes up behind. She isn't allowed to run. Edieson isn't allowed to look. Everybody else has to not tell him.",
                "(Teacher's note: they do tell him. Every time, somebody tells him. I've never been prouder of a class.)"}, null),
            new Lore.Entry("clock", "Two O'Clock, Nobody Came", new String[]{
                "There wasn't a stone for Mr. Edieson as nobody could say that he'd stopped. He'd only gone.\n\nI went and stood there at two anyway. I'd lent him my lamp once and had to buy it back off him.",
                "I don't know why I went. It seemed like the sort of thing he'd never have done. When I turned to go there was his landlady, by the gate, with her hat on, saying that she was only passing."}, null),
            new Lore.Entry("fisher_mill", "Night Turn, 1", new String[]{
                "Night turn, floors 8 to 14. My first week. Mr. Lund gave me an oil can, a lamp, and one piece of advice, and it was, \"Keep your sleeves short.\"\n\nIt's all one machine, he says. People think there's a floor of rollers and a floor of sifters. There's one belt, and it's got a building round it."}, "Night Turn"),
            new Lore.Entry("fisher_mill", "Night Turn, 2", new String[]{
                "You learn it through your feet. Twelve wants greasing when it's a sort of hum in the heel. Ten's running dry when your teeth itch.\n\nMr. Lund can stand on the main stair with his eyes shut and tell you who's left a door open on eleven.",
                "He told me that it takes twenty years. I said to do what? He said, \"To stop hearing it. And then you hear the rest.\""}, "Night Turn"),
            new Lore.Entry("fisher_mill", "Night Turn, 3", new String[]{
                "We had a jam on nine at two in the morning. We shut the floor down at the breaker to clear it.\n\nYou've never heard anything like it when one floor goes quiet and the others don't. There was a gap in the noise the shape of a whole storey.",
                "There was somebody walking about in it. Up and down, up and down. There were four of us on the turn and we were all standing together."}, "Night Turn"),
            new Lore.Entry("fisher_mill", "Night Turn, 4", new String[]{
                "I asked Mr. Lund about the walking. He was filling his pipe down in the yard, as you'd never strike a match inside.\n\n\"She was here before the mill,\" he said. \"It's only that we've put floors in for her.\"",
                "I laughed. He didn't. He said, \"Why d'you think there's a slide bolt on the outside of that door, son?\""}, "Night Turn"),
            new Lore.Entry("fisher_mill", "Night Turn, 5", new String[]{
                "Last entry, as I'm on days from Monday.\n\nMr. Lund wasn't at the clock. His lamp was. It was on the basement stair, lit, and set down straight. A careful man would do that if he meant to come back for it.\n\nI went as far as the lamp. I'd like it written down that I went as far as the lamp."}, "Night Turn"),
            new Lore.Entry("fisher_mill", "All the Way Up: Four", new String[]{
                "Four floors up and I've used three staircases. None of them goes where the last one did. I went down one to go up another.\n\nThe numbers are painted big on the landings, and somebody's put a mark by each one, like a flag. Two's got a sort of hook. Four's got a bird, or an axe.",
                "I'm going to the top. There must be a window at the top that you can see something out of."}, "All the Way Up"),
            new Lore.Entry("fisher_mill", "All the Way Up: Seven", new String[]{
                "Seven. It's written on the wall taller than I am. The floor is an inch deep and it's got the seven in it upside down.\n\nI ate my crackers sitting on a column foot. It was so quiet that I could hear them.",
                "Then one storey up somebody dragged something about as heavy as me, about as far as I am tall, and stopped."}, "All the Way Up"),
            new Lore.Entry("fisher_mill", "All the Way Up: Ten", new String[]{
                "There's an office on ten with a desk, and a lamp on the desk for every floor, and a microphone on a stalk.\n\nI pressed it. I said, \"Hello?\" and I heard it come out of the building, all the way down, hello, hello, hello.",
                "And the footsteps that had been right over my head went off down the stairs after it.\n\nI don't feel clever. I feel like somebody who's found out what the handle does."}, "All the Way Up"),
            new Lore.Entry("fisher_mill", "All the Way Up: Thirteen", new String[]{
                "There's shafts all along the ceiling up here and wheels with no belts on. It's like being inside a clock that's been let off.\n\nI'm so tired. I've counted my steps in every room since the eighth floor, and I've had one more every time than I ought to. I stopped dead in the middle of a step to see.",
                "It stopped as well. It was just late enough."}, "All the Way Up"),
            new Lore.Entry("fisher_mill", "All the Way Up: Fifteen", new String[]{
                "It's a landing. It's a wet little room with one door, and that's the top.\n\nThere's a window. You can't see out. It's got night in it, and that's all.\n\nSomebody's been here before me. They've sat right here with their back in the same corner. There's a smooth place. I fit it exactly.",
                "I can hear her on the stair. She isn't hurrying. I think that she knows how many there are."}, "All the Way Up"),
            new Lore.Entry("fisher_mill", "Man-Lift: How to Ride", new String[]{
                "1. ONE to a step.\n2. FACE the belt.\n3. Do not carry anything you'd mind losing.\n4. GET OFF AT 14.\n\nThere's no 15 on the lift. The belt goes over a wheel up there and comes down the other side. There's a cord to pull. The cord is for the people who come to fetch you."}, null),
            new Lore.Entry("fisher_mill", "Man-Lift: In Pencil", new String[]{
                "Fell asleep on it once, standing up. Woke at thirteen and a half.\n\nYou never saw a man get off so politely."}, null),
            new Lore.Entry("fisher_mill", "The Sack Chute", new String[]{
                "It goes from the packing floor to the bottom in one long spiral, all worn silver, and every lad that ever worked here has been down it on a sack, and every one of them has been told off for it.\n\nYou come out in the basement with your ears popping.",
                "I did it on my last day, for luck, aged sixty-one. I'd forgotten that you can't go back up it."}, null),
            new Lore.Entry("fisher_mill", "Packing Line: Count", new String[]{
                "Bags filled: 2,208\nBags sewn: 2,207\n\nLook for one bag, open. If it's been moved, leave it where it's been moved to. We've lost a stitcher over less."}, null),
            new Lore.Entry("fisher_mill", "Test Kitchen: Bake Log", new String[]{
                "Batch 41. Good rise. Good crust.\nBatch 42. Good rise. Good crust.\nBatch 43. Did not rise. Same flour, same yeast, same oven.\nBatch 44. Rose. We'd put it at the other end of the bench.\n\nNote: nothing rises on the end that's by the basement flue. Miss Aune says there's a smell. I've moved the bench."}, null),
            new Lore.Entry("fisher_mill", "Dust: Read This", new String[]{
                "FLOUR BURNS.\n\nNot in the sack. In the air. If you can write your name on the handrail it's only dirty. If you can't see the handrail, WALK OUT. Don't run, you'll stir it.\n\nNo matches. No lamps with a flame. No nails in your boots.",
                "The last man who said it was only flour is a mark on the ceiling of twelve."}, null),
            new Lore.Entry("fisher_mill", "To Whoever Lit the Candle", new String[]{
                "I had it all worked out. A candle keeps her off, and there's that room on twelve with a door that shuts.\n\nThere's a fog in there. I thought it was fog.",
                "I've got no eyebrows and I'm deaf in one ear, and I've come down a floor quicker than the lift does it. But I'll tell you this: she didn't come and look. It's the only time I've known something in here to frighten her."}, null),
            new Lore.Entry("fisher_mill", "Rail Dock: Car Tally", new String[]{
                "Car 11: empty, swept.\nCar 12: empty, swept.\nCar 14: a third full. Red wheat. Somebody's slept in it.\nCar 15: door won't open.\nCar 15: door won't stay shut.\n\n(There's no rail out. I walked to the end of it. There's a wall, and the rails go under the wall, and they're shiny.)"}, null),
            new Lore.Entry("fisher_mill", "Truck Scale", new String[]{
                "I stood on the big scale in the yard room for something to do. It's got a dial as big as a table. It still swings.\n\nIt said 160. That's about right for me with the bag.\n\nI was getting my foot off when it said 340."}, null),
            new Lore.Entry("fisher_mill", "Conveyor Tunnel: Bootlace", new String[]{
                "It's too low to stand in. You go along bent over beside the belt, with your hand on it, and you think about nothing, and you count the rollers.\n\nIf you're going to go in there, tie your laces first. I don't say that for safety. It's just that you don't want to be stopped in there, looking at your feet, and see that there are more than two."}, null),
            new Lore.Entry("fisher_mill", "Flour Store: A Warning", new String[]{
                "It's stacked up to the ceiling and it's gone hard. You can dig it. Someone has. There's a hole in it about as wide as shoulders.\n\nDon't. It'll let you get in as far as your boots.\n\nI shouted in to him. The flour moved a bit. I like to think that he was answering."}, null),
            new Lore.Entry("fisher_mill", "Breakers: The Order of Things", new String[]{
                "Fire first. Then the generator. Then the floor you want.\n\nA fire's good for twenty minutes. You won't be, so go quick.",
                "And think about whether you do want it. It's black in here and it's cold and it's quiet, and there's a lot to be said for quiet. When eleven starts up, the whole building knows that there's somebody in."}, null),
            new Lore.Entry("fisher_mill", "A Boiler, Described", new String[]{
                "There are four of them in a row, the size of chapels, with a door in the front of each one, and CLOCK CO. BOILER WORKS cast in the iron over it like a name over a shop.\n\nI got one lit. It took an hour. I sat there with my hands out. I'd forgotten that I had hands.",
                "Behind me, along the pipes, it started to go tick, tick, tick, as they warmed up. All the way out, room after room. It sounded like something being told."}, null),
            new Lore.Entry("fisher_mill", "Steam", new String[]{
                "It lets go when it likes. You'll hear a sort of breath in, first. Then don't be there.\n\nI've seen her walk through it. It parted. She came out the other side with her hair gone flat, looking like any wet bird, and just for a second I nearly laughed.\n\nThat's how she gets you, I think. That second."}, null),
            new Lore.Entry("fisher_mill", "The Silo with the Ladder", new String[]{
                "There's one that's open with a ladder on the inside. I went down for a look. Old grain, up to the knee. It smells like a church.\n\nYou can see the way out from the bottom. It's a ring of not-quite-dark about the size of a plate.\n\nI was sat there, eating an apple, when the plate went out."}, null),
            new Lore.Entry("fisher_mill", "Shake", new String[]{
                "It starts in your hands and then it's in your eyes, and the whole room's got two edges.\n\nYou think, it's only dust, I've breathed dust before. It isn't that sort. It's the old lagging, on one to four, on the brown side, where the tape is. Somebody's put up tape. Somebody cared that much.",
                "I had a bottle of milk with me by pure luck. I've never loved anything the way I loved that milk."}, null),
            new Lore.Entry("fisher_mill", "In the Mud", new String[]{
                "There's a sound in the muddy rooms down there. Lub-dub. Lub-dub. Slow. You'd take it for a pump.\n\nThere isn't a pump.",
                "It's grey, it's about as high as a cow lying down, and it's got veins in. I stood over it for ages. I wasn't scared. That's the trouble with it. It sounded like when you're small and you've got your head on somebody's chest.\n\nDON'T hit it. I know that you want to. I did as well. That's how I know what's in it."}, null),
            new Lore.Entry("fisher_mill", "It Gave Up", new String[]{
                "It had me in a pipe gap two blocks high and it got down on its knees and came in after me. I hadn't thought it could do that. Three legs, no face, and it was *folding*.\n\nI got out of the far end. I got up two floors. I sat in a cupboard and I listened to it go groaning round, and round, and further, and then not.",
                "I went to look, after. It'd sat down in a corner, all by itself, and melted. It was beating. You could tell it had been so tired."}, null),
            new Lore.Entry("fisher_mill", "Her Shelves", new String[]{
                "I got the door open. You know which door. It's got it written on.\n\nI didn't take anything. I only want to tell someone about the shelves. There's a row of shoes and they're in *sizes*. There's somebody's bear. There are jumpers and they're folded, with the arms tucked in behind, how my gran does it.",
                "She's looked after them better than I ever looked after mine."}, null),
            new Lore.Entry("fisher_mill", "The Little Ones", new String[]{
                "There were six of them. About so high. Big eyes. They came pottering up in the dark and one of them stood on my boot and squeaked at me.\n\nI gave it half a cracker. They passed it round. They each had a go and then the last one brought me back what was left.",
                "I backed out ever so slowly. I'm glad I went. I'm never, ever going back."}, null),
            new Lore.Entry("fisher_mill", "Painted on a Column", new String[]{
                "YOU ARE HERE\n\n(there's an arrow, and it points straight up)\n\nSO IS SHE"}, null),
            new Lore.Entry("motion", "The Milk Round, 1", new String[]{
                "Sunday, says the date in the corner. It's always got a date in the corner. If I look at it, it slides off.\n\nI've found a van with bottles in the back and nobody in the front. I've had two. They're cold. I was so happy I said \"Thanks!\" out loud, and a house across the road put its light on."}, "The Milk Round"),
            new Lore.Entry("motion", "The Milk Round, 2", new String[]{
                "I've been taking the milk round. I know that's daft. There are all of these doors, and nobody's coming to them, and there's all this milk.\n\nOne pint on every step. I did forty hills. My legs are killing me. The view's lovely."}, "The Milk Round"),
            new Lore.Entry("motion", "The Milk Round, 3", new String[]{
                "The empties are out.\n\nI did the round yesterday and today they're all out on the steps, rinsed. There's a note rolled up in one. It says \"2 PLEASE\".\n\nI went in and had a look. There's a table laid. There's no one there. There's dust on everything but the glass."}, "The Milk Round"),
            new Lore.Entry("motion", "The Milk Round, 4", new String[]{
                "I was late today and I was only halfway round when the poles started up, that long wail, all over the town and one after another out in the hills.\n\nI sat in the van. It doesn't have a door on my side.",
                "They came down between the houses. Tall and green. One of them had an empty bottle in its hand. It put it down on the step, very carefully, and then it turned round."}, "The Milk Round"),
            new Lore.Entry("motion", "The Milk Round, 5", new String[]{
                "2 PLEASE. 1 PLEASE. NONE TODAY. 3, WE HAVE COMPANY.\n\nI do it at first light now, and I'm in and out by noon. I leave them on the step and I don't knock. Nobody's laid a finger on me. I think it's because I'm staff."}, "The Milk Round"),
            new Lore.Entry("motion", "Welcome Card", new String[]{
                "WELCOME TO OUR TOWN!\n\nWalk anywhere! Eat anything! Sit on the grass! (It's felt. Mind the edges.)\n\nYou'll have noticed that all the hills have a house on and that all the flat has nothing. We tried it the other way. They didn't like being looked down at."}, null),
            new Lore.Entry("motion", "Shop List, the Square", new String[]{
                "Bakery: open. Loaves painted on the left, real ones on the right.\nToys: open. Nothing's for sale. They're waiting.\nRadios: open. They're all playing the same man clearing his throat.\nPost office: open. One letter. It's for you. It's always for you. It says \"SOON\".\nThe empty one: open."}, null),
            new Lore.Entry("motion", "The Empty Shop", new String[]{
                "It's got a counter, a till, a bell on the door and nothing on the shelves.\n\nI went in every day for a week, for the bell. On the Friday I said, as a joke, \"I'll have a pound of whatever you've got.\"\n\nThere was a paper bag on the counter. It'd been folded over at the top, twice, the way they do.",
                "I left it there. I've not been able to stop thinking about how much it weighed. I didn't pick it up. I just know."}, null),
            new Lore.Entry("motion", "Grass, Up Close", new String[]{
                "I cut a bit of the turf open. There's felt, and under it there's card. Under the card there's another layer of card, and there's writing on it, in pencil.\n\nHILL 4,016. BIT MORE GREEN ON THE LEFT.\n\nAnd a tick."}, null),
            new Lore.Entry("motion", "The Water Tower", new String[]{
                "White, on legs, on a hill by itself. There's a ladder.\n\nI climbed it for the look-out. You can see the town, and the hills, and then more hills. Then about as far off as you can see at all, there's another tower with somebody standing on it.",
                "I waved. It was a long time before they waved. I think it was the first time they'd thought of it."}, null),
            new Lore.Entry("motion", "Bed on a Hill", new String[]{
                "It's a bedroom. There's a bed and a rug and a lamp and a chest of drawers, and they're standing out in the grass with no house round them.\n\nI slept in it. Of course I did. I'd been walking since the morning.",
                "I woke up and the blanket was up round my chin. I'd gone to sleep on the top."}, null),
            new Lore.Entry("motion", "The Door in the Wall", new String[]{
                "There's a wall on a hill, one wall, with a door in it. You can walk round it. I walked round it.\n\nOn the front it says PUSH. On the back it says PULL. I did as I was told, and I came out on the other side, on the same hill, in the same wind.\n\nBut I'd had a stone in my shoe since breakfast, and I haven't now."}, null),
            new Lore.Entry("motion", "Root Cellar", new String[]{
                "There's jars down here. Peaches, beans, something yellow. They're on shelves, with dates.\n\nJUNE 1994. JUNE 1994. JUNE 1994. All the way back. I moved forty of them to see what the oldest one was.",
                "There was a jar right at the back with nothing in it but light. It's got a label. It says SAVE THIS ONE."}, null),
            new Lore.Entry("motion", "Parked", new String[]{
                "Six cars in a row on a hill with no road. All the bonnets are cold. All the seats are warm.\n\nI got in the green one. The radio came on by itself and a man said, \"—and we're back.\"\n\nI got out."}, null),
            new Lore.Entry("motion", "How the Castle Stays Up", new String[]{
                "You walk toward it and you think: that's a castle in the sky. And then you walk into something.\n\nIt's a mountain. It's glass. It's as clear as nothing at all, and there's a path round it, and if you look down between your feet you can see the grass and your own two footprints from an hour ago, very small.",
                "Don't look down. You'll be all right. There's a rail for some of it."}, null),
            new Lore.Entry("motion", "The Tin Men", new String[]{
                "They've got a key in the back and it goes round.\n\nI went up at noon and one of them put its arm across, creak, and it said to me, \"NOT. OPEN.\" I said when are you open? It thought. You could hear it think, it's like cutlery. It said, \"WHEN. YOU. SHOULDN'T.\"",
                "I tell you, nobody's ever been straighter with me."}, null),
            new Lore.Entry("motion", "Invitation from the King", new String[]{
                "YOU ARE CORDIALLY\n\nThe table is laid. The table's been laid for some time. There's a chair for you, and there's a card on it with your name, and I did it in my best writing.\n\nDo come at night. It has to be at night. I'd so like to have somebody to play with.",
                "I always let my guests go first.\n\nThe King"}, null),
            new Lore.Entry("motion", "The Long Table", new String[]{
                "Forty places. The food's plaster, and it's been painted by someone who'd only had food described to them.\n\nAll the chairs have been pushed in except for one. That's pulled out, and turned a little, how you'd do it for a guest. It's got a cushion on it that nobody's ever sat in.",
                "I found mine. It was right there. I don't want to say how the name was spelled. Only my mother spells it like that."}, null),
            new Lore.Entry("motion", "Fun-House: Rules", new String[]{
                "1. SHOES OFF\n2. ONE AT A TIME ON THE SLIDE\n3. THE BALLS ARE NOT DEEP\n4. THE BALLS ARE A BIT DEEP\n5. HAVE FUN\n6. YOU HAVEN'T HAD FUN YET"}, null),
            new Lore.Entry("motion", "Fun-House: The Side Rooms", new String[]{
                "There's five doors along the side of the play place. I looked in all of them.\n\nOne's a kitchen, but it's all one piece. The kettle's part of the shelf and the shelf's part of the wall.\n\nOne's a room with a window, and in the window there's the room.",
                "I'm not doing the others. One of them had my coat in it. I was wearing my coat."}, null),
            new Lore.Entry("motion", "They Haven't Got Faces", new String[]{
                "I'll tell you what's worst. I kept looking for its eyes.\n\nIt stops, and it looks at you, and you go all over that flat green head for something to look back at, and there isn't anything. And it tips it, a bit. You realise it's doing the same. It's trying to work out which bit of you is the front.",
                "Then it giggled. I ran before the third go."}, null),
            new Lore.Entry("motion", "Three Looks", new String[]{
                "It gets three looks at you.\n\nThe first time, it's far off. You can walk away, that's allowed.\nThe second time, it's nearer. Go indoors.\nThe third time it's going to scream. Don't be there for that.\n\nIf it's a thin door, it'll duck. I'm just telling you. I'd thought it was too tall."}, null),
            new Lore.Entry("motion", "Sunrise", new String[]{
                "I watched from the attic. There were eleven of them on the green, all standing about, not chasing anybody. One had sat down on a swing.\n\nThen the light came over the hill and they all turned and faced it.",
                "Puff, puff, puff. Like blowing out candles. The one on the swing went last. The swing kept on going."}, null),
            new Lore.Entry("motion", "The Big Hole", new String[]{
                "It's wider than a street. It's got grass all of the way down, mown, in stripes.\n\nI lay on my front and I looked over for a bit. You know that you get that feeling, that you might just roll? I got that. And then there was a breeze coming *up* and it had flowers in it.",
                "I don't know. I've done sillier things with less to go on."}, null),
            new Lore.Entry("motion", "Note on a Swing", new String[]{
                "Whoever built this:\n\nIt's beautiful. I mean it. I've been here for five days and I can see all the places where you went back over it and did it again. You did every leaf.\n\nDid anyone ever tell you? It looks like nobody ever told you."}, null),
            new Lore.Entry("motion", "Reply, in the Grass", new String[]{
                "(cut out of green card, letter by letter, and laid out on the hill, where the note had been)\n\nT H A N K\n\n(there's a gap, and a pair of scissors)"}, null),
            new Lore.Entry("dreamworld", "All Stations, 1", new String[]{
                "There's a train. It's small and white, and it goes along over the clouds on arches, and it's never got anybody on it. So I got on.\n\nIt stopped at a station. There was a bench and a lamp and a clock with a picture of a clock on it. Nobody got on. Nobody got off. It waited, exactly as long as you'd wait for an old lady with a bag."}, "All Stations"),
            new Lore.Entry("dreamworld", "All Stations, 2", new String[]{
                "Five stations. I've been to all of them now, and back.\n\nI've named them. Bench. Other Bench. Flowers. Windy. The one at the end I've called Mine.\n\nI sat down at Mine with my legs over the edge. You can't see the ground. You can see where you'd expect it."}, "All Stations"),
            new Lore.Entry("dreamworld", "All Stations, 3", new String[]{
                "At Flowers there was a suitcase on the platform.\n\nIt wasn't there last time. I didn't touch it. I moved up on my seat to make room.",
                "The doors stayed open for ages. Then they closed, very softly, how you'd shut a door on somebody sleeping. When I looked back the platform was empty, and there was a dent in the seat next to me."}, "All Stations"),
            new Lore.Entry("dreamworld", "All Stations, 4", new String[]{
                "We've been round eleven times. We don't talk.\n\nI got off at Mine and I held the door. I felt silly. Then I didn't.\n\nIf you're on the little train and there's a seat that's gone down in the middle, don't sit in that one. That's all. There's plenty of others."}, "All Stations"),
            new Lore.Entry("dreamworld", "Beach of Doors: Field Note", new String[]{
                "FIELD NOTE. A flat beach. A flat sea. Forty-one front doors, standing up in the sand by themselves, all painted, all different.\n\nThirty of them open on the other side of the door.\n\nThe rest open on light. Officer Reyes knocked on the green one first. We asked why. Reyes said, \"It's a front door.\""}, null),
            new Lore.Entry("dreamworld", "Beach of Doors: Mine", new String[]{
                "I walked along looking at them, how you do at a car boot sale. Red. Blue. A stable one.\n\nAnd then there was ours. With the scratch where the dog used to. And number 9 with the one nail, so it hangs down like a 6.\n\nI sat with my back against it all day. It was warm from the sun. I could hear a telly.",
                "I didn't open it. I want that to be a thing I've still got."}, null),
            new Lore.Entry("dreamworld", "The Sea There", new String[]{
                "It comes in without making any waves. It just gets a bit nearer when you aren't looking.\n\nI put my feet in. It's as warm as they are. After a while you can't tell where you leave off.\n\nI had to look down to find my toes, to go home on them."}, null),
            new Lore.Entry("dreamworld", "Sunken Meadow", new String[]{
                "It's a field with a foot and a half of clear water standing on it, and the grass hasn't noticed. All the poppies are open. They wave, very slowly.\n\nI waded out to one of the houses and wiped my feet on the mat. Under the water. I wiped my feet.\n\nThere was a jug of flowers on the table inside. They were dry."}, null),
            new Lore.Entry("dreamworld", "Sunken Meadow: Second Opinion", new String[]{
                "The other paper says it's peaceful. I've been in that house. Did they not look at the stairs?\n\nThere's a tide mark on the wall going up the stairs. It goes all the way up. It stops at a height, and there's a little pencil line next to it, and a date, and a name.",
                "It's a *growth chart*. They were measuring the water. They were proud of it."}, null),
            new Lore.Entry("dreamworld", "Balloon Ground: Notice", new String[]{
                "PLEASE TAKE ANY BALLOON THAT ISN'T TIED\n\nHold on to the basket.\nDon't steer.\nYou'll know when you're there, because it'll be somewhere."}, null),
            new Lore.Entry("dreamworld", "In a Balloon", new String[]{
                "It was only about up to my chin off the ground, just wandering along. I climbed in. It dipped, and I said sorry.\n\nThen it went up into the white. There's no wind up there, as you *are* the wind. I don't know how long it was. I sang a bit.",
                "When it set me down it was somewhere else. The balloon stayed until I'd found my feet, and it went off, looking for all the world as if it had other people to see."}, null),
            new Lore.Entry("dreamworld", "Sky Hallway: To the Management", new String[]{
                "Dear Sir or Madam,\n\nI'm in room 214 or it might be all of them. The bed's comfortable. The carpet is very thick.\n\nI opened the curtains to see the car park and there isn't one. There isn't a ground floor. There's a lot of sky and some of it's under me.",
                "Could I have a room on the other side?"}, null),
            new Lore.Entry("dreamworld", "Sky Hallway: Reply", new String[]{
                "Dear Guest,\n\nThere isn't another side.\n\nBreakfast is from when you wake up."}, null),
            new Lore.Entry("dreamworld", "Indoor Hills", new String[]{
                "There's a hill indoors. I need you to understand this is a *room*. There's skirting board. There's a light switch, and next to the light switch there's a hill, with a tree on.\n\nI walked to the edge of the sky and I put my hand on it. It's paint. You can see the brush marks in the clouds.",
                "I turned round and I'd left footprints in the grass, and the little house had its lamp on."}, null),
            new Lore.Entry("dreamworld", "Indoor Hills: The Little House", new String[]{
                "I'm quite tall so I had to go in sideways.\n\nThere's one room in it. There's a table, and on the table there's a box with the lid off, and in the box there's a green hill about so big, with a tree on, and a tiny little house.",
                "I put the lid on. The light in the room went down a bit. I took it off again quick."}, null),
            new Lore.Entry("dreamworld", "Glasshouse", new String[]{
                "You go from one to the next and it's always just been watered.\n\nI shouted for whoever it was. I didn't want them to think that I'd come to steal. I walked faster, and I could see the wet on the path, fresh, just ahead, just in the next one.",
                "I sat down in the end. I thought, all right, you carry on. I heard the can being filled.\n\n(There's nothing alive in this place. Everybody says so. All I'm saying is that it needs doing and it's been done.)"}, null),
            new Lore.Entry("dreamworld", "Glasshouse, Department Reply", new String[]{
                "In response to the above: nobody's there. We left a camera for nine days.\n\nThe plants aren't watered. They're simply wet.",
                "The film does show one thing. Around noon on the fourth day all of the flowers in frame turn towards the camera. Then they turn back. Some of us feel that was rude, and we've stopped filming."}, null),
            new Lore.Entry("dreamworld", "Empty Classroom", new String[]{
                "There's paper stars on strings and the sun's coming in and it's nearly time to go home. It's always nearly time to go home.\n\nI sat down at the one by the window. My knees didn't fit. There was a name scratched into the desk, and it was mine, and I remember doing it. I got into trouble.",
                "I'm forty-six. I put my head down on my arms. You could smell the polish."}, null),
            new Lore.Entry("dreamworld", "Empty Classroom: The Board", new String[]{
                "(Copied off the blackboard)\n\nTODAY IS: Today\nTHE WEATHER IS: ☼\nWE ARE LEARNING ABOUT: outside\nMONITOR: (nobody's written anything here, but somebody has drawn a line for it)"}, null),
            new Lore.Entry("dreamworld", "Floating Houses: Neighbours", new String[]{
                "There's six of them, each on its own lump of ground with roots hanging out of the bottom. There's rope bridges.\n\nI took the one with the blue door. The first morning, I went across to the next one to borrow some sugar. There's nobody, I know there's nobody, but you want to be polite.",
                "There's sugar on my step now, every morning, in a cup. I've been to look and it's from my own cupboard."}, null),
            new Lore.Entry("dreamworld", "Moon Garden", new String[]{
                "The moon's so close that you want to talk quietly.\n\nIt's day, and it's up there as big as a town, and you can see all of its dents. I lay down next to the pool. The pool's got the moon in it. So I had one on each side.",
                "It's the only place where I've ever felt looked *after* by something that size. All of the other big things I've met have wanted something."}, null),
            new Lore.Entry("dreamworld", "Moon Garden: Measurement", new String[]{
                "MEASURED on arrival, thumb at arm's length: eleven thumbs across.\nMEASURED after one hour: eleven.\nMEASURED on waking: twelve.\nMEASURED now:\n\n(the rest of the page is a very careful drawing of a thumb)"}, null),
            new Lore.Entry("dreamworld", "The Stairs in the Clouds", new String[]{
                "They go up. There's a window every so often, by itself, with nothing round it, and a door, by itself, with a mat.\n\nI'm not good at stairs. I've a bad hip. I took them one at a time and I stopped at all the windows.",
                "At the fourth one somebody had left a chair. I thought, now that's kind. At the ninth there was a chair and a footstool."}, null),
            new Lore.Entry("dreamworld", "At the Top of the Stairs", new String[]{
                "There's a gap in the wall no wider than a door that's been left open for a cat.\n\nYou can see through it. When I looked it was hills. The woman behind me said it was a hallway. We'd got a hand on it each.",
                "We said goodbye. We thought we might as well, just in case, and we went in one after the other, and I've not seen her since. The hills are very nice. If you're her: it *was* hills."}, null),
            new Lore.Entry("dreamworld", "Slits: What I Know", new String[]{
                "You can only see where it's going from the one side.\nIt's never wider than you.\nIt's never too narrow for you either. My brother's twice the size of me and he goes through the same ones.\nYou can't put your arm through and leave it there. I mean that you can. But you'll go."}, null),
            new Lore.Entry("dreamworld", "Falling Off", new String[]{
                "I'll save you the worry. I fell off the platform.\n\nIt isn't like falling. The first bit is. Then it's as if you've been put on the end of a very long bed.",
                "I came down in some poppies with my hat still on. The worst of it was how embarrassed I was. There was nobody there, and I got up and said, \"Meant to do that.\""}, null),
            new Lore.Entry("dreamworld", "Three of Us Argued", new String[]{
                "Ada says that it's heaven. Joe says that it's a trap, and that anything this nice has got teeth. I said it could be just a *place*, and that perhaps nobody was thinking about us at all.\n\nThat went down worse than either of the others.\n\nWe've agreed to have lunch."}, null),
            new Lore.Entry("dreamworld", "The Purple House", new String[]{
                "Black roof, two square pits in front, very deep, very neat, right where you'd have flower beds.\n\nI dropped a stone down the left one. Nothing. I dropped one down the right one and it came down on my head. It was the first stone.\n\nI've put them both in my pocket. I don't want to be involved."}, null),
            new Lore.Entry("dreamworld", "Carriage Nine", new String[]{
                "They're all empty, all of the carriages in that field, with ivy in at the windows. You can walk through the lot. I counted as I went. One, two, three.\n\nNine's got red seats like the rest, but there's a paper cup on the arm. It's got a lipstick mark. It's still got tea in, and there's steam coming off.",
                "I waited. I waited ages. I had a sip. It was how I like it."}, null),
            new Lore.Entry("dreamworld", "Leaving", new String[]{
                "I came in by a hole in the side of somewhere awful, and I'd got blood on my sleeve, and I'd not slept for three days.\n\nI've been here for a while. The blood's come out. I don't know when it did.",
                "I've got to go back, there's a boy waiting for me. But I wanted to write down that there is somewhere like this. It doesn't want anything. It never even asked me how long I'd be."}, null),
            new Lore.Entry("lattice", "The Long Walk, 1", new String[]{
                "There isn't a floor. I'll begin with that. There's beams, white and black and grey, as thick as roads and as thin as my wrist, and they go on into the white until you can't say if you're seeing them.\n\nI lay on my face for the first hour. Then I got thirsty, and I found out that I could stand up."}, "The Long Walk"),
            new Lore.Entry("lattice", "The Long Walk, 2", new String[]{
                "I fell. I'd like to tell you how far. I fell past the same broken beam three times, with the same splinter on it. The third time I grabbed it.\n\nIt goes round. The bottom's joined to the top.\n\nI sat there laughing until my ribs hurt. Then I heard how far away it was going, and I stopped."}, "The Long Walk"),
            new Lore.Entry("lattice", "The Long Walk, 3", new String[]{
                "There's a bathroom out here.\n\nIt's the corner of one, tiled, torn off all round like bread. There's a puddle of clean water on the floor of it, dead level, and there's nothing underneath but white.",
                "I washed my face. It smelled of swimming baths. I sat down on the tiles with my back in the corner and for ten minutes I had a wall."}, "The Long Walk"),
            new Lore.Entry("lattice", "The Long Walk, 4", new String[]{
                "Another one. It's yellow, with a bit of ceiling, and the light still buzzes. I nearly kissed the carpet.\n\nThat's four I've seen. I walked days between each of them. I think they're what's left when a place goes and gets too far from itself.",
                "There was a barrel. I had some of what was in it. I left a tin for the next one. You'll be the next one. Hello."}, "The Long Walk"),
            new Lore.Entry("lattice", "The Long Walk, 5", new String[]{
                "I've been following the wind. It isn't a wind. It goes up when I'm getting it right.\n\nThere's a dark place in the haze, now. I took it for a storm, but it's got straight edges. All the beams go in to it, hundreds of them, like hair in a plughole.",
                "There's a hole in the top. I can hear somebody breathing. I've got one tin left. I've been thinking that I might give it to him."}, "The Long Walk"),
            new Lore.Entry("lattice", "The Row", new String[]{
                "There's a passage, and all along one side of it there are cages.\n\nThere's one that would do for a cat. There's one that would do for a horse. There's one about right for me, and I didn't stop at it. They've all got their doors open. There's nothing in any of them, and there's no hair, and no scratches.",
                "I don't think that they ever had anyone in. I think somebody was *practising*."}, null),
            new Lore.Entry("lattice", "The Watching Room", new String[]{
                "One chair. It faces a slit in the wall. You sit in it and you're looking down at the cage, with him in.\n\nThere's a dip in the floor in front of it, two dips, where somebody's feet were. It takes a long time to do that to a beam.",
                "He knew that I'd sat down. He didn't look up. He just got a little bit smaller."}, null),
            new Lore.Entry("lattice", "The Bowls", new String[]{
                "There's a chute, and under the chute there's a heap of bowls, hundreds of them, all the same, all clean.\n\nThey're clean because he licked them. That's all it is. I kept trying to make it be something more frightening."}, null),
            new Lore.Entry("lattice", "The Room That Was His", new String[]{
                "It's got a bed. It's too short for him. It's got a coat on a nail and you'd have to be two foot narrower to get it on. A pair of shoes, side by side.\n\nThere's a mirror and it's got its face to the wall.",
                "I turned it round to look and there's nothing the matter with it. I've turned it back. I don't think it's the mirror that he minded."}, null),
            new Lore.Entry("lattice", "The Shoes", new String[]{
                "Size nine. Brown. The left heel's worn down more than the right.\n\nSo he walked a bit crooked, before. He had a way of walking and somebody'd have known it on the stairs."}, null),
            new Lore.Entry("lattice", "Who?", new String[]{
                "I went over every inch for you. No name, no number, no stamp in the iron. The doors are a good fit. Nobody's boasted about it.\n\nI've seen what the Department leaves behind, I've seen what most of them leave. It isn't any of them.",
                "I want there to have been somebody terrible. It'd be a comfort. There's only a chair, and a chute, and good workmanship."}, null),
            new Lore.Entry("lattice", "Do Not Bend a Bar", new String[]{
                "He's quiet. He watches you, and that's all he does, as long as the thing's in one piece.\n\nThere was a girl with us who was sorry for him. We all were. She had a crowbar.",
                "I'm writing this from quite a long way off. He went *up the wall*. He went out by the roof with those two long things pulling him, and he had the door of it still in his hand, and he looked back down at us.\n\nI don't think he was angry. I think he couldn't believe it."}, null),
            new Lore.Entry("lattice", "If He's Out", new String[]{
                "Don't run on the thin ones. He's quicker than you on every one of them. About six of your steps to one of his breaths.\n\nIf one of the long arms gets you, *fight*. Don't stop. Kick, wriggle, bite, all of it, as fast as you can. It's got no bones and it gets tired.",
                "I got loose. It let me down quite gently at the end. I've been thinking about it ever since."}, null),
            new Lore.Entry("lattice", "He Carries Them", new String[]{
                "When he's got nobody to chase he pulls the two long ones in against his back, folds them right up, like somebody with a wet umbrella getting on to a bus.\n\nSo as not to knock into anything.\n\nThere isn't anything to knock into. There's nothing for miles. He's just always been careful."}, null),
            new Lore.Entry("lattice", "Scratches", new String[]{
                "Inside the bars, low down, he's made marks. There's thousands. They aren't in fives. I thought that they'd be days.\n\nI got as near as I dared, and I looked at them for a long time with my head on one side. It's one shape, over and over, getting better. It's a chair. It's that chair. It's somebody sitting in the chair."}, null),
            new Lore.Entry("lattice", "DSR: On the Wrecks", new String[]{
                "NOTE. Eight kinds so far: yellow room, tiled pool, flour mill, garage, office, studio, a bit of a cardboard town, and a small square of the nicest lawn I ever saw.\n\nSpacing: call it a mile, and you won't be far wrong.",
                "They aren't fixed to the beams. They're only leaning. Please brief field staff not to jump up and down."}, null),
            new Lore.Entry("lattice", "The Office, Out Here", new String[]{
                "There's a desk and a chair and half a wall with a calendar. I sat down. I don't know why I did. I picked up the phone.\n\nIt rang. I'd picked it up and *then* it rang.",
                "A voice said, \"Are you still there?\" I looked at the beams going off for ever on all sides of me, and I said, \"Yes.\" It said, \"Thank you for holding.\""}, null),
            new Lore.Entry("lattice", "To Him", new String[]{
                "I'm no good at this.\n\nI had a sandwich and I've left you half. I pushed it in as far as I could with a stick. You moved back, so as not to frighten me. I saw you do that.",
                "I can't let you out. I heard what happened. But I wanted you to know that someone came all this way and didn't want anything out of the box."}, null),
            new Lore.Entry("lattice", "About the Box", new String[]{
                "There's a room with a chest in it. There's the one thing in the chest.\n\nIt's heavy and it hums, and it's shut up in more iron than he is. That's what I noticed. Whoever it was put bars round him, but they put that in *metal* and then they put it as far down the corridor from him as it'd go.",
                "I held it to my ear like a shell. I could hear a town. I could hear a bell, a long way off, and I'd counted up to nine before I'd noticed I was counting."}, null),
            new Lore.Entry("lattice", "She Came as Far as the Edge", new String[]{
                "I had her after me. I came in by a bad place and I ran along a beam until I'd nothing left.\n\nShe'd stopped. She was standing at the edge of the haze with all her hair blowing, only there isn't any wind, and she was looking past me at the dark thing.",
                "I've seen that face on her when she's going to bite. This was a different one. She put one foot forward and she took it back.\n\nSo there *is* something. I sat down. I had my first good sleep in a week, between the two of them."}, null),
            new Lore.Entry("level1", "Eleven Bays, 1", new String[]{
                "I'm going to walk to that red pillar. It's eleven bays off. I counted.\n\nForty minutes. It's eleven bays off.\n\nI sat down and I said some things to it. I'm not proud of them."}, "Eleven Bays"),
            new Lore.Entry("level1", "Eleven Bays, 2", new String[]{
                "A woman in a lime coat came by with a lamp. \"You're looking at your feet,\" she said. \"Everyone looks at their feet. Look at *it*.\"\n\nShe walked next to me and she didn't talk. I looked at the pillar. My eyes watered. She said, \"Mind the kerb,\" and I'd got my hand on it. It was red paint and it was cold.",
                "I cried on her coat. She said that people do."}, "Eleven Bays"),
            new Lore.Entry("level1", "Eleven Bays, 3", new String[]{
                "Lantern Hall. They've put up a wall made of car doors and it's got a gate in it that's also a car door.\n\nThere's soup. There's a stove. Someone took my boots off me and someone else came back with them mended.",
                "I asked the woman in the coat what I owe. She gave me a strip of yellow cloth and she said, \"Tie it on something.\""}, "Eleven Bays"),
            new Lore.Entry("level1", "Eleven Bays, 4", new String[]{
                "Went out with the team today. I'm Fifth. The Fifth carries the string and doesn't get to say anything.\n\nWe found him behind a pillar. He'd been walking to a blue car for two days. He had his shoes on his hands.\n\nI said, \"You're looking at your feet.\""}, "Eleven Bays"),
            new Lore.Entry("level1", "Eleven Bays, 5", new String[]{
                "I've got my own coat now. It's that horrible green. You can see me from three halls off, and that's what it's for.\n\nI went past the red pillar yesterday. It's four bays from our gate. It's *always* been four bays from our gate.\n\nI gave it a pat."}, "Eleven Bays"),
            new Lore.Entry("level1", "Lantern Hall: Bunk Rules", new String[]{
                "1. Boots off.\n2. Lamp out when the Night Team's in.\n3. No dripping puddle water on the blankets. We can smell it.\n4. If somebody's shouting in their sleep, put a hand on their back. You don't need to say anything. They did it for you."}, null),
            new Lore.Entry("level1", "Lantern Hall: The Board", new String[]{
                "OUT: Team One (Gild, back for supper)\nOUT: Team Three (Gothic)\nIN: Team Two (feet)\nOUT: Team Four",
                "(Team Four's been chalked up for a long time. The chalk's been gone over so often that it's thick. There's four bowls put out every night, and there's a new person on washing-up who asked why. They told him. He puts them out himself, now.)"}, null),
            new Lore.Entry("level1", "Even Trade: Terms", new String[]{
                "A thing for a thing.\nWe'll tell you if you're robbing yourself.\nWe'll tell you once.\nNo teeth, no puddle water, nothing out of a KEEP crate, no songs.\n(One song was taken, in the bad winter, for a blanket. We still have it. It's quite good.)"}, null),
            new Lore.Entry("level1", "Even Trade: Ledger", new String[]{
                "In: 4 alloy\nOut: 1 flashlight\nIn: 1 flashlight (\"don't need it, I'm staying\")\nOut: 1 bunk\nIn: 1 wind-up robot, no key\nOut: 6 crackers\nIn: the same man, with the key\nOut: 1 robot. He was so pleased that we've put it down as advertising"}, null),
            new Lore.Entry("level1", "Even Trade: On Winding Down", new String[]{
                "The little robots do a circle and then they stop. The children bring them back to be mended, but nothing's the matter with them. That's as much as they do.\n\n\"It wants to go somewhere,\" says Dov's girl.\n\nI said that it's been round the whole table. She looked at me. She put it on the floor."}, null),
            new Lore.Entry("level1", "Ward Nine: Admissions", new String[]{
                "Hydrolitis (drank a puddle): 6\nHydrolitis (drank a puddle, KNEW BETTER): 5\nWalked into a worker's hammer: 1\nStood under the scaffold: 1, same man\nGarden: 2. One's asking to go home. By that she means the Garden"}, null),
            new Lore.Entry("level1", "Ward Nine: Getting Someone Out of the Garden", new String[]{
                "Don't argue. They aren't hungry, or tired, or sad, and you're going to stand there and be all three.\n\nDon't say that it isn't real. It's real enough.",
                "Take their boots in with you. Put them on for them. Do up the laces. By the second boot they're generally crying, and then you've got them."}, null),
            new Lore.Entry("level1", "The Garden: A Postcard", new String[]{
                "The birds go: up, up, down, and a sort of a trill.\nUp, up, down, and a sort of a trill.\n\nI've been listening for that trill to go another way. I'm in no hurry. I've put my boots somewhere."}, null),
            new Lore.Entry("level1", "The Corridors: String", new String[]{
                "You go through the steel doors under the green light and it's all carpet and little rooms and it's not trying to kill you.\n\nYou think: well, I'll just see round this one.\n\nTake the yarn. I tied mine to the door handle. I followed it back, after, and it led me to a door handle. It was the wrong door.",
                "It was still my knot."}, null),
            new Lore.Entry("level1", "The Corridors: A Small Room", new String[]{
                "It's got a sink in it and a coat hook, and a square of carpet that's a different colour. There's a chair facing the corner.\n\nI've been in three hundred of these. I'm not frightened of any of them. But I've started to say \"Sorry\" when I open the door."}, null),
            new Lore.Entry("level1", "Gild: Crate Song", new String[]{
                "Stand with your back to it, count up to ten,\nWhat wasn't a box is a box now again.\nRations is rations and Parts will be nice,\nBut look in at KEEP and you'll only look twice.\n\n(They sing it on the gantry. The last man in has to go \"Not Yet!\" and hit the rail.)"}, null),
            new Lore.Entry("level1", "Reaching In", new String[]{
                "I'll say this once, to whoever's new. Crouch down. LOOK. Then put your hand in.\n\nI've got a jar on my shelf that I pulled out blind. I'd shaken hands with it before I knew.\n\nIt isn't anything bad. It's full of buttons. But one of them blinked."}, null),
            new Lore.Entry("level1", "Gothic: The Drip", new String[]{
                "There's a drip in the big vault, and it starts about up in the dark where the ribs meet.\n\nI timed it once. You hear it leave. Then you can say your whole name, and where you were born, and your mother's name. And then you hear it land.\n\nPell says a prayer goes in just as well."}, null),
            new Lore.Entry("level1", "The Workers: A Year of Watching", new String[]{
                "Day 1: he took a block out of the pillar, and he hit it, and he put it back.\nDay 100: he took a block out of the pillar, and he hit it, and he put it back.\nDay 365: I took him a cup of tea. I put it down on the plank.",
                "He walked straight through me and I broke my wrist. I'm not cross. When I came back for the cup, it had been hammered flat, and put back exactly where I'd left it."}, null),
            new Lore.Entry("level1", "Smiler: What They Told Me", new String[]{
                "It's not the teeth. You see the teeth and you think, oh, there's a face, I know what a face is up to.\n\nIt stops a long way off. It tips its head. You blink and it's nearer. It's still tipping its head at the same speed, as if it'd never been interrupted.",
                "Put your light on it. It doesn't mind the light. I just mean that you'll want to be holding something."}, null),
            new Lore.Entry("level1", "Lights Out: Who's Who", new String[]{
                "When the tubes go, Lantern Hall calls the names. We go round the whole room in the dark and everyone says \"Here.\"\n\nThere's twenty-six of us.",
                "Last week it got to twenty-seven. It was a nice voice. It said \"Here,\" the same as everybody else. We had the lamps lit in about four seconds, and there were twenty-six of us, and we'd all moved closer to each other."}, null),
            new Lore.Entry("level1", "Heat", new String[]{
                "Fifty degrees. Nobody moves. The Ward goes round with a bucket and dips your hat in it.\n\nHollis has got a theory that it's someone very big who's leaning on the other side of the wall. He says you can feel that it's a shoulder.",
                "It was a nice theory till he said it. Now I can't put my back on that wall."}, null),
            new Lore.Entry("level1", "The Lift", new String[]{
                "It works. I don't know why that's what bothers me.\n\nThere's a button. You press it. It goes *ding*, a good way down, and it comes up to you with all its lights on. There's a mirror in the back and you look dreadful.",
                "Somebody's polished the rail. There's a mat. I've been eight floors down in the dark, and I've met nobody, and somebody's keeping the lift nice."}, null),
            new Lore.Entry("level1", "The Fabled Rooms: Neon", new String[]{
                "It's old, old wood in there. Coloured glass. It smells of candles that went out before I was born.\n\nAnd there's a pink neon sign in it, buzzing, brand new, with the wire going down through a hole someone's drilled ever so neatly. It says ALMOST.\n\nDov wants to know almost what. I want to know who came back."}, null),
            new Lore.Entry("level1", "Note Under a Cloth, Ninth on the Trail", new String[]{
                "Nearly there. You've done nine, there's only two more, and then you'll see a light and it's us.\n\nThere's a tin of peaches behind this pillar. Eat them all. Don't save any. You always want to save some and you don't need to any more.\n\nLook at the *next cloth*. Not your feet."}, null),
            new Lore.Entry("level0", "The Open Part, 1", new String[]{
                "I'd got used to rooms. A room and a doorway and a room. You hate it, but there's always a wall to put your back on.\n\nToday I went through a doorway and there wasn't a next room. It was just floor. It was yellow, and it went on until the lights joined up.",
                "I went back and I had my lunch in the last room. I left the door side of it for later."}, "The Open Part"),
            new Lore.Entry("level0", "The Open Part, 2", new String[]{
                "You see a wall standing by itself, a long way off, and you go to it because it's something. There's nothing behind it. It's a wall for no one.\n\nI've started to give them names. That's Geoffrey. I go from Geoffrey to Pam.",
                "It's ever so quiet. In the rooms there's always a hum. It's got nothing to hum *against* out here."}, "The Open Part"),
            new Lore.Entry("level0", "The Open Part, 3", new String[]{
                "It went dark today. It's a big patch, no lights in it. You can see the lights on the far side like the other side of a lake.\n\nI had to go through it or else go round. I went round. It took me the whole day. When I was halfway I looked across and I saw somebody else going round it, opposite, at the same speed.",
                "I waved. They waved. I hope that they were a person. I hope they're writing down the same thing about me."}, "The Open Part"),
            new Lore.Entry("level0", "The Open Part, 4", new String[]{
                "I found a chair. One chair. There's nothing else for as far as you can see.\n\nI walked round it a few times. I'd not sat on anything but the floor in a week. I didn't sit on it. It was facing where I'd come from.\n\nIt had been watching me come for an hour."}, "The Open Part"),
            new Lore.Entry("level0", "The Open Part, 5", new String[]{
                "I found the chair.\n\nIt isn't another chair. It's got the same scratch. There's Geoffrey, and there's Pam. There's the step up and the step down. I walked straight for three days.\n\nThere's one thing. The first time I hadn't sat on it. The seat's warm."}, "The Open Part"),
            new Lore.Entry("level0", "Unit 9 Stock Card, 1", new String[]{
                "STOCKROOM, no number, so I've called it Unit 9. Concrete floor, thank God. Steel shelves, bent.\n\nBeans 14. Peaches 6. Water 9 (almond). Boxes, various.\n\nSix of the beans are fat. Don't eat the fat ones."}, "Unit 9 Stock Card"),
            new Lore.Entry("level0", "Unit 9 Stock Card, 2", new String[]{
                "Beans 8. Peaches 6. Water 9.\n\nI went out and I came back.\n\nBeans 11. Peaches 7. Water 9.\n\nI've stopped going out. I sat here all day and I watched the gap where a tin ought to go. Nothing.\n\nI sneezed. Beans 12."}, "Unit 9 Stock Card"),
            new Lore.Entry("level0", "Unit 9 Stock Card, 3", new String[]{
                "I put one *back* today. I had two and I only wanted one. I put it on the shelf and I turned it so you could read the label.\n\nIt felt so ordinary that I had to go and stand in the corridor."}, "Unit 9 Stock Card"),
            new Lore.Entry("level0", "Unit 9 Stock Card, 4", new String[]{
                "Someone's been here. There's a tin been put on the shelf with its label facing out, and it isn't one of mine. Mine was peaches.\n\nI've left them the good crackers. I've turned the packet round, so that they'll know it was on purpose."}, "Unit 9 Stock Card"),
            new Lore.Entry("level0", "Supply Boxes: Sizes", new String[]{
                "There's one that you can get under your arm, and there's one that you could sleep in. I've slept in it.\n\nIt's half water and half nothing. Don't tip a big one over on yourself. Yes. I was in there a day and a half.\n\nIf it's already open, it's empty. I still look. You'll still look."}, null),
            new Lore.Entry("level0", "How to Tell If It's Gone Off", new String[]{
                "CAN: is it fat? Put it back.\nBOTTLE: can you see through it? No? Put it back.\nBOX: does it bend? Put it back.\nYOU: are you going to eat it anyway? Sit near a wall."}, null),
            new Lore.Entry("level0", "Wallpaper: The Pointing Kind", new String[]{
                "It's little arrows, that pattern, if you look at it for long enough. They all point up.\n\nI followed one with my finger, right up the wall, standing on a chair, to where it goes behind the trim. And I got my nail under the trim, only a bit.\n\nThey carry on."}, null),
            new Lore.Entry("level0", "Baseboards", new String[]{
                "You notice different things on the floor. There's a gap under the baseboard about as deep as a coin.\n\nI put a coin under. I don't know why. I pushed it right in with my nail.",
                "About four rooms on, on the other side, there was my coin, sticking out, with someone's nail mark next to it, going the other way."}, null),
            new Lore.Entry("level0", "The Hall of Too Many Pillars", new String[]{
                "There's one and then there's another behind it. You can see about three deep and then it's dark.\n\nYou think that you're walking in a straight line because you're going between them. There's always a between. It's all betweens.",
                "I tied my scarf on one. I've passed it four times now. It's a different scarf each time but it's always my knot."}, null),
            new Lore.Entry("level0", "Crawling", new String[]{
                "The ceiling comes down, and you think, it'll come up again. You get down on your knees. Then you're on your front.\n\nIt's carpet above you, too. I hadn't expected that. It's carpet on both sides, with the light coming in at the edges.\n\nI felt like a letter. I kept on going so as to be delivered."}, null),
            new Lore.Entry("level0", "A Hole with a View", new String[]{
                "It's a square hole in the floor that you could lose a house down. There's a rail. It's a good solid rail.\n\nYou look over, and there's the same yellow paper going down, and down, and a light on, four storeys below, over a chair. And somebody's looking up.",
                "They ducked. I ducked. We both came up again at the same time."}, null),
            new Lore.Entry("level0", "Long Corridor", new String[]{
                "I've walked it. It's one corridor, no doors. It goes on for so long that the end of it's just a dot and the dot doesn't grow.\n\nYou get to a place, somewhere in the middle, where it's the same in both directions. I'd been doing up my shoe. I stood up.",
                "I'm still here. If I sit down facing the way that I came, I'll know. I only need to remember which way that was."}, null),
            new Lore.Entry("level0", "The Empty Hall", new String[]{
                "There's no pillars, no walls, nothing, only ceiling, held up on what I'd like to know.\n\nI shouted. It took so long to come back that I'd started on my sandwich.\n\nIt wasn't what I'd shouted. It was near enough. It was what you'd get if you'd described my shout to somebody."}, null),
            new Lore.Entry("level0", "One Switch", new String[]{
                "All the switches are about up to your elbow. Then there's one, now and again, that's up by your ear.\n\nIt isn't for you. That's all. You stand there with your arm up, feeling small, and you think: well, who's it for?\n\nI turned it off. Something went \"Oh,\" in the next room."}, null),
            new Lore.Entry("level0", "Upstairs", new String[]{
                "Don't bother, there's nothing up there. It's darker, and there's less of it, every floor.\n\nOn the fourth floor there was a table. On the fifth, there was the mark on the carpet where a table goes.",
                "On the sixth it was just the carpet. I had the feeling that if there was a seventh, I'd be what was missing."}, null),
            new Lore.Entry("level0", "The Balcony", new String[]{
                "There's a balcony, with a pool at the bottom, a long way down, all blue. The light goes up the walls.\n\nI dropped a cracker in. I waited, and I waited, and there was a tiny little *plip*.\n\nI can't stop going back. It's the only thing in here that's ever answered."}, null),
            new Lore.Entry("level0", "A Slanted Wall", new String[]{
                "All the walls are straight here. They're straight or else they're at a corner. It's all graph paper.\n\nThere's one that isn't. It goes off on a slant for about twenty steps. I put my cheek on it. It's as if someone had been told to draw another straight line, and all they'd wanted was to go home."}, null),
            new Lore.Entry("level0", "The Wall That's Been Torn", new String[]{
                "It isn't a door. It's a wall that something came *out* of. There's paper hanging off it in strips, and the bricks are on this side, all over the carpet.\n\nThere's flour on the floor. It smells of cold.",
                "I looked in. It goes round a corner. If I'd been the one who'd done it, I'd have gone the other way too."}, null),
            new Lore.Entry("level0", "Broadcast, Written Down", new String[]{
                "\"...would the owner of a yellow... please...\"\n(four minutes of nothing)\n\"...thank you. It has been moved.\"\n(someone breathing, quite close)\n\"Is this still on?\""}, null),
            new Lore.Entry("level0", "Waking Up Again", new String[]{
                "I died. I'm fairly sure of it. I remember the teeth.\n\nThen there's carpet under my cheek, and the hum. It's a different room. All my things are gone. I've got my shoes.\n\nThat's twice, now. I lay there and I thought, that's not mercy. That's a lost property office."}, null),
            new Lore.Entry("level0", "I Met Someone", new String[]{
                "He was sitting in a doorway. I sat down on the other side of it. We'd got a wall between us but we could both see the same bit of floor.\n\nWe talked about bread. We talked for hours about what was the best bread. He was from Hull.",
                "I fell asleep. He'd gone in the morning, and he'd left me half a packet of crackers and his good sock. I'd only said it once, about my foot."}, null),
            new Lore.Entry("level0", "For Sale", new String[]{
                "ONE COMPASS. Works perfectly. Points at me.\nONE MAP. I did it myself. It was right on Tuesday.\nONE LEFT SOCK. NOT FOR SALE, it was a present."}, null),
            new Lore.Entry("level0", "A Fair Warning About Chalk", new String[]{
                "I put an arrow at every doorway. Always chest high, always pointing to where I'm *going*.\n\nAfter a week I met my own arrows. That's all right, that happens. But they were at knee height.\n\nI got down on my knees. They were easier to follow from there. I got quite a long way before I thought about it."}, null),
            new Lore.Entry("level0", "Two Papers", new String[]{
                "I walked out of a room with arrows on its walls and into a room with flowers. There's no door between them. There's a doorway, and one side of the post's arrows and the other side's flowers, and they meet in the middle of the wood as neat as you like.\n\nI stood in it with a foot in each. I felt that I ought to have been stamped."}, null),
            new Lore.Entry("level0", "Dinner for Six", new String[]{
                "There's a dining room, just there, off the corridor. It's got an arched fireplace. It's got six chairs, a cloth, and glasses. There's no windows. The carpet stops at the door and starts again as if it's been asked to wait.\n\nI sat at the end. I put my cracker on the plate, and I cut it up.",
                "I said, \"This is lovely.\" It's a habit. My mum brought me up properly. Down at the other end, a chair went back."}, null),
            new Lore.Entry("level0", "The Shed Machine, 1", new String[]{
                "I've built it in the shed. Nine across, it only just fits, I had to take the shelf down. It's rusty plate and copper wire and garden hose, and I'm so proud of it I could be sick.\n\nThe computer's green. It said: NO CORE. I said, \"I *know* that there's no core.\""}, "The Shed Machine"),
            new Lore.Entry("level0", "The Shed Machine, 2", new String[]{
                "It's four needles. Power, field, cooling, alignment. Each one's got a green bit.\n\nYou get one of them in the green and you go to the next, and the first one's wandered off. It's like bathing four cats.",
                "I got all four. I had them for about as long as a breath. It said READY and I got such a fright that I let go."}, "The Shed Machine"),
            new Lore.Entry("level0", "The Shed Machine, 3", new String[]{
                "OPEN.\n\nI'd thought that it'd be bright. It's black. It isn't dark, it's *black*, it's like someone had cut a circle out of the shed. The dust went into it. My hair went towards it.\n\nI held the needles till my hands shook. I didn't go in. I only wanted to say good evening."}, "The Shed Machine"),
            new Lore.Entry("level0", "The Shed Machine, 4", new String[]{
                "There's nobody to mind it for me, so I set the timer. Thirty seconds, it said, STAY WITH IT. I put it down to twenty.\n\nI'm on a yellow carpet. I can see the back of the hole and it's black from this side as well. I've got my pencil. I'm writing this down so that I can say I did it.\n\nI ought to"}, "The Shed Machine"),
            new Lore.Entry("level0", "The Shed Machine, 5", new String[]{
                "Twenty seconds is not as long as you'd think.\n\nSo. It's shut. That's what it's for. It'd have been worse if it hadn't.",
                "There'll be a way. I built a door in a shed out of a hosepipe. If you find this, and you've got one of your own, and it's to here, would you come through with a chair, and shout \"Shed!\"?"}, "The Shed Machine"),
            new Lore.Entry("level0", "Read This Before You Press Start", new String[]{
                "1. FUEL in the generator. Yes, now.\n2. WATER in the pump. Yes, now.\n3. Where are you standing? Stand further back.\n4. Needles into the green, all four.\n5. OPEN.\n6. Is anybody staying at the computer? If the answer is no, TIMER.",
                "7. It'll bring you back only as long as it's open. That's the whole of the rule. All of the others are politeness."}, null),
            new Lore.Entry("level0", "Needles, a Love Poem", new String[]{
                "Power runs down and Field runs away,\nCooling gets thirsty, Alignment will stray.\nPush at the one and the other three slide,\nAnd there's something quite large on the opposite side."}, null),
            new Lore.Entry("level0", "Amber", new String[]{
                "AMBER means that something's drifting. Look at it and fix it.\nRED means you've been looking at the hole instead of at the needles.\nTHE SIREN means go.\n\nNot \"go and see\". Not \"go and save the core\". Seven seconds. I've got nine fingers and that's what the tenth one would tell you."}, null),
            new Lore.Entry("level0", "After the Bang", new String[]{
                "We lost the wall. We lost the workbench, the window, and Barry's coat with his keys in it. The chest was fine. It didn't have a mark on it.\n\nAnd in the middle of it all there's the ring with its top burnt off, and the hole's *still there*. There's nothing holding it. It's got wider at the edges, like a mouth.",
                "We were just looking at it. Then there was a hand on the rim."}, null),
            new Lore.Entry("level0", "How We Shut It", new String[]{
                "Copper in the magnets, three each. Six in the core. You do it with your back to the thing. You can hear them coming through while you're looking for the spanner.\n\nThen you've got to start it up. You've got to sit there with it open behind you, and get four needles into the green, and *keep* them there.",
                "Jo did the needles. The rest of us did the door with a shovel. She never looked round. She said, \"Sealed,\" and she put her head down on the keys."}, null),
            new Lore.Entry("level0", "Steel", new String[]{
                "We've got the steel one going. It's got yellow stripes on. It's got a desktop with windows and a little hourglass.\n\nIt drifts slower. You could nearly drink a cup of tea. It'll do two more places and one of them's got a pool.",
                "I miss the green screen, though. The green one never asked me if I was sure."}, null),
            new Lore.Entry("level0", "Precision", new String[]{
                "It's thin white lights, and it doesn't make any noise. It lists all the places that I've ever been to. It's got them in order.\n\nI scrolled down. There was one that I didn't remember.\n\nI looked at the date. I've got the scar from that week. I never knew what it was from."}, null),
            new Lore.Entry("level0", "Research: What It Likes", new String[]{
                "It wants you to go through, and it wants you to bring something back. It isn't fussy. I've given it a tile, a tin, and a bit of a car.\n\nYou put the thing up to the screen. The bar goes along. It says THANK YOU, NEW SAMPLE.",
                "I gave it the same tin again. It said nothing. It's got better manners than me."}, null),
            new Lore.Entry("level0", "Sums", new String[]{
                "It's twelve to one. You go twelve steps out here and you've gone one in there.\n\nSo if you build it at your house, and go in, and go for a walk, and build one there, you'll come out in someone else's field.\n\nI came out in Doncaster. I don't recommend it as a way of getting to Doncaster."}, null),
            new Lore.Entry("level0", "One in Twenty", new String[]{
                "That's what's on the wall of the lab over the scrap machine, in marker pen. ONE IN TWENTY.\n\nI asked what is? He said, \"When it says Level 0 and it isn't.\"\n\nI said, what is it, then? He was putting his coat on. He said, \"I've done nineteen.\""}, null),
            new Lore.Entry("level0", "Memo: Old Equipment", new String[]{
                "The old machine's been withdrawn. It looks as though it's running. It's *off*. There was a flicker on it that several people have walked into, and all they got was the wall behind.\n\nPlease break it up for parts. Each piece will get you a new one.",
                "Do keep the computer. It still plays tapes, and Accounts are fond of it."}, null),
            new Lore.Entry("level0", "Laboratory 4: Whiteboard", new String[]{
                "FIELD ↑ → hole ↑\nhole ↑ → strain ↑\nstrain ↑ → (somebody's drawn a house, and an arrow, and no house)\n\nDO NOT PULL THE SWITCH WHILE IT'S OPEN. CLOSE IT **THEN** PULL THE SWITCH.\n\n(in another colour:) sorry"}, null),
            new Lore.Entry("level0", "Laboratory 4: The Next Day", new String[]{
                "The board's still here. The rest of the room's a sort of bowl.\n\nI sat on the edge and I had my lunch. You could see right through into next door, and through that into the next. They'd got their lights on.",
                "There's one mug. It was on top of a filing cabinet. It's got WORLD'S BEST on it, and after that it's just white."}, null),
            new Lore.Entry("level0", "Overheard Through the Hole", new String[]{
                "It doesn't let light through. It lets a bit of sound through, if you're close, and if you've stopped being sensible.\n\nI heard a tap dripping. I heard a long corridor. I heard somebody say, quite cross, \"Well it was *here* yesterday.\"\n\nIt was my own voice. I've not been there yet."}, null),
            new Lore.Entry("level0", "Left on a Generator", new String[]{
                "This one works. The pump's full. There's coal in it for about an hour.\n\nWe're not coming back for it. We got who we came for.\n\nIf you're lost, then it's yours. Set the timer, stand up straight, and go through with your eyes open. It's horrible for about a second. And then there's weather."}, null),
            new Lore.Entry("level0", "Shed!", new String[]{
                "I heard someone shouting \"SHED!\"\n\nI thought I'd gone mad. I ran at it. There was a lady with a kitchen chair under her arm, standing in front of a round black hole, looking absolutely furious.\n\nShe said, \"Are you him?\" I said no. I'm a dentist. She said, \"Well, get in anyway.\"",
                "She's still looking. If you're him: she comes on Sundays."}, null),
            new Lore.Entry("collective", "One Cup Too Many", new String[]{
                "A bedroom, all in concrete. Bed, lamp, wardrobe, a pair of slippers. You can see the grain of the boards it was cast in, running through the pillow.\n\nThe slippers were in the right place. Nobody ever puts them in the right place.",
                "The next one along was a kitchen, and that had colour in it. Real curtains. A real kettle.\n\nFive cups on the hooks, and we were always four. I've been trying to remember whose the green one is."}, null),
            new Lore.Entry("collective", "Flat 31", new String[]{
                "A courtyard with a wall of flats round it, five galleries high, and a square of white sky at the top.\n\nMost of the doors are only drawn on. You can feel the join with a fingernail. Thirty-one was a door.",
                "Inside: a hall, a front room, a lit window. I stood at the window to see what they see.\n\nAcross the yard, on the same floor, somebody was standing at theirs. When I waved they were already waving."}, null),
            new Lore.Entry("collective", "Notice To Residents", new String[]{
                "RESIDENTS ARE REMINDED that the galleries must be kept clear at all times.\n\nRESIDENTS ARE REMINDED that washing is not to be hung on the court side.",
                "RESIDENTS ARE THANKED for their patience.\n\nRESIDENTS WILL BE ALONG SHORTLY."}, null),
            new Lore.Entry("collective", "Fitter's Report", new String[]{
                "Asked to look at the turbines. Four of them, cast, very handsome work. No shafts. No bearings. No way in.\n\nEvery bolt head is there and not one of them is a bolt.",
                "Told the chief there's nothing in this hall that could ever have turned.\n\nHe asked me what I'd been leaning on, then, to steady myself. I'd rather not go back and check."}, null),
            new Lore.Entry("collective", "Shelf Mark 0", new String[]{
                "An archive. Shelves up into the dark, with ladders, and walkways between, and every shelf full of files.\n\nI pulled one down. It was one solid piece with the shelf. So was the next. I must have tried two hundred.",
                "The two hundred and somethingth came away in my hand.\n\nOne sheet in it. It said: pulls them down one at a time, starting from the left."}, null),
            new Lore.Entry("collective", "Row F", new String[]{
                "There's an auditorium. Raked seats, a stage, a lectern, no curtain. Everything points at the stage.\n\nI sat in row F for a rest. It's the only soft light for a mile.",
                "You know how you can tell a room is full with your eyes shut?\n\nI kept them shut. After a while there was a sort of settling, all along the rows, like when the lights go down. I left by the aisle. I said excuse me the whole way."}, null),
            new Lore.Entry("collective", "Behind You", new String[]{
                "SURVEY NOTE 58. We came in by a door on the north side. We had lunch. There is no door on the north side.\n\nThere is a very good wall there. The boards have left their marks on it. It's cold, and a little damp.",
                "Lister sat and watched the south door for six hours, to see it happen. Nothing happened to it at all.\n\nThere's a new corridor behind where he was sitting."}, null),
            new Lore.Entry("collective", "On The Matter Of Noise", new String[]{
                "You'll hear work going on. Hammering, mostly. A slab being dragged. Something wet going down a chute.\n\nIt's always a few halls away. Walk towards it and it's a few halls away.",
                "I found where it had been, once. A little trowel mark in the corner, very neat, where the wall met the floor.\n\nIt was at the height you'd work at if you were lying down."}, null),
            new Lore.Entry("collective", "The Other Lamp", new String[]{
                "We put a lamp down the grate on a line. That was the survey's lamp, number four, with the dent.\n\nThere was already one down there. I know how that sounds. There were two lights, side by side.",
                "We only brought the one line. When we pulled, the other light went up as well.\n\nIt went up a different way."}, null),
            new Lore.Entry("collective", "Long Ladder", new String[]{
                "Counted the rungs. Gave up at three hundred. It smells of swimming the higher you get.\n\nThere's no shame in resting on a ladder. Hook an arm through. Don't look at the lamp.",
                "At the top there's a lid with holes in it, and light coming through the holes, moving, the way it does on a ceiling over water.\n\nI could hear nobody at all. It was the best thing I ever heard."}, null),
            new Lore.Entry("collective", "Count The Chairs", new String[]{
                "A tip, from someone who's been here longer than you.\n\nWhen you come into a room, count the chairs. Count the lamps. When you leave, do it again.",
                "If there's one fewer, it's all right, the place has tidied up.\n\nIf there's one more, don't turn your back on it, and don't sit down."}, null),
            new Lore.Entry("collective", "Survey Note: Up", new String[]{
                "SURVEY NOTE 61. For whoever has this next. The chalk arrows are ours and they are good. Follow those.\n\nThey go to a stair, and the stair goes to a steel door. We've had the door open. There was carpet.",
                "A cross means don't bother. We walked every one of those so that you needn't.\n\nThere are more crosses than we drew. They have been right so far."}, null),
            new Lore.Entry("potholes", "Permit To Dig", new String[]{
                "PERMIT TO DIG, one trench. Purpose of works: TO FIND THE BOTTOM.\n\nValid for one shift.",
                "Shift extended.\n\nShift extended.\n\nShift extended.\n\n(Every line has the same signature. It gets neater.)"}, null),
            new Lore.Entry("potholes", "Toolbox Talk", new String[]{
                "1. Hard hats past the barrier.\n2. If the road creaks, don't stop to listen to it. Everybody stops to listen to it.\n3. Cones go where the ground is good, NOT where it's bad. We haven't got enough for where it's bad."}, null),
            new Lore.Entry("potholes", "Plant Hire", new String[]{
                "One digger, one roller, two lighting towers. On hire from Monday.\n\nHire firm rang to ask when they can have the digger back. Told them we've not finished the hole.",
                "They said nobody there remembers sending a digger.\n\nIt's a good digger. The seat was already warm."}, null),
            new Lore.Entry("potholes", "Up To The Knee", new String[]{
                "Black water, dead flat, as far as the lamps go. It comes to the knee.\n\nI found that out by walking. I found out where it doesn't come to the knee the same way.",
                "Take a pole. Push it in ahead of you, every step. When it doesn't hit anything, don't lean over to look."}, null),
            new Lore.Entry("potholes", "Whose Car", new String[]{
                "There's a red car on its roof down the hole by the third pillar. Keys in it. Radio wouldn't work.\n\nThere was a shopping list on the seat, and the first thing on it was a new tyre, front left.",
                "I went round to look.\n\nFront left's fine. It's all the others."}, null),
            new Lore.Entry("potholes", "Going Down The Big One", new String[]{
                "There's a ledge. It goes round and round the inside like the peel off an apple. We took it slowly and it took us most of a day's candles.\n\nAt the bottom is a street. Pavement, bricks, a no entry sign.",
                "Somebody had parked. I mean properly. In between the lines."}, null),
            new Lore.Entry("potholes", "The Road Under The Road", new String[]{
                "Cobbles. Older than anything on top, and better laid.\n\nThe lamps are lit down here. I've followed the cable for an hour and it doesn't come from anywhere, it's just always a bit further along.",
                "Beach says it isn't an older road at all.\n\nHe says it's this one, and the one upstairs is what they're going to build."}, null),
            new Lore.Entry("potholes", "Drain Survey, Sheet 9", new String[]{
                "Bore: sound. Flow: slight. Falls to the north.\n\nSheets 1 to 8 also fall to the north. So does the sheet we did coming back."}, null),
            new Lore.Entry("potholes", "How Deep Do They Go", new String[]{
                "We'd only ever measured the obelisks upwards.\n\nThis one is thirty-one blocks tall. We followed it down through a drain, a cave and somebody's road, and it was still going, and it was getting wider.",
                "You'd call that a root, if it was anything else."}, null),
            new Lore.Entry("potholes", "Four Flights", new String[]{
                "Up the stair. Four flights and a turn, four flights and a turn. I scratched a line on the wall so I'd know.\n\nPassed the line. Passed the line. Passed the line.",
                "Coming down took no time at all.\n\nThere are two lines now. The other one is higher up, and I couldn't have reached it."}, null),
            new Lore.Entry("potholes", "It's A Model", new String[]{
                "The top floor has the whole lot in it, on a table with no table. Little pillars. Little lamps, lit. Holes the size of a penny.\n\nI found the obelisk. It's got its door open. There's a light on, on the top floor.",
                "I didn't get down to look in. I want that written down somewhere."}, null),
            new Lore.Entry("potholes", "Timetable", new String[]{
                "A bus shelter. Indoors, three floors up, in a room that hasn't got a door wide enough for a bench.\n\nThe timetable's been rained on. You can make out a 4 and the word EXCEPT.",
                "Waited till ten past. You do, don't you."}, null),
            new Lore.Entry("potholes", "Bucket", new String[]{
                "It rains in the third room up. Only in there. I put my bucket down and it was full by morning, clean as anything.\n\nThe bucket after that had sand in it, and the next was full of lamplight. I've stopped putting the bucket down."}, null),
            new Lore.Entry("potholes", "What The Lamps Know", new String[]{
                "Forget the noise. By the time you can hear it you've wasted half of what you had.\n\nWatch the lamps. Furthest first. They aren't breaking, they're being careful.",
                "They come back on after. All of them, one at a time, like people looking round a door."}, null),
            new Lore.Entry("potholes", "Glass With Sand In It", new String[]{
                "It isn't an hourglass. The sand lies against one side, and it'll do that whichever way up you hold it.\n\nIt leans toward where the weather is. When it lies flat you've got time for a sandwich."}, null),
            new Lore.Entry("potholes", "Cone, One", new String[]{
                "Folds flat. Goes in a coat pocket. Weighs about what you'd think.\n\nI set it down and the creaking stopped in the middle of a creak.",
                "Slept next to it four nights. On the fifth I needed it further up the road, so I folded it, and I heard the whole street breathe in."}, null));
    }
}
