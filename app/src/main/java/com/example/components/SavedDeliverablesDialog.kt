package com.example.components

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AgentDeliverable
import com.example.engine.AiAgentEngine
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeliverableItem(
    val id: String,
    val title: String,
    val type: String,
    val sizeBytes: Long,
    val size: String,
    val date: String,
    val sha256: String,
    val rawContent: String,
    val icon: ImageVector,
    val categoryColor: Color
)

private fun sha256Hex(text: String): String {
    return runCatching {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        digest.joinToString("") { "%02x".format(it) }
    }.getOrDefault("unavailable")
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes / 1024.0).let { String.format(Locale.US, "%.1f", it) }} KB"
        else -> "${(bytes / (1024.0 * 1024.0)).let { String.format(Locale.US, "%.2f", it) }} MB"
    }
}

private fun iconForFile(name: String): Pair<ImageVector, Color> {
    val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
    return when (ext) {
        "kt", "py", "js", "ts", "json", "html", "sql" -> Icons.Default.Code to CyberCyan
        "csv" -> Icons.Default.TableChart to CyberGreen
        "md", "txt" -> Icons.Default.Description to Color(0xFF38BDF8)
        "pdf" -> Icons.Default.PictureAsPdf to CyberYellow
        else -> Icons.Default.InsertDriveFile to CyberCyan
    }
}

private fun scanSavedVaultDeliverables(
    context: Context,
    activeDeliverable: AgentDeliverable?
): List<DeliverableItem> {
    val results = mutableListOf<DeliverableItem>()
    val seenTitles = mutableSetOf<String>()
    val dateFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.US)

    if (activeDeliverable != null) {
        val (ic, col) = iconForFile(activeDeliverable.fileName)
        val bytes = activeDeliverable.rawContent.toByteArray(Charsets.UTF_8).size.toLong()
        seenTitles += activeDeliverable.fileName
        results += DeliverableItem(
            id = activeDeliverable.id,
            title = activeDeliverable.fileName,
            type = "Active Agent Session • ${activeDeliverable.title}",
            sizeBytes = bytes,
            size = formatBytes(bytes),
            date = activeDeliverable.timestamp,
            sha256 = sha256Hex(activeDeliverable.rawContent),
            rawContent = activeDeliverable.rawContent,
            icon = ic,
            categoryColor = col
        )
    }

    // 1. Scan own-app MediaStore Downloads entries on Android Q+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED,
                MediaStore.MediaColumns.RELATIVE_PATH
            )
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                arrayOf("%03_ASI_Deliverables%"),
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

                while (cursor.moveToNext()) {
                    val rowId = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    if (!seenTitles.add(name)) continue
                    val size = cursor.getLong(sizeCol)
                    val modSec = cursor.getLong(dateCol)
                    val uri = android.content.ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, rowId)
                    val content = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }.getOrDefault("")
                    val (ic, col) = iconForFile(name)
                    results += DeliverableItem(
                        id = "ms_$rowId",
                        title = name,
                        type = "Saved in Downloads/03_ASI_Deliverables",
                        sizeBytes = size,
                        size = formatBytes(size),
                        date = if (modSec > 0) dateFmt.format(Date(modSec * 1000L)) else "Saved",
                        sha256 = sha256Hex(content.ifBlank { name }),
                        rawContent = content.ifBlank { "Saved file: $name (${formatBytes(size)})" },
                        icon = ic,
                        categoryColor = col
                    )
                }
            }
        }
    }

    // 2. Scan app documents / files directories
    val dirs = listOfNotNull(
        context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
        context.filesDir
    )
    dirs.forEach { dir ->
        dir.listFiles()?.filter { it.isFile && it.name.contains('.') && !it.name.startsWith(".") }
            ?.sortedByDescending { it.lastModified() }
            ?.forEach { file ->
                if (!seenTitles.add(file.name)) return@forEach
                val text = runCatching {
                    if (file.length() <= 250_000L) file.readText() else "Binary / Large file (${formatBytes(file.length())})"
                }.getOrDefault("")
                val (ic, col) = iconForFile(file.name)
                results += DeliverableItem(
                    id = "file_${file.absolutePath.hashCode()}",
                    title = file.name,
                    type = "Local App Storage (${file.parentFile?.name ?: "files"})",
                    sizeBytes = file.length(),
                    size = formatBytes(file.length()),
                    date = dateFmt.format(Date(file.lastModified())),
                    sha256 = sha256Hex(text.ifBlank { file.name }),
                    rawContent = text,
                    icon = ic,
                    categoryColor = col
                )
            }
    }

    return results
}

@Composable
fun SavedDeliverablesDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val activeDeliverable by viewModel.activeDeliverable.collectAsState()

    var deliverables by remember { mutableStateOf<List<DeliverableItem>>(emptyList()) }
    var isScanning by remember { mutableStateOf(true) }

    fun refreshVault() {
        scope.launch {
            isScanning = true
            deliverables = withContext(Dispatchers.IO) {
                scanSavedVaultDeliverables(context, activeDeliverable)
            }
            isScanning = false
        }
    }

    LaunchedEffect(activeDeliverable) {
        refreshVault()
    }

    val totalBytes = deliverables.sumOf { it.sizeBytes }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable { onDismiss() }
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.5.dp,
                        Brush.verticalGradient(listOf(CyberCyan, Color(0xFF38BDF8), Color(0xFF0F243A))),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("saved_deliverables_dialog"),
                color = Color(0xFF050E18)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.FolderZip, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "03 EXPORT VAULT & DELIVERABLES",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Real Device Downloads & Active Agent Artifacts",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Row {
                            IconButton(onClick = { refreshVault() }, modifier = Modifier.size(34.dp)) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = CyberCyan)
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Real Summary Stats Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF091F33))
                            .border(1.dp, Color(0xFF1B3D5E), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${deliverables.size} File(s)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Verified on Device", color = Color(0xFF94A3B8), fontSize = 9.sp)
                            }
                            Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFF1B3D5E)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatBytes(totalBytes), color = CyberCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Total Size", color = Color(0xFF94A3B8), fontSize = 9.sp)
                            }
                            Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFF1B3D5E)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("SHA-256", color = CyberGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Checksum", color = Color(0xFF94A3B8), fontSize = 9.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("STORED ARTIFACTS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (isScanning) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CyberCyan)
                        }
                    } else if (deliverables.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF071424))
                                .border(1.dp, Color(0xFF132A44), RoundedCornerShape(14.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(40.dp))
                                Text("Vault abhi khali hai", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "AI Agent, Coding Studio, ya Studio Workbench se koi bhi file generate karke Save dabayein — woh yahan real file ke roop mein dikhegi.",
                                    color = CyberTextSecondary,
                                    fontSize = 12.sp
                                )
                                Button(
                                    onClick = {
                                        onDismiss()
                                        viewModel.setTab(NavigationTab.AI_AGENT)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black)
                                ) {
                                    Text("Open AI Agent Workspace →", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(deliverables, key = { it.id }) { item ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF071424))
                                        .border(1.dp, Color(0xFF132A44), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(item.categoryColor.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = null,
                                                    tint = item.categoryColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(item.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text(item.type, color = Color(0xFF94A3B8), fontSize = 9.5.sp)
                                                Text("${item.size} • ${item.date}", color = CyberCyan, fontSize = 9.sp)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    CyberSoundEngine.playQuantumPulse(context)
                                                    scope.launch {
                                                        val ext = item.title.substringAfterLast('.', "txt")
                                                        val del = AgentDeliverable(
                                                            id = item.id,
                                                            title = item.title,
                                                            fileName = item.title,
                                                            fileExtension = ext,
                                                            contentType = "text/plain",
                                                            rawContent = item.rawContent,
                                                            summary = item.type,
                                                            metrics = mapOf("SHA256" to item.sha256.take(12)),
                                                            timestamp = item.date
                                                        )
                                                        val ok = AiAgentEngine.saveDeliverableToDevice(context, del)
                                                        Toast.makeText(
                                                            context,
                                                            if (ok) "✅ Saved ${item.title} to Downloads/03_ASI_Deliverables" else "Could not export file",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                        refreshVault()
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C2B47)),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Export", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Button(
                                                onClick = {
                                                    CyberSoundEngine.playQuantumPulse(context)
                                                    val sendIntent = Intent().apply {
                                                        action = Intent.ACTION_SEND
                                                        putExtra(Intent.EXTRA_SUBJECT, item.title)
                                                        putExtra(Intent.EXTRA_TEXT, "${item.title}\n\n${item.rawContent.take(3000)}\n\nSHA-256: ${item.sha256}")
                                                        type = "text/plain"
                                                    }
                                                    context.startActivity(Intent.createChooser(sendIntent, "Share Deliverable"))
                                                },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F3A2A)),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = CyberGreen, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Share", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    CyberSoundEngine.playTactileChime(context)
                                                    clipboardManager.setText(AnnotatedString(item.sha256))
                                                    Toast.makeText(context, "Copied SHA-256 Hash", Toast.LENGTH_SHORT).show()
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E3A5F)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
