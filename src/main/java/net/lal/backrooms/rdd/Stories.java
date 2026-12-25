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
                "FISHER & SONS. ROLLING FLOOR, 2ND SHIFT.\n\nRolls checked 6:00, 8:00, 10:00. Grind steady. Hands: 11 present, 11 working. Flour 41 sacks.",
                "Rolls checked 12:00. Grind steady. Hands: 12 present.\n\n(There is no twelfth name in the hand column. The twelve is written large and sure, in a different ink.)"}, null),
            new Lore.Entry("fisher_mill", "Boiler Room Notes", new String[]{
                "The boiler is cold and has been for decades, but the gauge reads 90 pounds. I rapped the glass. It dropped to nothing, then climbed back.\n\nThere's a handwritten tag on the valve: DO NOT RELIEVE. HE IS ASLEEP.",
                "I didn't relieve it. I don't know who \"he\" is and I don't think it's a person.\n\nIf you hear the boiler tick, as if cooling, tiptoe. It's a way of breathing out."}, null),
            new Lore.Entry("fisher_mill", "Roller Maintenance", new String[]{
                "MAINTENANCE CARD: ROLLER STAND 14\n\nAdjust gap weekly. Oil bearings. Check for foreign matter between rolls.",
                "Foreign matter this week: one button, one tooth, a child's mitten, a wedding ring, flour.\n\nThe rolls were still turning, softly, and they didn't have a motor. We put the items in an envelope and left it."}, null),
            new Lore.Entry("fisher_mill", "The Sifter Floor", new String[]{
                "The sifters are tall wooden boxes on the fifth floor, hanging from the ceiling on rods. They sway, a little, on their own.\n\nIn each of them, a sieve of silk. And in each sieve, a very fine, very white powder that isn't flour.",
                "It doesn't smell. It doesn't taste of anything. It piles up in a corner as if from a long time of sifting, and the corner has a footprint in it.\n\nA child's. Walking toward the sifter."}, null),
            new Lore.Entry("fisher_mill", "Canteen Menu", new String[]{
                "FISHER & SONS WORKS CANTEEN, WEEK OF 3RD\n\nMon: bread, dripping, tea. Tue: bread, cheese, tea. Wed: bread, tea.",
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
            new Lore.Entry("collective", "The Mine", new String[]{
                "Low rock tunnels, timber-propped, almost lightless. The props are old and silvered, but the ends are still green and sappy.\n\nThe mine is the oldest-looking part and the newest-made. The rock has been cut, and the cuts are still wet.",
                "In the roof of a gallery there's a bright seam of something, running away, and a tiny pick, left in the wall.\n\nThe handle was warm. I think someone had just gone round the corner."}, null),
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
            new Lore.Entry("lattice", "Notes on the Den", new String[]{
                "Twelve across, hollow, a beam with its inside taken out. Nobody dug it. There are no spoil heaps, no tool marks, no dust. It is hollow the way a held breath is hollow.\n\nTables, and what is on them. A bowl. Bones that are too clean. Somebody has been keeping house here, and it was not him: his hands are not made for bowls.",
                "The cage is at the far end, in the wall of an obelisk, which I do not understand. The obelisk is the cage. The bars are what we were allowed.\n\nI did not go close. I counted the tentacles from the door and stopped at two, and he moved, and I stopped counting."}, null),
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
            new Lore.Entry("clock", "Crossing Report 1: The Crack", new String[]{
                "DSR FIELD REPORT. Crossing 1.\nSubject stepped into a black crack in a wall and came out under a white sky.\n\nGround: green. Not our green. Too even, like paint on a toy. Houses in rows. Streetlamps lit in full daylight.",
                "Contact: within four minutes. A round figure on two thin legs, a bar on a stem above it. It looked at me for a long moment and said, in a perfectly ordinary voice, \"You are late.\"\n\nI have no idea what I was late for. It seemed to think the matter was settled."}, null),
            new Lore.Entry("clock", "I Was Not Alone Here", new String[]{
                "Day one, I think. There is no night that I could swear to.\n\nI came through a crack and I expected something to come for me. Nothing did. A round thing in a police cap walked past me on the sidewalk and nodded, like you nod to a neighbor.",
                "I have been standing in this street for an hour trying to decide what is wrong with it.\n\nNothing is wrong with it. That is what is wrong with it. Everyone is exactly where they should be, and I am the only thing out of place."}, null),
            new Lore.Entry("clock", "DSR Field Note: The Clockwork Suburbs", new String[]{
                "DEPARTMENT OF SPATIAL RESEARCH\nField Note: the Clock Dimension.\n\nNot a level. A place with an economy. About 23 blocks in every direction, laid out in squares, bounded by open grass that goes nowhere useful.",
                "Inhabitants: round, thin-legged, a bar on a stem. Pleasant, literal, and forever busy. They keep a calendar. They keep a law.\n\nRecommendation: do not harm any of them. See the Law, below. The Law has a holding cell."}, null),
            new Lore.Entry("clock", "DSR Field Note: Population", new String[]{
                "DSR Field Note: head count.\n\nI counted forty in the main street and gave up. They go indoors at night and the streets empty out.\n\nThey do not seem to be born. I asked a cashier where the young ones were kept. It said, \"The Union places us. We are placed.\"",
                "The word \"placed\" comes up every time. Nobody here arrived; everyone was placed. Nobody I asked could tell me by whom, or from where. Only that it was a good posting."}, null),
            new Lore.Entry("clock", "A Visitor's Day One", new String[]{
                "I walked the whole town in about forty minutes, and the whole day was forty minutes.\n\nI do not know how to say this: a chime sounded from the tall building and every one of them looked up at the same time, then went on with what they were doing.",
                "Slept in a house with the door unlocked. The family inside did not mind. The mother set a bowl on the table for me and did not ask my name. The bowl was empty. I think it was a courtesy."}, null),
            new Lore.Entry("clock", "A Visitor's Day Three", new String[]{
                "Day three. They are starting to ask me things.\n\n\"What is it like, where you are from?\" I said it had no hours. The cashier set its hands down on the counter and said, very gently, that it did not think that could be true.",
                "I tried to explain a place with no clocks. It listened for a long while. Then it asked me, kindly, who winds me."}, null),
            new Lore.Entry("clock", "Do Not Hurt Them", new String[]{
                "A WARNING, to whoever comes through after me.\n\nDo not hit one. I know you will want to. They are slow to fear and they look like toys. Do not.",
                "I struck one on my second day, to see if it was hollow. The street emptied in seconds, and every door shut at once. Within the hour the police had found me.\n\nThey are not hollow. It looked at me the whole time it was falling."}, null),
            new Lore.Entry("clock", "Taken to the Holding Cell", new String[]{
                "They took me into a white building with an iron door. A police officer stood very still in front of me and said, \"Please wait here,\" and the cell door closed.\n\nIt was not cruel. They gave me a blanket. They brought a tray.",
                "I waited. Hours went by, whatever hours are here. Then a different officer opened the door and handed me my things, folded, and said, \"You are released.\"\n\nI asked what I had been guilty of. It said, \"Nothing now.\""}, null),
            new Lore.Entry("clock", "DSR Memo: The Union", new String[]{
                "DSR MEMO. Re: \"the Union\".\n\nEvery inhabitant refers to an authority called the Clock Co Union. It placed them. It sets the hours. It collects parts.\n\nNobody has seen it. Nobody has asked to. Asked what it is, a postal worker said, \"It is how things go on.\"",
                "We have found no building that could house it. We have found no one who has been to it, or who would say they wished to. Treat it as real until shown otherwise."}, null),
            new Lore.Entry("clock", "The Bunker Door", new String[]{
                "Under the military base there is a locked iron door, and behind it a room that is not on any plan I have seen.\n\nI did not get in. One in four soldiers carries a key, but you do not ask one for it.",
                "I asked a soldier what was behind the door. It said, \"The things we do not need to look at.\" Then it saluted, which I took for a dismissal."}, null),
            new Lore.Entry("clock", "DSR Field Note: The Brass Ring", new String[]{
                "DSR Field Note: unconfirmed.\n\nThree separate inhabitants described a ring of brass, five blocks wide, that was \"put away\" by the Union. A cashier called it \"the way home that is not ours.\"",
                "None had used it. None had touched it. It is, they say, a thing you build, not a thing you find. Parts from the stopped. Power from the research hall.\n\nIf it exists, it faces outward: not to where they came from, but to where we did. Do not build it."}, null),
            new Lore.Entry("clock", "Memoir of a Cashier: Hours One to Forty", new String[]{
                "I was placed at the market the same hour I was wound. There was a till. There was a customer. I knew what to do.\n\nThis is the whole of my memoir, and it is enough: I have rung up every sale, and not one was wrong.",
                "The customers are not always friendly. Some do not look at me. I do not mind.\n\nAt the end of the day I count the coins twice and I go home. The count is always right. I find that very restful."}, null),
            new Lore.Entry("clock", "Memoir of a Postal Worker", new String[]{
                "They told me the mail would never stop. It has not.\n\nThe letters come in on the hour and go out on the hour. Half are addressed to people who have not lived here for many days. I deliver those too.",
                "Once I delivered a letter to a house that had no one in it. It sat in the box for six hours. In the seventh a hand reached out and took it, and I did not see whose.\n\nI did not look. It is not my business to look."}, null),
            new Lore.Entry("clock", "Memoir: The Placement", new String[]{
                "I woke in a house that was already mine. A key was on the table. A hat hung on the hook, a police cap, and I knew I was a policeman.\n\nNo one had told me. I think that is how it works.",
                "My neighbor was placed the same hour. We never spoke of it. In the evening we sat on the step and looked at the street, and the lamps came on. We did not ask who had lit them.\n\nThe Union sent us, our neighbor said. I said that sounded right."}, null),
            new Lore.Entry("clock", "Memoir of a Teacher", new String[]{
                "The children do not remember being wound. I do not tell them. It would only trouble them.\n\nI teach them hours, and the names of the days, and how to wind a spring. We do not teach what is outside the town. There is nothing to teach.",
                "A child once asked me what was past the grass. I said, \"More grass.\" She said, \"And then?\"\n\nI told her I did not know. It was the first time I had said so in front of the class. She wrote it down."}, null),
            new Lore.Entry("clock", "Memoir of a Firefighter, Retired", new String[]{
                "In all my posting there was one fire. It was in the second house on Maple, at hour twenty-three, and nobody was in it.\n\nWe put it out in nine minutes. The captain said it was a very good fire. I have never forgotten that.",
                "I retired the next day, though no one retires here. I simply stood in the engine house and did not move for some hours, and they let me.\n\nI am told I was missed. I do not know by whom."}, null),
            new Lore.Entry("clock", "Memoir of a Medic", new String[]{
                "We heal the ones who are cracked and the ones whose springs have run down. We cannot heal the stopped.\n\nWhen one is stopped we take the parts, as the Union asks, and we put the rest in the ground. I say a word over each. I do not know whose word it is.",
                "The worst day was when a Late One came through the hospital door, bleeding. We had never seen that. It had a different color inside.\n\nWe dressed the wound. It said thank you. It was the strangest thing I ever heard said."}, null),
            new Lore.Entry("clock", "Memoir of a Cook", new String[]{
                "There are twelve dishes. I have made each of them eight thousand times.\n\nDo not mistake me. I do not tire of them. A soup is a soup. It cannot be better than itself.",
                "Once, a stranger asked for a thing I had never made. It described it with its hands. I tried.\n\nIt was not good. The stranger ate all of it and wept, and then left a coin. I keep the coin in my apron. I do not know what it was for."}, null),
            new Lore.Entry("clock", "Memoir of a Librarian", new String[]{
                "The library has four thousand books and none were written here.\n\nWe lend them. They come back. We shelve them. I read them in the hours between, and I have never found one that was about us.",
                "I have found three that were about stranger places. One mentioned a \"sky that is not white.\" One mentioned a \"sea.\" One mentioned something it called a \"Momo,\" which I did not understand, and I put it back very carefully."}, null),
            new Lore.Entry("clock", "Memoir: What My Mother Told Me", new String[]{
                "I did not have a mother. I want that understood. But the woman who ran the school told me, when I was newly wound, a story she said she had been told.\n\nOnce, she said, we were in a place with no hours, and the Union saw us, and found us work.",
                "I asked if that was a good thing. She said that was the wrong question. She said the right question was whether we would have liked the other place.\n\nI thought about that for a very long time. I still do not have an answer."}, null),
            new Lore.Entry("clock", "Memoir of a Soldier", new String[]{
                "There are no wars here. There are walls, and I stand at them.\n\nI was told to watch the gate. I watch the gate. I have not been told what comes through it, so I watch for everything.",
                "In my four hundredth hour a Late One crossed the fence. I sounded the bell. It stopped and looked at me, and I raised the rifle, and it did not run.\n\nI did not fire. I do not know why. I have written it in the log as a lapse."}, null),
            new Lore.Entry("clock", "Memoir of a Police Officer", new String[]{
                "I have arrested eleven of the Late and none of my own.\n\nIt is not that we are better behaved. It is that when one of us is angry it goes quiet and stands in a corner until it passes.",
                "The Late ones are not like that. They shout. They swing. They run toward the very things we run away from.\n\nI do not dislike them for it. It is merely that they make the town louder, and the town had been so quiet before."}, null),
            new Lore.Entry("clock", "Memoir of a Lamp Keeper", new String[]{
                "I light the lamps at hour nineteen and I put them out at hour six. Two hundred and four lamps. I know them by the sound of their glass.\n\nThe lamp on the corner of Third is the loneliest. It hums a note the others do not.",
                "Some days, the lamps burn in the middle of the day with no one's hand on them. The Union says it is a fault.\n\nI do not believe it is a fault. I believe something is trying to be seen."}, null),
            new Lore.Entry("clock", "Memoir: The Day the Lights All Came On", new String[]{
                "It was hour fourteen. Every house on Maple lit up at once, every window, every lamp, to the cellars.\n\nNobody had touched a switch. Nobody spoke. We stood on the sidewalk and looked at the houses looking back.",
                "It lasted nine minutes. Then it was over, and the lights went out in the same order they had come, as if something had walked down the street and switched them off one by one.\n\nWe went back to our posts. By evening we had stopped talking about it."}, null),
            new Lore.Entry("clock", "Memoir of a Builder", new String[]{
                "I raise the houses. I have raised four hundred.\n\nThey are always finished by the next hour. I put in the last nail and turn around and there is a family at the door with a key.",
                "I asked the foreman where the lumber came from. He pointed at the ground. I asked where the families came from. He pointed at the sky.\n\nWe went back to work. It was very good work. I would not change a nail."}, null),
            new Lore.Entry("clock", "Shopping List", new String[]{
                "bread (the plain)\nfour eggs\none spool of thread, grey\na new spring for the kitchen clock\nthe good salt\n\nand, if there is any, something to read that is not about us"}, null),
            new Lore.Entry("clock", "School Note to Parents", new String[]{
                "To the parents of Class 3:\n\nPlease wind your child's spring at hour six, not hour seven. Several have run down in the second lesson.",
                "Also: the children have begun drawing a round figure with a thin line above it. They say it is \"the one who stands at the end of the road.\" Please do not worry. We have asked them to stop."}, null),
            new Lore.Entry("clock", "Note on the Fridge", new String[]{
                "We are out of milk. I have gone to the market.\n\nIf the lights come on all at once, do not go outside. Stay by the stove.\n\nIf someone knocks and it is not a neighbor, do not answer.\n\nBack at hour eleven."}, null),
            new Lore.Entry("clock", "Posted Work Schedule", new String[]{
                "MARKET. Week of the Fourth Chime.\n\nHours 7-12: till (Dessa)\nHours 12-17: stock (Pell)\nHours 17-19: sweep (Whoever is free)\nHour 19: lamps. Close.\n\nNote: if a Late One asks for credit, give it. Do not record it."}, null),
            new Lore.Entry("clock", "Ledger Page", new String[]{
                "Sold: 14 loaves, 6 jars, 1 hat.\nTaken: 2 coins by a Late One, who asked after.\nBorrowed: 1 lamp (from the corner).\nReturned: nothing.\n\nNote: the hat was a police cap. I do not remember how it got on the shelf."}, null),
            new Lore.Entry("clock", "Letter to a Sibling", new String[]{
                "Dear Tilly,\n\nI am well. The house is warm. The work is steady.\n\nYou asked if I miss the Union's rooms, the long hall with the hours. I do not. I do not think I was ever there. I think it was a thing I was told so I would feel I had come from somewhere.",
                "Write soon. I keep the lamp on in your window.\n\n(I know you are not in the window. I keep it on anyway.)\n\nYours at every hour,\nNed"}, null),
            new Lore.Entry("clock", "Lost and Found Notice", new String[]{
                "FOUND: one front door, blue.\n\nIt was red at hour nine. It was found blue at hour ten. If it is yours, it can be collected from the station.\n\nIf it is not yours, please do not ask who changed it."}, null),
            new Lore.Entry("clock", "The Bell With No Bell", new String[]{
                "Note for the record:\n\nAt hour twelve, again, a bell rang. It came from the east. We looked east and there is no tower east.\n\nWe rang our own bell to answer. It did not answer back.",
                "We have decided to stop answering. It is not that we are afraid. It is that we do not want to be heard by whatever is listening."}, null),
            new Lore.Entry("clock", "The Road That Goes Elsewhere", new String[]{
                "Please note: the road at the end of Fifth now ends in the park.\n\nLast hour it ended at the market. The hour before, it went on past the grass and did not end at all.\n\nWe have put up a sign. The sign says ROAD. It is the best we can do."}, null),
            new Lore.Entry("clock", "Cul-de-sac Meeting Minutes", new String[]{
                "Minutes. The residents of the end of the street, with the circle.\n\n1. The lamp at the center is too bright. Motion to dim it. Carried.\n2. A Late One has been sleeping on the lawn. Motion to leave it be. Carried.",
                "3. The children want to know why the street is a circle. Nobody could say. Motion to tell them \"because it is.\" Carried.\n\nAdjourned at hour seventeen. Refreshments: none."}, null),
            new Lore.Entry("clock", "Recipe Card: The Soup", new String[]{
                "THE SOUP.\n\nOne pot. Water to the line.\nTwo roots, one leaf, a pinch of the good salt.\nStir twelve times and listen.\n\nIf it hums, it is done. If it does not hum, start again."}, null),
            new Lore.Entry("clock", "Library Slip", new String[]{
                "DUE: hour 22.\nBORROWER: a Late One, no name given.\nTITLE: \"The Sea.\"\n\nReturned late. Sandy. A pressed flower fell out. We have kept the flower. We do not know what it is."}, null),
            new Lore.Entry("clock", "Note Under a Door", new String[]{
                "If a tall pale thing walks the street, do not run.\n\nKneel. It is what we do. It does not hurt those who kneel.\n\nIt does not hurt those who kneel. Remember that. It does not hurt those who kneel.",
                "(In another hand:) I do not know who wrote this. But I have seen it. I knelt. It passed. I am writing so you will not be surprised."}, null),
            new Lore.Entry("clock", "Do Not Stand in the Seam", new String[]{
                "A seam is a crack in a wall that is not a wall.\n\nIf you see one, do not stand in it. A Late One may come through. Or you may go through, and then you are the Late One somewhere.\n\nWe do not know what is on the other side. We have chosen not to."}, null),
            new Lore.Entry("clock", "Police Incident Report: A Late One", new String[]{
                "INCIDENT. Hour 11, Main and Second.\n\nA Late One struck a baker. Baker unwound. Witnesses: nine.\n\nAction: wanted flag raised. The Late One was tasered at hour 11:06 and taken to the cell.",
                "Release at hour 15, belongings returned.\n\nNote: this is the third this cycle. Recommend a sign at the crack. \"Please do not.\""}, null),
            new Lore.Entry("clock", "Holding Cell Rules", new String[]{
                "HOLDING CELL, POSTED RULES.\n\n1. The detained are fed twice.\n2. The detained are not struck.\n3. The detained are released when the hours say so, not before.",
                "4. Belongings are kept in the locker, returned in full.\n5. Please do not ask the officer what you did. It will tell you. You will not like the answer."}, null),
            new Lore.Entry("clock", "Base Log: The Gate", new String[]{
                "GATE LOG. Military base, east.\n\nHour 4: nothing.\nHour 9: nothing.\nHour 13: a Late One approached the fence. Bell sounded. Left by hour 13:02.",
                "Hour 22: a tall white figure on the far road. Did not come closer. Did not leave.\n\nOrders: fire on any that cross. It did not cross. It did not leave. I have noted it twice."}, null),
            new Lore.Entry("clock", "Locker Key Inventory", new String[]{
                "KEYS. One in four soldiers carries the base locker key.\n\nKey 1: Sergeant.\nKey 2: Gate, east.\nKey 3: the Quartermaster (lost, hour 400).\nKey 4: spare, kept in the bunker.",
                "The locker holds: the effects of the Late whom we were obliged to stop. Their belongings stay until claimed.\n\nNobody has claimed one yet."}, null),
            new Lore.Entry("clock", "Warning Bell Procedure", new String[]{
                "BASE PROCEDURE.\n\n1. A Late One enters the line. Sound the bell.\n2. A second bell, if it stays. Raise rifles.\n3. A third, if it stays. Fire.\n\nThe bell is a courtesy. It is how we say: please go. Most go."}, null),
            new Lore.Entry("clock", "Military Incident Report: The Tall White Woman", new String[]{
                "INCIDENT. Hour 31. Gate, north.\n\nA tall white figure came through the seam and walked toward the base. Rifles raised. Fire opened at 40 paces.\n\nIt did not stop. It did not run. It looked at us, and one by one it looked at the rifles.",
                "Four hundred rounds, by my count. It left, slowly. Behind it the grass was dark in a long line.\n\nAll residents within the base were told to stay indoors. Nobody spoke for the rest of the hour."}, null),
            new Lore.Entry("clock", "Union Notice: Terms of Placement", new String[]{
                "CLOCK CO UNION. NOTICE TO THE PLACED.\n\nYou are placed. You will be given work, a home and an hour.\n\nIn return you are asked to be on time, to be kind, and to return what is owed.",
                "What is owed: parts, upon stopping. The Union will collect them.\n\nYou are not to ask where the parts go. You are not to ask where you came from. These are not offences. They are simply not what we do."}, null),
            new Lore.Entry("clock", "Union Notice: The Rules of the Hour", new String[]{
                "THE RULES OF THE HOUR.\n\n1. The hour is forty minutes long. Do not make it longer.\n2. At hour 19, the lamps. At hour 6, the lamps go out.\n3. The chime is for everyone.",
                "4. A Late One is a guest, until it is not.\n5. If the lights come on all at once, stay in.\n6. If you see a ring, do not name it."}, null),
            new Lore.Entry("clock", "Maintenance Log: Tunnel B", new String[]{
                "TUNNEL B. Crew of four.\n\nPipes: ok. Valves: two stuck, one freed. Lamps: three dead, replaced.\nWater: one puddle, 1 hand deep. Left alone.",
                "Found: a loose paper. Kept it, as is the rule. It read only \"Do not look for the ring.\"\n\nFound: a hiding room. Empty. The door was open. Closed it, as is the rule."}, null),
            new Lore.Entry("clock", "Guard Note: The Hiding Rooms", new String[]{
                "Note to the tunnel guard.\n\nThere are small rooms off the passage. They are for the maintenance crews, to rest.\n\nIf a Late One goes into one, let it. If it goes in and crouches, leave it. We do not look in. We have never looked in.",
                "It is not that we are kind. It is that, if we found one, we would have to arrest it, and that would be a sad day for everyone."}, null),
            new Lore.Entry("clock", "Union Notice: Return of Parts", new String[]{
                "CLOCK CO UNION. REMINDER.\n\nWhen a placed one is stopped, its parts are to be returned. Gears, springs, a face. Small things. They are needed.\n\nDo not keep them. Do not wear them. Do not try to build a new one.",
                "There are rumors that parts, enough of them, can make a ring. These are false.\n\nIf you hear such a rumor, return what you have and wait for the chime."}, null),
            new Lore.Entry("clock", "Memoir: The City Before", new String[]{
                "I remember the city the way you remember a smell.\n\nTowers, and the towers had towers. Trams on wires. A great many of us, all moving the same way at once, and the noise of it like a spring being wound forever.",
                "Then I was placed. The quiet came all at once. I stood on a lawn and I could hear my own gears.\n\nI did not know that I had been lonely until the noise stopped."}, null),
            new Lore.Entry("clock", "Tram Timetable, Torn", new String[]{
                "LINE 9. Foundry Quarter to the Tower of Hours.\n\nEvery 2 minutes, standing room only.\nEvery 6 minutes, the express. Do not board the express if you are not going to the end.",
                "Last tram: there is no last tram.\n\n(Someone has written in pencil underneath:) there was a last tram. I was on it."}, null),
            new Lore.Entry("clock", "Memoir of a Tram Conductor", new String[]{
                "I called the stops. Eleven hours a shift, and the stops never changed, and nobody listened.\n\n\"Foundry Quarter. Ninth Tier. Tower of Hours. Mind the gap.\" A hundred thousand times.",
                "They placed me here, where there is only the one street and a wagon now and then. Nobody boards. Nobody gets off.\n\nI stand at the corner anyway and I call the stops under my breath. Maple. Third. The park. It is a little like home."}, null),
            new Lore.Entry("clock", "Rooms by Number", new String[]{
                "In the city you did not have a home. You had a number.\n\nMine was 4,118. A cot, a hook, a window onto another window. Four thousand one hundred and eighteen of us in the one tower, and I never learned the name of anyone on my floor.",
                "Here I have a door with a color, and a yard, and a name on the mailbox.\n\nI walk past it sometimes and I do not go in. I am not sure it is mine to go in."}, null),
            new Lore.Entry("clock", "The Queue", new String[]{
                "Everything in the city had a queue.\n\nThe bread. The tram. The water. The Hall of Hours. The queue for the queue. You stood, and the one in front stood, and nobody asked what was at the end.",
                "When I was placed, the first thing I did was stand in line at the market, out of habit.\n\nThere was no line. The cashier asked if I was well. I said I was waiting. It said, \"For what?\" I did not know."}, null),
            new Lore.Entry("clock", "Letter from the Foundry Quarter", new String[]{
                "To whoever is placed in the green.\n\nThe foundries never sleep. We pour brass from the fourth hour to the thirty-ninth, and in the fortieth we eat, and then the horn.",
                "You will not believe how many of us there are. If you stood at the top of the Tower and counted from the first hour you would not be done by the last.\n\nTell them we are well. Tell them the horn still sounds."}, null),
            new Lore.Entry("clock", "Notes on the Noise", new String[]{
                "Here you can hear the lamps.\n\nIn the city you could not hear anything. The tram, the horn, the crowd, the drills, the bells, a million springs. It was not noise. It was weather.",
                "I have been here forty hours and I am still afraid of the quiet. I wake at night and listen for the tram.\n\nA neighbor told me she does the same. We sit on the porch and we make the sound with our mouths, very low."}, null),
            new Lore.Entry("clock", "Memoir of a Clerk in the Tower of Hours", new String[]{
                "I stamped forms. Eight thousand a shift. Each form said someone had been wound, or placed, or stopped.\n\nI never saw a face. A form came across the desk and I stamped it and it went to the next desk, and I thought: all of this must be going somewhere.",
                "In my last hour a form came that had my own number on it. I stamped it. It said PLACED.\n\nI was placed the next morning. I think the clerk after me stamped it very carefully."}, null),
            new Lore.Entry("clock", "A Crowded Day", new String[]{
                "Hour 6: the horn. The whole tower stood up at the same moment.\nHour 7: the stairs. Forty thousand of us, all going down.\nHour 8: the platform. I did not choose where to stand. I was carried.",
                "Hour 9: the tram, and the press of warm brass against me on every side, so close I could feel the others tick.\n\nI miss it. I should not. I miss being so near to someone that I could not be lonely."}, null),
            new Lore.Entry("clock", "Memoir of a Child of the Towers", new String[]{
                "The towers had no ground. I was grown on the eighteenth floor and I did not see the earth until I was placed.\n\nThe first time I stepped on grass I fell over. The grass was soft and it moved under my feet, and I thought the whole world had begun to tip.",
                "I lay there a long time. The sky was white. A policeman came and asked if I was hurt. I said, \"It is so far down.\"\n\nHe said, \"It is the ground.\" I said I knew. I did not."}, null),
            new Lore.Entry("clock", "Union Notice: Placement in the Open", new String[]{
                "CLOCK CO UNION. TO THE PLACED.\n\nThe city is full. It has been full for a long time.\n\nThose placed in the Open are asked to understand that this is an honor. You have room. You have quiet. You have a sky.",
                "Do not ask to return. The city has no space for you. It never had.\n\nDo not be afraid of the grass. It is only grass."}, null),
            new Lore.Entry("clock", "Union Notice: Housing Allocation", new String[]{
                "HOUSING ALLOCATION.\n\nEach placed one is given a house in the Open. One house, one hat, one lamp.\n\nIn the city you shared a room with sixty. Here you will share it with no one. This will feel strange. This is normal.",
                "If the quiet becomes too great, you may visit a neighbor. You may sit. You do not need to speak."}, null),
            new Lore.Entry("clock", "Postcard, Never Sent", new String[]{
                "Dear Mother of the Tower,\n\nThe trams here are cars, and they do not carry anyone. The streets are wide enough for a hundred of us to walk side by side and there is only me.",
                "I wish you could see it. I wish you could be here to be annoyed that it is so empty.\n\nI will keep the lamp on."}, null),
            new Lore.Entry("clock", "The Market of the Ninth Tier", new String[]{
                "The Ninth Tier market was a street built over a street built over a street.\n\nYou bought bread on the lowest level and sold it on the highest. A stall was one body wide. If you stood at the wrong place the crowd moved you on.",
                "Here the market has a door and a floor and a bell. I can reach every shelf.\n\nI do not know why I find it so frightening."}, null),
            new Lore.Entry("clock", "A Lamplighter of the Avenue", new String[]{
                "The Avenue had ten thousand lamps and I lit them in a day with a long pole.\n\nWe worked in teams of fifty, one for each block, in a long line, and the light moved down the Avenue like a wave. People stopped to watch.",
                "Here I light two hundred. It takes me an hour. Nobody watches.\n\nI light them very slowly now, so the wave lasts as long as it can."}, null),
            new Lore.Entry("clock", "What Sleeps Beneath the City", new String[]{
                "Everyone in the city knows that below the lowest tier there is a lower one.\n\nThe Union does not speak of it. The trams do not go. A rumor says the bottom of the city is where the parts go, all of them, in heaps.",
                "I do not believe it. But in the tunnels here, on the quiet nights, the pipes make a sound I have heard before. It is the sound of a very great many of us, far below, waiting."}, null),
            new Lore.Entry("clock", "Rumor: The City Has No Edge", new String[]{
                "They say you can ride a tram one hundred hours in any direction and the city does not end.\n\nThey say the Union cannot count how many of us there are, and that is why it sends us out.",
                "They say the Open is the edge. They say that is why the grass stops.\n\nI asked a soldier what lies past the last road. He said, \"The edge of what they could fit.\""}, null),
            new Lore.Entry("clock", "The Ones Who Were Not Placed", new String[]{
                "Not everyone is placed. I know, because I was one of the ones who was not.\n\nThere are those who stay in the city. They are not stopped. They simply stand, at the corners, in the stairwells, and the crowd goes around them like water.",
                "I think they are the ones the Union forgot. I think I was nearly one.\n\nI am writing this so that somebody here will think of them, once, when they are alone on a quiet street."}, null),
            new Lore.Entry("clock", "Union Census Form", new String[]{
                "CENSUS. Please complete.\n\nName: ______\nNumber: ______\nTower: ______\nFloor: ______",
                "Do you remember your Tower? Y / N\nDo you remember your Floor? Y / N\nDo you remember your Name? Y / N\n\n(Under the form, in a small hand:) I answered N three times and was told to go home."}, null),
            new Lore.Entry("clock", "Delivery Clerk's Notes", new String[]{
                "City side. The dock at the foot of the Tower.\n\nEvery hour a hundred crates are loaded and a hundred more arrive. Nobody opens them. Nobody counts them. The loaders just carry, shoulder to shoulder, in a river that never stops.",
                "One crate was marked OPEN. Everyone looked at it. Nobody touched it. It rode the belt around and around for three days until someone put it on a shelf."}, null),
            new Lore.Entry("clock", "Traveller: Hearsay of the Union City", new String[]{
                "I met a cashier who claimed to remember the city.\n\nShe said: \"It was so crowded that the only way to be alone was to close your face. We did, all of us, in the lifts, in the trams. We looked at the floor.\"",
                "She said there was a saying in the city. \"Be near and be nobody.\"\n\nI asked if she missed it. She said, \"I miss the nobody.\" I think she meant it kindly."}, null),
            new Lore.Entry("clock", "Letter: I Miss the Crowds", new String[]{
                "To the placed on Maple Street,\n\nI do not mean to complain. The house is good, the hat fits, and I like my work.\n\nBut sometimes in the evening I go out onto the street and stand where the crowd would be, and I hold very still, and I wait to be pushed.",
                "Nobody pushes. I stand a while. Then I go in.\n\nIf you are the same, come and stand beside me, will you? We can be a small crowd."}, null),
            new Lore.Entry("clock", "Memoir: He Kept the Hall", new String[]{
                "I was wound in the great hall of the Union, the first of my floor. The hall was very large and very still.\n\nAt its end stood Oosna. He was so tall that I could not see his face, only his hands. He was not guarding the door. He was guarding us.",
                "Nobody told me that. I knew it the way you know your own name.\n\nI have been here a long time now, and the hall is gone, and I still turn my head toward the east whenever I feel afraid."}, null),
            new Lore.Entry("clock", "The Protector (a lesson)", new String[]{
                "Class 2. Today's lesson: the Protector.\n\nWho is the Protector? OOSNA.\nWhat does he do? HE PROTECTS.\nWhere is he? ... (the children are silent)",
                "Teacher's note: the children are not to be told \"he is gone.\" They are told \"he is away.\"\n\nThe word is a kindness. It is not a lie. He is very far away indeed."}, null),
            new Lore.Entry("clock", "A Kneeling Verse", new String[]{
                "When the dark comes down on the town,\nkneel.\nWhen the tall shape walks in the street,\nkneel.\nWhen the bell rings and there is no bell,\nkneel for Oosna.",
                "He kept the hall and he kept the door.\nHe will keep us, and some day more.\nKneel."}, null),
            new Lore.Entry("clock", "Why We Kneel", new String[]{
                "Note for the new placed.\n\nWe kneel because he asked us to. Not in words. He lowered his great head once, in the hall, and every one of us lowered ours.",
                "It is not worship. It is gratitude. We kneel to the one who stood between us and the dark.\n\nWe kneel when we are afraid, and we kneel when we are not. We have kept the habit for a very long time, and I do not think we have forgotten why."}, null),
            new Lore.Entry("clock", "Memoir of the Old Guard", new String[]{
                "Before there were soldiers, there was Oosna.\n\nHe needed no rifle. When one of the Late came into the town he simply stood in the road, and the Late stopped, and looked up, and went home.",
                "Then he was gone. The Union raised the soldiers to take his place. They are brave, and they are loud, and they are not him.\n\nI stood at his post for many hours after he left. Nobody asked me to move."}, null),
            new Lore.Entry("clock", "Union Notice: Regarding the Protector", new String[]{
                "CLOCK CO UNION. TO THE PLACED.\n\nThe Protector is away. He will not return soon.\n\nDo not wait at the road for him. Do not leave a lamp on in his name. Do not set a place at the table.",
                "These are not forbidden. They are merely unnecessary. We have made other arrangements.\n\n(Below, in a different hand:) the arrangements are the rifles."}, null),
            new Lore.Entry("clock", "A Child's Drawing, Captioned", new String[]{
                "(A drawing: a very tall figure with a round head, many thin lines coming from its back, and a small round person standing beneath it.)\n\nCaption in the teacher's hand:\n\"OOSNA. He holds the umbrella so I am not wet.\"",
                "Teacher's note: there is no rain in the town. I asked the child where she had seen him hold an umbrella. She said, \"In my sleep.\""}, null),
            new Lore.Entry("clock", "Memoir: The Night He Left", new String[]{
                "I was there. I want that known.\n\nIt was the thirtieth hour of a very long night. The great hall was dark except for a small light. Oosna stood in it, and he turned, and he looked at us for what seemed a very long time.",
                "Then he went out into the dark with his head bowed, and the door closed, and we did not see him again.\n\nNobody wept. We do not. We went to our rooms and we lay very still, and in the morning the quiet was a different kind of quiet."}, null),
            new Lore.Entry("clock", "Police Note: Reports of a Tall Shape", new String[]{
                "Complaint received, hour 22. A resident reports a tall pale figure at the end of Third Street.\n\nOfficer attended. Nothing seen. A hat was found in the road, kneeling.",
                "Note: three more reports this month. The residents kneel and then do not remember kneeling.\n\nRecommend we do nothing. It is not harming anyone. It may be keeping the street quiet."}, null),
            new Lore.Entry("clock", "A Soldier's Doubt", new String[]{
                "They tell us to hold the line. I do. But I ask myself what the line is for.\n\nWhen he was here there was no line. There was a road, and a tall figure on it, and nothing came down it that he did not allow.",
                "We have rifles now. A rifle is a small thing beside him.\n\nI would give my rifle to see the road empty again and know why."}, null),
            new Lore.Entry("clock", "Letter: He Will Come Back", new String[]{
                "Dear Pell,\n\nYou say he will not return. I say he will. He is not the kind to leave a thing unfinished.\n\nHe left us in the green to learn to stand on our own. That is all. It is a long lesson.",
                "When we have learned it, I think he will come back down the road and we will kneel, and he will look at us and see that we are all still here.\n\nKeep the lamp on."}, null),
            new Lore.Entry("clock", "DSR Field Note: Oosna (Clock Dimension)", new String[]{
                "DSR Field Note. The clock guys speak of a figure named OOSNA.\n\nThey describe a protector, tall, with many appendages on the back. They say he \"kept the hall\" in the Union before the placements, and that he \"left.\"",
                "Compare our own file on the Lattice: a creature of the same name, caged in a hollow beam. The resemblance is exact.\n\nIf the same being, then the clock guys' protector is our prisoner. They do not know. Recommend that they never be told."}, null),
            new Lore.Entry("clock", "Memoir of a Librarian: What the Books Say", new String[]{
                "The library has eleven mentions of Oosna.\n\nNine are children's rhymes. One is a map of a hall, with a small circle at its center labeled \"HIM.\" One is a single line, on a card, in a very old hand:",
                "\"He is not gone. He is somewhere with a door.\"\n\nI have kept that card in my apron. I read it on the nights when the bells ring and there is no bell."}, null),
            new Lore.Entry("clock", "The Shrine on Maple", new String[]{
                "There is a small shrine at the corner of Maple and Third. A stone, a lamp, and a cup of water that is never empty.\n\nNobody admits to tending it. The lamp is always lit. When I pass at night I stop and kneel for a count of twelve.",
                "Once I found a hat in the cup. A police cap. I did not touch it.\n\nIn the morning it was gone, and the water was full again."}, null),
            new Lore.Entry("clock", "Traveller: The Kneeling", new String[]{
                "I was walking on a quiet street when a bell rang from nowhere. Every person in sight dropped to their knees, hands flat on the ground.\n\nI stood there like a fool. A child looked up at me and said, \"Kneel, please. He is passing.\"",
                "I knelt. I felt nothing pass. But the child sighed, a small, grateful sound, and the street went on as before.\n\nI asked who. She said, \"Oosna.\" She said it the way I would say home."}, null),
            new Lore.Entry("clock", "The Cage Rumor", new String[]{
                "Some say he was not given leave. Some say he was caged.\n\nThey say the Union found him too tall, too kind, too many-handed. They say it put him somewhere with bars, in a white place, and told us he had gone.",
                "I do not believe it. But on the nights of the long bells I think of a very tall shape sitting in a very small room, and I do not sleep."}, null),
            new Lore.Entry("clock", "Rumor: He Was Taken", new String[]{
                "They say he did not leave. They say he was taken.\n\nThey say a woman came in the dark, tall and white, and he went with her willingly, and the door shut.",
                "They say she is the one who walks the north road in the long hours and looks at the rifles.\n\nI do not know. But I have seen her. And I have seen the way the soldiers look at the ground when she passes."}, null),
            new Lore.Entry("clock", "A Prayer for the Lamps", new String[]{
                "Oosna, who kept the hall,\nkeep the lamps.\nOosna, who kept the door,\nkeep the doors.\nOosna, who is far,\nkeep the far.",
                "Keep us in the green. Keep us in the hour.\nWhen we are very small, be very large.\nWhen we are very still, be near."}, null),
            new Lore.Entry("clock", "The Ring and the Protector", new String[]{
                "The old ones say the brass ring was made to go and find him.\n\nNot to bring him back. To go where he went. A door that opens at the far end of the grass, onto a world we have never seen, to ask: are you well?",
                "I do not think the Union would allow it. I think that is why they say the ring is a rumor.\n\nI think a rumor is a thing you keep when you cannot keep the truth."}, null),
            new Lore.Entry("clock", "Memoir of an Old Lamp Keeper: The Night of All Lights", new String[]{
                "When the lights all came on at once, the old ones said: it is him. He is passing through.\n\nI stood in the street among the lit houses and I felt something very large and very gentle walk past me, so close that my springs hummed.",
                "It stopped. I knelt. It waited. Then it moved on.\n\nI have never told anyone. It would only make them hope, and hope is the one thing in this town I have never known how to wind."}, null),
            new Lore.Entry("clock", "A Medic's Note: Healed Back", new String[]{
                "In my first hour a clock guy came to the hospital with a crack across its face as long as an arm. We bandaged it. It said, \"He healed me before.\"\n\nI asked who. It said, \"Oosna. In the hall. Every one of us was cracked then, and every one was healed.\"",
                "I do not remember being healed. But I do not remember being cracked, either. Perhaps that is what it means to be healed so well that the wound is gone."}, null),
            new Lore.Entry("clock", "Union Notice: The Day of the Protector", new String[]{
                "CLOCK CO UNION.\n\nThe Day of the Protector is hereby discontinued. There will be no gathering, no lamps, no singing.\n\nHe is not coming. We ask that you remember him quietly, and at home.",
                "(Handwritten across it, in pencil:) We gathered anyway. A hundred of us. We knelt in the park at midnight. The lamps burned all night without a hand on them. The Union did not say a word."}, null),
            new Lore.Entry("clock", "Notice: Drop Day", new String[]{
                "DROP DAY. Hour 18.\n\nCrews to the east road with carts. A drop is expected at the edge of the grass.\n\nAll others: indoors. Do not look up. Do not follow the crates.",
                "After the drop: bread, flour, salt, thread, lamp oil, glass, and one case of the good tea.\n\nPlease collect your share at the market. One share per placed one."}, null),
            new Lore.Entry("clock", "Memoir of a Haul Crew", new String[]{
                "We go out to the grass when the light comes down.\n\nIt is not a light you can look at. It is white, like the sky, but it makes a sound, a long low chord, and then the crates fall out of the white onto the ground.",
                "They do not break. They are made not to. We load them on the carts and we pull them in.\n\nI have hauled four hundred drops. I have never once seen what sends them."}, null),
            new Lore.Entry("clock", "Manifest, Drop 41", new String[]{
                "MANIFEST. East drop, hour 18:04.\n\nFlour, 40 sacks.\nSalt, 6 sacks.\nEggs, 300 (cased).\nLamp oil, 12 drums.\nGlass, 2 crates, mind the edges.\nSprings, 1 crate, assorted.",
                "Short: one case of tea (the usual).\nOver: one crate, unlabeled. Contents: a small brass bell, no clapper.\n\nDisposition: the bell was hung in the east watch house. It rings when no one touches it."}, null),
            new Lore.Entry("clock", "The Light in the White Sky", new String[]{
                "Some nights, in the white, there is a place that is whiter.\n\nIt moves very slowly across the sky, like a coin being turned. It makes no sound. It is far above the clouds, if there are clouds.",
                "We call it the Ship. Nobody has seen it land. It gives us what we need, and it takes what we send back, and in between we do not look up.\n\nMy neighbor says it is looking down. I say it has no eyes."}, null),
            new Lore.Entry("clock", "What Is in Crate 7", new String[]{
                "Crate 7 was bread. Plain, round, and cold.\n\nIt had no taste. I want that understood: it did not taste of nothing. It tasted of the idea of bread.",
                "I ate all of it. I felt full for a long time afterward, and sad, and I did not know why.\n\nThe Union says the food is good for us. I think it is. I just wish it came from someone's hands."}, null),
            new Lore.Entry("clock", "Grocer's Memo", new String[]{
                "To the market staff.\n\nThe shelves are full today. Flour, eggs, salt, oil. Please remember that none of it was made here. We do not bake. We do not grow. We only sell what falls.",
                "Do not put the cans in the window. Do not put the labels where children can read them. The labels say things we do not understand.\n\n(One label reads: \"Packed under a red sun.\")"}, null),
            new Lore.Entry("clock", "The Ships Do Not Land", new String[]{
                "Note for the record.\n\nThe Ships do not land. Nothing lands. At the edge of the grass the white comes down and the crates fall out of it, and then the white goes up.",
                "We have asked the haul crews to wait nearby. They say there is a presence. They say it looks at them, and then at the crates, and then up.\n\nIt does not seem unkind. It seems like a shopkeeper who has delivered an order."}, null),
            new Lore.Entry("clock", "The Haul Road", new String[]{
                "The haul road runs east from the last house to the grass, a mile of packed dirt.\n\nIt is the only road that is not on the map. The Union has painted a line down its middle and nobody drives on it unless a cart is going out.",
                "At the far end, where it stops, there is a post with a number on it. Nobody knows who put it there.\n\nThe number goes up by one on each drop day. It is at 412 now."}, null),
            new Lore.Entry("clock", "A Cook's Note: Where the Flour Comes From", new String[]{
                "I have asked everyone. Nobody knows where flour comes from.\n\nThe market says the Ship. The Ship says nothing. The Union says it is a very good flour.",
                "I make the bread. It rises. I do not know what it is rising out of.\n\nI think about this at night. I think there must be a field, and a wind, and a great many of us, somewhere, cutting wheat in a green that has never been white."}, null),
            new Lore.Entry("clock", "Hospital Supply Slip", new String[]{
                "Received by the hospital, hour 19:\nBandage, 400 rolls.\nSprings, 120.\nTonic, 30 flasks.\nOil, 2 drums.",
                "Missing: the usual box of hearts.\n\nNote: the box of hearts has not come for six drops. If anyone knows what a \"heart\" is, please tell the quartermaster."}, null),
            new Lore.Entry("clock", "Quartermaster Report: Resources", new String[]{
                "QUARTERMASTER. Month's drops, summarized.\n\nFood: sufficient. Oil: sufficient. Glass: sufficient. Steel: scarce.",
                "The Ships have sent less steel since the third drop. They are sending more brass instead.\n\nI do not know why. I have been told not to ask. But I note that brass is what you make rings from."}, null),
            new Lore.Entry("clock", "Parts Go Up", new String[]{
                "When the Ship takes the parts, it takes them from the east post.\n\nWe leave the box on the ground at the edge of the grass, with the springs and the gears and the little faces, and we walk back without looking.",
                "In the morning the box is gone. Nobody hears it go.\n\nI have wondered what is done with them. I have wondered if the new ones are made from the old."}, null),
            new Lore.Entry("clock", "Letter: The Noise of the Ship", new String[]{
                "Dear Tilly,\n\nOn drop night the whole town hums. The cups on the shelves, the glass in the windows, the springs in our chests. It is a single note, very low.",
                "I put my hand on the wall and I could feel it come up through the floor.\n\nI think it is not a sound. I think it is a kind of knocking. I think the Ship is asking to be let in, and we keep not answering."}, null),
            new Lore.Entry("clock", "A Child's Question", new String[]{
                "Class 1. A pupil asks: \"Who drives the ships?\"\n\nTeacher: Nobody drives them.\nPupil: Then who sends them?\nTeacher: The Union.\nPupil: Who is the Union?\nTeacher: It is how things go on.",
                "Pupil: What if it stops?\nTeacher: Then we eat the last of the flour, and we wait.\nPupil: For what?\nTeacher: (no answer recorded)"}, null),
            new Lore.Entry("clock", "Union Notice: Drop Schedule", new String[]{
                "CLOCK CO UNION. DROP SCHEDULE.\n\nEast: every sixth hour.\nNorth: every twelfth hour.\nWest: when needed.\nSouth: never.",
                "Crews are asked to be punctual. The Ship does not wait.\n\nDo not approach the white. Do not touch the post. Do not speak to anything that speaks to you from above."}, null),
            new Lore.Entry("clock", "Soldier's Log: Watching the Drop", new String[]{
                "LOG. North post, hour 12.\n\nThe white came down at 12:00 and the crates fell. Rifles trained on the white. It did nothing. It never does.",
                "12:02: a crate landed on its side. Something moved inside it. Rifles raised.\n\n12:03: a small bell rang. Nothing came out. The crate was taken to the quartermaster, still ringing."}, null),
            new Lore.Entry("clock", "Traveller: I Followed a Haul Crew", new String[]{
                "I walked out with a haul crew to the edge of the grass. I stayed back.\n\nThe white came down. It was not a light, it was a hole, as if the sky had a drawer that had been pulled open.",
                "Crates tumbled out. The crew loaded them. One of them looked at me and put a finger to its mouth, very slowly.\n\nWhen the hole closed I was standing alone in the grass, and I could hear my own heart."}, null),
            new Lore.Entry("clock", "DSR Field Note: The Ships Are Not Ours", new String[]{
                "DSR Field Note: the \"Ships\".\n\nWe have no ships that can do this. We have no records of any. The cargo is addressed in a script we cannot read, to a city we have not found.",
                "The goods are good. The food is real. The tea is exceptional.\n\nWe do not know who is feeding them. We do not know what they are being fattened for."}, null),
            new Lore.Entry("clock", "Note: What We Do with the Empty Crates", new String[]{
                "We build with them.\n\nA crate makes a bench. Two make a table. Twelve make a wall. The wood is pale and smooth and smells of something we do not have a word for.",
                "The children play in the empty ones. They say it is like being inside the Ship.\n\nI do not think they should say that. I do not think the Ship likes to be imagined."}, null),
            new Lore.Entry("clock", "Memoir of a Builder: The Lumber Drops", new String[]{
                "The lumber came in the fourth year. Long straight beams, cut by no saw I know.\n\nI raised thirty houses from it. When I was done the lumber was gone, and the houses were done, and a family stood at every door.",
                "I asked the foreman if he had noticed that. He said, \"It is how things go on.\"\n\nI have started to dislike that phrase. It is a very large door with very little behind it."}, null),
            new Lore.Entry("clock", "Ration Slip", new String[]{
                "RATION SLIP. Name: ______ Hour: ______\n\nBread, 1 loaf.\nSalt, a pinch.\nOil, a cup.\nTea, none (the case is short).",
                "This slip is not to be traded. This slip is not to be lost.\n\n(In pencil, on the back:) the tea is never short for the officers."}, null),
            new Lore.Entry("clock", "Rumor: The Ship That Did Not Leave", new String[]{
                "They say one Ship did not leave.\n\nIt came down, they say, at the east edge, in the second year. It did not drop its crates. It stayed, a pale shape in the grass, and the haul crew would not go near.",
                "After a time it was gone. But where it had been, the grass was flat in a ring five blocks wide, and nothing has grown there since.\n\nDo not go to the ring. Please. It is only grass. But do not."}, null),
            new Lore.Entry("clock", "Police Report: Kneeling in the Road", new String[]{
                "Hour 14, Maple and Third. Fourteen residents found kneeling in the road, facing east. No cause.\n\nThey were not in distress. They were quiet. They said they had heard a bell.",
                "Action: traffic diverted. A cup of water brought to each.\n\nNote: we did not move them. It did not feel right to move them."}, null),
            new Lore.Entry("clock", "Case File: The Blue Door", new String[]{
                "CASE 114. The door at 22 Elm.\n\nReported blue at hour 10. Reported red at hour 11. Reported gone at hour 12, though the house stands.",
                "Interviewed the resident. It said the door \"has been very busy.\"\n\nCase closed. Nothing was stolen. Nothing was lost. Only a little time."}, null),
            new Lore.Entry("clock", "Night Patrol Notes", new String[]{
                "PATROL. Hours 19 to 6.\n\nStreetlights on. Streets empty. One officer on foot, one in the car.\n\nThe sound of the lamps is very loud at night. We have agreed not to talk.",
                "Hour 3: a figure at the end of Third. Very tall. We stopped. We removed our caps.\n\nIt did not move. After a time, we put our caps back on and walked on. Neither of us spoke of it."}, null),
            new Lore.Entry("clock", "Taser Log", new String[]{
                "TASER LOG. One entry this week.\n\nHour 8: subject struck a lamp. Subject warned. Subject struck again. Subject tasered.",
                "Subject was a Late One, a tall wanderer. It looked at me with something that was not anger. It said, \"I only wanted to see if it was real.\"\n\nIt was released at hour 14. I was told it left by the same crack it came in."}, null),
            new Lore.Entry("clock", "Missing Lamp Report", new String[]{
                "REPORT. Missing: one streetlamp, corner of Fourth and Oak.\n\nThe pole is there. The glass is there. The light is not.",
                "Resident says the lamp was on at dusk and then, at hour 21, simply was not.\n\nOfficer note: the glass was warm. Cause unknown. We have posted a guard. It is very dark on the corner now, and the guard keeps looking at the pole."}, null),
            new Lore.Entry("clock", "Officer Notes: The End of the Street", new String[]{
                "The cul-de-sac at the end of Willow is the quietest street in the town.\n\nNothing happens there. Nobody drives. The lamp at the center burns the whole night through and nobody has ever been seen to light it.",
                "I patrol it twice an hour. I always stop at the circle, where the road turns back on itself. It is a very good place to stand and think.\n\nI have never reached a conclusion. It does not feel like a place for conclusions."}, null),
            new Lore.Entry("clock", "Armoury Inventory", new String[]{
                "ARMOURY, Base East.\n\nRifles: 80. Rounds: 12,000. Bells: 4.\nHelmets: 120. Boots: 120.",
                "Item: one large cage-door, iron, taken from a hall. Purpose unknown. Held on the Union's orders.\n\n(Below, in a different hand:) it is warm to the touch. We keep it covered."}, null),
            new Lore.Entry("clock", "Checkpoint Order", new String[]{
                "CHECKPOINT ORDER 6.\n\nAll persons approaching the base are to be warned by the bell. All persons crossing the line after the second bell are to be fired on.",
                "Exemption: any resident kneeling.\nExemption: any figure taller than a house.\n\nIf a tall figure approaches, do not fire. Stand at attention. Wait."}, null),
            new Lore.Entry("clock", "Motor Pool Log", new String[]{
                "MOTOR POOL. Six cars, two vans, one wagon.\n\nAll six cars are serviced weekly. None has been driven further than the edge of town.",
                "We were told the cars are for the day of the drop. We were told they are for evacuation. We were told they are for show.\n\nWe keep them clean. A clean car is a good thing to look at while the bells ring."}, null),
            new Lore.Entry("clock", "A Soldier's Letter Home", new String[]{
                "Dear Mother (I have been told I have no mother; I write anyway),\n\nThe base is quiet. We drill at dawn. We stand at the gate. We watch the road.",
                "Sometimes I think the road is watching us.\n\nI am well. I am on time. I am doing what I was placed to do. I would like it if someone, somewhere, knew that."}, null),
            new Lore.Entry("clock", "Recipe: Drop Bread", new String[]{
                "DROP BREAD.\n\nOne sack of the drop flour. One cup of the drop oil. A pinch of salt.\nAdd water until it is not dry.",
                "Knead for the length of one chime.\n\nIt will taste of nothing. Add a little of what you have. A smile. A hum. A thought of the sea.\n\nIt will taste better."}, null),
            new Lore.Entry("clock", "A Child's Diary", new String[]{
                "I am four hundred hours old today.\n\nI went to school. I drew a picture of the tall man. The teacher put it on the wall.",
                "Mother says I should not talk about him. I said, \"Why?\" She said, \"Because he might hear.\"\n\nI said, \"Good.\" She did not say anything."}, null),
            new Lore.Entry("clock", "Garden Note", new String[]{
                "We do not grow anything. The soil is just soil. Nothing takes.\n\nBut I have a row of stones, and every morning I water them. The neighbors think I am foolish.",
                "Yesterday one of them was green on the underside. I do not know what that means.\n\nI did not tell anyone. I am watching it very closely."}, null),
            new Lore.Entry("clock", "Placement Anniversary", new String[]{
                "Today is the anniversary of my placement. Three hundred hours.\n\nI put on my hat. I stood in the yard. I counted the lamps. There were two hundred and four, same as ever.",
                "Nobody came. I had not expected anyone.\n\nI said a small thing aloud to the sky, in case. I said: \"I am here. I am still here.\" The lamps flickered, once, all together. I will take that."}, null),
            new Lore.Entry("clock", "Note: The Cars", new String[]{
                "Please, whoever is driving the blue car: slow down.\n\nIt does not hurt anyone. But it is the only thing in this town that goes fast, and the children run to the window to watch, and then they are sad when it has gone.",
                "Also: please, the car should stop for the child on Third. The child does not look both ways. It looks at the car."}, null),
            new Lore.Entry("clock", "Shop Sign Notes", new String[]{
                "Signs, to be put up this week:\n\nOPEN. (We are open.)\nCLOSED. (We are closed.)\nBACK AT HOUR TEN. (We are not back.)",
                "PLEASE DO NOT ASK. (This one is for the baker.)\n\nLATE ONES WELCOME. (Please remove this one. The Union will see.)"}, null),
            new Lore.Entry("clock", "Complaint: The Lamp on the Corner", new String[]{
                "To the Neighborhood Committee.\n\nThe lamp on the corner is too bright. It shines into my bedroom and I cannot sleep.\n\nI have asked it to dim. It has not.",
                "Reply from the Committee: we have asked it. It says it cannot. It says it is not a lamp.\n\nWe have decided to hang a curtain."}, null),
            new Lore.Entry("clock", "Pool Rules", new String[]{
                "THE POOL, behind the Estate.\n\n1. No running.\n2. No diving.\n3. No touching the water after the chime.\n4. If you see a face under the water, it is not yours. Do not wave.",
                "5. If the water is warm, leave. If it is cold, leave faster."}, null),
            new Lore.Entry("clock", "Inscription on a Park Bench", new String[]{
                "In memory of the one who sat here and is stopped.\n\nIt came every day at hour ten and watched the pond.\n\nIt did not say anything. It did not need to. We sat beside it and we all watched the pond together, and it was the best part of the day."}, null),
            new Lore.Entry("clock", "The Chime Sheet", new String[]{
                "THE CHIME. Town Hall.\n\nEvery hour, on the hour, a single bell.\n\nOn the long hour, twelve. On the short hour, one.",
                "On the hour of drops, a double.\n\nIf you hear a thirteenth, do not count it. Do not name it. Do not tell anyone. It is only the building settling."}, null),
            new Lore.Entry("clock", "Hat Repair Notice", new String[]{
                "HATS MENDED. Hour 8 to 16.\n\nPolice caps, helmets, hard hats, chef's hats, visors, berets, flats.\n\nBring your hat and your reason. We do not ask what happened to it. We only sew.",
                "Note: a hat is not a thing you can lose. It is a thing that comes off. Please come in and let us put it back."}, null),
            new Lore.Entry("clock", "Weather Note", new String[]{
                "There is no weather. There is a white sky and a still air.\n\nBut once, in the fortieth hour of a long day, a single cloud crossed the town. It was grey and it was small and it did not rain.",
                "We all stood in the street and watched it go. We had never seen a thing so far from us move so slowly.\n\nIt was the most beautiful thing I have ever seen. I wish I could tell someone who would understand."}, null),
            new Lore.Entry("clock", "Traveller: Day Seven", new String[]{
                "Day seven. I have stopped counting hours.\n\nI have learned to eat the drop bread. I have learned to kneel at the bell. I have learned that they are not afraid of me, and that is the most frightening thing.",
                "They watch me the way you watch a visitor who has overstayed, with great patience and no words.\n\nI think they are waiting for me to leave. I think they have been waiting for all of us to leave since the very first crossing."}, null),
            new Lore.Entry("clock", "Traveller: The Cashier and the Sea", new String[]{
                "A cashier asked me, quietly, what the sea was.\n\nI said: a great deal of water, moving. It said: how much? I said: more than you could count. It said: and it does not stop?",
                "I said: it never stops. It looked at me for a long time. Then it said, \"That sounds terribly tiring,\" and gave me my change.\n\nI think it was joking. I think it was the first joke I have heard in this place."}, null),
            new Lore.Entry("clock", "Traveller: I Brought a Gift", new String[]{
                "I brought a small clock with a face, a real one, with hands that move.\n\nI gave it to a child. It held it for a very long time. Then it said, \"It is so small.\"\n\nI said it was a clock. It said, \"It is a person.\" And it put it gently down and would not touch it again."}, null),
            new Lore.Entry("clock", "Traveller: I Left", new String[]{
                "I left by the crack at the end of the park.\n\nIt was very strange to go. They all stopped what they were doing and stood, hands at their sides, and watched me go. A policeman took off his cap.",
                "On the other side the air was loud. A great deal of noise, and a very great many people, all moving.\n\nI stood a long time, and I did not know whether I had come home or been taken away."}, null),
            new Lore.Entry("clock", "Traveller: Second Crossing", new String[]{
                "I came back.\n\nThe town was the same. The lamps were the same. But a baker I had met on my first visit looked at me and said, \"You have changed.\"\n\nI said, \"I have been away three days.\" It said, \"We have been here forty thousand hours.\" And it handed me a loaf, warm, and said, \"Welcome, Late One.\""}, null),
            new Lore.Entry("clock", "DSR Recommendation: Close the Seam", new String[]{
                "DSR RECOMMENDATION.\n\nThe crossing into the Clock Dimension is unsafe. The inhabitants are not hostile, but they are not fully independent. A power greater than them places them, feeds them, and takes their parts.",
                "We recommend the seam be closed and the dimension left alone.\n\nCounter-recommendation, filed by a field officer: we are the Late. We are guests. Let us be good ones, and learn what we can before we are asked to leave."}, null),
            new Lore.Entry("clock", "Union Notice: Library Hours", new String[]{
                "CLOCK CO UNION. THE LIBRARY.\n\nOpen: hour 8 to hour 20.\nClosed: otherwise.\n\nBooks may be borrowed for up to forty hours. Late fees: none.",
                "The library does not hold any book about the Union. Please do not ask for one. The librarian will not find it."}, null),
            new Lore.Entry("clock", "Union Notice: Hat Colors", new String[]{
                "HAT COLORS.\n\nPolice: blue. Military: green. Medical: white. Postal: grey. Fire: red.\nBuilders: yellow. Cooks: white and tall.",
                "Please do not trade hats.\nPlease do not wear another's hat to see how it feels.\nIt will feel like a different life. This is not permitted."}, null),
            new Lore.Entry("clock", "Union Notice: Quiet Hours", new String[]{
                "QUIET HOURS. 19 to 6.\n\nAll activity indoors. All lamps on. All doors shut.\n\nIf you hear a knock, do not answer unless you know the knock.",
                "If you hear a bell, kneel.\nIf you hear a step, kneel.\nIf you hear nothing at all, be very quiet, and kneel."}, null),
            new Lore.Entry("clock", "Union Notice: Reporting Anomalies", new String[]{
                "REPORTING ANOMALIES.\n\nIf a door changes color, report it. If a road leads elsewhere, report it. If every lamp lights at once, report it.",
                "Reports are to be made to the nearest officer, who will write them down and file them.\n\nThey are not to be investigated. They are not to be discussed. They are to be kept, quietly, in a drawer."}, null),
            new Lore.Entry("clock", "Union Notice: Welcome to the Placed", new String[]{
                "CLOCK CO UNION. WELCOME.\n\nYou have been placed in the Open. You have a house, a hat, an hour.\n\nBe on time. Be kind. Return what is owed.",
                "You will have questions. We ask you to keep them.\n\nSomeday a tall one will walk the street, and you will kneel, and for the length of a breath you will know the answer to all of them. Until then, be well."}, null),
            new Lore.Entry("clock", "Oosna, in Short", new String[]{
                "For the new placed, who ask.\n\nOosna was the Protector. He is very tall. He has many hands and none of them were ever raised against us.",
                "He went away long ago. We do not say where. We do not say why.\n\nWe say his name at the end of the day, softly, the way you say goodnight to someone in the next room."}, null),
            new Lore.Entry("clock", "DSR Field Note: Momo in the Clock Dimension", new String[]{
                "DSR Field Note. Subject: MOMO.\n\nConfirmed: she follows a crossing party through a seam. She has been seen walking the town's roads at an even pace, never running, and she has never been seen to eat.",
                "The residents flee. The soldiers fire. Neither slows her. Any resident she comes near does not get up again.\n\nNote: she does not appear to hunt the residents. They are simply in her way. Advise all field staff to cross alone, and not to be hunted."}, null),
            new Lore.Entry("clock", "Traveller: She Followed Me In", new String[]{
                "I stepped through the crack and I knew, before I turned, that she was behind me.\n\nYou do not hear her. You feel the air go thin. I turned and she was standing in the road, tall and white, and the whole street was already running.",
                "She did not look at them. She looked at me. I ran into a house and shut the door, and through the window I watched the clock guys scatter like leaves.\n\nShe stood there a long time. Then she walked away. I do not know why. I have not stopped shaking."}, null),
            new Lore.Entry("clock", "Police Report: The White Woman at the Hospital", new String[]{
                "INCIDENT. Hour 17. Hospital, Main Street.\n\nA tall white figure entered by the front doors. Staff and patients ran. Two did not. Two were stopped.\n\nOfficers attended. Tasers were drawn. The figure did not seem to notice them.",
                "She walked the length of the ward and out through the rear wall, as if it were not there.\n\nNote: the Late One she was following was found in the cellar, alive and unhurt. It would not speak. We gave it tea."}, null),
            new Lore.Entry("clock", "Memoir: Everyone Ran", new String[]{
                "I was at the till when I heard the shout. \"She is on Third!\"\n\nI did not stop to think. I dropped the coins and ran, and so did every customer, and the shop was empty in the time it takes to say it.",
                "I hid in the cold room with the cheese. I counted to four hundred. When I came out, the street was quiet and a lamp lay broken on the road.\n\nWe do not know her name. We say \"the White Woman.\" We say it very softly, in case."}, null),
            new Lore.Entry("clock", "Soldier's Log: Four Hundred Rounds, Again", new String[]{
                "LOG. North post, hour 38.\n\nThe tall white figure came through the seam again. Rifles raised. Fire opened at forty paces.\n\nShe walked through it. She did not hurry. She did not look at us. She looked at the ground.",
                "After, the grass was dark in a long line, and the sergeant would not meet my eye.\n\nI have written in the log: \"Engaged. No effect.\" It is the third time I have written it. I would give a great deal to write something else."}, null),
            new Lore.Entry("clock", "A Child's Rhyme", new String[]{
                "Who is tall and who is white,\nwho walks the road in the long night?\nDo not run, do not hide,\nshe knows where the quiet ones abide.",
                "(Teacher's note: the children chant this at the skipping rope. We have asked them to stop. They are not unkind. They are afraid, and a rhyme makes it small.)"}, null),
            new Lore.Entry("clock", "Note: Oosna and the White Woman", new String[]{
                "The old ones say they were never friends.\n\nThey say the Protector kept the hall and the White Woman walked the road, and when the two met in the dark, the lamps went out for an hour.",
                "They say it was she who came for him on the night he left. They say it was not a quarrel. They say it was a kind of tide.\n\nI do not know. I only know that when she walks our street, we kneel to the one who is not here, and we hope it counts."}, null),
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
                "Went up it. Got to where I started.\n\nCame down it. Got to where I started.\n\nI've left my towel on the third step to see which of us moves."}, null),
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
                "Quiet night. Two lamps out behind me, so I changed them. Two lamps out behind me, so I changed them.\n\nI've left you the ladder. I've stopped changing them. They're only ever the ones I've already walked past."}, null));
    }
}
