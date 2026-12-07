package com.aria.music.utils

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.datastore.preferences.core.edit
import com.aria.music.constants.AutoBackupFolderKey
import com.aria.music.constants.LastBackupKey
import com.aria.music.db.InternalDatabase
import com.aria.music.db.MusicDatabase
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes a library-only backup (playlists, likes, history, stats) into the folder the user picked.
 * Logins and settings are deliberately not included.
 */
object AutoBackup {
  private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

  suspend fun runIfDue(context: Context, database: MusicDatabase) {
    val folder = context.dataStore[AutoBackupFolderKey].orEmpty()
    if (folder.isBlank()) return
    val last = context.dataStore[LastBackupKey] ?: 0L
    if (System.currentTimeMillis() - last < WEEK_MS) return
    runNow(context, database)
  }

  suspend fun runNow(context: Context, database: MusicDatabase): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
        val folder = Uri.parse(context.dataStore[AutoBackupFolderKey].orEmpty())
        val treeDoc =
          DocumentsContract.buildDocumentUriUsingTree(
            folder,
            DocumentsContract.getTreeDocumentId(folder),
          )
        val name =
          "Aria_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".backup"
        val target =
          DocumentsContract.createDocument(
            context.contentResolver,
            treeDoc,
            "application/octet-stream",
            name,
          ) ?: error("could not create backup file")
        database.checkpoint()
        context.contentResolver.openOutputStream(target)!!.use { out ->
          ZipOutputStream(out.buffered()).use { zip ->
            FileInputStream(database.openHelper.writableDatabase.path).use { input ->
              zip.putNextEntry(ZipEntry(InternalDatabase.DB_NAME))
              input.copyTo(zip)
            }
          }
        }
        context.dataStore.edit { it[LastBackupKey] = System.currentTimeMillis() }
        true
      }.getOrDefault(false)
    }
}
