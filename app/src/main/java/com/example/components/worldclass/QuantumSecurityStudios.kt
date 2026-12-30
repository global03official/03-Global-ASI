package com.example.components.worldclass

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.log2

private fun copySecureText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
}

@Composable
fun UpiScamDetectorSection() {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var scanSummary by remember { mutableStateOf<Pair<Int, List<String>>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("UPI, SMS & PHISHING LINK SCAM DETECTOR", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { inputText = "URGENT: Your KYC expired! Click http://bit.ly/bank-kyc-update.apk to enter UPI PIN or account blocked in 2 hours." },
                modifier = Modifier.weight(1f)
            ) {
                Text("Test Scam SMS", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { inputText = "https://www.npci.org.in/what-we-do/upi/product-overview" },
                modifier = Modifier.weight(1f)
            ) {
                Text("Test Safe Link", fontSize = 11.sp)
            }
        }

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Paste Suspicious SMS, URL or UPI Message", fontSize = 11.sp) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("scam_detector_input"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Button(
            onClick = {
                CyberSoundEngine.playQuantumPulse(context)
                val lower = inputText.lowercase().trim()
                if (lower.isEmpty()) {
                    Toast.makeText(context, "Paste a link or SMS to scan", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val flags = mutableListOf<String>()
                var risk = 0
                if (lower.contains("http://")) { risk += 25; flags.add("Unencrypted HTTP link (not HTTPS)") }
                if (lower.contains(".apk")) { risk += 40; flags.add("Dangerous .apk file download trap") }
                if (lower.contains("bit.ly") || lower.contains("tinyurl") || lower.contains("t.ly")) { risk += 20; flags.add("Shortened URL hiding real destination") }
                if (listOf("kyc", "account blocked", "suspended", "lottery", "winner", "urgent").any { lower.contains(it) }) {
                    risk += 25; flags.add("Urgency/fear scam trigger keywords")
                }
                if (lower.contains("upi pin") || lower.contains("share otp") || lower.contains("cvv")) {
                    risk += 35; flags.add("Asks for secret PIN/OTP/CVV — real banks NEVER ask")
                }
                if (flags.isEmpty()) {
                    flags.add("No known phishing/APK/PIN-harvesting patterns detected.")
                }
                scanSummary = risk.coerceAtMost(100) to flags
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scan_scam_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("RUN SECURITY RISK SCAN", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        scanSummary?.let { (risk, flags) ->
            val color = when {
                risk >= 50 -> CyberRed
                risk >= 20 -> CyberAmber
                else -> CyberGreen
            }
            val label = when {
                risk >= 50 -> "HIGH SCAM RISK ($risk/100)"
                risk >= 20 -> "CAUTION ($risk/100)"
                else -> "LOW RISK / SAFE ($risk/100)"
            }
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, color, RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    flags.forEach { flag ->
                        Text("• $flag", color = Color.White, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordGeneratorSection() {
    val context = LocalContext.current
    var length by remember { mutableIntStateOf(16) }
    var useSymbols by remember { mutableStateOf(true) }
    var generatedPassword by remember { mutableStateOf("") }
    var auditInput by remember { mutableStateOf("") }

    fun generate(): String {
        val pool = buildString {
            append("ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789")
            if (useSymbols) append("!@#\$%&*-_+=?")
        }
        val rng = SecureRandom()
        return (1..length).map { pool[rng.nextInt(pool.length)] }.joinToString("")
    }

    LaunchedEffect(Unit) {
        if (generatedPassword.isEmpty()) generatedPassword = generate()
    }

    val testStr = auditInput.ifEmpty { generatedPassword }
    val poolSize = buildList {
        if (testStr.any { it.isLowerCase() }) add(26)
        if (testStr.any { it.isUpperCase() }) add(26)
        if (testStr.any { it.isDigit() }) add(10)
        if (testStr.any { !it.isLetterOrDigit() }) add(24)
    }.sum().coerceAtLeast(1)
    val entropyBits = (testStr.length * log2(poolSize.toDouble())).toInt()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("CRYPTOGRAPHIC PASSWORD & ENTROPY AUDITOR", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        Text("Length: $length chars • Symbols: ${if (useSymbols) "ON" else "OFF"}", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Slider(value = length.toFloat(), onValueChange = { length = it.toInt() }, valueRange = 12f..32f)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Include Special Symbols (!@#\$%)", color = Color.White, fontSize = 12.sp)
            Switch(checked = useSymbols, onCheckedChange = { useSymbols = it })
        }

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(generatedPassword, color = CyberGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            CyberSoundEngine.playTactileChime(context)
                            generatedPassword = generate()
                        },
                        modifier = Modifier.weight(1f).testTag("generate_password_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                    ) {
                        Text("Generate New", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { copySecureText(context, "Strong Password", generatedPassword) }, modifier = Modifier.weight(1f)) {
                        Text("Copy Key", fontSize = 11.sp)
                    }
                }
            }
        }

        OutlinedTextField(
            value = auditInput,
            onValueChange = { auditInput = it },
            label = { Text("Audit Any Password Strength", fontSize = 11.sp) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        val strengthText = when {
            entropyBits >= 80 -> "QUANTUM-GRADE ($entropyBits bits)"
            entropyBits >= 55 -> "STRONG ($entropyBits bits)"
            else -> "WEAK ($entropyBits bits — Increase length)"
        }
        Text("Audit Result: $strengthText", color = if (entropyBits >= 55) CyberGreen else CyberRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EncryptedSecretVaultSection() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("asi_secret_vault_aes", Context.MODE_PRIVATE) }
    var vaultPin by remember { mutableStateOf("") }
    var secretLabel by remember { mutableStateOf("Recovery Backup Key") }
    var secretNote by remember { mutableStateOf("") }
    var unlockedText by remember { mutableStateOf<String?>(null) }

    fun deriveAesKey(pin: String, salt: ByteArray, iterations: Int = 120_000): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ON-DEVICE AES-256-GCM SECRET VAULT", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = vaultPin,
            onValueChange = { vaultPin = it },
            label = { Text("Vault Master PIN / Passphrase", fontSize = 11.sp) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().testTag("vault_pin_input"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        OutlinedTextField(
            value = secretLabel,
            onValueChange = { secretLabel = it },
            label = { Text("Note Label", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        OutlinedTextField(
            value = secretNote,
            onValueChange = { secretNote = it },
            label = { Text("Private Note / PIN / Seed to Encrypt", fontSize = 11.sp) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("vault_secret_input"),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (vaultPin.length < 4 || secretNote.isBlank()) {
                        Toast.makeText(context, "Enter 4+ char PIN & secret note", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    runCatching {
                        val rng = SecureRandom()
                        val salt = ByteArray(16).also { rng.nextBytes(it) }
                        val iv = ByteArray(12).also { rng.nextBytes(it) }
                        val kdfIterations = 120_000
                        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                        cipher.init(Cipher.ENCRYPT_MODE, deriveAesKey(vaultPin, salt, kdfIterations), GCMParameterSpec(128, iv))
                        val encrypted = cipher.doFinal("${secretLabel.trim()}\n$secretNote".toByteArray(Charsets.UTF_8))
                        prefs.edit()
                            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                            .putString("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                            .putString("cipher", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                            .putInt("kdf_iter", kdfIterations)
                            .apply()
                        secretNote = ""
                        unlockedText = null
                        CyberSoundEngine.playQuantumPulse(context)
                        Toast.makeText(context, "Encrypted with AES-256-GCM & locked!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f).testTag("vault_lock_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Encrypt & Lock", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    if (vaultPin.length < 4) {
                        Toast.makeText(context, "Enter Vault PIN to unlock", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val saltB64 = prefs.getString("salt", null)
                    val ivB64 = prefs.getString("iv", null)
                    val cipherB64 = prefs.getString("cipher", null)
                    if (saltB64 == null || ivB64 == null || cipherB64 == null) {
                        Toast.makeText(context, "Vault is empty — lock a note first", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    runCatching {
                        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
                        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
                        val enc = Base64.decode(cipherB64, Base64.NO_WRAP)
                        val savedIterations = prefs.getInt("kdf_iter", 10_000).coerceIn(10_000, 600_000)
                        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                        cipher.init(Cipher.DECRYPT_MODE, deriveAesKey(vaultPin, salt, savedIterations), GCMParameterSpec(128, iv))
                        unlockedText = String(cipher.doFinal(enc), Charsets.UTF_8)
                        CyberSoundEngine.playTactileChime(context)
                    }.onFailure {
                        unlockedText = null
                        Toast.makeText(context, "Wrong Vault PIN!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f).testTag("vault_unlock_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Unlock Note", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        unlockedText?.let { plain ->
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(plain, color = Color.White, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copySecureText(context, "Decrypted Note", plain) }, modifier = Modifier.weight(1f)) {
                            Text("Copy", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                prefs.edit().clear().apply()
                                unlockedText = null
                                Toast.makeText(context, "Vault wiped!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Wipe Vault", fontSize = 11.sp, color = CyberRed)
                        }
                    }
                }
            }
        }
    }
}
