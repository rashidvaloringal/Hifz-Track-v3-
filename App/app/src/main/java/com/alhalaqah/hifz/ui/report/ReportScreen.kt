package com.alhalaqah.hifz.ui.report

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhalaqah.hifz.R
import com.alhalaqah.hifz.ui.HifzUiState
import com.alhalaqah.hifz.ui.theme.HifzColors
import com.alhalaqah.hifz.util.QuranConstants
import java.util.Calendar

@Composable
fun ReportScreen(
    state: HifzUiState,
    onClose: () -> Unit,
    onGeneratePdf: (studentId: String, periodLabel: String, fromDate: String?, toDate: String?) -> ByteArray,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedStudentId by remember { mutableStateOf(state.currentStudentId ?: "all") }
    var selectedRange by remember { mutableStateOf("custom") }
    var fromDate by remember { mutableStateOf(state.selectedLessonDate) }
    var toDate by remember { mutableStateOf(state.selectedLessonDate) }
    var stuMenuOpen by remember { mutableStateOf(false) }
    var rangeMenuOpen by remember { mutableStateOf(false) }
    var pendingPdf by remember { mutableStateOf<ByteArray?>(null) }

    fun chooseDate(current: String, onSelected: (String) -> Unit) {
        val parts = current.split("-")
        val cal = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, y, m, d ->
            onSelected(String.format("%04d-%02d-%02d", y, m + 1, d))
        }, year, month, day).show()
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bytes = pendingPdf
        pendingPdf = null
        if (uri == null || bytes == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri, "w")?.use { it.write(bytes); it.flush() }
                ?: error("Cannot open destination")
        }.onSuccess { onToast("PDF saved successfully") }
            .onFailure { onToast("PDF save failed: ${it.message}") }
    }

    val (effFrom, effTo) = remember(selectedRange, fromDate, toDate) {
        val cal = Calendar.getInstance()
        when (selectedRange) {
            "all" -> null to null
            "month" -> {
                val y = cal.get(Calendar.YEAR)
                val m = cal.get(Calendar.MONTH) + 1
                val last = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                String.format("%04d-%02d-01", y, m) to String.format("%04d-%02d-%02d", y, m, last)
            }
            "week" -> {
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val offset = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
                cal.add(Calendar.DAY_OF_YEAR, offset)
                val f = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                cal.add(Calendar.DAY_OF_YEAR, 6)
                val t = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                f to t
            }
            else -> fromDate to toDate
        }
    }

    val filteredLessons = remember(state.lessons, selectedStudentId, effFrom, effTo) {
        state.lessons.filter { l ->
            val matchStu = selectedStudentId == "all" || l.studentId == selectedStudentId
            val sD = l.startedDate.ifBlank { l.lessonDate }
            val eD = l.endedDate ?: l.endedAt?.take(10) ?: sD
            (effFrom == null || eD >= effFrom) && (effTo == null || sD <= effTo) && matchStu
        }.sortedBy { it.lessonDate }
    }
    val filteredMarks = remember(state.marks, selectedStudentId, effFrom, effTo) {
        state.marks.filter { m ->
            val matchStu = selectedStudentId == "all" || m.studentId == selectedStudentId
            val d = m.createdAt.take(10)
            matchStu && (effFrom == null || d >= effFrom) && (effTo == null || d <= effTo)
        }
    }
    val pagesCount = remember(filteredLessons) {
        filteredLessons.map { "${it.studentId}_${it.mushafId}_${it.toPage ?: it.fromPage}" }.toSet().size
    }
    val student = state.students.find { it.id == selectedStudentId }
    val reportCategories = state.settings.categories
    val reportDates = remember(filteredLessons) {
        filteredLessons.groupBy { it.startedDate.ifBlank { it.lessonDate } }.toSortedMap()
    }
    val studentPhoto = remember(student?.photoData) {
        student?.photoData?.takeIf { it.contains(",") }?.let { encoded ->
            runCatching {
                val bytes = Base64.decode(encoded.substringAfter(","), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val periodLabel = if (effFrom != null) {
        "${QuranConstants.formatDate(effFrom, state.settings.report.dateFormat)} — ${QuranConstants.formatDate(effTo, state.settings.report.dateFormat)}"
    } else "All Records"

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFE5E7E5))) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(HifzColors.Surface1)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = onClose) { Text(stringResource(R.string.back)) }

            Box {
                OutlinedButton(onClick = { stuMenuOpen = true }) {
                    Text(student?.name ?: stringResource(R.string.all_students_combined))
                }
                DropdownMenu(stuMenuOpen, { stuMenuOpen = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.all_students_combined)) }, onClick = { selectedStudentId = "all"; stuMenuOpen = false })
                    state.students.forEach { s ->
                        DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedStudentId = s.id; stuMenuOpen = false })
                    }
                }
            }

            Box {
                val lbl = when (selectedRange) {
                    "month" -> stringResource(R.string.current_month)
                    "week" -> stringResource(R.string.current_week)
                    "all" -> stringResource(R.string.all_records)
                    else -> stringResource(R.string.custom_range)
                }
                OutlinedButton(onClick = { rangeMenuOpen = true }) { Text(lbl) }
                DropdownMenu(rangeMenuOpen, { rangeMenuOpen = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.current_month)) }, onClick = { selectedRange = "month"; rangeMenuOpen = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.current_week)) }, onClick = { selectedRange = "week"; rangeMenuOpen = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.custom_range)) }, onClick = { selectedRange = "custom"; rangeMenuOpen = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.all_records)) }, onClick = { selectedRange = "all"; rangeMenuOpen = false })
                }
            }

            if (selectedRange == "custom") {
                OutlinedButton(onClick = { chooseDate(fromDate) { fromDate = it } }) {
                    Text("From: " + QuranConstants.formatDate(fromDate, state.settings.report.dateFormat))
                }
                OutlinedButton(onClick = { chooseDate(toDate) { toDate = it } }) {
                    Text("To: " + QuranConstants.formatDate(toDate, state.settings.report.dateFormat))
                }
            }

            Button(
                onClick = {
                    val bytes = onGeneratePdf(selectedStudentId, periodLabel, effFrom, effTo)
                    pendingPdf = bytes
                    val fileName = "Hifz Report - ${student?.name ?: "All Students"}.pdf"
                    savePdfLauncher.launch(fileName)
                },
                colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Gold500, contentColor = HifzColors.Emerald900)
            ) {
                Text(stringResource(R.string.save_as_pdf), fontWeight = FontWeight.Bold)
            }
        }

        // Paper Preview
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(4.dp))
                    .border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(4.dp))
                    .padding(16.dp)
            ) {
                Text(state.settings.institution.name, color = HifzColors.Emerald700, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                if (state.settings.institution.runBy.isNotBlank()) {
                    Text("Run by: ${state.settings.institution.runBy}", color = Color(0xFF555555), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Text(state.settings.institution.department, color = Color(0xFF777777), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text(state.settings.report.title, color = Color(0xFF1A1A1A), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = HifzColors.Emerald600, thickness = 2.dp)
                Spacer(Modifier.height(10.dp))

                // Keep the on-screen report metadata arrangement aligned with the exported PDF.
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFFF7F7F4), RoundedCornerShape(6.dp)).border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(6.dp)).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (studentPhoto != null) {
                        Image(studentPhoto, contentDescription = "Student photo", contentScale = ContentScale.Crop,
                            modifier = Modifier.size(76.dp).clip(RoundedCornerShape(9.dp)).border(1.dp, Color(0xFFC5A059), RoundedCornerShape(9.dp)))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Roll No: ${student?.roll?.ifBlank { "-" } ?: "All"}", color = Color(0xFF1A1A1A), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Name: ${student?.name ?: "All Students"}", color = Color(0xFF1A1A1A), fontSize = 11.5.sp)
                        Text("Class: ${student?.className?.ifBlank { "-" } ?: "-"}", color = Color(0xFF1A1A1A), fontSize = 11.5.sp)
                        Text("Mushaf: ${student?.let { QuranConstants.MUSHAFS[it.mushafId]?.name ?: it.mushafId } ?: "All"}", color = Color(0xFF1A1A1A), fontSize = 11.5.sp)
                        Text("Period: $periodLabel", color = Color(0xFF555555), fontSize = 11.sp)
                        Text("Generated: ${QuranConstants.formatDate(QuranConstants.todayIso(), state.settings.report.dateFormat)}", color = Color(0xFF555555), fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))
                if (reportDates.isEmpty()) {
                    Text("No records.", color = Color(0xFF888888), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(20.dp))
                } else {
                    Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        val dateWidth = 82.dp
                        val categoryWidth = 118.dp
                        Row(Modifier.width(dateWidth + categoryWidth * reportCategories.size).background(HifzColors.Emerald700)) {
                            Box(Modifier.width(dateWidth).padding(6.dp), contentAlignment = Alignment.Center) {
                                Text("Date", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            reportCategories.forEach { cat ->
                                Column(Modifier.width(categoryWidth).padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(cat.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(cat.label, color = Color.White.copy(alpha = 0.85f), fontSize = 8.sp)
                                }
                            }
                        }
                        reportDates.forEach { (date, dayLessons) ->
                            Row(Modifier.width(dateWidth + categoryWidth * reportCategories.size)) {
                                Box(Modifier.width(dateWidth).border(0.5.dp, Color(0xFFCCCCCC)).padding(6.dp), contentAlignment = Alignment.TopCenter) {
                                    Text(QuranConstants.formatDate(date, state.settings.report.dateFormat), color = Color(0xFF333333), fontSize = 9.sp)
                                }
                                reportCategories.forEach { cat ->
                                    Column(Modifier.width(categoryWidth).border(0.5.dp, Color(0xFFCCCCCC)).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        val entries = dayLessons.filter { it.categoryId == cat.id }
                                        if (entries.isEmpty()) {
                                            Text("—", color = Color(0xFF888888), fontSize = 10.sp)
                                        } else entries.forEach { lesson ->
                                            Text("From", color = HifzColors.Emerald700, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            Text("${lesson.fromSurah.ifBlank { "-" }} · ${lesson.fromAyah ?: "-"}", color = HifzColors.Emerald700, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                            Text("Page ${lesson.fromPage ?: "-"}", color = HifzColors.Emerald700, fontSize = 8.sp)
                                            Spacer(Modifier.height(4.dp))
                                            Text("To", color = HifzColors.Emerald700, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            Text(if (lesson.endedAt != null) "${lesson.toSurah.ifBlank { "-" }} · ${lesson.toAyah ?: "-"}" else "Not completed", color = Color(0xFF555555), fontSize = 10.sp, textAlign = TextAlign.Center)
                                            Text("Page ${if (lesson.endedAt != null) lesson.toPage ?: "-" else "-"}", color = HifzColors.Emerald700, fontSize = 8.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    "SUMMARY",
                    color = HifzColors.Emerald700,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(7.dp))
                HorizontalDivider(color = Color(0xFFD7E2DC), thickness = 1.dp)
                Spacer(Modifier.height(10.dp))
                if (state.settings.report.layoutStyle == "classic") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SummaryTile("Lessons", filteredLessons.size.toString(), Modifier.weight(1f))
                        SummaryTile("Pages", pagesCount.toString(), Modifier.weight(1f))
                        SummaryTile("Ghalat", filteredMarks.count { it.type == "ghalat" }.toString(), Modifier.weight(1f))
                        SummaryTile("Tajweed", filteredMarks.count { it.type == "tajweed" }.toString(), Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryTile("Lessons", filteredLessons.size.toString(), Modifier.weight(1f))
                            SummaryTile("Pages", pagesCount.toString(), Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryTile("Ghalat", filteredMarks.count { it.type == "ghalat" }.toString(), Modifier.weight(1f))
                            SummaryTile("Tajweed", filteredMarks.count { it.type == "tajweed" }.toString(), Modifier.weight(1f))
                        }
                    }
                }

                if (state.settings.report.teacherSignature) {
                    Spacer(Modifier.height(28.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            HorizontalDivider(Modifier.padding(bottom = 4.dp), color = Color(0xFF555555))
                            Text("Teacher${state.settings.institution.teacher.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}", color = Color(0xFF555555), fontSize = 10.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            HorizontalDivider(Modifier.padding(bottom = 4.dp), color = Color(0xFF555555))
                            Text(state.settings.institution.department, color = Color(0xFF555555), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0xFFF7F7F4), RoundedCornerShape(6.dp))
            .border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(6.dp))
            .padding(vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = HifzColors.Emerald700, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
        Text(label.uppercase(), color = Color(0xFF777777), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}
