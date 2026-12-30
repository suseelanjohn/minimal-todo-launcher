package com.example.minimallauncher

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

fun generateCasualEzraReply(
    lower: String,
    todos: List<TodoItem>,
    events: List<EventItem>,
    workedSeconds: Long
): String {
    val topTask = todos.firstOrNull()?.text
    val workedMins = workedSeconds / 60
    return when {
        lower.contains("hello") || lower.contains("hi ") || lower == "hi" || lower.contains("hey") -> listOf(
            "Hey! Good to hear you. What are we tackling?",
            "Hey there! I'm right here—what's on your mind?",
            "Hi! Ready when you are. Want to knock out a task or just chat?"
        ).random()
        lower.contains("how are you") || lower.contains("how's it going") || lower.contains("what's up") -> listOf(
            "Running smooth and ready to help. How's your energy holding up?",
            "All systems good on my end! You've logged $workedMins minutes today—how are you feeling?",
            "Doing great! Just keeping an eye on your list so you don't have to."
        ).random()
        lower.contains("tired") || lower.contains("exhausted") || lower.contains("sleepy") || lower.contains("stressed") -> listOf(
            "Sounds like you've been pushing hard. Step away for five minutes, grab some water, and reset.",
            "Take a breather—seriously. A short 5-minute break will save you an hour of burnout.",
            "Don't force it right now. Rest your eyes for a couple minutes, then we'll pick one easy win."
        ).random()
        lower.contains("bored") || lower.contains("procrastinat") || lower.contains("don't feel like") -> {
            if (topTask != null) {
                "Tell you what—just give $topTask five minutes. If you still hate it after five, we stop."
            } else {
                "Your list is clear anyway! Enjoy the downtime or pick something fun to build."
            }
        }
        lower.contains("what should i do") || lower.contains("next") -> {
            if (topTask != null) {
                "I'd jump on $topTask next. Want me to start the timer?"
            } else {
                "Nothing urgent on the board. You're ahead of the game today."
            }
        }
        lower.contains("thank") || lower.contains("thanks") -> listOf(
            "Anytime! That's what I'm here for.",
            "Always got your back.",
            "No problem at all. Let me know when you need me."
        ).random()
        lower.contains("who are you") || lower.contains("your name") -> {
            "I'm Ezra—your minimalist companion. I keep your day organized and keep you company while you work."
        }
        lower.contains("motivate") || lower.contains("inspire") -> listOf(
            "Small wins stack up fast. Pick one task, hit focus for 20 minutes, and watch the momentum kick in.",
            "You don't need a perfect day—just one focused block right now. Let's get it.",
            "Future you is going to be glad you started now. Let's knock one out."
        ).random()
        lower.contains("good night") || lower.contains("bye") -> listOf(
            "Good night! Rest well, I'll have your daily list ready tomorrow.",
            "Catch you later! Take it easy.",
            "See you soon—rest up!"
        ).random()
        else -> listOf(
            "I hear you. If you want me to add that as a task, just say 'add task'—or we can just keep rolling.",
            "Gotcha. Let me know if you want to lock in on ${topTask ?: "something new"} or check your timeline.",
            "Fair enough! By the way, you can also paste a free Gemini API key in Control Hub if you want me to chat about anything."
        ).random()
    }
}

suspend fun askEzraGemini(apiKey: String, userMessage: String, contextSummary: String): String? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val prompt = "You are Ezra, a warm, witty, casual companion built into the user's minimalist Android launcher (like a friendly Jarvis). Reply naturally in 1 to 2 short spoken sentences—no markdown, no bullet points. Live launcher context: $contextSummary. User said: $userMessage"
        val body = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(
                    JSONObject().put("text", prompt)
                ))
            ))
        }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode in 200..299) {
            val resp = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(resp)
            val candidates = root.optJSONArray("candidates")
            val text = candidates?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                ?.replace("*", "")
                ?.trim()
            if (!text.isNullOrBlank()) text else null
        } else null
    }.getOrNull()
}

// --- EZRA OFFLINE CO-WORKER INTELLIGENCE HELPERS ---
fun formatMinutesTo24h(totalMinutes: Int): String {
    val clamped = ((totalMinutes % 1440) + 1440) % 1440
    val h = clamped / 60
    val m = clamped % 60
    return String.format(Locale.ENGLISH, "%02d:%02d", h, m)
}

fun normalizeSpokenTimeTo24h(raw: String): String {
    val clean = raw.trim().lowercase(Locale.ENGLISH)
    val isPm = clean.contains("pm")
    val isAm = clean.contains("am")
    val digits = clean.replace("am", "").replace("pm", "").trim()
    val parts = digits.split(":")
    var h = parts.getOrNull(0)?.toIntOrNull() ?: return ""
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    if (isPm && h in 1..11) h += 12
    else if (isAm && h == 12) h = 0
    else if (!isAm && !isPm && h in 1..7) h += 12 // Afternoon default for "by 4" -> 16:00
    return String.format(Locale.ENGLISH, "%02d:%02d", h.coerceIn(0, 23), m.coerceIn(0, 59))
}

fun findNextFreeTimeGap(events: List<EventItem>, nowMins: Int): Pair<Int, Int> {
    val sorted = events.sortedBy { parseTimeToMinutes(it.startTime) }
    var cursor = ((nowMins + 9) / 10) * 10 // Round up to next 10m boundary
    for (ev in sorted) {
        val s = parseTimeToMinutes(ev.startTime)
        val e = if (ev.endTime.isNotBlank()) parseTimeToMinutes(ev.endTime) else s + 30
        if (s - cursor >= 20) {
            return cursor to (s - cursor)
        }
        if (e > cursor) cursor = e
    }
    return cursor to 60
}

fun detectPeakAndSlumpHours(completedTodos: List<TodoItem>): Pair<Int, Int> {
    val buckets = completedTodos
        .filter { it.completedAtMs > 0L }
        .groupingBy { Instant.ofEpochMilli(it.completedAtMs).atZone(ZoneId.systemDefault()).hour }
        .eachCount()
    val peak = buckets.maxByOrNull { it.value }?.key ?: 10
    val slump = buckets.minByOrNull { it.value }?.key ?: 14
    return peak to slump
}

fun saveCategoryAppPairing(prefs: SharedPreferences, category: String, app: AppInfo) {
    runCatching {
        val map = JSONObject(prefs.getString("cat_app_map_v1", "{}") ?: "{}")
        map.put(category.lowercase(Locale.ENGLISH), app.uniqueKey)
        prefs.edit().putString("cat_app_map_v1", map.toString()).apply()
    }
}

fun loadCategoryAppPairing(prefs: SharedPreferences, category: String): String? {
    return runCatching {
        val map = JSONObject(prefs.getString("cat_app_map_v1", "{}") ?: "{}")
        val key = map.optString(category.lowercase(Locale.ENGLISH), "")
        if (key.isNotBlank()) key else null
    }.getOrNull()
}

// --- CUSTOM FULL-SCREEN EZRA COMMAND INTERFACE (ZERO GOOGLE BRANDING) ---
@Composable
fun EzraCommandScreen(
    isListening: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    pulseScale: Float,
    lastHeardText: String,
    ezraReplyText: String,
    coWorkerCard: EzraCoWorkerCardData?,
    onToggleMic: () -> Unit,
    onRunCommand: (String) -> Unit,
    onExecuteActionChip: (String) -> Unit,
    onClose: () -> Unit
) {
    val g = LocalEzraGlass.current
    var typedCommand by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    val quickCommands = remember {
        listOf(
            "Standup" to "standup",
            "Slot a task" to "slot a task",
            "Push day +30m" to "push day",
            "Lock in 20m" to "lock in",
            "Start timer" to "start timer",
            "Take a break" to "take a break",
            "Split stale task" to "split stale",
            "Wrap up day" to "wrap up"
        )
    }

    val waveMultipliers = remember { listOf(0.35f, 0.55f, 0.8f, 1.0f, 0.7f, 0.95f, 0.95f, 0.7f, 1.0f, 0.8f, 0.55f, 0.35f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ezraAmbientBackgroundBrush())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isListening || isSpeaking) Color.White else Color.White.copy(alpha = 0.35f))
                )
                Text(
                    text = when {
                        isListening -> "EZRA · LISTENING"
                        isSpeaking -> "EZRA · SPEAKING"
                        else -> "EZRA · COMMAND"
                    },
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1C20))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .clickable(onClick = onClose)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Ezra Command Screen",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Center Orb + Audio-Reactive Waveform + Live Transcript
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(116.dp)
                    .scale(if (isListening) (1f + rmsLevel * 0.22f) else if (isSpeaking) pulseScale else 1f)
                    .clip(CircleShape)
                    .background(if (isListening || isSpeaking) Color.White else Color(0xFF14161A))
                    .border(
                        width = 1.6.dp,
                        color = if (isListening || isSpeaking) Color.White else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onToggleMic)
            ) {
                EzraOrbVectorIcon(
                    tint = if (isListening || isSpeaking) Color.Black else Color.White,
                    pulseScale = 1.85f
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 12-Bar Monochrome Voice Waveform
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(28.dp)
            ) {
                waveMultipliers.forEach { mult ->
                    val barHeight = when {
                        isListening -> (6f + rmsLevel * 22f * mult).dp
                        isSpeaking -> (6f + (pulseScale - 0.85f) * 48f * mult).coerceIn(5f, 24f).dp
                        else -> 4.dp
                    }
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(barHeight)
                            .clip(CircleShape)
                            .background(if (isListening || isSpeaking) Color.White else Color.White.copy(alpha = 0.25f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Live Spoken Transcript (User)
            if (lastHeardText.isNotBlank()) {
                Text(
                    text = "\"$lastHeardText\"",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    lineHeight = 23.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                Text(
                    text = if (isListening) "Speak naturally..." else "Tap orb to speak or pick a command",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Ezra Spoken Reply Box
            if (ezraReplyText.isNotBlank() && ezraReplyText != lastHeardText && ezraReplyText != "Listening...") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14161A))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = ezraReplyText,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.5.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 18.sp
                    )
                }
            }

            // Active Co-Worker Action Chips (if any)
            if (coWorkerCard != null && coWorkerCard.actions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    coWorkerCard.actions.forEachIndexed { idx, chip ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (idx == 0) Color.White else Color(0xFF22252B))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable { onExecuteActionChip(chip.actionId) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = chip.label,
                                color = if (idx == 0) Color.Black else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Bottom: Quick Command Suggestions + Silent Text Input
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "QUICK COMMANDS (TAP OR SPEAK)",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )

            // Two horizontal rows of quick command chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCommands.take(4).forEach { (label, cmd) ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF181A1E))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable { onRunCommand(cmd) }
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(text = label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCommands.drop(4).forEach { (label, cmd) ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF181A1E))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable { onRunCommand(cmd) }
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(text = label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Silent Text Command Input
            OutlinedTextField(
                value = typedCommand,
                onValueChange = { typedCommand = it },
                placeholder = {
                    Text(
                        text = "Type a command (e.g. 'I need to pay bill by 4')...",
                        color = Color.White.copy(alpha = 0.42f),
                        fontSize = 12.sp
                    )
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        val clean = typedCommand.trim()
                        if (clean.isNotEmpty()) {
                            typedCommand = ""
                            keyboardController?.hide()
                            onRunCommand(clean)
                        }
                    }
                ),
                trailingIcon = {
                    if (typedCommand.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val clean = typedCommand.trim()
                                if (clean.isNotEmpty()) {
                                    typedCommand = ""
                                    keyboardController?.hide()
                                    onRunCommand(clean)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Send Command",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF14161A),
                    unfocusedContainerColor = Color(0xFF121417),
                    focusedBorderColor = Color.White.copy(alpha = 0.55f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    cursorColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            )
        }
    }
}
