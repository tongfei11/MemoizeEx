package net.wastu.memoize.ui

import kotlin.math.floor
import kotlin.math.max

/** Computes adaptive staggered grid column count from available width and font scale. */
internal fun autoNoteGridColumns(widthDp: Float, fontScale: Float): Int {
    val scale = max(fontScale, 1f)
    if (widthDp < 300f || scale >= 1.5f) {
        return floor((widthDp - 32f + 12f) / (160f * scale + 12f)).toInt().coerceAtLeast(1)
    }
    if (widthDp < 600f) return 2
    return floor((widthDp - 32f + 12f) / (160f * scale + 12f)).toInt().coerceAtLeast(3)
}
