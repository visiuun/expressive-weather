package dev.vis.weather.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class BackupEvery { OFF, DAILY, WEEKLY, CHANGE }

/**
 * Saves a [Backup] by itself to a folder the user picked, and keeps the newest few. Android only gives the app that
 * one folder. These choices belong to this phone, so they aren't part of a backup themselves.
 */
object AutoBackup {
    data class State(
        val every: BackupEvery = BackupEvery.OFF,
        /** The picked folder, "" without one. */
        val folder: String = "",
        val keep: Int = 5,
        /** When the folder last had everything in it (milliseconds), 0 when it never did. */
        val lastOk: Long = 0L,
        /** The last try failed, for example because the folder is gone. */
        val failed: Boolean = false,
    )

    val KEEP = listOf(3, 5, 10)
    private const val WORK = "auto-backup"
    private const val PREFIX = "expressive-weather-auto-"
    private val NAME = Regex(Regex.escape(PREFIX) + "\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.json")

    private val lock = Mutex()
    private var flow: MutableStateFlow<State>? = null

    private fun sp(context: Context) = context.getSharedPreferences("auto_backup", Context.MODE_PRIVATE)

    private fun mutable(context: Context): MutableStateFlow<State> = synchronized(this) {
        flow ?: MutableStateFlow(
            sp(context).let { s ->
                val d = State()
                State(
                    every = BackupEvery.entries.firstOrNull { it.name == s.getString("every", null) } ?: d.every,
                    folder = s.getString("folder", null).orEmpty(),
                    keep = s.getInt("keep", d.keep),
                    lastOk = s.getLong("last_ok", 0L),
                    failed = s.getBoolean("failed", false),
                )
            },
        ).also { flow = it }
    }

    fun state(context: Context): StateFlow<State> = mutable(context).asStateFlow()

    private fun save(context: Context, change: (State) -> State) {
        val m = mutable(context)
        synchronized(this) {
            val s = change(m.value)
            m.value = s
            sp(context).edit {
                putString("every", s.every.name)
                putString("folder", s.folder)
                putInt("keep", s.keep)
                putLong("last_ok", s.lastOk)
                putBoolean("failed", s.failed)
            }
        }
    }

    /** The folder's name as the user knows it. */
    fun folderName(s: State): String = runCatching {
        DocumentsContract.getTreeDocumentId(Uri.parse(s.folder)).substringAfter(':').trimEnd('/').substringAfterLast('/')
    }.getOrDefault("").ifEmpty { "/" }

    fun setFolder(context: Context, uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val kept = runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }.isSuccess
        val old = mutable(context).value.folder
        if (old.isNotEmpty() && old != uri.toString()) {
            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(old), flags) }
        }
        sp(context).edit { remove("hash") }
        save(context) { it.copy(folder = uri.toString(), lastOk = 0L, failed = !kept, every = if (it.every == BackupEvery.OFF) BackupEvery.DAILY else it.every) }
        schedule(context)
    }

    fun setEvery(context: Context, every: BackupEvery) {
        save(context) { it.copy(every = every) }
        schedule(context)
    }

    fun setKeep(context: Context, keep: Int) = save(context) { it.copy(keep = keep) }

    private fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        val s = mutable(context).value
        val days = when (s.every) {
            BackupEvery.DAILY -> 1L
            BackupEvery.WEEKLY -> 7L
            else -> 0L
        }
        if (s.folder.isEmpty() || days == 0L) wm.cancelUniqueWork(WORK)
        else wm.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, PeriodicWorkRequestBuilder<AutoBackupWorker>(days, TimeUnit.DAYS).build(),
        )
        if (s.folder.isNotEmpty() && s.every == BackupEvery.CHANGE) soon(context)
    }

    private fun soon(context: Context) {
        WorkManager.getInstance(context)
            .enqueueUniqueWork("$WORK-now", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<AutoBackupWorker>().build())
    }

    /** The user left the app: with [BackupEvery.CHANGE], this is when changes are saved. */
    fun onLeave(context: Context) {
        val s = mutable(context).value
        if (s.every == BackupEvery.CHANGE && s.folder.isNotEmpty()) soon(context)
    }

    /** Saves now. When nothing changed since the newest file, that one still counts and no copy is added. */
    suspend fun run(context: Context): Boolean = withContext(Dispatchers.IO) {
        lock.withLock {
            val s = mutable(context).value
            if (s.folder.isEmpty()) return@withLock false
            val ok = runCatching { write(context, s) }.isSuccess
            save(context) { if (ok) it.copy(lastOk = System.currentTimeMillis(), failed = false) else it.copy(failed = true) }
            ok
        }
    }

    private fun write(context: Context, s: State) {
        val resolver = context.contentResolver
        val tree = Uri.parse(s.folder)
        val text = Backup.create(context, Prefs(context))
        val hash = hash(text)
        val before = list(context, tree)
        val unchanged = hash == sp(context).getString("hash", null) &&
            before.any { it.first == sp(context).getString("file", null) }
        if (!unchanged) {
            val name = PREFIX + DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss", Locale.US).format(LocalDateTime.now()) + ".json"
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val doc = DocumentsContract.createDocument(resolver, parent, Backup.MIME, name) ?: throw IOException("Can't create the file")
            try {
                (resolver.openOutputStream(doc, "wt") ?: throw IOException("Can't open the file")).use { it.write(text.toByteArray()) }
            } catch (e: Throwable) {
                // Half a file must not push out a good one.
                runCatching { DocumentsContract.deleteDocument(resolver, doc) }
                throw e
            }
            sp(context).edit { putString("hash", hash); putString("file", name) }
        }
        surplus(list(context, tree).map { it.first }, s.keep).forEach { old ->
            val id = before.firstOrNull { it.first == old }?.second ?: return@forEach
            runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }
        }
    }

    /** The files to delete: only ones this made, oldest first, so everything else in the folder is left alone. */
    fun surplus(names: List<String>, keep: Int): List<String> = names.filter { NAME.matches(it) }.sorted().dropLast(keep)

    /** What a backup holds, without the moment it was made. */
    fun hash(backup: String): String {
        val content = JSONObject(backup).apply { remove("created"); remove("version") }.toString()
        return MessageDigest.getInstance("SHA-256").digest(content.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    /** Name and document id of everything in the folder. Fails when the folder can't be reached. */
    private fun list(context: Context, tree: Uri): List<Pair<String, String>> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val cursor = context.contentResolver.query(children, columns, null, null, null) ?: throw IOException("Can't read the folder")
        return cursor.use { c -> buildList { while (c.moveToNext()) add(c.getString(0).orEmpty() to c.getString(1)) } }
    }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        AutoBackup.run(applicationContext)
        // A folder that can't be reached is shown in Settings; the next turn tries again.
        return Result.success()
    }
}
