package com.aria.music.db.entities

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** A user-created folder that groups library playlists. */
@Immutable
@Entity(tableName = "playlist_folder")
data class PlaylistFolderEntity(
  @PrimaryKey val id: String = "PF" + UUID.randomUUID().toString().replace("-", "").take(10),
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Which folder a playlist lives in. Kept in its own table (instead of a column on `playlist`) so
 * playlist sync/updates elsewhere in the app can never wipe folder assignments.
 */
@Immutable
@Entity(tableName = "playlist_folder_map", indices = [Index(value = ["folderId"])])
data class PlaylistFolderMap(
  @PrimaryKey val playlistId: String,
  val folderId: String,
)
