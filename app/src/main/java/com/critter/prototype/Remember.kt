package com.critter.prototype

// "Remember that...": things the owner tells the critter on purpose, and asks back later.
// The first memory of the owner (decided Nov 11, 2026): only what they tell it, all of it visible in
// Controls → Memory, each one deletable, and all of it gone with Forget everything.
// Pure Kotlin, so the logic tests can check it. The facts are kept in the encrypted memory (Memory.kt).

/** One thing the owner asked it to remember, in their own words ("my locker is 112"). [id] is when. */
data class Fact(val id: Long, val said: String)

/** The most facts it keeps, and the longest one. */
const val FACTS_LIMIT = 200
const val FACT_LENGTH_LIMIT = 300

/** A request about its memory of the owner. */
sealed interface MemoryAsk {
    data class Remember(val said: String) : MemoryAsk
    data class Forget(val about: String) : MemoryAsk
    data object ForgetAll : MemoryAsk
    data object ListAll : MemoryAsk
    data class Question(val asked: String) : MemoryAsk
}

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private val rememberA = rx(
    """^(?:(?:can|could|would|will) you )?(?:please )?(?:remember|don'?t forget|do not forget|make a note|note down|note|keep in mind|memorize)""" +
        """(?: (?:this|that))?(?: for me)?(?: (?:this|that))?[:,]? (.+)$"""
)
private val rememberB = rx("""^(.+?)[,.;]? (?:please )?(?:remember|don'?t forget|keep in mind|note) (?:that|this|it)(?: for me)?$""")
private val forgetAllA = rx("""^(?:forget|erase|delete|wipe|clear) (?:everything|it all|all of it|all my memories|all your memories|everything (?:about me|i told you|you know))$""")
private val forgetA = rx(
    """^(?:please )?(?:forget|stop remembering|unremember|delete the (?:memory|note) (?:about|of)|remove the (?:memory|note) (?:about|of))""" +
        """(?: (?:that|about|what i (?:said|told you) about))? (.+)$"""
)
private val listA = rx(
    """^(?:what do you (?:remember|know)(?: about me)?|what (?:have|did) i (?:tell|told) you(?: to remember)?|what are you remembering""" +
        """|(?:list|show|show me) (?:my |your )?(?:memories|notes|what you remember)|what things do you remember)$"""
)
private val questionStart = rx(
    """^(?:what|what'?s|whats|when|when'?s|where|where'?s|who|who'?s|which|how|how'?s|do you know|did i|is my|are my|was my|tell me|remind me what|remind me when|remind me where)\b"""
)

/** Reads a request about its memory. Null when it's about something else. */
fun parseMemoryAsk(input: String): MemoryAsk? {
    val s = cleanRequest(input)
    if (s.isEmpty()) return null
    if (listA.matches(s)) return MemoryAsk.ListAll
    if (forgetAllA.matches(s)) return MemoryAsk.ForgetAll
    forgetA.find(s)?.let { m ->
        val about = m.groupValues[1].trim()
        if (about.isNotEmpty()) return MemoryAsk.Forget(about)
    }
    (rememberA.find(s) ?: rememberB.find(s))?.let { m ->
        val said = tidyFact(m.groupValues[1])
        if (said.length >= 3) return MemoryAsk.Remember(said)
    }
    if (questionStart.containsMatchIn(s) || input.trim().endsWith("?")) return MemoryAsk.Question(s)
    return null
}

private fun tidyFact(text: String): String =
    text.trim().replace(Regex("""^(?:that|this|:)\s+""", RegexOption.IGNORE_CASE), "").trim()
        .replace(Regex("""[.!]+$"""), "").trim()
        .take(FACT_LENGTH_LIMIT)

// ---- turning the owner's words into the critter's ----

private val swaps = listOf(
    "i'm" to "you're", "im" to "you're", "i am" to "you are", "i've" to "you've", "i'd" to "you'd", "i'll" to "you'll",
    "i was" to "you were", "my" to "your", "mine" to "yours", "myself" to "yourself", "me" to "you", "i" to "you",
)
private val swapPattern = Regex(
    """\b(""" + swaps.map { Regex.escape(it.first) }.sortedByDescending { it.length }.joinToString("|") + """)\b""",
    RegexOption.IGNORE_CASE,
)

/** "my locker is 112" → "your locker is 112": how the critter says it back. */
fun youForm(said: String): String = swapPattern.replace(said) { m ->
    val swap = swaps.first { it.first.equals(m.value, ignoreCase = true) }.second
    // "I" is always a capital, so only "My" or "Me" at the start of a sentence keeps one.
    val pronounI = m.value.lowercase().startsWith("i")
    if (m.value.first().isUpperCase() && !pronounI) swap.replaceFirstChar { it.uppercase() } else swap
}

/** How a fact shows in Controls → Memory: "Your locker is 112". */
fun factLine(fact: Fact): String = youForm(fact.said).replaceFirstChar { it.uppercase() }

// ---- finding the right memory for a question ----

private val unimportant = setOf(
    "a", "an", "the", "is", "are", "was", "were", "be", "my", "mine", "me", "i", "im", "i'm", "you", "your", "do", "does", "did",
    "what", "whats", "what's", "when", "whens", "when's", "where", "wheres", "where's", "who", "whos", "who's", "which", "how",
    "hows", "how's", "of", "to", "in", "on", "at", "for", "it", "its", "it's", "that", "this", "these", "those", "and", "or",
    "remember", "know", "tell", "remind", "again", "about", "please", "can", "could", "would", "will", "said", "say", "told",
    "put", "left", "keep", "kept", "there", "here", "with", "from", "by", "so", "just", "s", "thing", "things", "name",
    "get", "go", "going", "have", "has", "had", "need", "want", "make", "take", "set", "turn", "open", "up", "out", "now",
)

/** The words that carry the meaning, lightly trimmed so "parked" finds "park". */
fun keyWords(text: String): Set<String> =
    text.lowercase()
        .replace("'s", "")
        .split(Regex("""[^\p{L}\p{N}]+"""))
        .filter { it.isNotEmpty() && it !in unimportant }
        .map { stem(it) }
        .toSet()

private fun stem(word: String): String = when {
    word.length > 5 && word.endsWith("ing") -> word.dropLast(3)
    word.length > 4 && word.endsWith("ed") -> word.dropLast(2)
    word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
    else -> word
}

/** The memories that answer [question], best first. Empty when none fits well enough. */
fun recall(question: String, facts: List<Fact>): List<Fact> {
    val asked = keyWords(question)
    if (asked.isEmpty()) return emptyList()
    val scored = facts.map { fact ->
        val has = keyWords(fact.said)
        val hits = asked.count { it in has }
        fact to hits.toFloat() / asked.size
    }.filter { (_, score) -> score >= 0.5f }
    if (scored.isEmpty()) return emptyList()
    val best = scored.maxOf { it.second }
    return scored.filter { it.second == best }.sortedByDescending { it.first.id }.map { it.first }.take(3)
}

/** "what's my locker number", "where did I park": a question about the owner's own things, not "how do I...". */
fun looksPersonalQuestion(input: String): Boolean {
    val s = cleanRequest(input).lowercase()
    if (!questionStart.containsMatchIn(s) && !input.trim().endsWith("?")) return false
    val possessive = Regex("""\b(?!(?:what|who|where|when|how|it|that|there|here|he|she)'s\b)\w+'s\b""")
    val didI = Regex("""^(?:where|when|what|who|which|how|why)? ?(?:did|do|was|have|had) i\b""")
    val asksHow = Regex("""^how (?:do|can|should) i\b""")
    if (asksHow.containsMatchIn(s)) return false // "how do I get downtown" is a request, not a memory
    return Regex("""\b(?:my|mine)\b""").containsMatchIn(s) || possessive.containsMatchIn(s) || didI.containsMatchIn(s)
}

/** The part before "is"/"are": "my locker" in "my locker is 112". A newer fact about it replaces the older. */
fun factSubject(said: String): String? {
    val m = Regex("""^(.+?) (?:is|are|was|were)\b""", RegexOption.IGNORE_CASE).find(said.trim()) ?: return null
    val subject = m.groupValues[1].lowercase().trim()
    return subject.takeIf { keyWords(it).isNotEmpty() }
}

// ---- answering ----

/** What to say, and how the memory changes (applied on the main thread). */
class MemoryAnswer(val say: String, val change: ((List<Fact>) -> List<Fact>)? = null)

private fun joinSaid(facts: List<Fact>): String {
    val lines = facts.map { youForm(it.said) }
    return when (lines.size) {
        1 -> lines[0]
        2 -> "${lines[0]}, and ${lines[1]}"
        else -> lines.dropLast(1).joinToString(", ") + ", and " + lines.last()
    }
}

/**
 * Answers [ask] from [facts]. [privateNow]: in privacy mode it doesn't take in anything new, but
 * still answers from what it already knows. Null for a question none of its memories answers,
 * so the rest of the critter can have a go.
 */
fun answerMemory(
    ask: MemoryAsk,
    facts: List<Fact>,
    now: Long,
    privateNow: Boolean,
    critterName: String,
    voice: Personality = Personality.Default,
): MemoryAnswer? =
    when (ask) {
        is MemoryAsk.Remember -> {
            if (privateNow) {
                MemoryAnswer("I'm in privacy mode, so I'm not taking in anything new. Ask me again after.")
            } else {
                val said = ask.said
                val same = facts.firstOrNull { it.said.equals(said, ignoreCase = true) }
                val subject = factSubject(said)
                val older = subject?.let { s -> facts.filter { factSubject(it.said) == s && !it.said.equals(said, ignoreCase = true) } }.orEmpty()
                when {
                    same != null -> MemoryAnswer(alreadyRememberLine(voice, youForm(same.said)))
                    older.isNotEmpty() -> MemoryAnswer(replacedLine(voice, youForm(said))) { list -> (list.filterNot { f -> older.any { it.id == f.id } } + Fact(now, said)).takeLast(FACTS_LIMIT) }
                    facts.size >= FACTS_LIMIT -> MemoryAnswer(
                        "I'm holding $FACTS_LIMIT things already. Forget some in Controls → Memory, then tell me again.",
                    )
                    else -> MemoryAnswer(rememberedLine(voice, youForm(said))) { list -> (list + Fact(now, said)).takeLast(FACTS_LIMIT) }
                }
            }
        }
        is MemoryAsk.Forget -> {
            val found = recall(ask.about, facts)
            if (found.isEmpty()) {
                MemoryAnswer(nothingAboutLine(voice, youForm(ask.about)))
            } else {
                MemoryAnswer(forgotLine(voice, joinSaid(found))) { list -> list.filterNot { f -> found.any { it.id == f.id } } }
            }
        }
        MemoryAsk.ForgetAll -> MemoryAnswer(
            "To forget everything, go to Controls → Memory → Forget everything. I'd rather you didn't do that by accident.",
        )
        MemoryAsk.ListAll -> when (facts.size) {
            0 -> MemoryAnswer("You haven't told me anything to remember yet. Try \"remember my locker is 112\".")
            in 1..3 -> MemoryAnswer(toldLine(voice, joinSaid(facts.sortedBy { it.id })))
            else -> MemoryAnswer("You've told me ${facts.size} things. They're all in Controls → Memory, where you can forget any of them.")
        }
        is MemoryAsk.Question -> {
            val found = recall(ask.asked, facts)
            if (found.isEmpty()) null else MemoryAnswer(toldLine(voice, joinSaid(found)))
        }
    }

// For a personal question it has no memory for: dontRememberLine, in Personality.kt.
