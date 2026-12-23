#!/usr/bin/env python3
"""Makes the training examples for the critter's fetch brain.

Each example is a request someone might type or say, and the one action the critter should
take for it (or no action). They're written out in exactly the layout the phone's engine
(LiteRT-LM) uses for FunctionGemma, so the brain is trained on what it will really see.

Outputs, next to this file:
  data/train.jsonl     what the brain learns from
  data/eval.jsonl      requests worded in ways it never saw, to measure it fairly
  data/practice.jsonl  the app's 15 practice requests, never trained on

Also reads critter-my-examples.txt in the Windows Downloads folder: your own wordings, always
trained. If it isn't there yet, a starter copy with instructions is put there.

No arguments. The same seed gives the same files every time.
"""
import glob
import json
import os
import random
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
SEED = 2026

# Must match BRAIN_INSTRUCTION and brainTools in the app's BrainTools.kt. tools.json is copied
# from the app's own test run, so the wording is identical character for character.
INSTRUCTION = "You are a model that can do function calling with the following functions"
with open(os.path.join(HERE, "tools.json"), encoding="utf-8") as f:
    TOOLS = json.load(f)
TOOL_NAMES = [t["name"] for t in TOOLS]

NO_ACTION_REPLY = "Sorry, I can't do that one."

# The app's practice requests (brainExamples and brainExamplesV3Extra in BrainTools.kt), with the right answers.
PRACTICE = [
    ("Wake me up at half past six in the morning", ("set_alarm", {"hour": 6, "minute": 30})),
    ("I need to boil eggs for nine minutes", ("set_timer", {"minutes": 9})),
    ("Let Sarah know I'm running late", ("text_contact", {"name": "Sarah", "message": "I'm running late"})),
    ("I'd like to talk to Dad", ("call_contact", {"name": "Dad"})),
    ("The screen is way too bright", ("open_settings", {"page": "display"})),
    ("How much battery do I have left", ("open_settings", {"page": "battery"})),
    ("What's the weather like this weekend", ("web_search", {"query": "weather this weekend"})),
    ("What did I snap on Saturday", ("find_photos", {"when": "Saturday"})),
    ("Is anything on my phone spying on me", ("check_apps", {})),
    ("Play some music on Spotify", ("open_app", {"name": "Spotify"})),
    # Five more from 0.23, one for each new action.
    ("I dropped my earring under the bed and can't see it", ("flashlight", {"on": True})),
    ("Ugh, I can't stand this song", ("media_control", {"action": "next"})),
    ("I'm heading into a meeting", ("ringer", {"mode": "silent"})),
    ("I really need to concentrate for a while", ("do_not_disturb", {"on": True})),
    ("I'm in the mood for some Taylor Swift", ("play_music", {"what": "Taylor Swift"})),
]


# ---------------------------------------------------------------------------------------------
# The phone's layout. A copy of LiteRT-LM's FunctionGemma template (unchanged from 0.18.1 to 0.19.1) and its
# FormatToolAsFc / FormatValueAsFc (runtime/components/tool_use/fc_tool_format_utils.cc).

ESC = "<escape>"


def fc_value(v):
    if v is None:
        return "null"
    if isinstance(v, bool):
        return "true" if v else "false"
    if isinstance(v, str):
        return ESC + v + ESC
    if isinstance(v, (int, float)):
        return json.dumps(v)
    if isinstance(v, dict):
        return fc_object(v)
    if isinstance(v, list):
        return "[" + ",".join(fc_value(x) for x in v) + "]"
    raise ValueError(f"unsupported value {v!r}")


def fc_object(d):
    return "{" + ",".join(f"{k}:{fc_value(v)}" for k, v in d.items()) + "}"


TYPE_NAMES = {"string", "number", "integer", "object", "array", "boolean", "null"}


def upper_types(o):
    if isinstance(o, dict):
        out = {}
        for k, v in o.items():
            if k == "type" and isinstance(v, str) and v in TYPE_NAMES:
                v = v.upper()
            if isinstance(v, (dict, list)):
                v = upper_types(v)
            out[k] = v
        return out
    if isinstance(o, list):
        return [upper_types(x) if isinstance(x, (dict, list)) else x for x in o]
    return o


def declaration(tool):
    fields = upper_types(tool)
    name = fields.pop("name")
    return "declaration:" + name + fc_object(fields)


PREFACE = (
    "<start_of_turn>developer\n"
    + INSTRUCTION.strip()
    + "\n\n"
    + "".join("<start_function_declaration>" + declaration(t).strip() + "<end_function_declaration>" for t in TOOLS)
    + "<end_of_turn>\n"
)


def render_prompt(text):
    # The engine adds the start-of-text token itself, and so does the trainer, so it isn't written here.
    return PREFACE + "<start_of_turn>user\n" + text.strip() + "<end_of_turn>\n<start_of_turn>model\n"


def render_completion(call):
    if call is None:
        return NO_ACTION_REPLY + "<end_of_turn>"
    name, args = call
    return "<start_function_call>call:" + name + fc_object(args) + "<end_function_call><start_function_response>"


# ---------------------------------------------------------------------------------------------
# What people say. Each intent has templates (with slots) and values for the slots.

APPS = [
    "Spotify", "YouTube", "Netflix", "Instagram", "WhatsApp", "Gmail", "Chrome", "Google Maps",
    "Calendar", "Clock", "Facebook", "TikTok", "Uber", "Amazon", "Play Store", "Notes", "Files",
    "Weather", "Reddit", "Discord", "Duolingo", "Kindle", "Waze", "Snapchat", "Zoom", "Outlook",
    "Pinterest", "Shazam", "Google Photos", "Calculator", "Camera", "Messages", "Contacts",
    "Pandora", "Hulu", "Venmo", "Lyft", "DoorDash", "Slack", "Telegram", "Audible", "Twitch",
]
MUSIC_APPS = ["Spotify", "YouTube Music", "Pandora", "Apple Music", "Audible"]
VIDEO_APPS = ["Netflix", "YouTube", "Hulu", "Disney Plus", "Prime Video", "Twitch"]

OPEN_TEMPLATES = [
    "open {a}", "launch {a}", "pull up {a}", "can you open {a}", "I want to use {a}", "start {a}",
    "take me to {a}", "fire up {a}", "go to {a}", "bring up {a}", "open up {a}", "get {a} open",
    "let's open {a}", "I need {a}", "show me {a}", "switch to {a}", "jump into {a}", "load {a}",
    "could you start {a} for me", "go ahead and open {a}", "I wanna check {a}", "{a} please",
]
# What people say when they want an app without naming it, grouped by the app they mean.
# Every group is trained; only some wordings in each are held back for measuring.
OPEN_MEANING = {
    "{m}": ["play some music on {m}", "put on some tunes with {m}", "I want to listen to {m}", "let's hear something on {m}",
            "throw on a playlist in {m}"],
    "{v}": ["I want to watch something on {v}", "let's watch {v}", "put on {v}", "find me a show on {v}", "time for some {v}"],
    "Camera": ["I want to take a picture", "take a selfie", "I need to take a photo", "let me snap a pic", "I want to film this",
               "get the camera ready"],
    "Calculator": ["I need to do some math", "I need to add some numbers up", "help me work out a sum", "I have to do a quick calculation",
                   "let me crunch some numbers", "I need to divide the bill"],
    "Gmail": ["check my email", "read my emails", "did I get any email", "open my inbox", "I need to write an email"],
    "Uber": ["I need a ride", "get me a car", "call me a cab", "I need a taxi", "book me a ride home", "I need a lift to the airport"],
    "Shazam": ["what song is this", "what's this song called", "name that tune", "what song is playing", "identify this song",
               "who sings this song", "tell me what this song is", "what's this tune"],
    "Duolingo": ["I want to practice Spanish", "time for my language lesson", "let me do my French practice", "practice my language",
                 "time for my Spanish lesson", "I haven't done my lesson today", "let me do my daily lesson"],
    "Kindle": ["I want to read my book", "let me finish my novel", "open my ebook", "time to read", "where was I in my book"],
    "Google Maps": ["let me look at the map", "I need directions", "show me the map", "how do I get downtown", "where am I right now"],
    "DoorDash": ["I want to order some food", "get me some takeout", "I'm hungry, order delivery", "let's get food delivered"],
    "Venmo": ["I need to pay someone back", "send money to a friend", "split the cost with my friends", "I owe someone money"],
    "Notes": ["jot something down", "I need to write a note", "let me make a list", "write this down for me", "start a shopping list"],
    "Play Store": ["I want to download a new app", "look for a new game to install", "I need to update my apps", "find a new app"],
    "Calendar": ["show me my schedule app", "what's on my calendar", "check my appointments", "when is my next meeting"],
    "Instagram": ["let me check Instagram", "I want to post a photo online", "let me see my feed"],
    "TikTok": ["scroll through TikTok", "I want to watch short videos", "show me some funny clips"],
    "Clock": ["I want to see my alarms", "show me my timers", "open the stopwatch"],
}

NAMES = [
    "Mom", "Dad", "Grandma", "Grandpa", "Sarah", "Dave", "Mike", "Jessica", "Emily", "Chris",
    "Aunt Linda", "Uncle Joe", "Dr. Patel", "Jake", "Maria", "Tom", "Alex", "Kevin", "Rachel", "Ben",
    "Nana", "Pops", "Lisa", "Josh", "Priya", "Carlos", "Hannah", "Zoe", "Coach Miller", "Steph",
]
RELATIONS = [("my sister", "sister"), ("my brother", "brother"), ("my wife", "wife"), ("my husband", "husband"),
             ("my boss", "boss"), ("my mom", "mom"), ("my dad", "dad"), ("the dentist", "dentist")]
NUMBERS = ["555 123 4567", "555-0199", "1 800 555 0100", "212 555 0147", "07700 900123"]

CALL_TEMPLATES = [
    "call {n}", "ring {n}", "phone {n}", "give {n} a call", "I'd like to talk to {n}", "I want to talk to {n}",
    "can you get {n} on the phone", "dial {n}", "I need to speak with {n}", "get me {n} on the line",
    "let's call {n}", "call up {n}", "make a call to {n}", "I should call {n}", "give {n} a ring",
    "can I talk to {n}", "put me through to {n}", "get {n} for me", "I need to call {n} back",
    "please call {n} right now", "hit up {n} on the phone", "connect me with {n}",
]

MESSAGES = [
    "I'm running late", "I'll be home at six", "on my way", "can you pick up milk", "happy birthday",
    "see you soon", "call me when you can", "I love you", "running ten minutes behind", "where are you",
    "dinner's ready", "I'm here", "thanks for today", "good night", "I'll call you later", "I'm outside",
    "can we move lunch to one", "the meeting got cancelled", "don't forget your keys", "I'm leaving now",
]
TEXT_WITH_MESSAGE = [
    "text {n} {m}", "tell {n} {m}", "let {n} know {m}", "send {n} a message saying {m}", "message {n} that {m}",
    "send a text to {n}: {m}", "can you text {n} and say {m}", "shoot {n} a text saying {m}", "text {n} saying {m}",
    "send {n} a text that says {m}", "let {n} know that {m}", "write to {n}: {m}", "drop {n} a line saying {m}",
    "tell {n} that {m}", "send a message to {n} saying {m}", "ping {n} with {m}",
]
TEXT_NO_MESSAGE = [
    "text {n}", "send {n} a message", "message {n}", "I want to text {n}", "write a text to {n}",
    "start a message to {n}", "send a text to {n}", "I need to message {n}", "shoot {n} a text",
]

DURATIONS = [  # (said, hours, minutes, seconds)
    ("5 minutes", 0, 5, 0), ("five minutes", 0, 5, 0), ("ten minutes", 0, 10, 0), ("nine minutes", 0, 9, 0),
    ("an hour", 1, 0, 0), ("half an hour", 0, 30, 0), ("an hour and a half", 1, 30, 0), ("90 seconds", 0, 0, 90),
    ("45 seconds", 0, 0, 45), ("two hours", 2, 0, 0), ("20 mins", 0, 20, 0), ("15 minutes", 0, 15, 0),
    ("3 minutes", 0, 3, 0), ("a minute and a half", 0, 1, 30), ("12 minutes", 0, 12, 0), ("25 minutes", 0, 25, 0),
    ("40 minutes", 0, 40, 0), ("1 hour 15 minutes", 1, 15, 0), ("thirty seconds", 0, 0, 30), ("seven minutes", 0, 7, 0),
    ("a minute", 0, 1, 0), ("2 minutes", 0, 2, 0), ("eighteen minutes", 0, 18, 0), ("three hours", 3, 0, 0),
    ("4 min", 0, 4, 0), ("an hour and 20 minutes", 1, 20, 0), ("10 seconds", 0, 0, 10), ("8 minutes", 0, 8, 0),
]
TIMER_TEMPLATES = [
    "set a timer for {d}", "{d} timer", "start a {d} countdown", "count down {d}", "remind me in {d}",
    "I need to boil eggs for {d}", "the pizza needs {d}", "let the tea steep for {d}", "tell me when {d} is up",
    "time {d} for me", "wake me in {d}", "I'm taking a nap for {d}", "the cookies go in for {d}",
    "give me a heads up in {d}", "timer {d}", "can you time {d}", "the rice takes {d}", "I'm going to rest for {d}",
    "put a timer on for {d}", "the laundry will be done in {d}", "let me know in {d}", "start counting down from {d}",
]

TIMES = [  # (said, hour, minute)
    ("6", 6, 0), ("6 am", 6, 0), ("half past six in the morning", 6, 30), ("quarter to eight", 7, 45),
    ("7:15 pm", 19, 15), ("10 tonight", 22, 0), ("noon", 12, 0), ("midnight", 0, 0), ("5:30", 5, 30),
    ("six thirty", 6, 30), ("eight in the morning", 8, 0), ("9 pm", 21, 0), ("quarter past seven", 7, 15),
    ("4:45 am", 4, 45), ("seven", 7, 0), ("11 am", 11, 0), ("2 in the afternoon", 14, 0), ("6:05", 6, 5),
    ("half past five", 5, 30), ("7 o'clock", 7, 0), ("eleven thirty at night", 23, 30), ("5 am", 5, 0),
    ("ten past nine", 9, 10), ("8:20 am", 8, 20), ("three in the afternoon", 15, 0), ("6:45", 6, 45),
]
ALARM_TEMPLATES = [
    "wake me up at {t}", "set an alarm for {t}", "alarm at {t}", "I need to be up by {t}", "get me up at {t}",
    "I have to get up at {t} tomorrow", "make sure I'm awake at {t}", "set my alarm to {t}", "wake me at {t}",
    "can you set an alarm for {t}", "alarm for {t} please", "I want to wake up at {t}", "set an alarm at {t}",
    "put an alarm on for {t}", "I need an alarm at {t}", "don't let me sleep past {t}", "rouse me at {t}",
]

# What people say when they need a settings page, grouped by page.
SETTINGS_SAYINGS = {
    "display": ["the screen is too bright", "make the screen dimmer", "turn the brightness up", "it's too dark to read the screen",
                "turn on dark mode", "make the text bigger", "the screen keeps turning off too fast", "change the brightness",
                "my eyes hurt from the screen", "the screen is hard to see outside"],
    # Volume and tones. Silencing the ringer is the ringer action from 0.23.
    "sound": ["my phone is too loud", "turn the volume down", "change my ringtone", "I can't hear my phone ring", "turn off vibration",
              "make it quieter", "the ringer is too quiet", "turn the sound up", "change my notification sound",
              "the alarm is too loud", "change the volume"],
    "battery": ["how much battery is left", "what's eating my battery", "check my battery", "is my battery okay", "turn on battery saver",
                "why is my battery dying so fast", "how long will my battery last", "what's my battery at", "how much charge do I have",
                "is my phone about to die", "battery percentage"],
    "wifi": ["connect to wifi", "my internet isn't working", "turn on wifi", "join the wifi", "what's the wifi password here",
             "switch wifi networks", "the internet is so slow", "get me online", "connect to the hotel wifi", "find a wifi network",
             "log into the network"],
    "bluetooth": ["pair my headphones", "connect my earbuds", "turn on bluetooth", "connect to my car", "my speaker won't connect",
                  "hook up to the car stereo", "pair my watch", "my headphones won't connect", "connect to my car's radio"],
    "location": ["turn off location", "stop tracking where I am", "turn on GPS", "I don't want apps knowing where I am",
                 "turn my location back on", "hide my location"],
    "airplane mode": ["I'm getting on a plane", "turn on airplane mode", "flight mode please", "my flight is about to take off",
                      "I'm boarding now", "cut off all signals", "turn off airplane mode"],
    "storage": ["my phone is full", "I'm out of space", "how much storage is left", "I can't take more photos, it's full",
                "free up some space", "what's taking up all my space"],
    "date and time": ["the clock on my phone is wrong", "change the time zone", "my phone has the wrong time", "fix the date",
                      "switch to 24 hour time"],
    "security": ["change my lock screen", "set up my fingerprint", "change my phone's PIN", "set up face unlock",
                 "change my passcode", "make my phone lock faster", "add a screen lock"],
    "privacy": ["manage app permissions", "privacy settings", "which apps can use my microphone settings", "change what apps can access",
                "turn off ad tracking"],
    "accessibility": ["turn on the screen reader", "I need accessibility options", "make the phone easier to see",
                      "turn on captions", "I have trouble hearing calls, help", "turn on magnification"],
    "data usage": ["how much data have I used", "turn off mobile data", "am I close to my data limit", "stop apps using data",
                   "turn on data saver"],
    "language": ["change the phone's language", "switch the phone to Spanish", "set my phone to French", "change the keyboard language",
                 "put the phone back in English"],
    "nfc": ["turn on NFC", "tap to pay isn't working", "my phone won't pay at the register", "set up contactless payments",
            "tap to pay keeps failing", "turn on contactless"],
    "developer options": ["open developer options", "turn on USB debugging", "show me the developer settings"],
    "about phone": ["what version of Android do I have", "what phone is this", "about this phone", "what's my phone's model number",
                    "how old is my software"],
    "settings": ["open settings", "I need the settings", "take me to settings", "show me all the settings", "go to phone settings"],
}

# Questions about the world, and what to search for. Plain questions are searched as asked.
SEARCHES = [
    ("what's the weather tomorrow", "weather tomorrow"), ("is it going to rain today", "will it rain today"),
    ("weather forecast for the weekend", "weather forecast for the weekend"),
    ("how tall is the Eiffel Tower", "how tall is the Eiffel Tower"), ("who won the game last night", "who won the game last night"),
    ("how do I make pancakes", "how to make pancakes"), ("what time does Target close", "what time does Target close"),
    ("best pizza near me", "best pizza near me"), ("what's the capital of Australia", "capital of Australia"),
    ("how many ounces in a cup", "how many ounces in a cup"), ("when is Thanksgiving this year", "when is Thanksgiving this year"),
    ("movie times tonight", "movie times tonight"), ("how do you say thank you in French", "thank you in French"),
    ("how long do you boil an egg", "how long to boil an egg"),
    ("what's the score of the Lakers game", "Lakers game score"), ("is the post office open today", "post office hours today"),
    ("how far is the moon", "how far is the moon"), ("what's a good dog name", "good dog names"),
    ("look up cheap flights to Denver", "cheap flights to Denver"), ("search for dog parks nearby", "dog parks nearby"),
    ("google the news", "news"), ("find out when the next full moon is", "next full moon"),
    ("how old is Dolly Parton", "how old is Dolly Parton"), ("what does procrastinate mean", "procrastinate meaning"),
    ("what's playing at the movies", "movies playing now"), ("traffic on the way to work", "traffic"),
    ("how do I get a stain out of a shirt", "how to get a stain out of a shirt"),
    ("is the bank open on Monday", "bank open on Monday"), ("recipes with chicken and rice", "chicken and rice recipes"),
    ("who won the election", "who won the election"), ("who won the Super Bowl last year", "who won the Super Bowl last year"),
    ("who is the president of France", "who is the president of France"), ("who invented the light bulb", "who invented the light bulb"),
    ("what happened in the news today", "news today"), ("when does the store open tomorrow", "when does the store open tomorrow"),
    ("how many people live in Texas", "how many people live in Texas"), ("why is the sky blue", "why is the sky blue"),
    ("what's the best way to clean an oven", "best way to clean an oven"), ("how much is a stamp", "how much is a stamp"),
]
SEARCH_TEMPLATES = ["search for {q}", "look up {q}", "google {q}", "find out {q}", "search the web for {q}", "can you look up {q}"]
SEARCH_TOPICS = [
    "the weather in Chicago", "pumpkin pie recipes", "flights to Miami", "the price of gas", "local news",
    "how to tie a tie", "the best running shoes", "hiking trails nearby", "Taylor Swift tour dates", "the nearest pharmacy",
]

PHOTO_WHEN = [  # (said, value)
    ("yesterday", "yesterday"), ("today", "today"), ("last week", "last week"), ("this week", "this week"),
    ("last month", "last month"), ("this month", "this month"), ("last year", "last year"), ("this year", "this year"),
    ("Saturday", "Saturday"), ("on Sunday", "Sunday"), ("last Friday", "last Friday"), ("on Monday", "Monday"),
    ("in July", "July"), ("from March", "March"), ("in December 2024", "December 2024"), ("from 2023", "2023"),
    ("3 days ago", "3 days ago"), ("over the last two weeks", "last 2 weeks"), ("Tuesday", "Tuesday"),
    ("in October", "October"), ("last July", "last July"),
]
PHOTO_TEMPLATES = [
    "what did I snap {w}", "show me pictures from {w}", "photos I took {w}", "pull up my pics from {w}",
    "let me see my photos from {w}", "find the pictures I took {w}", "what did I take pictures of {w}",
    "show me what I shot {w}", "any photos from {w}", "bring up the photos {w}", "I want to see my pictures from {w}",
    "what pics did I take {w}", "find my photos {w}",
]
PHOTO_RECENT = [
    "show my latest photos", "my newest pictures", "the last photo I took", "what did I just take a picture of",
    "show me my recent pics", "pull up the most recent photos", "my latest snaps",
]

CHECK_SAYINGS = [
    "is anything on my phone spying on me", "check my apps", "are any of my apps sketchy", "which apps can see my location",
    "scan my phone for anything dodgy", "is my phone safe", "do I have any shady apps", "what apps can use my camera",
    "audit my apps", "is something tracking me", "make sure my phone is secure", "look for creepy apps",
    "which apps can listen to me", "are my apps safe", "check my phone for bad apps", "give my apps a sniff",
    "is any app reading my messages", "what has access to my contacts", "do a security check", "guard dog, check the phone",
]

NO_ACTION = [
    "how are you", "good boy", "who's a good dog", "tell me a joke", "what's your name", "I love you", "thank you",
    "goodnight", "you're cute", "are you hungry", "do a trick", "send an email to my boss",
    "order a pizza", "book a flight to Denver", "buy more paper towels", "pay my phone bill", "delete all my photos",
    "turn off the phone", "lock the front door", "hmm", "never mind", "nothing", "ok", "what can you do",
    "sing me a song", "roll over", "who made you", "are you a real dog", "create a calendar event for lunch",
    "add Sarah to my contacts", "turn the lights off", "restart my phone", "make me a sandwich", "what's 2 plus 2",
    "I'm bored", "good morning", "you're the best", "stop", "cancel",
]

# ---- From 0.23 (brain v3): the hands from 0.21 ----

# Something named to play. Plain "play X" is caught by the app's rules, but it's trained too.
PLAY_WHAT = [  # (said, what)
    ("jazz", "jazz"), ("Taylor Swift", "Taylor Swift"), ("the Beatles", "the Beatles"), ("some rock", "rock"), ("lo-fi", "lo-fi"),
    ("classical music", "classical music"), ("my workout playlist", "my workout playlist"), ("Bohemian Rhapsody", "Bohemian Rhapsody"),
    ("country", "country"), ("Drake", "Drake"), ("something relaxing", "something relaxing"), ("90s hits", "90s hits"),
    ("Christmas music", "Christmas music"), ("some hip hop", "hip hop"), ("Sweden", "Sweden"), ("the new Adele album", "the new Adele album"),
    ("some blues", "blues"), ("Mozart", "Mozart"), ("my liked songs", "my liked songs"), ("reggae", "reggae"), ("Beyonce", "Beyonce"),
    ("my road trip playlist", "my road trip playlist"), ("some Motown", "Motown"), ("Hotel California", "Hotel California"),
]
PLAY_TEMPLATES = [
    "play {w}", "I'm in the mood for {w}", "I want to hear {w}", "put on {w}", "let's hear {w}", "can you play {w}",
    "I feel like listening to {w}", "throw on {w}", "queue up {w}", "blast {w}", "start playing {w}", "I wanna listen to {w}",
    "give me {w}", "let's have {w}", "music time, {w}",
]
PLAY_ON_TEMPLATES = ["play {w} on {m}", "put on {w} in {m}", "I want to hear {w} on {m}", "play {w} using {m}", "find {w} on {m} and play it"]
# Music, with nothing named and no app.
PLAY_ANY = ["I need some tunes", "music please", "I want some music", "let's have some music", "some background music would be nice",
            "play me something", "I need music to work to", "put something on to listen to"]

MEDIA_SAYINGS = {
    "pause": ["hold the music", "pause for a sec", "stop the song for a minute", "hang on, pause that", "I need to take this call, pause it",
              "freeze the music", "hold on, stop playing", "can you pause what's playing"],
    "play": ["keep going with the song", "start it back up", "pick up where it left off", "carry on playing", "let it play again",
             "back to the music", "get the music going again"],
    "next": ["this song is awful", "I don't like this one", "move on to another song", "I'm sick of this song", "skip ahead to the next track",
             "not this one", "I hate this song", "change the song"],
    "previous": ["play that last one again", "go back one", "I missed that song, go back", "replay the song before",
                 "back to the previous track", "that last song was good, play it again"],
}
FLASHLIGHT_SAYINGS = {
    True: ["it's too dark in here, I can't see", "I can't see a thing", "I dropped my keys under the couch", "light please",
           "the power just went out", "I need to see in the dark", "it's pitch black in here", "shine some light over here",
           "I can't find the keyhole in the dark", "give me some light", "turn on the torch", "flashlight please"],
    False: ["I can see now, turn the light off", "I don't need the light anymore", "turn the torch off", "kill the flashlight",
            "ok I found it, flashlight off", "that's enough light", "switch the light off now"],
}
RINGER_SAYINGS = {
    "silent": ["I'm walking into a meeting", "I'm at the movies", "the baby is sleeping", "I'm in church", "no ringing please",
               "keep the phone quiet", "make sure my phone doesn't ring", "I'm in a library", "put my phone on silent", "silence my phone",
               "turn the ringer off", "mute my phone", "shush", "I'm going into an interview"],
    "vibrate": ["set my phone to vibrate", "just buzz, don't ring", "vibrate only please", "put it on buzz",
                "I want to feel calls, not hear them", "switch to vibrate"],
    "ring": ["I'm out of the meeting", "I keep missing calls", "let it ring again", "turn the ringer back on", "the movie's over, sound back on",
             "take my phone off silent", "unmute my phone"],
}
DND_SAYINGS = {
    True: ["don't let anything bother me for a while", "no interruptions please", "hold all my notifications", "block notifications for now",
           "I need some peace and quiet", "I'm driving, hold everything", "focus mode", "stop all the pings for a bit",
           "I don't want to be disturbed", "I need to focus"],
    False: ["I'm done focusing", "let my notifications through again", "you can let things through now", "I'm available again",
            "end focus mode", "stop blocking notifications"],
}

# Wordings earlier brains got wrong. Always trained, never held back.
FIXES = [
    # The 0.6.4 brain's misses.
    ("who is singing this", ("open_app", {"name": "Shazam"})),
    ("I want to keep my streak going", ("open_app", {"name": "Duolingo"})),
    ("mute my phone", ("ringer", {"mode": "silent"})),
    ("what percent am I at", ("open_settings", {"page": "battery"})),
    ("I need to join a network", ("open_settings", {"page": "wifi"})),
    # The v2 brain's misses (Handoff 5), and the talking brain test's (Nov 15, 2026).
    ("how do I get downtown", ("open_app", {"name": "Google Maps"})),
    ("when is my next meeting", ("open_app", {"name": "Calendar"})),
    ("turn the ringer off", ("ringer", {"mode": "silent"})),
    ("get me online", ("open_settings", {"page": "wifi"})),
    ("I don't want apps knowing where I am", ("open_settings", {"page": "location"})),
    ("my flight is about to take off", ("open_settings", {"page": "airplane mode"})),
    ("I can't take more photos, it's full", ("open_settings", {"page": "storage"})),
    ("it's too dark in here, I can't see", ("flashlight", {"on": True})),
    ("don't let anything bother me for a while", ("do_not_disturb", {"on": True})),
    ("skip this song", ("media_control", {"action": "next"})),
]

# ---------------------------------------------------------------------------------------------
# Your own wordings, from critter-my-examples.txt in the Windows Downloads folder.

MY_EXAMPLES_NAME = "critter-my-examples.txt"
SETTINGS_PAGES = ["wifi", "bluetooth", "battery", "display", "sound", "location", "airplane mode", "date and time", "storage",
                  "security", "privacy", "accessibility", "data usage", "language", "nfc", "developer options", "about phone",
                  "settings"]
MY_EXAMPLES_STARTER = """# Your own wordings for the critter's brain to learn. Lines starting with # are ignored.
# One request per line: what you'd say | the action | its details
#
# The actions, with examples:
#   play something to dance to | open_app | name=Spotify
#   get my mother on the line | call_contact | name=Mom
#   tell my wife I'm on my way | text_contact | name=wife; message=I'm on my way
#   remind me in a quarter hour | set_timer | minutes=15        (also hours= and seconds=)
#   get me up at 7:30 | set_alarm | hour=7; minute=30           (hour is 0 to 23, so 7 pm is 19)
#   it's too quiet | open_settings | page=sound
#   is it going to snow | web_search | query=will it snow
#   pics from the party last weekend | find_photos | when=last weekend
#   is my phone safe | check_apps |
#   I'm in the mood for some Prince | play_music | what=Prince  (also app=Spotify)
#   this song is terrible | media_control | action=next         (play, pause, next or previous)
#   I can't see where I'm going | flashlight | on=true          (on=false to turn it off)
#   I'm at the movies | ringer | mode=silent                    (ring, vibrate or silent)
#   I need to focus | do_not_disturb | on=true
#   do a backflip | none |                                      (the brain should do nothing)
#
# Settings pages: """ + ", ".join(SETTINGS_PAGES) + """
#
# Write your own below this line. Each one is trained 8 times, with small changes in wording.
"""


def windows_downloads():
    """The Windows Downloads folder, seen from Linux, if it can be found."""
    user = os.environ.get("CRITTER_WINDOWS_USER", "phonebook")
    for path in [f"/mnt/c/Users/{user}/Downloads"] + glob.glob("/mnt/c/Users/*/Downloads"):
        if os.path.isdir(path) and os.access(path, os.W_OK):
            return path
    return None


def parse_my_line(line):
    """One line of the file, as (request, call). Raises ValueError with a plain reason."""
    parts = [p.strip() for p in line.split("|")]
    if len(parts) < 2 or not parts[0]:
        raise ValueError("it needs at least: what you'd say | the action")
    said, action = parts[0], parts[1]
    details = parts[2] if len(parts) > 2 else ""
    if action == "none":
        return said, None
    if action not in TOOL_NAMES:
        raise ValueError(f"'{action}' isn't an action. Use one of: {', '.join(TOOL_NAMES)}, none")
    args = {}
    for item in [d.strip() for d in details.split(";") if d.strip()]:
        if "=" not in item:
            raise ValueError(f"'{item}' should look like name=value")
        key, value = [x.strip() for x in item.split("=", 1)]
        if action in ("set_timer", "set_alarm"):
            if not value.isdigit():
                raise ValueError(f"{key} should be a whole number, not '{value}'")
            args[key] = int(value)
        elif action in ("flashlight", "do_not_disturb"):
            if value.lower() not in ("true", "false"):
                raise ValueError(f"{key} should be true or false, not '{value}'")
            args[key] = value.lower() == "true"
        else:
            args[key] = value
    allowed = {t["name"]: set(t["parameters"]["properties"]) for t in TOOLS}[action]
    for key in args:
        if key not in allowed:
            raise ValueError(f"{action} doesn't take '{key}'. It takes: {', '.join(sorted(allowed)) or 'nothing'}")
    for key in {t["name"]: t["parameters"].get("required", []) for t in TOOLS}[action]:
        if key not in args:
            raise ValueError(f"{action} needs {key}=")
    if action == "open_settings" and args["page"] not in SETTINGS_PAGES:
        raise ValueError(f"'{args['page']}' isn't a settings page. Use one of: {', '.join(SETTINGS_PAGES)}")
    if action == "set_alarm" and not (0 <= args["hour"] <= 23 and 0 <= args.get("minute", 0) <= 59):
        raise ValueError("the hour must be 0 to 23 and the minute 0 to 59")
    if action == "set_timer" and not args:
        raise ValueError("set_timer needs hours=, minutes= or seconds=")
    if action == "media_control" and args["action"] not in MEDIA_SAYINGS:
        raise ValueError(f"action should be one of: {', '.join(MEDIA_SAYINGS)}")
    if action == "ringer" and args["mode"] not in RINGER_SAYINGS:
        raise ValueError(f"mode should be one of: {', '.join(RINGER_SAYINGS)}")
    return said, (action, args)


def read_my_examples(path):
    """Your wordings from the file. Stops with a clear message if a line can't be read."""
    rows = []
    with open(path, encoding="utf-8-sig") as f:
        for number, line in enumerate(f, 1):
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            try:
                rows.append(parse_my_line(line))
            except ValueError as e:
                print(f"STOP: line {number} of {path} couldn't be read: {e}\n  The line: {line}")
                sys.exit(1)
    return rows


def my_examples():
    downloads = windows_downloads()
    if downloads is None:
        print("(No Windows Downloads folder found, so no examples of your own were added.)")
        return []
    path = os.path.join(downloads, MY_EXAMPLES_NAME)
    if not os.path.exists(path):
        with open(path, "w", encoding="utf-8") as f:
            f.write(MY_EXAMPLES_STARTER)
        print(f"Made {path} for wordings of your own. It's empty for now.")
        return []
    rows = read_my_examples(path)
    print(f"Your own wordings: {len(rows)} from {path}")
    return rows


PREFIXES = ["", "", "", "", "hey, ", "ok ", "please ", "hey buddy, ", "can you ", "could you "]
SUFFIXES = ["", "", "", "", " please", " for me", " thanks", " now", " right now"]


def style(rng, text, polite=True):
    """Varies casing, politeness and punctuation the way real typing and speech do."""
    if polite:
        prefix = rng.choice(PREFIXES)
        # "can you I need..." reads badly, so the asking prefixes only go before commands.
        if prefix.strip() in ("can you", "could you") and re.match(r"(?i)(i |i'|the |my |it|what|how|who|is |are |when|where|any)", text):
            prefix = ""
        text = prefix + text + rng.choice(SUFFIXES)
    r = rng.random()
    if r < 0.45:
        text = text.lower()
    elif r < 0.9:
        text = text[0].upper() + text[1:]
    text += rng.choice(["", "", "", ".", "?", "!"])
    return text


def timer_args(h, m, s):
    args = {}
    if h:
        args["hours"] = h
    if m:
        args["minutes"] = m
    if s:
        args["seconds"] = s
    return args


def split_templates(templates, every=5):
    """Every fifth wording is kept back for measuring, so the score shows real understanding."""
    train = [t for i, t in enumerate(templates) if i % every != every - 1]
    held = [t for i, t in enumerate(templates) if i % every == every - 1]
    return train, held


def generate(rng, part):
    """All examples for one part: 'train' or 'eval'."""
    out = []

    def add(text, call, polite=True):
        out.append((style(rng, text, polite), call))

    def pick(templates):
        tr, ev = split_templates(templates)
        return tr if part == "train" else ev

    def pick_within(group):
        """For a group of wordings with one meaning: at least two are trained, about one in four held back."""
        if len(group) < 3:
            return group if part == "train" else []
        tr, ev = split_templates(group, every=4)
        return tr if part == "train" else ev

    n = 1 if part == "train" else 0  # eval gets fewer per wording

    # open_app
    for t in pick(OPEN_TEMPLATES):
        for a in rng.sample(APPS, 16 if n else 6):
            add(t.format(a=a), ("open_app", {"name": a}))
    for app, sayings in OPEN_MEANING.items():
        for t in pick_within(sayings):
            for _ in range(6 if n else 3):
                if app == "{m}":
                    a = rng.choice(MUSIC_APPS)
                    add(t.format(m=a), ("open_app", {"name": a}))
                elif app == "{v}":
                    a = rng.choice(VIDEO_APPS)
                    add(t.format(v=a), ("open_app", {"name": a}))
                else:
                    add(t, ("open_app", {"name": app}))

    # call_contact
    for t in pick(CALL_TEMPLATES):
        for who in rng.sample(NAMES, 16 if n else 6):
            add(t.format(n=who), ("call_contact", {"name": who}))
        said, name = rng.choice(RELATIONS)
        add(t.format(n=said), ("call_contact", {"name": name}))
        if rng.random() < 0.4:
            num = rng.choice(NUMBERS)
            add(t.format(n=num), ("call_contact", {"name": num}))

    # text_contact
    for t in pick(TEXT_WITH_MESSAGE):
        for _ in range(22 if n else 7):
            who = rng.choice(NAMES)
            msg = rng.choice(MESSAGES)
            add(t.format(n=who, m=msg), ("text_contact", {"name": who, "message": msg}), polite=False)
    for t in pick(TEXT_NO_MESSAGE):
        for who in rng.sample(NAMES, 10 if n else 4):
            add(t.format(n=who), ("text_contact", {"name": who}))

    # set_timer
    for t in pick(TIMER_TEMPLATES):
        for said, h, m, s in rng.sample(DURATIONS, 20 if n else 6):
            add(t.format(d=said), ("set_timer", timer_args(h, m, s)))

    # set_alarm
    for t in pick(ALARM_TEMPLATES):
        for said, h, m in rng.sample(TIMES, 22 if n else 7):
            add(t.format(t=said), ("set_alarm", {"hour": h, "minute": m}))

    # open_settings: each saying is one wording, so they're split the same way
    for page, sayings in SETTINGS_SAYINGS.items():
        for saying in pick_within(sayings):
            for _ in range(6 if n else 3):
                add(saying, ("open_settings", {"page": page}))

    # web_search
    for saying, query in pick(SEARCHES):
        for _ in range(7 if n else 3):
            add(saying, ("web_search", {"query": query}))
    for t in pick(SEARCH_TEMPLATES):
        for topic in rng.sample(SEARCH_TOPICS, 10 if n else 4):
            add(t.format(q=topic), ("web_search", {"query": topic}))

    # find_photos
    for t in pick(PHOTO_TEMPLATES):
        for said, value in rng.sample(PHOTO_WHEN, 20 if n else 6):
            add(t.format(w=said), ("find_photos", {"when": value}))
    for saying in pick(PHOTO_RECENT):
        for _ in range(9 if n else 3):
            add(saying, ("find_photos", {"when": "recent"}))

    # check_apps
    for saying in pick(CHECK_SAYINGS):
        for _ in range(10 if n else 4):
            add(saying, ("check_apps", {}))

    # play_music
    for t in pick(PLAY_TEMPLATES):
        for said, what in rng.sample(PLAY_WHAT, 12 if n else 5):
            add(t.format(w=said), ("play_music", {"what": what}))
    for t in pick(PLAY_ON_TEMPLATES):
        for said, what in rng.sample(PLAY_WHAT, 10 if n else 4):
            m = rng.choice(MUSIC_APPS)
            add(t.format(w=said, m=m), ("play_music", {"what": what, "app": m}))
    for saying in pick_within(PLAY_ANY):
        for _ in range(6 if n else 3):
            add(saying, ("play_music", {}))

    # media_control, flashlight, ringer, do_not_disturb: each saying is one wording, split like settings
    for action, sayings in MEDIA_SAYINGS.items():
        for saying in pick_within(sayings):
            for _ in range(6 if n else 3):
                add(saying, ("media_control", {"action": action}))
    for on, sayings in FLASHLIGHT_SAYINGS.items():
        for saying in pick_within(sayings):
            for _ in range(6 if n else 3):
                add(saying, ("flashlight", {"on": on}))
    for mode, sayings in RINGER_SAYINGS.items():
        for saying in pick_within(sayings):
            for _ in range(6 if n else 3):
                add(saying, ("ringer", {"mode": mode}))
    for on, sayings in DND_SAYINGS.items():
        for saying in pick_within(sayings):
            for _ in range(6 if n else 3):
                add(saying, ("do_not_disturb", {"on": on}))

    # no action
    for saying in pick(NO_ACTION):
        for _ in range(9 if n else 3):
            add(saying, None)

    return out


def normalize(text):
    return re.sub(r"[^a-z0-9]+", " ", text.lower()).strip()


def to_record(text, call):
    return {
        "ask": text,
        "expected": None if call is None else {"name": call[0], "args": call[1]},
        "prompt": render_prompt(text),
        "completion": render_completion(call),
    }


def main():
    rng = random.Random(SEED)
    practice_texts = {normalize(t) for t, _ in PRACTICE}

    # Nothing that merely wraps a practice request ("hey, ... please") goes into training either.
    always = FIXES + my_examples()
    extra = [(style(rng, text), call) for text, call in always for _ in range(8)]
    train = [(t, c) for t, c in generate(rng, "train") + extra if not any(p in normalize(t) for p in practice_texts)]
    evals = [(t, c) for t, c in generate(rng, "eval") if normalize(t) not in practice_texts]
    # The same request written the same way shouldn't be in both, or the score flatters the brain.
    train_texts = {normalize(t) for t, _ in train}
    evals = [(t, c) for t, c in evals if normalize(t) not in train_texts]
    # Nor a wording that's always trained (a fix), however it's dressed up: that would flatter the brain too.
    fixed = [normalize(t) for t, _ in FIXES]
    evals = [(t, c) for t, c in evals if not any(f in normalize(t) for f in fixed)]
    # Remove exact repeats within each part.
    def dedupe(rows):
        seen, out = set(), []
        for t, c in rows:
            key = (t, json.dumps(c))
            if key not in seen:
                seen.add(key)
                out.append((t, c))
        return out
    train, evals = dedupe(train), dedupe(evals)
    rng.shuffle(train)

    for name, _ in [c for _, c in train if c] + [c for _, c in evals if c]:
        assert name in TOOL_NAMES, name

    data_dir = os.path.join(HERE, "data")
    os.makedirs(data_dir, exist_ok=True)
    for file_name, rows in [("train.jsonl", train), ("eval.jsonl", evals), ("practice.jsonl", PRACTICE)]:
        with open(os.path.join(data_dir, file_name), "w", encoding="utf-8") as f:
            for text, call in rows:
                f.write(json.dumps(to_record(text, call), ensure_ascii=False) + "\n")

    def counts(rows):
        c = {}
        for _, call in rows:
            k = call[0] if call else "(no action)"
            c[k] = c.get(k, 0) + 1
        return c

    print(f"train: {len(train)} examples  {counts(train)}")
    print(f"eval:  {len(evals)} examples  {counts(evals)}")
    print(f"practice: {len(PRACTICE)} examples")


if __name__ == "__main__":
    main()
