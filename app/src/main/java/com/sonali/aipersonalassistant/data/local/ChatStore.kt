package com.sonali.aipersonalassistant.data.local

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import com.google.gson.Gson
import com.sonali.aipersonalassistant.data.model.ChatMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class SavedChat(
    val sessionId: String,
    val messages: List<ChatMessage>
)

// Keeps each conversation as one file in the app's private storage.
@Singleton
class ChatStore @Inject constructor(@ApplicationContext context: Context) {

    private val filesDir = context.filesDir
    private val chatsDir = File(filesDir, "chats")
    private val gson = Gson()
    private val lock = Mutex()

    // Every saved chat, most recently updated first.
    suspend fun loadAll(): List<SavedChat> = withContext(Dispatchers.IO) {
        lock.withLock { chatFiles().mapNotNull(::read) }
    }

    // NonCancellable so that leaving the screen cannot interrupt a save.
    suspend fun save(chat: SavedChat) = withContext(NonCancellable + Dispatchers.IO) {
        lock.withLock {
            try {
                write(chat)
            } catch (e: IOException) {
                Log.e("ChatStore", "Could not save the chat", e)
            }
        }
    }

    suspend fun delete(chatId: String) = withContext(NonCancellable + Dispatchers.IO) {
        lock.withLock { AtomicFile(fileFor(chatId)).delete() }
    }

    private fun chatFiles(): List<File> {
        moveOldChat()
        return chatsDir.listFiles { file -> file.extension == "json" }
            .orEmpty()
            .map { it to it.lastModified() }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    // Earlier versions kept a single conversation in chat.json.
    private fun moveOldChat() {
        val oldFile = File(filesDir, "chat.json")
        if (!oldFile.exists()) return

        chatsDir.mkdirs()
        if (!oldFile.renameTo(fileFor("first-chat"))) {
            Log.e("ChatStore", "Could not move the old chat")
        }
    }

    private fun fileFor(name: String) = File(chatsDir, "$name.json")

    private fun read(file: File): SavedChat? =
        try {
            val json = AtomicFile(file).readFully().toString(Charsets.UTF_8)
            gson.fromJson(json, SavedChat::class.java)?.also { chat ->
                // Saves use the session ID as the file name, so the moved chat must match it.
                if (file.nameWithoutExtension != chat.sessionId) {
                    file.renameTo(fileFor(chat.sessionId))
                }
            }
        } catch (e: Exception) {
            Log.e("ChatStore", "Could not read a saved chat", e)
            null
        }

    private fun write(chat: SavedChat) {
        chatsDir.mkdirs()
        val file = AtomicFile(fileFor(chat.sessionId))
        val stream = file.startWrite()
        try {
            stream.write(gson.toJson(chat).toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (e: IOException) {
            file.failWrite(stream)
            throw e
        }
    }
}
