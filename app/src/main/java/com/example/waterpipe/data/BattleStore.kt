package com.example.waterpipe.data

import android.content.Context
import com.example.waterpipe.domain.battle.AttackDeck
import com.example.waterpipe.domain.battle.BattleJourney
import com.example.waterpipe.domain.battle.BattleState
import com.example.waterpipe.domain.battle.CaseSet
import com.example.waterpipe.domain.battle.Result
import org.json.JSONArray
import org.json.JSONObject

/** Local-only battle checkpoint and journey progress. Separate file from every existing mode. */
class BattleStore(context: Context, private val validKaiju: Set<String>) {
    private val prefs = context.applicationContext.getSharedPreferences("battle_mode", Context.MODE_PRIVATE)

    fun load(): BattleState? = try {
        val text = prefs.getString("state", null) ?: return null
        val o = JSONObject(text)
        val decksJson = o.getJSONObject("decks")
        val decks = decksJson.keys().asSequence().associateWith { name ->
            val d = decksJson.getJSONObject(name)
            val order = d.getJSONArray("order")
            AttackDeck((0 until order.length()).map { order.getInt(it) }, d.getInt("pos"))
        }
        val state = BattleState(
            set = CaseSet.valueOf(o.getString("set")), battle = o.getInt("battle"), letterIndex = o.getInt("letter"),
            playerHp = o.getInt("playerHp"), enemyHp = o.getInt("enemyHp"),
            player = o.getString("player"), enemy = o.getString("enemy"), decks = decks,
            result = Result.valueOf(o.getString("result")),
            stroke = o.optInt("stroke", 0), progress = o.optDouble("progress", 0.0).toFloat(),
        )
        if (state.valid(validKaiju)) state else null
    } catch (_: Exception) { null }

    fun save(s: BattleState) {
        val decks = JSONObject()
        s.decks.forEach { (name, d) -> decks.put(name, JSONObject().put("order", JSONArray(d.order)).put("pos", d.pos)) }
        val o = JSONObject().put("set", s.set.name).put("battle", s.battle).put("letter", s.letterIndex)
            .put("playerHp", s.playerHp).put("enemyHp", s.enemyHp).put("player", s.player).put("enemy", s.enemy)
            .put("decks", decks).put("result", s.result.name).put("stroke", s.stroke).put("progress", s.progress.toDouble())
        prefs.edit().putString("state", o.toString())
            .putString("prevPlayer", s.player).putString("prevEnemy", s.enemy).apply()
    }

    fun previousPlayer(): String? = prefs.getString("prevPlayer", null)?.takeIf { it in validKaiju }
    fun previousEnemy(): String? = prefs.getString("prevEnemy", null)?.takeIf { it in validKaiju }

    /** Battles finished so far in a journey, 0..6. */
    fun done(set: CaseSet): Int = prefs.getInt("done_${set.name}", 0).coerceIn(0, BattleJourney.BATTLES)
    fun markDone(set: CaseSet, battle: Int) {
        prefs.edit().putInt("done_${set.name}", maxOf(done(set), battle + 1).coerceAtMost(BattleJourney.BATTLES)).apply()
    }
    fun restartJourney(set: CaseSet) { prefs.edit().putInt("done_${set.name}", 0).apply() }

    fun clearState() { prefs.edit().remove("state").apply() }
    fun clearAll() { prefs.edit().clear().apply() }
}
