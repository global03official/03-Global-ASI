package com.example.components

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab

data class OmniscientOrbAction(
    val title: String,
    val icon: ImageVector,
    val iconTint: Color,
    val boxBg: Color,
    val onClick: (AsiViewModel, android.content.Context) -> Unit
)

@Composable
fun OmniscientOrbDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val orbActions = listOf(
        OmniscientOrbAction(
            title = "4K Photo Studio & Tools",
            icon = Icons.Default.PhotoCamera,
            iconTint = Color(0xFF38BDF8),
            boxBg = Color(0xFF0C2B47),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.togglePhotoEditorDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "4K Video Studio & Timeline",
            icon = Icons.Default.Movie,
            iconTint = Color(0xFFFBBF24),
            boxBg = Color(0xFF2E240C),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleVideoEditorDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "3D Planetary Globe",
            icon = Icons.Default.Public,
            iconTint = Color(0xFF38BDF8),
            boxBg = Color(0xFF0C2B47),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleGlobeDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "Supremacy Matrix (vs ChatGPT)",
            icon = Icons.Default.TrendingUp,
            iconTint = Color(0xFF34D399),
            boxBg = Color(0xFF0C2A20),
            onClick = { vm, ctx ->
                CyberSoundEngine.playTactileChime(ctx)
                vm.setTab(NavigationTab.ASI_MATRIX)
            }
        ),
        OmniscientOrbAction(
            title = "Mission Dispatcher",
            icon = Icons.Default.RocketLaunch,
            iconTint = Color(0xFFFBBF24),
            boxBg = Color(0xFF2E240C),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleMissionDispatcherDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "Sound Synth (528Hz)",
            icon = Icons.Default.GraphicEq,
            iconTint = Color(0xFFF472B6),
            boxBg = Color(0xFF301226),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleSoundSynthesizerDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "CEO Retina Vault",
            icon = Icons.Default.Visibility,
            iconTint = Color(0xFF60A5FA),
            boxBg = Color(0xFF122240),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleCeoDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "03 AI Voice",
            icon = Icons.Default.Mic,
            iconTint = Color(0xFF38BDF8),
            boxBg = Color(0xFF0C2B47),
            onClick = { vm, ctx ->
                CyberSoundEngine.playTactileChime(ctx)
                vm.setTab(NavigationTab.VOICE_03_AI)
            }
        ),
        OmniscientOrbAction(
            title = "AR Camera Scanner",
            icon = Icons.Default.CameraAlt,
            iconTint = Color(0xFF38BDF8),
            boxBg = Color(0xFF0C2B47),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleNeuralVisionDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "Founder Sovereign Certificate",
            icon = Icons.Default.WorkspacePremium,
            iconTint = Color(0xFFF59E0B),
            boxBg = Color(0xFF2E240C),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleFounderCertificateDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "Live Market Terminal",
            icon = Icons.Default.CandlestickChart,
            iconTint = CyberGreen,
            boxBg = Color(0xFF0C2A20),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleLiveMarketTerminalDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "03 Deliverables & File Vault",
            icon = Icons.Default.FolderZip,
            iconTint = CyberCyan,
            boxBg = Color(0xFF0C2B47),
            onClick = { vm, ctx ->
                CyberSoundEngine.playQuantumPulse(ctx)
                vm.toggleSavedDeliverablesDialog(true)
            }
        ),
        OmniscientOrbAction(
            title = "Ghost Stealth Disguise",
            icon = Icons.Default.VisibilityOff,
            iconTint = Color(0xFF94A3B8),
            boxBg = Color(0xFF1E293B),
            onClick = { vm, ctx ->
                CyberSoundEngine.playTactileChime(ctx)
                vm.toggleStealthCamouflage(true)
            }
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable { onDismiss() }
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.verticalGradient(listOf(CyberCyan, Color(0xFF0284C7), CyberCyan.copy(alpha = 0.4f))),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("omniscient_orb_dialog"),
                color = Color(0xFF05111E),
                tonalElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Header (matching Screenshot 5)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // [0.3] HD Brand Logo
                            Image(
                                painter = painterResource(id = R.drawable.logo_03_global_asi),
                                contentDescription = "03 Global ASI Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        1.2.dp,
                                        Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                                        RoundedCornerShape(10.dp)
                                    )
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "03 OMNISCIENT ORB",
                                    color = Color.White,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Instant Quantum Sovereign Access",
                                    color = CyberCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_omniscient_orb_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 9 Action Buttons Column
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        orbActions.forEach { action ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF091B2C))
                                    .border(1.dp, Color(0xFF13324F), RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        action.onClick(viewModel, context)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(action.boxBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = action.title,
                                            tint = action.iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Text(
                                        text = action.title,
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
