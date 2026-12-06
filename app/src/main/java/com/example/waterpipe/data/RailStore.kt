package com.example.waterpipe.data

import android.content.Context
import com.example.waterpipe.domain.tracing.Numbers
import com.example.waterpipe.domain.tracing.RailRound
import org.json.JSONArray
import org.json.JSONObject

/** Local-only checkpoint, independent of the existing Thai and English progress. */
class RailStore(context: Context, private val validMonsters: Set<String>) {
    private val prefs = context.applicationContext.getSharedPreferences("number_rail_round", Context.MODE_PRIVATE)

    fun load(): RailRound? = prefs.getString("round", null)?.let { RailCheckpoint.decode(it, validMonsters) }

    fun save(round: RailRound) {
        prefs.edit().putString("round", RailCheckpoint.encode(round)).apply()
    }

    fun clear() { prefs.edit().remove("round").apply() }
}

/** The same JSON format used by existing saved journeys. */
internal object RailCheckpoint {
    fun decode(text: String, validMonsters: Set<String>): RailRound? {
      return try {
        val obj = JSONObject(text)
        val values = obj.getJSONArray("numbers")
        val round = RailRound(
            numbers = (0 until values.length()).map { values.getInt(it) },
            index = obj.getInt("index"), scene = obj.getInt("scene"), track = obj.getInt("track"),
            monster = obj.getString("monster"), stroke = obj.optInt("stroke", 0),
            progress = obj.optDouble("progress", 0.0).toFloat(),
            elapsedSeconds = obj.optDouble("elapsed", 0.0).toFloat(), caught = obj.optBoolean("caught", false),
        )
        if (!round.valid(validMonsters)) return null
        val number = round.number
        if (number != null) {
            val strokes = Numbers.forRail(number).strokes
            if (round.stroke !in strokes.indices || round.progress > strokes[round.stroke].path.length) return null
        }
        round
      } catch (_: Exception) { null }
    }

    fun encode(round: RailRound): String {
        return JSONObject().put("numbers", JSONArray(round.numbers)).put("index", round.index)
            .put("scene", round.scene).put("track", round.track).put("monster", round.monster)
            .put("stroke", round.stroke).put("progress", round.progress.toDouble())
            .put("elapsed", round.elapsedSeconds.toDouble()).put("caught", round.caught).toString()
    }
}
