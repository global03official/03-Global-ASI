package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel

@Composable
fun SoundSynthesizerDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedHz by remember { mutableFloatStateOf(528f) }
    var durationMs by remember { mutableIntStateOf(1200) }
    var statusText by remember { mutableStateOf("Ready • 528Hz Solfeggio Harmonic") }

    val presets = listOf(
        40f to "40Hz Gamma Focus",
        174f to "174Hz Deep Calm",
        432f to "432Hz Natural A",
        528f to "528Hz Solfeggio",
        639f to "639Hz Clarity",
        852f to "852Hz Alertness",
        963f to "963Hz High Tone"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { onDismiss() }
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.verticalGradient(listOf(CyberPink, CyberCyan)),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("sound_synthesizer_dialog"),
                color = Color(0xFF061322)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = CyberPink, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("03 SOUND SYNTHESIZER", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                                Text("Pure AudioTrack Frequency Engine", color = CyberCyan, fontSize = 11.sp)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Text("Frequency: ${selectedHz.toInt()} Hz", color = CyberYellow, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Slider(
                        value = selectedHz,
                        onValueChange = { selectedHz = it },
                        valueRange = 40f..1200f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(500 to "0.5s", 1200 to "1.2s", 2500 to "2.5s").forEach { (ms, label) ->
                            FilterChip(
                                selected = durationMs == ms,
                                onClick = { durationMs = ms },
                                label = { Text(label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { (hz, label) ->
                                    OutlinedButton(
                                        onClick = {
                                            selectedHz = hz
                                            statusText = "Playing $label..."
                                            viewModel.soundSynthesizer.playFrequency(hz.toDouble(), durationMs)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(label, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    Text(statusText, color = CyberGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)

                    Button(
                        onClick = {
                            CyberSoundEngine.vibrate(context, 25)
                            statusText = "Generating ${selectedHz.toInt()} Hz tone (${durationMs}ms)"
                            viewModel.soundSynthesizer.playFrequency(selectedHz.toDouble(), durationMs)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("play_synth_frequency_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PLAY ${selectedHz.toInt()} HZ TONE", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}
