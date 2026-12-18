package org.prauga.equalizer.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import java.util.Locale
import kotlin.math.abs
import org.prauga.equalizer.R

/**
 * One decimal with an explicit sign. Values a rounding error away from zero print as 0.0 rather
 * than -0.0, which reads as a bug on a control the user just reset.
 */
fun formatDb(db: Double, locale: Locale = Locale.getDefault()): String {
    val normalized = if (abs(db) < HALF_STEP) 0.0 else db
    return String.format(locale, "%+.1f", normalized)
}

/** One decimal, unsigned, as typed into the exact-value dialog. */
fun formatDecimal(value: Double, locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%.1f", value)

/** A frequency in Hz or kHz without its unit: whole numbers stay whole, others get one decimal. */
fun frequencyNumber(hz: Double, locale: Locale = Locale.getDefault()): String {
    val value = if (hz >= KILO) hz / KILO else hz
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(locale, "%.1f", value)
    }
}

@Composable
@ReadOnlyComposable
fun frequencyLabel(hz: Double): String =
    stringResource(if (hz >= KILO) R.string.unit_khz else R.string.unit_hz, frequencyNumber(hz))

/** The short form for the curve's axis, where there is no room for the unit. */
@Composable
@ReadOnlyComposable
fun axisFrequencyLabel(hz: Double): String =
    if (hz >= KILO) {
        stringResource(R.string.unit_khz_short, frequencyNumber(hz))
    } else {
        frequencyNumber(hz)
    }

@Composable
@ReadOnlyComposable
fun dbLabel(db: Double): String = stringResource(R.string.eq_db_value, formatDb(db))

private const val KILO = 1_000.0
private const val HALF_STEP = 0.05
