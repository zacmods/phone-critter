# Critter: Visual Direction

Nov 11, 2026 · @Zac

## Where we've landed

Critter is the phone itself, given a mind and a personality. The screen is the shared surface where the owner and the critter meet, and the critter's default look is a simple face.

Decisions so far:

- **No care, neglect or guilt mechanics.** It never needs feeding, cleaning or attention. "Dead" means a flat battery, as with any phone.
- **The phone is the body.** Its sensors are its senses. Battery, heat and storage are its real condition.
- **The screen is a shared surface, not a window into another world.** The space behind it is inside the AI, and it can look like anything.
- **The face is its true self and default form.** Every other form is theater for the owner.
- **A face when it's talking with you.** When it isn't, it can take a body, wander and change size.
- **The face appears to interact (decided Nov 11, 2026).** It shows up for listening, thinking, talking and reacting. It isn't a fixture sitting on the home screen looking forward all day.
- **Two looks, the owner's choice (decided Nov 12, 2026).** The main look, and the default: the critter is the phone and can be anything, anywhere inside it, with the screen as the meeting place. Its face is the critter wearing no avatar, in any of nine animated styles (Dots, Lantern, Glass, Waveform, Ripple, Pixel, Ink, Shadow, Paper cut; see the Faces in motion board on the face concepts canvas). Between conversations it now and then visits in a chosen body (the dog, so far). The play area: the classic pet setup, like today's dog, with the ground at the bottom. In both looks, a conversation is with the face. Lots of personalization in the final product.
- **Just a face, and it takes the screen (decided Nov 12, 2026).** No head and no box around it. When it talks, the screen turns the face's colour, the clock fades, and the face fills the screen; afterwards the home screen comes back. The other elements vary by owner, so they make way rather than the face fitting around them, but the bottom set (pile, pinned apps, ask bar, buttons) stays so the phone is never off limits. In the main look, small bumps and pickups don't bring the face up, but a real swing ("Wheee!") and a walk ("Are we going for a walk?") do; ordinary notifications go quietly to the pile.
- **Visits (decided Nov 12, 2026).** Between conversations the critter now and then wanders through its space in its body, near or far, does something for a few seconds and leaves. The body is the owner's choice of form; the dog is the only one so far. The face doesn't roam on its own. How often it visits will become an owner setting, and may later follow what else is going on (how much the phone is being used, for example). From 0.19 (Nov 13, 2026) there's no floor in the main look: "down" is wherever the critter wants it. It walks the floor at any height, the walls and the ceiling, runs across seen from straight above, peeks in from the edges, and now and then plays with what's on the screen (swatting the clock, pawing at a pinned app, popping up from behind the apps). Twenty kinds of visit, dealt like a shuffled deck so none repeats until all have come. It's drawn in front of the clock and apps only while it plays with them, and touches always go through.
- **The talking face could match the body (an owner choice, later).** With a dog body, the face could be a dog face, or stay one of the simple faces. Zac prefers the simple faces, so it's a Looks setting, not a default.
- **The space follows its own rules.** Real gravity and shaking are things the critter feels, not things that knock its world over.
- **A library of forms by several artists,** from cute to dark, all meeting a shared core.
- **The owner chooses** whether the critter keeps one form or changes between them.
- **No drawing over other apps** if it can be avoided, and only lightly if ever.
- **The classic pet look** (a dog in a backyard) is one preset of this design, not a separate product.

## The core idea

Critter isn't a pet that lives in the phone; it is the phone, given a mind. It has no arms or legs, but it has more senses than a person and a small brain of its own that runs on the device.

The screen is where the owner and the critter meet. What appears there is the critter choosing how to show itself: what shape, how big, where, and what space around it.

Three consequences:

- **Size and position are choices, not distance.** It's small because it's staying out of the way, or because it feels like it. It's big because it has something to say.
- **The space is within.** No walls are needed. A room, a backyard, a void or nothing at all are all valid, and the depth runs from flat to deep.
- **Honesty is the product.** Owners know it's an AI in an avatar. Being upfront about that is what makes it trustworthy enough to run their phone.

The goal behind all of it: less staring at the screen, more talking to the phone to get things done.

## The face

**Update (Nov 11, 2026).** The face appears when the critter interacts with the owner, and goes when it's done. Its key states are now listening, thinking and talking, since talking to the phone is the main way in. Sixteen widely different concepts are on the face concepts canvas (https://claude.ai/artifact/9wg97cMJ4ZGgyKjNEQebpT); Zac is choosing a direction and looking elsewhere for inspiration too. The first small appearance of a face is the wary icon on the critter's warnings (0.13).

The face is the critter's true self, and the most natural form for an AI: only eyes and a mouth, free to move anywhere on the screen, in the spirit of Face from Nick Jr. Every other form is a costume over it.

Why the face leads:

- Everyone reads faces instantly. Two eyes and a mouth carry more feeling per pixel than anything else.
- It reads at every size, from full screen down to two dots and a line in a notification.
- It fits talking to your phone. You look at a creature; you talk to a face.
- It's cheap to draw and light on battery, so it works on budget phones.

How the face and forms work together:

- **Talking with you:** the face. The mouth moves with its voice, and the eyes glance at whatever it's talking about.
- **Not talking:** it can take a body, wander, change size, or fade back.
- **Changing form:** the old form dissolves into the face, and the face becomes the new form.
- **Low battery, budget phones, or owners who want no creature:** the face alone.

The risk to design around: big eyes on the home screen all day can feel like being watched, which is poison for a privacy product.

- At rest the eyes are soft, half-closed or looking at something else.
- It looks straight at you only when you engage, and settles back when you're using the phone.
- Keep it abstract: no nose, no realistic eyes, nothing that resembles a real person.

## Forms and the bestiary

Forms are theater for the owner: the critter underneath never changes, only how it appears. The library should cover every taste, from cartoon and realistic dogs to dragons, invented fantasy creatures, and sleek dark things that like the shadows.

Design rules for forms:

- **Simple over detailed.** Stylized, generic shapes hold up at small sizes, animate well and age well. Detailed realism is expensive and looks wrong when small; it can come later as a premium option.
- **Not human-like.** Detailed, human-inspired cartoon animals tend to resemble real people.
- **Scary is welcome, aimed outward.** A dark form's menace points at the world; its loyalty always shows toward the owner. A shadowy guard that growls at scam calls fits the product well.
- **Original only.** Creatures in a Pokémon-like spirit are fine. Lookalikes of existing characters are not.

The core every form must meet, which is the spec handed to artists:

- **States:** content, paying attention, listening, thinking, talking, happy, alert, wary, didn't understand, done, charging, low battery, asleep, giving you space, private, off.
- **Anchor points:** where speech comes from, where fetched things are held, where it's looking, and a face area that shows attention.
- **Readability:** every state recognizable at 48dp and at full screen. Test: can you tell wary from happy by the outline alone?
- **Movement:** an arrival, a departure, an idle loop and reactions, each in the form's own style (it trots, lands or fades in) but on shared timing.
- **The face mapping:** every form can make the face's expressions, so it can dissolve into and out of the face.

Several artists will contribute, each working with us to fit their designs to the core. The face is the reference every artist designs against.

## The den

The den is the space around the critter, and it lives inside the AI. It shows the critter's inner state rather than being scenery: the character tells you what it's doing, and the den tells you how it is.

- **State made visible:** the light warms while charging and dims when it's tired. The den goes still and focused while it thinks, takes on an edge when something seems off, and quiets in privacy mode.
- **Depth is a setting:** from completely flat to deep. The owner and the critter both shape it, within reason.
- **Minimal by default:** a hint of a space, such as light, a surface and maybe one or two things it owns. A full room or backyard is an option.
- **Its own physics:** the world doesn't feel the phone; the critter does. Shaking, tilting and being carried are sensations the critter reacts to in character. Its lamp never falls over unless it wants it to.
- **No walls required:** a void, a room, a garden or nothing at all.
- **Never in the way:** the clock, apps and ask bar always stay readable on top of it.

## Senses and trust signals

Every sensor is a real sense, and the owner can always see when one is in use.

| Part of the phone | What it is to the critter | How it shows |
| --- | --- | --- |
| Microphone | Ears | A listening signal, only while it's actually listening |
| Cameras, front and back | Eyes | A looking signal, only while the critter is using a camera |
| Contacts and photos | Things it may look at for you | A looking signal while it reads them |
| Notifications | What it brings you | It notices each arrival; a "smells off" warning for scams |
| Accelerometer | Feeling itself moved | Reacting to being shaken, carried or set down |
| Battery and charging | Energy, and eating | The den's light and its energy level |
| Heat | Exertion | Getting warm, slowing down |
| Light sensor | The light in the room | Squinting, getting drowsy in the dark |
| Speaker | Voice | The mouth moving |
| Vibration | Touch it gives back | A short pattern per mood |

Trust signals never change with the form. Microphone on, camera on, reading notifications and privacy mode look the same on every form, ideally as a mark outside the character. A paid form must never make it harder to tell what the critter is doing.

Privacy mode, which in 0.6.3 is paws over its eyes, becomes all its senses visibly closing at once. The critter can only show its own use of the camera and microphone; Android's own indicators cover other apps.

## Behavior and presence

Responsiveness makes it feel alive more than art does: it notices you, then gets out of the way.

- **Instant reaction:** it looks up the moment a finger touches the screen, and responds to a tap within a frame or two.
- **Then it settles:** no repeated bids for attention. Clippy is the warning: a well-drawn character that interrupts is a pest.
- **Size means importance:** big and centered when it has something to say, small in a corner while you work, absent when nothing needs it.
- **Big reactions are rare:** saved for things that matter, such as a scam call or an important message.
- **Calm when the owner is busy:** it follows Do Not Disturb, quiets during calls and media, and respects the phone's reduce-motion setting.
- **It shows its thinking:** a thinking look while the brain works, and an honest "huh?" when it doesn't understand.
- **Its jobs are visible acts:** fetching hands you the app, brought things gather where you can see them, and the guard stands between you and a bad caller.

## Voice, sound and touch

Talking is meant to be the main way in, so how the critter talks shapes its character as much as how it looks.

- **Its writing voice comes first.** Its short lines (bringing something, warning, misunderstanding) are its personality. Personality style (calm, bouncy, spooky) changes the wording, never the facts.
- **A spoken voice.** From 0.14 it uses the phone's own text-to-speech, preferring an offline voice. A voice of its own comes later, picked separately from the form. On-device speech keeps the no-internet promise; cloud voices would break it.
- **Listening on the device.** From 0.15 the critter listens on the phone itself where the phone can (Android 12 and later, on many phones). Where it can't, the phone's speech service is used only after the owner says yes, because it may send audio to Google.
- **Haptics:** an optional short pattern per mood, such as a light double tap for joy and a low rumble for wary.
- **Sound:** off by default; quiet and short when on.
- **Touch:** tap, stroke, long-press and drag each mean something, and each form responds in its own way.

## Beyond the home screen

Away from its home, the critter appears as its face or a small mark, never its whole body, and only in Android's own places.

- **Notifications:** its announcements and call verdicts carry its face.
- **Widget and quick-settings tile:** a small face that opens the ask bar.
- **Lock screen and always-on display:** worth exploring, for example a sleeping face that wakes when it has something.
- **Over other apps:** avoided. If ever used, it's light, brief and only switched on by the owner. Google Play reviews this permission closely.
- **Moving to a new phone:** the critter moves with its owner, but only through a transfer the owner starts. It stays out of cloud backups.
- **"Dead" means battery dead,** as with any phone. It wakes when the phone does.

## Who decides what

Anything that affects trust or usability is ours to decide. Anything that's taste belongs to the owner.

| Decided by us | Up to the owner |
| --- | --- |
| The face as its true self and default | Which form, from the bestiary |
| The core states every form must show | Whether it keeps one form or changes between them |
| How trust signals look | Colors and small appearance details |
| Response timing and calm behavior | How deep and furnished the den is |
| Never covering the clock, apps or ask bar | Its name |
| The battery budget for each form | Personality style: calm or bouncy, sweet or spooky |
| Honest, loyal, never pushy | Its voice, once it has one |
| No care or guilt mechanics | Whether it grows or slowly changes over time |

Defaults still matter most: an owner who never opens settings should get the best version of Critter.

## Words

A working vocabulary. Nothing here is final, and the product name needs a trademark search before launch.

| Thing | Word | Notes |
| --- | --- | --- |
| The being | critter | Decided, unless something better comes along |
| A look it can take | form | Decided |
| The space it shows | den | Decided |
| The screen as meeting place | shared surface | Decided; the formal term |
| The screen, in everyday talk | the glass | Decided; "meet me at the glass" |
| Its default look | the face | Working; also "true face" |
| Changing between forms | shifting | Working; also "morphing" |
| The library of forms | library | Working; also "bestiary", "menagerie" |
| What kind of being it is | sprite | Maybe; also "familiar" |

The app and the being don't have to share a name. The being can stay a critter even if the app is called something else.

### What it is, at four levels

Each word should claim only what's true, so it helps to keep these separate.

| Level | Word | How it's used |
| --- | --- | --- |
| What it is, technically | an AI agent that runs on the phone | The plain line for the store listing and welcome screen: "Critter is an AI that runs on your phone." |
| What kind of product it is | between an AI assistant and an AI companion | Internal positioning; avoid "companion" in marketing (see below) |
| What it is in its own story | sprite (maybe) | A playful description. Its computing meaning, a character drawn on a screen, is literally true. "Phone sprite" is worth testing. |
| Its name | Critter | The product and the being |

An AI agent, in the textbook sense, senses its surroundings and acts on them. The research term for an AI that talks through a face or body is "embodied conversational agent". There's no settled everyday word for a phone and an AI joined into one personality. Don't force one yet; listen for what users start calling it.

### Careful with "companion"

"Companion" is now a legal term. California's SB 243 regulates "companion chatbots": AI systems with human-like responses that can meet a user's social needs, have human-like features, and sustain a relationship across many conversations. It took effect on January 1, 2026, and requires notices to users and protocols for users in crisis. New York has a similar law. ([FPF](https://fpf.org/blog/understanding-the-new-wave-of-chatbot-legislation-california-sb-243-and-beyond/), [Daily Journal](https://dailyjournal.com/articles/389118-sb-243-new-safety-rules-for-ai-companion-chatbots), [Gunderson Dettmer](https://www.gunder.com/en/news-insights/insights/client-insight-california-sb-243-new-compliance-requirements-for-operators-of-ai-companion-chatbots))

- The law excludes bots used only as productivity tools or technical assistance. Today's Critter, which remembers nothing between requests, may fall outside it.
- A critter with lasting memory and personality, and evening conversations, moves toward the definition whatever it's called.
- Calling it a "companion" in marketing makes the case for the regulators.
- Get a legal review before launch. These notes are not legal advice.

## Other things to consider

These weren't covered above, but each one will shape the visual direction.

**Animation format.** Today's dog is drawn by hand in code, which won't scale to many artists. Pick a format before building a second form.

- **Rive:** vector animation with state machines whose inputs map onto the core states. A good fit for stylized forms.
- **Lottie:** simpler and widely used, but it plays clips, so the state logic would live in the app.
- **3D models (glTF) with a shared animation set:** needed for realistic forms and deep dens. Heavier on battery and more work per form.

**Battery and phone range.** The critter is on screen whenever the home screen is. Set a frame-rate and battery budget for each form and test on low-end phones like the Galaxy A15. Sleep states should draw at a very low frame rate, as 0.6.3 already does.

**Accessibility.** Each core state needs a spoken TalkBack description that's the same for every form. Trust signals can't rely on color alone. Large text and reduce-motion settings must still work.

**Attachment and selling.** People will get attached, so never use that to sell. That means no sad critter when you don't buy a form, no countdown pressure, and nothing locked behind streaks. Clear prices protect the trust the product runs on.

**Artists and rights.** Contributors need the core spec, a review process and clear terms: who owns each design, the revenue share, and what happens if an artist leaves. Settle these before the first outside form.

**Store rating and review.** Dark or scary forms may affect the age rating, so they may need to be optional downloads. The launcher, notification access and call screening already draw Google Play review.

**Brand.** The app icon, store listing and marketing need a look that isn't any one owner's form. The face is a natural candidate.

**Wide screens.** On landscape, tablets and foldables, the face and den should rearrange rather than stretch.

**Kids.** If children are an intended audience, that changes data rules, the store category and which forms show by default.

## Growing up

Critter will get smarter as phones and on-device AI improve, and it should. The goal is a new, modern phone experience with less screen time, not more engagement. What changes as it grows is mostly how much it remembers, and that's where the design work is.

### Its role

- **A separate voice that knows you well and is entirely on your side.** Not the owner's inner self: a voice presented as you gets trusted like your own thoughts, mistakes included, and is harder to step back from.
- **Closer to a diary that remembers and talks back** than a friend or a second you.
- **Good conversation is welcome.** An evening's talk is fine; it isn't something it encourages as a habit.

### Memory

- Stays on the phone, never in the cloud.
- Visible: "What do you remember about me?" always gets a real answer, with ways to edit or delete any of it.
- Privacy mode means "don't remember this" as well as "don't look".
- Nothing personal is spoken or shown until the owner has unlocked the phone. Borrowed, stolen or checked phones must not leak.

### Who it is, separate from its brain

- Memory and personality are stored in a format the app owns, separate from the AI model. A better brain can be swapped in without the critter forgetting who it is or who you are.
- The same critter runs on budget and flagship phones, at different levels of cleverness.

### Personality

- It adapts to the owner's humor and style, but never has needs. Missing you or getting lonely would be a guilt mechanic in disguise.
- Changes in its personality are visible and can be reset.
- **First version, built in 0.20 (Nov 15, 2026):** the owner picks a starting style, **calm**, **bouncy** or **dry**, on the welcome screen or in Controls → Personality. It sets its wording, how fast its face moves and how much it smiles, how its voice sounds, and which visits it favours. Warnings and the controls are worded the same in every style, and no style says it missed you. Dry is wry about itself and the situation, never about the owner. Slow drift with use, and the reset, come later.
- **Two more bodies, also stand-ins (Nov 17, 2026):** a grey tabby cat and a red fox, drawn in code on the dog's skeleton so every pose and visit works for each. The owner picks one in Controls → Looks; the talking face is the same whatever the body.
- **The dog is a stand-in (decided Nov 15, 2026).** It could become one of the avatars, depending on the art direction, which is undecided. No more work on the dog itself; only what the general critter needs. The 0.19 visits were that: the critter had to be able to roam freely, and the movements are data either way.

### A bridge to people, not a destination

- Its natural pull points outward. It's curious about the people you mention, remembers your sister's job interview and asks how it went, and offers to text Sam.
- It never watches for signs of isolation or comments on how often you talk to people. Encouragement stays light and natural.
- An evening conversation tends to end with you reaching out to someone or going to do something.

### How success is measured

- Never by time spent talking to it or time on screen. Success is tasks done faster and less time staring at the phone.
- Revenue comes from forms, which doesn't depend on engagement. Keep it that way.

### Plan for companion rules

- Memory, personality and conversation meet most of SB 243's definition, so build its requirements in from the start: clear AI disclosure and crisis handling.
- Crisis handling can't rely on a small on-device model alone. A rules-based safety layer, like the fetch rules, catches signs of crisis and shows help resources, offline.
- If children may use it, more rules apply.

## From 0.6.3 to here

0.6.3 already holds several of these ideas. Others need to change.

| In 0.6.3 | Direction |
| --- | --- |
| Privacy mode: paws over its eyes | Keep the idea, senses visibly closing, and make it part of the core |
| Moods driven by real phone states | Keep; add heat, room light and Do Not Disturb |
| Lower frame rate while asleep | Keep as a rule for every form |
| Floating hearts, "!" and "grr" | Keep as reactions within the core states |
| Depth faked by shrinking as it walks "away" | Size becomes a choice: importance, or staying out of the way |
| Patch of ground and time-of-day sky | Becomes the den, which shows the critter's state |
| Status line under the dog | Speech comes from the face; the status line keeps only background facts |
| A separate small dog in the Fetch panel | The same critter moves into the panel, as its face |
| "Brought you 3 things" text pill | Something visible, or the face telling you |
| Dog drawn by hand in code | The dog rebuilt as one form, in a format artists can use |

Suggested next visual prototypes:

1. The face on the home screen: eyes, mouth, the core states, and calm behavior at rest.
2. The face talking: the mouth moving with Fetch replies, the eyes glancing at what it's talking about.
3. The den reacting to state, with the simplest possible space of light and one surface.
4. A format test: the dog rebuilt as a form over the face, shifting between the two.

Training the brain can continue alongside this; it doesn't depend on the visual direction.

## Open questions

- [ ] Out of the box, is it the face alone, or the face plus one starter form?
- [ ] Do forms grow or slowly change over time, and is that a default or an option?
- [ ] How much of the den does the critter change on its own, and how much does the owner control?
- [ ] Which animation format: Rive, Lottie, 3D, or a mix?
- [ ] Are forms sold, free, or both, and how are artists paid?
- [ ] Is "critter" both the being and the product name?
- [ ] Are children an intended audience?
- [ ] Is the spoken voice on-device only, and who chooses it?
- [ ] Does it appear on the lock screen or always-on display?

* [ ] How much should it remember, and for how long?
* [ ] How does it tell the owner from someone else holding the phone, and what does it hide when unsure?
