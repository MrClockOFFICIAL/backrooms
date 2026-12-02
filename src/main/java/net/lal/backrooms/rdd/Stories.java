package net.lal.backrooms.rdd;

import java.util.List;

/**
 * The stories and the rest of the papers (written in tools/stories_*.py, made into this by tools/make_stories.py: edit those,
 * not this): six serial stories found a part at a time across the levels, the Department of Spatial Research's hidden history,
 * Momo's story (nobody agrees), and more about every level.
 */
final class Stories {
    private Stories() {}

    static List<Lore.Entry> all() {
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
                "Green hills. Little houses on top of every hill like a child drew them. A sky so blue it hurts. I cried when I came through the mint door. I thought I was home.\n\nThere's a siren pole by the fountain. At dusk it plays a tune, like an ice cream van. Then it stops playing a tune and just wails.",
                "The people who live here aren't people. They're cartoons. Rubber arms, white gloves, faces that jump between drawings. In the day they don't exist. At night they come out of the cellars and look for anyone who's outside.",
                "I spent the night in a bathtub with the door locked, listening to them giggle on the lawn. In the morning there were glove prints all over the window."}, "Ruth's Diary"),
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
                "DESIGNATION: MOTION (formerly LEVEL 94)\n\nReached through mint-green doors that appear in Level 0's walls. A bright, hilly, hand-made world, like a toy town, with houses on every hill and a castle on a cone.\n\nBy day: safe. Almond water in the fountain. Milk vans with their keys in.",
                "By night: the Animations. Rubber-hose cartoon figures that move in stop-motion, as if a few frames were missing. They wander and giggle until they see you.\n\nRule: be inside before the dusk siren stops playing its tune. The tune is a warning. The wail after it is not."}, null),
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
            new Lore.Entry("fisher_mill", "Fisher's Flour Mill: A History", new String[]{
                "A brass plate by the mill's main stair: FISHER & SONS ROLLER MILL, EST. 1891.\n\nTen floors. Roller mills, purifiers, sifters, packing, bins, the drive floor at the top with its great wheels and belts.",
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
                "Pinned to the noticeboard outside the fountain plaza:\n\n1. The siren plays a happy tune at dusk. Go inside.\n2. When the tune stops and the wail starts, lock the door.\n3. Do not answer the door at night, even if it knocks politely.",
                "4. The milk vans have keys in them. Bring the van back.\n5. The castle is open to visitors by day. Take the rope ladder up the cone. Do not stay for dinner.\n6. Animations cannot climb stairs quickly. They try. Bedrooms are upstairs for a reason."}, null),
            new Lore.Entry("motion", "The Castle on the Cone", new String[]{
                "At the centre of Motion there's a cone of rock with a castle on top. You reach it by a rope ladder.\n\nInside: a throne room, a great hall with long tables laid for a feast nobody eats.",
                "The feast is plastic. Everything in the castle is plastic, or painted wood, like a stage set.\n\nBut the chair at the head of the table is warm. And there's a name card at every place setting. They're names of people I've met in the backrooms. One of them is mine."}, null),
            new Lore.Entry("motion", "Cellars in the Hills", new String[]{
                "Some of the hills in Motion have doors in their sides. Wooden doors, round tops, like a hobbit house.\n\nBehind them: cellars. Preserves on shelves, barrels, a cold stone smell.",
                "This is where the Animations go in the day. Not every cellar. You can tell the ones they use: the jars are all empty and the floor is covered in white glove prints.\n\nThe cellars they don't use are the safest places in Motion at night. Nobody knows why they don't use them. Maybe something else does."}, null),
            new Lore.Entry("collective", "The Plaza", new String[]{
                "Up the long stairs in the Collective, past the void, there's a plaza under an actual sky. Grey, flat, no sun, but a sky.\n\nTowers stand around it like drums on stalks. In the middle, a round pit, steps spiralling down to a grate.",
                "I lowered a lamp into the grate on a rope. Forty metres, sixty, eighty. The rope ran out. The lamp was still lit, far down, swinging.\n\nThen the lamp stopped swinging. Something below had taken hold of it, very gently, the way you'd take a cup somebody offered you."}, null),
            new Lore.Entry("camp", "How to Make a Camp", new String[]{
                "Pick a dead end. One way in is better than two.\n\nTripwire across the way in, with cans on it. A sleeping bag, a stash box, a light that doesn't need power: ember lamps, glow sticks, candles.",
                "Leave a note for the next person. Every camp in the backrooms has a note in it. That's the real rule. The tripwires are for the things. The notes are for us.\n\nWe're all walking the same halls. Somebody has to leave the lights on."}, null));
    }
}
