package com.alhalaqah.hifz.nativeapp.data

import androidx.room.withTransaction

/** Student-specific Mushaf position and dual-Mushaf assignment management. */
class ReadingStateRepository(private val db: HifzDatabase) {
    private val dao = db.dao()

    suspend fun currentPage(studentId: String, mushafId: String): Int =
        dao.getPageState(studentId, mushafId)?.page ?: 1

    suspend fun savePage(studentId: String, mushafId: String, page: Int) {
        require(studentId.isNotBlank())
        require(mushafId == "madani" || mushafId == "indopak")
        val max = if (mushafId == "madani") 604 else 610
        require(page in 1..max)
        val existing = dao.getPageState(studentId, mushafId)
        dao.putPageState(PageStateEntity(
            id = existing?.id ?: "$studentId:$mushafId",
            studentId = studentId,
            mushafId = mushafId,
            page = page
        ))
    }

    suspend fun assignMushaf(studentId: String, mushafId: String, primary: Boolean) {
        require(mushafId == "madani" || mushafId == "indopak")
        require(dao.getStudent(studentId) != null)
        db.withTransaction {
            val existing = dao.assignmentsFor(studentId)
            if (primary) {
                existing.filter { it.primary }.forEach {
                    dao.putAssignment(it.copy(primary = false))
                }
            }
            dao.putAssignment(AssignmentEntity(
                id = "$studentId:$mushafId",
                studentId = studentId,
                mushafId = mushafId,
                primary = primary || existing.none { it.primary }
            ))
        }
    }
}
