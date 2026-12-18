package org.prauga.equalizer.common

/**
 * Stacks labels into [rows] so none overlap: each goes in the first row with room, scanning left to
 * right, and is dropped when every row is full, unless it is [keep]'s, which then takes the first
 * row anyway.
 *
 * @param centres Each label's centre, by band index
 * @param widths Each label's width, by band index
 * @return The row of each label by band index, or null for a dropped label
 */
internal fun assignLabelRows(
    centres: List<Float>,
    widths: List<Float>,
    rows: Int,
    gap: Float,
    keep: Int?,
): List<Int?> {
    val rowEnd = FloatArray(rows) { -Float.MAX_VALUE }
    val assigned = arrayOfNulls<Int>(centres.size)
    for (index in centres.indices.sortedBy { centres[it] }) {
        val start = centres[index] - widths[index] / 2f
        val row = rowEnd.indices.firstOrNull { start >= rowEnd[it] + gap }
        if (row != null) {
            assigned[index] = row
            rowEnd[row] = centres[index] + widths[index] / 2f
        } else if (index == keep) {
            assigned[index] = 0
        }
    }
    return assigned.toList()
}
