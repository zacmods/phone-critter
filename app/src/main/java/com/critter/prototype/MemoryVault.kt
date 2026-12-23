package com.critter.prototype

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.security.KeyStore
import java.util.concurrent.Executors
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

// Where the critter's memory lives on the phone.
//
// The file sits in the app's no-backup folder, so it never goes to the cloud. It's locked with an
// AES key made inside Android's key storage, which does the locking and unlocking itself: the key
// can't be read out, so a copy of the file is useless anywhere else. "Forget everything" deletes the
// file and the key, so even a leftover copy of the file could never be opened again.
//
// On top of that, Android encrypts the whole folder until the phone is first unlocked after a restart.

object MemoryVault {
    private const val KEY_NAME = "critter_memory_key"
    private const val FILE_NAME = "critter.mem"

    /** The file being written. Deliberately unlike the real file's name, so cleaning up one can't touch the other. */
    private const val SAVING_NAME = "saving.part"

    /** Something the owner should know, like memory that couldn't be opened. Null when all is well. */
    var note by mutableStateOf<String?>(null)
        private set

    /** What it remembers now. The one copy everything reads and changes, through [update]. */
    var contents by mutableStateOf(MemoryContents())
        private set

    @Volatile private var loaded = false

    /**
     * True when the memory file is there but the key storage couldn't be reached to open it.
     * Until it opens, the critter doesn't save over it, so nothing is lost to a passing hiccup.
     */
    @Volatile private var couldNotOpen = false

    // Saving happens on its own background thread, one save at a time, in order.
    private val saver = Executors.newSingleThreadExecutor { job ->
        Thread(job, "critter-memory").apply { isDaemon = true }
    }

    private fun folder(context: Context): File = File(context.applicationContext.noBackupFilesDir, "memory")

    private fun memoryFile(context: Context): File = File(folder(context), FILE_NAME)

    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    /** The memory key, made the first time it's needed. */
    private fun key(): SecretKey {
        val store = keyStore()
        (store.getKey(KEY_NAME, null) as? SecretKey)?.let { return it }
        val maker = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        maker.init(
            KeyGenParameterSpec.Builder(KEY_NAME, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return maker.generateKey()
    }

    /**
     * Reads what the critter remembers, the first time it's needed; after that, returns what's
     * already open. If it can't be opened (damaged, or the key is gone), it starts fresh and says so.
     */
    @Synchronized
    fun load(context: Context): MemoryContents {
        if (loaded) return contents
        loaded = true
        val file = memoryFile(context)
        File(folder(context), SAVING_NAME).delete() // a save cut off by a restart
        if (!file.exists()) {
            contents = MemoryContents()
            return contents
        }
        return try {
            val opened = decodeMemory(openMemory(key(), file.readBytes()))
            couldNotOpen = false
            contents = opened
            opened
        } catch (e: MemoryUnreadable) {
            // Damaged, or locked with a key that's gone: it can never be opened, so let it go.
            file.delete()
            couldNotOpen = false
            note = "The critter's memory couldn't be opened, so it started fresh. Reason: ${e.message}"
            contents = MemoryContents()
            contents
        } catch (e: Exception) {
            // The phone's key storage didn't answer. Keep the file and try again next start.
            couldNotOpen = true
            note = "The critter couldn't open its memory just now, so it won't save anything new until it can. " +
                "Restarting the phone usually fixes this. Reason: ${e.message ?: e.javaClass.simpleName}"
            contents = MemoryContents()
            contents
        }
    }

    /**
     * Changes what the critter remembers and saves it in the background. Each part of the critter
     * changes only its own part ([change] gets the current memory), so none overwrites another.
     * Call it from the main thread. Remembering nothing deletes the file.
     */
    fun update(context: Context, change: (MemoryContents) -> MemoryContents) {
        val app = context.applicationContext
        load(app)
        val updated = change(contents)
        if (updated == contents) return
        contents = updated
        saver.execute { write(app, updated) }
    }

    @Synchronized
    private fun write(context: Context, memory: MemoryContents) {
        if (couldNotOpen) return
        val dir = folder(context)
        val file = memoryFile(context)
        if (memory.isEmpty) {
            file.delete()
            return
        }
        val temp = File(dir, SAVING_NAME)
        try {
            dir.mkdirs()
            temp.writeBytes(sealMemory(key(), encodeMemory(memory)))
            if (!temp.renameTo(file)) {
                file.delete()
                if (!temp.renameTo(file)) throw IllegalStateException("couldn't rename the saved file")
            }
        } catch (e: Exception) {
            note = "The critter couldn't save its memory: ${e.message ?: e.javaClass.simpleName}"
        } finally {
            temp.delete()
        }
    }

    /**
     * Deletes everything the critter remembers: the file and the key that locks it.
     * Waits until it's done, so call it off the main thread.
     */
    fun forgetEverything(context: Context) {
        val app = context.applicationContext
        contents = MemoryContents()
        saver.submit {
            synchronized(this) {
                folder(app).listFiles()?.forEach { it.delete() }
                try {
                    keyStore().deleteEntry(KEY_NAME)
                } catch (e: Exception) {
                    // No key yet. Nothing to delete.
                }
                couldNotOpen = false
            }
        }.get()
        note = null
    }
}
