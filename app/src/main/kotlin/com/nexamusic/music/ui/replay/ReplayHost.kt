/**
 * Host screen mounting BitChord's exact Replay experience (ReplayScreen + ReplayStories +
 * ReplayShareSheet) backed by Pika Music's on-device ListeningStats + legacy song.db history.
 */
package com.nexamusic.music.ui.replay

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.nexamusic.music.LocalDatabase
import com.nexamusic.music.LocalPlayerConnection
import com.nexamusic.music.data.stats.ListeningStats
import com.nexamusic.music.playback.queues.YouTubeQueue
import com.music.innertube.models.WatchEndpoint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplayHostScreen(
    navController: NavController,
    startInStory: Boolean = false,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current.get()
    val playerConnection = LocalPlayerConnection.current

    LaunchedEffect(Unit) {
        ListeningStats.init(context, database)
    }

    val (state, onPeriodChange) = rememberReplayState(active = true, pageOpen = true)
    var storyPage by rememberSaveable {
        mutableStateOf<ReplayStoryPage?>(if (startInStory) ReplayStoryPage.INTRO else null)
    }
    var sharePage by rememberSaveable { mutableStateOf<ReplayStoryPage?>(null) }

    BackHandler(enabled = sharePage != null) { sharePage = null }
    BackHandler(enabled = storyPage != null && sharePage == null) { storyPage = null }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ReplayScreen(
            state = state,
            holder = "Pika Music",
            onPeriodChange = onPeriodChange,
            onOpenStory = { page -> storyPage = page },
            onPlaySong = { song ->
                playerConnection?.playQueue(
                    YouTubeQueue(WatchEndpoint(videoId = song.videoId)),
                )
            },
            onOpenArtist = { id, _ ->
                if (!id.isNullOrBlank()) navController.navigate("artist/$id")
            },
            onOpenAlbum = { id, _, _, _ ->
                if (!id.isNullOrBlank()) navController.navigate("album/$id")
            },
            onShare = { sharePage = ReplayStoryPage.SUMMARY },
            contentPadding = PaddingValues(top = statusTop + 56.dp, bottom = navBottom + 24.dp),
            landingPage = ReplayStoryPage.INTRO,
        )

        // Subtle back button on the Replay hub page.
        if (storyPage == null) {
            IconButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = statusTop + 4.dp, start = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
        }

        // Full-screen BitChord 9:16 Replay Story overlay.
        val summary = state.summary
        val activeStory = storyPage
        if (activeStory != null && summary != null && !summary.isEmpty) {
            ReplayStories(
                summary = summary,
                start = activeStory,
                onClose = { storyPage = null },
                onShare = { page -> sharePage = page },
                paused = sharePage != null,
            )
        }

        // BitChord Share Poster Sheet.
        val activeShare = sharePage
        if (activeShare != null && summary != null && !summary.isEmpty) {
            ModalBottomSheet(
                onDismissRequest = { sharePage = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                ReplayShareSheet(
                    summary = summary,
                    holder = "Pika Music",
                    memberSince = state.memberSince,
                    page = activeShare,
                    onDismiss = { sharePage = null },
                )
            }
        }
    }
}
