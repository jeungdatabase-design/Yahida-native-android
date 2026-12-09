package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.LmsHelpers
import com.example.domain.model.Course
import com.example.domain.model.Materi
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.InAppWebMediaPlayer
import com.example.ui.components.MediaViewerDialog
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.PremiumAudioPlayer
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.YahidaPanel
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.components.openExternalUrl
import com.example.ui.components.resolveDirectImageUrl
import com.example.ui.theme.Navy900
import com.example.ui.theme.YahidaTheme
import com.example.ui.viewmodel.AppUiState

@Composable
fun ModulesScreen(
    uiState: AppUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onCloseCourse: () -> Unit,
    onSelectMateri: (String) -> Unit,
    onToggleMateriDone: (courseId: String, materiId: String) -> Unit,
    onToggleCourseActive: (courseId: String, active: Boolean) -> Unit,
    onToggleMateriActive: (materiId: String, active: Boolean) -> Unit,
    onSaveCourse: (id: String?, name: String, cat: String, kelas: String, isActive: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteCourse: (id: String, onDone: () -> Unit) -> Unit,
    onSaveMateri: (
        courseId: String,
        materiId: String?,
        title: String,
        video: String,
        pdfUrl: String,
        slideUrl: String,
        imageUrl: String,
        audioUrl: String,
        isActive: Boolean,
        body: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteMateri: (materiId: String, onDone: () -> Unit) -> Unit,
    onSyncNow: () -> Unit
) {
    val selectedCourseId = uiState.selectedCourseId
    if (selectedCourseId != null) {
        BackHandler { onCloseCourse() }
        CourseDetailScreen(
            uiState = uiState,
            courseId = selectedCourseId,
            onBack = onCloseCourse,
            onSelectMateri = onSelectMateri,
            onToggleMateriDone = onToggleMateriDone,
            onToggleCourseActive = onToggleCourseActive,
            onToggleMateriActive = onToggleMateriActive,
            onSaveCourse = onSaveCourse,
            onDeleteCourse = onDeleteCourse,
            onSaveMateri = onSaveMateri,
            onDeleteMateri = onDeleteMateri
        )
        return
    }

    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    var showCourseDialog by remember { mutableStateOf(false) }

    val visibleCourses = remember(snapshot.courses, me) {
        LmsHelpers.visibleCourses(snapshot, me)
    }
    val filtered = remember(visibleCourses, snapshot.progressByUser, me, uiState.moduleSearch, uiState.moduleStatusFilter) {
        val q = uiState.moduleSearch.trim()
        visibleCourses.filter { c ->
            val matchesQuery = q.isEmpty() || c.name.contains(q, ignoreCase = true)
            if (!matchesQuery) return@filter false
            if (me.isGuru || uiState.moduleStatusFilter == "Semua") return@filter true
            val pct = LmsHelpers.courseProgressPct(snapshot, me.id, c)
            val statusLabel = when (pct) {
                100 -> "Selesai"
                0 -> "Belum mulai"
                else -> "Berjalan"
            }
            statusLabel == uiState.moduleStatusFilter
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 260.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("modules_grid"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (me.isGuru) 8.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(if (me.isGuru) 8.dp else 12.dp)) {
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
                            text = "Modul pembelajaran",
                            style = if (me.isGuru) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                            color = yColors.ink
                        )
                        Text(
                            text = if (me.isGuru) "Kelola status aktif, mata pelajaran, dan materi multimedia." else "Semua mata pelajaran Kelas ${me.kelas} dan progres belajarmu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                    if (me.isGuru) {
                        Spacer(Modifier.width(10.dp))
                        GoldPrimaryButton(
                            text = "Tambah",
                            icon = Icons.Rounded.Add,
                            onClick = { showCourseDialog = true },
                            testTag = "add_course_button"
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.moduleSearch,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari mata pelajaran") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Cari",
                            tint = yColors.muted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("module_search_input")
                )

                if (!me.isGuru) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Semua", "Berjalan", "Selesai", "Belum mulai").forEach { chip ->
                            val selected = uiState.moduleStatusFilter == chip
                            FilterChip(
                                selected = selected,
                                onClick = { onStatusFilterChange(chip) },
                                label = { Text(chip) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Navy900,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("module_filter_$chip")
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty() && uiState.isSyncing && visibleCourses.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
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
                            text = "Memuat daftar modul…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = if (visibleCourses.isNotEmpty()) "Tidak ada hasil" else "Belum ada mapel",
                    subtitle = when {
                        visibleCourses.isNotEmpty() -> "Tidak ada mata pelajaran yang cocok. Ubah kata kunci atau pilih filter Semua."
                        me.isGuru -> "Klik Tambah untuk membuat mata pelajaran pertama."
                        else -> "Belum ada modul aktif untuk Kelas ${me.kelas}."
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { course ->
                val activeCount = remember(course.materi) {
                    course.materi.count { it.isActive }
                }
                val pct = remember(course, snapshot.progressByUser, me.id, me.isGuru) {
                    if (me.isGuru) 0 else LmsHelpers.courseProgressPct(snapshot, me.id, course)
                }
                val doneCount = remember(course, snapshot.progressByUser, me.id, me.isGuru) {
                    if (me.isGuru) 0 else {
                        val activeList = LmsHelpers.activeMateriList(course, isGuru = false)
                        LmsHelpers.doneMateriIds(snapshot, me.id, course.id)
                            .count { id -> activeList.any { it.id == id } }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onOpenCourse(course.id) }
                        .testTag("course_card_${course.id}"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (!course.isActive && me.isGuru) yColors.crimson.copy(alpha = 0.45f) else yColors.line
                    ),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .alpha(if (course.isActive || !me.isGuru) 1f else 0.78f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(yColors.surfaceElevated)
                                    .border(1.dp, yColors.line, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = if (yColors.isDark) yColors.gold else yColors.ink
                                )
                            }
                            if (me.isGuru) {
                                Switch(
                                    checked = course.isActive,
                                    onCheckedChange = { checked -> onToggleCourseActive(course.id, checked) },
                                    enabled = !uiState.actionBusy,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = yColors.emerald
                                    ),
                                    modifier = Modifier.testTag("course_active_switch_${course.id}")
                                )
                            } else {
                                AnimatedProgressRing(progressPct = pct, size = 50.dp)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(text = course.cat, tone = BadgeTone.GOLD)
                            if (me.isGuru) {
                                StatusBadge(
                                    text = if (course.isActive) "Aktif" else "Nonaktif",
                                    tone = if (course.isActive) BadgeTone.GREEN else BadgeTone.RED
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = course.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = yColors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (me.isGuru) {
                                "Kelas ${course.kelas} · $activeCount/${course.materi.size} materi aktif"
                            } else {
                                "Kelas ${course.kelas} · $activeCount materi"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )

                        if (!me.isGuru) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = yColors.line)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = when {
                                    pct == 100 -> "Semua materi selesai"
                                    doneCount == 0 -> "Belum ada materi selesai"
                                    else -> "Materi $doneCount dari $activeCount selesai"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCourseDialog) {
        CourseEditorDialog(
            course = null,
            busy = uiState.actionBusy,
            onDismiss = { showCourseDialog = false },
            onSave = { name, cat, kelas, isActive ->
                onSaveCourse(null, name, cat, kelas, isActive) { showCourseDialog = false }
            },
            onDelete = null
        )
    }
}

@Composable
private fun CourseDetailScreen(
    uiState: AppUiState,
    courseId: String,
    onBack: () -> Unit,
    onSelectMateri: (String) -> Unit,
    onToggleMateriDone: (courseId: String, materiId: String) -> Unit,
    onToggleCourseActive: (courseId: String, active: Boolean) -> Unit,
    onToggleMateriActive: (materiId: String, active: Boolean) -> Unit,
    onSaveCourse: (id: String?, name: String, cat: String, kelas: String, isActive: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteCourse: (id: String, onDone: () -> Unit) -> Unit,
    onSaveMateri: (
        courseId: String,
        materiId: String?,
        title: String,
        video: String,
        pdfUrl: String,
        slideUrl: String,
        imageUrl: String,
        audioUrl: String,
        isActive: Boolean,
        body: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteMateri: (materiId: String, onDone: () -> Unit) -> Unit
) {
    val me = uiState.currentUser ?: return
    val snapshot = uiState.snapshot
    val yColors = YahidaTheme.colors
    val context = LocalContext.current

    val course = snapshot.courses.firstOrNull { it.id == courseId }
    if (course == null || (!me.isGuru && !course.isActive)) {
        Column(modifier = Modifier.padding(16.dp)) {
            EmptyStatePanel(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = "Mapel tidak tersedia",
                subtitle = if (course != null && !course.isActive) "Modul ini sedang dinonaktifkan oleh guru." else "Mata pelajaran ini tidak tersedia.",
                action = {
                    GoldPrimaryButton(text = "Kembali", onClick = onBack)
                }
            )
        }
        return
    }

    val materiList = LmsHelpers.activeMateriList(course, me.isGuru)
    val doneSet = LmsHelpers.doneMateriIds(snapshot, me.id, course.id)
    val firstUnlocked = LmsHelpers.firstUnlockedMateriIndex(snapshot, me.id, course)
    val canAccess = { idx: Int -> me.isGuru || idx <= firstUnlocked }
    val activeMateri = materiList.firstOrNull { it.id == uiState.selectedMateriId }
        ?: materiList.getOrNull(if (firstUnlocked < materiList.size) firstUnlocked else 0)
    val activeIdx = activeMateri?.let { m -> materiList.indexOfFirst { it.id == m.id } } ?: -1

    var showEditCourse by remember { mutableStateOf(false) }
    var editingMateri by remember { mutableStateOf<Pair<Boolean, Materi?>>(false to null) }
    var mediaViewer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var zoomImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("course_detail_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Semua mapel",
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onBack,
                        testTag = "course_back_button"
                    )
                    if (me.isGuru) {
                        GoldPrimaryButton(
                            text = "Materi",
                            icon = Icons.Rounded.Add,
                            onClick = { editingMateri = true to null },
                            testTag = "add_materi_button"
                        )
                        SecondaryOutlineButton(
                            text = "Edit",
                            icon = Icons.Rounded.Edit,
                            onClick = { showEditCourse = true },
                            testTag = "edit_course_button"
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = course.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = yColors.ink
                        )
                        Text(
                            text = "Kelas ${course.kelas} · ${course.cat}" + if (me.isGuru) "" else " · materi dibuka bertahap",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yColors.muted
                        )
                    }
                    if (me.isGuru) {
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = course.isActive,
                                onCheckedChange = { onToggleCourseActive(course.id, it) },
                                enabled = !uiState.actionBusy,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = yColors.emerald
                                ),
                                modifier = Modifier.testTag("detail_course_active_switch")
                            )
                            Text(
                                text = if (course.isActive) "Aktif" else "Nonaktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (course.isActive) yColors.emerald else yColors.crimson
                            )
                        }
                    }
                }
            }
        }

        if (materiList.isEmpty()) {
            item(key = "empty_materi") {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Belum ada materi",
                    subtitle = if (me.isGuru) "Tambahkan materi pertama untuk mapel ini." else "Guru belum menambahkan materi aktif."
                )
            }
        } else {
            // Daftar Materi Panel
            item(key = "materi_list") {
                val pct = LmsHelpers.courseProgressPct(snapshot, me.id, course)
                YahidaPanel(contentPadding = PaddingValues(14.dp)) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daftar materi",
                                style = MaterialTheme.typography.titleLarge,
                                color = yColors.ink
                            )
                            if (!me.isGuru) {
                                AnimatedProgressRing(progressPct = pct, size = 44.dp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        materiList.forEachIndexed { idx, item ->
                            val isSelected = item.id == activeMateri?.id
                            val isDone = !me.isGuru && item.id in doneSet
                            val unlocked = canAccess(idx)
                            val tags = listOfNotNull(
                                item.video.takeIf { it.isNotBlank() }?.let { "Video" },
                                item.slideUrl.takeIf { it.isNotBlank() }?.let { "Slide" },
                                item.imageUrl.takeIf { it.isNotBlank() }?.let { "Gambar" },
                                item.audioUrl.takeIf { it.isNotBlank() }?.let { "Audio" },
                                item.pdf.takeIf { it.isNotBlank() }?.let { "PDF" }
                            ).joinToString(" · ")

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) yColors.goldSoft else Color.Transparent)
                                    .alpha(if (unlocked && (item.isActive || me.isGuru)) 1f else 0.55f)
                                    .clickable { onSelectMateri(item.id) }
                                    .testTag("materi_item_${item.id}")
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) yColors.emerald else Color.Transparent)
                                        .border(
                                            1.5.dp,
                                            if (isDone) yColors.emerald else yColors.line,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isDone -> Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selesai",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        !unlocked -> Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Terkunci",
                                            tint = yColors.muted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) yColors.ink else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (me.isGuru && !item.isActive) {
                                            StatusBadge(text = "Nonaktif", tone = BadgeTone.RED)
                                        }
                                    }
                                    if (tags.isNotBlank()) {
                                        Text(
                                            text = tags,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = yColors.muted
                                        )
                                    }
                                }
                                if (me.isGuru) {
                                    Spacer(Modifier.width(8.dp))
                                    Switch(
                                        checked = item.isActive,
                                        onCheckedChange = { checked -> onToggleMateriActive(item.id, checked) },
                                        enabled = !uiState.actionBusy,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = yColors.emerald
                                        ),
                                        modifier = Modifier.testTag("materi_active_switch_${item.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Materi Reader Panel
            if (activeMateri != null) {
                item(key = "materi_reader_${activeMateri.id}") {
                    val isDone = activeMateri.id in doneSet
                    YahidaPanel(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (me.isGuru && !activeMateri.isActive) {
                                StatusBadge(
                                    text = "Materi sedang dinonaktifkan (tersembunyi dari siswa)",
                                    tone = BadgeTone.RED
                                )
                            }

                            Text(
                                text = activeMateri.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = yColors.ink
                            )

                            // 1. Video block (inline player on tap + fullscreen & external fallback)
                            if (activeMateri.video.isNotBlank()) {
                                val ytId = LmsHelpers.extractYouTubeId(activeMateri.video)
                                var playInlineVideo by remember(activeMateri.id) { mutableStateOf(false) }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .then(
                                                if (!playInlineVideo) {
                                                    Modifier.clickable { playInlineVideo = true }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("materi_video_card"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Navy900
                                    ) {
                                        if (playInlineVideo && mediaViewer == null) {
                                            InAppWebMediaPlayer(
                                                url = activeMateri.video,
                                                autoplay = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (ytId != null) {
                                                    AsyncImage(
                                                        model = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg",
                                                        contentDescription = "Pratinjau video materi",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .alpha(0.75f)
                                                    )
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.72f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PlayArrow,
                                                            contentDescription = "Putar video",
                                                            tint = Color.White
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = "Putar Video Materi",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SecondaryOutlineButton(
                                            text = "Layar penuh",
                                            icon = Icons.Rounded.Fullscreen,
                                            onClick = {
                                                playInlineVideo = false
                                                mediaViewer = activeMateri.title to activeMateri.video
                                            },
                                            modifier = Modifier.weight(1f),
                                            testTag = "materi_video_fullscreen"
                                        )
                                        SecondaryOutlineButton(
                                            text = "Buka Luar",
                                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                            onClick = { openExternalUrl(context, activeMateri.video) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "materi_video_external"
                                        )
                                    }
                                }
                            }

                            // 2. Slide PowerPoint Block
                            if (activeMateri.slideUrl.isNotBlank()) {
                                var showInlineSlide by remember(activeMateri.id) { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = yColors.surfaceElevated,
                                    border = BorderStroke(1.dp, yColors.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(yColors.goldSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Slideshow,
                                                    contentDescription = null,
                                                    tint = yColors.goldInk
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Slide Presentasi PowerPoint",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = yColors.ink
                                                )
                                                Text(
                                                    text = "Google Slides, PowerPoint, atau Canva",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = yColors.muted
                                                )
                                            }
                                        }

                                        if (showInlineSlide && mediaViewer == null) {
                                            InAppWebMediaPlayer(
                                                url = activeMateri.slideUrl,
                                                autoplay = false,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 10f)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            GoldPrimaryButton(
                                                text = if (showInlineSlide) "Tutup Preview" else "Lihat Slide",
                                                icon = Icons.Rounded.Slideshow,
                                                onClick = { showInlineSlide = !showInlineSlide },
                                                modifier = Modifier.weight(1f),
                                                testTag = "toggle_inline_slide"
                                            )
                                            SecondaryOutlineButton(
                                                text = "Layar penuh",
                                                icon = Icons.Rounded.Fullscreen,
                                                onClick = {
                                                    showInlineSlide = false
                                                    mediaViewer = "${activeMateri.title} · Slide" to activeMateri.slideUrl
                                                },
                                                testTag = "open_slide_fullscreen"
                                            )
                                        }
                                        SecondaryOutlineButton(
                                            text = "Buka Slide di Browser",
                                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                            onClick = { openExternalUrl(context, activeMateri.slideUrl) },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "open_slide_external"
                                        )
                                    }
                                }
                            }

                            // 3. Gambar Block (with Pinch-to-Zoom Lightbox)
                            if (activeMateri.imageUrl.isNotBlank()) {
                                val resolvedImg = remember(activeMateri.imageUrl) {
                                    resolveDirectImageUrl(activeMateri.imageUrl)
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = yColors.surfaceElevated,
                                    border = BorderStroke(1.dp, yColors.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Image,
                                                contentDescription = null,
                                                tint = yColors.goldInk
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Gambar Ilustrasi Materi",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = yColors.ink
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 160.dp, max = 260.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Navy900)
                                                .clickable {
                                                    zoomImage = activeMateri.title to activeMateri.imageUrl
                                                }
                                                .testTag("materi_image_preview")
                                        ) {
                                            AsyncImage(
                                                model = resolvedImg,
                                                contentDescription = "Gambar materi ${activeMateri.title}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ZoomIn,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = "Perbesar",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            GoldPrimaryButton(
                                                text = "Perbesar Gambar",
                                                icon = Icons.Rounded.ZoomIn,
                                                onClick = { zoomImage = activeMateri.title to activeMateri.imageUrl },
                                                modifier = Modifier.weight(1f),
                                                testTag = "open_image_zoom"
                                            )
                                            SecondaryOutlineButton(
                                                text = "Browser",
                                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                                onClick = { openExternalUrl(context, activeMateri.imageUrl) },
                                                testTag = "open_image_external"
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Studio Audio Player Block
                            if (activeMateri.audioUrl.isNotBlank()) {
                                PremiumAudioPlayer(
                                    url = activeMateri.audioUrl,
                                    title = "Audio · ${activeMateri.title}"
                                )
                            }

                            // 5. Body text
                            if (activeMateri.body.isNotBlank()) {
                                Text(
                                    text = activeMateri.body,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // 6. PDF block
                            if (activeMateri.pdf.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = yColors.surfaceElevated,
                                    border = BorderStroke(1.dp, yColors.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.PictureAsPdf,
                                                contentDescription = null,
                                                tint = yColors.crimson
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Dokumen PDF Materi",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = yColors.ink
                                                )
                                                if (activeMateri.pdfName.isNotBlank()) {
                                                    Text(
                                                        text = activeMateri.pdfName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = yColors.muted
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            GoldPrimaryButton(
                                                text = "Baca PDF",
                                                onClick = { mediaViewer = activeMateri.title to activeMateri.pdf },
                                                modifier = Modifier.weight(1f),
                                                testTag = "open_pdf_inapp"
                                            )
                                            SecondaryOutlineButton(
                                                text = "Browser",
                                                onClick = { openExternalUrl(context, activeMateri.pdf) },
                                                testTag = "open_pdf_external"
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = yColors.line)

                            // Bottom Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (me.isGuru) {
                                    GoldPrimaryButton(
                                        text = "Edit materi",
                                        icon = Icons.Rounded.Edit,
                                        onClick = { editingMateri = true to activeMateri },
                                        modifier = Modifier.weight(1f),
                                        testTag = "edit_materi_button"
                                    )
                                } else {
                                    if (isDone) {
                                        SecondaryOutlineButton(
                                            text = "Batalkan selesai",
                                            onClick = { onToggleMateriDone(course.id, activeMateri.id) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "toggle_done_button"
                                        )
                                    } else {
                                        GoldPrimaryButton(
                                            text = "Tandai selesai",
                                            icon = Icons.Rounded.Check,
                                            onClick = { onToggleMateriDone(course.id, activeMateri.id) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "toggle_done_button"
                                        )
                                    }

                                    if (activeIdx in 0 until materiList.lastIndex) {
                                        val nextMateri = materiList[activeIdx + 1]
                                        val nextUnlocked = canAccess(activeIdx + 1)
                                        SecondaryOutlineButton(
                                            text = if (nextUnlocked) "Berikutnya" else "Terkunci",
                                            icon = if (nextUnlocked) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Lock,
                                            enabled = nextUnlocked,
                                            onClick = { onSelectMateri(nextMateri.id) },
                                            testTag = "next_materi_button"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditCourse) {
        CourseEditorDialog(
            course = course,
            busy = uiState.actionBusy,
            onDismiss = { showEditCourse = false },
            onSave = { name, cat, kelas, isActive ->
                onSaveCourse(course.id, name, cat, kelas, isActive) { showEditCourse = false }
            },
            onDelete = {
                onDeleteCourse(course.id) { showEditCourse = false }
            }
        )
    }

    if (editingMateri.first) {
        MateriEditorDialog(
            courseName = course.name,
            materi = editingMateri.second,
            busy = uiState.actionBusy,
            onDismiss = { editingMateri = false to null },
            onSave = { title, video, pdfUrl, slideUrl, imageUrl, audioUrl, isActive, body ->
                onSaveMateri(
                    course.id,
                    editingMateri.second?.id,
                    title,
                    video,
                    pdfUrl,
                    slideUrl,
                    imageUrl,
                    audioUrl,
                    isActive,
                    body
                ) {
                    editingMateri = false to null
                }
            },
            onDelete = editingMateri.second?.let { m ->
                {
                    onDeleteMateri(m.id) { editingMateri = false to null }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseEditorDialog(
    course: Course?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, cat: String, kelas: String, isActive: Boolean) -> Unit,
    onDelete: (() -> Unit)?
) {
    val yColors = YahidaTheme.colors
    var name by remember { mutableStateOf(course?.name.orEmpty()) }
    var cat by remember { mutableStateOf(course?.cat ?: "Agama") }
    var kelas by remember { mutableStateOf(course?.kelas ?: "VIII") }
    var isActive by remember { mutableStateOf(course?.isActive ?: true) }
    var catExpanded by remember { mutableStateOf(false) }
    var kelasExpanded by remember { mutableStateOf(false) }
    var confirmDel by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (course == null) "Tambah mata pelajaran" else "Edit mata pelajaran") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama mata pelajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = cat,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        listOf("Agama", "Bahasa", "Umum").forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { cat = item; catExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = kelasExpanded,
                    onExpandedChange = { kelasExpanded = !kelasExpanded }
                ) {
                    OutlinedTextField(
                        value = kelas,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kelas") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(kelasExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = kelasExpanded, onDismissRequest = { kelasExpanded = false }) {
                        listOf("VII", "VIII", "IX").forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { kelas = item; kelasExpanded = false })
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aktifkan modul untuk siswa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isActive) "Modul tampil & dapat dipelajari" else "Modul disembunyikan dari siswa",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = yColors.emerald
                        )
                    )
                }
                if (onDelete != null) {
                    if (!confirmDel) {
                        TextButton(onClick = { confirmDel = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = yColors.crimson)
                            Spacer(Modifier.width(6.dp))
                            Text("Hapus mapel", color = yColors.crimson)
                        }
                    } else {
                        Text(
                            text = "Hapus mapel beserta materi, tugas, dan ujiannya?",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.crimson
                        )
                        TextButton(onClick = onDelete, enabled = !busy) {
                            Text("Ya, hapus permanen", color = yColors.crimson)
                        }
                    }
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Simpan",
                enabled = !busy,
                onClick = { onSave(name, cat, kelas, isActive) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun MateriEditorDialog(
    courseName: String,
    materi: Materi?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        video: String,
        pdfUrl: String,
        slideUrl: String,
        imageUrl: String,
        audioUrl: String,
        isActive: Boolean,
        body: String
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val yColors = YahidaTheme.colors
    var title by remember { mutableStateOf(materi?.title.orEmpty()) }
    var video by remember { mutableStateOf(materi?.video.orEmpty()) }
    var pdfUrl by remember {
        mutableStateOf(
            if (materi?.pdf?.startsWith("data:") == true) "" else materi?.pdf.orEmpty()
        )
    }
    var slideUrl by remember { mutableStateOf(materi?.slideUrl.orEmpty()) }
    var imageUrl by remember { mutableStateOf(materi?.imageUrl.orEmpty()) }
    var audioUrl by remember { mutableStateOf(materi?.audioUrl.orEmpty()) }
    var isActive by remember { mutableStateOf(materi?.isActive ?: true) }
    var body by remember { mutableStateOf(materi?.body.orEmpty()) }
    var confirmDel by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (materi == null) "Tambah materi" else "Edit materi")
                Text(courseName, style = MaterialTheme.typography.bodySmall, color = yColors.muted)
            }
        },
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
                    label = { Text("Judul materi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Aktifkan materi untuk siswa", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isActive) "Terlihat di daftar belajar siswa" else "Disembunyikan dari siswa",
                            style = MaterialTheme.typography.bodySmall,
                            color = yColors.muted
                        )
                    }
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = yColors.emerald
                        )
                    )
                }
                OutlinedTextField(
                    value = video,
                    onValueChange = { video = it },
                    label = { Text("Link video (YouTube, Drive, .mp4)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = slideUrl,
                    onValueChange = { slideUrl = it },
                    label = { Text("Link Slide PowerPoint (Google Slides, .pptx, Canva)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Link Gambar (URL foto / Google Drive)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = audioUrl,
                    onValueChange = { audioUrl = it },
                    label = { Text("Link Audio (.mp3, .m4a, .ogg, Google Drive)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pdfUrl,
                    onValueChange = { pdfUrl = it },
                    label = { Text("Link PDF (Google Drive atau URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Isi / penjelasan materi") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (onDelete != null) {
                    if (!confirmDel) {
                        TextButton(onClick = { confirmDel = true }) {
                            Text("Hapus materi", color = yColors.crimson)
                        }
                    } else {
                        TextButton(onClick = onDelete, enabled = !busy) {
                            Text("Konfirmasi hapus materi", color = yColors.crimson)
                        }
                    }
                }
            }
        },
        confirmButton = {
            GoldPrimaryButton(
                text = "Simpan",
                enabled = !busy,
                onClick = {
                    onSave(title, video, pdfUrl, slideUrl, imageUrl, audioUrl, isActive, body)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
