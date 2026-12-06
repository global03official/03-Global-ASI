package com.example.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.FactoryData
import com.example.data.HubOptionsCatalog
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberYellow
import com.example.util.CyberSoundEngine
import java.io.File
import java.util.Locale

private data class LiveDeviceDiagnostics(
    val deviceLabel: String,
    val cpuCores: Int,
    val availRamMb: Long,
    val totalRamMb: Long,
    val freeStorageGb: Double,
    val totalStorageGb: Double,
    val cacheSizeKb: Long,
    val batteryPct: Int
)

private fun dirSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.listFiles()?.forEach { child ->
        total += if (child.isDirectory) dirSizeBytes(child) else child.length()
    }
    return total
}

private fun purgeCacheDir(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var freed = 0L
    dir.listFiles()?.forEach { child ->
        if (child.isDirectory) {
            freed += purgeCacheDir(child)
            child.delete()
        } else {
            val len = child.length()
            if (child.delete()) freed += len
        }
    }
    return freed
}

private fun readLiveDiagnostics(context: Context): LiveDeviceDiagnostics {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val availMb = memInfo.availMem / (1024L * 1024L)
    val totalMb = memInfo.totalMem / (1024L * 1024L)

    val stat = StatFs(context.filesDir.absolutePath)
    val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
    val totalGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)

    val cacheBytes = dirSizeBytes(context.cacheDir) + dirSizeBytes(context.codeCacheDir)

    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1

    return LiveDeviceDiagnostics(
        deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})",
        cpuCores = Runtime.getRuntime().availableProcessors(),
        availRamMb = availMb,
        totalRamMb = totalMb,
        freeStorageGb = freeGb,
        totalStorageGb = totalGb,
        cacheSizeKb = cacheBytes / 1024L,
        batteryPct = pct
    )
}

@Composable
fun SystemTelemetryDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var diag by remember { mutableStateOf(readLiveDiagnostics(context)) }
    var lastCleanReport by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, Color(0xFF133654), RoundedCornerShape(20.dp))
                .background(Color(0xFF071422))
                .padding(20.dp)
                .testTag("system_telemetry_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, CyberCyan, RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A263D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "03 LIVE SYSTEM DIAGNOSTICS",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = diag.deviceLabel,
                                color = CyberCyan,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TelemetryItemRow(
                    label = "Active Catalog",
                    value = "${HubOptionsCatalog.allOptions.size} Hub Options • ${FactoryData.allFactories.size} Factories",
                    valueColor = CyberCyan
                )
                Spacer(modifier = Modifier.height(8.dp))

                TelemetryItemRow(
                    label = "Live RAM",
                    value = "${diag.availRamMb} MB Free / ${diag.totalRamMb} MB (${diag.cpuCores} Cores)",
                    valueColor = CyberGreen
                )
                Spacer(modifier = Modifier.height(8.dp))

                TelemetryItemRow(
                    label = "Free Storage",
                    value = String.format(Locale.US, "%.1f GB / %.1f GB", diag.freeStorageGb, diag.totalStorageGb),
                    valueColor = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))

                TelemetryItemRow(
                    label = "App Cache",
                    value = "${diag.cacheSizeKb} KB (Reclaimable)",
                    valueColor = CyberYellow
                )
                Spacer(modifier = Modifier.height(8.dp))

                TelemetryItemRow(
                    label = "Battery Level",
                    value = if (diag.batteryPct >= 0) "${diag.batteryPct}%" else "Unavailable",
                    valueColor = Color.White
                )

                lastCleanReport?.let { report ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF041C2B))
                            .border(1.dp, CyberGreen, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = report,
                            color = CyberGreen,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        CyberSoundEngine.playQuantumPulse(context)
                        val freedBytes = purgeCacheDir(context.cacheDir) + purgeCacheDir(context.codeCacheDir)
                        System.gc()
                        diag = readLiveDiagnostics(context)
                        val kb = freedBytes / 1024L
                        lastCleanReport = "Cleaned $kb KB app temp cache • ${diag.availRamMb} MB RAM free now."
                        Toast.makeText(context, "Cleaned $kb KB cache!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_live_cache_cleanup_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("CLEAN APP CACHE & REFRESH DIAGNOSTICS", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
private fun TelemetryItemRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF091A2B))
            .border(1.dp, Color(0xFF132F4A), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
