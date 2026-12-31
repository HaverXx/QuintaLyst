package com.metrolist.music.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R
import com.metrolist.music.utils.AppRelease
import com.metrolist.music.utils.AppUpdate
import kotlinx.coroutines.launch

@Composable
fun UpdatePrompt() {
    var release by remember { mutableStateOf<AppRelease?>(null) }
    var dismissed by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!dismissed) release = AppUpdate.findUpdate().getOrNull()
    }

    release?.let {
        UpdateDialog(it) {
            dismissed = true
            release = null
        }
    }
}

@Composable
fun UpdateDialog(
    release: AppRelease,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Int?>(null) }
    var failed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_title)) },
        text = {
            Text(
                when {
                    failed -> stringResource(R.string.update_failed)
                    progress != null -> stringResource(R.string.update_downloading, progress ?: 0)
                    else -> stringResource(R.string.update_message, release.build)
                },
            )
        },
        confirmButton = {
            TextButton(
                enabled = progress == null,
                onClick = {
                    failed = false
                    progress = 0
                    scope.launch {
                        AppUpdate
                            .download(context, release) { progress = it }
                            .mapCatching { AppUpdate.install(context, it) }
                            .onFailure { failed = true }
                        progress = null
                    }
                },
            ) {
                Text(stringResource(R.string.update_now))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_later))
            }
        },
    )
}
