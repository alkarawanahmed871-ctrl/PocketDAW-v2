package com.alkarawan.pocketdaw

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : ComponentActivity() {
    private val audioEngine = StudioAudioEngine()
    private lateinit var audioFile: File

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioFile = File(filesDir, "take1.pcm")

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var isRecording by remember { mutableStateOf(false) }
                var gain by remember { mutableFloatStateOf(1.0f) }

                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("PocketDAW", style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(24.dp))

                        Button(
                            onClick = {
                                if (!isRecording) {
                                    audioEngine.startRecording(audioFile)
                                    isRecording = true
                                } else {
                                    audioEngine.stopRecording()
                                    isRecording = false
                                }
                            }
                        ) {
                            Text(if (isRecording) "إيقاف التسجيل" else "تسجيل تراك")
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = { audioEngine.playPcmFile(audioFile, gain) },
                            enabled = !isRecording && audioFile.exists()
                        ) {
                            Text("تشغيل التراك")
                        }

                        Spacer(Modifier.height(24.dp))

                        Text("مستوى الصوت: ${(gain * 100).toInt()}%")
                        Slider(
                            value = gain,
                            onValueChange = { gain = it },
                            valueRange = 0.2f..2.0f
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioEngine.stopRecording()
    }
}
