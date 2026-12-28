package com.nexamusic.music.utils

import com.nexamusic.music.constants.AudioQuality
import com.music.innertube.models.response.PlayerResponse.StreamingData.Format

internal fun rankedAudioFormats(
    formats: List<Format>,
    quality: AudioQuality,
    metered: Boolean,
    preferAac: Boolean,
): List<Format> {
    // Only pick the lowest bitrate when the user explicitly requests LOW/STANDARD quality.
    // AUTO and HIGH always prefer the highest available bitrate (even on cellular 5G/LTE).
    val highQuality = quality != AudioQuality.LOW
    return formats.filter {
        it.isAudio && (!preferAac || it.mimeType.contains("mp4", true) || it.mimeType.contains("aac", true))
    }.sortedWith(
        compareByDescending<Format> { it.isOriginal }.thenByDescending {
            it.bitrate.toLong() * (if (highQuality) 1 else -1) +
                if (it.mimeType.startsWith("audio/webm")) 10_240 else 0
        },
    )
}
