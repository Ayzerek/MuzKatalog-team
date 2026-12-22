package kz.student.muzkatalog.ui.player

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

enum class VideoPlace { PLAYER, MINI }

/** Видеоға дайындалған орындар: плеер беті мен мини-плеер өз орнының координатасын жазады. */
class VideoSlots {
    private val bounds = mutableStateMapOf<VideoPlace, Rect>()

    operator fun get(place: VideoPlace): Rect? = bounds[place]

    fun modifier(place: VideoPlace): Modifier = Modifier.onGloballyPositioned { coordinates ->
        val position = coordinates.positionInRoot()
        bounds[place] = Rect(
            position.x, position.y, position.x + coordinates.size.width, position.y + coordinates.size.height
        )
    }
}

/**
 * Жалғыз YouTube плеері барлық беттің үстінде тұрады да, дайын орынға жылжиды. WebView қайта жасалмайды,
 * сондықтан бет ауысқанда ән үзілмейді. YouTube ережесі: видео көрініп тұруы керек, ең кіші өлшемі 200×200.
 */
@Composable
fun VideoHost(video: VideoViewModel, song: FullSong, speed: Float, bounds: Rect?, onEnded: () -> Unit) {
    // Келесі ән ізделіп жатқанда плеер жабылмайды, тек кідіреді
    var lastId by remember { mutableStateOf<String?>(null) }
    val videoId = song.videoId ?: lastId.takeIf { song.status == FullSongStatus.SEARCHING }
    LaunchedEffect(song.status, videoId) {
        lastId = videoId
        if (song.status == FullSongStatus.SEARCHING) video.controller.pause()
    }
    if (videoId == null) return
    if (bounds == null) return
    val density = LocalDensity.current
    YoutubePlayer(
        videoId = videoId,
        speed = speed,
        controller = video.controller,
        onProgress = video::onProgress,
        onEnded = onEnded,
        onError = { video.onVideoError(videoId) },
        modifier = Modifier
            .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
            .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
    )
}
