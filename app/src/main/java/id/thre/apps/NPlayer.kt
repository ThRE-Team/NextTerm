/*
 * NextTerm - Integrated Media Player Component (Audio & Video)
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.apps

import android.media.MediaPlayer
import android.os.Build
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import id.thre.ui.NextCard
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private val SUPPORTED_AUDIO_EXTS = setOf(
    "mp3", "ogg", "wav", "flac", "m4a", "aac", "opus", "oga", "amr", "mid", "midi"
)

private val SUPPORTED_VIDEO_EXTS = setOf(
    "mp4", "mkv", "webm", "3gp", "m4v", "avi", "mov", "ts"
)

fun isSupportedAudioFile(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
    return ext in SUPPORTED_AUDIO_EXTS
}

fun isSupportedVideoFile(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
    return ext in SUPPORTED_VIDEO_EXTS
}

fun isSupportedMediaFile(fileName: String): Boolean {
    return isSupportedAudioFile(fileName) || isSupportedVideoFile(fileName)
}

private fun naturalMediaSortKey(name: String): List<Comparable<*>> {
    val result = mutableListOf<Comparable<*>>()
    var i = 0
    val lower = name.lowercase(Locale.US)
    while (i < lower.length) {
        if (lower[i].isDigit()) {
            val start = i
            while (i < lower.length && lower[i].isDigit()) i++
            result.add(lower.substring(start, i).toLongOrNull() ?: 0L)
        } else {
            val start = i
            while (i < lower.length && !lower[i].isDigit()) i++
            result.add(lower.substring(start, i))
        }
    }
    return result
}

private val NaturalMediaComparator = Comparator<File> { a, b ->
    val ka = naturalMediaSortKey(a.name)
    val kb = naturalMediaSortKey(b.name)
    val limit = minOf(ka.size, kb.size)
    for (idx in 0 until limit) {
        val va = ka[idx]
        val vb = kb[idx]
        val cmp = when {
            va is Long && vb is Long -> va.compareTo(vb)
            va is String && vb is String -> va.compareTo(vb)
            va is Long -> -1
            else -> 1
        }
        if (cmp != 0) return@Comparator cmp
    }
    ka.size.compareTo(kb.size)
}

class NextMediaController {
    private var mediaPlayer: MediaPlayer? = null
    private var surfaceHolder: SurfaceHolder? = null

    var playlist by mutableStateOf<List<File>>(emptyList())
        private set
    var currentIndex by mutableIntStateOf(-1)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var positionMs by mutableIntStateOf(0)
        private set
    var isCurrentVideo by mutableStateOf(false)
        private set
    var videoWidth by mutableIntStateOf(0)
        private set
    var videoHeight by mutableIntStateOf(0)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    val isVisible: Boolean
        get() = playlist.isNotEmpty() && currentIndex in playlist.indices

    val currentTrack: File?
        get() = playlist.getOrNull(currentIndex)

    fun attachSurfaceHolder(holder: SurfaceHolder?) {
        surfaceHolder = holder
        val mp = mediaPlayer ?: return
        try {
            mp.setDisplay(holder)
            if (holder != null && isCurrentVideo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val cur = runCatching { mp.currentPosition }.getOrDefault(positionMs)
                if (cur > 0) {
                    mp.seekTo(cur.toLong(), MediaPlayer.SEEK_CLOSEST)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun playFromTarget(targetPath: String) {
        val normalized = if (targetPath.startsWith("/sdcard/")) {
            "/storage/emulated/0/" + targetPath.removePrefix("/sdcard/")
        } else {
            targetPath
        }
        val targetFile = File(normalized)
        val parentDir = targetFile.parentFile ?: return
        val mediaFiles = parentDir.listFiles()
            ?.filter { it.isFile && isSupportedMediaFile(it.name) }
            ?.sortedWith(NaturalMediaComparator)
            .orEmpty()

        if (mediaFiles.isEmpty()) return
        val startIdx = mediaFiles.indexOfFirst { it.absolutePath == targetFile.absolutePath }
            .takeIf { it >= 0 } ?: 0

        playlist = mediaFiles
        playTrackAt(startIdx)
    }

    fun playTrackAt(index: Int) {
        if (index !in playlist.indices) {
            stopAndClose()
            return
        }
        currentIndex = index
        errorMessage = null
        videoWidth = 0
        videoHeight = 0
        val file = playlist[index]
        val videoMode = isSupportedVideoFile(file.name)
        isCurrentVideo = videoMode

        try {
            val mp = mediaPlayer ?: MediaPlayer().also { mediaPlayer = it }
            mp.reset()
            if (videoMode) {
                surfaceHolder?.let { mp.setDisplay(it) }
            } else {
                mp.setDisplay(null)
            }
            mp.setOnVideoSizeChangedListener { _, width, height ->
                if (width > 0 && height > 0) {
                    videoWidth = width
                    videoHeight = height
                }
            }
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { player ->
                durationMs = player.duration.coerceAtLeast(0)
                positionMs = 0
                if (player.videoWidth > 0 && player.videoHeight > 0) {
                    videoWidth = player.videoWidth
                    videoHeight = player.videoHeight
                }
                player.start()
                isPlaying = true
            }
            mp.setOnCompletionListener {
                val nextIdx = currentIndex + 1
                if (nextIdx < playlist.size) {
                    playTrackAt(nextIdx)
                } else {
                    isPlaying = false
                    positionMs = durationMs
                }
            }
            mp.setOnErrorListener { _, what, extra ->
                errorMessage = "Media error ($what/$extra)"
                isPlaying = false
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            errorMessage = e.message ?: "Failed to play ${file.name}"
            isPlaying = false
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                if (isCurrentVideo) {
                    surfaceHolder?.let { mp.setDisplay(it) }
                }
                mp.start()
                isPlaying = true
            }
        } catch (_: Exception) {
        }
    }

    fun playNext() {
        if (currentIndex + 1 < playlist.size) {
            playTrackAt(currentIndex + 1)
        }
    }

    fun playPrevious() {
        val mp = mediaPlayer
        if (mp != null && positionMs > 3000) {
            seekTo(0)
        } else if (currentIndex - 1 >= 0) {
            playTrackAt(currentIndex - 1)
        }
    }

    fun seekTo(ms: Int) {
        val mp = mediaPlayer ?: return
        try {
            val clamped = ms.coerceIn(0, durationMs.coerceAtLeast(0))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(clamped.toLong(), MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(clamped)
            }
            positionMs = clamped
        } catch (_: Exception) {
        }
    }

    fun syncProgress() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                positionMs = mp.currentPosition.coerceAtLeast(0)
            }
        } catch (_: Exception) {
        }
    }

    fun stopAndClose() {
        try {
            mediaPlayer?.setDisplay(null)
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        surfaceHolder = null
        isPlaying = false
        isCurrentVideo = false
        videoWidth = 0
        videoHeight = 0
        durationMs = 0
        positionMs = 0
        currentIndex = -1
        playlist = emptyList()
        errorMessage = null
    }
}

private fun formatMediaDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

@Composable
fun NextTabMiniMediaControl(
    controller: NextMediaController,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onStop: () -> Unit,
    border: BorderStroke,
    containerColor: Color,
    accentMagenta: Color = Color(0xFFD946EF),
    accentMint: Color = Color(0xFF4CE0B3),
    accentRed: Color = Color(0xFFF01E1E),
    modifier: Modifier = Modifier
) {
    if (!controller.isVisible) return

    Surface(
        shape = CircleShape,
        border = border,
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = if (isExpanded) "Hide Player" else "Show Player",
                    tint = accentMagenta,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = { controller.togglePlayPause() },
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = if (controller.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (controller.isPlaying) "Pause" else "Play",
                    tint = accentMint,
                    modifier = Modifier.size(17.dp)
                )
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop",
                    tint = accentRed,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun NextExpandedMediaPlayer(
    controller: NextMediaController,
    isExpanded: Boolean,
    cardBorder: BorderStroke?,
    menuBorder: BorderStroke,
    containerColor: Color,
    menuBgColor: Color,
    accentMagenta: Color = Color(0xFFD946EF),
    accentMint: Color = Color(0xFF4CE0B3),
    accentBlue: Color = Color(0xFF6EA8FF),
    accentRed: Color = Color(0xFFF01E1E),
    textLight: Color = Color(0xFFE6EDF7),
    textMuted: Color = Color(0xFFC8CDD5),
    modifier: Modifier = Modifier
) {
    if (!controller.isVisible) return

    var showPlaylistMenu by remember { mutableStateOf(false) }
    var isSeeking by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(controller.isPlaying, controller.currentIndex) {
        while (controller.isPlaying) {
            controller.syncProgress()
            delay(300L)
        }
    }

    LaunchedEffect(controller.positionMs, isSeeking) {
        if (!isSeeking) {
            sliderPosition = controller.positionMs.toFloat()
        }
    }

    val visibilityModifier = if (isExpanded) {
        modifier.fillMaxWidth()
    } else {
        Modifier
            .size(1.dp)
            .alpha(0f)
    }

    NextCard(
        cornerRadius = 18.dp,
        border = cardBorder,
        containerColor = containerColor,
        contentColor = textLight,
        modifier = visibilityModifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (controller.isCurrentVideo) {
                val videoRatio = if (controller.videoWidth > 0 && controller.videoHeight > 0) {
                    (controller.videoWidth.toFloat() / controller.videoHeight.toFloat())
                        .coerceIn(0.4f, 2.5f)
                } else {
                    16f / 9f
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceView(ctx).apply {
                                holder.addCallback(object : SurfaceHolder.Callback {
                                    override fun surfaceCreated(holder: SurfaceHolder) {
                                        controller.attachSurfaceHolder(holder)
                                    }

                                    override fun surfaceChanged(
                                        holder: SurfaceHolder,
                                        format: Int,
                                        width: Int,
                                        height: Int
                                    ) {
                                        controller.attachSurfaceHolder(holder)
                                    }

                                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                                        controller.attachSurfaceHolder(null)
                                    }
                                })
                            }
                        },
                        update = { view ->
                            view.visibility = if (isExpanded) View.VISIBLE else View.INVISIBLE
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(videoRatio)
                    )
                }
            }

            val trackName = controller.currentTrack?.name.orEmpty()
            val maxDuration = controller.durationMs.coerceAtLeast(1).toFloat()
            val displayPosMs = if (isSeeking) sliderPosition.toInt() else controller.positionMs

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (controller.isCurrentVideo) Icons.Filled.Movie else Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = accentMagenta,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackName,
                        color = textLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = controller.errorMessage
                            ?: "${controller.currentIndex + 1}/${controller.playlist.size} • ${formatMediaDuration(displayPosMs)} / ${formatMediaDuration(controller.durationMs)}",
                        color = if (controller.errorMessage != null) accentRed else textMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { controller.playPrevious() },
                    enabled = controller.currentIndex > 0 || controller.positionMs > 3000,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = textLight,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = { controller.togglePlayPause() },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (controller.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (controller.isPlaying) "Pause" else "Play",
                        tint = accentMint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { controller.playNext() },
                    enabled = controller.currentIndex + 1 < controller.playlist.size,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = textLight,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showPlaylistMenu = true },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Playlist",
                            tint = accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showPlaylistMenu,
                        onDismissRequest = { showPlaylistMenu = false },
                        shape = RoundedCornerShape(14.dp),
                        border = menuBorder,
                        containerColor = menuBgColor,
                        modifier = Modifier.widthIn(min = 180.dp, max = 260.dp)
                    ) {
                        controller.playlist.forEachIndexed { idx, file ->
                            val isCurrent = idx == controller.currentIndex
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${idx + 1}. ${file.name}",
                                        color = if (isCurrent) accentMint else textLight,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    showPlaylistMenu = false
                                    controller.playTrackAt(idx)
                                }
                            )
                        }
                    }
                }
            }

            Slider(
                value = sliderPosition.coerceIn(0f, maxDuration),
                onValueChange = { newValue ->
                    isSeeking = true
                    sliderPosition = newValue
                },
                onValueChangeFinished = {
                    controller.seekTo(sliderPosition.toInt())
                    isSeeking = false
                },
                valueRange = 0f..maxDuration,
                enabled = controller.durationMs > 0,
                colors = SliderDefaults.colors(
                    thumbColor = accentMagenta,
                    activeTrackColor = accentMagenta,
                    inactiveTrackColor = textMuted.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            )
        }
    }
}
