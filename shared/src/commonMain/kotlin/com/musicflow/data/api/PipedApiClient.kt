package com.musicflow.data.api

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.*

class PipedApiClient {

    companion object {
        private const val TAG = "MusicFlow-API"
        private const val YT_URL = "https://www.youtube.com/youtubei/v1"
        private const val YTM_URL = "https://music.youtube.com/youtubei/v1"
        private const val YT_KEY = "AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8"
        private const val YTM_KEY = "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX30"

        val PIPED_INSTANCES = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://pipedapi.leptons.xyz"
        )
    }

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val client = HttpClient {
        install(ContentNegotiation) { json(json) }
        install(Logging) { level = LogLevel.NONE }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
        }
    }

    // ═══════════════════════════════════════════════════
    //  SEARCH — pakai YouTube WEB client (paling reliable)
    // ═══════════════════════════════════════════════════
    suspend fun search(query: String, filter: String = "music_songs"): PipedSearchResponse {
        println("$TAG: ── SEARCH: '$query' ──")
        try {
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20241120.01.00")
                        put("hl", "id")
                        put("gl", "ID")
                    }
                }
                put("query", query)
            }

            val response: JsonObject = client.post("$YT_URL/search") {
                parameter("key", YT_KEY)
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }.body()

            val items = parseWebSearchResults(response)
            println("$TAG: ✅ Search OK — ${items.size} results")
            return PipedSearchResponse(items = items)
        } catch (e: Exception) {
            println("$TAG: ❌ Search failed: ${e.message}")
            throw e
        }
    }

    // ═══════════════════════════════════════════════════
    //  TRENDING — YouTube Music browse, fallback search
    // ═══════════════════════════════════════════════════
    suspend fun getTrending(region: String = "ID"): List<PipedTrendingItem> {
        println("$TAG: ── TRENDING region=$region ──")

        // Langsung search lagu populer Indonesia (paling reliable)
        try {
            val queries = listOf(
                "lagu indonesia terbaru 2025",
                "top hits indonesia trending",
                "musik indonesia populer terbaru",
                "lagu pop indonesia terbaru"
            )
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB")
                        put("clientVersion", "2.20241120.01.00")
                        put("hl", "id")
                        put("gl", region)
                    }
                }
                put("query", queries.random())
            }

            val response: JsonObject = client.post("$YT_URL/search") {
                parameter("key", YT_KEY)
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }.body()

            val items = parseWebSearchResults(response).map { item ->
                PipedTrendingItem(
                    url = item.url, type = "stream", title = item.title,
                    thumbnail = item.thumbnail, uploaderName = item.uploaderName,
                    duration = item.duration, views = item.views
                )
            }
            println("$TAG: ✅ Trending OK — ${items.size} results")
            return items
        } catch (e: Exception) {
            println("$TAG: ❌ Trending failed: ${e.message}")
            return emptyList()
        }
    }

    // ═══════════════════════════════════════════════════
    //  GET STREAM URL — IOS client (HLS) → ANDROID → Piped
    // ═══════════════════════════════════════════════════
    suspend fun getStream(videoId: String): PipedStreamResponse {
        println("$TAG: ── STREAM: $videoId ──")

        // 1) IOS client — returns HLS manifest (paling reliable)
        try {
            val url = getStreamIOS(videoId)
            if (url.isNotBlank()) {
                println("$TAG: ✅ IOS HLS stream OK")
                return PipedStreamResponse(
                    hls = url,
                    audioStreams = listOf(PipedAudioStream(url = url, mimeType = "application/x-mpegURL", bitrate = 256000, quality = "HLS"))
                )
            }
        } catch (e: Exception) {
            println("$TAG: ⚠️ IOS stream failed: ${e.message?.take(80)}")
        }

        // 2) ANDROID client — direct audio URL
        try {
            val url = getStreamAndroid(videoId)
            if (url.isNotBlank()) {
                println("$TAG: ✅ Android stream OK")
                return PipedStreamResponse(
                    audioStreams = listOf(PipedAudioStream(url = url, mimeType = "audio/mp4", bitrate = 128000, quality = "128kbps"))
                )
            }
        } catch (e: Exception) {
            println("$TAG: ⚠️ Android stream failed: ${e.message?.take(80)}")
        }

        // 3) Piped fallback
        return getStreamViaPiped(videoId)
    }

    private suspend fun getStreamIOS(videoId: String): String {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "IOS")
                    put("clientVersion", "19.09.3")
                    put("deviceModel", "iPhone14,3")
                    put("hl", "id")
                    put("gl", "ID")
                }
            }
            put("videoId", videoId)
        }

        val response: JsonObject = client.post("$YT_URL/player") {
            parameter("key", YT_KEY)
            contentType(ContentType.Application.Json)
            header("User-Agent", "com.google.ios.youtube/19.09.3 (iPhone14,3; U; CPU iOS 15_6 like Mac OS X)")
            setBody(body.toString())
        }.body()

        val status = response.nav("playabilityStatus", "status")?.jsonPrimitive?.content
        println("$TAG: IOS playability: $status")

        val streamingData = response["streamingData"]?.jsonObject ?: return ""

        // HLS manifest — paling reliable, langsung play
        val hlsUrl = streamingData["hlsManifestUrl"]?.jsonPrimitive?.content
        if (!hlsUrl.isNullOrBlank()) return hlsUrl

        // Direct audio URL fallback
        return extractBestAudioUrl(streamingData)
    }

    private suspend fun getStreamAndroid(videoId: String): String {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "ANDROID")
                    put("clientVersion", "19.09.37")
                    put("androidSdkVersion", 30)
                    put("hl", "id")
                    put("gl", "ID")
                }
            }
            put("videoId", videoId)
        }

        val response: JsonObject = client.post("$YT_URL/player") {
            parameter("key", YT_KEY)
            contentType(ContentType.Application.Json)
            header("User-Agent", "com.google.android.youtube/19.09.37 (Linux; U; Android 11)")
            setBody(body.toString())
        }.body()

        val status = response.nav("playabilityStatus", "status")?.jsonPrimitive?.content
        println("$TAG: Android playability: $status")

        val streamingData = response["streamingData"]?.jsonObject ?: return ""
        return extractBestAudioUrl(streamingData)
    }

    private fun extractBestAudioUrl(streamingData: JsonObject): String {
        val formats = streamingData["adaptiveFormats"]?.jsonArray
            ?: streamingData["formats"]?.jsonArray
            ?: return ""

        val audioFormat = formats
            .filter { f ->
                val mime = f.jsonObject["mimeType"]?.jsonPrimitive?.content ?: ""
                mime.startsWith("audio/") && f.jsonObject["url"] != null
            }
            .maxByOrNull { f ->
                f.jsonObject["bitrate"]?.jsonPrimitive?.int ?: 0
            }

        val url = audioFormat?.jsonObject?.get("url")?.jsonPrimitive?.content ?: ""
        if (url.isNotBlank()) println("$TAG: 🎵 Audio: ${audioFormat?.jsonObject?.get("mimeType")?.jsonPrimitive?.content}, bitrate=${audioFormat?.jsonObject?.get("bitrate")?.jsonPrimitive?.int}")
        return url
    }

    private suspend fun getStreamViaPiped(videoId: String): PipedStreamResponse {
        for (instance in PIPED_INSTANCES) {
            try {
                println("$TAG: 🔄 Piped: $instance")
                val response: PipedStreamResponse = client.get("$instance/streams/$videoId").body()
                if (response.audioStreams.isNotEmpty() || !response.hls.isNullOrBlank()) {
                    println("$TAG: ✅ Piped OK: $instance")
                    return response
                }
            } catch (e: Exception) {
                println("$TAG: ❌ Piped: $instance → ${e.message?.take(60)}")
            }
        }
        throw Exception("Cannot get stream for $videoId — semua sumber gagal")
    }

    // ═══════════════════════════════════════════════════
    //  SUGGESTIONS — YouTube Music
    // ═══════════════════════════════════════════════════
    suspend fun getSuggestions(query: String): List<String> {
        try {
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20241120.01.00")
                        put("hl", "id")
                        put("gl", "ID")
                    }
                }
                put("input", query)
            }
            val response: JsonObject = client.post("$YTM_URL/music/get_search_suggestions") {
                parameter("key", YTM_KEY)
                contentType(ContentType.Application.Json)
                setBody(body.toString())
            }.body()
            return parseSuggestions(response)
        } catch (e: Exception) {
            return emptyList()
        }
    }

    // ═══════════════════════════════════════════════════
    //  PARSERS
    // ═══════════════════════════════════════════════════

    /**
     * Parse YouTube WEB search response (videoRenderer format)
     * Ini format paling simpel dan reliable
     */
    private fun parseWebSearchResults(response: JsonObject): List<PipedSearchItem> {
        val results = mutableListOf<PipedSearchItem>()
        try {
            // Path: contents.twoColumnSearchResultsRenderer.primaryContents.sectionListRenderer.contents
            val sections = response.nav(
                "contents", "twoColumnSearchResultsRenderer", "primaryContents",
                "sectionListRenderer", "contents"
            )?.jsonArray ?: return results

            for (section in sections) {
                val items = section.jsonObject.nav("itemSectionRenderer", "contents")?.jsonArray ?: continue

                for (item in items) {
                    try {
                        val vr = item.jsonObject["videoRenderer"]?.jsonObject ?: continue

                        val videoId = vr["videoId"]?.jsonPrimitive?.content ?: continue

                        val title = vr.nav("title", "runs")
                            ?.jsonArray?.joinToString("") {
                                it.jsonObject["text"]?.jsonPrimitive?.content ?: ""
                            } ?: continue

                        val artist = vr.nav("ownerText", "runs")
                            ?.jsonArray?.firstOrNull()?.jsonObject
                            ?.get("text")?.jsonPrimitive?.content ?: "Unknown"

                        val thumbnail = vr.nav("thumbnail", "thumbnails")
                            ?.jsonArray?.lastOrNull()?.jsonObject
                            ?.get("url")?.jsonPrimitive?.content ?: ""

                        val durationText = vr.nav("lengthText", "simpleText")
                            ?.jsonPrimitive?.content ?: "0:00"

                        val viewText = vr.nav("viewCountText", "simpleText")
                            ?.jsonPrimitive?.content ?: "0"
                        val views = viewText.replace(Regex("[^0-9]"), "").toLongOrNull() ?: 0

                        results.add(PipedSearchItem(
                            url = "/watch?v=$videoId",
                            type = "stream",
                            title = title,
                            thumbnail = thumbnail,
                            uploaderName = artist.removeSuffix(" - Topic"),
                            duration = parseDurationText(durationText),
                            views = views
                        ))
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            println("$TAG: Parse error: ${e.message}")
        }
        println("$TAG: Parsed ${results.size} video results")
        return results
    }

    private fun parseSuggestions(response: JsonObject): List<String> {
        val suggestions = mutableListOf<String>()
        try {
            val contents = response["contents"]?.jsonArray ?: return suggestions
            for (content in contents) {
                val runs = content.jsonObject
                    .nav("searchSuggestionsSectionRenderer", "contents")
                    ?.jsonArray ?: continue
                for (run in runs) {
                    val text = run.jsonObject.nav(
                        "searchSuggestionRenderer", "suggestion", "runs"
                    )?.jsonArray?.joinToString("") {
                        it.jsonObject["text"]?.jsonPrimitive?.content ?: ""
                    }
                    if (!text.isNullOrBlank()) suggestions.add(text)
                }
            }
        } catch (_: Exception) {}
        return suggestions
    }

    // ── Helpers ──
    private fun JsonObject.nav(vararg keys: String): JsonElement? {
        var current: JsonElement? = this
        for (key in keys) {
            current = (current as? JsonObject)?.get(key) ?: return null
        }
        return current
    }

    private fun parseDurationText(text: String): Long {
        val parts = text.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            2 -> parts[0] * 60 + parts[1]
            1 -> parts[0]
            else -> 0
        }
    }
}