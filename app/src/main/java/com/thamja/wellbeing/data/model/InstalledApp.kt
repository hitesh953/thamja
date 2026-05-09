package com.thamja.wellbeing.data.model

import android.graphics.drawable.Drawable

/**
 * A single user-installed app the user can choose to block.
 * [icon] is held by reference because Drawable is heavy — never persist it.
 * [category] groups apps for UI display (Apps, Social, Messaging, Finance, etc.).
 */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystemApp: Boolean,
    val category: String = "Apps",
)
