package com.example.minimallauncher

import android.os.UserHandle
import java.util.UUID

// --- SIX PILLARS OF LIFE (EZRA 2.0) ---
enum class LifePillar(val label: String) {
    PROFESSIONAL("Professional"),
    FINANCIAL("Financial"),
    PHYSICAL("Physical"),
    SOCIAL("Social"),
    PERSONAL("Personal"),
    SPIRITUAL("Spiritual")
}

// --- LAUNCHER CORE MODELS (PRESERVED) ---
val PLANNED_MINUTES_OPTIONS = listOf(20, 30, 60, 120)
val BLOCKER_OPTIONS = listOf("None", "Waiting Approval", "Unclear Next Step", "Deprioritized")

data class UserCategory(
    val name: String,
    val isHighImpact: Boolean = true
)

data class TodoItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val category: String,
    val plannedMinutes: Int = 30,
    val blocker: String = "None",
    val createdAtMs: Long = System.currentTimeMillis(),
    val completedAtMs: Long = 0L,
    val isDailyRepeat: Boolean = false,
    val reminderTime: String = "",
    val pillar: String = LifePillar.PROFESSIONAL.label,
    val linkedGoalId: String = ""
)

data class EventItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startTime: String = "12:00",
    val endTime: String = "",
    val isCompleted: Boolean = false,
    val completedAtMs: Long = 0L,
    val isDailyRepeat: Boolean = false,
    val pillar: String = LifePillar.PROFESSIONAL.label
)

data class AppInfo(
    val label: String,
    val packageName: String,
    val className: String,
    val userHandle: UserHandle,
    val userSerialNumber: Long,
    val isWorkProfile: Boolean
) {
    val uniqueKey: String get() = "${packageName}_${className}_${userSerialNumber}"
}

data class WellnessPopupData(
    val type: String,
    val title: String,
    val subtitle: String,
    val bullets: List<String>
)

data class EzraActionChip(
    val label: String,
    val actionId: String
)

data class EzraCoWorkerCardData(
    val header: String,
    val message: String,
    val actions: List<EzraActionChip> = emptyList(),
    val followUpYesAction: String? = null
)

// --- EZRA 2.0 PERSONAL LIFE OPERATING SYSTEM MODELS ---
data class LifeGoal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val purpose: String = "",
    val pillar: String = LifePillar.PROFESSIONAL.label,
    val horizon: String = "Annual", // Vision, 5-Year, Annual, Quarterly, Monthly, Milestone
    val parentGoalId: String = "",
    val targetDate: String = "",
    val progressPct: Int = 0
)

data class HabitItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val pillar: String = LifePillar.PERSONAL.label,
    val streak: Int = 0,
    val lastCheckedDate: String = "",
    val linkedGoalId: String = ""
)

data class BudgetTransaction(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val isIncome: Boolean = false,
    val category: String = "General",
    val date: String = ""
)

data class SavingsGoalItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val targetDate: String = ""
)

data class FinancialCommitment(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val dueDay: Int = 5,
    val isPaidThisMonth: Boolean = false
)

data class StudyTopicItem(
    val id: String = UUID.randomUUID().toString(),
    val subject: String,
    val totalUnits: Int = 10,
    val completedUnits: Int = 0,
    val masteryPct: Int = 0,
    val nextRevisionDate: String = ""
)

data class PhysicalWellnessLog(
    val id: String = UUID.randomUUID().toString(),
    val date: String,
    val sleepHours: Float = 7.0f,
    val movementMins: Int = 30,
    val energyRating: Int = 4,
    val moodRating: Int = 4,
    val notes: String = ""
)

data class ContactPerson(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val relation: String = "Professional",
    val nextFollowUpDate: String = "",
    val notes: String = ""
)

data class BrandContentItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val platform: String = "LinkedIn",
    val stage: String = "Idea", // Idea, Draft, Ready, Published
    val plannedDate: String = ""
)

data class KnowledgeEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val source: String = "",
    val tags: String = "",
    val notes: String = ""
)

data class FlashcardItem(
    val id: String = UUID.randomUUID().toString(),
    val deck: String = "General",
    val question: String,
    val answer: String,
    val nextReviewDate: String = "",
    val intervalDays: Int = 1
)

data class BookCourseItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: String = "Book", // Book, Course, Video
    val status: String = "In Progress", // Not Started, In Progress, Done
    val progressPct: Int = 0
)

data class ReflectionEntry(
    val id: String = UUID.randomUUID().toString(),
    val type: String = "Gratitude", // Gratitude, Reflection, Mindfulness, Kindness
    val content: String,
    val date: String = ""
)

data class TripPlanItem(
    val id: String = UUID.randomUUID().toString(),
    val destination: String,
    val startDate: String = "",
    val budget: Double = 0.0,
    val packingNotes: String = ""
)

data class QuickNoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String = "",
    val isDone: Boolean = false
)
