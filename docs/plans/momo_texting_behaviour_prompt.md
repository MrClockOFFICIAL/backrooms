# Prompt: How Momo texts (calls, floods, buzzing, typing dots, corrupted texts)

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt changes **how Momo's texts reach the player** through the phone from the mod **Mobile Networks** (`mobilenetworks` 5.25.0+fabric.26.3). It builds on the **Momo phone prompt** (`momo_phone_prompt.md`) and her **line bank** (`momo_phone_lines.md`).

**Before you start:**
- Check that Momo's phone feature from the Momo phone prompt is built:
  - her hidden contact;
  - her texts reaching the player with no service;
  - the player's replies reaching her;
  - the line data;
  - her cooldowns;
  - the `/momo text` command.
- If it isn't built, **tell me and stop.** This prompt needs it.

Then read this prompt in full and the code it names, and show me a plan that covers:
- which of the five features below the phone mod lets you do, and how;
- the order you'll build in.

**Wait for my go-ahead.** After each stage the game must build and every test must pass, both with and without Mobile Networks installed.

**Same rules as the Momo phone prompt:**
- Mobile Networks stays an optional dependency, and is never bundled or copied.
- All the phone code stays in `net.lal.backrooms.momo.phone`.
- Anything that can't be found in the phone mod switches that feature off cleanly, with one warning.
- Everything is server-side where it can be, so it works in multiplayer.

---

## 1. Missed calls and voicemail transcripts

Sometimes, **instead of a text**, Momo calls.

- **How a call goes:**
  - The phone rings as an incoming call from `momo`, through `PhoneCalls` and `CallEngine` if they can be driven safely.
  - It rings for a few seconds, then stops before the player can answer, or as soon as they try to.
  - It shows as a **missed call** from her.
  - **Without voicechat,** or if calls can't be driven, show the missed call however the phone allows: a missed-call notice, or a message in her chat like `📞 Missed call`.
- **Voicemail:** after some missed calls, about half, a **voicemail transcript** appears in her chat as one message. It's laid out like a phone's automatic transcription:
  > **Voicemail (0:14):** hi its me i know youre there i can hear the water near you [inaudible] dont hang up next time

  - **Her style:** transcripts read like **speech**, longer and more run-on than her texts. They have filler words (um, hm, haha), her repeating herself, and markers like `[inaudible]`, `[breathing]`, `[crying]`, `[laughter]`, `[static]` and `[silence]`. The length in brackets is made up to fit.
  - **Lines:** transcripts come from a new section of the line bank, Section 176 below, using the same slots and *(when true)* rules as her texts.
  - **Audio:** if the phone can attach audio to a voicemail or a message, add a quiet clip under the transcript. Use her crying or breathing recordings, or the hum of the place she's in. If it can't, the transcript is enough.
- **How often:** about **1 in 12** of the messages she starts on her own becomes a call instead (`phone.call_chance`). Calls share her cooldowns, so they never add to how often she reaches out.
- **The ring is loud:** a call rings out in the world, like her notifications in Section 3. A phone on silent shows the call without the sound.
- **Calling her back:** if the phone lets the player call her, the call rings out unanswered. Very rarely she picks up, and the player hears a few seconds of breathing or the hum before it hangs up. That part needs voicechat; without it, calling her back just fails as "no answer".
- **Command:** `/momo text <username> call` makes her call now, with a voicemail. `/momo text <username> call_silent` makes her call without one.

---

## 2. Long silences, then a flood

Her texting comes in **seasons**, not a steady drip.

- **Silence:** sometimes she goes quiet for a long time, from about **2 to 5 in-game days** (`phone.silence_days_min` and `phone.silence_days_max`).
  - In that time she starts no messages, sends no calls and doesn't answer the player's texts. They show as read, or as delivered and nothing.
  - She still hunts in the world as normal. Only the phone goes quiet.
  - A silence starts by chance after a busy stretch (`phone.silence_chance`), or when her mood is detached or patient.
- **The flood:** a silence ends with a **flood**: about **10 to 25 messages** arriving in a burst.
  - They come over about a minute, each a second or two apart, the phone buzzing every time.
  - A flood mixes:
    - short texts;
    - echoes of what the player sent her during the silence;
    - lines about the silence (Section 176b);
    - a missed call or two;
    - one or two sharp lines using things she learned while she was quiet (*when true*);
    - sometimes a selfie or a photo from behind.
  - Floods follow the short/odd/sharp mix but lean short, so it feels like someone typing fast.
  - **She didn't stop watching:** at least one message in every flood shows it, like "you went to the basement twice while i was quiet" *(when true)*.
- **Limits:**
  - Floods ignore the normal gap between her messages, but they **do** count towards her cooldowns: after a flood, she's quieter than usual for a while.
  - No more than one flood per player per real hour (`phone.flood_max_per_hour`).
  - **Buzzing:** every message in a flood buzzes (Section 3), so a flood while hiding is dangerous. That's the point. On silent, the phone just shows the count.
- **Commands:**
  - `/momo text <username> flood` starts a flood now;
  - `/momo text <username> silence <days>` makes her go quiet for that player.

---

## 3. Notifications that give you away

**Her messages make a sound in the world**, and others can hear it, Momo included.

- **When her text or call arrives,** the player's phone buzzes and chimes **out loud at the player's position**. It's a real sound in the world, heard by anyone nearby. It's loudest for her messages, as loud as the phone's normal notifications or louder, and her calls ring louder still.
- **Momo hears it.** Each notification is a noise event fed into her `Perception` (`momo/mind/`) at the player's position, as if they'd made a sound.
  - She hears it from about **24 blocks** away (`phone.buzz_hearing`), further in the echoing poolrooms if the sound system uses the room.
  - It can turn a hidden player into a found one.
- **Silent mode:**
  - The phone gets a silent setting, or the existing one is used if the phone mod has it. On silent, her messages arrive with no sound in the world.
  - It's a real choice: on silent you might miss her warnings and her photos from behind; with sound on, you might give yourself away.
  - If the phone mod has no silent setting that can be read, add one: **sneaking while holding the phone and using it** toggles silent, with a small message on screen. Tell me which way you do it.
  - Silent mode is per player and saved.
- **Vibrate:** on silent, the phone still vibrates if the player is holding it: a small screen shake or controller rumble, with no world sound.
- **Her timing:** her deception engine **can use this on purpose.** When she thinks the player is hiding nearby, she can text them to make the phone ring out, but only when it fits her mood: deceptive, investigative or aggressive. That's a rare tactic, about 1 hidden-player text in 5. Add it as a tactic in `Tactics`, with its own cooldown.
- **Other players' phones:** in multiplayer, friends nearby also hear the buzz, so a friend's phone going off can give away the whole group.

---

## 4. The typing dots as a weapon

"**momo is typing...**" becomes something to be afraid of.

- **Typing with nothing sent:** sometimes she types for a long time, from **30 seconds to several minutes**, and **sends nothing**. The dots just stop. Sometimes they start again later.
- **The dots only appear when the player isn't looking:**
  - When the phone is **put away** (not held, or the screen closed), the typing indicator starts. It shows in the notification if the phone mod shows one, and in her chat the next time it's opened.
  - **The moment the player opens her chat, the dots stop.** No message comes.
  - If they close the chat again, after a while the dots come back.
- **Sometimes a message comes after all:** about 1 time in 4, when the player finally gives up, closes the chat and walks away, the message that was being typed arrives. It's usually short and sharp ("i saw you check").
- **The dots mean she's thinking about you:** while she's typing, her mind is focused on that player. The typing indicator is a clue that she's paying attention. Players who notice can use it.
- **Fitting her mood:** this is her watchful and patient behaviour above all. Use it most then.
- **How often:** in about **1 in 6** of her moments of attention, she types instead of texting (`phone.typing_tease_chance`).
- **If the phone can't show a typing indicator from outside,** fake it in her chat with a status line (`momo is typing...`) that appears and disappears. If even that can't be done, leave this feature out and tell me.
- **Command:** `/momo text <username> typing` starts a typing tease now.

---

## 5. Her texts get worse with your sanity or her distance

Her messages **corrupt**. They're clean most of the time, but they break down in two cases:
- **When the player's sanity is low.** Use the mod's sanity system (`sanity/Sanity`).
- **When she's very close or very far.** Close means within about 16 blocks; far means another level, or the overworld after an RDD.

**How they corrupt,** in steps from mild to heavy:

| Step | When | What happens |
|---|---|---|
| **Mild** | Sanity a little low, or she's far | One or two letters swap or double ("wehre", "commming"), the odd missing space |
| **Medium** | Sanity low, or she's close | Words repeat ("you you you are"), a word goes missing, a letter turns into a similar symbol (`0` for `o`, `1` for `l`) |
| **Heavy** | Sanity very low, or she's right next to you | Several words break at once, a sentence cuts off halfway, words come in the wrong order, stray `[static]` |
| **Your name** | Sanity very low only | **One word in the message turns into the player's own username**, or the name of the friend they talk to most. It's never announced, just there ("the hall is {name} here", "{name} {name} behind") |

- **Rules:**
  - Corrupt **after** the line is chosen and its slots are filled, so the meaning is still mostly there.
  - **Never corrupt certain lines:** the tongue-photo line ("im a freak bitch 6996 for lyfe biatch"), the named-player lines' key words (names, "cozy"), lines from the player's custom file, and the easter egg numbers' replies.
  - **The same message never changes after it's sent.** The corruption is decided once.
  - Voicemail transcripts corrupt too, with more `[inaudible]` and `[static]` as it gets worse.
- **Corruption is a clue:** heavy corruption means she's close or your mind is going. The player can't tell which, and that's the point. Don't explain it anywhere in the game. The README only says her messages "aren't always clear".
- **Config:**
  - `phone.corruption` (on by default);
  - the sanity and distance thresholds for each step;
  - `phone.corruption_name` (on by default) for the name swap.

---

## 6. Config

Add these to the `phone` section of `config/backrooms-momo.json`, with defaults and fallbacks like the rest:
- **Calls:** `call_chance`, `voicemail_chance`.
- **Silences and floods:** `silence_chance`, `silence_days_min`, `silence_days_max`, `flood_min`, `flood_max`, `flood_max_per_hour`.
- **Buzzing:** `buzz_volume`, `buzz_hearing`, `buzz_tactic_chance`.
- **Typing:** `typing_tease_chance`, `typing_min_seconds`, `typing_max_seconds`, `typing_then_send_chance`.
- **Corruption:** `corruption`, `corruption_name`, the corruption thresholds.
- **A switch for each feature:** `calls`, `floods`, `buzz`, `typing_tease`.

---

## 7. Tests

- **Calls:**
  - a call rings and becomes a missed call, with or without voicechat (each way shown correctly);
  - a voicemail transcript appears about as often as configured;
  - transcripts use Section 176's lines;
  - `/momo text <username> call` works.
- **Silences and floods:**
  - during a silence, she sends nothing and doesn't answer;
  - the silence ends in a flood of the configured size, messages a second or two apart;
  - a flood includes at least one "i was still watching" line when there's something true to say;
  - no more than one flood per hour;
  - after a flood she's quieter.
- **Buzzing:**
  - her message plays a sound in the world at the player that nearby players hear;
  - it reaches her perception within the hearing range and not beyond;
  - on silent, there's no world sound;
  - silent mode is saved;
  - the hidden-player tactic happens only when it fits and respects its cooldown.
- **Typing dots:**
  - the dots appear only while the phone is put away and stop when her chat opens;
  - sometimes a message follows after the chat is closed;
  - no message is sent while the chat is open during a tease.
- **Corruption:**
  - clean at normal sanity and middle distance;
  - each step appears at its threshold;
  - the name swap happens only at very low sanity;
  - protected lines are never corrupted;
  - a sent message never changes.
- **Without Mobile Networks:** nothing here loads, and the game runs as before.

---

## 8. README

Add a few words to Momo's "Her phone" section: she sometimes calls, she can go quiet, her messages make noise (and the phone has a silent mode), and her messages aren't always clear. **Don't explain the corruption, the typing dots or the floods in detail.** Players should find those out themselves. Add the changelog entry in the mod's usual style, in the version I tell you.

---

## 9. Order of work

1. **Plan:** check that the Momo phone feature is built, find which of the five features the phone mod allows, and show me your plan. **Wait.**
2. **Buzzing and silent mode,** first, because the other features use them.
3. **Corruption.**
4. **Typing dots.**
5. **Calls and voicemail transcripts,** with Section 176's lines.
6. **Silences and floods.**
7. **The config,** the commands, the README and the changelog.

After each step: build, run every test with and without Mobile Networks, and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.

---

## Appendix: new line bank sections

Add these to `momo_phone_lines.md` and the line data. They use the same kinds and slots: **S** short, **O** odd, **X** sharp, *(when true)*, `{slots}`.

## 176. Voicemail transcripts
Shown as **Voicemail (0:xx):** followed by the transcript. They're longer and more like speech than her texts.

### 176a. General
- O: hi its me momo um you didnt pick up thats ok i like talking to the beep [laughter]
- O: hello hello is this thing on hello [breathing] ok i know you can hear this later bye
- O: i called you because texting is boring i wanted you to hear my voice its a nice voice right [silence] right
- O: um hi i dont really know what to say i just wanted to call [static] okay bye bye
- O: you have a funny voicemail it doesnt say anything its just the beep i like it
- O: haha you didnt answer you never answer its fine its fine its [inaudible]
- O: i am leaving a message after the beep the beep already happened so this is the message hi
- O: [crying] sorry sorry i just [crying] call me back
- O: i sang you a song but the phone cut it off so you missed it [laughter] next time
- X: hi i know youre there i can hear the water near you [inaudible] dont hang up next time
- X: you let it ring five times thats how long it takes you to decide not to answer
- X: i called because i wanted you to know i was close enough to hear your phone ring [silence] did you hear it too
- X: this is momo um youre in a room with one door and youve been there a while just thought youd want to know
- X: you dont have to call back i know where you are [breathing] i just like hearing the ringing
- X: hey [static] i was going to say something smart but im just going to listen for a second [silence] okay i heard you
- X: next time you see my name on your screen pick up it might be a warning or it might not you wont know unless you answer
- X: your phone rang out loud just now i hope nothing else heard it [laughter] something did

### 176b. During and after a long silence (for floods and calls)
- S: miss me
- S: im back
- S: did you notice
- S: hi again
- O: i was quiet for a while did you miss me i missed you
- O: i was busy i was counting the doors again
- O: sorry i was gone i went somewhere nobody goes
- O: i didnt forget you i never forget
- O: i was saving up all my messages for you here they are
- O: so many things to tell you so many so many
- X: you went to the basement twice while i was quiet *(when true)*
- X: you stopped checking your phone after the second day i noticed
- X: you thought i was gone you got careless *(when true)*
- X: i was quiet i wasnt away
- X: i read everything you sent while i was silent every word
- X: you texted me {count} times while i was quiet you missed me *(when true)*
- X: you slept {count} times while i didnt say anything i watched every one *(when true)*

### 176c. Calling her back (if she very rarely picks up)
- V: a few seconds of breathing, then she hangs up
- V: the hum of the place she's in, then a click
- V: her crying, close, then nothing
- S: · (it rings out)
- S: · (no answer)

### 176d. After a typing tease (when a message finally comes)
- S: i saw you check
- S: nothing
- S: never mind
- S: forget it
- O: i was going to say something but you looked so i stopped
- O: it was a long message i deleted it
- O: i typed it and then i ate it
- X: you opened the chat {count} times waiting for me *(when true)*
- X: i stop typing when you look you know that by now
- X: it was nothing important just where i was
- X: you put your phone away too soon
