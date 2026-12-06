package com.example.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FactoryData
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom

private data class DeviceSecuritySnapshot(
    val transportLabel: String,
    val vpnActive: Boolean,
    val validatedInternet: Boolean,
    val privateDnsHost: String,
    val keystoreBacked: String,
    val keyFingerprintSha256: String,
    val canaryStatus: String
)

private fun inspectLiveSecuritySnapshot(context: Context): DeviceSecuritySnapshot {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val activeNet = cm?.activeNetwork
    val caps = activeNet?.let { cm.getNetworkCapabilities(it) }
    val linkProps = activeNet?.let { cm.getLinkProperties(it) }

    val transports = buildList {
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) add("Wi-Fi")
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) add("Cellular")
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true) add("Ethernet")
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) add("VPN")
    }
    val transportLabel = if (transports.isEmpty()) "Offline / Air-Gapped" else transports.joinToString(" + ")
    val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    val validatedInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val privateDnsHost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        linkProps?.privateDnsServerName ?: if (linkProps?.isPrivateDnsActive == true) "Opportunistic DoT" else "System Default"
    } else "Pre-Android 9"

    var keystoreBacked = "Not initialized"
    var keyFingerprint = "Tap 'Verify Hardware Key' below"
    runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "asi_03_sovereign_ec_key"
        if (ks.containsAlias(alias)) {
            val privKey = ks.getKey(alias, null)
            val pubBytes = ks.getCertificate(alias)?.publicKey?.encoded
            if (pubBytes != null) {
                keyFingerprint = MessageDigest.getInstance("SHA-256")
                    .digest(pubBytes)
                    .take(16)
                    .joinToString(":") { "%02X".format(it) }
            }
            if (privKey != null) {
                val factory = KeyFactory.getInstance(privKey.algorithm, "AndroidKeyStore")
                val info = factory.getKeySpec(privKey, KeyInfo::class.java)
                keystoreBacked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    when (info.securityLevel) {
                        KeyProperties.SECURITY_LEVEL_STRONGBOX -> "Hardware StrongBox"
                        KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> "Hardware TEE"
                        else -> "Software Keystore"
                    }
                } else {
                    @Suppress("DEPRECATION")
                    if (info.isInsideSecureHardware) "Hardware TEE/StrongBox" else "Software Keystore"
                }
            }
        }
    }

    val canaryFile = File(context.filesDir, "03_asi_canary_trap.dat")
    val canaryHashFile = File(context.filesDir, "03_asi_canary_sha256.txt")
    val canaryStatus = if (!canaryFile.exists() || !canaryHashFile.exists()) {
        "Not armed yet"
    } else {
        val actualSha = MessageDigest.getInstance("SHA-256")
            .digest(canaryFile.readBytes())
            .joinToString("") { "%02x".format(it) }
        val expectedSha = canaryHashFile.readText().trim()
        if (actualSha == expectedSha) "INTACT (SHA-256 Verified)" else "MODIFIED / TAMPER ALERT!"
    }

    return DeviceSecuritySnapshot(
        transportLabel = transportLabel,
        vpnActive = vpnActive,
        validatedInternet = validatedInternet,
        privateDnsHost = privateDnsHost,
        keystoreBacked = keystoreBacked,
        keyFingerprintSha256 = keyFingerprint,
        canaryStatus = canaryStatus
    )
}

private fun provisionHardwareKey(context: Context): String {
    return runCatching {
        val alias = "asi_03_sovereign_ec_key"
        val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()
        kpg.initialize(spec)
        val kp = kpg.generateKeyPair()
        val fp = MessageDigest.getInstance("SHA-256")
            .digest(kp.public.encoded)
            .take(12)
            .joinToString(":") { "%02X".format(it) }
        "EC-P256 Hardware Key Created ($fp)"
    }.getOrElse { err ->
        "Keystore note: ${err.localizedMessage ?: "Unavailable"}"
    }
}

private fun armCanaryTrap(context: Context): String {
    return runCatching {
        val token = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val payload = "03_GLOBAL_ASI_CANARY|${System.currentTimeMillis()}|" +
            token.joinToString("") { "%02x".format(it) }
        val canaryFile = File(context.filesDir, "03_asi_canary_trap.dat")
        canaryFile.writeText(payload)
        val sha = MessageDigest.getInstance("SHA-256")
            .digest(canaryFile.readBytes())
            .joinToString("") { "%02x".format(it) }
        File(context.filesDir, "03_asi_canary_sha256.txt").writeText(sha)
        "Canary Trap Armed (${sha.take(16)}...)"
    }.getOrElse { err ->
        "Canary error: ${err.localizedMessage}"
    }
}

@Composable
fun SovereignShieldAuditDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(inspectLiveSecuritySnapshot(context)) }
    var actionLog by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.86f))
                .clickable { onDismiss() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        Brush.verticalGradient(listOf(CyberGreen, CyberCyan)),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("sovereign_shield_audit_dialog"),
                color = Color(0xFF061322)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = CyberGreen, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("03 DEVICE SECURITY & KEYSTORE LAB", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Real AndroidKeyStore • Network Audit • Canary Trap", color = CyberCyan, fontSize = 10.5.sp)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    // Live Network & Radio Isolation Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF081B2E))
                            .border(1.dp, Color(0xFF143A5E), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("LIVE RADIO, DNS & NETWORK AUDIT", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        SecurityStatRow("Network Transport", snapshot.transportLabel, if (snapshot.validatedInternet) CyberCyan else CyberGreen)
                        SecurityStatRow("Internet Validated", if (snapshot.validatedInternet) "ONLINE" else "OFFLINE / AIR-GAPPED", if (snapshot.validatedInternet) CyberAmber else CyberGreen)
                        SecurityStatRow("VPN Tunnel", if (snapshot.vpnActive) "ACTIVE" else "NOT DETECTED", if (snapshot.vpnActive) CyberGreen else CyberTextSecondary)
                        SecurityStatRow("Private DNS (DoT)", snapshot.privateDnsHost, CyberCyan)
                    }

                    // Hardware Keystore & Canary Trap Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF081B2E))
                            .border(1.dp, Color(0xFF143A5E), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("HARDWARE KEYSTORE & CANARY INTEGRITY", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        SecurityStatRow("AndroidKeyStore Level", snapshot.keystoreBacked, CyberGreen)
                        Text("Key SHA-256: ${snapshot.keyFingerprintSha256}", color = Color(0xFF94A3B8), fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                        SecurityStatRow("Canary Trap File", snapshot.canaryStatus, if (snapshot.canaryStatus.startsWith("INTACT")) CyberGreen else CyberAmber)
                    }

                    actionLog?.let { msg ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF072235))
                                .border(1.dp, CyberCyan, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(msg, color = Color.White, fontSize = 11.5.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                CyberSoundEngine.playQuantumPulse(context)
                                actionLog = provisionHardwareKey(context)
                                snapshot = inspectLiveSecuritySnapshot(context)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("verify_hardware_key_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                        ) {
                            Text("Verify Hardware Key", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                actionLog = armCanaryTrap(context)
                                snapshot = inspectLiveSecuritySnapshot(context)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("arm_canary_trap_button")
                        ) {
                            Text("Arm Canary File", fontSize = 11.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.onFailure {
                                    Toast.makeText(context, "Open system Settings -> Network to toggle Airplane Mode", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Airplane / Radio Settings", fontSize = 10.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                snapshot = inspectLiveSecuritySnapshot(context)
                                actionLog = "Refreshed live device security audit."
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Re-Scan Now", fontSize = 11.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val vaultFactory = FactoryData.allFactories.firstOrNull { it.id == "encrypted_secret_vault" }
                                onDismiss()
                                if (vaultFactory != null) viewModel.openStudioModal(vaultFactory)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E3354), contentColor = Color.White)
                        ) {
                            Text("AES-256 Notes Vault →", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val pwFactory = FactoryData.allFactories.firstOrNull { it.id == "password_breach_vault" }
                                onDismiss()
                                if (pwFactory != null) viewModel.openStudioModal(pwFactory)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E3354), contentColor = Color.White)
                        ) {
                            Text("Key Generator →", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityStatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        Text(value, color = valueColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EmergencySosBeaconDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isTorchSosActive by remember { mutableStateOf(false) }
    var isSirenActive by remember { mutableStateOf(false) }
    var customLocationNote by remember { mutableStateOf("") }
    var sosStatus by remember { mutableStateOf("Ready • Flashlight Morse SOS, Siren & Emergency Dial") }

    val hasFlash = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    }

    fun setTorch(on: Boolean) {
        if (!hasFlash) return
        runCatching {
            val camMgr = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = camMgr.cameraIdList.firstOrNull { id ->
                camMgr.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (camId != null) {
                camMgr.setTorchMode(camId, on)
            }
        }
    }

    // Real Morse SOS (... --- ...) torch strobe coroutine
    LaunchedEffect(isTorchSosActive) {
        if (!isTorchSosActive) {
            setTorch(false)
            return@LaunchedEffect
        }
        if (!hasFlash) {
            sosStatus = "No camera flash hardware on this device — use Siren or 112 Dial"
            isTorchSosActive = false
            return@LaunchedEffect
        }
        val patternMs = listOf(
            180L, 180L, 180L, 180L, 180L, 380L, // S (...)
            450L, 180L, 450L, 180L, 450L, 380L, // O (---)
            180L, 180L, 180L, 180L, 180L, 900L  // S (...) + gap
        )
        try {
            while (isTorchSosActive) {
                for (i in patternMs.indices) {
                    if (!isTorchSosActive) break
                    setTorch(i % 2 == 0)
                    delay(patternMs[i])
                }
            }
        } finally {
            setTorch(false)
        }
    }

    // Real audio emergency siren loop
    LaunchedEffect(isSirenActive) {
        if (!isSirenActive) return@LaunchedEffect
        while (isSirenActive) {
            viewModel.soundSynthesizer.playFrequency(920.0, 260)
            delay(270L)
            if (!isSirenActive) break
            viewModel.soundSynthesizer.playFrequency(1340.0, 260)
            delay(270L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isTorchSosActive = false
            isSirenActive = false
            setTorch(false)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable { onDismiss() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.5.dp, CyberRed, RoundedCornerShape(20.dp))
                    .testTag("emergency_sos_beacon_dialog"),
                color = Color(0xFF0A0F1A)
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Sos, contentDescription = null, tint = CyberRed, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("EMERGENCY TACTICAL SOS", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                                Text("Real Torch Morse • Audio Siren • 112 Dial", color = CyberRed, fontSize = 10.5.sp)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Text(sosStatus, color = CyberYellow, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                isTorchSosActive = !isTorchSosActive
                                sosStatus = if (isTorchSosActive) "Flashing Morse SOS (... --- ...) on Camera Torch" else "Torch SOS Stopped"
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_torch_sos_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTorchSosActive) CyberRed else Color(0xFF1B2B40),
                                contentColor = Color.White
                            )
                        ) {
                            Text(if (isTorchSosActive) "STOP TORCH SOS" else "FLASHLIGHT SOS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                isSirenActive = !isSirenActive
                                CyberSoundEngine.vibrate(context, 40)
                                sosStatus = if (isSirenActive) "Playing Loud SOS Siren Alert!" else "Siren Stopped"
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_siren_sos_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSirenActive) CyberRed else Color(0xFF1B2B40),
                                contentColor = Color.White
                            )
                        ) {
                            Text(if (isSirenActive) "STOP SIREN" else "SOUND SIREN", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedTextField(
                        value = customLocationNote,
                        onValueChange = { customLocationNote = it },
                        label = { Text("Landmark / Location Note for Alert", fontSize = 11.sp) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberRed, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(dialIntent) }
                                    .onFailure { Toast.makeText(context, "Could not open phone dialer", Toast.LENGTH_SHORT).show() }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dial_112_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberRed, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("DIAL 112", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val msg = buildString {
                                    append("EMERGENCY SOS ALERT from 03 Global ASI!\n")
                                    append("Please check on me immediately.")
                                    if (customLocationNote.isNotBlank()) {
                                        append("\nLocation / Note: $customLocationNote")
                                    }
                                }
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                }
                                val chooser = Intent.createChooser(share, "Send Emergency SOS").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(chooser) }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_sos_alert_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SEND ALERT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
