package com.alhalaqah.hifz

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.alhalaqah.hifz.data.model.MarkingTool
import com.alhalaqah.hifz.data.model.QuranWord
import com.alhalaqah.hifz.data.model.StudentEntity
import com.alhalaqah.hifz.ui.HifzViewModel
import com.alhalaqah.hifz.ui.modals.AyahActionDialog
import com.alhalaqah.hifz.ui.modals.EndLessonModal
import com.alhalaqah.hifz.ui.modals.LessonHistoryModal
import com.alhalaqah.hifz.ui.modals.PageJumpDialog
import com.alhalaqah.hifz.ui.modals.StudentModal
import com.alhalaqah.hifz.ui.reader.MushafSheet
import com.alhalaqah.hifz.ui.report.ReportScreen
import com.alhalaqah.hifz.ui.settings.SettingsScreen
import com.alhalaqah.hifz.ui.settings.SettingsTab
import com.alhalaqah.hifz.ui.theme.AlHalaqahTheme
import com.alhalaqah.hifz.ui.theme.HifzColors
import com.alhalaqah.hifz.util.QuranConstants
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : AppCompatActivity() {
    private val viewModel: HifzViewModel by viewModels {
        HifzViewModel.factory(application as HifzTrackApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            AlHalaqahTheme {
                val state by viewModel.state.collectAsState()
                LaunchedEffect(state.fullscreen) {
                    val controller = WindowInsetsControllerCompat(window, window.decorView)
                    if (state.fullscreen) {
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }
                HifzMainScreen(
                    app = application as HifzTrackApp,
                    vm = viewModel
                )
            }
        }
    }
}

@Composable
private fun HifzMainScreen(app: HifzTrackApp, vm: HifzViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.state.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // Overlay screens & dialogs
    var settingsOpen by remember { mutableStateOf(false) }
    var settingsInitialTab by remember { mutableStateOf(SettingsTab.STUDENTS) }
    var reportOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var pageJumpOpen by remember { mutableStateOf(false) }
    var studentModalOpen by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var endLessonOpen by remember { mutableStateOf(false) }
    var ayahMenuTarget by remember { mutableStateOf<Pair<QuranWord, Int>?>(null) }

    // Dropdown menus
    var toolsMenuOpen by remember { mutableStateOf(false) }
    var studentMenuOpen by remember { mutableStateOf(false) }
    var lessonMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var surahMenuOpen by remember { mutableStateOf(false) }
    var juzMenuOpen by remember { mutableStateOf(false) }

    // Pinch zoom state
    var zoom by remember(state.settings.reader.zoomScale) { mutableFloatStateOf(state.settings.reader.zoomScale) }

    // SAF Launchers
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            vm.onParentFolderSelected(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackupFromUri(uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = vm.getExportJson()
                val ok = app.storage.writeJsonToUri(uri, json)
                vm.showToast(if (ok) "Backup exported" else "Export failed")
            }
        }
    }

    val isArabicUi = state.settings.language == "ar"
    val layoutDir = if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(modifier = Modifier.fillMaxSize().background(HifzColors.AppBg)) {
            if (!state.ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📖", fontSize = 48.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Al-Halaqah", color = HifzColors.Gold400, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Preparing offline Quran data…", color = HifzColors.Text3, fontSize = 12.sp)
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = HifzColors.Surface1,
                            modifier = Modifier.width(300.dp)
                        ) {
                            Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState())) {
                                // Drawer header
                                Row(
                                    Modifier.fillMaxWidth()
                                        .background(Brush.linearGradient(listOf(HifzColors.Emerald700, HifzColors.Emerald900)))
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        Modifier.size(40.dp).background(HifzColors.Gold500, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) { Text("📖", fontSize = 20.sp) }
                                    Column {
                                        Text("Al-Halaqah", color = HifzColors.Gold400, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Text(stringResource(R.string.app_tagline), color = HifzColors.Text3, fontSize = 10.sp)
                                    }
                                }
                                HorizontalDivider(color = HifzColors.Gold500)

                                Column(Modifier.padding(12.dp)) {
                                    DrawerLabel(stringResource(R.string.current_student))
                                    val stu = state.currentStudent
                                    Column(Modifier.fillMaxWidth().background(HifzColors.Surface2, RoundedCornerShape(9.dp)).padding(11.dp)) {
                                        if (stu != null) {
                                            Text(stu.name, color = HifzColors.Gold400, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("Roll: ${stu.roll.ifBlank { "-" }} · ${QuranConstants.MUSHAFS[stu.mushafId]?.shortName ?: "-"}", color = HifzColors.Text2, fontSize = 11.sp)
                                        } else {
                                            Text(stringResource(R.string.no_student), color = HifzColors.Text3, fontSize = 12.sp)
                                        }
                                    }

                                    DrawerLabel(stringResource(R.string.quran))
                                    DrawerItem("📖", stringResource(R.string.first_page)) { scope.launch { drawerState.close() }; vm.goToPage(1) }
                                    DrawerItem("🔢", stringResource(R.string.go_to_page)) { scope.launch { drawerState.close() }; pageJumpOpen = true }
                                    DrawerItem("🔄", stringResource(R.string.switch_mushaf)) {
                                        scope.launch { drawerState.close() }
                                        vm.switchMushaf(if (state.currentMushaf == "madani") "indopak" else "madani")
                                    }

                                    DrawerLabel(stringResource(R.string.management_settings))
                                    DrawerItem("⚙️", stringResource(R.string.all_settings_mgmt)) {
                                        scope.launch { drawerState.close() }
                                        settingsInitialTab = SettingsTab.STUDENTS
                                        settingsOpen = true
                                    }
                                    DrawerItem("📋", stringResource(R.string.lesson_history)) {
                                        scope.launch { drawerState.close() }
                                        historyOpen = true
                                    }

                                    DrawerLabel(stringResource(R.string.data))
                                    DrawerItem("⬇", stringResource(R.string.batch_download_sync)) {
                                        scope.launch { drawerState.close() }
                                        settingsInitialTab = SettingsTab.DATA
                                        settingsOpen = true
                                    }
                                    DrawerItem("💾", stringResource(R.string.backup)) {
                                        scope.launch { drawerState.close() }
                                        exportLauncher.launch("al-halaqah-backup-${QuranConstants.todayIso()}.json")
                                    }
                                    DrawerItem("📥", stringResource(R.string.restore)) {
                                        scope.launch { drawerState.close() }
                                        importPicker.launch(arrayOf("application/json", "*/*"))
                                    }

                                    DrawerLabel(stringResource(R.string.app))
                                    DrawerItem("ℹ️", stringResource(R.string.about)) {
                                        scope.launch { drawerState.close() }
                                        settingsInitialTab = SettingsTab.ABOUT
                                        settingsOpen = true
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top bar (hidden in focused fullscreen)
                        if (!state.fullscreen) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .background(HifzColors.Surface1)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                SmallIconBtn("☰") { scope.launch { drawerState.open() } }
                                Box(
                                    Modifier.size(30.dp).background(HifzColors.Emerald700, RoundedCornerShape(8.dp))
                                        .border(1.dp, HifzColors.Gold500, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) { Text("📖", fontSize = 14.sp) }
                                Text(
                                    text = state.settings.institution.name.ifBlank { "Al-Halaqah" },
                                    color = HifzColors.Gold400,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(end = 4.dp)
                                )

                                // Page indicator
                                PillChip(state.rightPageNum.toString(), highlight = true) { pageJumpOpen = true }

                                // Surah selector
                                Box {
                                    PillChip(stringResource(R.string.surah_placeholder)) { surahMenuOpen = true }
                                    DropdownMenu(surahMenuOpen, { surahMenuOpen = false }) {
                                        QuranConstants.SURAH_NAMES.drop(1).forEachIndexed { idx, sName ->
                                            DropdownMenuItem(
                                                text = { Text("${QuranConstants.toArabicDigits(idx + 1)} · $sName") },
                                                onClick = { vm.goToSurah(idx + 1); surahMenuOpen = false }
                                            )
                                        }
                                    }
                                }

                                // Juz selector
                                Box {
                                    PillChip(stringResource(R.string.juz_placeholder)) { juzMenuOpen = true }
                                    DropdownMenu(juzMenuOpen, { juzMenuOpen = false }) {
                                        QuranConstants.JUZ_NAMES.forEachIndexed { idx, jName ->
                                            DropdownMenuItem(
                                                text = { Text("${QuranConstants.toArabicDigits(idx + 1)} · $jName") },
                                                onClick = { vm.goToJuz(idx + 1); juzMenuOpen = false }
                                            )
                                        }
                                    }
                                }

                                // Lesson Date Picker
                                PillChip("📅 ${QuranConstants.formatDate(state.selectedLessonDate, state.settings.report.dateFormat)}") {
                                    val parts = state.selectedLessonDate.split("-")
                                    val cal = Calendar.getInstance()
                                    val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                                    val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                                    val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                                    DatePickerDialog(context, { _, py, pm, pd ->
                                        vm.setLessonDate(String.format("%04d-%02d-%02d", py, pm + 1, pd))
                                    }, y, m, d).show()
                                }

                                SmallIconBtn("⛶") { vm.toggleFullscreen() }

                                // Student Switcher
                                Box {
                                    PillChip("👤 ${state.currentStudent?.name ?: stringResource(R.string.student)} ▼") { studentMenuOpen = true }
                                    DropdownMenu(studentMenuOpen, { studentMenuOpen = false }) {
                                        state.students.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text("${if (s.id == state.currentStudentId) "✓ " else "👤 "}${s.name}") },
                                                onClick = { vm.selectStudent(s.id); studentMenuOpen = false }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("➕ ${stringResource(R.string.add_new_student)}") }, onClick = { studentMenuOpen = false; editingStudent = null; studentModalOpen = true })
                                        DropdownMenuItem(text = { Text("⚙️ ${stringResource(R.string.manage_students)}") }, onClick = { studentMenuOpen = false; settingsInitialTab = SettingsTab.STUDENTS; settingsOpen = true })
                                    }
                                }

                                // Lesson Category Switcher
                                Box {
                                    PillChip("${state.activeCategory?.name ?: "سبق"} ▼") { lessonMenuOpen = true }
                                    DropdownMenu(lessonMenuOpen, { lessonMenuOpen = false }) {
                                        state.settings.categories.forEach { c ->
                                            DropdownMenuItem(
                                                text = { Text("${if (c.id == state.activeCategory?.id) "✓ " else "○ "}${c.name}  (${c.label})") },
                                                onClick = { vm.setDefaultCategory(c.id); lessonMenuOpen = false }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("➕ ${stringResource(R.string.add_edit_categories)}") }, onClick = { lessonMenuOpen = false; settingsInitialTab = SettingsTab.CATEGORIES; settingsOpen = true })
                                    }
                                }
                            }
                            HorizontalDivider(color = HifzColors.Border1)
                        }

                        // Reader Stage (Single sheet on phones/portrait, dual RTL spread on landscape tablets)
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(Brush.radialGradient(listOf(Color(0xFF14201A), Color(0xFF060908))))
                                .pointerInput(state.pencilActive) {
                                    if (!state.pencilActive) {
                                        detectTransformGestures { _, _, gestureZoom, _ ->
                                            zoom = (zoom * gestureZoom).coerceIn(0.75f, 1.80f)
                                        }
                                    }
                                }
                                .pointerInput(state.pencilActive) {
                                    if (!state.pencilActive) {
                                        var totalDrag = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { totalDrag = 0f },
                                            onDragEnd = {
                                                // Arabic RTL: swipe left -> previous page? No, swipe right -> next page (turning from left edge)
                                                if (totalDrag > 90f) vm.nextPage()
                                                else if (totalDrag < -90f) vm.prevPage()
                                            }
                                        ) { _, dragAmount -> totalDrag += dragAmount }
                                    }
                                }
                                .padding(if (state.fullscreen) 0.dp else 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val isSpread = maxWidth > 1000.dp && maxWidth > maxHeight
                            LaunchedEffect(isSpread) { vm.setSpreadMode(isSpread) }

                            val lastCompleted = remember(state.lessons, state.currentStudentId, state.currentMushaf, state.selectedLessonDate) {
                                state.lessons
                                    .filter { it.studentId == state.currentStudentId && it.mushafId == state.currentMushaf && (it.lessonDate == state.selectedLessonDate || it.endedDate == state.selectedLessonDate) && it.endedAt != null }
                                    .maxByOrNull { it.endedAt ?: "" }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoom
                                            scaleY = zoom
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MushafSheet(
                                        pageNum = state.rightPageNum,
                                        side = "right",
                                        mushafId = state.currentMushaf,
                                        lines = state.rightPageLines,
                                        marks = state.currentPageMarks,
                                        drawings = state.drawings,
                                        activeLesson = state.activeLesson,
                                        lastCompletedLesson = lastCompleted,
                                        lastBoundary = state.lastBoundary,
                                        showBracketsForOtherCategories = state.settings.lesson.showBracketsForOtherCategories,
                                        fontScale = state.settings.reader.fontScale,
                                        pencilActive = state.pencilActive,
                                        pencilErasing = state.pencilErasing,
                                        fontLoader = app.fontLoader,
                                        onWordTap = { word, p -> vm.onWordTap(word, p) { w, pg -> ayahMenuTarget = w to pg } },
                                        onStrokeFinished = { side, pg, erase, pts -> vm.saveDrawingStroke(side, pg, erase, pts) },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                    if (isSpread && state.leftPageNum != null) {
                                        MushafSheet(
                                            pageNum = state.leftPageNum!!,
                                            side = "left",
                                            mushafId = state.currentMushaf,
                                            lines = state.leftPageLines,
                                            marks = state.currentPageMarks,
                                            drawings = state.drawings,
                                            activeLesson = state.activeLesson,
                                            lastCompletedLesson = lastCompleted,
                                            lastBoundary = state.lastBoundary,
                                            showBracketsForOtherCategories = state.settings.lesson.showBracketsForOtherCategories,
                                            fontScale = state.settings.reader.fontScale,
                                            pencilActive = state.pencilActive,
                                            pencilErasing = state.pencilErasing,
                                            fontLoader = app.fontLoader,
                                            onWordTap = { word, p -> vm.onWordTap(word, p) { w, pg -> ayahMenuTarget = w to pg } },
                                            onStrokeFinished = { side, pg, erase, pts -> vm.saveDrawingStroke(side, pg, erase, pts) },
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }

                        // Page nav bar & Bottom tool dock (hidden in fullscreen)
                        if (!state.fullscreen) {
                            HorizontalDivider(color = HifzColors.Border1)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .background(HifzColors.Surface1)
                                        .padding(horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PillChip("›  ${stringResource(R.string.prev_page)}") { vm.prevPage() }
                                    Text(stringResource(R.string.swipe_hint), color = HifzColors.Text3, fontSize = 10.sp)
                                    PillChip("${stringResource(R.string.next_page)}  ‹") { vm.nextPage() }
                                }
                            }
                            HorizontalDivider(color = HifzColors.Border1)

                            // Bottom Dock
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .background(HifzColors.Surface1)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    DockButton(
                                        text = "${state.currentTool.icon} ${state.currentTool.label} ▼",
                                        active = state.currentTool != MarkingTool.ERASER && !state.pencilActive
                                    ) { toolsMenuOpen = true }
                                    DropdownMenu(toolsMenuOpen, { toolsMenuOpen = false }) {
                                        DropdownMenuItem(text = { Text("_  ${stringResource(R.string.tool_underline)}") }, onClick = { vm.setTool(MarkingTool.UNDERLINE); toolsMenuOpen = false })
                                        DropdownMenuItem(text = { Text("🖍  ${stringResource(R.string.tool_highlight)}") }, onClick = { vm.setTool(MarkingTool.HIGHLIGHT); toolsMenuOpen = false })
                                        DropdownMenuItem(text = { Text("🔴  ${stringResource(R.string.tool_ghalat)}") }, onClick = { vm.setTool(MarkingTool.GHALAT); toolsMenuOpen = false })
                                        DropdownMenuItem(text = { Text("🟡  ${stringResource(R.string.tool_tajweed)}") }, onClick = { vm.setTool(MarkingTool.TAJWEED); toolsMenuOpen = false })
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("✏️  ${stringResource(R.string.tool_pencil)}") }, onClick = { vm.togglePencil(); toolsMenuOpen = false })
                                        DropdownMenuItem(text = { Text("🧽  ${stringResource(R.string.tool_pencil_eraser)}") }, onClick = { vm.setPencilErase(true); toolsMenuOpen = false })
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("👆  ${stringResource(R.string.tool_select_full)}") }, onClick = { vm.setTool(MarkingTool.SELECT); toolsMenuOpen = false })
                                    }
                                }
                                DockButton("👆 ${stringResource(R.string.tool_select)}", active = state.currentTool == MarkingTool.SELECT) { vm.setTool(MarkingTool.SELECT) }
                                DockButton("🧹", dangerOn = state.currentTool == MarkingTool.ERASER) { vm.setTool(MarkingTool.ERASER) }
                                DockButton("✏️", pencilOn = state.pencilActive) { vm.togglePencil() }
                                DockButton(if (state.settings.audio.enabled) "🔊" else "🔇", audioOn = state.settings.audio.enabled) { vm.toggleAudio() }
                                Box {
                                    DockButton("⋮") { moreMenuOpen = true }
                                    DropdownMenu(moreMenuOpen, { moreMenuOpen = false }) {
                                        DropdownMenuItem(text = { Text("📊  ${stringResource(R.string.progress_report)}") }, onClick = { moreMenuOpen = false; reportOpen = true })
                                        DropdownMenuItem(text = { Text("📋  ${stringResource(R.string.lesson_history)}") }, onClick = { moreMenuOpen = false; historyOpen = true })
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("↶  ${stringResource(R.string.undo_last_mark)}") }, onClick = { moreMenuOpen = false; vm.undoLastMark() })
                                        DropdownMenuItem(text = { Text("🗑  ${stringResource(R.string.clear_page_marks)}") }, onClick = { moreMenuOpen = false; vm.clearPageMarks() })
                                        DropdownMenuItem(text = { Text("🧽  ${stringResource(R.string.clear_page_pencil)}") }, onClick = { moreMenuOpen = false; vm.clearPagePencil() })
                                        HorizontalDivider()
                                        DropdownMenuItem(text = { Text("⚙️  ${stringResource(R.string.all_settings)}") }, onClick = { moreMenuOpen = false; settingsInitialTab = SettingsTab.READER; settingsOpen = true })
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Exit Fullscreen button
                if (state.fullscreen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xD10F1714))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable { vm.toggleFullscreen() },
                        contentAlignment = Alignment.Center
                    ) { Text("×", color = Color.White, fontSize = 24.sp) }
                }

                // Full-screen Settings overlay
                if (settingsOpen) {
                    SettingsScreen(
                        state = state,
                        vm = vm,
                        initialTab = settingsInitialTab,
                        onClose = { settingsOpen = false },
                        onAddStudent = { editingStudent = null; studentModalOpen = true },
                        onEditStudent = { editingStudent = it; studentModalOpen = true },
                        onPickPersistentFolder = { folderPicker.launch(null) },
                        onExportJson = { exportLauncher.launch("al-halaqah-backup-${QuranConstants.todayIso()}.json") },
                        onImportJson = { importPicker.launch(arrayOf("application/json", "*/*")) }
                    )
                }

                // Full-screen Progress Report overlay
                if (reportOpen) {
                    ReportScreen(
                        state = state,
                        onClose = { reportOpen = false },
                        onGeneratePdf = { sid, period, f, t -> vm.generateReportPdfBytes(sid, period, f, t) },
                        onToast = { vm.showToast(it) }
                    )
                }

                // Modals
                if (studentModalOpen) {
                    val existing = editingStudent
                    val second = existing?.let { s -> vm.assignedMushafs(s.id).firstOrNull { it != s.mushafId } }
                    StudentModal(
                        existing = existing,
                        existingSecondMushaf = second,
                        defaultMushaf = state.settings.reader.defaultMushaf,
                        onDismiss = { studentModalOpen = false },
                        onSave = { roll, name, cls, p, sec, notes, photo ->
                            vm.saveStudent(existing?.id, roll, name, cls, p, sec, notes, photo)
                            studentModalOpen = false
                        }
                    )
                }

                if (endLessonOpen) {
                    EndLessonModal(
                        categories = state.settings.categories,
                        assignedMushafs = state.currentStudentId?.let { vm.assignedMushafs(it) } ?: listOf(state.currentMushaf),
                        currentMushaf = state.currentMushaf,
                        activeLesson = state.activeLesson,
                        lastBoundary = state.lastBoundary,
                        currentPage = state.currentPage,
                        onDismiss = { endLessonOpen = false },
                        onSave = { catId, mushafId, fs, fa, fp, ts, ta, tp ->
                            vm.saveEndLesson(catId, mushafId, fs, fa, fp, ts, ta, tp)
                            endLessonOpen = false
                        }
                    )
                }

                if (historyOpen) {
                    LessonHistoryModal(
                        studentName = state.currentStudent?.name,
                        lessons = state.lessons.filter { it.studentId == state.currentStudentId },
                        dateFormat = state.settings.report.dateFormat,
                        onDismiss = { historyOpen = false }
                    )
                }

                if (pageJumpOpen) {
                    PageJumpDialog(
                        currentPage = state.currentPage,
                        maxPage = QuranConstants.MUSHAFS[state.currentMushaf]?.pages ?: 604,
                        onDismiss = { pageJumpOpen = false },
                        onJump = { vm.goToPage(it); pageJumpOpen = false }
                    )
                }

                ayahMenuTarget?.let { (word, page) ->
                    AyahActionDialog(
                        word = word,
                        page = page,
                        onDismiss = { ayahMenuTarget = null },
                        onPlay = { vm.playAyah(word.surah, word.ayah, force = true) },
                        onStartHere = { vm.startLessonAt(word.surah, word.ayah, page) },
                        onEndHere = {
                            if (vm.setEndBoundary(word.surah, word.ayah, page)) {
                                endLessonOpen = true
                            }
                        }
                    )
                }
            }

            // Toast notification overlay
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp)
            ) {
                Box(
                    Modifier.background(HifzColors.Surface2, RoundedCornerShape(9.dp))
                        .border(1.dp, HifzColors.Gold500, RoundedCornerShape(9.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(state.toastMessage ?: "", color = HifzColors.Text1, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SmallIconBtn(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = HifzColors.Text1, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PillChip(text: String, highlight: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(HifzColors.Surface2)
            .border(1.dp, if (highlight) HifzColors.Gold500 else HifzColors.Border2, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (highlight) HifzColors.Gold400 else HifzColors.Text1, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DockButton(
    text: String,
    active: Boolean = false,
    audioOn: Boolean = false,
    dangerOn: Boolean = false,
    pencilOn: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        active -> HifzColors.Gold500
        audioOn -> HifzColors.Emerald600
        dangerOn -> HifzColors.DangerSoftBg
        pencilOn -> HifzColors.PencilBlue
        else -> HifzColors.Surface2
    }
    val border = when {
        active -> HifzColors.Gold400
        audioOn -> HifzColors.Emerald500
        dangerOn -> HifzColors.Danger
        pencilOn -> Color(0xFF1D4ED8)
        else -> HifzColors.Border2
    }
    val fg = when {
        active -> HifzColors.Emerald900
        audioOn || pencilOn -> Color.White
        dangerOn -> HifzColors.DangerSoftText
        else -> HifzColors.Text1
    }
    Box(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DrawerLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = HifzColors.Text3,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun DrawerItem(icon: String, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(icon, fontSize = 15.sp)
        Text(label, color = HifzColors.Text1, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
