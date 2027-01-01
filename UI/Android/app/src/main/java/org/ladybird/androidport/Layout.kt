package org.ladybird.androidport

/** Window coordinates in dp, relative to the inset-safe content area. */
internal data class Pane(val x: Float, val y: Float, val width: Float, val height: Float)
internal data class Split(val horizontal: Boolean, val start: Float, val end: Float)
internal data class Layout(val content: Pane, val library: Pane? = null, val tabletop: Boolean = false)

internal fun layout(width: Float, height: Float, split: Split?): Layout {
    val full = Pane(0f, 0f, width, height)
    if (split != null) {
        val size = if (split.horizontal) height else width
        val before = (split.start - 6).coerceIn(0f, size)
        val after = (split.end + 6).coerceIn(0f, size)
        if (split.start < size && split.end > 0) {
            if (split.horizontal) {
                val top = full.copy(height = before)
                val bottom = full.copy(y = after, height = height - after)
                if (top.height >= 180 && bottom.height >= 140) return Layout(top, bottom, true)
                return Layout(if (top.height > bottom.height) top else bottom)
            }
            val left = full.copy(width = before)
            val right = full.copy(x = after, width = width - after)
            if (left.width >= 200 && right.width >= 260) return Layout(right, left)
            return Layout(if (left.width > right.width) left else right)
        }
    }
    if (width >= 760 && height >= 420) {
        val side = (width * 0.3f).coerceIn(240f, 340f)
        return Layout(full.copy(x = side, width = width - side), full.copy(width = side))
    }
    return Layout(full)
}
