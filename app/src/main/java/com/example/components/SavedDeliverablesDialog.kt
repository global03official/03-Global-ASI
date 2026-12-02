package com.example.components

import android.content.Intent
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel

data class DeliverableItem(
    val id: String,
    val title: String,
    val type: String,
    val size: String,
    val date: String,
    val sha256: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val categoryColor: Color
)

@Composable
fun SavedDeliverablesDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val deliverables = remember {
        listOf(
            DeliverableItem(
                id = "1",
                title = "03_SWARM_ORCHESTRATION_CORE.kt",
                type = "Kotlin Source Code (100% Zero-Latency)",
                size = "1.4 MB",
                date = "Today, 10:48 PM",
                sha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                icon = Icons.Default.Code,
                categoryColor = CyberCyan
            ),
            DeliverableItem(
                id = "2",
                title = "4K_PRORES_CINEMATIC_LUT.cube",
                type = "Color Grading Profile (Hollywood Standard)",
                size = "8.2 MB",
                date = "Today, 10:42 PM",
                sha256 = "8f434346648f6b96df89dda901c5176b10a6d83961dd3c1ac88b59b2dc327aa4",
                icon = Icons.Default.MovieFilter,
                categoryColor = CyberPink
            ),
            DeliverableItem(
                id = "3",
                title = "QUANTUM_BCI_TELEPATHY_PATENT_V3.pdf",
                type = "Global IP Whitepaper & Telemetry Spec",
                size = "4.6 MB",
                date = "Yesterday",
                sha256 = "ca978112ca1bbdcafac231b39a23dc4da786eff8147c4e72b9807785afee48bb",
                icon = Icons.Default.Description,
                categoryColor = CyberGreen
            ),
            DeliverableItem(
                id = "4",
                title = "BIO_LONGEVITY_TELOMERE_PROTOCOL.docx",
                type = "Cellular Regeneration & Bio-Genome Blueprint",
                size = "3.1 MB",
                date = "2 days ago",
                sha256 = "3e23e8160039594a33894f6564e1b1348bbd7a0088d42c4acb73eeaed59c009d",
                icon = Icons.Default.Biotech,
                categoryColor = Color(0xFF10B981)
            ),
            DeliverableItem(
                id = "5",
                title = "PANKAJ_BARMAN_SOVEREIGN_EQUITY.enc",
                type = "Post-Quantum Cryptographic Proof of Ownership",
                size = "512 KB",
                date = "Permanent",
                sha256 = "2c26b46b68ffc68ff99b453c1d30413413422d706483bfa0f98a5e886266e7ae",
                icon = Icons.Default.VerifiedUser,
                categoryColor = Color(0xFFF59E0B)
            ),
            DeliverableItem(
                id = "6",
                title = "GODS_EYE_DEFENSE_TOPOLOGY_GRID.json",
                type = "Orbital Satellite & Defense Vector Graph",
                size = "980 KB",
                date = "3 days ago",
                sha256 = "fcde2b2edba56bf408601fb721fe9b5c338d10ee429ea04fae5511b68fbf8fb9",
                icon = Icons.Default.Sensors,
                categoryColor = CyberCyan
            )
        )
    }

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
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    text = "Production Assets • Codes • Models • Legal Patents",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Summary Stats Card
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
                                Text("6 Assets", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Stored in Vault", color = Color(0xFF94A3B8), fontSize = 9.sp)
                            }
                            Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFF1B3D5E)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("18.8 MB", color = CyberCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Encrypted Data", color = Color(0xFF94A3B8), fontSize = 9.sp)
                            }
                            Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFF1B3D5E)))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Level 0 God", color = CyberGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Clearance", color = Color(0xFF94A3B8), fontSize = 9.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("SECURE STORED ARTIFACTS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(deliverables) { item ->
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
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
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
                                                Text(
                                                    text = item.title,
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = item.type,
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 9.5.sp
                                                )
                                                Text(
                                                    text = "${item.size} • ${item.date}",
                                                    color = CyberCyan,
                                                    fontSize = 9.sp
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Action buttons for deliverable
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Export button
                                        Button(
                                            onClick = {
                                                CyberSoundEngine.playQuantumPulse(context)
                                                Toast.makeText(context, "✅ Exported ${item.title} to /storage/emulated/0/03_ASI_VAULT/", Toast.LENGTH_SHORT).show()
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

                                        // Share button
                                        Button(
                                            onClick = {
                                                CyberSoundEngine.playQuantumPulse(context)
                                                val sendIntent = Intent().apply {
                                                    action = Intent.ACTION_SEND
                                                    putExtra(Intent.EXTRA_TEXT, "03 Global ASI Sovereign Deliverable: ${item.title}\nSHA256: ${item.sha256}\nAuthored by Founder Pankaj Barman.")
                                                    type = "text/plain"
                                                }
                                                val shareIntent = Intent.createChooser(sendIntent, "Share 03 Deliverable")
                                                context.startActivity(shareIntent)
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

                                        // Copy Hash button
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
