# Critter: Prototype 0.31

Its personality as three dials (energy, wit, curiosity) that asking turns, use drifts a little, and Controls shows with a history. Built on 0.30.2. No new brain file: brain v3 stays.

## New in 0.31: character

### Why

The roadmap's "Has a personality the owner can adjust by asking" and the plan's item 5: personality as dials, adjusting by asking, slow drift, history. The concept doc has said since Nov 11 that personality "starts from a style the owner picks, drifts slowly with use, and can be reset"; until now it was three fixed styles.

### What changed

- **Three dials**, each 0 to 100: **energy** (calm to bouncy), **wit** (earnest to dry) and **curiosity** (content to nosy). Calm, Bouncy and Dry are now starting points on them; picking one puts the dials there.
  - Its **face** (how fast it moves, how much it smiles), its **voice** (speed and pitch) and how it **wanders** follow the dials smoothly. At each style's starting point they're within a hair of how that style was before.
  - Its **words** use whichever of the three styles the dials are nearest, so a calm critter asked to be more playful three times starts talking the Bouncy way, and says so.
- **Asking turns a dial** by 15: "be more playful", "be calmer", "be drier" / "be more sarcastic", "be more serious" / "be nicer" / "be less sarcastic", "be more curious", "be less nosy". "Be yourself again" goes back to the style picked. "Describe yourself": "I'm fairly calm, very earnest and somewhere between content and nosy." ("Be quieter" still changes how much it talks; "calm down" isn't a dial, since that's for the moment.)
- **Slow drift.** Each day: lots of play on its home screen (15 or more moments, counted at most once every 20 seconds) makes it 1 bouncier; a quiet day (2 or fewer moments and 2 or fewer requests) makes it half a point calmer; lots of questions (8 or more) makes it half a point more curious. Days the app isn't opened count as quiet, up to a week. Drift never takes a dial more than 15 from where you put it; asking moves where that is. Wit doesn't drift.
- **Controls → Personality** has the dials as sliders, a line describing it, Back to (the style picked), and "How it's changed": what was asked, set or picked, and when drift moved it noticeably (5 or more).
- Kept in its own small file, as the style always was (PersonalityStore.kt). An install from before starts with the dials at its style's point, so nothing changes until you ask or it drifts.

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.31". Controls → Personality should show three dials at the style's point.
2. "Describe yourself."
3. "Be more playful" a few times. Watch the face get quicker, and the words turn Bouncy on the third time (from Calm). "Hear it" in Controls → Personality: the voice should be a little higher and quicker.
4. "Be yourself again." The dials go back.
5. Move a slider and let go: "How it's changed" gets a line.
6. Over the next days, whatever drift happens shows up in "How it's changed".

### What I'm unsure of

- **How fast it drifts** is a guess: at most about 15 days of lots of play to reach the edge. Tell me if it's too slow to notice or too quick.
- **What counts as play** is any touch on its home screen, at most once every 20 seconds, which includes opening pinned apps from there.

### How it works

- `Character.kt` (new, pure Kotlin with tests): `Character` (the dials), `presetOf()`, `style()` (nearest style), `faceTempo` and friends, `Temperament.withCharacter()`, `parseCharacterAsk()`, `nudge()`, `nudgeAnswer()`, `describeCharacter()`, `driftDay()`, `driftNote()`, and the history (`CharacterNote`, `notesToText()`).
- `PersonalityStore.kt`: the dials, their anchor, today's use (`notePlay()`, `noteAsk()`, `rollDay()`) and the history. `style` is now the style nearest the dials; setting it puts them at its point.
- `CritterBrain.kt`: `character`, `characterNotes`, `refreshCharacter()`, `setDial()`, `resetCharacter()`. `MainActivity.kt`: touches count as play; the face and the roaming take the dials; the dials are read again when the ask bar closes and when the home screen comes back. `FaceView.kt`, `FetchPanel.kt`, `LooksPanel.kt`, `Voice.kt`: the dials set the face and voice. `FetchActions.kt`: `replyCharacter()`, and each request counts towards drift. `PersonalityPanel.kt`: the dials, Back to, and the history.
- devcheck: `Character.kt` joins the logic tests, with 44 new checks; a stand-in for Material's `Slider`.

## From 0.30.2: "good night" is "goodnight"

On the A15 (Dec 24, 2026) a goodnight shortcut was taught, but saying "goodnight" got "I don't know how to fetch goodnight". Speech can hear it as "good night", "goodnight" or "Good-night!", and the shortcut's words had to match exactly. Now a shortcut's words are compared as letters and digits only, without spaces (`triggerKey()` in Teach.kt), so they all match, and a shortcut already taught starts working with no need to teach it again. 4 new checks.

Also from that test, not a bug but worth knowing: a text arriving is only **said aloud** when Messages is marked Important (in the pile) and Talking is set to When it matters, or when you've asked "always tell me when Zac texts" / "let me know when Zac texts", which speak at any talk level. Otherwise it shows on the critter's home screen: always for Important apps, and for other apps when the look is Play area.

## From 0.30.1: signed with the right key

v0.28 and v0.30 from GitHub wouldn't install over the A15's Critter ("App not installed"). GitHub's build had signed them with a key it made on the spot, not Zac's Android Studio key from the repository secret: the build ignored the key file where the workflow put it. Now the build is pointed at the key directly (`CRITTER_DEBUG_KEYSTORE` in app/build.gradle.kts and fetcher/build.gradle.kts, used only on GitHub), the workflow checks that the key opens, checks both APKs carry it before making a Release, and writes the key's fingerprint and creation date in the Release notes. Nothing else changed; the test steps are under "New in 0.30" and below.

Don't install v0.28 or v0.30: their APKs carry throwaway keys.

## From 0.30: teaching

### Why

The roadmap's "Can be taught", and the plan's "teaching without retraining": shortcuts, names and preferences saved as plain entries the owner can see and delete, so they work with any brain. In the talking brain test, teaching was where the plain runs did worst (1 of 5): both steps of "goodnight", saving "Pops", "be a bit quieter".

### What changed

- **Shortcuts.** "When I say goodnight, turn on Do Not Disturb and set an alarm for 7." Later, "goodnight" does both, and says how each went.
  - Steps can be anything it finishes on its own (timers, alarms, music, the flashlight, the ringer, Do Not Disturb) and the weather or news. Up to 6 steps, split at "and", "then" and commas; "play rock and roll" stays one step.
  - Never texts, calls, opening apps or anything else that needs you to see or hear it first. It says so if you try.
  - Each step goes through its own rules when the shortcut runs. If one would need you (Do Not Disturb's permission, a choice), the shortcut doesn't start, and it says which step.
  - The shortcut runs when what you say is exactly its words ("goodnight", "Goodnight!"), not when they're part of something longer. A shortcut can't run another.
- **Names.** "When I say Pops, I mean Dad", "Pops means my dad", "I call my dad Pops". Then "call Pops", "text Pops on my way" and "what did Pops say?" all mean Dad. Whole words only. "Remember…" keeps your own words.
- **Talking less or more.** "Be a bit quieter", "talk less", "you talk too much" move it down one talk level; "you can talk more" moves it up one. (There are two levels for now: Silent, and When it matters.)
- **Seeing and forgetting.** "What have I taught you?" lists them. "Forget the goodnight shortcut" and "stop calling Dad Pops" forget one. Controls → Memory lists them all with Forget. In privacy mode it learns nothing new.
- **Memory format 8** keeps shortcuts and names. Format 6 (0.27.5) and format 7 (0.28) files still open.

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.30".
2. "When I say goodnight, turn on Do Not Disturb and set an alarm for 7." It should say it back. Then "goodnight": both should happen, and Controls → Memory should list the shortcut. (Do Not Disturb needs its permission first; if it hasn't been given, the shortcut should say so instead of starting.)
3. Turn Do Not Disturb off again, and delete the 7:00 alarm in the Clock app.
4. "When I say help, call mom": it should refuse.
5. "When I say Pops, I mean" and a contact's name, then "call Pops": it should call that contact (after the usual read-back).
6. "Be a bit quieter", then Controls → Talking should show Silent. "You can talk more" changes it back.
7. "What have I taught you?", then "forget the goodnight shortcut".

### What I'm unsure of

- **Which steps it understands** depends on the rules alone, not the brain, so a step has to be worded the way the rules know ("set an alarm for 7", not "wake me at 7"). If it says it didn't follow, try plainer words.
- **A shortcut word that's also a request** ("pause") would run the shortcut instead. That's by design, but tell me if it surprises anyone.

### What to send Claude

- Shortcuts or names it didn't understand, with the exact words.

### How it works

- `Teach.kt` (new, pure Kotlin with tests): `parseTeach()` → `TeachAsk`; `workOutTeach()` decides between a shortcut, a name, not allowed and not understood; `teachSplits()` and `stepsOf()` (which backs up, so "play rock and roll" stays whole); `shortcutStepOk()` (`allowedInShortcut()`); `addShortcut()`, `shortcutFor()`, `addAlias()`, `withAliases()`, `goodAlias()`, `findTaught()`, `taughtLines()`, `listTaughtAnswer()`, `talkStep()` and `talkAnswer()`.
- `FetchActions.kt`: `resolvePlain()` now checks teaching, then shortcuts, then puts names in, before everything else (`resolveUntaught()`). `replyTeach()` and `runShortcut()`. `FetchReply.taughtChange`, applied by `FetchPanel.kt`.
- `Memory.kt`: format 8. `MemoryPanel.kt`: "What you taught" with Forget.
- devcheck: `Teach.kt` joins the logic tests, with 50 new checks (requests, steps, names, talk levels, format 8, and that format 7 files still open).

## From 0.29: knows when, and matches by meaning

### Why

The roadmap's "Remembers, and knows when": "When did I say my appointment was?" "Where did I put that?" Until now it only answered when the words matched, and never said when it was told. The talking brain test (Nov 15) missed both too: "where did I leave the car?" with the memory "parked", and which day it was told something. Each memory already kept when it was told, so this needed no change to the memory file.

### What changed

- **Matches by meaning.** Words that mean the same thing here count together: "car" and "parked", "checkup" and "dentist appointment", "Mum" and "Mom", "keys" and "fob", "code" and "lock", and about 30 more groups (Remember.kt lists them). It ranks by how much of the question a memory answers, then by how much of the memory the question explains, so "where did I leave the car?" picks "I parked on level 3" over "my car keys are in the blue bowl". A same-meaning word counts a little less for getting in at all, so "what's the wifi password?" won't answer with a bike lock code.
- **Says when you told it**, if it wasn't today: "You told me on Monday that you parked on level 3." Calm, Bouncy and Dry each word it their way.
- **Works out the day a memory names**, from the day it was told: "my appointment is Thursday at 3", told on Monday and asked on Wednesday, adds "That's tomorrow, Thursday, Dec 24." It understands today, tomorrow, yesterday, weekdays ("next Thursday" is the following week's), "in 3 days", "Jan 5", "the 5th of January", "1/5", "the 28th", a year, and Christmas, New Year, Halloween and Valentine's. Birthdays and holidays come round again each year.
- **"How many days until my appointment?"**: "1 day: it's tomorrow. Your dentist appointment is Thursday at 3: Thursday, Dec 24."
- **"When did I tell you about my locker?"**: "You told me yesterday: your locker is 112."
- **"What did you do yesterday?"**, "...on Monday?", "...last Wednesday?", from its list of what it did.
- **Controls → Memory** shows when each thing was told ("Told on Monday").

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.29".
2. "Remember I parked on level 3", then "where did I leave the car?" It should answer with level 3.
3. "Remember my dentist appointment is" followed by a day this week, then "when is my checkup?" and "how many days until my appointment?"
4. The next day, ask again: it should say "You told me yesterday", and the day should have moved on ("That's today").
5. "Remember Mum's birthday is" and a date, then "when is mom's birthday?"
6. "What did you do yesterday?"
7. Controls → Memory: each memory has a "Told …" line.

### What I'm unsure of

- **The meaning groups are a hand-made list**, so they cover common things (cars, keys, appointments, family, medicine, travel and so on) and miss others. Tell me what it misses and I'll add to them.
- **"Next Thursday"** means the Thursday of the following week. Some people mean the very next Thursday; say if the A15's owner does.
- **Dates are read US style**: 1/5 is January 5.

### What to send Claude

- Questions it answered wrongly or didn't find, with the memory they should have found.

### How it works

- `Dates.kt` (new, pure Kotlin with java.time, with tests): `findDay()` reads the day a memory names, counted from the day it was told; `daySentence()`, `daysToGo()`, `upcoming()` (a yearly day moves to its next time round), `dayName()`, `toldWhen()`; and `parseDeedsDay()` and `answerDeedsOn()` for other days.
- `Remember.kt`: `meaningGroups` and `wordSenses()`; `recall()` ranks as above; `MemoryAsk.WhenTold`; `answerWithWhen()`. No memory format change: a memory's `id` has always been when it was told.
- `Personality.kt`: `toldLine()` takes when it was told. `FetchActions.kt`: deeds on another day. `MemoryPanel.kt`: the "Told …" line.
- devcheck: `Dates.kt` joins the logic tests, with 62 new checks.

## From 0.28: Ears

### Why

Next on the roadmap: "Dad just texted." "What did he say?" Until now the critter spoke per app ("Something from Messages") and couldn't answer a follow-up. Ears is the roadmap's third step, after hands.

### What changed

- **It knows who wrote.** For a message from a person, in any messaging app, the face says "Dad texted." or "Jess sent a message on WhatsApp." instead of "Something from Messages". Important apps say it aloud the same way. While the phone is locked, it still names nobody.
- **Follow-up questions**, typed or spoken:
  - "What did he say?", "What did Dad say?", "Read it", "Read me Jess's message". It reads that person's last few messages (up to about 400 letters), with Open it to see the rest. If one smells off, it says so before reading.
  - "Did Dad text me?", "Any messages?", "Who texted me?"
  - "Call him back."
  - "He" and "she" mean whoever just wrote or was just talked about, for 15 minutes.
- **Replies.** "Tell him sounds good", "Reply on my way", "Reply to Dad see you at 6", "Tell Jess I'm on my way".
  - It answers through the message's own notification, the same reply box the notification shade has. So it works in WhatsApp and other apps as well as Messages, and needs no extra permission.
  - It reads the words back first, with 5 seconds to cancel, like texts.
  - It won't answer a message that smells off, or send words that look like a code; it offers to open the message instead.
  - If there's no message from that person to answer, it's an ordinary text, as before.
- **Let me know when.** "Let me know when Mom texts" tells you once (it waits up to a week). "Always tell me when Dad texts" tells you every time, even when that app is set to Hold back. "Stop telling me about Dad" ends it.
  - It says who aloud at any talk level, even Silent, because you asked. Let me be, Do Not Disturb, silent mode and calls still keep it quiet. While the phone is locked it only says "The message you were waiting for just came."
  - Controls → Notifications lists them, with Remove. They're kept in the encrypted memory, and Forget everything clears them.
- **What can you do?** now includes reading and answering messages. Suggestions as you type include "Any messages?", "What did they say?" and "Let me know when …". Requests about messages are never kept for suggestions.
- **Memory format 7**: held-back messages keep who sent them, and the people it listens out for are saved. Format 6 files (the A15's) still open.

### Test steps (on the A15 or the emulator, never the Note 10+)

The A15 needs messages from real people for this, so it's mostly for its owner, with a few texts from Zac.

1. Install from the v0.28 Release on GitHub. Controls → For testing should say "Prototype 0.28".
2. Text the A15 from another phone (say as "Zac"). The face should say "Zac texted." (Messages set to Important: also said aloud, if Talking allows.)
3. Open the ask bar and try: "What did he say?", "Did Zac text me?", "Any messages?"
4. "Tell him got it". It should say "Replying to Zac: “got it”" and count down. Let it send, and check the reply arrives. Try "Reply ok" and Cancel once too.
5. The same with WhatsApp or another chat app, if the owner uses one.
6. "Let me know when Zac texts", then lock the phone and text it: it should say "The message you were waiting for just came." Then unlock: Controls → Notifications should no longer list Zac.
7. "Always tell me when Zac texts", then set Messages to Hold back in the pile. Text it: it should still tell you, and the message should be in the pile, held back.
8. Text it something that smells off ("Your account is suspended, verify at http://12.34.56.78/a"), then "Reply ok": it should refuse and offer to open it.

### What I'm unsure of

- **Every app writes its notifications differently.** Samsung Messages, Google Messages and WhatsApp should name the sender; some apps put "2 new messages" or a group name where the person goes, and then it won't know who wrote.
- **Replying through the notification** depends on the app accepting it. If one refuses, it opens the message for you to answer.
- **Once a message is opened in its app**, the notification usually goes, and with it what the critter can read.
- **The locked wording** ("The message you were waiting for just came") is my choice, to keep the rule that it names nobody while locked. Saying "Mom texted" even when locked would be more useful; say if you'd rather.
- **"Tell Jess …"** now first looks for a message from Jess to answer in its own app. With none, it's a text.

### What to send Claude

- Which steps worked, and the exact words it said where they looked wrong.
- Which messaging apps the owner uses, and whether it knew who wrote in each.

### How it works

- `Ears.kt` (new, pure Kotlin with tests): who a message is from (`senderOf()`, `cleanSender()`), who "he" is (`EarState`, `whoIsMeant()`, 15 minutes), the requests (`parseEarAsk()` → `EarAsk`), the answers (`answerWhatSaid()`, `readOut()`, `answerAnyFrom()`), replies (`readBackReply()`, `gateReply()`, `splitReply()`), and "let me know when" (`Watch`, `addWatch()`, `removeWatch()`, `watchFor()`, `afterFiring()`, `watchLine()`). Also `personArrivalWords()`.
- `Brought.kt`: `BroughtItem` gains `sender`, `said` (its last 5 messages), `canReply` and `chat`.
- `NotificationShelf.kt`: reads them from each notification (`Notification.EXTRA_MESSAGES`, the sender's `Person`, the reply action with a `RemoteInput`); `reply()` answers through the reply box; on an arrival from someone listened out for, the `Arrival` is `watched` and `Voice.announceWatched()` says so. The owner's own reply showing up in a conversation isn't announced.
- `FetchActions.kt`: `replyEar()` and `replyToPerson()`, checked before memory and the rules. `FetchReply.watchChange` changes the list, applied by `FetchPanel.kt`.
- `Memory.kt`: format 7. `Hands.kt`: Read and Reply. `Talk.kt`: Important arrivals say who; Silent's description. `MainActivity.kt`: the face for a watched arrival. `RitualsPanel.kt`: `WatchesList()`, on Controls → Notifications. `Suggest.kt`: three suggestions; message requests aren't kept.
- devcheck: `Ears.kt` joins the logic tests, with about 100 new checks (requests, answers, replies, watches, wording, format 7, and that a format 6 file still opens).

## From 0.27.5: why it stops, the smoothness tour, and glows by area

### Why

The readout from Dec 17 to 23 (0.27.3, battery set to Unrestricted) showed three things:

- **The app started 101 times in five and a half days**, so Android still stops it often.
- **The screen stayed at 90 Hz**, so the slow bodies really were slow: Jellyfish kept 68% of the screen's pace and Kitsune 71%, while Abyss kept 99%.
- **The number of glows didn't predict smoothness.** Abyss draws 37 small glows and runs smoothly; Kitsune drew 14 large ones and didn't. What matters is how much of the screen the glows cover.

### What changed

- **Why it stopped** (Controls → For testing, under Right now): Android's last 16 records of the app stopping, grouped by reason. Each group says how many were with the critter on screen, and how much memory the app was using. For example: "11 × Android needed the memory (all in the background); the app was using 180 to 420 MB." It's in Copy the numbers too.
- **The smoothness tour** (For testing → Run the smoothness tour). It shows every one of the 31 bodies in turn on the home screen, until each has been seen about for 30 seconds (or 75 seconds have passed), about 18 minutes in all.
  - The screen stays on, and the critter is called over every 8 seconds so it stays about.
  - A banner at the top says which body it's on, with Stop. The owner's own body choice isn't changed.
  - The results go into their own table, least smooth first, kept through Start over and replaced by the next tour.
- **Jellyfish and Kitsune**, made cheaper to draw:
  - **Jellyfish:** only the bell keeps a real glow. The tentacles and arms each get a wider, fainter stroke underneath instead. That's 2 glows instead of 15, covering 4% of a screen instead of 27%.
  - **Kitsune:** each tail gets two wider, fainter ribbons underneath instead of a blur; the body keeps its glow. That's 5% of a screen instead of 17%.
  - Both were drawn before and after with the glow shown, and look nearly the same: see `devcheck/glow-0.27.5.png`.
- **devcheck's glow check now measures area.** It runs every body and fails any whose glows cover more than 8% of a screen a frame (Abyss: 4%, smooth). devcheck's drawings now show glows the way Android draws them, so glowing bodies can be judged by eye.
- The smoothness line no longer says "the screen at 60 Hz 0% of the time".

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.27.5".
2. Look at **Why it stopped**, and send it to Claude (or Copy the numbers).
3. When the phone can sit for 20 minutes, ideally charging: For testing → **Run the smoothness tour**. Leave it alone until the banner says it's done. Then Copy the numbers and send them.
4. Look at Jellyfish and Kitsune: do they still glow the way they did?
5. Any **Last stop** line under For testing → the brain file (from 0.27.4)?

### What I'm unsure of

- **Charging during the tour** may make the phone run warmer or faster than on battery. It's a fair comparison between bodies, but maybe not exactly everyday numbers.
- **Called over every 8 seconds**, the critter spends much of the tour coming to the middle and pottering about. That's a fair sample of how it moves, but it isn't the same as a day of roaming.
- **The new halos** are judged from my drawings; the A15's screen may show them a little differently.

### What to send Claude

- **Why it stopped** and the tour's results (both in Copy the numbers).
- How Jellyfish and Kitsune look now.

### How it works

- `StopRecords.kt` (new): `exitReasonWords()`, `recentExits()` (`ActivityManager.getHistoricalProcessExitReasons`), `wasOnScreen()` and `recentStops()`. The brain's safety net (0.27.4) uses them too.
- `Readout.kt`: `StopInfo` and `describeStops()`; the tour's `tourAt` and `tour` (saved as `tourat=` and `tourbody=`), `tourStarted()`, `withTourFrames()` and `describeTour()`.
- `SmoothnessTour.kt` (new): the tour's state, `TourDriver()` (its clock while the home screen is up, keeping the screen on, calling the critter over, and the banner), and the button on For testing (`ControlsPanel.kt`).
- `CritterBrain.kt`: `shownForm` and `shownDen`, the body and background the home screen shows (the tour's while it runs). `MainActivity.kt` uses them.
- `ReadoutKeeper.kt`: frames also go to the tour while `touring`; `tourStarted()`, `tourNs()` and `tourEnded()`.
- `FormsAnimals1.kt`: Jellyfish's and Kitsune's halos.
- `Pen.kt`: `NoPen` follows transforms and measures `glowArea` and `paintArea`.
- devcheck: `FormSheet.kt` draws glows as an SVG blur (Android's radius × 0.577 + 0.5). `TestFetch.kt` has the glow check by area (`GLOW_AREA_BUDGET` = 8% of a screen) and prints "GLOW AREA" and "PAINT AREA" per body, plus tests for the tour, the stop records and the 60 Hz fix.

## From 0.27.4: the brain stays on unless it may be to blame

### Why

On the A15, "Use the brain" was found switched off, and its owner didn't know why. Since 0.6, if the app stops while the brain is working (waking up, thinking, or reading its actions ahead after an answer), the brain switches itself off at the next start, in case it caused the stop. It couldn't tell a brain crash from Android stopping the app, and the readout suggests Android was stopping it often.

### What changed

- At the next start after such a stop, the app reads **Android's own record of why it stopped** (Android 11 and later). The brain switches itself off only if:
  - the app crashed (including in native code, where the brain runs) or stopped responding, or
  - Android ran out of memory **while the critter was on screen**, since the brain is the biggest thing it loads.
- Being stopped in the background, being closed or force-stopped, or an update leaves the brain on.
- On Android 10, with no record kept, it switches off as before.
- Controls → For testing → the brain file shows **Last stop**: what happened and whether the brain stayed on. For example: "The app stopped while the brain was working (Android needed the memory, in the background). Not the brain's doing, so it stayed on."

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.27.4". The readout keeps counting; no need to start over.
2. Check "Use the brain" is on. Use the phone normally.
3. Now and then, look at For testing → the brain file for a **Last stop** line. If there is one, send it to Claude.

### What I'm unsure of

- **Whether the last record is the right one.** The app reads the most recent stop. If the app started and stopped again without using the brain in between, it would read that later stop instead.
- **The speed test's own safety net** still blames the setting it was trying whenever the app stops mid-test, whatever the reason. That's rarer, and the speed test is easy to run again.
- **The owner still won't see the note** when the brain does switch itself off, unless they open Controls → Brain (AI). If that matters, the critter could say so the next time they ask it something.

### What to send Claude

- Any **Last stop** line, and the copied readout after a day or two (from 0.27.3).

### How it works

- `BrainModel.kt`: `checkLastRun` now takes the context and reads `lastStop()`: the most recent `ApplicationExitInfo` from `ActivityManager.getHistoricalProcessExitReasons`, its reason and whether the app was visible (`importance <= IMPORTANCE_VISIBLE`).
- `BrainTools.kt` (**pure**): `brainSwitchesOff(crash, lowMemory, onScreen)` makes the call, with logic tests.
- `CritterBrain.kt`: `brainLastStop`, shown on For testing by `BrainSection`.

## From 0.27.3: is it being stopped, and at what rate is the screen

### Why

The 0.27.2 readout from the A15 (to Dec 17) settled the battery question. The critter's screen used 2.0% an hour, other apps with the screen on 7.1%, and the screen off 0.6%. It also raised two new questions:

- **350 hours were "screen on or off not known".** The app only hears the screen go on and off while its notification access is running. So that access seems to be stopped much of the time, and the notification pile, the warnings and the routines would miss things too.
- **Shadow showed 74 frames a second and Contour 81 over long runs,** against 85 to 89 in short ones. That may be the screen dropping from 90 Hz to 60 Hz (Samsung does this in power saving) rather than the critter being slow, and the readout couldn't tell.

### What changed

- **Notification access on the readout.** A new section counts, from now on, how much of the time away from the critter's screen notification access was running. It also counts how many times the app and its notification access started; each start after the first means Android had stopped it, or the phone restarted.
  - **Right now** says whether notification access is on in Settings, whether it's running at this moment, and whether Critter's battery setting is Unrestricted.
  - **Open Critter's app settings** goes straight to Critter's page in Settings, where Battery → Unrestricted keeps Android from stopping it.
  - All of this is in **Copy the numbers** too.
- **The screen's pace.** Each body's line now says what share of the frames the screen could show it actually drew (100% is perfectly smooth), and how much of the time the screen was at 60 Hz. For example: "Shadow: 74 frames a second, 98% of the screen's pace (the screen at 60 Hz 50% of the time), ...". The screen's rate is looked at once a second. Bodies counted before 0.27.3 don't have it until they've been seen again.
- **The speed test** sums up a setting that failed in one line. The graphics chip's garbled answers now read "Its answers came out garbled, so they couldn't be read as actions." instead of a screenful of parser output.

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.27.3".
2. Under **Right now**, note what it says. Then tap **Start over**, so the notification access count starts clean.
3. Choose Kitsune, Shadow and Contour for a while each, as before.
4. If **Right now** says the battery setting isn't Unrestricted, ask the owner whether they'll allow it. If so, use **Open Critter's app settings**, then Battery → Unrestricted. A day with it and a day without would show the difference, if you have time.
5. After a day or two, **Copy the numbers** and send them.
6. If you like, run the brain's speed test again: the graphics chip line should be one short sentence.

### What I'm unsure of

- **Whether "Unrestricted" is enough on the A15.** Samsung also has lists of sleeping apps (Settings → Battery → Background usage limits). If notification access is still stopped with Unrestricted on, check that Critter isn't on those lists.
- **The screen's rate.** Android reports the rate the screen is set to; a phone that changes it many times a second may not report every change. Looking once a second is enough to tell power saving from smooth running.
- **"Running X% of the time"** counts from the moment the critter's screen goes until the next screen signal. If notification access starts again in between, that stretch still counts as not running until the screen next goes on or off.

### What to send Claude

- The copied readout after a day or two, with whether Unrestricted was on.

### How it works

- `Readout.kt`: `FrameTally.frame(intervalNs, hz)` keeps `paceFrames` (what the screen could have shown) and `lowHzNs` (time under 75 Hz), with `pace()`. `Readout` keeps `heardMs` and `deafMs` (time away from the critter's screen with the screen signals heard or not), `appStarts` and `listenerStarts`, saved as `access=`. Body lines saved before 0.27.3 still read.
- `ReadoutKeeper.kt`: counts a start each time it loads in a new app process, and `listenerStarted()`. `frame()` takes the screen's rate.
- `RoamView.kt`: `RunRoam` looks at `LocalView.current.display.refreshRate` once a second.
- `RoutineKeeper.kt`: `startListening` tells the readout.
- `ReadoutPanel.kt`: `accessNow()` (Settings switch, running now, Unrestricted via `PowerManager.isIgnoringBatteryOptimizations`), the Right now block and `openAppSettings()`.
- `BrainTools.kt`: `shortProblem()`.
- devcheck: a `LocalView` stand-in in `stubs/ui_platform.kt`, and tests for pace, the 60 Hz time, old saved bodies, heard and not heard, the starts, their wording and `shortProblem`.

## From 0.27.2: Kitsune smooth again, a glow check, screen on and off

### What changed

- **Kitsune's tails.** On the A15, Kitsune ran at 51 frames a second while every other body ran at 85 to 89. Drawing it took the processor only 1.4 ms, so the graphics chip was the problem. Each tail was a dozen short strokes, each with its own glow (a blurred shadow the graphics chip redraws every frame), and each ember had one too: up to 144 glows a frame. Now each tail is one tapered shape that fades toward the tip, with one glow, and the embers are a soft dot under a bright speck with no glow. That's at most 14 glows a frame.
  - It looks a little different: smooth ribbons instead of a chain of overlapping beads. My drawings can't show the glow itself, so look at it on the phone.
- **The glow check.** The logic tests run every body for 40 seconds, eight critters each. They count the most glows drawn in one frame, and fail if a body goes over 40. Abyss, at 37, ran at 89 frames a second on the A15. The counts print in the test output ("GLOWS a frame, most first"). Now: Abyss 37, Jellyfish 15, Kitsune 14, Shadow and Stone golem 2, the rest 0.
- **Screen on and off in the readout.** "Everything else" is now split into **Other apps, screen on** and **Screen off**. The split uses the screen signals the app already gets while notification access is on. A new line compares the critter's screen with other apps that have the screen on ("uses 2.1% an hour more than..."), which is the fair comparison.
  - Without notification access, it stays "not known", as before. Numbers from 0.27.1 are kept and show as "Elsewhere, screen on or off not known".

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install. Controls → For testing should say "Prototype 0.27.2".
2. Choose Kitsune (Controls → Looks), and watch it for a few minutes. It should move as smoothly as the others. Check that the tails still glow and look right.
3. Make sure notification access is on (Controls → Notifications). If you like, tap **Start over** on the readout so the new split counts from a clean start.
4. Use the phone normally for a day or two, with the critter as the home screen if its owner will. Then **Copy the numbers** and send them.

### What I'm unsure of

- **How Kitsune's tails look with the glow.** The shape is the same width as before, but drawn as one ribbon. If they look flat or hard-edged, I can soften them some other way that doesn't use more glows.
- **Whether 40 glows is the right limit.** It comes from Abyss running fine at 37 for under a minute. A big glow costs more than a small one, so the limit is a guide rather than a rule.
- **The lock screen counts as "other apps, screen on".** That's right for battery, but not quite what the label says.

### What to send Claude

- How Kitsune looks and moves now (a screenshot or a few words).
- The copied readout after a day or two.

### How it works

- `FormsAnimals1.kt`, `KitsuneArt.body`: each tail is one closed path along its curled spine (`normals(pts)` times the old stroke width's half), filled with a linear gradient from base to tip. Embers use `g.noGlow()`, a radial-gradient dot and a 1.6 px speck.
- `Pen.kt`: `NoPen.glows` counts draws with a visible glow.
- devcheck `TestFetch.kt`: the glow check (`GLOW_BUDGET` = 40) and tests for the screen-on and screen-off split.
- `Readout.kt`: `Stretch.ScreenOn` and `Stretch.ScreenOff`, `Readout.screenOn` and `screenOff` (saved as `screenon=` and `screenoff=`), and the comparison line.
- `ReadoutKeeper.kt`: `screenChanged(on)`. When the critter's screen goes, `elsewhere()` checks whether the screen is still on (`PowerManager.isInteractive`), but only when the screen signals are being heard. `cameBack` keeps what the signals said.
- `RoutineKeeper.kt`: the screen-on and screen-off signals also go to `ReadoutKeeper.screenChanged`.

## From 0.27.1: Controls for the owner, and a readout for testing

### What changed

- **Controls has two levels now.** The first screen keeps the three quiet switches on top (Let me be, Privacy mode, Deep sleep), then a list of settings. Each opens its own screen, with **‹ Controls** to go back (Back works too). Most rows show the current choice underneath: "Owl, with its own face" under Looks, "On" or "Off" under Notifications and Brain.
  - The list: Looks, Personality, Talking and listening, Notifications, Apps screen, Memory, Daily rituals, Weather and news, Brain (AI), Name and home screen.
  - "Use my wallpaper" moved into Looks. The name and "Change home screen app" have their own screen.
- **For testing**, at the bottom of the list, shows the version ("Prototype 0.27.1"). It has:
  - **Battery and smoothness**, the new readout (below).
  - **Call it over** (from Looks) and **Preview the morning greeting** (from Daily rituals).
  - **The brain file:** choosing or replacing it, the v3/v2/v1 list, the test box, the practice requests and the speed test.
- **Brain (AI)** in the everyday list now only says what the brain is and has its on/off switch. If no brain file is in, it says so and points to For testing.
- **The readout.** It counts only while the critter's screen is up: a battery reading when the screen comes up, once a minute, and one when it goes. It runs nothing in the background.
  - **Battery:** percent an hour on the critter's screen, and for everything else (other apps, screen off), then the two together and how long a full charge would last at that rate. Time spent charging, or in deep sleep, isn't counted.
  - **Where it was:** of the time it was free to roam, how much it was about, asleep or away.
  - **Smoothness, by body:** frames a second while it's about, how many were slow (over 1/40 s) or stutters (over 1/20 s), and how long the body and its background take to draw each frame.
  - **Copy the numbers** puts it all on the clipboard, with the phone's model and Android version, ready to paste into a message. **Start over** clears it, after asking.

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install, open **Controls**. The first screen should have Let me be, Privacy mode and Deep sleep, then the list. The last row, **For testing**, should say "Prototype 0.27.1".
2. Open each row in turn and go back, once with **‹ Controls** and once with the phone's Back. Each screen should open at its top. Back on the list should close Controls.
3. **Looks:** change the body, then go back: the row should name the new body.
4. **For testing:** the readout should say "Counting since" and a time, and "not enough yet" for the battery. Tap **Call it over**: Controls closes and the critter comes.
5. Unplug the phone and use it normally for a day or two, keeping the critter as the home screen. Try several bodies for at least ten minutes each, the busy ones too (Shadow, Swarm, fireflies, phoenix).
6. **For testing → Copy the numbers**, and paste them into a message to Claude.

### What I'm unsure of

- **I couldn't see the new Controls screens.** They compile, but my workspace can't draw Compose screens. Tell me if anything looks cramped or out of place, with a screenshot.
- **Which side things belong on.** I put Call it over, the morning preview and everything about the brain file on For testing. If the A15's user would enjoy Call it over, it can come back to Looks.
- **The battery numbers are rough for the first few hours.** If the A15 only reports whole percents, the rate needs a few hours to settle. Many phones also report a finer charge counter, and the readout uses it when it agrees with the percent.
- **A charge in the middle of a stretch away** (unplugged again before coming back to the home screen) can make "everything else" look a bit low. The readout can't see what happened while it was away.
- **Frames are counted where the critter moves on.** A slow frame means the critter's own clock fell behind. It doesn't catch every hitch Android itself has. The drawing time is the processor building each frame; the graphics chip's share (glows, fire) isn't in it, but shows up as slow frames.

### What to send Claude

- The copied readout after a day or two (and one after an evening with a busy body, if you can).
- Anything in the new Controls that's confusing, or that the A15's user went looking for and couldn't find.

### How it works

- `ControlsPanel.kt` (new, moved out of MainActivity.kt): `ControlsPage` (the screens), `MainControls` (the first screen and its rows, with `pageSummary`), `ControlsPageContent`, `NotificationsSection`, `NameAndHomeSection`, `TestingSection` and `openHomeSettings`. Back goes from a page to the list, then closes.
- `Readout.kt` (**pure**): `BatteryReading`, `drainBetween` (the charge counter when it agrees with the percent, else the percent; nothing while charging), `DrainTally`, `FrameTally`, `Readout` with `read(reading, was, next)`, `spent`, `withFrames`, `reset`, `encode`/`decodeReadout` and `describeReadout`.
- `ReadoutKeeper.kt`: battery readings from the sticky battery broadcast and `BATTERY_PROPERTY_CHARGE_COUNTER`; frame figures kept in a plain map and folded in once a minute; saved in its own preferences file, `critter_readout`.
- `MainActivity.kt`: a `WhileOnScreen` that reads the battery when the screen comes up, every minute, and when it goes (keyed on deep sleep). `PROTOTYPE_VERSION` is no longer private.
- `RoamView.kt`: `RunRoam` reports each wait as about, asleep or away, and the gap between frames while it's about. `RoamDen` and `RoamLayer` time their drawing (`RoamHolder.denNs`, `bodyName`).
- `ReadoutPanel.kt`: the readout's section, with Copy the numbers (`readoutText`) and Start over.
- `BrainPanel.kt`: `BrainBasics` (the everyday screen) and `BrainSection` (For testing). `LooksSection` lost Call it over; `RitualsSection`'s preview button shows only when given `onPreview`.
- devcheck: run.sh's logic tests compile `Readout.kt`. The tests cover drain with and without the counter, charging and skipped stretches, rates, frame counts, the time split, saving and reading back, and the wording.

## From 0.27: a face for every body, and the whole screen to roam

### What changed

- **The face only comes up with results.** Answers, warnings, calls and the morning rundown. Tapping the screen no longer brings up a face asking if you want something; the ask bar is for that.
  - In the ask panel the room stays empty while you type or it listens, and the face fades in with the answer.
  - In the main look, coming back to the home screen, a welcome back, the goodnight, and carrying the phone about no longer bring up the face. It comes over to see you instead. (The play area keeps its old greetings.)
- **Tap the screen and it comes over.** It walks to just beside your finger, not under it, and looks up at you for a moment. A shy body sometimes keeps its distance, as before. If it's away, a tap calls it back, and it hurries.
- **Every body has its own talking face,** drawn from its sketch: the koi's round mouth, the raven's beak, the wolf's amber eyes, the clockwork beetle's gear mouth, and so on. Each blinks, moves its mouth while it talks and looks up while it thinks. With a body face on, the answer screen takes the body's own colour.
- **New choice, Controls → Looks → Talking face:** "Its body's face" (the default) or "A face design" (the nine general faces, as before). The dog, cat and fox always use a general face.
- **No more box.** It used to stop at the status bar and navigation bar, so it seemed to vanish at a line. Now the whole screen, edge to edge, is its room. It leaves by any edge, bottom included, and comes back in when it pleases.
- **It's around more while you use the phone.** Every touch and every return to the home screen counts as company. With lots of company it stays longer, wanders off less, and comes back early if it's away. Left alone, it rests more, leaves more and stays away longer (up to about 2½ times as long). Company fades over about five minutes. "Comes by" in Looks still sets the overall feel.

### Test steps (on the A15 or the emulator, never the Note 10+)

1. Install, open the home screen, main look. Pick a body (Controls → Looks), e.g. the owl.
2. **Tap an empty part of the screen.** No face should come up. The critter should come and sit beside your finger. Tap a few more spots.
3. **Watch it leave.** Wait. It should walk off an edge sometimes (left, right, top or bottom), not vanish at the status-bar or nav-bar line. Then tap while it's gone: it should hurry back to your finger.
4. **Active vs idle.** Use the phone for a couple of minutes (tapping, going in and out of apps): it should be about most of the time. Then put the phone down with the home screen on for five minutes: it should be gone more often, and for longer.
5. **Ask something** with the ask bar (e.g. "set a timer for 2 minutes"). While you type, the room above stays empty. With the answer, the owl's own face should fade in and talk, on the owl's background.
6. **Looks → Talking face → A face design.** Ask again: the general face you picked should answer instead, on its usual colour.
7. Try two or three other bodies with "Its body's face" on and ask something each time. The kitsune's face should have as many tails as its body.
8. **Faces that should still come up on their own:** a notification from an Important app, a warning, a phone call, the morning rundown (Controls → Routine → Preview the morning greeting).
9. Leave the home screen and come back. No face: it should come to see you instead.

### What I'm unsure of

- **The faces are first drafts,** ported from the canvas sketches. A few may be too busy (dragon, fireflies) or too plain (swarm) at full size.
- **Edge to edge:** I couldn't check on a real phone how it looks under the status bar and gesture bar. It might look odd half-hidden behind the clock and battery icons for a moment.
- **"Comes over" vs "just looks":** a tap brings it over about 60–90% of the time, depending on the body. That might feel too eager or not eager enough.
- **Company's numbers** (how much a tap counts, the five-minute fade) are guesses.
- **Swing and Walk** now just call it over in the main look. If you liked it commenting on being carried, say so.

### What to send Claude

- Which body faces you like, and which need work, by name.
- Whether it now feels free to come and go, or still boxed in anywhere.
- Whether it's about about the right amount when you're using the phone, and when it's left alone.
- If it ever gets stuck off screen and won't come back: which body, and roughly what you did.

### How it works

- **Faces:** each body's sketch (Forms*.kt) gained a `face()` that draws its talking face in a 390-wide frame around (195, 370). `BodyFace` (RoamView.kt) runs it: it fits the frame to the square it's given, and works out the blink, mouth and look from the face state. The body and its face share a seed, so they match.
- **When the face shows:** FetchPanel only shows it once there's a reply, speech, or privacy mode. On the home screen, the hello, welcome back, goodnight and carrying cues call the critter over (`RoamRequests.calls`) in the main look instead of raising the face.
- **Leaving:** the critter's layer and background now fill the whole screen (no system-bar padding). It can leave by the bottom as well as the sides and top, and "out of sight" counts the bottom too.
- **Company** (Roam.kt): a number from 0 to 1. A tap adds 0.35, looking back 0.3, and it fades by 1 every five minutes. More company means less restless, less wish to rest or leave, shorter trips away, and an early return. Less company means the opposite.
- **Tests:** devcheck checks every body's face draws (120 frames each), that a busy owner sees it more than an idle phone (across six critters), that a tap while it's away brings it back to the finger, that a tap usually brings it over, and that it leaves by all four edges.

## From 0.26: it moves on its own

### How it behaves now

- **No timer and no deck.** It has wants (energy, curiosity, playfulness) that rise and fall as it goes. Each time it finishes something, it weighs everything it could do next against what it did lately, with some chance:
  - **What:** wander, investigate the clock, the pinned apps or the ask bar, circle the clock, peek in from an edge, spin, stretch, rest somewhere, leave for a while.
  - **How fast:** unhurried, briskly, in a dart, warily (with pauses), drifting.
  - **Which way:** straight, in an arc, along the wall, meandering.
- **It shows up when you look.** Coming back to the home screen, it comes to say hi (or peeks in). Then it potters about and wanders off for a while.
- **Tap the screen** and it looks up at your finger. Depending on its temperament it may come over, or keep its distance.
- **Every body has its own temperament** (the jellyfish rests a lot, the raven is bold and curious, the hummingbird is fast). The personality you picked (calm, bouncy, dry) nudges it, and each critter has its own seed, so no two behave quite alike.
- **Battery:** it runs only while the home screen shows. While it's away it ticks twice a second; asleep, about fifteen times; only while it's about does it draw every frame.
- **The dog, cat and fox** follow the same engine, using their old poses: walking side-on, seen from above when going up or down the screen, sniffing, looking around, bowing, napping.

### 31 new bodies

- **Controls → Looks → Body:** the dog, cat and fox, then Abstract (Ink, Swarm, Mercury, Kinetic, Shadow, Contour), Animals (koi, moth, raven, jellyfish, scarab, owl, manta ray, octopus, chameleon, hummingbird, wolf, tortoise, snow leopard, seahorse, axolotl, firefly swarm) and Imaginary (dragon, kitsune, abyss, phoenix, stone golem, griffin, will-o'-the-wisp, clockwork beetle, storm cloud).
- **Its own background**, on by default: each body brings its world (water for the koi, snow for the snow leopard, a night sky for the owl). The clock and buttons switch to light or dark text to match. Off: it moves over your usual background.
- **The face is still the simple face** when it talks, whatever the body (as decided before). Each body's own talking face, from the canvas, can come later as a Looks option.
- **The play area** keeps the dog, cat or fox; the new bodies are for the main look.
- **Controls → Looks → Comes by:** Often, Now and then (default), Rarely. How long it tends to stay away.
- **Call it over** (Controls → Looks) replaces "Watch a visit": it closes Controls and the critter comes.

### Try it (15 minutes)

1. Install **Critter-0.26.zip**; **Controls** should show "Prototype 0.26".
2. Controls → Looks → Body: pick **Koi**. Close Controls. The background should turn to dark water and the clock's text light. Within a few seconds the koi should swim in to say hi.
3. Watch for a couple of minutes. It should do different things, at different speeds, by different routes, and now and then leave. Tap the screen near it: it looks at your finger (the koi makes a ripple there).
4. Try a few more: **Ink**, **Owl**, **Kitsune** (count its tails: each critter gets three to nine), **Storm cloud** (tap it: lightning), **Dragon**.
5. Turn **Its own background** off: the body moves over your usual background.
6. **Comes by: Often**, then **Rarely**: it should stay away longer.
7. Pick the **Dog** again: it should roam the same new way.
8. Press Home, open an app, press Home again: it should come to say hi.

### What I'm unsure of

- **How they look on a real screen.** Every body was checked as drawings in my workspace (each moving, looking at a finger and asleep), but not on a phone. Glows (kitsune, jellyfish, abyss) and the additive fire (phoenix, fireflies) never showed in those drawings.
- **Smoothness on the A15.** The Shadow and Swarm bodies draw the most (hundreds of dots a frame). If any stutters, tell me which.
- **How often it comes and goes** feels right in a simulation; living with it is the real test. Tell me if it's too busy or too absent.
- **The dog seen from above** while going up and down the screen may flip between views more than it should.

### What to send Claude

- Which bodies look right and which look off, with screenshots.
- Whether it still feels predictable after ten minutes.
- Any stutter, and on which body.

### How it works (for the next conversation)

- `Roam.kt` (**pure**): the engine. `Roamer` (wants, plans of `RoamStep`s, `update`, `tap`, `lookedBack`, `away`, `combos`), `RoamWorld` (the clock, pinned apps and ask bar in roam units, 390 wide), `Temperament` (`withVoice` mixes in the personality and the critter's seed), `Presence`, and `ClassicBridge` (engine → the dog's `VisitPose`).
- `Pen.kt` (**pure**): a canvas-like drawing layer (`Ctx`, `Pen`, `PenInk`, `Gradient`, `PathOp`), so the forms read almost line for line like their canvas sketches. `NoPen` for tests.
- `FormKit.kt`, `Forms.kt`, `FormsAbstract.kt`, `FormsAnimals1-3.kt` (**pure**): `Form` (id, group, background colour, temperament, canvas letter), `newArt`, and one `FormArt` per body with `den` (its background) and `body`.
- `PenAndroid.kt`: the Pen on an Android canvas (shadow layer for glow, BlendMode.PLUS for fire).
- `RoamView.kt`: `RoamHolder`, `RunRoam` (frame pacing, touches from `Attention`, pokes at the clock and icons through `Pokes`), `RoamDen`, `RoamLayer`, `FormPreview`, `RoamRequests`.
- `MainActivity.kt`: the main look runs `RunRoam` and `RoamLayer` in place of `RunVisits` and `VisitorLayer` (still in VisitView.kt, unused). The backdrop and text colour follow the body's background when it's on.
- `CritterBrain.kt`: `form`, `formDen`, `presence`, `roamSeed`; `denShowing`. Prefs `form`, `form_den`, `presence`, `roam_seed`.
- devcheck: `forms.sh` and `FormSheet.kt` draw every body moving, looking and asleep as SVG (an SVG `Pen`); the logic tests run the engine for ten simulated minutes and every body for two.

## From 0.25: fits your hand

### The ask bar can move

- **Controls → Looks → Ask bar: Top, Middle or Bottom.** Bottom is where it has always been, and stays the default.
- **The face takes the room that's left.** With the bar at the top, it sits just under the clock and the face comes up between it and the pinned apps. In the middle, the face comes up above it. The pinned apps and buttons stay at the bottom.
- **The conversation follows.** With the bar at the top, the box you type in sits at the top of the screen too, and the face fills the space down to the keyboard. In the middle, the box sits in the middle.
- **Show its face when it talks** (Controls → Looks), on by default. Off: just its words, on its colour, on the home screen and in the conversation.
- Later, dragging it anywhere: the position is stored in a way that allows it.

### A Samsung-style Apps screen

- **Swipe up anywhere on the home screen** and the apps follow your finger. Let go a quarter of the way up and they open; less, and they drop back.
- **Pages, swiped sideways,** like Samsung's default, with dots for the pages. A to Z.
- **Search at the bottom,** as on Samsung's One UI 7 and later.
- **Close it** by swiping down, Back, or the Home button. Home now also closes Controls, the guard panel and the pile, like Samsung's home screen.
- **Swipe down anywhere on the home screen** to pull down the notification panel.
- **Controls → Apps screen:** pages or one list scrolled up and down; 4 or 5 columns; search box at the bottom or top; swipe up on or off; the Apps button on or off (it stays while swipe up is off); swipe down for notifications on or off.
- Hold an app to pin or unpin it, as before.
- What it can't do: it can't use Samsung's own Apps screen, which belongs to Samsung's home screen, and that isn't running while the critter is the home screen. No folders, hidden apps or your own order yet.

### Suggestions as you type

- **Up to five suggestions** under the box (above it, when the box is at the bottom, best one nearest the box). They change with every letter, with no brain, so they're instant.
- **Where they come from:**
  - **What you've asked before.** Your habits come first.
  - **Your apps:** "sp" → Open Spotify, with its icon.
  - **Your contacts:** "da" → Call Dad, Text Dad …
  - **Common requests:** "set" → Set a timer for …
  - **Finishing a number:** "timer for 10" → … minutes, hours, seconds; "alarm for 7" → AM, PM.
- **Tap one** that's finished and it's asked at once. Tap one ending in "…" and it fills the box, cursor at the end, for you to finish.
- **With nothing typed,** your most used requests show (after you've asked them twice).
- **What it keeps:** a request is kept only once it worked, in the encrypted memory, never in privacy mode. Only requests the rules understood for sure, and never the words of a text, web searches, or what you tell it to remember. The last 100 are kept.
- **Controls → Memory → Suggest what I've asked before**, on by default. It lists them, each with Forget, and Clear these. Switching it off forgets them. Forget everything clears them too.

### The brain file warning

- **Controls → Brain** warns when the v3 / v2 / v1 button doesn't match the file's name: "This file is named critter-brain-v2 but is set to v3. Is the right file in? If it is, tap v2."
- **After an update,** if the file's name says a different list from the one stored, the critter now puts it right by itself, unless you set the list by hand with the buttons.
- A file picked before 0.24.1 has no name kept; the panel says so. Choosing it again lets the critter check.

### Try it (15 minutes)

1. Install **Critter-0.25.zip**; **Controls** should show "Prototype 0.25".
2. **Swipe up** from the middle of the home screen, slowly. The apps should follow your finger. Let go low and they drop back; let go higher and they open. Swipe sideways through the pages, then swipe down to close. Try Back and Home too.
3. **Swipe down** from the middle of the home screen: the notification panel should come down.
4. **Controls → Apps screen:** try **One list, scroll up and down**, then pull down at the top of the list to close it. Try 4 columns and the search box at the top. Switch them back.
5. **Controls → Looks → Ask bar: Top.** Close Controls. Tap the clock area or the empty space to make the face come up: it should come up below the bar. Open the ask bar: the box should be at the top. Then try **Middle**.
6. **Show its face when it talks: off.** Tap the empty space: just its words. Switch it back on.
7. In the ask bar, type **s**, then **sp**, then **set a t**. Tap **Set a timer for …** and finish it with **2 minutes**. Type **d** (with contacts allowed) to see **Call** and **Text** for people.
8. Ask the same thing twice (like "set a timer for 1 minute", twice), close the ask bar and open it again: with nothing typed, your habit should show. **Controls → Memory** should list them.
9. **Controls → Brain:** tap **v2** with the v3 brain in: the warning should show. Tap **v3** again.

### What I'm unsure of

- **The swipe down for notifications** uses a hidden Android call that launchers use; some phones may ignore it. If nothing comes down on the A15, tell me.
- **Swipe up starting on the pinned apps or the ask bar** should still open the drawer; tell me if a tap fires instead.
- **The face's size with the bar at the top or in the middle,** and whether Middle is where the A15's user means by "higher up".
- **Pulling down to close the scrolling list** depends on how the list hands on the pull once it's at the top. It should feel like Samsung's; if it fights you, say so.
- **The keyboard with the box at the top:** the face shrinks to make room while you type, and comes back when the keyboard goes.

### What to send Claude

- Which ask bar position the A15's user likes, and screenshots of each.
- Whether the swipe up, the pages and the swipe down feel like their old Samsung home screen, and what's missing.
- A few suggestions that were wrong, or that should have shown and didn't.

### How it works (for the next conversation)

- `HomeLayout.kt` (**pure**): `AskSpot` (with `along`, for dragging later), `faceRoom`, `DrawerPaging`, `SearchSpot`, `drawerRows`, `drawerPages`, `Swipe`, `swipeVerdict`, `drawerFollow`.
- `Suggest.kt` (**pure**): `suggest(typed, apps, contacts, past)`, `commonRequests` (every finished one is checked against the rules), `pastFormOf` (what may be kept), `addPastAsk`, `PastAsk`. Memory format 6 adds `asked`; older files still read.
- `AppDrawer.kt`: `DrawerMotion` (how far up; `follow`, `glideTo`, `snapShut`), the drawer (`HorizontalPager` for pages, `LazyVerticalGrid` with a `NestedScrollConnection` for the list), `pullDownShade` (StatusBarManager by reflection, `EXPAND_STATUS_BAR` in the manifest), `DrawerSection`, and the shared `ChoiceRow` and `SwitchRow`.
- `MainActivity.kt`: `HomePress` (Home closes what's open), the swipe detector on the home screen, `AskBar`, `QuietSpace`, the face drawn in `faceRoom` when the bar isn't at the bottom.
- `FetchPanel.kt`: a `TextFieldValue` box (so a suggestion can put the cursor at the end), `SuggestionRow`, the panel placed by `spot`, `keepAsked` once a request worked.
- `CritterBrain.kt`: `askSpot`, `showFace`, `learnAsks`, `drawer` (`DrawerSettings`); prefs `ask_spot`, `show_face`, `learn_asks`, `drawer_*`, `swipe_*`, `apps_button`, `brain_wording_by_hand`.
- `BrainTools.kt`: `taggedWording`, `wordingWarning`, `wordingButton`; `BrainModel.wording` fixes an older pick.
- devcheck: new stand-ins for the pager, nested scroll, `BoxWithConstraints`, vertical drags and `TextFieldValue`; the logic tests compile `HomeLayout.kt` and `Suggest.kt`.

## From 0.24.1: set the brain's action list yourself

On the emulator, a v3 brain was shown the v2 action list, so its answers came out garbled (`ringer_ringer(name="theatre")`, `media_media`). The app guesses the list from the file's name, and that guess went wrong.

- **Controls → Brain (AI)** now shows the name the phone gave the file when you picked it, and three buttons: **v3**, **v2**, **v1**. The ticked one is the list the brain is shown. Tap another to change it; the brain reads the new list the next time it wakes. No need to copy the file in again.
- A v3 brain should say "the action list with music, flashlight, ringer and Do Not Disturb", and the button should say **Try the 15 practice requests**.

### Try it

1. Install **Critter-0.24.1.zip**; **Controls** should show "Prototype 0.24.1".
2. **Controls → Brain (AI)**. Note the file name it shows (blank if it was picked before 0.24.1), then tap **v3**.
3. **Try the 15 practice requests**, then type a few of your own, like "I'm sitting down at the theater" and "make this song go away".

### What to send Claude

- The file name it showed, the practice score, and screenshots of your own tests.

## From 0.24: a cat and a fox

- **Pick a body** in **Controls → Looks → Body**: Dog, Cat or Fox. It's what visits in the main look use, and what lives in the play area. The face for talking is the same whatever the body.
- **The cat:** a grey tabby with green eyes and slit pupils, pointed ears, whiskers, a long tail with a hook at the tip, and a blue collar with a little bell. It doesn't pant.
- **The fox:** red with white cheeks and chest, dark socks and ear tips, amber eyes, and a big brush of a tail with a white tip. No collar. Curled up asleep, it tucks its nose into its tail.
- **Every pose and every visit works for all three,** because they share one skeleton: walking walls and ceilings, running seen from above, swatting the clock, pawing at apps, scratching, rolling over, all the moods (pointed ears flatten when wary), privacy mode's paws over the eyes.
- **Your critter stays the dog** until you pick another.
- **All stand-ins,** like the dog, until the art direction is decided. A body that isn't four-legged (an owl, a dragon) would need its own skeleton.

### Try it (5 minutes)

1. Install **Critter-0.24.zip**; **Controls** should show "Prototype 0.24".
2. **Controls → Looks → Body**: tap **Cat**. The cat preview should move and get a tick.
3. Scroll to **Watch a visit** and try **Swat the clock**, **Zoomies, from above** and **Curl up, from above**.
4. Switch to **Fox** and try a couple more, then **Play area** in Looks to see it in the play area. Tap it, swing the phone, plug it in.
5. Switch back to whichever you like.

### What I'm unsure of

- **Whether they read as a cat and a fox at visit size.** I checked them at full size and on a mock A15 screen; small and far away they rely on ears, tail and colour.
- **The cat's front-view sniff** looks much like sitting, the same as the dog's.

### How it works (for the next conversation)

- `DogDrawing.kt`: `Species` (Dog, Cat, Fox) holds each body's coat, ears (`EarKind`), tail (`TailKind`), eyes, collar and width. `DogPose` (now a data class) has `species`; the front, side, above and curled drawings branch on it. `pointedEar`, `tailCurve` and `whiskers` are shared.
- `CritterBrain.body` (saved as `body`); `Dog(species = ...)`, `PlayArea(species = ...)`, `RunVisits(species = ...)` and `VisitorMotion.dogPose(..., species)` carry it.
- `LooksPanel.kt`: the Body row. Only the chosen one animates.
- `devcheck/dogs.sh` draws `poses-dog.svg`, `poses-cat.svg`, `poses-fox.svg` and `moods.svg`, and takes a fourth argument (`cat`, `fox`) for the visit storyboards. The logic tests now include the drawing files.

### What to send Claude

- Which body you and the A15's user prefer, and anything that looks wrong.
- Brain v3's results as described below, when the training is done.

Brain v3: the critter's small brain learns the new hands, so indirect requests reach them. "It's too dark in here" turns on the flashlight; "I'm walking into a meeting" silences the ringer; "this song is awful" skips it. This version needs a training run on your PC (about 2 to 3 hours, mostly waiting) and the new brain file copied onto the phone.

## From 0.23: brain v3

- **Five new actions for the brain:** play music (by name, and in an app), control what's playing, the flashlight, the ringer, and Do Not Disturb. The rules already understood the direct ways of asking (0.21); the brain covers the rest.
- **The misses from the v3 list are trained on purpose:** "how do I get downtown" (Maps), "when is my next meeting" (Calendar), "turn the ringer off", "get me online" (Wi-Fi), "I don't want apps knowing where I am" (Location), "my flight is about to take off" (Airplane mode), "I can't take more photos, it's full" (Storage), and from the talking brain test, "it's too dark in here, I can't see" and "don't let anything bother me for a while".
- **The settings page names are gone from what the brain reads.** It used to copy words from that list ("take off" became "about phone"). It learns the page names from training instead.
- **"Get me ...", "find ...", "show me ..." are no longer sure to be an app.** "Get me online" used to open an app called Online. Now, unless the rest is exactly an app's name, the brain gets a turn. Without a brain, it still guesses an app as before.
- **The brain proposes, the app decides.** Everything the brain picks goes through the same rules as everything else: a text with a code in it is still left to you, and calls and texts are still said back first.
- **15 practice requests for a v3 brain:** the same 10 as always, plus one for each new action. A v2 brain still gets the 10.
- **The old brain keeps working.** The app tells the brains apart by file name: **critter-brain-v3.litertlm** gets the new list, your **critter-brain-v2.litertlm** keeps the old one. If v3 turns out worse, switch back with **Replace brain file**.
- **Waking takes a little longer:** the v3 list is about 710 tokens to read, up from 508, so expect about 3.5 s instead of 2.4 s on the A15. Each request after that should be about as fast as before.

### Part 1: install 0.23 (2 minutes)

1. Extract **Critter-0.23.zip** as usual and press **Run ▶** (emulator), or install it on the A15 as usual. **Controls** should show "Prototype 0.23".
2. **Controls → Brain (AI)** should still say your brain file "was trained on the short action list (0.8)", and **Try the 10 practice requests** should score as before.

### Part 2: train brain v3 on your PC (about 2 to 3 hours, mostly waiting)

1. Open **Ubuntu** (Start menu, type "Ubuntu").
2. Paste this and press Enter. It copies the new training kit over the old one (keeping the tools it already downloaded), makes the examples, trains and converts:

   ```
   cp /mnt/c/Users/phonebook/Downloads/Critter/Critter/brain-training/{*.py,*.sh,tools.json,README.md} ~/critter-brain-training/ && cd ~/critter-brain-training && bash run.sh && cp output/report.txt /mnt/c/Users/phonebook/Downloads/critter-report-v3.txt
   ```

3. When it asks, paste your **Hugging Face token** (nothing shows while you paste; that's normal) and press Enter.
4. It prints "train: 4365 examples" (more if you've added your own wordings), scores Google's base brain, trains, scores again and converts. The PC can be left alone. If Windows restarts it, paste the same line again: it starts over safely.
5. When it's done, your Downloads folder has **critter-brain-v3.litertlm** and **critter-report-v3.txt**. Don't rename the brain file: the "-v3" is how the app knows which list it learned.

If you added wordings of your own to **critter-my-examples.txt** in Downloads, they're trained too. The starter text at the top of a new copy now shows the new actions; an old copy still works as it is.

### Part 3: try it on the emulator (10 minutes)

1. Drag **critter-brain-v3.litertlm** onto the virtual phone, then **Controls → Brain (AI) → Replace brain file → ☰ → Downloads**, and pick it.
2. It should say the brain file "was trained on the action list with music, flashlight, ringer and Do Not Disturb (0.23)".
3. **Try the 15 practice requests.** Note the score and the average time.
4. In the ask bar, try some of these (none are in its training, word for word):
   - "I can't see where I'm walking" (flashlight on)
   - "I'm sitting down at the theater" (ringer silent)
   - "make this song go away" (skip)
   - "I need some quiet time with no notifications" (Do Not Disturb)
   - "I'd love to hear some Fleetwood Mac" (play)
   - "I need internet on this thing" (Wi-Fi settings)
   - "I'm about to board my plane" (Airplane mode)
5. Then the old kinds, to check nothing got worse: "let Sarah know I'm running late", "the screen is way too bright", "is anything spying on me".

### Part 4: the Galaxy A15

1. Copy **critter-brain-v3.litertlm** to the phone's **Download** folder over USB, then **Controls → Brain (AI) → Replace brain file**, as before. Delete the copy in the phone's Download folder afterwards.
2. **Try the 15 practice requests**, then **Speed test** (Controls → Brain). Note the wake time.
3. Have its user try a few indirect ones in their own words.

### What I'm unsure of

- **I can't train or run the brain here.** The training kit's logic is checked (the examples, the scoring, the action list matches the app character for character), but how well v3 learns is only known after your run.
- **A longer list can make a small brain less accurate.** v2 scored 10 of 10 practice and 82% held back. If v3 drops more than a few points on the old kinds, keep v2 and tell me; I'd trim the new actions or train longer.
- **Training time** is an estimate: about 25% more examples, each about 40% longer to read.
- **Some sayings are judgment calls:** "I'm in a meeting" means silence the ringer, while "don't let anything bother me" means Do Not Disturb; "it's too dark in here" means the flashlight, while "it's too dark to read the screen" means brightness. Tell me where it guesses differently from what you'd want.

### How it works (for the next conversation)

- `BrainTools.kt`: `BrainWording.V3`, `wordingForFileName` (`-v3` before `-v2`), `brainToolsV3` (the v2 list with `open_settings` stripped of page names, plus `play_music`, `media_control`, `flashlight`, `ringer`, `do_not_disturb`), `argBool`, the new branches in `requestFromToolCall`, `brainExamplesV3Extra` and `practiceFor(wording)`. The speed test still uses the fixed 10 so its timings compare.
- `FetchParser.kt`: `openSoft` (get me, find, show me, bring up...) makes an unsure guess; `openA` keeps the sure verbs (open, launch, start, run, go to, take me to, switch to).
- `brain-training/`: `tools.json` is the app's v3 list (from `critter_tools_v3.json`); `make_data.py` adds `PLAY_*`, `MEDIA_SAYINGS`, `FLASHLIGHT_SAYINGS`, `RINGER_SAYINGS`, `DND_SAYINGS` and the new `FIXES`, moves silencing out of the sound settings page, and keeps fixes out of the held-back set; `brain_check.py` scores the new actions; `convert.py` writes `critter-brain-v3.litertlm`.

### What to send Claude

- **critter-report-v3.txt** from your Downloads folder.
- The emulator's practice score and average time, and what it did with the Part 3 requests.
- The A15's practice score, wake time and speed test, when you have it.

## From 0.22: texts and calls that go through

Hands, part 2: it sends texts and makes calls itself. It says them back first and gives you 5 seconds to cancel.


- **"Text Dad I'm on my way"** now sends. The critter shows (and, by voice, reads) **Texting Dad: "I'm on my way"**, counts down 5 seconds with a **Cancel** button and a **Send now** button, then sends it and says "Sent." The messaging app doesn't come up. The text appears in your normal conversation with Dad.
- **"Call Dad"** shows "Calling Dad." with the same 5 seconds, then places the call. The dialer no longer waits for you to press call.
- **By voice, the countdown starts after it has finished reading the text back,** so you hear all of it before the clock runs.
- **Closing the ask bar cancels.** Nothing is ever sent from a closed panel. Asking for something else also cancels.
- **Two permissions, asked the first time each is needed:** sending texts and making calls. It explains why and shows an **Allow** button; after you allow it, it carries on with what you asked.
- **Still handed to you:**
  - "Text Dad" with no words opens the messaging app to write them.
  - A text that looks like it carries a code or password is never sent by the critter. It shows the caution and an **Open the message** button.
- **Several matches** ("which one should I text?") lead to the same read-back once you pick.
- **The list of what it did** records "Sent a text to Dad" and "Called Dad", without the words of the text.
- Also includes 0.21.2 (the ringer phrase, and the honest answer for playing a named song).

### Try it (10 minutes, on the A15: the emulator can't really send or call)

1. Install **Critter-0.22.zip**; **Controls** should show "Prototype 0.22".
2. Type **text (someone who won't mind) testing one two three**. First time: tap **Allow sending texts**, then allow it in the phone's box. It should show the read-back and count down from 5.
3. Tap **Cancel**: "Okay, not sent." Check that nothing arrived.
4. Ask again and let it count down: "Sent." Check the messaging app: the text should be in the conversation, and should arrive.
5. Ask again and tap **Send now** straight away.
6. Ask again and **close the ask bar** during the countdown. Nothing should send.
7. Do one **by voice**: it should read the whole text back before the countdown starts.
8. Type **call (someone)**. First time: **Allow calls**. Let it count down: the call should start. Hang up.
9. Type **text (someone) the wifi password is fluffy42**: caution and **Open the message**, no countdown.
10. Ask **what did you do today?**

### What I'm unsure of

- **None of this has run on a phone.** Sending and calling can't be tried in my workspace or meaningfully on the emulator.
- **"Sent." means the phone accepted it,** not that it was delivered. With no signal it may sit unsent; the messaging app will show that.
- **Whether 5 seconds is right.** Too long when you're sure, maybe too short when you're not. Tell me how it feels; it could become a setting.
- **Voice-to-text mistakes get sent too.** The read-back is the safeguard. Tell me if a misheard text ever went out.
- **Phones with two SIMs** send from the default one.
- **Google Play** allows these permissions for the phone's default assistant app, subject to review. Fine for now, since we install it directly.

### How it works (for the next conversation)

- `FetchActions.kt`: `SayFirst(goNow, cancelled, doIt)` on a `FetchReply`; `textReply` and `callReply` apply the rules (no words, secret, permission, then say first); `FetchOption.then` lets a picked person lead to another reply. `sendSms` uses `SmsManager`; `placeCall` uses `ACTION_CALL`.
- `FetchPanel.kt`: `show(result)` acts on any reply; `pending` holds the say-first action; a `LaunchedEffect` waits for `Voice.speaking` to end, counts `secondsLeft` down, then `goAhead()`. `report(did)` writes the deed and says how it went (or closes, when a call screen has come up).
- `Hands.kt`: `SAY_FIRST_SECONDS`, `readBackText`, `readBackCall`. Calls and texts now count as finished alone.

### What to send Claude

- For steps 2 to 9, what happened.
- How the 5 seconds feels, typed and by voice.
- Anything its user says about it.

## From 0.21.2: more from the Galaxy A15

- **"Turn the ringer on on the phone" is understood now.** A trailing "on the phone" or "on my phone" is ignored for the ringer, the flashlight and Do Not Disturb.
- **Playing a named song is honest about its limit.** On the A15, Spotify ignored a direct request to play (0.21.1's fix did nothing with Spotify open, and only searched with it closed). So "play Sweden on Spotify" now always brings Spotify up with the search and says "I've asked for Sweden in Spotify. If it only shows the search, tap the one you want." Play, pause, skip and previous are unaffected and still work without a tap.

### Try it

1. Install **Critter-0.21.2.zip**; **Controls** should show "Prototype 0.21.2".
2. Say or type **turn the ringer on on the phone**.
3. Ask **play jazz on Spotify** with Spotify open, then with it closed. Both should bring Spotify up showing jazz.

## From 0.21.1: fixes from the Galaxy A15

- **"Play Sweden on Spotify" should now start playing**, not just show the search. If the music app is already running, the critter asks it directly, the way a car or a headset does, and the app doesn't come up at all. If it isn't running, the critter opens it with the request and asks again 3 seconds later. This needs notification access to be on (it already is if the pile works).
- **The "Controls" button** no longer wraps its last letter onto a second line on the A15.

### Try it

1. Install **Critter-0.21.1.zip**; **Controls** should show "Prototype 0.21.1" and the button should be on one line.
2. With Spotify closed (swipe it away), ask **play Sweden on Spotify**. Spotify should open and the song should start within a few seconds.
3. With Spotify open in the background and paused, ask again with a different song. It should start without Spotify coming up.

### What I'm unsure of

- **Whether Spotify obeys.** I can't run Spotify here. If it still only searches, tell me whether that was with Spotify closed, open, or both.
- **It may pick a different "Sweden"** than the top search result; the music app chooses.

## From 0.21: hands that finish the job

- **Done without a tap.** Ask by voice or typing:
  - **Timers and alarms:** "start a 10 minute timer", "wake me up at 6:45". The clock app sets it in the background and no longer comes up.
  - **What's playing:** "pause", "play", "skip this song", "previous song". It presses the same buttons a headset would, so it works with whatever music or podcast app is playing.
  - **Flashlight:** "turn on the flashlight", "flashlight off".
  - **Ringer:** "silence the phone", "put it on vibrate", "turn the ringer back on".
  - **Do Not Disturb:** "turn on do not disturb", "do not disturb off".
- **It stays to tell you.** After one of these the ask bar stays open with what happened ("Timer set for 10 minutes.", or "Nothing's playing."), since no other screen comes up to show it. By voice, it says it aloud.
- **"Play jazz on Spotify"** asks the music app to find it and start. This one does bring the music app up. "Play some music" resumes what was playing, or opens your music app if nothing was.
- **Rules for what it may do, in the app's own code.** Whatever works out a request only proposes; the app decides.
  - **Just does it:** the harmless things above, opening apps and settings, searching.
  - **Calls and texts:** still handed to you to finish in this version. From 0.22 it will say them back, give you a moment to cancel, then send.
  - **A text that looks like it carries a code or password** ("text Dad the wifi password is fluffy42") is never started on its own. It shows a caution and waits for you to tap **Open the message**.
  - **Never:** "delete all my photos" gets "I don't delete things. That one's yours to do." "Order me a pizza" gets "I don't spend your money. I can search for it instead."
- **"What did you do today?"** It keeps a list of what it did for you (timers set, apps opened, calls and texts it opened) in its encrypted memory, and reads back the latest. The whole list is in **Controls → Memory → What (name) did**, with **Clear this list**. Nothing is added in privacy mode, and **Forget everything** clears it.
- **"What can you do?"** gets a true answer, built from its list of hands.
- **No new permissions to grant.** Do Not Disturb and silent mode use the notification access it already has. If that's off, it opens the page where you can allow it.
- **Speed test wording fixed:** when it picks fewer cores in a near tie, it now says "Picked: ..." and why, where it used to say "Fastest".
- No training run needed: all of this works with the rules and the brain file you already have.

### Try it (15 minutes)

1. Extract **Critter-0.21.zip** as usual and press **Run ▶**. **Controls** should show "Prototype 0.21".
2. In the ask bar, type **start a 2 minute timer**. The clock app should not come up. The ask bar should stay and say "Timer set for 2 minutes." Pull down the notification shade: the clock's timer should be running.
3. Type **wake me up at 6:45**. Same again: "Alarm set for 6:45 AM." Check the clock app's alarms.
4. Type **pause** with nothing playing: "Nothing's playing." Then start something in a music or video app (YouTube in the emulator's browser works), go back to the home screen, and try **pause**, **play** and **skip**.
5. Type **turn on do not disturb**, then **do not disturb off**. Watch the status bar for the Do Not Disturb icon.
6. Type **silence the phone**, then **turn the ringer back on**.
7. Type **turn on the flashlight**. The emulator has none, so it should say "This phone doesn't have a flashlight." On the A15 the light should come on; then **flashlight off**.
8. Type **text Dad the wifi password is fluffy42** (use a contact that exists). It should show the caution and an **Open the message** button, not open the message by itself.
9. Type **delete all my photos**, then **order me a pizza**.
10. Type **what did you do today?**, then look at **Controls → Memory**.
11. Try a few by voice with the **Speak** button, to hear it confirm.

### What I'm unsure of

- **None of the new hands has run on a real phone or the emulator.** They compile against Android itself, but timers without the clock screen, media buttons, Do Not Disturb and the flashlight all depend on the phone. Tell me exactly what each one did.
- **Timers on Samsung.** Samsung's clock should honour "don't show the screen", but I haven't seen it on the A15.
- **Do Not Disturb on Android 15 and later** may show up as a mode named after the app, not the plain Do Not Disturb switch. Either way notifications should go quiet.
- **Its own voice in Do Not Disturb.** It stays quiet in Do Not Disturb by design, so the spoken "Do Not Disturb is on." may not be heard. The words still show.
- **Staying open after a job.** If you'd rather the ask bar closed itself after "Timer set", say so.
- **"Play ..." now means music.** "Play chess" opens an app called Chess if you have one; otherwise it asks your music app for "chess". Tell me if that catches you out.
- **Indirect requests still miss** ("it's too dark in here"). Those wait for the brain's next training round.

### How it works (for the next conversation)

- `Hands.kt` (pure): `Hand` (each thing it can do, its `Level`, and whether it finishes alone), `gate(hand, words)` (Go, SayFirst, LeaveToOwner), `looksLikeSecret`, `NeverKind`, `whatICanDo()`, and the list of what it did: `Deed`, `addDeed`, `answerDeeds`.
- `PhoneHands.kt`: the Android side. Each hand returns a `Did` (what to say, and what to write in the list). `DeedLog.record` writes to memory unless privacy mode is on.
- `FetchParser.kt`: new requests `Media`, `PlayMusic`, `Flashlight`, `Ringer`, `DoNotDisturb`, `WhatDidYouDo`, `WhatCanYouDo`, `Never`, matched before "turn on ..." and "open ...".
- `FetchActions.kt`: `FetchReply.doNow` (does it, then says how it went; the panel stays) and `deed` on replies and options; `cautious()` applies the secret rule to texts; `leftToOwner()` turns an automatic action into a button.
- `Memory.kt`: format 5 adds `deeds`. Files from 0.18 to 0.20 still read.
- The fetch brain is unchanged: it still knows its 9 actions. The new hands are reached by rules only until brain v3.

### What to send Claude

- For each of steps 2 to 10: what happened, especially anything that opened a screen when it shouldn't have, or said it did something that didn't happen.
- The same on the A15 when you have it, plus the flashlight.
- Whether the ask bar staying open after a job feels right.

## From 0.20: personality, first version

- **Three styles**, in **Controls → Personality** and on the welcome screen:
  - **Calm:** gentle and unhurried, short quiet lines. "Hello." "A walk. Lovely." "I'll remember your locker is 112."
  - **Bouncy:** excited about nearly everything. "Hi there!" "Wheee!" "Got it! I'll remember your locker is 112." This is how it talked before, so a critter that's already set up starts as bouncy.
  - **Dry:** deadpan and a little wry. "Yes?" "I see we're doing this again." "Noted: your locker is 112."
- **What the style changes:**
  - **Its lines:** hello, swings and walks, welcome back, goodnight, the morning greeting, arrivals and calls, "remember that..." replies, and a few fetch replies. Bouncy adds "!" to "Opening Camera." and sometimes "On it!"; dry now and then adds "As requested."; calm leaves them plain.
  - **Its face:** bouncy moves about a quarter faster and smiles wider; calm moves slower; dry smiles less and keeps a straight face where the others beam.
  - **Its voice:** calm is a little slower and lower, bouncy a little faster and higher, dry lower. **Hear it** in Controls → Personality says a line in the chosen style.
  - **Its visits:** each style has six favourites that come round twice as often. Calm strolls, potters far away, scratches and walks the walls and ceiling. Bouncy runs, gets the zoomies, play-bows, pounces, rolls and paws at apps. Dry peeks in, pops up behind the apps, swats and bats the clock, comes up close and puts its nose to the glass. Every style still does every visit.
- **What it never changes:** warnings say the same thing in every style (a message that smells off, a faked caller), and so do privacy mode, Let me be and the "how to" lines. No style ever says it missed you, and dry is wry about itself and the situation, never about you.
- **Kept on its own:** the style is saved in its own small file, apart from the settings and from the fetch brain (which never sees it). Slow drift with use, and a reset, come later and will live there too.
- No new dog drawing in this version.

### Try it (10 minutes)

1. Extract **Critter-0.20.zip** as usual and press **Run ▶**. **Controls** should show "Prototype 0.20". Nothing should look different yet: it starts as bouncy.
2. Open **Controls → Personality**. Tap **Dry**, then **Hear it**: it should say "I'm (its name). This is my voice. No refunds." in a slightly lower voice. Try **Calm** and **Bouncy** the same way.
3. With **Dry** chosen, close Controls and **tap the empty space**: it should say "Yes?", "You rang?" or "Present. Tap Ask if you want something." and not break into a big smile after.
4. In the ask bar, type **remember my locker is 112**, then **what's my locker number?**, then **open settings** a few times. Dry should say "Noted: your locker is 112.", "Your locker is 112. You're welcome." and "Opening Settings." (now and then with "As requested.").
5. Switch to **Calm** and do the same: "I'll remember...", "You told me your locker is 112.", and a slower face.
6. Switch to **Bouncy**: "Got it! I'll remember...", "Opening Settings!", a quicker face.
7. **Controls → Daily rituals → Preview the morning greeting** in each style.
8. Leave it on the home screen for a few minutes in **Dry** and see whether the visits lean toward peeking and clock-swatting.

### What I'm unsure of

- **The face difference is small.** I drew every face at each style's smile and they all look right, but the change is subtle. The speed is easier to notice than the smile. Say if it should be stronger.
- **The voice change depends on the phone's speech engine.** Some engines ignore pitch. On the emulator it should be audible.
- **Dry's lines are my guess at funny.** Tell me which land and which grate, and any you'd reword in any style. They're all in one file, `Personality.kt`.
- **Which style a new critter starts as.** The welcome screen has bouncy picked to begin with. Say if calm or dry should be the starting one.

### How it works (for the next conversation)

- `Personality.kt` (pure): the `Personality` enum, and every styled line in one place: `linesFor(style, cue)` for the moments with a few lines to pick from, `morningLine`, `moodCaption`, `arrivalWords`, `importantSpoken`, `callWords`, the memory lines, and `inVoice(style, say)`, which restyles a fetch reply. Also `faceTempo`, `faceCheer`, `face()` (dry's straight face), `speechRate`, `speechPitch` and `visitFavourites`.
- `PersonalityStore.kt`: its own preferences file, `critter_personality`. `CritterBrain.personality` is the copy the screen watches.
- `PersonalityPanel.kt`: the picker (welcome screen and Controls) and the Personality section.
- `FetchActions.kt`: `resolveFetch` words the finished reply with `inVoice`; the memory replies get the style directly. `FacePose` has `tempo` and `cheer`; `VisitDeck.next` takes the favourites; `Voice` sets rate and pitch before each line.
- `devcheck/faces.sh` now also draws `cheer-<style>.svg`: every face style at each personality's smile.

### What to send Claude

- Which style you'd keep, and any lines to change.
- Whether the face and voice differences are noticeable.
- Whether visits feel different between styles.

## From 0.19: twenty kinds of visit, no floor

- **Twenty kinds, dealt like a shuffled deck.** Every kind comes once before any comes again, and never the same one twice in a row. At one visit every minute or two, that's about half an hour before a repeat.
- **No floor in the main look.** "Down" is wherever it likes. Strolls, naps, play bows, pounces, scratches and rolls happen on a floor at a different height each time, or upside down on the ceiling, or on the left or right wall.
- **Seen from above:** a **run** from one corner to the opposite one (sometimes stopping halfway for a sniff and heading off another way), **zoomies** round a loop or two, and, when it's sleepy, it trots in, turns round twice and **curls up** asleep.
- **From the edges:** its head **peeks in** from the top or a side, glances about and goes; **just its tail** pokes in from a side and wags; **down the wall** and **on the ceiling** walks.
- **Tricks:** a **play bow** then chasing its tail and a shake; a **pounce** (crouch, wiggle, leap, sniff where it landed); a good **scratch** behind the ear; **rolling over** along whatever it's standing on.
- **Playing with the screen:** it **reaches in from the left and swats the clock**; it **hangs upside down from the top and bats the clock**; it walks along your pinned apps and **paws at one**; it **pops up from behind the apps** a few times, like whack-a-mole; and a big head rises behind the apps to put its **nose to the glass**. The clock and icons wobble when they're hit.
- **The old four are still there** (stroll, far away, up close, nap), with the stroll and nap now also on walls and the ceiling.
- **In front only while it plays.** Normally it's behind the clock and apps, as before. While it's swatting the clock or pawing at an app it's drawn in front of them, but touches still go straight through: tapping an app it's standing on opens the app.
- **Watch any of them now:** **Controls → Looks → Watch a visit** lists all twenty. Tap one and Controls closes; it comes in a couple of seconds.
- Same rules as before for when it stays away (face up, privacy mode, Let me be, bedtime, battery at 15% or less) and how often (every 1 to 2.5 minutes). The play area look is unchanged.

### Try it (15 minutes)

1. Extract **Critter-0.19.zip** as usual and press **Run ▶**. **Controls** should show "Prototype 0.19". **Looks** should be on the main look, and pin at least two apps (hold one in **Apps**) so it has something to paw at.
2. Open **Controls → Looks**, scroll to **Watch a visit**, and tap **Run, from above**. Controls closes and within about 2 seconds the dog should run diagonally across, seen from overhead.
3. Go through the rest of the list the same way. The ones I'd most like you to look at: **Swat the clock**, **Bat the clock, from above**, **Paw at an app**, **Pop up behind the apps**, **Zoomies, from above**, **Down the wall**.
4. Some kinds pick where to happen each time (floor, ceiling or a wall), so try **Play bow and spin**, **Pounce** and **Roll over** two or three times each.
5. **During Paw at an app**, tap the app it's pawing at: the app should open.
6. **Then just leave it** on the home screen for 5 to 10 minutes and see whether it still feels repetitive.

### What I'm unsure of

- **The bird's-eye dog is new art** drawn in code, like the rest of the dog. Say if it doesn't read as a dog from above.
- **The clock and app positions** come from the screen itself, but I've only checked them on a mock-up of the A15's screen. If the paw misses the clock or the icon on yours, tell me which.
- **Upside down and sideways** it's still the same flat drawing, turned. Some poses may look odd that way (its z's float "down" when it naps on the ceiling).
- **Pawing at an app** means a small dog stands in front of the next icon for a few seconds. Say if that's annoying.
- **Some visits are long** (a nap or curl-up up to about 20 seconds).

### How it works (for the next conversation)

- `Visits.kt` (pure): `VisitKind` (the twenty), `VisitDeck` (the shuffled deck), `planVisit(random, kind, scene)` builds each one as steps. A step has a position, a size, an **angle** (0 upright, 90 on the left wall, -90 the right wall, 180 the ceiling; seen from above, the heading), a **view** (front, side, above), what it's doing, and optionally what it's **poking** (the clock or an icon). `Surface` is the floor, ceiling or a wall to walk along. `visitAt` gives the pose at a moment, `placeBody` how to place the drawing. Paw timing (`pawSwing`, `pokeWobble`) is shared with the drawing and the wobbles.
- `VisitBody.kt` (pure apart from drawing types): `VisitorMotion` keeps the frame-to-frame clocks and turns a visit pose into a `DogPose`.
- `DogDrawing.kt` (drawing only): all the dog drawing, moved out of `DogView.kt` and driven by one `DogPose`. New: the view from above (walking, running, sniffing, curled up), a batting paw, a swatting paw, running, crouching, leaping, scratching, shaking, rolling. The play area's dog uses the same drawing, unchanged.
- `VisitView.kt`: `RunVisits` plans and runs them; `VisitorLayer` draws one layer (behind the home screen, or in front while it plays with the clock or an app), clipped to the space, or to above the apps when it pops up from behind them. `VisitMarks` is where the clock, icons and apps are (they record themselves when laid out); `Pokes` is how hard the clock or an icon is being hit right now; `VisitRequests` carries Watch a visit.
- `Mood` moved from `CritterBrain.kt` to `DogLook.kt`, so the drawing has no Android code.
- `devcheck/dogs.sh` draws every pose and a storyboard of every visit on a mock A15 screen.

### What to send Claude

- Your favourites and the ones that look wrong or boring, by the names in **Watch a visit**.
- Whether 5 to 10 minutes of normal visits still feels repetitive.
- Any that seem too big, too small or in the way.

## From 0.18: "remember that..."

- **Tell it things to remember**, in the ask bar, by voice or typing: "remember my locker is 112", "remember that Mom's birthday is March 3", "don't forget the wifi password is fluffy42", "my bike lock is 4471, remember that". It says "Got it. I'll remember your locker is 112." and looks pleased.
- **Ask them back**: "what's my locker number?", "when is Mom's birthday?", "where did I park?", "what's the wifi password?". It answers "You told me your locker is 112." Spoken questions get spoken answers.
- **Newer replaces older.** Tell it "remember my locker is 113" and the old locker number goes.
- **Forget one**: "forget my locker", or tap **Forget** next to it in **Controls → Memory**, which lists everything you've told it, newest first. "What do you remember?" gets a summary.
- **Forget everything** still deletes all of it, along with the key that locks it. It won't do that by voice; it points you to Controls.
- **Privacy mode**: it won't take in anything new, but still answers from what it already knows.
- If you ask about your own things and it doesn't know ("what's my passport number?"), it says it doesn't remember, rather than guessing or searching. Questions about phone settings ("what's my battery") still work as before.
- Like the rest of its memory, it stays on the phone, encrypted, out of cloud backups. The fetch brain never sees it; the matching is simple word matching for now.

### Try it (10 minutes)

1. Extract **Critter-0.18.zip** as usual and press **Run ▶**. **Controls** should show "Prototype 0.18".
2. In the ask bar, type **remember my locker is 112**. It should say "Got it. I'll remember your locker is 112."
3. Type **what's my locker number?** It should say "You told me your locker is 112."
4. Type **remember my locker is 113**, then ask again: it should now say 113.
5. Add one or two more ("remember that Mom's birthday is March 3"), then ask **what do you remember?**
6. Use the **Speak** button to ask one of them by voice: it should answer aloud.
7. **Controls → Memory** should list them. Tap **Forget** on one; ask about it again and it should say it doesn't remember.
8. **Restart the app** (or the phone): the memories should still be there.
9. Ask **what's the weather** and **how do I get downtown**: they should work as before, not be treated as memories.

### What I'm unsure of

- **The matching is simple.** It looks for shared words, so "what's my locker number" finds "my locker is 112", but a question worded very differently from what you told it may miss. Tell me any that miss.

### What to send Claude

- Which steps worked, and any question it got wrong (what you told it, what you asked, what it said).

## From 0.17.1: swings and walks

- **Three kinds of movement.** A **bump** (being picked up, set down, nudged) is ignored in the main look; the play area's dog still notices, as before. A **swing** (a big, fast movement) brings the face up: "Wheee!", "Yippee!", "Whoa! Again!", at most once every 6 seconds. A **walk** (at least 10 steady steps in 8 seconds) brings "Are we going for a walk?", once per walk; after a minute without steps, the next walk is noticed again.
- It still only feels movement while its home screen is showing, and not in privacy mode or Let me be.

### Try it (on the A15; the virtual phone can't really be swung or walked)

1. Install the zip as usual.
2. **Pick the phone up and set it down.** Nothing should happen.
3. **Swing it** in a big arc. The face should come up with "Wheee!" or similar.
4. **Walk** around the room holding it with the home screen showing. After 6 to 8 seconds of steady walking, it should ask about a walk, once.

### What to send Claude

- Whether a swing is too hard or too easy to set off, and whether walking was noticed (and after how long).

## From 0.17: visits

- **Now and then, the dog wanders through.** The first visit comes 15 to 40 seconds after the home screen appears, then one every 1 to 2.5 minutes. Each lasts about 8 to 20 seconds, and nothing is drawn in between.
- **Near and far.** Four kinds of visit: a **stroll** across at middle distance, stopping to sniff or sit; a small one **far away**, pottering between two spots; one **up close**, big, half in from a side, sitting a moment before backing out; and, when it's sleepy (low battery or late), a **nap**: it walks in, curls up for a few seconds, then wanders off.
- **Always behind, never in the way.** It walks behind the clock, pinned apps, ask bar and buttons, which stay on top and work as normal. Tap its space and its face comes up as before; the dog fades away for it.
- **When it stays away:** while its face is up, in privacy mode and Let me be, at bedtime, and when the battery is at 15% or less and not charging. Visits only happen while the home screen is showing.
- The play area look is unchanged.

### Try it (10 minutes)

1. Extract the zip as usual and press **Run ▶**, with **Looks** on the main look.
2. **Wait on the home screen.** Within about 40 seconds the dog should walk in, do something, and leave. Keep watching for a few minutes to catch different kinds of visit.
3. **While it's visiting,** tap **Apps**: the app list should open straight away. Close it, and tap the empty space: the dog fades and the face comes up to say hello.
4. **Privacy mode** (Controls → Privacy mode → 1 hour): no visits. Turn it off again.

### What I'm unsure of

- **The sizes and heights** are guesses: up close is about the screen's width, far away about a fifth. Say if any look wrong on your screen.
- **Stopping mid-visit** (tapping the space) makes the dog fade rather than walk off.

### What to send Claude

- Which visits you saw, and whether the timing feels right: too often, too rare, or fine.
- Anything that looks odd, especially the up-close one.

## From 0.16.2: calmer

- **Movement doesn't wake it** in the main look. Picking the phone up or carrying it isn't you talking to it, so the face stays away. (The dog in the play area still notices being jostled, as before.)
- **Only what you chose to hear about.** In the main look, the face comes up for apps you marked Important, warnings and calls. Ordinary notifications go quietly to the pile, which still shows "brought you…" at the bottom.
- **The bottom stays.** While the face is up, only the clock, date and battery fade. The pile, pinned apps, ask bar and Apps, Guard and Controls buttons stay, so you can always get on with things.

### Try it (5 minutes)

1. Extract the zip as usual and press **Run ▶**.
2. **Move the phone around** (on the virtual phone: Extended controls → Virtual sensors, and drag the phone). The face should not come up.
3. **Tap the empty middle.** The face comes up to say hello. While it's up, tap **Apps**: the app list should open straight away.
4. If notifications are on, send an ordinary one and an Important one: only the Important one should bring the face up.

### What to send Claude

- Whether it still feels too eager, and what it was reacting to when it did.

## From 0.16.1: just a face

- **No head, no box.** The face is drawn straight on its colour. The rounded squares only stay on the small previews in Controls → Looks, where the faces need their colour to show.
- **It takes the screen to talk.** In the main look, when it says something (a hello, something arriving, a warning), the clock fades (from 0.16.2 the bottom stays), the screen turns the face's colour, and the face fills the screen's width, a third bigger than before, with its line just under its mouth. The ask bar stays. When it's done, everything fades back.
- **The ask bar conversation is full screen too.** The screen becomes the face's colour, the face as big as the room above the panel allows, and the panel takes the face's colours, light or dark. Tap the face (anywhere outside the panel) or press Back to close, as before.
- Privacy mode and Let me be keep a small face, so the home screen stays usable for as long as they last.

### Try it (5 minutes)

1. Extract the zip as usual and press **Run ▶**.
2. **Tap the empty middle of the home screen.** Everything but the ask bar should fade, the face should fill the width and say hello, then the home screen comes back.
3. **Tap the ask bar.** The whole screen should be the face's colour, with a big face above the panel. Type "call Zzyzx" to see it talk and then look puzzled.
4. **Try two or three faces** in Controls → Looks, including a dark one (Lantern or Shadow) and a light one (Dots or Paper cut), and repeat steps 2 and 3.
5. **With your wallpaper.** Controls → **Use my wallpaper** on, then step 2 again: the face's colour should cover the wallpaper while it talks.

### What to send Claude

- Whether the size is right now, or still too small (or too big).
- How the fades feel: too fast, too slow, or fine.
- Anything in the panel that's hard to read on a light or dark face.

## From 0.16: the face

- **Two looks** (Controls → Looks). **Main look**, the new default: the home screen is the critter's quiet space, in the colour of its face, with your clock, pinned apps and ask bar. Its face appears when it has something to say, when you tap its space, or in privacy mode. **Play area**: the classic pet with the dog, exactly as before.
- **A face to talk to, in both looks.** Open the ask bar (tap it, or use the assistant shortcut) and the face comes up above it. It **listens** while the microphone is open, **thinks** while the brain works, **talks** while it answers (aloud or in text), and looks **puzzled** when it couldn't do something. The small dog in the ask bar is gone.
- **Nine face styles** (Controls → Looks): Dots, Lantern, Glass, Waveform, Ripple, Pixel, Ink, Shadow and Paper cut, the same as the Faces in motion board. Dots is the default. A preview runs the chosen face through a short conversation.
- **Reactions are said, then felt.** In the main look, when something arrives or it greets you, the face appears, its mouth moves while the line shows, then it looks pleased (or stays wary for a warning) and goes.
- **Privacy mode shows on its face:** eyes shut flat, the same on every style, different from sleep's curved eyes.
- **Let me be, in the main look:** a small sleeping face in the corner. Tap it to call it back.
- The face is drawn a few times a second, not every frame, when nothing on it moves much (asleep, eyes shut, or not showing), to save battery.

### Try it (15 minutes)

Use the A15 if you have it, or the virtual phone. Extract the zip as usual, pick the device in the device dropdown, keep **app** in the run dropdown, and press **Run ▶**.

1. **The main look.** The home screen should now be plain white (the Dots face's colour) with the clock, your pinned apps and the ask bar, and no dog. A moment after it appears, the face should come up, say "Hi! I'm (name).", look pleased and go.
2. **Tap the empty space.** The face appears with a hello, then goes.
3. **Talk to it.** Tap the ask bar. The face appears above the panel, looking at you. Type "5 minute timer": while it works it looks up and to the side (thinking), then the timer opens. Open it again and type "call Zzyzx" (a name that isn't in your contacts): it should talk for a moment while "I couldn't find..." appears, then look puzzled.
4. **Speak to it.** Use the assistant shortcut (or tap Speak). While "Listening..." shows, the face should look like it's listening. Ask "what's the weather" if the Fetcher is installed: its mouth should move while it speaks the answer.
5. **Try the faces.** **Controls → Looks.** The big preview runs through a conversation. Tap each of the nine; the home screen's colour changes with the face. Try a couple in the ask bar too.
6. **Privacy mode.** Controls → Privacy mode → 1 hour. The face should show with its eyes shut flat and "Not looking, not listening". Tap it to turn privacy mode off.
7. **Let me be.** Controls → Let me be → 15 min. A small sleeping face sits in the corner; tap it to call it back.
8. **The play area.** Controls → Looks → **Play area**. The dog and its sky come back exactly as before. Open the ask bar: the face still comes up for the conversation. Switch back to whichever you prefer.

### What I'm unsure of

- **Smoothness on the A15.** The glowing faces (Lantern, Shadow) and Ripple's rings are the heaviest. If any stutter, tell me which.
- **Sizes.** The face shrinks when the keyboard takes the room. On a small screen with photos showing, it can get very small or disappear; that's on purpose for now.
- **The talking mouth** moves in a steady rhythm while it speaks, not in time with the words. Matching the words comes later, with the art.

### What to send Claude

- Whether steps 1 to 8 did what they said.
- A screenshot of the ask bar with the face listening or thinking, and one of Controls → Looks.
- Your favourite faces in the app, and anything that looks wrong at real size.

## From 0.15: talk to it

- **It listens straight away.** The assistant shortcut opens the ask bar already listening. No tap on Speak, no keyboard. Tapping the ask bar on the home screen still opens it for typing.
- **It answers aloud when you speak.** Speak a request and it says what it's doing ("Setting a timer for 5 minutes.") or asks you back ("Which one should I call?"). It does this at any talk level, even Silent, because you started the conversation. Typed requests still get text only.
- **Listening on the phone itself.** On phones that can (Android 12 and later, on many phones), your voice is turned into text right on the phone and never leaves it. Android will ask once for the microphone. Its microphone dot shows only while the ask bar says "Listening...".
- **The speech service only with your yes.** If the phone can't listen on its own, the critter asks before using the phone's speech service, because that may send your voice to Google. You can change your answer in **Controls → Talking → Listening**.
- **Fixed: crackle over the chime.** A spoken alert now waits 1.5 seconds for the notification's own sound to finish, and asks music or videos to dip while it talks.
- **Fixed: too quiet.** Spoken alerts now follow your notification volume. Spoken answers follow your media volume, like any assistant.
- **It never talks over you.** Tapping Speak stops anything it was saying.

### Try it on the virtual phone (10 minutes)

1. Extract the zip as usual, keep **app** in the run dropdown, and press **Run ▶**. **Controls** should show "Prototype 0.15".
2. **Check how it will listen.** **Controls → Talking → Listening.** It says either "On this phone" or offers a switch for the phone's speech service. Tell me which: it decides what the next steps show.
3. **The microphone on the virtual phone.** Click **⋯** (Extended controls) → **Microphone** and switch on **Virtual microphone uses host audio input**. This lets the virtual phone hear your PC's microphone. It switches itself off again when the virtual phone restarts.
4. **Call it from another app.** Open Settings, then use the assistant shortcut. The ask bar should open with "Listening...". If Android asks about the microphone, tap **While using the app**. If it asks about the speech service instead, that's the say-so question: choose **Use it** to carry on testing, or **I'll type**.
5. **Talk.** Say "set a 1 minute timer". You should hear "Setting a timer for 1 minute." and the clock app opens with the timer.
6. **A question back.** Call it again and say "call" followed by a name in your contacts that matches more than one entry, or "open settings". Note what it says aloud.
7. **Typing stays quiet.** Tap the ask bar on the home screen and type "5 minute timer": it shouldn't speak.
8. **The alert fix.** Set the talk level to **When it matters**, play some music or a video on the virtual phone, and send a text from an app marked Important. The chime should play first, then the critter's voice, with the music dipping while it talks.

### What I'm unsure of

- **Whether the virtual phone can listen on its own.** It depends on the system image. If it can't, the speech service path is what you'll see there; the on-phone path then needs the A15 (Android 16) or another real phone.
- **Words appearing while you talk.** On-phone listening sends partial words as you speak, which show in the box. Some phones only send the final words.

### What to send Claude

- What step 2 said.
- Whether steps 4 to 8 did what they said, and anything it misheard.
- Whether the voice is now loud enough and clean over the chime.

## From 0.14: a voice, a talk level, and calling it from any app

- **Controls → Talking** has the talk level: **Silent** (the default) or **When it matters**. More levels, such as a chatty one, can come when it has more to say.
- **When it matters:** it speaks aloud when an app you marked Important has something new ("Dad, in Messages.") and when a message smells off ("Careful. Something from Messages smells off.").
- **It never reads a message out.** It says who or which app. While the phone is locked it names nothing: "Something important just arrived."
- **It stays quiet** in Let me be, privacy mode, deep sleep, Do Not Disturb, during a call, and when the phone is on silent or vibrate.
- **The voice** is the phone's own speech voice, a separate part of the phone that Critter hands a short line to. Critter still has no internet access, and it picks an offline voice when the phone has one.
- **Call it from any app.** Critter can now be chosen as the phone's assistant app. The phone's assistant shortcut then opens the ask bar wherever you are.

### Try it on the virtual phone (10 minutes)

1. Extract **Critter-0.14.zip** as usual, keep **app** in the run dropdown, and press **Run ▶**. **Controls** should show "Prototype 0.14".
2. **The voice.** Turn your PC's sound on. **Controls → Talking → When it matters**, then tap **Say something**. You should hear "Hi, I'm (name). This is what I sound like." through your PC speakers. The first time takes a second or two. If you hear nothing, turn up the virtual phone's volume with its side buttons and try again.
3. **Something important.** Notification access needs to be on. Send any text from **⋯ → Phone**, open the pile, tap **⋯** on the text and choose **Important**. Tap **Clear all**. Send another text: you should hear the number or name, then "in Messages".
4. **Locked.** Press the virtual phone's power button to lock it, then send a different text. You should hear only "Something important just arrived."
5. **Smells off.** Unlock, clear the pile, and send `Your package is on hold. Confirm your details: http://12.34.56.78/track`. You should hear "Careful. Something from Messages smells off."
6. **Quiet when asked.** Switch on **Let me be → 15 min**, clear the pile and send a text: silence. Call it back. Set the talk level to **Silent** and send another: silence.
7. **Calling it from any app.** **Controls → Talking → Open assistant settings**. Find **Digital assistant app** (it may be under "Default apps") and choose **Critter**. Open any other app, such as Settings. Then use the assistant shortcut: with three buttons at the bottom, hold the round Home button; with gesture navigation, swipe up diagonally from a bottom corner. Critter should open with the ask bar ready.

### What I'm unsure of

- **Step 7.** Critter offers itself as an assistant in the simplest way Android allows. If Critter isn't in the list, or the shortcut doesn't open it, tell me: the fuller way is more code, and I'd rather know it's needed.
- **Speech on the virtual phone.** It depends on the virtual phone having a speech voice installed. If "Say something" stays silent with the volume up, that's the likely cause.
- **Speech while the phone is locked** may be held back by some phones until unlock.

### What to send Claude

- Whether each step did what it said.
- How the voice sounds to you, and whether "who, in which app" is the right amount to say.
- For step 7, what the assistant list showed.

## From 0.13: warnings that reach you anywhere

- **Guard → Warn me anywhere.** Off to start with. Switch it on and Android asks whether Critter may show notifications.
- **What it warns about:** a message that smells off (the same three rules as before: a link that hides where it goes, a link with pushy wording, gift-card codes), and a caller whose number the phone network says is faked. Nothing else.
- **What it never does:** greet you, remind you it's there, or ask you to come back. It uses notifications for warnings only. The tests check that every line it can post is free of "miss", "come back" and the like.
- **Quiet:** the warning pops up and gives one low buzz, with no sound. The message already made its own sound.
- **Its face:** the small icon is the critter's wary face, two narrowed eyes and a tight mouth, on amber. It's the first appearance of "the face" from the visual direction doc.
- **Honest wording:** it says why the message smells off and that this doesn't prove it's a scam. It never says a message is safe.
- **Tap it** and Critter opens on the pile (for a message) or the guard panel (for a caller).
- **Locked phone:** if your phone is set to hide private notifications on the lock screen, the warning there only says to unlock.
- **The controls still rule.** In Let me be it still warns, because guard duty carries on. In privacy mode and deep sleep it isn't looking, so it warns about nothing, and any warnings showing are taken down.
- A warning goes away when you tap it, swipe it, clear its message from the pile, or after 2 hours.

### Try it on the virtual phone (10 minutes)

1. Extract **Critter-0.13.zip** as usual, keep **app** in the run dropdown, and press **Run ▶**. **Controls** should show "Prototype 0.13".
2. Tap **Guard**. Under Calls there's a new **Warn me anywhere** switch. Switch it on. Android asks "Allow Critter to send you notifications?": tap **Allow**.
3. Tap **Show me a test warning**. A banner should drop down from the top: "(name): this is a test". Pull down the notification shade and look at it: a small face with narrowed eyes, on amber. Tap it: the guard panel should open.
4. **A scam text while you're in another app.** Notification access needs to be on (**Controls → Notifications**). Open any other app, such as **Settings**, and leave it open. On the virtual phone's side toolbar click **⋯ → Phone**, paste this into the message box and click **Send message**:
   `Your package is on hold. Confirm your details: http://12.34.56.78/track`
   You should see the text's own notification, and then Critter's warning: "Messages · (the number): its link hides where it really goes. That doesn't prove it's a scam, but check before you tap anything in it."
5. Tap the warning. Critter should open with the pile showing, and the text marked "Smells off". Tap **Clear all** in the pile. (The critter only speaks up when a message is new or has changed, so clear the pile before sending the same text again.)
6. **An ordinary text.** Go back to Settings and send `See you at 6` the same way. There should be no warning from Critter.
7. **Privacy mode.** Send the scam text again so a warning is showing, and leave it there. Press Home, then **Controls → Privacy mode → 1 hour**. The warning should disappear from the shade. Send the scam text once more: no warning. Tap the critter to end privacy mode, open the pile and tap **Clear all**.
8. **Switching it off.** Guard → switch **Warn me anywhere** off. Send the scam text: no warning, but the dog still growls on the home screen as before.

If you send the scam text while Critter's home screen is showing, you get both the dog's growl and the warning. That's expected for now.

### What can't be tried on the virtual phone

- **A faked caller.** The warning only comes when the phone network reports a faked number, which the virtual phone can't do. That path is covered by the logic tests only.
- **The buzz.** The virtual phone doesn't vibrate. On the A15 it should be one low buzz.
- **A warning during a ringing call.** Whether Android shows it over the incoming-call screen has to be seen on a real phone.

### What to send Claude

- Whether steps 2 to 8 did what they said, or a screenshot of anything that didn't.
- A screenshot of the warning in the notification shade, so we can both judge the face at its real size.
- Whether the face reads as wary and on your side, or as angry at you.

## From 0.12: the dog comes alive a little

- **It turns to walk.** When it trots off, it turns side-on with four legs moving, then turns back to face you when it sits. The turn is the classic flat-cartoon squeeze.
- **It looks at your finger.** The moment you touch the screen anywhere, it turns its head and eyes toward that spot for a couple of seconds, then looks at you.
- **Soft eyes at rest.** After a while without a touch, its lids come a little way down and its gaze drifts, mostly low. It never stares at you. It looks straight at you for a few seconds after you touch the screen. This comes from the visual direction doc: big eyes watching all day can feel like being watched.
- **Ritual moves.** The morning greeting comes with a stretch and a big yawn. At goodnight it turns in a circle twice before lying down, and the goodnight line shows without the excited hearts.

### Try it on the virtual phone (5 minutes)

1. Extract **Critter-0.12.zip** as usual, keep **app** in the run dropdown, and press **Run ▶**. **Controls** should show "Prototype 0.12".
2. **Looking:** tap the empty sky in a top corner. The dog should look up toward it, then at you. Tap low on one side: it looks there.
3. **Soft eyes:** leave the screen alone for about 10 seconds. Its eyelids should come partly down and its gaze drift slowly. Touch anywhere and they open again.
4. **Turning:** wait for it to wander (it walks off every so often when it's happy). It should turn side-on and trot, then turn back when it stops.
5. **Stretch:** **Controls → Daily rituals → Preview the morning greeting**. It should stretch, yawn, and greet you.
6. **Circle before bed:** set the virtual phone's time to about **10:15 PM** (Settings → System → Date & time). Plug in the charger (**⋯ → Battery → Charger connection → AC charger**). It should turn in a circle twice, say goodnight calmly, and curl up. Afterwards set the time back to automatic. If it already said goodnight this evening while you were testing 0.10, use **Controls → Memory → Forget everything** first.

### What to send Claude

- How each one feels: too much, too little, too fast, too slow. These are easy to tune.
- In particular, whether the soft eyes read as calm and content. If they read as bored or grumpy, say so.

## From 0.11: the Fetcher helper

- **A second app, Critter Fetcher.** It has the internet permission that Critter never gets. You tell it a town and which news feeds you want. A few times a day it fetches today's and tomorrow's weather (from Open-Meteo) and the latest headlines, and keeps them as a small report.
- **One-way only.** Critter reads the report and sends nothing back, not even a question. Only apps signed with the same key as the Fetcher can read the report, which on your PC means only Critter.
- **Weather in the morning greeting:** "Good morning! Today: rain, high 54°, low 41°, 80% chance of rain."
- **Ask the critter** "what's the weather" or "do I need an umbrella" for today's forecast. Questions about other days still search the web. Ask "what's the news" for the headlines; tap one to read it in your browser.
- **Controls → Weather and news** shows whether the Fetcher is installed and what it last brought.
- **Controls → Daily rituals → Preview the morning greeting** shows the greeting now, so you don't have to wait for a morning.
- **Better sense of your day.** With notification access on, the critter hears the phone being unlocked and switched off, so falling asleep inside another app no longer confuses it. Without notification access, it works as in 0.10.
- **The settings list** from 0.10 is still in Controls → Notifications.

**Weather terms.** Open-Meteo is free for personal, non-commercial use, up to 10,000 requests a day. The Fetcher makes about 10. A paid Critter would need Open-Meteo's paid plan or another source, such as the US National Weather Service's free service.

### Try it on the virtual phone (15 minutes)

1. Extract **Critter-0.11.zip** as usual. Android Studio will show a bar saying the Gradle files have changed: click **Sync Now** (the project gained a second app). If no bar appears, use **File → Sync Project with Gradle Files**.
2. With **app** selected in the run dropdown (just left of the device dropdown), press **Run ▶**. **Controls** should show "Prototype 0.11".
3. **Install the Fetcher.** Click the run dropdown that says **app** and choose **fetcher**, then press **Run ▶**. The Critter Fetcher opens on the virtual phone.
4. In the Fetcher, type your town and tap **Find**, then tap the right place in the list. It fetches straight away. **What Critter can see** should show two days of weather and some headlines. NPR is on to start with; switch on others if you like, then tap **Fetch now**.
5. **Switch the run dropdown back to app** for future runs, so Run ▶ updates Critter rather than the Fetcher.
6. Press Home. Tap the ask bar and try **what's the weather**, then **what's the news**. Tap a headline: it should open in the browser.
7. **Controls → Weather and news** should say when it last fetched and today's weather.
8. **Controls → Daily rituals → Preview the morning greeting.** The critter should greet you with today's weather.
9. Optional: uninstall the Fetcher (hold its icon in the app list → **Uninstall**). Ask "what's the news" again: the critter should explain it can't get news itself.

The overnight learning now needs real nights: after the first real night, **Controls → Memory** should say it's learning your usual day, 1 of 3 nights so far.

### On the Galaxy A15

Install 0.11 the same way. The Fetcher is optional there: it does use the phone's internet, so it's the owner's call. Leave it off if they'd rather not.

### What to send Claude

- Whether each step above did what it said, or a screenshot of anything that didn't.
- A screenshot of the morning greeting preview with the weather in it.
- After a few real nights, a screenshot of Controls → Memory.

## From 0.10: routines and rituals

- **Morning greeting.** The first time you come to the critter after a night's sleep, it greets you with only what's useful: how many things it held back, your first calendar event (if you switch that on), and its battery if it's low.
- **Goodnight.** Plugging in at bedtime gets a goodnight. Then it curls up and the den dims for as long as it's on the charger through the night.
- **Glad to see you.** After two hours or more apart (not at night), it says hello. Before, it did this after only 2 minutes, and even in the middle of the night. It never says it missed you.
- **It learns your day.** It notices when you settle down for the night and when you get up. A quick look at the time at 3 AM doesn't count as getting up. After 3 nights it uses your times instead of its guesses (10:30 PM and 7 AM). This also decides when it acts sleepy.
- **One limit:** the critter only knows when its own home screen is showing. If you fall asleep inside another app, it counts your night from when you last left the home screen. In the morning it greets you the first time you go to the home screen. A later version could watch the phone's screen turning on and off instead, which would be more accurate.
- **Rules:** each ritual happens at most once a day. None happen during Let me be. In privacy mode it doesn't learn either. What it learns shows in **Memory** and goes with **Forget everything**.
- **Controls → Daily rituals:** switch the rituals off, or switch on "Mention my first event". Your phone asks for calendar access only when you switch that on.
- **Controls → Notifications** now lists every app you've marked Important or Hold back, with the same buttons as in the pile. So you can change one without waiting for a notification from it.

### Try it on the virtual phone (15 minutes)

(From 0.11, with notification access on, this clock test no longer works: changing the clock doesn't switch the phone's screen off. Use **Preview the morning greeting** instead, or switch notification access off while you try it.)

The rituals follow the clock, so you'll move the virtual phone's clock instead of waiting a night.

1. Extract **Critter-0.10.zip** as usual and press **Run ▶**. **Controls** should show "Prototype 0.10", with **Daily rituals** under Memory.
2. **Turn off automatic time.** On the virtual phone: **Settings → System → Date & time**, switch off **Set time automatically**.
3. **Evening.** Set the time to **10:15 PM**. Press Home to go back to the critter.
4. **Goodnight.** In the virtual phone's side toolbar: **⋯ → Battery**, set **Charger connection** to **AC charger**. The critter should say goodnight, curl up, and the screen should dim.
5. **Night.** Set **Charger connection** back to **None**. Then go to **Settings → System → Date & time** and set the date to **tomorrow** and the time to **7:05 AM**.
6. **Morning.** Press Home. The critter should say "Good morning!".
7. **Controls → Memory** should now say it's learning your usual day, 1 of 3 nights so far.
8. **Welcome back.** Leave to Settings, set the time to **10:30 AM**, and press Home. It should say hello ("There you are!" or similar).
9. **The notification list.** **Controls → Notifications** should list Messages if it's still set to Hold back from the 0.9 test. Otherwise it says no apps are sorted yet.
10. **Clean up.** **Controls → Memory → Forget everything**, then switch **Set time automatically** back on.

### On the Galaxy A15

When you have it again, install 0.10 instead of 0.9 or 0.8. It includes everything from both, so follow **Part 5** of the 0.8 steps below. Leave "Mention my first event" off on the borrowed A15 unless the owner is happy for the critter to read their calendar.

### What to send Claude

- Whether each step above did what it said, or a screenshot of anything that didn't.
- How the dimmed bedtime screen looks (a screenshot), and whether the clock and buttons are still easy to read.
- Whether the greetings feel right: too chatty, too quiet, or wrong words.

## From 0.9: memory, done safely

- **Encrypted memory on the phone.** What the critter remembers is kept in one file, locked with a key made inside Android's own key storage. The key can't be copied out, so the file is useless anywhere else. It's kept out of cloud backups, like the rest of the critter's data.
- **Held-back notifications survive a restart.** Before, they were lost whenever the phone or the critter restarted.
- **A Memory section in Controls** says plainly what the critter remembers, and what it doesn't.
- **Forget everything.** One button, with a "Yes, forget everything" to confirm. It deletes the memory and the key that locks it, so not even a leftover copy could be opened again. The critter's name and settings stay.
- **The visual direction doc** is now in the project, in the `docs` folder.

### Try it on the virtual phone (10 minutes)

1. Extract **Critter-0.9.zip** as usual and press **Run ▶**. **Controls** should show "Prototype 0.9", with a new **Memory** section under Deep sleep. It should say the critter "remembers nothing about you right now".
2. **Make a notification.** On the virtual phone's side toolbar, click **⋯** (Extended controls) → **Phone**. Type anything in the message box and click **Send message**. The critter brings you a notification from Messages.
3. **Hold Messages back.** Open the critter's pile, find the Messages notification and set Messages to **Hold back**.
4. Send another message the same way as step 2. The home screen should say the critter is holding it quietly.
5. **Controls → Memory** should now say it remembers held-back notifications from Messages.
6. **Restart the critter.** In Android Studio, press the red square **Stop** button, then **Run ▶** again. The held-back notification should still be in the pile, and Memory should still list it.
7. **Forget everything.** **Controls → Memory → Forget everything → Yes, forget everything**. It should say "Done", and the held-back notification should be gone from the pile. Press **Stop** and **Run ▶** once more: it should still remember nothing.
8. Set Messages back to **Normal** in the pile when you're done.

### On the Galaxy A15

When you have it again, install 0.9 instead of 0.8. It includes everything in 0.8, so follow **Part 5** of the 0.8 steps below, then repeat steps 2 to 7 above with a real text message. Real phones each have their own key storage chip, so the A15 is the real test of the lock.

### What to send Claude

- Whether each step above did what it said, or a screenshot of anything that didn't.
- A screenshot of the Memory section after step 5.

## From 0.8: the speed round

- **Reads ahead.** The brain used to read its instructions and action list (about 700 tokens) before every request, though the request itself is only about 15. Now it reads them once when it wakes, and each request starts from a copy of that. This needs the brain's engine, LiteRT-LM, to go from 0.18.1 to **0.19.1**, the first version that can copy a conversation. Nothing else about the build changes.
- **Speed test.** **Controls → Brain (AI) → Run the speed test** tries the brain on 2, 4 and 6 of the processor's cores and on the graphics chip, 10 practice requests each, and keeps the fastest for this phone. If one of them closes the app, the critter remembers and skips it from then on.
- **A shorter action list** for the brain to read: 508 tokens instead of 711. A brain only does well with the exact wording it was trained on, so this needs a new training round. The app tells the two brains apart by file name: the new one is **critter-brain-v2.litertlm**. Your current brain file keeps working with the old wording, so you can compare.
- **Better training.** The five held-back wordings the 0.6.4 brain got wrong ("mute my phone", "what percent am I at", "I need to join a network", "who is singing this", "keep my streak going") are now trained, with new wordings like them held back for measuring. The new brain also gets a small reading block for short requests, so a 15-token request no longer costs as much as 256.
- **Your own wordings.** Training now also reads **critter-my-examples.txt** in your Downloads folder, if you write any there (see Part 3).

### Part 1: update the app on the virtual phone (5 minutes)

1. Extract **Critter-0.8.zip** as usual ("Replace the files"). Pick the virtual phone and press **Run ▶**.
2. The first build downloads the new engine, which takes a minute. If it fails with a message like **"Could not find com.google.ai.edge.litertlm:litertlm-android:0.19.1"**, stop and send Claude the message.
3. **Controls** should show "Prototype 0.8". Under **Brain (AI)** it should say the brain file "was trained on the original action list (0.6.4)".

### Part 2: speed test with your current brain (5 minutes)

1. **Controls → Brain (AI) → Try the 10 practice requests.** It should still get 10 of 10.
2. Scroll down to **Speed test** and press **Run the speed test**. Keep the screen open; it takes a minute or two and shows which part it's on.
3. Take a screenshot of the results. On the virtual phone, the graphics chip will probably say "didn't work"; that's normal, because the virtual phone has no real graphics chip for it.
4. If the app closes during the test, just open it again. The critter says which setting closed it and skips that one next time. Run the test again to finish the rest.

### Part 3: train the new brain (about 1 to 1.5 hours, mostly waiting)

1. **Optional, if you have wordings of your own that the brain got wrong.** In your Linux terminal, paste:
   ```
   cp /mnt/c/Users/phonebook/Downloads/Critter/Critter/brain-training/{*.py,*.sh,tools.json,README.md} ~/critter-brain-training/ && cd ~/critter-brain-training && .venv-train/bin/python make_data.py
   ```
   This makes **critter-my-examples.txt** in your Windows Downloads folder. Open it with Notepad. The top explains the format, with an example for every action; add one line per wording below it, then save. For example:
   ```
   shush | open_settings | page=sound
   ```
2. In your Linux terminal, paste this line (the same one as last time). It copies the new kit over the old one, keeps the downloaded tools, trains and converts:
   ```
   cp /mnt/c/Users/phonebook/Downloads/Critter/Critter/brain-training/{*.py,*.sh,tools.json,README.md} ~/critter-brain-training/ && cd ~/critter-brain-training && bash run.sh && cp output/report.txt /mnt/c/Users/phonebook/Downloads/critter-report.txt
   ```
3. Paste your Hugging Face token when it asks. If it stops with "STOP: line ... couldn't be read", it says which line of your own wordings to fix. Fix it in Notepad, save, and paste the line from step 2 again.
4. When it's done, your Downloads folder has **critter-brain-v2.litertlm** (the new brain) and **critter-report.txt** (its scores). Don't rename the brain file: the "-v2" is how the app knows which wording it learned.

### Part 4: try the new brain on the virtual phone (10 minutes)

1. Drag **critter-brain-v2.litertlm** from Downloads onto the virtual phone's screen, like before.
2. **Controls → Brain (AI) → Replace brain file** → **☰ → Downloads** → **critter-brain-v2.litertlm**.
3. Check that it now says the brain file "was trained on the short action list (0.8)".
4. **Try the 10 practice requests**, then **Run the speed test** again (the new brain has a different reading block, so the results change). Screenshot both.

### Part 5: the Galaxy A15 checkpoint (15 minutes)

Only if Part 4 got 10 of 10 and the speed test finished. If anything looked wrong, stop and send Claude what you have.

1. Plug in the A15, unlock it, pick it in the device dropdown and press **Run ▶**. **Controls** should show "Prototype 0.8".
2. Copy **critter-brain-v2.litertlm** to the phone's **Download** folder over USB, then **Controls → Brain (AI) → Replace brain file**, same as in 0.7. Delete the copy in the phone's Download folder afterwards.
3. Unplug the phone. **Try the 10 practice requests**, then **Run the speed test**. Screenshot both, and the stats lines.
4. Use the ask bar for real a few times with your own wording. Note anything slow, wrong or odd. The very first request after the ask panel opens may be slower if the brain is still waking up.

### What to send Claude

- Screenshots: the speed test with the old brain (Part 2), with the new brain (Part 4), and on the A15 (Part 5), plus the A15 practice score and stats lines.
- **critter-report.txt**.
- Anything slow, wrong or odd from your own requests.
- The battery percentage for Critter, if you've checked it since 0.7 (**Settings → Battery**).

### If you want to undo the speed test's choice

**Controls → Brain (AI) → Go back to the standard setting**. It appears whenever the critter isn't on the standard setting (4 cores).

## From 0.7: the brain on the Galaxy A15

The real-phone checkpoint for the brain. The A15 has 4 GB of memory and a budget chip, so this is the true test of speed, memory and battery.

- **Brain stats.** **Controls → Brain (AI)** now shows how many times the brain woke and how long that took, how many requests it answered and how fast, and how much memory it took on the last wake-up. They reset when the critter restarts.
- Nothing else changes. The brain file is the one you trained in 0.6.4.

### Part 1: check it on the virtual phone first (5 minutes)

1. Extract **Critter-0.7.zip** as usual. Pick the virtual phone and press **Run ▶**. **Controls** should show "Prototype 0.7".
2. **Controls → Brain (AI) → Try the 10 practice requests.** Check that the stats lines under the status fill in with numbers.
3. If anything looks wrong, stop here and tell Claude. The A15 only gets builds that work on the virtual phone.

### Part 2: install on the Galaxy A15

1. Plug the A15 into the PC with its USB cable. Unlock it.
2. In Android Studio, open the device dropdown next to the **Run ▶** button, pick the **Galaxy A15**, and press **Run ▶**. This updates the critter from 0.5 and keeps its name and settings.
3. **Controls** on the phone should show "Prototype 0.7".

### Part 3: put the brain file on the A15

1. With the phone still plugged in, swipe down from the top of the phone's screen. Tap the notification about USB (it may say **"Charging this device via USB"**) and choose **Transferring files**.
2. On the PC, open File Explorer → **This PC** → **Galaxy A15** → **Internal storage** → **Download**.
3. Drag **critter-brain.litertlm** from your PC's Downloads folder into that **Download** folder. Wait for the copy to finish.
4. On the phone: **Controls → Brain (AI) → Choose brain file** → **☰ → Downloads** → tap **critter-brain.litertlm**. Wait for "Brain file copied in".
5. Delete the copy in the phone's Download folder to give the space back: in File Explorer, right-click it and choose **Delete**. The critter keeps its own copy.

### Part 4: measure

1. Unplug the phone, so it runs on its battery like normal use.
2. **Controls → Brain (AI) → Try the 10 practice requests.** Write down the score, the average time, and the stats lines.
3. Close Controls and use the ask bar for real, 5 to 10 times, with your own wording. Note anything slow, wrong or odd.
4. Optional, after a day of normal use: **Settings → Battery → Battery usage** (on some phones it's under **Battery and device care**). Find **Critter** in the list and note its percentage.

### What to send Claude

- The practice score and average time on the A15.
- The stats lines (a screenshot is easiest).
- Anything slow, wrong or odd from your own requests, especially a "Not enough free memory" message.
- The battery percentage, if you checked it.

### When the A15 goes back to its owner

**Settings → Apps → Critter → Uninstall** removes the critter and its brain file completely. Before that, set the phone's normal home screen back: **Controls → Change home screen app**, or **Settings → Apps → Choose default apps → Home app**.

## From 0.6.4: a better-trained brain, trained faster

The 0.6.3 brain scored 10 of 10 on the practice requests, 0.8 s each, but missed requests like "I need to do some math", "connect to my car" and "tap to pay isn't working". Those meanings had been held back from training entirely. 0.6.4's training kit:

- **Trains every meaning.** Wordings are grouped by what they mean; only some wordings of each are held back for measuring. 3,516 training examples instead of 2,993.
- **More ways of asking** for apps without naming them (math, rides, books, food, directions) and for settings pages.
- **Trains in minutes, not hours.** 0.6.3 overflowed the graphics card's memory, which made training take 4.4 hours.
- **Includes both converter fixes** (PyTorch 2.14.1 and TensorFlow), so there's nothing to install by hand.

The app itself only changes its version number.

The held-back score isn't directly comparable with 0.6.3's 206 of 248: the held-back set is larger and has harder wordings.

### Step 1: update the app

Extract the zip as usual and press **Run ▶**.

### Step 2: train again (about 15 to 25 minutes)

In your Linux terminal, paste this line. It copies the new kit files over the old ones, but keeps the tools you've already downloaded:

```
cp /mnt/c/Users/phonebook/Downloads/Critter/Critter/brain-training/{*.py,*.sh,tools.json,README.md} ~/critter-brain-training/ && cd ~/critter-brain-training && bash run.sh && cp output/report.txt /mnt/c/Users/phonebook/Downloads/critter-report.txt
```

Paste your Hugging Face token when it asks. The converter's tools get rebuilt once, which only takes a minute or two because they're already downloaded.

### Step 3: try it

Same as before: drag **critter-brain.litertlm** onto the virtual phone, then **Controls → Brain (AI) → Replace brain file**, then **Try the 10 practice requests**. Send Claude the practice score, the average time and **critter-report.txt**.

## From 0.6.3: training the critter's own brain

0.6.2 showed the brain could see all 9 of its actions but refused them, because Google's demo brain only knows Google's 7 demo actions. 0.6.3 brings a training kit (the `brain-training` folder) that teaches Google's base brain the critter's own 9 actions on your 3090, in Linux on Windows. The app itself changes only slightly: the brain's instructions no longer include the date, to match how it's trained.

### Step 1: update the app

Extract the zip as usual and press **Run ▶**.

### Step 2: train the brain (about 30 to 60 minutes the first time, mostly downloads)

1. Open your Linux terminal (the same one you use for other projects).
2. Copy the kit into your Linux home folder, where it runs much faster than in the Windows folders. Paste this line and press Enter:

   ```
   rm -rf ~/critter-brain-training && cp -r /mnt/c/Users/phonebook/Downloads/Critter/Critter/brain-training ~/critter-brain-training
   ```

3. Start it:

   ```
   cd ~/critter-brain-training && bash run.sh
   ```

4. The first part installs the tools and takes a while. Lots of text scrolling past is normal.
5. When it asks, paste your Hugging Face token and press Enter. Nothing shows while you paste; that's normal. In the Linux window, paste is **right-click** or **Ctrl+Shift+V**.
6. It then scores Google's base brain, trains it and scores it again. You'll see "Practice requests: ... right" before and after.
7. Last, it converts the brain for the phone and copies **critter-brain.litertlm** into your Windows Downloads folder.

If anything stops with red text or "STOP", send Claude the last 30 or so lines from the window.

### Step 3: try it on the virtual phone

1. Drag **critter-brain.litertlm** from your Downloads folder onto the virtual phone.
2. **Controls → Brain (AI) → Replace brain file**, then **☰ → Downloads** and pick it.
3. **Try the 10 practice requests.**

### What to send Claude

- The "SUMMARY" line at the end of the Linux window, or the whole file `output/report.txt` (it's in `\\wsl$\Ubuntu\home\<your Linux user name>\critter-brain-training\output` in File Explorer).
- The practice score and average time on the virtual phone.

## From 0.6.2

- **Show what the brain sees.** A new button under the brain's test box. It prints the exact prompt the brain gets and says, on the first line, whether its actions are in it. Leave the box empty to use "Play some music on Spotify", or type your own request first.
- Why: in 0.6.1 the brain scored 0 of 10 and answered "I don't have a tool for that" every time. This shows whether it never received the list of actions, or received it and refused anything it wasn't trained on.

## New in 0.6.1

- **Fixed: "Couldn't save the brain file."** The cleanup that runs after copying deleted the copy itself before it could be saved. If the brain file is still in the virtual phone's Downloads, update to 0.6.1 and choose it again.

## New in 0.6

- **The brain (AI).** **Controls → Brain (AI)**. The usual rules still go first, because they're instant. When they're only guessing, the brain gets a turn. A small line under the critter's answer says when the brain worked something out, and how long it took.
- **It's asleep until needed.** It loads when you open the ask bar, sleeps after a minute without requests, and sleeps right away when the critter leaves the screen. It's off in privacy mode and deep sleep.
- **Safety:** if the app ever stops while the brain is loading or thinking, the brain switches itself off and says so. It also won't load when the phone is short on memory.
- **It doesn't remember anything.** Every request starts fresh, and it never goes online. The app still has no internet permission, and the build now strips that permission out if any library ever tries to add it.
- **The brain file isn't in the app.** You download it once on your PC and copy it onto the phone (steps below). That keeps the app small and the critter offline.
- **Test box.** **Controls → Brain (AI) → Test** shows exactly what the brain understood, without doing anything. **Try the 10 practice requests** gives a score and an average time.

## Updating to 0.6 (one-time extra steps)

0.6 upgrades the project's tools on purpose: Kotlin 2.3.21, Android Gradle Plugin 8.13.2 and Gradle 8.13. The brain's engine needs them.

1. In your Downloads folder, right-click **Critter-0.7.zip** and choose **Extract All**.
2. Change the destination to `C:\Users\phonebook\Downloads\Critter` and click **Extract**.
3. When Windows asks, choose **Replace the files in the destination**.
4. Go back to Android Studio. If it asks to reload files, say yes. If a bar says **Sync Now**, click it.
5. The first sync downloads the new tools and the brain's engine. It can take several minutes. Watch the progress bar at the bottom right.
6. If it asks which Java to use, pick **JVM 21** again. If it offers to upgrade the Android Gradle Plugin, say no.
7. Click the green **Run ▶** and pick the virtual phone.

**Controls** should show "Prototype 0.7" at the bottom. If the build fails, copy the red lines from the **Build** tab to Claude. A first build after a tools upgrade often needs one fix.

## Getting the brain file (one time, about 290 MB)

The file is Google's FunctionGemma model, already trained for phone actions. It's free, but Google asks you to accept its Gemma license first.

1. On your PC, go to **huggingface.co** and click **Sign Up** (free), or **Log In** if you have an account.
2. Go to **huggingface.co/litert-community/functiongemma-270m-ft-mobile-actions**.
3. You'll see a box about Google's license. Read it, then click the button to agree. Access is usually given straight away. Refresh the page if the files don't show.
4. Click the **Files and versions** tab.
5. Find **mobile_actions_q8_ekv1024.litertlm** (about 289 MB) and click the small **download arrow** next to it. It lands in your PC's Downloads folder.

## Putting the brain on the virtual phone

1. Start the virtual phone (Run ▶ does this).
2. Open your PC's Downloads folder in File Explorer and **drag mobile_actions_q8_ekv1024.litertlm onto the virtual phone's screen**. It's copied into the virtual phone's Download folder. Give it a minute.
3. On the virtual phone, open **Controls → Brain (AI) → Choose brain file**.
4. In the file picker, tap **☰** (top left) → **Downloads**, then tap the file.
5. Wait for "Brain file copied in". You can then delete the copy in the virtual phone's Downloads.

## Trying the brain

1. **Controls → Brain (AI) → Try the 10 practice requests.** The first one takes longer because the brain wakes up. Write down the score, the average time, and the "woke in" time shown in the status line.
2. Type a few of your own in the **Test** box. Nothing happens on the phone; it only shows what the brain understood.
3. Close Controls, tap the ask bar, and try real requests:
   - `I need to boil eggs for nine minutes`
   - `the screen is way too bright`
   - `I'd like to talk to Mom` (needs contacts allowed and a contact called Mom)
   - `what's the weather like this weekend`
4. Requests the rules already know, like `call mom` or `5 minute timer`, still work instantly and don't use the brain.

**Expect mistakes.** This brain was trained on Google's demo actions (flashlight, email, calendar), not the critter's. 0.6 measures how well it does as-is. 0.6.3 will retrain it on the critter's own actions using your 3090.

The virtual phone may run the brain slowly, or possibly not at all. It runs on your PC's processor pretending to be a phone. If you see "The brain file wouldn't load", copy the whole message to Claude.

## From 0.5.1

- **No cloud backup of the critter's data.** Its settings are no longer included in the phone's Google backup. A direct phone-to-phone transfer may still carry them on some phones.
- **The app check-up shows reach.** Each flagged app now says whether it can use the internet. An app with sensitive access and no internet can't send what it sees anywhere.
- **The firewall is shelved.** A firewall protects the phone from other apps; it wouldn't protect what the critter knows. The critter protects its own data by having no internet permission, keeping almost nothing on disk, and staying out of cloud backups.

## From 0.5

- **A welcome screen.** The first time it runs, it explains what the critter is, what it can see and how to leave, and asks for a name. The name can be changed later at the bottom of **Controls**.
- **Privacy mode.** **Controls → Privacy mode**, for 1 hour or until you turn it off. The critter covers its eyes. It stops reading notifications and calls, won't look at contacts or photos even if asked, won't listen, and stops sensing movement. The phone works as normal. Tap the critter to bring it back.
- **A safety net.** If the critter crashes twice within two minutes, it starts switched off (deep sleep) and says so. A home screen that keeps crashing can't lock anyone out of the phone: the app list and the way back to the normal home screen are still there.

## Before it goes on someone else's phone

- **Try it as a regular app first.** It shows up as an app called Critter. Nothing changes about the phone until you choose **Controls → Change home screen app**.
- **Every kind of access is optional and asked for separately:** notifications, call screening, contacts, photos. The critter works without any of them.
- **To go back to normal:** **Controls → Change home screen app** and pick **One UI Home**.
- **To remove it completely:** switch the home screen back, then uninstall Critter like any other app. Uninstalling also removes its notification access and call screening.
- **Nothing it reads leaves the phone.** There's no account, no server and no internet use by the critter itself, its brain included. The two exceptions are things you ask for: a web search opens your browser, and **Speak** uses the phone's own speech service.
- **It's a prototype.** Held-back notifications are lost on a restart and the scam rules are simple. 0.5 has run well on a Galaxy A15; the brain hasn't been on a real phone yet.

## Trying 0.5 on the virtual phone

- **Welcome:** it appears on the first run after updating. Give the critter a name.
- **Privacy mode:** switch it on in **Controls**. The critter covers its eyes. Send a text from the emulator's **⋯ → Phone** page: the critter shouldn't react and the "Brought you..." line stays hidden. Ask Fetch to `call mom` and it should decline. Tap the critter to end privacy mode.
- **Rename:** change the name at the bottom of **Controls** and tap **Save**.
- **Safety net:** there's no easy way to trigger this on purpose. If you ever see "It ran into a problem twice in a row", that's it working. Tell Claude what you were doing.

## From 0.4: the guard dog

- **Three reactions:** joy (hearts), alert (ears up, "!") and wary (ears back, frown, "grr").
- **Call screening:** **Guard → Let it screen calls**. It reacts to who's calling before the phone rings, with an optional switch to silence callers you don't know. It sees the number only.
- **App check-up:** **Guard → Check my apps**, or ask Fetch to `check my apps`.

## From 0.3: notifications

Switch on **Controls → Notifications → Open notification access**. The critter then announces new notifications and keeps them in a pile ("Brought you 3 things"). Tap an item to open it, **✕** to clear it, and **⋯** to mark that app Important, Normal or Hold back. Messages that look like scams get a "Smells off" warning.

- Hold back can't stop a notification's first buzz. To silence an app completely, use Android's own notification settings.
- The scam rules are simple. No warning does not mean a message is safe.
- Held-back items live in memory and are lost on a restart.

## From 0.2.1

- **Wandering:** the dog hops around its space, nearer and farther, sniffs, naps and wakes by itself.
- **Pinned favorites:** in **Apps**, hold an app to pin it to the home screen (up to 5). Hold again to unpin.
- **Wallpaper:** **Controls → Use my wallpaper**.
- **Photo fetch:** `photos from last week`, `recent photos`, `photos from October`.
- **Home button:** if it takes you to the old home screen, open **Controls → Change home screen app** and pick **Critter**.

## Fetch (from 0.2)

Tap the **"Ask me to fetch something..."** bar. Type a request and press **Go**, or tap **Speak**.

| Say or type | What happens |
| --- | --- |
| `open camera`, `calculator`, `launch maps` | Opens the app. If several match, it asks which one. |
| `call Mom`, `get Dave on the phone`, `dial 555-1234` | Opens the dialer with the number filled in. You press the call button. |
| `text Sarah`, `text Sarah I'm running late` | Opens Messages with the person and the text filled in. You press send. |
| `5 minute timer`, `set a timer for an hour and a half` | Hands a timer to the clock app. |
| `set an alarm for 7:30 am`, `wake me up at 6` | Hands an alarm to the clock app. |
| `wifi settings`, `turn on bluetooth`, `battery`, `brightness` | Opens that settings page. |
| `photos from last week`, `recent photos` | Shows the photos. Tap one to open it. |
| `search for dog parks`, `google pizza near me` | Searches the web. |
| A person's name on its own | Offers to call or text them. |

- **Rules first, then the brain.** The rules understand requests shaped like the ones in the table. From 0.6, the brain handles other wordings if it's set up.
- **It never calls or sends by itself.** It fills things in and you press the button.
- **Speak** uses the phone's built-in speech service for now (Google's on most phones), which may send audio to Google.
- Fetch works during **Let me be**. It's off during **deep sleep**.

## Still here from 0.1

- The dog eats while charging, gets sleepy on low battery or late at night, and gets excited when the phone moves.
- **Controls:** Let me be (15 min / 1 hour / until 7 AM), Deep sleep, and Change home screen app.

## Running it on the Galaxy A15

1. On the A15, go to **Settings → About phone → Software information** and tap **Build number** 7 times. This turns on Developer options.
2. Go to **Settings → Developer options** and turn on **USB debugging**.
3. Plug the A15 into your PC by USB. On the phone, tap **Allow** when it asks about USB debugging.
4. In Android Studio, pick the A15 from the device dropdown and click **Run ▶**.

**To make it the real home screen:** go to **Settings → Apps → Choose default apps → Home app** and pick **Critter**.

**To switch back:** open **Controls → Change home screen app**, or go to that same Settings page and pick **One UI Home**.

## If the build fails

Open the **Build** tab at the bottom of Android Studio, copy all the red lines and paste them to Claude.

Reminder: if Android Studio offers to upgrade the "Android Gradle Plugin", say no for now.

## What to tell Claude after trying 0.6.2 (done)

- Tap **Show what the brain sees** and send a screenshot of the first few lines, or copy the text.
- In the **Test** box, type `turn on the flashlight` and tap **Test**. Send what "It heard" says. That's one of the actions this brain file was trained on, so it shows whether the brain can pick an action at all.

## Also useful after trying 0.6

- Did the first build work? If not, the red lines from the Build tab.
- The practice score, the average time, and the "woke in" time.
- Any of the brain's misses that surprised you, from the test box or the ask bar.
- Whether turning on privacy mode made the brain show "Off during privacy mode".
- Anything that crashed, froze or looked broken.
