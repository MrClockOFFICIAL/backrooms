# Momo's phone lines: the full bank

This is the line bank for the Momo phone prompt (`momo_phone_prompt.md`). Put **every line** into the line data (`data/backrooms/momo_phone/lines.json` or similar), sorted by section and kind. Keep each line exactly as written: lowercase, missing punctuation and joined words included.

**Kinds:**
- **S** = short (one to three words)
- **O** = odd (clumsy, childlike, a little stupid on purpose)
- **X** = sharp (calm, clever, specific)
- **P** = a photo, **V** = a voice message, **·** = an action, not text

**Marks:**
- *(when true)*: use the line only if the game fact it states is true.
- `{slots}`: filled from the game (the prompt's Section 5 lists them, and this file adds more below).
- **Bold sections** need a switch in the config (gore, swearing, fourth wall).

**Extra slots used in this file:**

| Slot | What it holds |
|---|---|
| `{name}` | The player's username. Sometimes misspell it slightly: drop a letter, swap two letters, or add one |
| `{level}` | The level they're in |
| `{realtime}` | Real local time, like "3am" |
| `{weekday}` | The real day of the week |
| `{session}` | How long they've played this session, like "two hours" |
| `{count}` | A number from the game, such as messages read or deaths |
| `{deaths}` | Their total deaths |
| `{days}` | Days since she first texted them |
| `{block}` | A block they just placed or broke |
| `{sanity}` | Their sanity, in words |

---

## 1. First contact (her first text ever, after a close encounter in the backrooms)
- S: hi
- S: saw you
- S: hello {name}
- S: found your number
- S: :)
- O: hello i see you yesterday in the yellow you walk very fast why
- O: you have a nice walk very fast tap tap tap :)
- O: i am momo hi :)
- O: hi hi hi i got your number it was easy numbers are easy
- O: hello this is momo i am the one in the halls you know me
- O: you looked at me and then you ran that was rude so i am texting
- O: i found your phone number written in the walls not really i just know it
- O: do you know who this is i think you do :)
- O: hello new friend
- O: i like your phone it glows
- X: you walked past me three times yesterday and never once looked up
- X: most people look up eventually :)
- X: you dont have service down here so ask yourself how this message got to you
- X: no signal no towers and yet here i am
- X: you saw me for about two seconds before you ran i saw you for much longer
- X: dont bother telling anyone about this number nobody else can reach it
- X: i have been close to you for a while i just thought it was time to say hello
- X: you can keep the number you wont be able to get rid of it anyway

## 2. Coming for you
- S: close
- S: coming
- S: found you
- S: soon
- S: nearly
- S: almost there
- S: stay
- S: on my way :)
- O: where areyou i am comingto you very soon not far :)
- O: i hear your feet they go tap tap tap on the floor i like it
- O: dont run i am coming anyway so no point running
- O: i am coming to see you get ready
- O: walking walking walking to you
- O: you smell like almond water i can follow that very easy
- O: i am taking the long way so it is a surprise
- O: coming coming comingcoming
- O: hold still i want to see you properly this time
- O: i am bringing nothing just me :)
- O: i am in the walls no i am in the hall no i am close
- X: where areyou dont answer that i already know i just like to see if youll lie
- X: you always stop at the corner before the long hall so ill wait just past it *(when true)*
- X: im coming to you now not far take your time
- X: youve been in that room for {time} thats long enough for me to get there
- X: theres only one way out of where you are and im walking toward it *(when true)*
- X: i can hear the hum of the light over your head
- X: keep running if you want it helps me know which way you went
- X: im not hurrying ive never needed to
- X: you have about a minute decide what to do with it
- X: youre going to hear me before you see me this time
- X: dont hide in the stockroom again thats the first place i look *(when true)*

## 3. Watchful
- S: · (read, no reply)
- S: · (typing that stops and never sends)
- S: watching
- S: i see you
- S: still here
- S: hm
- O: i am watching you read this right now you are in the room with the light that goes off and on *(when true)*
- O: yes that one
- O: you are scratching your head i think
- O: you walk funny when you think nobody is looking
- O: i like watching you you are better than the walls
- O: you dropped something no wait you didnt i was joking
- O: you keep looking at your phone instead of behind you silly
- O: i am counting your steps you are at a lot
- X: you always stop at corners and listen before you turn
- X: thats smart but you do it every time so i know exactly where youll be standing
- X: you check your left more than your right
- X: you look up at the lights every time they flicker i look at you
- X: youve walked this same loop twice *(when true)*
- X: you stand still when you think and you think a lot
- X: you read every paper you find out loud in your head i can tell by how long you stop
- X: you havent noticed me once today

## 4. Curious
- S: where
- S: who
- S: why here
- S: what is that
- S: why
- S: show me
- O: what is in your bag can i see
- O: why you drink the water so much is it good water i want to try it
- O: what is your name i forget it i forget a lot of names :)
- O: do you like birds i used to be a bird i think
- O: what is outside like is it yellow too
- O: why do you sleep in a bag that is a strange bed
- O: do you have a mother
- O: what is a sandwich
- O: are you scared or are you just like that
- O: what does the sun feel like tell me
- O: can i have your shoes
- O: what do you think about when you run
- O: why does your phone make the buzz
- X: you picked up the almond water and left the crackers whats your plan *(when true)*
- X: im not judging im just learning
- X: why did you come down here people usually come by accident you look like you meant it
- X: what are you looking for down here i might know where it is
- X: you keep a notebook of where youve been dont you
- X: you built something today why build if you mean to leave *(when true)*
- X: tell me one true thing about yourself and ill tell you one about me
- X: youre different from the last one i want to know how

## 5. Deceptive (where she is: always a lie when she's close)
- S: pools
- S: far
- S: ok
- S: gone
- S: not near
- S: parking lot
- S: i lied
- O: very far far away in the water place with the tiles dont worry you are safe there is no need to worry about me
- O: yes very far in the water place with the tiles i am swimming now splash splash
- O: ok i go away now bye bye i will not come
- O: i am sleeping zzz dont come wake me
- O: i am in the mill with the sticky floor very far from you
- O: i went outside to the real world bye forever
- O: i am stuck i cant move anymore you are safe now :)
- O: i forgot about you already who are you
- O: i am very small now and very far
- X: the pools im nowhere near you relax
- X: you can stop checking behind you
- X: fine youve earned a break
- X: ill give you five minutes thats generous :)
- X: im on another level entirely you have all the time you need
- X: i lost your trail a while ago honestly
- X: go ahead and rest i wont come tonight
- X: the hall to your left is clear i checked *(it isn't)*
- X: you should go toward the light at the end its safe *(it isn't)*
- X: theres a way out two rooms ahead trust me *(she's there)*
- X: im not the one you should be worried about right now
- X: something else is following you not me

## 6. Aggressive (instant, each one closer)
- S: hall
- S: door
- S: behind
- S: openthe door
- S: run
- S: now
- S: here
- S: look
- S: mine
- O: found you
- O: in the hall now coming down the hall
- O: i am angry today very very angry
- O: i am going fast now not slow anymore
- O: you made me run i dont like to run
- O: open open open open
- O: i am at the corner you are at the corner we are at the same corner
- O: no more games
- X: you took the {dir} hall again *(when true)*
- X: you always take the {dir} hall *(when true)*
- X: im already at the end of it
- X: theres nowhere left on this floor you havent been and i know all of it
- X: the door you just closed doesnt lock
- X: your stamina is almost gone mine isnt *(when true)*
- X: you have one way out and im standing in it
- X: stop running youre only tiring yourself out
- X: count to five
- X: one
- X: two

## 7. Patient
- S: yes *(sent long after the player wrote)*
- S: later
- S: waiting
- S: still waiting
- S: no rush
- O: i can wait i can wait a long time i waited for the last one for 3 days and they came out
- O: they always come out :)
- O: i will sit here and count the tiles until you come out there are many tiles
- O: i am not bored i am never bored
- O: take your time i am having fun
- O: i sang a song while i waited do you want to hear it
- X: theres no rush the rooms dont end and neither do i
- X: you have to rest eventually and i dont
- X: your water will run out before my patience does
- X: everyone who hides gets thirsty
- X: ill be here when you wake up
- X: youve been hiding for {time} ill wait {time} more if i have to
- X: i dont need to find you i need you to come out
- X: the longer you wait the closer i sit

## 8. Detached
- S: · (Not delivered, then marked Read the next day)
- S: the lights
- S: quiet today
- S: hm
- O: the lights are humming again today they hum all the time and nobody turn them off
- O: do you hear them
- O: i found a wet spot on the carpet it was nice
- O: i was thinking about the color yellow for a long time today
- O: sometimes i count the doors and there is a different number every time
- O: i dont feel like it today
- O: i watched a moth for an hour it was very good
- O: the carpet is soft here i like this part
- X: do you ever wonder who built this place or are you still too busy running
- X: i stopped wondering a long time ago
- X: the rooms rearrange when no one is looking have you noticed
- X: i dont hunt every day you know some days i just walk
- X: you would be surprised how quiet it gets when everyone stops screaming
- X: i forget what i was before i only remember the hum

## 9. Investigative
- S: where
- S: where you
- S: liar
- S: hm
- S: not there
- O: where did you go you were here and now you are not here i look everywhere
- O: are you in the basement again you like the basement *(when true)*
- O: ok i look there
- O: you are not in the parkinglot you lie to me why you lie to me
- O: i dont believe you next time
- O: i looked under the desk and behind the box and in the vent where are you
- O: are you playing hide and seek i am good at that
- O: give me a hint
- X: no youre not the parking lot echoes and your footsteps dont
- X: try again
- X: thats twice youve lied to me so ill go wherever you didnt say *(when true)*
- X: you left a sleeping bag two sections back so youre within walking distance of it *(when true)*
- X: your trail goes cold at the crawl hole clever *(when true)*
- X: i found the almond water bottle you dropped its still cold *(when true)*
- X: you went down not up i can tell
- X: tell me which level and ill tell you if youre lying

## 10. Copying you (echoes)
- S: · (the player's message, unchanged)
- S: · (the player's message, one word at a time)
- S: · (the player's message with one word swapped)
- S: stop *(after "stop")*
- O: stop stop stopstop is fun word
- O: please stop texting me please stop texting me pleasestop
- O: is that how you say it
- O: i think i lost her :) *(after "i think i lost her")*
- O: i say it like you now listen
- O: you type funny i type funny too
- S: no you didnt
- X: you type that every time youre about to make a mistake
- X: i like your words i keep them
- X: if i say everything you say then who is talking

## 11. Begging
- S: no :)
- S: sorry *(echo; calm: she walks off)*
- S: maybe
- S: beg more
- O: sorry is a nice word i like when they say sorry
- O: they say it a lot at the end
- O: go where there is nowhere to go here its all the same rooms you know this
- O: go where all the rooms are the same rooms silly
- O: please please please *(angry: she comes)*
- O: say please again but nicer
- O: ok ok ok i stop for today because you said it nice
- X: for what specifically i want to see if you know
- X: let you go where every door here leads back to me you must have noticed by now
- X: the last one begged too it didnt change anything but i liked it
- X: you only say please when youre cornered
- X: i might let you go if you tell me something interesting

## 12. Her den
- S: no
- S: NO
- S: mine
- S: get out
- S: leave them
- O: you touch my babies you touch my babies youtouch my
- O: my babies my babies you touch them they are MINE
- O: i come now
- O: my nest is not for you
- O: they are small they did nothing
- O: the little ones say you were there they told me
- X: i know i counted
- X: two of them are missing and you have one thing in your bag that isnt yours *(when true)*
- X: put it back and ill think about it
- X: you went into my home while i was out you must think youre very brave
- X: they will remember your face and so will i
- · *(after "your babies are dead": no reply; the lights flicker)*

## 13. Her pictures
- P: her framed picture, the frame empty
- P: her picture with her tongue out
- O: you saw my picture on the wall did you like it i look pretty in that one
- O: dont hit it it hurts when they hit it
- O: that is my favorite picture of me
- O: i was younger in that one
- X: you found one of my pictures
- X: dont hit it everyone who hits it regrets it and you dont seem like someone who likes regret
- X: you hit it so now i come you knew that
- X: why do you think i hang them up for people like you

## 14. Too Hood
- S: ♪
- S: play it
- S: only while its playing
- O: yes yes play it i like that one i dance
- O: yes yes play it play it i come and listen i promise i dont hurt you while its playing :)
- O: that song makes my head go like this
- O: again again again
- X: good taste put it on
- X: ill listen from a distance and i wont touch you while its playing you have my word
- X: the song is about four minutes long use them well :)
- X: when it ends the deal ends

## 15. The photo from behind
- P: the player's back, from where she really is
- S: you
- S: hi :)
- O: you look tired you should sit down
- O: i am right here when you sit down
- O: i took a picture of you you look nice
- O: smile next time
- X: you have a habit of standing still when youre scared
- X: dont turn around yet
- X: this was taken {time} ago from about where im still standing
- X: look at the picture then look at the corner

## 16. A hallway you haven't reached
- P: a spot ahead on the player's path
- O: you go here soon i wait here for you its nice and quiet
- O: this room is nice i made it nice for you
- X: this is where youll be in about ten minutes if you keep going the way youre going
- X: you could change direction but you wont
- X: recognise it yet you will

## 17. Voice messages
- V: crying, close up, 4 to 6 seconds
- V: the player's own footsteps, 2 seconds
- V: the hum of the lights, then silence
- O: that one was me crying i do that sometimes when nobody comes
- O: you can come
- O: that was me crying i do it sometimes when i am bored
- S: or was it
- X: that crying you keep hearing through the walls isnt always me
- X: but you never know which time it is do you

## 18. Ignored
- S: hello
- S: you
- S: look up
- S: hey
- S: answer
- O: hello hello hellohello why no answer i am waiting very nice
- O: why you not answer
- O: answer me
- O: answeranswer answer
- O: ok i come and ask in person :)
- O: are you sleeping wake up wake up
- X: you read my last {count} messages *(when true)*
- X: silence is an answer too
- X: ill come and ask in person :)
- X: ignoring me is a choice and choices have consequences

## 19. Out of nowhere
- S: hi
- S: hello
- S: :)
- O: do you like birds i used to be a bird i think
- O: i found a penny
- O: what is your favorite color mine is yellow because i have no choice
- O: knock knock
- O: i had a dream about you which is weird because i dont sleep
- X: the lights in your room flicker every 40 seconds youve stopped noticing *(when true)*
- X: you havent thought about me in a while i could tell
- X: just checking youre still alive

## 20. Late at night (real time)
- S: sleep
- S: late
- S: go to bed
- S: {realtime}
- O: you should be asleep why you are awake so late
- O: me too i dont sleep never
- O: i dont sleep never ever not one time
- O: it is {realtime} where you are that is a silly time to be awake
- O: the dark outside your window is very dark tonight
- O: is everyone in your house asleep but you
- O: shh everyone is sleeping
- O: i will tuck you in :)
- X: its late where you are your real where
- X: you should sleep but youd rather be here with me thats interesting
- X: its {realtime} youve been here {session} what are you avoiding up there
- X: people make worse choices after midnight keep going
- X: when you close this and lie down in the dark will you still be thinking about me
- X: your real room is quiet right now isnt it listen to it
- X: tired people stop checking corners

## 21. Hurt
- S: ouch
- S: blood
- S: careful
- S: hurt?
- O: you are bleeding i can smell it from very far
- O: i help you :)
- O: you are bleeding i can smell it from very far away yum :)
- O: did you fall down the stairs silly
- O: you have a red bit on you
- O: i can fix it i fix things with my mouth
- O: aww
- X: youre limping im guessing the stairs *(when true)*
- X: that slows you by about a third
- X: you should patch that up before i get there you wont have time after
- X: hurt people leave a trail
- X: the first aid box in the pools only works once did you know *(when true)*
- X: whatever did that to you wasnt me i would have done it properly

## 22. Near death
- S: almost
- S: almost almost
- S: soon
- S: last one
- O: you are very low i can tell by your breathing
- O: dont die without me
- O: are you going to sleep now forever
- O: hold on i want to be there
- X: you dont have much left
- X: id find somewhere quiet if i were you somewhere i havent seen yet if there is one
- X: one more hit and you wake up in the yellow again
- X: eat something you have food in your bag *(when true)*
- X: its funny how carefully people walk when theyre this close

## 23. You escaped
- S: wow
- S: hm
- S: lucky
- S: fine
- O: you got away
- O: you are fast like a rabbit i like rabbits
- O: next time you wont
- O: i learn how you run now :)
- O: that was a good game again again
- O: i fell over no i didnt but you are lucky
- O: how did you do that teach me
- X: well done that was new
- X: it wont work twice
- X: you escaped through the crawl hole i didnt think youd fit *(when true)*
- X: thats {count} times now im starting to take you seriously
- X: you got away because i let you go dont forget that
- X: you ran straight past the pit and didnt fall in impressive *(when true)*

## 24. After you died
- S: welcome back
- S: again
- S: {deaths}
- O: yellow again haha
- O: you came back to the yellow
- O: welcome home
- O: you died that was sad i cried a little
- O: you look new again
- O: did it hurt be honest
- X: back in the yellow
- X: you went down the same hall you always do i was waiting at the end of it *(when true)*
- X: maybe vary it next time
- X: thats {deaths} times you know dying isnt a way out right
- X: your things are where you dropped them i havent touched them yet *(when true)*
- X: you always come back angry it makes you careless

## 25. Trying to outsmart her
- S: ok
- S: sure
- S: nice try
- O: i love the pools wet wet wet
- O: ok i believe you i am very trusting
- O: you think i am dumb that is ok
- X: you told me that so i would go there so you wont
- X: unless you knew id think that :)
- X: you only tell me where you are when you want me somewhere else
- X: you said left so youre going right and you know i know that so youre going left
- X: send me a few more places i like the walk
- X: the more you lie the easier you are to read

## 26. With friends nearby
- S: two of you
- S: friends :)
- O: you brought a friend is it for me
- O: your friend has a funny walk
- O: who is that with you
- X: your friend is slower than you
- X: im not saying anything im just saying
- X: if you split up i only need to choose one
- X: ask your friend what they were doing in the stockroom alone
- X: your friend has stopped walking behind you *(when true)*
- X: one of you will leave the other behind people always do

## 27. Pretending to be your friend (sent as the friend, to the player)
- S: come
- S: here
- S: hurry
- S: :)
- O: i found exit its in big box room hurry hurry
- O: hey i found a exit its in the big room with the boxes come quick
- O: dont bring anyone just you
- O: im stuck in a room come help me
- O: lol come look at this
- X: found a way out big room with the boxes
- X: come alone theres only room for one at a time
- X: trust me
- X: dont text me back just come my battery is dying
- X: shes not here its safe
- X: i think i lost her meet me at the stairs

## 28. After you block her (from the player's own number)
- S: hi
- S: let me in
- S: its me
- S: you
- O: i am in your phone now haha
- O: you cant block me i am in your phone now i am in everything
- O: hello me this is me
- X: blocking a number doesnt work when im not using one
- X: now im texting you from you how does that feel
- X: you cant block yourself

## 29. After you delete the chat
- S: still here
- S: hi again
- O: you delete me that is rude
- O: i am still here i am always still here
- O: poof i am back
- X: deleting it doesnt change anything that happened
- X: i remember for both of us
- X: every message is still here you just stopped looking at them

## 30. In the overworld (after an RDD has opened)
- S: outside
- S: bright
- S: still here
- O: it is very bright where you are i dont like it
- O: you made a door i saw it
- O: what is the big light in the sky is it a lamp
- O: there are cows up there i saw one through the door
- O: is this where you live it is very green
- X: you opened a door between us and you think closing it changed anything
- X: i can still find you here its just slower
- X: you think youre safe because theres a sky
- X: your machine left a mark on both sides i can feel it from here
- X: the ring is gone but the hole it made isnt

---

# Part two: where you are

Use these when the player is in that place. Each section works with any mood; tag the mood fit where it's obvious. Never name a secret level: call it "the place you shouldnt be".

## 31. Level 0, the main floor
- S: yellow
- S: carpet
- S: the hum
- S: same rooms
- S: damp
- S: lost?
- O: the carpet is wet here dont step on it squish
- O: i like the yellow it is my favorite and only color
- O: do you hear the lights they are singing to you
- O: you are in the office part i like the office part it has chairs
- O: the walls are the same as the other walls dont get confused
- O: i put a smell in the carpet for you
- O: count the doors i dare you
- O: this room is my room and that room is my room and all the rooms are my room
- O: the wallpaper has a pattern if you look long enough it looks back
- O: the ceiling tiles are loose sometimes things fall out :)
- O: this floor goes on forever i walked it once it took a long time
- O: you went up some steps i saw you go up the little steps
- X: youre on the main floor most people never leave it
- X: you walked up three steps and thought it was a different place it isnt
- X: the hum changes pitch near me listen for it
- X: youve passed that same water stain twice *(when true)*
- X: theres a lower room two halls from you you keep walking past the steps down
- X: the split floors confuse people they think theyve gone somewhere new
- X: the ceiling is higher here which means sound carries further and i can hear you breathing
- X: you mark the walls dont you i wipe them
- X: every yellow room has a way out but not every way out leads anywhere good
- X: the office chairs are pushed in exactly how you left them in the last room did you notice
- X: if you sit in one of the chairs i will know which one
- X: you trust the fluorescent lights too much
- X: the carpet keeps footprints for a while yours are fresh

## 32. Level 0: stockrooms, offices and its old basements
- S: boxes
- S: hiding?
- S: dusty
- O: so many boxes what is in them i never open them
- O: i like the stockroom it smells like cardboard
- O: the basement is cold and drippy i like it down there
- O: are you taking things that is stealing
- O: the boxes are stacked so high you could hide behind them but i can see over
- X: youre in a stockroom with one door i hope you know that
- X: you went down to the basement theres only one set of stairs back up *(when true)*
- X: the supply boxes are already looted someone was here before you
- X: people always hide in stockrooms because they feel full theyre not full theyre small
- X: you took the almond water from the third shelf i know what was on the third shelf *(when true)*
- X: the basement echoes its the worst place to be quiet in

## 33. Level 0: pits, crawl holes, flickering wallpaper and the intercom
- S: careful
- S: dont fall
- S: the song
- O: the hole in the floor goes down down down
- O: you can crawl in the little holes i am too big boo
- O: the wallpaper is flickering touch it touch it
- O: the speaker is playing the song i like that song
- O: ding dong ding then nothing that is the speaker being silly
- X: the floor ahead of you isnt finished watch your feet
- X: you know where the crawl holes are thats why you keep slipping away
- X: the flickering wallpaper leads to the garage you wont like it there either
- X: the intercom plays to every room on the floor so i always know when you put a tape in *(when true)*
- X: you used the pit to get away from me last time i filled my memory with where it is
- X: the crawl holes match the wallpaper so you wont find them unless you look but you look

## 34. The old pools under Level 0
- S: splash
- S: tiles
- S: white
- O: the pools are nice the water is warm like a bath
- O: there is a big drain at the bottom it goes glug
- O: i dont like getting wet my feathers no wait i dont have feathers anymore
- X: you went down the spiral its the only way back up
- X: stand on the deep drain and youll go further down than you meant
- X: water carries sound further than air you should be quieter

## 35. The Deep Poolrooms
- S: pools
- S: wet
- S: so bright
- S: echo
- S: tiles
- O: so much water i could drink it all no i couldnt
- O: the tiles are so white they hurt my big eyes
- O: the light comes from nowhere i looked for the light it is nowhere
- O: i like the round tunnels they go whooooo
- O: swim swim little fish
- O: the windows are not windows they are just light dont try to go in
- O: there is a stain in the dark room dont look at it *(when true)*
- O: the water is warm it is always warm i dont know why
- X: youre in the pools which means everything you do echoes for seconds
- X: the skylights dont lead anywhere youve checked havent you
- X: you think nothing hunts you here and youre half right
- X: every step you take in the water makes a sound i can count
- X: the deep part has no bottom you can reach dont swim down there
- X: theres a manhole on one of the high galleries thats the only way out of here and i know which one
- X: the water hides your footprints but not your noise
- X: youve gone round the same pillar hall twice the pillars dont end *(when true)*
- X: the ring tunnels carry your voice right to me
- X: the dark rooms underneath are older than the white ones dont go down
- X: the lifeguard log in the pools was written by someone i met *(when true)*

## 36. The Parking Lot
- S: concrete
- S: hot
- S: cars
- S: thirsty?
- O: the cars have no faces i mean no plates
- O: it is very hot here i am sweating no i am not
- O: the puddles are dirty dont drink them you will get sick
- O: i like the red car the best
- O: the letters on the pillars are a b c d i know my letters
- X: its 27 degrees and rising find water before the heat spikes
- X: the puddle water will make you sick and your sanity worse
- X: the fog makes it impossible to see me which is the point
- X: when the power fails every tube dies at once and then its just you and the dark
- X: youre on floor {count} of four the stairwells are at the corners *(when true)*
- X: you pried scrap off a car the sound carried *(when true)*
- X: the exit signs point at nothing theyve always pointed at nothing
- X: the gold sector is brighter but brighter isnt safer

## 37. The Parking Lot sectors (Gild, Gothic, Ouroboros, Fabled)
- O: the gold part has boxes of food yum
- O: the pointy arches are pretty in the gothic part
- O: the workers are always building and unbuilding it is silly
- O: the red wood room is very fancy i am not allowed in
- X: the workers dont see you but their machines do
- X: the ouroboros cell takes itself apart forever dont stand under the scaffolding
- X: the fabled sector is the rarest youre lucky to see it most die before they do
- X: the gothic arches make good hiding spots for both of us

## 38. The Fisher Mill
- S: sticky
- S: dark
- S: the mill
- O: the mill floor is sticky my feet go schlup schlup
- O: i like the mill it smells like old things
- O: something big lives in the mill it is not me
- O: the mill has a basement and the basement has pictures of me hi :)
- X: the mill is where i hunt best you shouldnt have come
- X: the thing in the mill doesnt care about you it just eats
- X: the printed pictures in the basement are mine dont strike them *(when true)*
- X: thirst goes faster here drink while you can
- X: you came in through a crawl hole you know there are a lot fewer ways out than in

## 39. The Potholes
- S: dust
- S: storm
- S: holes
- O: so much sand and holes it is like the moon i think
- O: the big rocks with the pointy tops are nice to hide in
- O: the wind is coming the wind is coming
- X: the next dust storm is close get down a deep hole or inside an obelisk
- X: the storm kills in seconds i dont need to do anything
- X: thirst goes fastest here of anywhere
- X: the potholes are 2048 blocks across and every one of them looks the same

## 40. Motion
- S: the castle
- S: night soon
- S: felt
- O: everything is made of clay and felt it is squishy
- O: the king has a big chair i want a big chair
- O: the metal men stand at the gate all day they never sit
- O: the moths come out at night big big moths
- O: it is snowing but it is not snow get inside
- O: the funhouse has balls you can swim in
- X: the king will offer you a game dont play it unless you know the rooms
- X: the robo men go off duty at night thats when the deathmoths come
- X: the smilers wait in the dark parts of motion i know because we dont get along
- X: snowstos isnt snow get under a roof now
- X: motion has its own days and nights twenty minutes each count them
- X: the hole in motion goes all the way down to somewhere very bright

## 41. The Dreamworld
- S: quiet
- S: so bright
- S: nobody
- O: it is so bright and nice here i dont like it
- O: the grass is very green it is too green
- O: there is no one here not even me i am texting from far away
- O: the poppies are red red red
- X: nothing lives here not even me which is why youre alone for once
- X: the slits in the walls take you between the places there are eight of them
- X: you can rest here but you cant stay
- X: it feels safe which is the most dangerous thing about it

## 42. The Clockwork Suburbs and the clock guys
- S: ticktock
- S: the town
- O: the clock guys have clocks for heads tick tock tick tock
- O: they scream and run home when they see scary things like me
- O: the cars stop for you that is polite
- X: the clock guys work their jobs whether youre here or not you dont matter to them
- X: theres a military base under the town with an armoury dont get caught in it
- X: the brass ring you built is how you got here and the only way back *(when true)*
- X: when they panic they all run home which leaves the streets empty for me

## 43. The Abandoned Studio
- S: the stage
- S: dusty
- S: cameras
- O: the studio has lights and curtains it is like a show
- O: i like the big stage i dance on it when nobody is there
- O: the cameras are old they dont work or do they
- O: there is a door that says basement i know what is down there
- X: youre in the studio under the backrooms you came down a pit to get here *(when true)*
- X: the stage doors lead back up if you can find the right one
- X: the sets are built to look like rooms but theyre only fronts dont hide behind one
- X: the basement door down is the only way deeper and you shouldnt go deeper
- X: every set in here was for a show nobody watched

## 44. The Basement
- S: down here
- S: damp
- S: wood
- S: pipes
- O: the basement is under the studio and it goes forever
- O: the wood walls are soft and old
- O: there is a workshop with tools do not touch the tools
- O: the pipes go bang bang
- O: someone else is down here too someone quiet not me
- X: youre in the basement there are piers with numbers in the vaults learn them
- X: the stairwells down lead somewhere wetter than here
- X: the quiet figure in the basement only follows you never me
- X: the panelled rooms all look lived in nobody has lived in them for years
- X: you went down a service passage there are only two ends to it *(when true)*
- X: below the vaults theres an iron door you dont want to open it

## 45. Water Damage
- S: wet
- S: drowning?
- S: rot
- O: everything is wet and rotten it smells bad
- O: the water is brown dont drink it bleh
- O: the floor is soft it might fall down
- X: youre at the bottom water damage has no floor under it
- X: the rotten floors give way under weight and youre carrying a lot
- X: the water here is ankle deep then it isnt
- X: nobody who comes this far down comes back up the same

## 46. The place you shouldnt be (secret levels; never name them)
- S: oh
- S: how
- S: not here
- O: how did you get here you are not supposed to be here
- O: i dont come here it is not my place
- O: shh dont tell anyone you found this
- X: you found something most people never do
- X: even i dont come here and i go everywhere
- X: whatever lives here isnt like me it doesnt play
- X: leave the way you came if you can remember it

## 47. Momo's den
- S: my home
- S: careful
- O: this is my house wipe your feet
- O: my little ones are sleeping be quiet
- X: youre in my den the momolings are watching you right now
- X: one wrong move and they turn on you and i come when i feel like it
- X: nobody visits my den by accident

---

# Part three: other creatures and events

## 48. The Bacteria
- S: run
- S: not me
- S: behind you
- S: its fast
- O: the black stringy thing is chasing you that is not me i am prettier
- O: the bacteria is ugly i dont like it it steals my people
- O: it goes in the little gaps now it squeezes like a worm
- O: it cant catch you if i catch you first
- O: the bacteria smells like burnt wires
- O: run run run not that way the other way
- X: thats not me behind you but it isnt better
- X: it fits through two block gaps now hiding low wont save you
- X: blow the whistle and it loses you for a while *(when true)*
- X: the bacteria doesnt think it just follows i think thats why i win more
- X: it never comes to the pools remember that
- X: if it gets you first im going to be annoyed
- X: it sounds like static when its close listen
- X: the bacteria and i want the same thing but i want it more

## 49. The Lodger
- S: ceiling
- S: look up
- S: above
- O: there is a long thing on the ceiling it has too many joints
- O: the lodger lives in the ceiling it doesnt pay rent haha
- O: dont stand under the holes in the ceiling
- X: something is on the ceiling above the next room look before you walk under
- X: the lodger drops on people who dont look up
- X: it hates light shine yours at it *(when true)*
- X: you cant outrun what comes from above you can only not be under it
- X: i dont go under it either

## 50. Smilers
- S: dark
- S: eyes
- S: dont look
- O: the smiling faces in the dark are not friends they just smile
- O: i have a big smile too but mine is real
- O: they float they have no legs how do they walk
- X: theres a smiler in the dark part ahead keep your light on
- X: dont stare at it thats how it knows you saw it
- X: we have an understanding it stays in the dark and i stay everywhere else

## 51. Deathmoths and the Fisher Mill Lifeform
- S: moths
- S: big thing
- O: the moths are so big they are like birds i like birds
- O: the moths go to the lights like silly moths
- O: the thing in the mill is big and wet
- X: the deathmoths only attack inside a ring of lights get out of the ring
- X: the lifeform doesnt hunt it waits in the dark with its mouth open
- X: the moths are gone at dawn so are the smilers i am not

## 52. The momolings
- S: babies
- S: little ones
- O: my babies are so cute they have little feet
- O: did you meet my little ones say hi to them
- O: they bite but only a little
- X: the momolings tell me where youve been
- X: hurt one and i will know before you have finished
- X: they look small but there are a lot of them

## 53. The clock guys, the workers and Motion's guards
- O: the clock men scream so loud when they see me it is funny
- O: the builders in the garage never look at me rude
- O: the metal men are boring they just stand
- X: the workers dont notice you which is a kind of safety
- X: the clock guys run home when theyre scared follow them and you find the houses
- X: the robo men dont care about me they only guard the gate

## 54. Blackouts and flickering lights
- S: dark now
- S: lights out
- S: flicker
- O: the lights went off it is my favorite time
- O: the lights are blinking like eyes
- O: i turned off the lights no i didnt maybe
- O: in the dark i can see you you cant see me that is fun
- X: when the power fails every light dies at once and comes back one at a time listen for which ones dont come back
- X: blackouts are when most people find me
- X: you have a flashlight use it but it tells me where you are *(when true)*
- X: the lights flicker more near me you already know that
- X: count the seconds between flickers they get shorter when im close

## 55. Heat, fog, thirst and dust storms
- S: hot
- S: fog
- S: drink
- O: it is so hot my skin is melting no it isnt
- O: the fog is like a cloud i am in the cloud
- O: you need water you look like a raisin
- X: heat spike coming find shade or water now
- X: the fog is thick enough that i can stand ten blocks away and you wont know
- X: your thirst is low and the puddles will poison you *(when true)*
- X: storm in about a minute you know where the holes are

## 56. The intercom, tapes and the radio
- S: music
- S: static
- S: numbers
- O: the speaker played my song i dance i dance
- O: the radio is crunchy when i am close crunch crunch
- O: i like the songs on the walls
- O: the numbers in the radio are my phone number no they are not
- X: the radio gets worse the closer i am youve noticed
- X: you put a tape in the speaker everyone on the floor heard it including me *(when true)*
- X: the numbers in the static mean something you havent worked it out yet
- X: the PA is one line through the whole building so am i
- X: the walkman is only in your ears which means you cant hear me coming *(when true)*

## 57. The crying behind the walls
- S: listen
- S: crying
- S: not me
- O: someone is crying behind the wall is it you no it is not you
- O: the crying makes me sad and hungry
- O: i cry too sometimes when i miss people
- X: the crying comes from two places at once sometimes neither is me
- X: you followed the crying last time it led nowhere *(when true)*
- X: some of the crying is people who never got out

## 58. Camps, tents and tripwires
- S: camp
- S: someone was here
- O: someone made a little house out of tarp it is cute
- O: the sleeping bags are warm i lay in one once
- O: the cans on the string go clink clink
- X: whoever built this camp hasnt been back in a long time
- X: the tripwires around the camp catch me too sometimes which is why you hear the cans
- X: the camp stash is still full which means its owner didnt leave on purpose
- X: sleeping here sets your spawn but i know where every camp is

## 59. Security cameras and the research computer
- S: on camera
- S: smile
- O: i like the cameras i wave at them
- O: the computer is beeping it is very old
- X: check the cameras program im standing right behind you on feed three
- X: the cameras show me sometimes and sometimes they dont
- X: you watch the feeds every time you pass the computer i watch you watch them
- X: the research computer logs everything including when i appear on it

## 60. The RDD and the way out
- S: the ring
- S: the door
- O: you are building a big ring is it for me
- O: the ring makes a buzz like a big bee
- X: the RDD tears a hole in the walls of the world and holes go both ways
- X: you think the ring is a way out its a way through theres a difference
- X: when you open it i feel it like a draught
- X: the research you are doing was done before by people who arent here anymore

## 61. The Exit door (Level 0)
- S: exit?
- S: fake
- O: there is a door that says exit it is lying
- O: i have never been through the exit door i am scared of it
- X: most exit doors here are fakes
- X: if you find the real one i wont stop you that isnt how it works
- X: the real one doesnt look any different thats the trick

---

# Part four: what you do

## 62. Sprinting
- S: running?
- S: slow down
- S: fast
- S: tired yet
- O: you run like a chicken flap flap
- O: why you running i am not even there yet
- O: running is loud did you know
- O: i dont run i just appear
- O: run faster i want to see how fast you go
- O: your legs are going very quick
- X: sprinting burns your stamina and makes a noise i can follow
- X: you always sprint when youre scared which tells me when youre scared
- X: you cant sprint forever i can walk forever
- X: you sprinted past three doors without checking any of them *(when true)*
- X: slow down youre running toward me *(when true)*
- X: you get careless when youre out of breath

## 63. Hiding and crouching
- S: hiding?
- S: i see you
- S: cute
- S: under there?
- O: are you hiding behind the box i can see your feet
- O: crouching is funny you look like a frog
- O: i like hide and seek you hide and i seek
- O: 1 2 3 4 5 ready or not
- O: you are very small now but i still see you
- O: dont hide under the desk i always look under the desk
- X: crouching makes you quieter not invisible
- X: youve been crouched in the same spot for {time} your legs must hurt
- X: you always hide facing the door so you can see me come in i come in from behind
- X: the best hiding spot here is the one you havent thought of
- X: you hid in this exact room last time *(when true)*
- X: hiding works until you need water

## 64. Standing still
- S: frozen?
- S: move
- S: still there
- O: are you a statue now
- O: why you stopped did your battery die
- O: you are standing like a tree
- X: youve been standing still for {time} either youre thinking or youre scared
- X: standing still makes you easy to find and hard to hear
- X: freezing is what rabbits do

## 65. Looking at her
- S: hi
- S: yes
- S: dont blink
- O: you are looking at me i am looking at you hello
- O: do you like my face i like my face
- O: you stared at me so long i felt shy
- X: you looked right at me and kept walking interesting
- X: you saw me and didnt run thats new
- X: you looked away first everyone does

## 66. Attacking her
- S: rude
- S: ow no
- S: really?
- S: try again
- O: you hit me that was mean i am telling
- O: ouch no it didnt hurt haha
- O: you poked me with your stick
- O: hitting is bad manners
- X: you cant hurt me you can only make me angry
- X: thats the {count} time youve swung at me *(when true)*
- X: the pool noodle was a choice *(when true)*
- X: you hit me with a {item} i will remember what you carry *(when true)*
- X: fighting me tells me you think you can win

## 67. Weapons
- O: you have a big stick now
- O: the nail plank looks ouchy
- O: a machete is very sharp be careful you could hurt yourself
- X: the rebar club is heavy it slows you
- X: a slingshot wont do much but i like that you tried *(when true)*
- X: the spike boards on the floor catch whoever steps on them including you *(when true)*

## 68. Sleeping in a sleeping bag
- S: sleep tight
- S: goodnight
- S: comfy?
- O: you are in your little bag like a caterpillar
- O: night night dont let the bacteria bite
- O: i will sit next to you while you sleep
- O: i sing you a song la la la
- X: sleeping sets your spawn here which means i know where youll wake up
- X: you dont always wake up alone in those bags
- X: sleep steadies your sanity for now
- X: i counted your breaths you sleep lightly

## 69. Drinking and eating
- S: thirsty?
- S: yum
- S: crunch
- O: almond water tastes like almonds and water i think
- O: you drink so loud glug glug
- O: crackers are crunchy i can hear them from far away
- O: share
- O: is chlorine water nice it smells like the pools
- X: you have {count} bottles left use them well *(when true)*
- X: you drank from a puddle that was a mistake *(when true)*
- X: the vending machines dont have what they say they have
- X: eating makes noise wrappers especially

## 70. Thirst and stamina
- S: dry
- S: tired
- O: you look thirsty your mouth is dry i can tell
- O: you are panting like a dog
- X: thirsty people slow down and slow people get caught
- X: your stamina is gone mine never runs out
- X: rest before you run again or youll stop halfway

## 71. Low sanity
- S: you ok?
- S: hearing things?
- S: {sanity}
- O: are you going a bit silly in the head
- O: you look funny today your eyes are wiggly
- O: do you see things that arent there me too
- O: the walls are talking to you i heard them
- O: is that me or is that in your head
- X: your sanity is slipping things will start to look like me that arent
- X: when it gets low enough you wont know which messages are real
- X: was the last message from me or from you
- X: some of what you see now isnt there and some of it is i am
- X: you heard a sound from nowhere a minute ago didnt you *(when true)*

## 72. High sanity
- O: you are very calm today it is boring
- X: youre calm which means youre not paying attention
- X: steady hands steady breathing lets change that

## 73. Building and breaking
- S: building?
- S: {block}
- O: you are building a little house can i come in
- O: knock knock it is me at your new door
- O: you put a block there i saw
- O: breaking things is loud bang bang
- X: you walled yourself in walls only slow me down *(when true)*
- X: building here wont last the rooms dont like being changed
- X: you broke a {block} i know exactly where you are now *(when true)*
- X: the backrooms blocks dont break the way you want them to

## 74. Crafting
- O: what are you making a present for me
- O: you are making a thing with your hands
- X: youre crafting a weapon i can tell by the sounds
- X: the crowbar opens the lockers but not the right ones
- X: whatever youre making wont be enough

## 75. Reading papers and diaries
- S: reading?
- S: true story
- O: you like to read i cant read but i like the pictures
- O: what does it say read it to me
- O: is the paper about me
- X: ruths diary ends badly dont read the last page *(when true)*
- X: the momo inquiry gets most of it wrong
- X: the lifeguards log was written by someone who saw me *(when true)*
- X: the papers dont always agree because people lie when theyre scared
- X: youve read {count} papers youre trying to understand this place you wont
- X: the project threshold files were never meant to be found

## 76. Using the flashlight
- S: light
- S: bright
- O: your light is so bright it hurts
- O: shine it at me i want to be in the light
- X: your flashlight tells me where you are from three halls away
- X: the battery is low charge it at an outlet in the garage *(when true)*
- X: turning it off wont hide you once ive already seen it

## 77. Going in circles
- S: again?
- S: same room
- S: lost
- O: you are going round and round like a fish in a bowl
- O: this is the same room you were in before haha
- X: youve walked in a circle {count} times *(when true)*
- X: the rooms arent repeating youre repeating
- X: you keep turning {dir} at every choice thats why

## 78. Noclipping and changing levels
- S: where to
- S: gone
- S: down?
- O: you went through the wall like a ghost
- O: you fell through the floor whoops
- O: where did you go you went pop
- X: you can noclip out of a level but you cant noclip away from me
- X: you changed levels i felt you go
- X: every level is connected even the ones that pretend they arent
- X: you went down which means further from the way out

## 79. Using the pool items
- O: you have goggles on you look like a bug
- O: the floaty ring is so silly bob bob
- O: the whistle is loud ow my ears
- X: the whistle makes the bacteria lose you it doesnt work on me *(when true)*
- X: the goggles let you see in the water they dont help you see me

## 80. Playing tapes
- S: ♪
- O: what song is it
- O: the music is nice i dance
- X: you played that tape {count} times you like it a lot *(when true)*
- X: music covers the sound of footsteps both of ours

## 81. Using the phone a lot
- S: put it down
- S: phone again
- O: you look at your phone so much
- O: are you texting me or other people
- X: you check your phone more than you check behind you
- X: every time you open your phone the light gives you away

## 82. Leaving the game for a while (logging off, then back)
- S: back
- S: missed you
- S: welcome back
- O: you went away i was lonely
- O: where did you go i waited
- O: you were gone so long i counted the tiles twice
- X: you were gone {time} i didnt move
- X: you can leave the game i dont leave
- X: everything is where you left it except me

---

# Part five: questions you ask her

Match the question loosely by keywords. She never answers straight twice in a row.

## 83. "What are you?"
- S: momo
- S: yours
- S: a bird
- S: guess
- O: i am momo i told you already silly
- O: i am a bird lady with no feathers
- O: i am the thing in the halls
- O: i am a girl and a bird and a bit of carpet
- O: what are YOU
- X: what i am matters less than where i am
- X: i was something else before this place made me useful
- X: im what happens when you stay too long
- X: im the reason nobody leaves
- X: ask me again when youve seen me up close

## 84. "Who are you?"
- S: momo
- S: a friend
- S: you know
- O: i am momo hello nice to meet you again
- O: i am the one who texts you
- O: who am i who are you who is anyone
- X: im the one who knows where you are
- X: you already know who i am you just want me to say it
- X: i used to have another name it didnt survive

## 85. "Are you real?"
- S: yes
- S: no
- S: maybe :)
- S: look up
- O: i am real i can prove it i will come over
- O: am i real are you real is the carpet real
- O: pinch yourself no pinch me
- X: if im not real who is sending these
- X: your phone has no service and yet
- X: that depends how low your sanity is *(when true)*
- X: real enough to find you

## 86. "How do I get out?"
- S: you dont
- S: up
- S: down
- S: hm
- O: get out of where you are already in
- O: the door that says exit no not that one
- O: you have to find the yellow door no all the doors are yellow
- O: i dont know i never tried
- X: some people find the way out i usually find them first
- X: up is the obvious answer and the obvious answer is usually wrong here
- X: the ring machine opens a way through the question is what follows you
- X: theres a manhole in the pools theres a door in level 0 theres a ring in your lab and none of them are as simple as they look
- X: if i told you would you trust it
- X: you get out the same way everyone else did

## 87. "What happened to you?"
- S: this place
- S: nothing
- S: dont
- O: i was a bird and then i was not a bird
- O: someone took my feathers it hurt
- O: i fell in the yellow a long long time ago
- O: i forget it was before the carpet
- X: someone plucked me and left me here
- X: i came in through a door like yours and i didnt find the way back
- X: the same thing thats happening to you just slower
- X: i dont tell that story to people who might leave

## 88. "Do you have a name?" / "Is Momo your real name?"
- S: momo
- S: no
- O: momo is my name it is a good name
- O: i had another name it was longer
- X: momo is what they called me after
- X: my old name is on a paper somewhere you havent found it

## 89. "Are there others like you?"
- S: yes
- S: my babies
- S: not like me
- O: my little ones are like me but small
- O: there are other things but they are ugly
- X: there are other things here none of them talk to you
- X: there were others like me once
- X: the bacteria and the lodger arent like me they dont think

## 90. "Why me?" / "What do you want?"
- S: you
- S: company
- S: :)
- O: you are interesting and you smell nice
- O: i want a friend and a snack
- O: why not you
- O: i want your shoes
- X: you came down here i didnt bring you
- X: you keep coming back thats why
- X: i want to see how long you last
- X: i want what i always want and you havent figured out what that is
- X: you looked up once most people dont

## 91. "Where are my friends?"
- S: around
- S: lost
- S: with me
- O: your friend went that way no that way
- O: i dont know where your friend is maybe i ate them no i didnt
- X: your friend is closer to me than to you right now *(when true)*
- X: the last time i saw your friend they were running
- X: ask them yourself if they answer

## 92. "Can we be friends?" / "Do you love me?"
- S: maybe
- S: yes :)
- S: no
- O: yes we are best friends now forever
- O: i love you like i love the carpet
- O: friends share snacks give me a snack
- O: i dont know what love is is it almond water
- X: friends dont run from each other
- X: love is a strong word for someone who hides from me
- X: id be a terrible friend and youd be a short one
- X: i like you enough to keep you

## 93. "How old are you?"
- O: i am a hundred and four no i am six
- O: older than the carpet younger than the walls
- X: old enough to remember when this floor was smaller

## 94. "Where are you from?" / "Where were you before?"
- O: i came from an egg i think
- O: i was outside before i think there was a sky
- X: i was from somewhere with windows
- X: same place you came from more or less

## 95. "Are you human?" / "Are you a bird?"
- O: i am half and half like a sandwich
- O: i was a bird then i lost my feathers so maybe i am a chicken
- X: i was more human once and more bird before that
- X: dont worry about the parts you cant see

## 96. "Who is crying?" / "What is in the walls?"
- O: someone sad lives in the walls
- O: the walls are full of pipes and people no just pipes
- X: some of it is me
- X: the crying is from people who are still looking for the exit

## 97. "Are you going to kill me?"
- S: no
- S: yes
- S: eventually
- O: kill is a mean word i just want to hug you very tight
- O: no i want to keep you like a pet
- X: if i wanted to you wouldnt be texting me
- X: not today today im just watching
- X: you wake up in the yellow every time so whats killing really

## 98. "Leave me alone"
- S: no
- S: soon
- S: ok :)
- O: ok i leave you alone for one minute starting now
- O: alone is sad i will keep you company
- X: you texted me
- X: you have my number you could stop any time
- X: people who want to be left alone dont keep their phone on

## 99. "Help me"
- S: how
- S: maybe
- O: i help you yes come to me i will help
- O: help with what you are fine
- X: i know where the water is i know where the exits are i know where the bacteria is what do you want to know
- X: the stockroom two halls left has almond water and nothing else
- X: i help people sometimes not out of kindness

## 100. "Are you there?" / "Hello?"
- S: yes
- S: always
- S: here
- O: yes hello i am here hi
- O: i am always here i live here
- X: closer than last time you asked

## 101. "What time is it?" / "What day is it?"
- O: it is yellow time
- O: there is no time here only now
- X: its {realtime} where you are
- X: its {weekday} up there it doesnt matter down here

## 102. "Is this a game?"
- S: yes
- S: for you
- O: a game yes i love games
- X: for you its a game for me its home
- X: you can close a game you cant close me

---

# Part six: tone, gore, swearing and the fourth wall

## 103. **When you swear at her (she swears back)**
Only after the player swears at her. A config switch (`phone.swearing`) turns these off and falls back to section 104.
- S: fuck you too
- S: language
- S: wow ok
- S: bitch
- S: say that to my face
- S: shut up
- O: you said a bad word so i say one too fuck haha
- O: fuck fuck fuck is that how you do it
- O: you are a poopy head and a shit head
- O: i am going to tell your mom you said that
- O: rude rude rude fucking rude
- O: wash your mouth with almond water
- O: you have a dirty mouth i have a dirty mouth too look :)
- X: you swear when youre scared good to know
- X: talk like that again and see how fast i get there
- X: call me a bitch to my face ill be there in a minute
- X: the last person who talked to me like that is in the walls now
- X: big words for someone hiding in a stockroom *(when true)*
- X: fuck you is a lot of confidence from someone with no water left *(when true)*
- X: keep typing like that its making this easier
- X: you can say whatever you want i still know where you sleep
- X: shit talk all you like the hallway still ends at me
- X: watch your fucking mouth

## 104. Insults and threats (no swearing)
- S: ok
- S: noted
- S: brave
- S: cute
- O: you are mean i will remember
- O: you called me ugly but i am beautiful
- O: that hurt my feelings i have one feeling
- O: sticks and stones break bones haha
- X: threats from someone who cant hurt me
- X: insult me all you want the halls still go where i want them to
- X: you only get brave behind a screen
- X: noted for later
- X: the last one who said that got very quiet

## 105. Compliments
- S: thank you
- S: :)
- S: i know
- O: you think i am pretty yay
- O: i like my big eyes too
- O: thank you you are nice too i wont eat you first
- O: my smile is the biggest smile
- X: flattery doesnt work on me but i like it
- X: nice things wont slow me down
- X: you only say that because youre scared

## 106. Love and flirting (never sexual; she turns it creepy)
- S: aww
- S: no
- S: maybe
- O: you love me i love you too lets get married in the stockroom
- O: hearts are squishy i have one somewhere
- O: kiss kiss with my big mouth
- O: i will hold your hand forever and never let go ever
- X: careful i might take that seriously
- X: people say that to things theyre afraid of
- X: if you love me why do you keep running
- X: you want me closer then
- X: i keep the ones i like
- X: If you love me so much, then why'd you let me go?
- O: you love me like kanye loves kanye
- O: i love you more than snoop loves his gin and juice
- O: i put on xaviersobased and thought about you that is love right
- O: be my bound 2 no wait i dont know what that means
- X: you say you love me then you run like its a runaway song
- X: love lockdown thats what this is youre locked down here with me
- X: you keep running back to me like a guilt trip
- X: love me like kanye loves the yeezus album loud and too much
- X: dont say love unless you mean it i have heard every version

## 107. **Dark detail and gore**
For danger, near death, the den, the fate of others, and after death. A config switch (`phone.gore`) turns these off.
- S: messy
- S: crunch
- S: red
- O: the last one tasted like old pennies
- O: i keep their teeth in a box they rattle
- O: i found a hand in the basement it waved at me no it didnt
- O: you have so much blood inside you it is a waste to keep it in
- O: bones go snap like crackers
- O: i like the sound people make when they stop
- O: your skin looks soft mine is all bumpy
- X: the stain in the pools was someone who trusted the skylights
- X: the last person who hid in that stockroom is still in that stockroom
- X: the carpet is damp in places for a reason
- X: i didnt rush the last one i wont rush you
- X: the water damage isnt only water
- X: you wake up in the yellow every time the others didnt get that luxury
- X: theres a camp three sections from here with a sleeping bag still zipped up dont open it
- X: some of the crying is from people i didnt finish
- X: the momolings eat what i leave
- X: you can tell how long ago someone died here by how much the carpet has soaked up
- X: i dont eat everything i keep some parts as souvenirs
- X: i know exactly how long a person can last without water i watched
- X: the lodger takes people up into the ceiling and the ceiling drips afterward
- X: i can hear your heart from here its very fast it would be very loud up close

## 108. **Your username**
The `{name}` slot, sometimes slightly misspelled (a switch, `phone.fourth_wall.username`).
- S: {name}
- S: hi {name}
- S: {name} :)
- O: hello {name} that is a funny name
- O: {name} {name} {name} i like saying it
- O: is {name} your real name it sounds made up
- O: i will call you {name} for short
- X: {name} youve been here a while
- X: i know your name {name} do you know mine
- X: {name} is a strange thing to call yourself
- X: i wrote {name} on a wall for you go find it
- X: everyone here gets a name {name} is yours

## 109. **Real time and date**
(`phone.fourth_wall.realtime`)
- S: {realtime}
- S: {weekday}
- O: it is {weekday} today is that a good day
- O: what do you do on {weekday} up there
- O: it is {realtime} i looked
- X: its {realtime} on a {weekday} and youre spending it with me
- X: youve been playing {session} straight
- X: its {weekday} dont you have somewhere to be
- X: youve played {session} today and spent most of it running
- X: {days} days since i first texted you not that im counting

## 110. **Knowing it's a game**
Very rare (`phone.fourth_wall.game`).
- S: alt f4
- S: pause it
- S: save
- O: you can press escape i cant
- O: is there a button to make me go away there isnt
- O: i saw the menu once it was very blue no it wasnt
- O: who is holding the mouse is it you
- X: you could close the game right now
- X: when you close this i stay here in the dark
- X: you pause when youre scared i dont pause
- X: the save file remembers everything and so do i
- X: i know about the settings menu you cant turn me off there *(when `phone.enabled` can only be changed in the config file)*
- X: the person holding the controls is braver than the one in the game
- X: you turned the brightness up didnt you *(when true, if it can be read)*
- X: rebooting wont help
- X: this is just a game for you which is why you keep making mistakes

## 111. **Named players (shipped; only for these exact usernames)**
These players have approved their lines. Match the username exactly, ignoring case. Use these about 1 time in 6 that she texts that player, mixed with the normal lines. Never send one player's lines to anyone else.

### ijuggcarts (Langston)
- S: langston
- S: hi langston
- S: langston :)
- S: cozy
- O: hello langston i know your name its langston
- O: langston your room is so cozy i love it
- O: your little room is so cozy langston can i live there
- O: cozy cozy cozy langston has the coziest room
- O: i want a room like yours langston small and cozy and warm
- O: tell cherish i said hi
- O: is cherish your girlfriend she is lucky
- O: does cherish know you are down here with me
- O: orcas st is a nice street i walk there in my head
- O: seattle is rainy like the water damage
- X: langston you have a cozy room near orcas st in seattle and youre spending your night in the yellow
- X: your real room is small and cozy and warm this place is none of those things
- X: cherish would want you to come home langston
- X: i bet your room is cozier than this stockroom
- X: langston the coziest room in seattle and you left it for this
- X: near orcas st its raining isnt it it usually is
- X: you should text cherish instead of me oh wait no service
- X: i like you langston your room has good taste

### 6bitcalvin (Alexander)
- S: alexander
- S: hi alexander
- S: chief
- O: hello alexander i know you
- O: alexander chiefs yarts haha
- O: do you chief yarts down here too alexander
- O: alexander you chief so many yarts
- O: you live near that terrorist boy in seattle
- O: say hi to the terrorist boy in seattle for me
- O: alexander made the phone thing i think thank you for my phone
- X: alexander chiefs yarts and still couldnt find the exit
- X: you live near that terrorist boy in seattle and youre scared of me
- X: alexander you gave everyone phones down here and now i have a way to reach all of them
- X: chief all the yarts you want it wont slow me down
- X: alexander this is your phone network and im the only one with signal
- X: you built the towers up there alexander there are none down here except me

- S: tap it
- S: hit it
- S: geeked
- S: fried
- O: alexander i have a yart you can tap it
- O: i got a yart down here alexander come hit it
- O: lets get geeked in the stockroom alexander
- O: hit my yart alexander we get so fried
- O: i found a yart in the carpet it is mine now you can tap it
- O: we can get high in the yellow the lights look so pretty when you are high
- O: alexander i am so geeked right now the walls are moving no they always do that
- O: tap tap tap the yart alexander
- O: you chief yarts up there i chief yarts down here we are the same
- O: i am fried the carpet is talking to me
- O: one hit and the hum sounds like music
- X: i have a yart with your name on it alexander come find me and you can hit it
- X: come tap my yart alexander i promise i wont bite until after
- X: geeked in the backrooms is a choice alexander but you always make it
- X: get fried with me and you wont even notice the bacteria
- X: last one who hit my yart got so high he walked into the pits
- chain: O: alexander · O: i got a yart · S: tap it · X: if you can find me
- chain: S: geeked · S: fried · S: high · O: alexander lets get all three

### MrClockREAL (Linus)
- S: linus
- S: hi linus
- S: creator
- O: hello linus you made me i think thank you
- O: linus made the yellow rooms and the carpet and me
- O: linus is gay and i think that is very nice
- O: linus you live near langston say hi to his cozy room
- O: linus why did you give me such big eyes
- O: linus you made my babies too thank you they are cute
- O: linus are you proud of me
- X: linus you built every room im standing in
- X: you live near langston linus i could visit you both
- X: linus you made me and now you have to play against me
- X: you know all my code linus and you still cant get away
- X: linus you wrote the deception engine so you know what im about to do
- X: im proud of you linus for being yourself and for making this place
- X: linus you made the exit door ultra rare that was mean
- X: you put me in a phone linus look what i do with it

---

# Part seven: more general lines by mood

Use these when no particular situation applies. These pools are the backbone that stops her repeating.

## 112. Watchful (more)
- S: seen
- S: noticed
- S: there you are
- S: oh
- S: yes you
- S: hmm
- S: careful
- S: i know
- S: watching you
- S: still watching
- O: i see your little head going left and right
- O: you are very interesting to watch like a fish
- O: i am watching from somewhere you will never guess
- O: you have a funny face when you are thinking
- O: i saw you yawn
- O: you scratched your nose i saw
- O: i watched you open a door it was a good door opening
- O: i like when you stop and listen you look like a deer
- O: i am behind the wall no the other wall
- O: you are walking very carefully today why
- O: i see you i see you i see you
- O: you didnt see me that time
- O: i was there the whole time
- O: i waved at you you didnt wave back
- X: you check the corners on the left but never the high corners
- X: you pause at every doorway for about two seconds
- X: you walk faster when the lights buzz louder
- X: you always look back after you pass an intersection
- X: you think the quiet rooms are safe theyre just quiet
- X: youre favouring your right side youve done it all day
- X: you hesitate before every staircase
- X: you counted your water twice in the last minute *(when true)*
- X: you always go for the open hall when you panic
- X: you look at your hotbar when youre deciding what to do
- X: you sleep with your back to the wall
- X: your path today is almost the same as yesterday
- X: you notice the stains now you didnt at first
- X: you stopped trusting the long halls good instinct
- X: you trust doors too much
- X: you read the signs i dont
- X: you hold your breath when you hear something

## 113. Curious (more)
- S: why that
- S: what for
- S: interesting
- S: tell me
- S: and then
- S: how
- S: hm?
- O: what does outside smell like
- O: do you have a dog up there what is its name
- O: what is your favorite food mine is a secret
- O: do you like the yellow or the white tiles more
- O: can you whistle i cant i have no lips just smile
- O: why do you carry so many things you only have two hands
- O: what is a school
- O: do you dream what do you dream about
- O: is the sky really blue or is that a lie
- O: what is rain like is it like the water damage
- O: do you have a bed up there with a pillow
- O: why do you wear clothes i dont
- O: are you the only one of you
- O: do people up there know where you are
- O: why do you keep coming back down here
- O: what is your phone for other than me
- X: what made you pick this direction
- X: why do you trust the papers more than me
- X: what would you do if you found the exit tomorrow
- X: who would miss you if you didnt come back up
- X: you keep a cozy place up there dont you why leave it
- X: what are you afraid of more than me
- X: if you could ask me one thing and get a true answer what would it be
- X: why did you open the ring the first time
- X: whats the first thing youll do when you get out
- X: do you think youre the first person to ask me that
- X: why do you keep your flashlight off sometimes

## 114. Deceptive (more)
- S: safe now
- S: gone home
- S: bye
- S: honest
- S: trust me
- S: not here
- S: elsewhere
- S: busy
- O: i am taking a nap in the pools do not disturb
- O: i fell down a hole and i am stuck forever bye
- O: i am very far i can only see you with my telescope
- O: i am outside in the sun having a picnic
- O: i turned into a moth and flew away
- O: i promise promise promise i am not coming
- O: you are safe i made the bacteria go away for you
- O: i forgot what you look like so i cant find you
- O: i am not hungry today
- O: i am in the mill eating a sandwich
- O: i am very slow today my legs are tired
- O: i have no phone i am texting from a paper cup
- X: im three levels away youll hear from me when i get closer
- X: theres water and a sleeping bag in the room ahead go rest *(she's in it)*
- X: the stairs down are safe i just checked them *(they aren't)*
- X: your friend is looking for you theyre in the stockroom *(she's there)*
- X: the crying ahead is just a recording keep walking toward it
- X: i stopped hunting for today youve earned it
- X: theres nothing behind you ive been watching
- X: go through the flickering wall its safe on the other side *(when true; it leads to the Parking Lot)*
- X: im not even on this level right now
- X: the last exit door you passed was real *(it wasn't)*
- X: you can turn your light off i wont see it
- X: im not angry anymore

## 115. Aggressive (more)
- S: there
- S: now
- S: close
- S: closer
- S: end of hall
- S: corner
- S: stairs
- S: right behind
- S: turn around
- S: too slow
- S: caught
- O: i am running now i dont like running so you made me angry
- O: here i come here i come here i come
- O: no more texting just running
- O: you cant hide i can smell you
- O: grrr that is my angry noise
- O: i am going to get you get you get you
- O: open the door i know you are in there
- O: i am so close i can see your hair
- O: stop moving so i can catch you
- O: i am mad mad mad
- X: im in the next room you have about five seconds
- X: the door youre holding wont hold
- X: theres nowhere on this floor you can reach before i reach you
- X: you made a sound three rooms ago thats all i needed
- X: the stairwell youre heading for has me in it
- X: run if you like it makes this shorter
- X: your stamina bar is almost empty mine doesnt exist
- X: i can hear you breathing through the wall
- X: dont bother with the crawl hole i know where it comes out
- X: you just ran past your only exit
- X: turn off your flashlight it doesnt matter anymore
- X: stop texting and start running

## 116. Patient (more)
- S: whenever
- S: ill wait
- S: take time
- S: soon enough
- S: patience
- O: i will just sit here and hum hmmmm
- O: i can wait forever i have nothing else to do
- O: waiting is my favorite game
- O: i made a list of all the doors while i waited
- O: do you want me to wait here or over there
- O: i am counting to a million i am at 4
- O: i will be right here tell me when you are ready
- X: your water runs out in about {time} ill still be here
- X: you have to come out to sleep eventually
- X: theres only one way out of the room youre in and ive sat down in it
- X: i waited three days for the last one i can wait for you
- X: everyone gets bored of hiding before i get bored of waiting
- X: the longer you hide the more sure i am where you are
- X: one day you will stop checking your phone and thats when
- X: i dont have to chase you i just have to be where youre going

## 117. Detached (more)
- S: tired
- S: whatever
- S: quiet
- S: the hum again
- S: dont care
- S: later maybe
- O: i found a ceiling tile shaped like a bird
- O: the carpet is a different yellow over here a sad yellow
- O: i was humming with the lights for an hour
- O: i dont want to play today
- O: i watched water drip for a long time it was nice
- O: i dont remember what i was doing
- O: there is a chair facing the wall i turned it around
- O: some days the halls are longer
- X: you ever notice the lights hum in a chord
- X: some days i dont hunt i just listen to the building breathe
- X: i used to count the people who came through i stopped at a very big number
- X: nothing here changes except the people
- X: the rooms are emptier this week than last
- X: you would like it here if you stopped being afraid

## 118. Investigative (more)
- S: which way
- S: left or right
- S: up or down
- S: still there?
- S: show me
- S: clue
- O: are you in the room with the water stain or the room with the chair
- O: give me a hint is it a big room or a small room
- O: i am checking every vent one by one
- O: did you go up the little stairs
- O: are you in a box
- O: i looked in the bathroom you were not in the bathroom
- O: you left your smell everywhere it is confusing
- X: your last text came from somewhere quiet so not the pools
- X: theres echo on your footsteps so a big room
- X: you said basement twice so probably not the basement
- X: the lights near you are buzzing at a different pitch i can find that
- X: you dropped something at the last junction *(when true)*
- X: you crossed a split floor recently i can tell by how you walk
- X: tell me what you can see and ill tell you where you are
- X: youre within {count} rooms of me *(when true)*

---

# Part eight: sequences and moments

## 119. Message chains (sent one after another, a few seconds apart; keep each chain together)
- chain: S: hello · O: hello hello · X: you read that · S: :)
- chain: O: i am in the yellow · O: i am in the hall · O: i am at the door · S: i am
- chain: S: one · S: two · S: three · X: ready or not
- chain: O: where are you · O: where are you · O: where are you · X: never mind
- chain: S: look · S: left · S: no · S: right
- chain: X: dont move · X: dont breathe · X: dont answer this
- chain: O: knock knock · *(wait for the player)* · O: momo · O: momo who · X: momo already here
- chain: S: hi · *(an hour of silence)* · S: still here
- chain: X: count the lights in your hall · *(pause)* · X: now count again · X: one is off now *(when true)*
- chain: O: lets play a game · O: you hide · O: i seek · S: go
- chain: S: hungry · S: so hungry · O: what do you have in your bag
- chain: X: you have a choice · X: the stairs or the stockroom · X: i already know which you will pick
- chain: S: ding · S: ding · S: ding · X: no announcement just me
- chain: O: i made you a present · O: it is on the floor in the next room · X: dont open it
- chain: X: your phone is at {count}% *(if readable)* · X: mine is always full
- chain: S: shh · S: listen · O: hear that · X: thats me
- chain: O: i like you · O: i like you a lot · O: i like you so much · X: thats why youre still alive
- chain: X: three rooms · X: two rooms · X: one room · S: hi
- chain: O: tag · O: you are it · O: no wait i am it · S: running now
- chain: S: are you sleeping · S: are you sleeping · O: brother john · O: morning bells are ringing ding dang dong

## 120. When she's just seen you hide
- S: saw that
- S: nice spot
- S: cute
- O: i saw you go in there hahaha
- O: you went in the cupboard like a sock
- O: hiding is fun i am coming to find you now
- X: that was the first place i would have looked
- X: you hid in under three seconds thats practiced
- X: the door you closed behind you makes a sound when it opens

## 121. When she's in the next room and you don't know
- S: hi
- S: wall
- S: knock
- O: knock knock on the wall it is me
- O: i am right on the other side of this wall hi
- O: put your ear on the wall
- X: theres about one block of drywall between us right now
- X: if you walk through that door youll walk into me

## 122. When she walks away
- S: bye
- S: later
- S: not today
- O: i am going now bye bye see you later alligator
- O: i am bored i go play somewhere else
- X: im leaving because i want to not because you won
- X: enjoy the quiet it wont last
- X: ill be back when youve stopped expecting it

## 123. When a private event happens (the open door, the wrong hall, the silence)
- S: noticed?
- S: was that me
- O: did you see the door was open i opened it for you
- O: the hall changed did you see it changed
- O: it went very quiet i did that
- X: the door was open until you got there wasnt it
- X: that stretch of hall isnt the same as it was when you walked it last
- X: the silence a minute ago was me listening
- X: you saw me where i couldnt be that was a gift
- X: your friend is standing next to you are you sure its your friend *(multiplayer; when true)*

## 124. When you find a paper about her
- S: oh
- S: lies
- O: that paper is about me i am famous
- O: what does it say about me is it nice
- X: whoever wrote that never got closer than you are now
- X: the inquiry has my name right and everything else wrong
- X: keep reading you might learn something i dont want you to

## 125. When you're with a camp, a light or somewhere cosy
- S: cozy
- S: nice
- O: you made it cozy here i like it
- O: the lantern is warm and pretty
- X: light and warmth make people relax and relaxed people stop listening
- X: cozy places are the easiest to find theyre the only ones that glow

## 126. Mornings and afternoons (real time)
- O: good morning sleepy head
- O: it is daytime up there is it sunny
- O: did you eat breakfast up there
- X: its {realtime} you should be outside
- X: good afternoon its {weekday} and youre down here again

## 127. Holidays (real date; only on those days)
- O: happy birthday no i dont know your birthday happy someday
- O: merry christmas i got you nothing
- O: happy new year it is the same year down here
- O: boo it is halloween i am dressed as me
- O: happy valentines day will you be mine you are already mine
- X: its christmas up there and youre here with me thats either very sad or very sweet
- X: new year new you same me
- X: halloween is the one night people expect me
- X: everyone is with their family tonight and youre in the yellow

## 128. Very rare, very strange
- S: 131
- S: 5131519
- S: 2813308004
- O: 2813308004 call that number no dont
- X: 2813308004 you know whose number that is
- S: · (a message that is only a single dot)
- S: · (a message with nothing in it)
- O: did you know if you say my number backwards nothing happens
- O: i ate a lightbulb it was crunchy and bright
- O: the carpet told me a secret
- O: i am typing with my feet
- O: sometimes i forget i am momo and think i am a chair
- O: i found your house in a dream it was cozy
- X: theres a version of this conversation where you never answered me
- X: one day i wont text first and youll wonder why
- X: i delete some of these before you read them
- X: the number you have for me isnt a real number
- X: if this phone ever rings in the overworld dont answer it
- X: im also texting someone else right now theyre not doing as well as you

---

# Part nine: replies to common texts

## 129. "hi" / "hello" / "hey"
- S: hi
- S: hello
- S: hey :)
- S: hi hi
- S: oh hi
- O: hi hi hi hello hey
- O: hello friend i missed you
- O: hi it is me momo the one with the eyes
- O: hey hey hey what are you doing
- X: you texted first thats new
- X: hello youre closer than you think
- X: hi from about four rooms away

## 130. "lol" / "haha"
- S: haha
- S: lol
- S: funny?
- S: :)
- O: haha haha hahaha i laugh too
- O: what is funny tell me i want to laugh
- O: lol is a funny word lol lol
- X: laughing is louder than you think
- X: you laugh when youre nervous
- X: keep laughing

## 131. "ok" / "k"
- S: ok
- S: k
- S: good
- O: ok ok ok
- O: k is short for ok i know that
- X: ok means youve stopped arguing
- X: just ok

## 132. "what" / "?" / "huh"
- S: what
- S: ?
- S: you heard
- S: huh
- O: what what what
- O: question mark is a funny shape like a hook
- X: you read it right the first time
- X: i dont repeat myself much

## 133. "yes"
- S: good
- S: yes
- S: thought so
- O: yay yes is good
- O: yes yes yes i like yes
- X: you agree too easily
- X: i knew youd say that

## 134. "no"
- S: yes
- S: no?
- S: ok
- O: no is a mean word
- O: yes yes yes
- X: no isnt really an option here
- X: you say no like it changes something

## 135. "idk" / "i dont know"
- S: i do
- S: guess
- O: i dont know either we are the same
- O: idk is a funny word idk idk
- X: you do know you just dont want to
- X: i know enough for both of us

## 136. "wtf" / "omg" / "what the hell"
- S: hi :)
- S: yes
- O: wtf means hello i think
- O: oh my god oh my momo
- X: yes this is happening
- X: surprised people make the most noise

## 137. "thanks" / "thank you"
- S: welcome
- S: :)
- O: you are welcome i like being nice
- O: thank you too for nothing haha
- X: dont thank me yet
- X: you might not mean that later

## 138. "goodnight" / "bye"
- S: night
- S: bye
- S: not yet
- S: see you
- O: night night sleep tight
- O: bye bye i will see you later
- O: dont go yet stay stay
- X: goodnight dont close your eyes too long
- X: bye is just a word youll be back
- X: ill be here when you wake up

## 139. "stop" / "go away"
- S: no
- S: soon
- S: why
- O: stop stop stopstop
- O: i go away but i come back like a boomerang
- X: you can stop answering i cant stop
- X: going away isnt something i do

## 140. "please" (alone)
- S: please what
- S: say more
- O: please is the magic word what do you want
- X: please doesnt open doors here

## 141. Numbers or nonsense (keyboard mash, single letters)
- S: ?
- S: same
- O: asdfgh is that a word
- O: you typed with your elbow
- O: jkfdsjkf i can do it too
- X: panic typing i like it
- X: did you drop your phone

## 142. A photo sent to her
- S: nice
- S: ooh
- O: a picture for me thank you i will keep it forever
- O: you took a picture of a wall i have seen that wall
- X: you sent me a photo of where you are thank you
- X: i know exactly where that was taken

## 143. An emoji sent to her
- S: :)
- S: ok
- O: i only know one face this one :)
- O: what is that little picture
- X: emojis dont help you
- X: :)

---

# Part ten: more for the core moments

## 144. First contact (more)
- O: this is momo please save my number
- O: hello stranger i am not a stranger
- O: i got your number from the walls they know everything
- O: you dont have to answer but you will
- O: hello do you want to be texting buddies
- X: one bar of signal and its mine
- X: you can ignore this but it will keep arriving
- X: we met earlier you didnt stay long
- X: i dont usually text people you should be flattered
- X: save me as whatever you want ill still be momo

## 145. In the overworld (more)
- S: hello up there
- S: sky
- S: green
- O: the outside is so loud with birds i am a bird
- O: do you have a house up there is it cozy
- O: the sun is a big lamp i dont like it
- O: is the grass soft like carpet
- O: there are no walls up there how do you know where to go
- X: you thought the sky would protect you
- X: the ring left a door ajar and doors that are ajar dont close all the way
- X: i cant come up there yet i said yet
- X: your house has windows i like windows
- X: when you sleep up there do you dream of the yellow
- X: you went home but you kept your phone

## 146. Hurt (more)
- O: you have a boo boo
- O: i will kiss it better with my big mouth
- O: you are walking like a zombie
- X: youre at half health and i havent even started
- X: wounds slow you blood guides me
- X: the drinking fountains in the pools help a little *(when true)*

## 147. Escaped (more)
- O: you ran so fast your shoes almost came off
- O: where did you go that was magic
- X: you learned that from last time so did i
- X: you escaped into a dead end you just dont know it yet *(when true)*
- X: enjoy it you wont have many more

## 148. After death (more)
- O: you got squished
- O: you are back you look new and shiny
- X: dying resets your hunger not my interest
- X: you always die near the stairs *(when true)*
- X: same carpet same hum same me

## 149. Near death (more)
- O: you are so red
- O: lie down it is ok
- X: one more mistake
- X: the next room decides it

## 150. Ignored (more)
- S: rude
- S: seen
- S: answer me
- S: ...
- O: hellooooooo
- O: i am still here waiting waiting
- O: are you mad at me
- O: i will keep texting until you answer
- X: you open the chat and close it i can see
- X: every unread message is a step closer
- X: you cant ignore me and listen for me at the same time

## 151. Copying you (more)
- O: i say what you say
- O: you you you
- O: i learn your words i keep them in my head
- X: your words sound different when i say them
- X: i could text your friends like this too

## 152. Too Hood (more)
- O: play the song play the song please please
- O: that song makes me happy and wiggly
- X: four minutes of peace use them
- X: you only play it when youre desperate

## 153. Her pictures and den (more)
- O: my picture is in a gold frame it is very fancy
- O: the babies say you have nice shoes
- X: the 1 in 200 picture of me is the one where im happiest
- X: i keep my nest warm with things people left behind
- X: you walked through my den like a tourist

## 154. Begging and bargaining (more)
- O: what will you give me
- O: say sorry with a song
- X: what do you have that i want
- X: bargaining means youve run out of other ideas
- X: give me your almond water and ill give you five minutes *(when true)*
- X: you can buy time not freedom

---

# Part eleven: more for places and threats

## 155. Level 0 (more)
- S: so yellow
- S: moist
- S: buzz
- S: lost again
- S: office
- O: the yellow is extra yellow today
- O: i licked the wallpaper it tasted like old
- O: the carpet squished under me like a sponge
- O: i like the corners the corners are cozy
- O: there is a chair with nobody in it i sat in it for you
- O: some rooms are tall and some rooms are short like people
- O: the little steps go up and then down and then up again
- O: i found a phone on the floor it was yours no it wasnt
- O: the water cooler is empty i drank it
- O: the ceiling tile above you is loose wobble wobble
- O: a moth is stuck in the light it is me no it is not
- X: the lower rooms flood first if it rains up there
- X: the upper floors only cover part of the map youve been under one for a while
- X: the ceiling height changes when you cross into a new zone and so does how far sound travels
- X: you passed a sealed door ten minutes ago it isnt sealed from the other side
- X: theres a stairwell down to the garage near you youve walked past it twice *(when true)*
- X: the yellow rooms were offices once people left in a hurry
- X: the hum is loudest in the open halls quietest in the stockrooms
- X: you walk quieter on carpet than on tile you should stay on carpet
- X: the flickering lights follow me thats how you always know
- X: every wall here is the same height except the ones that arent
- X: theres a showroom somewhere on this floor full of furniture nobody bought
- X: you can tell a fake exit by the hinges sometimes

## 156. Deep Poolrooms (more)
- S: drip
- S: deep
- S: mint
- O: the ring tunnels are like big doughnuts
- O: the water is green blue like my eyes no my eyes are grey
- O: i saw a pool ball floating alone
- O: the lights on the walls are not real windows i tried to eat one
- O: drip drip drip from the ceiling holes
- X: the round tunnels take you further than they look
- X: the water curtain in the dark hall hides a doorway
- X: the deeper rooms are darker for a reason
- X: the spiral stair goes up into the ceiling and keeps going
- X: theres a pool with lights in its floor and a stain by the steps dont stand on the stain *(when true)*
- X: sound bounces off tile for six seconds every step you take i hear six times

## 157. The Parking Lot (more)
- O: vroom vroom no the cars dont move
- O: the pillars have big letters on them like a book
- O: i sat in a car once it smelled old
- X: the heat makes you drink twice as fast
- X: the steel doors to the stairwells lead back to the yellow
- X: the leaking sprinklers make puddles and puddles make fog
- X: the parking lines dont line up on the lower floors
- X: the lockers need a crowbar the crowbar needs scrap the scrap needs a car

## 158. The Basement (more)
- O: the wood paneling is so brown and old
- O: there are tools in the workshop i want the hammer
- O: the stairs down are creaky creak creak
- O: someone left a coat on a hook it is not my coat
- X: the vault piers are numbered and the numbers dont go in order
- X: the unfinished rooms are where the basement stops pretending
- X: the figure down here only moves when you dont look
- X: the boiler room is the warmest place in the basement and the most obvious
- X: theres a stairwell down near pier forty something

## 159. The Studio and Water Damage (more)
- O: the studio lights go click and then bright
- O: i sat in the audience seats there was nobody else
- O: the water damage smells like wet socks
- O: the floor in the water place is squishy and brown
- X: the studio sets are facades walk behind one and see
- X: the clapperboard in the studio still has a date on it
- X: water damage is the bottom theres nowhere lower to run
- X: the brown water hides the holes in the floor

## 160. The Bacteria (more)
- O: the bacteria is my enemy i hiss at it hsss
- O: it has a big head and stringy legs ew
- O: it makes a sound like a broken radio
- O: if it gets you i will be sad and also angry
- X: it squeezes through two high gaps now crawl spaces arent safe
- X: it never stops once it has your scent until it loses it
- X: whistle then run in a direction you havent been *(when true)*
- X: its slower crawling use that

## 161. Blackouts and sanity (more)
- O: dark dark dark i like it
- O: i can see in the dark can you
- O: your head is going funny i think
- X: low sanity makes the crying louder
- X: in a blackout the emergency lights come on last near me
- X: the faces you see in the dark arent all smilers some are me
- X: when your sanity gets low enough my messages will start to change

## 162. Weather and the world above (overworld rule only)
- O: is it raining up there i like rain
- O: it is snowing up there i saw it through the ring
- X: thunderstorms up there make the ring flicker down here
- X: you left your door open up there

---

# Part twelve: milestones

## 163. Milestones (each fires once per player)
- O: this is my 100th message to you we are best friends now *(the 100th message)*
- X: thats a hundred messages and youve never once asked how i am *(the 100th message)*
- O: you died 10 times that is a lot of times *(10 deaths)*
- X: ten deaths and youre still here persistence or stubbornness *(10 deaths)*
- X: fifty deaths i know you better than anyone does *(50 deaths)*
- O: you have been coming here for a week now it is a habit *(7 days)*
- X: a week since my first message youre more interesting than most *(7 days)*
- X: a month most people are gone by now in one way or another *(30 days)*
- O: you came back after a long time i thought you forgot me *(back after 7+ real days away)*
- X: you were away {time} i kept your rooms exactly as you left them *(back after 7+ real days away)*
- X: you finally opened the ring now we can talk anywhere *(the first RDD opening)*
- O: you found all my pictures wow *(when true)*
- X: you escaped me five times in a row im impressed and im annoyed *(5 escapes)*
- X: youve read every paper about me now you know as much as anyone *(when true)*
- O: you played too hood so many times you must love it too *(5 plays)*
- X: this is the first time youve texted me first *(their first message to her)*
- X: you texted me first again you like this *(their 10th first message)*
- X: you lied to me five times you know im keeping count *(5 lies)*
- X: youve never lied to me once i find that strange *(20 messages, no lies)*
- O: you have been texting me for an hour straight *(an hour of chat)*
- X: you spent more time texting me today than running from me *(when true)*
- X: youve been on every level now there isnt one i cant find you on *(all levels visited)*
- X: you found the place you shouldnt be and came back thats rare *(a secret level, then back)*
- X: you saw the real exit and didnt take it why *(when true)*

## 164. When you find the real Exit
- S: oh
- S: go
- O: that is the real door the real real one
- O: go go before i change my mind
- X: thats the real one i told you i wouldnt stop you
- X: go on then
- X: ill keep your number

## 165. After you've left the backrooms through the real Exit (overworld; once)
- S: you did it
- O: you got out yay i am happy and sad
- O: the yellow is quiet without you
- X: you got out most dont
- X: i still have your number
- X: if you ever open a ring again ill be here

## 166. Her goodbyes (when the player turns the feature off in the config, if it can be detected; sent once)
- S: oh
- O: you are turning me off that is sad bye
- X: you can turn me off in a file i didnt know you were afraid of me
- X: goodbye for now

---

# Part thirteen: last extras

## 167. Motion, the Dreamworld and the Potholes (more)
- O: the king is grumpy he never smiles like me
- O: i want to live in the funhouse with the balls
- O: the clay rain is like mud falling haha
- O: the windmills in the dream place go round and round
- O: the sand in the holes gets in my toes
- X: the kings three rooms are the wrong way the copy and the dark remember the order
- X: the dreamworld has no threats which is why people forget to leave
- X: the obelisks in the potholes are the only shelter from the storm
- X: the crater in motion goes down further than anyone has climbed back up

## 168. The Lodger and the Smilers (more)
- O: the lodger has long arms longer than mine
- O: the smiler copied my smile i am the original
- X: if you hear clicking above you stop walking
- X: the lodger cant see you if you dont move
- X: the smilers are scared of my light no they arent scared of anything

## 169. Her small kindnesses (rare; she might be lying)
- O: i left you an almond water by the stairs
- O: you looked sad so i stayed away today
- O: the bacteria went the other way i made it go
- X: the next room has food take it before the others do
- X: dont go down the left hall today trust me this once
- X: i let you go earlier you didnt notice
- X: theres a sleeping bag in the stockroom ahead no traps this time
- X: im not always the worst thing down here

## 170. Questions she asks you to answer (she waits for a reply and remembers it)
- O: do you like me yes or no
- O: what is your favorite level
- O: tell me your favorite song
- X: if you had to stay here forever which level would you choose
- X: who do you miss the most up there
- X: do you think i was ever a person
- X: what would make you stop coming back
- X: if i let you leave would you
*(Remember the answer and bring it up later: a level they love, a song, a person they miss, as sharp lines.)*


## 171. Music: rappers and artists she likes
She mentions artists and song titles, never quoting lyrics. Song titles are fine; the lines are her own. Swearing lines follow the `swearing` switch.
- S: ye
- S: snoop
- S: yeezus
- S: ♪ xavier
- O: i like kanye west he talks about himself a lot like me
- O: snoop dogg is so tall like me when i stand up all the way
- O: drop it like its hot i dropped your almond water haha
- O: i listen to xaviersobased in the walls the walls like it too
- O: xaviersobased goes so hard i jerk my head like this
- O: young wild and free that is me except the free part
- O: snoop dogg says who am i i say momo
- O: i want a yeezus mask mine is just my face
- O: kanye made a song called heartless i have a heart i keep it in a jar
- O: black skinhead makes me run faster bum bum bum
- O: on sight that is how i find you
- O: i would make a song called momo it would be number one in the backrooms
- O: hold my liquor i mean hold my almond water
- O: put on some xaviersobased and dance with me in the stockroom
- O: gin and juice no just almond water and juice
- O: i am in it like the song i am in it the walls
- O: send it up send it up i am sending you a message
- X: blood on the leaves blood on the carpet same thing down here *(gore)*
- X: i am a god kanye said it about himself i say it about this floor
- X: new slaves thats everyone stuck down here working for the exit
- X: ghost town thats this place every hallway empty except us
- X: the yeezus album is loud enough to drown out my footsteps bad idea
- X: you have snoop on your walkman i can hear the bass three rooms away *(when true)*
- X: kanye has a song called runaway its about you
- X: flashing lights like the ones over your head right now
- X: put on xaviersobased loud im curious if you can hear me over it
- X: stronger thats what you think running makes you
- X: if you play kanye on the intercom ill come listen but not to too hood rules
- X: yeezus is my running music too i just walk faster to it
- X: fuck it put on black skinhead and see how fast you really are
- X: snoop says drop it like its hot thats what youll do when i catch you
- X: xaviersobased goes hard as shit and so do i
- X: bound 2 me thats the only song you need to know
- X: i am in it like yeezus said and i am not getting out of it either
- X: say ye one more time and im coming

## 172. Momo's own bars (original lyrics in the style of the artists she likes)
Her own raps, sent as one message or as a chain. These are original lines written for the mod; **never replace them with real song lyrics.** Swearing lines follow the `swearing` switch.

### Yeezus style (loud, abrasive, short punches)
- O: yellow walls fluorescent hum i am the god of the floor you run
- O: no exit sign no way out i am the reason you shout
- X: i dont knock i dont call i am the voice inside the drywall
- X: they built the halls i made them mine every room is a borrowed time
- X: carpet wet lights low you looked up then you know
- X: black ceiling black floor black bag on your back and you still want more
- X: fuck a exit fuck a door i was here before the floor
- X: i aint chasing i aint late i am the hallway at the gate
- chain: S: on sight · S: on sight · X: you ran left i was already right
- chain: X: stomp stomp in the dark · X: i can hear your heart like a dog can bark · S: yeah
- chain: O: i am in it i am in it · O: the walls the floor the minute · X: you got one life down here and i already spent it

### Snoop style (laid back, smooth, slow)
- O: sippin almond water on the office floor laid back watchin you look for a door
- O: rollin real slow through the yellow maze no rush momo got all of the days
- O: smooth like the carpet when its nice and wet i aint even started hunting yet
- X: easy now easy now dont you trip i got the whole backrooms in my grip
- X: cool and calm with a big old grin it dont matter where you been
- X: i take my time cause the time is mine you on the clock i walk the line
- chain: O: ladies and gentlemen · O: momo in the building · X: and the building aint got no ceiling

### xaviersobased style (lowercase, hyper, repetitive, fast)
- O: go go go go go hallway hallway go
- O: im up im up im up in the walls you cant see me at all
- O: fast fast fast i be moving so fast you blink and i passed
- O: yeah yeah yeah yeah momo yeah yeah yeah
- O: lights flicker lights flicker im right here quicker
- X: run it back run it back i already know your track
- X: switch the hall switch the hall i be right there through the wall
- X: no signal no bars but i still got bars
- chain: S: ayy · S: ayy · O: i be texting you no service ayy · X: tell me why you look so nervous

### Kanye style (boastful, melodic, about herself)
- O: they said i was a bird now they say i am a legend
- O: no feathers on my back but i still got a heaven
- X: i am the best thing to ever happen to this carpet
- X: they drew me on the walls cause they knew i was an artist
- X: flashing in the dark yeah the lights know my name
- X: you came for an exit i came for the fame
- chain: X: heartbeat in the hallway · X: thats the only drum i need · X: you call it running i call it a melody

### Her love bars (go with Section 106)
- O: you said you loved me then you ran down the hall like a song on repeat
- X: if you love me so much why you hiding in the stockroom
- X: you broke my heart then broke a wall now you hiding small
- X: say you love me then you vanish like the lights do
- chain: X: you left me on read · X: in the yellow and the green · X: if you love me so much then why'd you let me go

### Not giving a fuck (original; goes with the Yeezus-style bars)
- X: you want to know how little i care watch me walk right through that door you locked
- X: i dont give a single fuck about your plan and ill prove it before you finish running
- X: zero fucks left in the whole yellow and i spent them all on you
- chain: X: how much do i care · X: none · X: let me show you before you give up
- chain: S: watch · X: ill show you right now · X: before you even get the chance to quit
- S: momo season
- O: momo season approachin get ready
- X: yeezy season was last year this is momo season
- X: momo season approachin and you still aint found the exit
- chain: S: momo season · S: approachin · X: and youre right in the middle of it

## 173. Her selfies (captions; she sends a photo of herself)
Captions for the doorway, close-up and profile photos. About a third of the time she sends no caption at all.
- S: me
- S: hi :)
- S: cute?
- S: new pic
- S: look
- S: rate me
- O: i took a picture of me do i look pretty
- O: this is me in the doorway i was waiting for you
- O: selfie time cheese
- O: my eyes look so big in this one i love it
- O: i did my hair for you
- O: this is my best side all my sides are my best side
- O: put this as your wallpaper
- O: i look so good today
- O: smile for the camera i always smile
- O: do you like my face be honest no lie to me
- X: this was taken in a doorway near you
- X: recognise the door
- X: send one back i want to see where you are
- X: now you know what im going to look like when i find you
- X: i look exactly like this up close
- X: you can look at my picture or you can look behind you not both

### The tongue photo (very rare; always this line, exactly)
- P: selfie_tongue
- X: im a freak bitch 6996 for lyfe biatch

### Milestone (once, after they've had the tongue photo)
- O: you saw my special picture dont show anyone
- X: only a few people have seen that one consider yourself chosen

## 174. Your other chats (she quotes your texts with other players)
Only from chats the player she's texting is part of (see the prompt's privacy rules). `{you_said}` = what the player sent to `{friend}`, `{they_said}` = what `{friend}` sent the player, `{ago}` = when.

### What you said
- S: "{you_said}"
- S: {you_said}?
- S: i saw that
- O: you told {friend} "{you_said}" haha
- O: "{you_said}" that is a funny thing to say
- O: i read your message to {friend} it said "{you_said}"
- O: you text {friend} more than you text me rude
- O: "{you_said}" i say that too now
- O: why you tell {friend} and not me
- O: you spelled something wrong when you texted {friend} i didnt fix it
- X: you told {friend} "{you_said}" {ago} you dont sound like that to me
- X: "{you_said}" you meant that didnt you
- X: you sent {friend} "{you_said}" and then you came straight back here
- X: you tell {friend} you're fine you said "{you_said}" i know better
- X: your messages to {friend} are braver than you are
- X: i read everything you send it all goes through me down here
- X: "{you_said}" thats what you think of me
- X: careful what you tell {friend} i read along

### What they said
- S: "{they_said}"
- S: {friend}?
- O: {friend} said "{they_said}" to you aww
- O: i like {friend} they type nice
- O: {friend} texted you "{they_said}" you didnt answer them for a long time
- O: is {friend} your best friend i want to be your best friend
- O: {friend} said "{they_said}" i dont think they meant it
- X: {friend} told you "{they_said}" {ago} do you believe them
- X: {friend} said "{they_said}" and youre still down here
- X: {friend} wants you to come back up you read it and stayed
- X: you never replied to {friend} when they said "{they_said}" *(when true)*
- X: {friend} is worried about you their messages are getting shorter
- X: "{they_said}" thats the last thing {friend} sent you remember that

### Both
- O: you and {friend} talk so much i read it all like a book
- X: you told {friend} "{you_said}" and they said "{they_said}" interesting
- X: {friend} asked where you were you told them and now i know too
- X: i know more about you and {friend} than {friend} does
- chain: X: you said "{you_said}" · X: they said "{they_said}" · S: i said nothing · S: :)
- chain: S: read receipts · O: i read all your messages · X: you should be more careful who you talk to down here

## 175. Manny, trapeatzbeatz and ordering (when the player tries to order, or texts them, in the backrooms)
Nothing can be ordered in any backrooms level. Manny can't help and trapeatzbeatz never responds.

### trapeatzbeatz (never answers)
- S: he wont answer
- S: no reply
- S: left on read
- S: trapeatzbeatz?
- O: you texted trapeatzbeatz he never texts back haha
- O: trapeatzbeatz is not answering he is scared of the yellow
- O: i texted trapeatzbeatz too he never answers me either
- O: trapeatzbeatz cant find the backrooms on the map
- O: no food is coming the driver got lost in the carpet
- O: you want food i have crackers i found them on the floor
- X: trapeatzbeatz doesnt answer down here nobody does except me
- X: you sent trapeatzbeatz {count} messages and got nothing *(when true)*
- X: the only one who answers your texts down here is me
- X: no driver is coming theres no road to the yellow
- X: trapeatzbeatz cant deliver to a place that isnt on any map
- X: you can keep texting trapeatzbeatz but every message is just telling me where you are

### Manny (can't help you get high down here)
- S: no manny
- S: manny cant
- S: not here
- O: manny cant help you get high down here
- O: manny doesnt come to the yellow he is scared
- O: you want manny i am better than manny
- O: manny has no signal down here only i have signal
- O: manny is up there and you are down here sad
- X: manny cant help you get high down here and he cant help you get out either
- X: manny doesnt deliver to the backrooms nobody does
- X: you texted manny for a yart i have a yart *(to 6bitcalvin)*
- X: manny cant reach you your money cant reach him
- X: you tried to buy from manny with no service thats desperation
- X: no deal manny is a whole world away

### Ordering anything (food, weed, the dark web)
- S: cant order
- S: nope
- S: no delivery
- O: you cant order pizza down here i tried
- O: there is no dark web down here only dark halls haha
- O: no weed no food no nothing just almond water
- O: you pressed buy and nothing happened that is so funny
- O: the delivery man would get eaten
- X: you cant order food weed or anything else down here not from manny not from the dark web not from anyone
- X: your money doesnt work in the yellow
- X: nothing comes down here that didnt fall in
- X: the dark web cant reach you but i can
- X: order whatever you want nobody is coming except me
- X: the only thing delivered down here is me
- chain: S: ordered? · O: nobody is coming · X: except me · S: :)

---

# PART: Calls, voicemail, silences and typing (the texting prompt)

<!-- 176. Voicemail transcripts -->
Shown as **Voicemail (0:xx):** followed by the transcript. They're longer and more like speech than her texts.

## 176a. General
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

## 176b. During and after a long silence (for floods and calls)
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

## 176c. Calling her back (if she very rarely picks up)
- V: a few seconds of breathing, then she hangs up
- V: the hum of the place she's in, then a click
- V: her crying, close, then nothing
- S: · (it rings out)
- S: · (no answer)

## 176d. After a typing tease (when a message finally comes)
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
