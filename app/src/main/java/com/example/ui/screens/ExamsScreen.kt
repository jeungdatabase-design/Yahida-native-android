package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.DateUtils
import com.example.domain.LmsHelpers
import com.example.domain.model.CbtSession
import com.example.domain.model.Course
import com.example.domain.model.Exam
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.YahidaPanel
import com.example.ui.components.shareCsvText
import com.example.ui.theme.Navy900
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@Composable
fun ExamsScreen(
    uiState: AppUiState,
    onStartOrResumeExam: (String) -> Unit,
    onSelectCbtQuestion: (Int) -> Unit,
    onPickCbtAnswer: (Int) -> Unit,
    onFinishCbtExam: () -> Unit,
    onRecordExamLeaveViolation: () -> Unit,
    onDismissViolationWarning: () -> Unit,
    onDismissFinishedModal: () -> Unit,
    onLoadExamReview: (examId: String, userId: String?) -> Unit,
    onToggleExamActive: (examId: String, active: Boolean) -> Unit,
    onSaveExam: (
        id: String?, title: String, courseId: String, openDate: String,
        untilDate: String, durText: String, rev: Boolean, qsText: String,
        isLocked: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteExam: (id: String, onDone: () -> Unit) -> Unit,
    onSyncNow: () -> Unit,
    onToast: (String) -> Unit
) {
    // Active CBT Exam Runner takes precedence
    val activeCbt = uiState.activeCbt
    if (activeCbt != null) {
        CbtExamRunnerScreen(
            session = activeCbt,
            busy = uiState.actionBusy,
            violationWarning = uiState.examViolationWarning,
            onSelectQuestion = onSelectCbtQuestion,
            onPickAnswer = onPickCbtAnswer,
            onFinishExam = onFinishCbtExam,
            onRecordLeaveViolation = onRecordExamLeaveViolation,
            onDismissViolationWarning = onDismissViolationWarning
        )
        return
    }

    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val exams = remember(snapshot.courses, snapshot.exams, me) {
        LmsHelpers.visibleExams(snapshot, me)
    }
    val courseNameById = remember(snapshot.courses) {
        snapshot.courses.associate { it.id to it.name }
    }
    val resultCountByExam = remember(snapshot.results, me.isGuru) {
        if (me.isGuru) snapshot.results.groupingBy { it.examId }.eachCount() else emptyMap()
    }
    val myResultByExam = remember(snapshot.results, me.id, me.isGuru) {
        if (me.isGuru) emptyMap()
        else snapshot.results.filter { it.userId == me.id }.associateBy { it.examId }
    }
    val today = remember { DateUtils.todayIso() }

    var pendingStartExam by remember { mutableStateOf<Exam?>(null) }
    var reviewExam by remember { mutableStateOf<Exam?>(null) }
    var teacherExamResults by remember { mutableStateOf<Exam?>(null) }
    var editingExam by remember { mutableStateOf<Pair<Boolean, Exam?>>(false to null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("exams_list"),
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
                            text = "Ujian",
                            style = if (me.isGuru) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            color = yColors.ink
                        )
                        Text(
                            text = if (me.isGuru) {
                                "Buat ujian pilihan ganda, aktif/nonaktifkan jadwal, dan lihat hasil siswa."
                            } else {
                                "Ikuti ujian sesuai jadwal. Anti-screenshot & batas 3x keluar layar aktif."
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
                                    editingExam = true to null
                                }
                            },
                            testTag = "add_exam_button"
                        )
                    }
                }
            }
        }

        if (exams.isEmpty() && uiState.isSyncing) {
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
                            text = "Memuat daftar ujian…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                }
            }
        } else if (exams.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Computer,
                    title = "Belum ada ujian",
                    subtitle = if (me.isGuru) "Klik “Buat” untuk membuat ujian pilihan ganda." else "Belum ada ujian yang dijadwalkan."
                )
            }
        } else {
            items(exams, key = { it.id }) { exam ->
                val qCount = if (exam.qs.isNotEmpty()) exam.qs.size else exam.qcount
                val courseName = courseNameById[exam.courseId] ?: "-"
                YahidaPanel(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    if (me.isGuru) {
                        val resultCount = resultCountByExam[exam.id] ?: 0
                        DashboardRowItem(
                            icon = Icons.Rounded.Computer,
                            title = exam.title,
                            subtitle = "$courseName · $qCount soal · ${exam.dur} menit · $resultCount peserta",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusBadge(
                                        text = if (exam.isActive) "Aktif" else "Nonaktif",
                                        tone = if (exam.isActive) BadgeTone.GREEN else BadgeTone.RED
                                    )
                                    Switch(
                                        checked = exam.isActive,
                                        onCheckedChange = { checked -> onToggleExamActive(exam.id, checked) },
                                        enabled = !uiState.actionBusy,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = yColors.emerald
                                        ),
                                        modifier = Modifier.testTag("exam_active_switch_${exam.id}")
                                    )
                                }
                            },
                            onClick = {
                                onLoadExamReview(exam.id, null)
                                teacherExamResults = exam
                            },
                            testTag = "exam_row_${exam.id}"
                        )
                    } else {
                        val res = myResultByExam[exam.id]
                        val hasAttempt = snapshot.attempts.containsKey("${me.id}_${exam.id}")
                        val isOpen = exam.isActive && (LmsHelpers.isExamOpen(exam, today) || hasAttempt)
                        val isClosed = exam.isActive && !isOpen && exam.until.isNotBlank() && today > exam.until

                        val (badgeLabel, tone) = when {
                            res != null -> "Skor ${res.score}" to BadgeTone.GREEN
                            !exam.isActive -> "Nonaktif" to BadgeTone.RED
                            isOpen -> (if (hasAttempt) "Lanjutkan" else "Mulai") to BadgeTone.GOLD
                            isClosed -> "Ditutup" to BadgeTone.RED
                            else -> "Dibuka ${DateUtils.formatShortDate(exam.date)}" to BadgeTone.NEUTRAL
                        }

                        DashboardRowItem(
                            icon = Icons.Rounded.Computer,
                            title = exam.title,
                            subtitle = "$courseName · $qCount soal · ${exam.dur} menit",
                            trailing = { StatusBadge(badgeLabel, tone) },
                            onClick = {
                                when {
                                    res != null -> {
                                        onLoadExamReview(exam.id, me.id)
                                        reviewExam = exam
                                    }
                                    !exam.isActive -> onToast("Ujian sedang dinonaktifkan oleh guru")
                                    hasAttempt -> onStartOrResumeExam(exam.id)
                                    isOpen -> pendingStartExam = exam
                                    isClosed -> onToast("Ujian sudah ditutup")
                                    else -> onToast("Ujian dibuka ${DateUtils.formatShortDate(exam.date)}")
                                }
                            },
                            testTag = "exam_row_${exam.id}"
                        )
                    }
                }
            }
        }
    }

    // Confirm Start Exam Dialog
    pendingStartExam?.let { exam ->
        val qCount = if (exam.qs.isNotEmpty()) exam.qs.size else exam.qcount
        AlertDialog(
            onDismissRequest = { pendingStartExam = null },
            title = { Text(exam.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "$qCount soal · ${exam.dur} menit",
                        style = MaterialTheme.typography.titleSmall,
                        color = yColors.goldInk
                    )
                    Text(
                        text = "Waktu berjalan sejak kamu menekan Mulai dan tetap berjalan meski aplikasi ditutup. Ujian hanya bisa dikerjakan sekali.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = yColors.crimsonSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = yColors.crimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pengawasan Ketat: Screenshot diblokir dan jika keluar layar/tab 3 kali nilai langsung dikirim otomatis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = yColors.crimson
                            )
                        }
                    }
                }
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Mulai ujian",
                    enabled = !uiState.actionBusy,
                    onClick = {
                        val id = exam.id
                        pendingStartExam = null
                        onStartOrResumeExam(id)
                    },
                    testTag = "confirm_begin_exam"
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingStartExam = null }) { Text("Nanti") }
            }
        )
    }

    // Finished Score Celebration Modal
    uiState.finishedExamResult?.let { res ->
        AlertDialog(
            onDismissRequest = onDismissFinishedModal,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (uiState.finishedExamAuto) "Ujian dikirim otomatis" else "Ujian selesai")
                    uiState.finishedExamTitle?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = yColors.muted)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.finishedExamAutoReason?.let { reason ->
                        StatusBadge(text = reason, tone = BadgeTone.RED)
                    }
                    Text(
                        text = "${res.score}",
                        fontFamily = NewsreaderFontFamily,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Medium,
                        color = yColors.ink
                    )
                    Text(
                        text = "${res.ok} dari ${res.total} soal benar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted
                    )
                }
            },
            confirmButton = {
                GoldPrimaryButton(text = "Tutup", onClick = onDismissFinishedModal)
            }
        )
    }

    // Student Review Dialog
    reviewExam?.let { exam ->
        val res = LmsHelpers.myExamResult(snapshot, exam.id, me.id)
        if (res != null) {
            LaunchedEffect(exam.id) {
                if (exam.rev && res.rv == null) onLoadExamReview(exam.id, me.id)
            }
            AlertDialog(
                onDismissRequest = { reviewExam = null },
                title = {
                    Column {
                        Text(exam.title)
                        Text(
                            text = "Skor ${res.score} · ${res.ok} dari ${res.total} soal benar",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when {
                            !exam.rev -> Text("Pembahasan tidak ditampilkan oleh guru.", color = yColors.muted)
                            res.rv == null -> Text("Memuat pembahasan…", color = yColors.muted)
                            else -> res.rv.forEachIndexed { i, q ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = yColors.surfaceElevated,
                                    border = BorderStroke(1.dp, yColors.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "${i + 1}. ${q.q}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = yColors.ink
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        q.o.forEachIndexed { j, opt ->
                                            val letter = "ABCDE".getOrNull(j) ?: '?'
                                            val color = when {
                                                j == q.a -> yColors.emerald
                                                j == q.p -> yColors.crimson
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                            val suffix = when {
                                                j == q.a -> " ✓"
                                                j == q.p -> " ✗ (jawabanmu)"
                                                else -> ""
                                            }
                                            Text(
                                                text = "$letter. $opt$suffix",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = color
                                            )
                                        }
                                        if (q.p < 0) {
                                            Text(
                                                text = "Tidak dijawab",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = yColors.muted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { reviewExam = null }) { Text("Tutup") }
                }
            )
        }
    }

    // Teacher Exam Results & Analysis Dialog
    teacherExamResults?.let { exam ->
        val freshExam = snapshot.exams.firstOrNull { it.id == exam.id }
        if (freshExam == null) {
            teacherExamResults = null
        } else {
            TeacherExamResultsDialog(
                uiState = uiState,
                exam = freshExam,
                onDismiss = { teacherExamResults = null },
                onToggleActive = { active -> onToggleExamActive(freshExam.id, active) },
                onEdit = {
                    teacherExamResults = null
                    editingExam = true to freshExam
                },
                onDelete = {
                    onDeleteExam(freshExam.id) { teacherExamResults = null }
                }
            )
        }
    }

    // Teacher Exam Builder Dialog
    if (editingExam.first) {
        val target = editingExam.second
        val isLocked = target != null && LmsHelpers.isExamUsed(snapshot, target.id)
        ExamEditorDialog(
            courses = LmsHelpers.visibleCourses(snapshot, me),
            exam = target,
            isLocked = isLocked,
            busy = uiState.actionBusy,
            onDismiss = { editingExam = false to null },
            onSave = { title, courseId, open, until, dur, rev, qsText ->
                onSaveExam(target?.id, title, courseId, open, until, dur, rev, qsText, isLocked) {
                    editingExam = false to null
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun CbtExamRunnerScreen(
    session: CbtSession,
    busy: Boolean,
    violationWarning: Int?,
    onSelectQuestion: (Int) -> Unit,
    onPickAnswer: (Int) -> Unit,
    onFinishExam: () -> Unit,
    onRecordLeaveViolation: () -> Unit,
    onDismissViolationWarning: () -> Unit
) {
    val yColors = YahidaTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnLeave by rememberUpdatedState(onRecordLeaveViolation)

    // Block screenshots & screen recording during CBT session
    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Detect leaving the exam screen/tab/app (ON_STOP excluding rotation/config changes)
    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val changingConfig = activity?.isChangingConfigurations == true
                if (!changingConfig) {
                    currentOnLeave()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val q = session.questions.getOrNull(session.currentIndex)
    val totalSec = (session.remainingMs / 1000L).toInt().coerceAtLeast(0)
    val minStr = (totalSec / 60).toString().padStart(2, '0')
    val secStr = (totalSec % 60).toString().padStart(2, '0')
    val isLowTime = totalSec <= 60
    var showConfirmFinish by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        showConfirmFinish = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cbt_runner_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "cbt_security_banner") {
            val hasViolation = session.leaveViolations > 0
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasViolation) yColors.crimsonSoft else yColors.goldSoft,
                border = BorderStroke(
                    1.dp,
                    if (hasViolation) yColors.crimson.copy(alpha = 0.45f) else yColors.gold.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cbt_security_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (hasViolation) yColors.crimson else yColors.goldInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Anti-Screenshot Aktif",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasViolation) yColors.crimson else yColors.goldInk
                        )
                    }
                    StatusBadge(
                        text = "Keluar: ${session.leaveViolations}/${session.maxViolations}",
                        tone = if (hasViolation) BadgeTone.RED else BadgeTone.GOLD
                    )
                }
            }
        }

        item(key = "cbt_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = yColors.ink
                    )
                    Text(
                        text = "Soal ${session.currentIndex + 1} dari ${session.questions.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yColors.muted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isLowTime) yColors.crimsonSoft else yColors.goldSoft
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Sisa waktu",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLowTime) yColors.crimson else yColors.goldInk
                        )
                        Text(
                            text = "$minStr:$secStr",
                            fontFamily = NewsreaderFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLowTime) yColors.crimson else yColors.ink,
                            modifier = Modifier.testTag("cbt_timer_text")
                        )
                    }
                }
            }
        }

        if (q != null) {
            item(key = "cbt_question_${session.currentIndex}") {
                YahidaPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = q.q,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 16.sp,
                            color = yColors.ink
                        )
                        val selectedChoice = session.answers[session.currentIndex]
                        q.options.forEachIndexed { optIdx, optText ->
                            val isSelected = selectedChoice == optIdx
                            val letter = "ABCDE".getOrNull(optIdx) ?: '?'
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onPickAnswer(optIdx) }
                                    .testTag("cbt_option_${session.currentIndex}_$optIdx"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) yColors.goldSoft else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) yColors.gold else yColors.line
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) yColors.gold else yColors.surfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$letter",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Navy900 else yColors.ink
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) yColors.ink else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryOutlineButton(
                                text = "Sebelumnya",
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                enabled = session.currentIndex > 0,
                                onClick = { onSelectQuestion(session.currentIndex - 1) },
                                modifier = Modifier.weight(1f),
                                testTag = "cbt_prev_button"
                            )
                            if (session.currentIndex < session.questions.lastIndex) {
                                GoldPrimaryButton(
                                    text = "Berikutnya",
                                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    onClick = { onSelectQuestion(session.currentIndex + 1) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "cbt_next_button"
                                )
                            } else {
                                GoldPrimaryButton(
                                    text = "Kirim jawaban",
                                    onClick = { showConfirmFinish = true },
                                    modifier = Modifier.weight(1f),
                                    testTag = "cbt_submit_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "cbt_nav_grid") {
            YahidaPanel {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Navigasi Soal",
                        style = MaterialTheme.typography.titleSmall,
                        color = yColors.ink
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((((session.questions.size + 4) / 5) * 48).coerceAtMost(240).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(session.questions.size) { idx ->
                            val answered = session.answers.containsKey(idx)
                            val isCurrent = idx == session.currentIndex
                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (answered) Navy900 else MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = if (isCurrent) 2.dp else 1.dp,
                                        color = if (isCurrent) yColors.gold else yColors.line,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectQuestion(idx) }
                                    .testTag("cbt_nav_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (answered) Color.White else yColors.ink,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    GoldPrimaryButton(
                        text = "Selesai & kirim",
                        enabled = !busy,
                        onClick = { showConfirmFinish = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cbt_finish_all_button"
                    )
                }
            }
        }
    }

    if (showConfirmFinish) {
        val unanswered = session.questions.size - session.answers.size
        AlertDialog(
            onDismissRequest = { showConfirmFinish = false },
            title = { Text("Kirim jawaban?") },
            text = {
                Text(
                    if (unanswered > 0) {
                        "$unanswered soal belum dijawab. Jawaban tidak bisa diubah setelah dikirim."
                    } else {
                        "Semua soal sudah dijawab. Jawaban tidak bisa diubah setelah dikirim."
                    }
                )
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Kirim sekarang",
                    enabled = !busy,
                    onClick = {
                        showConfirmFinish = false
                        onFinishExam()
                    },
                    testTag = "confirm_finish_exam"
                )
            },
            dismissButton = {
                TextButton(onClick = { showConfirmFinish = false }) { Text("Periksa lagi") }
            }
        )
    }

    violationWarning?.let { count ->
        AlertDialog(
            onDismissRequest = onDismissViolationWarning,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = yColors.crimson,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = { Text("Peringatan Pelanggaran ($count/${session.maxViolations})") },
            text = {
                Text(
                    text = "Kamu terdeteksi keluar dari layar ujian! Pada pelanggaran ke-${session.maxViolations}, ujian akan berhenti dan nilai langsung dikirim otomatis.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                GoldPrimaryButton(
                    text = "Kembali ke Ujian",
                    onClick = onDismissViolationWarning,
                    testTag = "dismiss_violation_warning_button"
                )
            }
        )
    }
}

@Composable
private fun TeacherExamResultsDialog(
    uiState: AppUiState,
    exam: Exam,
    onDismiss: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val context = LocalContext.current
    val results = snapshot.results.filter { it.examId == exam.id }.sortedByDescending { it.score }
    val avg = if (results.isNotEmpty()) Math.round(results.map { it.score }.average()).toInt() else 0
    val course = snapshot.courses.firstOrNull { it.id == exam.courseId }
    val eligible = if (course != null) {
        snapshot.users.filter { it.isSiswa && !it.isPending && it.kelas == course.kelas }
    } else emptyList()
    val doneIds = results.map { it.userId }.toSet()
    val missing = eligible.filter { it.id !in doneIds }

    var confirmDel by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(exam.title, modifier = Modifier.weight(1f))
                    StatusBadge(
                        text = if (exam.isActive) "Aktif" else "Nonaktif",
                        tone = if (exam.isActive) BadgeTone.GREEN else BadgeTone.RED
                    )
                }
                val dialogQCount = if (exam.qs.isNotEmpty()) exam.qs.size else exam.qcount
                Text(
                    text = "${LmsHelpers.courseName(snapshot, exam.courseId)} · $dialogQCount soal · ${exam.dur} menit" +
                        if (results.isNotEmpty()) " · rata-rata $avg" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Status ujian untuk siswa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (exam.isActive) "Siswa dapat mengikuti sesuai jadwal" else "Ujian dinonaktifkan sementara",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                    Switch(
                        checked = exam.isActive,
                        onCheckedChange = onToggleActive,
                        enabled = !uiState.actionBusy,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = yColors.emerald
                        )
                    )
                }

                HorizontalDivider(color = yColors.line)

                Text(
                    text = "${results.size} dari ${eligible.size} siswa sudah mengerjakan." +
                        if (missing.isNotEmpty()) " Belum: ${missing.joinToString { it.name }}." else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = yColors.muted
                )

                if (results.isEmpty()) {
                    Text("Belum ada peserta.", style = MaterialTheme.typography.bodySmall, color = yColors.muted)
                } else {
                    results.forEach { r ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = yColors.surfaceElevated,
                            border = BorderStroke(1.dp, yColors.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(LmsHelpers.userName(snapshot, r.userId), style = MaterialTheme.typography.titleSmall)
                                    Text("${r.ok}/${r.total} benar · ${DateUtils.formatTimestamp(r.at)}", style = MaterialTheme.typography.bodySmall, color = yColors.muted)
                                }
                                StatusBadge("Skor ${r.score}", BadgeTone.GREEN)
                            }
                        }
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
                    SecondaryOutlineButton(
                        text = "CSV",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            val csv = LmsHelpers.generateExamCsv(snapshot, exam.id)
                            shareCsvText(context, "Hasil ${exam.title}", csv)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!confirmDel) {
                    SecondaryOutlineButton(
                        text = "Hapus ujian",
                        icon = Icons.Rounded.Delete,
                        isDanger = true,
                        onClick = { confirmDel = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    SecondaryOutlineButton(
                        text = "Ya, hapus ujian & hasil",
                        isDanger = true,
                        enabled = !uiState.actionBusy,
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamEditorDialog(
    courses: List<Course>,
    exam: Exam?,
    isLocked: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String, courseId: String, open: String, until: String,
        dur: String, rev: Boolean, qsText: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(exam?.title.orEmpty()) }
    var courseId by remember { mutableStateOf(exam?.courseId ?: courses.firstOrNull()?.id.orEmpty()) }
    var openDate by remember { mutableStateOf(exam?.date ?: DateUtils.todayIso()) }
    var untilDate by remember { mutableStateOf(exam?.until.orEmpty()) }
    var durText by remember { mutableStateOf((exam?.dur ?: 30).toString()) }
    var rev by remember { mutableStateOf(exam?.rev ?: false) }
    var qsText by remember {
        mutableStateOf(if (exam != null) LmsHelpers.formatQuestionsToText(exam.qs) else "")
    }
    var courseDropdown by remember { mutableStateOf(false) }

    val selectedCourse = courses.firstOrNull { it.id == courseId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (exam == null) "Buat ujian" else "Edit ujian") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul ujian") },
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = openDate,
                        onValueChange = { openDate = it },
                        label = { Text("Buka (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = untilDate,
                        onValueChange = { untilDate = it },
                        label = { Text("Tutup (opsional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = durText,
                    onValueChange = { durText = it },
                    label = { Text("Durasi (menit)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rev, onCheckedChange = { rev = it })
                    Text("Tampilkan pembahasan setelah selesai", style = MaterialTheme.typography.bodySmall)
                }
                if (isLocked) {
                    Text(
                        text = "Soal dikunci karena sudah ada siswa yang mengerjakan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = YahidaTheme.colors.muted
                    )
                }
                OutlinedTextField(
                    value = qsText,
                    onValueChange = { qsText = it },
                    enabled = !isLocked,
                    label = { Text("Soal pilihan ganda") },
                    placeholder = { Text("Ibu kota Indonesia?\nA. Bandung\nB. Jakarta\nJawaban: B") },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Simpan",
                enabled = !busy,
                onClick = { onSave(title, courseId, openDate, untilDate, durText, rev, qsText) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
