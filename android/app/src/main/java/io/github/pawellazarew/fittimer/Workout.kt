package io.github.pawellazarew.fittimer

import java.util.Locale
import kotlin.math.ceil
import org.json.JSONObject

data class Intervals(val work: Int = 40, val rest: Int = 20, val rounds: Int = 8) {
    val total: Int get() = work * rounds + rest * (rounds - 1)

    fun toJson(): JSONObject = JSONObject()
        .put("work", work)
        .put("rest", rest)
        .put("rounds", rounds)

    companion object {
        fun fromJson(value: JSONObject) = Intervals(
            value.getInt("work").coerceIn(5, 180),
            value.getInt("rest").coerceIn(5, 120),
            value.getInt("rounds").coerceIn(1, 20)
        )
    }
}

enum class Phase(val title: String, val sound: Int) {
    Work("Работа", R.raw.work),
    Rest("Отдых", R.raw.rest),
    Finished("Готово", R.raw.finish)
}

data class IntervalFrame(val phase: Phase, val round: Int, val remaining: Int, val fraction: Float)

data class Workout(val intervals: Intervals, val started: Long, val pausedAt: Long? = null) {
    fun frame(now: Long): IntervalFrame {
        val elapsed = ((pausedAt ?: now) - started).coerceAtLeast(0) / 1000.0
        if (elapsed >= intervals.total) return IntervalFrame(Phase.Finished, intervals.rounds, 0, 0f)
        val cycle = intervals.work + intervals.rest
        val round = (elapsed / cycle).toInt() + 1
        val cycleElapsed = elapsed % cycle
        val isWork = cycleElapsed < intervals.work
        val duration = if (isWork) intervals.work else intervals.rest
        val remaining = if (isWork) duration - cycleElapsed else cycle - cycleElapsed
        return IntervalFrame(
            if (isWork) Phase.Work else Phase.Rest, round, ceil(remaining).toInt(), (remaining / duration).toFloat()
        )
    }

    fun togglePause(now: Long): Workout =
        if (pausedAt == null) copy(pausedAt = now)
        else copy(started = started + (now - pausedAt).coerceAtLeast(0), pausedAt = null)

    fun toJson(): JSONObject = JSONObject()
        .put("intervals", intervals.toJson())
        .put("started", started)
        .put("pausedAt", pausedAt ?: JSONObject.NULL)

    companion object {
        fun fromJson(value: JSONObject) = Workout(
            Intervals.fromJson(value.getJSONObject("intervals")),
            value.getLong("started"),
            if (value.isNull("pausedAt")) null else value.getLong("pausedAt")
        )
    }
}

fun clock(seconds: Int): String = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
