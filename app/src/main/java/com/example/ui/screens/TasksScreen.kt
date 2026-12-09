package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ContentCodec
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.Course
import com.example.domain.model.Submission
import com.example.domain.model.TaskItem
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.MediaViewerDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaskMediaAttachmentsBlock
import com.example.ui.components.YahidaPanel
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@Composable
fun TasksScreen(
    uiState: AppUiState,
    onSaveTask: (id: String?, title: String, courseId: String, due: String, desc: String, late: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteTask: (id: String, onDone: () -> Unit) -> Unit,
    onSubmitTask: (taskId: String, text: String, onDone: () -> Unit) -> Unit,
    onGradeSubmission: (submissionId: String, gradeText: String, feedback: String) -> Unit,
    onSyncNow: () -> Unit,
    onToast: (String) -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val tasks = remember(snapshot.courses, snapshot.tasks, me) { LmsHelpers.visibleTasks(snapshot, me) }
    val courseNameById = remember(snapshot.courses) {
        snapshot.courses.associate { it.id to it.name }
    }
    val submissionsByTask = remember(snapshot.submissions, me.isGuru) {
        if (me.isGuru) snapshot.submissions.groupBy { it.taskId } else emptyMap()
    }
    val mySubmissionByTask = remember(snapshot.submissions, me.id, me.isGuru) {
        if (me.isGuru) emptyMap()
        else snapshot.submissions.filter { it.userId == me.id }.associateBy { it.taskId }
    }
    val today = remember { DateUtils.todayIso() }
    val pendingCount = remember(tasks, mySubmissionByTask, me.isGuru) {
        if (me.isGuru) 0 else tasks.count { it.id !in mySubmissionByTask }
    }

    var selectedTask by remember { mutableStateOf<TaskItem?>(null) }
    var editingTask by remember { mutableStateOf<Pair<Boolean, TaskItem?>>(false to null) }
    var mediaViewer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var zoomImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tasks_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (me.isGuru) 8.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(if (me.isGuru) 6.dp else 10.dp)) {
                if (!me.isGuru) {
                    OfflineStatusBanner(
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = snapshot.pendingActionCount,
                        onRetrySync = onSyncNow
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tugas & evaluasi",
                            style = if (me.isGuru) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            color = yColors.ink
                        )
                        Text(
                            text = when {
                                me.isGuru -> "Buat tugas dan nilai pengumpulan siswa."
                                pendingCount > 0 -> "$pendingCount tugas menunggu. Kerjakan sebelum tenggat."
                                else -> "Semua tugas sudah dikumpulkan."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                    if (me.isGuru) {
                        Spacer(Modifier.width(10.dp))
                        GoldPrimaryButton(
                            text = "Buat",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                if (snapshot.courses.isEmpty()) {
                                    onToast("Tambah mata pelajaran dulu")
                                } else {
                                    editingTask = true to null
                                }
                            },
                            testTag = "add_task_button"
                        )
                    }
                }
            }
        }

        if (tasks.isEmpty() && uiState.isSyncing) {
            item(key = "loading") {
                YahidaPanel {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = yColors.gold
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Memuat daftar tugas…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                }
            }
        } else if (tasks.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    title = "Belum ada tugas",
                    subtitle = if (me.isGuru) "Klik “Buat” untuk menambahkan tugas pertama." else "Belum ada tugas untuk kelasmu."
                )
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                val hasVideo = remember(task.id, task.desc) { LmsHelpers.containsVideoUrl(task.desc) }
                val videoTag = if (hasVideo) " · Video" else ""
                val courseName = courseNameById[task.courseId] ?: "-"
                YahidaPanel(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    if (me.isGuru) {
                        val subs = submissionsByTask[task.id].orEmpty()
                        val ungraded = subs.count { it.grade == null }
                        DashboardRowItem(
                            icon = Icons.AutoMirrored.Rounded.Assignment,
                            title = task.title,
                            subtitle = "$courseName$videoTag · ${subs.size} dikumpulkan · $ungraded belum dinilai",
                            trailing = {
                                StatusBadge(text = DateUtils.formatShortDate(task.due), tone = BadgeTone.NEUTRAL)
                            },
                            onClick = { selectedTask = task },
                            testTag = "task_row_${task.id}"
                        )
                    } else {
                        val sub = mySubmissionByTask[task.id]
                        val (badgeText, tone) = when {
                            sub != null && sub.grade != null -> "Nilai ${sub.grade}" to BadgeTone.GREEN
                            sub != null -> "Sudah dikumpulkan" to BadgeTone.NEUTRAL
                            task.due < today -> "Terlambat" to BadgeTone.RED
                            else -> "Perlu dikerjakan" to BadgeTone.GOLD
                        }
                        DashboardRowItem(
                            icon = Icons.AutoMirrored.Rounded.Assignment,
                            title = task.title,
                            subtitle = "$courseName$videoTag · Tenggat ${DateUtils.formatShortDate(task.due)}",
                            trailing = { StatusBadge(text = badgeText, tone = tone) },
                            onClick = { selectedTask = task },
                            testTag = "task_row_${task.id}"
                        )
                    }
                }
            }
        }
    }

    selectedTask?.let { task ->
        val freshTask = snapshot.tasks.firstOrNull { it.id == task.id }
        if (freshTask == null) {
            selectedTask = null
        } else if (me.isGuru) {
            TeacherTaskDetailDialog(
                uiState = uiState,
                task = freshTask,
                isFullscreenOpen = mediaViewer != null || zoomImage != null,
                onOpenFullscreenMedia = { title, url -> mediaViewer = title to url },
                onOpenZoomImage = { title, url -> zoomImage = title to url },
                onDismiss = { selectedTask = null },
                onEdit = {
                    selectedTask = null
                    editingTask = true to freshTask
                },
                onDelete = {
                    onDeleteTask(freshTask.id) { selectedTask = null }
                },
                onGrade = onGradeSubmission
            )
        } else {
            StudentTaskDetailDialog(
                task = freshTask,
                courseName = LmsHelpers.courseName(snapshot, freshTask.courseId),
                submission = LmsHelpers.mySubmission(snapshot, freshTask.id, me.id),
                busy = uiState.actionBusy,
                isFullscreenOpen = mediaViewer != null || zoomImage != null,
                onOpenFullscreenMedia = { title, url -> mediaViewer = title to url },
                onOpenZoomImage = { title, url -> zoomImage = title to url },
                onDismiss = { selectedTask = null },
                onSubmit = { text ->
                    onSubmitTask(freshTask.id, text) { selectedTask = null }
                }
            )
        }
    }

    if (editingTask.first) {
        TaskEditorDialog(
            courses = LmsHelpers.visibleCourses(snapshot, me),
            task = editingTask.second,
            busy = uiState.actionBusy,
            onDismiss = { editingTask = false to null },
            onSave = { title, courseId, due, desc, late ->
                onSaveTask(editingTask.second?.id, title, courseId, due, desc, late) {
                    editingTask = false to null
                }
            }
        )
    }

    mediaViewer?.let { (title, url) ->
        MediaViewerDialog(
            title = title,
            url = url,
            onDismiss = { mediaViewer = null }
        )
    }

    zoomImage?.let { (title, url) ->
        ZoomableImageDialog(
            title = title,
            url = url,
            onDismiss = { zoomImage = null }
        )
    }
}

@Composable
private fun StudentTaskDetailDialog(
    task: TaskItem,
    courseName: String,
    submission: Submission?,
    busy: Boolean,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (String, String) -> Unit,
    onOpenZoomImage: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val yColors = YahidaTheme.colors
    val today = DateUtils.todayIso()
    val isLocked = submission?.grade != null
    val isPastDueBlocked = task.due < today && !task.late && !isLocked
    var answerText by remember(task.id, submission?.id) { mutableStateOf(submission?.text.orEmpty()) }
    val extractedDesc = remember(task.desc) { LmsHelpers.extractMediaFromText(task.desc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(task.title)
                Text(
                    text = "$courseName · Tenggat ${DateUtils.formatShortDate(task.due)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (extractedDesc.displayText.isNotBlank()) {
                    Text(extractedDesc.displayText, style = MaterialTheme.typography.bodyMedium)
                }
                TaskMediaAttachmentsBlock(
                    rawText = task.desc,
                    titlePrefix = task.title,
                    isFullscreenOpen = isFullscreenOpen,
                    onOpenFullscreenMedia = onOpenFullscreenMedia,
                    onOpenZoomImage = onOpenZoomImage
                )

                when {
                    isPastDueBlocked -> {
                        Text(
                            text = "Tenggat sudah lewat dan tugas ini tidak menerima pengumpulan terlambat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.crimson
                        )
                        if (submission != null) {
                            val extractedSub = remember(submission.text) {
                                LmsHelpers.extractMediaFromText(submission.text)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = yColors.surfaceElevated,
                                border = BorderStroke(1.dp, yColors.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (extractedSub.displayText.isNotBlank()) {
                                        Text(
                                            text = extractedSub.displayText,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    TaskMediaAttachmentsBlock(
                                        rawText = submission.text,
                                        titlePrefix = "${task.title} · Jawabanmu",
                                        isFullscreenOpen = isFullscreenOpen,
                                        onOpenFullscreenMedia = onOpenFullscreenMedia,
                                        onOpenZoomImage = onOpenZoomImage
                                    )
                                }
                            }
                        }
                    }
                    isLocked && submission != null -> {
                        val extractedSub = remember(submission.text) {
                            LmsHelpers.extractMediaFromText(submission.text)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = yColors.surfaceElevated,
                            border = BorderStroke(1.dp, yColors.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Nilai: ${submission.grade}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yColors.emerald,
                                    fontWeight = FontWeight.Bold
                                )
                                if (submission.fb.isNotBlank()) {
                                    Text(
                                        text = "Catatan guru: ${submission.fb}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yColors.muted
                                    )
                                }
                                if (extractedSub.displayText.isNotBlank()) {
                                    Text(
                                        text = extractedSub.displayText,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                TaskMediaAttachmentsBlock(
                                    rawText = submission.text,
                                    titlePrefix = "${task.title} · Jawabanmu",
                                    isFullscreenOpen = isFullscreenOpen,
                                    onOpenFullscreenMedia = onOpenFullscreenMedia,
                                    onOpenZoomImage = onOpenZoomImage
                                )
                            }
                        }
                    }
                    else -> {
                        val previewAnswerMedia = remember(answerText) {
                            LmsHelpers.extractMediaFromText(answerText)
                        }
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            label = { Text("Jawaban kamu") },
                            supportingText = {
                                Text("Bisa tulis jawaban atau tempel link video (YouTube, Vimeo, Drive, .mp4)")
                            },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_task_answer_input")
                        )
                        if (previewAnswerMedia.hasAnyMedia) {
                            Text(
                                text = "Pratinjau media jawaban",
                                style = MaterialTheme.typography.labelMedium,
                                color = yColors.goldInk
                            )
                            TaskMediaAttachmentsBlock(
                                rawText = answerText,
                                titlePrefix = "${task.title} · Jawabanmu",
                                isFullscreenOpen = isFullscreenOpen,
                                onOpenFullscreenMedia = onOpenFullscreenMedia,
                                onOpenZoomImage = onOpenZoomImage
                            )
                        }
                        if (task.due < today) {
                            Text(
                                text = "Tenggat sudah lewat. Pengumpulan akan ditandai terlambat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = yColors.crimson
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isLocked && !isPastDueBlocked) {
                GoldPrimaryButton(
                    text = if (submission != null) "Perbarui jawaban" else "Kumpulkan",
                    enabled = !busy,
                    onClick = { onSubmit(answerText) },
                    testTag = "submit_task_button"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun TeacherTaskDetailDialog(
    uiState: AppUiState,
    task: TaskItem,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (String, String) -> Unit,
    onOpenZoomImage: (String, String) -> Unit,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onGrade: (submissionId: String, gradeText: String, feedback: String) -> Unit
) {
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val subs = snapshot.submissions.filter { it.taskId == task.id }
    val course = snapshot.courses.firstOrNull { it.id == task.courseId }
    val submittedIds = subs.map { it.userId }.toSet()
    val missingStudents = if (course != null) {
        snapshot.users.filter { it.isSiswa && !it.isPending && it.kelas == course.kelas && it.id !in submittedIds }
    } else emptyList()
    val extractedDesc = remember(task.desc) { LmsHelpers.extractMediaFromText(task.desc) }

    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(task.title)
                Text(
                    text = "${LmsHelpers.courseName(snapshot, task.courseId)} · Tenggat ${DateUtils.formatShortDate(task.due)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (extractedDesc.displayText.isNotBlank()) {
                    Text(extractedDesc.displayText, style = MaterialTheme.typography.bodyMedium)
                }
                TaskMediaAttachmentsBlock(
                    rawText = task.desc,
                    titlePrefix = task.title,
                    isFullscreenOpen = isFullscreenOpen,
                    onOpenFullscreenMedia = onOpenFullscreenMedia,
                    onOpenZoomImage = onOpenZoomImage
                )

                Text(
                    text = "Pengumpulan (${subs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = yColors.ink
                )

                if (missingStudents.isNotEmpty()) {
                    Text(
                        text = "Belum mengumpulkan (${missingStudents.size}): ${missingStudents.joinToString { it.name }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted
                    )
                }

                if (subs.isEmpty()) {
                    Text(
                        text = "Belum ada yang mengumpulkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = yColors.muted
                    )
                } else {
                    subs.forEach { sub ->
                        SubmissionGradeCard(
                            sub = sub,
                            studentName = LmsHelpers.userName(snapshot, sub.userId),
                            dueIso = task.due,
                            busy = uiState.actionBusy,
                            isFullscreenOpen = isFullscreenOpen,
                            onOpenFullscreenMedia = onOpenFullscreenMedia,
                            onOpenZoomImage = onOpenZoomImage,
                            onGrade = { g, fb -> onGrade(sub.id, g, fb) }
                        )
                    }
                }

                HorizontalDivider(color = yColors.line)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryOutlineButton(
                        text = "Edit",
                        icon = Icons.Rounded.Edit,
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    )
                    if (!confirmDelete) {
                        SecondaryOutlineButton(
                            text = "Hapus",
                            icon = Icons.Rounded.Delete,
                            isDanger = true,
                            onClick = { confirmDelete = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryOutlineButton(
                            text = "Konfirmasi",
                            isDanger = true,
                            enabled = !uiState.actionBusy,
                            onClick = onDelete,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun SubmissionGradeCard(
    sub: Submission,
    studentName: String,
    dueIso: String,
    busy: Boolean,
    isFullscreenOpen: Boolean,
    onOpenFullscreenMedia: (String, String) -> Unit,
    onOpenZoomImage: (String, String) -> Unit,
    onGrade: (String, String) -> Unit
) {
    val yColors = YahidaTheme.colors
    var gradeText by remember(sub.id) { mutableStateOf(sub.grade?.toString().orEmpty()) }
    var feedback by remember(sub.id) { mutableStateOf(sub.fb) }
    val isLate = sub.at > DateUtils.endOfDayMillis(dueIso)
    val extractedSub = remember(sub.text) { LmsHelpers.extractMediaFromText(sub.text) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = yColors.surfaceElevated,
        border = BorderStroke(1.dp, yColors.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "$studentName · ${DateUtils.formatTimestamp(sub.at)}" + if (isLate) " · terlambat" else "",
                style = MaterialTheme.typography.titleSmall,
                color = yColors.ink
            )
            if (extractedSub.displayText.isNotBlank()) {
                Text(extractedSub.displayText, style = MaterialTheme.typography.bodySmall)
            }
            TaskMediaAttachmentsBlock(
                rawText = sub.text,
                titlePrefix = studentName,
                isFullscreenOpen = isFullscreenOpen,
                onOpenFullscreenMedia = onOpenFullscreenMedia,
                onOpenZoomImage = onOpenZoomImage
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gradeText,
                    onValueChange = { gradeText = it },
                    label = { Text("Nilai") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
            }
            GoldPrimaryButton(
                text = if (sub.grade == null) "Beri nilai" else "Perbarui nilai",
                enabled = !busy,
                onClick = { onGrade(gradeText, feedback) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorDialog(
    courses: List<Course>,
    task: TaskItem?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, courseId: String, due: String, desc: String, late: Boolean) -> Unit
) {
    val (initialDesc, initialVideoUrl) = remember(task?.id, task?.desc) {
        ContentCodec.parseTaskDesc(task?.desc)
    }
    var title by remember { mutableStateOf(task?.title.orEmpty()) }
    var courseId by remember { mutableStateOf(task?.courseId ?: courses.firstOrNull()?.id.orEmpty()) }
    var due by remember { mutableStateOf(task?.due ?: DateUtils.todayIso()) }
    var desc by remember { mutableStateOf(initialDesc) }
    var videoUrl by remember { mutableStateOf(initialVideoUrl) }
    var allowLate by remember { mutableStateOf(task?.late ?: true) }
    var courseDropdown by remember { mutableStateOf(false) }

    val selectedCourse = courses.firstOrNull { it.id == courseId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "Buat tugas" else "Edit tugas") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul tugas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = courseDropdown,
                    onExpandedChange = { courseDropdown = !courseDropdown }
                ) {
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.name} (${it.kelas})" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mata pelajaran") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(courseDropdown) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = courseDropdown,
                        onDismissRequest = { courseDropdown = false }
                    ) {
                        courses.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.name} (${c.kelas})") },
                                onClick = { courseId = c.id; courseDropdown = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it },
                    label = { Text("Tenggat (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { videoUrl = it },
                    label = { Text("Link video tugas (opsional)") },
                    placeholder = { Text("https://youtu.be/... atau Drive / .mp4") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_video_url_input")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowLate, onCheckedChange = { allowLate = it })
                    Text("Izinkan pengumpulan terlambat", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Petunjuk tugas") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Simpan",
                enabled = !busy,
                onClick = {
                    val encodedDesc = ContentCodec.encodeTaskDesc(desc, videoUrl)
                    onSave(title, courseId, due, encodedDesc, allowLate)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
