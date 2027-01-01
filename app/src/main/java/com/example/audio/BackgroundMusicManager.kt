package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow

enum class MusicTrack(val rawResId: Int?) {
  NONE(null),
  PROOF_SETUP(R.raw.bgm_proof_of_a_hero),
  LIFE_MAIN(R.raw.bgm_life_within_storm),
}

/**
 * Manages bundled background music playback with smooth fade-in / fade-out transitions
 * and Activity lifecycle pause/resume handling.
 */
class BackgroundMusicManager(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private var mediaPlayer: MediaPlayer? = null
  private var fadeJob: Job? = null

  private var currentTrack: MusicTrack = MusicTrack.NONE
  private var currentVolume: Float = 0f
  private var targetVolume: Float = 0f
  private var isPausedByLifecycle: Boolean = false
  private var isFadingOutToStop: Boolean = false

  fun playTrack(
    track: MusicTrack,
    volume: Float,
    fadeInMs: Long = 350L,
    fadeOutOldMs: Long = 450L,
  ) {
    val clampedTarget = volume.coerceIn(0f, 1f)

    if (track == MusicTrack.NONE) {
      fadeJob?.cancel()
      fadeJob = scope.launch {
        fadeOutAndReleaseInternal(fadeOutOldMs)
      }
      return
    }

    if (track == currentTrack && mediaPlayer != null && !isFadingOutToStop) {
      targetVolume = clampedTarget
      if (!isPausedByLifecycle) {
        startIfPaused()
        if ((currentVolume - clampedTarget).let { kotlin.math.abs(it) } > 0.01f) {
          fadeJob?.cancel()
          fadeJob = scope.launch {
            animateVolume(from = currentVolume, to = clampedTarget, durationMs = 250L)
          }
        } else {
          applyVolume(clampedTarget)
        }
      }
      return
    }

    fadeJob?.cancel()
    fadeJob = scope.launch {
      if (mediaPlayer != null) {
        fadeOutAndReleaseInternal(fadeOutOldMs)
      }
      startNewTrack(track, clampedTarget, fadeInMs)
    }
  }

  /**
   * Smoothly fades out the currently playing track until silent, then releases it.
   * Suspends until the fade completes so callers can chain the next screen transition.
   */
  suspend fun fadeOutCurrent(durationMs: Long = 700L) {
    fadeJob?.cancel()
    fadeJob = null
    if (mediaPlayer == null) {
      currentTrack = MusicTrack.NONE
      currentVolume = 0f
      targetVolume = 0f
      isFadingOutToStop = false
      return
    }
    isFadingOutToStop = true
    try {
      fadeOutAndReleaseInternal(durationMs)
    } finally {
      isFadingOutToStop = false
    }
  }

  fun onPause() {
    isPausedByLifecycle = true
    try {
      mediaPlayer?.let { player ->
        if (player.isPlaying) {
          player.pause()
        }
      }
    } catch (_: IllegalStateException) {
      // Ignore transient state errors during teardown.
    }
  }

  fun onResume() {
    isPausedByLifecycle = false
    if (currentTrack != MusicTrack.NONE && !isFadingOutToStop) {
      startIfPaused()
      applyVolume(targetVolume)
    }
  }

  fun release() {
    fadeJob?.cancel()
    fadeJob = null
    scope.cancel()
    releasePlayerImmediate()
    currentTrack = MusicTrack.NONE
    currentVolume = 0f
    targetVolume = 0f
    isFadingOutToStop = false
  }

  private suspend fun startNewTrack(
    track: MusicTrack,
    desiredVolume: Float,
    fadeInMs: Long,
  ) {
    val resId = track.rawResId ?: return
    val player = createPreparedPlayer(resId) ?: return

    mediaPlayer = player
    currentTrack = track
    targetVolume = desiredVolume
    isFadingOutToStop = false

    val initialVolume = if (fadeInMs > 0L && !isPausedByLifecycle) 0f else desiredVolume
    applyVolume(initialVolume)

    if (!isPausedByLifecycle) {
      try {
        player.start()
      } catch (_: IllegalStateException) {
        releasePlayerImmediate()
        currentTrack = MusicTrack.NONE
        return
      }
      if (fadeInMs > 0L) {
        animateVolume(from = 0f, to = desiredVolume, durationMs = fadeInMs)
      }
    }
  }

  private suspend fun fadeOutAndReleaseInternal(durationMs: Long) {
    val player = mediaPlayer ?: run {
      currentTrack = MusicTrack.NONE
      currentVolume = 0f
      targetVolume = 0f
      return
    }
    try {
      if (durationMs > 0L && !isPausedByLifecycle && currentVolume > 0f && player.isPlaying) {
        animateVolume(from = currentVolume, to = 0f, durationMs = durationMs)
      } else {
        applyVolume(0f)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: IllegalStateException) {
      // Fall through to cleanup.
    } finally {
      releasePlayerImmediate()
      currentTrack = MusicTrack.NONE
      currentVolume = 0f
      targetVolume = 0f
    }
  }

  private suspend fun animateVolume(from: Float, to: Float, durationMs: Long) {
    if (durationMs <= 0L) {
      applyVolume(to)
      return
    }
    val steps = 24
    val stepDelayMs = (durationMs / steps).coerceAtLeast(16L)
    val start = from.coerceIn(0f, 1f)
    val end = to.coerceIn(0f, 1f)

    for (i in 1..steps) {
      val t = i.toFloat() / steps.toFloat()
      // Gentle perceptual curve for natural fade-out/in.
      val eased = if (end < start) {
        1f - (1f - t).pow(1.6f)
      } else {
        t.pow(1.4f)
      }
      val nextVol = (start + (end - start) * eased).coerceIn(0f, 1f)
      applyVolume(nextVol)
      if (i < steps) {
        delay(stepDelayMs)
      }
    }
    applyVolume(end)
  }

  private fun createPreparedPlayer(resId: Int): MediaPlayer? {
    return try {
      val afd = appContext.resources.openRawResourceFd(resId) ?: return null
      afd.use { descriptor ->
        MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
          isLooping = true
          prepare()
        }
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun startIfPaused() {
    try {
      mediaPlayer?.let { player ->
        if (!player.isPlaying) {
          player.start()
        }
      }
    } catch (_: IllegalStateException) {
      // Ignore transient state errors.
    }
  }

  private fun applyVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    currentVolume = clamped
    try {
      mediaPlayer?.setVolume(clamped, clamped)
    } catch (_: IllegalStateException) {
      // Ignore transient state errors.
    }
  }

  private fun releasePlayerImmediate() {
    val player = mediaPlayer
    mediaPlayer = null
    if (player != null) {
      try {
        if (player.isPlaying) {
          player.stop()
        }
      } catch (_: IllegalStateException) {
        // Ignore stop errors on unstarted/released players.
      }
      try {
        player.release()
      } catch (_: Exception) {
        // Ignore release errors.
      }
    }
  }
}
