package com.example.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel

@Composable
fun ASIMatrixScreen(
    viewModel: AsiViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val category by viewModel.matrixCategory.collectAsState()
    val prompt by viewModel.matrixPrompt.collectAsState()
    val isExecuting by viewModel.isMatrixExecuting.collectAsState()
    val matrixOutput by viewModel.matrixOutput.collectAsState()
    val matrixHistory by viewModel.matrixHistory.collectAsState()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var showBookmarkedOnly by remember { mutableStateOf(false) }
    val displayedHistory = remember(matrixHistory, showBookmarkedOnly) {
        if (showBookmarkedOnly) matrixHistory.filter { it.isBookmarked } else matrixHistory
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Pills (Physics & Thermodynamics | Pure Logic & Math)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val categories = listOf("Physics & Thermodynamics", "Pure Logic & Math")
                categories.forEach { cat ->
                    val isSel = category == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSel) CyberCyan else Color(0xFF091B2C))
                            .border(1.dp, if (isSel) CyberCyan else Color(0xFF142B42), RoundedCornerShape(20.dp))
                            .clickable { viewModel.setMatrixCategory(cat) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            color = if (isSel) Color.Black else Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Dilemma / Prompt Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFF0284C7), RoundedCornerShape(16.dp))
                    .background(Color(0xFF061524))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "⚡ ", fontSize = 13.sp)
                            Text(
                                text = "TASK / PHYSICAL DILEMMA",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Text(
                            text = category,
                            color = CyberCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF081A2D))
                            .border(1.dp, Color(0xFF133252), RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = prompt,
                            onValueChange = { viewModel.setMatrixPrompt(it) },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Color.White,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    com.example.components.DailyQuotaCompactStrip(
                        status = quotaState.vipAiLabs,
                        tier = quotaState.tier,
                        onUpgradeClick = { viewModel.toggleSubscriptionDialog(true) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            CyberSoundEngine.playQuantumPulse(context)
                            viewModel.executeMatrixEngine()
                        },
                        enabled = !isExecuting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "➤ ", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isExecuting) "CALCULATING CAUSAL GRAPH..." else "EXECUTE 03 GLOBAL ASI ENGINE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    if (matrixOutput != null) {
                        val out = matrixOutput.orEmpty()
                        val isError = out.startsWith("⚠️")
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF09253F))
                                .border(1.dp, if (isError) CyberRed else CyberGreen, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = out,
                                    color = if (isError) CyberRed else Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                                if (!isExecuting && !isError && out.isNotBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("03 Matrix Analysis", out))
                                                Toast.makeText(context, "Analysis copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Copy Analysis", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.launchAgentWithPreset(
                                                    com.example.data.AgentRole.OMNI_WORK_AGENT,
                                                    "Turn this analysis into a packaged deliverable:\n$out"
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple)
                                        ) {
                                            Text("Package via Agent →", fontSize = 11.sp, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section: PRESET REASONING CHALLENGES
        item {
            Text(
                text = "PRESET REASONING CHALLENGES",
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }

        // 2 Preset Cards Side by Side
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Recursive Reasoner Swarm
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                        .background(Color(0xFF07192C))
                        .clickable {
                            viewModel.setMatrixPrompt("Recursive multi-agent swarm: Prove P vs NP edge-case bounds under quantum adiabatic theorem...")
                        }
                        .padding(12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0C2C4A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.SmartToy, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF0D3356))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(text = "Multi-Agent", color = CyberCyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Recursive Reasoner\nSwarm", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Multi-agent coordination, cause-and-effect", color = Color(0xFF94A3B8), fontSize = 10.5.sp, lineHeight = 13.sp)
                    }
                }

                // Chronos Timeline
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                        .background(Color(0xFF07192C))
                        .clickable {
                            viewModel.setMatrixPrompt("Chronos branching simulator: Model 2030 geopolitical energy transition shifts under nuclear fusion parity...")
                        }
                        .padding(12.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0D3328)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, tint = CyberGreen, modifier = Modifier.size(18.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF0A3C2B))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text(text = "Chronos", color = CyberGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Chronos Timeline\nSimulator", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Predictive timeline, cause-and-effect", color = Color(0xFF94A3B8), fontSize = 10.5.sp, lineHeight = 13.sp)
                    }
                }
            }
        }

        // Section: REASONING LOGS ARCHIVE
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🔄 ", fontSize = 13.sp)
                    Text(
                        text = "REASONING LOGS ARCHIVE",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                val bookmarkedCount = remember(matrixHistory) { matrixHistory.count { it.isBookmarked } }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showBookmarkedOnly = !showBookmarkedOnly }
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .testTag("matrix_logs_filter_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showBookmarkedOnly) "Bookmarked ($bookmarkedCount)" else "All Logs (${matrixHistory.size})",
                        color = if (showBookmarkedOnly) Color(0xFFFACC15) else CyberCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Reasoning Log Items (Real session history)
        if (displayedHistory.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF132B44), RoundedCornerShape(12.dp))
                        .background(Color(0xFF071728))
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (showBookmarkedOnly && matrixHistory.isNotEmpty()) {
                            "No bookmarked reasoning logs yet — tap the Bookmark icon on any log or tap above to view All Logs."
                        } else {
                            "No Matrix runs saved yet — tap 'EXECUTE 03 GLOBAL ASI ENGINE' above to run live analysis."
                        },
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(displayedHistory, key = { it.id }) { logItem ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF132B44), RoundedCornerShape(12.dp))
                        .background(Color(0xFF071728))
                        .clickable { viewModel.selectMatrixHistoryItem(logItem) }
                        .padding(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF092944))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = logItem.category,
                                    color = CyberCyan,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = logItem.timestamp,
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = logItem.title,
                                color = CyberCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.toggleMatrixBookmark(logItem.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (logItem.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Bookmark",
                                        tint = if (logItem.isBookmarked) CyberCyan else Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteMatrixLog(logItem.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
