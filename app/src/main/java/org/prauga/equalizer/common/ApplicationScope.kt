package org.prauga.equalizer.common

import javax.inject.Qualifier

/** A scope that lives as long as the process, for work that must outlast any one screen. */
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class ApplicationScope
