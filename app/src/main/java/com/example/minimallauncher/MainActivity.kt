package com.example.minimallauncher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.app.role.RoleManager
import android.content.ContentValues
import android.os.Environment
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import android.Manifest
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import java.time.LocalTime
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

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
    val reminderTime: String = "" // "", "ALWAYS", or "HH:mm" (24h)
)

data class EventItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startTime: String = "12:00",
    val endTime: String = "",
    val isCompleted: Boolean = false,
    val completedAtMs: Long = 0L,
    val isDailyRepeat: Boolean = false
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

var globalLauncherContext: Context? = null
private val backupExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()

fun schedulePublicBackup(prefs: SharedPreferences) {
    val ctx = globalLauncherContext ?: return
    backupExecutor.execute {
        autoSyncPublicBackup(ctx, prefs)
    }
}

class MainActivity : ComponentActivity() {
    private val openHubTrigger = mutableIntStateOf(0)

    private fun isHubAliasIntent(intent: Intent?): Boolean {
        val cls = intent?.component?.className ?: ""
        return cls.endsWith("HubActivity") || (intent?.getBooleanExtra("OPEN_HUB", false) == true)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isHubAliasIntent(intent)) {
            openHubTrigger.intValue += 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        globalLauncherContext = applicationContext
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK

        val launchedFromHubIcon = isHubAliasIntent(intent)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    var showSplash by remember { mutableStateOf(!launchedFromHubIcon) }
                    LaunchedEffect(Unit) {
                        if (showSplash) {
                            delay(850L)
                            showSplash = false
                        }
                    }
                    if (showSplash) {
                        MinimalSplashScreen()
                    } else {
                        LauncherScreen(
                            activity = this,
                            startInHub = launchedFromHubIcon,
                            hubTriggerCount = openHubTrigger.intValue
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    activity: Activity,
    startInHub: Boolean = false,
    hubTriggerCount: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("launcher_prefs_v4", Context.MODE_PRIVATE) }

    var userCategories by remember { mutableStateOf(loadUserCategories(prefs)) }
    var todos by remember { mutableStateOf(loadTodos(prefs, "saved_todos")) }
    var completedTodos by remember { mutableStateOf(loadTodos(prefs, "completed_todos")) }
    var events by remember { mutableStateOf(loadEvents(prefs, "saved_events_v2")) }
    var completedEvents by remember { mutableStateOf(loadEvents(prefs, "completed_events_v2")) }
    var customAppPkg by remember { mutableStateOf(prefs.getString("custom_app_pkg", null)) }
    var customAppClass by remember { mutableStateOf(prefs.getString("custom_app_class", null)) }
    var customAppSerial by remember { mutableLongStateOf(prefs.getLong("custom_app_serial", -1L)) }
    var showMusicPlayer by remember { mutableStateOf(prefs.getBoolean("cfg_show_music", false)) }
    var showChartsWidget by remember { mutableStateOf(prefs.getBoolean("cfg_show_charts", true)) }
    var enableWellnessPopups by remember { mutableStateOf(prefs.getBoolean("cfg_wellness_popups", true)) }
    var enableSwipeQr by remember { mutableStateOf(prefs.getBoolean("cfg_swipe_qr", true)) }
    var workHoursAutoPriority by remember { mutableStateOf(prefs.getBoolean("cfg_work_hours_priority", true)) }
    var ezraEnabled by remember { mutableStateOf(prefs.getBoolean("cfg_ezra_enabled", true)) }
    var ezraQuietHours by remember { mutableStateOf(prefs.getBoolean("cfg_ezra_quiet_hours", true)) }
    var ezraApiKey by remember { mutableStateOf(prefs.getString("cfg_ezra_api_key", "") ?: "") }
    var ezraProactiveMode by remember { mutableStateOf(prefs.getBoolean("cfg_ezra_proactive", true)) }
    var ezraTwoWayFollowUp by remember { mutableStateOf(prefs.getBoolean("cfg_ezra_followup", true)) }
    var showEzraCommandScreen by remember { mutableStateOf(false) }
    var ezraLastHeardText by remember { mutableStateOf("") }
    var ezraStatusText by remember { mutableStateOf("") }
    var ezraCoWorkerCard by remember { mutableStateOf<EzraCoWorkerCardData?>(null) }
    var ezraPendingYesAction by remember { mutableStateOf<String?>(null) }
    var ezraPendingSlotTaskTitle by remember { mutableStateOf<String?>(null) }
    var ezraPendingSlotTime by remember { mutableStateOf<String?>(null) }
    var ezraAutoListenTrigger by remember { mutableIntStateOf(0) }
    var isEzraSpeaking by remember { mutableStateOf(false) }
    var isEzraListening by remember { mutableStateOf(false) }
    var ezraRmsLevel by remember { mutableFloatStateOf(0f) }
    val recentUnlockTimestamps = remember { mutableStateListOf<Long>() }
    var lastDistractionNudgeMs by remember { mutableLongStateOf(0L) }
    var focusDurationMins by remember { mutableIntStateOf(prefs.getInt("cfg_focus_mins", 20)) }

    // Switchable Home View Mode: "TASKS" vs "TIMELINE"
    var homeViewMode by remember { mutableStateOf("TASKS") }

    // Always-Visible Floating App Search Bar State
    var isSearchExpanded by remember { mutableStateOf(false) }
    var quickAppSearchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            delay(140L)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    var currentJobId by remember { mutableStateOf(prefs.getString("current_job_id", null)) }
    val activeJobItem = remember(todos, currentJobId) {
        todos.find { it.id == currentJobId }
    }

    var showDrawer by remember { mutableStateOf(false) }
    var isSelectingCustomApp by remember { mutableStateOf(false) }
    var showCompletedModal by remember { mutableStateOf(false) }
    var showAnalyticsModal by remember { mutableStateOf(false) }
    var showControlCenterModal by remember { mutableStateOf(startInHub) }
    LaunchedEffect(hubTriggerCount) {
        if (hubTriggerCount > 0) {
            showControlCenterModal = true
        }
    }
    var showNewItemModal by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryHighImpact by remember { mutableStateOf(true) }
    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }

    val todayKey = remember { LocalDate.now().toString() }
    var isAppForeground by remember { mutableStateOf(true) }
    var savedWorkSecondsToday by remember {
        mutableLongStateOf(checkAndLoadTodayWorkSeconds(prefs, todayKey))
    }
    var isWorkTimerRunning by remember {
        mutableStateOf(prefs.getLong("work_timer_start_ms", 0L) > 0L)
    }
    var workTimerStartMs by remember {
        mutableLongStateOf(prefs.getLong("work_timer_start_ms", 0L))
    }
    var displayedWorkSeconds by remember { mutableLongStateOf(savedWorkSecondsToday) }

    // Battery-Safe Pulse Animation: Only runs 60fps when foregrounded & actively working/speaking
    val shouldAnimatePulse = isAppForeground && (isWorkTimerRunning || isEzraSpeaking || isEzraListening)
    val pulseAlpha: Float
    val pulseScale: Float
    if (shouldAnimatePulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "dot_pulse")
        val a by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        val s by infiniteTransition.animateFloat(
            initialValue = 1.12f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
        pulseAlpha = a
        pulseScale = s
    } else {
        pulseAlpha = 1f
        pulseScale = 1f
    }

    // Continuous Work Session Tracking & Random Pop-Up Trigger (> 20 Mins Continuous Only)
    var continuousWorkSeconds by remember { mutableLongStateOf(0L) }
    var nextRandomPopupAtSec by remember {
        mutableLongStateOf(20 * 60L + Random.nextLong(15, 180))
    }
    var activeWellnessPopup by remember { mutableStateOf<WellnessPopupData?>(null) }

    var focusedTask by remember { mutableStateOf<TodoItem?>(null) }
    var focusRemainingSeconds by remember { mutableIntStateOf(20 * 60) }

    // New Item Modal States
    var isCreatingEvent by remember { mutableStateOf(false) }
    var newTitleText by remember { mutableStateOf("") }
    var newEventStartTime by remember { mutableStateOf("12:10") }
    var newEventEndTime by remember { mutableStateOf("13:10") }
    var newIsDailyRepeat by remember { mutableStateOf(false) }
    var newReminderMode by remember { mutableStateOf("OFF") } // "OFF", "ALWAYS", "TIME"
    var newReminderTime by remember { mutableStateOf("11:00") }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var selectedPlannedIndex by remember { mutableIntStateOf(1) }

    // Edit Dialog States
    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var editTodoText by remember { mutableStateOf("") }
    var editTodoCategory by remember { mutableStateOf("") }
    var editTodoPlannedMins by remember { mutableIntStateOf(30) }
    var editTodoBlocker by remember { mutableStateOf("None") }
    var editTodoDailyRepeat by remember { mutableStateOf(false) }
    var editTodoReminderTime by remember { mutableStateOf("") }

    var editingEvent by remember { mutableStateOf<EventItem?>(null) }
    var editEventTitle by remember { mutableStateOf("") }
    var editEventStart by remember { mutableStateOf("") }
    var editEventEnd by remember { mutableStateOf("") }
    var editEventDailyRepeat by remember { mutableStateOf(false) }

    // Audio News Reader
    var isReadingNews by remember { mutableStateOf(false) }
    var newsLanguageIsTamil by remember { mutableStateOf(prefs.getBoolean("news_lang_tamil", false)) }
    var hasUnheardNews by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context, newsLanguageIsTamil) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = if (newsLanguageIsTamil) Locale("ta", "IN") else Locale.US
                val result = engine?.setLanguage(locale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.language = Locale.getDefault()
                }
                engine?.setSpeechRate(0.95f)
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == "NEWS_END") {
                            isReadingNews = false
                        } else if (utteranceId == "EZRA_END") {
                            isEzraSpeaking = false
                        } else if (utteranceId == "EZRA_FOLLOWUP") {
                            isEzraSpeaking = false
                            if (ezraTwoWayFollowUp && ezraPendingYesAction != null) {
                                ezraAutoListenTrigger += 1
                            }
                        }
                    }
                    override fun onError(utteranceId: String?) {
                        isReadingNews = false
                        isEzraSpeaking = false
                    }
                })
            }
        }
        ttsEngine = engine
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
        }
    }

    // Battery-Safe News Check: No 10-min background network loop; fetches on-demand when user taps Radio icon

    var currentDateTime by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(isAppForeground, isWorkTimerRunning, workTimerStartMs, savedWorkSecondsToday, focusedTask) {
        if (!isAppForeground) return@LaunchedEffect
        var tickCount = 0
        while (isAppForeground) {
            currentDateTime = LocalDateTime.now()
            val currentDay = LocalDate.now().toString()
            if (prefs.getString("work_date", "") != currentDay) {
                savedWorkSecondsToday = 0L
                prefs.edit()
                    .putString("work_date", currentDay)
                    .putLong("work_seconds_today", 0L)
                    .apply()
            }

            val activelyWorkingNow = isWorkTimerRunning || focusedTask != null

            if (isWorkTimerRunning && workTimerStartMs > 0L) {
                val elapsed = ((System.currentTimeMillis() - workTimerStartMs) / 1000L).coerceAtLeast(0L)
                displayedWorkSeconds = savedWorkSecondsToday + elapsed
                continuousWorkSeconds = elapsed
                // Persist to disk only once every 60 seconds instead of every second (prevents ANRs & battery drain)
                if (tickCount % 60 == 0) {
                    saveDailyWorkHistory(prefs, currentDay, displayedWorkSeconds)
                }
            } else if (focusedTask != null) {
                displayedWorkSeconds = savedWorkSecondsToday
                continuousWorkSeconds += 1L
            } else {
                displayedWorkSeconds = savedWorkSecondsToday
                continuousWorkSeconds = 0L
                nextRandomPopupAtSec = 20 * 60L + Random.nextLong(15, 180)
            }

            if (enableWellnessPopups && activelyWorkingNow &&
                continuousWorkSeconds >= (20 * 60L) &&
                continuousWorkSeconds >= nextRandomPopupAtSec &&
                activeWellnessPopup == null
            ) {
                val taskRef = focusedTask ?: activeJobItem ?: todos.firstOrNull()
                activeWellnessPopup = generateRandomWellnessPopup(
                    task = taskRef,
                    continuousMinutes = (continuousWorkSeconds / 60L).toInt()
                )
                nextRandomPopupAtSec = continuousWorkSeconds + Random.nextLong(8 * 60L, 18 * 60L)
            }

            tickCount += 1
            // Adaptive tick interval: 15s when idle (saves ~93% CPU wakeups), 1s only when actively timing/focusing
            delay(if (activelyWorkingNow) 1000L else 15_000L)
        }
    }

    // Automatic Daily Repeat Spawner (Runs on launch & whenever the calendar day rolls over)
    LaunchedEffect(currentDateTime.toLocalDate()) {
        val currentDayStr = LocalDate.now().toString()
        val lastRepeatDay = prefs.getString("last_daily_repeat_date", "") ?: ""
        if (lastRepeatDay != currentDayStr) {
            var updatedTodos = todos
            var todosChanged = false
            completedTodos.filter { it.isDailyRepeat }.distinctBy { "${it.text}|${it.category}" }.forEach { rep ->
                val alreadyActive = updatedTodos.any {
                    it.text.equals(rep.text, ignoreCase = true) && it.category.equals(rep.category, ignoreCase = true)
                }
                if (!alreadyActive) {
                    updatedTodos = listOf(
                        rep.copy(
                            id = UUID.randomUUID().toString(),
                            createdAtMs = System.currentTimeMillis(),
                            completedAtMs = 0L
                        )
                    ) + updatedTodos
                    todosChanged = true
                }
            }
            if (todosChanged) {
                todos = updatedTodos
                saveTodos(prefs, "saved_todos", todos)
            }

            var updatedEvents = events
            var eventsChanged = false
            completedEvents.filter { it.isDailyRepeat }.distinctBy { "${it.title}|${it.startTime}" }.forEach { repEv ->
                val alreadyActive = updatedEvents.any {
                    it.title.equals(repEv.title, ignoreCase = true) && it.startTime == repEv.startTime
                }
                if (!alreadyActive) {
                    updatedEvents = (updatedEvents + repEv.copy(
                        id = UUID.randomUUID().toString(),
                        isCompleted = false,
                        completedAtMs = 0L
                    )).sortedBy { parseTimeToMinutes(it.startTime) }
                    eventsChanged = true
                }
            }
            if (eventsChanged) {
                events = updatedEvents
                saveEvents(prefs, events, "saved_events_v2")
            }

            prefs.edit().putString("last_daily_repeat_date", currentDayStr).apply()
        }
    }

    LaunchedEffect(focusedTask) {
        val currentFocus = focusedTask
        if (currentFocus != null) {
            focusRemainingSeconds = 20 * 60
            runCatching { activity.startLockTask() }
            var secCounter = 0
            while (focusRemainingSeconds > 0 && focusedTask != null) {
                delay(1000L)
                focusRemainingSeconds -= 1
                savedWorkSecondsToday += 1L
                secCounter += 1
                if (secCounter % 30 == 0 || focusRemainingSeconds <= 0) {
                    val dayStr = LocalDate.now().toString()
                    prefs.edit().putLong("work_seconds_today", savedWorkSecondsToday).apply()
                    saveDailyWorkHistory(prefs, dayStr, savedWorkSecondsToday)
                }
            }
            if (focusRemainingSeconds <= 0) {
                runCatching { activity.stopLockTask() }
                focusedTask = null
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val reloadAllFromVault: () -> Unit = {
        scope.launch {
            val restored = withContext(Dispatchers.IO) {
                autoRestoreFromPublicBackup(context, prefs)
            }
            if (restored) {
                userCategories = loadUserCategories(prefs)
                todos = loadTodos(prefs, "saved_todos")
                completedTodos = loadTodos(prefs, "completed_todos")
                events = loadEvents(prefs, "saved_events_v2")
                completedEvents = loadEvents(prefs, "completed_events_v2")
                savedWorkSecondsToday = checkAndLoadTodayWorkSeconds(prefs, todayKey)
                displayedWorkSeconds = savedWorkSecondsToday
                showMusicPlayer = prefs.getBoolean("cfg_show_music", false)
                showChartsWidget = prefs.getBoolean("cfg_show_charts", true)
                enableWellnessPopups = prefs.getBoolean("cfg_wellness_popups", true)
                enableSwipeQr = prefs.getBoolean("cfg_swipe_qr", true)
                workHoursAutoPriority = prefs.getBoolean("cfg_work_hours_priority", true)
                ezraEnabled = prefs.getBoolean("cfg_ezra_enabled", true)
                ezraQuietHours = prefs.getBoolean("cfg_ezra_quiet_hours", true)
                ezraApiKey = prefs.getString("cfg_ezra_api_key", "") ?: ""
                ezraProactiveMode = prefs.getBoolean("cfg_ezra_proactive", true)
                ezraTwoWayFollowUp = prefs.getBoolean("cfg_ezra_followup", true)
                focusDurationMins = prefs.getInt("cfg_focus_mins", 20)
                newsLanguageIsTamil = prefs.getBoolean("news_lang_tamil", false)
            }
        }
    }

    var lastAppRefreshMs by remember { mutableLongStateOf(0L) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppForeground = true
                    currentDateTime = LocalDateTime.now()
                    // Instant in-memory sync from SharedPreferences so lists never appear blank
                    val latestCats = loadUserCategories(prefs)
                    val latestTodos = loadTodos(prefs, "saved_todos")
                    val latestDoneTodos = loadTodos(prefs, "completed_todos")
                    val latestEvents = loadEvents(prefs, "saved_events_v2")
                    val latestDoneEvents = loadEvents(prefs, "completed_events_v2")
                    if (latestCats != userCategories) userCategories = latestCats
                    if (latestTodos != todos) todos = latestTodos
                    if (latestDoneTodos != completedTodos) completedTodos = latestDoneTodos
                    if (latestEvents != events) events = latestEvents
                    if (latestDoneEvents != completedEvents) completedEvents = latestDoneEvents
                    val nowMs = System.currentTimeMillis()
                    if (ezraEnabled && ezraProactiveMode) {
                        // Track rolling 10-minute unlock/resume count for Micro-Distraction Catch
                        recentUnlockTimestamps.removeAll { nowMs - it > 10 * 60_000L }
                        recentUnlockTimestamps.add(nowMs)
                        val hourNow = LocalTime.now().hour
                        val minNow = LocalTime.now().minute
                        val todayHandoverKey = "ezra_handover_shown_${LocalDate.now()}"
                        val isAfterWork = (hourNow > 18) || (hourNow == 18 && minNow >= 30)

                        if (isAfterWork && !prefs.getBoolean(todayHandoverKey, false) && ezraCoWorkerCard == null) {
                            prefs.edit().putBoolean(todayHandoverKey, true).apply()
                            val doneTodayCount = latestDoneTodos.count {
                                it.completedAtMs >= LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            }
                            val h = displayedWorkSeconds / 3600
                            val m = (displayedWorkSeconds % 3600) / 60
                            ezraCoWorkerCard = EzraCoWorkerCardData(
                                header = "EZRA · SHIFT HANDOVER",
                                message = "Wrap-up: $doneTodayCount done today (${h}h ${m}m logged). ${latestTodos.size} left—roll them over and clock out?",
                                actions = listOf(
                                    EzraActionChip("↻ Roll Over & Clock Out", "HANDOVER"),
                                    EzraActionChip("▶ One Last 20m Sprint", "LOCK_TOP")
                                ),
                                followUpYesAction = "HANDOVER"
                            )
                        } else if (recentUnlockTimestamps.size >= 3 &&
                            latestTodos.isNotEmpty() &&
                            !isWorkTimerRunning &&
                            focusedTask == null &&
                            (nowMs - lastDistractionNudgeMs > 20 * 60_000L) &&
                            ezraCoWorkerCard == null
                        ) {
                            lastDistractionNudgeMs = nowMs
                            val topT = latestTodos.first()
                            ezraCoWorkerCard = EzraCoWorkerCardData(
                                header = "EZRA · MOMENTUM CHECK",
                                message = "Quick check—scrolling or working? Lock in 20m on \"${topT.text}\"?",
                                actions = listOf(
                                    EzraActionChip("▶ Lock In 20m", "LOCK_TOP"),
                                    EzraActionChip("⏱ Start Timer", "START_TIMER")
                                ),
                                followUpYesAction = "LOCK_TOP"
                            )
                        }
                    }
                    if (nowMs - lastAppRefreshMs > 30_000L) {
                        lastAppRefreshMs = nowMs
                        scope.launch(Dispatchers.IO) {
                            val updatedApps = loadAllProfileApps(context)
                            withContext(Dispatchers.Main) {
                                installedApps = updatedApps
                            }
                        }
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isAppForeground = false
                    if (isWorkTimerRunning && workTimerStartMs > 0L) {
                        val elapsed = ((System.currentTimeMillis() - workTimerStartMs) / 1000L).coerceAtLeast(0L)
                        saveDailyWorkHistory(prefs, LocalDate.now().toString(), savedWorkSecondsToday + elapsed)
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                reloadAllFromVault()
            }
        }
        val filter = IntentFilter("com.example.minimallauncher.ACTION_HUB_UPDATED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // Auto-Restore from surviving Documents/MinimalLauncherBackup/launcher_backup.json on fresh reinstall
    LaunchedEffect(Unit) {
        if (!prefs.getBoolean("initial_restore_checked", false)) {
            val restored = withContext(Dispatchers.IO) {
                autoRestoreFromPublicBackup(context, prefs)
            }
            if (restored) {
                userCategories = loadUserCategories(prefs)
                todos = loadTodos(prefs, "saved_todos")
                completedTodos = loadTodos(prefs, "completed_todos")
                events = loadEvents(prefs, "saved_events_v2")
                completedEvents = loadEvents(prefs, "completed_events_v2")
                savedWorkSecondsToday = checkAndLoadTodayWorkSeconds(prefs, todayKey)
                displayedWorkSeconds = savedWorkSecondsToday
                android.widget.Toast.makeText(context, "Restored tasks, events & analytics from local backup", android.widget.Toast.LENGTH_SHORT).show()
            }
            prefs.edit().putBoolean("initial_restore_checked", true).apply()
        }
    }

    // Load BOTH Personal & Work Profile Apps via LauncherApps
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            installedApps = loadAllProfileApps(context)
        }
    }

    BackHandler(enabled = true) {
        when {
            activeWellnessPopup != null -> activeWellnessPopup = null
            ezraCoWorkerCard != null -> {
                ezraCoWorkerCard = null
                ezraPendingYesAction = null
            }
            focusedTask != null -> { }
            isSearchExpanded || quickAppSearchQuery.isNotEmpty() -> {
                isSearchExpanded = false
                quickAppSearchQuery = ""
            }
            showNewItemModal -> showNewItemModal = false
            showEzraCommandScreen -> {
                runCatching { speechRecognizer?.stopListening() }
                ttsEngine?.stop()
                isEzraListening = false
                isEzraSpeaking = false
                showEzraCommandScreen = false
            }
            showControlCenterModal -> showControlCenterModal = false
            showAnalyticsModal -> showAnalyticsModal = false
            showCompletedModal -> showCompletedModal = false
            showDrawer -> {
                showDrawer = false
                isSelectingCustomApp = false
            }
        }
    }

    val toggleWorkTimer: (Boolean?) -> Unit = { forceState ->
        val targetRun = forceState ?: !isWorkTimerRunning
        if (!targetRun && isWorkTimerRunning) {
            val elapsed = ((System.currentTimeMillis() - workTimerStartMs) / 1000L).coerceAtLeast(0L)
            savedWorkSecondsToday += elapsed
            isWorkTimerRunning = false
            workTimerStartMs = 0L
            continuousWorkSeconds = 0L
            val dayStr = LocalDate.now().toString()
            prefs.edit()
                .putLong("work_seconds_today", savedWorkSecondsToday)
                .putLong("work_timer_start_ms", 0L)
                .apply()
            saveDailyWorkHistory(prefs, dayStr, savedWorkSecondsToday)
        } else if (targetRun && !isWorkTimerRunning) {
            val nowMs = System.currentTimeMillis()
            workTimerStartMs = nowMs
            isWorkTimerRunning = true
            continuousWorkSeconds = 0L
            nextRandomPopupAtSec = 20 * 60L + Random.nextLong(15, 180)
            if (currentJobId == null && todos.isNotEmpty()) {
                currentJobId = todos.first().id
                prefs.edit().putString("current_job_id", currentJobId).apply()
            }
            prefs.edit().putLong("work_timer_start_ms", nowMs).apply()
        }
    }

    val completeAndArchiveTask: (TodoItem) -> Unit = { item ->
        val archived = item.copy(completedAtMs = System.currentTimeMillis())
        todos = todos.filter { it.id != item.id }
        completedTodos = listOf(archived) + completedTodos
        if (currentJobId == item.id) {
            val nextJob = todos.firstOrNull()?.id
            currentJobId = nextJob
            prefs.edit().putString("current_job_id", nextJob).apply()
            if (nextJob == null && isWorkTimerRunning) {
                toggleWorkTimer(false)
            }
        }
        saveTodos(prefs, "saved_todos", todos)
        saveTodos(prefs, "completed_todos", completedTodos)
        incrementDailyStat(prefs, "completed_count_${LocalDate.now()}")
    }
    // Helper to record Category-to-App pairing when user opens an app while working on a task
    val launchAppWithEzraMemory: (AppInfo) -> Unit = { app ->
        if (isWorkTimerRunning && activeJobItem != null) {
            saveCategoryAppPairing(prefs, activeJobItem.category, app)
        }
        launchAppInfo(context, app)
    }

    val speakAsEzraWithFollowUp: (String, String?) -> Unit = { message, followUpYesActionId ->
        ezraStatusText = message
        ezraPendingYesAction = followUpYesActionId
        val hour = LocalTime.now().hour
        val inQuietHours = ezraQuietHours && (hour >= 22 || hour < 7)
        val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val isSilentMode = audioMgr != null && audioMgr.ringerMode != AudioManager.RINGER_MODE_NORMAL
        if (!inQuietHours && !isSilentMode && ttsEngine != null) {
            isReadingNews = false
            isEzraSpeaking = true
            val ukResult = ttsEngine?.setLanguage(Locale.UK)
            if (ukResult == TextToSpeech.LANG_MISSING_DATA || ukResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsEngine?.setLanguage(Locale.US)
            }
            ttsEngine?.setPitch(0.92f)
            ttsEngine?.setSpeechRate(0.96f)
            val uttId = if (followUpYesActionId != null && ezraTwoWayFollowUp) "EZRA_FOLLOWUP" else "EZRA_END"
            ttsEngine?.speak(message, TextToSpeech.QUEUE_FLUSH, null, uttId)
        }
    }

    val speakAsEzra: (String) -> Unit = { message ->
        speakAsEzraWithFollowUp(message, null)
    }

    // Co-Worker Helper: Ripple-Shift remaining timeline events by +30m
    val pushTimelineByMinutes: (Int) -> Int = { shiftMins ->
        val nowMins = LocalTime.now().hour * 60 + LocalTime.now().minute
        var shiftedCount = 0
        val updated = events.map { ev ->
            val sMins = parseTimeToMinutes(ev.startTime)
            if (sMins >= nowMins - 30) {
                shiftedCount += 1
                val newStart = formatMinutesTo24h(sMins + shiftMins)
                val newEnd = if (ev.endTime.isNotBlank()) formatMinutesTo24h(parseTimeToMinutes(ev.endTime) + shiftMins) else ""
                ev.copy(startTime = newStart, endTime = newEnd)
            } else ev
        }.sortedBy { parseTimeToMinutes(it.startTime) }
        if (shiftedCount > 0) {
            events = updated
            saveEvents(prefs, events, "saved_events_v2")
        }
        shiftedCount
    }

    // Co-Worker Helper: Smart Free-Time Matching (Find next open gap and fit a pending task)
    val slotBestTaskIntoNextGap: () -> String = {
        val nowMins = LocalTime.now().hour * 60 + LocalTime.now().minute
        val gap = findNextFreeTimeGap(events, nowMins)
        val fittingTask = todos.find { it.plannedMinutes <= gap.second } ?: todos.firstOrNull()
        if (fittingTask != null) {
            val slotStart = formatMinutesTo24h(gap.first)
            val slotEnd = formatMinutesTo24h(gap.first + fittingTask.plannedMinutes)
            val newEv = EventItem(title = fittingTask.text, startTime = slotStart, endTime = slotEnd)
            events = (events + newEv).sortedBy { parseTimeToMinutes(it.startTime) }
            saveEvents(prefs, events, "saved_events_v2")
            homeViewMode = "TIMELINE"
            "Slotted ${fittingTask.text} from $slotStart to $slotEnd."
        } else {
            "No pending tasks left to slot into your timeline."
        }
    }

    // Co-Worker Helper: Energy-Aware Recommended Task (Peak -> High-Impact; Slump -> Quick Admin)
    val pickEnergyAwareTask: () -> Pair<TodoItem?, String> = {
        val (peakH, slumpH) = detectPeakAndSlumpHours(completedTodos)
        val curH = LocalTime.now().hour
        val highImpactSet = userCategories.filter { it.isHighImpact }.map { it.name.lowercase(Locale.ENGLISH) }.toSet()
        val isSlump = (curH in slumpH..(slumpH + 1)) || (curH in 14..15)
        val isPeak = (curH in peakH..(peakH + 2)) || (curH in 9..11)
        when {
            todos.isEmpty() -> null to "CLEAR"
            isSlump -> {
                val quickAdmin = todos.find { it.plannedMinutes <= 30 && !highImpactSet.contains(it.category.lowercase(Locale.ENGLISH)) }
                    ?: todos.minByOrNull { it.plannedMinutes }
                quickAdmin to "SLUMP"
            }
            isPeak -> {
                val hiTask = todos.find { highImpactSet.contains(it.category.lowercase(Locale.ENGLISH)) }
                    ?: todos.first()
                hiTask to "PEAK"
            }
            else -> todos.first() to "NORMAL"
        }
    }

    // Execute any Co-Worker Action Chip or Two-Way Voice "Yes" confirmation
    val executeEzraCoWorkerAction: (String) -> Unit = { actionId ->
        ezraCoWorkerCard = null
        ezraPendingYesAction = null
        when (actionId) {
            "LOCK_TOP" -> {
                val target = pickEnergyAwareTask().first ?: todos.firstOrNull()
                if (target != null) {
                    currentJobId = target.id
                    prefs.edit().putString("current_job_id", target.id).apply()
                    focusedTask = target
                    speakAsEzra("Locking in 20 minutes on ${target.text}. Distractions off.")
                } else {
                    speakAsEzra("Your task list is empty right now.")
                }
            }
            "START_TIMER" -> {
                val target = pickEnergyAwareTask().first ?: todos.firstOrNull()
                if (target != null) {
                    currentJobId = target.id
                    prefs.edit().putString("current_job_id", target.id).apply()
                }
                toggleWorkTimer(true)
                speakAsEzra("Timer started${if (target != null) " on ${target.text}" else ""}. Let's roll.")
            }
            "SLOT_GAP" -> {
                val msg = slotBestTaskIntoNextGap()
                speakAsEzra(msg)
            }
            "SLOT_PENDING_TASK" -> {
                val title = ezraPendingSlotTaskTitle
                val timeStr = ezraPendingSlotTime
                ezraPendingSlotTaskTitle = null
                ezraPendingSlotTime = null
                if (!title.isNullOrBlank()) {
                    val startMins = if (!timeStr.isNullOrBlank()) (parseTimeToMinutes(timeStr) - 30).coerceAtLeast(0) else (LocalTime.now().hour * 60 + LocalTime.now().minute + 10)
                    val ev = EventItem(title = title, startTime = formatMinutesTo24h(startMins), endTime = formatMinutesTo24h(startMins + 30))
                    events = (events + ev).sortedBy { parseTimeToMinutes(it.startTime) }
                    saveEvents(prefs, events, "saved_events_v2")
                    homeViewMode = "TIMELINE"
                    speakAsEzra("Blocked 30 minutes for $title at ${ev.startTime}.")
                }
            }
            "PUSH_DAY" -> {
                val count = pushTimelineByMinutes(30)
                if (count > 0) {
                    homeViewMode = "TIMELINE"
                    speakAsEzra("Pushed $count upcoming timeline ${if (count == 1) "event" else "events"} forward by 30 minutes.")
                } else {
                    speakAsEzra("No upcoming events left to shift today.")
                }
            }
            "SPLIT_STALE" -> {
                val nowMs = System.currentTimeMillis()
                val stale = todos.firstOrNull { (nowMs - it.createdAtMs) >= 3L * 24 * 3600 * 1000 } ?: todos.firstOrNull()
                if (stale != null) {
                    todos = todos.map {
                        if (it.id == stale.id) it.copy(plannedMinutes = 20, createdAtMs = nowMs) else it
                    }
                    saveTodos(prefs, "saved_todos", todos)
                    currentJobId = stale.id
                    prefs.edit().putString("current_job_id", stale.id).apply()
                    toggleWorkTimer(true)
                    speakAsEzra("Trimmed ${stale.text} to a quick 20-minute first step and started the clock.")
                }
            }
            "HANDOVER" -> {
                if (isWorkTimerRunning) toggleWorkTimer(false)
                val nowMs = System.currentTimeMillis()
                if (todos.isNotEmpty()) {
                    todos = todos.map { it.copy(createdAtMs = nowMs) }
                    saveTodos(prefs, "saved_todos", todos)
                }
                val h = displayedWorkSeconds / 3600
                val m = (displayedWorkSeconds % 3600) / 60
                speakAsEzra("Shift handover complete. Logged ${h}h ${m}m today and rolled ${todos.size} items cleanly to tomorrow. Rest well!")
            }
            "OPEN_PAIRED_APP" -> {
                val targetCat = (activeJobItem ?: pickEnergyAwareTask().first)?.category
                val pairedKey = if (targetCat != null) loadCategoryAppPairing(prefs, targetCat) else null
                val appMatch = if (pairedKey != null) installedApps.find { it.uniqueKey == pairedKey } else null
                if (appMatch != null) {
                    speakAsEzra("Opening your paired app, ${appMatch.label}.")
                    launchAppInfo(context, appMatch)
                } else {
                    speakAsEzra("No paired app learned for $targetCat yet. Open any app while working and I'll remember it.")
                }
            }
        }
    }

    // Smart Co-Worker Standup Card (Triggered on Long-Press of Ezra instead of a generic welcome)
    val runEzraDailyBriefing: () -> Unit = {
        val hour = LocalTime.now().hour
        val minNow = LocalTime.now().minute
        val nowMins = hour * 60 + minNow
        val nowMs = System.currentTimeMillis()

        val (recommendedTask, energyMode) = pickEnergyAwareTask()
        val staleTask = todos.firstOrNull { (nowMs - it.createdAtMs) >= 3L * 24 * 3600 * 1000 }
        val overdueEvent = events.firstOrNull {
            val endM = if (it.endTime.isNotBlank()) parseTimeToMinutes(it.endTime) else parseTimeToMinutes(it.startTime) + 30
            nowMins > endM + 10
        }
        val nextGap = findNextFreeTimeGap(events, nowMins)
        val pairedAppKey = recommendedTask?.let { loadCategoryAppPairing(prefs, it.category) }
        val pairedApp = pairedAppKey?.let { key -> installedApps.find { it.uniqueKey == key } }

        val chips = mutableListOf<EzraActionChip>()
        val header: String
        val msg: String
        val yesAction: String?

        when {
            hour >= 18 && minNow >= 30 -> {
                val doneToday = completedTodos.count {
                    it.completedAtMs >= LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                val h = displayedWorkSeconds / 3600
                val m = (displayedWorkSeconds % 3600) / 60
                header = "EZRA · SHIFT HANDOVER"
                msg = "Done: $doneToday tasks (${h}h ${m}m). ${todos.size} remaining—want me to roll them over and clock out?"
                chips.add(EzraActionChip("↻ Roll Over & Clock Out", "HANDOVER"))
                if (recommendedTask != null) chips.add(EzraActionChip("▶ 20m Sprint", "LOCK_TOP"))
                yesAction = "HANDOVER"
            }
            staleTask != null -> {
                val daysOld = ((nowMs - staleTask.createdAtMs) / (1000L * 60 * 60 * 24)).toInt()
                header = "EZRA · STALE TASK INTERVENTION"
                msg = "\"${staleTask.text}\" has sat for ${daysOld}d. Split it into a quick 20-minute first step right now?"
                chips.add(EzraActionChip("✂ Split 20m Step", "SPLIT_STALE"))
                chips.add(EzraActionChip("▶ Lock In 20m", "LOCK_TOP"))
                if (events.isNotEmpty()) chips.add(EzraActionChip("⏱ Push Day +30m", "PUSH_DAY"))
                yesAction = "SPLIT_STALE"
            }
            overdueEvent != null -> {
                header = "EZRA · TIMELINE RECOVERY"
                msg = "Running behind \"${overdueEvent.title}\". Want me to push your remaining timeline forward by 30 minutes?"
                chips.add(EzraActionChip("⏱ Push Day +30m", "PUSH_DAY"))
                if (recommendedTask != null) chips.add(EzraActionChip("▶ Lock In 20m", "LOCK_TOP"))
                yesAction = "PUSH_DAY"
            }
            recommendedTask != null -> {
                header = when (energyMode) {
                    "PEAK" -> "EZRA · PEAK FOCUS WINDOW"
                    "SLUMP" -> "EZRA · QUICK WIN ROUTING"
                    else -> "EZRA · CO-WORKER STANDUP"
                }
                val gapStr = formatMinutesTo24h(nextGap.first)
                msg = when (energyMode) {
                    "PEAK" -> "Peak focus window! Jump on high-impact \"${recommendedTask.text}\" (${recommendedTask.plannedMinutes}m)?"
                    "SLUMP" -> "Afternoon dip—keep momentum with a quick win: \"${recommendedTask.text}\" (${recommendedTask.plannedMinutes}m)?"
                    else -> "Next open slot is $gapStr (${nextGap.second}m). Knock out \"${recommendedTask.text}\" now?"
                }
                chips.add(EzraActionChip("▶ Lock In 20m", "LOCK_TOP"))
                chips.add(EzraActionChip("📅 Slot at $gapStr", "SLOT_GAP"))
                if (pairedApp != null) {
                    chips.add(EzraActionChip("↗ ${pairedApp.label.take(10)}", "OPEN_PAIRED_APP"))
                } else if (events.isNotEmpty()) {
                    chips.add(EzraActionChip("⏱ Push +30m", "PUSH_DAY"))
                }
                yesAction = "LOCK_TOP"
            }
            else -> {
                header = "EZRA · ALL CLEAR"
                msg = "Your task list is completely clear! Tap Ezra to add something by voice, or enjoy the breathing room."
                yesAction = null
            }
        }

        ezraCoWorkerCard = EzraCoWorkerCardData(
            header = header,
            message = msg,
            actions = chips,
            followUpYesAction = yesAction
        )
        speakAsEzraWithFollowUp(msg, yesAction)
    }

    val handleEzraVoiceCommand: (String) -> Unit = { spoken ->
        if (spoken.isNotBlank()) {
            val lower = spoken.lowercase(Locale.ENGLISH).trim()
            val isYes = lower in listOf("yes", "yeah", "yep", "sure", "do it", "okay", "ok", "go ahead", "start", "yes please")
            val isNo = lower in listOf("no", "nope", "later", "cancel", "not now", "skip", "never mind")

            when {
                isYes && ezraPendingYesAction != null -> {
                    executeEzraCoWorkerAction(ezraPendingYesAction!!)
                }
                isNo && ezraPendingYesAction != null -> {
                    ezraPendingYesAction = null
                    ezraCoWorkerCard = null
                    speakAsEzra("No problem, I'll hold off.")
                }
                lower.contains("push day") || lower.contains("push schedule") || lower.contains("push timeline") || lower.contains("delay schedule") -> {
                    executeEzraCoWorkerAction("PUSH_DAY")
                }
                lower.contains("slot a task") || lower.contains("fill free time") || lower.contains("fill my gap") || lower.contains("what fits") -> {
                    executeEzraCoWorkerAction("SLOT_GAP")
                }
                lower.contains("handover") || lower.contains("wrap up") || lower.contains("clock out") || lower.contains("end my day") -> {
                    executeEzraCoWorkerAction("HANDOVER")
                }
                lower.contains("split stale") || lower.contains("first step") -> {
                    executeEzraCoWorkerAction("SPLIT_STALE")
                }
                lower.startsWith("i need to ") || lower.startsWith("i have to ") || lower.startsWith("need to ") -> {
                    // Zero-Touch Natural Voice Triage: "I need to finish the draft by 4:00"
                    val timeMatch = Regex("(?:by|at)\\s+(\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?)", RegexOption.IGNORE_CASE).find(spoken)
                    val parsedTime = timeMatch?.groupValues?.get(1)?.let { normalizeSpokenTimeTo24h(it) } ?: ""
                    val title = spoken
                        .replace(Regex("^(i\\s+)?(need|have)\\s+to\\s+", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("(?:by|at)\\s+\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (title.isNotBlank()) {
                        val cat = userCategories.find { title.contains(it.name, ignoreCase = true) }?.name
                            ?: userCategories.firstOrNull()?.name ?: "General"
                        val newItem = TodoItem(
                            text = title,
                            category = cat,
                            plannedMinutes = 30,
                            reminderTime = parsedTime.ifBlank { "ALWAYS" }
                        )
                        todos = listOf(newItem) + todos
                        saveTodos(prefs, "saved_todos", todos)
                        incrementDailyStat(prefs, "added_count_${LocalDate.now()}")
                        ezraPendingSlotTaskTitle = title
                        ezraPendingSlotTime = parsedTime
                        val reply = if (parsedTime.isNotBlank()) {
                            "Got it—added \"$title\" with a $parsedTime reminder. Want me to block 30 minutes on your timeline?"
                        } else {
                            "Added \"$title\" to your list. Want me to slot 30 minutes for it on your timeline?"
                        }
                        ezraCoWorkerCard = EzraCoWorkerCardData(
                            header = "EZRA · VOICE TRIAGE",
                            message = reply,
                            actions = listOf(
                                EzraActionChip("📅 Block 30m", "SLOT_PENDING_TASK"),
                                EzraActionChip("▶ Start Now", "START_TIMER")
                            ),
                            followUpYesAction = "SLOT_PENDING_TASK"
                        )
                        speakAsEzraWithFollowUp(reply, "SLOT_PENDING_TASK")
                    }
                }
                lower.startsWith("add daily task") || lower.startsWith("daily task") -> {
                    val rawTitle = spoken.replace(Regex("^(add )?daily task\\s*", RegexOption.IGNORE_CASE), "").trim()
                    if (rawTitle.isNotBlank()) {
                        val cat = userCategories.firstOrNull()?.name ?: "General"
                        val newItem = TodoItem(text = rawTitle, category = cat, plannedMinutes = 30, isDailyRepeat = true)
                        todos = listOf(newItem) + todos
                        saveTodos(prefs, "saved_todos", todos)
                        incrementDailyStat(prefs, "added_count_${LocalDate.now()}")
                        speakAsEzra(listOf(
                            "Got it! I'll keep $rawTitle on your daily list from now on.",
                            "Done—$rawTitle is set to repeat every day.",
                            "Added $rawTitle as a daily habit. I'll remind you."
                        ).random())
                    }
                }
                lower.startsWith("add task") || lower.startsWith("new task") || lower.startsWith("create task") -> {
                    var body = spoken.replace(Regex("^(add|new|create)\\s+task\\s*", RegexOption.IGNORE_CASE), "").trim()
                    var mins = 30
                    val minMatch = Regex("(\\d+)\\s*(min|minute|minutes)").find(body.lowercase(Locale.ENGLISH))
                    if (minMatch != null) {
                        mins = minMatch.groupValues[1].toIntOrNull()?.coerceIn(10, 180) ?: 30
                        body = body.replace(minMatch.value, "", ignoreCase = true).trim()
                    }
                    val matchedCat = userCategories.find { body.contains(it.name, ignoreCase = true) }?.name
                        ?: userCategories.firstOrNull()?.name ?: "General"
                    if (body.isNotBlank()) {
                        val newItem = TodoItem(text = body, category = matchedCat, plannedMinutes = mins)
                        todos = listOf(newItem) + todos
                        if (currentJobId == null) {
                            currentJobId = newItem.id
                            prefs.edit().putString("current_job_id", newItem.id).apply()
                        }
                        saveTodos(prefs, "saved_todos", todos)
                        incrementDailyStat(prefs, "added_count_${LocalDate.now()}")
                        speakAsEzra(listOf(
                            "Got it, put $body on your list.",
                            "All set—$body is added under $matchedCat.",
                            "On it. $body is queued up for $mins minutes."
                        ).random())
                    }
                }
                lower.startsWith("remind me") -> {
                    val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(spoken)
                    val remTime = timeMatch?.groupValues?.get(1) ?: "ALWAYS"
                    val title = spoken
                        .replace(Regex("^remind me( to| at)?\\s*", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("at\\s+\\d{1,2}:\\d{2}", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("^to\\s+", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (title.isNotBlank()) {
                        val cat = userCategories.firstOrNull()?.name ?: "General"
                        val newItem = TodoItem(text = title, category = cat, plannedMinutes = 30, reminderTime = remTime)
                        todos = listOf(newItem) + todos
                        saveTodos(prefs, "saved_todos", todos)
                        speakAsEzra("No worries, I'll bug you about $title so you don't forget.")
                    }
                }
                lower.startsWith("schedule") || lower.startsWith("add event") -> {
                    val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(spoken)
                    val startTime = timeMatch?.groupValues?.get(1) ?: "14:00"
                    val title = spoken
                        .replace(Regex("^(schedule|add event)\\s*", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("at\\s+\\d{1,2}:\\d{2}", RegexOption.IGNORE_CASE), "")
                        .trim()
                    if (title.isNotBlank()) {
                        val ev = EventItem(title = title, startTime = startTime)
                        events = (events + ev).sortedBy { parseTimeToMinutes(it.startTime) }
                        saveEvents(prefs, events, "saved_events_v2")
                        homeViewMode = "TIMELINE"
                        speakAsEzra("Locked in $title for $startTime on your timeline.")
                    }
                }
                lower.startsWith("complete ") || lower.startsWith("finish ") || lower.startsWith("done with ") -> {
                    val query = spoken.replace(Regex("^(complete|finish|done with)\\s+", RegexOption.IGNORE_CASE), "").trim()
                    val match = todos.find { it.text.contains(query, ignoreCase = true) }
                    if (match != null) {
                        completeAndArchiveTask(match)
                        speakAsEzra(listOf(
                            "Nice! Checked off ${match.text}. One less thing to worry about.",
                            "Boom, ${match.text} is done. Good momentum!",
                            "Archived ${match.text}. Keep it rolling."
                        ).random())
                    } else {
                        speakAsEzra("Hmm, I couldn't spot $query on your active list.")
                    }
                }
                lower.contains("start timer") || lower.contains("begin work") || lower.contains("let's work") -> {
                    toggleWorkTimer(true)
                    speakAsEzra(listOf("Timer's rolling. Let's get into flow.", "Clock is running—I've got your back.", "Started! Let's knock some things out.").random())
                }
                lower.contains("stop timer") || lower.contains("pause timer") || lower.contains("take a break") -> {
                    toggleWorkTimer(false)
                    speakAsEzra(listOf("Paused the timer. Grab some water and stretch.", "Timer's off. Take a quick breather.", "All paused. Rest up for a minute.").random())
                }
                lower.contains("start focus") || lower.contains("focus mode") || lower.contains("lock in") -> {
                    executeEzraCoWorkerAction("LOCK_TOP")
                }
                lower.startsWith("open ") -> {
                    val target = spoken.removePrefix("open ").removePrefix("Open ").trim()
                    val wantWork = target.contains("work", ignoreCase = true)
                    val cleanName = target.replace("work", "", ignoreCase = true).replace("personal", "", ignoreCase = true).trim()
                    val appMatch = installedApps.find {
                        it.label.contains(cleanName, ignoreCase = true) && (!wantWork || it.isWorkProfile)
                    } ?: installedApps.find { it.label.contains(cleanName, ignoreCase = true) }
                    if (appMatch != null) {
                        speakAsEzra("Opening ${appMatch.label}.")
                        launchAppWithEzraMemory(appMatch)
                    } else {
                        speakAsEzra("I couldn't find $cleanName on your phone.")
                    }
                }
                lower.contains("briefing") || lower.contains("standup") || lower.contains("status") || lower.contains("pending") || lower.contains("how am i doing") -> {
                    runEzraDailyBriefing()
                }
                lower.contains("timeline") || lower.contains("schedule") -> {
                    if (events.isEmpty()) {
                        speakAsEzra("Your timeline is wide open today. Great time for deep work.")
                    } else {
                        val summary = events.take(3).joinToString(", then ") { "${it.title} at ${it.startTime}" }
                        speakAsEzra("Here's what's lined up: $summary.")
                    }
                }
                else -> {
                    if (ezraApiKey.isNotBlank()) {
                        ezraStatusText = "Thinking..."
                        scope.launch {
                            val topTask = todos.firstOrNull()?.text ?: "none"
                            val nextEv = events.sortedBy { parseTimeToMinutes(it.startTime) }.firstOrNull()?.let { "${it.title} at ${it.startTime}" } ?: "none"
                            val contextSummary = "Pending tasks: ${todos.size} (top: $topTask). Completed today: ${completedTodos.size}. Next event: $nextEv. Worked minutes today: ${displayedWorkSeconds / 60}."
                            val aiReply = askEzraGemini(ezraApiKey, spoken, contextSummary)
                            if (!aiReply.isNullOrBlank()) {
                                speakAsEzra(aiReply)
                            } else {
                                speakAsEzra(generateCasualEzraReply(lower, todos, events, displayedWorkSeconds))
                            }
                        }
                    } else {
                        speakAsEzra(generateCasualEzraReply(lower, todos, events, displayedWorkSeconds))
                    }
                }
            }
        }
    }

    // Lazy Headless SpeechRecognizer (Created only on first Ezra tap to prevent startup/resume freezes)
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isEzraListening = true
                ezraLastHeardText = ""
                ezraStatusText = "Listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                ezraRmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isEzraListening = false
                ezraRmsLevel = 0f
            }
            override fun onError(error: Int) {
                isEzraListening = false
                ezraRmsLevel = 0f
                if (error != SpeechRecognizer.ERROR_CLIENT) {
                    ezraStatusText = "Didn't catch that. Tap Ezra to try again."
                }
            }
            override fun onResults(results: Bundle?) {
                isEzraListening = false
                ezraRmsLevel = 0f
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                if (!spoken.isNullOrBlank()) {
                    ezraLastHeardText = spoken
                    handleEzraVoiceCommand(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    ezraLastHeardText = partial
                    ezraStatusText = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
        }
    }

    val startHeadlessEzraListening: () -> Unit = {
        if (isEzraListening) {
            runCatching { speechRecognizer?.stopListening() }
            isEzraListening = false
            ezraRmsLevel = 0f
        } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
            if (speechRecognizer == null) {
                speechRecognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
            }
            val sr = speechRecognizer
            if (sr != null) {
                ttsEngine?.stop()
                isEzraSpeaking = false
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                runCatching {
                    sr.startListening(intent)
                }.onFailure {
                    runEzraDailyBriefing()
                }
            } else {
                runEzraDailyBriefing()
            }
        } else {
            runEzraDailyBriefing()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startHeadlessEzraListening()
        } else {
            ezraStatusText = "Microphone permission needed for Ezra."
        }
    }

    val triggerEzraMic: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startHeadlessEzraListening()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(ezraAutoListenTrigger) {
        if (ezraAutoListenTrigger > 0 && isAppForeground && ezraTwoWayFollowUp && ezraPendingYesAction != null) {
            delay(280L)
            triggerEzraMic()
        }
    }


    val activeScreenState = when {
        focusedTask != null -> "FOCUS"
        showEzraCommandScreen -> "EZRA_COMMAND"
        showControlCenterModal -> "CONTROL_CENTER"
        showAnalyticsModal -> "ANALYTICS"
        showCompletedModal -> "COMPLETED"
        showDrawer -> "DRAWER"
        else -> "HOME"
    }

    AnimatedContent(
        targetState = activeScreenState,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            "FOCUS" -> {
                if (focusedTask != null) {
                    FocusLockScreen(
                        task = focusedTask!!,
                        remainingSeconds = focusRemainingSeconds,
                        pulseAlpha = pulseAlpha,
                        onMarkCompleted = {
                            val target = focusedTask!!
                            completeAndArchiveTask(target)
                            runCatching { activity.stopLockTask() }
                            focusedTask = null
                        }
                    )
                }
            }
            "EZRA_COMMAND" -> {
                EzraCommandScreen(
                    isListening = isEzraListening,
                    isSpeaking = isEzraSpeaking,
                    rmsLevel = ezraRmsLevel,
                    pulseScale = pulseScale,
                    lastHeardText = ezraLastHeardText,
                    ezraReplyText = ezraStatusText,
                    coWorkerCard = ezraCoWorkerCard,
                    onToggleMic = { triggerEzraMic() },
                    onRunCommand = { cmd ->
                        ezraLastHeardText = cmd
                        handleEzraVoiceCommand(cmd)
                    },
                    onExecuteActionChip = { actionId ->
                        executeEzraCoWorkerAction(actionId)
                        if (actionId == "LOCK_TOP" || actionId == "OPEN_PAIRED_APP") {
                            showEzraCommandScreen = false
                        }
                    },
                    onClose = {
                        runCatching { speechRecognizer?.stopListening() }
                        ttsEngine?.stop()
                        isEzraListening = false
                        isEzraSpeaking = false
                        showEzraCommandScreen = false
                    }
                )
            }
            "CONTROL_CENTER" -> {
                ControlCenterAndBackupScreen(
                    context = context,
                    activity = activity,
                    prefs = prefs,
                    userCategories = userCategories,
                    workHoursAutoPriority = workHoursAutoPriority,
                    showChartsWidget = showChartsWidget,
                    enableWellnessPopups = enableWellnessPopups,
                    enableSwipeQr = enableSwipeQr,
                    ezraEnabled = ezraEnabled,
                    ezraQuietHours = ezraQuietHours,
                    ezraProactiveMode = ezraProactiveMode,
                    ezraTwoWayFollowUp = ezraTwoWayFollowUp,
                    ezraApiKey = ezraApiKey,
                    onToggleEzraProactive = { enabled ->
                        ezraProactiveMode = enabled
                        prefs.edit().putBoolean("cfg_ezra_proactive", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleEzraFollowUp = { enabled ->
                        ezraTwoWayFollowUp = enabled
                        prefs.edit().putBoolean("cfg_ezra_followup", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onSaveEzraApiKey = { key ->
                        ezraApiKey = key.trim()
                        prefs.edit().putString("cfg_ezra_api_key", key.trim()).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleEzraEnabled = { enabled ->
                        ezraEnabled = enabled
                        prefs.edit().putBoolean("cfg_ezra_enabled", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleEzraQuietHours = { enabled ->
                        ezraQuietHours = enabled
                        prefs.edit().putBoolean("cfg_ezra_quiet_hours", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleWorkHoursPriority = { enabled ->
                        workHoursAutoPriority = enabled
                        prefs.edit().putBoolean("cfg_work_hours_priority", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleCharts = { enabled ->
                        showChartsWidget = enabled
                        prefs.edit().putBoolean("cfg_show_charts", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleWellness = { enabled ->
                        enableWellnessPopups = enabled
                        prefs.edit().putBoolean("cfg_wellness_popups", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onToggleSwipeQr = { enabled ->
                        enableSwipeQr = enabled
                        prefs.edit().putBoolean("cfg_swipe_qr", enabled).apply()
                        schedulePublicBackup(prefs)
                    },
                    onDeleteCategory = { catName ->
                        userCategories = userCategories.filter { !it.name.equals(catName, ignoreCase = true) }
                        saveUserCategories(prefs, userCategories)
                        schedulePublicBackup(prefs)
                    },
                    onBackupExported = { msg ->
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    },
                    onBackupRestored = {
                        userCategories = loadUserCategories(prefs)
                        todos = loadTodos(prefs, "saved_todos")
                        completedTodos = loadTodos(prefs, "completed_todos")
                        events = loadEvents(prefs, "saved_events_v2")
                completedEvents = loadEvents(prefs, "completed_events_v2")
                        savedWorkSecondsToday = checkAndLoadTodayWorkSeconds(prefs, todayKey)
                        displayedWorkSeconds = savedWorkSecondsToday
                        android.widget.Toast.makeText(context, "All data restored successfully!", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    onClose = { showControlCenterModal = false }
                )
            }
            "ANALYTICS" -> {
                AnalyticsDashboardScreen(
                    userCategories = userCategories,
                    activeTodos = todos,
                    completedTodos = completedTodos,
                    workedSecondsToday = displayedWorkSeconds,
                    prefs = prefs,
                    onClose = { showAnalyticsModal = false }
                )
            }
            "COMPLETED" -> {
                CompletedTasksScreen(
                    completedTodos = completedTodos,
                    completedEvents = completedEvents,
                    onRestoreTask = { item ->
                        completedTodos = completedTodos.filter { it.id != item.id }
                        todos = listOf(item.copy(completedAtMs = 0L)) + todos
                        saveTodos(prefs, "completed_todos", completedTodos)
                        saveTodos(prefs, "saved_todos", todos)
                    },
                    onRestoreEvent = { ev ->
                        completedEvents = completedEvents.filter { it.id != ev.id }
                        events = (events + ev.copy(isCompleted = false, completedAtMs = 0L))
                            .sortedBy { parseTimeToMinutes(it.startTime) }
                        saveEvents(prefs, completedEvents, "completed_events_v2")
                        saveEvents(prefs, events, "saved_events_v2")
                    },
                    onClearAll = {
                        completedTodos = emptyList()
                        completedEvents = emptyList()
                        saveTodos(prefs, "completed_todos", completedTodos)
                        saveEvents(prefs, completedEvents, "completed_events_v2")
                    },
                    onClose = { showCompletedModal = false }
                )
            }
            "DRAWER" -> {
                AppDrawerScreen(
                    apps = installedApps,
                    isSelectionMode = isSelectingCustomApp,
                    workHoursAutoPriority = workHoursAutoPriority,
                    onUninstallApp = { app -> uninstallApp(context, app) },
                    onAppClick = { app ->
                        if (isSelectingCustomApp) {
                            customAppPkg = app.packageName
                            customAppClass = app.className
                            customAppSerial = app.userSerialNumber
                            prefs.edit()
                                .putString("custom_app_pkg", app.packageName)
                                .putString("custom_app_class", app.className)
                                .putLong("custom_app_serial", app.userSerialNumber)
                                .apply()
                            isSelectingCustomApp = false
                            showDrawer = false
                        } else {
                            launchAppWithEzraMemory(app)
                            showDrawer = false
                        }
                    },
                    onClose = {
                        showDrawer = false
                        isSelectingCustomApp = false
                    }
                )
            }
            else -> {
                val timeFormatted = remember(currentDateTime) {
                    currentDateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
                }
                val dateFormatted = remember(currentDateTime) {
                    val dayName = currentDateTime.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH))
                    val dayNum = currentDateTime.dayOfMonth
                    val suffix = getDayOfMonthSuffix(dayNum)
                    val monthName = currentDateTime.format(DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH))
                    "$dayName, $dayNum$suffix $monthName"
                }

                val startOfTodayMs = remember(todayKey) {
                    LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                val completedTodayList = remember(completedTodos, startOfTodayMs) {
                    completedTodos.filter { it.completedAtMs >= startOfTodayMs }
                }
                val totalTasksToday = completedTodayList.size + todos.size
                val taskRatio = if (totalTasksToday > 0) {
                    completedTodayList.size.toFloat() / totalTasksToday.toFloat()
                } else 0f

                val totalPlannedSecondsToday = ((completedTodayList.sumOf { it.plannedMinutes } + todos.sumOf { it.plannedMinutes }).coerceAtLeast(60)) * 60f
                val workRatio = (displayedWorkSeconds.toFloat() / totalPlannedSecondsToday).coerceIn(0f, 1f)

                val targetProgress = if (totalTasksToday > 0) {
                    ((taskRatio * 0.6f) + (workRatio * 0.4f)).coerceIn(0f, 1f)
                } else {
                    (displayedWorkSeconds.toFloat() / (4 * 3600f)).coerceIn(0f, 1f)
                }

                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress.coerceIn(0.04f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "productivity_bar_anim"
                )
                val productivityPct = (targetProgress * 100).roundToInt()

                val workedHours = displayedWorkSeconds / 3600
                val workedMinutes = (displayedWorkSeconds % 3600) / 60
                val workedFormatted = String.format(Locale.ENGLISH, "%dh %02dm", workedHours, workedMinutes)

                // 7-Day Velocity & Focus Metrics for the 2-Card Charts
                val todayDate = LocalDate.now()
                val last7DaysVelocity = remember(completedTodos, todayDate) {
                    (6 downTo 0).map { offset ->
                        val day = todayDate.minusDays(offset.toLong())
                        val dayStart = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val dayEnd = day.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val count = completedTodos.count { it.completedAtMs in dayStart until dayEnd }
                        val label = day.dayOfWeek.name.take(1)
                        label to count
                    }
                }
                val highImpactSet = remember(userCategories) {
                    userCategories.filter { it.isHighImpact }.map { it.name.lowercase(Locale.ENGLISH) }.toSet()
                }
                val allTrackedTasks = completedTodos + todos
                val totalPlannedAll = allTrackedTasks.sumOf { it.plannedMinutes }.coerceAtLeast(1)
                val highImpactMins = allTrackedTasks
                    .filter { highImpactSet.contains(it.category.lowercase(Locale.ENGLISH)) }
                    .sumOf { it.plannedMinutes }
                val highImpactPct = if (allTrackedTasks.isEmpty()) 100 else ((highImpactMins * 100f) / totalPlannedAll).roundToInt().coerceIn(0, 100)

                val quickFilteredApps = remember(installedApps, quickAppSearchQuery, workHoursAutoPriority, currentDateTime) {
                    if (quickAppSearchQuery.isBlank()) emptyList()
                    else {
                        val matches = installedApps.filter {
                            it.label.contains(quickAppSearchQuery, ignoreCase = true) ||
                                    (it.isWorkProfile && "work".contains(quickAppSearchQuery, ignoreCase = true))
                        }
                        sortAppsByWorkHours(matches, workHoursAutoPriority).take(6)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (enableSwipeQr && dragAmount > 50f) {
                                    openPhonePeQrScanner(context)
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 192.dp)
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = timeFormatted,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dateFormatted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.65f)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Single Rounded Capsule Progress Bar + Equal-Width Labels Below
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(13.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2B2B2B))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Productivity in progress $productivityPct%",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isWorkTimerRunning) "▶ Working $workedFormatted" else "Worked $workedFormatted",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isWorkTimerRunning) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isWorkTimerRunning) Color.White else Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.clickable { toggleWorkTimer(null) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // --- SPACIOUS, HIGH-CLARITY 2-CARD PERFORMANCE CHARTS ---
                        if (showChartsWidget) {
                        SpaciousTwoCardCharts(
                            productivityPct = productivityPct,
                            animatedProgress = animatedProgress,
                            last7DaysVelocity = last7DaysVelocity,
                            highImpactPct = highImpactPct,
                            onOpenFullAnalytics = { showAnalyticsModal = true }
                        )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // --- SINGLE-LINE ALIGNED ACTION ROW: (Tasks) (Timeline) (+New) (Done)  (📊)(📻)(♪)(→) ---
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Tasks Pill
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (homeViewMode == "TASKS") Color.White else Color(0xFF1A1A1A))
                                        .clickable { homeViewMode = "TASKS" }
                                        .padding(horizontal = 11.dp, vertical = 6.5.dp)
                                ) {
                                    Text(
                                        text = "Tasks",
                                        color = if (homeViewMode == "TASKS") Color.Black else Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Timeline Pill
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (homeViewMode == "TIMELINE") Color.White else Color(0xFF1A1A1A))
                                        .clickable { homeViewMode = "TIMELINE" }
                                        .padding(horizontal = 11.dp, vertical = 6.5.dp)
                                ) {
                                    Text(
                                        text = "Timeline",
                                        color = if (homeViewMode == "TIMELINE") Color.Black else Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // + New Pill
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF262626))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable {
                                            newTitleText = ""
                                            newIsDailyRepeat = false
                                            newReminderMode = "OFF"
                                            newReminderTime = "11:00"
                                            isCreatingEvent = (homeViewMode == "TIMELINE")
                                            showNewItemModal = true
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.5.dp)
                                ) {
                                    Text(
                                        text = "+ New",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Done Pill
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1A1A))
                                        .clickable { showCompletedModal = true }
                                        .padding(horizontal = 11.dp, vertical = 6.5.dp)
                                ) {
                                    Text(
                                        text = "Done (${completedTodos.size + completedEvents.size})",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1A1A))
                                        .clickable { showAnalyticsModal = true }
                                ) {
                                    AnalyticsVectorIcon(tint = Color.White)
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isReadingNews) Color.White else Color(0xFF1A1A1A))
                                        .combinedClickable(
                                            onClick = {
                                                if (isReadingNews) {
                                                    isReadingNews = false
                                                    ttsEngine?.stop()
                                                } else {
                                                    isReadingNews = true
                                                    hasUnheardNews = false
                                                    scope.launch {
                                                        val summaries = fetch3SentenceNewsSummaries(newsLanguageIsTamil)
                                                        val first = summaries.firstOrNull() ?: ""
                                                        if (first.isNotBlank()) {
                                                            prefs.edit().putString("last_heard_headline", first).apply()
                                                        }
                                                        if (isReadingNews && ttsEngine != null) {
                                                            val locale = if (newsLanguageIsTamil) Locale("ta", "IN") else Locale.US
                                                            ttsEngine?.setLanguage(locale)
                                                            val intro = if (newsLanguageIsTamil) "இன்றைய முக்கிய செய்திகள்." else "Latest 3-sentence news updates."
                                                            ttsEngine?.speak(intro, TextToSpeech.QUEUE_FLUSH, null, "NEWS_INTRO")
                                                            summaries.forEachIndexed { idx, summary ->
                                                                val uId = if (idx == summaries.lastIndex) "NEWS_END" else "NEWS_$idx"
                                                                ttsEngine?.speak(summary, TextToSpeech.QUEUE_ADD, null, uId)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onLongClick = {
                                                newsLanguageIsTamil = !newsLanguageIsTamil
                                                prefs.edit().putBoolean("news_lang_tamil", newsLanguageIsTamil).apply()
                                                val toastMsg = if (newsLanguageIsTamil) "News Language: தமிழ் (Tamil)" else "News Language: English"
                                                android.widget.Toast.makeText(context, toastMsg, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                ) {
                                    RadioVectorIcon(
                                        tint = if (isReadingNews) Color.Black else Color.White
                                    )
                                    if (hasUnheardNews && !isReadingNews) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(5.dp)
                                                .background(Color.White, CircleShape)
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (showMusicPlayer) Color.White else Color(0xFF1A1A1A))
                                        .clickable {
                                        showMusicPlayer = !showMusicPlayer
                                        if (showMusicPlayer) {
                                            isSearchExpanded = false
                                            quickAppSearchQuery = ""
                                        }
                                    }
                                ) {
                                    Text(
                                        text = "♪",
                                        color = if (showMusicPlayer) Color.Black else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1A1A))
                                        .clickable { showControlCenterModal = true }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Launcher Control & Backup",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable {
                                            isSelectingCustomApp = false
                                            showDrawer = true
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open App Menu",
                                        tint = Color.Black,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // --- CONTENT AREA: SWITCHES CLEANLY BETWEEN TASKS AND VERTICAL TIMELINE ---
                        AnimatedContent(
                            targetState = homeViewMode,
                            transitionSpec = {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                            },
                            modifier = Modifier.weight(1f),
                            label = "tasks_timeline_switch"
                        ) { mode ->
                            if (mode == "TASKS") {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    if (todos.isEmpty()) {
                                        item {
                                            Text(
                                                text = "Tap + New to add a task",
                                                fontSize = 14.5.sp,
                                                color = Color.White.copy(alpha = 0.4f),
                                                modifier = Modifier.padding(vertical = 14.dp)
                                            )
                                        }
                                    }

                                    items(todos, key = { "todo_${it.id}" }) { item ->
                                        val isSelectedJob = currentJobId == item.id
                                        val isActivelyWorkingThisJob = isSelectedJob && isWorkTimerRunning
                                        val ageDays = ((System.currentTimeMillis() - item.createdAtMs) / (1000L * 60 * 60 * 24)).toInt()
                                        val ageTag = if (ageDays >= 3) " · ${ageDays}d old" else ""
                                        val repeatTag = if (item.isDailyRepeat) " · ↻ Daily" else ""
                                        val blockerTag = if (item.blocker != "None") " · ${item.blocker}" else ""
                                        val statusTag = if (isActivelyWorkingThisJob) " · Working now" else ""

                                        val nowMins = currentDateTime.hour * 60 + currentDateTime.minute
                                        val reminderBadgeText = if (isActivelyWorkingThisJob) {
                                            ""
                                        } else when {
                                            item.reminderTime == "ALWAYS" -> "Focus!"
                                            item.reminderTime.isNotBlank() && nowMins >= parseTimeToMinutes(item.reminderTime) -> "Do Now!"
                                            ageDays >= 1 -> "Finish!"
                                            else -> ""
                                        }

                                        MinimalTaskRow(
                                            title = item.text,
                                            subtitle = "${item.category} · ${item.plannedMinutes}m$repeatTag$statusTag$ageTag$blockerTag",
                                            isWorkingTask = isActivelyWorkingThisJob,
                                            reminderBadge = reminderBadgeText,
                                            pulseAlpha = pulseAlpha,
                                            pulseScale = pulseScale,
                                            showDot = true,
                                            onToggleWorkThisTask = {
                                                if (isActivelyWorkingThisJob) {
                                                    toggleWorkTimer(false)
                                                } else {
                                                    currentJobId = item.id
                                                    prefs.edit().putString("current_job_id", item.id).apply()
                                                    toggleWorkTimer(true)
                                                }
                                            },
                                            onTapComplete = { completeAndArchiveTask(item) },
                                            onLongPress = {
                                                currentJobId = item.id
                                                prefs.edit().putString("current_job_id", item.id).apply()
                                                focusedTask = item
                                            },
                                            onEdit = {
                                                editingTodo = item
                                                editTodoText = item.text
                                                editTodoCategory = item.category
                                                editTodoPlannedMins = item.plannedMinutes
                                                editTodoBlocker = item.blocker
                                                editTodoDailyRepeat = item.isDailyRepeat
                                                editTodoReminderTime = item.reminderTime
                                            },
                                            onDelete = {
                                                todos = todos.filter { it.id != item.id }
                                                saveTodos(prefs, "saved_todos", todos)
                                            }
                                        )
                                    }
                                }
                            } else {
                                TimelineEventsList(
                                    events = events,
                                    pendingTodos = todos,
                                    onToggleEventComplete = { ev ->
                                        val archivedEv = ev.copy(
                                            isCompleted = true,
                                            completedAtMs = System.currentTimeMillis()
                                        )
                                        events = events.filter { it.id != ev.id }
                                        completedEvents = listOf(archivedEv) + completedEvents
                                        saveEvents(prefs, events, "saved_events_v2")
                                        saveEvents(prefs, completedEvents, "completed_events_v2")
                                        incrementDailyStat(prefs, "completed_count_${LocalDate.now()}")
                                    },
                                    onEditEvent = { ev ->
                                        editingEvent = ev
                                        editEventTitle = ev.title
                                        editEventStart = ev.startTime
                                        editEventEnd = ev.endTime
                                        editEventDailyRepeat = ev.isDailyRepeat
                                    },
                                    onDeleteEvent = { ev ->
                                        events = events.filter { it.id != ev.id }
                                        saveEvents(prefs, events)
                                    },
                                    onStartTaskFromFreeTime = { taskItem ->
                                        currentJobId = taskItem.id
                                        prefs.edit().putString("current_job_id", taskItem.id).apply()
                                        toggleWorkTimer(true)
                                        homeViewMode = "TASKS"
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showMusicPlayer,
                            enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(6.dp))
                                MusicampConnectedWidget(context = context)
                            }
                        }
                    }

                    // --- BOTTOM SECTION: HALF-MOON ROTARY WHEEL (BOTTOM CENTER, 3 VISIBLE SLOTS, EZRA IN CENTER) ---
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        // Instant Matching Apps Pop-Up (Hidden when Music Widget is open)
                        AnimatedVisibility(
                            visible = !showMusicPlayer && quickFilteredApps.isNotEmpty(),
                            enter = fadeIn(tween(160)) + expandVertically(tween(180)),
                            exit = fadeOut(tween(140)) + shrinkVertically(tween(150))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF161616))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                quickFilteredApps.forEach { app ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                launchAppWithEzraMemory(app)
                                                quickAppSearchQuery = ""
                                                isSearchExpanded = false
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = app.label,
                                                color = Color.White,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            if (app.isWorkProfile) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(Color.White)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "WORK",
                                                        color = Color.Black,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "Open →",
                                            color = Color.White.copy(alpha = 0.55f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Ezra Interactive Co-Worker Action Card (Standup, Stale Intervention, Distraction Catch, Shift Handover)
                        AnimatedVisibility(
                            visible = ezraEnabled && ezraCoWorkerCard != null && !showMusicPlayer,
                            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                        ) {
                            val card = ezraCoWorkerCard
                            if (card != null) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF15171A))
                                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            EzraOrbVectorIcon(tint = Color.White, pulseScale = 0.85f)
                                            Text(
                                                text = card.header,
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.1.sp
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss Co-Worker Card",
                                            tint = Color.White.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable {
                                                    ttsEngine?.stop()
                                                    isEzraSpeaking = false
                                                    ezraCoWorkerCard = null
                                                    ezraPendingYesAction = null
                                                    ezraStatusText = ""
                                                }
                                        )
                                    }
                                    Text(
                                        text = card.message,
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    )
                                    if (card.actions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            card.actions.forEachIndexed { idx, chip ->
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (idx == 0) Color.White else Color(0xFF25282E))
                                                        .border(
                                                            1.dp,
                                                            if (idx == 0) Color.White else Color.White.copy(alpha = 0.25f),
                                                            CircleShape
                                                        )
                                                        .clickable { executeEzraCoWorkerAction(chip.actionId) }
                                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                                ) {
                                                    Text(
                                                        text = chip.label,
                                                        color = if (idx == 0) Color.Black else Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Ezra Live Subtitle / Transcript Strip
                        AnimatedVisibility(
                            visible = ezraEnabled && ezraCoWorkerCard == null && ezraStatusText.isNotBlank() && !showMusicPlayer,
                            enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                            exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF161616))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        ttsEngine?.stop()
                                        isEzraSpeaking = false
                                        ezraStatusText = ""
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "EZRA · $ezraStatusText",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss Ezra",
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // Expanded Full-Width Search Bar OR Bottom-Center Half-Moon Rotary Wheel (Hidden while Music Widget is open)
                        AnimatedVisibility(
                            visible = !showMusicPlayer,
                            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                        ) {
                            if (isSearchExpanded) {
                                OutlinedTextField(
                                    value = quickAppSearchQuery,
                                    onValueChange = { quickAppSearchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "Search personal & work apps...",
                                            color = Color.White.copy(alpha = 0.45f),
                                            fontSize = 12.5.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search",
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                quickAppSearchQuery = ""
                                                isSearchExpanded = false
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Close Search",
                                                tint = Color.White.copy(alpha = 0.75f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    shape = CircleShape,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            val topApp = quickFilteredApps.firstOrNull()
                                            if (topApp != null) {
                                                launchAppWithEzraMemory(topApp)
                                                quickAppSearchQuery = ""
                                                isSearchExpanded = false
                                                keyboardController?.hide()
                                            }
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color(0xFF161616),
                                        unfocusedContainerColor = Color(0xFF141414),
                                        focusedBorderColor = Color.White.copy(alpha = 0.55f),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                        cursorColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                                        .height(48.dp)
                                        .focusRequester(searchFocusRequester)
                                )
                            } else {
                                val customAppLabel = remember(installedApps, customAppPkg, customAppClass, customAppSerial) {
                                    installedApps.find {
                                        it.packageName == customAppPkg &&
                                                (customAppClass == null || it.className == customAppClass) &&
                                                (customAppSerial == -1L || it.userSerialNumber == customAppSerial)
                                    }?.label ?: "Quick App"
                                }
                                HalfMoonRotaryWheel(
                                    ezraEnabled = ezraEnabled,
                                    isEzraListening = isEzraListening,
                                    isEzraSpeaking = isEzraSpeaking,
                                    ezraRmsLevel = ezraRmsLevel,
                                    pulseScale = pulseScale,
                                    hasCustomApp = customAppPkg != null,
                                    customAppLabel = customAppLabel,
                                    onEzraClick = {
                                        showEzraCommandScreen = true
                                        triggerEzraMic()
                                    },
                                    onEzraLongClick = { runEzraDailyBriefing() },
                                    onSearchClick = { isSearchExpanded = true },
                                    onDialerClick = { openDialer(context) },
                                    onMessagesClick = { openMessages(context) },
                                    onBrowserClick = { openBrowser(context) },
                                    onCustomAppClick = {
                                        if (customAppPkg != null) {
                                            val matchedApp = installedApps.find {
                                                it.packageName == customAppPkg &&
                                                        (customAppClass == null || it.className == customAppClass) &&
                                                        (customAppSerial == -1L || it.userSerialNumber == customAppSerial)
                                            }
                                            if (matchedApp != null) {
                                                launchAppWithEzraMemory(matchedApp)
                                            } else {
                                                launchPackage(context, customAppPkg!!)
                                            }
                                        } else {
                                            isSelectingCustomApp = true
                                            showDrawer = true
                                        }
                                    },
                                    onCustomAppLongClick = {
                                        isSelectingCustomApp = true
                                        showDrawer = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- ROUNDED POP-UP SHEET FOR (+ New) TASK OR TIMELINE EVENT ---
    if (showNewItemModal) {
        AlertDialog(
            onDismissRequest = { showNewItemModal = false },
            containerColor = Color(0xFF121212),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (!isCreatingEvent) Color.White else Color(0xFF262626))
                                .clickable { isCreatingEvent = false }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Task",
                                color = if (!isCreatingEvent) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isCreatingEvent) Color.White else Color(0xFF262626))
                                .clickable { isCreatingEvent = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Timeline Event",
                                color = if (isCreatingEvent) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = { showNewItemModal = false }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.7f))
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newTitleText,
                        onValueChange = { newTitleText = it },
                        placeholder = {
                            Text(
                                text = if (isCreatingEvent) "Event title (e.g., Lunch MT)..." else "What needs to be done?",
                                color = Color.White.copy(alpha = 0.45f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            cursorColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isCreatingEvent) {
                        Text(
                            text = "TIMELINE SCHEDULE (24H FORMAT)",
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newEventStartTime,
                                onValueChange = { newEventStartTime = it },
                                label = { Text("Start (12:10)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newEventEndTime,
                                onValueChange = { newEventEndTime = it },
                                label = { Text("End (13:10)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (newIsDailyRepeat) Color.White else Color(0xFF262626))
                                    .clickable { newIsDailyRepeat = !newIsDailyRepeat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (newIsDailyRepeat) "↻ Repeat Daily: ON" else "↻ Repeat Daily: OFF",
                                    color = if (newIsDailyRepeat) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "CATEGORY (USER-CREATED)",
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            userCategories.forEachIndexed { idx, cat ->
                                val selected = idx == selectedCategoryIndex
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else Color(0xFF262626))
                                        .clickable { selectedCategoryIndex = idx }
                                        .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                                ) {
                                    Text(
                                        text = cat.name,
                                        color = if (selected) Color.Black else Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = "✕",
                                        color = if (selected) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            userCategories = userCategories.filterIndexed { i, _ -> i != idx }
                                            saveUserCategories(prefs, userCategories)
                                            schedulePublicBackup(prefs)
                                            if (selectedCategoryIndex >= userCategories.size) {
                                                selectedCategoryIndex = (userCategories.size - 1).coerceAtLeast(0)
                                            }
                                        }
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White, CircleShape)
                                    .clickable {
                                        newCategoryName = ""
                                        newCategoryHighImpact = true
                                        showAddCategoryDialog = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "+ Create Category",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "PLANNED DURATION",
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PLANNED_MINUTES_OPTIONS.forEachIndexed { idx, mins ->
                                val selected = idx == selectedPlannedIndex
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else Color(0xFF262626))
                                        .clickable { selectedPlannedIndex = idx }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        color = if (selected) Color.Black else Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        // Repeat Daily + Angry Face Focus Reminder Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (newIsDailyRepeat) Color.White else Color(0xFF262626))
                                    .clickable { newIsDailyRepeat = !newIsDailyRepeat }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (newIsDailyRepeat) "↻ Daily: ON" else "↻ Daily: OFF",
                                    color = if (newIsDailyRepeat) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (newReminderMode != "OFF") Color.White else Color(0xFF262626))
                                    .clickable {
                                        newReminderMode = when (newReminderMode) {
                                            "OFF" -> "ALWAYS"
                                            "ALWAYS" -> "TIME"
                                            else -> "OFF"
                                        }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                AngryFaceVectorIcon(tint = if (newReminderMode != "OFF") Color.Black else Color.White.copy(alpha = 0.8f))
                                Text(
                                    text = when (newReminderMode) {
                                        "ALWAYS" -> "Nag Always"
                                        "TIME" -> "Nag At Time"
                                        else -> "Reminder: OFF"
                                    },
                                    color = if (newReminderMode != "OFF") Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (newReminderMode == "TIME") {
                            OutlinedTextField(
                                value = newReminderTime,
                                onValueChange = { newReminderTime = it },
                                label = { Text("Remind after (24h e.g. 11:00)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            if (newTitleText.isNotBlank()) {
                                if (isCreatingEvent) {
                                    val cleanStart = newEventStartTime.trim().ifBlank { "12:00" }
                                    val cleanEnd = newEventEndTime.trim()
                                    val newEv = EventItem(
                                        title = newTitleText.trim(),
                                        startTime = cleanStart,
                                        endTime = cleanEnd,
                                        isDailyRepeat = newIsDailyRepeat
                                    )
                                    events = (events + newEv).sortedBy { parseTimeToMinutes(it.startTime) }
                                    saveEvents(prefs, events)
                                    homeViewMode = "TIMELINE"
                                    showNewItemModal = false
                                } else {
                                    if (userCategories.isEmpty()) {
                                        newCategoryName = ""
                                        newCategoryHighImpact = true
                                        showAddCategoryDialog = true
                                    } else {
                                        val chosenCat = userCategories.getOrElse(selectedCategoryIndex) { userCategories.first() }.name
                                        val remVal = when (newReminderMode) {
                                            "ALWAYS" -> "ALWAYS"
                                            "TIME" -> newReminderTime.trim().ifBlank { "11:00" }
                                            else -> ""
                                        }
                                        val newItem = TodoItem(
                                            text = newTitleText.trim(),
                                            category = chosenCat,
                                            plannedMinutes = PLANNED_MINUTES_OPTIONS[selectedPlannedIndex],
                                            isDailyRepeat = newIsDailyRepeat,
                                            reminderTime = remVal
                                        )
                                        todos = listOf(newItem) + todos
                                        if (currentJobId == null) {
                                            currentJobId = newItem.id
                                            prefs.edit().putString("current_job_id", newItem.id).apply()
                                        }
                                        saveTodos(prefs, "saved_todos", todos)
                                        incrementDailyStat(prefs, "added_count_${LocalDate.now()}")
                                        homeViewMode = "TASKS"
                                        showNewItemModal = false
                                    }
                                }
                            }
                        }
                ) {
                    Text(
                        text = if (isCreatingEvent) "Add to Timeline" else "Save Task",
                        color = Color.Black,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    // --- CREATE CUSTOM USER CATEGORY DIALOG ---
    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = Color(0xFF121212),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Create Category", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        placeholder = { Text("e.g., MCOP, Drafting, Claims...", color = Color.White.copy(alpha = 0.4f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "ANALYTICS IMPACT TYPE",
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (newCategoryHighImpact) Color.White else Color(0xFF262626))
                                .clickable { newCategoryHighImpact = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "High-Impact",
                                color = if (newCategoryHighImpact) Color.Black else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (!newCategoryHighImpact) Color.White else Color(0xFF262626))
                                .clickable { newCategoryHighImpact = false }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Admin / Busy",
                                color = if (!newCategoryHighImpact) Color.Black else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            val trimmed = newCategoryName.trim()
                            if (trimmed.isNotEmpty()) {
                                if (userCategories.none { it.name.equals(trimmed, ignoreCase = true) }) {
                                    userCategories = userCategories + UserCategory(trimmed, newCategoryHighImpact)
                                    saveUserCategories(prefs, userCategories)
                                }
                                selectedCategoryIndex = userCategories.indexOfFirst {
                                    it.name.equals(trimmed, ignoreCase = true)
                                }.coerceAtLeast(0)
                                if (editingTodo != null) {
                                    editTodoCategory = trimmed
                                }
                            }
                            showAddCategoryDialog = false
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text("Add Category", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            }
        )
    }

    // --- RANDOM WELLNESS POP-UP DIALOG ---
    if (activeWellnessPopup != null) {
        RandomWellnessPopupDialog(
            popup = activeWellnessPopup!!,
            onDismiss = { activeWellnessPopup = null }
        )
    }

    // --- EDIT TASK DIALOG ---
    if (editingTodo != null) {
        AlertDialog(
            onDismissRequest = { editingTodo = null },
            containerColor = Color(0xFF121212),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Task", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTodoText,
                        onValueChange = { editTodoText = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(Color(0xFF262626))
                                .clickable {
                                    if (userCategories.isNotEmpty()) {
                                        val idx = userCategories.indexOfFirst { it.name == editTodoCategory }
                                        val nextIdx = (idx + 1) % userCategories.size
                                        editTodoCategory = userCategories[nextIdx].name
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Category: $editTodoCategory",
                                color = Color.White,
                                fontSize = 11.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    newCategoryName = ""
                                    showAddCategoryDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("+ New", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color(0xFF262626))
                            .clickable {
                                val nextIdx = (PLANNED_MINUTES_OPTIONS.indexOf(editTodoPlannedMins) + 1) % PLANNED_MINUTES_OPTIONS.size
                                editTodoPlannedMins = PLANNED_MINUTES_OPTIONS[nextIdx]
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Planned: ${editTodoPlannedMins}m (Tap to change)", color = Color.White, fontSize = 11.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color(0xFF262626))
                            .clickable {
                                val nextIdx = (BLOCKER_OPTIONS.indexOf(editTodoBlocker) + 1) % BLOCKER_OPTIONS.size
                                editTodoBlocker = BLOCKER_OPTIONS[nextIdx]
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Blocker: $editTodoBlocker (Tap to change)", color = Color.White, fontSize = 11.5.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (editTodoDailyRepeat) Color.White else Color(0xFF262626))
                                .clickable { editTodoDailyRepeat = !editTodoDailyRepeat }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (editTodoDailyRepeat) "↻ Daily: ON" else "↻ Daily: OFF",
                                color = if (editTodoDailyRepeat) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (editTodoReminderTime.isNotBlank()) Color.White else Color(0xFF262626))
                                .clickable {
                                    editTodoReminderTime = if (editTodoReminderTime.isBlank()) "ALWAYS" else ""
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            AngryFaceVectorIcon(tint = if (editTodoReminderTime.isNotBlank()) Color.Black else Color.White.copy(alpha = 0.8f))
                            Text(
                                text = if (editTodoReminderTime.isNotBlank()) "Nag: ON" else "Nag: OFF",
                                color = if (editTodoReminderTime.isNotBlank()) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            val current = editingTodo
                            if (current != null && editTodoText.isNotBlank()) {
                                todos = todos.map {
                                    if (it.id == current.id) {
                                        it.copy(
                                            text = editTodoText.trim(),
                                            category = editTodoCategory,
                                            plannedMinutes = editTodoPlannedMins,
                                            blocker = editTodoBlocker,
                                            isDailyRepeat = editTodoDailyRepeat,
                                            reminderTime = editTodoReminderTime
                                        )
                                    } else it
                                }
                                saveTodos(prefs, "saved_todos", todos)
                            }
                            editingTodo = null
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text("Save", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTodo = null }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            }
        )
    }

    if (editingEvent != null) {
        AlertDialog(
            onDismissRequest = { editingEvent = null },
            containerColor = Color(0xFF121212),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Timeline Event", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editEventTitle,
                        onValueChange = { editEventTitle = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editEventStart,
                            onValueChange = { editEventStart = it },
                            label = { Text("Start", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editEventEnd,
                            onValueChange = { editEventEnd = it },
                            label = { Text("End", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (editEventDailyRepeat) Color.White else Color(0xFF262626))
                            .clickable { editEventDailyRepeat = !editEventDailyRepeat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (editEventDailyRepeat) "↻ Repeat Daily: ON" else "↻ Repeat Daily: OFF",
                            color = if (editEventDailyRepeat) Color.Black else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            val current = editingEvent
                            if (current != null && editEventTitle.isNotBlank()) {
                                events = events.map {
                                    if (it.id == current.id) {
                                        it.copy(
                                            title = editEventTitle.trim(),
                                            startTime = editEventStart.trim().ifBlank { "12:00" },
                                            endTime = editEventEnd.trim(),
                                            isDailyRepeat = editEventDailyRepeat
                                        )
                                    } else it
                                }.sortedBy { parseTimeToMinutes(it.startTime) }
                                saveEvents(prefs, events)
                            }
                            editingEvent = null
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text("Save", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingEvent = null }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }
            }
        )
    }
}

// --- SPACIOUS, VISUALLY PLEASING 2-CARD PERFORMANCE CHARTS ---
@Composable
fun SpaciousTwoCardCharts(
    productivityPct: Int,
    animatedProgress: Float,
    last7DaysVelocity: List<Pair<String, Int>>,
    highImpactPct: Int,
    onOpenFullAnalytics: () -> Unit
) {
    val maxVelocity = (last7DaysVelocity.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val avgPerDay = String.format(
        Locale.ENGLISH,
        "%.1f/d",
        last7DaysVelocity.sumOf { it.second } / 7.0
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFullAnalytics),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Card 1: 7-Day Velocity Smooth Wave Curve
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1.15f)
                .height(94.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF141414))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-DAY VELOCITY",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = avgPerDay,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Smooth White Curve Chart with Point Dots
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                val points = last7DaysVelocity.mapIndexed { idx, (_, count) ->
                    val x = if (last7DaysVelocity.size > 1) {
                        (size.width / (last7DaysVelocity.size - 1)) * idx
                    } else size.width / 2f
                    val ratio = (count.toFloat() / maxVelocity.toFloat()).coerceIn(0.08f, 1f)
                    val y = size.height - (size.height * 0.78f * ratio) - 4.dp.toPx()
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.size - 1) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color.White,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val count = last7DaysVelocity[idx].second
                    drawCircle(
                        color = if (count > 0) Color.White else Color.White.copy(alpha = 0.35f),
                        radius = if (count > 0) 3.dp.toPx() else 2.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                last7DaysVelocity.forEach { (dayLabel, _) ->
                    Text(
                        text = dayLabel,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Card 2: Daily Goal Ring + Core Focus Ratio
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1f)
                .height(94.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF141414))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(38.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f),
                            style = Stroke(width = 3.5.dp.toPx())
                        )
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$productivityPct%",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column {
                    Text(
                        text = "DAILY GOAL",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        letterSpacing = 0.7.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$productivityPct% Done",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CORE FOCUS",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "$highImpactPct%",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((highImpactPct / 100f).coerceIn(0.06f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

// --- VERTICAL TIMELINE EVENTS LIST WITH AUTOMATIC "FREE TIME" GAP CARDS ---
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimelineEventsList(
    events: List<EventItem>,
    pendingTodos: List<TodoItem>,
    onToggleEventComplete: (EventItem) -> Unit,
    onEditEvent: (EventItem) -> Unit,
    onDeleteEvent: (EventItem) -> Unit,
    onStartTaskFromFreeTime: (TodoItem) -> Unit
) {
    val sortedEvents = remember(events) {
        events.sortedBy { parseTimeToMinutes(it.startTime) }
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (sortedEvents.isEmpty()) {
            item {
                Text(
                    text = "No timeline events yet. Tap + New to schedule your day.",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
        }

        itemsIndexed(sortedEvents, key = { _, ev -> "tl_${ev.id}" }) { index, event ->
            val baseRange = if (event.endTime.isNotBlank()) {
                "${event.startTime} ~ ${event.endTime}"
            } else {
                event.startTime
            }
            val timeRangeLabel = if (event.isDailyRepeat) "$baseRange · ↻ Daily" else baseRange

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Text(
                    text = event.startTime,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .width(44.dp)
                        .padding(top = 14.dp)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(Color.White, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .weight(1f)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141414))
                        .combinedClickable(
                            onClick = { onToggleEventComplete(event) },
                            onLongClick = { onEditEvent(event) }
                        )
                        .padding(horizontal = 18.dp, vertical = 15.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timeRangeLabel,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.title,
                            color = if (event.isCompleted) Color.White.copy(alpha = 0.45f) else Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .border(1.5.dp, Color.White, CircleShape)
                            .background(
                                color = if (event.isCompleted) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                    ) {
                        if (event.isCompleted) {
                            Text("✓", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = { onDeleteEvent(event) }, modifier = Modifier.size(22.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Event",
                            tint = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Automatic "Free Time" Gap Card Between Consecutive Events (If Gap >= 60 mins)
            if (index < sortedEvents.lastIndex) {
                val nextEvent = sortedEvents[index + 1]
                val currentEndStr = event.endTime.ifBlank { event.startTime }
                val currentEndMins = parseTimeToMinutes(currentEndStr)
                val nextStartMins = parseTimeToMinutes(nextEvent.startTime)
                val gapMins = nextStartMins - currentEndMins

                if (gapMins >= 60) {
                    val gapHours = gapMins / 60
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .width(44.dp)
                                .fillMaxHeight()
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = currentEndStr,
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = nextEvent.startTime,
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(20.dp)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .weight(1f)
                                    .background(Color.White.copy(alpha = 0.25f))
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF101010))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "🕒 Free Time · $gapHours hrs",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (pendingTodos.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pendingTodos.take(4).forEach { task ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF222222))
                                                .clickable { onStartTaskFromFreeTime(task) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = task.text,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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
    }
}

fun parseTimeToMinutes(timeStr: String): Int {
    val parts = timeStr.trim().split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 12
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return (h.coerceIn(0, 23) * 60) + m.coerceIn(0, 59)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinimalTaskRow(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    isWorkingTask: Boolean,
    reminderBadge: String = "",
    pulseAlpha: Float,
    pulseScale: Float,
    showDot: Boolean,
    onToggleWorkThisTask: () -> Unit,
    onTapComplete: () -> Unit,
    onLongPress: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        if (showDot) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onToggleWorkThisTask)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .scale(if (isWorkingTask) pulseScale else 1f)
                        .alpha(if (isWorkingTask) pulseAlpha else 1f)
                        .background(
                            color = if (isWorkingTask) Color.White else Color.Transparent,
                            shape = CircleShape
                        )
                        .border(
                            width = if (isWorkingTask) 1.5.dp else 1.2.dp,
                            color = if (isWorkingTask) Color.White else Color.White.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .combinedClickable(
                    onClick = onTapComplete,
                    onLongClick = onLongPress
                )
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.5.sp,
                fontWeight = if (isWorkingTask) FontWeight.Bold else FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = if (isWorkingTask) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (reminderBadge.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .alpha(0.65f + (pulseAlpha * 0.35f))
                    .clip(CircleShape)
                    .background(Color(0xFF222222))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .combinedClickable(
                        onClick = onToggleWorkThisTask,
                        onLongClick = onLongPress
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                AngryFaceVectorIcon(tint = Color.White.copy(alpha = 0.9f))
                Text(
                    text = reminderBadge,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete",
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

fun generateRandomWellnessPopup(task: TodoItem?, continuousMinutes: Int): WellnessPopupData {
    val taskLabel = if (task != null) "${task.text} (${task.category})" else "Active Work Session"
    return when (Random.nextInt(3)) {
        0 -> WellnessPopupData(
            type = "WATER",
            title = "💧 Hydration Break ($continuousMinutes mins)",
            subtitle = "Working on: $taskLabel",
            bullets = listOf(
                "You have worked continuously for $continuousMinutes minutes.",
                "Drink a full glass of water right now to maintain focus.",
                "Rest your eyes by looking 20 feet away for 15 seconds."
            )
        )
        1 -> WellnessPopupData(
            type = "BREATH",
            title = "🌬️ Deep Breath Reset ($continuousMinutes mins)",
            subtitle = "Working on: $taskLabel",
            bullets = listOf(
                "Inhale slowly through your nose for 4 seconds.",
                "Hold your breath gently for 4 seconds.",
                "Exhale completely for 4 seconds (Repeat 3 times)."
            )
        )
        else -> {
            val (workoutTitle, steps) = getWorkoutForTask(task)
            WellnessPopupData(
                type = "WORKOUT",
                title = "💪 $workoutTitle ($continuousMinutes mins)",
                subtitle = "Tailored for: $taskLabel",
                bullets = steps
            )
        }
    }
}

@Composable
fun RandomWellnessPopupDialog(
    popup: WellnessPopupData,
    onDismiss: () -> Unit
) {
    var breathSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            breathSec = (breathSec + 1) % 12
        }
    }
    val breathLabel = when (breathSec) {
        in 0..3 -> "🌬️ Inhale... (${4 - breathSec}s)"
        in 4..7 -> "⏸ Hold... (${8 - breathSec}s)"
        else -> "💨 Exhale... (${12 - breathSec}s)"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF121212),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = "20M+ CONTINUOUS WORK STREAK",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = popup.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = popup.subtitle,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )

                if (popup.type == "BREATH") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color(0xFF242424))
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = breathLabel,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                popup.bullets.forEach { line ->
                    Text(
                        text = "• $line",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onDismiss)
            ) {
                Text(
                    text = "Done — Resume Work",
                    color = Color.Black,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

fun getWorkoutForTask(task: TodoItem?): Pair<String, List<String>> {
    if (task == null) {
        return "Posture & Eye Reset" to listOf(
            "10x Slow Seated Neck Rolls & Shoulder Shrugs",
            "20-20-20 Eye Rule: Look 20 feet away for 20 seconds",
            "10x Standing Calf Raises to boost blood circulation"
        )
    }
    val combined = "${task.category} ${task.text}".lowercase(Locale.ENGLISH)
    return when {
        combined.contains("admin") || combined.contains("bill") || combined.contains("pay") -> {
            "Wrist & Squat Reset" to listOf(
                "20s Wrist Flexor & Finger Extension Stretch (both hands)",
                "15x Bodyweight Standing Squats to wake up lower body",
                "10x Scapular Wall Slides to counter desk hunching"
            )
        }
        combined.contains("research") || combined.contains("read") || combined.contains("code") || combined.contains("draft") -> {
            "Neck, Spine & Eye Relief" to listOf(
                "20-20-20 Eye Rule: Focus on a distant object for 20 seconds",
                "30s Seated Spinal Twist (15s left, 15s right)",
                "10x Chin Tucks & Upper Trapezius Neck Stretches"
            )
        }
        combined.contains("meeting") || combined.contains("call") || combined.contains("growth") -> {
            "Decompression Walk & Stretch" to listOf(
                "2-Minute Brisk Walk around the room to release tension",
                "30s Doorway Chest Opener Stretch for deeper breathing",
                "5x Deep Diaphragmatic Box Breaths"
            )
        }
        else -> {
            "Core Desk Mobility" to listOf(
                "10x Seated Neck & Shoulder Rolls",
                "20s Overhead Reach & Side Bend Stretch",
                "12x Standing Desk Push-ups or Calf Raises"
            )
        }
    }
}

@Composable
fun CompletedTasksScreen(
    completedTodos: List<TodoItem>,
    completedEvents: List<EventItem>,
    onRestoreTask: (TodoItem) -> Unit,
    onRestoreEvent: (EventItem) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH) }
    val totalCompleted = completedTodos.size + completedEvents.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Completed ($totalCompleted)",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (totalCompleted > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF1C1C1C))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Clear All", color = Color.White, fontSize = 11.5.sp)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1C1C1C))
                        .clickable(onClick = onClose)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (totalCompleted == 0) {
            Text(
                text = "No completed tasks or timeline events yet. Single-tap any task or timeline event to complete and archive it.",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 14.sp
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (completedTodos.isNotEmpty()) {
                    item {
                        Text(
                            text = "TASKS (${completedTodos.size})",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    items(completedTodos, key = { "done_${it.id}" }) { item ->
                        val completedTimeStr = remember(item.completedAtMs) {
                            if (item.completedAtMs > 0L) {
                                Instant.ofEpochMilli(item.completedAtMs)
                                    .atZone(ZoneId.systemDefault())
                                    .format(timeFormatter)
                            } else "Completed"
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "✓ ${item.text}",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$completedTimeStr · ${item.category} · ${item.plannedMinutes}m",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.5.sp
                                )
                            }
                            IconButton(onClick = { onRestoreTask(item) }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Restore to Active Tasks",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (completedEvents.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(if (completedTodos.isNotEmpty()) 14.dp else 0.dp))
                        Text(
                            text = "TIMELINE EVENTS (${completedEvents.size})",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    items(completedEvents, key = { "done_ev_${it.id}" }) { ev ->
                        val completedTimeStr = remember(ev.completedAtMs) {
                            if (ev.completedAtMs > 0L) {
                                Instant.ofEpochMilli(ev.completedAtMs)
                                    .atZone(ZoneId.systemDefault())
                                    .format(timeFormatter)
                            } else "Completed"
                        }
                        val slotLabel = if (ev.endTime.isNotBlank()) "${ev.startTime} ~ ${ev.endTime}" else ev.startTime

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "✓ ${ev.title}",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$completedTimeStr · Timeline · $slotLabel",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 11.5.sp
                                )
                            }
                            IconButton(onClick = { onRestoreEvent(ev) }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Restore to Timeline",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsDashboardScreen(
    userCategories: List<UserCategory>,
    activeTodos: List<TodoItem>,
    completedTodos: List<TodoItem>,
    workedSecondsToday: Long,
    prefs: SharedPreferences,
    onClose: () -> Unit
) {
    val today = LocalDate.now()
    val startOfTodayMs = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val sevenDaysAgoMs = today.minusDays(6).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val completedToday = completedTodos.filter { it.completedAtMs >= startOfTodayMs }
    val completedLast7Days = completedTodos.filter { it.completedAtMs >= sevenDaysAgoMs }

    val plannedMinsToday = (completedToday.sumOf { it.plannedMinutes } + activeTodos.sumOf { it.plannedMinutes }).coerceAtLeast(1)
    val actualMinsToday = (workedSecondsToday / 60.0).roundToInt()
    val planningAccuracy = ((actualMinsToday.toDouble() / plannedMinsToday.toDouble()) * 100).roundToInt()

    val hourBuckets = completedTodos
        .filter { it.completedAtMs > 0L }
        .groupingBy {
            Instant.ofEpochMilli(it.completedAtMs).atZone(ZoneId.systemDefault()).hour
        }
        .eachCount()

    val peakHour = hourBuckets.maxByOrNull { it.value }?.key
    val slumpHour = hourBuckets.minByOrNull { it.value }?.key
    val peakWindowStr = if (peakHour != null) formatHourWindow(peakHour) else "10:00 AM - 01:00 PM (Est.)"
    val slumpWindowStr = if (slumpHour != null && slumpHour != peakHour) formatHourWindow(slumpHour) else "02:00 PM - 04:00 PM (Est.)"

    val dailyVelocity = completedToday.size
    val weeklyVelocity = completedLast7Days.size
    val avgDailyCapacity = String.format(Locale.ENGLISH, "%.1f", weeklyVelocity / 7.0)

    val allTrackedTasks = completedTodos + activeTodos
    val totalPlannedAll = allTrackedTasks.sumOf { it.plannedMinutes }.coerceAtLeast(1)

    val allCategoryNames = (userCategories.map { it.name } + allTrackedTasks.map { it.category }).distinct()
    val categoryMinutes = allCategoryNames.associateWith { cat ->
        allTrackedTasks.filter { it.category == cat }.sumOf { it.plannedMinutes }
    }
    val highImpactSet = userCategories.filter { it.isHighImpact }.map { it.name.lowercase(Locale.ENGLISH) }.toSet()
    val highImpactMinutes = allTrackedTasks
        .filter { highImpactSet.contains(it.category.lowercase(Locale.ENGLISH)) }
        .sumOf { it.plannedMinutes }
    val highImpactPct = ((highImpactMinutes * 100.0) / totalPlannedAll).roundToInt().coerceIn(0, 100)
    val lowImpactPct = (100 - highImpactPct).coerceAtLeast(0)

    val nowMs = System.currentTimeMillis()
    val staleOver7d = activeTodos.count { (nowMs - it.createdAtMs) >= 7L * 24 * 3600 * 1000 }
    val aging3to7d = activeTodos.count {
        val age = nowMs - it.createdAtMs
        age >= 3L * 24 * 3600 * 1000 && age < 7L * 24 * 3600 * 1000
    }
    val freshUnder3d = activeTodos.size - staleOver7d - aging3to7d

    val addedTodayCount = prefs.getInt("added_count_$today", activeTodos.size)
    val completedTodayCount = prefs.getInt("completed_count_$today", completedToday.size)
    val capacityStatus = when {
        addedTodayCount > completedTodayCount -> "Influx (+$addedTodayCount) > Done ($completedTodayCount): Workload outpacing capacity"
        completedTodayCount > addedTodayCount -> "Done ($completedTodayCount) > Influx (+$addedTodayCount): Clearing backlog steadily"
        else -> "Balanced: Influx (+$addedTodayCount) matches Done ($completedTodayCount)"
    }

    val waitingApprovalCount = activeTodos.count { it.blocker == "Waiting Approval" }
    val unclearStepCount = activeTodos.count { it.blocker == "Unclear Next Step" }
    val deprioritizedCount = activeTodos.count { it.blocker == "Deprioritized" }

    val last7DaysHours = (0..6).map { offset ->
        val dayStr = today.minusDays(offset.toLong()).toString()
        val secs = if (offset == 0) workedSecondsToday else prefs.getLong("work_hist_$dayStr", 0L)
        secs / 3600.0
    }
    val activeDaysHours = last7DaysHours.filter { it > 0.0 }.ifEmpty { listOf(workedSecondsToday / 3600.0) }
    val minDailyHours = activeDaysHours.minOrNull() ?: 0.0
    val maxDailyHours = activeDaysHours.maxOrNull() ?: 0.0
    val meanHours = activeDaysHours.average()
    val variance = activeDaysHours.map { (it - meanHours) * (it - meanHours) }.average()
    val stdDevHours = sqrt(variance)

    val burnoutRisk = when {
        maxDailyHours > 9.5 && highImpactPct < 50 -> "HIGH RISK (Long hours + high low-impact load)"
        maxDailyHours > 8.5 || stdDevHours > 3.0 -> "MODERATE RISK (Erratic daily spikes detected)"
        else -> "LOW RISK (Sustainable pace & high-value alignment)"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Workflow Analytics",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1C))
                    .clickable(onClick = onClose)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AnalyticsSectionCard(
                    title = "1. PRODUCTIVITY & CAPACITY",
                    lines = listOf(
                        "Actual vs Planned : ${actualMinsToday}m logged / ${plannedMinsToday}m planned ($planningAccuracy%)",
                        "Peak Window       : $peakWindowStr",
                        "Slump Window      : $slumpWindowStr",
                        "Task Velocity     : $dailyVelocity today · $weeklyVelocity this week ($avgDailyCapacity/day)"
                    )
                )
            }

            item {
                val catLines = if (allCategoryNames.isEmpty()) {
                    listOf("No categories created yet. Tap + New to create one.")
                } else {
                    allCategoryNames.map { cat ->
                        val mins = categoryMinutes[cat] ?: 0
                        val pct = ((mins * 100.0) / totalPlannedAll).roundToInt()
                        val bars = "█".repeat((pct / 10).coerceIn(0, 10)) + "░".repeat(10 - (pct / 10).coerceIn(0, 10))
                        "${cat.take(14).padEnd(14)} : $bars $pct% (${mins}m)"
                    }
                }
                AnalyticsSectionCard(
                    title = "2. TIME ALLOCATION & CATEGORIES",
                    lines = catLines + listOf(
                        "Impact Ratio   : $highImpactPct% High-Impact / $lowImpactPct% Admin-Busy"
                    )
                )
            }

            item {
                AnalyticsSectionCard(
                    title = "3. WORKFLOW BOTTLENECKS",
                    lines = listOf(
                        "Task Aging     : $staleOver7d Stale (>7d) · $aging3to7d Aging (3-7d) · $freshUnder3d Fresh",
                        "Influx vs Done : $capacityStatus",
                        "Blockers       : $waitingApprovalCount Approval · $unclearStepCount Unclear · $deprioritizedCount Deprioritized"
                    )
                )
            }

            item {
                val spreadStr = String.format(
                    Locale.ENGLISH,
                    "Min %.1fh / Max %.1fh (SD: %.1fh)",
                    minDailyHours,
                    maxDailyHours,
                    stdDevHours
                )
                AnalyticsSectionCard(
                    title = "4. WORK-LIFE SUSTAINABILITY",
                    lines = listOf(
                        "Daily Variance : $spreadStr",
                        "Burnout Risk   : $burnoutRisk"
                    )
                )
            }
        }
    }
}

@Composable
fun AnalyticsSectionCard(title: String, lines: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        lines.forEach { line ->
            Text(
                text = "• $line",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}

fun formatHourWindow(hour24: Int): String {
    val endHour = (hour24 + 2) % 24
    fun fmt(h: Int): String {
        val ampm = if (h < 12) "AM" else "PM"
        val h12 = if (h % 12 == 0) 12 else h % 12
        return String.format(Locale.ENGLISH, "%02d:00 %s", h12, ampm)
    }
    return "${fmt(hour24)} - ${fmt(endHour)}"
}

fun getDayOfMonthSuffix(n: Int): String {
    if (n in 11..13) return "th"
    return when (n % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
    }
}

@Composable
fun AnalyticsVectorIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.15f, h * 0.55f),
            size = Size(w * 0.16f, h * 0.35f)
        )
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.42f, h * 0.25f),
            size = Size(w * 0.16f, h * 0.65f)
        )
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.69f, h * 0.40f),
            size = Size(w * 0.16f, h * 0.50f)
        )
    }
}

@Composable
fun EzraOrbVectorIcon(tint: Color, pulseScale: Float = 1f) {
    Canvas(modifier = Modifier.size(20.dp).scale(pulseScale)) {
        val r = size.minDimension * 0.44f
        val c = center
        drawCircle(
            color = tint.copy(alpha = 0.35f),
            radius = r,
            center = c,
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawArc(
            color = tint,
            startAngle = -60f,
            sweepAngle = 240f,
            useCenter = false,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = tint,
            radius = r * 0.32f,
            center = c
        )
    }
}

@Composable
fun AngryFaceVectorIcon(tint: Color) {
    Canvas(modifier = Modifier.size(13.dp)) {
        val r = size.minDimension * 0.45f
        val c = center
        val sw = 1.2.dp.toPx()
        // Outer face circle
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = sw))
        // Furrowed angry eyebrows
        drawLine(
            color = tint,
            start = Offset(c.x - r * 0.50f, c.y - r * 0.34f),
            end = Offset(c.x - r * 0.12f, c.y - r * 0.14f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(c.x + r * 0.50f, c.y - r * 0.34f),
            end = Offset(c.x + r * 0.12f, c.y - r * 0.14f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        // Eyes
        drawCircle(color = tint, radius = 0.9.dp.toPx(), center = Offset(c.x - r * 0.30f, c.y - r * 0.04f))
        drawCircle(color = tint, radius = 0.9.dp.toPx(), center = Offset(c.x + r * 0.30f, c.y - r * 0.04f))
        // Angry frown arc
        drawArc(
            color = tint,
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.40f, c.y + r * 0.24f),
            size = Size(r * 0.80f, r * 0.55f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun WorldGlobeVectorIcon(tint: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val r = size.minDimension * 0.42f
        val c = center
        val stroke = Stroke(width = 1.6.dp.toPx())
        // Outer circle
        drawCircle(color = tint, radius = r, center = c, style = stroke)
        // Horizontal equator line
        drawLine(
            color = tint,
            start = Offset(c.x - r, c.y),
            end = Offset(c.x + r, c.y),
            strokeWidth = 1.4.dp.toPx()
        )
        // Upper & lower latitude arcs
        drawLine(
            color = tint,
            start = Offset(c.x - r * 0.82f, c.y - r * 0.48f),
            end = Offset(c.x + r * 0.82f, c.y - r * 0.48f),
            strokeWidth = 1.2.dp.toPx()
        )
        drawLine(
            color = tint,
            start = Offset(c.x - r * 0.82f, c.y + r * 0.48f),
            end = Offset(c.x + r * 0.82f, c.y + r * 0.48f),
            strokeWidth = 1.2.dp.toPx()
        )
        // Vertical meridian ellipse (oval)
        drawOval(
            color = tint,
            topLeft = Offset(c.x - r * 0.46f, c.y - r),
            size = Size(r * 0.92f, r * 2f),
            style = stroke
        )
    }
}

@Composable
fun RadioVectorIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        drawLine(
            color = tint,
            start = Offset(w * 0.25f, h * 0.35f),
            end = Offset(w * 0.78f, h * 0.12f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.1f, h * 0.35f),
            size = Size(w * 0.8f, h * 0.52f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.33f, h * 0.61f),
            style = Stroke(width = 1.2.dp.toPx())
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.56f, h * 0.53f),
            end = Offset(w * 0.76f, h * 0.53f),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.56f, h * 0.69f),
            end = Offset(w * 0.76f, h * 0.69f),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun FocusLockScreen(
    task: TodoItem,
    remainingSeconds: Int,
    pulseAlpha: Float,
    onMarkCompleted: () -> Unit
) {
    val mins = (remainingSeconds / 60).toString().padStart(2, '0')
    val secs = (remainingSeconds % 60).toString().padStart(2, '0')
    val progress = remainingSeconds / (20f * 60f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "FOCUS LOCK ACTIVE",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "OTHER APPS BLOCKED FOR 20 MINS",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(210.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.15f),
                    style = Stroke(width = 4.dp.toPx())
                )
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$mins:$secs",
                    color = Color.White,
                    fontSize = 46.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Light
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "REMAINING",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    letterSpacing = 2.5.sp
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF121212))
                    .padding(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .alpha(pulseAlpha)
                        .background(color = Color.White, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = task.text,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${task.category} · Deep Focus Session (20m)",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onMarkCompleted)
            ) {
                Text(
                    text = "✓ Mark Task Completed",
                    color = Color.Black,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = "LOCKED UNTIL TIMER EXPIRES",
            color = Color.White.copy(alpha = 0.35f),
            fontSize = 10.5.sp,
            letterSpacing = 1.5.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun MusicampConnectedWidget(context: Context) {
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var isPlaying by remember { mutableStateOf(audioManager.isMusicActive) }
    var trackTitle by remember { mutableStateOf("Tap to open Music / Spotify") }
    var beatWaveBars by remember { mutableStateOf(List(10) { 3 }) }
    var shuffleOn by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val track = intent?.getStringExtra("track")
                val artist = intent?.getStringExtra("artist")
                if (!track.isNullOrBlank()) {
                    trackTitle = if (!artist.isNullOrBlank()) "$track - $artist" else track
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction("com.android.music.metachanged")
            addAction("com.android.music.playstatechanged")
            addAction("com.spotify.music.metadatachanged")
            addAction("com.spotify.music.playbackstatechanged")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val active = audioManager.isMusicActive
            isPlaying = active
            if (active) {
                beatWaveBars = List(10) { Random.nextInt(4, 21) }
                if (trackTitle.startsWith("Tap to")) {
                    trackTitle = "Apple Music / Spotify Active"
                }
                delay(550L)
            } else {
                beatWaveBars = List(10) { 3 }
                delay(3000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF121212))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .width(68.dp)
                    .height(24.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                beatWaveBars.forEach { h ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(h.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = trackTitle,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable { openMusicPlayer(context) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MusicampPillButton(
                label = "|<",
                modifier = Modifier.weight(1f),
                onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            )

            MusicampPillButton(
                label = if (isPlaying) "||" else "▶",
                modifier = Modifier.weight(1.25f),
                onClick = {
                    sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    isPlaying = !isPlaying
                }
            )

            MusicampPillButton(
                label = ">|",
                modifier = Modifier.weight(1f),
                onClick = { sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1.1f)
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(if (shuffleOn) Color.White else Color(0xFF242424))
                    .clickable { shuffleOn = !shuffleOn }
            ) {
                Text(
                    text = "SHUF",
                    color = if (shuffleOn) Color.Black else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MusicampPillButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(28.dp)
            .clip(CircleShape)
            .background(Color(0xFF242424))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DockIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

// --- FULL APP DRAWER (SHOWS BOTH PERSONAL & WORK PROFILE APPS WITH [WORK] BADGE) ---
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    apps: List<AppInfo>,
    isSelectionMode: Boolean,
    workHoursAutoPriority: Boolean,
    onUninstallApp: (AppInfo) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onClose: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val filteredApps = remember(apps, searchQuery, workHoursAutoPriority) {
        val base = if (searchQuery.isBlank()) apps
        else apps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                    (it.isWorkProfile && "work".contains(searchQuery, ignoreCase = true))
        }
        sortAppsByWorkHours(base, workHoursAutoPriority)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (isSelectionMode) "Select quick app..." else "Search personal & work apps...",
                        color = Color.White.copy(alpha = 0.45f)
                    )
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        val topApp = filteredApps.firstOrNull()
                        if (topApp != null) {
                            keyboardController?.hide()
                            onAppClick(topApp)
                        }
                    }
                ),
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    cursorColor = Color.White
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1C))
                    .clickable(onClick = onClose)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(filteredApps, key = { it.uniqueKey }) { app ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { if (!isSelectionMode) onUninstallApp(app) }
                        )
                        .padding(vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Light,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (app.isWorkProfile) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "WORK",
                                    color = Color.Black,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                }
            }
        }
    }
}

// --- MULTI-PROFILE APP LOADER & LAUNCHER (PERSONAL + ANDROID WORK PROFILE) ---
fun loadAllProfileApps(context: Context): List<AppInfo> {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
    val myUserHandle = Process.myUserHandle()
    val result = mutableListOf<AppInfo>()

    if (launcherApps != null && userManager != null) {
        val profiles = runCatching { launcherApps.profiles }.getOrElse { listOf(myUserHandle) }
        for (profile in profiles) {
            val isWork = profile != myUserHandle
            val serial = userManager.getSerialNumberForUser(profile)
            val activities = runCatching { launcherApps.getActivityList(null, profile) }.getOrElse { emptyList() }
            for (info in activities) {
                val pkg = info.componentName.packageName
                if (pkg == context.packageName) continue
                result.add(
                    AppInfo(
                        label = info.label.toString(),
                        packageName = pkg,
                        className = info.componentName.className,
                        userHandle = profile,
                        userSerialNumber = serial,
                        isWorkProfile = isWork
                    )
                )
            }
        }
    }

    if (result.isEmpty()) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        pm.queryIntentActivities(intent, 0).forEach { resolveInfo ->
            val pkg = resolveInfo.activityInfo.packageName
            if (pkg != context.packageName) {
                result.add(
                    AppInfo(
                        label = resolveInfo.loadLabel(pm).toString(),
                        packageName = pkg,
                        className = resolveInfo.activityInfo.name,
                        userHandle = myUserHandle,
                        userSerialNumber = 0L,
                        isWorkProfile = false
                    )
                )
            }
        }
    }

    return result
        .distinctBy { it.uniqueKey }
        .sortedWith(compareBy({ it.label.lowercase(Locale.ENGLISH) }, { it.isWorkProfile }))
}

fun launchAppInfo(context: Context, app: AppInfo) {
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    if (launcherApps != null) {
        val component = ComponentName(app.packageName, app.className)
        val launched = runCatching {
            launcherApps.startMainActivity(component, app.userHandle, null, null)
            true
        }.getOrDefault(false)
        if (launched) return
    }
    launchPackage(context, app.packageName)
}

suspend fun fetch3SentenceNewsSummaries(isTamil: Boolean): List<String> = withContext(Dispatchers.IO) {
    val summaries = mutableListOf<String>()
    runCatching {
        val timestamp = System.currentTimeMillis()
        val rssUrl = if (isTamil) {
            "https://news.google.com/rss?hl=ta&gl=IN&ceid=IN:ta&t=$timestamp"
        } else {
            "https://news.google.com/rss?hl=en-IN&gl=IN&ceid=IN:en&t=$timestamp"
        }
        val url = URL(rssUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            requestMethod = "GET"
            setRequestProperty("Cache-Control", "no-cache")
        }
        conn.inputStream.use { input ->
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(input, "UTF-8")
            var eventType = parser.eventType
            var insideItem = false
            var currentTitle = ""
            var currentDesc = ""

            while (eventType != XmlPullParser.END_DOCUMENT && summaries.size < 4) {
                if (eventType == XmlPullParser.START_TAG) {
                    when (parser.name.lowercase(Locale.ENGLISH)) {
                        "item" -> {
                            insideItem = true
                            currentTitle = ""
                            currentDesc = ""
                        }
                        "title" -> if (insideItem) currentTitle = parser.nextText().trim()
                        "description" -> if (insideItem) currentDesc = parser.nextText().trim()
                    }
                } else if (eventType == XmlPullParser.END_TAG && parser.name.equals("item", ignoreCase = true)) {
                    insideItem = false
                    val cleanTitle = currentTitle.substringBeforeLast(" - ").trim()
                    val plainDesc = currentDesc
                        .replace(Regex("<[^>]*>"), " ")
                        .replace("&nbsp;", " ")
                        .replace("&amp;", "&")
                        .replace("&quot;", "\"")
                        .replace(Regex("\\s+"), " ")
                        .trim()

                    if (cleanTitle.isNotEmpty()) {
                        val extraSentences = plainDesc
                            .split(Regex("(?<=[.!?])\\s+"))
                            .filter { it.length > 20 && !it.contains(cleanTitle.take(15), ignoreCase = true) }
                            .take(2)

                        val threeSentenceStory = if (extraSentences.size >= 2) {
                            "$cleanTitle. ${extraSentences[0]} ${extraSentences[1]}"
                        } else if (extraSentences.size == 1) {
                            val s3 = if (isTamil) "இது குறித்த கூடுதல் தகவல்கள் தொடர்ந்து வெளியாகி வருகின்றன." else "Further updates on this developing story are being monitored closely."
                            "$cleanTitle. ${extraSentences[0]} $s3"
                        } else {
                            val s2 = if (isTamil) "இந்தச் செய்தி தற்போது முக்கியத்துவம் பெற்று வருகிறது." else "Key developments on this report are unfolding across major networks."
                            val s3 = if (isTamil) "இதன் முழு விவரங்கள் விரைவில் எதிர்பார்க்கப்படுகின்றன." else "Authorities and analysts are tracking the impact closely."
                            "$cleanTitle. $s2 $s3"
                        }
                        summaries.add(threeSentenceStory)
                    }
                }
                eventType = parser.next()
            }
        }
    }
    if (summaries.isEmpty()) {
        if (isTamil) listOf("செய்திகள் கிடைக்கவில்லை.") else listOf("No fresh news available right now.")
    } else {
        summaries
    }
}

fun loadUserCategories(prefs: SharedPreferences): List<UserCategory> {
    val raw = prefs.getString("user_categories_v2", null) ?: return emptyList()
    val result = mutableListOf<UserCategory>()
    runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isNotEmpty()) {
                result.add(UserCategory(name = name, isHighImpact = obj.optBoolean("isHighImpact", true)))
            }
        }
    }
    return result
}

fun saveUserCategories(prefs: SharedPreferences, list: List<UserCategory>) {
    val arr = JSONArray()
    list.forEach { cat ->
        val obj = JSONObject().apply {
            put("name", cat.name)
            put("isHighImpact", cat.isHighImpact)
        }
        arr.put(obj)
    }
    prefs.edit().putString("user_categories_v2", arr.toString()).commit()
    schedulePublicBackup(prefs)
}

fun checkAndLoadTodayWorkSeconds(prefs: SharedPreferences, todayKey: String): Long {
    val savedDate = prefs.getString("work_date", "")
    return if (savedDate != todayKey) {
        prefs.edit()
            .putString("work_date", todayKey)
            .putLong("work_seconds_today", 0L)
            .apply()
        0L
    } else {
        prefs.getLong("work_seconds_today", 0L)
    }
}

fun saveDailyWorkHistory(prefs: SharedPreferences, dayStr: String, seconds: Long) {
    prefs.edit().putLong("work_hist_$dayStr", seconds).apply()
}

fun incrementDailyStat(prefs: SharedPreferences, key: String) {
    val current = prefs.getInt(key, 0)
    prefs.edit().putInt(key, current + 1).apply()
}

fun openPhonePeQrScanner(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage("com.phonepe.app")?.apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("phonepe://pay")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    } ?: Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay")).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
}

fun sendMediaKey(context: Context, keyCode: Int) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val eventTime = SystemClock.uptimeMillis()
    val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
    val upEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
    audioManager.dispatchMediaKeyEvent(downEvent)
    audioManager.dispatchMediaKeyEvent(upEvent)
}

fun openMusicPlayer(context: Context) {
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_APP_MUSIC)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
}

fun openDialer(context: Context) {
    val intent = Intent(Intent.ACTION_DIAL).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
    runCatching { context.startActivity(intent) }
}

fun openMessages(context: Context) {
    val defaultSmsPkg = Telephony.Sms.getDefaultSmsPackage(context)
    if (defaultSmsPkg != null) {
        launchPackage(context, defaultSmsPkg)
    } else {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MESSAGING)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }
}

fun openBrowser(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
}

fun launchPackage(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    if (intent != null) {
        runCatching { context.startActivity(intent) }
    }
}

fun saveTodos(prefs: SharedPreferences, prefKey: String, list: List<TodoItem>) {
    val array = JSONArray()
    list.forEach { item ->
        val obj = JSONObject().apply {
            put("id", item.id)
            put("text", item.text)
            put("category", item.category)
            put("plannedMinutes", item.plannedMinutes)
            put("blocker", item.blocker)
            put("createdAtMs", item.createdAtMs)
            put("completedAtMs", item.completedAtMs)
            put("isDailyRepeat", item.isDailyRepeat)
            put("reminderTime", item.reminderTime)
        }
        array.put(obj)
    }
    prefs.edit().putString(prefKey, array.toString()).commit()
    schedulePublicBackup(prefs)
}

fun loadTodos(prefs: SharedPreferences, prefKey: String): List<TodoItem> {
    val raw = prefs.getString(prefKey, null) ?: return emptyList()
    val result = mutableListOf<TodoItem>()
    runCatching {
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            runCatching {
                val obj = array.getJSONObject(i)
                val text = obj.optString("text", "").trim()
                if (text.isNotEmpty()) {
                    result.add(
                        TodoItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            text = text,
                            category = obj.optString("category", "General"),
                            plannedMinutes = obj.optInt("plannedMinutes", 30),
                            blocker = obj.optString("blocker", "None"),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                            completedAtMs = obj.optLong("completedAtMs", 0L),
                            isDailyRepeat = obj.optBoolean("isDailyRepeat", false),
                            reminderTime = obj.optString("reminderTime", "")
                        )
                    )
                }
            }
        }
    }
    return result
}

fun saveEvents(prefs: SharedPreferences, list: List<EventItem>, prefKey: String = "saved_events_v2") {
    val array = JSONArray()
    list.forEach { item ->
        val obj = JSONObject().apply {
            put("id", item.id)
            put("title", item.title)
            put("startTime", item.startTime)
            put("endTime", item.endTime)
            put("isCompleted", item.isCompleted)
            put("completedAtMs", item.completedAtMs)
            put("isDailyRepeat", item.isDailyRepeat)
        }
        array.put(obj)
    }
    prefs.edit().putString(prefKey, array.toString()).commit()
    schedulePublicBackup(prefs)
}

fun loadEvents(prefs: SharedPreferences, prefKey: String = "saved_events_v2"): List<EventItem> {
    val raw = prefs.getString(prefKey, null) ?: return emptyList()
    val result = mutableListOf<EventItem>()
    runCatching {
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            runCatching {
                val obj = array.getJSONObject(i)
                val title = obj.optString("title", "").trim()
                if (title.isNotEmpty()) {
                    result.add(
                        EventItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            title = title,
                            startTime = obj.optString("startTime", "12:00"),
                            endTime = obj.optString("endTime", ""),
                            isCompleted = obj.optBoolean("isCompleted", false),
                            completedAtMs = obj.optLong("completedAtMs", 0L),
                            isDailyRepeat = obj.optBoolean("isDailyRepeat", false)
                        )
                    )
                }
            }
        }
    }
    return result
}


// --- MINIMALIST PURE-BLACK LAUNCH SPLASH SCREEN ---
@Composable
fun MinimalSplashScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Custom Vector Monogram Mark
            Canvas(modifier = Modifier.size(64.dp)) {
                val r = size.minDimension * 0.44f
                drawCircle(
                    color = Color.White.copy(alpha = 0.2f),
                    radius = r,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = center
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "MINIMAL LAUNCHER",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "FOCUS · CLARITY · ZERO CLUTTER",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 9.5.sp,
                letterSpacing = 2.sp
            )
        }
    }
}

// --- CONTROL CENTER: ONE-TAP DEFAULT LAUNCHER, PERMISSIONS, CATEGORY MANAGER & UNINSTALL-SAFE BACKUP ---
@Composable
fun ControlCenterAndBackupScreen(
    context: Context,
    activity: Activity,
    prefs: SharedPreferences,
    userCategories: List<UserCategory>,
    workHoursAutoPriority: Boolean,
    showChartsWidget: Boolean,
    enableWellnessPopups: Boolean,
    enableSwipeQr: Boolean,
    ezraEnabled: Boolean,
    ezraQuietHours: Boolean,
    ezraProactiveMode: Boolean,
    ezraTwoWayFollowUp: Boolean,
    ezraApiKey: String,
    onToggleEzraProactive: (Boolean) -> Unit,
    onToggleEzraFollowUp: (Boolean) -> Unit,
    onSaveEzraApiKey: (String) -> Unit,
    onToggleEzraEnabled: (Boolean) -> Unit,
    onToggleEzraQuietHours: (Boolean) -> Unit,
    onToggleWorkHoursPriority: (Boolean) -> Unit,
    onToggleCharts: (Boolean) -> Unit,
    onToggleWellness: (Boolean) -> Unit,
    onToggleSwipeQr: (Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onBackupExported: (String) -> Unit,
    onBackupRestored: () -> Unit,
    onClose: () -> Unit
) {
    val isDefaultHome = remember { isAppDefaultLauncher(context) }

    // File Picker to Restore Backup JSON from Anywhere on Device
    val restorePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val ok = importBackupFromUri(context, prefs, uri)
            if (ok) {
                onBackupRestored()
            } else {
                onBackupExported("Invalid backup file selected.")
            }
        }
    }

    // File Creator to Export Backup JSON Anywhere
    val exportPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val ok = exportBackupToUri(context, prefs, uri)
            if (ok) {
                onBackupExported("Backup exported successfully!")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Launcher Control Hub",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1C))
                    .clickable(onClick = onClose)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. ONE-TAP DEFAULT LAUNCHER & PERMISSIONS SETUP
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141414))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1. ONE-TAP LAUNCHER & PERMISSIONS",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = if (isDefaultHome) "Status: ✓ Active Default Home Launcher" else "Status: Not set as Default Launcher yet",
                        color = if (isDefaultHome) Color.White else Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )

                    // Direct One-Tap System Role / Home Chooser Prompt
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { promptSetDefaultLauncher(context, activity) }
                    ) {
                        Text(
                            text = "Set as Default Home Launcher →",
                            color = Color.Black,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF242424))
                                .clickable {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                        ) {
                            Text("App Permissions", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF242424))
                                .clickable {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                        ) {
                            Text("Battery Unrestricted", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 1B. LAUNCHER BEHAVIOR & WORK-HOURS AUTO-PRIORITY
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141414))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "LAUNCHER CONTROLS & SMART SORTING",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    ControlHubSwitchRow(
                        title = "Work-Hours Auto-Priority",
                        subtitle = "Sort Work apps first 9:30 AM – 6:30 PM; Personal apps after",
                        checked = workHoursAutoPriority,
                        onCheckedChange = onToggleWorkHoursPriority
                    )
                    ControlHubSwitchRow(
                        title = "Home Performance Charts",
                        subtitle = "Display 7-Day Velocity & Daily Goal cards on Home",
                        checked = showChartsWidget,
                        onCheckedChange = onToggleCharts
                    )
                    ControlHubSwitchRow(
                        title = "20m+ Wellness Pop-Ups",
                        subtitle = "Hydration, breathing & stretch prompts during long streaks",
                        checked = enableWellnessPopups,
                        onCheckedChange = onToggleWellness
                    )
                    ControlHubSwitchRow(
                        title = "Right-Swipe PhonePe QR",
                        subtitle = "Swipe right on Home to open UPI QR scanner",
                        checked = enableSwipeQr,
                        onCheckedChange = onToggleSwipeQr
                    )
                    ControlHubSwitchRow(
                        title = "Ezra Voice Companion",
                        subtitle = "Tap orb for voice commands; long-press for daily briefing",
                        checked = ezraEnabled,
                        onCheckedChange = onToggleEzraEnabled
                    )
                    ControlHubSwitchRow(
                        title = "Ezra Quiet Hours (10 PM – 7 AM)",
                        subtitle = "Mute Ezra's voice at night and show text-only strip",
                        checked = ezraQuietHours,
                        onCheckedChange = onToggleEzraQuietHours
                    )
                    ControlHubSwitchRow(
                        title = "Ezra Proactive Co-Worker",
                        subtitle = "Distraction catch, stale-task splits & 6:30 PM shift handover",
                        checked = ezraProactiveMode,
                        onCheckedChange = onToggleEzraProactive
                    )
                    ControlHubSwitchRow(
                        title = "Ezra Two-Way Voice Follow-Up",
                        subtitle = "Auto-listen for Yes/No answers after Ezra asks a question",
                        checked = ezraTwoWayFollowUp,
                        onCheckedChange = onToggleEzraFollowUp
                    )
                    var apiKeyInput by remember(ezraApiKey) { mutableStateOf(ezraApiKey) }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "EZRA AI BRAIN (OPTIONAL GEMINI API KEY)",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            placeholder = { Text("Paste Gemini API key for full AI chat...", color = Color.White.copy(alpha = 0.4f), fontSize = 11.5.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    onSaveEzraApiKey(apiKeyInput)
                                    onBackupExported(if (apiKeyInput.isBlank()) "Ezra set to Offline Casual Mode" else "Ezra AI Brain activated!")
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text("Save", color = Color.Black, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. UNINSTALL-SAFE LOCAL BACKUP & RESTORE
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141414))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. UNINSTALL-SAFE LOCAL BACKUP & RESTORE",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Saves all Tasks, Completed Archive, Timeline Events, Categories & Work Hours to Documents/MinimalLauncherBackup so data survives uninstalls.",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.5.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    val saved = autoSyncPublicBackup(context, prefs)
                                    if (saved) {
                                        onBackupExported("Saved to Documents/MinimalLauncherBackup/launcher_backup.json")
                                    } else {
                                        exportPickerLauncher.launch("minimal_launcher_backup.json")
                                    }
                                }
                        ) {
                            Text("Save Local Backup", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF242424))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    val restored = autoRestoreFromPublicBackup(context, prefs)
                                    if (restored) {
                                        onBackupRestored()
                                    } else {
                                        restorePickerLauncher.launch(arrayOf("application/json", "*/*"))
                                    }
                                }
                        ) {
                            Text("Restore Data", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        text = "Pick custom backup file from storage →",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clickable { restorePickerLauncher.launch(arrayOf("application/json", "*/*")) }
                            .padding(top = 2.dp)
                    )
                }
            }

            // 3. MANAGE & DELETE USER CATEGORIES
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141414))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "3. MANAGE CATEGORIES (${userCategories.size})",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    if (userCategories.isEmpty()) {
                        Text(
                            text = "No custom categories created yet.",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                    } else {
                        userCategories.forEach { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1E1E1E))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = cat.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (cat.isHighImpact) "High-Impact" else "Admin / Busy",
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCategory(cat.name) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Category",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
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

// --- ONE-TAP DEFAULT LAUNCHER HELPER ---
fun isAppDefaultLauncher(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
    val resolveInfo = context.packageManager.resolveActivity(intent, 0)
    return resolveInfo?.activityInfo?.packageName == context.packageName
}

fun promptSetDefaultLauncher(context: Context, activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
            val roleIntent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            runCatching {
                activity.startActivityForResult(roleIntent, 9001)
                return
            }
        }
    }
    val homeSettingsIntent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(homeSettingsIntent) }
}

// --- UNINSTALL-SAFE PUBLIC STORAGE BACKUP & RESTORE (SURVIVES MULTIPLE UNINSTALLS/REINSTALLS) ---
fun buildFullBackupJson(prefs: SharedPreferences): String {
    val root = JSONObject()
    root.put("version", 1)
    root.put("exportedAtMs", System.currentTimeMillis())
    root.put("user_categories_v2", prefs.getString("user_categories_v2", "[]"))
    root.put("saved_todos", prefs.getString("saved_todos", "[]"))
    root.put("completed_todos", prefs.getString("completed_todos", "[]"))
    root.put("saved_events_v2", prefs.getString("saved_events_v2", "[]"))
    root.put("completed_events_v2", prefs.getString("completed_events_v2", "[]"))
    root.put("work_date", prefs.getString("work_date", LocalDate.now().toString()))
    root.put("work_seconds_today", prefs.getLong("work_seconds_today", 0L))
    root.put("cfg_show_charts", prefs.getBoolean("cfg_show_charts", true))
    root.put("cfg_show_music", prefs.getBoolean("cfg_show_music", false))
    root.put("cfg_wellness_popups", prefs.getBoolean("cfg_wellness_popups", true))
    root.put("cfg_swipe_qr", prefs.getBoolean("cfg_swipe_qr", true))
    root.put("cfg_work_hours_priority", prefs.getBoolean("cfg_work_hours_priority", true))
    root.put("cfg_ezra_enabled", prefs.getBoolean("cfg_ezra_enabled", true))
    root.put("cfg_ezra_quiet_hours", prefs.getBoolean("cfg_ezra_quiet_hours", true))
    root.put("cfg_ezra_proactive", prefs.getBoolean("cfg_ezra_proactive", true))
    root.put("cfg_ezra_followup", prefs.getBoolean("cfg_ezra_followup", true))
    root.put("cat_app_map_v1", prefs.getString("cat_app_map_v1", "{}"))
    root.put("cfg_focus_mins", prefs.getInt("cfg_focus_mins", 20))
    root.put("news_lang_tamil", prefs.getBoolean("news_lang_tamil", false))

    val historyObj = JSONObject()
    prefs.all.forEach { (k, v) ->
        if (k.startsWith("work_hist_") || k.startsWith("added_count_") || k.startsWith("completed_count_")) {
            historyObj.put(k, v)
        }
    }
    root.put("analytics_history", historyObj)
    return root.toString(2)
}

fun applyFullBackupJson(prefs: SharedPreferences, jsonStr: String): Boolean {
    return runCatching {
        val root = JSONObject(jsonStr)
        val editor = prefs.edit()
        if (root.has("user_categories_v2")) editor.putString("user_categories_v2", root.getString("user_categories_v2"))
        if (root.has("saved_todos")) editor.putString("saved_todos", root.getString("saved_todos"))
        if (root.has("completed_todos")) editor.putString("completed_todos", root.getString("completed_todos"))
        if (root.has("saved_events_v2")) editor.putString("saved_events_v2", root.getString("saved_events_v2"))
        if (root.has("completed_events_v2")) editor.putString("completed_events_v2", root.getString("completed_events_v2"))
        if (root.has("work_date")) editor.putString("work_date", root.getString("work_date"))
        if (root.has("work_seconds_today")) editor.putLong("work_seconds_today", root.getLong("work_seconds_today"))
        if (root.has("cfg_show_charts")) editor.putBoolean("cfg_show_charts", root.getBoolean("cfg_show_charts"))
        if (root.has("cfg_show_music")) editor.putBoolean("cfg_show_music", root.getBoolean("cfg_show_music"))
        if (root.has("cfg_wellness_popups")) editor.putBoolean("cfg_wellness_popups", root.getBoolean("cfg_wellness_popups"))
        if (root.has("cfg_swipe_qr")) editor.putBoolean("cfg_swipe_qr", root.getBoolean("cfg_swipe_qr"))
        if (root.has("cfg_work_hours_priority")) editor.putBoolean("cfg_work_hours_priority", root.getBoolean("cfg_work_hours_priority"))
        if (root.has("cfg_ezra_enabled")) editor.putBoolean("cfg_ezra_enabled", root.getBoolean("cfg_ezra_enabled"))
        if (root.has("cfg_ezra_quiet_hours")) editor.putBoolean("cfg_ezra_quiet_hours", root.getBoolean("cfg_ezra_quiet_hours"))
        if (root.has("cfg_ezra_proactive")) editor.putBoolean("cfg_ezra_proactive", root.getBoolean("cfg_ezra_proactive"))
        if (root.has("cfg_ezra_followup")) editor.putBoolean("cfg_ezra_followup", root.getBoolean("cfg_ezra_followup"))
        if (root.has("cat_app_map_v1")) editor.putString("cat_app_map_v1", root.getString("cat_app_map_v1"))
        if (root.has("cfg_focus_mins")) editor.putInt("cfg_focus_mins", root.getInt("cfg_focus_mins"))
        if (root.has("news_lang_tamil")) editor.putBoolean("news_lang_tamil", root.getBoolean("news_lang_tamil"))
        if (root.has("hub_trigger_focus_id")) editor.putString("hub_trigger_focus_id", root.getString("hub_trigger_focus_id"))
        if (root.has("hub_timer_cmd")) editor.putString("hub_timer_cmd", root.getString("hub_timer_cmd"))

        val historyObj = root.optJSONObject("analytics_history")
        if (historyObj != null) {
            val keys = historyObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = historyObj.get(k)
                when (v) {
                    is Long -> editor.putLong(k, v)
                    is Int -> if (k.startsWith("work_hist_")) editor.putLong(k, v.toLong()) else editor.putInt(k, v)
                }
            }
        }
        editor.apply()
        true
    }.getOrDefault(false)
}

fun autoSyncPublicBackup(context: Context, prefs: SharedPreferences): Boolean {
    val jsonStr = buildFullBackupJson(prefs)
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relPath = "${Environment.DIRECTORY_DOCUMENTS}/MinimalLauncherBackup"
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf("%MinimalLauncherBackup%", "launcher_backup.json")
            resolver.delete(MediaStore.Files.getContentUri("external"), selection, selectionArgs)

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "launcher_backup.json")
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
            }
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonStr.toByteArray(Charsets.UTF_8))
                }
                true
            } else false
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "MinimalLauncherBackup")
            if (!dir.exists()) dir.mkdirs()
            File(dir, "launcher_backup.json").writeText(jsonStr, Charsets.UTF_8)
            true
        }
    }.getOrDefault(false)
}

fun autoRestoreFromPublicBackup(context: Context, prefs: SharedPreferences): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf("%MinimalLauncherBackup%", "launcher_backup.json")
            resolver.query(
                MediaStore.Files.getContentUri("external"),
                arrayOf(MediaStore.MediaColumns._ID),
                selection,
                selectionArgs,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    val uri = Uri.withAppendedPath(MediaStore.Files.getContentUri("external"), id.toString())
                    val text = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (!text.isNullOrBlank()) {
                        return applyFullBackupJson(prefs, text)
                    }
                }
            }
            false
        } else {
            val file = File(
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "MinimalLauncherBackup"),
                "launcher_backup.json"
            )
            if (file.exists()) {
                applyFullBackupJson(prefs, file.readText(Charsets.UTF_8))
            } else false
        }
    }.getOrDefault(false)
}

fun exportBackupToUri(context: Context, prefs: SharedPreferences, uri: Uri): Boolean {
    return runCatching {
        val jsonStr = buildFullBackupJson(prefs)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(jsonStr.toByteArray(Charsets.UTF_8))
        }
        true
    }.getOrDefault(false)
}

fun importBackupFromUri(context: Context, prefs: SharedPreferences, uri: Uri): Boolean {
    return runCatching {
        val jsonStr = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        if (!jsonStr.isNullOrBlank()) applyFullBackupJson(prefs, jsonStr) else false
    }.getOrDefault(false)
}


@Composable
fun ControlHubSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 10.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color.White,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFF2B2B2B)
            )
        )
    }
}

fun isCurrentlyWorkHours(): Boolean {
    val now = LocalTime.now()
    val start = LocalTime.of(9, 30)
    val end = LocalTime.of(18, 30)
    return !now.isBefore(start) && !now.isAfter(end)
}

fun sortAppsByWorkHours(apps: List<AppInfo>, autoPriorityEnabled: Boolean): List<AppInfo> {
    if (!autoPriorityEnabled) {
        return apps.sortedWith(compareBy({ it.label.lowercase(Locale.ENGLISH) }, { it.isWorkProfile }))
    }
    val workHours = isCurrentlyWorkHours()
    return if (workHours) {
        apps.sortedWith(compareByDescending<AppInfo> { it.isWorkProfile }.thenBy { it.label.lowercase(Locale.ENGLISH) })
    } else {
        apps.sortedWith(compareBy<AppInfo> { it.isWorkProfile }.thenBy { it.label.lowercase(Locale.ENGLISH) })
    }
}

fun uninstallApp(context: Context, app: AppInfo) {
    val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:${app.packageName}")
        putExtra("android.intent.extra.USER", app.userHandle)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
}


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


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HalfMoonRotaryWheel(
    ezraEnabled: Boolean,
    isEzraListening: Boolean,
    isEzraSpeaking: Boolean,
    ezraRmsLevel: Float,
    pulseScale: Float,
    hasCustomApp: Boolean,
    customAppLabel: String,
    onEzraClick: () -> Unit,
    onEzraLongClick: () -> Unit,
    onSearchClick: () -> Unit,
    onDialerClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onBrowserClick: () -> Unit,
    onCustomAppClick: () -> Unit,
    onCustomAppLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // 6 Slots around 360° (60° per wedge) -> 3 wedge sectors visible in the top half-moon dome
    val slotIds = remember(ezraEnabled) {
        if (ezraEnabled) {
            listOf("EZRA", "SEARCH", "MESSAGES", "BROWSER", "CUSTOM", "DIALER")
        } else {
            listOf("SEARCH", "MESSAGES", "BROWSER", "CUSTOM", "DIALER", "SEARCH")
        }
    }
    val slotCount = slotIds.size
    val stepDeg = 360f / slotCount

    val rotationDeg = remember { Animatable(0f) }
    var lastSnappedIndex by remember { mutableIntStateOf(0) }

    fun normalizedIndex(deg: Float): Int {
        val raw = ((-deg) / stepDeg).roundToInt()
        return ((raw % slotCount) + slotCount) % slotCount
    }

    fun slotShortLabel(slotId: String): String = when (slotId) {
        "EZRA" -> if (isEzraListening) "LISTEN" else "EZRA"
        "SEARCH" -> "SEARCH"
        "DIALER" -> "PHONE"
        "MESSAGES" -> "MAIL"
        "BROWSER" -> "WEB"
        "CUSTOM" -> customAppLabel.uppercase(Locale.ENGLISH).take(7)
        else -> ""
    }

    val activeIndex = normalizedIndex(rotationDeg.value)
    // Next two hidden slots on the bottom half (previewed subtly inside the bottom recessed hub)
    val hiddenLeftIdx = (activeIndex + 2) % slotCount
    val hiddenRightIdx = (activeIndex + 3) % slotCount

    BoxWithConstraints(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .pointerInput(slotCount) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val targetStep = (rotationDeg.value / stepDeg).roundToInt() * stepDeg
                        scope.launch {
                            rotationDeg.animateTo(
                                targetValue = targetStep,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        val targetStep = (rotationDeg.value / stepDeg).roundToInt() * stepDeg
                        scope.launch {
                            rotationDeg.animateTo(
                                targetStep,
                                spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val newDeg = rotationDeg.value + (dragAmount * 0.36f)
                        scope.launch {
                            rotationDeg.snapTo(newDeg)
                        }
                        val idx = normalizedIndex(newDeg)
                        if (idx != lastSnappedIndex) {
                            lastSnappedIndex = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                )
            }
    ) {
        val outerRadiusDp = maxWidth / 2f
        val innerHubRadiusDp = outerRadiusDp * 0.30f
        val itemRingRadiusDp = outerRadiusDp * 0.67f
        val pivotYOffsetDp = 0.dp
        val domeHeightDp = outerRadiusDp + 2.dp

        // 1. Segmented Half-Moon Wedge Dome + Rotating Radial Dividers + Active Center Glow
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(domeHeightDp)
        ) {
            val outerR = outerRadiusDp.toPx()
            val innerR = innerHubRadiusDp.toPx()
            val cx = size.width / 2f
            val cy = size.height + pivotYOffsetDp.toPx()
            val centerPt = Offset(cx, cy)

            // Outer dark charcoal half-moon dome fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E2024), Color(0xFF111316)),
                    center = centerPt,
                    radius = outerR
                ),
                radius = outerR,
                center = centerPt
            )

            // Subtle spotlight highlight on the active top-center 60° wedge (-120° to -60°)
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.03f)
                    ),
                    center = Offset(cx, cy - outerR * 0.65f),
                    radius = outerR * 0.65f
                ),
                startAngle = -120f,
                sweepAngle = 60f,
                useCenter = true,
                topLeft = Offset(cx - outerR, cy - outerR),
                size = Size(outerR * 2f, outerR * 2f)
            )

            // Rotating radial wedge divider lines (6 dividers, 60° apart, offset by 30° from icons)
            for (i in 0 until slotCount) {
                val dividerAngleDeg = -90.0 + (i * stepDeg) + (stepDeg / 2.0) + rotationDeg.value
                val rad = dividerAngleDeg * PI / 180.0
                val startX = cx + (cos(rad) * innerR).toFloat()
                val startY = cy + (sin(rad) * innerR).toFloat()
                val endX = cx + (cos(rad) * outerR).toFloat()
                val endY = cy + (sin(rad) * outerR).toFloat()
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Crisp outer rim arc
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = outerR,
                center = centerPt,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Inner recessed bottom dome (holds subtle preview icons of hidden apps)
            drawCircle(
                color = Color(0xFF0A0B0D),
                radius = innerR,
                center = centerPt
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = innerR,
                center = centerPt,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // 2. Rotating Wedge Icons & Labels (3 Visible in Top Half-Moon, Remaining 3 Rise Smoothly from Below)
        slotIds.forEachIndexed { idx, slotId ->
            val rawAngle = (idx * stepDeg) + rotationDeg.value
            val normAngle = ((rawAngle % 360f) + 540f) % 360f - 180f // 0° = top-center
            val distFromCenter = abs(normAngle)

            if (distFromCenter <= 105f) {
                val rad = normAngle * PI / 180.0
                val xOffsetDp = (sin(rad) * itemRingRadiusDp.value).dp
                // Position measured upward from bottom pivot
                val yFromBottomDp = (cos(rad) * itemRingRadiusDp.value).dp - pivotYOffsetDp

                val isCenter = distFromCenter < 24f
                val alpha = when {
                    distFromCenter <= 64f -> 1f
                    else -> ((105f - distFromCenter) / 41f).coerceIn(0f, 1f)
                }
                val itemScale = when {
                    distFromCenter <= 25f -> 1.08f - (distFromCenter / 25f) * 0.08f
                    distFromCenter <= 65f -> 1.0f - ((distFromCenter - 25f) / 40f) * 0.12f
                    else -> 0.88f - ((distFromCenter - 65f) / 40f) * 0.18f
                }.coerceIn(0.68f, 1.12f)

                val isEzraSlot = slotId == "EZRA"
                val isEzraActive = isEzraSlot && (isEzraListening || isEzraSpeaking)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = xOffsetDp, y = -(yFromBottomDp - 28.dp))
                        .scale(itemScale)
                        .alpha(alpha)
                        .combinedClickable(
                            onClick = {
                                if (isCenter) {
                                    when (slotId) {
                                        "EZRA" -> onEzraClick()
                                        "SEARCH" -> onSearchClick()
                                        "DIALER" -> onDialerClick()
                                        "MESSAGES" -> onMessagesClick()
                                        "BROWSER" -> onBrowserClick()
                                        "CUSTOM" -> onCustomAppClick()
                                    }
                                } else {
                                    val delta = -normAngle
                                    scope.launch {
                                        rotationDeg.animateTo(
                                            targetValue = rotationDeg.value + delta,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessLow
                                            )
                                        )
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onLongClick = {
                                if (isCenter) {
                                    when (slotId) {
                                        "EZRA" -> onEzraLongClick()
                                        "CUSTOM" -> onCustomAppLongClick()
                                    }
                                }
                            }
                        )
                ) {
                    // Circular Icon Container with Glow Ring for Active Center Slot
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (isCenter) 52.dp else 44.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isEzraActive -> Color.White
                                    isCenter -> Color(0xFF23262C)
                                    else -> Color(0xFF1A1C21)
                                }
                            )
                            .border(
                                width = if (isCenter) 1.6.dp else 1.dp,
                                color = if (isCenter) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                    ) {
                        val iconTint = if (isEzraActive) Color.Black else Color.White
                        when (slotId) {
                            "EZRA" -> EzraOrbVectorIcon(
                                tint = iconTint,
                                pulseScale = if (isEzraListening) (1f + ezraRmsLevel * 0.35f) else if (isEzraSpeaking) pulseScale else 1f
                            )
                            "SEARCH" -> Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            "DIALER" -> Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Dialer",
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                            "MESSAGES" -> Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = "Messages",
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                            "BROWSER" -> WorldGlobeVectorIcon(tint = iconTint)
                            "CUSTOM" -> Icon(
                                imageVector = if (hasCustomApp) Icons.Default.Star else Icons.Default.Add,
                                contentDescription = "Custom App",
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = slotShortLabel(slotId),
                        color = if (isCenter) Color.White else Color.White.copy(alpha = 0.65f),
                        fontSize = if (isCenter) 10.sp else 9.sp,
                        fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.9.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // 3. Subtle Bottom Recessed Hub Preview (Shows 2 hidden apps tucked below; tap to spin them up)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            listOf(hiddenLeftIdx, hiddenRightIdx).forEach { hiddenIdx ->
                val hiddenId = slotIds[hiddenIdx]
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable {
                            val rawAngle = (hiddenIdx * stepDeg) + rotationDeg.value
                            val normAngle = ((rawAngle % 360f) + 540f) % 360f - 180f
                            scope.launch {
                                rotationDeg.animateTo(
                                    targetValue = rotationDeg.value - normAngle,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                ) {
                    val dimTint = Color.White.copy(alpha = 0.35f)
                    when (hiddenId) {
                        "EZRA" -> EzraOrbVectorIcon(tint = dimTint, pulseScale = 0.72f)
                        "SEARCH" -> Icon(Icons.Default.Search, contentDescription = null, tint = dimTint, modifier = Modifier.size(14.dp))
                        "DIALER" -> Icon(Icons.Default.Call, contentDescription = null, tint = dimTint, modifier = Modifier.size(14.dp))
                        "MESSAGES" -> Icon(Icons.Default.Email, contentDescription = null, tint = dimTint, modifier = Modifier.size(14.dp))
                        "BROWSER" -> Icon(Icons.Default.Star, contentDescription = null, tint = dimTint, modifier = Modifier.size(14.dp))
                        else -> Icon(Icons.Default.Star, contentDescription = null, tint = dimTint, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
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
            .background(Color.Black)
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
