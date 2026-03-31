package com.musicflow.data.repository

import com.musicflow.data.api.PipedApiClient
import com.musicflow.data.local.MusicFlowDatabase
import com.musicflow.util.MusicTrack
import com.musicflow.util.extractVideoId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class MusicRepository(
    private val api: PipedApiClient,
    private val db: MusicFlowDatabase
) {
    // ── Search ──────────────────────────────────────────
    suspend fun searchMusic(query: String): Result<List<MusicTrack>> = withContext(Dispatchers.IO) {
        try {
            val response = api.search(query, "music_songs")
            val tracks = response.items
                .filter { it.type == "stream" && !it.isShort && it.duration > 30 }
                .map { MusicTrack(extractVideoId(it.url), it.title, it.uploaderName, it.thumbnail, it.duration) }
            Result.success(tracks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Get Audio Stream URL ────────────────────────────
    suspend fun getAudioStreamUrl(videoId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val stream = api.getStream(videoId)
            val url = stream.hls?.takeIf { it.isNotBlank() }
                ?: stream.audioStreams
                    .filter { it.mimeType.contains("audio") || it.mimeType.contains("mpegURL") }
                    .maxByOrNull { it.bitrate }?.url ?: ""
            if (url.isBlank()) Result.failure(Exception("No audio stream"))
            else Result.success(url)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Trending ────────────────────────────────────────
    suspend fun getTrending(region: String = "ID"): Result<List<MusicTrack>> = withContext(Dispatchers.IO) {
        try {
            val items = api.getTrending(region)
            val tracks = items.filter { it.duration in 60..900 }.take(30)
                .map { MusicTrack(extractVideoId(it.url), it.title, it.uploaderName, it.thumbnail, it.duration) }
            Result.success(tracks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Suggestions ─────────────────────────────────────
    suspend fun getSuggestions(query: String): Result<List<String>> = withContext(Dispatchers.IO) {
        try { Result.success(api.getSuggestions(query)) }
        catch (e: Exception) { Result.failure(e) }
    }

    // ── Related ─────────────────────────────────────────
    suspend fun getRelatedTracks(videoId: String): Result<List<MusicTrack>> = withContext(Dispatchers.IO) {
        try {
            val stream = api.getStream(videoId)
            val tracks = stream.relatedStreams
                .filter { it.type == "stream" && !it.isShort && it.duration > 30 }
                .map { MusicTrack(extractVideoId(it.url), it.title, it.uploaderName, it.thumbnail, it.duration) }
            Result.success(tracks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── History (SQLDelight) ────────────────────────────
    fun getRecentHistory(limit: Long = 100) = db.musicFlowDatabaseQueries.getRecentHistory(limit)
    fun getMostPlayed(limit: Long = 20) = db.musicFlowDatabaseQueries.getMostPlayed(limit)

    fun addToHistory(track: MusicTrack) {
        db.musicFlowDatabaseQueries.insertHistory(
            track.videoId, track.title, track.artist,
            track.thumbnailUrl, track.duration,
            Clock.System.now().toEpochMilliseconds()
        )
    }

    fun clearHistory() = db.musicFlowDatabaseQueries.clearHistory()
    fun deleteHistoryItem(id: Long) = db.musicFlowDatabaseQueries.deleteHistoryById(id)

    // ── Playlists ───────────────────────────────────────
    fun getAllPlaylists() = db.musicFlowDatabaseQueries.getAllPlaylists()

    fun createPlaylist(name: String, description: String = "") {
        val now = Clock.System.now().toEpochMilliseconds()
        db.musicFlowDatabaseQueries.insertPlaylist(name, description, now, now)
    }

    fun deletePlaylist(id: Long) = db.musicFlowDatabaseQueries.deletePlaylist(id)

    fun getPlaylistSongs(playlistId: Long) = db.musicFlowDatabaseQueries.getPlaylistSongs(playlistId)

    fun addSongToPlaylist(playlistId: Long, track: MusicTrack) {
        val count = db.musicFlowDatabaseQueries.getPlaylistSongCount(playlistId).executeAsOne()
        db.musicFlowDatabaseQueries.insertPlaylistSong(
            playlistId, track.videoId, track.title, track.artist,
            track.thumbnailUrl, track.duration, count,
            Clock.System.now().toEpochMilliseconds()
        )
        db.musicFlowDatabaseQueries.updatePlaylistCount(
            count + 1, Clock.System.now().toEpochMilliseconds(), playlistId
        )
    }

    fun removeSongFromPlaylist(playlistId: Long, videoId: String) {
        db.musicFlowDatabaseQueries.removePlaylistSong(playlistId, videoId)
        val count = db.musicFlowDatabaseQueries.getPlaylistSongCount(playlistId).executeAsOne()
        db.musicFlowDatabaseQueries.updatePlaylistCount(
            count, Clock.System.now().toEpochMilliseconds(), playlistId
        )
    }

    // ── Favorites ───────────────────────────────────────
    fun getAllFavorites() = db.musicFlowDatabaseQueries.getAllFavorites()

    fun isFavorite(videoId: String): Boolean {
        return db.musicFlowDatabaseQueries.isFavorite(videoId).executeAsOne() > 0
    }

    fun toggleFavorite(track: MusicTrack) {
        if (isFavorite(track.videoId)) {
            db.musicFlowDatabaseQueries.removeFavorite(track.videoId)
        } else {
            db.musicFlowDatabaseQueries.insertFavorite(
                track.videoId, track.title, track.artist,
                track.thumbnailUrl, track.duration,
                Clock.System.now().toEpochMilliseconds()
            )
        }
    }
}
