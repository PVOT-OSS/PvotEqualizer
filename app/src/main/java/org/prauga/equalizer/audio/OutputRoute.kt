package org.prauga.equalizer.audio

import androidx.annotation.StringRes
import org.prauga.equalizer.R

/** Where media is most likely playing. */
enum class OutputRoute(@StringRes val labelRes: Int) {
    SPEAKER(R.string.eq_route_speaker),
    WIRED(R.string.eq_route_wired),
    USB(R.string.eq_route_usb),
    BLUETOOTH(R.string.eq_route_bluetooth),
}
