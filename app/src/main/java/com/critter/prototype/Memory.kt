package com.critter.prototype

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// What the critter remembers about its owner, and how it's locked.
// No Android code in here, so it can be tested on any computer. MemoryVault.kt keeps the key in
// Android's key storage and the file on the phone.
//
// Rules from the concept doc and the visual direction:
// - It stays on the phone, encrypted, and out of cloud backups.
// - The owner can always see what it remembers, remove any of it, or forget everything.
// - Privacy mode means "don't remember this" as well as "don't look".
// - It's stored in a format the app owns, separate from the AI brain, so a new brain
//   can be swapped in without the critter forgetting anything.

/** The most held-back notifications it keeps. Past this, the oldest are let go. */
const val MEMORY_HELD_LIMIT = 200

/** Longest piece of text it keeps from one notification. */
private const val MEMORY_TEXT_LIMIT = 4000

/**
 * Everything the critter remembers: held-back notifications (from 0.9), the owner's routine
 * (from 0.10), what the owner told it to remember (from 0.18, Remember.kt), what it did for
 * its owner (from 0.21, Hands.kt), requests to suggest again (from 0.25, Suggest.kt), and people the
 * owner asked to hear about (from 0.28, Ears.kt), and what it was taught: shortcuts and names (from 0.30, Teach.kt).
 */
data class MemoryContents(
    val heldBack: List<BroughtItem> = emptyList(),
    val routine: RoutineMemory = RoutineMemory(),
    val facts: List<Fact> = emptyList(),
    val deeds: List<Deed> = emptyList(),
    val asked: List<PastAsk> = emptyList(),
    val watches: List<Watch> = emptyList(),
    val shortcuts: List<Shortcut> = emptyList(),
    val aliases: List<Alias> = emptyList(),
) {
    val isEmpty: Boolean get() = heldBack.isEmpty() && routine == RoutineMemory() && facts.isEmpty() && deeds.isEmpty() && asked.isEmpty() &&
        watches.isEmpty() && shortcuts.isEmpty() && aliases.isEmpty()
}

/** Thrown when memory can't be read: a damaged file, the wrong key, or a newer format. */
class MemoryUnreadable(reason: String) : Exception(reason)

/**
 * 1: held-back notifications (0.9). 2: adds the routine (0.10). 3: owed greetings (0.11). 4: what it was told to remember (0.18).
 * 5: what it did (0.21). 6: past requests, for suggestions (0.25). 7: who held-back messages are from, and people to listen out for (0.28).
 * 8: shortcuts and names it was taught (0.30). Older files are still read.
 */
private const val FORMAT_VERSION = 8

/** Turns the memory into bytes, in the app's own format. The newest held-back items are kept first. */
fun encodeMemory(memory: MemoryContents): ByteArray {
    val bytes = ByteArrayOutputStream()
    DataOutputStream(bytes).use { out ->
        out.writeInt(FORMAT_VERSION)
        val held = memory.heldBack.sortedByDescending { it.time }.take(MEMORY_HELD_LIMIT)
        out.writeInt(held.size)
        for (item in held) {
            out.writeUTF(item.key.take(MEMORY_TEXT_LIMIT))
            out.writeUTF(item.packageName.take(MEMORY_TEXT_LIMIT))
            out.writeUTF(item.appLabel.take(MEMORY_TEXT_LIMIT))
            out.writeUTF(item.title.take(MEMORY_TEXT_LIMIT))
            out.writeUTF(item.text.take(MEMORY_TEXT_LIMIT))
            out.writeLong(item.time)
            out.writeUTF(item.level.name)
            out.writeBoolean(item.smell != null)
            if (item.smell != null) out.writeUTF(item.smell.take(MEMORY_TEXT_LIMIT))
        }
        // From format 7, after all the held-back items: who each is from, and its last few messages.
        for (item in held) {
            out.writeUTF(item.sender.orEmpty().take(MEMORY_TEXT_LIMIT))
            out.writeUTF(item.chat.orEmpty().take(MEMORY_TEXT_LIMIT))
            val said = item.said.takeLast(SAID_LIMIT)
            out.writeInt(said.size)
            for (one in said) {
                out.writeUTF(one.who.take(MEMORY_TEXT_LIMIT))
                out.writeUTF(one.words.take(MEMORY_TEXT_LIMIT))
                out.writeLong(one.at)
            }
        }
        val routine = memory.routine
        out.writeInt(routine.nights.size)
        for (night in routine.nights) {
            out.writeInt(night.day)
            out.writeShort(night.bedMinute)
            out.writeShort(night.wakeMinute)
        }
        out.writeLong(routine.lastSeenAt)
        out.writeLong(routine.restStartAt)
        out.writeLong(routine.lastResumeAt)
        out.writeInt(routine.morningDay)
        out.writeInt(routine.bedtimeDay)
        out.writeInt(routine.greetDay)
        out.writeLong(routine.welcomeAt)
        val facts = memory.facts.takeLast(FACTS_LIMIT)
        out.writeInt(facts.size)
        for (fact in facts) {
            out.writeLong(fact.id)
            out.writeUTF(fact.said.take(FACT_LENGTH_LIMIT))
        }
        val deeds = memory.deeds.takeLast(DEEDS_LIMIT)
        out.writeInt(deeds.size)
        for (deed in deeds) {
            out.writeLong(deed.at)
            out.writeUTF(deed.what.take(DEED_LENGTH_LIMIT))
        }
        val asked = memory.asked.sortedBy { it.lastAt }.takeLast(PAST_ASKS_LIMIT)
        out.writeInt(asked.size)
        for (ask in asked) {
            out.writeUTF(ask.words.take(PAST_ASK_LENGTH_LIMIT))
            out.writeInt(ask.count)
            out.writeLong(ask.lastAt)
        }
        val watches = memory.watches.takeLast(WATCHES_LIMIT)
        out.writeInt(watches.size)
        for (watch in watches) {
            out.writeUTF(watch.who.take(WATCH_NAME_LIMIT))
            out.writeBoolean(watch.always)
            out.writeLong(watch.since)
        }
        val shortcuts = memory.shortcuts.takeLast(SHORTCUTS_LIMIT)
        out.writeInt(shortcuts.size)
        for (shortcut in shortcuts) {
            out.writeUTF(shortcut.trigger.take(TAUGHT_TEXT_LIMIT))
            val steps = shortcut.steps.take(SHORTCUT_STEPS_LIMIT)
            out.writeInt(steps.size)
            for (step in steps) out.writeUTF(step.take(TAUGHT_TEXT_LIMIT))
            out.writeLong(shortcut.since)
        }
        val aliases = memory.aliases.takeLast(ALIASES_LIMIT)
        out.writeInt(aliases.size)
        for (alias in aliases) {
            out.writeUTF(alias.name.take(TAUGHT_TEXT_LIMIT))
            out.writeUTF(alias.means.take(TAUGHT_TEXT_LIMIT))
            out.writeLong(alias.since)
        }
    }
    return bytes.toByteArray()
}

/** Reads bytes made by [encodeMemory]. Everything read back counts as held. */
fun decodeMemory(bytes: ByteArray): MemoryContents {
    try {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val version = input.readInt()
            if (version > FORMAT_VERSION) throw MemoryUnreadable("it was saved by a newer version of the critter")
            if (version < 1) throw MemoryUnreadable("it's damaged (version $version)")
            val count = input.readInt()
            if (count < 0 || count > MEMORY_HELD_LIMIT) throw MemoryUnreadable("it says it holds $count items")
            var held = ArrayList<BroughtItem>(count)
            repeat(count) {
                val key = input.readUTF()
                val packageName = input.readUTF()
                val appLabel = input.readUTF()
                val title = input.readUTF()
                val text = input.readUTF()
                val time = input.readLong()
                val levelName = input.readUTF()
                val smell = if (input.readBoolean()) input.readUTF() else null
                held += BroughtItem(
                    key = key,
                    packageName = packageName,
                    appLabel = appLabel,
                    title = title,
                    text = text,
                    time = time,
                    level = NoticeLevel.entries.firstOrNull { it.name == levelName } ?: NoticeLevel.HeldBack,
                    held = true,
                    smell = smell,
                )
            }
            if (version >= 7) {
                held = ArrayList(held.map { item ->
                    val sender = input.readUTF().ifEmpty { null }
                    val chat = input.readUTF().ifEmpty { null }
                    val saidCount = input.readInt()
                    if (saidCount < 0 || saidCount > SAID_LIMIT) throw MemoryUnreadable("it says a message holds $saidCount parts")
                    val said = List(saidCount) { Said(input.readUTF(), input.readUTF(), input.readLong()) }
                    // A reply box doesn't survive a restart, so canReply stays false.
                    item.copy(sender = sender, chat = chat, said = said)
                })
            }
            var routine = RoutineMemory()
            if (version >= 2) {
                val nightCount = input.readInt()
                if (nightCount < 0 || nightCount > NIGHTS_KEPT) throw MemoryUnreadable("it says it holds $nightCount nights")
                val nights = List(nightCount) {
                    Night(input.readInt(), input.readShort().toInt(), input.readShort().toInt())
                }
                routine = RoutineMemory(
                    nights = nights,
                    lastSeenAt = input.readLong(),
                    restStartAt = input.readLong(),
                    lastResumeAt = input.readLong(),
                    morningDay = input.readInt(),
                    bedtimeDay = input.readInt(),
                )
                if (version >= 3) routine = routine.copy(greetDay = input.readInt(), welcomeAt = input.readLong())
            }
            var facts = emptyList<Fact>()
            if (version >= 4) {
                val factCount = input.readInt()
                if (factCount < 0 || factCount > FACTS_LIMIT) throw MemoryUnreadable("it says it holds $factCount things you told it")
                facts = List(factCount) { Fact(input.readLong(), input.readUTF()) }
            }
            var deeds = emptyList<Deed>()
            if (version >= 5) {
                val deedCount = input.readInt()
                if (deedCount < 0 || deedCount > DEEDS_LIMIT) throw MemoryUnreadable("it says it did $deedCount things")
                deeds = List(deedCount) { Deed(input.readLong(), input.readUTF()) }
            }
            var asked = emptyList<PastAsk>()
            if (version >= 6) {
                val askedCount = input.readInt()
                if (askedCount < 0 || askedCount > PAST_ASKS_LIMIT) throw MemoryUnreadable("it says it holds $askedCount past requests")
                asked = List(askedCount) { PastAsk(input.readUTF(), input.readInt(), input.readLong()) }
            }
            var watches = emptyList<Watch>()
            if (version >= 7) {
                val watchCount = input.readInt()
                if (watchCount < 0 || watchCount > WATCHES_LIMIT) throw MemoryUnreadable("it says it listens out for $watchCount people")
                watches = List(watchCount) { Watch(input.readUTF(), input.readBoolean(), input.readLong()) }
            }
            var shortcuts = emptyList<Shortcut>()
            var aliases = emptyList<Alias>()
            if (version >= 8) {
                val shortcutCount = input.readInt()
                if (shortcutCount < 0 || shortcutCount > SHORTCUTS_LIMIT) throw MemoryUnreadable("it says it knows $shortcutCount shortcuts")
                shortcuts = List(shortcutCount) {
                    val trigger = input.readUTF()
                    val stepCount = input.readInt()
                    if (stepCount < 0 || stepCount > SHORTCUT_STEPS_LIMIT) throw MemoryUnreadable("it says a shortcut has $stepCount steps")
                    Shortcut(trigger, List(stepCount) { input.readUTF() }, input.readLong())
                }
                val aliasCount = input.readInt()
                if (aliasCount < 0 || aliasCount > ALIASES_LIMIT) throw MemoryUnreadable("it says it knows $aliasCount names")
                aliases = List(aliasCount) { Alias(input.readUTF(), input.readUTF(), input.readLong()) }
            }
            if (input.read() != -1) throw MemoryUnreadable("it has extra bytes at the end")
            return MemoryContents(held, routine, facts, deeds, asked, watches, shortcuts, aliases)
        }
    } catch (e: MemoryUnreadable) {
        throw e
    } catch (e: Exception) {
        throw MemoryUnreadable("it's damaged (${e.javaClass.simpleName})")
    }
}

/** The first bytes of every memory file. Also checked by the encryption, so it can't be swapped. */
private val SEAL_MARK = "CRITMEM1".toByteArray(Charsets.US_ASCII)

/**
 * Locks [plain] with [key] using AES-GCM, which also detects any change to the locked bytes.
 * The file is: the mark, the length of the random starting value (IV), the IV, then the locked bytes.
 */
fun sealMemory(key: SecretKey, plain: ByteArray): ByteArray {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key) // the key store picks a fresh random IV every time
    cipher.updateAAD(SEAL_MARK)
    val locked = cipher.doFinal(plain)
    val iv = cipher.iv
    val out = ByteArrayOutputStream()
    out.write(SEAL_MARK)
    out.write(iv.size)
    out.write(iv)
    out.write(locked)
    return out.toByteArray()
}

/** Unlocks bytes made by [sealMemory]. Throws [MemoryUnreadable] if anything doesn't match. */
fun openMemory(key: SecretKey, sealed: ByteArray): ByteArray {
    val mark = SEAL_MARK.size
    if (sealed.size < mark + 1 || !sealed.copyOfRange(0, mark).contentEquals(SEAL_MARK)) {
        throw MemoryUnreadable("it isn't a critter memory file")
    }
    val ivLength = sealed[mark].toInt() and 0xFF
    if (ivLength < 12 || sealed.size < mark + 1 + ivLength + 16) throw MemoryUnreadable("it's cut short")
    val iv = sealed.copyOfRange(mark + 1, mark + 1 + ivLength)
    return try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(SEAL_MARK)
        cipher.doFinal(sealed, mark + 1 + ivLength, sealed.size - mark - 1 - ivLength)
    } catch (e: Exception) {
        throw MemoryUnreadable("its lock doesn't match (${e.javaClass.simpleName})")
    }
}

/** Names in a short, readable list: "Gmail", "Gmail and Temu", "Gmail, Temu and 2 more". */
private fun shortList(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    2 -> "${names[0]} and ${names[1]}"
    3 -> "${names[0]}, ${names[1]} and ${names[2]}"
    else -> "${names[0]}, ${names[1]} and ${names.size - 2} more"
}

/** What the critter remembers, as plain lines for the Memory section. */
fun describeMemory(memory: MemoryContents, critterName: String): String {
    if (memory.isEmpty) return "$critterName remembers nothing about you right now."
    val lines = ArrayList<String>()
    val held = memory.heldBack
    if (held.isEmpty()) {
        lines += "$critterName isn't holding back any notifications."
    } else {
        val apps = held.sortedByDescending { it.time }.map { it.appLabel }.distinct()
        val things = if (held.size == 1) "1 held-back notification" else "${held.size} held-back notifications"
        lines += "$critterName remembers $things, from ${shortList(apps)}. You can open or clear them in its pile."
    }
    if (memory.facts.isNotEmpty()) {
        val things = if (memory.facts.size == 1) "1 thing you told it" else "${memory.facts.size} things you told it"
        lines += "$critterName remembers $things to remember, listed below."
    }
    if (memory.deeds.isNotEmpty()) {
        val things = if (memory.deeds.size == 1) "the last thing" else "the last ${memory.deeds.size} things"
        lines += "$critterName keeps a list of $things it did for you, below."
    }
    if (memory.asked.isNotEmpty()) {
        val things = if (memory.asked.size == 1) "1 request" else "${memory.asked.size} requests"
        lines += "$critterName keeps $things you've made, to suggest as you type, below."
    }
    if (memory.shortcuts.isNotEmpty() || memory.aliases.isNotEmpty()) {
        val n = memory.shortcuts.size + memory.aliases.size
        lines += "$critterName knows ${if (n == 1) "1 thing" else "$n things"} you taught it: shortcuts and names. They're listed below, each with Forget."
    }
    if (memory.watches.isNotEmpty()) {
        val names = memory.watches.map { it.who }
        lines += "$critterName is listening out for messages from ${shortList(names)}, as you asked. They're listed in Controls, under Notifications."
    }
    if (memory.routine != RoutineMemory()) {
        lines += describeRoutine(memory.routine)
        lines += "It also notes when you last left its screen, so it can tell when you've been away or asleep."
    }
    return lines.joinToString("\n")
}
