package com.thamja.wellbeing.data.model

/** Whether the overlay media is a still image or a looping video clip. */
enum class MediaType { IMAGE, VIDEO }

/**
 * All user-configurable preferences for Deep Work Mode.
 *
 * [mediaUri]              – content:// URI string of the chosen image/video
 * [overlayDurationSeconds]– how long the focus overlay stays on screen (default 5 min)
 * [breakIntervalMinutes]  – how often the break-reminder fires (default 30 min)
 * [reminderText]          – the message shown on the break-reminder overlay
 */
data class DeepWorkSettings(
    val enabled: Boolean = false,
    val mediaUri: String? = null,
    val mediaType: MediaType = MediaType.IMAGE,
    val overlayDurationSeconds: Int = 300,
    val breakIntervalMinutes: Int = 30,
    val reminderText: String = "Take a short break · Drink some water",
)
