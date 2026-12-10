package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.MentalAccent
import com.example.ui.theme.MentalSoft
import com.example.ui.theme.PhysicalAccent
import com.example.ui.theme.PhysicalSoft
import com.example.ui.theme.SelfDevAccent
import com.example.ui.theme.SelfDevSoft
import com.example.ui.theme.StudyAccent
import com.example.ui.theme.StudySoft
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PillarCategory(
    val titleAr: String,
    val subtitleAr: String,
    val accentColor: Color,
    val softColor: Color,
    @DrawableRes val illustrationRes: Int? = null
) {
    SELF_DEV(
        titleAr = "التطوير الذاتي",
        subtitleAr = "بناء العادات والانضباط الشخصي",
        accentColor = SelfDevAccent,
        softColor = SelfDevSoft,
        illustrationRes = R.drawable.img_hero_growth
    ),
    MENTAL(
        titleAr = "الصحة النفسية",
        subtitleAr = "الهدوء الذهني والتوازن العاطفي",
        accentColor = MentalAccent,
        softColor = MentalSoft,
        illustrationRes = R.drawable.img_mental_calm
    ),
    PHYSICAL(
        titleAr = "الصحة الجسدية",
        subtitleAr = "النشاط والترطيب والنوم الصحي",
        accentColor = PhysicalAccent,
        softColor = PhysicalSoft,
        illustrationRes = R.drawable.img_physical_vitality
    ),
    STUDY(
        titleAr = "الدراسة والتركيز",
        subtitleAr = "التعلم العميق وإدارة الوقت",
        accentColor = StudyAccent,
        softColor = StudySoft,
        illustrationRes = R.drawable.img_study_focus
    );

    companion object {
        fun fromRaw(raw: String?): PillarCategory =
            entries.firstOrNull { it.name == raw } ?: SELF_DEV
    }
}

enum class MoodType(val titleAr: String, val emoji: String) {
    CALM("هادئ ومطمئن", "🌿"),
    HAPPY("متفائل وسعيد", "☀️"),
    ENERGETIC("متحمس ونشيط", "⚡"),
    TIRED("متعب قليلاً", "🌙"),
    STRESSED("مضغوط وأحتاج راحة", "🌊");

    companion object {
        fun fromRaw(raw: String?): MoodType =
            entries.firstOrNull { it.name == raw } ?: CALM
    }
}

enum class StudyTechnique(val titleAr: String, val descAr: String) {
    POMODORO("تقنية بومودورو", "فترات تركيز مع استراحات قصيرة"),
    DEEP_WORK("العمل العميق", "جلسة مركزة بلا أي مشتتات"),
    ACTIVE_RECALL("الاسترجاع النشط", "اختبار الفهم دون النظر للملخص"),
    REVIEW("المراجعة المتباعدة", "تثبيت المعلومات على فترات");

    companion object {
        fun fromRaw(raw: String?): StudyTechnique =
            entries.firstOrNull { it.name == raw } ?: POMODORO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val dailyWaterCups: Long = 0L,
    val waterGoalCups: Long = 8L,
    val lastWaterDate: String = "",
    val totalFocusMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = PillarCategory.SELF_DEV.name,
    val targetNote: String = "",
    val streak: Long = 0L,
    val lastCompletedDate: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun pillar(): PillarCategory = PillarCategory.fromRaw(category)
    fun completedOn(dateStr: String): Boolean = lastCompletedDate == dateStr
}

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val mood: String = MoodType.CALM.name,
    val note: String = "",
    val gratitude: String = "",
    val sleepHours: Long = 7L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun moodType(): MoodType = MoodType.fromRaw(mood)
}

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val subject: String = "",
    val durationMinutes: Long = 25L,
    val technique: String = StudyTechnique.POMODORO.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun studyTechnique(): StudyTechnique = StudyTechnique.fromRaw(technique)
}

@Keep
@IgnoreExtraProperties
data class TipUserState(
    @DocumentId val id: String = "",
    val tipId: String = "",
    val bookmarked: Boolean = false,
    val completed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DailyTip(
    val id: String,
    val category: PillarCategory,
    val title: String,
    val summary: String,
    val actionSteps: List<String>,
    val durationMinutes: Int
)
