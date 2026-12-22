package kz.student.muzkatalog.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toClockText
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/**
 * Экранның төменгі жағындағы мини-плеер.
 * Басса – толық экранды плеер ашылады.
 */
@Composable
fun MiniPlayer(
    state: PlayerState,
    onTogglePause: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    onNext: () -> Unit,
    /** YouTube видеосы тұратын орын. */
    videoSlot: Modifier,
    modifier: Modifier = Modifier
) {
    val track = state.track ?: return
    val ink = MaterialTheme.colorScheme.onSurface
    if (state.isVideo && !state.hasError) {
        MiniVideoPlayer(state, track, onTogglePause, onClose, onOpen, onNext, videoSlot, modifier)
        return
    }

    Surface(
        onClick = onOpen,
        shape = Radius.panel,
        color = Color.Transparent,
        contentColor = ink,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .heightIn(min = Spacing.miniPlayerHeight)
                    .padding(start = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                Vinyl(track.artworkUrl, track.name, spinning = state.isPlaying, modifier = Modifier.size(Spacing.artworkRow))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.statusText(),
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PlayPauseButton(state, onTogglePause)
                IconButton(onClick = onNext, enabled = state.hasNext) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.player_next))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.player_close))
                }
            }
            LinearProgressIndicator(
                progress = { state.progress },
                // Екі шеті дөңгелек, сондықтан сызық ішке шегінеді
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl),
                color = ink,
                trackColor = ink.copy(alpha = 0.25f),
                drawStopIndicator = {}
            )
        }
    }
}

/** YouTube-тағы ән: сол жақта видео (YouTube ережесі бойынша 200 dp-ден кем емес), оң жақта басқару. */
@Composable
private fun MiniVideoPlayer(
    state: PlayerState,
    track: Track,
    onTogglePause: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    onNext: () -> Unit,
    videoSlot: Modifier,
    modifier: Modifier
) {
    Row(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .size(Spacing.miniVideo)
                .then(videoSlot)
        ) {
            // Видео дайын болғанша мұқабасы тұрады
            Artwork(track.artworkUrl, Modifier.fillMaxSize(), Radius.none, track.name)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .height(Spacing.miniVideo)
                .clickable(onClickLabel = stringResource(R.string.player_open), onClick = onOpen)
                .padding(start = Spacing.m, bottom = Spacing.s)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onOpen) {
                    Icon(Icons.Outlined.OpenInFull, contentDescription = stringResource(R.string.player_open))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.player_close))
                }
            }
            Text(track.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = track.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.weight(1f))
            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = Spacing.m),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                drawStopIndicator = {}
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayPauseButton(state, onTogglePause)
                IconButton(onClick = onNext, enabled = state.hasNext) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.player_next))
                }
            }
        }
    }
}

@Composable
private fun PlayPauseButton(state: PlayerState, onClick: () -> Unit) {
    Box(Modifier.size(Spacing.iconLarge), contentAlignment = Alignment.Center) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(Spacing.previewRing),
                color = MaterialTheme.colorScheme.onSurface,
                strokeWidth = Spacing.ringStroke
            )
        } else {
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play)
                )
            }
        }
    }
}

@Composable
private fun PlayerState.statusText(): String = when {
    isVideo -> stringResource(R.string.player_full_failed)
    hasError -> stringResource(if (track?.isFullTrack == true) R.string.library_play_error else R.string.player_error)
    isLoading -> stringResource(if (track?.isFullTrack == true) R.string.loading else R.string.player_loading)
    else -> stringResource(
        if (track?.isFullTrack == true) R.string.player_time_full else R.string.player_time,
        positionMs.toClockText(),
        durationMs.toClockText()
    )
}
