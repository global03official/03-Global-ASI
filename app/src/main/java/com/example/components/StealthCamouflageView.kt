package com.example.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun StealthCamouflageView(
    onUnlock: () -> Unit
) {
    var displayExpression by remember { mutableStateOf("0") }
    var historyExpression by remember { mutableStateOf("") }
    var secretBuffer by remember { mutableStateOf("") }

    val onButtonPress: (String) -> Unit = { label ->
        when (label) {
            "AC" -> {
                displayExpression = "0"
                historyExpression = ""
                secretBuffer = ""
            }
            "C" -> {
                if (displayExpression.length > 1) {
                    displayExpression = displayExpression.dropLast(1)
                } else {
                    displayExpression = "0"
                }
            }
            "=" -> {
                // Check secret PIN: "0303" or "03"
                if (secretBuffer == "0303" || secretBuffer == "03" || displayExpression == "0303" || displayExpression == "03") {
                    onUnlock()
                } else {
                    try {
                        val result = evaluateMath(displayExpression)
                        historyExpression = displayExpression
                        displayExpression = result
                    } catch (_: Exception) {
                        displayExpression = "Error"
                    }
                    secretBuffer = ""
                }
            }
            "sin" -> {
                val num = displayExpression.toDoubleOrNull() ?: 0.0
                historyExpression = "sin($displayExpression)"
                displayExpression = String.format("%.4f", sin(Math.toRadians(num)))
            }
            "cos" -> {
                val num = displayExpression.toDoubleOrNull() ?: 0.0
                historyExpression = "cos($displayExpression)"
                displayExpression = String.format("%.4f", cos(Math.toRadians(num)))
            }
            "tan" -> {
                val num = displayExpression.toDoubleOrNull() ?: 0.0
                historyExpression = "tan($displayExpression)"
                displayExpression = String.format("%.4f", tan(Math.toRadians(num)))
            }
            "√" -> {
                val num = displayExpression.toDoubleOrNull() ?: 0.0
                if (num >= 0) {
                    historyExpression = "√($displayExpression)"
                    displayExpression = String.format("%.4f", sqrt(num))
                } else {
                    displayExpression = "Error"
                }
            }
            "log" -> {
                val num = displayExpression.toDoubleOrNull() ?: 0.0
                if (num > 0) {
                    historyExpression = "log($displayExpression)"
                    displayExpression = String.format("%.4f", log10(num))
                } else {
                    displayExpression = "Error"
                }
            }
            "ln" -> {
                val num = displayExpression.toDoubleOrNull() ?: 0.0
                if (num > 0) {
                    historyExpression = "ln($displayExpression)"
                    displayExpression = String.format("%.4f", ln(num))
                } else {
                    displayExpression = "Error"
                }
            }
            "π" -> {
                displayExpression = "3.14159"
            }
            else -> {
                // Numbers & simple operators
                if (label in listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9")) {
                    secretBuffer += label
                }
                if (displayExpression == "0" && label !in listOf("+", "-", "×", "÷", ".")) {
                    displayExpression = label
                } else {
                    displayExpression += label
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF17171C))
            .padding(16.dp)
            .testTag("stealth_camouflage_view"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Subtle Title Bar (Tap to reveal secret unlock)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scientific Calculator",
                color = Color(0xFF71717A),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal
            )
            Text(
                text = "DEG",
                color = Color(0xFF52525B),
                fontSize = 12.sp,
                modifier = Modifier.clickable { onUnlock() }
            )
        }

        // Calculator Display
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = historyExpression,
                color = Color(0xFF71717A),
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                textAlign = TextAlign.End
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = displayExpression,
                color = Color.White,
                fontSize = if (displayExpression.length > 10) 36.sp else 48.sp,
                fontWeight = FontWeight.Light,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                textAlign = TextAlign.End
            )
        }

        // Keypad Grid
        val buttonRows = listOf(
            listOf("sin", "cos", "tan", "log", "ln"),
            listOf("π", "√", "(", ")", "÷"),
            listOf("AC", "C", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "=")
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sci Row 1
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("sin", "cos", "tan", "log", "ln").forEach { fn ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF27272A))
                            .clickable { onButtonPress(fn) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = fn, color = Color(0xFFA1A1AA), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Sci Row 2
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("π", "√", "(", ")", "%").forEach { fn ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF27272A))
                            .clickable { onButtonPress(fn) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = fn, color = Color(0xFFA1A1AA), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Standard Calc Rows
            val stdRows = listOf(
                listOf(CalcBtn("AC", Color(0xFFA5A5A5), Color.Black), CalcBtn("C", Color(0xFFA5A5A5), Color.Black), CalcBtn("%", Color(0xFFA5A5A5), Color.Black), CalcBtn("÷", Color(0xFFFF9F0A), Color.White)),
                listOf(CalcBtn("7", Color(0xFF333333), Color.White), CalcBtn("8", Color(0xFF333333), Color.White), CalcBtn("9", Color(0xFF333333), Color.White), CalcBtn("×", Color(0xFFFF9F0A), Color.White)),
                listOf(CalcBtn("4", Color(0xFF333333), Color.White), CalcBtn("5", Color(0xFF333333), Color.White), CalcBtn("6", Color(0xFF333333), Color.White), CalcBtn("-", Color(0xFFFF9F0A), Color.White)),
                listOf(CalcBtn("1", Color(0xFF333333), Color.White), CalcBtn("2", Color(0xFF333333), Color.White), CalcBtn("3", Color(0xFF333333), Color.White), CalcBtn("+", Color(0xFFFF9F0A), Color.White))
            )

            stdRows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { btn ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(CircleShape)
                                .background(btn.bg)
                                .clickable { onButtonPress(btn.text) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = btn.text, color = btn.fg, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Bottom Zero / Point / Equals Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF333333))
                        .clickable { onButtonPress("0") }
                        .padding(start = 24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(text = "0", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF333333))
                        .clickable { onButtonPress(".") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = ".", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF9F0A))
                        .clickable { onButtonPress("=") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "=", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Discrete exit indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onUnlock() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Stealth Camouflage Active • Type 0303 = or tap DEG to exit",
                color = Color(0xFF3F3F46),
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private data class CalcBtn(val text: String, val bg: Color, val fg: Color)

private fun evaluateMath(expr: String): String {
    val clean = expr.replace("×", "*").replace("÷", "/")
    return try {
        if (clean.contains("+")) {
            val s = clean.split("+")
            (s[0].trim().toDouble() + s[1].trim().toDouble()).toString()
        } else if (clean.contains("-")) {
            val s = clean.split("-")
            (s[0].trim().toDouble() - s[1].trim().toDouble()).toString()
        } else if (clean.contains("*")) {
            val s = clean.split("*")
            (s[0].trim().toDouble() * s[1].trim().toDouble()).toString()
        } else if (clean.contains("/")) {
            val s = clean.split("/")
            (s[0].trim().toDouble() / s[1].trim().toDouble()).toString()
        } else {
            clean
        }
    } catch (_: Exception) {
        clean
    }
}
