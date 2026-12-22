package com.drdisagree.teledrive.presentation.preview

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Tracks
import java.util.Locale

fun Tracks.playerTracks(type: Int, fallbackPrefix: String): List<PlayerTrack> {
    var position = 0
    return groups.filter { it.type == type }.flatMap { group ->
        (0 until group.length).map { index ->
            val format = group.getTrackFormat(index)
            position++

            PlayerTrack(
                group = group,
                index = index,
                label = trackLabel(format, "$fallbackPrefix $position"),
                language = format.language.orEmpty(),
                selected = group.isTrackSelected(index),
                supported = group.isTrackSupported(index)
            )
        }
    }
}

private fun trackLabel(format: Format, fallback: String): String {
    val parts = buildList {
        val language = format.language
            ?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }
            ?.let { Locale.forLanguageTag(it).displayLanguage }
            ?.takeIf { it.isNotBlank() }
        val name = language ?: format.label

        add(name ?: fallback)
        if (language != null && format.label != null) add(format.label!!)
        channelLabel(format.channelCount)?.let { add(it) }
        codecLabel(format.sampleMimeType)?.let { add(it) }
    }

    return parts.distinct().joinToString(" · ")
}

private fun channelLabel(channels: Int): String? = when {
    channels == Format.NO_VALUE || channels <= 0 -> null
    channels >= 6 -> "${channels - 1}.1"
    else -> "$channels.0"
}

private fun codecLabel(mimeType: String?): String? = when (mimeType) {
    null -> null
    MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_AC3 -> "AC3"
    MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "EAC3"
    MimeTypes.AUDIO_AC4 -> "AC4"
    MimeTypes.AUDIO_DTS -> "DTS"
    MimeTypes.AUDIO_DTS_HD -> "DTS-HD"
    MimeTypes.AUDIO_DTS_EXPRESS -> "DTS Express"
    MimeTypes.AUDIO_TRUEHD -> "TrueHD"
    MimeTypes.AUDIO_OPUS -> "Opus"
    MimeTypes.AUDIO_VORBIS -> "Vorbis"
    MimeTypes.AUDIO_FLAC -> "FLAC"
    MimeTypes.AUDIO_MPEG, MimeTypes.AUDIO_MPEG_L2 -> "MP3"
    MimeTypes.TEXT_VTT -> "WebVTT"
    MimeTypes.APPLICATION_SUBRIP -> "SRT"
    MimeTypes.TEXT_SSA -> "SSA"
    MimeTypes.APPLICATION_TTML -> "TTML"
    MimeTypes.APPLICATION_PGS -> "PGS"
    MimeTypes.APPLICATION_VOBSUB -> "VobSub"
    MimeTypes.APPLICATION_DVBSUBS -> "DVB"
    else -> mimeType.substringAfter('/').uppercase(Locale.ROOT)
}
