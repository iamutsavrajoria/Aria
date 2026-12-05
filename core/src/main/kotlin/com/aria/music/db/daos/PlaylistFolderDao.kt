package com.aria.music.db.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aria.music.db.entities.PlaylistFolderEntity
import com.aria.music.db.entities.PlaylistFolderMap
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistFolderDao {
  @Query("SELECT * FROM playlist_folder ORDER BY name COLLATE NOCASE ASC")
  fun folders(): Flow<List<PlaylistFolderEntity>>

  @Query("SELECT * FROM playlist_folder WHERE id = :id")
  fun folder(id: String): Flow<PlaylistFolderEntity?>

  @Query("SELECT * FROM playlist_folder_map") fun folderMaps(): Flow<List<PlaylistFolderMap>>

  @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(folder: PlaylistFolderEntity)

  @Query("UPDATE playlist_folder SET name = :name WHERE id = :id")
  suspend fun rename(id: String, name: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMaps(maps: List<PlaylistFolderMap>)

  @Query("DELETE FROM playlist_folder_map WHERE playlistId IN (:playlistIds)")
  suspend fun removeFromFolders(playlistIds: List<String>)

  @Query("DELETE FROM playlist_folder_map WHERE folderId = :folderId")
  suspend fun clearFolder(folderId: String)

  @Query("DELETE FROM playlist_folder WHERE id = :folderId")
  suspend fun deleteFolderRow(folderId: String)

  /** Deletes the folder only; its playlists move back to the top level. */
  @Transaction
  suspend fun deleteFolder(folderId: String) {
    clearFolder(folderId)
    deleteFolderRow(folderId)
  }

  @Transaction
  suspend fun moveToFolder(playlistIds: List<String>, folderId: String) {
    insertMaps(playlistIds.map { PlaylistFolderMap(playlistId = it, folderId = folderId) })
  }
}
