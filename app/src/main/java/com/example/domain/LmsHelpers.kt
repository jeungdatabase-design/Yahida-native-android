package com.example.domain

import com.example.data.repository.LmsSnapshot
import com.example.domain.model.AppDestination
import com.example.domain.model.Course
import com.example.domain.model.Exam
import com.example.domain.model.ExamQuestion
import com.example.domain.model.ExamResult
import com.example.domain.model.Materi
import com.example.domain.model.NotificationItem
import com.example.domain.model.RekapRow
import com.example.domain.model.Submission
import com.example.domain.model.TaskItem
import com.example.domain.model.User

object LmsHelpers {

    fun visibleCourses(snapshot: LmsSnapshot, me: User): List<Course> =
        snapshot.courses.filter { c ->
            me.isGuru || (c.isActive && c.kelas == me.kelas)
        }

    fun activeMateriList(course: Course, isGuru: Boolean): List<Materi> =
        if (isGuru) course.materi else course.materi.filter { it.isActive }

    fun courseName(snapshot: LmsSnapshot, courseId: String): String =
        snapshot.courses.firstOrNull { it.id == courseId }?.name ?: "-"

    fun userName(snapshot: LmsSnapshot, userId: String): String =
        snapshot.users.firstOrNull { it.id == userId }?.name ?: "Pengguna"

    fun doneMateriIds(snapshot: LmsSnapshot, userId: String, courseId: String): Set<String> =
        snapshot.progressByUser[userId]?.get(courseId)?.toSet() ?: emptySet()

    fun courseProgressPct(snapshot: LmsSnapshot, userId: String, course: Course): Int {
        val activeMateri = course.materi.filter { it.isActive }
        if (activeMateri.isEmpty()) return 0
        val doneSet = doneMateriIds(snapshot, userId, course.id)
        val validDone = activeMateri.count { it.id in doneSet }
        return ((validDone.toFloat() / activeMateri.size) * 100f).toInt().coerceIn(0, 100)
    }

    fun firstUnlockedMateriIndex(snapshot: LmsSnapshot, userId: String, course: Course): Int {
        val activeMateri = course.materi.filter { it.isActive }
        val doneSet = doneMateriIds(snapshot, userId, course.id)
        val idx = activeMateri.indexOfFirst { it.id !in doneSet }
        return if (idx < 0) activeMateri.size else idx
    }

    fun visibleTasks(snapshot: LmsSnapshot, me: User): List<TaskItem> {
        val courseIds = visibleCourses(snapshot, me).map { it.id }.toSet()
        return snapshot.tasks.filter { it.courseId in courseIds }.sortedBy { it.due }
    }

    fun visibleExams(snapshot: LmsSnapshot, me: User): List<Exam> {
        val courseIds = visibleCourses(snapshot, me).map { it.id }.toSet()
        return snapshot.exams.filter { it.courseId in courseIds }.sortedBy { it.date }
    }

    fun mySubmission(snapshot: LmsSnapshot, taskId: String, userId: String): Submission? =
        snapshot.submissions.firstOrNull { it.taskId == taskId && it.userId == userId }

    fun myExamResult(snapshot: LmsSnapshot, examId: String, userId: String): ExamResult? =
        snapshot.results.firstOrNull { it.examId == examId && it.userId == userId }

    fun pendingTasks(snapshot: LmsSnapshot, me: User): List<TaskItem> =
        visibleTasks(snapshot, me).filter { mySubmission(snapshot, it.id, me.id) == null }

    fun pendingExams(snapshot: LmsSnapshot, me: User): List<Exam> {
        val today = DateUtils.todayIso()
        return visibleExams(snapshot, me).filter { ex ->
            ex.isActive &&
                myExamResult(snapshot, ex.id, me.id) == null &&
                !(ex.until.isNotBlank() && ex.until < today)
        }
    }

    fun ungradedSubmissions(snapshot: LmsSnapshot): List<Submission> {
        val validTaskIds = snapshot.tasks.map { it.id }.toSet()
        return snapshot.submissions.filter { it.grade == null && it.taskId in validTaskIds }
    }

    fun isExamOpen(exam: Exam, today: String = DateUtils.todayIso()): Boolean =
        exam.isActive && exam.date <= today && (exam.until.isBlank() || today <= exam.until)

    fun isExamUsed(snapshot: LmsSnapshot, examId: String): Boolean =
        snapshot.results.any { it.examId == examId } ||
            snapshot.attempts.keys.any { it.endsWith("_$examId") }

    fun buildNotifications(snapshot: LmsSnapshot, me: User): Pair<List<NotificationItem>, Int> {
        val list = mutableListOf<NotificationItem>()
        var badge = 0
        val today = DateUtils.todayIso()

        if (me.isGuru) {
            val ungraded = ungradedSubmissions(snapshot)
            val pendingStudents = snapshot.users.filter { it.isSiswa && it.isPending }
            badge = ungraded.size + pendingStudents.size
            if (pendingStudents.isNotEmpty()) {
                list.add(
                    NotificationItem(
                        title = "Pendaftaran siswa",
                        subtitle = "${pendingStudents.size} akun menunggu persetujuan",
                        destination = AppDestination.SISWA
                    )
                )
            }
            if (ungraded.isNotEmpty() && !me.isSuperAdmin) {
                list.add(
                    NotificationItem(
                        title = "Tugas perlu dinilai",
                        subtitle = "${ungraded.size} pengumpulan menunggu nilai",
                        destination = AppDestination.TUGAS
                    )
                )
            }
        } else {
            pendingTasks(snapshot, me).forEach { t ->
                badge++
                val prefix = if (t.due < today) "Lewat tenggat · " else "Tenggat "
                list.add(
                    NotificationItem(
                        title = t.title,
                        subtitle = prefix + DateUtils.formatShortDate(t.due),
                        destination = AppDestination.TUGAS
                    )
                )
            }
            pendingExams(snapshot, me).forEach { e ->
                badge++
                val sub = if (e.date <= today) "Ujian sudah dibuka" else "Dibuka ${DateUtils.formatShortDate(e.date)}"
                list.add(
                    NotificationItem(
                        title = e.title,
                        subtitle = sub,
                        destination = AppDestination.UJIAN
                    )
                )
            }
        }

        snapshot.announcements
            .sortedByDescending { it.at }
            .take(2)
            .forEach { a ->
                list.add(
                    NotificationItem(
                        title = a.title,
                        subtitle = "Pengumuman · ${DateUtils.formatTimestamp(a.at)}",
                        destination = AppDestination.PENGUMUMAN
                    )
                )
            }

        return list to badge
    }

    /**
     * Parses question blocks matching the HTML format:
     * Question line
     * A. Option 1
     * B. Option 2
     * ...
     * Jawaban: B
     */
    fun parseExamQuestions(rawText: String): Pair<List<ExamQuestion>, Int> {
        val blocks = rawText.trim().split(Regex("\\n\\s*\\n")).filter { it.isNotBlank() }
        val optionRegex = Regex("^([A-Ea-e])[.)]\\s*(.+)$")
        val answerRegex = Regex("^jawaban\\s*[:=]\\s*([A-Ea-e])", RegexOption.IGNORE_CASE)

        val parsed = blocks.mapNotNull { block ->
            val lines = block.trim().split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) return@mapNotNull null
            val qText = lines[0]
            val opts = mutableListOf<String>()
            var ansIdx = -1
            for (line in lines.drop(1)) {
                val optMatch = optionRegex.find(line)
                if (optMatch != null) {
                    opts.add(optMatch.groupValues[2].trim())
                } else {
                    val ansMatch = answerRegex.find(line)
                    if (ansMatch != null) {
                        val letter = ansMatch.groupValues[1].uppercase()[0]
                        ansIdx = "ABCDE".indexOf(letter)
                    }
                }
            }
            if (qText.isNotEmpty() && opts.size >= 2 && ansIdx in opts.indices) {
                ExamQuestion(q = qText, o = opts, a = ansIdx)
            } else {
                null
            }
        }
        return parsed to blocks.size
    }

    fun formatQuestionsToText(questions: List<ExamQuestion>): String {
        return questions.joinToString("\n\n") { q ->
            val opts = q.o.mapIndexed { idx, opt ->
                val letter = "ABCDE".getOrNull(idx) ?: '?'
                "$letter. $opt"
            }.joinToString("\n")
            val ansLetter = "ABCDE".getOrNull(q.a) ?: 'A'
            "${q.q}\n$opts\nJawaban: $ansLetter"
        }
    }

    fun computeRekapRows(
        snapshot: LmsSnapshot,
        kelasFilter: String,
        courseFilter: String
    ): List<RekapRow> {
        val filteredCourses = snapshot.courses.filter {
            (kelasFilter == "Semua" || it.kelas == kelasFilter) &&
                (courseFilter == "Semua" || it.id == courseFilter)
        }
        val courseIds = filteredCourses.map { it.id }.toSet()
        val tasks = snapshot.tasks.filter { it.courseId in courseIds }
        val exams = snapshot.exams.filter { it.courseId in courseIds }

        fun avg(nums: List<Int>): Int? =
            if (nums.isEmpty()) null else Math.round(nums.average()).toInt()

        return snapshot.users
            .filter { it.isSiswa && !it.isPending && (kelasFilter == "Semua" || it.kelas == kelasFilter) }
            .sortedWith(compareBy<User> { it.kelas }.thenBy { it.name })
            .map { student ->
                val mine = filteredCourses.filter { it.kelas == student.kelas }
                val totalMateri = mine.sumOf { it.materi.size }
                val doneMateri = mine.sumOf { c ->
                    val d = doneMateriIds(snapshot, student.id, c.id)
                    c.materi.count { it.id in d }
                }
                val progPct = if (totalMateri == 0) 0 else Math.round(doneMateri * 100f / totalMateri)

                val mineCourseIds = mine.map { it.id }.toSet()
                val mineTasks = tasks.filter { it.courseId in mineCourseIds }
                val subs = mineTasks.mapNotNull { mySubmission(snapshot, it.id, student.id) }
                val taskGrades = subs.mapNotNull { it.grade }

                val mineExams = exams.filter { it.courseId in mineCourseIds }
                val results = mineExams.mapNotNull { myExamResult(snapshot, it.id, student.id)?.score }

                val at = avg(taskGrades)
                val ae = avg(results)
                val overall = avg(listOfNotNull(at, ae))

                RekapRow(
                    user = student,
                    progPct = progPct,
                    taskDone = subs.size,
                    taskTotal = mineTasks.size,
                    avgTask = at,
                    examDone = results.size,
                    examTotal = mineExams.size,
                    avgExam = ae,
                    overallAvg = overall
                )
            }
    }

    private fun csvCell(v: Any?): String {
        var t = v?.toString().orEmpty()
        if (t.isNotEmpty() && t[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            t = "'$t"
        }
        return "\"${t.replace("\"", "\"\"")}\""
    }

    fun generateExamCsv(snapshot: LmsSnapshot, examId: String): String {
        val header = listOf("Nama", "NIS", "Kelas", "Benar", "Total soal", "Skor", "Waktu selesai")
        val rows = snapshot.results
            .filter { it.examId == examId }
            .sortedByDescending { it.score }
            .map { r ->
                val u = snapshot.users.firstOrNull { it.id == r.userId }
                listOf(
                    u?.name ?: "Pengguna",
                    u?.nis.orEmpty(),
                    u?.kelas.orEmpty(),
                    r.ok,
                    r.total,
                    r.score,
                    DateUtils.formatFullTimestamp(r.at)
                )
            }
        return "\uFEFF" + (listOf(header) + rows)
            .joinToString("\r\n") { line -> line.joinToString(";") { csvCell(it) } }
    }

    fun generateRekapCsv(
        snapshot: LmsSnapshot,
        kelasFilter: String,
        courseFilter: String
    ): String {
        val header = listOf(
            "Nama", "NIS", "Kelas", "Progres (%)",
            "Tugas dikumpulkan", "Total tugas", "Nilai tugas",
            "Ujian dikerjakan", "Total ujian", "Nilai ujian", "Rata-rata"
        )
        val rows = computeRekapRows(snapshot, kelasFilter, courseFilter).map { r ->
            listOf(
                r.user.name, r.user.nis, r.user.kelas, r.progPct,
                r.taskDone, r.taskTotal, r.avgTask ?: "",
                r.examDone, r.examTotal, r.avgExam ?: "", r.overallAvg ?: ""
            )
        }
        return "\uFEFF" + (listOf(header) + rows)
            .joinToString("\r\n") { line -> line.joinToString(";") { csvCell(it) } }
    }

    fun extractYouTubeId(url: String): String? {
        val regex = Regex("(?:youtube\\.com/(?:watch\\?(?:.*&)?v=|embed/|shorts/|live/)|youtu\\.be/)([\\w-]{11})")
        return regex.find(url)?.groupValues?.getOrNull(1)
    }

    fun isValidHttpUrl(url: String): Boolean =
        url.trim().startsWith("http://", ignoreCase = true) ||
            url.trim().startsWith("https://", ignoreCase = true)

    fun isVideoUrl(url: String): Boolean {
        val u = url.trim()
        if (u.isEmpty()) return false
        if (extractYouTubeId(u) != null) return true
        if (Regex("vimeo\\.com/(?:video/)?(\\d+)", RegexOption.IGNORE_CASE).containsMatchIn(u)) return true
        if (Regex("\\.(mp4|webm|ogg|m4v|3gp)(\\?.*)?$", RegexOption.IGNORE_CASE).containsMatchIn(u)) return true
        if (u.contains("drive.google.com/", ignoreCase = true)) return true
        return false
    }

    fun containsVideoUrl(rawText: String?): Boolean {
        if (rawText.isNullOrBlank()) return false
        if (!rawText.contains("http://", ignoreCase = true) && !rawText.contains("https://", ignoreCase = true)) {
            return false
        }
        return TASK_LINK_REGEX.findAll(rawText).any { isVideoUrl(it.groupValues[1]) }
    }

    fun isImageUrl(url: String): Boolean =
        Regex("\\.(png|jpe?g|webp|gif|bmp)(\\?.*)?$", RegexOption.IGNORE_CASE).containsMatchIn(url.trim())

    fun isAudioUrl(url: String): Boolean =
        Regex("\\.(mp3|wav|m4a|aac|flac|opus)(\\?.*)?$", RegexOption.IGNORE_CASE).containsMatchIn(url.trim())

    data class ExtractedMedia(
        val displayText: String,
        val videoUrls: List<String>,
        val imageUrls: List<String>,
        val audioUrls: List<String>,
        val otherUrls: List<String>
    ) {
        val hasAnyMedia: Boolean
            get() = videoUrls.isNotEmpty() || imageUrls.isNotEmpty() || audioUrls.isNotEmpty() || otherUrls.isNotEmpty()
    }

    private val TASK_LINK_REGEX = Regex("(?:@link:\\s*)?(https?://[^\\s<>\"'`]+)", RegexOption.IGNORE_CASE)
    private val STANDALONE_LINK_LINE_REGEX = Regex("^(?:@link:\\s*)?https?://\\S+$", RegexOption.IGNORE_CASE)

    fun extractMediaFromText(rawText: String?): ExtractedMedia {
        if (rawText.isNullOrBlank()) {
            return ExtractedMedia("", emptyList(), emptyList(), emptyList(), emptyList())
        }

        val foundUrls = linkedSetOf<String>()
        TASK_LINK_REGEX.findAll(rawText).forEach { match ->
            var url = match.groupValues[1].trim()
            while (url.isNotEmpty() && url.last() in charArrayOf('.', ',', ';', ':', '!', '?', ']', '}', '>')) {
                url = url.dropLast(1)
            }
            if (url.endsWith(")") && url.count { it == '(' } < url.count { it == ')' }) {
                url = url.dropLast(1)
            }
            if (isValidHttpUrl(url)) {
                foundUrls.add(url)
            }
        }

        val videos = mutableListOf<String>()
        val images = mutableListOf<String>()
        val audios = mutableListOf<String>()
        val others = mutableListOf<String>()

        foundUrls.forEach { url ->
            when {
                isVideoUrl(url) -> videos.add(url)
                isImageUrl(url) -> images.add(url)
                isAudioUrl(url) -> audios.add(url)
                else -> others.add(url)
            }
        }

        val cleanedLines = rawText.replace("\r\n", "\n")
            .split("\n")
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (STANDALONE_LINK_LINE_REGEX.matches(trimmed)) {
                    null
                } else {
                    line.replace(Regex("@link:\\s*(https?://)", RegexOption.IGNORE_CASE), "$1")
                }
            }

        return ExtractedMedia(
            displayText = cleanedLines.joinToString("\n").trim(),
            videoUrls = videos,
            imageUrls = images,
            audioUrls = audios,
            otherUrls = others
        )
    }
}
