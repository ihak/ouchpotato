package com.hassan.livetv.core.playback

data class SeekState(
    val currentPositionMs: Long = 0L,
    val windowDurationMs: Long = 0L,
    val liveOffsetMs: Long = 0L,
) {
    val isAtLiveEdge: Boolean get() = liveOffsetMs < 12_000L
    val isSeekable: Boolean get() = windowDurationMs > 10_000L

    val seekFraction: Float
        get() = if (windowDurationMs > 0L)
            (currentPositionMs.toFloat() / windowDurationMs).coerceIn(0f, 1f)
        else 1f

    val offsetLabel: String
        get() {
            val secs = liveOffsetMs / 1000
            return when {
                isAtLiveEdge -> ""
                secs < 60 -> "-${secs}s"
                else -> "-${secs / 60}:${"${secs % 60}".padStart(2, '0')}"
            }
        }
}
