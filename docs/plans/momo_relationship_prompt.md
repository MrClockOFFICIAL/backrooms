# Prompt: Momo treats every player differently (relationships, gifts and reactions)

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt gives Momo a **separate, hidden relationship with every player**, shaped by how they act and how they text her. It covers three things:
- **Gifts** she leaves in the world, which may be traps.
- **Reactions** when players mention music, games, shows, creators, memes and everyday things.
- **A second line bank** of over 2,500 new lines.

It builds on:
- **The Momo phone prompt** (`momo_phone_prompt.md`) and her **line bank** (`momo_phone_lines.md`).
- **The texting behaviour prompt** (`momo_texting_behaviour_prompt.md`), if it's built.
- **Her existing mind,** in `momo/mind/`: `BehavioralMemory`, `Deception`, `Director`, `Perception`, `Personality`, `Tactics`, and `momo/encounter/`.

**Before you start:**
- Read this prompt, the two line banks and the code it names.
- Check which parts of the phone prompts are built.
- **The relationship and gifts work without the phone.** They change how she acts in the world even if Mobile Networks isn't installed. Only the texting parts need the phone.

Show me a plan that covers:
- how the scores are stored and changed;
- how each relationship type changes her behaviour;
- the gift models;
- how mentions are matched;
- the order you'll build in.

**Wait for my go-ahead.** After each stage the game must build and every test must pass, both with and without Mobile Networks.

---

## 1. Her relationship with each player

### 1a. Four hidden scores
Keep these **per player**, saved with the world, next to her `BehavioralMemory`. Each runs from −100 to 100 and starts at 0:

| Score | Goes up when the player... | Goes down when the player... |
|---|---|---|
| **Affection** | is kind to her in texts; compliments her; plays *Too Hood*; leaves her gifts (1d); doesn't hurt the momolings; answers her questions; says goodnight | insults or swears at her; attacks her; robs her den; hurts momolings; strikes her pictures; blocks or deletes her |
| **Fear** | runs from her; hides; begs; panics (sprints into dead ends); goes quiet when she texts | stands their ground; walks toward her; fights back; texts her calmly when she's close |
| **Respect** | escapes her; lies to her well; sees through her lies; finds rare places; reads her papers; survives a long time | gets caught easily; lies badly (she catches it); dies a lot; repeats the same route |
| **Interest** | texts her often; replies quickly; comes near her; keeps playing; tells her things | ignores her; stays away from the backrooms for a long time; puts her on silent for days |

- **What a single action does:** each change is small, about 1 to 5 points, and big moments are larger:
  - robbing her den costs −30 affection;
  - escaping her five times gives +15 respect;
  - a week of kind texts adds up.
- **The scores drift slowly back toward 0** when nothing happens (configurable), except **grudges** (1e).
- **Show them to operators only,** with `/momo relation <player>`. Never show them to players in the game.

### 1b. Reading the player's texts
- Score each text with **simple, forgiving keyword lists**: lowercase, ignore punctuation, allow common misspellings. Keep the lists in a data file, `data/backrooms/momo_phone/sentiment.json`, so they can be added to:

  | List | Words in it |
  |---|---|
  | **Kind** | please, thank you, thanks, sorry, love, like you, pretty, cute, beautiful, friend, miss you, goodnight, good morning, how are you, are you ok, ty, ily, ❤, :) |
  | **Cruel** | ugly, hate, die, kill, stupid, dumb, shut up, go away, freak (unless she said it first), and swearing *at* her: "fuck you", "bitch" |
  | **Fearful** | help, please stop, leave me alone, im scared, dont, no no, wait |
  | **Bold** | come get me, im not scared, try it, fight me, bring it |
- **Context matters:**
  - swearing in general ("this place is fucked") isn't cruelty to her;
  - swearing *at* her is;
  - "i hate this place" isn't about her;
  - "i hate you" is.

  Look for "you", "u" or "momo" near the word.
- A text can be **mixed** ("im sorry you ugly freak"). Count both.
- Track **patterns** as well as single texts: always kind, kind only when scared, kind then cruel. A player who's only nice when she's close (fear-kindness) gets less affection for it, and she says so (line bank 2, section B).

### 1c. Relationship types
From the scores, each player has one **relationship type** at a time. Work it out when it's needed:

| Type | When | How she texts | How she acts in the world |
|---|---|---|---|
| **Stranger** | All scores near 0 (the start) | Her normal mix from the first bank | Her normal behaviour |
| **Friend** | Affection high, fear low | Warmer, more odd and playful lines, warnings, fewer threats | More often walks away; warns about the Bacteria, the Lodger or storms (a text or a sound); gifts are mostly real; she hunts this player less, but never stops completely |
| **Pet** | Affection high, fear high | Possessive and clingy: "mine", "good", "stay" | Follows more than hunts; stands closer, longer; blocks exits rather than chasing; gets angry if they leave the backrooms for long |
| **Rival** | Respect high, affection middling | Sharp, competitive, game-like: "your move", "good one" | Plays fair-ish: fewer cheap tricks, more clever ones; remembers their escapes and blocks them next time; sometimes announces a "round" |
| **Prey** | Affection low, fear high | Short, cold, hunting | Hunts harder and more often; more deception; gifts are mostly traps |
| **Obsession** | Interest very high, and affection either very high or very low | Floods, photos from behind, jealousy, many texts | Shows up more; more private events (within the cooldown limits); jealous of their friends (1f) |
| **Enemy** | Affection very low, respect high | Cold, clever, spiteful | Targets this player first in multiplayer; uses everything she's learned; no real gifts |

- **Thresholds:** put them in the config.
- **Changing type:** a player moves slowly between types, never jumping across in one step from one text. A change of type can send a one-time text (line bank 2, section C).
- **The type colours everything:**
  - which lines she picks from both banks (each line can carry type tags; untagged lines fit every type);
  - her mood weights;
  - gift odds and trap odds;
  - which tactics she prefers in `Tactics`.
- **Her mood still matters:** a friend can still meet an aggressive Momo. The type shifts the odds; it doesn't fix them.

### 1d. Players can give her things
- **Dropped items:** drop **Almond Water, food or a flower** within a few blocks of her, or in her den. She takes it: the item is gone the next time the player looks. That raises affection (+5 to +10), and she may text about it.
- **Playing *Too Hood*** for her, as already built: +affection.
- **Leaving the momolings alone** in the den: +affection over time.
- **She remembers the first gift,** and mentions it now and then (line bank 2, section E).

### 1e. Grudges and forgiveness
- **Big wrongs leave a grudge,** a separate number that doesn't drift back:
  - robbing her den;
  - killing momolings;
  - striking her pictures;
  - blocking her;
  - a stream of insults.
- **While a grudge stands,** affection can't rise above a cap, and she brings the wrong up (line bank 2, section F).
- **A grudge only fades by:**
  - apologising, several times, sincerely: "sorry" texts while she isn't close;
  - giving her things;
  - time, slowly.
- **When it's forgiven,** she says so once.

### 1f. Multiplayer: favourites and jealousy
- With several players, she has a **favourite**, the one with the highest affection plus interest, and a **least favourite**.
- **Jealousy:** when her favourite texts other players a lot, or spends time close to a friend, she gets jealous:
  - lines about the friend (bank 2, section G);
  - more interest in the friend, sometimes hunting the friend instead.
- She may tell one player what she thinks of another ("your friend is mean to me").
- **She never shows one player another player's private chat.** That rule still holds.

---

## 2. Gifts (which may be traps)

When she likes a player, or wants them to think she does, she **leaves something in their path**.

### 2a. What she leaves
New **3D-modelled gift blocks**. Model each one with proper cuboid shapes, facing and fitted hitboxes, waterloggable where it makes sense, made by scripts in `tools/`, following the mod's prop blocks (`PropBlock`, `pools/PoolBlocks.java`). **Right-click to pick it up**, which gives the item and removes the block.

| Gift | Model | Gives |
|---|---|---|
| **Almond Water bottle** | A standing plastic bottle with a cap and a pale label, liquid inside slightly cloudy. Upright, or lying on its side | Almond Water (the existing item), or the poisoned kind (2c) |
| **Crackers** | A small open packet, a few crackers spilling out | Crackers (the existing food) |
| **Flashlight battery** | A battery on its side, or two standing | A flashlight charge, or a battery item if the mod has one; if not, add one that recharges the flashlight |
| **Chlorine tablets** | A small tub with the lid off | Chlorine tablets (the existing poolrooms item) |
| **A note** | A folded or flat sheet of lined paper, sometimes weighted with a pebble | Opens like the mod's papers (`rdd/Papers`) with her handwriting: one of the notes in bank 2, section I. Notes are written in her texting style |
| **A wall drawing** | A flat decal on a wall: a crude scratched drawing in dark marks (a stick figure that's the player, her, a heart, an eye, a door) | Nothing to pick up. Just there |
| **A photo of you sleeping** | A small printed photo, white border, lying face up | A photo item that shows the player in their sleeping bag, rendered from her position the last time they slept, if the camera render from the phone prompt exists (or the CAMERAS program's render). Without it, a pre-made image of an empty sleeping bag |
| **A tooth** | A single small tooth on the floor or on a shelf | A "tooth" item that does nothing |
| **A lock of black hair** | A small coil of long black hair tied with thread | A "lock of hair" item that does nothing. While it's held, the radio's static is a little worse near her |

- **Placement:** on floors, shelves, tables and window ledges, never floating and never blocking a path. The gift goes where the player is likely to walk soon: ahead on their usual route, in a room they keep returning to, by their sleeping bag, at the end of a dead end.
- **Leave it unannounced, or tell them:** "i left you something by the stairs" (bank 2, section H). If she announces it, the place she names is true.

### 2b. When she gives
- **More often when affection is high,** and for friends, pets and obsessions.
- **Prey and enemies get gifts too,** but those are almost always traps.
- **About one gift per player per 30 to 60 minutes of play** at most (configurable), within her cooldowns.
- **She gives to strangers rarely,** to test them.

### 2c. Real or a trap
**The odds depend on the relationship** (config defaults):

| Type | Real gift |
|---|---|
| Friend | about 85% |
| Pet | about 70% |
| Rival | about 50% |
| Stranger | about 50% |
| Obsession | about 50% if affection is high, 20% if low |
| Prey | about 20% |
| Enemy | about 5% |

**The kinds of trap:**
- **Bait:** the gift is real, but she's waiting close by. A deception tactic: she's in the next room, or arrives within seconds of the pickup.
- **Poisoned:** Almond Water that gives **Hydrolitis** (the existing effect from puddle water) instead of quenching thirst; crackers that give hunger and nausea. **They look exactly like the real ones.**
- **At the edge:** the gift sits at the edge of a pit, a deep pool or an unfinished floor, so reaching it risks a fall.
- **Empty:** a bottle with nothing in it, or a note that just says "made you look".

**After a trap,** she may text about it ("did it taste nice"). **After a real gift,** she may ask if they liked it. Their answer changes affection.

**There are no tells, but there are patterns.** Players who've learned her relationship with them can guess the odds. Never mark which gifts are real.

### 2d. Commands
- `/momo gift <player> [type] [real|trap|bait|poison|edge|empty]` places a gift near the player now, for testing.
- `/momo relation <player>` shows the four scores, the grudge, the type, her favourite and recent changes.
- `/momo relation <player> set <score> <value>`, for testing.

---

## 3. Reacting to mentions (music, games, shows, creators, memes, everyday)

When a player texts her about something she knows, **she reacts with her own opinion**.

### 3a. The topic list
- Put the topics in a data file, `data/backrooms/momo_phone/topics.json`. Each topic has:
  - **a name and aliases:** common spellings, nicknames and misspellings ("ye", "yeezy" and "kanye" are all Kanye West; "fnaf" and "five nights" are both FNAF);
  - **her opinion:** `love`, `like`, `meh`, `dislike` or `hate`;
  - **a category:** music, game, show, creator, meme, food or everyday;
  - **her lines** for it (bank 2, Part J onward).
- **Fill it from line bank 2.** Every topic in Part J onward is a topic, with the opinion marked in its heading.
- **Her opinions never change,** so she's consistent: she always loves Kanye and *Too Hood*, and always hates what she hates. Different players can't talk her into new tastes.
- **She absolutely hates phonk,** more than anything else on the list (bank 2, J34):
  - **Never nice:** she never says anything nice about it, in any mood or type.
  - **Affection:** a phonk mention always costs a little affection, and a player saying they like phonk costs more, and she remembers it.
  - **Playing it near her:** if a tape playing near her has "phonk" in its title, artist or tags (a Walkman, a boombox, a mixing desk or a local tape), she gets angry. She drops her tactic and walks straight at the player, breaks the speaker playing it if she can reach it, and texts about it (J34a).
  - **Her least favourite things:** when asked, phonk comes first.
- She may **ask the player's opinion back** and remember it. She only brings it up again when the player mentions that topic again: "you said you like fortnite i still think about that".

### 3b. Matching
- **Find topic names and aliases** in the player's text as whole words or phrases, forgiving of case and small misspellings. If several match, react to the first or the one she has the strongest opinion about.
- **How often:** she reacts to a mention **most of the time** (about 70%) when she's in a texting mood. Otherwise she ignores it, or her mood line wins.
- **She never brings it up herself.** See 3d.
- **Unknown things:** if the player asks "do you like X" about something not on the list, she answers with one of the "never heard of it" lines (bank 2, section K), and remembers they asked.

### 3c. Rules for real people
- Her opinions about real artists, creators and public figures are **about their work and her taste**: "i dont like his songs", "too loud", "i play it in the walls". Her lines **never accuse a real person of anything, never mention their private life, health or legal troubles, and never joke about anyone's death.**
- For artists and creators who have died, keep any lines kind and about their work.
- This is already how bank 2 is written. Keep to it if you add more.
- **One exception I want: Pooh Shiesty and Gucci Mane.** Momo can mention how Pooh Shiesty was a bitch for trying to rob Gucci Mane. The lines are in bank 2, section J44.
  - **Keep them exactly as written, including "allegedly" or "they say".** The federal charges against Pooh Shiesty (filed April 2026) aren't proven. Don't remove the hedge, and don't add details beyond what the lines say.
  - **Swearing switch:** the lines with "bitch" follow it, and with swearing off she uses the clean versions in J44.
  - **Mention:** if Gucci Mane, Pooh Shiesty or Big30 is mentioned, she can bring it up. She never brings it up on her own (3d).
  - **Config switch:** put these lines behind `phone.topics.pooh_shiesty` (on by default), so I can turn them off later without editing the data.

### 3d. Pop culture only when the player brings it up
**Pop culture only when the player brings it up.** Momo never mentions memes or any pop culture on her own. If the player doesn't bring a topic up, she doesn't either.

- **What counts as pop culture:** anything from the real world outside the game:
  - music, artists, songs, albums and genres;
  - films, shows, anime, cartoons and characters;
  - other games;
  - YouTubers, streamers and creators;
  - memes, internet slang and catchphrases;
  - brands, fast-food chains and named products;
  - famous people;
  - other horror stories and legends (SCP, creepypasta, Herobrine).

  **Minecraft itself** counts too, except for the fourth-wall lines, which have their own switch.
- **What doesn't count:** the mod's own things, like *Too Hood*, the mod's shipped tapes, Almond Water, the levels and the creatures, and things from the phone mod, like Manny and trapeatzbeatz. She can mention those freely.
- **When she may use a pop-culture line:**
  - **The player mentioned it:** their text names that topic or one of its aliases. She can reply about that topic, and keep talking about it for a short time afterwards: about **10 real minutes or 6 of her messages**, whichever comes first (configurable). After that, the topic is closed until the player mentions it again.
  - **The player asked about a category:** "what music do you like", "do you play other games", "whats your favourite movie". That opens the category the same way, so she can name her favourites in it (bank 2, Part O).
  - **The player played it:** a tape playing near her opens that song's topic, and its artist's. Her phonk reaction (J34a) works this way.
- **What she never does:**
  - start a conversation about a pop-culture topic;
  - drop one into an unrelated message;
  - put one in a flood, a voicemail or a gift note unless that topic is open;
  - ask about a pop-culture category (bank 2, U1's music, film and game questions) unless the player opened it.
- **Callbacks** (bank 2, Part W, and the "you said you like {topic}" lines) are used **only as replies** when the player mentions that topic again, never on their own.
- **How the agent marks the lines:**
  - **Tag** every line in both banks that names or quotes a pop-culture topic with its topic, or `[pop]` if it's general.
  - **Untagged lines** must contain no pop culture.
  - **Her line choice** filters out tagged lines unless their topic or category is open for that player.
- **The same rule covers bank 1** (Momo phone prompt), including:
  - its Kanye, Snoop and xaviersobased lines in section 106;
  - all of section 171 (rappers and artists);
  - the artist-style bars and the "yeezy season" line in section 172.

  Those only come up after the player brings up that artist or music. Her own original bars that name no artist, and the "momo season" lines, are free to use.
- **The easter egg numbers** (2813308004, 6789998212) are fine: the player texts the number, so they started it. Her saying 2813308004 in section 128 is just a number, so it can stay.

---

## 4. The new line bank

**Line bank 2 (`momo_phone_lines_2.md`) comes with this prompt.** It has over 2,500 new lines. Put **every line** into the line data with the first bank's, sorted by section, kind and any type or opinion tags. It uses the same kinds (**S** short, **O** odd, **X** sharp), the same *(when true)* and `{slot}` rules, and the same switches (swearing, gore, fourth wall).

It adds:
- **Lines for each relationship type** in common situations (Part A);
- **Reactions to how the player texts** (Part B);
- **One-time lines when the relationship changes** (Part C);
- **Kindness and cruelty reactions, and gifts to her** (Parts D and E);
- **Grudges and forgiveness** (Part F);
- **Jealousy and favourites** (Part G);
- **Gift texts:** announcing them, after pickup, after a trap and asking if they liked it (Part H);
- **The handwritten notes** for gift notes (Part I);
- **Reactions to about 200 topics** across music, games, shows and creators, memes and slang, food and everyday things (Parts J to N);
- **Her favourite things** for when asked (Part O);
- **Fresh general lines** for every mood (Part P).

---

## 5. Config

Add a `relationship` section to `config/backrooms-momo.json`:
- how big each kind of change is, and the drift rate;
- the type thresholds;
- grudge caps and fade speed;
- jealousy on or off;
- **gifts:** on or off; how often; the real-gift odds for each type; which trap kinds are allowed; whether poisoned gifts are allowed;
- **mentions:** on or off; the reaction chance; how long a mentioned topic stays open (`topic_open_minutes`, default 10, and `topic_open_messages`, default 6).

It works with or without the phone mod.

---

## 6. Tests

- **Scores:**
  - kind texts raise affection;
  - cruel texts lower it;
  - swearing about the place doesn't count as cruelty to her;
  - mixed texts count both ways;
  - kindness only when she's close counts for less;
  - scores drift back toward 0, and grudges don't.
- **Types:**
  - setting scores produces each type;
  - a type changes slowly, not in one jump;
  - each type changes her line choice and her tactic weights in the expected direction, over many samples.
- **Grudges:**
  - robbing the den creates one;
  - it caps affection;
  - several sincere apologies fade it, and she says so once.
- **Jealousy:** with two players, the favourite texting the other a lot produces jealousy lines and raises her interest in the other.
- **Gifts:**
  - each gift block places correctly (on floor or shelf, never floating or blocking a path) and picks up into its item;
  - the real/trap split per type is close to the config over many samples;
  - poisoned Almond Water gives Hydrolitis and looks the same as the real one;
  - bait puts her nearby;
  - edge gifts sit at a real edge;
  - the sleeping photo renders or falls back;
  - announced gifts are where she says.
- **Gifts to her:** dropping Almond Water near her removes it and raises affection.
- **Pop culture only when the player brings it up:**
  - **Line scan:** check every line in both banks against `topics.json`'s names and aliases. Any line containing one must be tagged.
  - **Long run:** simulate a long session where the player never mentions pop culture. Momo sends no tagged line: not in texts, floods, voicemails, notes or her questions.
  - **Open topics:** after the player mentions a topic, she can use its lines, and stops after the open window ends.
  - **Categories:** asking "what music do you like" opens music only.
- **Mentions:**
  - aliases and misspellings match their topic;
  - she reacts with lines matching her fixed opinion;
  - unknown topics get "never heard of it" lines;
  - no line about a real person breaks Section 3c (check the data for banned words, such as death, arrest, prison, sick).
- **Without Mobile Networks:** scores still change from actions in the world; types still change her behaviour; gifts still appear; nothing phone-related loads.

---

## 7. README

Under Momo, add a few words: she remembers how each player treats her, she sometimes leaves things for people she likes, and not everything she leaves is safe. Don't list the types or the odds. Add the changelog entry in the mod's usual style, in the version I tell you.

---

## 8. Order of work

1. **Plan:** read everything and show me your plan. **Wait.**
2. **The scores:** storage, changes from actions in the world, drift, grudges, the `/momo relation` command and tests.
3. **Reading texts:** the sentiment lists, context and patterns, and tests. Skip this step without the phone mod.
4. **Relationship types:** working them out, and their effect on her world behaviour and tactics. Tests.
5. **Gifts:** the models, placement, real and trap logic, gifts to her, the `/momo gift` command and tests.
6. **Mentions:** the topic file built from bank 2, matching, opinions and tests.
7. **Line bank 2:** every line into the data, with type and topic tags, and her line choice using the type.
8. **The config,** the README and the changelog.

After each step: build, run every test with and without Mobile Networks, and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.
