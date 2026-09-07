package io.github.amjad_awad_allah.lavalamp

import android.content.Context

/**
 * A lightweight, high-performance physical audio analysis helper for driving the Lava Lamp component.
 * It monitors the device microphone and splits the incoming sound frequencies into three primary bands:
 * Bass, Midrange, and Treble/Highs, returning smoothed intensities in [0..1] range.
 */
class LavaAudioProcessor(private val context: Context) {
    private var audioRecord: android.media.AudioRecord? = null
    @Volatile private var isRecording = false
    private var recordingThread: Thread? = null
    
    // Smooth frequency bands (Bass, Mids, Highs)
    var bass = 0f
        private set
    var mids = 0f
        private set
    var highs = 0f
        private set
    
    var overallAmplitude = 0f
        private set
    
    // Callback for when spectrum bands are updated
    var onSpectrumUpdated: ((bass: Float, mids: Float, highs: Float, overall: Float) -> Unit)? = null

    private val sampleRate = 44100
    private val channelConfig = android.media.AudioFormat.CHANNEL_IN_MONO
    private val audioEncoding = android.media.AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = android.media.AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioEncoding).coerceAtLeast(1024)

    // Low-pass state
    private var lpBass = 0f
    // Band-pass states
    private var bpMidPrev = 0f
    // High-pass state
    private var hpTreblePrev = 0f
    private var hpTreblePrevX = 0f

    @Synchronized
    fun start() {
        if (isRecording) return
        
        // Double-check permission
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return
        }

        try {
            audioRecord = android.media.AudioRecord(
                android.media.MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioEncoding,
                bufferSize
            )
        } catch (e: SecurityException) {
            return
        } catch (e: Exception) {
            return
        }

        if (audioRecord?.state != android.media.AudioRecord.STATE_INITIALIZED) {
            audioRecord = null
            return
        }

        isRecording = true
        audioRecord?.startRecording()

        recordingThread = Thread({
            // Lower thread priority to reduce contention with UI/render threads.
            try { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND) } catch (_: Throwable) {}
            val buffer = ShortArray(bufferSize)
            while (isRecording && !Thread.currentThread().isInterrupted) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    analyzeAudio(buffer, read)
                }
            }
        }, "LavaAudioProcessor-Thread").apply {
            isDaemon = true
        }
        recordingThread?.start()
    }

    @Synchronized
    fun stop() {
        isRecording = false
        // Release audioRecord FIRST so that the blocking AudioRecord.read() call
        // in the background thread returns immediately (native read unblocks on release).
        // Then join the thread which now exits quickly.
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            // Ignore
        }
        audioRecord = null

        try {
            recordingThread?.interrupt()
            recordingThread?.join(500)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        recordingThread = null
    }

    private fun analyzeAudio(buffer: ShortArray, readSize: Int) {
        var totalBass = 0f
        var totalMids = 0f
        var totalHighs = 0f
        var totalAbs = 0f

        // Simple infinite impulse response (IIR) filtering for 3-band separation
        // Bass Low-Pass Filter coefficient (~150Hz cutoff)
        val alphaBass = 0.05f 
        // Mids Band-Pass filter resonant poles (~1kHz center)
        val alphaMidHigh = 0.35f
        // Highs High-Pass Filter coefficient (~4kHz cutoff)
        val alphaHigh = 0.45f

        for (i in 0 until readSize) {
            val sample = buffer[i].toFloat() / 32768f
            val absSample = kotlin.math.abs(sample)
            totalAbs += absSample

            // 1. Bass filter (Low-pass)
            lpBass = lpBass * (1f - alphaBass) + sample * alphaBass
            totalBass += kotlin.math.abs(lpBass)

            // 2. Mids filter (Band-pass estimated by subtracting lowpass and highpass)
            val midRes = sample - lpBass
            val bpMid = midRes * alphaMidHigh + bpMidPrev * (1f - alphaMidHigh)
            bpMidPrev = bpMid
            totalMids += kotlin.math.abs(bpMid)

            // 3. Highs filter (High-pass approximation)
            val hpTreble = alphaHigh * (hpTreblePrev + sample - hpTreblePrevX)
            hpTreblePrev = hpTreble
            hpTreblePrevX = sample
            totalHighs += kotlin.math.abs(hpTreble)
        }

        val avgOverall = (totalAbs / readSize) * 6f // Amplification factor
        val avgBass = (totalBass / readSize) * 12f
        val avgMids = (totalMids / readSize) * 12f
        val avgHighs = (totalHighs / readSize) * 15f

        // Temporal Smoothing (exponential moving average) to prevent high-frequency jitter
        val smoothing = 0.18f
        bass = (bass * (1f - smoothing) + avgBass.coerceIn(0f, 1f) * smoothing)
        mids = (mids * (1f - smoothing) + avgMids.coerceIn(0f, 1f) * smoothing)
        highs = (highs * (1f - smoothing) + avgHighs.coerceIn(0f, 1f) * smoothing)
        overallAmplitude = (overallAmplitude * (1f - smoothing) + avgOverall.coerceIn(0f, 1f) * smoothing)

        onSpectrumUpdated?.invoke(bass, mids, highs, overallAmplitude)
    }
}
