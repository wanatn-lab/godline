package com.example.waterpipe.domain

/** Parses assets/levels.json (schema in SPEC §4) into [Level]s. */
object LevelRepository {
    @Suppress("UNCHECKED_CAST")
    fun parse(json: String): List<Level> {
        val list = MiniJson.parse(json) as List<Map<String, Any?>>
        return list.map { m ->
            fun int(o: Map<String, Any?>, k: String) = (o[k] as Number).toInt()
            fun piece(o: Map<String, Any?>) = Piece(PieceType.valueOf(o["type"] as String), int(o, "rot"))
            fun cell(o: Map<String, Any?>) = Cell(int(o, "r"), int(o, "c"))
            fun objs(k: String) = (m[k] as List<Map<String, Any?>>)
            Level(
                id = int(m, "id"), group = m["group"] as String,
                rows = int(m, "rows"), cols = int(m, "cols"),
                tapRow = int(m, "tapRow"), plantRow = int(m, "plantRow"),
                rotatable = m["rotatable"] as Boolean,
                fixed = objs("fixed").associate { cell(it) to piece(it) },
                rocks = objs("rocks").map { cell(it) }.toSet(),
                tray = objs("tray").map { piece(it) },
                solution = objs("solution").associate { cell(it) to piece(it) },
            )
        }.sortedBy { it.id }
    }
}
