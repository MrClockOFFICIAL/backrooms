package net.lal.backrooms.level1.halls;

/** What the people of the three settlements say. (All of it written for this.) */
final class Lines {
    private Lines() {}

    static final String[][] NAMES = {
            {"Odell", "Marisol", "Tamsin", "Brandt", "Ife", "Corin", "Yusra", "Pell", "Hollis", "Anneke", "Dov", "Quill"},
            {"Mrs. Aldous", "Renko", "Bettany", "Oskar", "Lum", "Saffi", "Gantry", "Mo", "Percival", "Delphine", "Tuck", "Ines"},
            {"Dr. Voss", "Nurse Abel", "Juno", "Emeric", "Sister Wren", "Kaveh", "Lindqvist", "Noor", "Hettie", "Bram", "Orla", "Teo"}};

    /** Said first: to somebody they've no quarrel with; to somebody they like; and to somebody they don't. */
    static final String[][] HELLO = {
            {"You're new. You've got that look, like you're still counting exits. Come in, sit down.", "Mind the wire. Welcome to Lantern Hall.", "On your own? Not any more. Not till you want to be.", "Good, a person. We'd begun to think that floor was empty."},
            {"Looking is free. Touching is a conversation.", "Come in out of the grey. What have you got?", "Everything here has a price and the price is fair. That's the whole idea.", "Shut the gate behind you. Well, there's no gate. But do the motion."},
            {"Sit. Show me your hands. All right, you'll live.", "Ward Nine. If you can walk, walk to that bed there.", "You're the right colour, at least. We don't always get that.", "Quiet voices, please. Some of them have only just dropped off."}};
    static final String[][] WARM = {
            {"There they are! Somebody move up, make room.", "We put you on the map. Only a small dot. A good dot, though.", "You've walked for us, so we'll walk for you."},
            {"Ah. My favourite kind of trouble. Your prices are on the left-hand side of the page.", "For you I'll open the good box.", "Your credit's good here. I don't say that. Write down that I said it."},
            {"You again, and in one piece. That's how I like it.", "There's a cup by the lamp with your name on it. Somebody misspelt it. Sorry.", "If you're here to help, wash your hands. If you're here to rest, that's helping too."}};
    static final String[] COLD = {"We know what you did. Walk on.", "Nothing here is for sale to you. Not even the time of day.", "You're not bleeding, so you don't need us. Goodbye."};

    /** Said if they're asked for more. */
    static final String[][] TALK = {
            {"Count your steps. Then don't believe the count. Then count again anyway.",
                    "See cloth on a pillar, that's one of ours. Cloth doesn't lie. The numbers on the pillars do, sometimes.",
                    "I passed bay forty-one twice this morning. I hadn't turned round.",
                    "The exit signs? I followed one for an hour. It pointed at a wall. On the wall was another exit sign.",
                    "Smilers can't stand a beam. Hold it on them, count one, and they're gone. Don't count two. Don't need to.",
                    "If the lights go, stand still. It's the people who run that we go looking for.",
                    "There's a green place. Birds, sun, the lot. Eat your lunch there. Don't have supper there.",
                    "We found a door with a corridor behind it, and in the corridor was a barber's chair. Nobody sat in it. We've got rules.",
                    "Everything past the ramp was drawn by Tamsin. Everything past that was drawn by Tamsin, tired.",
                    "First rule of the big map: pencil.",
                    "A crate that wasn't there a minute ago isn't a present. Look in it before you put your hand in it.",
                    "Yes, the lime's a bit much. You saw us from sixty metres off, though, didn't you?",
                    "I used to deliver parcels. I was good at it, too. I knew every street. Ha.",
                    "Tie something to a pillar if you mean to come back to it. The place seems to respect that.",
                    "We walk in fives. Four to carry one.",
                    "Someone asked me what floor this is. I said ours."},
            {"Alloy off the cars, water out of the crates, and somebody always wants a robot. Don't ask me about the robots.",
                    "Money? I had a man offer me money once. I still have it. It's a very nice bookmark.",
                    "We don't give things away. People who get things for nothing wait to be given things, and then the lights go out.",
                    "Those crates turn up by themselves. We just turn up shortly after.",
                    "Two floors up they've got a stack higher than my house was. We don't touch the bottom one. Nobody touches the bottom one.",
                    "I weigh everything twice. The place shaves a bit off between weighings. I've got it in the book.",
                    "The water in the far aisles isn't deep. It's only that it's in the wrong places.",
                    "Those lime fellows will walk you anywhere for nothing. Lovely people. Hopeless business.",
                    "A battery is an hour and a bit of not being eaten. So tell me again it's dear.",
                    "Our strongroom has eleven safes in it, and we know what's in six.",
                    "If it says it's a tin of nails, shake it. If it stops rattling before you stop shaking it, put it back.",
                    "The Ward pays in bandages. They're good bandages. You can buy anything with a good bandage.",
                    "I had a shop, before. It had a window. I do miss the window.",
                    "Never open the frosted ones quickly.",
                    "We argued for a week about what to call this place. The Counting House won by one. We counted.",
                    "Bring me a ball of yarn and I'll be civil all day."},
            {"The brown water gives you the shakes. Then it gives you other things. Boil it, or better, don't.",
                    "Glass in the hand, cold in the fingers, something in the lungs. That's crates. Always crates.",
                    "If someone comes in with leaves on them, don't pull. Sit them under the lamp and wait. They come back, mostly.",
                    "We're called Ward Nine because the sign said so. We never did find the other eight.",
                    "The arches help. People sleep under an arch. They won't sleep under a flat ceiling. I've written that down somewhere.",
                    "You can go a long time without food here. You can't go any time at all without somebody to talk to.",
                    "I was a vet. Don't tell the others. Well, tell them. They're all much better since.",
                    "Almond Water, a blanket, an hour. That's most of medicine.",
                    "There's a tap running somewhere, down one of those passages. I hear it in the night. Nobody's to go and turn it off.",
                    "The generator's got a cough. I've listened to its chest. It'll outlast me.",
                    "When the lamps go in the hall outside, ours don't. I don't ask it why. I say thank you.",
                    "Keep your bandages dry and your socks drier.",
                    "The site crew don't come in. We've waved. They work around you as though you were a pipe.",
                    "Somebody left an old infirmary down one of those doors. All the beds made. It's better stocked than we are, and none of us will go.",
                    "You've been talking to yourself. It's all right. Just let me know if it starts being the one to begin.",
                    "Rest isn't the same as stopping. Lie down."}};

    /** A patrol, coming up to somebody. */
    static final String[] MET = {"\"Easy! We're people. You all right?\"", "\"Told you I heard feet. Hello there!\"", "\"Lantern Hall patrol. You lost, or just walking?\"", "\"Hold the light down, it's one of us. Well. It's one of somebody.\""};
    static final String[] WAY = {"Stay between us. If it goes dark, stand still and we'll light it.", "Right. Nobody count out loud, it only makes it worse.", "Off we go. Keep up, and shout if you can't."};
    static final String[] WAIT = {"\"Hold up. They're behind.\"", "\"Take your time. It's not as if it's getting any nearer.\"", "\"We'll wait.\""};
    static final String[] HERE = {"\"And that's home. Go on in, there's something hot.\"", "\"Lantern Hall. Every time I'm surprised it's still where we left it.\""};
    static final String[] LOST = {"I can't find you a way from here. I'd have to draw it first. Follow the cloth.", "Not from this spot. It's moved on us again. Look for our colour on the pillars."};
    static final String[] HURT = {"\"What are you doing?!\"", "\"Hey! Hey! They've turned!\"", "\"Get back from them!\""};
    static final String[] THIEF = {"\"That's not yours.\"", "\"We can see you, you know.\"", "\"Put it back. No? All right. I'll remember.\""};
}
