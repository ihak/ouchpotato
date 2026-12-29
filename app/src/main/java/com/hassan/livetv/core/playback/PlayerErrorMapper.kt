package com.hassan.livetv.core.playback

import androidx.media3.common.PlaybackException

object PlayerErrorMapper {

    fun map(error: PlaybackException): PlaybackState.Error {
        val (message, retryable) = when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                "Network connection lost. Check your internet connection." to true

            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                "Stream server returned an error. Please try again." to true

            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                "Channel stream not found. It may be temporarily unavailable." to true

            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
                "Invalid stream format received." to false

            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ->
                "Video decoder error. This format may not be supported." to false

            else -> "Unable to play this channel. Ensure your TV is connected to a supported ISP network." to true
        }
        return PlaybackState.Error(message, retryable)
    }
}
