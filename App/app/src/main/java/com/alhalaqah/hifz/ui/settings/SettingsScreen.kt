package com.alhalaqah.hifz.ui.settings

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alhalaqah.hifz.R
import com.alhalaqah.hifz.data.model.InstitutionSettings
import com.alhalaqah.hifz.data.model.StudentEntity
import com.alhalaqah.hifz.ui.HifzUiState
import com.alhalaqah.hifz.ui.HifzViewModel
import com.alhalaqah.hifz.ui.theme.HifzColors
import com.alhalaqah.hifz.util.QuranConstants
import kotlin.math.roundToInt

enum class SettingsTab(val icon: String, val labelRes: Int) {
    STUDENTS("🎓", R.string.tab_students),
    READER("🔎", R.string.tab_reader),
    INSTITUTION("🏛", R.string.tab_institution),
    CATEGORIES("📚", R.string.tab_categories),
    REPORT("📄", R.string.tab_report),
    AUDIO("🔊", R.string.tab_audio),
    DATA("⬇", R.string.tab_data),
    LANGUAGE("🌐", R.string.tab_language),
    ABOUT("ℹ️", R.string.tab_about)
}

@Composable
fun SettingsScreen(
    state: HifzUiState,
    vm: HifzViewModel,
    initialTab: SettingsTab,
    onClose: () -> Unit,
    onAddStudent: () -> Unit,
    onEditStudent: (StudentEntity) -> Unit,
    onPickPersistentFolder: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    // STUDENTS is the general Settings entry point. Open a clear category
    // directory first; deep links to other categories still open directly.
    var activeTab by remember(initialTab) {
        mutableStateOf(if (initialTab == SettingsTab.STUDENTS) null else initialTab)
    }
    val isDark = state.settings.darkMode
    val pageBg = if (isDark) HifzColors.AppBg else Color(0xFFF4F7F5)
    val cardBg = if (isDark) HifzColors.Surface1 else Color(0xFFFFFFFF)
    val ink = if (isDark) HifzColors.Text1 else Color(0xFF153B31)
    val muted = if (isDark) HifzColors.Text2 else Color(0xFF687A73)
    val accent = if (isDark) HifzColors.Gold400 else Color(0xFF08745A)
    val categoryDescriptions = mapOf(
        SettingsTab.STUDENTS to "Manage student profiles, photos and classes",
        SettingsTab.READER to "Mushaf appearance, Arabic text size and page zoom",
        SettingsTab.INSTITUTION to "Institution identity, contact details and signatures",
        SettingsTab.CATEGORIES to "Lesson types, labels and memorisation markers",
        SettingsTab.REPORT to "Report design, PDF layout, date format and signatures",
        SettingsTab.AUDIO to "Offline recitation, playback and audio preferences",
        SettingsTab.DATA to "Persistent storage, backup, restore and data transfer",
        SettingsTab.LANGUAGE to "App language and display preferences",
        SettingsTab.ABOUT to "App version, information and acknowledgements"
    )
    var settingsQuery by remember { mutableStateOf("") }
    val visibleTabs = SettingsTab.entries.filter { tab ->
        settingsQuery.isBlank() ||
            stringResource(tab.labelRes).contains(settingsQuery, ignoreCase = true) ||
            categoryDescriptions[tab].orEmpty().contains(settingsQuery, ignoreCase = true)
    }

    Column(Modifier.fillMaxSize().background(pageBg)) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFF064B3A)).padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (activeTab == null) onClose() else activeTab = null
                },
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    if (activeTab == null) "← Mushaf" else "← Settings",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (activeTab == null) "Settings" else stringResource(activeTab!!.labelRes),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (activeTab == null) "Personalise and manage your Hifz app" else "Configure this section",
                    color = Color(0xFFD6E9E1),
                    fontSize = 11.sp
                )
            }
            if (activeTab != null) {
                TextButton(onClick = { activeTab = null }) {
                    Text("All settings", color = Color(0xFFE6D3A1), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (activeTab == null) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Manage your app", color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Choose a section below. Your existing settings and tools remain available.",
                    color = muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = settingsQuery,
                    onValueChange = { settingsQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search settings", color = muted, fontSize = 13.sp) },
                    leadingIcon = { Text("⌕", color = accent, fontSize = 22.sp) },
                    trailingIcon = {
                        if (settingsQuery.isNotBlank()) {
                            TextButton(onClick = { settingsQuery = "" }) { Text("Clear", color = accent) }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color(0xFFD7E3DC),
                        focusedTextColor = ink,
                        unfocusedTextColor = ink,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
                Spacer(Modifier.height(4.dp))
                if (visibleTabs.isEmpty()) {
                    Text("No settings found", color = muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 18.dp))
                }
                visibleTabs.forEach { tab ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(1.dp, Color(0xFFE0E9E4), RoundedCornerShape(16.dp))
                            .clickable { activeTab = tab }
                            .padding(horizontal = 14.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                                .background(Color(0xFFE8F3EE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tab.icon, fontSize = 19.sp, color = accent, fontWeight = FontWeight.SemiBold)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                stringResource(tab.labelRes),
                                color = ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                categoryDescriptions[tab].orEmpty(),
                                color = muted,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Text("›", color = accent, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Al-Halaqah · Hifz Track",
                    color = muted,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                Modifier.fillMaxSize().background(HifzColors.AppBg).verticalScroll(rememberScrollState()).padding(16.dp)
            ) {
                SettingsTabContent(
                    activeTab!!, state, vm, onAddStudent, onEditStudent,
                    onPickPersistentFolder, onExportJson, onImportJson, onClose
                )
            }
        }
    }
}

@Composable
private fun SettingsTabRow(tab: SettingsTab, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) HifzColors.Surface2 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(tab.icon, fontSize = 14.sp)
        Text(
            text = stringResource(tab.labelRes),
            color = if (selected) HifzColors.Gold400 else HifzColors.Text2,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(text.uppercase(), color = HifzColors.Gold400, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = HifzColors.Border1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTabContent(
    tab: SettingsTab,
    state: HifzUiState,
    vm: HifzViewModel,
    onAddStudent: () -> Unit,
    onEditStudent: (StudentEntity) -> Unit,
    onPickPersistentFolder: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClose: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = HifzColors.Gold500,
        unfocusedBorderColor = HifzColors.Border2,
        focusedTextColor = HifzColors.Text1,
        unfocusedTextColor = HifzColors.Text1,
        focusedContainerColor = HifzColors.Surface2,
        unfocusedContainerColor = HifzColors.Surface2
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        when (tab) {
            SettingsTab.STUDENTS -> {
                SectionHeading(stringResource(R.string.student_management))
                Button(
                    onClick = onAddStudent,
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Gold500, contentColor = HifzColors.Emerald900),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ ${stringResource(R.string.add_new_student)}", fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(12.dp))
                state.students.forEach { stu ->
                    val active = stu.id == state.currentStudentId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) HifzColors.Gold500.copy(alpha = 0.08f) else HifzColors.Surface2)
                            .border(1.dp, if (active) HifzColors.Gold500 else HifzColors.Border2, RoundedCornerShape(10.dp))
                            .clickable { vm.selectStudent(stu.id); onClose() }
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bmp = remember(stu.photoData) {
                            if (stu.photoData.contains(",")) runCatching {
                                val bytes = Base64.decode(stu.photoData.substringAfter(","), Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            }.getOrNull() else null
                        }
                        if (bmp != null) {
                            Image(bmp, stu.name, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)))
                        } else {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp))
                                    .background(Brush.linearGradient(listOf(HifzColors.Emerald600, HifzColors.Emerald800))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(stu.name.take(1).uppercase(), color = HifzColors.Gold300, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stu.name, color = HifzColors.Text1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Roll ${stu.roll.ifBlank { "-" }} · ${QuranConstants.MUSHAFS[stu.mushafId]?.shortName ?: "-"}", color = HifzColors.Text3, fontSize = 11.sp)
                        }
                        TextButton(onClick = { onEditStudent(stu) }) { Text("✎", color = HifzColors.Text1) }
                        TextButton(onClick = { vm.deleteStudent(stu.id) }) { Text("🗑", color = HifzColors.DangerSoftText) }
                    }
                }
            }

            SettingsTab.READER -> {
                var fontScale by remember(state.settings.reader.fontScale) { mutableFloatStateOf(state.settings.reader.fontScale) }
                var zoomScale by remember(state.settings.reader.zoomScale) { mutableFloatStateOf(state.settings.reader.zoomScale) }

                SectionHeading(stringResource(R.string.tab_reader))
                Column(
                    Modifier.fillMaxWidth().background(HifzColors.Surface2, RoundedCornerShape(12.dp)).border(1.dp, HifzColors.Border2, RoundedCornerShape(12.dp)).padding(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.quran_font_size), color = HifzColors.Text1, fontWeight = FontWeight.Bold)
                        Text("${(fontScale * 100).roundToInt()}%", color = HifzColors.Gold400, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    Text(
                        "Increase the Mushaf Arabic text size. Very large values may need a wider page view.",
                        color = HifzColors.Text3,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Slider(
                        value = fontScale,
                        onValueChange = { fontScale = it },
                        valueRange = 0.90f..1.70f,
                        onValueChangeFinished = { vm.updateSettings({ s -> s.copy(reader = s.reader.copy(fontScale = fontScale)) }, "Font size saved") },
                        colors = SliderDefaults.colors(thumbColor = HifzColors.Gold500, activeTrackColor = HifzColors.Gold500)
                    )
                    Box(
                        Modifier.fillMaxWidth().background(HifzColors.Paper, RoundedCornerShape(9.dp)).padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", color = HifzColors.Ink, fontSize = (22f * fontScale).sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { fontScale = 1.18f; vm.updateSettings({ s -> s.copy(reader = s.reader.copy(fontScale = 1.18f)) }, "Font size reset") }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reset_font_size))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier.fillMaxWidth().background(HifzColors.Surface2, RoundedCornerShape(12.dp)).border(1.dp, HifzColors.Border2, RoundedCornerShape(12.dp)).padding(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.mushaf_page_zoom), color = HifzColors.Text1, fontWeight = FontWeight.Bold)
                        Text("${(zoomScale * 100).roundToInt()}%", color = HifzColors.Gold400, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    Slider(
                        value = zoomScale,
                        onValueChange = { zoomScale = it },
                        valueRange = 0.75f..1.80f,
                        onValueChangeFinished = { vm.updateSettings({ s -> s.copy(reader = s.reader.copy(zoomScale = zoomScale)) }, "Zoom saved") },
                        colors = SliderDefaults.colors(thumbColor = HifzColors.Gold500, activeTrackColor = HifzColors.Gold500)
                    )
                    OutlinedButton(onClick = { zoomScale = 1.0f; vm.updateSettings({ s -> s.copy(reader = s.reader.copy(zoomScale = 1.0f)) }, "Zoom reset") }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reset_page_zoom))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().background(HifzColors.Surface2, RoundedCornerShape(10.dp)).border(1.dp, HifzColors.Border1, RoundedCornerShape(10.dp)).padding(12.dp)) {
                    Text(stringResource(R.string.tablet_layout), color = HifzColors.Gold400, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(stringResource(R.string.tablet_layout_desc), color = HifzColors.Text2, fontSize = 11.sp)
                }
            }

            SettingsTab.INSTITUTION -> {
                val cur = state.settings.institution
                var name by remember(cur) { mutableStateOf(cur.name) }
                var runBy by remember(cur) { mutableStateOf(cur.runBy) }
                var address by remember(cur) { mutableStateOf(cur.address) }
                var phone by remember(cur) { mutableStateOf(cur.phone) }
                var teacher by remember(cur) { mutableStateOf(cur.teacher) }
                var dept by remember(cur) { mutableStateOf(cur.department) }

                SectionHeading(stringResource(R.string.institution_info))
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.institution_name)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(runBy, { runBy = it }, label = { Text(stringResource(R.string.run_by)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(address, { address = it }, label = { Text(stringResource(R.string.address)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(phone, { phone = it }, label = { Text(stringResource(R.string.phone)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(teacher, { teacher = it }, label = { Text(stringResource(R.string.teacher)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(dept, { dept = it }, label = { Text(stringResource(R.string.department)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.saveInstitution(InstitutionSettings(name.trim(), runBy.trim(), address.trim(), phone.trim(), teacher.trim(), dept.trim())) },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Emerald600),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.save_institution)) }
            }

            SettingsTab.CATEGORIES -> {
                var newAr by remember { mutableStateOf("") }
                var newLbl by remember { mutableStateOf("") }
                var showOtherBrackets by remember(state.settings.lesson.showBracketsForOtherCategories) { mutableStateOf(state.settings.lesson.showBracketsForOtherCategories) }

                SectionHeading(stringResource(R.string.lesson_categories))
                state.settings.categories.forEach { cat ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp).background(HifzColors.Surface2, RoundedCornerShape(8.dp)).border(1.dp, HifzColors.Border2, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(cat.name, color = HifzColors.Text1, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(cat.label, color = HifzColors.Text3, fontSize = 11.sp)
                        }
                        TextButton(onClick = { vm.removeCategory(cat.id) }) { Text(stringResource(R.string.remove), color = HifzColors.DangerSoftText, fontSize = 11.sp) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newAr, { newAr = it }, label = { Text(stringResource(R.string.arabic_name)) }, modifier = Modifier.weight(1f), singleLine = true, colors = fieldColors)
                    OutlinedTextField(newLbl, { newLbl = it }, label = { Text(stringResource(R.string.display_label)) }, modifier = Modifier.weight(1f), singleLine = true, colors = fieldColors)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.addCategory(newAr, newLbl); newAr = ""; newLbl = "" },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Gold500, contentColor = HifzColors.Emerald900),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.add_category), fontWeight = FontWeight.Bold) }

                Spacer(Modifier.height(18.dp))
                SectionHeading(stringResource(R.string.lesson_behaviour))
                Row(
                    Modifier.fillMaxWidth().background(HifzColors.Surface2, RoundedCornerShape(10.dp)).border(1.dp, HifzColors.Border1, RoundedCornerShape(10.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = showOtherBrackets,
                        onCheckedChange = {
                            showOtherBrackets = it
                            vm.updateSettings({ s -> s.copy(lesson = s.lesson.copy(showBracketsForOtherCategories = it)) }, "Lesson settings saved")
                        },
                        colors = CheckboxDefaults.colors(checkedColor = HifzColors.Gold500)
                    )
                    Column {
                        Text(stringResource(R.string.show_brackets_other), color = HifzColors.Text1, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(stringResource(R.string.show_brackets_desc), color = HifzColors.Text3, fontSize = 10.5.sp)
                    }
                }
            }

            SettingsTab.REPORT -> {
                var title by remember(state.settings.report.title) { mutableStateOf(state.settings.report.title) }
                var dateFmt by remember(state.settings.report.dateFormat) { mutableStateOf(state.settings.report.dateFormat) }
                var teacherSig by remember(state.settings.report.teacherSignature) { mutableStateOf(state.settings.report.teacherSignature) }
                var layoutStyle by remember(state.settings.report.layoutStyle) { mutableStateOf(state.settings.report.layoutStyle) }
                var fmtExp by remember { mutableStateOf(false) }
                var layoutExp by remember { mutableStateOf(false) }

                SectionHeading(stringResource(R.string.report_settings))
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.report_title)) }, modifier = Modifier.fillMaxWidth(), colors = fieldColors)
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(fmtExp, { fmtExp = !fmtExp }) {
                    OutlinedTextField(dateFmt, {}, readOnly = true, label = { Text(stringResource(R.string.date_format)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(fmtExp) }, modifier = Modifier.fillMaxWidth().menuAnchor(), colors = fieldColors)
                    ExposedDropdownMenu(fmtExp, { fmtExp = false }) {
                        listOf("DD-MM-YYYY", "YYYY-MM-DD").forEach { f -> DropdownMenuItem(text = { Text(f) }, onClick = { dateFmt = f; fmtExp = false }) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(layoutExp, { layoutExp = !layoutExp }) {
                    OutlinedTextField(
                        if (layoutStyle == "classic") "Classic · Four tiles in one row" else "Modern · Spacious 2 × 2 summary",
                        {},
                        readOnly = true,
                        label = { Text("PDF layout") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(layoutExp) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = fieldColors
                    )
                    ExposedDropdownMenu(layoutExp, { layoutExp = false }) {
                        DropdownMenuItem(
                            text = { Text("Modern · Spacious 2 × 2 summary") },
                            onClick = { layoutStyle = "modern"; layoutExp = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Classic · Four tiles in one row") },
                            onClick = { layoutStyle = "classic"; layoutExp = false }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(teacherSig, { teacherSig = it }, colors = CheckboxDefaults.colors(checkedColor = HifzColors.Gold500))
                    Text(stringResource(R.string.teacher_signature), color = HifzColors.Text1)
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { vm.updateSettings({ s -> s.copy(report = s.report.copy(title = title.trim(), dateFormat = dateFmt, teacherSignature = teacherSig, layoutStyle = layoutStyle)) }, "Report saved") },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Emerald600),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.save_report_settings)) }
            }

            SettingsTab.AUDIO -> {
                var reciter by remember(state.settings.audio.reciter) { mutableStateOf(state.settings.audio.reciter) }
                var recExp by remember { mutableStateOf(false) }

                SectionHeading(stringResource(R.string.audio_settings))
                ExposedDropdownMenuBox(recExp, { recExp = !recExp }) {
                    val label = QuranConstants.RECITERS.find { it.id == reciter }?.label ?: reciter
                    OutlinedTextField(label, {}, readOnly = true, label = { Text(stringResource(R.string.reciter)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(recExp) }, modifier = Modifier.fillMaxWidth().menuAnchor(), colors = fieldColors)
                    ExposedDropdownMenu(recExp, { recExp = false }) {
                        QuranConstants.RECITERS.forEach { r ->
                            DropdownMenuItem(text = { Text(r.label) }, onClick = { reciter = r.id; recExp = false })
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { vm.updateSettings({ s -> s.copy(audio = s.audio.copy(reciter = reciter)) }, "Audio saved") },
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Emerald600),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.save_audio_settings)) }

                Spacer(Modifier.height(18.dp))
                SectionHeading(stringResource(R.string.offline_audio_folder))
                Text(
                    "Copy MP3 files directly into HifzTrack/Audio: 001001.mp3 for an ayah, or 001.mp3 for a Mishary Alafasy surah. Reciter-prefixed files (e.g. Alafasy_128kbps_001001.mp3) are preferred. Playback is 100% offline.",
                    color = HifzColors.Text3,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onPickPersistentFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Gold500, contentColor = HifzColors.Emerald900),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.setup_hifztrack_folders), fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(8.dp))
                Text(state.audioStatusText, color = HifzColors.Text2, fontSize = 11.sp)
            }

            SettingsTab.DATA -> {
                SectionHeading("Quran Static Database")
                Text("Pre-built SQLite database bundled offline (9,046 Madani + 9,131 Indo-Pak lines, 83,668 words).", color = HifzColors.Text2, fontSize = 11.5.sp)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { vm.resyncQuranDb() }) { Text("Refresh Quran Database") }

                Spacer(Modifier.height(16.dp))
                SectionHeading("QCF V1 Page Fonts")
                Column(Modifier.fillMaxWidth().background(HifzColors.Surface2, RoundedCornerShape(10.dp)).border(1.dp, HifzColors.Border1, RoundedCornerShape(10.dp)).padding(12.dp)) {
                    Text("${state.bundledQcfCount} / 604 page fonts bundled", color = HifzColors.Gold400, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("All 604 authentic QCF V1 fonts are pulled from the main branch and converted to TTF during the GitHub Actions APK build.", color = HifzColors.Text2, fontSize = 11.sp)
                }

                Spacer(Modifier.height(16.dp))
                SectionHeading(stringResource(R.string.permanent_backup_restore))
                Text(state.storageStatusText, color = HifzColors.Text2, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onPickPersistentFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = HifzColors.Gold500, contentColor = HifzColors.Emerald900),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.select_permanent_folder), fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.backupNow() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.backup_now)) }
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.export_backup)) }
                    OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.import_backup)) }
                }
            }

            SettingsTab.LANGUAGE -> {
                SectionHeading("Appearance")
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(HifzColors.Surface2)
                        .border(1.dp, HifzColors.Border2, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark mode", color = HifzColors.Text1, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            if (state.settings.darkMode) "Dark appearance is enabled" else "Light appearance is enabled",
                            color = HifzColors.Text3,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.settings.darkMode,
                        onCheckedChange = { enabled ->
                            vm.updateSettings({ it.copy(darkMode = enabled) }, if (enabled) "Dark mode enabled" else "Light mode enabled")
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = HifzColors.Emerald900, checkedTrackColor = HifzColors.Gold500)
                    )
                }
                Spacer(Modifier.height(18.dp))
                SectionHeading(stringResource(R.string.app_language))
                Text(stringResource(R.string.app_language_desc), color = HifzColors.Text2, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                val langs = listOf(
                    Triple("en", "English", stringResource(R.string.default_language)),
                    Triple("ml", "മലയാളം", stringResource(R.string.lang_malayalam)),
                    Triple("ar", "العربية", stringResource(R.string.lang_arabic_rtl))
                )
                langs.forEach { (code, title, subtitle) ->
                    val selected = state.settings.language == code
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) HifzColors.Gold500.copy(alpha = 0.09f) else HifzColors.Surface2)
                            .border(1.dp, if (selected) HifzColors.Gold500 else HifzColors.Border2, RoundedCornerShape(11.dp))
                            .clickable { vm.changeLanguage(code) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = { vm.changeLanguage(code) }, colors = RadioButtonDefaults.colors(selectedColor = HifzColors.Gold500))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(title, color = HifzColors.Text1, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(subtitle, color = HifzColors.Text3, fontSize = 11.sp)
                        }
                    }
                }
            }

            SettingsTab.ABOUT -> {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(HifzColors.Emerald600.copy(alpha = 0.2f), HifzColors.Gold500.copy(alpha = 0.1f))), RoundedCornerShape(14.dp))
                        .border(1.dp, HifzColors.Gold500, RoundedCornerShape(14.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📖", fontSize = 42.sp)
                    Text("Al-Halaqah", color = HifzColors.Gold400, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Native Android · v3.1.0", color = HifzColors.Text3, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.about_dua), color = HifzColors.Gold300, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(16.dp))
                SectionHeading("Features")
                listOf(
                    "📖 Madani 1405H & Indo-Pak Qudratullah Mushaf",
                    "✏️ Underline · Highlight · Ghalat · Tajweed · Pencil",
                    "🎓 Multi-student management & photos",
                    "📊 Progress reports (Native A4 PDF)",
                    "🔊 Offline audio recitation (5 reciters)",
                    "📴 100% Native Android offline support",
                    "💾 Permanent SAF Backup / Restore"
                ).forEach {
                    Text(it, color = HifzColors.Text2, fontSize = 12.5.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }
    }
}
