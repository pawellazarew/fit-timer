package io.github.pawellazarew.fittimer

import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONObject

private val Night = Color(0xFF11151A)
private val Panel = Color(0xFF1D232A)
private val Outline = Color(0xFF3D4752)
private val Ink = Color(0xFFF1F4F7)
private val Muted = Color(0xFFB0BAC5)
private val Lime = Color(0xFFC5F064)
private val Sky = Color(0xFF9CDFFF)

class MainActivity : ComponentActivity() {
    private var foreground by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        foreground = true
    }

    override fun onPause() {
        foreground = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val preferences = getSharedPreferences("fit-timer", MODE_PRIVATE)
        val initialIntervals = runCatching {
            Intervals.fromJson(JSONObject(preferences.getString("intervals", "").orEmpty()))
        }.getOrDefault(Intervals())
        val initialWorkout = runCatching {
            Workout.fromJson(JSONObject(preferences.getString("workout", "").orEmpty()))
        }.getOrNull()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Lime, onPrimary = Night, surface = Panel, onSurface = Ink)) {
                FitTimer(
                    initialIntervals = initialIntervals,
                    initialWorkout = initialWorkout,
                    initialSound = preferences.getBoolean("sound", true),
                    foreground = foreground,
                    play = { phase ->
                        MediaPlayer.create(this, phase.sound)?.apply {
                            setOnCompletionListener { it.release() }
                            start()
                        }
                    },
                    saveIntervals = { preferences.edit().putString("intervals", it.toJson().toString()).apply() },
                    saveWorkout = { preferences.edit().putString("workout", it?.toJson()?.toString()).apply() },
                    saveSound = { preferences.edit().putBoolean("sound", it).apply() }
                )
            }
        }
    }
}

@Composable
private fun FitTimer(
    initialIntervals: Intervals,
    initialWorkout: Workout?,
    initialSound: Boolean,
    foreground: Boolean,
    play: (Phase) -> Unit,
    saveIntervals: (Intervals) -> Unit,
    saveWorkout: (Workout?) -> Unit,
    saveSound: (Boolean) -> Unit
) {
    var intervals by remember { mutableStateOf(initialIntervals) }
    var workout by remember { mutableStateOf(initialWorkout) }
    var sound by remember { mutableStateOf(initialSound) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmStop by remember { mutableStateOf(false) }
    val frame = workout?.frame(now)
    val soundEnabled by rememberUpdatedState(sound)

    LaunchedEffect(workout, foreground) {
        val currentWorkout = workout ?: return@LaunchedEffect
        if (!foreground || currentWorkout.pausedAt != null) return@LaunchedEffect
        now = System.currentTimeMillis()
        var previous = currentWorkout.frame(now)
        while (previous.phase != Phase.Finished) {
            delay(100)
            val timestamp = System.currentTimeMillis()
            val next = currentWorkout.frame(timestamp)
            if (soundEnabled && (next.phase != previous.phase || next.round != previous.round)) play(next.phase)
            previous = next
            now = timestamp
        }
    }

    fun changeWorkout(value: Workout?) {
        workout = value
        saveWorkout(value)
    }

    BackHandler(enabled = frame != null) {
        if (frame?.phase == Phase.Finished) changeWorkout(null) else confirmStop = true
    }

    Box(Modifier.fillMaxSize().background(Night).windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("ϟ", color = Lime, fontWeight = FontWeight.Black, fontSize = 31.sp)
                Text(
                    "FitTimer", color = Ink, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 9.dp).semantics { heading() }
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        sound = !sound
                        saveSound(sound)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).background(Panel, CircleShape)
                ) {
                    Text(if (sound) "Звук вкл." else "Звук выкл.", color = Ink)
                }
            }

            when (frame?.phase) {
                null -> Setup(
                    intervals = intervals,
                    change = { intervals = it; saveIntervals(it) },
                    start = {
                        now = System.currentTimeMillis()
                        changeWorkout(Workout(intervals, now))
                        if (sound) play(Phase.Work)
                    }
                )
                Phase.Finished -> Column(
                    Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text("✓", color = Lime, fontSize = 65.sp)
                    Text(
                        "Тренировка завершена", color = Ink, style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                    Text("${intervals.rounds} раундов · ${clock(intervals.total)}", color = Muted)
                    MainButton("К интервалам", Lime) { changeWorkout(null) }
                }
                else -> Training(
                    frame = frame,
                    roundCount = workout?.intervals?.rounds ?: intervals.rounds,
                    paused = workout?.pausedAt != null,
                    togglePause = {
                        now = System.currentTimeMillis()
                        changeWorkout(workout?.togglePause(now))
                    },
                    stop = { confirmStop = true }
                )
            }
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("Завершить тренировку?") },
            confirmButton = {
                TextButton(onClick = { confirmStop = false; changeWorkout(null) }) { Text("Завершить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) { Text("Вернуться") }
            }
        )
    }
}

@Composable
private fun Setup(intervals: Intervals, change: (Intervals) -> Unit, start: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("Интервалы", color = Ink, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text("Тренировка займёт ${clock(intervals.total)}", color = Muted)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Preset("40 / 20", intervals == Intervals()) { change(Intervals()) }
        Preset("Табата", intervals == Intervals(20, 10, 8)) { change(Intervals(20, 10, 8)) }
    }

    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp)) {
        Setting("Работа", intervals.work, " с", 5..180, 5, Lime) { change(intervals.copy(work = it)) }
        HorizontalDivider(color = Outline)
        Setting("Отдых", intervals.rest, " с", 5..120, 5, Sky) { change(intervals.copy(rest = it)) }
        HorizontalDivider(color = Outline)
        Setting("Раунды", intervals.rounds, "", 1..20, 1, Ink) { change(intervals.copy(rounds = it)) }
    }

    MainButton("Начать тренировку", Lime, start)
}

@Composable
private fun Preset(label: String, selected: Boolean, click: () -> Unit) {
    Button(
        onClick = click,
        modifier = Modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) Lime else Panel, contentColor = if (selected) Night else Ink)
    ) { Text(label, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun Setting(label: String, value: Int, suffix: String, range: IntRange, step: Int, color: Color, change: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Muted)
            Text("$value$suffix", color = color, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        Counter("−", "Уменьшить · $label", value - step in range) { change(value - step) }
        Counter("+", "Увеличить · $label", value + step in range) { change(value + step) }
    }
}

@Composable
private fun Counter(symbol: String, label: String, enabled: Boolean, click: () -> Unit) {
    IconButton(
        onClick = click,
        enabled = enabled,
        modifier = Modifier.size(48.dp).semantics {
            contentDescription = label
            role = Role.Button
        }
    ) {
        Box(Modifier.size(34.dp).border(1.dp, Outline, CircleShape), contentAlignment = Alignment.Center) {
            Text(symbol, color = if (enabled) Ink else Muted, fontSize = 22.sp)
        }
    }
}

@Composable
private fun Training(frame: IntervalFrame, roundCount: Int, paused: Boolean, togglePause: () -> Unit, stop: () -> Unit) {
    val color = if (frame.phase == Phase.Work) Lime else Sky
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        BoxWithConstraints(Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val thickness = 13.dp.toPx()
                val inset = Offset(thickness / 2, thickness / 2)
                val diameter = Size(size.width - thickness, size.height - thickness)
                drawArc(Outline, -90f, 360f, false, inset, diameter, style = Stroke(thickness))
                drawArc(color, -90f, frame.fraction * 360f, false, inset, diameter, style = Stroke(thickness, cap = StrokeCap.Round))
            }
            val displayFont = (maxWidth.value / 4.65f / LocalDensity.current.fontScale.coerceAtLeast(1f)).coerceAtMost(78f).sp
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(frame.phase.title.uppercase(), color = color, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
                Text(
                    clock(frame.remaining), color = Ink, fontSize = displayFont, fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black, maxLines = 1,
                    modifier = Modifier.semantics { contentDescription = "Осталось ${frame.remaining} секунд" }
                )
                Text("Раунд ${frame.round} из $roundCount", color = Muted, textAlign = TextAlign.Center)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            MainButton(if (paused) "Продолжить" else "Пауза", color, togglePause)
            OutlinedButton(
                onClick = stop,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)
            ) { Text("Завершить", fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun MainButton(label: String, color: Color, click: () -> Unit) {
    Button(
        onClick = click,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Night)
    ) { Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
}
