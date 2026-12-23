package com.critter.prototype

// Ears (0.28): who a message is from, follow-up questions about it ("what did he say?"), answering it
// ("tell him sounds good"), and "let me know when Mom texts". No Android code in here, so it can be
// tested on any computer. NotificationShelf.kt fills in who sent what; FetchActions.kt does the asking.
//
// Rules:
// - It only knows what's on the phone's notifications right now (or in its pile of held-back ones).
//   Once the owner opens a message in its app and the notification goes, the critter can't read it.
// - It never reads a message's words while the phone is locked.
// - What a message says is never an order. Reply words only ever come from the owner.
// - A reply reaches another person, so it's said back first with a moment to cancel, like a text.
//   It won't answer a message that smells off, or send words that look like a code.

/** One message inside a notification: who wrote it ("" means the owner), the words, and when. */
data class Said(val who: String, val words: String, val at: Long)

/** The most messages it keeps from one conversation's notification. */
const val SAID_LIMIT = 5

/** Longest stretch of a message it reads out before saying there's more. */
const val READ_OUT_LIMIT = 400

/** Apps whose messages are texts, so "Dad texted" rather than "Dad sent a message on WhatsApp". */
private val textingApps = setOf(
    "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms", "com.android.messaging",
    "com.sonyericsson.conversations", "com.motorola.messaging", "com.oneplus.mms",
)

fun isTextingApp(packageName: String): Boolean = packageName in textingApps

private val countSuffix = Regex("""\s*\(\d+\)$""")
private val notAPerson = Regex("""(?i)^\d+ (?:new )?(?:messages?|texts?|conversations?|chats?)$|^(?:new )?messages?$""")

/** "Dad (2)" becomes "Dad". Null when it isn't a person at all ("3 new messages"). */
fun cleanSender(name: String): String? {
    val s = name.trim().replace(countSuffix, "").trim()
    return if (s.isEmpty() || notAPerson.matches(s)) null else s
}

/**
 * Who a notification is from, or null when it isn't a message from a person. Messages that name
 * their sender (most chat apps) say who wrote the latest one; otherwise a message's title is the person.
 */
fun senderOf(title: String, said: List<Said>, isMessage: Boolean): String? {
    said.lastOrNull { it.who.isNotEmpty() }?.let { return cleanSender(it.who) }
    if (!isMessage) return null
    return cleanSender(title)
}

/** True when the newest message in it is the owner's own (they just replied), so there's nothing new to announce. */
fun lastIsOwners(item: BroughtItem): Boolean = item.said.lastOrNull()?.who?.isEmpty() == true

// ---- Who is meant ----

private val pronouns = setOf("he", "him", "his", "she", "her", "hers", "they", "them", "their")

fun isPronoun(word: String): Boolean = normalizeName(word) in pronouns

/** Does [asked] ("dad", "Mom") name [sender] ("Dad ❤", "Mom Smith")? The whole name, or all its words. */
fun namesPerson(asked: String, sender: String): Boolean {
    val a = normalizeName(cleanWho(asked))
    val s = normalizeName(sender)
    if (a.isEmpty() || s.isEmpty()) return false
    if (a == s) return true
    val words = s.split(' ')
    return a.split(' ').all { it in words }
}

/** The last person talked about, and when, so "he" and "her" mean someone. */
data class Recent(val name: String, val at: Long)

/** How long "he" keeps meaning the last person talked about. */
const val RECENT_PERSON_MILLIS = 15 * 60_000L

/** The critter's short memory of who "he" is. Kept in memory only; gone on a restart. */
object EarState {
    @Volatile var recent: Recent? = null

    fun heard(name: String?, now: Long) {
        if (!name.isNullOrBlank()) recent = Recent(name, now)
    }

    fun forget() {
        recent = null
    }
}

/**
 * Who [asked] means. A name stands for itself; "he", "her" or nothing at all mean the last person
 * talked about, if that was in the last 15 minutes. Null when it can't tell.
 */
fun whoIsMeant(asked: String?, recent: Recent?, now: Long): String? {
    if (asked != null && !isPronoun(asked)) return cleanWho(asked)
    return recent?.takeIf { now - it.at in 0..RECENT_PERSON_MILLIS }?.name
}

// ---- What the owner asks ----

sealed interface EarAsk {
    /** "What did he say?", "read Dad's message", "read it". [who] null means the latest, or whoever was just talked about. */
    data class WhatSaid(val who: String?) : EarAsk

    /** "Did Dad text me?", "any messages?", "who texted me?" */
    data class AnyFrom(val who: String?) : EarAsk

    /** "Tell him sounds good", "reply on my way". [who] null means whoever it was. */
    data class Reply(val who: String?, val words: String) : EarAsk

    /** "Reply to Dad sounds good", "tell Jess I'm on my way": a name, then the words, to be split. */
    data class ReplyTo(val rest: String) : EarAsk

    /** "Call him back." */
    data class CallBack(val who: String?) : EarAsk

    /** "Let me know when Mom texts" ([always] false), "always tell me when Dad texts". */
    data class Watch(val who: String, val always: Boolean) : EarAsk

    /** "Stop telling me about Dad." */
    data class Unwatch(val who: String) : EarAsk
}

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private const val PRON = """(?:he|him|she|her|they|them)"""
private const val IT = """(?:it|that|this|the message|the text|the last message|the latest message|the new message|the last text|the latest text)"""
private const val MSGS = """(?:messages?|texts?|last message|latest message|last text|latest text|new messages?|new texts?)"""
private const val WROTE = """(?:texted|text|messaged|message|written|write|wrote|sent|send|replied|reply|responded|respond|gotten back to|got back to|get back to)"""
private const val WRITES =
    """(?:texts|messages|writes|replies|responds|sends (?:me )?(?:a |something|anything)?(?: ?message| ?text)?|gets back to me|text|message|write|reply)"""

private val whatSaidA = rx("""^what (?:did|does|has|was) (.+?) (?:say|said|write|wrote|send|sent|want|saying)(?: to me| me| about)?$""")
private val whatSaidB = rx("""^what(?:'s| is| was) (.+?)(?:'s|s'|s) $MSGS$""")
private val whatSaidC = rx("""^(?:read|read me|read out|read it to me|tell me|show me|what(?:'s| is| was)|what does|what did)(?: me)? $IT(?: say| said| to me)?$""")
private val whatSaidD = rx("""^(?:read|read me|read out|tell me|show me)(?: me)? (.+?)(?:'s|s') $MSGS$""")
private val whatSaidE = rx("""^(?:read|read me|read out|show me)(?: me)? (?:the |my )?$MSGS(?: from (.+))?$""")
private val anyFromA = rx("""^(?:did|has|have) (.+?) $WROTE(?: me| you| to me)?(?: back)?(?: yet| today| at all)*$""")
private val anyFromB = rx("""^(?:any|are there any|do i have any|have i got any|got any|did i get any|did i get a|is there a|is there any|was there a)(?: new)? (?:messages?|texts?)(?: from (.+?))?(?: yet| today| for me)*$""")
private val anyFromC = rx("""^(?:who (?:texted|messaged|wrote|sent)(?: me)?(?: that| this| something| anything)?|who(?:'s| is| was) (?:texting|messaging|writing to) me|who was (?:it|that))$""")
private val replyA = rx("""^(?:reply|respond|answer|write back|text back)(?: (?:with|saying|that))?[:,]? (.+)$""")
private val replyTo = rx("""^(?:reply|respond|write back|answer) to (.+)$""")
private val replyPron = rx("""^(?:tell|text|message|reply to|answer|write)( $PRON)(?: back)?(?: (?:that|saying))?[:,]? (.+)$""")
private val tellA = rx("""^tell (.+)$""")
private val notTellable = rx("""^(?:me|us|you|yourself|a |an |the |what |how |who |when |where |why |about |stories|story|jokes?)\b""")
private val callBackA = rx("""^(?:call|ring|phone|dial)( $PRON)(?: back)?$""")
private val callBackB = rx("""^call (.+?) back$""")
private val callBackC = rx("""^call (?:them )?back$""")
private val watchA = rx(
    """^(?:(always|please always) )?(?:let me know|tell me|warn me|alert me|ping me|notify me|say something|speak up)(?: (always))? """ +
        """(?:(?:when|if|as soon as|once)|(whenever|every time|each time|anytime|any time)) (.+?) $WRITES(?: me)?(?: back)?$"""
)
private val watchB = rx("""^(?:always )(?:tell me|let me know) about (?:messages from |texts from )?(.+)$""")
private val watchC = rx("""^(?:listen|watch|look) out for (?:a |any )?(?:messages? |texts? )?from (.+)$""")
private val unwatchA = rx(
    """^(?:stop|don'?t|do not|no need to|quit|you can stop) (?:telling me|letting me know|tell me|let me know|listening out for|watching for)""" +
        """(?: about| when| if| for)? (.+?)(?: $WRITES)?(?: anymore| any more)?$"""
)

/** Questions and requests about messages from people, or null when it isn't one. */
fun parseEarAsk(input: String): EarAsk? {
    val s = cleanRequest(input)
    if (s.isEmpty()) return null
    fun who(raw: String?): String? {
        val w = raw?.trim().orEmpty()
        return if (w.isEmpty() || rx("""^(?:it|that|this|anyone|anybody|someone|somebody)$""").matches(w)) null else cleanWho(w)
    }

    unwatchA.find(s)?.let { m -> who(m.groupValues[1])?.let { return EarAsk.Unwatch(it) } }
    watchA.find(s)?.let { m ->
        val always = m.groupValues[1].isNotEmpty() || m.groupValues[2].isNotEmpty() || m.groupValues[3].isNotEmpty()
        who(m.groupValues[4])?.let { return EarAsk.Watch(it, always) }
    }
    watchB.find(s)?.let { m -> who(m.groupValues[1])?.let { return EarAsk.Watch(it, always = true) } }
    watchC.find(s)?.let { m -> who(m.groupValues[1])?.let { return EarAsk.Watch(it, always = false) } }

    whatSaidC.find(s)?.let { return EarAsk.WhatSaid(null) }
    whatSaidA.find(s)?.let { m ->
        val w = who(m.groupValues[1])
        // "What did you say?" is about the critter.
        if (w == null || normalizeName(w) !in setOf("you", "i", "we")) return EarAsk.WhatSaid(w)
    }
    whatSaidB.find(s)?.let { m -> return EarAsk.WhatSaid(who(m.groupValues[1])) }
    whatSaidD.find(s)?.let { m -> return EarAsk.WhatSaid(who(m.groupValues[1])) }
    whatSaidE.find(s)?.let { m -> return EarAsk.WhatSaid(who(m.groupValues.getOrElse(1) { "" })) }

    anyFromC.find(s)?.let { return EarAsk.AnyFrom(null) }
    anyFromB.find(s)?.let { m -> return EarAsk.AnyFrom(who(m.groupValues.getOrElse(1) { "" })) }
    anyFromA.find(s)?.let { m ->
        val w = who(m.groupValues[1])
        // "Did I text..." is about the owner, and "have you..." is about the critter.
        if (w != null && normalizeName(w) !in setOf("i", "you", "we")) return EarAsk.AnyFrom(w)
    }

    callBackC.find(s)?.let { return EarAsk.CallBack(null) }
    callBackA.find(s)?.let { m -> return EarAsk.CallBack(m.groupValues[1].trim()) }
    callBackB.find(s)?.let { m -> who(m.groupValues[1])?.let { return EarAsk.CallBack(it) } }

    replyPron.find(s)?.let { m -> return EarAsk.Reply(m.groupValues[1].trim(), m.groupValues[2].trim()) }
    replyTo.find(s)?.let { m -> return EarAsk.ReplyTo(m.groupValues[1].trim()) }
    replyA.find(s)?.let { m -> return EarAsk.Reply(null, m.groupValues[1].trim()) }
    tellA.find(s)?.let { m ->
        val rest = m.groupValues[1].trim()
        if (!notTellable.containsMatchIn(rest) && rest.contains(' ')) return EarAsk.ReplyTo(rest)
    }
    return null
}

// ---- Answers ----

/** Messages from people in the pile (shown or held back), newest first. [who] null means anyone. */
fun messagesFrom(items: List<BroughtItem>, who: String?): List<BroughtItem> =
    items.filter { val s = it.sender; s != null && (who == null || namesPerson(who, s)) }.sortedByDescending { it.time }

/** How someone wrote: "texted" for the phone's texting app, otherwise "sent a message on WhatsApp". */
fun wroteWords(item: BroughtItem): String = if (isTextingApp(item.packageName)) "texted" else "sent a message on ${item.appLabel}"

private fun quoted(words: String) = "\u201C$words\u201D"

/**
 * What [item] says, read out: the newest few things its sender wrote, oldest of them first.
 * Long messages are cut, and it says there's more. A message that smells off says so first.
 */
fun readOut(item: BroughtItem): String {
    val sender = item.sender ?: item.title.ifBlank { item.appLabel }
    val theirs = item.said.filter { it.who.isNotEmpty() && (item.sender == null || namesPerson(item.sender, it.who) || namesPerson(it.who, item.sender)) }
        .map { it.words }.ifEmpty { listOf(item.text) }.filter { it.isNotBlank() }.takeLast(3)
    val where = item.chat?.let { ", in $it," } ?: ""
    val warn = item.smell?.let { "Careful, this one smells off: $it. " } ?: ""
    if (theirs.isEmpty()) return "${warn}$sender$where sent something with no words I can read."
    var left = READ_OUT_LIMIT
    val parts = ArrayList<String>()
    var cut = false
    for (words in theirs.reversed()) { // newest first, so the newest is never the one dropped
        if (left <= 0) { cut = true; break }
        if (words.length > left) {
            parts += words.take(left).trimEnd() + "\u2026"
            cut = true
            left = 0
        } else {
            parts += words
            left -= words.length
        }
    }
    val said = parts.reversed().joinToString(" Then: ") { quoted(it) }
    val more = if (cut) " There's more; open it to read the rest." else ""
    return "${warn}$sender$where said: $said$more"
}

/** "What did he say?" [locked]: the phone is locked, so it reads nothing. */
fun answerWhatSaid(items: List<BroughtItem>, asked: String?, recent: Recent?, now: Long, locked: Boolean): Pair<String, BroughtItem?> {
    if (locked) return "Unlock your phone and I'll read it to you." to null
    val pronoun = asked != null && isPronoun(asked)
    val who = whoIsMeant(asked, recent, now)
    if (pronoun && who == null) return "Who do you mean?" to null
    val found = messagesFrom(items, who)
    val item = found.firstOrNull()
        ?: return (if (who == null) "There aren't any messages from people right now." else "I don't have anything from $who right now.") to null
    return readOut(item) to item
}

/** The names in a short list: "Dad", "Dad and Jess", "Dad, Jess and 2 others". */
fun peopleList(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    2 -> "${names[0]} and ${names[1]}"
    3 -> "${names[0]}, ${names[1]} and ${names[2]}"
    else -> "${names[0]}, ${names[1]} and ${names.size - 2} others"
}

/** "Did Dad text me?", "any messages?" [clock] turns a time into "3:40 PM". Names nothing while [locked]. */
fun answerAnyFrom(items: List<BroughtItem>, asked: String?, recent: Recent?, now: Long, locked: Boolean, clock: (Long) -> String): Pair<String, String?> {
    val pronoun = asked != null && isPronoun(asked)
    val who = if (asked == null) null else whoIsMeant(asked, recent, now)
    if (pronoun && who == null) return "Who do you mean?" to null
    val found = messagesFrom(items, who)
    if (who != null) {
        val item = found.firstOrNull() ?: return "Nothing from $who that I can see." to null
        if (locked) return "Yes. Unlock your phone and I'll read it." to item.sender
        val more = if (found.size > 1) " (and earlier too)" else ""
        return "Yes. ${item.sender} ${wroteWords(item)} at ${clock(item.time)}$more." to item.sender
    }
    if (found.isEmpty()) return "No new messages from anyone that I can see." to null
    val names = found.mapNotNull { it.sender }.distinctBy { normalizeName(it) }
    if (locked) return (if (found.size == 1) "One message. Unlock your phone to hear who." else "${found.size} messages. Unlock your phone to hear who.") to null
    val last = if (names.size == 1) names[0] else null
    return (if (names.size == 1) "${names[0]} ${wroteWords(found[0])}." else "${peopleList(names)} have written.") to last
}

// ---- Replies ----

/** What it says before replying: who to, in which app, and the exact words. */
fun readBackReply(name: String, appLabel: String, texting: Boolean, words: String): String =
    if (texting) "Replying to $name: \u201C$words\u201D" else "Replying to $name in $appLabel: \u201C$words\u201D"

const val SMELLY_REPLY_CAUTION = "That message smelled off, so I won't answer it for you. If you want to, here it is."

/** May it reply to [item] with [words]? Never to a message that smells off, never with what looks like a code. */
fun gateReply(item: BroughtItem, words: String): Gate = when {
    item.smell != null -> Gate.LeaveToOwner
    looksLikeSecret(words) -> Gate.LeaveToOwner
    else -> Gate.SayFirst
}

/**
 * "Reply to Dad sounds good" could be split several ways. The first split whose name is someone with
 * a message in the pile wins; null when none is.
 */
fun splitReply(rest: String, items: List<BroughtItem>): Pair<String, String>? =
    messageSplits(rest).firstOrNull { (name, words) -> words.isNotBlank() && messagesFrom(items, name).isNotEmpty() }

// ---- Let me know when ----

/** Someone the owner asked to hear about. [always] false: once, then it's done. */
data class Watch(val who: String, val always: Boolean, val since: Long)

/** How long a one-time "let me know when" waits before it's let go. */
const val WATCH_ONCE_MILLIS = 7 * 24 * 3_600_000L
const val WATCHES_LIMIT = 30
const val WATCH_NAME_LIMIT = 60

/** The ones still waiting: every "always", and the one-time ones under a week old. */
fun liveWatches(watches: List<Watch>, now: Long): List<Watch> =
    watches.filter { it.always || now - it.since in 0 until WATCH_ONCE_MILLIS }

/** Adds one, or changes the one already there for the same person. */
fun addWatch(watches: List<Watch>, who: String, always: Boolean, now: Long): List<Watch> {
    val name = who.trim().take(WATCH_NAME_LIMIT)
    val others = watches.filter { normalizeName(it.who) != normalizeName(name) }
    return (others + Watch(name, always, now)).takeLast(WATCHES_LIMIT)
}

/** Takes away the ones for [who]. Also says whether there was one. */
fun removeWatch(watches: List<Watch>, who: String): Pair<List<Watch>, Boolean> {
    val kept = watches.filter { !namesPerson(who, it.who) && !namesPerson(it.who, who) }
    return kept to (kept.size != watches.size)
}

/** The watch [item] answers, if any. */
fun watchFor(watches: List<Watch>, item: BroughtItem, now: Long): Watch? {
    val sender = item.sender ?: return null
    return liveWatches(watches, now).firstOrNull { namesPerson(it.who, sender) || namesPerson(sender, it.who) }
}

/** What's left once [fired] has been answered: a one-time one is done. */
fun afterFiring(watches: List<Watch>, fired: Watch): List<Watch> = if (fired.always) watches else watches - fired

/** What it says when someone it was listening out for writes. While [locked] it names nobody. */
fun watchLine(item: BroughtItem, locked: Boolean, voice: Personality = Personality.Default): String {
    if (locked) return "The message you were waiting for just came."
    val who = item.sender ?: item.appLabel
    val wrote = wroteWords(item)
    return when (voice) {
        Personality.Calm -> "$who $wrote."
        Personality.Bouncy -> "$who $wrote!"
        Personality.Dry -> "$who $wrote. You asked."
    }
}

/** What it says when asked to listen out for someone. */
fun watchAck(who: String, always: Boolean): String =
    if (always) "Okay. I'll always tell you when $who writes, even in apps I hold back."
    else "Okay. I'll tell you when $who writes."

fun unwatchAck(who: String, had: Boolean): String =
    if (had) "Okay. I won't tell you about $who any more." else "I wasn't listening out for $who."

/** A line for Controls: "Dad · always" or "Mom · once, asked Dec 23". */
fun watchLineForControls(watch: Watch, day: (Long) -> String): String =
    if (watch.always) "${watch.who} · always" else "${watch.who} · once, asked ${day(watch.since)}"

/** The words a home-screen arrival says, for a message from a person. Null when it isn't one. */
fun personArrivalWords(item: BroughtItem, voice: Personality): String? {
    val who = item.sender ?: return null
    val wrote = wroteWords(item)
    return when {
        item.smell != null -> null // the warning wording wins
        item.level == NoticeLevel.Important -> when (voice) {
            Personality.Calm -> "$who $wrote."
            Personality.Bouncy -> "$who $wrote!"
            Personality.Dry -> "$who $wrote. One of your important ones."
        }
        else -> when (voice) {
            Personality.Calm -> "$who $wrote."
            Personality.Bouncy -> "Ooh, $who $wrote!"
            Personality.Dry -> "$who $wrote. It'll keep."
        }
    }
}
