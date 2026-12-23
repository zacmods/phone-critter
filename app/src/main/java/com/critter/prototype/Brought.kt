package com.critter.prototype

// The things the critter brings you: notifications, sorted and sniffed.
// No Android code in here, so it can be tested on any computer.

/** How the user wants one app's notifications treated. */
enum class NoticeLevel(val label: String) {
    Important("Important"),
    Normal("Normal"),
    HeldBack("Hold back"),
}

/**
 * One notification in the critter's pile.
 * [held] means the critter took it off the status bar and is keeping it quietly.
 * [smell] is why it looks like a scam, or null when nothing stood out.
 */
data class BroughtItem(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val time: Long,
    val level: NoticeLevel,
    val held: Boolean,
    val smell: String?,
    /** Who it's from, when it's a message from a person (from 0.28, Ears.kt). */
    val sender: String? = null,
    /** The last few messages in it, when its app lists them (from 0.28). */
    val said: List<Said> = emptyList(),
    /** Its app offers a reply box on the notification, so the critter can answer it (from 0.28). */
    val canReply: Boolean = false,
    /** The group chat it's in, if any (from 0.28). */
    val chat: String? = null,
)

/** Important first, held-back last, newest first within each. */
fun sortBrought(items: List<BroughtItem>): List<BroughtItem> =
    items.sortedWith(compareBy<BroughtItem> { it.level.ordinal }.thenByDescending { it.time })

/** The line on the home screen, or null when the pile is empty. */
fun pileSummary(items: List<BroughtItem>): String? {
    val held = items.count { it.held }
    val shown = items.size - held
    fun things(n: Int) = if (n == 1) "1 thing" else "$n things"
    return when {
        items.isEmpty() -> null
        shown == 0 -> "Holding ${things(held)} quietly"
        held == 0 -> "Brought you ${things(shown)}"
        else -> "Brought you ${things(shown)} · $held held back"
    }
}

/** What the critter says when something new arrives. */
fun arrivalLine(item: BroughtItem, voice: Personality = Personality.Default): String =
    personArrivalWords(item, voice)
        ?: arrivalWords(voice, item.appLabel, smellsOff = item.smell != null, important = item.level == NoticeLevel.Important)

private val linkPattern = Regex(
    """(?i)\b(?:https?://|www\.)[^\s<>"']+""" + // starts with http or www
        """|\b[a-z0-9][a-z0-9-]*(?:\.[a-z0-9-]+)*\.[a-z]{2,}/[^\s<>"']*""" + // name.something/...
        """|\b\d{1,3}(?:\.\d{1,3}){3}(?::\d+)?/[^\s<>"']*""" // 12.34.56.78/...
)
private val numberAddress = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")

/** Wording scammers lean on. Only counts when the message also has a link. */
private val pushyPhrases = listOf(
    """verify your (?:account|identity|information|details)""",
    """confirm your (?:account|identity|payment|details|information)""",
    """account (?:has been|is|was|will be) (?:suspended|locked|limited|disabled|closed|restricted)""",
    """(?:unusual|suspicious) (?:activity|sign-?in|log-?in)""",
    """you(?:'ve| have)? won""",
    """claim (?:your|ur) (?:prize|reward|gift|refund|package)""",
    """(?:delivery|package|parcel|shipment).{0,40}(?:failed|held|on hold|pending|could not|couldn't|unable|reschedule|fee)""",
    """unpaid (?:toll|balance|invoice|fee)""",
    """final notice""",
    """act now""",
    """urgent""",
    """(?:tax|irs) refund""",
    """password (?:has )?expired""",
    """click (?:here|the link|below)""",
    """update your (?:payment|billing|card)""",
    """your (?:card|payment) (?:was|has been) declined""",
).map { Regex(it, RegexOption.IGNORE_CASE) }

private val giftCardCodes = Regex("""gift ?cards?.{0,60}\b(?:codes?|numbers?|pins?)\b""", RegexOption.IGNORE_CASE)

/** The website name inside a link: "https://Example.com:80/a?b" gives "example.com". */
fun linkHost(link: String): String =
    link.lowercase()
        .replace(Regex("""^[a-z]+://"""), "")
        .substringBefore('/').substringBefore('?').substringBefore('#')
        .substringAfterLast('@')
        .substringBefore(':')
        .removePrefix("www.")
        .trimEnd('.', ',', ')', '!')

private fun hasHiddenDestination(link: String): Boolean {
    val address = link.replace(Regex("""(?i)^[a-z]+://"""), "").substringBefore('/')
    val host = linkHost(link)
    return numberAddress.matches(host) || // a bare number instead of a name
        address.contains('@') || // "bank.com@evil.example" really goes to evil.example
        host.split('.').any { it.startsWith("xn--") } // look-alike letters
}

/**
 * Simple scam rules. Returns why a message smells off, or null.
 * Null does NOT mean a message is safe: these rules only catch a few common tricks.
 */
fun smellTest(title: String, text: String): String? {
    val whole = "$title\n$text"
    val links = linkPattern.findAll(whole).map { it.value }.toList()

    if (links.any { hasHiddenDestination(it) }) return "its link hides where it really goes"
    if (links.isNotEmpty()) {
        val pushy = pushyPhrases.firstNotNullOfOrNull { it.find(whole)?.value }
        if (pushy != null) return "it has a link and pushy wording (\"${pushy.lowercase()}\")"
    }
    if (giftCardCodes.containsMatchIn(whole)) return "it asks for gift card codes"
    return null
}
