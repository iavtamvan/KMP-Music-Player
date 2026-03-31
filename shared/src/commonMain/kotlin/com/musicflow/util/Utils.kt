package com.musicflow.util

data class MusicTrack(
    val videoId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String,
    val duration: Long = 0,
    val audioUrl: String = ""
)

enum class RepeatMode { OFF, ONE, ALL }

enum class PlayerState { IDLE, LOADING, PLAYING, PAUSED, ERROR }

data class PlaybackState(
    val currentTrack: MusicTrack? = null,
    val queue: List<MusicTrack> = emptyList(),
    val currentIndex: Int = -1,
    val playerState: PlayerState = PlayerState.IDLE,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0,
    val durationMs: Long = 0,
    val isFavorite: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffled: Boolean = false,
    val errorMessage: String? = null
)

fun extractVideoId(url: String): String {
    return url.removePrefix("/watch?v=").split("&").first()
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "0:00"
    val hours = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) "$hours:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    else "$mins:${secs.toString().padStart(2, '0')}"
}

fun formatDurationMs(ms: Long): String = formatDuration(ms / 1000)

fun formatViewCount(views: Long): String = when {
    views >= 1_000_000_000 -> "${"%.1f".format(views / 1_000_000_000.0)}B"
    views >= 1_000_000 -> "${"%.1f".format(views / 1_000_000.0)}M"
    views >= 1_000 -> "${"%.1f".format(views / 1_000.0)}K"
    else -> views.toString()
}

fun formatTimeAgo(timestampMs: Long): String {
    val diff = kotlinx.datetime.Clock.System.now().toEpochMilliseconds() - timestampMs
    val hours = diff / (1000 * 60 * 60)
    val days = hours / 24
    return when {
        days > 30 -> "${days / 30} months ago"
        days > 0 -> "$days days ago"
        hours > 0 -> "$hours hours ago"
        else -> "Just now"
    }
}

fun String.format(vararg args: Any?): String {
    // Simple cross-platform format for %.1f
    var result = this
    args.forEach { arg ->
        result = result.replaceFirst("%s", arg.toString())
        if (arg is Double) {
            val formatted = ((arg * 10).toLong() / 10.0).toString()
            result = result.replaceFirst(Regex("%\\.\\d+f"), formatted)
        }
    }
    return result
}
