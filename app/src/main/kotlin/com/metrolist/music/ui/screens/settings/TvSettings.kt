package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.metrolist.music.BuildConfig
import com.metrolist.music.ui.component.UpdateDialog
import com.metrolist.music.utils.AppRelease
import com.metrolist.music.utils.AppUpdate
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.FocusRingColor
import com.metrolist.music.constants.FocusRingColorKey
import com.metrolist.music.constants.FocusRingSize
import com.metrolist.music.constants.FocusRingSizeKey
import com.metrolist.music.constants.KeepScreenOnKey
import com.metrolist.music.constants.RecentsMode
import com.metrolist.music.constants.RecentsModeKey
import com.metrolist.music.constants.ScreenMargin
import com.metrolist.music.constants.ScreenMarginKey
import com.metrolist.music.constants.SearchAutoKeyboardKey
import com.metrolist.music.constants.TextScale
import com.metrolist.music.constants.TextScaleKey
import com.metrolist.music.constants.TvMode
import com.metrolist.music.constants.TvModeKey
import com.metrolist.music.constants.UiScale
import com.metrolist.music.constants.UiScaleKey
import com.metrolist.music.ui.component.EnumDialog
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvSettings(navController: NavController) {
    val (recents, onRecentsChange) = rememberEnumPreference(RecentsModeKey, RecentsMode.SONGS)
    val (autoKeyboard, onAutoKeyboardChange) = rememberPreference(SearchAutoKeyboardKey, defaultValue = false)
    val (tvMode, onTvModeChange) = rememberEnumPreference(TvModeKey, TvMode.AUTO)
    val (ringSize, onRingSizeChange) = rememberEnumPreference(FocusRingSizeKey, FocusRingSize.NORMAL)
    val (ringColor, onRingColorChange) = rememberEnumPreference(FocusRingColorKey, FocusRingColor.WHITE)
    val (uiScale, onUiScaleChange) = rememberEnumPreference(UiScaleKey, UiScale.NORMAL)
    val (textScale, onTextScaleChange) = rememberEnumPreference(TextScaleKey, TextScale.NORMAL)
    val (margin, onMarginChange) = rememberEnumPreference(ScreenMarginKey, ScreenMargin.NONE)
    val (keepScreenOn, onKeepScreenOnChange) = rememberPreference(KeepScreenOnKey, defaultValue = false)

    Column(
        Modifier
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
            ),
        )

        Material3SettingsGroup(
            title = stringResource(R.string.search),
            items =
                listOf(
                    choiceItem(R.string.recents_setting, recents, RecentsMode.entries, { recentsLabel(it) }, onRecentsChange),
                    switchItem(R.string.search_auto_keyboard, autoKeyboard, onAutoKeyboardChange),
                ),
        )

        Spacer(Modifier.height(16.dp))

        Material3SettingsGroup(
            title = stringResource(R.string.tv_group),
            items =
                listOf(
                    choiceItem(R.string.tv_mode, tvMode, TvMode.entries, { tvModeLabel(it) }, onTvModeChange),
                    choiceItem(R.string.focus_ring_size, ringSize, FocusRingSize.entries, { ringSizeLabel(it) }, onRingSizeChange),
                    choiceItem(R.string.focus_ring_color, ringColor, FocusRingColor.entries, { ringColorLabel(it) }, onRingColorChange),
                    choiceItem(R.string.screen_margin, margin, ScreenMargin.entries, { marginLabel(it) }, onMarginChange),
                    switchItem(R.string.keep_screen_on_tv, keepScreenOn, onKeepScreenOnChange),
                ),
        )

        Spacer(Modifier.height(16.dp))

        Material3SettingsGroup(
            title = stringResource(R.string.accessibility_group),
            items =
                listOf(
                    choiceItem(R.string.ui_scale, uiScale, UiScale.entries, { "${(it.factor * 100).toInt()} %" }, onUiScaleChange),
                    choiceItem(R.string.text_scale, textScale, TextScale.entries, { "${(it.factor * 100).toInt()} %" }, onTextScaleChange),
                ),
        )

        Spacer(Modifier.height(16.dp))

        UpdateSection()

        Text(
            text = stringResource(R.string.tv_remote_help),
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }

    TopAppBar(
        title = { Text(stringResource(R.string.tv_settings_title)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        },
    )
}

@Composable
private fun UpdateSection() {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<Int?>(null) }
    var release by remember { mutableStateOf<AppRelease?>(null) }

    release?.let { UpdateDialog(it) { release = null } }

    val description =
        status?.let { stringResource(it) }
            ?: stringResource(R.string.update_installed, BuildConfig.BUILD_NUMBER)

    Material3SettingsGroup(
        title = stringResource(R.string.update_group),
        items =
            listOf(
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.update_check)) },
                    description = { Text(description) },
                    onClick = {
                        status = R.string.update_checking
                        scope.launch {
                            AppUpdate
                                .findUpdate()
                                .onSuccess {
                                    release = it
                                    status = if (it == null) R.string.update_none else null
                                }.onFailure { status = R.string.update_failed }
                        }
                    },
                ),
            ),
    )
}

@Composable
private fun <T> choiceItem(
    titleRes: Int,
    current: T,
    values: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
): Material3SettingsItem {
    var showDialog by remember(titleRes) { mutableStateOf(false) }
    val title = stringResource(titleRes)
    if (showDialog) {
        EnumDialog(
            onDismiss = { showDialog = false },
            onSelect = {
                onSelect(it)
                showDialog = false
            },
            title = title,
            current = current,
            values = values,
            valueText = label,
        )
    }
    val currentLabel = label(current)
    return Material3SettingsItem(
        title = { Text(title) },
        description = { Text(currentLabel) },
        onClick = { showDialog = true },
    )
}

@Composable
private fun switchItem(
    titleRes: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
): Material3SettingsItem {
    val title = stringResource(titleRes)
    return Material3SettingsItem(
        title = { Text(title) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        onClick = { onChange(!checked) },
    )
}

@Composable
private fun recentsLabel(value: RecentsMode) =
    stringResource(if (value == RecentsMode.SONGS) R.string.recent_songs else R.string.recent_searches)

@Composable
private fun tvModeLabel(value: TvMode) =
    stringResource(
        when (value) {
            TvMode.AUTO -> R.string.option_auto
            TvMode.ON -> R.string.option_on
            TvMode.OFF -> R.string.option_off
        },
    )

@Composable
private fun ringSizeLabel(value: FocusRingSize) =
    stringResource(
        when (value) {
            FocusRingSize.OFF -> R.string.option_off
            FocusRingSize.NORMAL -> R.string.option_normal
            FocusRingSize.THICK -> R.string.option_thick
        },
    )

@Composable
private fun ringColorLabel(value: FocusRingColor) =
    stringResource(
        when (value) {
            FocusRingColor.WHITE -> R.string.color_white
            FocusRingColor.YELLOW -> R.string.color_yellow
            FocusRingColor.BLUE -> R.string.color_blue
        },
    )

@Composable
private fun marginLabel(value: ScreenMargin) =
    stringResource(
        when (value) {
            ScreenMargin.NONE -> R.string.option_none
            ScreenMargin.SMALL -> R.string.option_small
            ScreenMargin.LARGE -> R.string.option_large
        },
    )
