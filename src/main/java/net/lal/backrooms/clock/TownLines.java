package net.lal.backrooms.clock;

import java.util.Map;

/**
 * Everything the residents say. {t} the time as they'd say it, {me} themselves, {you} what they call you, {who} somebody else in town, {whose} that
 * one's work, {fam} one of their family, {pal} a friend, {street} where they live, {dead} who has died, {next} the coming hour.
 */
final class TownLines {
    private TownLines() {}

    static final String[] NEW = {
        "{t}. I don't believe I know you, and I know everybody.", "Good day. {t}, if you were wondering. You have the look of somebody who's wondering.",
        "Oh! A new one. You're very soft-looking. {t}.", "You came in by the Twelve, didn't you? They all do. It's {t}.", "Hello. {me}. Pleased to have met you, at {t} exactly.",
        "You've no bar on top. How do you know which way the day's going? It's {t}, by the way.", "Visitors keep to the pavement, and leave by the way they came. {t}. Welcome.",
        "I'm {me}. That's my name and it's {t}. Now you know two things."};
    static final String[] MORNING = {
        "Good morning, {you}. {t} already!", "Morning, {you}! Not a minute to lose, it's {t}.", "{t} and all's well, {you}.", "You're up. Good. It's {t}, some people have been up for hours.",
        "Morning, {you}. My toast was on time. Everything was on time.", "The lamps went out on the strike, did you see, {you}? Lovely.", "Good morning, {you}. Mind the buses, they won't mind you."};
    static final String[] DAY = {
        "Hello again, {you}. {t}.", "{t}, {you}. Where does it go?", "Ah, {you}. Right on time.", "{you}! I was just thinking it was about {t}.", "Good day, {you}. {t} already!",
        "You again, {you}. It's {t}. You're regular, I'll say that for you.", "Hello, {you}. Can't stop. Well, I can. It's only {t}."};
    static final String[] EVENING = {
        "Evening, {you}. {t}. Lamps'll be on before we know it.", "{t}, {you}. I should be getting home.", "Good evening, {you}. The day's nearly wound down.", "Evening. Are you indoors for the night, {you}? It's {t}.",
        "{t}. Supper at seven, {you}. Everybody's supper is at seven.", "Good evening, {you}. Don't be late. For anything."};
    static final String[] NIGHT = {
        "It's {t}, {you}. You ought to be in.", "{t}! What are you doing out?", "I can't talk now, it's {t}.", "Go home, {you}. It's {t}. Go home and shut the door.", "Not so loud. {t}. People are being quiet."};
    static final String[] DOOR = {
        "We're shut. It's {t}.", "Who is it? No. It's {t}. Whoever it is, it's {t}.", "Come back at seven.", "I can hear you're there. I'm not opening it.", "Go away, please. It's after nine."};
    static final String[] COLD = {
        "I've nothing to say to you. Except that it's {t}.", "Oh. It's you.", "Keep your hands where I can see them. {t}, since you ask.", "I heard about you.", "{pal} told me what you did.", "You've a nerve.", "Please move along. I'm counting to sixty."};
    static final String[] FEAR = {"Please don't. Please.", "Stay back! Somebody ring the station!", "Not me, not me, not me.", "I saw what you did.", "Help! It's {t} and I'm frightened!"};
    static final String[] SAD = {
        "{dead} is gone. The house is dark. I keep looking at the time as if it would help.", "We're all going to the cemetery. Two o'clock. {dead} was never late for anything.", "It's {t} and {dead} isn't here to say so.",
        "I left {dead}'s chair where it was.", "They stopped the clock at {dead}'s. That's how it's done."};
    static final String[] WARM = {
        "{you}! Sit down, it's {t}, there's time.", "There's my favourite soft person.", "{you}, I was telling {pal} about you.", "I saved you a minute. Here it is.", "You look well, {you}. You always look different from the last time. I like that.",
        "If you're ever caught out after nine, knock on mine. I might even open."};

    // ------------------------------------------------------------------ small talk
    static final String[] TALK = {
        "They say the weather is the same out past the rim. I wouldn't know. Fields, mostly.", "It hasn't rained since I can remember, and I remember to the minute.", "I like a Tuesday. We don't have them, but I like the idea.",
        "Have you noticed the pavements? Swept at five every morning. I've never met who does it.", "I set my chairs by the tower. They were a little to the left before.", "The bus was four seconds late last year. We still talk about it.",
        "I've lived on this street all my life. It's never moved. That's the good thing about streets here.", "If you get lost, look up. The tower's always in the middle. That's what the middle is.",
        "I had a dream it was half past. Just half past. Nothing before it.", "My grandfather was taller. I think he was a grandfather.", "You breathe a lot, don't you? In and out. It's very regular. I respect it.",
        "The big hand passes my bedroom window once an hour. You get used to it. You'd miss it.", "There's a bench in the Seven where the clocks don't reach. People sit there when they want to be late.",
        "People ask what's inside the tower. Stairs. Mostly it's stairs.", "I've a watch, but only for company.", "Isn't it a beautiful {t}?", "Do they have a tower where you come from? How do you all agree on anything?",
        "I walked all the way round the ring road once. I arrived exactly where I'd started, but older.", "I like your hat. If that's a hat. If it isn't, I still like it.", "One day I'm going to be early. Nobody will know what to do.",
        "They built the Eleven to be finished by spring. They didn't say which.", "The lamps in the Eleven never did take. It's something in the ground.", "Don't lean on the fence in the Ten. They're very particular about that fence.",
        "The rich ones in the Nine have a clock in every room, and they all say something different. That's what money does.", "Low Town was here first. Before the hands, my old aunt said, but she said a lot of things.",
        "The canal? It runs clockwise. I don't know who told it to.", "You can hear it if you lie on the floor. The whole street, going round underneath.", "I never go down a manhole. It isn't that I'm afraid. It's that they aren't.",
        "I counted the steps to the bakery. Same as yesterday. Phew.", "There's a paper in the library about where we came from. It's always out.", "My left leg's a second slow. Doctor says leave it."};
    static final String[] GOSSIP = {
        "Have you met {who}? {whose}. Keeps three calendars and trusts none of them.", "{who} was two minutes late on {day}. We don't bring it up.", "Between us, {who} winds the kitchen clock twice.",
        "{who} and {pal} aren't speaking. It was over a quarter of an hour.", "You didn't hear it from me, but {who} has been seen walking anticlockwise.", "{who} is getting on. You can tell by the ticking.",
        "I saw {who} out after nine. Standing under the lamp. Not waiting for anybody.", "{who} says there were thirteen once. Well. {who} says a lot of things.", "{who} is the kindest soul in the {hour}. Don't tell them I said so.",
        "{who} asked after you. I said you were soft but regular.", "If you want something mended, ask {who}. If you want it mended properly, don't.", "{who} hasn't been the same since the funeral. None of us have been the same, but {who} noticed.",
        "I lent {who} an hour. I'll not be seeing that again.", "{who}'s been buying candles. A lot of candles.", "They say {who} has a room to let. They say it has a view of the hand going by.", "{who} is {whose}, you know. Very good at it. You'd never guess to look.",
        "{who} once met somebody who didn't know what time it was. Dined out on it for a month."};
    static final String[] ABOUT_YOU = {"{pal} says you helped out. That's a good thing to be known for.", "Everybody's talking about you, {you}. Kindly.", "I hear you're reliable. That's the best there is.", "You're the one who's good at favours. {who} told me."};

    // ------------------------------------------------------------------ work
    static final Map<String, String[]> WORK = Map.ofEntries(
        Map.entry("cashier", new String[]{"That'll be nothing. We do the sums for the pleasure of it.", "Next! Oh, it's only you. Next!", "Everything on that shelf is a clock. Everything on that shelf is a hat. I don't know what's on that shelf.", "Exact change only. Nobody's ever had it."}),
        Map.entry("barber", new String[]{"Take a seat. What are we polishing?", "I trim the bars. A quarter inch and the whole day feels different.", "You've got all that growing out of the top. We don't get much of that."}),
        Map.entry("baker", new String[]{"In at five, out at six, sold by seven. Bread doesn't wait.", "Every loaf rises on the hour. You can't rush it and you can't stop it.", "I make twelve of everything. Twelve. I don't make a thirteenth. Don't ask for it."}),
        Map.entry("cook", new String[]{"Soup's on at twelve. It isn't soup until twelve.", "Eggs. Three minutes. I've never once been wrong.", "They all want the pie. There's always one slice left over. I throw it out the back and don't look."}),
        Map.entry("waiter", new String[]{"Sit anywhere. Not there.", "Your table's ready. It's been ready since you were outside.", "The usual? You haven't got a usual. We'll start you one."}),
        Map.entry("barman", new String[]{"The Slow Hand's the only place in town with a wrong clock. Five minutes fast. It gets them out by eleven.", "What'll it be? It'll be oil. It's always oil.", "They tell me things in here. I nod. That's most of the job."}),
        Map.entry("teacher", new String[]{"Today we did ten past. Tomorrow, eleven past.", "They're good children. They only ask about it in the spring.", "Sit up. Oh. Not you. It's a habit.", "One of them drew a clock with no hands. We've spoken to the parents."}),
        Map.entry("pupil", new String[]{"I can count to twelve. I'm not allowed to say what comes after.", "We're learning the big hand. The little hand's for next year.", "Are you made of meat? Miss says you're made of meat.", "I'm going to be a bus.", "I can hold my breath till the next chime. Can you?", "My friend saw a tall one with no face. My friend's in trouble."}),
        Map.entry("librarian", new String[]{"Shh. {t}.", "Overdue books are not spoken of. There was one. We don't have that shelf now.", "There's a map of the pipes in the back somewhere. And a letter about a door in the ground a long way from here. Nobody's asked for either."}),
        Map.entry("medic", new String[]{"Tick for me. No? Hm. Interesting.", "Mostly it's bent bars and dropped seconds.", "If you ever hear a click when you turn your head, come straight to me.", "He'll be right as a trivet. She'll be right by six."}),
        Map.entry("fire", new String[]{"No fires since the last one.", "Down the pole in four seconds. I've a certificate.", "We test the bell at noon. Nobody minds, it's noon."}),
        Map.entry("post", new String[]{"First post at six, second at twelve. There's no third post. There used to be.", "I've a letter here for a house with no number. I've had it for years.", "Everyone gets a card on their hour."}),
        Map.entry("clerk", new String[]{"I file the minutes. Somebody has to.", "Form Twelve, in triplicate. No, there isn't a Form Thirteen.", "You'll want the next window. You'll want it at half past."}),
        Map.entry("clockmaker", new String[]{"Springs to the left of me, cogs to the right. I go home covered in brass.", "Everything here goes into the tower in the end. Everything.", "We made a hand once that nobody ordered. It was collected.", "Mind your fingers. How many have you got? Ten? That's very nearly enough."}),
        Map.entry("builder", new String[]{"It'll be done when it's done. It won't be done.", "We put this wall up yesterday. We put it up every yesterday.", "Behind that front? Nothing. That's the front. That's all of it. Lovely front."}),
        Map.entry("gardener", new String[]{"The hedges want doing at four. They get upset otherwise.", "Flowers open at six. All of them. You can hear it.", "I don't dig past two feet. There's machinery."}),
        Map.entry("butler", new String[]{"The household is at home. The household is always at home.", "One polishes the clocks on the hour, and oneself on the half.", "You'll find the garden shed is private. Entirely private. Good day."}),
        Map.entry("actor", new String[]{"We do the same play every night. One of these nights it'll end differently.", "I'm on at eight. I'm always on at eight. I'm somebody else until ten.", "The audience claps in time. It's terrifying, actually."}),
        Map.entry("police", new String[]{"Move along. Or stay there. But decide.", "Anything to report? No? Good. That's going in the report.", "We don't have crime. We have an incident every so often, and then we have a cell.", "Out after nine and I'll want to know your business."}),
        Map.entry("soldier", new String[]{"This side of the fence is ours. That side's yours. Remember which side you're on.", "Can't say. Can't say that either.", "We guard it. I'm not told what it is. I'm told it's quiet."}),
        Map.entry("driver", new String[]{"Doors close at twenty past. Not twenty past and a bit.", "All stops, One to Twelve. Hold on tight, please.", "I've never missed a light. We haven't any lights. But I've never missed one."}),
        Map.entry("foreman", new String[]{"Shift changes on the strike. Everything changes on the strike.", "Keep behind the yellow line. It's yellow for a reason. The reason's Harold."}),
        Map.entry("banker", new String[]{"We save time here. It's the only thing we save.", "Your balance is four minutes. Spend it wisely."}),
        Map.entry("judge", new String[]{"Sixty days or sixty minutes. I forget which I gave him.", "I find in favour of whoever was here first."}),
        Map.entry("mayor", new String[]{"Welcome to our town! Population: correct.", "I wind the first clock of the year. It's mostly ceremonial. It had better be.", "The tower is perfectly safe. It strikes twelve. That's what it strikes."}),
        Map.entry("keeper", new String[]{"You climbed all the way up? Then you know how many steps there are. Don't tell me, I'm saving it.", "I grease the wheel, I listen, I grease the wheel.", "Behind the Twelve? A cupboard. It's locked. There's no key. If you had one it wouldn't fit.",
            "It takes a hand to stop a hand. My father said that. I never knew which he meant.", "You feel it in the floor before you hear it. Eleven of them I like. The last one I count twice."}));
    static final String[] IDLE_JOB = {"I'm retired. I used to be a quarter to.", "I don't work. I pass the time. It passes me back.", "I sit, mostly. Somebody has to use the benches."};
    static final String[] RICH = {"One doesn't work. One presides.", "We had the clocks imported. From the next street.", "You must come to the party. It's at eight. It's always at eight. We've never found out whose it is.", "Mind the lawn, it's combed."};

    // ------------------------------------------------------------------ moods and moments
    static final String[] TIRED = {"I could sleep for eight hours and thirty minutes. I will, in fact.", "Long day. They're all the same length, but long.", "I'm run down. It's only {t} and I'm run down."};
    static final String[] SCARED = {"Did you hear a scream earlier? No? Then neither did I.", "Somebody was hurt today. In the street. In front of everyone.", "I've checked the lock four times. I'd like to make it five."};
    static final String[] LATE = {"I'm late. I'm eleven seconds late. Oh, don't look at me.", "No time, no time, it's {t}!", "Walk with me, I'm expected.", "Can't stop, they'll have started the soup.", "Mind out, {you}, I'm due!"};
    static final String[] LOOKED = {"Looked up? Nobody looked up.", "I wasn't doing anything. We weren't doing anything.", "Did I stop? I don't stop."};
    static final String[] THIRTEEN = {"Last night? Twelve strikes, and then morning. That's how nights go.", "There's no such time.", "It didn't happen. I slept very well. We all slept very well.", "You must have miscounted. It's easy to do when you're frightened.", "Twelve. It was twelve. Why would you say that to me?"};
    static final String[] STRANGE = {"I'm sorry, have we met? {t}.", "I don't know you. I'd remember. I remember everybody.", "You've mistaken me for somebody. People do."};
    static final String[] FAMILIAR = {"There you are! How was the wedding?", "{you}! You haven't changed since we were at school.", "You left your coat at ours. I've been meaning to bring it round. It's a very small coat.", "I kept your room just as it was."};
    static final String[] INTRUDER = {"Can I help you? This is my house.", "You're in my kitchen. It's {t} and you're in my kitchen.", "Were you expected?", "The front door's just there. It's the way you came in.", "I'll give you till I've counted twenty."};
    static final String[] POLICE_NIGHT = {"Evening. {t}. What's your business out at this hour?", "You there. Where do you live?", "It's after nine. State your business, please."};
    static final String[] POLICE_OK = {"On your way, then. Straight home.", "Right you are. Keep under the lamps.", "I've written it down. Go on."};

    // ------------------------------------------------------------------ the old one in the Low Town, a piece at a visit
    static final String[] OLD = {
        "You were out in it. I can tell. You've got it on your shoes. Sit down. No. Don't tell me what you saw, I'll only have to say I didn't.",
        "It goes to thirteen. There, I've said it. My father said it to me, and he stopped the next week. Come back another day.",
        "They don't remember because they aren't there. The body stands and looks at the tower and nobody's in it. I woke up in mine once. I was a boy. I've never properly gone back to sleep.",
        "There's one of us that walks. It had a face, same as anyone. It was the keeper, before the keeper before this one. It climbed up behind the Twelve to see what an extra hour was for.",
        "It can't see you if you're facing the right way. It thinks you're one of them. It only wants somebody who's looking somewhere else. I think it's lonely. That doesn't make it kind.",
        "It won't go down below. Something bigger goes round down there, and it knows what it's made from. If you can't get to a door, get to a drain. But keep your hands in, they go so fast.",
        "The tower lost a hand once. The little quick one, the second hand. That's when it started. Soldiers have it, up in the Ten, down under. They think it's a weapon. Maybe it is.",
        "Put the hand back behind the Twelve and it'll keep to twelve. For a week, about. Then they come and take it out again. They always do. I think they've got used to the extra hour.",
        "That's all of it. That's all I know. It's {t}. You'd better go. You'd better go and be somewhere else, and be there on time."};
}
