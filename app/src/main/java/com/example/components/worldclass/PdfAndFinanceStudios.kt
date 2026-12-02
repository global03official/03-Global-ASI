package com.example.components.worldclass

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.pow

@Composable
fun PhotoToPdfStudioSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var docTitle by remember { mutableStateOf("03_Document_${System.currentTimeMillis() % 10000}") }
    var isBuilding by remember { mutableStateOf(false) }
    var savedUri by remember { mutableStateOf<Uri?>(null) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            savedUri = null
            savedMessage = "${uris.size} photo(s) ready for PDF conversion"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("MULTI-PHOTO TO A4 PDF CONVERTER", color = CyberYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = docTitle,
            onValueChange = { docTitle = it.replace("/", "_") },
            label = { Text("PDF File Name", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("pdf_filename_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberCyan,
                unfocusedBorderColor = CyberBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("pick_pdf_photos_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (selectedUris.isEmpty()) "Pick 1-10 Photos" else "${selectedUris.size} Picked", fontSize = 11.5.sp)
            }
            if (selectedUris.isNotEmpty()) {
                OutlinedButton(
                    onClick = { selectedUris = emptyList(); savedUri = null; savedMessage = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Clear", fontSize = 11.5.sp, color = CyberRed)
                }
            }
        }

        Button(
            onClick = {
                if (selectedUris.isEmpty()) {
                    Toast.makeText(context, "Select 1 or more photos first", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                isBuilding = true
                scope.launch {
                    val result = buildPdfFromUris(context, selectedUris, docTitle.ifBlank { "03_Global_ASI_Doc" })
                    isBuilding = false
                    if (result != null) {
                        savedUri = result.first
                        savedMessage = result.second
                        CyberSoundEngine.playQuantumPulse(context)
                    } else {
                        Toast.makeText(context, "Could not build PDF from selected photos", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = !isBuilding,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_pdf_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (isBuilding) "CREATING PDF..." else "CREATE A4 PDF (${selectedUris.size} PAGES)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        savedMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF071B2E))
                    .border(1.dp, if (savedUri != null) CyberGreen else CyberCyan, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(msg, color = if (savedUri != null) CyberGreen else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    savedUri?.let { pdfUri ->
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, pdfUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
                                }.onFailure {
                                    Toast.makeText(context, "PDF saved in Downloads/03GlobalASI", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share / Send PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}

private suspend fun buildPdfFromUris(
    context: Context,
    uris: List<Uri>,
    baseName: String
): Pair<Uri?, String>? = withContext(Dispatchers.IO) {
    val pdfDoc = PdfDocument()
    var pageNum = 0
    try {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28
        val footerPaint = Paint().apply {
            color = AndroidColor.GRAY
            textSize = 9f
        }

        uris.forEach { uri ->
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@forEach
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1600 || bounds.outHeight / sampleSize > 2200) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp: Bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return@forEach

            pageNum++
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(AndroidColor.WHITE)

            val availW = (pageWidth - margin * 2).toFloat()
            val availH = (pageHeight - margin * 2 - 20).toFloat()
            val scale = minOf(availW / bmp.width.coerceAtLeast(1), availH / bmp.height.coerceAtLeast(1))
            val drawW = (bmp.width * scale).toInt()
            val drawH = (bmp.height * scale).toInt()
            val left = ((pageWidth - drawW) / 2)
            val top = ((pageHeight - 20 - drawH) / 2)

            canvas.drawBitmap(bmp, null, Rect(left, top, left + drawW, top + drawH), null)
            canvas.drawText("03 Global ASI • Page $pageNum", margin.toFloat(), (pageHeight - 12).toFloat(), footerPaint)
            pdfDoc.finishPage(page)
            bmp.recycle()
        }

        if (pageNum == 0) {
            pdfDoc.close()
            return@withContext null
        }

        val fileName = "${baseName.take(40)}.pdf"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/03GlobalASI")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    pdfDoc.writeTo(out)
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                pdfDoc.close()
                return@withContext uri to "✅ Saved $fileName ($pageNum pages) in Downloads/03GlobalASI!"
            }
        }

        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { pdfDoc.writeTo(it) }
        pdfDoc.close()
        return@withContext null to "✅ Saved $fileName ($pageNum pages) to App Documents!"
    } catch (_: Exception) {
        runCatching { pdfDoc.close() }
        null
    }
}

private data class KhataEntry(
    val id: String,
    val note: String,
    val amount: Double,
    val isCredit: Boolean
)

@Composable
fun EmiAndKhataStudioSection() {
    val context = LocalContext.current
    var activeMode by remember { mutableIntStateOf(0) } // 0 = Loan EMI & SIP, 1 = Dukaan Khata

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeMode == 0,
                onClick = { activeMode = 0 },
                label = { Text("Loan EMI & SIP", fontSize = 11.5.sp) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = activeMode == 1,
                onClick = { activeMode = 1 },
                label = { Text("Dukaan Khata Ledger", fontSize = 11.5.sp) },
                modifier = Modifier.weight(1f)
            )
        }

        if (activeMode == 0) {
            var isSip by remember { mutableStateOf(false) }
            var amountStr by remember { mutableStateOf("500000") }
            var rateStr by remember { mutableStateOf("9.5") }
            var monthsStr by remember { mutableStateOf("36") }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !isSip, onClick = { isSip = false; amountStr = "500000"; rateStr = "9.5"; monthsStr = "36" }, label = { Text("Loan EMI ₹", fontSize = 11.sp) })
                FilterChip(selected = isSip, onClick = { isSip = true; amountStr = "5000"; rateStr = "12"; monthsStr = "60" }, label = { Text("Monthly SIP ₹", fontSize = 11.sp) })
            }

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(if (isSip) "Monthly SIP Investment (₹)" else "Loan Principal (₹)", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("finance_amount_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rateStr,
                    onValueChange = { rateStr = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Annual Rate %", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = monthsStr,
                    onValueChange = { monthsStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Months", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }

            val p = (amountStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            val annualRate = (rateStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
            val n = (monthsStr.toIntOrNull() ?: 12).coerceIn(1, 600)
            val r = annualRate / 12.0 / 100.0

            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberGreen, RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isSip) {
                        val emi = if (r == 0.0) p / n else p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1)
                        val totalPayable = emi * n
                        val totalInterest = (totalPayable - p).coerceAtLeast(0.0)
                        Text(String.format(Locale.US, "Monthly EMI: ₹%,.0f", emi), color = CyberYellow, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text(String.format(Locale.US, "Total Interest: ₹%,.0f", totalInterest), color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        Text(String.format(Locale.US, "Total Payable (%d mo): ₹%,.0f", n, totalPayable), color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        val invested = p * n
                        val fv = if (r == 0.0) invested else p * (((1 + r).pow(n) - 1) / r) * (1 + r)
                        val gains = (fv - invested).coerceAtLeast(0.0)
                        Text(String.format(Locale.US, "Estimated Maturity Value: ₹%,.0f", fv), color = CyberGreen, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(String.format(Locale.US, "Invested Amount: ₹%,.0f", invested), color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        Text(String.format(Locale.US, "Estimated Wealth Gain: +₹%,.0f", gains), color = CyberCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val prefs = remember { context.getSharedPreferences("asi_khata_ledger", Context.MODE_PRIVATE) }
            var entries by remember { mutableStateOf(loadKhataEntries(prefs.getString("entries_v1", "") ?: "")) }
            var noteInput by remember { mutableStateOf("") }
            var amtInput by remember { mutableStateOf("") }

            fun persist(updated: List<KhataEntry>) {
                entries = updated
                val raw = updated.joinToString("\n") { "${it.id}|${if (it.isCredit) 1 else 0}|${it.amount}|${it.note.replace("|", " ").replace("\n", " ")}" }
                prefs.edit().putString("entries_v1", raw).apply()
            }

            val totalCredit = entries.filter { it.isCredit }.sumOf { it.amount }
            val totalDebit = entries.filter { !it.isCredit }.sumOf { it.amount }
            val netBalance = totalCredit - totalDebit

            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF071B2E)).border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Column {
                        Text("CREDIT (+)", color = CyberGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "₹%,.0f", totalCredit), color = CyberGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("DEBIT (-)", color = CyberRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "₹%,.0f", totalDebit), color = CyberRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("NET BALANCE", color = CyberYellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "₹%,.0f", netBalance), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Name / Item", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                OutlinedTextField(
                    value = amtInput,
                    onValueChange = { amtInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("₹ Amount", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CyberCyan, unfocusedBorderColor = CyberBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val amt = amtInput.toDoubleOrNull() ?: 0.0
                        if (amt <= 0.0) { Toast.makeText(context, "Enter amount", Toast.LENGTH_SHORT).show(); return@Button }
                        persist(listOf(KhataEntry("${System.currentTimeMillis()}", noteInput.ifBlank { "Income" }, amt, true)) + entries)
                        noteInput = ""; amtInput = ""
                        CyberSoundEngine.playTactileChime(context)
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("khata_credit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen, contentColor = Color.Black)
                ) { Text("+ Mila (Credit)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }

                Button(
                    onClick = {
                        val amt = amtInput.toDoubleOrNull() ?: 0.0
                        if (amt <= 0.0) { Toast.makeText(context, "Enter amount", Toast.LENGTH_SHORT).show(); return@Button }
                        persist(listOf(KhataEntry("${System.currentTimeMillis()}", noteInput.ifBlank { "Expense" }, amt, false)) + entries)
                        noteInput = ""; amtInput = ""
                        CyberSoundEngine.playTactileChime(context)
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("khata_debit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberRed, contentColor = Color.White)
                ) { Text("- Kharch (Debit)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }

            entries.take(8).forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF091B2E)).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(entry.note, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(
                        text = (if (entry.isCredit) "+₹" else "-₹") + String.format(Locale.US, "%.0f", entry.amount),
                        color = if (entry.isCredit) CyberGreen else CyberRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { persist(entries.filterNot { it.id == entry.id }) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color(0xFF64748B), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private fun loadKhataEntries(raw: String): List<KhataEntry> {
    if (raw.isBlank()) return emptyList()
    return raw.lines().mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size < 4) null
        else KhataEntry(
            id = parts[0],
            isCredit = parts[1] == "1",
            amount = parts[2].toDoubleOrNull() ?: 0.0,
            note = parts[3]
        )
    }
}
