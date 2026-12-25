package com.alkarawan.pocketdaw

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class StudioAudioEngine {
    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private var recorder: AudioRecord? = null
    private var isRecording = false
    private var recordingThread: Thread? = null

    fun startRecording(outputFile: File) {
        if (isRecording) return
        val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )
        recorder?.startRecording()
        isRecording = true

        recordingThread = Thread {
            val data = ByteArray(bufferSize)
            FileOutputStream(outputFile).use { out ->
                while (isRecording) {
                    val read = recorder?.read(data, 0, data.size) ?: 0
                    if (read > 0) {
                        out.write(data, 0, read)
                    }
                }
            }
        }.also { it.start() }
    }

    fun stopRecording() {
        isRecording = false
        recordingThread?.join(500)
        recordingThread = null
        recorder?.stop()
        recorder?.release()
        recorder = null
    }

    fun playPcmFile(file: File, gain: Float = 1.0f) {
        if (!file.exists()) return
        Thread {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                audioFormat
            )
            val track = AudioTrack.Builder()
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(audioFormat)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            FileInputStream(file).use { input ->
                val buffer = ByteArray(minBuffer)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    if (gain != 1.0f) {
                        var i = 0
                        while (i + 1 < read) {
                            val sample = ((buffer[i + 1].toInt() shl 8) or (buffer[i].toInt() and 0xFF)).toShort()
                            val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            buffer[i] = (scaled.toInt() and 0xFF).toByte()
                            buffer[i + 1] = ((scaled.toInt() ushr 8) and 0xFF).toByte()
                            i += 2
                        }
                    }
                    track.write(buffer, 0, read)
                }
            }
            track.stop()
            track.release()
        }.start()
    }
}
