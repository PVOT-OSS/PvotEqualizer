package org.prauga.equalizer.editor

sealed interface EqualizerEffect {
    data object RequestNotificationPermission : EqualizerEffect
}
