package com.alhalaqah.hifz.nativeapp

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.alhalaqah.hifz.nativeapp.data.HifzDatabaseProvider
import com.alhalaqah.hifz.nativeapp.data.StudentEntity
import com.alhalaqah.hifz.nativeapp.data.StudentRepository
import com.alhalaqah.hifz.nativeapp.data.ReadingStateRepository
import com.alhalaqah.hifz.nativeapp.data.LegacyQuranAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.alhalaqah.hifz.nativeapp.ui.MushafPageView
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Native home shell with real local student storage and student-specific reading
 * position. Feature modules are being connected incrementally; legacy WebView is
 * not used as a fallback.
 */
class MainActivity : AppCompatActivity() {
    private val db by lazy { HifzDatabaseProvider.get(this) }
    private val students by lazy { StudentRepository(db) }
    private val reading by lazy { ReadingStateRepository(db) }
    private lateinit var root: LinearLayout
    private lateinit var studentList: LinearLayout
    private lateinit var pageView: MushafPageView
    private lateinit var pageLabel: TextView
    private var selectedStudent: StudentEntity? = null
    private var mushafId = "madani"
    private var page = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildHome()
        observeStudents()
    }

    private fun buildHome() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF075B46.toInt())
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
        }
        header.addView(label("الحلقة — حفظ القرآن", 21f, 0xFFFFE8B0.toInt()), LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(action("طلاب +") { addStudent() })
        root.addView(header)

        val selector = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 4, 8, 4)
        }
        selector.addView(action("Madinah 604") { changeMushaf("madani") })
        selector.addView(action("Indo-Pak 610") { changeMushaf("indopak") })
        selector.addView(action("طلاب") { showStudentPanel() })
        root.addView(selector)

        pageLabel = label("Page 1", 14f, 0xFFFFE8B0.toInt())
        pageLabel.gravity = Gravity.CENTER
        root.addView(pageLabel)

        pageView = MushafPageView(this)
        root.addView(pageView, LinearLayout.LayoutParams(-1, 0, 1f))
        val navigation = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(8, 4, 8, 8)
        }
        navigation.addView(action("‹ Previous") { movePage(-1) })
        navigation.addView(action("Next ›") { movePage(1) })
        navigation.addView(action("Go to page") { askPage() })
        root.addView(navigation)
        setContentView(root)
        showEmptyPage()
    }

    private fun observeStudents() {
        lifecycleScope.launch {
            students.observeStudents().collect { items ->
                if (selectedStudent == null && items.isNotEmpty()) selectStudent(items.first())
                if (items.isEmpty()) {
                    selectedStudent = null
                    page = 1
                    showEmptyPage()
                }
            }
        }
    }

    private fun addStudent() {
        val field = EditText(this).apply { hint = "Student name" }
        AlertDialog.Builder(this)
            .setTitle("Add student")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val name = field.text.toString().trim()
                if (name.isNotEmpty()) lifecycleScope.launch {
                    val student = StudentEntity(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        createdAt = System.currentTimeMillis()
                    )
                    students.save(student)
                    selectStudent(student)
                }
            }.show()
    }

    private fun showStudentPanel() {
        lifecycleScope.launch {
            val snapshot = db.dao().allStudents()
            if (snapshot.isEmpty()) {
                addStudent()
                return@launch
            }
            AlertDialog.Builder(this@MainActivity)
                .setTitle("Select student")
                .setItems(snapshot.map { it.name }.toTypedArray()) { _, which -> selectStudent(snapshot[which]) }
                .setNeutralButton("Add student") { _, _ -> addStudent() }
                .show()
        }
    }

    private fun selectStudent(student: StudentEntity) {
        selectedStudent = student
        lifecycleScope.launch {
            page = reading.currentPage(student.id, mushafId)
            renderPageLabel()
        }
    }

    private fun changeMushaf(id: String) {
        mushafId = id
        val student = selectedStudent
        lifecycleScope.launch {
            page = if (student == null) 1 else reading.currentPage(student.id, id)
            renderPageLabel()
        }
    }

    private fun movePage(delta: Int) {
        val max = if (mushafId == "madani") 604 else 610
        page = (page + delta).coerceIn(1, max)
        selectedStudent?.let { student ->
            lifecycleScope.launch { reading.savePage(student.id, mushafId, page) }
        }
        renderPageLabel()
    }

    private fun askPage() {
        val field = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(page.toString())
        }
        AlertDialog.Builder(this)
            .setTitle("Go to page")
            .setView(field)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Open") { _, _ ->
                val max = if (mushafId == "madani") 604 else 610
                page = (field.text.toString().toIntOrNull() ?: page).coerceIn(1, max)
                selectedStudent?.let { student ->
                    lifecycleScope.launch { reading.savePage(student.id, mushafId, page) }
                }
                renderPageLabel()
            }.show()
    }

    private fun renderPageLabel() {
        pageLabel.text = (selectedStudent?.name ?: "No student") + "  •  " +
            (if (mushafId == "madani") "Madinah" else "Indo-Pak") + "  •  Page " + page
        showEmptyPage()
    }

    private fun showEmptyPage() {
        pageView.submitPage(page.toString(), emptyList(), null)
        if (::pageLabel.isInitialized) renderLabelOnly()
        lifecycleScope.launch {
            val requestedPage = page
            val requestedMushaf = mushafId
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val source = LegacyQuranAssets(this@MainActivity)
                    val rows = source.readMushafLines(requestedMushaf).filter { it.page == requestedPage }.sortedBy { it.line }
                    val words = source.readWords().associateBy { it.wordNumberAll }
                    val font = if (requestedMushaf == "madani") source.loadPageTypeface(requestedPage) else source.loadIndoPakTypeface()
                    val rendered = rows.map { line ->
                        val first = line.rangeStart
                        val last = line.rangeEnd
                        if (first == null || last == null) line.type.removePrefix("'").removeSuffix("'")
                        else (first..last).mapNotNull { words[it] }
                            .joinToString(" ") { if (requestedMushaf == "madani") it.qpcV1 else it.indopak }
                    }
                    Pair(rendered, font)
                }
            }
            if (requestedPage == page && requestedMushaf == mushafId && result.isSuccess) {
                val (rendered, font) = result.getOrThrow()
                pageView.submitPage(requestedPage.toString(), rendered, font)
                pageLabel.text = (selectedStudent?.name ?: "Select a student") +
                    "  •  " + (if (requestedMushaf == "madani") "Madinah" else "Indo-Pak") +
                    "  •  Page " + requestedPage
            } else if (result.isFailure) {
                pageLabel.text = "Quran page load error: " + (result.exceptionOrNull()?.message ?: "unknown")
            }
        }
    }

    private fun renderLabelOnly() {
        pageLabel.text = (selectedStudent?.name ?: "Select a student") +
            "  •  Page " + page + "  •  Quran page data is loading"
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun action(value: String, click: () -> Unit) = Button(this).apply {
        text = value
        textSize = 12f
        setOnClickListener { click() }
    }
}
