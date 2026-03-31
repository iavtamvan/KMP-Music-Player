package com.musicflow.platform

import com.musicflow.util.MusicTrack
import com.musicflow.util.RepeatMode
import kotlinx.coroutines.flow.StateFlow

// ── Platform-specific Audio Player ──────────────────────
expect class MusicPlayer {
    val isPlaying: StateFlow<Boolean>
    val currentPositionMs: StateFlow<Long>
    val durationMs: StateFlow<Long>
    val playerError: StateFlow<String?>

    fun play(url: String, track: MusicTrack)
    fun pause()
    fun resume()
    fun seekTo(positionMs: Long)
    fun stop()
    fun setRepeatMode(mode: RepeatMode)
    fun release()
}

// ── Platform-specific Database Driver ───────────────────
expect class DatabaseDriverFactory {
    fun createDriver(): app.cash.sqldelight.db.SqlDriver
}

// ── Platform Context (Android Context / iOS nothing) ────
expect class PlatformContext
