package com.critter.prototype

import kotlin.math.hypot
import kotlin.math.abs

var failures = 0
fun <T> expect(label: String, actual: T, wanted: T) {
    if (actual != wanted) { failures++; println("FAIL  $label\n      got    $actual\n      wanted $wanted") }
}
fun p(s: String) = parseFetch(s)

/** The roam space, 390 by 844: the screen the art is drawn on, in its own units. */
const val SCREEN_AREA = 390.0 * 844.0

/** The most glow one body may draw in a frame, in screens (0.27.5). On the A15, Abyss at 4% kept 99% of the screen's pace; Kitsune at 17% and Jellyfish at 27% kept 71% and 68%. */
const val GLOW_AREA_BUDGET = 0.08

fun main() {
    // Calls
    expect("call mom", p("call mom"), FetchRequest.Call("mom"))
    expect("Call Mom.", p("Call Mom."), FetchRequest.Call("Mom"))
    expect("hey, can you call my mom please", p("hey, can you call my mom please"), FetchRequest.Call("mom"))
    expect("get Mom on the phone", p("Get Mom on the phone"), FetchRequest.Call("Mom"))
    expect("give sarah a call", p("give sarah a call"), FetchRequest.Call("sarah"))
    expect("dial 555-1234", p("dial 555-1234"), FetchRequest.Call("555-1234"))
    expect("ring up dave", p("ring up dave"), FetchRequest.Call("dave"))
    expect("phone settings", p("phone settings"), FetchRequest.Open("phone", true))
    expect("phone", p("phone"), FetchRequest.Open("phone", false))
    // Messages
    expect("text mom", p("text mom"), FetchRequest.Message("mom"))
    expect("send a text to mom", p("send a text to mom"), FetchRequest.Message("mom"))
    expect("send mom a text", p("send mom a text"), FetchRequest.Message("mom"))
    expect("send mom a text saying hi", p("send mom a text saying hi there"), FetchRequest.Message("mom hi there"))
    expect("text Sarah I'm running late", p("text Sarah I'm running late"), FetchRequest.Message("Sarah I'm running late"))
    expect("messages", p("messages"), FetchRequest.Open("messages", false))
    expect("message my sister", p("message my sister"), FetchRequest.Message("sister"))
    // Timers
    expect("5 minute timer", p("5 minute timer"), FetchRequest.Timer(300))
    expect("set a timer for 5 minutes", p("set a timer for 5 minutes"), FetchRequest.Timer(300))
    expect("Set a 10-minute timer", p("Set a 10-minute timer"), FetchRequest.Timer(600))
    expect("timer 90 seconds", p("timer 90 seconds"), FetchRequest.Timer(90))
    expect("start a timer for an hour and a half", p("start a timer for an hour and a half"), FetchRequest.Timer(5400))
    expect("timer for 1h 30m", p("timer for 1h 30m"), FetchRequest.Timer(5400))
    expect("timer 10", p("timer 10"), FetchRequest.Timer(600))
    expect("set a timer for five minutes", p("set a timer for five minutes"), FetchRequest.Timer(300))
    expect("timer for 2 minutes and 30 seconds", p("timer for 2 minutes and 30 seconds"), FetchRequest.Timer(150))
    expect("half an hour timer", p("half an hour timer"), FetchRequest.Timer(1800))
    expect("set a timer (no length)", p("set a timer") is FetchRequest.Timer, false)
    expect("small timer", p("set a small timer") is FetchRequest.Timer, false)
    // Alarms
    expect("set an alarm for 7", p("set an alarm for 7"), FetchRequest.Alarm(7, 0))
    expect("alarm 7:30 pm", p("alarm 7:30 pm"), FetchRequest.Alarm(19, 30))
    expect("set alarm for 6:45 a.m.", p("Set alarm for 6:45 a.m."), FetchRequest.Alarm(6, 45))
    expect("wake me up at 6", p("wake me up at 6"), FetchRequest.Alarm(6, 0))
    expect("wake me at 8 in the morning", p("wake me at 8 in the morning"), FetchRequest.Alarm(8, 0))
    expect("alarm for 9 at night", p("alarm for 9 at night"), FetchRequest.Alarm(21, 0))
    expect("alarm at noon", p("alarm at noon"), FetchRequest.Alarm(12, 0))
    expect("alarm for 12 am", p("alarm for 12 am"), FetchRequest.Alarm(0, 0))
    expect("alarm for 12pm", p("alarm for 12pm"), FetchRequest.Alarm(12, 0))
    expect("alarm 730", p("alarm 730"), FetchRequest.Alarm(7, 30))
    expect("alarm for 7 o'clock", p("alarm for 7 o'clock"), FetchRequest.Alarm(7, 0))
    expect("alarm 25 (invalid)", p("alarm 25") is FetchRequest.Alarm, false)
    // Web
    expect("search for cat food", p("search for cat food"), FetchRequest.WebSearch("cat food"))
    expect("google Tamagotchi history", p("google Tamagotchi history"), FetchRequest.WebSearch("Tamagotchi history"))
    expect("look up pizza near me", p("look up pizza near me"), FetchRequest.WebSearch("pizza near me"))
    expect("search the web for dogs", p("search the web for dogs"), FetchRequest.WebSearch("dogs"))
    // Open
    expect("open camera", p("open camera"), FetchRequest.Open("camera", false))
    expect("Open the Camera app", p("Open the Camera app"), FetchRequest.Open("Camera", false))
    expect("camera", p("camera"), FetchRequest.Open("camera", false))
    expect("wifi settings", p("wifi settings"), FetchRequest.Open("wifi", true))
    expect("open settings", p("open settings"), FetchRequest.Open("settings", true))
    expect("turn on bluetooth", p("turn on bluetooth"), FetchRequest.Open("bluetooth", true))
    expect("turn the wifi off", p("turn the wifi off"), FetchRequest.Open("wifi", true))
    expect("go to display settings", p("go to display settings"), FetchRequest.Open("display", true))
    expect("find mom", p("find mom"), FetchRequest.Open("mom", false))
    expect("empty", p("   "), FetchRequest.Empty)
    expect("please", p("please"), FetchRequest.Open("please", false))

    // Settings matching
    expect("setting wifi", matchSetting("wifi"), SettingTarget.Wifi)
    expect("setting Wi-Fi", matchSetting("Wi-Fi"), SettingTarget.Wifi)
    expect("setting screen brightness", matchSetting("screen brightness"), SettingTarget.Display)
    expect("setting mobile data", matchSetting("mobile data"), SettingTarget.DataUsage)
    expect("setting exactOnly miss", matchSetting("my wifi thing", exactOnly = true), null)
    expect("setting camera", matchSetting("camera"), null)
    expect("setting settings", matchSetting("settings"), SettingTarget.General)
    expect("setting airplane mode", matchSetting("airplane mode"), SettingTarget.Airplane)

    // Name matching
    val apps = listOf("Camera", "Calculator", "Calendar", "Google Maps", "Maps", "Samsung Notes", "Gallery", "YouTube", "YouTube Music")
    fun best(q: String) = bestMatches(q, apps) { it }
    expect("best camera", best("camera"), listOf("Camera"))
    expect("best cal", best("cal"), listOf("Calculator", "Calendar"))
    expect("best maps", best("maps"), listOf("Maps"))
    expect("best notes", best("notes"), listOf("Samsung Notes"))
    expect("best youtube", best("youtube"), listOf("YouTube"))
    expect("best tube", best("tube"), listOf("YouTube", "YouTube Music"))
    expect("best g maps", best("goo map"), listOf("Google Maps"))
    expect("best none", best("zzz"), emptyList())
    expect("exact none", exactMatches("cal", apps) { it }, emptyList())
    expect("aliases photos", appAliases("photos").contains("gallery"), true)
    expect("normalize", normalizeName("  Mom ❤️ (Cell) "), "mom cell")

    // Misc
    expect("phone number yes", looksLikePhoneNumber("+1 (555) 123-4567"), true)
    expect("phone number no", looksLikePhoneNumber("mom"), false)
    expect("phone number no2", looksLikePhoneNumber("2 pac"), false)
    expect("splits", messageSplits("Sarah Connor I'm running late"),
        listOf("Sarah Connor I'm running" to "late", "Sarah Connor I'm" to "running late", "Sarah Connor" to "I'm running late", "Sarah" to "Connor I'm running late"))
    expect("splits saying", messageSplits("mom saying I love you").last(), "mom" to "I love you")
    expect("splits name only", messageSplits("mom"), listOf("mom" to ""))
    expect("duration fmt", formatDuration(5400), "1 hour 30 minutes")
    expect("duration fmt2", formatDuration(61), "1 minute 1 second")
    expect("clock fmt", formatClock(0, 5), "12:05 AM")
    expect("clock fmt2", formatClock(19, 30), "7:30 PM")
    expect("clock fmt3", formatClock(12, 0), "12:00 PM")

    // Photos: requests
    expect("photos from last week", p("show me photos from last week"), FetchRequest.Photos("from last week"))
    expect("pictures from yesterday", p("pictures from yesterday"), FetchRequest.Photos("from yesterday"))
    expect("recent photos", p("recent photos"), FetchRequest.Photos("recent"))
    expect("my latest pics", p("show my latest pics"), FetchRequest.Photos("latest"))
    expect("today's photos", p("today's photos"), FetchRequest.Photos("today's"))
    expect("last week's pictures", p("get last week's pictures"), FetchRequest.Photos("last week's"))
    expect("photos i took in october", p("find the photos I took in October"), FetchRequest.Photos("in October"))
    expect("photos of my dog", p("photos of my dog"), FetchRequest.PhotosOf("my dog"))
    expect("photos alone", p("photos"), FetchRequest.Open("photos", false))
    expect("open photos app", p("open photos app"), FetchRequest.Open("photos", false))
    expect("open the photos", p("open the photos"), FetchRequest.Open("photos", false))
    expect("novel photos (not a month)", p("novel photos") is FetchRequest.Photos, false)
    expect("text mom still works", p("text mom"), FetchRequest.Message("mom"))
    expect("camera still works", p("open camera"), FetchRequest.Open("camera", false))

    // Photos: dates. Today is Monday, November 9, 2026.
    val today = java.time.LocalDate.of(2026, 11, 9)
    val sun = java.time.DayOfWeek.SUNDAY
    val mon = java.time.DayOfWeek.MONDAY
    fun d(y: Int, m: Int, day: Int) = java.time.LocalDate.of(y, m, day)
    fun r(text: String, weekStart: java.time.DayOfWeek = sun) = photoRange(text, today, weekStart)
    expect("range today", r("today"), PhotoRange(d(2026, 11, 9), d(2026, 11, 10), "from today"))
    expect("range from yesterday", r("from yesterday"), PhotoRange(d(2026, 11, 8), d(2026, 11, 9), "from yesterday"))
    expect("range this week (Sun start)", r("this week"), PhotoRange(d(2026, 11, 8), d(2026, 11, 10), "from this week"))
    expect("range last week (Sun start)", r("from last week"), PhotoRange(d(2026, 11, 1), d(2026, 11, 8), "from last week"))
    expect("range last week (Mon start)", r("last week", mon), PhotoRange(d(2026, 11, 2), d(2026, 11, 9), "from last week"))
    expect("range last week's", r("last week's"), PhotoRange(d(2026, 11, 1), d(2026, 11, 8), "from last week"))
    expect("range this month", r("this month"), PhotoRange(d(2026, 11, 1), d(2026, 11, 10), "from this month"))
    expect("range last month", r("last month"), PhotoRange(d(2026, 10, 1), d(2026, 11, 1), "from last month"))
    expect("range last year", r("last year"), PhotoRange(d(2025, 1, 1), d(2026, 1, 1), "from last year"))
    expect("range last 3 days", r("the last 3 days"), PhotoRange(d(2026, 11, 6), d(2026, 11, 10), "from the last 3 days"))
    expect("range past week", r("the past week"), PhotoRange(d(2026, 11, 2), d(2026, 11, 10), "from the last week"))
    expect("range few days", r("last few days"), PhotoRange(d(2026, 11, 6), d(2026, 11, 10), "from the last 3 days"))
    expect("range 2 days ago", r("2 days ago"), PhotoRange(d(2026, 11, 7), d(2026, 11, 8), "from 2 days ago"))
    expect("range friday", r("friday"), PhotoRange(d(2026, 11, 6), d(2026, 11, 7), "from Friday"))
    expect("range monday (today)", r("monday"), PhotoRange(d(2026, 11, 9), d(2026, 11, 10), "from Monday"))
    expect("range last monday", r("last monday"), PhotoRange(d(2026, 11, 2), d(2026, 11, 3), "from Monday"))
    expect("range october", r("in October"), PhotoRange(d(2026, 10, 1), d(2026, 11, 1), "from October 2026"))
    expect("range december (last year)", r("december"), PhotoRange(d(2025, 12, 1), d(2026, 1, 1), "from December 2025"))
    expect("range november (this month)", r("november"), PhotoRange(d(2026, 11, 1), d(2026, 12, 1), "from November 2026"))
    expect("range last november", r("last november"), PhotoRange(d(2025, 11, 1), d(2025, 12, 1), "from November 2025"))
    expect("range sept 2024", r("sept 2024"), PhotoRange(d(2024, 9, 1), d(2024, 10, 1), "from September 2024"))
    expect("range 2024", r("2024"), PhotoRange(d(2024, 1, 1), d(2025, 1, 1), "from 2024"))
    expect("range 2030 (future)", r("2030"), null)
    expect("range recent", r("recent"), PhotoRange(null, null, ""))
    expect("range nonsense", r("my dog"), null)
    expect("range decade (not December)", r("last decade"), null)

    // Favorites
    expect("pin", togglePinned(listOf("a"), "b"), listOf("a", "b"))
    expect("unpin", togglePinned(listOf("a", "b"), "a"), listOf("b"))
    expect("pin when full", togglePinned(listOf("a", "b", "c", "d", "e"), "f"), null)
    expect("unpin when full", togglePinned(listOf("a", "b", "c", "d", "e"), "e"), listOf("a", "b", "c", "d"))

    // Wandering
    expect("step partway", stepToward(0f, 0f, 1f, 0f, 0.25f), WalkStep(0.25f, 0f, false))
    expect("step arrives", stepToward(0.9f, 0.5f, 1f, 0.5f, 0.25f), WalkStep(1f, 0.5f, true))
    expect("step already there", stepToward(0.3f, 0.3f, 0.3f, 0.3f, 0.1f), WalkStep(0.3f, 0.3f, true))
    expect("scale far", depthScale(0f), 0.5f)
    expect("scale near", depthScale(1f), 1f)
    expect("scale clamps", depthScale(5f), 1f)

    // Scam sniffing
    fun smells(text: String, title: String = "") = smellTest(title, text) != null
    expect("smell: toll text", smells("You have an unpaid toll of $4.15. Pay now to avoid fees: https://ezpass-tolls.example-pay.com/x"), true)
    expect("smell: package", smells("USPS: your package could not be delivered. Reschedule: usps-redelivery.info/track"), true)
    expect("smell: bank lock", smells("Your account has been locked. Verify your account at www.secure-bank-login.com"), true)
    expect("smell: number address", smells("New voicemail: http://185.22.14.9/vm"), true)
    expect("smell: bare number address", smells("see 185.22.14.9/vm"), true)
    expect("smell: @ trick", smells("Sign in: https://paypal.com@evil.example/login"), true)
    expect("smell: look-alike letters", smells("Offer: https://xn--pple-43d.com/deal"), true)
    expect("smell: gift card codes", smells("Buy three gift cards and send me the codes right away"), true)
    expect("smell: prize", smells("Congratulations, you've won! Claim your prize: bit.ly/3xYz"), true)
    expect("no smell: friend link", smells("Check out this recipe https://www.example.com/pasta"), false)
    expect("no smell: plain chat", smells("Running late, be there in 10"), false)
    expect("no smell: bank alert, no link", smells("We noticed unusual activity on your card ending 4421. Call the number on your card."), false)
    expect("no smell: gift card from friend", smells("I got you a gift card for your birthday!"), false)
    expect("no smell: a.m./p.m.", smells("Urgent: meeting moved to 9 a.m./p.m. tbd"), false)
    expect("no smell: rating", smells("Urgent review needed, scored 3.5/10"), false)
    expect("no smell: email address", smells("urgent, email me at joe@example.com"), false)
    expect("no smell: empty", smells(""), false)
    expect("smell reason", smellTest("Bank", "Your account is suspended. Click here: http://bank.example.net/a"),
        "it has a link and pushy wording (\"account is suspended\")")
    expect("host", linkHost("https://Example.com:8080/a?b"), "example.com")
    expect("host www", linkHost("www.Shop.example.org/x"), "shop.example.org")
    expect("host @", linkHost("https://paypal.com@evil.example/login"), "evil.example")

    // The pile
    fun item(key: String, level: NoticeLevel, time: Long, held: Boolean = false, smell: String? = null) =
        BroughtItem(key, "pkg.$key", "App $key", "t", "x", time, level, held, smell)
    val a = item("a", NoticeLevel.Normal, 100)
    val b = item("b", NoticeLevel.Important, 50)
    val c = item("c", NoticeLevel.HeldBack, 300, held = true)
    val dd = item("d", NoticeLevel.Normal, 200)
    expect("sort", sortBrought(listOf(a, b, c, dd)).map { it.key }, listOf("b", "d", "a", "c"))
    expect("summary empty", pileSummary(emptyList()), null)
    expect("summary one", pileSummary(listOf(a)), "Brought you 1 thing")
    expect("summary mixed", pileSummary(listOf(a, b, c, dd)), "Brought you 3 things · 1 held back")
    expect("summary held only", pileSummary(listOf(c)), "Holding 1 thing quietly")
    expect("arrival normal", arrivalLine(a), "I brought you something from App a.")
    expect("arrival important", arrivalLine(b), "Important! Something from App b!")
    expect("arrival smelly", arrivalLine(item("e", NoticeLevel.Normal, 1, smell = "x")), "Grr. Something from App e smells off.")

    // Guard: requests
    expect("check my apps", p("check my apps"), FetchRequest.CheckUp)
    expect("sniff out my phone", p("Sniff out my phone"), FetchRequest.CheckUp)
    expect("security check", p("security check"), FetchRequest.CheckUp)
    expect("check settings is not a check-up", p("check settings") is FetchRequest.CheckUp, false)
    expect("phone still opens phone", p("phone"), FetchRequest.Open("phone", false))

    // Guard: calls
    expect("call known", judgeCall("555-1234", "Mom", false), CallVerdict.Known)
    expect("call unknown", judgeCall("555-1234", null, false), CallVerdict.Unknown)
    expect("call faked", judgeCall("555-1234", null, true), CallVerdict.Faked)
    expect("call faked beats known", judgeCall("555-1234", "Mom", true), CallVerdict.Faked)
    expect("call private", judgeCall(null, null, false), CallVerdict.Private)
    expect("call blank", judgeCall(" ", null, true), CallVerdict.Private)
    expect("silence off", CallVerdict.entries.map { shouldSilence(it, false) }, listOf(false, false, false, false))
    expect("silence on", CallVerdict.entries.map { shouldSilence(it, true) }, listOf(false, true, true, true))
    val known = ScreenedCall(1, "555-1234", "Mom", CallVerdict.Known, false, 0)
    val stranger = ScreenedCall(2, "555-9999", null, CallVerdict.Unknown, true, 0)
    val fake = ScreenedCall(3, "555-0000", null, CallVerdict.Faked, false, 0)
    expect("line known", callLine(known), "Mom is calling!")
    expect("line unknown silenced", callLine(stranger), "Someone I don't know is calling: 555-9999. I kept it quiet.")
    expect("line faked", callLine(fake), "Grr. The network says this caller's number is faked: 555-0000.")
    expect("summary unknown", callSummary(stranger), "555-9999 · not in contacts · silenced")
    expect("summary known", callSummary(known), "Mom")
    expect("reaction known", callReaction(CallVerdict.Known), Reaction.Joy)
    expect("reaction unknown", callReaction(CallVerdict.Unknown), Reaction.Alert)
    expect("reaction faked", callReaction(CallVerdict.Faked), Reaction.Wary)
    expect("arrival reaction scam", arrivalReaction(item("s", NoticeLevel.Important, 1, smell = "x")), Reaction.Wary)
    expect("arrival reaction important", arrivalReaction(b), Reaction.Alert)
    expect("arrival reaction normal", arrivalReaction(a), Reaction.Joy)

    // Guard: apps
    expect("perm sms", sensitiveFor("android.permission.READ_SMS"), Sensitive.Sms)
    expect("perm mic", sensitiveFor("android.permission.RECORD_AUDIO"), Sensitive.Microphone)
    expect("perm other", sensitiveFor("android.permission.INTERNET"), null)
    expect("perm custom", sensitiveFor("com.example.permission.CAMERA"), null)
    val flashlight = AppAudit("Flashlight", "x.flash", setOf(Sensitive.Contacts, Sensitive.Location, Sensitive.Camera))
    val chat = AppAudit("Chat", "x.chat", setOf(Sensitive.Sms, Sensitive.Contacts, Sensitive.Microphone, Sensitive.Camera))
    val game = AppAudit("Game", "x.game", emptySet())
    val maps = AppAudit("Maps", "x.maps", setOf(Sensitive.Location))
    val cam = AppAudit("Camera Pro", "x.cam", setOf(Sensitive.Camera, Sensitive.Microphone))
    val tracker = AppAudit("Tracker", "x.track", setOf(Sensitive.BackgroundLocation, Sensitive.Location))
    val helper = AppAudit("Helper", "x.help", setOf(Sensitive.Accessibility))
    expect("score", chat.score, 9)
    expect("worth a look", worthALook(listOf(flashlight, chat, game, maps, cam, tracker, helper)).map { it.label },
        listOf("Chat", "Flashlight", "Helper", "Tracker"))
    expect("can do hides duplicate location", tracker.canDo, listOf("track your location all the time"))
    expect("can do order", flashlight.canDo, listOf("use the camera", "read your contacts", "see your location while it's open"))
    expect("audit summary none", auditSummary(12, 0, 0), "I checked 12 apps. None of them hold an unusual amount of access.")
    expect("audit summary some", auditSummary(12, 3, 2), "I checked 12 apps. 3 are worth a look, and 2 of those can use the internet.")
    expect("audit summary all online", auditSummary(12, 3, 3), "I checked 12 apps. 3 are worth a look, and all of them can use the internet.")
    expect("audit summary one online", auditSummary(1, 1, 1), "I checked 1 app. 1 is worth a look, and it can use the internet.")
    expect("audit summary one offline", auditSummary(5, 1, 0), "I checked 5 apps. 1 is worth a look. It has no internet access.")
    expect("reach online", chat.reach, "It can use the internet, so what it sees could be sent elsewhere.")
    expect("reach offline", chat.copy(online = false).reach, "It has no internet access, so what it sees stays on the phone.")

    // Checkpoint: names, timed modes, the crash safety net
    expect("name tidy", cleanCritterName("  Sir   Barks  "), "Sir Barks")
    expect("name empty", cleanCritterName("   "), "Buddy")
    expect("name long", cleanCritterName("A".repeat(40)).length, 20)
    expect("mode off", isStillOn(0L, 1_000L), false)
    expect("mode on", isStillOn(2_000L, 1_000L), true)
    expect("mode ended", isStillOn(1_000L, 1_000L), false)
    expect("mode until turned off", isStillOn(UNTIL_TURNED_OFF, 1_000L), true)
    expect("safe: one crash", shouldStartSafely(1, 1_000L, 2_000L), false)
    expect("safe: two quick crashes", shouldStartSafely(2, 1_000L, 30_000L), true)
    expect("safe: two old crashes", shouldStartSafely(2, 1_000L, 500_000L), false)
    expect("safe: clock went backwards", shouldStartSafely(3, 9_000L, 1_000L), false)
    expect("safe: none", shouldStartSafely(0, 0L, 1_000L), false)


    // 0.6 brain: when the rules hand over, and turning the model's answers into requests
    val noApps = emptyList<AppTarget>()
    val camera = listOf(AppTarget("Camera", "x.cam", "x.cam.Main"), AppTarget("Google Maps", "x.maps", "x.maps.Main"))
    fun nb(s: String, apps: List<AppTarget> = noApps) = needsBrain(parseFetchDetailed(s), cleanRequest(s), apps)
    expect("rules sure: call", parseFetchDetailed("call mom").sure, true)
    expect("rules sure: empty", parseFetchDetailed("  ").sure, true)
    expect("rules unsure: sentence", parseFetchDetailed("let Sarah know I'm late").sure, false)
    expect("unsure still guesses", parseFetchDetailed("let Sarah know I'm late").request, FetchRequest.Open("let Sarah know I'm late", false))
    expect("brain: one word", nb("spotify"), false)
    expect("brain: exact app", nb("google maps", camera), false)
    expect("brain: exact setting", nb("airplane mode"), false)
    expect("brain: rules matched", nb("set a timer for 5 minutes"), false)
    expect("brain: settings word", nb("wifi settings please"), false)
    // From 0.21 the rules understand "play ... on Spotify" themselves; it stays a practice request so scores still compare.
    for (example in brainExamples) expect("brain gets a turn: ${example.ask}", nb(example.ask, camera), !example.ask.startsWith("Play "))
    expect("rules: music in a named app", parseFetch("Play some music on Spotify"), FetchRequest.PlayMusic("", "Spotify"))

    expect("tool open", requestFromToolCall("open_app", mapOf("name" to "the Spotify app")), FetchRequest.Open("Spotify", false))
    expect("tool open empty", requestFromToolCall("open_app", mapOf("name" to " ")), null)
    expect("tool call", requestFromToolCall("call_contact", mapOf("name" to "my Dad")), FetchRequest.Call("Dad"))
    expect("tool call missing", requestFromToolCall("call_contact", emptyMap()), null)
    expect("tool text", requestFromToolCall("text_contact", mapOf("name" to "Sarah", "message" to "running late")),
        FetchRequest.MessageTo("Sarah", "running late"))
    expect("tool text no body", requestFromToolCall("text_contact", mapOf("name" to "Sarah")), FetchRequest.MessageTo("Sarah", ""))
    expect("tool timer ints", requestFromToolCall("set_timer", mapOf("minutes" to 9)), FetchRequest.Timer(540))
    expect("tool timer doubles", requestFromToolCall("set_timer", mapOf("hours" to 1.0, "minutes" to 30.0, "seconds" to 0.0)), FetchRequest.Timer(5400))
    expect("tool timer text numbers", requestFromToolCall("set_timer", mapOf("minutes" to "9")), FetchRequest.Timer(540))
    expect("tool timer words", requestFromToolCall("set_timer", mapOf("minutes" to "nine minutes")), FetchRequest.Timer(540))
    expect("tool timer zero", requestFromToolCall("set_timer", mapOf("minutes" to 0)), null)
    expect("tool timer too long", requestFromToolCall("set_timer", mapOf("hours" to 30)), null)
    expect("tool alarm", requestFromToolCall("set_alarm", mapOf("hour" to 6, "minute" to 30)), FetchRequest.Alarm(6, 30))
    expect("tool alarm no minute", requestFromToolCall("set_alarm", mapOf("hour" to 7.0)), FetchRequest.Alarm(7, 0))
    expect("tool alarm text", requestFromToolCall("set_alarm", mapOf("hour" to "7:30 pm")), FetchRequest.Alarm(19, 30))
    expect("tool alarm bad", requestFromToolCall("set_alarm", mapOf("hour" to 25)), null)
    expect("tool settings", requestFromToolCall("open_settings", mapOf("page" to "display")), FetchRequest.Open("display", true))
    expect("tool search", requestFromToolCall("web_search", mapOf("query" to "weather this weekend")), FetchRequest.WebSearch("weather this weekend"))
    expect("tool photos", requestFromToolCall("find_photos", mapOf("when" to "last week")), FetchRequest.Photos("last week"))
    expect("tool photos none", requestFromToolCall("find_photos", emptyMap()), FetchRequest.Photos("recent"))
    expect("tool photos of", requestFromToolCall("find_photos", mapOf("when" to "of my dog")), FetchRequest.PhotosOf("my dog"))
    expect("tool check", requestFromToolCall("check_apps", emptyMap()), FetchRequest.CheckUp)
    expect("tool made up", requestFromToolCall("turn_on_flashlight", emptyMap()), null)
    expect("describe call", describeToolCall("set_timer", mapOf("minutes" to 9.0, "note" to "eggs")), "set_timer(minutes=9, note=\"eggs\")")
    expect("describe timer", describeRequest(FetchRequest.Timer(540)), "Timer for 9 minutes")
    expect("describe setting", describeRequest(FetchRequest.Open("screen brightness", true)), "Settings: Display")
    expect("describe text", describeRequest(FetchRequest.MessageTo("Sarah", "hi")), "Text \"Sarah\": \"hi\"")

    expect("right: call any case", brainGotItRight(FetchRequest.Call("dad"), FetchRequest.Call("Dad")), true)
    expect("right: text body ignored", brainGotItRight(FetchRequest.MessageTo("sarah", "late!"), FetchRequest.MessageTo("Sarah", "x")), true)
    expect("right: wrong kind", brainGotItRight(FetchRequest.Call("Sarah"), FetchRequest.MessageTo("Sarah", "x")), false)
    expect("right: search", brainGotItRight(FetchRequest.WebSearch("Weather forecast"), FetchRequest.WebSearch("weather this weekend")), true)
    expect("right: setting by keyword", brainGotItRight(FetchRequest.Open("brightness", true), FetchRequest.Open("display", true)), true)
    expect("right: wrong setting", brainGotItRight(FetchRequest.Open("sound", true), FetchRequest.Open("display", true)), false)
    expect("right: nothing", brainGotItRight(null, FetchRequest.CheckUp), false)
    expect("right: alarm", brainGotItRight(FetchRequest.Alarm(6, 30), FetchRequest.Alarm(6, 30)), true)
    expect("examples are winnable", brainExamples.all { brainGotItRight(it.wanted, it.wanted) }, true)
    expect("summary", examplesSummary(7, 10, 9_000L), "7 of 10 right, 0.9 s each on average.")
    expect("summary none", examplesSummary(0, 0, 0L), "No practice requests ran.")

    expect("cache: engine file", isBrainCache("fetch.litertlm.xnnpack_cache", "fetch.litertlm"), true)
    expect("cache: not the brain", isBrainCache("fetch.litertlm", "fetch.litertlm"), false)
    expect("cache: not the copy in progress", isBrainCache(BRAIN_COPY_NAME, "fetch.litertlm"), false)
    expect("cache: copy name unlike brain", BRAIN_COPY_NAME.startsWith("fetch.litertlm"), false)
    expect("cache: other files", isBrainCache("notes.txt", "fetch.litertlm"), false)
    val allShown = brainTools.joinToString("") { "<start_function_declaration>declaration:" + it.name + "{}<end_function_declaration>" }
    expect("verdict all", promptVerdict("<start_of_turn>developer\n" + allShown), "The brain can see all 9 of its actions.")
    expect("verdict none", promptVerdict("<start_of_turn>user\nYou are a model that can do function calling"),
        "The brain can't see its actions: none of the 9 are in what it's shown.")
    expect("verdict some", promptVerdict("declaration:open_app{} declaration:web_search{}"), "The brain can see 2 of its 9 actions.")
    expect("stats none", describeStats(BrainStats()), "No brain activity yet since the critter started.")
    expect("stats", describeStats(BrainStats(wakes = 2, lastWakeMillis = 1500, requests = 4, thinkMillis = 3200, slowestMillis = 1100,
        freeBeforeMb = 1400, freeAfterMb = 1050, phoneMemoryMb = 3600)),
        "Since the critter started: woke 2 times, the last one took 1.5 s.\nAnswered 4 requests, 0.8 s each on average, slowest 1.1 s.\n" +
            "Last wake-up: free memory went from 1400 MB to 1050 MB (about 350 MB for the brain), on a phone with 3600 MB.")
    expect("stats one", describeStats(BrainStats(wakes = 1, lastWakeMillis = 100, freeBeforeMb = 900, freeAfterMb = 950, phoneMemoryMb = 3600)),
        "Since the critter started: woke 1 time, the last one took 0.1 s.\n" +
            "Last wake-up: free memory went from 900 MB to 950 MB (about 0 MB for the brain), on a phone with 3600 MB.")
    expect("brain file", looksLikeBrainFile("LITERTLM\u0001\u0000".toByteArray()), true)
    expect("not brain file", looksLikeBrainFile("PK\u0003\u0004zipzip".toByteArray()), false)
    expect("brain file short", looksLikeBrainFile("LITE".toByteArray()), false)
    val mb = 1024L * 1024
    expect("memory ok", enoughMemoryFor(290 * mb, 1200 * mb, false), true)
    expect("memory tight", enoughMemoryFor(290 * mb, 600 * mb, false), false)
    expect("memory low flag", enoughMemoryFor(290 * mb, 3000 * mb, true), false)
    expect("nine tools", brainTools.map { it.name }, listOf("open_app", "call_contact", "text_contact", "set_timer", "set_alarm",
        "open_settings", "web_search", "find_photos", "check_apps"))
    expect("tool json names match", brainTools.all { it.json.startsWith("{\"name\":\"${it.name}\"") }, true)
    expect("settings page names", settingsPageNames.size, SettingTarget.entries.size)
    expect("instruction", BRAIN_INSTRUCTION, "You are a model that can do function calling with the following functions")

    // 0.8 speed round: two action wordings, settings and the speed test
    expect("wording: v2 file", wordingForFileName("critter-brain-v2.litertlm"), BrainWording.Short)
    expect("wording: renamed copy", wordingForFileName("Critter-Brain-v2 (1).litertlm"), BrainWording.Short)
    expect("wording: old file", wordingForFileName("critter-brain.litertlm"), BrainWording.Original)
    expect("wording: v20 isn't v2", wordingForFileName("critter-brain-v20x.litertlm"), BrainWording.Original)
    expect("wording: no name", wordingForFileName(null), BrainWording.Original)
    expect("wording: unknown id", BrainWording.byId("nope"), BrainWording.Original)
    expect("wording: tools", brainToolsFor(BrainWording.Original), brainToolsOriginal)
    expect("original names", brainToolsOriginal.map { it.name }, brainTools.map { it.name })
    expect("original json unchanged", brainToolsOriginal.first().json,
        "{\"name\":\"open_app\",\"description\":\"Opens an app on the phone.\",\"parameters\":{\"type\":\"object\"," +
            "\"properties\":{\"name\":{\"type\":\"string\",\"description\":\"The app's name, like camera or Spotify.\"}},\"required\":[\"name\"]}}")
    expect("original keeps empty required", brainToolsOriginal.last().json.contains("\"required\":[]"), true)
    expect("short json", brainTools.first().json,
        "{\"name\":\"open_app\",\"description\":\"Opens an app.\",\"parameters\":{\"type\":\"object\"," +
            "\"properties\":{\"name\":{\"type\":\"string\"}},\"required\":[\"name\"]}}")
    expect("short leaves out empty required", brainTools.last().json,
        "{\"name\":\"check_apps\",\"description\":\"Checks apps for spying or tracking.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}}")
    expect("short lists every page", settingsPageNames.all { brainTools[5].json.contains(it) }, true)
    expect("short is shorter", brainTools.sumOf { it.json.length } < brainToolsOriginal.sumOf { it.json.length } * 3 / 4, true)

    expect("setting: standard", BrainSetting.byId(null), BrainSetting.Cpu4)
    expect("setting: by id", BrainSetting.byId("gpu"), BrainSetting.Gpu)
    fun sr(s: BrainSetting, right: Int, avg: Long, problem: String? = null) =
        SpeedResult(s, problem = problem, wakeMillis = 2000, preReadMillis = 1500, fromScratchMillis = 3100, right = right, tried = 10, answerMillis = avg * 10, readAhead = ReadAhead.Copy)
    expect("fastest wins", pickFastest(listOf(sr(BrainSetting.Cpu2, 10, 900), sr(BrainSetting.Cpu4, 10, 700))), BrainSetting.Cpu4)
    expect("near tie: fewer cores", pickFastest(listOf(sr(BrainSetting.Cpu2, 10, 760), sr(BrainSetting.Cpu4, 10, 700))), BrainSetting.Cpu2)
    expect("right answers first", pickFastest(listOf(sr(BrainSetting.Cpu2, 10, 900), sr(BrainSetting.Gpu, 9, 300))), BrainSetting.Cpu2)
    expect("broken ones skipped", pickFastest(listOf(sr(BrainSetting.Gpu, 0, 0, problem = "no"), sr(BrainSetting.Cpu6, 10, 800))), BrainSetting.Cpu6)
    expect("none worked", pickFastest(listOf(sr(BrainSetting.Gpu, 0, 0, problem = "no"))), null)
    expect("nothing tried", pickFastest(emptyList()), null)
    expect("speed lines", describeSpeedResults(listOf(sr(BrainSetting.Cpu2, 10, 900), sr(BrainSetting.Gpu, 0, 0, problem = "No OpenCL.")), BrainSetting.Cpu2),
        "Processor, 2 cores: 10 of 10 right, 0.9 s each (3.1 s reading from scratch). Woke in 2.0 s, read its actions in 1.5 s.\n" +
            "Graphics chip: didn't work. No OpenCL.\n\nFastest: processor, 2 cores. The critter will use it from now on.")
    expect("speed spare note", describeSpeedResults(listOf(sr(BrainSetting.Cpu4, 9, 1200).copy(readAhead = ReadAhead.Spare)), null).lines().first(),
        "Processor, 4 cores: 9 of 10 right, 1.2 s each (3.1 s reading from scratch). Woke in 2.0 s, read its actions in 1.5 s. " +
            "Couldn't copy, so it re-read into a spare after each answer.")
    expect("speed none", describeSpeedResults(emptyList(), null), "\nNone of them worked, so nothing changed.")
    expect("stats with reading ahead", describeStats(BrainStats(wakes = 1, lastWakeMillis = 3000, freeBeforeMb = 900, freeAfterMb = 600,
        phoneMemoryMb = 3558, setting = "processor, 2 cores", preReadMillis = 1800, prefaceTokens = 508, readAhead = ReadAhead.Copy)),
        "Since the critter started: woke 1 time, the last one took 3.0 s (processor, 2 cores).\n" +
            "Instructions and actions: 508 tokens, read once when it woke, each request starts from a copy (reading took 1.8 s).\n" +
            "Last wake-up: free memory went from 900 MB to 600 MB (about 300 MB for the brain), on a phone with 3558 MB.")

    // 0.9: memory
    fun held(key: String, app: String, time: Long, smell: String? = null, text: String = "Your order shipped") =
        BroughtItem(key, "com.$app", app, "Hi", text, time, NoticeLevel.HeldBack, true, smell)
    val memory = MemoryContents(listOf(held("a", "Gmail", 100), held("b", "Temu", 300, smell = "a link"), held("c", "Gmail", 200, text = "héllo 🐶 ${"x".repeat(5000)}")))
    val decoded = decodeMemory(encodeMemory(memory))
    expect("memory: round trip keys, newest first", decoded.heldBack.map { it.key }, listOf("b", "c", "a"))
    expect("memory: smell kept", decoded.heldBack[0].smell, "a link")
    expect("memory: no smell kept", decoded.heldBack[2].smell, null)
    expect("memory: emoji and long text", decoded.heldBack[1].text, ("héllo 🐶 " + "x".repeat(5000)).take(4000))
    expect("memory: everything else", decoded.heldBack[2], memory.heldBack[0])
    expect("memory: empty", decodeMemory(encodeMemory(MemoryContents())).isEmpty, true)
    val many = MemoryContents((1..250).map { held("k$it", "App", it.toLong()) })
    val kept = decodeMemory(encodeMemory(many)).heldBack
    expect("memory: limit", kept.size, MEMORY_HELD_LIMIT)
    expect("memory: limit keeps newest", kept.first().key, "k250")
    fun unreadable(name: String, block: () -> Unit) {
        val threw = try { block(); false } catch (e: MemoryUnreadable) { true }
        expect(name, threw, true)
    }
    unreadable("memory: newer version") { decodeMemory(byteArrayOf(0, 0, 0, 9, 0, 0, 0, 0)) }
    unreadable("memory: cut short") { decodeMemory(encodeMemory(memory).copyOf(30)) }
    unreadable("memory: extra bytes") { decodeMemory(encodeMemory(memory) + byteArrayOf(1)) }
    unreadable("memory: nonsense") { decodeMemory(byteArrayOf(1, 2, 3)) }

    val keys = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }
    val key1 = keys.generateKey()
    val key2 = keys.generateKey()
    val plain = encodeMemory(memory)
    val sealed1 = sealMemory(key1, plain)
    val sealed2 = sealMemory(key1, plain)
    expect("lock: opens", openMemory(key1, sealed1).contentEquals(plain), true)
    expect("lock: fresh IV each time", sealed1.contentEquals(sealed2), false)
    expect("lock: text not visible", String(sealed1, Charsets.ISO_8859_1).contains("Gmail"), false)
    unreadable("lock: wrong key") { openMemory(key2, sealed1) }
    unreadable("lock: changed byte") { openMemory(key1, sealed1.copyOf().also { it[it.size - 20] = (it[it.size - 20] + 1).toByte() }) }
    unreadable("lock: changed mark") { openMemory(key1, sealed1.copyOf().also { it[0] = 'X'.code.toByte() }) }
    unreadable("lock: cut short") { openMemory(key1, sealed1.copyOf(20)) }
    unreadable("lock: empty file") { openMemory(key1, ByteArray(0)) }

    expect("describe: nothing", describeMemory(MemoryContents(), "Biscuit"), "Biscuit remembers nothing about you right now.")
    expect("describe: one", describeMemory(MemoryContents(listOf(held("a", "Gmail", 1))), "Biscuit"),
        "Biscuit remembers 1 held-back notification, from Gmail. You can open or clear them in its pile.")
    expect("describe: two apps", describeMemory(memory, "Biscuit"),
        "Biscuit remembers 3 held-back notifications, from Temu and Gmail. You can open or clear them in its pile.")
    expect("describe: many apps", describeMemory(MemoryContents(listOf("A", "B", "C", "D", "E").mapIndexed { i, a -> held("$i", a, i.toLong()) }), "Rex"),
        "Rex remembers 5 held-back notifications, from E, D and 3 more. You can open or clear them in its pile.")

    // 0.10: routines and rituals
    val ny = java.util.TimeZone.getTimeZone("America/New_York")
    fun at(day: Int, hour: Int, minute: Int = 0): Long = java.util.Calendar.getInstance(ny).apply {
        clear(); set(2026, 10, day, hour, minute)
    }.timeInMillis
    expect("night: 11 PM to 7 AM", nightFrom(at(11, 23), at(12, 7), ny), Night(20261112, 23 * 60, 7 * 60))
    expect("night: after midnight", nightFrom(at(12, 1, 30), at(12, 9), ny), Night(20261112, 90, 9 * 60))
    expect("night: too short", nightFrom(at(11, 23), at(12, 2, 30), ny), null)
    expect("night: afternoon nap", nightFrom(at(11, 13), at(11, 18), ny), null)
    expect("night: long but fine", nightFrom(at(11, 18), at(12, 9), ny), Night(20261112, 18 * 60, 9 * 60))
    expect("night: way too long", nightFrom(at(11, 18), at(12, 11).plus(6 * 3_600_000L), ny), null)
    expect("night: ends in the afternoon", nightFrom(at(11, 23), at(12, 14), ny), null)
    expect("day number", dayNumber(at(11, 9), ny), 20261111)
    expect("evening: 1 AM belongs to the night before", eveningDay(at(12, 1), ny), 20261111)
    expect("evening: 10 PM", eveningDay(at(11, 22), ny), 20261111)

    expect("routine: defaults", learnRoutine(emptyList()), Routine(0, DEFAULT_BED_MINUTE, DEFAULT_WAKE_MINUTE))
    expect("routine: not learned with 2", learnRoutine(listOf(Night(1, 0, 0), Night(2, 0, 0))).learned, false)
    val three = listOf(Night(20261109, 23 * 60 + 30, 7 * 60), Night(20261110, 30, 7 * 60 + 30), Night(20261111, 23 * 60, 6 * 60 + 45))
    expect("routine: bedtime across midnight", learnRoutine(three), Routine(3, 23 * 60 + 30, 7 * 60))
    expect("routine: learned", learnRoutine(three).learned, true)
    expect("nights: same morning replaced", addNight(three, Night(20261111, 22 * 60, 6 * 60)).last(), Night(20261111, 22 * 60, 6 * 60))
    expect("nights: kept", (1..20).fold(emptyList<Night>()) { acc, d -> addNight(acc, Night(20261100 + d, 0, 0)) }.size, NIGHTS_KEPT)
    val usual = learnRoutine(emptyList())
    expect("bedtime: 10 PM", isBedtime(22 * 60, usual), true)
    expect("bedtime: 3 AM", isBedtime(3 * 60, usual), true)
    expect("bedtime: 7 AM is morning", isBedtime(7 * 60, usual), false)
    expect("bedtime: noon", isBedtime(12 * 60, usual), false)
    expect("bedtime: 9:29 PM", isBedtime(21 * 60 + 29, usual), false)

    // A whole night, with a quick look at the time at 3 AM.
    var r = wentAway(RoutineMemory(), at(11, 23), ny)
    var back = cameBack(r, at(12, 3), ny, quiet = false)
    expect("3 AM: no greeting", back.ritual, null)
    r = wentAway(back.memory, at(12, 3, 2), ny)
    expect("3 AM: night start kept", r.restStartAt, at(11, 23))
    back = cameBack(r, at(12, 7, 5), ny, quiet = false)
    expect("morning: greeted", back.ritual, Ritual.Morning)
    expect("morning: night learned", back.memory.nights, listOf(Night(20261112, 23 * 60, 7 * 60 + 5)))
    r = wentAway(back.memory, at(12, 7, 30), ny)
    expect("morning: a long visit resets the start", r.restStartAt, at(12, 7, 30))
    back = cameBack(r, at(12, 8), ny, quiet = false)
    expect("morning: once a day", back.ritual, null)
    val quietNight = cameBack(wentAway(RoutineMemory(), at(11, 23), ny), at(12, 7), ny, quiet = true)
    expect("quiet: no greeting", quietNight.ritual, null)
    expect("quiet: still learns", quietNight.memory.nights.size, 1)
    expect("quiet: greeting still owed later that morning", cameBack(quietNight.memory, at(12, 9), ny, false).ritual, Ritual.Morning)
    expect("owed greeting: gone the next day", homeShown(quietNight.memory, at(13, 9), ny, false).ritual, null)
    // Away all afternoon and evening in other apps, then a quick visit at 10:35 PM: the night starts then, not at 5:40 PM.
    r = wentAway(RoutineMemory(), at(11, 17, 40), ny)
    back = cameBack(r, at(11, 22, 35), ny, quiet = false)
    r = wentAway(back.memory, at(11, 22, 37), ny)
    expect("evening visit: night starts later", r.restStartAt, at(11, 22, 37))
    expect("evening visit: morning still greeted", cameBack(r, at(12, 7, 5), ny, false).ritual, Ritual.Morning)
    // The README's test on the virtual phone, step by step.
    r = wentAway(RoutineMemory(), at(11, 17, 40), ny)
    back = cameBack(r, at(11, 22, 15), ny, false)
    expect("readme: 10:15 PM, no ritual", back.ritual, null)
    expect("readme: goodnight when plugged", bedtimeDue(back.memory, at(11, 22, 16), ny, true, false), true)
    r = wentAway(back.memory, at(11, 22, 17), ny)
    back = cameBack(r, at(12, 7, 5), ny, false)
    expect("readme: morning", back.ritual, Ritual.Morning)
    r = wentAway(back.memory, at(12, 7, 6), ny)
    expect("readme: welcome back", cameBack(r, at(12, 10, 30), ny, false).ritual, Ritual.WelcomeBack)
    expect("welcome back: 2.5 hours", cameBack(wentAway(RoutineMemory(), at(11, 13), ny), at(11, 15, 30), ny, false).ritual, Ritual.WelcomeBack)
    expect("welcome back: 1 hour", cameBack(wentAway(RoutineMemory(), at(11, 13), ny), at(11, 14), ny, false).ritual, null)
    expect("welcome back: not at night", cameBack(wentAway(RoutineMemory(), at(11, 19), ny), at(11, 22), ny, false).ritual, null)
    expect("welcome back: not when quiet", cameBack(wentAway(RoutineMemory(), at(11, 13), ny), at(11, 16), ny, true).ritual, null)
    expect("welcome back: first time ever", cameBack(RoutineMemory(), at(11, 16), ny, false).ritual, null)

    expect("goodnight: 10:15 PM plugged", bedtimeDue(RoutineMemory(), at(11, 22, 15), ny, plugged = true, quiet = false), true)
    expect("goodnight: unplugged", bedtimeDue(RoutineMemory(), at(11, 22, 15), ny, plugged = false, quiet = false), false)
    expect("goodnight: quiet", bedtimeDue(RoutineMemory(), at(11, 22, 15), ny, plugged = true, quiet = true), false)
    val saidIt = saidGoodnight(RoutineMemory(), at(11, 22, 15), ny)
    expect("goodnight: once an evening", bedtimeDue(saidIt, at(12, 0, 30), ny, true, false), false)
    expect("goodnight: next evening", bedtimeDue(saidIt, at(12, 22, 15), ny, true, false), true)
    expect("goodnight: afternoon", bedtimeDue(RoutineMemory(), at(11, 15), ny, true, false), false)
    expect("goodnight: 6:30 AM isn't bedtime", bedtimeDue(RoutineMemory(), at(12, 6, 30), ny, true, false), false)

    expect("clock: midnight", clockText(0), "12:00 AM")
    expect("clock: 7 AM", clockText(420), "7:00 AM")
    expect("clock: 11:05 PM", clockText(23 * 60 + 5), "11:05 PM")
    expect("clock: noon", clockText(720), "12:00 PM")
    expect("morning line: plain", morningLine(7 * 60, 0, 80, false, null), "Good morning!")
    expect("morning line: all of it", morningLine(7 * 60, 3, 20, false, "Dentist at 9:30 AM"),
        "Good morning! I held 3 things back for you. First up: Dentist at 9:30 AM. I'm down to 20%, so I could use a snack.")
    expect("morning line: one thing, charging", morningLine(12 * 60 + 30, 1, 20, true, null), "Good afternoon! I held 1 thing back for you.")
    expect("rituals: never miss you", Personality.entries.all { p -> (linesFor(p, Cue.WelcomeBack) + linesFor(p, Cue.Goodnight)).none { it.lowercase().contains("miss") } }, true)

    expect("describe routine: none", describeRoutine(RoutineMemory()), "It hasn't learned your usual day yet.")
    expect("describe routine: learning", describeRoutine(RoutineMemory(nights = three.take(2))), "It's learning your usual day: 2 of 3 nights so far.")
    expect("describe routine: learned", describeRoutine(RoutineMemory(nights = three)),
        "From the last 3 nights, it has learned you usually settle down around 11:30 PM and get up around 7:00 AM.")

    val withRoutine = MemoryContents(listOf(held("a", "Gmail", 1)), RoutineMemory(three, 11, 22, 33, 20261111, 20261110, 20261112, 44))
    expect("memory v2: round trip", decodeMemory(encodeMemory(withRoutine)), withRoutine.copy(heldBack = withRoutine.heldBack))
    val v1 = java.io.ByteArrayOutputStream().also { java.io.DataOutputStream(it).use { out -> out.writeInt(1); out.writeInt(0) } }.toByteArray()
    expect("memory v1 still reads", decodeMemory(v1), MemoryContents())
    val v2 = java.io.ByteArrayOutputStream().also {
        java.io.DataOutputStream(it).use { out ->
            out.writeInt(2); out.writeInt(0); out.writeInt(0)
            out.writeLong(7); out.writeLong(8); out.writeLong(9); out.writeInt(20261111); out.writeInt(20261110)
        }
    }.toByteArray()
    expect("memory v2 still reads", decodeMemory(v2).routine, RoutineMemory(emptyList(), 7, 8, 9, 20261111, 20261110))

    // 0.11: the phone's own on/off signals. Unlocking records the night; the greeting waits for the home screen.
    var p = wentAway(RoutineMemory(), at(11, 23, 10), ny)
    p = phoneOn(p, at(12, 6, 50), ny)
    expect("unlock: night recorded", p.nights.size, 1)
    expect("unlock: greeting owed", p.greetDay, 20261112)
    expect("home: greeting given", homeShown(p, at(12, 7, 20), ny, false).ritual, Ritual.Morning)
    expect("home: given once", homeShown(homeShown(p, at(12, 7, 20), ny, false).memory, at(12, 7, 40), ny, false).ritual, null)
    expect("home: in Let me be, held", homeShown(p, at(12, 7, 20), ny, true).ritual, null)
    var w = phoneOn(wentAway(RoutineMemory(), at(11, 12), ny), at(11, 15), ny)
    expect("welcome: owed", w.welcomeAt, at(11, 15))
    expect("welcome: given soon after", homeShown(w, at(11, 15, 5), ny, false).ritual, Ritual.WelcomeBack)
    expect("welcome: too late", homeShown(w, at(11, 15, 40), ny, false).ritual, null)
    expect("welcome: too late clears it", homeShown(w, at(11, 15, 40), ny, false).memory.welcomeAt, 0L)
    w = phoneOn(wentAway(RoutineMemory(), at(11, 12), ny), at(11, 12, 30), ny)
    expect("welcome: short break", homeShown(w, at(11, 12, 31), ny, false).ritual, null)
    expect("memory: routine alone isn't empty", MemoryContents(routine = RoutineMemory(lastSeenAt = 5)).isEmpty, false)
    expect("describe memory: routine only", describeMemory(MemoryContents(routine = RoutineMemory(lastSeenAt = 5)), "Rex"),
        "Rex isn't holding back any notifications.\nIt hasn't learned your usual day yet.\n" +
            "It also notes when you last left its screen, so it can tell when you've been away or asleep.")

    // 0.11: weather and news from the Fetcher helper
    expect("rule: weather", parseFetch("what's the weather like today"), FetchRequest.Weather)
    expect("rule: weather short", parseFetch("weather"), FetchRequest.Weather)
    expect("rule: umbrella", parseFetch("do I need an umbrella"), FetchRequest.Weather)
    expect("rule: rain", parseFetch("is it going to rain today"), FetchRequest.Weather)
    expect("rule: news", parseFetch("what's the news"), FetchRequest.News)
    expect("rule: headlines", parseFetch("show me the headlines"), FetchRequest.News)
    expect("rule: catch me up", parseFetch("catch me up on the news"), FetchRequest.News)
    expect("rule: weather app still opens", parseFetch("open weather") is FetchRequest.Open, true)
    expect("rule: weekend weather searches", parseFetch("search for weather this weekend") is FetchRequest.WebSearch, true)
    expect("today's weather: plain", asksTodaysWeather("weather today"), true)
    expect("today's weather: jacket", asksTodaysWeather("should I wear a jacket"), true)
    expect("today's weather: weekend", asksTodaysWeather("weather like this weekend"), false)
    expect("today's weather: tomorrow", asksTodaysWeather("will it rain tomorrow"), false)
    expect("today's weather: not weather", asksTodaysWeather("best pizza near me"), false)
    val report = com.critter.contract.FetchedReport(
        "Columbus, Ohio, United States",
        listOf(com.critter.contract.DayWeather(20261111, "Rain, high 54°, low 41°"), com.critter.contract.DayWeather(20261112, "Clear")),
        listOf(com.critter.contract.Headline("A", "NPR", "https://a"), com.critter.contract.Headline("B", "BBC News", "https://b")),
        1_000_000L,
    )
    expect("weather for today", weatherFor(report, 20261112), "Clear")
    expect("weather: no day", weatherFor(report, 20261115), null)
    expect("weather: no report", weatherFor(null, 20261111), null)
    expect("weather say", weatherSay(report, 20261111), "Today in Columbus: rain, high 54°, low 41°.")
    expect("weather say: no place", weatherSay(report.copy(place = null), 20261111), "Today: rain, high 54°, low 41°.")
    expect("headlines: fresh", freshHeadlines(report, 1_000_000L + 3_600_000L).size, 2)
    expect("headlines: stale", freshHeadlines(report, 1_000_000L + 25 * 3_600_000L), emptyList<com.critter.contract.Headline>())
    expect("headlines: clock went back", freshHeadlines(report, 0L), emptyList<com.critter.contract.Headline>())
    expect("news say", newsSay(report.headlines), "Here's the latest from NPR and BBC News.")
    expect("news say: three", newsSay(report.headlines + com.critter.contract.Headline("C", "PBS NewsHour", "")),
        "Here's the latest from NPR, BBC News and PBS NewsHour.")
    expect("news say: none", newsSay(emptyList()), "I don't have any fresh headlines right now.")
    expect("morning line: weather", morningLine(7 * 60, 0, 80, false, "Standup at 9:00 AM", "Rain, high 54°, low 41°"),
        "Good morning! Today: rain, high 54°, low 41°. First up: Standup at 9:00 AM.")

    // 0.12: where the dog looks, and its moves
    expect("look: toward a touch, short", towardTouch(30f, 40f, 100f), Look(0.3f, 0.4f, 0f))
    expect("look: toward a touch, far, kept to 1", towardTouch(300f, 400f, 100f), Look(0.6f, 0.8f, 0f))
    expect("look: no size", towardTouch(3f, 4f, 0f), Look(0f, 0f, 0f))
    val right = Look(1f, 0f, 0f)
    expect("look: just touched", lookFor(500L, right, 3f, attentive = false, eating = false), Look(1f, 0f, 0f))
    expect("look: then at you", lookFor(4_000L, right, 3f, false, false), Look(0f, 0f, 0f))
    val resting = lookFor(60_000L, right, 3f, false, false)
    expect("look: at rest, soft lids", resting.lid > 0.2f && resting.lid < 0.5f, true)
    expect("look: at rest, mostly low", resting.y > 0.2f, true)
    expect("look: at rest, not far sideways", kotlin.math.abs(resting.x) <= 0.35f, true)
    expect("look: at rest, it drifts", lookFor(60_000L, null, 3f, false, false) != lookFor(60_000L, null, 9f, false, false), true)
    expect("look: never touched", lookFor(-1L, null, 3f, false, false).lid > 0f, true)
    expect("look: excited looks at you", lookFor(60_000L, right, 3f, attentive = true, eating = false), Look(0f, 0f, 0f))
    expect("look: eating watches the bowl", lookFor(60_000L, null, 3f, false, eating = true).y > 0.5f, true)
    expect("stretch: starts and ends at rest", stretchAmount(0f) + stretchAmount(1f) < 0.001f, true)
    expect("stretch: full in the middle", stretchAmount(0.5f) > 0.99f, true)
    expect("stretch: yawn in the middle", listOf(0.2f, 0.5f, 0.9f).map { yawning(it) }, listOf(false, true, false))
    expect("turn: front", turnSqueeze(0f) > 0.99f, true)
    expect("turn: sliver halfway", turnSqueeze(0.5f), 0.06f)
    expect("turn: side", turnSqueeze(1f) > 0.99f, true)
    expect("turn: which view", listOf(0.2f, 0.6f).map { showsSide(it) }, listOf(false, true))
    expect("circle: starts facing you", circleSqueeze(0f) > 0.99f, true)
    expect("circle: half a turn flips", circleSqueeze(0.25f) < -0.99f, true)
    expect("circle: never zero", (0..100).all { kotlin.math.abs(circleSqueeze(it / 100f)) >= 0.06f }, true)
    expect("circle: ends facing you", circleSqueeze(1f) > 0.99f, true)

    // 0.13: warnings that reach the owner outside the home screen
    val scamText = BroughtItem("k1", "com.msg", "Messages", "555-0142", "Verify your account at http://12.34.56.78/a",
        0L, NoticeLevel.Normal, held = false, smell = smellTest("555-0142", "Verify your account at http://12.34.56.78/a"))
    val scamWarn = scamWarning(scamText, "Buddy")
    expect("warning: scam title", scamWarn?.title, "Buddy: something smells off")
    expect("warning: scam text", scamWarn?.text,
        "Messages · 555-0142: its link hides where it really goes. That doesn't prove it's a scam, but check before you tap anything in it.")
    expect("warning: scam opens the pile", scamWarn?.opens, WarningOpens.Pile)
    expect("warning: scam updates quietly", scamWarn?.buzzAgain, false)
    expect("warning: locked screen shows nothing from the message",
        listOf("555", "Messages", "link", "http").none { scamWarn!!.lockScreenText.contains(it) }, true)
    expect("warning: same message, same id", scamWarning(scamText.copy(text = "new"), "Buddy")?.id, scamWarn?.id)
    expect("warning: other message, other id", scamWarning(scamText.copy(key = "k2"), "Buddy")?.id == scamWarn?.id, false)
    expect("warning: nothing smells, no warning", scamWarning(scamText.copy(smell = null), "Buddy"), null)
    expect("warning: held back, no warning", scamWarning(scamText.copy(held = true), "Buddy"), null)
    expect("warning: no title", scamWarning(scamText.copy(title = " "), "Buddy")?.text?.startsWith("Messages: its link"), true)
    val longTitle = scamWarning(scamText.copy(title = "A".repeat(80)), "Buddy")!!.text
    expect("warning: long title cut short", longTitle.startsWith("Messages · " + "A".repeat(39) + "…: its link"), true)
    val fakedCall = ScreenedCall(1, "555-0100", null, CallVerdict.Faked, silenced = true, time = 0L)
    expect("warning: faked caller", fakedCallWarning(fakedCall, "Buddy")?.text,
        "The phone network says 555-0100 isn't the caller's real number. It may be someone pretending to be a caller you trust. I kept it quiet.")
    expect("warning: faked caller opens the guard", fakedCallWarning(fakedCall, "Buddy")?.opens, WarningOpens.Guard)
    expect("warning: only faked callers", listOf(CallVerdict.Known, CallVerdict.Unknown, CallVerdict.Private)
        .map { fakedCallWarning(fakedCall.copy(verdict = it), "Buddy") }, listOf(null, null, null))
    expect("warning: test says nothing is wrong", testWarning("Buddy").text.startsWith("Nothing is wrong."), true)
    // The rule: warnings only. Nothing it can post asks for attention or says it misses anyone.
    val everyWarning = listOf(scamWarn!!, fakedCallWarning(fakedCall, "Buddy")!!, testWarning("Buddy"))
    expect("warning: never needy", everyWarning.none { w ->
        listOf("miss", "come back", "lonely", "haven't seen").any { (w.title + w.text + w.lockScreenText).lowercase().contains(it) }
    }, true)

    // 0.14: when it speaks aloud, and what it says
    val calm = SpeakingConditions(letMeBe = false, doNotDisturb = false, ringerSilenced = false, inCall = false)
    expect("talk: silent by default", TalkLevel.byId(null), TalkLevel.Silent)
    expect("talk: silent never speaks", maySpeak(TalkLevel.Silent, calm), false)
    expect("talk: speaks when it matters", maySpeak(TalkLevel.Important, calm), true)
    expect("talk: quiet when asked to be", listOf(calm.copy(letMeBe = true), calm.copy(doNotDisturb = true),
        calm.copy(ringerSilenced = true), calm.copy(inCall = true)).map { maySpeak(TalkLevel.Important, it) },
        listOf(false, false, false, false))
    val dadText = BroughtItem("k9", "com.msg", "Messages", "Dad", "Call me when you can", 0L, NoticeLevel.Important, false, null)
    expect("talk: important, who and where", spokenArrival(dadText, locked = false), "Dad, in Messages!")
    expect("talk: never the message itself", spokenArrival(dadText, false)!!.contains("Call me"), false)
    expect("talk: locked names nothing", spokenArrival(dadText, locked = true), "Something important just arrived!")
    expect("talk: important, no title", spokenArrival(dadText.copy(title = ""), false), "Something important from Messages!")
    expect("talk: ordinary things aren't spoken", spokenArrival(dadText.copy(level = NoticeLevel.Normal), false), null)
    expect("talk: held back isn't spoken", spokenArrival(dadText.copy(held = true), false), null)
    expect("talk: smells off", spokenArrival(scamText, false), "Careful. Something from Messages smells off.")
    expect("talk: smells off, locked", spokenArrival(scamText, true), "Careful. Something that just arrived smells off.")

    // 0.15: listening, and the voice's timing
    expect("listen: on the phone when it can", chooseListenWay(true, false), ListenWay.OnDevice)
    expect("listen: on the phone even if the service is allowed", chooseListenWay(true, true), ListenWay.OnDevice)
    expect("listen: service only with a yes", chooseListenWay(false, true), ListenWay.SpeechService)
    expect("listen: otherwise ask first", chooseListenWay(false, false), ListenWay.AskFirst)
    expect("listen: the question names Google", SPEECH_SERVICE_QUESTION.contains("Google"), true)
    expect("listen: every problem has a line", HearingProblem.entries.all { hearingLine(it).isNotBlank() }, true)
    expect("voice: waits for the chime", ANNOUNCE_DELAY_MILLIS in 1_000L..3_000L, true)

    // 0.16: the face
    expect("look: main look by default", CritterLook.byId(null), CritterLook.Main)
    expect("look: play area by its id", CritterLook.byId("play"), CritterLook.PlayArea)
    expect("face: dots by default", FaceStyle.byId(null), FaceStyle.Dots)
    expect("face: nine styles", FaceStyle.entries.size, 9)
    expect("face: every style found by its id", FaceStyle.entries.all { FaceStyle.byId(it.id) == it }, true)
    expect("face: grounds are solid colours", FaceStyle.entries.all { (it.ground ushr 24) == 0xFFL }, true)
    var faceTrouble = ""
    fun inside(x: Float, y: Float) = x.isFinite() && y.isFinite() && x in -40f..240f && y in -40f..240f
    for (style in FaceStyle.entries) for (state in FaceState.entries) {
        val pose = FacePose()
        pose.settle(state)
        repeat(30) {
            pose.step(state, 0.07f)
            for (mark in faceMarks(style, pose)) {
                val ok = when (mark) {
                    is Mark.Shape -> mark.contours.all { c -> c.all { inside(it.x, it.y) } } && mark.alpha.isFinite()
                    is Mark.Dot -> inside(mark.x, mark.y) && mark.r.isFinite() && mark.r >= 0f
                    is Mark.Glow -> inside(mark.x, mark.y) && mark.r > 0f
                }
                if (!ok && faceTrouble.isEmpty()) faceTrouble = "$style $state"
            }
        }
    }
    expect("face: every style draws every state inside its square", faceTrouble, "")
    expect("face: away is invisible", FacePose().apply { settle(FaceState.Away) }.alpha, 0f)
    expect("face: attention is fully shown", FacePose().apply { settle(FaceState.Attention) }.alpha, 1f)
    expect("face: eyes shut in privacy mode", FacePose().apply { settle(FaceState.Private) }.let { it.open < 0.05f && it.shut > 0.95f }, true)
    expect("face: sleep is not privacy", FacePose().apply { settle(FaceState.Asleep) }.shut < 0.05f, true)
    expect("face: eyes open to listen", FacePose().apply { settle(FaceState.Listening) }.open > 0.95f, true)
    expect("face: a shadow's mouth shows only when it talks",
        faceMarks(FaceStyle.Shadow, FacePose().apply { settle(FaceState.Attention) }).size, 2)
    expect("face: unsure replies look puzzled", faceForReply("I couldn't find any photos last week."), FaceState.Huh)
    expect("face: ordinary replies don't", faceForReply("Opening Camera."), FaceState.Attention)
    expect("face: typed replies talk briefly", silentTalkMillis("x".repeat(500)), 3_000L)

    // 0.17 and 0.19: visits. A mock screen the size of the Galaxy A15 (411 × 850 dp between the bars).
    val vw = 411f
    val vh = 850f
    val mockIcons = listOf(55f, 138f, 221f, 304f).mapIndexed { i, x -> IconSpot("app$i", Spot(x / vw, 666f / vh, (x + 52f) / vw, 718f / vh)) }
    val mockClock = Spot(24f / vw, 16f / vh, 176f / vw, 82f / vh)
    val mockScene = VisitScene(aspect = vh / vw, clock = mockClock, icons = mockIcons, appsTop = 662f / vh)
    val aspect = mockScene.aspect
    // Is the middle of the body (a circle a quarter of its drawing's size) out of sight?
    fun outOfSight(v: Visit, p: VisitPose): Boolean {
        val a = p.angle * kotlin.math.PI.toFloat() / 180f
        val (cx, cyW) = if (p.view == BodyView.Above) p.x to p.y * aspect
        else (p.x + kotlin.math.sin(a) * 0.35f * p.size) to (p.y * aspect - kotlin.math.cos(a) * 0.35f * p.size)
        val r = 0.25f * p.size
        val bottom = (v.hideBelow ?: 1f) * aspect
        return cx + r < 0f || cx - r > 1f || cyW + r < 0f || cyW - r > bottom
    }
    var visitTrouble = ""
    val anglesSeen = HashSet<Float>()
    var frontKinds = HashSet<VisitKind>()
    for (kind in VisitKind.entries) for (seed in 0 until 60) {
        val v = planVisit(kotlin.random.Random(seed), kind, mockScene)
        val name = "$kind $seed"
        if (v.kind != kind) visitTrouble = "$name planned as ${v.kind}"
        if (!outOfSight(v, visitAt(v, 0f))) visitTrouble = "$name starts in sight"
        if (!outOfSight(v, visitAt(v, v.seconds))) visitTrouble = "$name ends in sight"
        if (v.seconds !in 3f..30f) visitTrouble = "$name lasts ${v.seconds} s"
        if (v.steps.any { it.size !in 0.1f..1.6f || it.seconds <= 0f }) visitTrouble = "$name has a bad step"
        if (v.front) frontKinds += kind
        v.steps.forEach { anglesSeen += it.angle }
        // Smooth: no jumps from one moment to the next, in place or in heading.
        var t = 0f
        var before = visitAt(v, 0f)
        while (t < v.seconds) {
            t += 0.05f
            val now = visitAt(v, t)
            if (abs(now.x - before.x) > 0.1f || abs(now.y - before.y) * aspect > 0.1f) visitTrouble = "$name jumps at $t s"
            if (abs(now.angle - before.angle) > 45f) visitTrouble = "$name turns too fast at $t s"
            before = now
        }
        // Pawing at things: the paw lands on the clock or the icon.
        for ((i, step) in v.steps.withIndex()) {
            val poke = step.poke ?: continue
            val u = step.size / 100f
            val target = if (poke.target == PokeTarget.Clock) mockClock else mockIcons.first { it.key == poke.key }.spot
            val (px, py) = if (step.doing == VisitDoing.Swat) {
                val dir = if (step.facingRight) -1f else 1f
                (step.x + dir * SWAT_PAW_X * u) to (step.y + SWAT_PAW_Y * u / aspect)
            } else {
                // Batting upside down from the top: mirrored and turned over.
                (step.x + BAT_PAW_X * u) to (step.y - BAT_PAW_Y * u / aspect)
            }
            val slack = 0.02f
            if (px !in target.left - slack..target.right + slack || py !in target.top - slack..target.bottom + slack) {
                visitTrouble = "$name step $i paws at ($px, $py), not ${poke.target}"
            }
            if (swipesIn(step.seconds) < 2) visitTrouble = "$name step $i has too few swipes"
        }
    }
    expect("visits: come into sight, do something, go", visitTrouble, "")
    expect("visits: only the ones playing with the screen come in front", frontKinds, setOf(VisitKind.SwatClock, VisitKind.BatClock, VisitKind.PawIcon))
    expect("visits: walls and the ceiling are floors too", anglesSeen.containsAll(listOf(0f, 90f, -90f, 180f)), true)

    // The deck: every kind once before any comes again, never twice in a row.
    val deck = VisitDeck(kotlin.random.Random(1))
    val awake = VisitKind.entries.filter { !it.sleepy }
    val firstRound = (awake.indices).map { deck.next(mockScene, sleepy = false) }
    expect("visits: each kind once before any repeat", firstRound.toSet(), awake.toSet())
    val dealt = (0 until 300).map { deck.next(mockScene, sleepy = false) }
    expect("visits: never the same twice in a row", dealt.zipWithNext().none { (a, b) -> a == b }, true)
    val bare = VisitScene(aspect = 2f)
    expect("visits: no pinned apps, no pawing at them", (0 until 100).none { deck.next(bare, false) == VisitKind.PawIcon }, true)
    val sleepyDeck = VisitDeck(kotlin.random.Random(2))
    val tired = (0 until 20).map { sleepyDeck.next(mockScene, sleepy = true) }
    expect("visits: sleepy ones nap", tired.all { it.sleepy } && tired.toSet().size == 2, true)

    // Paw timing and the wobble it causes.
    val swat = 3 * PAW_SWIPE + PAW_REST
    expect("visits: paw at rest to start", pawSwing(0f, swat), 0f)
    expect("visits: paw out at the hit", pawSwing(PAW_HIT + 0.02f, swat), 1f)
    expect("visits: paw back after the last swipe", pawSwing(swat - 0.05f, swat), 0f)
    expect("visits: no wobble before the first hit", pokeWobble(0.05f, swat), 0f)
    expect("visits: a hit wobbles", abs(pokeWobble(PAW_HIT + 0.06f, swat)) > 0.5f, true)
    expect("visits: the wobble dies away", abs(pokeWobble(swat, swat)) < 0.1f, true)
    // Placing the body: its feet land where the plan says.
    val place = placeBody(VisitPose(0.25f, 0.6f, 0.4f, 90f, BodyView.Side, VisitDoing.Walk, true), 400f, 800f)
    expect("visits: feet placed", listOf(place.translationX + place.pivotX * 400f, place.translationY + place.pivotY * 400f, place.rotation).map { kotlin.math.round(it) }, listOf(100f, 480f, 90f))
    expect("visits: the first one comes soon", (0 until 50).all { nextVisitDelayMillis(kotlin.random.Random(it), true) in 15_000L..40_000L }, true)
    expect("visits: then every minute or two", (0 until 50).all { nextVisitDelayMillis(kotlin.random.Random(it), false) in 60_000L..150_000L }, true)

    // 0.17.1: telling a bump from a swing from a walk (16 readings a second, like the real sensor)
    fun movements(seconds: Float, signal: (Float) -> Float): List<Moved> {
        val reader = MotionReader()
        val out = mutableListOf<Moved>()
        var t = 0f
        while (t < seconds) {
            reader.feed(9.81f + signal(t), 100_000L + (t * 1000).toLong())?.let { out += it }
            t += 0.0625f
        }
        return out
    }
    expect("motion: lying still is nothing", movements(20f) { 0f }, emptyList<Moved>())
    expect("motion: a hand's small tremble is nothing", movements(20f) { 0.4f * kotlin.math.sin(it * 23f) }, emptyList<Moved>())
    expect("motion: a pickup is a jostle", movements(5f) { if (it in 1f..1.2f) 3.5f else 0f }, listOf(Moved.Jostle))
    expect("motion: a big swing is a swing", movements(5f) { if (it in 1f..1.3f) 12f else 0f }, listOf(Moved.Swing))
    val walking = movements(20f) { 3f * kotlin.math.max(0f, kotlin.math.sin(it * 2f * kotlin.math.PI.toFloat() * 1.8f)) }
    expect("motion: steady steps are a walk, said once", walking.count { it == Moved.Walk }, 1)
    expect("motion: walking isn't a swing", walking.none { it == Moved.Swing }, true)
    val jolts = run {
        val r = kotlin.random.Random(7)
        var at = 0.5f
        val list = mutableListOf<Float>()
        while (at < 20f) { list += at; at += 0.1f + r.nextFloat() * 1.4f }
        list
    }
    expect("motion: uneven jolts aren't walking",
        movements(20f) { t -> if (jolts.any { t >= it && t < it + 0.12f }) 3f else 0f }.none { it == Moved.Walk }, true)

    // 0.18: "remember that..."
    expect("remember: plain", parseMemoryAsk("remember my locker is 112"), MemoryAsk.Remember("my locker is 112"))
    expect("remember: that", parseMemoryAsk("Remember that Mom's birthday is March 3."), MemoryAsk.Remember("Mom's birthday is March 3"))
    expect("remember: polite", parseMemoryAsk("hey can you please remember I parked on level 3"), MemoryAsk.Remember("I parked on level 3"))
    expect("remember: don't forget", parseMemoryAsk("don't forget the wifi password is fluffy42"), MemoryAsk.Remember("the wifi password is fluffy42"))
    expect("remember: at the end", parseMemoryAsk("my locker is 112, remember that"), MemoryAsk.Remember("my locker is 112"))
    expect("remember: keep in mind", parseMemoryAsk("keep in mind that I'm allergic to cats"), MemoryAsk.Remember("I'm allergic to cats"))
    expect("remember: not a store", parseMemoryAsk("store hours"), null)
    expect("remember: not a call", parseMemoryAsk("call mom"), null)
    expect("remember: not a timer", parseMemoryAsk("5 minute timer"), null)
    expect("forget: one", parseMemoryAsk("forget my locker"), MemoryAsk.Forget("my locker"))
    expect("forget: about", parseMemoryAsk("forget about the wifi password"), MemoryAsk.Forget("the wifi password"))
    expect("forget: everything isn't done by voice", parseMemoryAsk("forget everything"), MemoryAsk.ForgetAll)
    expect("list: what do you remember", parseMemoryAsk("what do you remember about me?"), MemoryAsk.ListAll)
    expect("list: what did I tell you", parseMemoryAsk("what did I tell you to remember"), MemoryAsk.ListAll)
    expect("question: a question", parseMemoryAsk("what's my locker number?"), MemoryAsk.Question("what's my locker number"))

    expect("you form: my", youForm("my locker is 112"), "your locker is 112")
    expect("you form: I", youForm("I parked on level 3"), "you parked on level 3")
    expect("you form: I'm", youForm("I'm allergic to cats"), "you're allergic to cats")
    expect("you form: capital My", factLine(Fact(1, "My bike lock is 4471")), "Your bike lock is 4471")
    expect("you form: others stay", youForm("Mom's birthday is March 3"), "Mom's birthday is March 3")

    val facts = listOf(
        Fact(1, "my locker is 112"),
        Fact(2, "Mom's birthday is March 3"),
        Fact(3, "I parked on level 3"),
        Fact(4, "the wifi password is fluffy42"),
        Fact(5, "my dentist is Dr. Patel"),
    )
    fun recalled(q: String) = recall(q, facts).map { it.id }
    expect("recall: locker number", recalled("what's my locker number"), listOf(1L))
    expect("recall: birthday", recalled("when is mom's birthday"), listOf(2L))
    expect("recall: parking", recalled("where did I park"), listOf(3L))
    expect("recall: wifi", recalled("what's the wifi password?"), listOf(4L))
    expect("recall: who's my dentist", recalled("who's my dentist"), listOf(5L))
    expect("recall: nothing about the weather", recalled("what's the weather"), emptyList<Long>())
    expect("recall: nothing for an empty question", recalled("what is it"), emptyList<Long>())

    fun says(ask: String, private: Boolean = false) = answerMemory(parseMemoryAsk(ask)!!, facts, 100, private, "Rex")?.say
    expect("answer: recall", says("what's my locker number?"), "You told me your locker is 112!")
    expect("answer: unknown question goes on", says("what's the weather"), null)
    expect("answer: remember", says("remember my bike lock is 4471"), "Got it! I'll remember your bike lock is 4471.")
    expect("answer: already", says("remember my locker is 112"), "Ooh, I already know that one: your locker is 112!")
    expect("answer: newer replaces older", says("remember my locker is 113"), "Got it! Your locker is 113 now, not what you told me before.")
    val replaced = answerMemory(MemoryAsk.Remember("my locker is 113"), facts, 100, false, "Rex")!!.change!!(facts)
    expect("answer: the old locker is gone", replaced.map { it.said }.contains("my locker is 112"), false)
    expect("answer: the new one is kept", replaced.last(), Fact(100, "my locker is 113"))
    expect("answer: not in privacy mode", says("remember my bike lock is 4471", private = true),
        "I'm in privacy mode, so I'm not taking in anything new. Ask me again after.")
    expect("answer: privacy mode still answers", says("where did I park?", private = true), "You told me you parked on level 3!")
    expect("answer: forget", says("forget the wifi password"), "Okay, I've forgotten that the wifi password is fluffy42!")
    expect("answer: forget removes it",
        answerMemory(MemoryAsk.Forget("the wifi password"), facts, 100, false, "Rex")!!.change!!(facts).map { it.id }, listOf(1L, 2L, 3L, 5L))
    expect("answer: forget nothing", says("forget my passport"), "Hmm! I don't remember anything about your passport.")
    expect("answer: list many", says("what do you remember?"), "You've told me 5 things. They're all in Controls → Memory, where you can forget any of them.")
    expect("answer: list a few", answerMemory(MemoryAsk.ListAll, facts.take(2), 100, false, "Rex")!!.say,
        "You told me your locker is 112, and Mom's birthday is March 3!")
    expect("answer: list none", answerMemory(MemoryAsk.ListAll, emptyList(), 100, false, "Rex")!!.say,
        "You haven't told me anything to remember yet. Try \"remember my locker is 112\".")
    expect("personal: my", looksPersonalQuestion("what's my passport number?"), true)
    expect("personal: not personal", looksPersonalQuestion("what's the weather"), false)
    expect("personal: not a question", looksPersonalQuestion("open my camera"), false)
    expect("face: remembering looks pleased", faceForReply("Got it! I'll remember your locker is 112."), FaceState.Happy)

    val withFacts = MemoryContents(facts = facts)
    expect("memory v4: round trip", decodeMemory(encodeMemory(withFacts)), withFacts)
    expect("memory v4: facts aren't empty", withFacts.isEmpty, false)
    expect("describe: facts", describeMemory(withFacts, "Rex"),
        "Rex isn't holding back any notifications.\nRex remembers 5 things you told it to remember, listed below.")
    expect("personal: someone's", looksPersonalQuestion("when is Dad's birthday"), true)
    expect("personal: where did I", looksPersonalQuestion("where did I park?"), true)
    expect("personal: how do I is a request", looksPersonalQuestion("how do I get downtown"), false)

    // 0.20: personality. Every styled line, in every style.
    val you = "your locker is 112"
    fun everyLine(p: Personality): List<String> =
        Cue.entries.flatMap { linesFor(p, it) } +
            listOf(firstHello(p, "Rex"), sampleLine(p, "Rex")) +
            Mood.entries.flatMap { m -> listOf(true, false).flatMap { plugged -> listOf(15, 80).mapNotNull { moodCaption(p, m, it, plugged) } } } +
            listOf(
                morningLine(7 * 60, 3, 20, false, "Dentist at 9:30 AM", "Rain, high 54°", p),
                morningLine(13 * 60, 1, 80, true, null, null, p),
                arrivalWords(p, "Messages", smellsOff = true, important = false),
                arrivalWords(p, "Messages", smellsOff = false, important = true),
                arrivalWords(p, "Messages", smellsOff = false, important = false),
                importantSpoken(p, null, null), importantSpoken(p, "Messages", ""), importantSpoken(p, "Messages", "Dad"),
                callWords(p, "Mom", known = true, faked = false, hidden = false, quiet = ""),
                callWords(p, "555-0000", known = false, faked = true, hidden = false, quiet = " I kept it quiet."),
                callWords(p, "", known = false, faked = false, hidden = true, quiet = ""),
                callWords(p, "555-9999", known = false, faked = false, hidden = false, quiet = ""),
                rememberedLine(p, you), replacedLine(p, you), alreadyRememberLine(p, you), toldLine(p, you), forgotLine(p, you),
                nothingAboutLine(p, "your passport"), dontRememberLine(p),
                inVoice(p, ASK_WHAT), inVoice(p, CANT_FETCH), inVoice(p, CHECKUP_OPENS),
                inVoice(p, "Opening Camera.", kotlin.random.Random(0)), inVoice(p, "Calling Mom.", kotlin.random.Random(1)),
            )
    var lineTrouble = ""
    // Never guilt, never "I missed you", never the word the marketing mustn't use either.
    val banned = listOf("miss", "lonely", "alone", "companion", "finally", "at last", "ignored", "forgot about me", "where were you")
    for (p in Personality.entries) {
        for (said in everyLine(p)) {
            if (said.isBlank()) lineTrouble = "$p has an empty line"
            if (said.length > 150) lineTrouble = "$p is long-winded: $said"
            banned.firstOrNull { said.lowercase().contains(it) }?.let { lineTrouble = "$p says \"$it\": $said" }
        }
        for (cue in Cue.entries) if (linesFor(p, cue).toSet().size < 3) lineTrouble = "$p has too few lines for $cue"
    }
    expect("personality: every line is fit to say", lineTrouble, "")
    expect("personality: calm never shouts", everyLine(Personality.Calm).filter { it.contains("!") }, listOf("Oh! That's fast."))
    expect("personality: dry never shouts", everyLine(Personality.Dry).none { it.contains("!") }, true)
    expect("personality: bouncy does", everyLine(Personality.Bouncy).count { it.contains("!") } >= 20, true)
    expect("personality: the three sound different", Cue.entries.all { c -> Personality.entries.map { linesFor(it, c).toSet() }.let { (a, b, d) -> (a intersect b).isEmpty() && (a intersect d).isEmpty() && (b intersect d).isEmpty() } }, true)
    expect("personality: an older install stays bouncy", Personality.byId(null), Personality.Bouncy)
    expect("personality: found by id", Personality.entries.all { Personality.byId(it.id) == it }, true)
    // A warning says the same thing in every style.
    expect("personality: a bad smell is named in every style", Personality.entries.all { arrivalWords(it, "Messages", true, false).contains("Something from Messages smells off") }, true)
    expect("personality: a faked number is named in every style", Personality.entries.all { callWords(it, "555-0000", false, true, false, "").contains("number is faked: 555-0000") }, true)
    expect("personality: a spoken warning is the same in every style",
        Personality.entries.map { spokenArrival(scamText, false, it) }.toSet().size, 1)
    // Requests stay clear: the action and what it's for are always in the reply.
    var voiceTrouble = ""
    for (p in Personality.entries) for (seed in 0 until 40) {
        val said = inVoice(p, "Opening Camera.", kotlin.random.Random(seed))
        if (!said.contains("Opening Camera")) voiceTrouble = "$p lost the point: $said"
    }
    expect("personality: fetch replies keep their point", voiceTrouble, "")
    expect("personality: calm replies are plain", inVoice(Personality.Calm, "Opening Camera."), "Opening Camera.")
    expect("personality: bouncy replies bounce", (0 until 40).map { inVoice(Personality.Bouncy, "Opening Camera.", kotlin.random.Random(it)) }.toSet(), setOf("Opening Camera!", "On it! Opening Camera!"))
    expect("personality: dry replies, now and then", (0 until 40).map { inVoice(Personality.Dry, "Opening Camera.", kotlin.random.Random(it)) }.toSet(), setOf("Opening Camera.", "Opening Camera. As requested."))
    expect("personality: other replies are left alone", Personality.entries.map { inVoice(it, "I found 3 photos last week.") }.toSet().size, 1)
    // The face still reads each style's replies.
    expect("personality: remembering looks pleased in every style", Personality.entries.map { faceForReply(rememberedLine(it, you)) }.toSet(), setOf(FaceState.Happy))
    expect("personality: replacing looks pleased in every style", Personality.entries.map { faceForReply(replacedLine(it, you)) }.toSet(), setOf(FaceState.Happy))
    expect("personality: forgetting looks pleased in every style", Personality.entries.map { faceForReply(forgotLine(it, you)) }.toSet(), setOf(FaceState.Happy))
    expect("personality: not knowing looks puzzled in every style",
        Personality.entries.flatMap { listOf(inVoice(it, CANT_FETCH), dontRememberLine(it), nothingAboutLine(it, "x")) }.map { faceForReply(it) }.toSet(), setOf(FaceState.Huh))
    expect("personality: dry keeps a straight face", Personality.Dry.face(FaceState.Happy), FaceState.Attention)
    expect("personality: the others beam", listOf(Personality.Calm, Personality.Bouncy).map { it.face(FaceState.Happy) }.toSet(), setOf(FaceState.Happy))
    expect("personality: only happiness is flattened", FaceState.entries.filter { Personality.Dry.face(it) != it }, listOf(FaceState.Happy))
    // The face: bouncy gets there sooner and smiles wider.
    fun smileAfter(p: Personality, seconds: Float): Float {
        val pose = FacePose()
        pose.tempo = p.faceTempo
        pose.cheer = p.faceCheer
        pose.settle(FaceState.Rest)
        var t = 0f
        while (t < seconds) { pose.step(FaceState.Attention, 0.02f); t += 0.02f }
        return pose.smile
    }
    expect("personality: bouncy smiles widest, dry least",
        smileAfter(Personality.Bouncy, 3f) > smileAfter(Personality.Calm, 3f) && smileAfter(Personality.Calm, 3f) > smileAfter(Personality.Dry, 3f), true)
    expect("personality: a smile never overshoots", FaceState.entries.all { st -> FacePose().apply { cheer = Personality.Bouncy.faceCheer; settle(st) }.smile <= 1f }, true)
    val plainPose = FacePose().apply { settle(FaceState.Happy) }
    expect("personality: a face with no personality is as designed", kotlin.math.round(plainPose.smile * 100f), 90f)
    // Visits: its favourites come round twice as often, never back to back.
    var favTrouble = ""
    for (p in Personality.entries) {
        val favs = visitFavourites(p)
        if (favs.size != 6 || favs.any { it.sleepy }) favTrouble = "$p has odd favourites"
        val favDeck = VisitDeck(kotlin.random.Random(p.ordinal + 5))
        val round = awake.size + favs.size
        val dealtP = (0 until round * 40).map { favDeck.next(mockScene, sleepy = false, favourites = favs) }
        if (dealtP.zipWithNext().any { (a, b) -> a == b }) favTrouble = "$p repeats a visit back to back"
        val counts = dealtP.groupingBy { it }.eachCount()
        if (awake.any { it !in counts }) favTrouble = "$p never does ${awake.first { it !in counts }}"
        val favShare = favs.sumOf { counts[it] ?: 0 }.toFloat() / favs.size
        val restShare = (awake - favs).sumOf { counts[it] ?: 0 }.toFloat() / (awake.size - favs.size)
        if (favShare / restShare !in 1.6f..2.2f) favTrouble = "$p favours by ${favShare / restShare}"
    }
    expect("personality: favourite visits come twice as often", favTrouble, "")
    expect("personality: each has its own favourites", Personality.entries.flatMap { visitFavourites(it) }.toSet().size, 18)

    // 0.21: hands. Things it finishes on its own, the rules for what it may do, and the list of what it did.
    fun asks(vararg said: String) = said.map { parseFetchDetailed(it) }
    fun allAre(want: FetchRequest, vararg said: String): String =
        asks(*said).zip(said).filter { (got, _) -> got.request != want || !got.sure }.joinToString { (got, words) -> "\"$words\" gave ${got.request}" }
    expect("hands: flashlight on", allAre(FetchRequest.Flashlight(true), "turn on the flashlight", "flashlight", "turn the torch on", "flashlight on", "hey, turn on my flashlight please", "I need some light", "switch the light on"), "")
    expect("hands: flashlight off", allAre(FetchRequest.Flashlight(false), "turn off the flashlight", "flashlight off", "turn the flashlight off", "switch off the torch"), "")
    expect("hands: pause", allAre(FetchRequest.Media(MediaAction.Pause), "pause", "pause it", "pause the music", "stop the music", "stop playing", "pause this song"), "")
    expect("hands: play again", allAre(FetchRequest.Media(MediaAction.Play), "resume", "play", "unpause", "continue the music", "resume playback"), "")
    expect("hands: next", allAre(FetchRequest.Media(MediaAction.Next), "next", "skip", "skip this song", "next song", "play the next track", "skip it", "next one"), "")
    expect("hands: previous", allAre(FetchRequest.Media(MediaAction.Previous), "previous", "previous song", "go back a song", "play the last song", "the song before"), "")
    expect("hands: any music", allAre(FetchRequest.PlayMusic("", ""), "play some music", "play music", "put on some music", "put some music on", "play something", "listen to music"), "")
    expect("hands: play a thing", parseFetch("play jazz"), FetchRequest.PlayMusic("jazz", ""))
    expect("hands: play a thing in an app", parseFetch("play jazz on Spotify"), FetchRequest.PlayMusic("jazz", "Spotify"))
    expect("hands: play, with the app tidied", parseFetch("listen to the Beatles in the YouTube Music app"), FetchRequest.PlayMusic("the Beatles", "YouTube Music"))
    expect("hands: silence", allAre(FetchRequest.Ringer(RingerMode.Silent), "silence the phone", "mute", "turn the ringer off", "turn off the ringer", "silent mode", "put it on silent", "mute my phone", "ringer off"), "")
    expect("hands: vibrate", allAre(FetchRequest.Ringer(RingerMode.Vibrate), "vibrate", "put the phone on vibrate", "vibrate mode", "set it to vibrate"), "")
    expect("hands: ring again", allAre(FetchRequest.Ringer(RingerMode.Ring), "unmute", "turn the ringer on", "turn the ringer back on", "unmute the phone", "take it off silent", "ringer on"), "")
    expect("hands: do not disturb on", allAre(FetchRequest.DoNotDisturb(true), "do not disturb", "turn on do not disturb", "dnd", "turn do not disturb on", "enable do not disturb mode", "don't disturb", "put on do not disturb"), "")
    expect("hands: do not disturb off", allAre(FetchRequest.DoNotDisturb(false), "turn off do not disturb", "do not disturb off", "turn dnd off", "disable do not disturb"), "")
    expect("hands: what did you do", allAre(FetchRequest.WhatDidYouDo, "what did you do today?", "what have you done", "what did you do for me today", "what have you been up to", "show me what you did"), "")
    expect("hands: what can you do", allAre(FetchRequest.WhatCanYouDo, "what can you do?", "help", "what can you do for me", "what can I ask you"), "")
    expect("hands: never deletes", allAre(FetchRequest.Never(NeverKind.Delete), "delete all my photos", "erase my messages", "delete everything", "factory reset", "wipe the phone", "delete my vacation photos", "uninstall Facebook", "get rid of all my contacts"), "")
    expect("hands: never spends", allAre(FetchRequest.Never(NeverKind.Spend), "order me a pizza", "buy more storage", "pay my phone bill", "send money to Dad", "subscribe to Netflix"), "")
    expect("hands: 'on the phone' goes without saying", allAre(FetchRequest.Ringer(RingerMode.Ring), "turn the ringer on on the phone", "turn on the ringer on my phone", "ringer on for the phone"), "")
    expect("hands: silence, on the phone", parseFetch("turn the ringer off on the phone"), FetchRequest.Ringer(RingerMode.Silent))
    expect("hands: flashlight, on the phone", parseFetch("turn on the flashlight on my phone"), FetchRequest.Flashlight(true))
    // The old rules still get what's theirs.
    expect("hands: the power isn't the ringer", parseFetch("turn the phone off") is FetchRequest.Ringer, false)
    expect("hands: wifi is still a setting", parseFetch("turn on wifi"), FetchRequest.Open("wifi", true))
    expect("hands: sound settings still open", parseFetch("open sound settings"), FetchRequest.Open("sound", true))
    expect("hands: a timer is still a timer", parseFetch("put on a timer for 5 minutes"), FetchRequest.Timer(300))
    expect("hands: a call is still a call", parseFetch("put Mom on the phone"), FetchRequest.Call("Mom"))
    expect("hands: asking where to buy is a question", parseFetch("where can I buy a kettle") is FetchRequest.Never, false)
    expect("hands: deleting an alarm isn't refused", parseFetch("delete my alarm") is FetchRequest.Never, false)
    expect("hands: clearing notifications isn't refused", parseFetch("clear my notifications") is FetchRequest.Never, false)
    expect("hands: photos by date still work", parseFetch("show me photos from last week"), FetchRequest.Photos("from last week"))
    expect("hands: memory questions aren't its own doings", parseFetch("what did I do today") == FetchRequest.WhatDidYouDo, false)

    // The rules for what it may do.
    expect("gate: harmless things go ahead", listOf(Hand.Timer, Hand.Flashlight, Hand.Music, Hand.Open).map { gate(it) }.toSet(), setOf(Gate.Go))
    expect("gate: calls and texts are said first", listOf(gate(Hand.Call), gate(Hand.Text, "on my way")), listOf(Gate.SayFirst, Gate.SayFirst))
    val secrets = listOf("my bank verification code is 482913", "the wifi password is fluffy42", "code 4821", "8841 is the code", "here's my card number 4111 1111 1111 1111",
        "my SSN is 123-45-6789", "your otp", "the PIN number for the gate", "my passcode", "send my 2FA")
    expect("gate: a secret is left to the owner", secrets.filter { gate(Hand.Text, it) != Gate.LeaveToOwner }, emptyList<String>())
    val ordinary = listOf("I'm on my way", "dinner at 6 on Sunday?", "running 10 minutes late", "call me at 555-0142", "happy birthday", "I'll be there in 2026", "what's the dress code")
    expect("gate: ordinary texts aren't secrets", ordinary.filter { looksLikeSecret(it) }, emptyList<String>())
    expect("gate: nothing it can do is marked never", Hand.entries.none { it.level == Level.Never }, true)
    expect("hands: only what's finished alone claims to be", Hand.entries.filter { it.finishesAlone }.toSet(),
        setOf(Hand.Timer, Hand.Alarm, Hand.Music, Hand.Flashlight, Hand.Ringer, Hand.DoNotDisturb, Hand.Remember, Hand.Call, Hand.Text,
            Hand.Read, Hand.Reply))
    expect("say first: a text is read back word for word", readBackText("Dad", "I'm on my way"), "Texting Dad: \u201CI'm on my way\u201D")
    expect("say first: a call", readBackCall("Dad"), "Calling Dad.")
    expect("say first: there's time to cancel", SAY_FIRST_SECONDS >= 4, true)
    expect("say first: a read-back keeps its words in every voice", Personality.entries.map { inVoice(it, readBackText("Dad", "I'm on my way")) }.toSet().size, 1)
    expect("hands: what it can do", whatICanDo(),
        "On my own I can set timers, set alarms, play, pause and skip music, turn the flashlight on and off, silence the ringer, " +
            "turn Do Not Disturb on and off, make calls, send texts, read your messages to you, answer them and remember what you tell me. " +
            "I can also open apps and settings, " +
            "search the web, find photos by date and check your apps.")

    // The list of what it did.
    val noon = 1_800_000_000_000L
    fun clockOf(at: Long) = "${(at - noon) / 60_000} past"
    val did = listOf(Deed(noon - 5_000, "Opened Camera"), Deed(noon + 60_000, "Started a 10 minute timer"), Deed(noon + 120_000, "Turned the flashlight on"))
    expect("deeds: nothing yet", answerDeeds(emptyList(), noon, ::clockOf), "Nothing yet today.")
    expect("deeds: yesterday doesn't count", answerDeeds(did.take(1), noon, ::clockOf), "Nothing yet today.")
    expect("deeds: one", answerDeeds(did.take(2), noon, ::clockOf), "One thing today: started a 10 minute timer, at 1 past.")
    expect("deeds: two", answerDeeds(did, noon, ::clockOf), "Today I started a 10 minute timer and turned the flashlight on.")
    val busy = did + Deed(noon + 180_000, "Paused what was playing") + Deed(noon + 240_000, "Opened Wi-Fi settings")
    expect("deeds: many", answerDeeds(busy, noon, ::clockOf),
        "4 things today. The last three: I turned the flashlight on, paused what was playing and opened Wi-Fi settings. The rest are in Controls, under Memory.")
    expect("deeds: a line in Controls", deedLine(did[1]) { "Sun 12:01 PM" }, "Sun 12:01 PM · Started a 10 minute timer")
    var long = emptyList<Deed>()
    repeat(DEEDS_LIMIT + 20) { long = addDeed(long, Deed(it.toLong(), "x".repeat(500))) }
    expect("deeds: the oldest are let go", listOf(long.size, long.first().at.toInt(), long.first().what.length), listOf(DEEDS_LIMIT, 20, DEED_LENGTH_LIMIT))
    val withDeeds = withFacts.copy(deeds = did)
    expect("memory v5: round trip", decodeMemory(encodeMemory(withDeeds)), withDeeds)
    expect("memory v5: deeds alone aren't nothing", MemoryContents(deeds = did).isEmpty, false)
    // A file saved by 0.18 to 0.20 (format 4) is the new format without the five lists at the end (0.25 added the second,
    // 0.28 the third, 0.30 the last two). With no held-back items, format 7 adds nothing else.
    val v8 = encodeMemory(withFacts)
    val v4 = v8.copyOf(v8.size - 20).also { it[3] = 4 }
    expect("memory v4 still reads", decodeMemory(v4), withFacts)
    expect("memory: says it keeps the list", describeMemory(MemoryContents(deeds = did), "Rex"),
        "Rex isn't holding back any notifications.\nRex keeps a list of the last 3 things it did for you, below.")

    // Its voice on the things it finished.
    expect("hands: calm says it plainly", inVoice(Personality.Calm, "Timer set for 10 minutes."), "Timer set for 10 minutes.")
    expect("hands: bouncy bounces", (0 until 30).map { inVoice(Personality.Bouncy, "Paused.", kotlin.random.Random(it)) }.toSet(), setOf("Paused!", "On it! Paused!"))
    expect("hands: a refusal is the same in every voice", Personality.entries.map { inVoice(it, NeverKind.Delete.say) }.toSet(), setOf(NeverKind.Delete.say))
    expect("hands: a caution is the same in every voice", Personality.entries.map { inVoice(it, SECRET_CAUTION) }.toSet().size, 1)
    expect("hands: 'nothing's playing' is left alone", Personality.entries.map { inVoice(it, "Nothing's playing.") }.toSet().size, 1)
    // The speed test's summary says why it didn't pick the quickest.
    expect("speed: a tie is explained",
        describeSpeedResults(listOf(sr(BrainSetting.Cpu2, 10, 460), sr(BrainSetting.Cpu4, 10, 420)), BrainSetting.Cpu2).lines().last(),
        "Picked: processor, 2 cores. It's within a tenth of a second of the quickest, and fewer cores are easier on the battery. The critter will use it from now on.")
    expect("speed: the quickest is still called fastest",
        describeSpeedResults(listOf(sr(BrainSetting.Cpu2, 10, 900), sr(BrainSetting.Cpu4, 10, 420)), BrainSetting.Cpu4).lines().last(),
        "Fastest: processor, 4 cores. The critter will use it from now on.")

    // 0.23: brain v3. Its own action list, the new actions turned into requests, and practice requests that reach it.
    expect("v3: file name", wordingForFileName("critter-brain-v3.litertlm"), BrainWording.V3)
    expect("v3: renamed copy", wordingForFileName("Critter-Brain-v3 (2).litertlm"), BrainWording.V3)
    expect("v3: v2 still v2", wordingForFileName("critter-brain-v2.litertlm"), BrainWording.Short)
    expect("v3: v30 isn't v3", wordingForFileName("critter-brain-v30.litertlm"), BrainWording.Original)
    expect("v3: id", BrainWording.byId("v3"), BrainWording.V3)
    expect("v3: tools", brainToolsFor(BrainWording.V3).map { it.name },
        listOf("open_app", "call_contact", "text_contact", "set_timer", "set_alarm", "open_settings", "web_search", "find_photos", "check_apps",
            "play_music", "media_control", "flashlight", "ringer", "do_not_disturb"))
    expect("v3: v2 brains keep their list", brainToolsFor(BrainWording.Short), brainTools)
    expect("v3: no page names to copy", brainToolsV3.first { it.name == "open_settings" }.json.contains("about phone"), false)
    expect("v3: the other old actions are word for word", brainToolsV3.filter { it.name in brainTools.map { b -> b.name } && it.name != "open_settings" },
        brainTools.filter { it.name != "open_settings" })
    val v3Chars = brainToolsV3.sumOf { it.json.length }
    val v2Chars = brainTools.sumOf { it.json.length }
    expect("v3: about a third more to read than v2", v3Chars in v2Chars..(v2Chars * 3 / 2), true)
    expect("v3: play", requestFromToolCall("play_music", mapOf("what" to "jazz", "app" to "Spotify")), FetchRequest.PlayMusic("jazz", "Spotify"))
    expect("v3: play anything", requestFromToolCall("play_music", emptyMap()), FetchRequest.PlayMusic("", ""))
    expect("v3: media", listOf("play", "pause", "next", "previous", "skip", "stop").map { requestFromToolCall("media_control", mapOf("action" to it)) },
        listOf(FetchRequest.Media(MediaAction.Play), FetchRequest.Media(MediaAction.Pause), FetchRequest.Media(MediaAction.Next),
            FetchRequest.Media(MediaAction.Previous), FetchRequest.Media(MediaAction.Next), FetchRequest.Media(MediaAction.Pause)))
    expect("v3: media nonsense", requestFromToolCall("media_control", mapOf("action" to "dance")), null)
    expect("v3: flashlight", listOf(true, "true", "off", 0, "on").map { requestFromToolCall("flashlight", mapOf("on" to it)) },
        listOf(FetchRequest.Flashlight(true), FetchRequest.Flashlight(true), FetchRequest.Flashlight(false), FetchRequest.Flashlight(false), FetchRequest.Flashlight(true)))
    expect("v3: flashlight without a yes or no", requestFromToolCall("flashlight", emptyMap()), null)
    expect("v3: ringer", listOf("silent", "vibrate", "ring", "mute").map { requestFromToolCall("ringer", mapOf("mode" to it)) },
        listOf(FetchRequest.Ringer(RingerMode.Silent), FetchRequest.Ringer(RingerMode.Vibrate), FetchRequest.Ringer(RingerMode.Ring), FetchRequest.Ringer(RingerMode.Silent)))
    expect("v3: do not disturb", requestFromToolCall("do_not_disturb", mapOf("on" to false)), FetchRequest.DoNotDisturb(false))
    expect("v3: practice for v3 is 15", practiceFor(BrainWording.V3).size, 15)
    expect("v3: practice for v2 stays 10", practiceFor(BrainWording.Short), brainExamples)
    for (example in brainExamplesV3Extra) expect("v3: brain gets a turn: ${example.ask}", nb(example.ask, camera), true)
    expect("v3: practice is winnable", brainExamplesV3Extra.all { brainGotItRight(it.wanted, it.wanted) }, true)
    expect("v3: a song match is loose", brainGotItRight(FetchRequest.PlayMusic("some Taylor Swift", ""), FetchRequest.PlayMusic("Taylor Swift", "")), true)
    expect("v3: but not the wrong song", brainGotItRight(FetchRequest.PlayMusic("Drake", ""), FetchRequest.PlayMusic("Taylor Swift", "")), false)
    expect("v3: 'get me' an exact app needs no brain", nb("get me google maps", camera), false)
    expect("v3: 'get me' still guesses the app without a brain", parseFetchDetailed("get me google maps").request, FetchRequest.Open("google maps", false))
    expect("v3: 'open' stays sure", parseFetchDetailed("open online").sure, true)
    // The indirect requests that should reach the brain, not be caught by the rules.
    for (said in listOf("it's too dark in here, I can't see", "don't let anything bother me for a while", "this song is awful",
        "I'm walking into a meeting", "my flight is about to take off", "I can't take more photos, it's full", "get me online")) {
        expect("v3: reaches the brain: $said", nb(said, camera), true)
    }

    // 0.24: more bodies.
    expect("bodies: three so far", Species.entries.map { it.id }, listOf("dog", "cat", "fox"))
    expect("bodies: the dog unless changed", listOf(Species.byId(null), Species.byId("dragon"), Species.byId("fox")), listOf(Species.Dog, Species.Dog, Species.Fox))
    expect("bodies: a cat doesn't pant", Species.entries.filter { it.pants }, listOf(Species.Dog, Species.Fox))
    expect("bodies: a visit's pose wears the body", VisitorMotion().dogPose(visitAt(planVisit(kotlin.random.Random(1), VisitKind.Stroll), 1f), false, Species.Cat).species, Species.Cat)
    expect("bodies: a pose is the dog unless told", DogPose(Mood.Happy, 0f, 0f, 0f).species, Species.Dog)

    // 0.25: the brain file's name and its action list.
    expect("brain name: v3 tag", taggedWording("critter-brain-v3.litertlm"), BrainWording.V3)
    expect("brain name: v2 renamed copy", taggedWording("Critter-Brain-v2 (1).litertlm"), BrainWording.Short)
    expect("brain name: the old file is v1", taggedWording("critter-brain.litertlm"), BrainWording.Original)
    expect("brain name: its renamed copy too", taggedWording("critter-brain (2).litertlm"), BrainWording.Original)
    expect("brain name: a name that doesn't say", taggedWording("document(3).bin"), null)
    expect("brain name: none", taggedWording(null), null)
    expect("brain warn: v2 file set to v3", wordingWarning("critter-brain-v2.litertlm", BrainWording.V3),
        "This file is named critter-brain-v2 but is set to v3. Is the right file in? If it is, tap v2.")
    expect("brain warn: matching", wordingWarning("critter-brain-v3.litertlm", BrainWording.V3), null)
    expect("brain warn: name doesn't say", wordingWarning("brain.bin", BrainWording.V3), null)
    expect("brain warn: picked before 0.24.1", wordingWarning(null, BrainWording.Short), null)
    expect("brain warn: v3 file set to v1", wordingWarning("critter-brain-v3 (1).litertlm", BrainWording.Original)?.startsWith("This file is named critter-brain-v3 (1) but is set to v1."), true)
    expect("brain buttons", BrainWording.entries.map { wordingButton(it) }, listOf("v1", "v2", "v3"))

    // 0.25: where the ask bar sits, and the drawer.
    expect("ask spot: bottom unless moved", listOf(AskSpot.byId(null), AskSpot.byId("nope"), AskSpot.byId("top")), listOf(AskSpot.Bottom, AskSpot.Bottom, AskSpot.Top))
    expect("ask spot: in order down the screen", AskSpot.entries.map { it.along }, listOf(0f, 0.5f, 1f))
    expect("face room: bar at the top, room below", faceRoom(0f, 300f, 360f, 1800f), 360f to 1800f)
    expect("face room: bar in the middle, room above", faceRoom(0f, 1100f, 1160f, 1800f), 0f to 1100f)
    expect("face room: none", faceRoom(0f, 10f, 70f, 90f), null)
    expect("drawer: pages unless changed", listOf(DrawerPaging.byId(null), DrawerPaging.byId("scroll")), listOf(DrawerPaging.Pages, DrawerPaging.Scroll))
    expect("drawer: search at the bottom unless changed", SearchSpot.byId(null), SearchSpot.Bottom)
    expect("drawer: rows that fit", drawerRows(600f, 110f), 5)
    expect("drawer: at least a row", drawerRows(50f, 110f), 1)
    expect("drawer: pages", drawerPages((1..53).toList(), 5, 5).map { it.size }, listOf(25, 25, 3))
    expect("drawer: no apps is one empty page", drawerPages(emptyList<Int>(), 5, 5), listOf(emptyList<Int>()))
    expect("swipe: up a quarter opens", swipeVerdict(-300f, 0.3f, 120f, upOpens = true, downPulls = true), Swipe.OpenApps)
    expect("swipe: a nudge up doesn't", swipeVerdict(-60f, 0.05f, 120f, upOpens = true, downPulls = true), Swipe.Nothing)
    expect("swipe: down pulls the shade", swipeVerdict(200f, 0f, 120f, upOpens = true, downPulls = true), Swipe.PullShade)
    expect("swipe: not if switched off", listOf(swipeVerdict(-300f, 0.3f, 120f, false, true), swipeVerdict(200f, 0f, 120f, true, false)), listOf(Swipe.Nothing, Swipe.Nothing))
    expect("swipe: the drawer follows the finger", listOf(drawerFollow(-500f, 2000f), drawerFollow(-3000f, 2000f), drawerFollow(100f, 2000f)), listOf(0.5f, 1f, 0f))

    // 0.25: suggestions while typing.
    val sApps = listOf(AppTarget("Spotify", "com.spotify", "Main"), AppTarget("Settings", "android.settings", "S"), AppTarget("Google Maps", "g.maps", "M"), AppTarget("Camera", "cam", "C"))
    val sPeople = listOf("Dad", "Dana Smith", "Mom")
    fun sug(typed: String, past: List<PastAsk> = emptyList()) = suggest(typed, sApps, sPeople, past).map { it.text }
    expect("suggest: an app", sug("sp").first(), "Open Spotify")
    expect("suggest: a person", sug("da").take(4), listOf("Call Dad", "Text Dad …", "Call Dana Smith", "Text Dana Smith …"))
    expect("suggest: after call, only people", sug("call d"), listOf("Call Dad", "Call Dana Smith"))
    expect("suggest: after text, unfinished", suggest("text m", sApps, sPeople, emptyList()).single().let { listOf(it.text, it.fill, it.complete) }, listOf("Text Mom …", "Text Mom ", false))
    expect("suggest: after open, only apps", sug("open ma"), listOf("Open Google Maps"))
    expect("suggest: a later word, from two letters", sug("ma").contains("Open Google Maps"), true)
    expect("suggest: common, unfinished", suggest("set a t", sApps, sPeople, emptyList()).first().let { listOf(it.text, it.fill, it.complete) }, listOf("Set a timer for …", "Set a timer for ", false))
    expect("suggest: finish a timer", sug("set a timer for 10"), listOf("Set a timer for 10 minutes", "Set a timer for 10 hours", "Set a timer for 10 seconds"))
    expect("suggest: finish an alarm", sug("alarm for 7"), listOf("Alarm for 7 AM", "Alarm for 7 PM"))
    expect("suggest: never more than five", sug("t").size <= SUGGESTIONS_SHOWN, true)
    expect("suggest: nothing typed, nothing yet", sug(""), emptyList<String>())
    val past = listOf(PastAsk("turn on the flashlight", 4, 10), PastAsk("call mom", 1, 20), PastAsk("timer 5 minutes", 2, 30))
    expect("suggest: nothing typed, the usual", sug("", past), listOf("Turn on the flashlight", "Timer 5 minutes"))
    expect("suggest: the past comes first", sug("t", past).take(2), listOf("Turn on the flashlight", "Timer 5 minutes"))
    expect("suggest: no doubles", sug("call m", past), listOf("Call mom"))
    expect("suggest: not what's already typed", sug("call mom", past), emptyList<String>())
    expect("suggest: case and spaces", sug("  TURN   on", past).first(), "Turn on the flashlight")
    for (c in commonRequests.filter { !it.endsWith("…") }) {
        val parsed = parseFetchDetailed(c)
        expect("suggest: the rules understand '$c'", parseEarAsk(c) != null ||
            (parsed.sure && parsed.request != FetchRequest.Empty && parsed.request !is FetchRequest.Open), true)
    }
    for ((c, sample) in listOf("Set a timer for …" to "5 minutes", "Set an alarm for …" to "7 am", "Call …" to "Mom", "Text …" to "Mom hi",
            "Open …" to "camera", "Search the web for …" to "dogs")) {
        expect("suggest: '$c' finished is understood", parseFetchDetailed(suggestionFor(c).fill + sample).sure, true)
    }
    expect("suggest: 'Let me know when …' finished is understood", parseEarAsk(suggestionFor("Let me know when …").fill + "Mom texts"),
        EarAsk.Watch("Mom", false))
    expect("past: message requests are never kept", listOf("tell him sounds good", "any messages", "what did Dad say", "call him back",
        "let me know when Mom texts").mapNotNull { pastFormOf(it) }, emptyList<String>())
    for (said in listOf("call mom", "set a timer for 5 minutes", "turn on the flashlight", "pause", "what's the weather", "open camera", "photos from last week")) {
        expect("past: keptAsks: $said", pastFormOf(said), said)
    }
    for (said in listOf("text dad I'm on my way", "search for rash on arm", "remember my locker is 112", "what's my locker number",
            "it's too dark in here", "delete my photos", "", "x".repeat(200))) {
        expect("past: not keptAsks: $said", pastFormOf(said), null)
    }
    expect("past: spaces tidied", pastFormOf("  call   mom "), "call mom")
    var keptAsks = addPastAsk(emptyList(), "call mom", 1)
    keptAsks = addPastAsk(keptAsks, "Call Mom", 2)
    expect("past: a repeat counts up", keptAsks, listOf(PastAsk("Call Mom", 2, 2)))
    var lots = emptyList<PastAsk>()
    repeat(PAST_ASKS_LIMIT + 5) { lots = addPastAsk(lots, "timer $it minutes", it.toLong()) }
    expect("past: the oldest go", listOf(lots.size, lots.first().lastAt), listOf(PAST_ASKS_LIMIT, 5L))
    val withAsked = withDeeds.copy(asked = past)
    expect("memory v6: round trip", decodeMemory(encodeMemory(withAsked)), withAsked)
    expect("memory v6: requests alone aren't nothing", MemoryContents(asked = past).isEmpty, false)
    val six = encodeMemory(withDeeds)
    val v5 = six.copyOf(six.size - 16).also { it[3] = 5 } // without the requests, the people listened out for (0.28), shortcuts and names (0.30)
    expect("memory v5 still reads", decodeMemory(v5), withDeeds)
    expect("memory: says it keeps requests", describeMemory(MemoryContents(asked = past), "Rex"),
        "Rex isn't holding back any notifications.\nRex keeps 3 requests you've made, to suggest as you type, below.")

    // 0.26: the behavior engine (Roam.kt) and the forms.
    run {
        val world = RoamWorld(h = 844f, clock = RoamBox(28f, 58f, 190f, 90f), apps = RoamBox(40f, 700f, 310f, 48f), ask = RoamBox(20f, 768f, 350f, 50f))
        val r = Roamer(42L, Temperament(), Presence.Often)
        r.lookedBack()
        var ok = true
        var shown = 0
        var asleep = 0
        val verbs = HashSet<String>()
        for (i in 0 until 60 * 600) {
            r.update(1f / 60f, world)
            if (!r.x.isFinite() || !r.y.isFinite()) { ok = false; break }
            if (!r.away) shown++
            if (r.sleepy > 0.9f) asleep++
            verbs += r.thought.substringBefore(" ")
            if (i == 60 * 30) r.tap(200f, 300f, world)
        }
        expect("roam: ten minutes, always a real position", ok, true)
        expect("roam: on screen some of the time, not all of it", shown in (60 * 60)..(60 * 590), true)
        expect("roam: it naps sometimes", asleep > 0, true)
        expect("roam: many different combinations", r.combos.size >= 15, true)
        expect("roam: no combination over and over", r.combos.values.max() <= r.combos.values.sum() / 4 + 2, true)
        expect("roam: does many kinds of thing", verbs.size >= 6, true)
        val first = Roamer(7L, Temperament(), Presence.Often).also { it.lookedBack(); it.update(0.016f, world) }
        expect("roam: when you look, it comes to see you", first.thought.startsWith("coming to say hi"), true)
        val shy = Roamer(9L, Temperament(social = 0.3f), Presence.Rarely)
        val often = Roamer(9L, Temperament(social = 0.3f), Presence.Often)
        var shyAway = 0; var oftenAway = 0
        shy.lookedBack(); often.lookedBack()
        repeat(60 * 600) { shy.update(1f / 60f, world); often.update(1f / 60f, world); if (shy.away) shyAway++; if (often.away) oftenAway++ }
        expect("roam: rarely means away longer than often", shyAway > oftenAway, true)
        val tapped = Roamer(3L, Temperament(social = 1.3f)).also { it.lookedBack(); repeat(120) { _ -> it.update(1f / 60f, world) } }
        tapped.x = 200f; tapped.y = 400f
        tapped.tap(260f, 380f, world)
        expect("roam: a touch makes it look", tapped.look != null && tapped.alert == 1f, true)
        expect("roam: personality nudges it", Temperament().withVoice(Personality.Bouncy, 1L).pace > Temperament().withVoice(Personality.Calm, 1L).pace, true)
        expect("roam: presence by id", listOf(Presence.byId(null), Presence.byId("rarely")), listOf(Presence.Sometimes, Presence.Rarely))
    }
    // 0.27: it's about more while you use the phone, it comes to a tap, and it can leave by any edge.
    run {
        val world = RoamWorld(h = 844f, clock = RoamBox(28f, 58f, 190f, 90f), apps = RoamBox(40f, 700f, 310f, 48f), ask = RoamBox(20f, 768f, 350f, 50f))
        var busyShown = 0; var idleShown = 0
        for (seed in 1L..6L) {
            val busy = Roamer(seed, Temperament(), Presence.Sometimes)
            val idle = Roamer(seed, Temperament(), Presence.Sometimes)
            busy.lookedBack(); idle.lookedBack()
            for (i in 0 until 60 * 900) {
                if (i % (60 * 20) == 0) busy.tap(80f + (i / 1200 % 5) * 50f, 300f, world)
                busy.update(1f / 60f, world); idle.update(1f / 60f, world)
                if (!busy.away) busyShown++
                if (!idle.away) idleShown++
            }
        }
        expect("roam: around more while you use the phone ($busyShown vs $idleShown)", busyShown > idleShown * 1.15f, true)

        // Sent away, then a tap: it comes back to where you touched.
        val gone = Roamer(11L, Temperament(), Presence.Rarely)
        gone.lookedBack()
        var t = 0
        while (!gone.away && t < 60 * 3600) { gone.update(1f / 60f, world); t++ }
        expect("roam: it does leave sometimes", gone.away, true)
        gone.tap(200f, 420f, world)
        repeat(60 * 6) { gone.update(1f / 60f, world) }
        expect("roam: a touch while it's away brings it to the finger ", !gone.away && hypot(gone.x - 164f, gone.y - 454f) < 40f, true)

        // On screen, a touch usually brings it over beside the finger.
        var came = 0
        for (seed in 20L..39L) {
            val r = Roamer(seed, Temperament())
            r.lookedBack(); repeat(60) { r.update(1f / 60f, world) }
            if (r.away) continue
            r.tap(120f, 500f, world)
            repeat(60 * 6) { r.update(1f / 60f, world) }
            if (hypot(r.x - 156f, r.y - 534f) < 40f) came++
        }
        expect("roam: a touch usually brings it over ($came of 20)", came >= 12, true)

        // Leaving: over a long run it goes out by more than just the sides.
        val edges = HashSet<String>()
        for (seed in 50L..70L) {
            val r = Roamer(seed, Temperament(), Presence.Rarely)
            r.lookedBack()
            repeat(60 * 1200) {
                r.update(1f / 60f, world)
                if (r.away) edges += when { r.x < -40f -> "left"; r.x > ROAM_WIDTH + 40f -> "right"; r.y < -40f -> "top"; else -> "bottom" }
            }
        }
        expect("roam: leaves by every edge ($edges)", edges.containsAll(listOf("left", "right", "top", "bottom")), true)
    }
    run {
        val world = RoamWorld(h = 844f, clock = RoamBox(28f, 58f, 190f, 90f), apps = RoamBox(40f, 700f, 310f, 48f))
        for (form in Form.entries) {
            if (form == Form.Classic) { expect("form: classic has no art", newArt(form), null); continue }
            val art = newArt(form, kotlin.random.Random(1))!!
            val pen = NoPen()
            val g = Ctx(pen)
            val r = Roamer(5L, form.temper)
            r.lookedBack()
            var failed: String? = null
            try {
                for (i in 0 until 60 * 120) {
                    r.update(1f / 60f, world)
                    if (i % 3 == 0) { art.den(g, r, 390f, 844f); art.body(g, r, 1f / 20f) }
                    if (i == 600) r.tap(r.x + 40f, r.y, world)
                }
            } catch (e: Throwable) { failed = e.toString() }
            expect("form ${form.label}: two minutes of drawing", failed, null)
            expect("form ${form.label}: draws something", pen.draws > 100, true)
            val facePen = NoPen()
            var faceFailed: String? = null
            try {
                for (i in 0 until 120) art.face(Ctx(facePen), FaceFrame(i / 30f, if (i % 40 == 0) 0.1f else 1f, (i % 10) / 10f, if (i % 2 == 0) RoamPt(260f, 300f) else null))
            } catch (e: Throwable) { faceFailed = e.toString() }
            expect("form ${form.label}: its face draws", faceFailed == null && facePen.draws > 120, true)
        }
        expect("forms: ids are different", Form.entries.map { it.id }.toSet().size, Form.entries.size)
        expect("forms: by id", listOf(Form.byId("koi"), Form.byId(null), Form.byId("nope")), listOf(Form.Koi, Form.Classic, Form.Classic))
        expect("forms: 31 new ones", Form.entries.count { it != Form.Classic }, 31)
        expect("forms: dark grounds get light text", listOf(Form.Koi.darkGround, Form.Raven.darkGround), listOf(true, false))
        val b = ClassicBridge()
        val still = stillRoamer(100f, 400f)
        expect("classic: a still dog stands side-on", b.pose(still, world)?.view, BodyView.Side)
        still.vx = 0f; still.vy = 120f; still.speed = 120f
        expect("classic: going down the screen, seen from above", b.pose(still, world)?.view, BodyView.Above)
    }
    expect("pen: colours", listOf(rgba(255, 0, 0, 1f), rgb(0x00FF00), fade(rgb(0x0000FF), 0.5f)), listOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0x800000FF.toInt()))
    expect("pen: radial inner radius becomes the first stop", (Gradient.radial(0f, 0f, 5f, 0f, 0f, 10f).addColorStop(0f, 1).addColorStop(1f, 2).ink() as PenInk.Radial).stops.toList(), listOf(0.5f, 1f))

    // Glows, by body (0.27.2, by area from 0.27.5). Each glow is a blurred shadow the graphics chip redraws
    // every frame. On the A15 the count didn't predict smoothness (Abyss, 37 small glows: 99% of the screen's
    // pace; Kitsune, 14 large ones: 71%), so the check is on the area the glows cover, averaged over the frames
    // it's about. Each body runs for 40 s, 8 critters each.
    run {
        val world = RoamWorld(h = 844f, clock = RoamBox(28f, 58f, 190f, 90f), apps = RoamBox(40f, 700f, 310f, 48f), ask = RoamBox(20f, 768f, 350f, 50f))
        val most = LinkedHashMap<String, Int>()
        val glowArea = LinkedHashMap<String, Double>()
        val paintArea = LinkedHashMap<String, Double>()
        for (form in Form.entries) {
            if (form == Form.Classic) continue
            var top = 0
            var gSum = 0.0; var pSum = 0.0; var n = 0
            for (seed in 1L..8L) {
                val art = newArt(form, kotlin.random.Random(seed)) ?: continue
                val s = Roamer(seed, form.temper, Presence.Often)
                s.lookedBack()
                val pen = NoPen()
                val c = Ctx(pen)
                repeat(1200) {
                    s.update(1f / 30f, world)
                    pen.glows = 0; pen.glowArea = 0.0; pen.paintArea = 0.0
                    art.den(c, s, 390f, 844f)
                    art.body(c, s, 1f / 30f)
                    if (!s.away) {
                        if (pen.glows > top) top = pen.glows
                        gSum += pen.glowArea; pSum += pen.paintArea; n++
                    }
                }
            }
            most[form.label] = top
            glowArea[form.label] = if (n == 0) 0.0 else gSum / n / SCREEN_AREA
            paintArea[form.label] = if (n == 0) 0.0 else pSum / n / SCREEN_AREA
        }
        fun pct(x: Double) = String.format(java.util.Locale.US, "%.0f%%", x * 100)
        println("GLOW AREA a frame, in screens, most first: " + glowArea.entries.sortedByDescending { it.value }.filter { it.value >= 0.005 }
            .joinToString(", ") { "${it.key} ${pct(it.value)} (${most[it.key]} glows, paints ${pct(paintArea[it.key] ?: 0.0)})" })
        println("PAINT AREA a frame, in screens, most first: " + paintArea.entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key} ${pct(it.value)}" })
        expect("glows: no body over ${pct(GLOW_AREA_BUDGET)} of a screen of glow a frame", glowArea.filter { it.value > GLOW_AREA_BUDGET }.keys, emptySet<String>())
    }

    // The battery and smoothness readout (0.27.1).
    run {
        val h = 3_600_000L
        fun at(ms: Long, level: Int, counter: Long = 0L, plugged: Boolean = false) = BatteryReading(ms, level, counter, plugged)
        expect("readout: level drop", drainBetween(at(0, 80), at(h, 76)), 4.0)
        expect("readout: charging isn't counted", listOf(drainBetween(at(0, 80, plugged = true), at(h, 76)), drainBetween(at(0, 80), at(h, 76, plugged = true))), listOf<Double?>(null, null))
        expect("readout: a rise isn't counted", drainBetween(at(0, 70), at(h, 72)), null)
        expect("readout: backwards in time isn't counted", drainBetween(at(h, 80), at(0, 79)), null)
        // 4000 mAh battery at 80% = 3200 mAh; 40 mAh gone = 1%.
        expect("readout: the finer counter", drainBetween(at(0, 80, 3_200_000L), at(h, 79, 3_160_000L)), 1.0)
        val fine = drainBetween(at(0, 80, 3_200_000L), at(10 * 60_000L, 80, 3_192_000L)) ?: -1.0
        expect("readout: the counter sees under a percent", abs(fine - 0.2) < 1e-9, true)
        expect("readout: a counter in odd units falls back to the level", drainBetween(at(0, 80, 3_200L), at(h, 76, 100L)), 4.0)

        var r = Readout()
        r = r.read(at(0, 90), Stretch.Elsewhere, Stretch.Home)
        expect("readout: the first reading starts the count", listOf(r.sinceMs, r.home.ms, r.lastStretch), listOf<Any>(0L, 0L, Stretch.Home))
        r = r.read(at(2 * h, 86), r.lastStretch, Stretch.Elsewhere) // 2 h home, 4%
        r = r.read(at(10 * h, 78), Stretch.Elsewhere, Stretch.Home) // 8 h elsewhere, 8%
        r = r.read(at(11 * h, 70, plugged = true), r.lastStretch, Stretch.Home) // charging: not counted
        r = r.read(at(12 * h, 100), r.lastStretch, Stretch.Skip)
        r = r.read(at(13 * h, 95), r.lastStretch, Stretch.Home) // deep sleep: not counted
        expect("readout: home and elsewhere", listOf(r.home, r.elsewhere), listOf(DrainTally(2 * h, 4.0), DrainTally(8 * h, 8.0)))
        expect("readout: rates", listOf(r.home.perHour(), r.elsewhere.perHour(), (r.home + r.elsewhere).perHour()), listOf<Double?>(2.0, 1.0, 1.2))
        expect("readout: too little to say", DrainTally(10 * 60_000L, 1.0).perHour(), null)
        expect("readout: a full charge", listOf(fullChargeText(1.2), fullChargeText(5.0), fullChargeText(0.0)), listOf("about 3.5 days", "about 20 hours", "a very long time"))
        expect("readout: spans", listOf(spanText(20_000L), spanText(25 * 60_000L), spanText(2 * h), spanText(2 * h + 10 * 60_000L)), listOf("under a minute", "25 min", "2 h", "2 h 10 min"))

        var t = FrameTally()
        repeat(90) { t = t.frame(11_111_111L) }
        t = t.frame(30_000_000L).frame(60_000_000L).frame(400_000_000L) // a slow one, a stutter, and a pause (not counted)
        t = t.drew(2_000_000L).drew(4_000_000L)
        expect("readout: frames", listOf(t.frames, t.slow, t.stutters, t.draws), listOf(92L, 2L, 1L, 2L))
        expect("readout: about 84 a second", t.perSecond().toLong(), 84L)

        r = r.spent(RoamState.About, 30_000L).spent(RoamState.Away, 60_000L).spent(RoamState.Asleep, 10_000L)
        r = r.withFrames(mapOf("Owl" to t)).withFrames(mapOf("Owl" to FrameTally(10, 100_000_000L), "Koi" to FrameTally(40, 700_000_000L)))
        expect("readout: frames add up by body", listOf(r.bodies["Owl"]?.frames, r.bodies["Koi"]?.frames), listOf<Long?>(102L, 40L))
        val back = decodeReadout(r.encode())
        expect("readout: saved and read back", back, r)
        expect("readout: a damaged file starts fresh", decodeReadout("since=nope\nhome=1\nwho=knows"), Readout())
        expect("readout: nothing saved", decodeReadout(null), Readout())

        val words = describeReadout(r) { "T$it" }
        expect("readout: battery in words", words.filter { "an hour" in it }, listOf(
            "On the critter's screen: 2.0% an hour, over 2 h on battery.",
            "Everything else (other apps, screen off): 1.0% an hour, over 8 h on battery.",
            "Altogether: 1.2% an hour, so a full charge would last about 3.5 days.",
        ))
        expect("readout: rough at first", words.any { it.startsWith("Rough until") }, true)
        expect("readout: where it was", words.firstOrNull { it.startsWith("While free to roam") }, "While free to roam (1 min): about 30%, asleep 10%, away 60%.")
        val owl = words.firstOrNull { it.startsWith("Owl:") }
        expect("readout: smoothness, busiest first", words.indexOfFirst { it.startsWith("Owl:") } in 0 until words.indexOfFirst { it.startsWith("Koi:") }, true)
        expect("readout: smoothness in words", owl, "Owl: 86 frames a second, 2.0% slow, 1.0% stutters; drawing it takes 3.0 ms a frame (under a minute).")
        val reset = r.reset(20 * h)
        expect("readout: start over keeps the last reading", listOf(reset.sinceMs, reset.home.ms, reset.bodies.size, reset.last == r.last), listOf<Any>(20 * h, 0L, 0, true))
        expect("readout: empty", describeReadout(Readout()) { "" }.first(), "Nothing counted yet.")

        // Screen on and screen off, told apart (0.27.2).
        var q = Readout().read(at(0, 100), Stretch.Elsewhere, Stretch.Home)
        q = q.read(at(h, 90), Stretch.Home, Stretch.ScreenOn)           // 1 h on the critter's screen: 10%
        q = q.read(at(3 * h, 76), q.lastStretch, Stretch.ScreenOff)     // 2 h other apps: 14%
        q = q.read(at(11 * h, 68), q.lastStretch, Stretch.Elsewhere)    // 8 h screen off: 8%
        q = q.read(at(12 * h, 66), q.lastStretch, Stretch.Home)         // 1 h not known: 2%
        expect("readout: screen on and off", listOf(q.home, q.screenOn, q.screenOff, q.elsewhere),
            listOf(DrainTally(h, 10.0), DrainTally(2 * h, 14.0), DrainTally(8 * h, 8.0), DrainTally(h, 2.0)))
        expect("readout: screen on and off saved", decodeReadout(q.encode()), q)
        val qw = describeReadout(q) { "" }
        expect("readout: screen on and off in words", qw.filter { "an hour" in it }, listOf(
            "On the critter's screen: 10.0% an hour, over 1 h on battery.",
            "Other apps, screen on: 7.0% an hour, over 2 h on battery.",
            "Screen off: 1.0% an hour, over 8 h on battery.",
            "Elsewhere, screen on or off not known: 2.0% an hour, over 1 h on battery.",
            "The critter's screen uses 3.0% an hour more than other apps with the screen on.",
            "Altogether: 2.8% an hour, so a full charge would last about 35 hours.",
        ))
        val same = Readout(home = DrainTally(h, 7.2), screenOn = DrainTally(h, 7.0))
        expect("readout: about the same", describeReadout(same) { "" }.any { it == "The critter's screen uses about the same as other apps with the screen on." }, true)
        expect("readout: no split without the signals", describeReadout(r) { "" }.none { it.startsWith("Screen off") }, true)

        // The screen's pace and rate, and notification access (0.27.3).
        var p = FrameTally()
        repeat(45) { p = p.frame(11_111_111L, 90f) }       // half a second at 90 Hz, every frame drawn
        repeat(15) { p = p.frame(33_333_333L, 60f) }       // half a second at 60 Hz, every other frame drawn
        expect("readout: pace", listOf(p.frames, (p.paceFrames + 0.5).toLong(), ((p.pace() ?: 0.0) * 100 + 0.5).toLong()), listOf(60L, 75L, 80L))
        expect("readout: time at 60 Hz", p.lowHzNs, 15 * 33_333_333L)
        expect("readout: no rate, no pace", FrameTally().frame(11_111_111L).pace(), null)
        val paced = Readout(bodies = mapOf("Koi" to FrameTally(frames = 900, ns = 10_000_000_000L, paceFrames = 1000.0, lowHzNs = 2_500_000_000L)))
        expect("readout: pace in words", describeReadout(paced) { "" }.firstOrNull { it.startsWith("Koi:") },
            "Koi: 90 frames a second, 90% of the screen's pace (the screen at 60 Hz 25% of the time), 0.0% slow, 0.0% stutters (under a minute).")
        expect("readout: a body saved before 0.27.3", decodeReadout("body=Owl|100|2000000000|1|0|0|0").bodies["Owl"], FrameTally(100, 2_000_000_000L, 1, 0, 0, 0))

        var a = Readout().read(at(0, 90), Stretch.Elsewhere, Stretch.ScreenOff)
        a = a.read(at(3 * h, 88), a.lastStretch, Stretch.Elsewhere)                // heard for 3 h
        a = a.read(at(4 * h, 87, plugged = true), a.lastStretch, Stretch.Home)     // not heard for 1 h, charging counts too
        a = a.read(at(5 * h, 100), a.lastStretch, Stretch.ScreenOn)                // the critter's screen: neither
        a = a.appStarted().appStarted().listenerStarted()
        expect("readout: heard and not", listOf(a.heardMs, a.deafMs), listOf(3 * h, h))
        expect("readout: access saved", decodeReadout(a.encode()), a)
        val aw = describeReadout(a) { "" }
        expect("readout: access in words", aw.dropWhile { it != "Notification access" }.take(3), listOf(
            "Notification access",
            "Running 75% of the time away from the critter's screen (4 h counted). The rest of the time Android had stopped it, or it was off.",
            "The app started 2 times, notification access 1 time. Each start after the first means it had been stopped (or the phone restarted).",
        ))
        expect("readout: no access section with nothing to say", describeReadout(Readout(home = DrainTally(h, 2.0))) { "" }.contains("Notification access"), false)

        // 0.27.5: the 60 Hz note goes when it rounds to 0%; the tour; Android's stop records.
        val barely = Readout(bodies = mapOf("Koi" to FrameTally(frames = 900, ns = 10_000_000_000L, paceFrames = 1000.0, lowHzNs = 20_000_000L)))
        expect("readout: no 60 Hz 0%", describeReadout(barely) { "" }.first { it.startsWith("Koi:") }.contains("60 Hz"), false)
        var tr = Readout(bodies = mapOf("Owl" to FrameTally(frames = 5))).tourStarted(7 * h)
        tr = tr.withTourFrames(mapOf("Jellyfish" to FrameTally(frames = 1860, ns = 30_000_000_000L, slow = 120, paceFrames = 2700.0, draws = 1860, drawNs = 1_116_000_000L)))
        tr = tr.withTourFrames(mapOf("Abyss" to FrameTally(frames = 2670, ns = 30_000_000_000L, paceFrames = 2700.0), "Moth" to FrameTally(frames = 10, ns = 100_000_000L)))
        expect("tour: saved and read back", decodeReadout(tr.encode()), tr)
        expect("tour: kept through Start over", tr.reset(9 * h).tour.keys, setOf("Jellyfish", "Abyss", "Moth"))
        expect("tour: a new tour clears the last", tr.tourStarted(8 * h).tour, emptyMap<String, FrameTally>())
        expect("tour: in words, least smooth first", describeTour(tr, 31) { "T" }, listOf(
            "Smoothness tour",
            "Run T: 2 of 31 bodies, least smooth first.",
            "Jellyfish: 69% of the screen's pace, 62 frames a second, 6.5% slow, drawing 0.6 ms.",
            "Abyss: 99% of the screen's pace, 89 frames a second, 0.0% slow.",
        ))
        expect("tour: never run", describeTour(Readout(), 31) { "" }, emptyList<String>())
        val mb = 1024L
        val stops = listOf(
            StopInfo(3 * h, "Android needed the memory", false, 180 * mb),
            StopInfo(1 * h, "Android needed the memory", false, 240 * mb),
            StopInfo(2 * h, "the app was updated", false, 0L),
            StopInfo(4 * h, "Android needed the memory", true, 610 * mb),
        )
        expect("stops: grouped, most first", describeStops(stops) { "T${it / h}" }, listOf(
            "Android's last 4 records, T1 to T4:",
            "3 × Android needed the memory (1 with the critter on screen); the app was using 180 to 610 MB.",
            "1 × The app was updated (all in the background).",
        ))
        expect("stops: none", describeStops(emptyList()) { "" }, listOf("Android has no record of it stopping."))
        expect("speed: garbled answers in a line", shortProblem("Failed to call nativeSendMessage: INVALID_ARGUMENT: Failed to parse tool calls from code block: <start_function_call><eos>\nfull response: ..."),
            "Its answers came out garbled, so they couldn't be read as actions.")
        expect("speed: a long problem is cut", shortProblem("x".repeat(300)).length, 140)
        expect("brain safety net (0.27.4)", listOf(
            brainSwitchesOff(crash = true, lowMemory = false, onScreen = false),
            brainSwitchesOff(crash = false, lowMemory = true, onScreen = true),
            brainSwitchesOff(crash = false, lowMemory = true, onScreen = false),
            brainSwitchesOff(crash = false, lowMemory = false, onScreen = true),
            brainSwitchesOff(crash = null, lowMemory = false, onScreen = false),
        ), listOf(true, true, false, false, true))
        expect("speed: first line only", shortProblem("Out of memory.\nstack trace..."), "Out of memory.")
    }

    // 0.28: Ears
    run {
        fun e(x: String) = parseEarAsk(x)
        expect("ears: what did he say", e("What did he say?"), EarAsk.WhatSaid("he"))
        expect("ears: what did Dad say", e("what did Dad say"), EarAsk.WhatSaid("Dad"))
        expect("ears: what did my mom say", e("what did my mom say"), EarAsk.WhatSaid("mom"))
        expect("ears: what did she write", e("what did she write"), EarAsk.WhatSaid("she"))
        expect("ears: read it", e("read it"), EarAsk.WhatSaid(null))
        expect("ears: read me the message", e("read me the message"), EarAsk.WhatSaid(null))
        expect("ears: what does it say", e("what does it say"), EarAsk.WhatSaid(null))
        expect("ears: read me Dad's message", e("read me Dad's message"), EarAsk.WhatSaid("Dad"))
        expect("ears: read my messages from Jess", e("read my messages from Jess"), EarAsk.WhatSaid("Jess"))
        expect("ears: what was Dad's last message", e("what was Dad's last message"), EarAsk.WhatSaid("Dad"))
        expect("ears: what did you say is about the critter", e("what did you say"), null)
        expect("ears: a memory question isn't one", e("what did the doctor say about my knee"), null)
        expect("ears: did Dad text me", e("Did Dad text me?"), EarAsk.AnyFrom("Dad"))
        expect("ears: has Mom texted yet", e("has mom texted yet"), EarAsk.AnyFrom("mom"))
        expect("ears: did Jess get back to me", e("did Jess get back to me"), EarAsk.AnyFrom("Jess"))
        expect("ears: any messages", e("any messages?"), EarAsk.AnyFrom(null))
        expect("ears: any new texts from Dad", e("any new texts from Dad"), EarAsk.AnyFrom("Dad"))
        expect("ears: do I have any messages", e("do I have any messages"), EarAsk.AnyFrom(null))
        expect("ears: who texted me", e("who texted me"), EarAsk.AnyFrom(null))
        expect("ears: did I text Dad is about the owner", e("did I text Dad"), null)
        expect("ears: tell him sounds good", e("Tell him sounds good"), EarAsk.Reply("him", "sounds good"))
        expect("ears: text her back ok", e("text her back ok"), EarAsk.Reply("her", "ok"))
        expect("ears: answer him yes", e("answer him yes"), EarAsk.Reply("him", "yes"))
        expect("ears: reply on my way", e("reply on my way"), EarAsk.Reply(null, "on my way"))
        expect("ears: reply with ok", e("reply with ok"), EarAsk.Reply(null, "ok"))
        expect("ears: reply to Dad sounds good", e("reply to Dad sounds good"), EarAsk.ReplyTo("Dad sounds good"))
        expect("ears: tell Jess I'm on my way", e("tell Jess I'm on my way"), EarAsk.ReplyTo("Jess I'm on my way"))
        expect("ears: tell me a joke isn't one", e("tell me a joke"), null)
        expect("ears: tell me the weather isn't one", e("tell me the weather"), null)
        expect("ears: an ordinary text isn't one", e("text mom I'm running late"), null)
        expect("ears: call him back", e("call him back"), EarAsk.CallBack("him"))
        expect("ears: call back", e("call back"), EarAsk.CallBack(null))
        expect("ears: call Dad back", e("call Dad back"), EarAsk.CallBack("Dad"))
        expect("ears: call her", e("call her"), EarAsk.CallBack("her"))
        expect("ears: call mom is an ordinary call", e("call mom"), null)
        expect("ears: let me know when Mom texts", e("Let me know when Mom texts"), EarAsk.Watch("Mom", false))
        expect("ears: let me know if Sam replies", e("let me know if Sam replies"), EarAsk.Watch("Sam", false))
        expect("ears: always tell me when Dad texts", e("always tell me when Dad texts"), EarAsk.Watch("Dad", true))
        expect("ears: tell me whenever Jess messages me", e("tell me whenever Jess messages me"), EarAsk.Watch("Jess", true))
        expect("ears: let me know when my timer is done isn't one", e("let me know when my timer is done"), null)
        expect("ears: stop telling me about Dad", e("stop telling me about Dad"), EarAsk.Unwatch("Dad"))
        expect("ears: don't tell me when Mom texts", e("don't tell me when Mom texts"), EarAsk.Unwatch("Mom"))
        expect("ears: ordinary requests aren't ears", listOf("set a timer for 5 minutes", "what's the weather", "what did you do today",
            "play some music", "open settings", "remember that my locker is 42", "read the news").mapNotNull { e(it) }, emptyList<EarAsk>())

        expect("ears: sender from a title", senderOf("Dad (2)", emptyList(), isMessage = true), "Dad")
        expect("ears: a count isn't a person", senderOf("3 new messages", emptyList(), isMessage = true), null)
        expect("ears: not a message, no sender", senderOf("Sale ends today", emptyList(), isMessage = false), null)
        expect("ears: sender from the messages", senderOf("Family", listOf(Said("Jess", "hi", 1), Said("", "ok", 2)), isMessage = true), "Jess")
        expect("ears: names", listOf(namesPerson("dad", "Dad \u2764"), namesPerson("mom", "Mom Smith"), namesPerson("my mom", "Mom"),
            namesPerson("jo", "Joe"), namesPerson("dad", "Grandad")), listOf(true, true, true, false, false))
        val dadRecent = Recent("Dad", 0L)
        expect("ears: he means the last person", whoIsMeant("him", dadRecent, 60_000L), "Dad")
        expect("ears: nothing said means the last person", whoIsMeant(null, dadRecent, 60_000L), "Dad")
        expect("ears: he is forgotten after 15 minutes", whoIsMeant("he", dadRecent, 16 * 60_000L), null)
        expect("ears: a name means itself", whoIsMeant("Jess", dadRecent, 60_000L), "Jess")

        val dad = BroughtItem("d1", "com.google.android.apps.messaging", "Messages", "Dad", "Call me when you can", 2_000L,
            NoticeLevel.Normal, false, null, sender = "Dad",
            said = listOf(Said("Dad", "Are you up?", 1_000L), Said("", "yes", 1_500L), Said("Dad", "Call me when you can", 2_000L)), canReply = true)
        val jess = BroughtItem("j1", "com.whatsapp", "WhatsApp", "Family", "Jess: dinner at 6?", 3_000L, NoticeLevel.Normal, false, null,
            sender = "Jess", said = listOf(Said("Jess", "dinner at 6?", 3_000L)), canReply = true, chat = "Family")
        val shop = BroughtItem("s1", "com.shop", "Shop", "Sale", "50% off", 4_000L, NoticeLevel.Normal, false, null)
        val pile = listOf(dad, jess, shop)
        expect("ears: what did he say", answerWhatSaid(pile, "he", dadRecent, 60_000L, locked = false).first,
            "Dad said: \u201CAre you up?\u201D Then: \u201CCall me when you can\u201D")
        expect("ears: in a group", answerWhatSaid(pile, "Jess", null, 60_000L, false).first, "Jess, in Family, said: \u201Cdinner at 6?\u201D")
        expect("ears: read it is the latest", answerWhatSaid(pile, null, null, 60_000L, false).second?.key, "j1")
        expect("ears: read it after Dad wrote is Dad's", answerWhatSaid(pile, null, dadRecent, 60_000L, false).second?.key, "d1")
        expect("ears: nothing read while locked", answerWhatSaid(pile, "Dad", null, 0L, locked = true).first, "Unlock your phone and I'll read it to you.")
        expect("ears: he, but nobody", answerWhatSaid(pile, "he", null, 0L, false).first, "Who do you mean?")
        expect("ears: nobody by that name", answerWhatSaid(pile, "Sam", null, 0L, false).first, "I don't have anything from Sam right now.")
        val long = dad.copy(said = listOf(Said("Dad", "word ".repeat(200), 2_000L)))
        expect("ears: a long message is cut", readOut(long).endsWith("There's more; open it to read the rest."), true)
        expect("ears: a long message is cut short", readOut(long).length < READ_OUT_LIMIT + 80, true)
        expect("ears: a smelly one says so first", readOut(dad.copy(smell = "it has a link and pushy wording")).startsWith("Careful, this one smells off"), true)
        val clock = { _: Long -> "3:40 PM" }
        expect("ears: did Dad text", answerAnyFrom(pile, "Dad", null, 0L, false, clock), "Yes. Dad texted at 3:40 PM." to "Dad")
        expect("ears: did Jess write", answerAnyFrom(pile, "Jess", null, 0L, false, clock).first, "Yes. Jess sent a message on WhatsApp at 3:40 PM.")
        expect("ears: did Sam text", answerAnyFrom(pile, "Sam", null, 0L, false, clock).first, "Nothing from Sam that I can see.")
        expect("ears: any messages", answerAnyFrom(pile, null, null, 0L, false, clock).first, "Jess and Dad have written.")
        expect("ears: any messages, locked", answerAnyFrom(pile, null, null, 0L, true, clock).first, "2 messages. Unlock your phone to hear who.")
        expect("ears: none", answerAnyFrom(listOf(shop), null, null, 0L, false, clock).first, "No new messages from anyone that I can see.")
        expect("ears: the owner's own reply isn't news", listOf(lastIsOwners(dad), lastIsOwners(dad.copy(said = dad.said.dropLast(1)))), listOf(false, true))

        expect("ears: reply read-back, text", readBackReply("Dad", "Messages", texting = true, words = "sounds good"), "Replying to Dad: \u201Csounds good\u201D")
        expect("ears: reply read-back, app", readBackReply("Jess", "WhatsApp", texting = false, words = "yes"), "Replying to Jess in WhatsApp: \u201Cyes\u201D")
        expect("ears: reply read-back keeps its words in every voice", Personality.entries.map { inVoice(it, readBackReply("Dad", "Messages", true, "ok")) }.toSet().size, 1)
        expect("ears: gate", listOf(gateReply(dad, "sounds good"), gateReply(dad, "the code is 482913"), gateReply(dad.copy(smell = "x"), "yes")),
            listOf(Gate.SayFirst, Gate.LeaveToOwner, Gate.LeaveToOwner))
        expect("ears: split a reply", splitReply("Dad sounds good", pile), "Dad" to "sounds good")
        expect("ears: no one to split to", splitReply("Sam sounds good", pile), null)

        val day = 24 * 3_600_000L
        var watches = addWatch(emptyList(), "Mom", always = false, now = 0L)
        watches = addWatch(watches, "Dad", always = true, now = 0L)
        watches = addWatch(watches, "mom", always = true, now = 5L)
        expect("watch: the same person is changed, not added", watches.map { it.who to it.always }, listOf("Dad" to true, "mom" to true))
        val momOnce = addWatch(emptyList(), "Mom", false, 0L)
        val momText = dad.copy(key = "m1", title = "Mom \u2764", sender = "Mom \u2764")
        expect("watch: fires for her", watchFor(momOnce, momText, day), momOnce[0])
        expect("watch: not for someone else", watchFor(momOnce, dad, day), null)
        expect("watch: once is let go after a week", watchFor(momOnce, momText, 8 * day), null)
        expect("watch: once is done after firing", afterFiring(momOnce, momOnce[0]), emptyList<Watch>())
        expect("watch: always stays", afterFiring(watches, watches[0]), watches)
        expect("watch: removed", removeWatch(watches, "Dad"), listOf(watches[1]) to true)
        expect("watch: not there", removeWatch(watches, "Sam").second, false)
        expect("watch: only so many", (1..40).fold(emptyList<Watch>()) { list, i -> addWatch(list, "P$i", false, 0L) }.size, WATCHES_LIMIT)
        expect("watch: said, unlocked", watchLine(dad, locked = false, voice = Personality.Calm), "Dad texted.")
        expect("watch: said, locked names nobody", watchLine(dad, locked = true), "The message you were waiting for just came.")
        expect("watch: in another app", watchLine(jess, false, Personality.Bouncy), "Jess sent a message on WhatsApp!")
        expect("watch: ack", watchAck("Mom", false), "Okay. I'll tell you when Mom writes.")
        expect("watch: Controls line", watchLineForControls(momOnce[0]) { "Dec 23" }, "Mom · once, asked Dec 23")

        expect("arrival: says who", arrivalLine(dad, Personality.Calm), "Dad texted.")
        expect("arrival: says who, another app", arrivalLine(jess, Personality.Dry), "Jess sent a message on WhatsApp. It'll keep.")
        expect("arrival: smelly wins", arrivalLine(dad.copy(smell = "x"), Personality.Calm), "Careful. Something from Messages smells off.")
        expect("talk: important says who", spokenArrival(dad.copy(level = NoticeLevel.Important), locked = false), "Dad texted!")
        expect("talk: important, locked, names nobody", spokenArrival(dad.copy(level = NoticeLevel.Important), locked = true), "Something important just arrived!")

        // Memory format 7: who held-back messages are from, and the people it listens out for.
        val heldDad = dad.copy(level = NoticeLevel.HeldBack, held = true, canReply = false, chat = "Family")
        val mem7 = MemoryContents(heldBack = listOf(heldDad), watches = watches)
        val back = decodeMemory(encodeMemory(mem7))
        expect("memory 7: held message keeps who and what", back.heldBack, listOf(heldDad))
        expect("memory 7: watches", back.watches, watches)
        expect("memory 7: watches alone aren't empty", MemoryContents(watches = watches).isEmpty, false)
        expect("memory 7: described", describeMemory(MemoryContents(watches = watches), "Buddy").contains("listening out for messages from Dad and mom"), true)
        // A format 6 file, as the A15 has it now, still opens.
        val old = java.io.ByteArrayOutputStream()
        java.io.DataOutputStream(old).use { out ->
            out.writeInt(6)
            out.writeInt(1)
            for (field in listOf("k", "com.x", "X", "Hi", "there")) out.writeUTF(field)
            out.writeLong(7L); out.writeUTF("HeldBack"); out.writeBoolean(false)
            out.writeInt(0); out.writeLong(1L); out.writeLong(2L); out.writeLong(3L); out.writeInt(4); out.writeInt(5); out.writeInt(6); out.writeLong(8L)
            out.writeInt(1); out.writeLong(9L); out.writeUTF("my locker is 42")
            out.writeInt(0); out.writeInt(0)
        }
        val six = decodeMemory(old.toByteArray())
        expect("memory 6 still opens", Triple(six.heldBack.map { it.text to it.sender }, six.facts.map { it.said }, six.watches),
            Triple(listOf("there" to null), listOf("my locker is 42"), emptyList<Watch>()))
    }

    // 0.29: knows when, and matches by meaning
    run {
        val utc = java.time.ZoneId.of("UTC")
        fun at(m: Int, d: Int, y: Int = 2026, h: Int = 12) = java.time.LocalDateTime.of(y, m, d, h, 0).atZone(utc).toInstant().toEpochMilli()
        val mon = java.time.LocalDate.of(2026, 12, 21)
        val wed = java.time.LocalDate.of(2026, 12, 23)
        fun day(said: String, told: java.time.LocalDate = mon) = findDay(said, told)?.date?.toString()
        expect("dates: Thursday", day("my appointment is Thursday at 3"), "2026-12-24")
        expect("dates: next Thursday", day("dinner with Sam next Thursday"), "2026-12-31")
        expect("dates: Monday said on a Monday", day("the meeting is Monday"), "2026-12-21")
        expect("dates: last Friday", day("I paid him last Friday"), "2026-12-18")
        expect("dates: tomorrow", day("pick up the parcel tomorrow"), "2026-12-22")
        expect("dates: day after tomorrow", day("the plumber comes the day after tomorrow"), "2026-12-23")
        expect("dates: yesterday", day("I lent Jo $20 yesterday"), "2026-12-20")
        expect("dates: in 3 days", day("the package comes in 3 days"), "2026-12-24")
        expect("dates: in two weeks", day("results in two weeks"), "2027-01-04")
        expect("dates: Jan 5", day("my flight is Jan 5"), "2027-01-05")
        expect("dates: January 5th", day("my flight is on January 5th"), "2027-01-05")
        expect("dates: 5th of January", day("my flight is the 5th of January"), "2027-01-05")
        expect("dates: 1/5", day("the flight is 1/5"), "2027-01-05")
        expect("dates: the 28th", day("rent is due on the 28th"), "2026-12-28")
        expect("dates: the 3rd is next month", day("rent is due on the 3rd"), "2027-01-03")
        expect("dates: with a year", day("my passport expires March 3, 2028"), "2028-03-03")
        expect("dates: Christmas Eve", day("the party is on Christmas Eve"), "2026-12-24")
        expect("dates: tues.", day("yoga is Tues. at 6"), "2026-12-22")
        expect("dates: the first one named", day("the dentist moved from Friday to Thursday"), "2026-12-25")
        expect("dates: none named", listOf("my locker is 112", "I parked on level 3", "I may be late", "my bike lock is 4471",
            "we sat down", "the sun is out", "add 1/2 cup of sugar", "my shoe size is 9", "Mom's number is 555 0134").mapNotNull { day(it) },
            emptyList<String>())
        expect("dates: a birthday comes round again", findDay("Mum's birthday is March 3", mon)?.yearly, true)
        expect("dates: an appointment doesn't", findDay("my dentist is on March 3", mon)?.yearly, false)

        fun named(d: String, yearly: Boolean = false) = NamedDay(java.time.LocalDate.parse(d), yearly)
        expect("day sentence: tomorrow", daySentence(named("2026-12-24"), wed), "That's tomorrow, Thursday, Dec 24.")
        expect("day sentence: today", daySentence(named("2026-12-23"), wed), "That's today.")
        expect("day sentence: in days", daySentence(named("2026-12-28"), wed), "That's Monday, Dec 28, in 5 days.")
        expect("day sentence: passed", daySentence(named("2026-12-18"), wed), "That was Friday, Dec 18, 5 days ago.")
        expect("day sentence: yesterday", daySentence(named("2026-12-22"), wed), "That was yesterday, Tuesday, Dec 22.")
        expect("day sentence: a birthday comes round", daySentence(named("2026-03-03", yearly = true), wed),
            "That's Wednesday, Mar 3, 2027, in about 2 months.")
        expect("day sentence: months", daySentence(named("2027-06-01"), wed), "That's Tuesday, Jun 1, 2027, in about 5 months.")
        expect("days to go", listOf(daysToGo(named("2026-12-28"), wed), daysToGo(named("2026-12-24"), wed), daysToGo(named("2026-12-23"), wed)),
            listOf("5 days", "1 day: it's tomorrow", "It's today"))
        expect("told when", listOf(at(12, 23, h = 8), at(12, 22), at(12, 21), at(12, 1), at(12, 1, 2025)).map { toldWhen(it, at(12, 23), utc) },
            listOf(null, "yesterday", "on Monday", "on Dec 1", "on Dec 1, 2025"))

        val facts = listOf(
            Fact(at(12, 21), "I parked on level 3"),
            Fact(at(12, 21, h = 13), "my dentist appointment is Thursday at 3"),
            Fact(at(12, 1), "Mum's birthday is March 3"),
            Fact(at(12, 22), "my car keys are in the blue bowl"),
            Fact(at(12, 23, h = 9), "my locker is 112"),
            Fact(at(12, 20), "my bike lock is 4471"),
        )
        fun recalled(q: String) = recall(q, facts).map { it.said }
        expect("meaning: leave the car", recalled("where did I leave the car?"), listOf("I parked on level 3"))
        expect("meaning: car keys", recalled("where are my car keys"), listOf("my car keys are in the blue bowl"))
        expect("meaning: keys", recalled("where did I put my keys"), listOf("my car keys are in the blue bowl"))
        expect("meaning: checkup", recalled("when is my checkup"), listOf("my dentist appointment is Thursday at 3"))
        expect("meaning: mom is mum", recalled("when is mom's birthday"), listOf("Mum's birthday is March 3"))
        expect("meaning: mother", recalled("when's my mother's birthday"), listOf("Mum's birthday is March 3"))
        expect("meaning: not a wifi password from a bike lock", recalled("what's the wifi password"), emptyList<String>())
        expect("meaning: bike code", recalled("what's the code for my bike"), listOf("my bike lock is 4471"))
        expect("meaning: nothing about the weather", recalled("what's the weather"), emptyList<String>())

        fun says(ask: String, voice: Personality = Personality.Calm) =
            answerMemory(parseMemoryAsk(ask)!!, facts, at(12, 23, h = 15), false, "Rex", voice, utc)?.say
        expect("when: told on Monday", says("where did I leave the car?"), "You told me on Monday that you parked on level 3.")
        expect("when: told today says nothing of when", says("what's my locker number"), "You told me your locker is 112.")
        expect("when: and the day it names", says("when is my appointment?"),
            "You told me on Monday that your dentist appointment is Thursday at 3. That's tomorrow, Thursday, Dec 24.")
        expect("when: the roadmap's question", says("when did I say my appointment was?"),
            "You told me on Monday that your dentist appointment is Thursday at 3. That's tomorrow, Thursday, Dec 24.")
        expect("when: Bouncy", says("where did I leave the car?", Personality.Bouncy), "You told me on Monday that you parked on level 3!")
        expect("when: Dry", says("where did I leave the car?", Personality.Dry), "You parked on level 3. You told me on Monday. You're welcome.")
        expect("when: how many days", says("how many days until my appointment?"),
            "1 day: it's tomorrow. Your dentist appointment is Thursday at 3: Thursday, Dec 24.")
        expect("when: how long until a birthday", says("how long until mom's birthday"),
            "70 days. Mum's birthday is March 3: Wednesday, Mar 3, 2027.")
        expect("when: a birthday comes round", says("when is mum's birthday"),
            "You told me on Dec 1 that Mum's birthday is March 3. That's Wednesday, Mar 3, 2027, in about 2 months.")
        expect("when did I tell you: parse", parseMemoryAsk("when did I tell you about my locker?"), MemoryAsk.WhenTold("my locker"))
        expect("when did I tell you: mention", parseMemoryAsk("when did I mention the bike lock"), MemoryAsk.WhenTold("the bike lock"))
        expect("when did I say is a question", parseMemoryAsk("when did I say my appointment was") is MemoryAsk.Question, true)
        expect("when did I tell you: answer", says("when did I tell you about the car keys?"), "You told me yesterday: your car keys are in the blue bowl.")
        expect("when did I tell you: today", says("when did I tell you about my locker"), "You told me today: your locker is 112.")
        expect("when did I tell you: nothing", says("when did I tell you about my passport")?.contains("passport"), true)

        val deeds = listOf(Deed(at(12, 22, h = 9), "Started a 10 minute timer"), Deed(at(12, 22, h = 18), "Turned on the flashlight"),
            Deed(at(12, 21, h = 7), "Set an alarm for 7:00 AM"), Deed(at(12, 23, h = 8), "Paused the music"))
        val clock = { _: Long -> "9:00 AM" }
        expect("deeds day: yesterday", parseDeedsDay("What did you do yesterday?", wed), 1)
        expect("deeds day: on Monday", parseDeedsDay("what did you do on Monday", wed), 2)
        expect("deeds day: last Wednesday is a week ago", parseDeedsDay("what did you do last Wednesday", wed), 7)
        expect("deeds day: today isn't one", parseDeedsDay("what did you do today", wed), null)
        expect("deeds: yesterday", answerDeedsOn(deeds, 1, wed, utc, clock), "Yesterday I started a 10 minute timer and turned on the flashlight.")
        expect("deeds: Monday", answerDeedsOn(deeds, 2, wed, utc, clock), "One thing on Monday: set an alarm for 7:00 AM, at 9:00 AM.")
        expect("deeds: nothing", answerDeedsOn(deeds, 7, wed, utc, clock), "Nothing last Wednesday.")
    }

    // 0.30: teaching
    run {
        fun t(x: String) = parseTeach(x)
        expect("teach: when I say", t("When I say goodnight, turn on Do Not Disturb and set an alarm for 7"),
            TeachAsk.WhenISay("goodnight, turn on Do Not Disturb and set an alarm for 7"))
        expect("teach: by X I mean Y", t("by Pops I mean Dad"), TeachAsk.WhenISay("Pops, I mean Dad"))
        expect("teach: X means Y", t("Pops means my dad"), TeachAsk.Name("Pops", "dad"))
        expect("teach: I call my dad Pops", t("I call my dad Pops"), TeachAsk.Name("Pops", "dad"))
        expect("teach: call my mom Mama from now on", t("call my mom Mama from now on"), TeachAsk.Name("Mama", "mom"))
        expect("teach: what have I taught you", t("What have I taught you?"), TeachAsk.ListTaught)
        expect("teach: what shortcuts do you know", t("what shortcuts do you know"), TeachAsk.ListTaught)
        expect("teach: be a bit quieter", t("be a bit quieter"), TeachAsk.Talk(more = false))
        expect("teach: talk less", t("talk less please"), TeachAsk.Talk(more = false))
        expect("teach: you talk too much", t("you talk too much"), TeachAsk.Talk(more = false))
        expect("teach: you can talk more", t("you can talk more"), TeachAsk.Talk(more = true))
        expect("teach: forget the goodnight shortcut", t("forget the goodnight shortcut"), TeachAsk.Unteach("goodnight"))
        expect("teach: stop calling Dad Pops", t("stop calling Dad Pops"), TeachAsk.Unteach("Pops"))
        expect("teach: ordinary requests aren't teaching", listOf("set a timer for 5 minutes", "call mom", "what's the weather",
            "remember my locker is 112", "what did he say", "turn the volume down", "let me know when Mom texts").mapNotNull { t(it) },
            emptyList<TeachAsk>())

        val goodnight = workOutTeach("goodnight, turn on Do Not Disturb and set an alarm for 7")
        expect("teach: goodnight's two steps", goodnight, Taught.NewShortcut("goodnight", listOf("turn on Do Not Disturb", "set an alarm for 7")))
        expect("teach: no comma", workOutTeach("lights out turn off the flashlight then pause the music"),
            Taught.NewShortcut("lights out", listOf("turn off the flashlight", "pause the music")))
        expect("teach: quoted", workOutTeach("\u201Cgood morning\u201D what's the weather and what's the news"),
            Taught.NewShortcut("good morning", listOf("what's the weather", "what's the news")))
        expect("teach: three steps", (workOutTeach("bedtime, silence my phone, set an alarm for 6:30 and turn off the flashlight") as Taught.NewShortcut).steps,
            listOf("silence my phone", "set an alarm for 6:30", "turn off the flashlight"))
        expect("teach: one step that has 'and' in it", (workOutTeach("party time, play rock and roll") as? Taught.NewShortcut)?.steps,
            listOf("play rock and roll"))
        expect("teach: a name", workOutTeach("Pops, I mean Dad"), Taught.NewAlias("Pops", "Dad"))
        expect("teach: a name, no comma", workOutTeach("Pops I mean my dad"), Taught.NewAlias("Pops", "dad"))
        expect("teach: texts aren't allowed", workOutTeach("I'm late, text Jess I'm running late"), Taught.NotAllowed)
        expect("teach: calls aren't allowed", workOutTeach("help, call mom"), Taught.NotAllowed)
        expect("teach: not understood", workOutTeach("blorp, frobnicate the wibble"), Taught.NotUnderstood)
        expect("teach: a shortcut can't name itself", workOutTeach("pause the music, pause the music") is Taught.NewShortcut, false)
        expect("shortcut: allowed kinds", listOf("set a timer for 5 minutes", "set an alarm for 7", "turn on the flashlight", "pause the music",
            "silence my phone", "turn on do not disturb", "what's the weather").map { shortcutStepOk(it) }, List(7) { true })
        expect("shortcut: not allowed", listOf("call mom", "text Jess hi", "open settings", "search the web for cats").map { shortcutStepOk(it) },
            List(4) { false })
        expect("shortcut: ack", shortcutAck("goodnight", listOf("turn on Do Not Disturb", "set an alarm for 7")),
            "Okay. When you say \u201Cgoodnight\u201D, I'll turn on Do Not Disturb and set an alarm for 7.")

        val list1 = addShortcut(emptyList(), "goodnight", listOf("turn on Do Not Disturb"), 1L)
        val list2 = addShortcut(list1, "Goodnight!", listOf("set an alarm for 7"), 2L)
        expect("shortcut: same trigger is replaced", list2.map { it.steps }, listOf(listOf("set an alarm for 7")))
        expect("shortcut: found as said", shortcutFor("Goodnight.", list2)?.since, 2L)
        expect("shortcut: only exactly", shortcutFor("goodnight moon", list2), null)
        expect("shortcut: heard as two words", shortcutFor("Good night", list2)?.since, 2L)
        expect("shortcut: taught as two words, said as one", shortcutFor("goodnight", addShortcut(emptyList(), "good night", listOf("pause the music"), 3L))?.since, 3L)
        expect("shortcut: hyphen", shortcutFor("Good-night!", list2)?.since, 2L)
        expect("shortcut: two words replace one", addShortcut(list2, "good night", listOf("pause the music"), 4L).size, 1)
        expect("shortcut: only so many", (1..40).fold(emptyList<Shortcut>()) { l, i -> addShortcut(l, "s$i", listOf("pause the music"), 0L) }.size,
            SHORTCUTS_LIMIT)

        val names = addAlias(addAlias(emptyList(), "Pops", "Dad", 1L), "Nana", "Grandma Rose", 2L)
        expect("alias: call Pops", withAliases("call Pops", names), "call Dad")
        expect("alias: what did pops say", withAliases("what did pops say", names), "what did Dad say")
        expect("alias: whole words only", withAliases("play some Popsicle songs", names), "play some Popsicle songs")
        expect("alias: two at once", withAliases("text Nana that Pops is here", names), "text Grandma Rose that Dad is here")
        expect("alias: replaced", addAlias(names, "pops", "Grandpa", 3L).map { it.name to it.means }, listOf("Nana" to "Grandma Rose", "pops" to "Grandpa"))
        expect("alias: not a pronoun", goodAlias("him", "Dad"), false)
        expect("alias: ack", aliasAck("Pops", "Dad"), "Okay. When you say Pops, I'll know you mean Dad.")
        expect("taught: find", findTaught("Goodnight", list2, names).let { (s, a) -> (s != null) to (a != null) }, true to false)
        expect("taught: find a name", findTaught("pops", list2, names).second?.means, "Dad")
        expect("taught: list", listTaughtAnswer(list2, names),
            "3 things. \u201CGoodnight!\u201D: set an alarm for 7. Pops means Dad. Nana means Grandma Rose.")
        expect("taught: nothing", listTaughtAnswer(emptyList(), emptyList()).startsWith("Nothing yet"), true)

        expect("talk: quieter", talkStep(TalkLevel.Important, more = false), TalkLevel.Silent)
        expect("talk: already quiet", talkStep(TalkLevel.Silent, more = false), null)
        expect("talk: more", talkStep(TalkLevel.Silent, more = true), TalkLevel.Important)
        expect("talk: answer", talkAnswer(TalkLevel.Important, TalkLevel.Silent, false).startsWith("Okay, quieter."), true)

        // Memory format 8 keeps them, and a format 7 file (0.28's) still opens.
        val m8 = MemoryContents(shortcuts = list2, aliases = names, watches = listOf(Watch("Mom", false, 5L)),
            heldBack = listOf(BroughtItem("k", "com.x", "X", "Dad", "hi", 7L, NoticeLevel.HeldBack, true, null, sender = "Dad")))
        val back8 = decodeMemory(encodeMemory(m8))
        expect("memory 8: shortcuts and names", back8.shortcuts to back8.aliases, list2 to names)
        expect("memory 8: taught alone isn't empty", MemoryContents(aliases = names).isEmpty, false)
        val plain = encodeMemory(m8.copy(shortcuts = emptyList(), aliases = emptyList()))
        val v7 = plain.copyOf(plain.size - 8).also { it[3] = 7 }
        expect("memory 7 still opens", decodeMemory(v7), m8.copy(shortcuts = emptyList(), aliases = emptyList()))
    }

    // 0.31: character
    run {
        expect("character: each style's preset words like that style", Personality.entries.map { presetOf(it).style() }, Personality.entries.toList())
        for (p in Personality.entries) {
            val c = presetOf(p)
            expect("character: ${p.label} face and voice stay close to before",
                listOf(c.faceTempo - p.faceTempo, c.faceCheer - p.faceCheer, c.speechRate - p.speechRate, c.speechPitch - p.speechPitch)
                    .all { kotlin.math.abs(it) < 0.08f }, true)
        }
        fun c(x: String) = parseCharacterAsk(x)
        expect("character: be more playful", c("Be more playful"), CharacterAsk.Nudge(Dial.Energy, up = true))
        expect("character: can you be a bit calmer", c("can you be a bit calmer?"), CharacterAsk.Nudge(Dial.Energy, up = false))
        expect("character: livelier", c("be livelier please"), CharacterAsk.Nudge(Dial.Energy, up = true))
        expect("character: drier", c("be drier"), CharacterAsk.Nudge(Dial.Wit, up = true))
        expect("character: more sarcastic", c("be more sarcastic"), CharacterAsk.Nudge(Dial.Wit, up = true))
        expect("character: less sarcastic", c("be less sarcastic"), CharacterAsk.Nudge(Dial.Wit, up = false))
        expect("character: nicer", c("be nicer"), CharacterAsk.Nudge(Dial.Wit, up = false))
        expect("character: more serious", c("I want you to be more serious"), CharacterAsk.Nudge(Dial.Wit, up = false))
        expect("character: more curious", c("be more curious"), CharacterAsk.Nudge(Dial.Curiosity, up = true))
        expect("character: less nosy", c("be less nosy"), CharacterAsk.Nudge(Dial.Curiosity, up = false))
        expect("character: be yourself again", c("be yourself again"), CharacterAsk.Reset)
        expect("character: describe yourself", c("describe yourself"), CharacterAsk.Describe)
        expect("character: what's your personality like", c("what's your personality like?"), CharacterAsk.Describe)
        expect("character: not these", listOf("be quieter", "calm down", "set a timer for 5 minutes", "play more music", "be careful",
            "what's the weather", "more", "be more").mapNotNull { c(it) }, emptyList<CharacterAsk>())
        expect("character: be quieter stays teaching", parseTeach("be quieter"), TeachAsk.Talk(more = false))

        val calm = presetOf(Personality.Calm)
        val (n1, a1) = nudge(calm, calm, Dial.Energy, up = true)!!
        expect("nudge: moves the dial and its anchor", listOf(n1.energy, a1.energy).map { (it * 100).toInt() }, listOf(35, 35))
        expect("nudge: at the end", nudge(calm.with(Dial.Energy, 1f), calm, Dial.Energy, up = true), null)
        expect("nudge: nearly at the end still moves", nudge(calm.with(Dial.Energy, 0.95f), calm, Dial.Energy, up = true)?.first?.energy, 1f)
        var twice = calm
        repeat(3) { twice = nudge(twice, twice, Dial.Energy, true)!!.first }
        expect("nudge: three times playful talks Bouncy", twice.style(), Personality.Bouncy)
        expect("nudge: answer", nudgeAnswer(Dial.Energy, true, Personality.Calm, Personality.Calm), "Alright. A little more playful.")
        expect("nudge: answer when the words change", nudgeAnswer(Dial.Energy, true, Personality.Calm, Personality.Bouncy),
            "Okay! More playful it is! You'll hear it in how I talk, too: more like Bouncy.")
        expect("nudge: Dry answer", nudgeAnswer(Dial.Wit, false, Personality.Dry, Personality.Dry), "Fine. More earnest. Don't get used to it.")
        expect("nudge: at the end answer", atLimitAnswer(Dial.Energy, true), "I'm already as bouncy as I get on that one.")
        expect("describe", describeCharacter(calm), "I'm very calm, very earnest and somewhere between content and nosy.")
        expect("describe Dry", describeCharacter(presetOf(Personality.Dry)), "I'm somewhere between calm and bouncy, very dry and fairly nosy.")

        val played = driftDay(calm, calm, DayUse(plays = 20, asks = 0))
        expect("drift: lots of play, a little bouncier", (played.energy * 1000).toInt(), 210)
        expect("drift: a quiet day, a little calmer", (driftDay(calm, calm, DayUse(0, 0)).energy * 1000).toInt(), 195)
        expect("drift: an ordinary day, no change", driftDay(calm, calm, DayUse(plays = 6, asks = 5)), calm)
        var long = calm
        repeat(100) { long = driftDay(long, calm, DayUse(30, 0)) }
        expect("drift: never more than 15 from where you put it", (long.energy * 100).toInt(), 35)
        var quiet = calm
        repeat(100) { quiet = driftDay(quiet, calm, DayUse(0, 0)) }
        expect("drift: nor less", (quiet.energy * 100 + 0.5f).toInt(), 5)
        expect("drift: questions, a little more curious", driftDay(calm, calm, DayUse(5, 10)).curiosity > calm.curiosity, true)
        expect("drift: wit doesn't drift", long.wit, calm.wit)
        expect("drift note: none yet", driftNote(calm, played), null)
        expect("drift note: bouncier", driftNote(calm, calm.with(Dial.Energy, 0.26f))?.first, "Drifted a little bouncier: lots of play lately.")
        expect("drift note: calmer", driftNote(calm, calm.with(Dial.Energy, 0.14f))?.first, "Drifted a little calmer: quiet days lately.")

        val notes = (1..40).fold(emptyList<CharacterNote>()) { l, i -> addNote(l, i.toLong(), "note $i") }
        expect("history: only so many", notes.size to notes.first().text, CHARACTER_NOTES_LIMIT to "note 11")
        expect("history: saved and read", notesFromText(notesToText(notes)), notes)
        expect("history: a line with a bar in it", notesFromText(notesToText(listOf(CharacterNote(5L, "a | b")))), listOf(CharacterNote(5L, "a | b")))
        expect("history: asked", askedNote(Dial.Wit, up = false), "You asked me to be more earnest.")
        val t = Temperament()
        val bouncyT = t.withCharacter(presetOf(Personality.Bouncy), 7L)
        val calmT = t.withCharacter(calm, 7L)
        expect("roam: bouncier plays and moves more", bouncyT.play > calmT.play && bouncyT.pace > calmT.pace, true)
        expect("roam: nosier is more curious", t.withCharacter(calm.with(Dial.Curiosity, 1f), 7L).curious > calmT.curious, true)
        expect("dial percent", listOf(dialPercent(0f), dialPercent(0.355f), dialPercent(1f)), listOf(0, 35, 100))
    }

    // So the JSON can be checked by another tool in Claude's workspace.
    java.io.File(System.getProperty("java.io.tmpdir"), "critter_tools.json").writeText("[" + brainTools.joinToString(",") { it.json } + "]")
    java.io.File(System.getProperty("java.io.tmpdir"), "critter_tools_v3.json").writeText("[" + brainToolsV3.joinToString(",") { it.json } + "]")
    java.io.File(System.getProperty("java.io.tmpdir"), "critter_tools_original.json")
        .writeText("[" + brainToolsOriginal.joinToString(",") { it.json } + "]")

    println(if (failures == 0) "ALL PASSED" else "$failures FAILED")
}
