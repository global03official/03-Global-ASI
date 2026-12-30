package com.example.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.FactoryData
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel
import com.example.viewmodel.NavigationTab

@Composable
fun ASIBotScreen(
    viewModel: AsiViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.chatMessages.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val quotaState by viewModel.dailyQuotaState.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))

                // Top Header Card (03 ASI Bot + Rainbow Pill)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF07192C))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0C3050)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SmartToy,
                                    contentDescription = "Bot",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "03 ASI Bot",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Text • Photos • Videos • Real-Time Neural Vision",
                                    color = Color(0xFF38BDF8),
                                    fontSize = 10.5.sp
                                )
                            }
                        }

                        // Rainbow Vertical Pill: 0 3 🎤 A I
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    1.5.dp,
                                    Brush.sweepGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPink)),
                                    RoundedCornerShape(16.dp)
                                )
                                .background(Color(0xFF0A1526))
                                .clickable { viewModel.setTab(NavigationTab.VOICE_03_AI) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "0", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(text = "3", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Icon(imageVector = Icons.Default.Mic, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(12.dp))
                                Text(text = "A", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(text = "I", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Rainbow Bordered Banner (03 AI - Full Display)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(CyberPink, CyberYellow, CyberGreen, CyberCyan, CyberPurple)),
                            RoundedCornerShape(14.dp)
                        )
                        .background(Color(0xFF0B1B2C))
                        .clickable { viewModel.setTab(NavigationTab.VOICE_03_AI) }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0C385C)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Mic, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "03 AI",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF0D3658))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "FULL DISPLAY",
                                        color = CyberCyan,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Boliye 'Hello 03, mujhe problem hai' - Har bhasha me bolega",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }

            // Multi-Lingual Engine Selection Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val languages = listOf(
                        "Hindi" to "🇮🇳 हिन्दी",
                        "English" to "🇬🇧 English",
                        "Bengali" to "🇮🇳 বাংলা",
                        "Assamese" to "🇮🇳 অসমীয়া"
                    )
                    languages.forEach { (code, label) ->
                        val isSel = selectedLang == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) Color(0xFF0C2F4D) else Color(0xFF071524))
                                .border(
                                    1.dp,
                                    if (isSel) CyberCyan else Color(0xFF132A44),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    CyberSoundEngine.playTactileChime(context)
                                    viewModel.setLanguage(code)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSel) CyberCyan else Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item {
                com.example.components.DailyQuotaCompactStrip(
                    status = quotaState.chatAndVoice,
                    tier = quotaState.tier,
                    onUpgradeClick = { viewModel.toggleSubscriptionDialog(true) }
                )
            }

            // Chat Messages
            items(messages) { msg ->
                ChatBubbleRow(msg = msg)
            }

            if (isGenerating) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = CyberCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "03 ASI synthesising response...",
                            color = CyberCyan,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Section: QUICK ACTIONS (TAP TO EXECUTE IMMEDIATELY)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            Text(
                text = "QUICK ACTIONS (TAP TO EXECUTE IMMEDIATELY)",
                color = Color(0xFF64748B),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF091B2E))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(10.dp))
                        .clickable {
                            val photoItem = FactoryData.allFactories.firstOrNull { it.id == "photo_studio" }
                            if (photoItem != null) viewModel.openStudioModal(photoItem)
                        }
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "📸 03 Photo Studio Pro (New)",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF091B2E))
                        .border(1.dp, Color(0xFF133252), RoundedCornerShape(10.dp))
                        .clickable {
                            val videoItem = FactoryData.allFactories.firstOrNull { it.id == "video_studio" }
                            if (videoItem != null) viewModel.openStudioModal(videoItem)
                        }
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🎬 Video Edit Kaise Karei",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Row 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val actionList = listOf(
                    Triple("🖼️ Photo", Icons.Default.Image) {
                        val photoItem = FactoryData.allFactories.firstOrNull { it.id == "photo_studio" }
                        if (photoItem != null) viewModel.openStudioModal(photoItem)
                    },
                    Triple("📷 Camera", Icons.Default.CameraAlt) {
                        viewModel.toggleNeuralVisionDialog(true)
                    },
                    Triple("📹 Video 4K", Icons.Default.Videocam) {
                        val videoItem = FactoryData.allFactories.firstOrNull { it.id == "video_studio" }
                        if (videoItem != null) viewModel.openStudioModal(videoItem)
                    },
                    Triple("🎙️ Voice Mic", Icons.Default.Mic) {
                        viewModel.setTab(NavigationTab.VOICE_03_AI)
                    }
                )

                actionList.forEach { (label, _, action) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF081A2D))
                            .border(1.dp, Color(0xFF133252), RoundedCornerShape(10.dp))
                            .clickable { action() }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Input Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF081829))
                    .border(1.dp, Color(0xFF133252), RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = "Type message or ask 03 asi...",
                        color = Color(0xFF64748B),
                        fontSize = 13.sp
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = Color.White,
                        fontSize = 13.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(CyberCyan)
                    .clickable {
                        if (inputText.isNotBlank()) {
                            CyberSoundEngine.playCyberChime(context)
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubbleRow(msg: ChatMessage) {
    if (msg.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .background(Color(0xFF0F3254))
                    .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = msg.text,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF082740)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .background(Color(0xFF081829))
                    .border(1.dp, Color(0xFF133252), RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                    .padding(start = 12.dp, top = 12.dp, end = 6.dp, bottom = 4.dp)
            ) {
                Column {
                    Text(
                        text = msg.text,
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        com.example.components.ReportAiContentButton(
                            sourceScreen = "03 ASI Chat",
                            contentExcerpt = msg.text,
                            compactIconOnly = true
                        )
                    }
                }
            }
        }
    }
}
