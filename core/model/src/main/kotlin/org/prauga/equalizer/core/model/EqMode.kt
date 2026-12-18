package org.prauga.equalizer.core.model

/** Which band grid the editor offers; see [EqBands.frequencies]. */
enum class EqMode {
    /** Six bands: the shape most people expect from a phone equalizer. */
    SIMPLE,

    /** Ten bands, for carving a specific problem out of a curve. */
    ADVANCED,
}
