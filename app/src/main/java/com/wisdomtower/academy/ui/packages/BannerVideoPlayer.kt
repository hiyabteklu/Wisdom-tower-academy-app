package com.wisdomtower.academy.ui.packages

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.wisdomtower.academy.data.content.HomeBannerRepository
import com.wisdomtower.academy.ui.theme.LocalReduceMotion
import java.io.File

/**
 * Lightweight, zero-dependency looping muted banner video player backed by [TextureView] + [MediaPlayer].
 *
 * - Uses [TextureView] (not SurfaceView) so rounded card corners and LazyColumn scrolling clip cleanly.
 * - Keeps the bundled Academy fallback picture behind the texture until the first video frame renders
 *   (and as a graceful fallback if playback ever fails).
 * - Center-crops any video aspect ratio via [TextureView.setTransform] so there are no black bars or stretching.
 * - Pauses on lifecycle `ON_PAUSE`, resumes on `ON_RESUME`, and releases the decoder on dispose.
 * - Respects [LocalReduceMotion]: displays the first frame statically without looping.
 */
@Composable
fun BannerVideoPlayer(
    videoSource: Any,
    modifier: Modifier = Modifier,
    fallbackImage: Any = HomeBannerRepository.BUNDLED_FALLBACK
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion = LocalReduceMotion.current

    Box(modifier = modifier) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(fallbackImage)
                .crossfade(false)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        key(videoSource, reduceMotion) {
            var firstFrameReady by remember { mutableStateOf(false) }
            val controller = remember {
                BannerVideoController(
                    appContext = context.applicationContext,
                    source = videoSource,
                    reduceMotion = reduceMotion,
                    onFirstFrame = { firstFrameReady = true }
                )
            }

            DisposableEffect(lifecycleOwner, controller) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> controller.setResumed(true)
                        Lifecycle.Event.ON_PAUSE -> controller.setResumed(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    controller.release()
                }
            }

            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = false
                        alpha = 0f
                        surfaceTextureListener = controller.listener(this)
                    }
                },
                update = { view ->
                    view.alpha = if (firstFrameReady) 1f else 0f
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private class BannerVideoController(
    private val appContext: Context,
    private val source: Any,
    private val reduceMotion: Boolean,
    private val onFirstFrame: () -> Unit
) {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    private var resumed = true
    private var released = false
    private var firstFrameNotified = false
    private var videoWidth = 0
    private var videoHeight = 0

    private fun markFirstFrame(textureView: TextureView) {
        if (firstFrameNotified || released) return
        firstFrameNotified = true
        textureView.post {
            if (!released) {
                textureView.alpha = 1f
                onFirstFrame()
            }
        }
    }

    fun setResumed(isResumed: Boolean) {
        resumed = isResumed
        val mp = mediaPlayer ?: return
        if (!prepared || released) return
        runCatching {
            if (isResumed && !reduceMotion) {
                if (!mp.isPlaying) mp.start()
            } else {
                if (mp.isPlaying) mp.pause()
            }
        }
    }

    fun listener(textureView: TextureView): TextureView.SurfaceTextureListener =
        object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                startPlayback(textureView, st)
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                applyCenterCrop(textureView)
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                release()
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {
                if (prepared) markFirstFrame(textureView)
            }
        }

    private fun startPlayback(textureView: TextureView, st: SurfaceTexture) {
        release()
        released = false
        firstFrameNotified = false
        val newSurface = Surface(st)
        surface = newSurface

        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            when (source) {
                is File -> mp.setDataSource(source.absolutePath)
                is Uri -> mp.setDataSource(appContext, source)
                is String -> mp.setDataSource(source)
                else -> {
                    release()
                    return
                }
            }
            mp.setSurface(newSurface)
            mp.isLooping = !reduceMotion
            mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoWidth = w
                    videoHeight = h
                    applyCenterCrop(textureView)
                }
            }
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    markFirstFrame(textureView)
                }
                false
            }
            mp.setOnPreparedListener { readyPlayer ->
                if (released) {
                    release()
                    return@setOnPreparedListener
                }
                prepared = true
                if (readyPlayer.videoWidth > 0 && readyPlayer.videoHeight > 0) {
                    videoWidth = readyPlayer.videoWidth
                    videoHeight = readyPlayer.videoHeight
                    applyCenterCrop(textureView)
                }
                if (reduceMotion) {
                    runCatching { readyPlayer.seekTo(1) }
                    markFirstFrame(textureView)
                } else if (resumed) {
                    runCatching { readyPlayer.start() }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                release()
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            release()
        }
    }

    private fun applyCenterCrop(view: TextureView) {
        val viewWidth = view.width
        val viewHeight = view.height
        if (videoWidth <= 0 || videoHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) return

        val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        view.setTransform(matrix)
    }

    fun release() {
        released = true
        prepared = false
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.setOnPreparedListener(null) }
            runCatching { mp.setOnVideoSizeChangedListener(null) }
            runCatching { mp.setOnInfoListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        val oldSurface = surface
        surface = null
        if (oldSurface != null) {
            runCatching { oldSurface.release() }
        }
    }
}
