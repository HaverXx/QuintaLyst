package com.metrolist.music.ui.component

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Choreographer
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.metrolist.music.constants.FocusRingColor
import com.metrolist.music.constants.FocusRingColorKey
import com.metrolist.music.constants.FocusRingSize
import com.metrolist.music.constants.FocusRingSizeKey
import com.metrolist.music.constants.KeepScreenOnKey
import com.metrolist.music.constants.ScreenMargin
import com.metrolist.music.constants.ScreenMarginKey
import com.metrolist.music.constants.TextScale
import com.metrolist.music.constants.TextScaleKey
import com.metrolist.music.constants.TvMode
import com.metrolist.music.constants.TvModeKey
import com.metrolist.music.constants.UiScale
import com.metrolist.music.constants.UiScaleKey
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.flow.MutableSharedFlow

val LocalTvMode = compositionLocalOf { false }

object TvRemote {
    var enabled = false
    val menuPresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val rightEdgePresses = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}

fun Context.isTelevision(): Boolean {
    val uiMode = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    return uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
        packageManager.hasSystemFeature("amazon.hardware.fire_tv")
}

@Composable
fun TvRoot(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val tvModeSetting by rememberEnumPreference(TvModeKey, TvMode.AUTO)
    val ringSize by rememberEnumPreference(FocusRingSizeKey, FocusRingSize.NORMAL)
    val ringColor by rememberEnumPreference(FocusRingColorKey, FocusRingColor.WHITE)
    val uiScale by rememberEnumPreference(UiScaleKey, UiScale.NORMAL)
    val textScale by rememberEnumPreference(TextScaleKey, TextScale.NORMAL)
    val margin by rememberEnumPreference(ScreenMarginKey, ScreenMargin.NONE)
    val keepScreenOn by rememberPreference(KeepScreenOnKey, defaultValue = false)
    val television = remember(context) { context.isTelevision() }
    val tvMode =
        when (tvModeSetting) {
            TvMode.AUTO -> television
            TvMode.ON -> true
            TvMode.OFF -> false
        }

    SideEffect { TvRemote.enabled = tvMode }

    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    if (tvMode && ringSize != FocusRingSize.OFF) {
        FocusRing(widthDp = ringSize.width, color = ringColor.argb.toInt())
    }

    CompositionLocalProvider(
        LocalTvMode provides tvMode,
        LocalDensity provides Density(density.density * uiScale.factor, density.fontScale * textScale.factor),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .then(if (margin == ScreenMargin.NONE) Modifier else Modifier.background(Color.Black))
                .padding(horizontal = margin.horizontal.dp, vertical = margin.vertical.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun FocusRing(
    widthDp: Int,
    color: Int,
) {
    val view = LocalView.current
    DisposableEffect(view, widthDp, color) {
        val root = view.rootView as ViewGroup
        val scale = view.resources.displayMetrics.density
        val ring =
            GradientDrawable().apply {
                setColor(AndroidColor.TRANSPARENT)
                setStroke((widthDp * scale).toInt(), color)
                cornerRadius = 14 * scale
            }
        root.overlay.add(ring)
        val choreographer = Choreographer.getInstance()
        val target = Rect()
        val current = Rect()
        val callback =
            object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    val focused = if (root.hasWindowFocus() && !root.isInTouchMode) root.findFocus() else null
                    target.setEmpty()
                    if (focused != null && focused.isAttachedToWindow) {
                        focused.getFocusedRect(target)
                        root.offsetDescendantRectToMyCoords(focused, target)
                        if (target.width() >= root.width * 0.9f && target.height() >= root.height * 0.8f) {
                            target.setEmpty()
                        }
                    }
                    if (target != current) {
                        current.set(target)
                        ring.bounds = current
                        root.invalidate()
                    }
                    choreographer.postFrameCallback(this)
                }
            }
        choreographer.postFrameCallback(callback)
        onDispose {
            choreographer.removeFrameCallback(callback)
            root.overlay.remove(ring)
        }
    }
}
