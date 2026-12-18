package org.prauga.equalizer.presets

/** What the naming dialog is for: a new preset when [presetId] is null, else a rename. */
internal data class NameTarget(val presetId: String?, val initial: String)
