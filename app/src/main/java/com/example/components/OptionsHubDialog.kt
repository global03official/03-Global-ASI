package com.example.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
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
import com.example.data.HubOptionItem
import com.example.data.HubOptionsCatalog
import com.example.ui.theme.*
import com.example.util.CyberSoundEngine
import com.example.viewmodel.AsiViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptionsHubDialog(
    viewModel: AsiViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val allHubOptions = remember { HubOptionsCatalog.allOptions }

    val categoryMatches: (HubOptionItem, String) -> Boolean = { item, filter ->
        when (filter) {
            "ALL" -> true
            "Photo Tools" -> item.category == "Photo Tools" || item.category == "Photo & Video"
            else -> item.category == filter
        }
    }

    val filteredOptions = remember(selectedFilter, searchQuery) {
        allHubOptions.filter { item ->
            val matchesCategory = categoryMatches(item, selectedFilter)
            val matchesSearch = if (searchQuery.isBlank()) true else {
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true) ||
                item.badge.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true)
            }
            matchesCategory && matchesSearch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBackground)
                .testTag("options_hub_surface"),
            color = CyberBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(CyberCyan.copy(alpha = 0.3f), CyberPink.copy(alpha = 0.2f))
                                    )
                                )
                                .border(1.dp, CyberCyan, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "Options Hub",
                                tint = CyberCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "03 OPTIONS HUB",
                                    color = CyberTextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CyberGreen.copy(alpha = 0.2f))
                                        .border(1.dp, CyberGreen, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${allHubOptions.size} ACTIVE",
                                        color = CyberGreen,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "Pankaj Barman • Tap any tool to launch immediately",
                                color = Color(0xFF38BDF8),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_options_hub_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = CyberTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search across all ${allHubOptions.size} options & tools...",
                            color = Color(0xFF64748B),
                            fontSize = 12.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color(0xFF1E3A5F),
                        focusedTextColor = CyberTextPrimary,
                        unfocusedTextColor = CyberTextPrimary,
                        cursorColor = CyberCyan
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category Filter Chips Row with exact dynamic counts
                val categories = remember(allHubOptions) {
                    listOf(
                        "ALL" to "All (${allHubOptions.size})",
                        "AI Work Agents" to "Agents (${allHubOptions.count { it.category == "AI Work Agents" }})",
                        "Photo Tools" to "Photo (${allHubOptions.count { it.category == "Photo Tools" || it.category == "Photo & Video" }})",
                        "Video Tools" to "Video (${allHubOptions.count { it.category == "Video Tools" }})",
                        "Super Intelligence" to "Super Intel (${allHubOptions.count { it.category == "Super Intelligence" }})",
                        "Planetary & Quantum" to "Planetary (${allHubOptions.count { it.category == "Planetary & Quantum" }})",
                        "Space & Defense" to "Space & Defense (${allHubOptions.count { it.category == "Space & Defense" }})",
                        "Quantum & Security" to "Quantum & Sec (${allHubOptions.count { it.category == "Quantum & Security" }})",
                        "Security & Vault" to "Security (${allHubOptions.count { it.category == "Security & Vault" }})"
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (catKey, catLabel) ->
                        FilterChip(
                            label = catLabel,
                            isSelected = selectedFilter == catKey,
                            onClick = {
                                CyberSoundEngine.playTactileChime(context)
                                selectedFilter = catKey
                            }
                        )
                    }
                }

                // Options List
                if (filteredOptions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No options found for \"$searchQuery\"",
                                color = CyberTextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = "ALL"
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF132D48),
                                    contentColor = CyberCyan
                                )
                            ) {
                                Text("Reset Filters", fontSize = 12.sp)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredOptions, key = { it.id }) { option ->
                            val optionAccent = when (option.category) {
                                "Photo Tools", "Photo & Video" -> Color(0xFF38BDF8)
                                "Video Tools" -> Color(0xFFA78BFA)
                                "AI Work Agents" -> Color(0xFFFBBF24)
                                "Super Intelligence" -> CyberCyan
                                "Planetary & Quantum" -> Color(0xFF34D399)
                                "Space & Defense" -> Color(0xFF2DD4BF)
                                "Quantum & Security" -> Color(0xFFF43F5E)
                                else -> Color(0xFFFB7185)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color(0xFF142B44), RoundedCornerShape(14.dp))
                                    .background(CyberCardBg)
                                    .clickable {
                                        CyberSoundEngine.playTactileChime(context)
                                        onDismiss()
                                        option.onLaunch(viewModel, context)
                                    }
                                    .padding(14.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(optionAccent.copy(alpha = 0.14f))
                                                .border(1.dp, optionAccent.copy(alpha = 0.45f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = option.icon,
                                                contentDescription = option.title,
                                                tint = optionAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Text(
                                            text = option.title,
                                            color = CyberTextPrimary,
                                            fontSize = 13.5.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = option.category,
                                            color = optionAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterVertically)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(optionAccent.copy(alpha = 0.14f))
                                                .border(1.dp, optionAccent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = option.badge,
                                                color = optionAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = option.description,
                                        color = CyberTextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Button(
                                            onClick = {
                                                CyberSoundEngine.playTactileChime(context)
                                                onDismiss()
                                                option.onLaunch(viewModel, context)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CyberCyan,
                                                contentColor = Color.Black
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = "LAUNCH TOOL →",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                1.dp,
                if (isSelected) CyberCyan else Color(0xFF19324C),
                RoundedCornerShape(14.dp)
            )
            .background(if (isSelected) Color(0xFF0E3250) else Color(0xFF091624))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) CyberCyan else CyberTextSecondary,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
