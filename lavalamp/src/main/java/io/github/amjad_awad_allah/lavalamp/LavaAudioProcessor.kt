package io.github.amjad_awad_allah.lavalamp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import androidx.core.content.ContextCompat

/**
 * A lightweight, high-performance physical audio analysis helper for driving the Lava Lamp component.
 * It monitors the device microphone and splits the incoming sound frequencies into three primary bands:
 * Bass, Midrange, and Treble/Highs, returning smoothed intensities in [0..1] range.
 *
 * [start] does nothing when the `RECORD_AUDIO` permission is missing or the microphone is unavailable; it can be
 * called again later. [onSpectrumUpdated] is invoked on a background thread.
 */
class LavaAudioProcessor(private val context: Context) {

    /** One recording run. The recording thread owns [record] and is the only one to release it. */
    private class Session(val record: AudioRecord) {
        @Volatile var isActive = true
        val analyzer = LavaSpectrumAnalyzer()
    }

    private var session: Session? = null

    // Smooth frequency bands (Bass, Mids, Highs). All bands return to 0 when recording stops.
    @Volatile var bass = 0f
        private set
    @Volatile var mids = 0f
        private set
    @Volatile var highs = 0f
        private set

    @Volatile var overallAmplitude = 0f
        private set

    // Callback for when spectrum bands are updated
    @Volatile var onSpectrumUpdated: ((bass: Float, mids: Float, highs: Float, overall: Float) -> Unit)? = null

    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioEncoding = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioEncoding).coerceAtLeast(1024)

    @Synchronized
    fun start() {
        if (session != null) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        val newSession = Session(openMicrophone() ?: return)
        session = newSession
        Thread({ record(newSession) }, "LavaAudioProcessor-Thread").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        val stopped = session ?: return
        session = null
        stopped.isActive = false
        try {
            // Unblocks a pending read(), so the recording thread ends and releases the microphone.
            // Not waiting for it keeps the calling (usually main) thread free.
            stopped.record.stop()
        } catch (_: IllegalStateException) {
            // The recording thread has already released it
        }
        clearBands()
    }

    /** Returns a recording [AudioRecord], or null if the microphone cannot be used right now. */
    @SuppressLint("MissingPermission") // Checked in start()
    private fun openMicrophone(): AudioRecord? {
        val record = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelConfig, audioEncoding, bufferSize)
        } catch (_: SecurityException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        try {
            if (record.state == AudioRecord.STATE_INITIALIZED) {
                record.startRecording()
                if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) return record
            }
        } catch (_: IllegalStateException) {
            // Fall through to release
        } catch (_: SecurityException) {
            // Fall through to release
        }
        record.release()
        return null
    }

    private fun record(session: Session) {
        // Lower thread priority to reduce contention with UI/render threads.
        try { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) } catch (_: Throwable) {}
        try {
            val buffer = ShortArray(bufferSize)
            while (session.isActive) {
                val read = session.record.read(buffer, 0, buffer.size)
                if (read < 0) break // The microphone was lost; retrying would only spin
                if (read > 0) {
                    session.analyzer.analyze(buffer, read)
                    publish(session)
                }
            }
        } finally {
            session.record.release()
            onSessionEnded(session)
        }
    }

    private fun publish(source: Session) {
        val analyzer = source.analyzer
        synchronized(this) {
            if (session !== source) return
            bass = analyzer.bass
            mids = analyzer.mids
            highs = analyzer.highs
            overallAmplitude = analyzer.overall
        }
        // Outside the lock, so that a slow callback cannot block start() or stop()
        onSpectrumUpdated?.invoke(analyzer.bass, analyzer.mids, analyzer.highs, analyzer.overall)
    }

    @Synchronized
    private fun onSessionEnded(ended: Session) {
        if (session !== ended) return // Regular stop(), or a newer session is already running
        session = null
        clearBands()
    }

    private fun clearBands() {
        bass = 0f
        mids = 0f
        highs = 0f
        overallAmplitude = 0f
    }
}
