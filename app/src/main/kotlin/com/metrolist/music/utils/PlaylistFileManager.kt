/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import android.content.Context
import android.net.Uri
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.db.DatabaseDao
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSong
import com.metrolist.music.db.entities.SongArtistMap
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.models.toMediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber

object PlaylistFileManager {

    private fun playlistToJson(playlist: Playlist, songs: List<PlaylistSong>): JSONObject {
        val obj = JSONObject()
        obj.put("name", playlist.playlist.name)
        val songsArray = JSONArray()
        songs.forEach { s ->
            val songObj = JSONObject()
            songObj.put("id", s.song.song.id)
            songObj.put("title", s.song.song.title)
            songObj.put("duration", s.song.song.duration)
            val artistsArray = JSONArray()
            s.song.artists.forEach { a ->
                artistsArray.put(JSONObject().put("id", a.id).put("name", a.name))
            }
            songObj.put("artists", artistsArray)
            songsArray.put(songObj)
        }
        obj.put("songs", songsArray)
        return obj
    }

    suspend fun exportPlaylistsToJson(
        context: Context,
        playlists: List<Pair<Playlist, List<PlaylistSong>>>,
        uri: Uri,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject()
            root.put("app", "QuintaLyst")
            root.put("version", 2)
            val array = JSONArray()
            playlists.forEach { (playlist, songs) -> array.put(playlistToJson(playlist, songs)) }
            root.put("playlists", array)

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return@withContext Result.failure(Exception("Failed to open output stream for export"))

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Error exporting playlists to JSON")
            Result.failure(e)
        }
    }

    suspend fun exportPlaylistToJson(
        context: Context,
        playlist: Playlist,
        songs: List<PlaylistSong>,
        uri: Uri,
    ): Result<Unit> = exportPlaylistsToJson(context, listOf(playlist to songs), uri)

    suspend fun importPlaylistFromFile(
        context: Context,
        uri: Uri,
        database: DatabaseDao,
    ): Result<Triple<PlaylistEntity, Int, Int>> = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader().readText()
            } ?: return@withContext Result.failure(Exception("Could not read file"))

            val trimmed = content.trim()
            if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                val objects = root.optJSONArray("playlists")?.let { arr ->
                    (0 until arr.length()).map { arr.getJSONObject(it) }
                } ?: listOf(root)

                var firstEntity: PlaylistEntity? = null
                var totalSongs = 0
                objects.forEach { obj ->
                    val playlistEntity = PlaylistEntity(name = obj.optString("name", "Imported Playlist"))
                    database.insert(playlistEntity)
                    if (firstEntity == null) firstEntity = playlistEntity
                    val songsArray = obj.optJSONArray("songs") ?: JSONArray()

                    val songPairs = mutableListOf<Pair<String, String?>>()
                    for (i in 0 until songsArray.length()) {
                        val sObj = songsArray.getJSONObject(i)
                        val id = sObj.optString("id")
                        val title = sObj.optString("title")
                        val duration = sObj.optInt("duration", 0)

                        if (id.isNotBlank()) {
                            val existing = database.getSongByIdBlocking(id)
                            if (existing == null && title.isNotBlank()) {
                                database.insert(SongEntity(id = id, title = title, duration = duration))
                                val artArray = sObj.optJSONArray("artists")
                                if (artArray != null) {
                                    for (j in 0 until artArray.length()) {
                                        val aObj = artArray.getJSONObject(j)
                                        val aId = aObj.optString("id", "")
                                        val aName = aObj.optString("name", "")
                                        if (aName.isNotBlank()) {
                                            val artistEntity = ArtistEntity(
                                                id = aId.ifBlank { ArtistEntity.generateArtistId() },
                                                name = aName,
                                            )
                                            database.insert(artistEntity)
                                            database.insert(SongArtistMap(songId = id, artistId = artistEntity.id, position = j))
                                        }
                                    }
                                }
                            }
                            songPairs.add(id to null)
                        }
                    }

                    if (songPairs.isNotEmpty()) {
                        database.addSongsToPlaylist(Playlist(playlist = playlistEntity, songCount = 0, songThumbnails = emptyList()), songPairs, prepend = false)
                    }
                    totalSongs += songPairs.size
                }

                Result.success(Triple(firstEntity!!, totalSongs, objects.size))
            } else {
                // M3U format
                val lines = trimmed.lines()
                val playlistName = lines.firstOrNull { it.startsWith("#PLAYLIST:") }
                    ?.removePrefix("#PLAYLIST:")?.trim()
                    ?: "Imported Playlist"

                val playlistEntity = PlaylistEntity(name = playlistName)
                database.insert(playlistEntity)

                val songPairs = mutableListOf<Pair<String, String?>>()
                var lastTitle: String? = null

                for (line in lines) {
                    val l = line.trim()
                    if (l.startsWith("#EXTINF:")) {
                        val comma = l.indexOf(',')
                        if (comma != -1) {
                            lastTitle = l.substring(comma + 1).trim()
                        }
                    } else if (l.isNotBlank() && !l.startsWith("#")) {
                        val videoId = when {
                            l.contains("v=") -> l.substringAfter("v=").substringBefore('&')
                            l.contains("youtu.be/") -> l.substringAfter("youtu.be/").substringBefore('?')
                            l.length == 11 && !l.contains(" ") -> l
                            else -> null
                        }

                        if (videoId != null) {
                            songPairs.add(videoId to null)
                        } else if (!lastTitle.isNullOrBlank()) {
                            try {
                                val searchResult = YouTube.search(lastTitle, YouTube.SearchFilter.FILTER_SONG)
                                    .getOrNull()?.items?.filterIsInstance<SongItem>()?.firstOrNull()
                                if (searchResult != null) {
                                    database.insert(searchResult.toMediaMetadata())
                                    songPairs.add(searchResult.id to null)
                                }
                            } catch (e: Exception) {
                                Timber.w(e, "Could not resolve M3U track: $lastTitle")
                            }
                        }
                        lastTitle = null
                    }
                }

                if (songPairs.isNotEmpty()) {
                    database.addSongsToPlaylist(Playlist(playlist = playlistEntity, songCount = 0, songThumbnails = emptyList()), songPairs)
                }

                Result.success(Triple(playlistEntity, songPairs.size, 1))
            }
        } catch (e: Exception) {
            Timber.e(e, "Error importing playlist from file")
            Result.failure(e)
        }
    }
}
