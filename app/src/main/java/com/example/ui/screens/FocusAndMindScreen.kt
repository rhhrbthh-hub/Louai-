package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.JournalEntry
import com.example.data.model.MoodType
import com.example.data.model.StudySession
import com.example.data.model.StudyTechnique
import com.example.ui.theme.MentalAccent
import com.example.ui.theme.MentalSoft
import com.example.ui.theme.StudyAccent
import com.example.ui.theme.StudySoft
import com.example.ui.viewmodel.FocusTimerState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

private enum class StudioTab(val titleAr: String) {
    STUDY("الدراسة والتركيز"),
    MIND("الصحة النفسية")
}

@Composable
fun FocusAndMindScreen(
    timerState: FocusTimerState,
    studySessionsState: UiState<List<StudySession>>,
    journalState: UiState<List<JournalEntry>>,
    onUpdateSubject: (String) -> Unit,
    onSelectTechnique: (StudyTechnique) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onLogSessionEarly: () -> Unit,
    onDeleteStudySession: (String) -> Unit,
    onAddJournalEntry: (MoodType, String, String, Int) -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(StudioTab.STUDY) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                StudioTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = StudioTab.entries.size),
                        icon = {
                            Icon(
                                imageVector = if (tab == StudioTab.STUDY) Icons.Filled.MenuBook else Icons.Filled.SelfImprovement,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.titleAr, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (activeTab == StudioTab.STUDY) {
            item {
                StudyTimerSection(
                    timerState = timerState,
                    onUpdateSubject = onUpdateSubject,
                    onSelectTechnique = onSelectTechnique,
                    onSelectDuration = onSelectDuration,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onLogSessionEarly = onLogSessionEarly,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            item {
                Text(
                    text = "سجل جلسات الدراسة الأخيرة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                )
            }

            when (studySessionsState) {
                is UiState.Loading -> {
                    item { Text("جاري تحميل جلسات الدراسة...") }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = studySessionsState.message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val sessions = studySessionsState.data
                    if (sessions.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = "لا توجد جلسات مسجلة بعد",
                                subtitle = "ابدأ مؤقت بومودورو لإنجاز أول جلسة دراسة مركّزة."
                            )
                        }
                    } else {
                        items(sessions.take(15), key = { it.id }) { session ->
                            StudySessionRow(
                                session = session,
                                onDelete = { onDeleteStudySession(session.id) },
                                modifier = Modifier.widthIn(max = 720.dp)
                            )
                        }
                    }
                }
            }
        } else {
            item {
                BreathingExerciseCard(modifier = Modifier.widthIn(max = 720.dp))
            }

            item {
                JournalEntryComposerCard(
                    onSave = onAddJournalEntry,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            item {
                Text(
                    text = "سجل المشاعر والامتنان",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                )
            }

            when (journalState) {
                is UiState.Loading -> {
                    item { Text("جاري تحميل التدوينات...") }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = journalState.message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val entries = journalState.data
                    if (entries.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = "سجّل أول شعور أو لحظة امتنان",
                                subtitle = "تدوين أفكارك اليومية يخفف التوتر ويوضح أهدافك."
                            )
                        }
                    } else {
                        items(entries.take(15), key = { it.id }) { entry ->
                            JournalEntryCard(
                                entry = entry,
                                onDelete = { onDeleteJournalEntry(entry.id) },
                                modifier = Modifier.widthIn(max = 720.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StudyTimerSection(
    timerState: FocusTimerState,
    onUpdateSubject: (String) -> Unit,
    onSelectTechnique: (StudyTechnique) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onLogSessionEarly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val minutes = timerState.remainingSeconds / 60
    val seconds = timerState.remainingSeconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", minutes, seconds)
    val animatedProgress by animateFloatAsState(
        targetValue = timerState.progress,
        animationSpec = tween(durationMillis = 300),
        label = "timer_ring"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_study_focus),
                    contentDescription = stringResource(R.string.cd_study_focus),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x550A0A0C), Color(0xEB0A0A0C))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "استوديو التركيز والدراسة",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timerState.technique.descAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = timerState.subject,
                    onValueChange = onUpdateSubject,
                    label = { Text("المادة أو موضوع المذاكرة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("study_subject_input")
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StudyTechnique.entries) { tech ->
                        FilterChip(
                            selected = timerState.technique == tech,
                            onClick = { onSelectTechnique(tech) },
                            label = { Text(tech.titleAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudySoft,
                                selectedLabelColor = StudyAccent
                            )
                        )
                    }
                }

                // Circular Progress Ring
                Box(
                    modifier = Modifier.size(196.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = StudySoft
                    val ringColor = StudyAccent
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 14.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayLarge,
                            color = StudyAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${timerState.selectedMinutes} دقيقة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Duration Preset Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(15, 25, 45).forEach { mins ->
                        FilterChip(
                            selected = timerState.selectedMinutes == mins,
                            onClick = { onSelectDuration(mins) },
                            enabled = !timerState.isRunning,
                            label = { Text("$mins د") },
                            modifier = Modifier.testTag("timer_duration_$mins")
                        )
                    }
                }

                // Timer Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleTimer,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("timer_toggle_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (timerState.isRunning) "إيقاف مؤقت" else "بدء التركيز")
                    }
                    OutlinedButton(
                        onClick = onResetTimer,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("timer_reset_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = "إعادة ضبط")
                    }
                    OutlinedButton(
                        onClick = onLogSessionEarly,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("timer_finish_log_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = "حفظ الجلسة")
                    }
                }
            }
        }
    }
}

@Composable
private fun StudySessionRow(
    session: StudySession,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(session.createdAt) {
        session.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM • HH:mm", Locale("ar")).format(it)
        } ?: "الآن"
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(StudySoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${session.durationMinutes}د",
                    style = MaterialTheme.typography.labelLarge,
                    color = StudyAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.subject,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${session.studyTechnique().titleAr} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BreathingExerciseCard(modifier: Modifier = Modifier) {
    var isBreathing by remember { mutableStateOf(false) }
    var phaseText by remember { mutableStateOf("اضغط للبدء بتمرين 4-4-6") }
    var targetScale by remember { mutableStateOf(0.55f) }
    var phaseSeconds by remember { mutableIntStateOf(0) }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 900),
        label = "breathing_scale"
    )

    LaunchedEffect(isBreathing) {
        if (!isBreathing) {
            targetScale = 0.55f
            phaseText = "اضغط للبدء بتمرين 4-4-6"
            phaseSeconds = 0
            return@LaunchedEffect
        }
        while (isBreathing) {
            // Inhale 4s
            phaseText = "شهيق عميق من الأنف..."
            targetScale = 1.0f
            for (s in 4 downTo 1) {
                phaseSeconds = s
                delay(1000L)
            }
            // Hold 4s
            phaseText = "احبس النفس بهدوء..."
            for (s in 4 downTo 1) {
                phaseSeconds = s
                delay(1000L)
            }
            // Exhale 6s
            phaseText = "زفير بطيء ومريح..."
            targetScale = 0.5f
            for (s in 6 downTo 1) {
                phaseSeconds = s
                delay(1000L)
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mental_calm),
                    contentDescription = stringResource(R.string.cd_mental_calm),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x550A0A0C), Color(0xEB0A0A0C))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "واحة الهدوء والتنفس",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تمرين موجه لخفض التوتر وتهدئة الأعصاب",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val maxR = size.minDimension / 2f
                        drawCircle(
                            color = MentalSoft,
                            radius = maxR
                        )
                        drawCircle(
                            color = MentalAccent.copy(alpha = 0.25f),
                            radius = maxR * scale
                        )
                        drawCircle(
                            color = MentalAccent,
                            radius = maxR * scale * 0.72f
                        )
                    }
                    Text(
                        text = if (isBreathing && phaseSeconds > 0) "$phaseSeconds" else "4-4-6",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFF0A0A0C),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MentalAccent,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { isBreathing = !isBreathing },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("breathing_toggle_button")
                ) {
                    Icon(imageVector = Icons.Filled.Air, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isBreathing) "إيقاف التمرين" else "ابدأ جلسة التنفس")
                }
            }
        }
    }
}

@Composable
private fun JournalEntryComposerCard(
    onSave: (MoodType, String, String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMood by remember { mutableStateOf(MoodType.CALM) }
    var note by remember { mutableStateOf("") }
    var gratitude by remember { mutableStateOf("") }
    var sleepHours by remember { mutableIntStateOf(7) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "كيف تشعر اليوم؟",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MoodType.entries) { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = mood },
                        label = { Text("${mood.emoji} ${mood.titleAr}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MentalSoft,
                            selectedLabelColor = MentalAccent
                        ),
                        modifier = Modifier.testTag("mood_chip_${mood.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 600) note = it },
                label = { Text("تأملاتك أو ما يدور في ذهنك") },
                placeholder = { Text("اكتب مشاعرك بحرية أو ما تعلمته اليوم...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_note_input")
            )

            OutlinedTextField(
                value = gratitude,
                onValueChange = { if (it.length <= 300) gratitude = it },
                label = { Text("نعمة أو موقف تشعر بالامتنان له (اختياري)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_gratitude_input")
            )

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Bedtime,
                            contentDescription = null,
                            tint = MentalAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ساعات النوم الليلة الماضية:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Text(
                        text = "$sleepHours ساعات",
                        style = MaterialTheme.typography.titleSmall,
                        color = MentalAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = sleepHours.toFloat(),
                    onValueChange = { sleepHours = it.toInt() },
                    valueRange = 0f..14f,
                    steps = 13
                )
            }

            Button(
                onClick = {
                    onSave(selectedMood, note, gratitude, sleepHours)
                    note = ""
                    gratitude = ""
                },
                enabled = note.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_journal_button")
            ) {
                Text("حفظ التدوين اليومي")
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mood = entry.moodType()
    val dateLabel = remember(entry.createdAt) {
        entry.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM • HH:mm", Locale("ar")).format(it)
        } ?: "الآن"
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MentalSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${mood.emoji} ${mood.titleAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MentalAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$dateLabel • ${entry.sleepHours}س نوم",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.note,
                style = MaterialTheme.typography.bodyLarge
            )
            if (entry.gratitude.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "امتنان: ${entry.gratitude}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
