package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.FactoryData
import com.example.data.HubOptionsCatalog
import com.example.ui.theme.CyberCyan

@Composable
fun SystemTelemetryDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, Color(0xFF133654), RoundedCornerShape(20.dp))
                .background(Color(0xFF071422))
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                text = "03 Global ASI System",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Core Telemetry & Architecture",
                                color = CyberCyan,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                TelemetryItemRow(label = "System\nRelease", value = "03 Global ASI v9.5 Sovereign", valueColor = Color.White)
                Spacer(modifier = Modifier.height(10.dp))

                TelemetryItemRow(label = "Executive\nLeadership", value = "Pankaj Barman (Founder & CEO)", valueColor = CyberCyan)
                Spacer(modifier = Modifier.height(10.dp))

                TelemetryItemRow(label = "Active Options", value = "${HubOptionsCatalog.allOptions.size} Options Operational", valueColor = CyberCyan)
                Spacer(modifier = Modifier.height(10.dp))

                TelemetryItemRow(label = "Production\nFactories", value = "${FactoryData.allFactories.size} Production Factories", valueColor = Color.White)
                Spacer(modifier = Modifier.height(10.dp))

                TelemetryItemRow(label = "Specialized AI Engines", value = "60 Parallel Engines", valueColor = Color.White)
                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Dark Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF040B13))
                        .border(1.dp, Color(0xFF0D253A), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Web Scanner, 5-AI War Room, Jarvis Voice, Code Sandbox, BCI, TruthLens",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 20.sp
                    )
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
                fontSize = 11.5.sp,
                lineHeight = 14.sp
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
