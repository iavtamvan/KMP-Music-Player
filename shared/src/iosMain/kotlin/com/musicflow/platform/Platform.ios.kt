package com.musicflow.platform

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.musicflow.data.local.MusicFlowDatabase
import com.musicflow.util.MusicTrack
import com.musicflow.util.RepeatMode
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.*
import platform.Foundation.NSURL
import platform.MediaPlayer.*

actual class PlatformContext

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        return NativeSqliteDriver(MusicFlowDatabase.Schema, "musicflow.db")
    }
}

actual class MusicPlayer {

    private val _isPlaying = MutableStateFlow(false)
    actual val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    actual val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    actual val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playerError = MutableStateFlow<String?>(null)
    actual val playerError: StateFlow<String?> = _playerError.asStateFlow()

    private var player: AVPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var repeatMode: RepeatMode = RepeatMode.OFF
    private var currentTrack: MusicTrack? = null

    var onSkipNext: (() -> Unit)? = null
    var onSkipPrevious: (() -> Unit)? = null

    init {
        setupAudioSession()
        setupRemoteCommands()
        startPositionTracking()
    }

    private fun setupAudioSession() {
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, error = null)
            session.setActive(true, error = null)
        } catch (e: Exception) {
            _playerError.value = "Audio session error: ${e.message}"
        }
    }

    private fun setupRemoteCommands() {
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

        commandCenter.playCommand.enabled = true
        commandCenter.playCommand.addTargetWithHandler { _ ->
            resume()
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.pauseCommand.enabled = true
        commandCenter.pauseCommand.addTargetWithHandler { _ ->
            pause()
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.togglePlayPauseCommand.enabled = true
        commandCenter.togglePlayPauseCommand.addTargetWithHandler { _ ->
            if (_isPlaying.value) pause() else resume()
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.nextTrackCommand.enabled = true
        commandCenter.nextTrackCommand.addTargetWithHandler { _ ->
            onSkipNext?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.previousTrackCommand.enabled = true
        commandCenter.previousTrackCommand.addTargetWithHandler { _ ->
            onSkipPrevious?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.changePlaybackPositionCommand.enabled = true
        commandCenter.changePlaybackPositionCommand.addTargetWithHandler { event ->
            val posEvent = event as? MPChangePlaybackPositionCommandEvent
            if (posEvent != null) {
                seekTo((posEvent.positionTime * 1000).toLong())
            }
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private fun updateNowPlayingInfo() {
        val track = currentTrack ?: return
        val info = mutableMapOf<Any?, Any?>()

        info[MPMediaItemPropertyTitle] = track.title
        info[MPMediaItemPropertyArtist] = track.artist
        info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = _currentPositionMs.value / 1000.0
        info[MPMediaItemPropertyPlaybackDuration] = _durationMs.value / 1000.0
        info[MPNowPlayingInfoPropertyPlaybackRate] = if (_isPlaying.value) 1.0 else 0.0

        @Suppress("UNCHECKED_CAST")
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info as Map<Any?, *>
    }

    private fun startPositionTracking() {
        scope.launch {
            while (true) {
                delay(500)
                player?.let { p ->
                    val currentTime = p.currentTime()
                    if (currentTime.timescale > 0) {
                        _currentPositionMs.value = (currentTime.value.toLong() * 1000 / currentTime.timescale.toLong())
                            .coerceAtLeast(0)
                    }
                    p.currentItem?.duration?.let { dur ->
                        if (dur.timescale > 0) {
                            _durationMs.value = (dur.value.toLong() * 1000 / dur.timescale.toLong())
                                .coerceAtLeast(0)
                        }
                    }
                    _isPlaying.value = (p.rate > 0f)
                    updateNowPlayingInfo()
                }
            }
        }
    }

    actual fun play(url: String, track: MusicTrack) {
        _playerError.value = null
        currentTrack = track

        val nsUrl = NSURL.URLWithString(url) ?: run {
            _playerError.value = "Invalid URL"
            return
        }

        val playerItem = AVPlayerItem(uRL = nsUrl)
        if (player == null) {
            player = AVPlayer(playerItem = playerItem)
        } else {
            player?.replaceCurrentItemWithPlayerItem(playerItem)
        }
        player?.play()
        _isPlaying.value = true
        updateNowPlayingInfo()

        platform.Foundation.NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = playerItem,
            queue = null
        ) { _ ->
            when (repeatMode) {
                RepeatMode.ONE -> {
                    player?.seekToTime(platform.CoreMedia.CMTimeMake(value = 0, timescale = 1))
                    player?.play()
                }
                RepeatMode.ALL -> {
                    player?.seekToTime(platform.CoreMedia.CMTimeMake(value = 0, timescale = 1))
                    player?.play()
                }
                RepeatMode.OFF -> {
                    _isPlaying.value = false
                    updateNowPlayingInfo()
                }
            }
        }
    }

    actual fun pause() {
        player?.pause()
        _isPlaying.value = false
        updateNowPlayingInfo()
    }

    actual fun resume() {
        player?.play()
        _isPlaying.value = true
        updateNowPlayingInfo()
    }

    actual fun seekTo(positionMs: Long) {
        val time = platform.CoreMedia.CMTimeMake(value = positionMs, timescale = 1000)
        player?.seekToTime(time)
        updateNowPlayingInfo()
    }

    actual fun stop() {
        player?.pause()
        player?.seekToTime(platform.CoreMedia.CMTimeMake(value = 0, timescale = 1))
        _isPlaying.value = false
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }

    actual fun setRepeatMode(mode: RepeatMode) {
        this.repeatMode = mode
    }

    actual fun release() {
        scope.cancel()
        player?.pause()
        player = null
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }
}