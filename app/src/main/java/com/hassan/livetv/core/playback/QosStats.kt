package com.hassan.livetv.core.playback

data class QosStats(
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoBitrateKbps: Int = 0,
    val audioBitrateKbps: Int = 0,
    val bufferMs: Long = 0L,
    val bandwidthKbps: Long = 0L,
    val droppedFrames: Int = 0,
    val stallCount: Int = 0,
) {
    val quality: StreamQuality
        get() = when {
            bufferMs <= 0L && bandwidthKbps <= 0L -> StreamQuality.UNKNOWN
            bufferMs >= 8_000L && stallCount == 0 -> StreamQuality.EXCELLENT
            bufferMs >= 3_000L && stallCount <= 2 -> StreamQuality.GOOD
            else -> StreamQuality.POOR
        }

    val resolution: String get() = if (videoWidth > 0) "${videoWidth}×${videoHeight}" else "—"
    val videoLabel: String get() = if (videoBitrateKbps > 0) "${videoBitrateKbps} kbps" else "—"
    val audioLabel: String get() = if (audioBitrateKbps > 0) "${audioBitrateKbps} kbps" else "—"
    val bufferLabel: String get() = if (bufferMs > 0) "${"%.1f".format(bufferMs / 1000f)}s" else "—"
    val bandwidthLabel: String
        get() = when {
            bandwidthKbps <= 0 -> "—"
            bandwidthKbps >= 1_000 -> "${"%.1f".format(bandwidthKbps / 1000f)} Mbps"
            else -> "$bandwidthKbps kbps"
        }
}

enum class StreamQuality { EXCELLENT, GOOD, POOR, UNKNOWN }
