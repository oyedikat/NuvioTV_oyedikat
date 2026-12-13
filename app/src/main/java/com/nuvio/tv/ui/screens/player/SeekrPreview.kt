package com.nuvio.tv.ui.screens.player

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.core.seekr.SeekrClient
import com.nuvio.tv.core.seekr.SeekrStore
import com.nuvio.tv.core.seekr.SeekrTrack
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val THUMB_WIDTH = 240.dp
private val THUMB_HEIGHT = 135.dp
private val THUMB_GAP = 14.dp

/**
 * Seekr scene thumbnail floating above the seek bar while the user scrubs. Draws
 * nothing without a Seekr key, for titles Seekr does not know, or when not scrubbing.
 */
@Composable
internal fun SeekrPreviewOverlay(
    viewModel: PlayerViewModel,
    durationMs: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    remember(context) { SeekrStore.ensureLoaded(context) }
    val apiKey by SeekrStore.apiKey.collectAsState()
    val key = apiKey ?: return

    val scrub by remember(viewModel) {
        viewModel.uiState
            .map { Triple(it.pendingPreviewSeekPosition, it.currentSeason, it.currentEpisode) }
            .distinctUntilChanged()
    }.collectAsState(initial = Triple(null, null, null))
    val (previewMs, season, episode) = scrub
    val contentId = viewModel.controller.contentId

    // Seekr wants the duration; a coarse bucket keeps one lookup per title.
    val durationBucket = durationMs / 10_000L
    var track by remember(contentId, season, episode) { mutableStateOf<SeekrTrack?>(null) }
    LaunchedEffect(key, contentId, season, episode, durationBucket) {
        if (contentId == null || durationMs <= 0) return@LaunchedEffect
        track = SeekrClient.loadTrack(key, contentId, season, episode, durationMs)
    }

    var thumb by remember(track) { mutableStateOf<Bitmap?>(null) }
    val cue = previewMs?.let { track?.cueAt(it) }
    LaunchedEffect(cue) {
        if (cue != null) SeekrClient.thumbnail(cue)?.let { thumb = it }
    }

    val position = previewMs ?: return
    val image = thumb ?: return
    if (durationMs <= 0) return
    val fraction = (position.toFloat() / durationMs).coerceIn(0f, 1f)
    val imageBitmap = remember(image) { image.asImageBitmap() }

    BoxWithConstraints(modifier = modifier) {
        val x = (maxWidth * fraction - THUMB_WIDTH / 2).coerceIn(0.dp, (maxWidth - THUMB_WIDTH).coerceAtLeast(0.dp))
        Box(
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(x = x, y = -(THUMB_HEIGHT + THUMB_GAP))
                .size(THUMB_WIDTH, THUMB_HEIGHT)
                .clip(RoundedCornerShape(10.dp))
                .border(2.dp, NuvioTheme.colors.Secondary, RoundedCornerShape(10.dp))
                .background(Color.Black)
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(THUMB_WIDTH, THUMB_HEIGHT)
            )
            Text(
                text = formatTime(position),
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
