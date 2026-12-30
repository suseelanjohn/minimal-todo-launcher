package com.example.minimallauncher

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class EzraLifeOsDb(context: Context) : SQLiteOpenHelper(context, "ezra_life_os_v2.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS kv_collections (
                collection_key TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun saveJson(key: String, json: String) {
        runCatching {
            val cv = ContentValues().apply {
                put("collection_key", key)
                put("payload_json", json)
                put("updated_at_ms", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict("kv_collections", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun loadJson(key: String): String? {
        return runCatching {
            readableDatabase.query(
                "kv_collections",
                arrayOf("payload_json"),
                "collection_key = ?",
                arrayOf(key),
                null,
                null,
                null
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    fun exportAllCollectionsJson(): String {
        val root = JSONObject()
        root.put("schema_version", 2)
        root.put("exported_at", System.currentTimeMillis())
        runCatching {
            readableDatabase.query("kv_collections", arrayOf("collection_key", "payload_json"), null, null, null, null, null).use { c ->
                while (c.moveToNext()) {
                    root.put(c.getString(0), c.getString(1))
                }
            }
        }
        return root.toString(2)
    }

    fun importAllCollectionsJson(raw: String): Boolean {
        return runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k != "schema_version" && k != "exported_at") {
                    saveJson(k, root.getString(k))
                }
            }
            true
        }.getOrDefault(false)
    }
}

// --- TYPED COLLECTION HELPERS ---
fun saveLifeGoals(db: EzraLifeOsDb, list: List<LifeGoal>) {
    val arr = JSONArray()
    list.forEach { g ->
        arr.put(JSONObject().apply {
            put("id", g.id); put("title", g.title); put("purpose", g.purpose)
            put("pillar", g.pillar); put("horizon", g.horizon); put("parentGoalId", g.parentGoalId)
            put("targetDate", g.targetDate); put("progressPct", g.progressPct)
        })
    }
    db.saveJson("goals", arr.toString())
}

fun loadLifeGoals(db: EzraLifeOsDb): List<LifeGoal> {
    val raw = db.loadJson("goals") ?: return emptyList()
    val out = mutableListOf<LifeGoal>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(LifeGoal(
                id = o.optString("id"), title = o.optString("title"), purpose = o.optString("purpose"),
                pillar = o.optString("pillar", "Professional"), horizon = o.optString("horizon", "Annual"),
                parentGoalId = o.optString("parentGoalId"), targetDate = o.optString("targetDate"),
                progressPct = o.optInt("progressPct", 0)
            ))
        }
    }
    return out
}

fun saveHabits(db: EzraLifeOsDb, list: List<HabitItem>) {
    val arr = JSONArray()
    list.forEach { h ->
        arr.put(JSONObject().apply {
            put("id", h.id); put("title", h.title); put("pillar", h.pillar)
            put("streak", h.streak); put("lastCheckedDate", h.lastCheckedDate); put("linkedGoalId", h.linkedGoalId)
        })
    }
    db.saveJson("habits", arr.toString())
}

fun loadHabits(db: EzraLifeOsDb): List<HabitItem> {
    val raw = db.loadJson("habits") ?: return emptyList()
    val out = mutableListOf<HabitItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(HabitItem(
                id = o.optString("id"), title = o.optString("title"), pillar = o.optString("pillar", "Personal"),
                streak = o.optInt("streak", 0), lastCheckedDate = o.optString("lastCheckedDate"),
                linkedGoalId = o.optString("linkedGoalId")
            ))
        }
    }
    return out
}

fun saveTransactions(db: EzraLifeOsDb, list: List<BudgetTransaction>) {
    val arr = JSONArray()
    list.forEach { t ->
        arr.put(JSONObject().apply {
            put("id", t.id); put("title", t.title); put("amount", t.amount)
            put("isIncome", t.isIncome); put("category", t.category); put("date", t.date)
        })
    }
    db.saveJson("transactions", arr.toString())
}

fun loadTransactions(db: EzraLifeOsDb): List<BudgetTransaction> {
    val raw = db.loadJson("transactions") ?: return emptyList()
    val out = mutableListOf<BudgetTransaction>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(BudgetTransaction(
                id = o.optString("id"), title = o.optString("title"), amount = o.optDouble("amount", 0.0),
                isIncome = o.optBoolean("isIncome", false), category = o.optString("category", "General"),
                date = o.optString("date", LocalDate.now().toString())
            ))
        }
    }
    return out
}

fun saveStudyTopics(db: EzraLifeOsDb, list: List<StudyTopicItem>) {
    val arr = JSONArray()
    list.forEach { s ->
        arr.put(JSONObject().apply {
            put("id", s.id); put("subject", s.subject); put("totalUnits", s.totalUnits)
            put("completedUnits", s.completedUnits); put("masteryPct", s.masteryPct); put("nextRevisionDate", s.nextRevisionDate)
        })
    }
    db.saveJson("study_topics", arr.toString())
}

fun loadStudyTopics(db: EzraLifeOsDb): List<StudyTopicItem> {
    val raw = db.loadJson("study_topics") ?: return emptyList()
    val out = mutableListOf<StudyTopicItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(StudyTopicItem(
                id = o.optString("id"), subject = o.optString("subject"), totalUnits = o.optInt("totalUnits", 10),
                completedUnits = o.optInt("completedUnits", 0), masteryPct = o.optInt("masteryPct", 0),
                nextRevisionDate = o.optString("nextRevisionDate")
            ))
        }
    }
    return out
}

fun saveFlashcards(db: EzraLifeOsDb, list: List<FlashcardItem>) {
    val arr = JSONArray()
    list.forEach { f ->
        arr.put(JSONObject().apply {
            put("id", f.id); put("deck", f.deck); put("question", f.question)
            put("answer", f.answer); put("nextReviewDate", f.nextReviewDate); put("intervalDays", f.intervalDays)
        })
    }
    db.saveJson("flashcards", arr.toString())
}

fun loadFlashcards(db: EzraLifeOsDb): List<FlashcardItem> {
    val raw = db.loadJson("flashcards") ?: return emptyList()
    val out = mutableListOf<FlashcardItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(FlashcardItem(
                id = o.optString("id"), deck = o.optString("deck", "General"),
                question = o.optString("question"), answer = o.optString("answer"),
                nextReviewDate = o.optString("nextReviewDate"), intervalDays = o.optInt("intervalDays", 1)
            ))
        }
    }
    return out
}

fun saveBooksCourses(db: EzraLifeOsDb, list: List<BookCourseItem>) {
    val arr = JSONArray()
    list.forEach { b ->
        arr.put(JSONObject().apply {
            put("id", b.id); put("title", b.title); put("type", b.type)
            put("status", b.status); put("progressPct", b.progressPct)
        })
    }
    db.saveJson("books_courses", arr.toString())
}

fun loadBooksCourses(db: EzraLifeOsDb): List<BookCourseItem> {
    val raw = db.loadJson("books_courses") ?: return emptyList()
    val out = mutableListOf<BookCourseItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(BookCourseItem(
                id = o.optString("id"), title = o.optString("title"), type = o.optString("type", "Book"),
                status = o.optString("status", "In Progress"), progressPct = o.optInt("progressPct", 0)
            ))
        }
    }
    return out
}

fun saveReflectionEntries(db: EzraLifeOsDb, list: List<ReflectionEntry>) {
    val arr = JSONArray()
    list.forEach { f ->
        arr.put(JSONObject().apply {
            put("id", f.id); put("type", f.type); put("content", f.content); put("date", f.date)
        })
    }
    db.saveJson("reflection_entries", arr.toString())
}

fun loadReflectionEntries(db: EzraLifeOsDb): List<ReflectionEntry> {
    val raw = db.loadJson("reflection_entries") ?: return emptyList()
    val out = mutableListOf<ReflectionEntry>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(ReflectionEntry(
                id = o.optString("id"), type = o.optString("type", "Gratitude"),
                content = o.optString("content"), date = o.optString("date")
            ))
        }
    }
    return out
}

fun saveTrips(db: EzraLifeOsDb, list: List<TripPlanItem>) {
    val arr = JSONArray()
    list.forEach { t ->
        arr.put(JSONObject().apply {
            put("id", t.id); put("destination", t.destination); put("startDate", t.startDate)
            put("budget", t.budget); put("packingNotes", t.packingNotes)
        })
    }
    db.saveJson("trips", arr.toString())
}

fun loadTrips(db: EzraLifeOsDb): List<TripPlanItem> {
    val raw = db.loadJson("trips") ?: return emptyList()
    val out = mutableListOf<TripPlanItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(TripPlanItem(
                id = o.optString("id"), destination = o.optString("destination"),
                startDate = o.optString("startDate"), budget = o.optDouble("budget", 0.0),
                packingNotes = o.optString("packingNotes")
            ))
        }
    }
    return out
}

fun saveQuickNotes(db: EzraLifeOsDb, list: List<QuickNoteItem>) {
    val arr = JSONArray()
    list.forEach { n ->
        arr.put(JSONObject().apply {
            put("id", n.id); put("title", n.title); put("body", n.body); put("isDone", n.isDone)
        })
    }
    db.saveJson("quick_notes", arr.toString())
}

fun loadQuickNotes(db: EzraLifeOsDb): List<QuickNoteItem> {
    val raw = db.loadJson("quick_notes") ?: return emptyList()
    val out = mutableListOf<QuickNoteItem>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(QuickNoteItem(
                id = o.optString("id"), title = o.optString("title"),
                body = o.optString("body"), isDone = o.optBoolean("isDone", false)
            ))
        }
    }
    return out
}

// Editable Universal Study Starter Template
fun createStudyStarterTemplate(): List<StudyTopicItem> {
    val today = LocalDate.now().toString()
    return listOf(
        StudyTopicItem(subject = "Core Fundamentals", totalUnits = 12, nextRevisionDate = today),
        StudyTopicItem(subject = "Applied Practice", totalUnits = 10, nextRevisionDate = today),
        StudyTopicItem(subject = "Problem Solving", totalUnits = 10, nextRevisionDate = today),
        StudyTopicItem(subject = "Research & Writing", totalUnits = 8, nextRevisionDate = today),
        StudyTopicItem(subject = "Mock Reviews", totalUnits = 6, nextRevisionDate = today)
    )
}
