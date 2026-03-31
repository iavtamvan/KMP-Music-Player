package com.musicflow.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PipedSearchResponse(
    val items: List<PipedSearchItem> = emptyList(),
    val nextpage: String? = null,
    val suggestion: String? = null,
    val corrected: Boolean = false
)

@Serializable
data class PipedSearchItem(
    val url: String = "",
    val type: String = "",
    val title: String = "",
    val thumbnail: String = "",
    val uploaderName: String = "",
    val uploaderUrl: String = "",
    val uploaderAvatar: String = "",
    val uploadedDate: String = "",
    val shortDescription: String = "",
    val duration: Long = 0,
    val views: Long = 0,
    val uploaded: Long = 0,
    val uploaderVerified: Boolean = false,
    val isShort: Boolean = false
)

@Serializable
data class PipedStreamResponse(
    val title: String = "",
    val description: String = "",
    val uploadDate: String = "",
    val uploader: String = "",
    val uploaderUrl: String = "",
    val uploaderAvatar: String = "",
    val thumbnailUrl: String = "",
    val hls: String? = null,
    val dash: String? = null,
    val category: String = "",
    val duration: Long = 0,
    val views: Long = 0,
    val likes: Long = 0,
    val dislikes: Long = 0,
    val uploaderSubscriberCount: Long = 0,
    val audioStreams: List<PipedAudioStream> = emptyList(),
    val videoStreams: List<PipedVideoStream> = emptyList(),
    val relatedStreams: List<PipedSearchItem> = emptyList(),
    val chapters: List<PipedChapter> = emptyList(),
    val uploaderVerified: Boolean = false,
    val livestream: Boolean = false
)

@Serializable
data class PipedAudioStream(
    val url: String = "",
    val format: String = "",
    val quality: String = "",
    val mimeType: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val contentLength: Long = 0
)

@Serializable
data class PipedVideoStream(
    val url: String = "",
    val format: String = "",
    val quality: String = "",
    val mimeType: String = "",
    val codec: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val bitrate: Int = 0,
    val fps: Int = 0,
    val contentLength: Long = 0
)

@Serializable
data class PipedChapter(
    val title: String = "",
    val image: String = "",
    val start: Long = 0
)

@Serializable
data class PipedTrendingItem(
    val url: String = "",
    val type: String = "",
    val title: String = "",
    val thumbnail: String = "",
    val uploaderName: String = "",
    val uploaderUrl: String = "",
    val uploaderAvatar: String = "",
    val uploadedDate: String = "",
    val shortDescription: String = "",
    val duration: Long = 0,
    val views: Long = 0,
    val uploaded: Long = 0,
    val uploaderVerified: Boolean = false,
    val isShort: Boolean = false
)
