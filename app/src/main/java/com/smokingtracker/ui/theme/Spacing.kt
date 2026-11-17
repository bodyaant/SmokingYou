package com.smokingtracker.ui.theme

import androidx.compose.ui.unit.dp

/** Spacing scale: 8dp grid with 4dp half-steps. M3 has no spacing tokens of its own. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Horizontal content padding inside bottom sheets (owner decision 2026-11-18). */
    val sheetHorizontal = xl
    /** Horizontal padding of screen content. */
    val screenHorizontal = lg
}
