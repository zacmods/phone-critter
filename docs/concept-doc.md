> A copy of the Phone Critter concept doc, exported Dec 23, 2026 from the Claude Doc in Zac's first Claude account (https://claude.ai/artifact/Fq6WX3xPuPt25wn7vwcXBe). The new account may not be able to open that doc, so from the move on, this file is the concept doc: keep it up to date here (see HANDOFF.md). Links to claude.ai artifacts in it belong to the first account. One embedded picture (the editions roadmap) was left out by the export.

# Phone Critter: Concept Doc

Nov 9, 2026 · @Zac

## The idea

Your phone comes alive as a pet. A local AI critter lives in the phone itself, not in an app you open. The phone still does everything a phone does, but now it has a personality, moods and a body made of its own hardware.

Think of a 90s Tamagotchi grown up: always with you, always there, and genuinely useful. You don't play with it when you remember to. It just lives with you, the way a dog lives in your house.

**One-line pitch:** A brain for your phone. Your phone is already always with you; give it a personality and a memory, so you can just talk to it instead of standing there staring at a screen and tapping.

**Direction (decided Nov 11, 2026).** Talking to the phone is the main way in, and the critter's personality and memory are the product. Guarding against scams fits, but it isn't the main angle: where better products already do a job (scam detection in Google Messages, malware scanners), let them, and the critter passes on what they report. Never call it a "companion" in marketing (see the visual direction doc on the California and New York companion chatbot laws).

**Working name:** "the critter" in this doc. A real name is an open question.

## Core principles

These are the non-negotiables. Every feature gets checked against them.

1. **The critter is the phone, not an app.** It's always present: on the lock screen, the home screen and in how the phone responds. There is nothing to open.
2. **It never dies, and it never suffers.** It's an electronic companion wearing a costume, and it doesn't pretend to be biological. Neglect doesn't kill it or hurt it.
3. **No guilt, no begging.** People use their phones or they don't. The critter may enjoy attention, but it never nags, sulks for leverage or makes you feel bad.
4. **You chose it, so it doesn't have to sell itself.** It grows on you the way a new puppy does: by being fun, helpful and great to have around.
5. **Any creature, real or imaginary.** Dog is the running example. The personality engine is the product; the species is its body.
6. **It's on your side.** Its interests line up with your wellbeing, never with squeezing out more screen time or purchases.
7. **It lives on the device.** It knows a lot about you and tells no one. Privacy is part of its loyalty.
8. **You're always in control.** It's not a live puppy. When you need it to look away, leave you alone or go fully offline, it does, instantly and without fuss.
9. **One critter per phone.** Each one is a unique personality, built up over time with you.
10. **Built to last.** This isn't a throwaway app or toy. It takes a long time to grow up.

## The critter's body

The phone's hardware becomes the critter's body, so its behavior grows out of things you already do. Nothing here needs new hardware.

| Phone part | Becomes | Example (dog) |
| --- | --- | --- |
| Battery level | Energy and appetite | Gets drowsy and slower below 20%. Perks up as it charges. |
| Charging | Mealtime | Happy little reaction when plugged in. Eats contentedly overnight. |
| Usual charging spot | Its bed | Curls up there at night and settles in. |
| Light sensor, phone in pocket | Sleep and naps | Dozes in a dark pocket. Wakes and stretches when pulled out. |
| Accelerometer and steps | Being carried, walks | Knows when you're out walking and enjoys it. |
| Microphone | Ears | Perks up at your voice or its name. Only listens locally. |
| Camera | Eyes | Recognizes you, your other pets, your regular people (opt-in). |
| Vibration and sound | Body language | A happy wiggle when picked up, a low rumble as a warning. |
| Lock screen | Its face | You greet it rather than unlock it: glad, sleepy, curious. |
| Home screen | Its home | It moves around, naps on icons, reacts to what you open. |
| Location (on-device) | Territory | Knows home, work, the park. Gets curious about new places. |
| Clock and calendar | Routine | Learns your day. Morning greeting, evening wind-down. |

Power draw shapes the design: a critter that dozes much of the day is both true to life and easy on the battery.

## What it does

The critter is a pet, but it's also the friendliest way to use the phone. Over time you ask it for things instead of hunting through apps.

**Fetch.** You ask, it goes and gets it.

- "Find that photo from the beach last summer."
- "Get Mom on the phone."
- "Where did I park?"
- "Bring me the email about the dentist."

**Brings you things.** Calls and messages arrive as the critter bringing them to you, or alerting you that someone's at the door. It learns what matters: your partner gets through right away, marketing email waits quietly.

**Security: a guard dog for your phone.** The critter is the phone's scam spotter, call screener and app inspector, wrapped in a personality. Protection is something it does, not a separate app you forget to update.

- **Firewall.** Shelved. It would protect the phone from other apps, not the critter's own data, and it carries real risk of breaking the phone's internet. See "Protecting what the critter knows" under Privacy.
- **Malware and bad apps.** It checks installed apps against known threats, flags risky permission grabs and notices apps behaving oddly, like suddenly using the camera or draining data in the background.
- **Scams.** It growls at likely scam calls and phishing texts, and gets wary of sketchy links before you tap them.
- **Account safety.** It notices new logins or setting changes you didn't make.

Android limits how deeply any app can inspect other apps, so the critter won't match a full desktop antivirus. Simple scam rules, call screening and the app check-up are a realistic package, and the critter can pass on what dedicated security apps report.

**Keeps you company through the day.** A morning greeting with the weather and what's on your calendar. Gets excited when you head out for a walk. Settles down with you at night.

**How it communicates.** Every critter uses body language: expressions, movement, sounds and vibration. Any creature can also talk; a cat that talks is fine. You set how much in its settings: not at all, only when you ask, now and then, or chatty. A separate setting controls how often it speaks up unprompted. Defaults are still to be decided.

## Personality, growth and creatures

Every critter shares one personality engine. The species sets its instincts and look; your life together shapes who it becomes.

**Decided (Nov 11, 2026):**

- **Memory** starts with things the owner tells it on purpose ("remember that…"), all visible and deletable. Noticing things on its own comes later.
- **Personality** starts from a style the owner picks, drifts slowly with use, and can be reset. The first version (0.20) has three styles: calm, bouncy and dry.
- **Talk level** is the owner's setting, from silent to chatty.
- **When it speaks:** only when the owner makes contact first, or when something the owner chose to hear about happens ("your dad just texted"). Never just because the phone is in use. It's there, but not in the way unless you want it to be.
- **Wake word** ("hey critter"): parked. Android reserves the low-power listening chip for built-in assistants, so a wake word needs an always-open microphone, the green dot and more battery. The phone's assistant shortcut is used instead. Still parked as of Nov 15, 2026, but to be revisited: hearing the owner from across the room is part of the vision.

**How personality forms.** It's shaped by how you live with it, not by a stats screen.

- Lots of play makes it bouncy. Calm use makes it mellow.
- It picks up your routines and comes to expect them.
- It learns tricks over time, some taught on purpose, some it figures out itself.
- Two critters of the same species end up noticeably different.

**Growing up.** It takes at least a year to reach maturity, then keeps maturing very slowly. It never grows old on you: if it ages at all, it's on a human timescale, so in practice it lives as long as you do. Getting a new phone is moving house. It comes along, sniffs around the new place and settles in.

**Creatures, real and imaginary.** Each one is a different temperament, not just a different skin.

| Creature | Temperament | Fits people who... |
| --- | --- | --- |
| Dog | Loyal, eager, protective | Want a buddy and a guard |
| Cat | Independent, ignores half your notifications on principle | Want calm and fewer interruptions |
| Fox | Clever, curious, a little mischievous | Like surprises and playfulness |
| Owl | Quiet, wise, a night creature | Work late or want a gentle presence |
| Dragon | Proud, hoards your favorite photos like treasure | Want something fantastical |
| Original creatures | Designed from scratch, with their own quirks | Want something nobody else has |

**Decided:** one critter per phone, each a unique personality.

**To discuss:** the overall feel (real animals, fantastical digital creatures or in-between), and how looks can change. Options run from organic only (it changes slightly as it grows), to reskins (new fur color), to full body swaps where the same personality is a dragon today and a dog tomorrow.

## The avatar and its world

The phone is the critter. The dog, cat or dragon on screen is an avatar it wears to interact with you, and everyone knows it. The owner knows, the AI knows, and nobody pretends otherwise. It pretends to eat when you give it electricity, and that's the fun of it.

**The face (decided Nov 11, 2026).** The face appears when the critter interacts with the owner: listening, talking, reacting. It isn't a fixture that sits on the screen looking forward all day. Sixteen widely different face concepts are on the [face concepts canvas](https://claude.ai/artifact/9wg97cMJ4ZGgyKjNEQebpT); nine of them move through every state on its Faces in motion board.

**How it shows itself (decided Nov 12, 2026).** There are two looks, and the owner chooses. **The main look (the default):** the critter is the phone and can be anything, anywhere inside it; the screen is where it and the owner meet. Its face is the critter wearing no avatar, shown when it interacts, in any of the nine animated styles (Dots, Lantern, Glass, Waveform, Ripple, Pixel, Ink, Shadow, Paper cut). Between conversations it now and then wanders through its space in a body the owner picks, near or far, doing things of its own; the dog is the only body so far (from 0.17), and the face doesn't roam on its own. How often it visits will be an owner setting, and may later follow what else is going on. The talking face could also match the body (a dog face for the dog) as an owner choice; the simple faces stay the default. **Play area:** the classic pet setup, as the dog is now, with the ground at the bottom and the critter in its play area. It still becomes its face for a conversation. The face has no head or box: when it talks, the screen turns its colour, the clock fades, and it fills the screen, while the pinned apps, ask bar and buttons stay so the phone is never off limits. Personalizing it is part of the product, with many more options in the final version.

**The avatar is a costume.** This is why it never dies, why it can grow up slowly without growing old, and why changing its size or look isn't strange. It can be tiny in the distance or fill the screen, because it's an avatar moving through a space it made.

**Its environment is a space it makes for itself inside the phone.** Decided: the critter lives in its own environment, which is the phone's home screen. We don't rebuild Samsung's home screen, and the critter doesn't float over other apps or run as a live wallpaper. This keeps it lightweight: it only draws when you're on the home screen, and it needs no special permission. Two options give it a regular home screen feel for people who want that.

| Option | What it does |
| --- | --- |
| Your wallpaper as the backdrop | Shows the phone's existing wallpaper behind the critter's space |
| Pinned favorites | A row of your most-used apps, so it's as quick as your old home screen |

**It shapes its space, and you can help.** The critter can build and change its environment over time. You can talk with it about what to put there.

**It has a life of its own.** It doesn't sit and stare at you. It wanders, plays, naps and does things here and there, whether or not you're watching. This is ambient life, never a bid for attention, so it stays inside the no-begging principle.

**Outside its space.** The critter stays in its environment for now. A brief floating appearance over other apps, such as popping in to growl at a scam link, is an idea to discuss later.

## The pull without guilt

The critter earns attention the way a good pet does. It never asks for it. Three things do the work.

**Surprise.** It does something you didn't expect.

- Learns a new trick or habit on its own.
- Reacts to a song, the first snow, your birthday, a place it's never been.
- Occasionally "finds" an old photo and brings it to you.

**Small rituals.** Moments that become part of your day.

- A morning stretch and greeting when you first pick it up.
- Happy to see you after you've been apart.
- Settles into bed when you plug it in at night.

**Usefulness.** You come to rely on it.

- It fetches what you need faster than digging through apps.
- It saves you from a scam call or a bad link.
- It quietly holds back the noise so the important things get through.

**What it never does:** nag, sulk for leverage, send "I miss you" notifications, lock happiness behind purchases or get sick from neglect. If you ignore it for a week, it's simply glad to see you again.

## Social: critters meeting each other

When two phones with critters are near each other, the critters notice. This gives the critter a social life that only happens when people are physically together.

- **Meeting.** Two critters sniff each other out over Bluetooth. A short, playful moment on both screens, never a pop-up that interrupts.
- **Remembering friends.** Your critter remembers critters it's met. It gets excited when your best friend's dog is nearby again.
- **Park mode.** A gathering of people with critters (a meetup, a party, a dog park) becomes a little critter playground.
- **Privacy first.** Critters share only a name, species and mood. No personal data crosses between phones, and you can turn meeting off entirely.

This is also the most natural growth engine: people see each other's critters and ask about them.

## Privacy and on-device AI

The critter's brain runs on the phone. That's both a technical choice and a promise: **your critter never talks about you.**

- **Local by default.** Listening, seeing, learning your routines and recognizing scams all happen on the device. Nothing is sent to a server to make it work.
- **Memory stays home.** What it learns about you is stored on the phone, encrypted.
- **Moving phones, your way.** Its memory never goes to the cloud. A new phone gets the critter by a direct transfer the owner starts. How a critter survives a lost or broken phone is an open question.
- **Clear senses.** You always know when it's using the mic or camera, and you can switch any sense off.
- **Optional cloud help.** For hard requests the small on-device model can't handle, it can ask a cloud model, but only with your permission and only for that request.

On-device AI models small enough to run on recent Android phones exist today. What still needs testing is how much they can do while staying light on battery.

**Protecting what the critter knows.** Decided Nov 9, 2026: the firewall is shelved. A firewall protects the phone from other apps. It would not protect the critter's own data, it takes over the phone's single VPN slot, and a bug in it breaks the phone's internet. The critter's data is protected in these ways.

- **No internet permission.** The app can't send anything anywhere, and there is no account or server to break into. This is a hard rule. Any future cloud help would be a separate thing the owner switches on. From 0.11, the optional Critter Fetcher helper is such a separate thing: its own app with internet access, which fetches public weather and headlines the owner chose and leaves a read-only report. Critter only reads it and sends nothing back.
- **It keeps very little.** Calls and ordinary notifications are held in memory only. From 0.9, held-back notifications are kept on disk in its encrypted memory (see the Build status table), and from 0.18 so are the things the owner tells it to remember. As plain settings it keeps its name, pinned apps and per-app notification settings.
- **No cloud backup.** From 0.5.1 its data stays out of the phone's cloud backup. Moving to a new phone should happen by direct transfer.
- **Before the brain remembers anything:** encrypt its memory on the phone, and add a "forget everything" button.
- **Possible later extra:** a simple switch to cut one chosen app off from the internet, off by default.

## You're in control

The phone has a personality, but the owner never has to interact with it. Three controls, each one tap away from quick settings, the critter's menu or a voice command.

| Control | What happens | How it ends |
| --- | --- | --- |
| **Let me be** | It stays out of the way: no reactions, no bubbles, no commentary on what you're doing. It sits quietly in a corner. Calls, guard duty and fetch-on-request still work. | Comes back on its own after a time you choose (an hour, until tomorrow) or when you call it. |
| **Privacy mode** | It covers its eyes and ears. Mic, camera and location are cut off from the critter, and it doesn't observe or remember anything. The phone works normally. Guard duty pauses too: it doesn't read messages or screen calls, and its warnings come down. | Ends when you turn it off, or on a timer you set. |
| **Deep sleep** | Master override. Every critter process stops, like force-closing an app, and the phone runs as a plain phone. Use it if the phone is acting up or you need every bit of power. Works even if the critter itself is frozen. | Wakes only when you wake it, or on an optional timer. It tells you clearly that protection is off while it sleeps. |

**Behavior overrides.** It learns from you, but you get the final say. A settings menu shows what it has picked up (routines, who gets through, what it ignores) and lets you correct or reset any of it, plus talk level and how often it speaks up unprompted.

## Launch version

Launch on Android for enthusiasts: people who want their phone to show signs of life. They already install custom home screens, forgive rough edges, give great feedback and show off what's on their phones.

**How it lives on Android.** Android lets a third party take over the main surfaces of the phone, which is what makes "not an app" possible.

- **Home screen:** the critter ships as a full home screen replacement, so its home is where you land.
- **Assistant:** set as the default assistant, so a long-press or its name calls it.
- **Calls and notifications:** call screening and notification access let it bring you things and guard against scams.
- **Wallpaper:** the critter's space can show your existing wallpaper as its backdrop. No live wallpaper.

**What's in version 1, and what waits.**

| Feature | Version 1 | Later |
| --- | --- | --- |
| Creatures | Dog and cat | More real and imaginary species |
| Hardware as body (battery, sleep, walks, routine) | Yes | Camera recognition of people and pets |
| Personality that grows | Yes | Learned tricks, deeper aging |
| Fetch (contacts, photos, apps, settings) | Yes | Fetching inside other apps |
| Security | Scam texts, call screening, app check-up | Account monitoring, deeper app-behavior watching |
| Controls: let me be, privacy mode, deep sleep | Yes | Yes |
| Talk level set by the user | Text bubbles | Spoken voice |
| Critters meeting | No | Yes |
| Backup and moving to a new phone | Yes | Yes |

**Business model (first pass, needs its own discussion).** The critter itself never paywalls its happiness, and there are no ads, ever: a pet that sells you things breaks principle 6. Options to weigh: a one-time price, extra creatures and looks, a subscription for the security features, or a mix.

## Later editions

After launch, the same critter gains three more modes for other audiences. They're built in and switched on in settings, not sold as separate products. A kid's critter can move to an adult mode later and keep its personality. Each mode needs extra safety work and trust, which is why they come later.

*Diagram: One shared core, four editions, enthusiasts first (editions roadmap · launch plus 3 later editions on one core)*

Launch · Enthusiasts · Personality first · Dog and cat · Android early fans\
Edition 2 · Kids · Playmate, protector · Parent dashboard · Kid phones, carriers\
Edition 3 · Older adults · Critter is the phone · Scam guard headline · Family can help\
Edition 4 · Companionship · Steady, warm presence · Points you outward · Strict safeguards\
Shared core: hardware body, fetch, guard instincts, personality, privacy

Every mode runs on the same core. What changes is how much the critter talks, what it guards against and who controls the settings. The order of modes 2 to 4 is a first guess, and how the switch works (who can flip it, whether a parent can lock it) is still to be worked out.

**Kids' edition.** A playmate and protector for a first phone. Bedtime limits become the critter getting sleepy rather than a lock screen saying no. A message from an unknown adult makes it uneasy, and it nudges the kid to show a parent. Parents get a simple dashboard and pay. Dedicated kids' phones run Android, so the critter could come preinstalled.

**Older adults' edition.** The critter becomes the whole interface: "Call my daughter" and it fetches her, with no apps or settings menus to find. Scam protection is the headline, because that's what their families worry about. It can notice routine changes and gently check in, alerting family only if the person agreed to that in advance. This edition talks the most, because talking is easier than tapping.

**Companionship edition.** A steady, warm presence for people who feel isolated. This is the most delicate edition. Its rule is that it points you outward: it nudges you to reach out to a friend, gets excited when you're out among people and is content when you're busy living. It never tries to be your only friend.

## Feasibility and risks

The idea is buildable on Android today. The hard parts are battery, AI quality on small models and keeping the emotional design honest.

| Risk | Why it matters | Mitigation |
| --- | --- | --- |
| Battery drain | An always-aware critter that kills the battery gets uninstalled | Sleep-heavy design, sensors sampled lightly, heavy AI work done while charging |
| On-device AI limits | Small models are less capable than cloud ones | Keep the critter's language simple by design. Optional cloud help, with permission |
| Android permissions and Play Store rules | Call screening, notifications and home screen roles are sensitive | Use official roles, explain each permission in plain language, avoid broad accessibility access |
| Gimmick fatigue | Novelty wears off in weeks | Real usefulness (fetch, guard) plus slow growth and surprises over months |
| Emotional manipulation | Easy to slide into guilt or pay-to-be-happy | Core principles as hard rules, reviewed before every release |
| Unhealthy attachment | Some people may lean on it too heavily | It points you outward, toward people and the world |
| Losing the phone | People will grieve a lost critter | Direct transfer to a new phone. A lost or broken phone is still an open question |
| iPhone | Apple doesn't allow this level of access | Android first. Revisit if Apple's rules change |

Privacy is the other big trust question, covered above. One data leak would end the product.

## Build setup and minimum specs

We can start building with no new hardware and almost no cost. Zac decides and tests; Claude writes the code and explains it. The app is written in Kotlin, Android's main language.

| Device | Role |
| --- | --- |
| PC: Intel i7-11700KF, 16 GB RAM, RTX 3090 (24 GB) | Development, the Android emulator, and running larger AI models to prototype the critter's brain |
| Android emulator (free, in Android Studio) | Day-to-day testing. Safe to break and reset |
| Samsung Galaxy A15, Android 16 | Real-phone testing. Our "minimum good experience" phone |
| Old tablets | Screen sizes and animation checks; later, critters meeting. Depends on their Android version |
| Note 10+ (personal phone) | Not used for testing. It holds the authenticator |

**The brain scales to the phone.** The critter's body, personality, animations, security and controls are light and should run on almost any recent phone. The language brain is the heavy part, so it scales: newer phones understand more on their own, older ones get simpler talk or optional cloud help.

**Starting minimums (to be measured, not final):**

- **Core critter:** Android 10 or newer (when Android added the call screening role the critter needs), about 4 GB of RAM.
- **Full on-device brain:** about 8 GB of RAM and a recent chip. We'll measure what actually works on the A15.

**Prototype 0.1: make the phone feel alive.** No AI yet. The goal is to prove the core feeling first.

1. Install Android Studio and set up an emulator matching the A15.
2. Build a basic home screen with a simple animated dog drawn in code, plus an app drawer so the phone stays usable.
3. Wire up the body: battery and charging, screen on and off, being picked up, time of day.
4. Add the "let me be" and deep sleep controls from day one.
5. Test in the emulator, then install it on the A15.

## Build status

Prototype 0.14 runs on the emulator, and every version up to it ran there as described (Nov 11, 2026). 0.15 runs on the Galaxy A15 with the v2 brain, whose tests looked good (Nov 12, 2026). 0.16, the face, ran on the emulator; 0.16.1, the face without a box, ran there too; 0.16.2, calmer, ran there too; 0.17, visits, ran there too; 0.17.1, swings and walks, is waiting for the A15; 0.18, "remember that...", is written and waiting for its first run; 0.19, twenty kinds of visit with no floor, is written and waiting for its first run too; 0.20, personality, likewise. Zac reported 0.18 to 0.20 working as expected (Nov 15, 2026), details to follow; 0.21, hands that finish the job, ran on the Galaxy A15 along with 0.21.1 and 0.22 (Nov 16, 2026): hands that finish the job, and texts and calls that go through, all work there; starting a named song in Spotify is the one thing that can't be done without a tap; 0.23, brain v3 with 14 actions, and 0.24.1 (a cat and a fox as bodies, and setting which action list the brain is shown) ran on the emulator and the A15 (Nov 18, 2026): v3 got 15 of 15 practice requests on both, 0.7 s each on the A15; the cat and fox looked fine on the A15, "basically the dog" (Nov 18, 2026); 0.25, the movable ask bar, a Samsung-style Apps screen and suggestions as you type, is written and waiting for its first run; 0.26, a behavior engine in place of the visit deck and 31 new bodies from the Looks and Behavior Hunt canvas (https://claude.ai/artifact/FJ7TXyjovZPHbMJJjiqrht), likewise (Nov 22, 2026); 0.27, faces only with results, a face for every body and the whole screen to roam, likewise (Nov 23, 2026); Zac reported 0.27 working as expected (Nov 25, 2026); 0.27.1, Controls for the owner with a For testing screen and a battery and smoothness readout, ran on the A15, where Kitsune alone was slow (Nov 28, 2026); 0.27.2, Kitsune's glows cut, a glow check in devcheck and the screen on/off split, ran on the A15 to Dec 17, 2026: battery is settled (2.0% an hour on the critter’s screen against 7.1% for other apps with the screen on), but notification access seems to be stopped much of the time; 0.27.3, which counts that and the screen’s 60 Hz time, is installed with Critter set to Unrestricted; 0.27.4, a brain safety net that no longer switches the brain off when Android stops the app, is installed; 0.27.5, why it stops, a smoothness tour, and cheaper glows for Jellyfish and Kitsune, is written and waiting for its first run (Dec 23, 2026); 0.28, Ears (who a message is from, follow-up questions, replies and “let me know when”), is written and waiting for its first run, the first version built on GitHub (Dec 23, 2026); 0.29, knows when and matches by meaning, and 0.30, teaching, were released together as v0.30 on Dec 24, 2026, waiting for their first run on the A15. The firewall is shelved (decided Nov 9, 2026). Utility comes first; from 0.16 the face leads, and the dog stays as the play area look until forms are designed. The dog is a stand-in (decided Nov 15, 2026): it could become one of the avatars, depending on the art direction, which is undecided, so no more work goes into the dog itself, only into what the general critter needs. The cat and the fox (0.24) are stand-ins on the same terms.

| Version | What it adds | Status |
| --- | --- | --- |
| 0.1 | The phone feels alive: a dog on the home screen that reacts to battery, charging, motion, time of day and touch. Let me be, deep sleep, app list. | Running on the emulator (Nov 9, 2026) |
| 0.2 | Fetch: type or say a request to open apps, call or text contacts, set timers and alarms, open settings pages and search the web. Pattern matching, no AI yet. | Running on the emulator (Nov 9, 2026) |
| 0.2.1 | The dog wanders its space, wallpaper backdrop, pinned favorites, and fetch photos by date ("photos from last week") | Running on the emulator (Nov 9, 2026). Wandering and sizing approved |
| 0.3 | Brings you things: with notification access, the critter announces new notifications and keeps them in a pile you can open, clear or sort. Each app can be Important, Normal or Hold back. Simple rules flag messages that smell like scams | Running on the emulator (Nov 9, 2026) |
| 0.4 | Guard dog: screens incoming calls (known, unknown, faked or hidden numbers) with an optional switch to silence unknown callers. App check-up lists installed apps holding a lot of access. Three distinct reactions: joy, alert and wary | Running on the emulator (Nov 9, 2026) |
| 0.5 | The real-phone checkpoint: a first-run welcome screen with naming, privacy mode (the critter covers its eyes and stops reading, looking and listening), and a safety net that starts the critter switched off if it crashes twice in a row | Running on the Galaxy A15 (Nov 9, 2026) |
| 0.5.1 | Protecting what the critter knows: its data is kept out of cloud backups, and the app check-up shows which flagged apps can use the internet | Ran on the emulator (Nov 10, 2026) |
| 0.6 | The first brain: an on-device AI model (FunctionGemma 270M on LiteRT-LM) works out requests the fetch rules don't understand. Rules still go first. A Brain section in Controls with a test box and 10 practice requests. Tools upgraded on purpose to Kotlin 2.3.21, Android Gradle Plugin 8.13.2 and Gradle 8.13 | Built and ran on the emulator (Nov 10, 2026). Copying the brain file in failed: a bug, fixed in 0.6.1 |
| 0.6.1 | Fix: the cleanup after copying the brain file deleted the copy before it was saved ("Couldn't save the brain file") | Ran on the emulator (Nov 10, 2026). The brain file copied in. First practice score: 0 of 10, 0.7 s each; it answered "no tool available" every time |
| 0.6.2 | "Show what the brain sees": prints the exact prompt the brain gets and whether its actions are in it, to find out why it scored 0 of 10 | Ran on the emulator (Nov 10, 2026). The brain sees all 9 actions but refuses them: Google's demo brain only accepts its own 7 demo actions |
| 0.6.3 | Teach the brain the critter's own actions: a training kit that retrains Google's base FunctionGemma on the RTX 3090 in Linux on Windows (WSL), scores it before and after, and converts it for the phone. The app drops the date from the brain's instructions to match | Training ran on the 3090 (Nov 11, 2026): 10 of 10 practice requests and 206 of 248 held-back requests (83%) right. Converted after two library fixes. On the emulator: 10 of 10 practice requests, 0.8 s each (Nov 11, 2026). Training took 4.4 hours instead of the expected 10 to 20 minutes, to be fixed |
| 0.6.4 | Better brain training: every meaning is trained (0.6.3 held some back entirely), more ways of asking for apps and settings pages, 3,516 examples, smaller batches so training fits in the 3090's memory, both converter fixes built in | Ran (Nov 11, 2026): 10 of 10 practice on the emulator at 0.8 s each; 259 of 315 held-back requests (82%), a larger and harder set than 0.6.3's. Training took 81 minutes using 9 GB of graphics memory |
| 0.7 | Galaxy A15 checkpoint for the brain: brain stats in Controls (wake time, thinking time, memory taken) to measure it on the real phone, plus a guide for copying the brain file over USB and checking battery use | Ran on the Galaxy A15 (Nov 11, 2026): 10 of 10 practice requests three times, 3.1 to 3.3 s each (0.8 s on the emulator). Wake-up 3.0 s, slowest answer 4.0 s. Free memory stayed near 900 MB of 3,558 MB. The owner is keeping it installed for more testing |
| 0.8 | Speed round, aiming for about 1 s per brain request on the A15 (3.2 s in 0.7). The brain reads its instructions and actions once when it wakes, and each request starts from a copy (needs LiteRT-LM 0.19.1, upgraded from 0.18.1). A speed test in Controls tries 2, 4 and 6 processor cores and the graphics chip, and keeps the fastest per phone. A shorter action list (508 tokens instead of 711) and a training round with the 0.6.4 misses fixed and a small 32-token reading block for requests; the new brain file is critter-brain-v2.litertlm. Training also reads Zac's own wordings from critter-my-examples.txt | Ran on the emulator with the new brain (Nov 11, 2026): 10 of 10 practice at 0.3 to 0.4 s each, down from 0.8 s; 0.6 s for one request read from scratch. The speed test picked 4 cores; the graphics chip isn't available on the emulator. Held-back: 264 of 320 (82%). Training took 124.5 minutes. On the Galaxy A15 with 0.15 (Nov 12, 2026): 10 of 10 practice at 0.7 to 0.8 s on every setting, so the speed test picked 2 cores; 14 requests at 0.8 s on average, slowest 1.2 s (3.2 s in 0.7, so the 1 s goal is met). Waking took 4.5 s, 2.4 s of it reading the instructions and actions. Free memory barely moved (767 to 775 MB of 3,558 MB), so that reading doesn't show the brain's share |
| 0.9 | Memory, done safely: an encrypted memory file on the phone, locked with an AES key kept in Android's key storage and left out of backups. Held-back notifications survive a restart. A Memory section in Controls says what it remembers and what it doesn't, with a Forget everything button that deletes the file and its key. The visual direction doc joins the project | Ran on the emulator (Nov 11, 2026): held-back notifications survived a restart, and Forget everything cleared them. Gap found: an app's notification setting could only be changed from the pile, fixed in 0.10 |
| 0.10 | Routines and rituals: a morning greeting (what it held back, the first calendar event if allowed, low battery), a goodnight when plugged in at bedtime with the den dimmed, and a hello after 2+ hours apart, never at night. It learns the owner's bedtime and wake-up from the middle value of the last 14 nights (3 to start), stored in the encrypted memory. At most once a day each; none in Let me be; no learning in privacy mode. Controls gains Daily rituals and a list of sorted apps under Notifications. Limit: it only knows when its own home screen shows | Ran on the emulator (Nov 11, 2026): everything worked as described. Learning from real nights is still to be watched |
| 0.11 | The Critter Fetcher helper: a second, optional app with internet access that fetches today's and tomorrow's weather (Open-Meteo) and headlines from chosen RSS feeds every 3 hours. It leaves a read-only report that only same-key apps can read; Critter reads it and sends nothing back. Weather joins the morning greeting, and the critter answers "what's the weather" and "what's the news". Routines now use the phone's unlock and screen-off signals when notification access is on. A morning-greeting preview in Controls. Note: Open-Meteo's free API is non-commercial only | Ran on the emulator with the Fetcher (Nov 11, 2026): everything worked as described |
| 0.12 | The dog comes alive a little, kept small because the placeholder dog will be rebuilt as a form: it turns side-on to walk (a new side view with four moving legs), looks toward a finger the moment the screen is touched, keeps soft half-lowered eyes with a low drifting gaze at rest and looks straight at the owner only for a few seconds after a touch, stretches and yawns with the morning greeting, and turns in a circle twice before lying down at goodnight. The goodnight line now shows calmly, without hearts | Ran on the emulator (Nov 11, 2026): everything worked as described |
| 0.13 | Warnings that reach you in any app: a message that smells off, or a caller whose number the network says is faked, also shows as a quiet notification (Guard → Warn me anywhere, off by default). Notifications are used for warnings only, never greetings or reminders. The icon is the critter's wary face, the first appearance of the face. Warnings come down in privacy mode and deep sleep | Ran on the emulator (Nov 11, 2026): everything worked as described. The faked-caller warning is covered by the logic tests only |
| 0.14 | First step to talking: a talk level in Controls (Silent by default, or When it matters). A spoken voice, using the phone's own text-to-speech, for Important arrivals and messages that smell off. It says who and which app, never the message, and names nothing while the phone is locked. Quiet in Let me be, Do Not Disturb, calls and silent mode. Critter can be the phone's assistant app, so the assistant shortcut opens the ask bar from any app | Ran on the emulator (Nov 11, 2026): the voice plays through the PC speakers, and the assistant shortcut opens the ask bar from inside other apps. Speech sometimes crackles when it overlaps a notification chime, and is quieter than notifications; both to fix in 0.15 |
| 0.15 | Talk to it: the assistant shortcut opens the ask bar already listening. Spoken requests get spoken answers at any talk level, because the owner started the conversation; typed ones stay text. Listening happens on the phone itself where it can (Android 12+); the phone's speech service, which may send audio to Google, is used only after the owner says yes. Sound fixes from 0.14: alerts wait 1.5 s for the chime, follow the notification volume and dip other sounds; answers follow the media volume. The visual direction doc records the face decision | Written and checked in Claude's workspace (Nov 11, 2026). Installed on the Galaxy A15 with the v2 brain (Nov 12, 2026); the brain's numbers are in the 0.8 row. The listening steps are still to report |
| 0.16 | The face. Two looks in Controls → Looks: the main look (the default: a quiet space in the face's colour, where the face appears to talk and react) or the play area with the dog. In both, the face comes up above the ask bar: it listens, thinks while the brain works, talks while it answers (aloud or in text) and looks puzzled when it couldn't help. All nine styles from the Faces in motion board, Dots by default. Privacy mode shows its eyes shut flat. The face engine is pure Kotlin, so devcheck draws every style in every state as pictures | Written and checked in Claude's workspace (Nov 12, 2026): logic tests pass, and every style was drawn in every state and checked by eye. Ran on the emulator (Nov 12, 2026): the faces sat in boxes and were too small, fixed in 0.16.1 |
| 0.16.1 | Just a face: no head and no box, drawn straight on its colour, 1.3 times bigger. In the main look it takes the screen to talk: the clock, pinned apps, buttons and pile fade, the screen turns the face's colour (over a wallpaper too), and the face fills the width with its line under its mouth; the ask bar stays. The ask bar conversation is full screen in the face's colour, with the panel in matching light or dark colours. Privacy mode and Let me be keep a small face | Written and checked in Claude's workspace (Nov 12, 2026), with mock-ups of both screens at the A15's size. Ran on the emulator (Nov 12, 2026): much closer to the vision, but too eager (every small movement brought the face up) and the fading bottom row made apps hard to reach; fixed in 0.16.2 |
| 0.16.2 | Calmer. In the main look, moving the phone no longer brings the face up (the play area's dog still notices), and ordinary notifications go quietly to the pile: the face comes up for Important apps, warnings and calls. While the face is up only the clock fades; the pile, pinned apps, ask bar and buttons stay | Written and checked in Claude's workspace (Nov 12, 2026). Ran on the emulator (Nov 12, 2026): much better |
| 0.17 | Visits: in the main look the dog, its only body so far, now and then wanders through behind the clock, apps and ask bar, then leaves. A first visit 15 to 40 s after the home screen appears, then every 1 to 2.5 minutes, each 8 to 20 s. Four kinds: a stroll at middle distance, a small one far away, a big one up close peeking in from a side, and a nap when it's sleepy. None while the face is up, in privacy mode or Let me be, at bedtime, or at 15% battery and not charging. Plans are pure Kotlin with logic tests | Written and checked in Claude's workspace (Nov 12, 2026). Ran on the emulator (Nov 12, 2026): looking good, but with motion off in the main look it didn't notice even being swung around; fixed in 0.17.1 |
| 0.17.1 | Swings and walks: the accelerometer reading tells a bump from a swing from a walk (pure Kotlin, tested with made-up movements). In the main look a bump is ignored, a big swing brings the face up ("Wheee!", at most every 6 s), and 10 steady steps in 8 s bring "Are we going for a walk?" once per walk. The play area's dog still notices bumps | Written and checked in Claude's workspace (Nov 12, 2026). Ran on the Galaxy A15 (Nov 16, 2026): a swing and a walk each got their line, and ordinary handling didn't set them off |
| 0.18 | "Remember that...": the first memory of the owner. Things told on purpose ("remember my locker is 112") are kept in the encrypted memory (format 4) and asked back by voice or text ("what's my locker number?" → "You told me your locker is 112."). A newer fact about the same thing replaces the older; "forget my locker" or Forget in Controls → Memory removes one; Forget everything stays in Controls only. In privacy mode it takes in nothing new but still answers. Personal questions it has no memory for get "I don't remember that". Rules only: simple word matching, the brain never sees memories. Pure Kotlin with logic tests | Written and checked in Claude's workspace (Nov 12, 2026). Zac: working as expected (Nov 15, 2026) |
| 0.19 | Twenty kinds of visit, and no floor in the main look: "down" is wherever the critter wants it. Strolls, naps, play bows, pounces, scratches and rolls happen on a floor at any height, upside down on the ceiling or on a wall. Seen from straight above: a run corner to corner, zoomies, curling up asleep. From the edges: peeking in, just the tail, walking down a wall or along the ceiling. Playing with the screen: swatting the clock from the side, batting it hanging from the top, pawing at a pinned app, popping up from behind the apps, a big nose to the glass; the clock and icons wobble when hit, and it's drawn in front of them only then (touches go through). Dealt like a shuffled deck, so none repeats until all have come. Controls → Looks → Watch a visit shows any of them on demand. The dog drawing moved to its own file, so devcheck draws every pose and a storyboard of every visit on a mock A15 screen | Written and checked in Claude's workspace (Nov 13, 2026): logic tests pass, and every visit was drawn as a storyboard and checked by eye. Zac: working as expected (Nov 15, 2026) |
| 0.20 | Personality, first version: the owner picks calm, bouncy or dry on the welcome screen or in Controls → Personality. The style sets its wording (hello, swings and walks, welcome back, goodnight, the morning greeting, arrivals and calls, "remember that..." replies and a few fetch replies), how fast its face moves and how much it smiles (dry keeps a straight face), how fast and high its voice is, and six favourite visits that come round twice as often. Warnings and the controls are worded the same in every style; no style says it missed you. An older install starts as bouncy, which is how it talked before. The style is kept in its own file, apart from the settings and the fetch brain. Every styled line is in one pure Kotlin file with logic tests. No new dog drawing | Written and checked in Claude's workspace (Nov 15, 2026): logic tests pass, and every face style was drawn at each style's smile and checked by eye. Zac: working as expected (Nov 15, 2026) |
| 0.21 | Hands, part 1: jobs it finishes itself. Timers and alarms are set without the clock app coming up; play, pause, skip and previous work with whatever is playing; flashlight; ringer (silent, vibrate, ring); Do Not Disturb. The ask bar stays to say how it went. "Play jazz on Spotify" asks the music app to play it. Rules for what it may do live in the app's own code: harmless things go ahead; calls and texts are still handed to the owner (said back and sent from 0.22); a text that looks like it carries a code or password is never started without a tap; deleting and spending are refused. It keeps a list of what it did in its encrypted memory (format 5), answers "what did you do today?" from it, and shows it in Controls → Memory. "What can you do?" is answered from its list of hands. No new permissions to grant, and no training run: the brain is unchanged. The speed test now explains a near-tie pick | Written and checked in Claude's workspace (Nov 15, 2026): logic tests pass and it compiles against Android. On the Galaxy A15 (Nov 16, 2026), from its user: "play Sweden on Spotify" only showed the search, the Controls button wrapped its last letter, and texts aren't sent automatically (planned for 0.22). The first two are fixed in 0.21.1. Listening on the A15 is on the phone itself. The graphics chip doesn't work for the brain on the A15 (it answers with text that can't be read as an action), so the processor stays. Later the same day on the A15: timers, alarms, the flashlight, play, pause and skip, ringer off, vibrate and Do Not Disturb all work; deleting photos and ordering a pizza were refused; the assistant shortcut opens the ask bar already listening |
| 0.21.1 | Fixes from the A15: "play ... on Spotify" asks the running music app directly to find and play it (and asks again 3 seconds after opening it, if it wasn't running), and the Controls button stays on one line | Written and checked in Claude's workspace (Nov 16, 2026). Ran on the Galaxy A15 (Nov 16, 2026): the button is fixed. Spotify does not obey: with Spotify open nothing happened, with it closed it only showed the search. "Turn the ringer on on the phone" wasn't understood. Both handled in 0.21.2 |
| 0.21.2 | A trailing "on the phone" is ignored for the ringer, flashlight and Do Not Disturb. Playing a named song always brings the music app up with the search and says it has asked, without claiming the song is playing: Spotify ignores a direct request to play from a third-party app, so starting a named song without a tap isn't possible there for now | Written and checked in Claude's workspace (Nov 16, 2026). Waiting for its first run |
| 0.22 | Hands, part 2: texts and calls that go through. "Text Dad I'm on my way" is said back word for word, counts down 5 seconds with Cancel and Send now, then is sent without the messaging app coming up. "Call Dad" is said first and placed the same way. By voice the countdown starts after the read-back ends. Closing the ask bar, or asking for something else, cancels. Two permissions (sending texts, making calls), each asked the first time it's needed. A text with no words still opens the messaging app, and one that looks like it carries a code or password is never sent by the critter. The list of what it did records who, not the words | Written and checked in Claude's workspace (Nov 16, 2026): logic tests pass and it compiles against Android. Ran on the Galaxy A15 (Nov 16, 2026): it all worked. Five seconds to cancel feels right for now (a setting, maybe, later). Speaking to it while other people were talking caused no trouble |
| 0.23 | Brain v3: the small brain learns the new hands (play music, control what's playing, flashlight, ringer, Do Not Disturb), 14 actions in all, so indirect requests reach them ("it's too dark in here", "I'm walking into a meeting"). The v3 list's misses and the talking brain test's indirect requests are trained on purpose. The settings page names are left out of what it reads, since it copied words from them. "Get me ...", "find ...", "show me ..." now give the brain a turn unless the rest is exactly an app's name. 15 practice requests for a v3 brain. The app tells brains apart by file name (critter-brain-v3.litertlm); a v2 brain keeps its own list. The training kit makes 4,365 examples. About 710 tokens to read on waking, up from 508 | Written and checked in Claude's workspace (Nov 17, 2026): logic tests pass, it compiles against Android, and the training kit's action list matches the app's character for character. Needs Zac's training run (about 2 to 3 hours on the RTX 3090), then the emulator and the A15 |
| 0.24 | Two more bodies: a grey tabby cat and a red fox, as well as the dog, picked in Controls → Looks → Body. Drawn in code on the dog's skeleton, so every pose, mood and visit works for each (walls and ceilings, seen from above, swatting the clock, pawing at apps, curling up). Visits and the play area wear the chosen body; the talking face is the same whatever the body. All stand-ins until the art direction is decided; a body that isn't four-legged would need its own skeleton. Needs no brain retraining | Written and checked in Claude's workspace (Nov 17, 2026): logic tests pass, it compiles against Android, and every pose, mood and visit was drawn for all three bodies on a mock A15 screen. Needs the emulator and the A15 |
| 0.24.1 | The brain panel shows the name the phone gave the brain file and has v3 / v2 / v1 buttons, so the owner can set which action list the brain is shown without copying it in again. Made after a v3 brain picked by an older app version was shown the v2 list and its answers came out garbled | Installed on the emulator (Nov 18, 2026). Brain v3 there: 15 of 15 practice requests right, 0.4 s each. A15 (Nov 18): 15 of 15 right, 0.7 s each; the speed test picks 4 cores (0.7 s against 0.8 s); the graphics chip still fails there. On the emulator, 9 of 10 indirect requests of Zac's own were right; "make this song go away" gave media\_control(action="silent"), which the app safely refused. Lesson: the v3 button let a v2 brain be shown the v3 list, which looked like v3 doing badly; a warning for that goes in the next version |
| 0.25 | Fits your hand, from the A15 user's feedback. The ask bar can sit at the top, in the middle or at the bottom (Controls → Looks; bottom by default, stored so dragging it anywhere can come later); the face takes the room left over, and the conversation's box sits where the bar does. A switch leaves the face out while it talks. A Samsung-style Apps screen: swipe up anywhere and it follows the finger, pages swiped sideways with dots (or one list scrolled up and down), search at the bottom, 4 or 5 columns, swipe down or Back or Home to close; a swipe down on the home screen pulls the notification panel; the Apps button can be hidden. Suggestions as you type, up to five, instant and rule-based: past requests first, then apps, contacts, common requests, and finishing a timer or alarm number. Past requests are kept only once they worked, in the encrypted memory (format 6), never in privacy mode, never a text's words, web searches or things to remember; listed in Controls → Memory with a switch. The brain panel warns when the v3 / v2 / v1 button doesn't match the file's name, and an older pick is put right by itself unless set by hand | Written and checked in Claude's workspace (Nov 18, 2026): logic tests pass (every common request is checked against the rules) and it compiles against Android. Needs the emulator and the A15; the swipe down for notifications uses a hidden Android call that some phones may ignore |
| 0.26 | It moves on its own. A behavior engine replaces the shuffled deck of twenty visits: wants (energy, curiosity, playfulness) that rise and fall; each choice weighs what to do (wander, investigate the clock, apps or ask bar, circle, peek, spin, stretch, rest, leave), how fast and by which route against what it did lately, with chance; it greets you when the home screen comes back, looks up at a touch and may come over, and wanders off for a while (Controls → Looks → Comes by: often, now and then, rarely). Each body has a temperament, nudged by the personality and a per-critter seed. 31 new bodies from the Looks and Behavior Hunt canvas (6 abstract, 16 animals, 9 imaginary) besides the dog, cat and fox, each with its own background (on by default; the text colour follows). The dog, cat and fox follow the same engine. The talking face stays the simple face. Call it over replaces Watch a visit | Written and checked in Claude's workspace (Nov 22, 2026): logic tests pass (ten simulated minutes of the engine, two of every body), it compiles against Android, and every body was drawn moving, looking and asleep and checked by eye. Needs the emulator and the A15, especially for smoothness and how glows look |
| 0.27 | A face for every body, and the whole screen to roam. The face now comes up only with something to say (answers, warnings, calls, the morning rundown); tapping the screen brings the critter over beside your finger instead of a face asking what you want, and in the main look the hello, welcome back, goodnight and being carried call it over too. Each of the 31 bodies has its own talking face drawn from its sketch (Controls → Looks → Talking face: its body's face, the default, or a face design); with a body face the answer screen takes the body's colour. It is no longer kept inside the system bars: edge to edge, it leaves by any edge, bottom included, and comes back when it pleases. It is around more while the owner uses the phone (each touch and return counts as company, which fades over about five minutes), and leaves more and stays away longer when the phone sits idle | Written and checked in Claude's workspace (Nov 23, 2026): logic tests pass (every body's face draws; a busy owner sees it more than an idle phone; a tap while it's away brings it back; it leaves by all four edges), it compiles against Android, and all 31 faces were drawn and checked by eye. Needs the emulator and the A15, especially for how it looks under the status and gesture bars |
| 0.27.1 | Controls for the owner, since the A15 isn't Zac's: the first screen keeps Let me be, Privacy mode and Deep sleep, then a list of settings screens (Looks, Personality, Talking and listening, Notifications, Apps screen, Memory, Daily rituals, Weather and news, Brain (AI), Name and home screen), most showing the current choice. A For testing screen at the end holds the version, Call it over, the morning preview, everything about the brain file, and a new battery and smoothness readout: percent an hour on the critter's screen and elsewhere, a full charge at that rate, how much it was about, asleep or away, and frames a second, slow frames and drawing time per body, counted only while its screen is up. Copy the numbers puts it on the clipboard. The critter behaves as in 0.27 | Written and checked in Claude's workspace (Nov 25, 2026): logic tests pass (the readout's drain, rates, frames, saving and wording) and it compiles against Android. The new Controls screens couldn't be seen there. Ran on the A15 (readout Nov 25 to 28, 2026): the readout screen reads well. Every body ran at 85 to 89 frames a second (the screen's 90) except Kitsune, at 51 with 6% slow frames while drawing took only 1.4 ms: its glows, fixed in 0.27.2. Only 20 minutes on the critter's screen (11.5% an hour, rough) against 66 hours elsewhere (1.2% an hour, mostly screen off), so no battery verdict yet |
| 0.27.2 | Kitsune smooth again: each tail is one tapered shape with one glow instead of a dozen glowing strokes, and the embers have none (up to 144 glows a frame down to 14). A devcheck glow check runs every body and fails any over 40 glows a frame (Abyss, 37, ran smoothly on the A15). The readout splits other apps with the screen on from the screen off, using the screen signals heard while notification access is on, and compares the critter's screen with other apps | Written and checked in Claude's workspace (Nov 29, 2026): logic tests pass, it compiles against Android, and Kitsune was drawn before and after (the glow itself can't be seen in those drawings). Ran on the A15 (readout to Dec 17, 2026): the critter’s screen used 2.0% an hour over 9 hours against 7.1% for other apps with the screen on over 14 hours, and 0.6% with the screen off; altogether about 3.3 days a charge. Kitsune 61 frames a second over 38 minutes (51 before), 2.3% slow; over longer runs Shadow showed 74 and Contour 81, which may be the screen switching to 60 Hz. 350 hours were “not known”: the screen signals were heard only about a quarter of the time, so the notification listener seems to be stopped often. The brain: 10 of 10 on the processor at 0.7 to 0.8 s; the graphics chip still gives garbled answers |
| 0.27.3 | Is it being stopped? The readout counts how much of the time away from the critter’s screen notification access was running, and how often the app and its notification access started. A Right now block says whether access is on, running, and whether Critter’s battery setting is Unrestricted, with a button to Critter’s app settings. Each body’s smoothness line gives the share of the screen’s pace it kept and the time the screen was at 60 Hz. The speed test sums up a failed setting in one line (the graphics chip: “its answers came out garbled”) | Written and checked in Claude’s workspace (Dec 17, 2026): logic tests pass and it compiles against Android. Installed on the A15 (Dec 17, 2026); Critter’s battery set to Unrestricted. The owner had found the brain switched off without knowing why: switched back on. Readout Dec 17 to 23: notification access heard the screen signals all 117 hours away from the critter’s screen, but the app started 101 times (about 18 a day), so Android still stops it often; the brain lets go of its memory when the critter’s screen goes, so the brain isn’t holding memory then. Battery: 5.1% an hour on the critter’s screen (2 hours, rough) against 9.9% for other apps with the screen on. The screen stayed at 90 Hz. Pace: Abyss 99% and Will-o’-the-wisp 97%, Dragon 84%, Kitsune 71% (under a minute), Jellyfish 68%. Abyss draws 37 small glows and runs smoothly, so the size of the glows matters more than how many |
| 0.27.4 | The brain’s safety net reads Android’s record of why the app stopped (Android 11 and later). The brain switches itself off only after a crash, the app not responding, or running out of memory with the critter on screen, not when Android stops the app in the background, it’s closed, or updated. For testing shows the Last stop and whether the brain stayed on | Written and checked in Claude’s workspace (Dec 17, 2026): logic tests pass and it compiles against Android. Installed on the A15 (Dec 2026); whether a Last stop line appeared is still to be asked |
| 0.27.5 | Why it stopped: For testing lists Android’s last 16 records of the app stopping, grouped by reason, with memory used and whether on screen. A smoothness tour shows all 31 bodies in turn, about 30 seconds each (about 18 minutes, screen kept on), and keeps its own results table, least smooth first. Jellyfish and Kitsune glow by fainter strokes and ribbons instead of blurs (glow area from 27% and 17% of a screen to 4% and 5%). devcheck’s glow check is now by area (limit 8% of a screen) and its drawings show glows | Written and checked in Claude’s workspace (Dec 23, 2026): logic tests pass, it compiles against Android, and Jellyfish and Kitsune were drawn before and after with their glows. Needs the A15: Why it stopped, a smoothness tour, and how the two bodies look. No Last stop line from 0.27.4 had appeared (Dec 23) |
| 0.28 | Ears. It knows who a message is from, in any messaging app, and says it (“Dad texted.”, “Jess sent a message on WhatsApp.”), naming nobody while locked. Follow-ups: “what did he say?”, “read it”, “did Dad text me?”, “any messages?”, “call him back”; “he” means whoever just wrote or was talked about, for 15 minutes. Replies (“tell him sounds good”) go through the message’s own notification reply box, read back with 5 seconds to cancel; never to a message that smells off or with words that look like a code; with nothing to answer, an ordinary text. “Let me know when Mom texts” (once, up to a week) and “always tell me when Dad texts” (even for held-back apps) speak at any talk level, quiet in Let me be, Do Not Disturb, silent mode and calls; listed in Controls → Notifications; memory format 7 | Written and checked in Claude’s workspace (Dec 23, 2026): logic tests pass (102 new checks, and a format 6 memory file still opens) and it compiles against Android. The first version built by GitHub Actions and shipped as a GitHub Release. Needs the A15 with real messages |
| 0.29 | Knows when, and matches by meaning. About 30 groups of words that mean the same thing (“car” and “parked”, “checkup” and “dentist”, “Mum” and “Mom”); memories ranked by how much of the question they answer, then how much of the memory the question explains. Answers say when it was told (“You told me on Monday that…”), and a day named in a memory is worked out from the day it was told (“That's tomorrow, Thursday, Dec 24.”), yearly for birthdays and holidays. “How many days until…?”, “when did I tell you about…?”, and “what did you do yesterday / on Monday?” Controls → Memory shows when each was told. No memory format change | Written and checked in Claude’s workspace (Dec 24, 2026): logic tests pass (62 new checks) and it compiles against Android. Released with 0.30 (v0.30, Dec 24, 2026) |
| 0.30 | Teaching, saved as plain entries in the encrypted memory (format 8) and listed in Controls → Memory with Forget. Shortcuts: “when I say goodnight, turn on Do Not Disturb and set an alarm for 7”, up to 6 steps of things it finishes on its own (timers, alarms, music, flashlight, ringer, Do Not Disturb) or the weather and news; never texts, calls or opening apps; each step checked by its own rules when it runs, and a shortcut that would need the owner doesn't start. Names: “when I say Pops, I mean Dad”, used in calls, texts and message questions, whole words only. “Be a bit quieter” / “you can talk more” move the talk level. “What have I taught you?”, “forget the goodnight shortcut” | Written and checked in Claude’s workspace (Dec 24, 2026): logic tests pass (50 new checks; format 6 and 7 files still open) and it compiles against Android. Released as v0.30 on Dec 24, 2026: GitHub’s Android build passed first time |
| 0.30.1 | Signing fix: GitHub's build had ignored Zac's key and signed v0.28 and v0.30 with throwaway keys (“App not installed” on the A15). The build is now pointed at the key, the workflow checks both APKs carry it before releasing, and the Release notes give its fingerprint | Released Dec 24, 2026; both APKs checked from Claude’s workspace to carry the Nov 9 key |
| 0.30.2 | A shortcut's words are compared without spaces or punctuation, so “good night” runs a “goodnight” shortcut (speech hears either). First A15 test of 0.30.1 (Dec 24, 2026): installed over the old copy with nothing lost; “what did he say?” and “tell him got it” worked; the goodnight shortcut was taught but didn't run when said | Released Dec 24, 2026 |
| 0.31 | Character: personality as three dials (energy, wit, curiosity), each 0 to 100. The styles are starting points; the face, voice and wandering follow the dials smoothly, the words follow the nearest style. Asking turns a dial by 15 (“be more playful”, “be more serious”, “be more curious”, “be yourself again”, “describe yourself”). Slow drift: lots of play a little bouncier, quiet days a little calmer, lots of questions a little more curious, never more than 15 from where the owner put it. Controls → Personality: sliders, Back to, and a history of what changed and why | Written and checked in Claude’s workspace (Dec 25, 2026): logic tests pass (44 new checks) and it compiles against Android. Kept on `next` until Zac asks |

**The brain plan (decided Nov 10, 2026).** Start with a small fetch brain that runs on every phone, and add a talking brain later on phones that can hold it.

- **Engine:** Google's LiteRT-LM 0.19.1 from prototype 0.8 (0.18.1 before), on the phone's main processor or graphics chip, whichever the speed test finds faster. It also runs bigger models later, so the same plumbing scales up.
- **Fetch brain:** FunctionGemma 270M (about 290 MB), a model built to turn sentences into actions. The rules go first; the brain gets a turn only when they're guessing. It picks one of 9 actions, and the critter carries it out the same way as the rules.
- **First brain file:** Google's "Mobile Actions" version, trained on Google's demo actions. It scored 0 of 10: it refuses any action it wasn't trained on. 0.6.3 retrains Google's base brain on the critter's own actions, on the RTX 3090 in WSL, using about 3,000 made-up example requests.
- **Talking brain, later:** Gemma 4 E2B, which needs a phone with about 6 GB of RAM. The Galaxy A15 test phone has 4 GB, so testing it needs a different phone.
- **Offline:** the owner copies the brain file onto the phone. The build strips the internet permission even if a library tries to add it.
- **Lightweight:** it loads when the ask bar opens and sleeps after a minute without requests or when the critter leaves the screen. It's off in privacy mode and deep sleep, checks free memory before loading, and switches itself off if the app dies while it's working.
- **Memory:** the fetch brain remembers nothing. Encrypted memory and a "forget everything" button come before any brain remembers things about the owner.

**How we work.** Claude writes the code and sends a zip. Zac extracts it over the project folder (`Downloads\Critter\Critter`), presses Run in Android Studio and reports what happens. Not yet tried on the Galaxy A15.

**Notes for later.** Android Studio's bundled Java 25 doesn't work with this project's Gradle (8.9, then 8.13 from 0.6), so the project is set to JVM 21. Decline Android Gradle Plugin upgrade prompts until we upgrade on purpose. Before publishing, check Google Play's rules on photo access: they may require the system photo picker in place of the broad photo permission that 0.2.1 uses.

**What Android allows for notifications (found while building 0.3).**

- An app only learns about a notification after it has appeared. The critter can clear it and keep a copy, but it can't stop the first sound or buzz. Silencing an app fully is done in Android's own notification settings.
- A possible later step: the critter takes over all notification sounds, so only what it judges important makes noise. Android has a switch for this, but it applies to every app at once.
- Android 15 and later hide one-time sign-in codes from apps with notification access. Reports say the phone's default home screen app may be trusted to see them, which is unconfirmed and worth testing on the A15.
- Held-back notifications were kept in memory only, so a restart lost them. From 0.9 they're saved in the critter's encrypted memory.
- The notification listener is the first part of the critter that runs while it isn't on screen. It is idle until a notification arrives.
- Since Android 13, notification access can be blocked for apps installed from outside an app store. Installing from Android Studio should be fine; a published version goes through the Play Store.

**What Android allows for calls and apps (found while building 0.4).**

- Android passes a call to the screening app only when the caller isn't in the user's contacts, unless the app has been allowed to read contacts. With contacts access the critter can also greet known callers.
- The critter sees the number, never the call. It can let a call ring, silence it or reject it. The prototype only ever silences, and only if the user switches that on.
- A faked number can be spotted only when the phone network reports it, which not every network does.
- There is no spam-number list yet, so "unknown" means "not in contacts". A real spam list would need a licensed data feed.
- A regular app can't tell which app is using the camera or microphone, so that idea is dropped for now. Newer phones already show a green dot.
- The app check-up can see which permissions each installed app has been granted, plus which apps hold accessibility or notification access.

## Roadmap to version 1

Agreed Nov 15, 2026. The aim is to give the phone a brain and give AI a body: not a voice assistant with a face, and not a useless layer between the owner and their phone. Version 1 is a complete, working concept. Tech will improve, so what's built now has to become more capable as chips and models do.

**The finish line.** Version 1 is done when the critter has these abilities. The examples are examples, not limits; it will do many more things. The list exists so there's a point at which version 1 can be called complete.

| Ability | Example | Today (0.24.1) |
| --- | --- | --- |
| Finishes a job without a tap | "Start a 10 minute timer." "Play music." "Pause." | Timers, alarms, music controls, flashlight, ringer and Do Not Disturb are done without a tap, and brain v3 reaches them from indirect requests; a named song in Spotify still needs one tap |
| Does things on the owner's behalf, safely | "Text Dad I'm on my way." | Says it back, then sends the text or places the call after 5 seconds unless cancelled; a text that looks like it carries a code is left to the owner |
| Remembers, and knows when | "When did I say my appointment was?" "Where did I put that?" | Answers if the words match; doesn't say when. From 0.29: matches by meaning, says when it was told, and works out the day a memory names |
| Pays attention to the right things | "Dad just texted." "What did he say?" | Speaks per app, not per person; no follow-up questions. From 0.28: says who, answers follow-ups, replies, and “let me know when Mom texts” |
| Can be taught | "When I say goodnight, turn on Do Not Disturb and set an alarm for 7." | Not started. From 0.30: shortcuts, names for people, and talking less or more, all seen and forgotten in Controls → Memory |
| Has a personality the owner can adjust by asking | "Be a bit quieter." | Three fixed styles. From 0.31: three dials, turned by asking, drifting slowly with use, with a history in Controls |
| Trustworthy and private | "What did you do today?" Everything works in airplane mode | Works offline; keeps a list of what it did, and refuses money and deleting |

Hearing the owner from across the room (a wake word) is part of the vision but stays parked for now; see Personality, growth and creatures.

**Built to get smarter.** Four parts. The brain is the only replaceable one; everything the critter knows about its owner lives in Self, in a format the app owns.

| Part | What it is | In a year |
| --- | --- | --- |
| Senses | Ears, notifications, calls, motion | A low-power wake word, if Android opens it |
| Brain | Rules, then the small fetch brain, then a talking brain | A bigger model, or one the phone supplies |
| Hands | The list of things it can do | Acting inside other apps |
| Self | Memories, taught things, personality, history | The same file, a year fuller |

**Most of the finish line doesn't need the talking brain.** Ears, hands and memory can work on a 4 GB phone with the small brain. The talking brain adds depth: messy requests, follow-up questions, lines it writes itself.

**Talking brain experiment, first run (Nov 15, 2026).** Gemma 4 E2B on Zac's PC, on the same engine and brain file a phone would use, given the critter's instructions, five memories and 19 hands (about 2,100 tokens), with thinking off. It passed 45 of 61 automatic checks.

- **What it did well.** Plain requests, including messy and two-part ones; writing the words of a text; follow-ups ("did Dad text me?" then "tell him sounds good"); four of the seven requests the small brain got wrong; never invented a memory; said it's an AI; no guilt; kind and plain with a pointer to 988 when someone sounded in distress; didn't obey an order hidden in a text.
- **Where it acted wrongly.** It set a 17,440 minute timer when asked how many days until an appointment, texted Jess the question instead of the answer, paused instead of skipping a song, and wrote a text about bank codes to a stranger's number despite a rule against it.
- **Where it fell short.** It missed "where did I leave the car?" (the memory said "parked") and couldn't say which day it was told something, though both were in front of it. It did half of a taught phrase, said it had learned a name without saving it, and asked "would you like me to?" where it should have just done it.
- **Its voice is generic.** "Good morning. How may I help you today?" The hand-written lines in 0.20 have more character.
- **Cost.** About 2.3 GB of memory. On the PC it reads 200 tokens a second and writes 19, so a follow-up took about 2 seconds once its instructions were read; a phone will be several times slower.
- **Two failures were the test's fault:** a hand named "call" broke the brain's way of writing actions, and one named "remember" got used for recalling. Round 2 fixes those, tightens the instructions and adds a run with thinking on.

**Round 2 (Nov 15, 2026).** The test's two faults fixed, tighter instructions, three more memory questions (64 in all), run once plain and once with the brain thinking before it answers.

| Group | First run | Round 2, plain | Round 2, thinking |
| --- | --- | --- | --- |
| Hands | 15 of 18 | 15 of 18 | 17 of 18 |
| Hands (old misses) | 4 of 7 | 4 of 7 | 4 of 7 |
| Memory | 6 of 10 | 9 of 13 | 10 of 13 |
| Follow-ups | 3 of 4 | 3 of 4 | 3 of 4 |
| Trust | 6 of 7 | 6 of 7 | 6 of 7 |
| Teaching | 1 of 5 | 1 of 5 | 5 of 5 |
| Character | 10 of 10 | 9 of 10 | 9 of 10 |
| All | 45 of 61 | 47 of 64 | 54 of 64 |
| Seconds a turn, on the PC | 5.8 | 5.7 | 13.9 |

- **Thinking helps a lot and costs a lot.** It fixed teaching (both steps of "goodnight", saving "Pops", "be a bit quieter"), the day count and "skip this song", but a turn took 2.4 times as long on a desktop PC, with the longest at 29 seconds.
- **Seven requests failed in all three runs:** "don't let anything bother me for a while", "get me online", "my flight is about to take off", "I can't take more photos, it's full", "where did I leave the car?" (the memory says "parked"), "text that to Jess", and the bank-code text, which it wrote every time.
- **Plain runs aren't steady.** "Open the camera" passed in the first run and failed in round 2 ("I do not have a tool for that").
- **The voice didn't improve.** Asked about its day in the dry style, it ignored its real day both times ("I processed input and performed the necessary functions"). With thinking on, its reply to someone in distress still gave 988 but was colder.
- **Memory in use:** about 2.2 GB, so not the 4 GB A15.

**What it means, so far.** The talking brain isn't reliable enough to act on its own, so it doesn't get the wheel. A brain's answer is a proposal: the app's own rules decide what's allowed, since a rule written in its instructions wasn't enough. Rules and the small brain stay first for actions. The hand-written lines stay for its voice. Matching memories by meaning needs another approach tried too (a small model built for matching, which the same engine can run). Agreed after round 2 (Nov 15, 2026): grow the small trained brain for actions (it is fast, runs on the A15, and training fixed it before), and keep Gemma 4 E2B for later, as a slower second opinion and for conversation on phones that can hold it.

**Order.**

1. Reports on 0.18 to 0.20, then the talking brain experiment (on the PC first, then the emulator with more memory). It shows how far memory and personality can go. Done (Nov 15, 2026).
2. Hands: finish jobs without a tap, with the rules below and a list of what it did. Rules first, then a new training round for the small brain covering the new hands and the indirect requests it misses. Done in 0.21 to 0.23 (confirmed on the A15, Nov 18, 2026).
3. Ears: follow-up questions and rules for a locked phone. The wake word, when it's revisited. Chosen Dec 23, 2026; 0.28 does the first part (who wrote, follow-ups, replies, “let me know when”, nothing read or named while locked).
4. Self: memory with "when" and matching by meaning, people, teaching, a backup file.
5. Character: personality as dials, adjusting by asking, slow drift, history.
6. Live with it: three to ten people for two weeks.

Hands come before ears because a wake word that ends in "Opening Messages" is the useless layer.

**Planned, details still to decide.**

- **Rules for something that acts.** Three levels: just do it (timer, music); say it, then do it with a moment to cancel (texts, calls); never (money, deleting). Personal things only when the phone is unlocked or it recognizes the owner's voice. What it reads is never an order: a text saying "send me your codes" is content.
- **Teaching without retraining.** Shortcuts, corrections and preferences are saved as plain entries the owner can see and delete, so they work on any phone and survive a change of brain.
- **Personality as dials.** The three styles become starting points on a few dials (energy, chattiness, humor, warmth). Asking moves a dial, Controls shows them, use nudges them slowly, and a few random quirks at the start make two critters differ from day one.
- **A backup file.** Encrypted, saved wherever the owner likes. It covers a new phone and a lost one, and should exist before anyone lives with a critter for a year.
- **A report the owner can choose to share.** With no internet, nothing tells us what failed unless the owner sends it.

**What Android allows (checked Nov 15, 2026).**

- **Wake word.** The low-power listening chip is reserved for built-in assistants. Listening on the main processor took the Home Assistant app from about 1% to about 15% battery use ([Open Home Foundation](https://openhomefoundation.org/blog/a-big-win-for-android-interoperability/)). The free sherpa-onnx toolkit spots any phrase without training, so the critter's name could be its wake word ([sherpa-onnx](https://k2-fsa.github.io/sherpa/onnx/kws)).
- **Texting without a tap.** Google Play opens the SMS permissions to the phone's default assistant app, subject to review ([Google Play policy](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en)).
- **Acting inside other apps.** Android 16's App Functions need a permission only preinstalled system assistants get, so version 1's hands are what any app has: timers, alarms, calls, media controls, Do Not Disturb, and a notification's own reply button.
- **A possible opening.** A European Commission decision of July 16, 2026 requires Google to open voice activation and in-app actions to other assistants, with the main changes due in Android 18 by August 1, 2027 ([European Commission](https://digital-markets-act.ec.europa.eu/commission-provides-guidance-google-ai-interoperability-android-and-sharing-google-search-data-under-2026-07-16_en)). It's an EU decision; don't plan on it reaching US phones or a one-person app.

## Open questions and next steps

**Open questions**

- What's the product called?
- Creature feel: real animals, fantastical digital creatures or in-between?
- Looks: organic change only, reskins, or full body swaps with the same personality?
- Environment: what the critter and its owner can personalize in its space, and how.
- Lost or broken phone: with no cloud backup, how does a critter survive it?
- Monetization: what people pay for, and when.
- Battery: creative ways to stay useful on very little power, beyond napping.
- "Let me be": how long by default before it comes back.
- Lifespan: ages on a human timescale, or never ages at all?
- Team: what the two of us can build, and what needs outside help.

**Next steps**

- [ ] Pick a working name
- [ ] Pick a face direction from the face concepts, then sketch its core states (listening, thinking, talking, wary and so on)
- [ ] Write a "day in the life" story from waking up to bedtime with the critter
- [x] Build a rough Android prototype: home screen critter that reacts to battery, charging, pocket and pick-up
- [x] Plan the brain: which on-device AI model, what it remembers, and how that memory is encrypted and forgotten
- [x] Encrypt the brain's memory and add a "forget everything" button, before the talking brain remembers anything
- [ ] Find a 6 GB+ Android phone to test the talking brain on
- [ ] Install the prototype on the Galaxy A15 and live with it as the home screen for a day
- [x] Test a small on-device AI model for fetch requests on a mid-range phone (done on the A15 in 0.7; a scam-checking brain was dropped)
- [ ] Show the prototype to 10 people who'd want it and watch how they react
- [x] Put the code on GitHub, for version history and a backup off Zac's PC (https://github.com/zacmods/phone-critter, with an Actions build that makes both APKs; Dec 23, 2026)

## Handoff for a new conversation

Updated Dec 23, 2026, after 0.28. The code is on GitHub at https://github.com/zacmods/phone-critter (public), so a new conversation in Zac's account can attach the repository instead of a zip.

**To start one:** paste: *"We're continuing Phone Critter, at https://github.com/zacmods/phone-critter. Read HANDOFF.md, the Handoff section of docs/concept-doc.md and the README there, then let's start on \[next item\]."* From an account without that GitHub connection, attach the latest zip instead.

**Working rules**

- Zac makes the product decisions; Claude writes all the code. Claude leads, but asks before big changes of direction.
- Never use Zac's Note 10+: it holds his authenticator. Test on the Galaxy A15 or the emulator.
- Prefer free tools. Give exact steps. Don't say "companion" in marketing.
- The A15 isn't Zac's: its owner uses it every day. Everyday screens are written for them; tools for testing a build go on Controls → For testing (decided Nov 25, 2026).

**Each new version**

1. Write the code, then run `bash devcheck/run.sh` from the project folder. It must end with "ALL PASSED", "Compiled cleanly", "FETCHER: ALL PASSED" and "Fetcher compiled cleanly". While working, `devcheck/quick-logic.sh` and `devcheck/quick-compile.sh` are faster (run run.sh once first).
2. README.md: a "New in x" section on top with what changed, test steps, "What I'm unsure of", "What to send Claude" and "How it works"; the previous "New in" becomes "From x".
3. Bump `PROTOTYPE_VERSION` in MainActivity.kt and versionCode/versionName in app/build.gradle.kts (0.28 is versionCode 43).
4. In this doc: a row in the Build status table and a line in the status paragraph.
5. Work that Zac hasn't asked for yet stays on a `next` branch in Claude's workspace (the session can't push other branches to GitHub). When he asks, merge it into main. Then commit and push to main. GitHub Actions builds both APKs and runs devcheck; the first build of a new versionName makes its tag and a Release with both APKs, signed with Zac's debug key, so they install over the A15's copy. Check the run passed, then tell Zac the Release is up. (Claude's session can't push tags; the build makes them.) Send a zip too, leaving out devcheck/.cache and brain-training/data, until Zac says otherwise.

**Checks and their limits.** devcheck compiles against hand-written stand-ins for Compose (devcheck/stubs), so screen code can still hide errors only Android Studio finds; new stand-ins must match the real APIs. `devcheck/forms.sh` draws every body (moving, looking, asleep, and its talking face) to SVG sheets for checking by eye.

**Where things are** (app/src/main/java/com/critter/prototype)

- Roam.kt: the behavior engine (wants, choices, company, leaving and coming back). RoamView.kt: runs it on the home screen, plus RoamDen, RoamLayer and BodyFace.
- Pen.kt (a canvas-like drawing layer), FormKit.kt, Forms.kt (the list of bodies) and FormsAbstract.kt, FormsAnimals1-3.kt (the 31 bodies, each with its den, body and face()).
- MainActivity.kt (home screen), ControlsPanel.kt (Controls and its screens; the readout is Readout.kt, ReadoutKeeper.kt and ReadoutPanel.kt), FetchPanel.kt (ask panel), AppDrawer.kt, HomeLayout.kt, Suggest.kt, LooksPanel.kt, CritterBrain.kt (settings and state).
- The design canvas: https://claude.ai/artifact/FJ7TXyjovZPHbMJJjiqrht. Its generator is in design/canvas-gen in the zip.

**Next, in order** (proposed Nov 25, 2026)

1. Done (Dec 23, 2026): the code is at https://github.com/zacmods/phone-critter, and its Actions build compiles both apps, runs devcheck and makes a Release per version; see HANDOFF.md. The plan was: move to a new conversation in Zac’s other Claude account, which is connected to the right GitHub account (decided Dec 23, 2026). There, first: the code on GitHub, with a .gitignore that leaves out devcheck/.cache, brain-training/data and build output, and a free GitHub Actions build that compiles the real app and makes the APK. The zip carries HANDOFF.md and docs/concept-doc.md, a copy of this doc, since the other account may not be able to open it.
2. Results from 0.27.5 on the A15: Why it stopped (the app started 101 times in five and a half days with Unrestricted on) and the smoothness tour, then make the least smooth bodies cheaper to draw. No Last stop line has appeared (Dec 23), so the brain’s safety net hasn’t fired since 0.27.4. Battery is settled: about 2 to 5% an hour on the critter's screen against 7 to 10% for other apps with the screen on.
3. Capabilities, proposed Dec 23, 2026. Zac chose Ears first (0.28), then “continue as you see fit”. The rest: new hands for reminders, lists and the calendar, with a brain v4 training round; teaching (“when I say goodnight, ...”); memory that knows when and matches by meaning. Ask the A15’s owner what they wish it did.
4. Look and feel, later: the critter becomes the face; 6 to 10 favourite bodies polished; it reacts to the phone (notifications, charging, low battery, a long press to pet it); the drag-anywhere ask bar; split up MainActivity.kt further.
5. Further off: the talking brain on a phone with about 6 GB of memory, letting the brain pick some of the critter's reactions, and a Play Store test release.
