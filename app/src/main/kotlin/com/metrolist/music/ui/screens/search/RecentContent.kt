package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.AutoRadioQueueKey
import com.metrolist.music.constants.RecentsMode
import com.metrolist.music.constants.RecentsModeKey
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.playback.queues.YouTubeQueue
import androidx.compose.material3.IconButton
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentContent(
    lazyListState: LazyListState,
    onSearch: (String) -> Unit,
    onFillTextField: (TextFieldValue) -> Unit,
    pureBlack: Boolean,
) {
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val mode by rememberEnumPreference(RecentsModeKey, RecentsMode.SONGS)
    val autoRadioQueue by rememberPreference(AutoRadioQueueKey, defaultValue = true)
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val songs by remember(database) { database.recentlyPlayedSongs() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val searches by remember(database) { database.searchHistory() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val isEmpty = if (mode == RecentsMode.SONGS) songs.isEmpty() else searches.isEmpty()

    LazyColumn(
        state = lazyListState,
        contentPadding = LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom).asPaddingValues(),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "recent_title") {
            Text(
                text =
                    stringResource(
                        if (mode == RecentsMode.SONGS) R.string.recent_songs else R.string.recent_searches,
                    ),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        if (isEmpty) {
            item(key = "recent_empty") {
                Text(
                    text = stringResource(R.string.recent_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        if (mode == RecentsMode.SONGS) {
            items(songs, key = { "recent_song_${it.id}" }) { song ->
                val showMenu = {
                    menuState.show {
                        SongMenu(originalSong = song, onDismiss = menuState::dismiss)
                    }
                }
                SongListItem(
                    song = song,
                    isActive = song.id == mediaMetadata?.id,
                    isPlaying = isPlaying,
                    trailingContent = {
                        IconButton(onClick = showMenu) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                            )
                        }
                    },
                    modifier =
                        Modifier.combinedClickable(
                            onClick = {
                                if (song.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        if (autoRadioQueue && !song.song.isLocal) {
                                            YouTubeQueue.radio(song.toMediaMetadata())
                                        } else {
                                            ListQueue(title = song.song.title, items = listOf(song.toMediaItem()))
                                        },
                                    )
                                }
                            },
                            onLongClick = showMenu,
                        ),
                )
            }
        } else {
            items(searches, key = { "recent_search_${it.query}" }) { history ->
                SuggestionItem(
                    query = history.query,
                    online = false,
                    onClick = { onSearch(history.query) },
                    onDelete = { database.query { delete(history) } },
                    onFillTextField = {
                        onFillTextField(TextFieldValue(history.query, TextRange(history.query.length)))
                    },
                    pureBlack = pureBlack,
                )
            }
        }
    }
}
