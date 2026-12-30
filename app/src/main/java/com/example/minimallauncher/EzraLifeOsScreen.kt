package com.example.minimallauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EzraLifeOsScreen(
    db: EzraLifeOsDb,
    todos: List<TodoItem>,
    completedTodos: List<TodoItem>,
    workedSecondsToday: Long,
    isDawnTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onQuickAddTask: (String, String) -> Unit,
    onClose: () -> Unit
) {
    val g = LocalEzraGlass.current
    val todayStr = remember { LocalDate.now().toString() }
    val keyboard = LocalSoftwareKeyboardController.current

    var activeTab by remember { mutableStateOf("TODAY") }
    val tabs = remember {
        listOf(
            "TODAY" to "Today",
            "ROADMAP" to "Roadmap",
            "HABITS" to "Habits",
            "CAREER" to "Career & Exam",
            "FINANCE" to "Finance (INR)",
            "LEARNING" to "Vault & Books",
            "REFLECT" to "Reflect",
            "TOOLS" to "Trips & Notes"
        )
    }

    var goals by remember { mutableStateOf(loadLifeGoals(db)) }
    var habits by remember { mutableStateOf(loadHabits(db)) }
    var transactions by remember { mutableStateOf(loadTransactions(db)) }
    var studyTopics by remember { mutableStateOf(loadStudyTopics(db)) }
    var flashcards by remember { mutableStateOf(loadFlashcards(db)) }
    var books by remember { mutableStateOf(loadBooksCourses(db)) }
    var reflectionEntries by remember { mutableStateOf(loadReflectionEntries(db)) }
    var trips by remember { mutableStateOf(loadTrips(db)) }
    var notes by remember { mutableStateOf(loadQuickNotes(db)) }

    var quickCaptureText by remember { mutableStateOf("") }
    var quickFeedback by remember { mutableStateOf("") }

    // Quick-Capture Command Engine (Ezra 2.0 Spec Section 26)
    val runQuickCapture: (String) -> Unit = { raw ->
        val cmd = raw.trim()
        val lower = cmd.lowercase(Locale.ENGLISH)
        when {
            lower == "today" -> { activeTab = "TODAY"; quickFeedback = "Switched to Today Dashboard" }
            lower == "budget" -> { activeTab = "FINANCE"; quickFeedback = "Switched to Finance & Budget" }
            lower == "habits" -> { activeTab = "HABITS"; quickFeedback = "Switched to Habit Tracker" }
            lower == "trip" -> { activeTab = "TOOLS"; quickFeedback = "Switched to Trips & Notes" }
            lower.startsWith("task:") -> {
                val title = cmd.substringAfter(":").trim()
                if (title.isNotBlank()) {
                    onQuickAddTask(title, LifePillar.PROFESSIONAL.label)
                    quickFeedback = "Added task: $title"
                }
            }
            lower.startsWith("habit:") -> {
                val title = cmd.substringAfter(":").trim()
                if (title.isNotBlank()) {
                    habits = listOf(HabitItem(title = title)) + habits
                    saveHabits(db, habits)
                    quickFeedback = "Added habit: $title"
                }
            }
            lower.startsWith("expense:") -> {
                val body = cmd.substringAfter(":").trim()
                val parts = body.split(" ", limit = 2)
                val amt = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
                val label = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "Expense" }
                if (amt > 0) {
                    transactions = listOf(BudgetTransaction(title = label, amount = amt, isIncome = false, date = todayStr)) + transactions
                    saveTransactions(db, transactions)
                    quickFeedback = "Logged ₹${amt.roundToInt()} expense ($label)"
                }
            }
            lower.startsWith("income:") -> {
                val body = cmd.substringAfter(":").trim()
                val parts = body.split(" ", limit = 2)
                val amt = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
                val label = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "Income" }
                if (amt > 0) {
                    transactions = listOf(BudgetTransaction(title = label, amount = amt, isIncome = true, date = todayStr)) + transactions
                    saveTransactions(db, transactions)
                    quickFeedback = "Logged ₹${amt.roundToInt()} income ($label)"
                }
            }
            lower.startsWith("book:") || lower.startsWith("course:") || lower.startsWith("video:") -> {
                val type = cmd.substringBefore(":").trim().replaceFirstChar { it.uppercase() }
                val title = cmd.substringAfter(":").trim()
                if (title.isNotBlank()) {
                    books = listOf(BookCourseItem(title = title, type = type)) + books
                    saveBooksCourses(db, books)
                    quickFeedback = "Added $type: $title"
                }
            }
            lower.startsWith("note:") -> {
                val title = cmd.substringAfter(":").trim()
                if (title.isNotBlank()) {
                    notes = listOf(QuickNoteItem(title = title)) + notes
                    saveQuickNotes(db, notes)
                    quickFeedback = "Saved note: $title"
                }
            }
            lower.startsWith("goal:") -> {
                val title = cmd.substringAfter(":").trim()
                if (title.isNotBlank()) {
                    goals = listOf(LifeGoal(title = title)) + goals
                    saveLifeGoals(db, goals)
                    quickFeedback = "Added life goal: $title"
                }
            }
            cmd.isNotBlank() -> {
                notes = listOf(QuickNoteItem(title = cmd)) + notes
                saveQuickNotes(db, notes)
                quickFeedback = "Captured to Notes: $cmd"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ezraAmbientBackgroundBrush())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "EZRA 2.0 · LIFE OS",
                    color = g.accentEmerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Plan. Act. Reflect. Grow.",
                    color = g.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(g.glassSurfaceElevated)
                        .border(1.dp, g.borderTopLeft, CircleShape)
                        .clickable { onToggleTheme(!isDawnTheme) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isDawnTheme) "☀ Dawn" else "☾ Midnight",
                        color = g.accentGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(g.glassSurfaceElevated)
                        .border(1.dp, g.borderTopLeft, CircleShape)
                        .clickable(onClick = onClose)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Back to Launcher", tint = g.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Module Navigation Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            tabs.forEach { (id, label) ->
                val selected = activeTab == id
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) g.accentEmerald else g.glassSurface)
                        .border(1.dp, if (selected) g.accentEmerald else g.borderTopLeft, CircleShape)
                        .clickable { activeTab = id }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color(0xFF041014) else g.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main Module Body
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                "TODAY" -> {
                    item {
                        val hour = LocalTime.now().hour
                        val greet = when {
                            hour < 12 -> "Good Morning"
                            hour < 17 -> "Good Afternoon"
                            else -> "Good Evening"
                        }
                        val habitsDone = habits.count { it.lastCheckedDate == todayStr }
                        val totalIncome = transactions.filter { it.isIncome }.sumOf { it.amount }
                        val totalExpense = transactions.filter { !it.isIncome }.sumOf { it.amount }
                        val netCash = totalIncome - totalExpense

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ezraGlassCard(20.dp, elevated = true)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("$greet · $todayStr", color = g.accentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Daily Command Centre", color = g.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Tasks Pending: ${todos.size}", color = g.textSecondary, fontSize = 12.sp)
                                Text("Habits: $habitsDone/${habits.size}", color = g.accentEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Focus Logged: ${workedSecondsToday / 60}m", color = g.textSecondary, fontSize = 12.sp)
                                Text("Cash Flow: ₹${netCash.roundToInt()}", color = if (netCash >= 0) g.accentEmerald else g.dangerSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Six Pillars of Life Balance (Unscored if 0 actions)
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ezraGlassCard(20.dp)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("SIX PILLARS OF LIFE", color = g.accentTeal, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                            LifePillar.entries.forEach { pillar ->
                                val pGoals = goals.count { it.pillar.equals(pillar.label, ignoreCase = true) }
                                val pHabits = habits.filter { it.pillar.equals(pillar.label, ignoreCase = true) }
                                val pDone = pHabits.count { it.lastCheckedDate == todayStr }
                                val statusText = if (pHabits.isEmpty() && pGoals == 0) {
                                    "Unscored"
                                } else {
                                    "$pGoals goals · $pDone/${pHabits.size} habits"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pillar.label, color = g.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    Text(statusText, color = g.textSecondary, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                "ROADMAP" -> {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(18.dp).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("HIERARCHICAL LIFE ROADMAP", color = g.accentGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("Vision → 5-Year → Annual → Quarterly → Monthly → Milestones. Type 'goal: Your Goal' below to add.", color = g.textSecondary, fontSize = 11.5.sp)
                        }
                    }
                    items(goals, key = { it.id }) { goal ->
                        Row(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(16.dp).padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.title, color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("${goal.horizon} · ${goal.pillar} · ${goal.progressPct}%", color = g.accentEmerald, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(g.glassSurfaceElevated)
                                        .clickable {
                                            goals = goals.map { if (it.id == goal.id) it.copy(progressPct = (it.progressPct + 20).coerceAtMost(100)) else it }
                                            saveLifeGoals(db, goals)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("+20%", color = g.accentGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { goals = goals.filter { it.id != goal.id }; saveLifeGoals(db, goals) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = g.textSecondary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }

                "HABITS" -> {
                    item {
                        Text("Tap any habit to check in for today ($todayStr). Type 'habit: Morning Walk' below to add.", color = g.textSecondary, fontSize = 11.5.sp)
                    }
                    items(habits, key = { it.id }) { h ->
                        val doneToday = h.lastCheckedDate == todayStr
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ezraGlassCard(16.dp, elevated = doneToday)
                                .clickable {
                                    habits = habits.map {
                                        if (it.id == h.id) {
                                            if (doneToday) it.copy(lastCheckedDate = "", streak = (it.streak - 1).coerceAtLeast(0))
                                            else it.copy(lastCheckedDate = todayStr, streak = it.streak + 1)
                                        } else it
                                    }
                                    saveHabits(db, habits)
                                }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.title, color = g.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("${h.pillar} · Streak: ${h.streak} days", color = if (doneToday) g.accentEmerald else g.textSecondary, fontSize = 11.sp)
                            }
                            Text(if (doneToday) "✓ DONE" else "CHECK IN", color = if (doneToday) g.accentEmerald else g.accentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                "CAREER" -> {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(18.dp).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("CAREER & EXAMINATION PREPARATION", color = g.accentGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("Track subjects, study units, mastery, and revision dates. Load an editable starter template below:", color = g.textSecondary, fontSize = 11.5.sp)
                            if (studyTopics.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(g.accentEmerald)
                                        .clickable {
                                            studyTopics = createStudyStarterTemplate()
                                            saveStudyTopics(db, studyTopics)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("Load Starter Study Template", color = Color(0xFF041014), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    items(studyTopics, key = { it.id }) { topic ->
                        val pct = if (topic.totalUnits > 0) (topic.completedUnits * 100) / topic.totalUnits else 0
                        Row(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(16.dp).padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topic.subject, color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("Units: ${topic.completedUnits}/${topic.totalUnits} ($pct%) · Next Rev: ${topic.nextRevisionDate}", color = g.textSecondary, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(g.glassSurfaceElevated)
                                    .clickable {
                                        studyTopics = studyTopics.map {
                                            if (it.id == topic.id && it.completedUnits < it.totalUnits) {
                                                it.copy(completedUnits = it.completedUnits + 1, nextRevisionDate = LocalDate.now().plusDays(3).toString())
                                            } else it
                                        }
                                        saveStudyTopics(db, studyTopics)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("+1 Unit", color = g.accentEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "FINANCE" -> {
                    item {
                        val inc = transactions.filter { it.isIncome }.sumOf { it.amount }
                        val exp = transactions.filter { !it.isIncome }.sumOf { it.amount }
                        val bal = inc - exp
                        Column(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(18.dp, elevated = true).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("BUDGET & CASH FLOW (INR)", color = g.accentGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("Net Balance: ₹${bal.roundToInt()}", color = if (bal >= 0) g.accentEmerald else g.dangerSoft, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Income: ₹${inc.roundToInt()}  ·  Expenses: ₹${exp.roundToInt()}", color = g.textSecondary, fontSize = 12.sp)
                            Text("Use Quick Capture: 'expense: 250 groceries' or 'income: 3000 fees'", color = g.textSecondary, fontSize = 11.sp)
                        }
                    }
                    items(transactions, key = { it.id }) { tx ->
                        Row(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(14.dp).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tx.title, color = g.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                                Text(tx.date, color = g.textSecondary, fontSize = 10.5.sp)
                            }
                            Text(
                                text = (if (tx.isIncome) "+₹" else "-₹") + tx.amount.roundToInt(),
                                color = if (tx.isIncome) g.accentEmerald else g.dangerSoft,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                "LEARNING" -> {
                    item {
                        Text("Books, Courses & Videos (Quick Capture: 'book: Title' or 'course: Title')", color = g.textSecondary, fontSize = 11.5.sp)
                    }
                    items(books, key = { it.id }) { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(16.dp).padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.title, color = g.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text("${b.type} · ${b.status} · ${b.progressPct}%", color = g.accentTeal, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(g.glassSurfaceElevated)
                                    .clickable {
                                        books = books.map {
                                            if (it.id == b.id) {
                                                val nextP = (it.progressPct + 25).coerceAtMost(100)
                                                it.copy(progressPct = nextP, status = if (nextP == 100) "Done" else "In Progress")
                                            } else it
                                        }
                                        saveBooksCourses(db, books)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("+25%", color = g.accentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                "REFLECT" -> {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().ezraGlassCard(18.dp).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("REFLECTION & MINDFULNESS", color = g.accentGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("Private gratitude, mindfulness, personal reflection, and kindness journal.", color = g.textSecondary, fontSize = 11.5.sp)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(g.accentEmerald)
                                    .clickable {
                                        reflectionEntries = listOf(ReflectionEntry(type = "Gratitude", content = "Grateful for steady focus and progress today.", date = todayStr)) + reflectionEntries
                                        saveReflectionEntries(db, reflectionEntries)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text("+ Log Gratitude Entry", color = Color(0xFF041014), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    items(reflectionEntries, key = { it.id }) { entry ->
                        Column(modifier = Modifier.fillMaxWidth().ezraGlassCard(14.dp).padding(12.dp)) {
                            Text("${entry.type} · ${entry.date}", color = g.accentGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Text(entry.content, color = g.textPrimary, fontSize = 13.sp)
                        }
                    }
                }

                else -> {
                    item {
                        Text("Home Notes & Errands (Quick Capture: 'note: Reminder')", color = g.textSecondary, fontSize = 11.5.sp)
                    }
                    items(notes, key = { it.id }) { n ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ezraGlassCard(14.dp)
                                .clickable {
                                    notes = notes.map { if (it.id == n.id) it.copy(isDone = !it.isDone) else it }
                                    saveQuickNotes(db, notes)
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = (if (n.isDone) "✓ " else "○ ") + n.title,
                                color = if (n.isDone) g.textSecondary else g.textPrimary,
                                fontSize = 13.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { notes = notes.filter { it.id != n.id }; saveQuickNotes(db, notes) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = g.textSecondary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick-Capture Feedback
        if (quickFeedback.isNotBlank()) {
            Text(
                text = "EZRA · $quickFeedback",
                color = g.accentEmerald,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Floating Quick-Capture Assistant Bar (Spec Section 26)
        OutlinedTextField(
            value = quickCaptureText,
            onValueChange = { quickCaptureText = it },
            placeholder = {
                Text(
                    text = "Quick capture: task: / habit: / expense: 250 / goal: / note:",
                    color = g.textSecondary.copy(alpha = 0.7f),
                    fontSize = 11.5.sp
                )
            },
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(
                onSend = {
                    if (quickCaptureText.isNotBlank()) {
                        runQuickCapture(quickCaptureText)
                        quickCaptureText = ""
                        keyboard?.hide()
                    }
                }
            ),
            trailingIcon = {
                if (quickCaptureText.isNotBlank()) {
                    IconButton(onClick = {
                        runQuickCapture(quickCaptureText)
                        quickCaptureText = ""
                        keyboard?.hide()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Capture", tint = g.accentEmerald, modifier = Modifier.size(18.dp))
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = g.textPrimary,
                unfocusedTextColor = g.textPrimary,
                focusedContainerColor = g.glassSurfaceElevated,
                unfocusedContainerColor = g.glassSurface,
                focusedBorderColor = g.accentEmerald,
                unfocusedBorderColor = g.borderTopLeft,
                cursorColor = g.accentEmerald
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        )
    }
}
