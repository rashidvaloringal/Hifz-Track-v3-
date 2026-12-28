package com.alhalaqah.hifz.ui.modals

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.alhalaqah.hifz.R
import com.alhalaqah.hifz.data.model.LessonBoundary
import com.alhalaqah.hifz.data.model.LessonCategory
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.QuranWord
import com.alhalaqah.hifz.data.model.StudentEntity
import com.alhalaqah.hifz.ui.theme.HifzColors
import com.alhalaqah.hifz.util.QuranConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentModal(
    existing: StudentEntity?,
    existingSecondMushaf: String?,
    defaultMushaf: String,
    onDismiss: () -> Unit,
    onSave: (roll: String, name: String, className: String, primary: String, second: String?, notes: String, photoData: String) -> Unit
) {
    val context = LocalContext.current
    var roll by remember(existing) { mutableStateOf(existing?.roll ?: "") }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var className by remember(existing) { mutableStateOf(existing?.className ?: "") }
    var primaryMushaf by remember(existing) { mutableStateOf(existing?.mushafId ?: defaultMushaf) }
    var secondMushaf by remember(existing) { mutableStateOf(existingSecondMushaf ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var photoData by remember(existing) { mutableStateOf(existing?.photoData ?: "") }
    var primaryExpanded by remember { mutableStateOf(false) }
    var secondExpanded by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                if (bytes.size <= 8 * 1024 * 1024) {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    photoData = "data:$mime;base64,$b64"
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HifzColors.Surface1, RoundedCornerShape(16.dp))
                .border(1.dp, HifzColors.Gold500, RoundedCornerShape(16.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (existing == null) R.string.add_student else R.string.edit_student),
                    color = HifzColors.Gold400,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onDismiss) { Text("×", color = HifzColors.Text2, fontSize = 20.sp) }
            }
            HorizontalDivider(color = HifzColors.Border1)
            Spacer(Modifier.height(12.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HifzColors.Gold500,
                unfocusedBorderColor = HifzColors.Border2,
                focusedTextColor = HifzColors.Text1,
                unfocusedTextColor = HifzColors.Text1,
                focusedContainerColor = HifzColors.Surface2,
                unfocusedContainerColor = HifzColors.Surface2
            )

            OutlinedTextField(roll, { roll = it }, label = { Text(stringResource(R.string.roll_no)) }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name_required)) }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(className, { className = it }, label = { Text(stringResource(R.string.class_batch)) }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
            Spacer(Modifier.height(8.dp))

            ExposedDropdownMenuBox(primaryExpanded, { primaryExpanded = !primaryExpanded }) {
                OutlinedTextField(
                    value = QuranConstants.MUSHAFS[primaryMushaf]?.name ?: primaryMushaf,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.primary_mushaf)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(primaryExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = fieldColors
                )
                ExposedDropdownMenu(primaryExpanded, { primaryExpanded = false }) {
                    QuranConstants.MUSHAFS.values.forEach { m ->
                        DropdownMenuItem(text = { Text("${m.name} (${m.pages}p)") }, onClick = { primaryMushaf = m.id; primaryExpanded = false })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            ExposedDropdownMenuBox(secondExpanded, { secondExpanded = !secondExpanded }) {
                OutlinedTextField(
                    value = if (secondMushaf.isBlank()) "None" else (QuranConstants.MUSHAFS[secondMushaf]?.name ?: secondMushaf),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.optional_second_mushaf)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(secondExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = fieldColors
                )
                ExposedDropdownMenu(secondExpanded, { secondExpanded = false }) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { secondMushaf = ""; secondExpanded = false })
                    QuranConstants.MUSHAFS.values.forEach { m ->
                        DropdownMenuItem(text = { Text(m.name) }, onClick = { secondMushaf = m.id; secondExpanded = false })
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            Text(stringResource(R.string.student_photo), color = HifzColors.Text3, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (photoData.contains(",")) {
                    val bmp = remember(photoData) {
                        runCatching {
                            val bytes = Base64.decode(photoData.substringAfter(","), Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }.getOrNull()
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Student photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, HifzColors.Border2, RoundedCornerShape(10.dp))
                        )
                    }
                }
                OutlinedButton(onClick = { photoPicker.launch("image/*") }) { Text("Choose Photo") }
                if (photoData.isNotBlank()) {
                    TextButton(onClick = { photoData = "" }) { Text(stringResource(R.string.remove_photo), color = HifzColors.DangerSoftText) }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.notes)) }, modifier = Modifier.fillMaxWidth().height(76.dp), colors = fieldColors)
            Spacer(Modifier.height(14.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSave(roll, name, className, primaryMushaf, secondMushaf.ifBlank { null }, notes, photoData) },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Emerald600),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.save_student)) }
                OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EndLessonModal(
    categories: List<LessonCategory>,
    assignedMushafs: List<String>,
    currentMushaf: String,
    activeLesson: LessonEntity?,
    lastBoundary: LessonBoundary?,
    currentPage: Int,
    onDismiss: () -> Unit,
    onSave: (categoryId: String, mushafId: String, fromSurah: String, fromAyah: Int?, fromPage: Int?, toSurah: String, toAyah: Int?, toPage: Int?) -> Unit
) {
    var catId by remember { mutableStateOf(activeLesson?.categoryId ?: categories.firstOrNull()?.id ?: "sabaq") }
    var mushafId by remember { mutableStateOf(currentMushaf) }
    var fromSurah by remember { mutableStateOf(activeLesson?.fromSurah ?: "") }
    var fromAyah by remember { mutableStateOf(activeLesson?.fromAyah?.toString() ?: "") }
    var fromPage by remember { mutableStateOf((activeLesson?.fromPage ?: currentPage).toString()) }
    var toSurah by remember { mutableStateOf(lastBoundary?.surah ?: "") }
    var toAyah by remember { mutableStateOf(lastBoundary?.ayah?.toString() ?: "") }
    var toPage by remember { mutableStateOf((lastBoundary?.page ?: currentPage).toString()) }
    var catExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HifzColors.Surface1, RoundedCornerShape(16.dp))
                .border(1.dp, HifzColors.Gold500, RoundedCornerShape(16.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(stringResource(R.string.end_lesson_record), color = HifzColors.Gold400, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onDismiss) { Text("×", color = HifzColors.Text2, fontSize = 20.sp) }
            }
            HorizontalDivider(color = HifzColors.Border1)
            Spacer(Modifier.height(10.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HifzColors.Gold500,
                unfocusedBorderColor = HifzColors.Border2,
                focusedTextColor = HifzColors.Text1,
                unfocusedTextColor = HifzColors.Text1
            )

            ExposedDropdownMenuBox(catExpanded, { catExpanded = !catExpanded }) {
                val cat = categories.find { it.id == catId }
                OutlinedTextField(
                    value = cat?.let { "${it.name} — ${it.label}" } ?: catId,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.lesson_category)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = fieldColors
                )
                ExposedDropdownMenu(catExpanded, { catExpanded = false }) {
                    categories.forEach { c ->
                        DropdownMenuItem(text = { Text("${c.name} — ${c.label}") }, onClick = { catId = c.id; catExpanded = false })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(fromSurah, { fromSurah = it }, label = { Text(stringResource(R.string.from_surah)) }, modifier = Modifier.weight(1f), singleLine = true, colors = fieldColors)
                OutlinedTextField(fromAyah, { fromAyah = it }, label = { Text(stringResource(R.string.from_ayah)) }, modifier = Modifier.weight(0.7f), singleLine = true, colors = fieldColors)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(fromPage, { fromPage = it }, label = { Text(stringResource(R.string.from_page)) }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(toSurah, { toSurah = it }, label = { Text(stringResource(R.string.to_surah)) }, modifier = Modifier.weight(1f), singleLine = true, colors = fieldColors)
                OutlinedTextField(toAyah, { toAyah = it }, label = { Text(stringResource(R.string.to_ayah)) }, modifier = Modifier.weight(0.7f), singleLine = true, colors = fieldColors)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(toPage, { toPage = it }, label = { Text(stringResource(R.string.to_page)) }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onSave(
                            catId,
                            if (assignedMushafs.contains(mushafId)) mushafId else currentMushaf,
                            fromSurah,
                            fromAyah.toIntOrNull(),
                            fromPage.toIntOrNull(),
                            toSurah,
                            toAyah.toIntOrNull(),
                            toPage.toIntOrNull()
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Emerald600),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.save_lesson)) }
                OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
fun LessonHistoryModal(
    studentName: String?,
    lessons: List<LessonEntity>,
    dateFormat: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(HifzColors.Surface1, RoundedCornerShape(16.dp))
                .border(1.dp, HifzColors.Gold500, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(
                    text = studentName?.let { "$it — Lesson History" } ?: stringResource(R.string.lesson_history),
                    color = HifzColors.Gold400,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onDismiss) { Text("×", color = HifzColors.Text2, fontSize = 20.sp) }
            }
            HorizontalDivider(color = HifzColors.Border1)
            Spacer(Modifier.height(8.dp))
            if (lessons.isEmpty()) {
                Text("No lessons yet.", color = HifzColors.Text3, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(lessons, key = { it.id }) { l ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(0.9f)) {
                                Text(QuranConstants.formatDate(l.lessonDate, dateFormat), color = HifzColors.Text1, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text("${l.categoryName} (${l.categoryLabel})", color = HifzColors.Gold400, fontSize = 11.sp)
                            }
                            Column(Modifier.weight(1.1f)) {
                                Text("From: ${l.fromSurah.ifBlank { "-" }} ${l.fromAyah?.let { "· $it" } ?: ""} (p.${l.fromPage ?: "-"})", color = HifzColors.Text2, fontSize = 11.sp)
                                Text("To: ${if (l.endedAt != null) "${l.toSurah.ifBlank { "-" }} ${l.toAyah?.let { "· $it" } ?: ""} (p.${l.toPage ?: "-"})" else "In progress"}", color = HifzColors.Text3, fontSize = 11.sp)
                            }
                        }
                        HorizontalDivider(color = HifzColors.Border1)
                    }
                }
            }
        }
    }
}

@Composable
fun PageJumpDialog(currentPage: Int, maxPage: Int, onDismiss: () -> Unit, onJump: (Int) -> Unit) {
    var text by remember { mutableStateOf(currentPage.toString()) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .background(HifzColors.Surface1, RoundedCornerShape(14.dp))
                .border(1.dp, HifzColors.Gold500, RoundedCornerShape(14.dp))
                .padding(18.dp)
        ) {
            Text("Go to Page (1 - $maxPage)", color = HifzColors.Gold400, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = text, onValueChange = { text = it.filter { ch -> ch.isDigit() } }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = { onJump((text.toIntOrNull() ?: currentPage).coerceIn(1, maxPage)) },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Emerald600)
                ) { Text("Go") }
            }
        }
    }
}

@Composable
fun AyahActionDialog(
    word: QuranWord,
    page: Int,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onStartHere: () -> Unit,
    onEndHere: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(HifzColors.Surface2, RoundedCornerShape(12.dp))
                .border(1.dp, HifzColors.Gold500, RoundedCornerShape(12.dp))
                .padding(8.dp)
        ) {
            val sName = QuranConstants.SURAH_NAMES.getOrElse(word.surah) { "" }
            Text(
                text = "سورة $sName · ${QuranConstants.toArabicDigits(word.ayah)} (p.$page)",
                color = HifzColors.Gold400,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            HorizontalDivider(color = HifzColors.Border1)
            TextButton(onClick = { onPlay(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                Text("🔊  ${stringResource(R.string.play_this_ayah)}", color = HifzColors.Text1)
            }
            TextButton(onClick = { onStartHere(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                Text("▶  ${stringResource(R.string.start_lesson_here)}", color = HifzColors.Text1)
            }
            TextButton(onClick = { onEndHere(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                Text("🎯  ${stringResource(R.string.end_lesson_here)}", color = HifzColors.Text1)
            }
        }
    }
}
