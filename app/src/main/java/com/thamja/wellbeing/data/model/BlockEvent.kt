package com.thamja.wellbeing.data.model

/**
 * Lightweight stat row for the dashboard.
 * One entry per (package, day) — incremented every time the block screen fires.
 */
data class BlockEvent(
    val packageName: String,
    val dateKey: String,   // ISO yyyy-MM-dd
    val count: Int,
)
