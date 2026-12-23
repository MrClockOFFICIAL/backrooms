# Prompt: Texting Momo (Mobile Networks integration)

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt lets players **text Momo** on the phone from the mod **Mobile Networks** (`mobilenetworks` 5.25.0+fabric.26.3). She may text first, the player can text back, and she behaves like herself: deceptive, observant, sometimes childish, sometimes frighteningly clever.

**Before you write any code:**
1. Read this prompt in full.
2. Read the code it names.
3. Look inside the Mobile Networks jar I give you.
4. Show me a plan that says:
   - how you'll connect to the phone mod, and which of the options in Section 1 work;
   - how you'll keep the game running without it;
   - the order you'll build in.

Then **wait for my go-ahead**. After each stage the game must build and every test must pass, both **with and without** Mobile Networks installed.

---

## 0. What Mobile Networks is (from looking inside the jar)

- **What it has:**
  - a phone item;
  - a **Messages** app with typed texts and photos;
  - a **camera** with a gallery (photos are 512×512 JPEG);
  - **calls**, through a Simple Voice Chat plugin, so only with `voicechat` installed;
  - **Maps** and **Gram**, a social app;
  - shops, banks and delivery.
- **Its main classes:** the entrypoints are `com.nathan.mobilenetworks.MobileNetworks` (main) and `...client.MobileNetworksClient`. The ones that matter here:
  - `MessagesNetwork`, the server side of texting. It has a **private** `Service` holding a `MessageRepository`, a worker thread pool and the network payloads (`SmsRequestPayload`, `SmsReplyPayload`, `SmsNoticePayload`, `SmsPhotoPayload`, `SmsUploadPayload`).
  - `messages/MessageRepository`. Its methods include `createProfile(...)`, `profiles(...)`, `sendPrivate(...)`, `sendOperator(...)`, `reply(...)`, `list(...)`, `page(...)`, `unread(...)` and `stage(...)` for photos.
  - `messages/MessageModel`, with the `Message`, `Contact`, `Chat`, `Profile` and `Summary` records.
  - **`MessagesNetwork.operatorNotice(MinecraftServer, String, String, UUID, String)`: the only public static way in.** The phone mod's billing uses it to text a player as the "operator". It shows in the phone as *Operator SMS*.
  - `PhoneCalls` and `calls/CallEngine`, for calls.
  - `photos/PhotoFiles`, for the gallery.
  - `MobileNetworkData`, `SignalStrength` and `NetworkCoverageMonitor`, for signal, coverage and plans.
- **Characters that text already exist:** `MannyDeals` (a dealer) and `FoodPlug` (a delivery driver). Each has written line pools by situation (`GREET`, `ASK`, `STATUS_NEAR`, `ANNOYED`, `SORRY`, ...), a typing indicator (`typing(...)`) and timed replies. They run inside the phone's apps (`AppsState`), not Messages. **Study how they work**: it's the pattern for Momo.
- **Texts need signal.** Coverage comes from antennas and servers that players build, plus a plan with a message allowance. With no coverage the phone says *No service*. **The backrooms have no antennas, so normally nothing sends there.**
- **Numbers:** players get a phone number of **1 to 9 digits**. Profile names are 3 to 20 letters, numbers, full stops or underscores, and there's a limit of 64 profiles per server.
- **Vanilla chat is disabled** while it's installed: players talk through the phone. Check that the backrooms mod's own messages still show (system messages, action bar, papers, `/backrooms` replies). If any don't, tell me.
- **There's no API for other mods.** The licence is **All Rights Reserved**.

---

## 1. Connecting to it

### Rules
- **Optional.** The backrooms mod must run exactly as now without Mobile Networks. Add it under `suggests` in `fabric.mod.json`, never `depends`. Check with `FabricLoader.getInstance().isModLoaded("mobilenetworks")`.
- **Separate.** Put all the phone code in its own package (`net.lal.backrooms.momo.phone`), loaded only when the phone mod is present, so no phone class is ever touched without it.
- **Don't include or copy anything from it.** Its licence is All Rights Reserved:
  - Don't commit the jar to the repo.
  - Don't shade or bundle it.
  - Don't copy its code, textures or strings.

  Compile against it only from a local file that's git-ignored (for example `libs/local/`, documented in the README for developers), or use reflection, so a normal build works without it.
- **Fail safe.** If the phone mod changes and something can't be found (a class, method or field), log one clear warning, switch Momo's phone features off for the session, and carry on. Never crash. Check the phone mod's version at startup. If it isn't a version you've tested, warn once and try anyway.
- Everything server-side, so it works in multiplayer. The client only needs what the phone mod already shows.

### How her texts get into the phone (try in this order, and tell me which works)
1. **A real Messages contact.** Reach the `MessageRepository` inside `MessagesNetwork`'s private `Service`, by reflection or a small mixin accessor:
   - make Momo a profile;
   - put her messages in a private chat with the player;
   - **read the player's replies to her**, by watching that chat on the server tick or by a mixin on the point where a player's text is stored.

   This is the best experience, with her name, her picture, a normal chat and real replies. It's also the most fragile.
2. **A chat like Manny's,** inside the phone's apps, if that's easier to hook than Messages and still looks and feels like texting.
3. **Operator texts** through the public `operatorNotice(...)`. This is stable, but it may show as *Operator SMS* and may not take replies. Use it only as a fallback for her messages if 1 and 2 fail. Say what's lost.

Make her texts reach the player **even with no coverage**, in the backrooms and wherever else she's allowed (Section 3). **The player's texts to her also go through with no service**, and nothing else does: she's the only one who can reach you down there. Her messages don't use the player's message allowance.

If the photos, calls, friend impersonation or "your own number" features (Section 7) can't be done with the access you find, tell me which, and leave them out cleanly. Don't fake them in a way that breaks the phone.

---

## 2. Her contact

- **Hidden until she texts you.** Momo's contact and chat **don't exist on a player's phone until she sends that player her first text, in the backrooms.**
  - **She may never text a player at all.** Nothing guarantees it.
  - Before her first text, texting her number gives the same result as texting a number that doesn't exist.
  - Her first text always happens **in the backrooms**, never in the overworld.
  - Each player's contact is their own: she texting one player doesn't add her to anyone else's phone.
- **Name:** `momo`, all lowercase.
- **Number:** **(131) 513 1519**, shown exactly like that wherever the phone shows a contact's number.
  - The phone mod's numbers are only 1 to 9 digits, and hers is 10. Find a way to show the full number (for example as display text on her profile or in the chat header) **without assigning it in the phone mod's number system**, so it can't collide with a player's number or break number checks.
  - If it can only be shown as the profile name or in her first message, tell me.
- **Profile picture: the photo I attach, the well-known Momo face.** I've decided to ship it in the mod as her profile picture.
  - Save the original as I give it to `references/momo_phone/avatar_original.webp`.
  - Convert it to a **512×512 JPEG**, which is the size and format the phone mod needs for profile photos. Crop to a square, centred on her face, keeping both eyes, the smile and the hair either side, and resize cleanly. Save it as `assets/backrooms/momo_phone/avatar.jpg`. Do the conversion with a script in `tools/` so it can be redone.
  - **Players can replace it locally:** if `config/backrooms_momo_avatar.jpg` exists, it's used instead. Document this in the README.
  - In the README's credits, note that the profile picture is a photo of the "Mother Bird" sculpture by Keisuke Aisawa (Link Factory).
  - If the photo can't be set from outside the phone mod, tell me.
- **The contact can't be got rid of** (see Section 7): blocking or deleting her has consequences, and the chat comes back.

---

## 3. Where she can be texted

| Where | Momo |
|---|---|
| **Any backrooms level** (Level 0 and every dimension under `backrooms:`, the secret levels included) | Fully active: she can text first, reply and send photos. The phone has no service here except for her |
| **The overworld and other non-backrooms dimensions, before an RDD has ever opened in that world** | **She can't be texted.** Your texts to her fail as *Not delivered*. She never texts you |
| **The overworld after an RDD has opened in that world at least once** | **She can be texted**, even if that RDD has since closed or been destroyed. She replies, more slowly and more sparingly than in the backrooms. She only starts conversations here very rarely (a config number, default very low). The phone's normal coverage rules still apply to everyone else, but her messages ignore coverage |

- **"An RDD has opened"** means a Reality Displacement Device's rift opened, in `rdd/RddController` (see `openRift(...)` and the logs it writes) and `rdd/RddPortals`. Store a **world-wide flag** in the world's saved data the first time any RDD in that world opens. It never resets, unless `/backrooms reset` is used and I tell you it should; ask me. The old rifts made with the Electromagnetic Sensitive Block **don't count**: only the RDD does.
- **She still has to have texted that player first in the backrooms.** The overworld rule only unlocks texting someone who already has her contact.

---

## 4. When she texts first

- **Rare and never certain.** She may text a player once in a long while, or never.
- **Most likely just after something with her:** an encounter, being seen by her, escaping her, the den, striking one of her pictures, *Too Hood*. Very rarely, out of nowhere.
- **It runs through her existing mind** (`momo/mind/`: `Director`, `Deception`, `BehavioralMemory`, `Perception`, `Personality`, `Tactics`, and `momo/encounter/`). A text is one more thing she can choose to do. It **shares the cooldowns of her private, only-for-you events**, so the phone never makes her events more frequent.
- **Her first text ever** to a player comes after a close encounter in the backrooms (examples in `momo_phone_lines.md`, Section 1 and Section 144).
- **Unread messages pile up** if the player doesn't answer, and the phone buzzes more often as she gets physically closer.

---

## 5. How she writes

### The style
- **All lowercase**, with almost no punctuation.
- **Sometimes words run together** ("areyou", "comingto").
- **Run-on sentences** and odd grammar now and then.
- **The occasional `:)`.**
- **She never explains herself.** No emoji except `:)` and `♪`.

### The mix: short, odd and sharp
Every line belongs to one of three kinds:

| Kind | What it's like | How often (default) |
|---|---|---|
| **Short** | One to three words: "close", "liar", "found you" | about 40% |
| **Odd** | Clumsy, childlike, a little stupid: joined words, strange grammar, silly asides ("you are fast like a rabbit i like rabbits") | about 35% |
| **Sharp** | Calm, clever and specific. She uses real things she knows about the player, thinks a step ahead and gives information as a threat ("you always take the left hall im already at the end of it") | about 25% |

- **Her mood shifts the mix.** Her moods are watchful, curious, deceptive, aggressive, patient, detached and investigative:
  - curious and detached lean **odd**;
  - aggressive leans **short**;
  - deceptive and investigative lean **sharp**;
  - watchful and patient lean **short** and **sharp**.
- **A sharp line usually follows an odd one.** The player relaxes because she seems silly, then she says something she shouldn't know.
- **She's intelligent.** Even the odd lines are a choice, a game she's playing, never real stupidity. She must never sound like a random-text generator.

### Written, not generated
- All her lines are **written in advance** and kept in a data file (`data/backrooms/momo_phone/lines.json` or similar). There's no AI and no free generation.
- Lines are sorted by **situation** and **kind**, and can have **slots** filled from the game:

| Slot | What it holds |
|---|---|
| `{dir}` | The way the player usually turns |
| `{place}` | Where the player is |
| `{item}` | Something in the player's bag |
| `{lies}` | How many times they've lied to her |
| `{friend}` | A friend's name |
| `{time}` | How long since they last saw her |
| `{health}` | Hurt, limping or near death |
| `{died_where}` | Where they last died |

- **Sharp lines are only used when their facts are true.** "you picked up the almond water" only if they did.
- **She never repeats a line to the same player** until most of that situation's lines have been used. Remember used lines per player.
- **Typing:** before each message, a typing indicator if the phone can show one. It's sometimes long for a short message, and sometimes it stops and starts again without a message ever coming (watchful).
- **Timing:** short and aggressive replies come almost at once; patient ones minutes later in game; detached ones may wait until much later.

---

## 6. When the player texts her

Read what the player writes with simple, forgiving keyword matching: lowercase, ignore punctuation, allow common misspellings. It doesn't need to understand everything, and most messages fall back to her mood's general lines.

- **Texting her has a cost.** Every message tells her roughly where the player is:
  - one text might do nothing;
  - several in a short time make her curious, then make her come looking.

  Feed this into her `Perception` and `Director`.
- **Places.** If the player names a place, she goes and searches there. That includes:
  - a level name;
  - "basement", "pools" or "parking lot";
  - "left", "right", "up" or "down";
  - "den".

  - **Lying works at first.** Lie, and she goes the wrong way.
  - **She remembers lies** in her `BehavioralMemory`. After one or two, she stops believing the player: she says so, and searches where they *didn't* say, or where they really are.
  - **Trying to be clever** ("im going to the poolrooms" to send her away) gets a sharp line that sees through it, at least sometimes.
- **Keywords with special reactions:**

| The player writes | She |
|---|---|
| **Begging** (sorry, please, stop, leave me alone) | Sometimes calms and walks off, sometimes the opposite. Her mood decides |
| **Her den or the momolings** | Turns angry. If they've robbed the den, a sharp line counts what's missing |
| **Her pictures** | Warns them not to strike one. If they have, she says so |
| **"too hood"** | Answers `♪` or an odd happy line. If they then play the song, the intercom rule applies: one time in three she comes to listen, harmless, until it ends |
| **Who are you, what are you** | Never a straight answer |
| **Threats or insults** | Usually a short, cold reply, or nothing, and more interest in them |
| **Anything else** | Her mood's general lines, or an echo of the player's own words, sometimes slightly changed |

- **Echoing:** she often sends the player's own message back, sometimes word by word, sometimes changed. She uses their real text, cleaned of anything that isn't letters, numbers and simple punctuation.
- **Read receipts and silence**, if the phone supports them. A message can be marked read with no answer; that's part of her.

---

## 7. Special messages

Build each of these only if the access you get allows it (Section 1). Otherwise leave it out and tell me.

- **The photo from behind:** a 512×512 JPEG rendered **from Momo's real position and eye height at that moment**, looking at the player. Use the same way the research computer's CAMERAS program already renders a view (`rdd/Cameras.java`). Send it in her chat with a line. If she isn't loaded or near, she doesn't send it.
- **A hallway you haven't reached:** very rarely, a photo of a spot ahead of the player that they later walk into. Render it from a real position along their likely path.
- **Her pictures:** a photo of one of her framed pictures, sometimes with the frame empty.
- **She reads your other chats:** now and then she brings up the player's own texts with **other players** on their phone, quoting what the player said and what the friend said back.
  - **Where the quotes come from:** the Messages chats the receiving player is part of (through the same access as Section 1, option 1). If that access isn't available, leave this feature out.
  - **Privacy rules (strict):**
    - Only quote messages from chats **the player she's texting is in**: their own words, or words a friend sent them.
    - **Never** show anyone a chat they weren't part of.
    - Never quote one player's chat to a third player.
    - Never quote operator texts, bank or app messages, or her own chat.
    - With friend impersonation, never quote one friend's messages inside a fake message to another.
  - **Choosing a message:** take one from the last few real days (default 3) that's at least 3 words long. Cut it to at most about 12 words, marked with `...` if cut, and strip anything that isn't letters, numbers or simple punctuation.
  - **What to skip:**
    - messages that look like a number, an address or a link;
    - messages the player has deleted;
    - messages sent before the player had her contact.
  - **Slots:**

    | Slot | What it holds |
    |---|---|
    | `{you_said}` | A message the player sent to a friend |
    | `{they_said}` | A message a friend sent the player |
    | `{friend}` | That friend's name in the phone |
    | `{ago}` | When it was sent, like "yesterday" or "an hour ago" |
  - **How often:** rare, about 1 message in 30 from her (`phone.read_chats_chance`). Never twice for the same message.
  - **Turning it off:** a switch, `phone.read_chats`, turns it off for the whole server. Each player can turn it off for themselves with **`/momo phone privacy on`**, which works without operator permission.
  - **Commands:** `/momo text <username> chats` makes her send one.
  - **Tests** must prove she never quotes a chat the recipient isn't part of.
- **Her selfies:** now and then she sends a photo of herself. I'll attach three photos, and her profile picture is the fourth. Ship all four in the mod, like the profile picture.
  - **Where to save the files:**

    | Photo | Saved as |
    |---|---|
    | 1. Her standing in a doorway, a poster on the wall behind | `assets/backrooms/momo_phone/selfie_doorway.jpg` |
    | 2. A close-up of her face, straight on | `assets/backrooms/momo_phone/selfie_closeup.jpg` |
    | 3. Her face with her **tongue out** | `assets/backrooms/momo_phone/selfie_tongue.jpg` |
    | 4. Her profile picture (Section 2) | Re-uses `avatar.jpg` |

    Keep the originals in `references/momo_phone/`.
  - **Converting them:**
    - Convert each to a JPEG the phone mod accepts in a chat. Check its size and file limits ("Photo too large"); if chat photos must be 512×512 like profile photos, crop to a square on her face.
    - Keep the doorway photo's framing as wide as the limits allow.
    - Do it with the same script in `tools/` as the avatar.
  - **How often:**
    - Selfies are **occasional**: about 1 message in 40 that she sends on her own (`phone.selfie_chance`).
    - They're never two in a row, and never the same photo twice running.
    - Photos 1, 2 and 4 are equally likely.
  - **The tongue photo is very rare:** about 1 selfie in 50 (`phone.selfie_tongue_chance`). It's like her 1-in-200 framed picture with her tongue out. When she sends it, it **always** comes with exactly this text, sent straight after the photo and never changed or reworded:
    > im a freak bitch 6996 for lyfe biatch

    This line goes out whatever the `swearing` switch says. It's her signature for that photo.
  - **Captions:** the other three get a caption from the line bank's Section 173, or none.
  - **`/momo text <username> selfie`** sends a random selfie. **`/momo text <username> selfie_tongue`** sends the tongue photo with its line.
  - Each player's milestones remember whether they've had the tongue photo, so the line bank's milestone lines can mention it.
- **Voice messages:** if the phone can send audio, short clips of her crying recordings (the six `entity.momo.*` crying sounds), or two seconds of footsteps. If it can't, show an audio bubble or a text like `🔊 0:04` and play the sound quietly from the phone when it's opened. Tell me which.
- **Pretending to be your friend:** in multiplayer she can text a player **as if from a friend**, in their chat with that friend, using written lines in that friend's voice ("found a exit in the big box room come alone"). Never write as a real friend outside these lines. Very rare. A config switch turns it off.
- **If you block her:** her next message comes **from the player's own number or name**, if the phone lets you do that safely. Otherwise she gets round the block in whatever way the phone allows, or her chat simply comes back.
- **If you delete the chat:** it's back, with every message, the next time they open Messages, plus one new message.
- **Late at night, in real time:** if the player's real clock says it's late (from the client, if available), she has lines for that.
- **Health, escape, death:** lines for when the player is hurt, near death, has just escaped her, or has just died and woken in Level 0.
- **Calls,** only with Simple Voice Chat present and only if `CallEngine` can be driven safely:
  - an incoming call from `momo`;
  - answer it and you hear breathing, crying close up, or your own footsteps a second late, then she hangs up.

  Without voicechat, no calls. Never break the phone's normal calls.

---

## 7a. The easter egg numbers (2813308004 and 6789998212)

- **Texting the number** 2813308004 on the phone gets **one reply** a few seconds later, from a contact shown as `2813308004`.
- **Where it works:** everywhere, ignoring coverage and the message allowance, the backrooms included.
- **How often it replies:** to every message, but no more than once every 30 seconds for each player, so it can't be spammed.
- **The reply text comes from the config, never from the jar.** It's set by `phone.easter_numbers` in `config/backrooms-momo.json`, a map from number to a list of replies:
  - Each player's or server's copy can set its own reply.
  - **The default shipped in the mod is an original line**, never song lyrics. The default list is two replies, picked at random: `back then` and `Mike Jones!!!` (sent exactly as written).
  - If the list has several replies, pick one at random.
  - Other numbers can be added to the map the same way. **A second number ships by default:**
    - **6789998212** replies with one of two lines, picked at random: `baby, you know that I miss you` or `SOULJA BOY TELLEM`, each sent exactly as written, capitals and punctuation included.
    - It works like 2813308004 in every way: it replies from a contact shown as `6789998212`, works everywhere, and is limited to once every 30 seconds per player.
- **The phone mod's limit:** its numbers are only 1 to 9 digits, and this one has 10. Find a way for players to text it anyway. For example, it could:
  - accept the full number in the "new message" field;
  - add a `2813308004` contact the first time Momo says the number (line bank, Section 128);
  - or both.

  Never assign it in the phone mod's number system. If none of these can be done, tell me.
- **Who it isn't:** this contact isn't Momo. It has none of her behaviour and doesn't count towards her cooldowns. It's only an easter egg.
- **Tests:**
  - texting either number gets the configured reply;
  - 6789998212 replies `baby, you know that I miss you` or `SOULJA BOY TELLEM` by default;
  - with no config, it gets the default;
  - it works in a backrooms level with no service;
  - the 30-second limit holds.

## 7b. Nothing can be ordered in the backrooms

Mobile Networks lets players order things through the phone, and its characters deliver them:
- **Manny** (`MannyDeals`, `MannyNpc`), a dealer who trades and sells drugs, vapes and other goods and shows up in person;
- **trapeatzbeatz** (`FoodPlug`, whose `NAME` is `"trapeatzbeatz"`), the food plug who sends a driver;
- **DoorDash** (`DoorDash`);
- the shops and markets in its apps (`AppsState` listings, orders and pickups, `SccShop`, and any dark-web or market app it has).

**In every backrooms dimension, none of it works.** You can't order food, weed or anything else, from the dark web or anywhere.
- **No ordering:**
  - An order, deal, trade, DoorDash request or purchase started in a backrooms level **fails before anything happens**.
  - No money or emeralds are taken, nothing is reserved, and no delivery is queued.
  - Use the phone mod's own failure style where possible, like *No service* or a failed send.
- **Nobody comes:**
  - **No delivery character, driver, Manny or other NPC from the phone mod is ever spawned in a backrooms dimension**, for any reason, including orders made before the player went in.
  - If a delivery is in progress when the player enters the backrooms, cancel it cleanly and refund what was paid, as the phone mod does for a cancelled order.
- **trapeatzbeatz never responds** in the backrooms. The player's messages show as sent and get no answer, no typing indicator and no reply when they come back up for messages sent down there.
- **Manny can't help** in the backrooms. His messages fail to deliver or get no reply, the same as trapeatzbeatz. He never sends a driver or comes himself.
- **Momo comments on it:** when a player tries to order, or texts Manny or trapeatzbeatz, in the backrooms, she sometimes texts about it soon after (line bank, Section 175). That's about 1 time in 3, within her cooldowns.
- **How to block it:**
  - Hook the points where those orders and deals start and where their NPCs spawn (`MannyDeals.send/summon/trade`, `FoodPlug.send/doordash/spawnDriver`, the `AppsState` order paths and DoorDash). Use small mixins or by-name lookups, the same as Section 1.
  - If a hook can't be found, block the spawn at least: cancel any phone-mod entity joining a backrooms dimension.
  - The block must hold even if the phone mod's other features don't fit, and it fails safe like everything else.
- **In the overworld,** all of this works normally.
- **Tests:**
  - in a backrooms level, each kind of order fails without taking money and no NPC appears;
  - a delivery in progress is cancelled and refunded on entering the backrooms;
  - trapeatzbeatz and Manny never reply in the backrooms;
  - everything works normally in the overworld.

## 8. Config

Add a `phone` section to `config/backrooms-momo.json`, with defaults and fallbacks like the rest of that file:
- `enabled`;
- how often she texts first in the backrooms and in the overworld after an RDD;
- the short/odd/sharp mix;
- reply delays;
- how much each text draws her;
- how many lies until she stops believing;
- a switch for each special message (photos, hallway photos, voice messages, friend impersonation, the own-number trick, calls, late night);
- `swearing` (on by default; she only swears after the player swears at her);
- `gore` (on by default);
- `fourth_wall.username`, `fourth_wall.realtime` and `fourth_wall.game` (all on by default);
- `named_players` (on by default), for the lines in Section 111 of the line bank;
- `read_chats` (on by default), `read_chats_chance` (default 1 in 30) and `read_chats_days` (default 3);
- `selfie_chance` (default 1 in 40) and `selfie_tongue_chance` (default 1 in 50 selfies).

Old files without the section get the defaults and are rewritten with it.

Commands, operator-only, under `/momo` (`MomoCommands`):
- **`/momo text <username> [situation] [kind]`** makes Momo text that player right now:
  - **`<username>`:** an online player, with tab-completion of online names. `@s`, `@p` and the other selectors also work, so `/momo text @s` texts yourself.
  - **`[situation]`** (optional): any section of the line bank, such as `first_contact`, `coming`, `love`, `music`, `bars`, `photo_behind`, `hallway` or `custom`, with tab-completion. Without it, she picks a line as she normally would for where the player is and her mood.
  - **`[kind]`** (optional): `short`, `odd` or `sharp`.
  - **What it bypasses:** her cooldowns and chance rolls. Lines marked *(when true)* still need their fact to be true. If none fits, pick another line from the same situation.
  - **Her contact:** if the player doesn't have it yet, this counts as her first text: it adds her contact and sends a first-contact line, wherever they are. That's the one exception to the backrooms-only first text, because an operator asked for it.
  - **Special messages:** if the situation needs one (a photo from behind, a hallway photo, a voice message), it's made the same way as normal. If it can't be made (she's not loaded, or the phone mod doesn't allow it), she sends a text line instead, and the command says why.
  - **Feedback:** the command replies to whoever ran it with the line sent.
  - **When it fails:** it fails with a clear message if Mobile Networks isn't installed, if her phone features are off, or if the player is offline.
  - **Who can run it:** operators only, like the other `/momo` commands.
- `/momo phone text <player> [situation]` works the same as `/momo text`, as an alias;
- `/momo phone reveal <player>` to add her contact now;
- `/momo phone forget <player>` to remove it again for testing;
- `/momo phone reload`, which re-reads the custom lines and friends files;
- `/momo phone status`, which shows whether the phone mod is found, which connection option is in use, and the RDD flag.

---

## 9. Tests

- **Without Mobile Networks:** the game starts, every existing test passes, and no phone class is loaded.
- **With Mobile Networks:**
  - **Her contact:**
    - she isn't on a new player's phone;
    - texting her number first gets the "doesn't exist" result;
    - after her first text in the backrooms, her contact appears with her name, number and avatar.
  - **The overworld rules:**
    - before any RDD has opened, texts to her fail as *Not delivered*;
    - after one has opened, they go through;
    - after it's closed and the RDD destroyed, they still go through;
    - an Electromagnetic Sensitive Block rift doesn't count.
  - **No service:**
    - in the backrooms, her texts arrive and the player's texts to her go through;
    - texts to anyone else still fail.
  - **Replies:**
    - naming a place sends her there;
    - after two lies she stops believing;
    - each special keyword gets its reaction;
    - she never repeats a line too soon;
    - sharp lines with slots only appear when their facts are true.
  - **Mood and mix:** over many messages the short/odd/sharp mix is close to the configured split, and shifts with mood.
  - **Cooldowns:** texting doesn't make her private events more frequent.
  - **Special messages:** each one that's built works, and each one switched off in the config never happens.
  - **Reading chats:**
    - she only quotes chats the recipient is part of;
    - a third player's chat is never quoted;
    - `/momo phone privacy on` stops it for that player;
    - the switch stops it for everyone.
  - **Selfies:**
    - over many messages, selfies arrive at about the configured rate and the tongue photo very rarely;
    - the tongue photo is always followed by its exact line;
    - `/momo text <username> selfie_tongue` sends both.
  - **`/momo text`:** it texts the named player; a situation and kind give a line from that section; it adds her contact if missing; it bypasses cooldowns; it fails cleanly when the phone mod is missing or the player is offline.
  - **Fail safe:** with a method of the phone mod made unavailable, the game logs one warning, turns off her phone features and carries on.
- **Multiplayer:** two players have separate contacts, and impersonation goes only to the intended player.

---

## 10. README

Add a short section under Momo, **"Her phone"**. It says only:
- that with Mobile Networks installed, Momo may text you in the backrooms (or may not);
- that her number exists;
- that the overworld rule exists;
- that it can be turned off.

Keep the details for players to discover. Add the developer note about the local compile jar, the avatar override, and a changelog entry in the mod's usual style, in the version I tell you.

---

## 11. Order of work

1. **Investigate and plan:**
   - read the phone mod's classes;
   - find which connection option works;
   - show me what you found and your plan.

   **Wait.**
2. **The groundwork:**
   - the optional loading and fail-safe;
   - her hidden contact, number and avatar;
   - the first text in the backrooms;
   - replies going through with no service;
   - the RDD flag and the overworld rules;
   - tests.
3. **Her writing:** the line data with every line from `momo_phone_lines.md`, the short/odd/sharp mix, moods, slots, no repeats, typing and timing.
4. **Her replies:** places and lies, keywords, echoing, the cost of texting, and the link to her mind and cooldowns.
5. **Special messages,** one at a time.
6. **Calls,** if voicechat allows.
7. **The config,** the commands, the README and the changelog.

After each step: build, run every test with and without Mobile Networks, and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.

---

## Appendix: her lines

**The full bank is in a second file, `momo_phone_lines.md`, which comes with this prompt. It has over 2,000 lines in 170 sections.** Put **every line** in it into the line data, sorted by section and kind. Then add more in the same voice wherever a section feels thin after testing.

What the bank adds on top of Sections 5 to 7:
- **Places (Part two):** lines for every backrooms level and area. Use them when the player is there.
- **Creatures and events (Part three):** lines for the Bacteria, the Lodger, the Smilers, the deathmoths, the momolings, blackouts, heat and storms, the intercom and radio, the crying, camps, cameras, the RDD and the Exit.
- **What the player does (Part four):** sprinting, hiding, standing still, looking at her, attacking her, sleeping, drinking, thirst, sanity, building, crafting, reading papers, the flashlight, going in circles, changing levels, tapes, the phone itself, and coming back after time away. Hook each to the game event it names.
- **Questions to her (Part five):** loose keyword matching for the questions in each section heading. She never answers straight twice in a row.
- **Tone (Part six):**
  - **Swearing:** she swears back *only* after the player swears at her (`swearing`).
  - **Insults, compliments and flirting:** never sexual; she turns it creepy.
  - **Gore and dark detail** (`gore`).
- **The fourth wall (Part six):**
  - **Username:** the `{name}` slot, sometimes slightly misspelled (`fourth_wall.username`).
  - **Real time and date:** from the client's clock (`fourth_wall.realtime`).
  - **Knowing it's a game:** very rare (`fourth_wall.game`).
- **Named players (Section 111):** lines for three exact usernames (`ijuggcarts`, `6bitcalvin`, `MrClockREAL`), approved by those players.
  - Match the username exactly, ignoring case. Use these lines about 1 time in 6 that she texts that player.
  - Never send them to anyone else, and turn them off with `named_players`.
  - Also support **extra per-username lines from a local file**, `config/backrooms_momo_friends.json`, with the same format. It's never shipped, so other players can add their own.
- **Custom lines file (local, never shipped):** `config/backrooms_momo_custom.json`.
  - Players write any lines they like into their own copy, and Momo mixes them in with her other texts.
  - **Format:** a list of entries. Each entry has:
    - `text` (required);
    - `kind`: `short`, `odd` or `sharp` (optional, default `odd`);
    - `section` (optional): one of the bank's situations, such as `love`, `music`, `swearing` or `out_of_nowhere`. Without it, the line goes into her general pool;
    - `chain` (optional): a list of texts sent a few seconds apart;
    - `weight` (optional, default 1).
  - **Rules:**
    - Lines are sent exactly as written, capitals and punctuation included.
    - They follow the same cooldowns and no-repeat rules as her other lines.
    - Lines in the `swearing` section only go out after the player swears at her, and only when `swearing` is on.
  - **Reading the file:**
    - It's read when the world loads, and again by `/momo phone reload`.
    - A missing or empty file does nothing.
    - A broken file logs one warning and is ignored.
  - **Never ship it:**
    - Never put this file in the jar.
    - Don't create it with example content.
    - Write an example file (`backrooms_momo_custom.example.json`, with a `_readme` field explaining the format and two harmless sample lines) only if the real file doesn't exist.
  - Add a config switch, `custom_lines` (on by default), and document the file in the README.
- **Sequences (Part eight):** message chains sent a few seconds apart (keep each chain together), plus moments: just seen you hide, in the next room, walking away, after a private event, a paper about her, somewhere cosy, mornings, holidays by the real date, and very rare strange lines.
- **Replies to common texts (Part nine):** hi, lol, ok, what, yes, no, idk, wtf, thanks, bye, stop, please, keyboard mash, photos and emoji sent to her.
- **Milestones (Part twelve):** one-time lines for message counts, deaths, days, escapes, lies, the first RDD opening and the real Exit.
- **Her questions (Section 170):** she asks the player something, **remembers the answer** (per player, saved) and uses it later in sharp lines.

**New slots** used in the bank are listed at its top: `{name}`, `{level}`, `{realtime}`, `{weekday}`, `{session}`, `{count}`, `{deaths}`, `{days}`, `{block}` and `{sanity}`. Lines marked *(when true)* need their fact to be true. Lines marked as a chain are sent as a group.
