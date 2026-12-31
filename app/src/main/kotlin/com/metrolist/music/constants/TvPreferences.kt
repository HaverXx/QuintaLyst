package com.metrolist.music.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

val RecentsModeKey = stringPreferencesKey("searchRecentsMode")
val SearchAutoKeyboardKey = booleanPreferencesKey("searchAutoKeyboard")
val TvModeKey = stringPreferencesKey("tvMode")
val FocusRingSizeKey = stringPreferencesKey("focusRingSize")
val FocusRingColorKey = stringPreferencesKey("focusRingColor")
val UiScaleKey = stringPreferencesKey("uiScale")
val TextScaleKey = stringPreferencesKey("textScale")
val ScreenMarginKey = stringPreferencesKey("screenMargin")
val KeepScreenOnKey = booleanPreferencesKey("tvKeepScreenOn")

enum class RecentsMode { SONGS, SEARCHES }

enum class TvMode { AUTO, ON, OFF }

enum class FocusRingSize(val width: Int) { OFF(0), NORMAL(3), THICK(5) }

enum class FocusRingColor(val argb: Long) { WHITE(0xFFFFFFFF), YELLOW(0xFFFFD60A), BLUE(0xFF40C4FF) }

enum class UiScale(val factor: Float) { SMALL(0.85f), NORMAL(1f), LARGE(1.15f), HUGE(1.3f) }

enum class TextScale(val factor: Float) { NORMAL(1f), LARGE(1.15f), HUGE(1.3f) }

enum class ScreenMargin(val horizontal: Int, val vertical: Int) { NONE(0, 0), SMALL(24, 14), LARGE(48, 27) }
