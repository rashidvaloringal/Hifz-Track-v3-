package com.alhalaqah.hifz.ui

import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alhalaqah.hifz.HifzTrackApp
import com.alhalaqah.hifz.data.audio.AudioPlayResult
import com.alhalaqah.hifz.data.model.AppSettings
import com.alhalaqah.hifz.data.model.AssignmentEntity
import com.alhalaqah.hifz.data.model.DrawPoint
import com.alhalaqah.hifz.data.model.DrawingEntity
import com.alhalaqah.hifz.data.model.InstitutionSettings
import com.alhalaqah.hifz.data.model.LessonBoundary
import com.alhalaqah.hifz.data.model.LessonCategory
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.MarkEntity
import com.alhalaqah.hifz.data.model.MarkingTool
import com.alhalaqah.hifz.data.model.PageLine
import com.alhalaqah.hifz.data.model.QuranWord
import com.alhalaqah.hifz.data.model.StudentEntity
import com.alhalaqah.hifz.data.model.UndoAction
import com.alhalaqah.hifz.data.pdf.PdfReportGenerator
import com.alhalaqah.hifz.data.pdf.ReportSummaryData
import com.alhalaqah.hifz.util.QuranConstants
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

data class HifzUiState(
    val ready: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val students: List<StudentEntity> = emptyList(),
    val assignments: List<AssignmentEntity> = emptyList(),
    val lessons: List<LessonEntity> = emptyList(),
    val marks: List<MarkEntity> = emptyList(),
    val drawings: List<DrawingEntity> = emptyList(),
    val currentStudentId: String? = null,
    val currentMushaf: String = "madani",
    val currentPage: Int = 1,
    val currentTool: MarkingTool = MarkingTool.UNDERLINE,
    val pencilActive: Boolean = false,
    val pencilErasing: Boolean = false,
    val currentLessonId: String? = null,
    val selectedLessonDate: String = QuranConstants.todayIso(),
    val lastBoundary: LessonBoundary? = null,
    val rightPageLines: List<Pair<PageLine, List<QuranWord>>> = emptyList(),
    val leftPageLines: List<Pair<PageLine, List<QuranWord>>> = emptyList(),
    val rightPageNum: Int = 1,
    val leftPageNum: Int? = null,
    val fullscreen: Boolean = false,
    val storageConfigured: Boolean = false,
    val storageStatusText: String = "Select a parent folder once; HifzTrack/Audio, Backup, StudentPhotos, Reports and Database will be created automatically.",
    val audioStatusText: String = "Offline audio folder not checked yet.",
    val bundledQcfCount: Int = 0,
    val toastMessage: String? = null,
    val isSpreadMode: Boolean = false
) {
    val currentStudent: StudentEntity? get() = students.find { it.id == currentStudentId }
    val activeCategory: LessonCategory?
        get() {
            val id = currentStudent?.defaultCategoryId ?: settings.categories.firstOrNull()?.id
            return settings.categories.find { it.id == id } ?: settings.categories.firstOrNull()
        }
    val activeLesson: LessonEntity?
        get() {
            val sid = currentStudentId ?: return null
            val byId = currentLessonId?.let { cid -> lessons.find { it.id == cid && it.studentId == sid && it.endedAt == null } }
            return byId ?: lessons.filter { it.studentId == sid && it.endedAt == null }
                .maxByOrNull { it.startedAt ?: it.createdAt }
        }
    val currentPageMarks: Map<Int, String>
        get() = marks.asSequence()
            .filter { it.studentId == currentStudentId && it.mushafId == currentMushaf }
            .associate { it.wordNumberAll to it.type }
}

class HifzViewModel(private val app: HifzTrackApp) : ViewModel() {
    private val repo = app.repository
    private val audio = app.audioManager
    private val _state = MutableStateFlow(HifzUiState())
    val state: StateFlow<HifzUiState> = _state.asStateFlow()

    private val undoStack = mutableListOf<UndoAction>()
    private var backupJob: Job? = null
    private var toastJob: Job? = null
    private var audioFolderUri: Uri? = null

    init {
        viewModelScope.launch {
            boot()
        }
    }

    private suspend fun boot() {
        val bundledFonts = app.fontLoader.countBundledQcfFonts()
        val storageStatus = repo.storage.getStatus()
        audioFolderUri = storageStatus.audioUri

        if (storageStatus.configured) {
            repo.restoreFromSafIfEmpty()
        }

        val settings = repo.loadSettings()
        applyLocale(settings.language)

        var students = repo.getAllStudents()
        var assignments = repo.getAllAssignments()
        if (students.isEmpty()) {
            val starter = StudentEntity(
                id = "stu_default",
                name = "Hafidh Student",
                mushafId = settings.reader.defaultMushaf,
                defaultCategoryId = settings.categories.firstOrNull()?.id,
                createdAt = QuranConstants.nowIso()
            )
            repo.saveStudent(starter, null)
            students = repo.getAllStudents()
            assignments = repo.getAllAssignments()
        }

        val lastId = repo.getLastStudentId()
        val currentStu = students.find { it.id == lastId } ?: students.first()
        val mushaf = currentStu.mushafId.ifBlank { settings.reader.defaultMushaf }
        val pageState = repo.getPageState(currentStu.id, mushaf)
        val lessons = repo.getAllLessons()
        val activeLesson = lessons.filter { it.studentId == currentStu.id && it.endedAt == null }
            .maxByOrNull { it.startedAt ?: it.createdAt }

        _state.update {
            it.copy(
                ready = true,
                settings = settings,
                students = students,
                assignments = assignments,
                lessons = lessons,
                marks = repo.getAllMarks(),
                drawings = repo.getAllDrawings(),
                currentStudentId = currentStu.id,
                currentMushaf = mushaf,
                currentPage = pageState?.page ?: 1,
                currentLessonId = activeLesson?.id,
                storageConfigured = storageStatus.configured,
                storageStatusText = if (storageStatus.configured) "HifzTrack folders ready. Automatic backups are enabled." else it.storageStatusText,
                audioStatusText = if (storageStatus.configured) "HifzTrack/Audio is ready. Copy MP3 files directly into this folder." else "Set up the HifzTrack storage folder in Data settings first.",
                bundledQcfCount = bundledFonts
            )
        }
        loadCurrentPageLines()
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _state.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2300)
            _state.update { it.copy(toastMessage = null) }
        }
    }

    fun setSpreadMode(spread: Boolean) {
        if (_state.value.isSpreadMode == spread) return
        _state.update { it.copy(isSpreadMode = spread) }
        viewModelScope.launch { loadCurrentPageLines() }
    }

    private suspend fun loadCurrentPageLines() {
        val s = _state.value
        val maxPages = QuranConstants.MUSHAFS[s.currentMushaf]?.pages ?: 604
        val rPage = if (s.isSpreadMode) {
            if (s.currentPage % 2 == 1) s.currentPage else (s.currentPage - 1).coerceAtLeast(1)
        } else {
            s.currentPage.coerceIn(1, maxPages)
        }
        val lPage = if (s.isSpreadMode && rPage + 1 <= maxPages) rPage + 1 else null
        val rLines = repo.getPageData(s.currentMushaf, rPage)
        val lLines = if (lPage != null) repo.getPageData(s.currentMushaf, lPage) else emptyList()
        _state.update {
            it.copy(
                rightPageNum = rPage,
                leftPageNum = lPage,
                rightPageLines = rLines,
                leftPageLines = lLines
            )
        }
    }

    fun goToPage(page: Int) {
        val s = _state.value
        val max = QuranConstants.MUSHAFS[s.currentMushaf]?.pages ?: 604
        val target = page.coerceIn(1, max)
        _state.update { it.copy(currentPage = target) }
        viewModelScope.launch {
            s.currentStudentId?.let { repo.savePageState(it, s.currentMushaf, target) }
            loadCurrentPageLines()
            scheduleBackup()
        }
    }

    fun nextPage() {
        val s = _state.value
        val step = if (s.isSpreadMode) 2 else 1
        val max = QuranConstants.MUSHAFS[s.currentMushaf]?.pages ?: 604
        if (s.currentPage < max) goToPage(s.currentPage + step)
    }

    fun prevPage() {
        val s = _state.value
        val step = if (s.isSpreadMode) 2 else 1
        if (s.currentPage > 1) goToPage(s.currentPage - step)
    }

    fun goToSurah(surah: Int) {
        viewModelScope.launch {
            val page = repo.findPageForSurah(_state.value.currentMushaf, surah)
            goToPage(page)
        }
    }

    fun goToJuz(juz: Int) {
        viewModelScope.launch {
            val page = repo.findPageForJuz(_state.value.currentMushaf, juz)
            goToPage(page)
        }
    }

    fun assignedMushafs(studentId: String): List<String> =
        _state.value.assignments.filter { it.studentId == studentId }.map { it.mushafId }

    fun switchMushaf(mushafId: String) {
        val stu = _state.value.currentStudent ?: return
        val assigned = assignedMushafs(stu.id)
        if (assigned.isNotEmpty() && mushafId !in assigned) {
            showToast("Not assigned to this student")
            return
        }
        viewModelScope.launch {
            val ps = repo.getPageState(stu.id, mushafId)
            _state.update { it.copy(currentMushaf = mushafId, currentPage = ps?.page ?: 1) }
            loadCurrentPageLines()
        }
    }

    fun selectStudent(id: String) {
        val stu = _state.value.students.find { it.id == id } ?: return
        repo.setLastStudentId(id)
        viewModelScope.launch {
            val mushaf = stu.mushafId.ifBlank { "madani" }
            val ps = repo.getPageState(id, mushaf)
            val active = _state.value.lessons.filter { it.studentId == id && it.endedAt == null }
                .maxByOrNull { it.startedAt ?: it.createdAt }
            _state.update {
                it.copy(
                    currentStudentId = id,
                    currentMushaf = mushaf,
                    currentPage = ps?.page ?: 1,
                    currentLessonId = active?.id
                )
            }
            loadCurrentPageLines()
            showToast("${stu.name} selected")
        }
    }

    fun saveStudent(
        editId: String?,
        roll: String,
        name: String,
        className: String,
        primaryMushaf: String,
        secondMushaf: String?,
        notes: String,
        photoData: String
    ) {
        if (name.isBlank()) {
            showToast("Name required")
            return
        }
        val old = editId?.let { id -> _state.value.students.find { it.id == id } }
        val stu = StudentEntity(
            id = editId ?: QuranConstants.newId("stu"),
            roll = roll.trim(),
            name = name.trim(),
            className = className.trim(),
            notes = notes.trim(),
            photoData = photoData,
            mushafId = primaryMushaf,
            defaultCategoryId = old?.defaultCategoryId ?: _state.value.settings.categories.firstOrNull()?.id,
            createdAt = old?.createdAt ?: QuranConstants.nowIso()
        )
        viewModelScope.launch {
            repo.saveStudent(stu, secondMushaf?.takeIf { it.isNotBlank() })
            val students = repo.getAllStudents()
            val assignments = repo.getAllAssignments()
            _state.update { it.copy(students = students, assignments = assignments) }
            if (editId == null) selectStudent(stu.id)
            scheduleBackup()
            showToast("Saved")
        }
    }

    fun deleteStudent(id: String) {
        viewModelScope.launch {
            repo.deleteStudentCascade(id)
            val students = repo.getAllStudents()
            val assignments = repo.getAllAssignments()
            val nextId = if (_state.value.currentStudentId == id) students.firstOrNull()?.id else _state.value.currentStudentId
            _state.update {
                it.copy(
                    students = students,
                    assignments = assignments,
                    lessons = repo.getAllLessons(),
                    marks = repo.getAllMarks(),
                    drawings = repo.getAllDrawings(),
                    currentStudentId = nextId
                )
            }
            if (nextId != null) loadCurrentPageLines()
            scheduleBackup()
            showToast("Deleted")
        }
    }

    fun setLessonDate(isoDate: String) {
        _state.update { it.copy(selectedLessonDate = isoDate) }
        showToast("Lesson date: ${QuranConstants.formatDate(isoDate, _state.value.settings.report.dateFormat)}")
    }

    fun setDefaultCategory(catId: String) {
        val stu = _state.value.currentStudent ?: return
        val updated = stu.copy(defaultCategoryId = catId)
        viewModelScope.launch {
            repo.db.studentDao().upsert(updated)
            _state.update { it.copy(students = repo.getAllStudents()) }
            scheduleBackup()
            showToast("Category set")
        }
    }

    /* ===== Marking & Pencil Tools ===== */
    fun setTool(tool: MarkingTool) {
        if (tool == MarkingTool.PENCIL) {
            _state.update { it.copy(currentTool = tool, pencilActive = true, pencilErasing = false) }
            showToast("Pencil mode")
        } else {
            _state.update { it.copy(currentTool = tool, pencilActive = false, pencilErasing = false) }
        }
    }

    fun togglePencil() {
        val next = !_state.value.pencilActive
        _state.update {
            it.copy(
                pencilActive = next,
                pencilErasing = if (!next) false else it.pencilErasing,
                currentTool = if (next) MarkingTool.PENCIL else if (it.currentTool == MarkingTool.PENCIL) MarkingTool.UNDERLINE else it.currentTool
            )
        }
        if (next) showToast("Pencil mode")
    }

    fun setPencilErase(erase: Boolean) {
        _state.update { it.copy(pencilActive = true, pencilErasing = erase, currentTool = MarkingTool.PENCIL) }
        showToast(if (erase) "Pencil eraser" else "Pencil draw")
    }

    fun onWordTap(word: QuranWord, page: Int, onOpenAyahMenu: (QuranWord, Int) -> Unit) {
        val s = _state.value
        if (s.pencilActive) return
        // Independent master audio switch
        if (s.settings.audio.enabled) playAyah(word.surah, word.ayah, force = false)

        if (s.currentTool == MarkingTool.SELECT) {
            onOpenAyahMenu(word, page)
            return
        }
        val studentId = s.currentStudentId ?: run {
            showToast("Select a student first")
            return
        }
        viewModelScope.launch {
            if (s.currentTool == MarkingTool.ERASER) {
                val existing = s.marks.filter {
                    it.studentId == studentId && it.mushafId == s.currentMushaf && it.wordNumberAll == word.id
                }
                existing.forEach { m ->
                    undoStack.add(UndoAction.RestoreMark(m))
                    repo.db.markDao().deleteById(m.id)
                }
            } else {
                val existing = s.marks.find {
                    it.studentId == studentId && it.mushafId == s.currentMushaf && it.wordNumberAll == word.id
                }
                if (existing != null) {
                    undoStack.add(UndoAction.RestoreMark(existing))
                    if (existing.type == s.currentTool.id) {
                        repo.db.markDao().deleteById(existing.id)
                    } else {
                        repo.db.markDao().upsert(existing.copy(type = s.currentTool.id, updatedAt = QuranConstants.nowIso()))
                    }
                } else {
                    val rec = MarkEntity(
                        id = QuranConstants.newId("mark"),
                        studentId = studentId,
                        mushafId = s.currentMushaf,
                        page = page,
                        wordNumberAll = word.id,
                        verseKey = word.verseKey,
                        type = s.currentTool.id,
                        lessonId = s.currentLessonId,
                        createdAt = QuranConstants.nowIso()
                    )
                    undoStack.add(UndoAction.DeleteMark(rec.id, rec.wordNumberAll))
                    repo.db.markDao().upsert(rec)
                }
            }
            _state.update { it.copy(marks = repo.getAllMarks()) }
            scheduleBackup()
        }
    }

    fun undoLastMark() {
        val last = undoStack.removeLastOrNull() ?: run {
            showToast("Nothing to undo")
            return
        }
        viewModelScope.launch {
            when (last) {
                is UndoAction.DeleteMark -> repo.db.markDao().deleteById(last.markId)
                is UndoAction.RestoreMark -> repo.db.markDao().upsert(last.mark)
            }
            _state.update { it.copy(marks = repo.getAllMarks()) }
            scheduleBackup()
            showToast("Undone")
        }
    }

    fun clearPageMarks() {
        val s = _state.value
        val sid = s.currentStudentId ?: return
        viewModelScope.launch {
            repo.db.markDao().clearPage(sid, s.currentMushaf, s.rightPageNum)
            s.leftPageNum?.let { repo.db.markDao().clearPage(sid, s.currentMushaf, it) }
            _state.update { it.copy(marks = repo.getAllMarks()) }
            scheduleBackup()
            showToast("Cleared")
        }
    }

    fun saveDrawingStroke(side: String, page: Int, erase: Boolean, points: List<DrawPoint>) {
        if (points.size < 2) return
        val s = _state.value
        val sid = s.currentStudentId ?: return
        val entity = DrawingEntity(
            id = QuranConstants.newId("drw"),
            side = side,
            studentId = sid,
            mushafId = s.currentMushaf,
            page = page,
            erase = erase,
            color = if (erase) "#ffffff" else "#2563eb",
            width = if (erase) 22f else 3f,
            pointsJson = repo.json.encodeToString(points),
            createdAt = QuranConstants.nowIso()
        )
        viewModelScope.launch {
            repo.db.drawingDao().upsert(entity)
            _state.update { it.copy(drawings = repo.getAllDrawings()) }
            scheduleBackup()
        }
    }

    fun clearPagePencil() {
        val s = _state.value
        val sid = s.currentStudentId ?: return
        viewModelScope.launch {
            repo.db.drawingDao().clearPages(sid, s.currentMushaf, s.rightPageNum, s.leftPageNum ?: s.rightPageNum)
            _state.update { it.copy(drawings = repo.getAllDrawings()) }
            scheduleBackup()
            showToast("Pencil cleared")
        }
    }

    /* ===== Lesson Boundaries & Workflow ===== */
    fun startLessonAt(surah: Int, ayah: Int, page: Int) {
        val s = _state.value
        val stu = s.currentStudent ?: run {
            showToast("Select a student first")
            return
        }
        val surahName = QuranConstants.SURAH_NAMES.getOrElse(surah) { "" }
        val active = s.activeLesson
        val cat = s.activeCategory
        val now = QuranConstants.nowIso()
        val lesson = LessonEntity(
            id = active?.id ?: QuranConstants.newId("lesson"),
            studentId = stu.id,
            mushafId = active?.mushafId ?: s.currentMushaf,
            categoryId = active?.categoryId ?: cat?.id ?: "sabaq",
            categoryName = active?.categoryName ?: cat?.name ?: "سبق",
            categoryLabel = active?.categoryLabel ?: cat?.label ?: "New Lesson",
            lessonDate = active?.lessonDate ?: s.selectedLessonDate,
            startedDate = active?.startedDate ?: s.selectedLessonDate,
            fromSurah = surahName,
            fromAyah = ayah,
            fromPage = page,
            toSurah = active?.toSurah ?: "",
            toAyah = active?.toAyah,
            toPage = active?.toPage,
            startedAt = active?.startedAt ?: now,
            endedAt = null,
            createdAt = active?.createdAt ?: now
        )
        viewModelScope.launch {
            repo.db.lessonDao().upsert(lesson)
            _state.update {
                it.copy(
                    lessons = repo.getAllLessons(),
                    currentLessonId = lesson.id,
                    lastBoundary = null
                )
            }
            scheduleBackup()
            showToast("Lesson start saved: $surahName · $ayah")
        }
    }

    fun setEndBoundary(surah: Int, ayah: Int, page: Int): Boolean {
        if (_state.value.activeLesson == null) {
            showToast("Select 'Start lesson here' first")
            return false
        }
        val name = QuranConstants.SURAH_NAMES.getOrElse(surah) { "" }
        _state.update { it.copy(lastBoundary = LessonBoundary(name, ayah, page)) }
        showToast("End: $name · $ayah")
        return true
    }

    fun saveEndLesson(
        categoryId: String,
        mushafId: String,
        fromSurah: String,
        fromAyah: Int?,
        fromPage: Int?,
        toSurah: String,
        toAyah: Int?,
        toPage: Int?
    ) {
        val s = _state.value
        val stu = s.currentStudent ?: return
        val cat = s.settings.categories.find { it.id == categoryId }
        val active = s.activeLesson
        val now = QuranConstants.nowIso()
        val lesson = LessonEntity(
            id = active?.id ?: QuranConstants.newId("lesson"),
            studentId = stu.id,
            mushafId = mushafId,
            categoryId = categoryId,
            categoryName = cat?.name ?: categoryId,
            categoryLabel = cat?.label ?: "",
            lessonDate = active?.lessonDate ?: s.selectedLessonDate,
            startedDate = active?.startedDate ?: s.selectedLessonDate,
            endedDate = s.selectedLessonDate,
            fromSurah = fromSurah.ifBlank { active?.fromSurah ?: "" },
            fromAyah = fromAyah ?: active?.fromAyah,
            fromPage = fromPage ?: active?.fromPage,
            toSurah = toSurah.ifBlank { s.lastBoundary?.surah ?: "" },
            toAyah = toAyah ?: s.lastBoundary?.ayah,
            toPage = toPage ?: s.lastBoundary?.page,
            startedAt = active?.startedAt,
            endedAt = now,
            createdAt = active?.createdAt ?: now
        )
        viewModelScope.launch {
            repo.db.lessonDao().upsert(lesson)
            _state.update {
                it.copy(
                    lessons = repo.getAllLessons(),
                    currentLessonId = null,
                    lastBoundary = null
                )
            }
            scheduleBackup()
            showToast("Lesson saved")
        }
    }

    /* ===== Audio ===== */
    fun toggleAudio() {
        val s = _state.value
        val next = !s.settings.audio.enabled
        val updated = s.settings.copy(audio = s.settings.audio.copy(enabled = next))
        viewModelScope.launch {
            repo.saveSettings(updated)
            _state.update { it.copy(settings = updated) }
            if (!next) audio.stop()
            showToast(if (next) "Audio ON — tap an ayah to play" else "Audio OFF")
        }
    }

    fun playAyah(surah: Int, ayah: Int, force: Boolean) {
        val s = _state.value
        if (!force && !s.settings.audio.enabled) return
        audio.playAyah(
            audioFolderUri = audioFolderUri,
            surah = surah,
            ayah = ayah,
            reciter = s.settings.audio.reciter
        ) { result ->
            if (result is AudioPlayResult.Failed) {
                val msg = when (result.reason) {
                    "no_folder" -> "Set up HifzTrack folder in Settings → Data first"
                    "not_found" -> "MP3 for this ayah not found in HifzTrack/Audio"
                    "timing_not_found" -> "Timing data not available for this ayah"
                    "timing_not_supported" -> "Use per-ayah MP3 for this reciter (surah timings are Alafasy-only)"
                    else -> "Audio playback failed: ${result.reason}"
                }
                showToast(msg)
            }
        }
    }

    /* ===== Fullscreen ===== */
    fun toggleFullscreen() {
        _state.update { it.copy(fullscreen = !it.fullscreen) }
    }

    /* ===== Settings ===== */
    fun updateSettings(transform: (AppSettings) -> AppSettings, message: String? = null) {
        val updated = transform(_state.value.settings)
        viewModelScope.launch {
            repo.saveSettings(updated)
            _state.update { it.copy(settings = updated) }
            scheduleBackup()
            if (message != null) showToast(message)
        }
    }

    fun saveInstitution(inst: InstitutionSettings) {
        updateSettings({ it.copy(institution = inst) }, "Institution saved")
    }

    fun addCategory(arabicName: String, label: String) {
        if (arabicName.isBlank()) {
            showToast("Arabic name required")
            return
        }
        val cat = LessonCategory(
            id = QuranConstants.newId("cat"),
            name = arabicName.trim(),
            label = label.trim().ifBlank { arabicName.trim() }
        )
        updateSettings({ it.copy(categories = it.categories + cat) }, "Added")
    }

    fun removeCategory(id: String) {
        val cats = _state.value.settings.categories
        if (cats.size <= 1) {
            showToast("At least one required")
            return
        }
        updateSettings({ it.copy(categories = cats.filterNot { c -> c.id == id }) }, "Removed")
    }

    fun changeLanguage(lang: String) {
        if (lang !in listOf("en", "ml", "ar")) return
        updateSettings({ it.copy(language = lang) }, when (lang) {
            "ml" -> "ഭാഷ മാറ്റി"
            "ar" -> "تم تغيير اللغة"
            else -> "Language updated"
        })
        applyLocale(lang)
    }

    private fun applyLocale(lang: String) {
        val tag = when (lang) {
            "ml" -> "ml"
            "ar" -> "ar"
            else -> "en"
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    /* ===== Persistent SAF Storage & Backup/Restore ===== */
    fun onParentFolderSelected(uri: Uri, flags: Int) {
        viewModelScope.launch {
            val status = repo.storage.onParentFolderSelected(uri, flags)
            audioFolderUri = status.audioUri
            if (status.configured) {
                val restored = repo.restoreFromSafIfEmpty()
                if (restored) {
                    boot()
                    showToast("Previous data restored from permanent folder")
                } else {
                    backupNow()
                }
            }
            _state.update {
                it.copy(
                    storageConfigured = status.configured,
                    storageStatusText = if (status.configured) {
                        "HifzTrack folders ready. Automatic backups are enabled."
                    } else {
                        status.error ?: "Folder setup failed"
                    },
                    audioStatusText = if (status.configured) {
                        "HifzTrack/Audio is ready. Copy MP3 files directly into this folder."
                    } else {
                        "Set up the HifzTrack storage folder in Data settings first."
                    }
                )
            }
        }
    }

    private fun scheduleBackup() {
        if (!_state.value.storageConfigured) return
        backupJob?.cancel()
        backupJob = viewModelScope.launch {
            delay(2500)
            repo.backupToSaf()
        }
    }

    fun backupNow() {
        viewModelScope.launch {
            val result = repo.backupToSaf()
            result.onSuccess { showToast("Permanent backup saved") }
                .onFailure { showToast("Backup failed: ${it.message}") }
        }
    }

    suspend fun getExportJson(): String = repo.exportBackupJson()

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = repo.storage.readJsonFromUri(uri)
            if (raw.isNullOrBlank()) {
                showToast("Backup file is empty")
                return@launch
            }
            repo.restoreFromJson(raw)
                .onSuccess {
                    boot()
                    showToast("Restored")
                }
                .onFailure {
                    showToast("Restore failed: ${it.message}")
                }
        }
    }

    fun resyncQuranDb() {
        viewModelScope.launch {
            repo.quranDb.reinitializeFromAsset()
            loadCurrentPageLines()
            showToast("Quran database refreshed")
        }
    }

    fun generateReportPdfBytes(
        studentId: String,
        periodLabel: String,
        fromDate: String?,
        toDate: String?
    ): ByteArray {
        val s = _state.value
        val student = s.students.find { it.id == studentId }
        val filteredLessons = s.lessons.filter { l ->
            val matchStudent = studentId == "all" || l.studentId == studentId
            val startD = l.startedDate.ifBlank { l.lessonDate }
            val endD = l.endedDate ?: l.endedAt?.take(10) ?: startD
            val matchFrom = fromDate.isNullOrBlank() || endD >= fromDate
            val matchTo = toDate.isNullOrBlank() || startD <= toDate
            matchStudent && matchFrom && matchTo
        }.sortedBy { it.lessonDate }

        val filteredMarks = s.marks.filter { m ->
            val matchStudent = studentId == "all" || m.studentId == studentId
            val d = m.createdAt.take(10)
            val matchFrom = fromDate.isNullOrBlank() || d >= fromDate
            val matchTo = toDate.isNullOrBlank() || d <= toDate
            matchStudent && matchFrom && matchTo
        }
        val pages = filteredLessons.map { "${it.studentId}_${it.mushafId}_${it.toPage ?: it.fromPage}" }.toSet().size
        val summary = ReportSummaryData(
            lessons = filteredLessons.size,
            pages = pages,
            ghalat = filteredMarks.count { it.type == "ghalat" },
            tajweed = filteredMarks.count { it.type == "tajweed" }
        )
        return PdfReportGenerator.generate(s.settings, student, periodLabel, filteredLessons, summary)
    }

    companion object {
        fun factory(app: HifzTrackApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HifzViewModel(app) as T
        }
    }
}
