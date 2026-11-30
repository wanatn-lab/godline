package com.example.waterpipe.domain

enum class Dir { N, E, S, W;
    fun opposite() = entries[(ordinal + 2) % 4]
}
enum class PieceType { STRAIGHT, CURVE, TEE }
data class Piece(val type: PieceType, val rot: Int) {
    init { require(rot in 0..3) }
    fun rotate() = copy(rot = (rot + 1) % 4)
    fun openings(): Set<Dir> = when (type) {
        PieceType.STRAIGHT -> setOf(Dir.W, Dir.E)
        PieceType.CURVE -> setOf(Dir.N, Dir.E)
        PieceType.TEE -> setOf(Dir.W, Dir.E, Dir.S)
    }.mapTo(mutableSetOf()) { Dir.entries[(it.ordinal + rot) % 4] }
}
data class Cell(val r: Int, val c: Int) {
    fun neighbour(d: Dir) = when (d) {
        Dir.N -> copy(r = r - 1); Dir.E -> copy(c = c + 1)
        Dir.S -> copy(r = r + 1); Dir.W -> copy(c = c - 1)
    }
}
data class Level(val id: Int, val group: String, val rows: Int, val cols: Int,
    val tapRow: Int, val plantRow: Int, val rotatable: Boolean,
    val fixed: Map<Cell, Piece>, val rocks: Set<Cell>, val tray: List<Piece>,
    val solution: Map<Cell, Piece>) {
    fun contains(cell: Cell) = cell.r in 0 until rows && cell.c in 0 until cols
}
data class TrayItem(val id: Int, val piece: Piece)
enum class Status { Playing, Flowing, Complete }
data class Hint(val cell: Cell, val trayItemId: Int?, val placedCell: Cell?)
data class GameState(val level: Level, val grid: Map<Cell, Piece>, val tray: List<TrayItem>,
    val placedFrom: Map<Cell, Int> = emptyMap(), val selected: Cell? = null,
    val hint: Hint? = null, val status: Status = Status.Playing) {
    companion object { fun initial(level: Level) = GameState(level, level.fixed.toMap(), level.tray.mapIndexed { i, p -> TrayItem(i, p) }) }
    fun canPlace(cell: Cell) = level.contains(cell) && cell !in level.rocks && cell !in grid
    fun place(id: Int, cell: Cell): GameState {
        if (status != Status.Playing || !canPlace(cell)) return this
        val item = tray.find { it.id == id } ?: return this
        return copy(grid = grid + (cell to item.piece), tray = tray.filterNot { it.id == id }, placedFrom = placedFrom + (cell to id), hint = null)
    }
    fun move(from: Cell, to: Cell): GameState {
        if (status != Status.Playing || from !in placedFrom || !canPlace(to)) return this
        return copy(grid = grid - from + (to to grid.getValue(from)), placedFrom = placedFrom - from + (to to placedFrom.getValue(from)), selected = null, hint = null)
    }
    fun returnToTray(cell: Cell): GameState {
        if (status != Status.Playing || cell !in placedFrom) return this
        val item = TrayItem(placedFrom.getValue(cell), grid.getValue(cell))
        return copy(grid = grid - cell, tray = (tray + item).sortedBy { it.id }, placedFrom = placedFrom - cell, selected = null, hint = null)
    }
    fun rotateCell(cell: Cell): GameState {
        if (status != Status.Playing || !level.rotatable || cell !in placedFrom) return this
        return copy(grid = grid + (cell to grid.getValue(cell).rotate()), selected = cell, hint = null)
    }
    fun rotateTray(id: Int): GameState {
        if (status != Status.Playing || !level.rotatable || tray.none { it.id == id }) return this
        return copy(tray = tray.map { if (it.id == id) it.copy(piece = it.piece.rotate()) else it }, selected = null, hint = null)
    }
    fun reset() = initial(level)
    fun isWon(): Boolean = winningPath(level, grid) != null
    fun withStatus(next: Status) = copy(status = next, hint = null, selected = null)
    fun clearHint() = if (hint == null) this else copy(hint = null)
}

/** Cells on the shortest valid route, or null when the plant is unreachable. */
fun winningPath(level: Level, grid: Map<Cell, Piece>): List<Cell>? {
    val start = Cell(level.tapRow, 0)
    val end = Cell(level.plantRow, level.cols - 1)
    if (Dir.W !in (grid[start]?.openings() ?: emptySet())) return null
    val queue = ArrayDeque<Cell>(); queue.add(start)
    val previous = mutableMapOf<Cell, Cell?>(start to null)
    while (queue.isNotEmpty()) {
        val cell = queue.removeFirst()
        val openings = grid.getValue(cell).openings()
        if (cell == end && Dir.E in openings) {
            val path = mutableListOf<Cell>(); var current: Cell? = cell
            while (current != null) { path.add(current); current = previous[current] }
            return path.reversed()
        }
        for (direction in openings) {
            val next = cell.neighbour(direction)
            if (level.contains(next) && next !in previous && direction.opposite() in (grid[next]?.openings() ?: emptySet())) {
                previous[next] = cell; queue.add(next)
            }
        }
    }
    return null
}
fun findHint(state: GameState): Hint? {
    val target = state.level.solution.entries.sortedWith(compareBy({ it.key.r }, { it.key.c }))
        .firstOrNull { (cell, piece) ->
            val have = state.grid[cell]
            have == null || have.type != piece.type || have.openings() != piece.openings()
        } ?: return null
    val cell = target.key
    // The target cell already holds a wrong piece: point at that piece (rotate it or move it away).
    if (cell in state.grid) return Hint(cell, null, cell)
    val trayItem = state.tray.firstOrNull { it.piece.type == target.value.type }
    if (trayItem != null) return Hint(cell, trayItem.id, null)
    val placed = state.placedFrom.keys.sortedWith(compareBy({ it.r }, { it.c }))
        .firstOrNull { c ->
            val piece = state.grid[c]
            piece != null && piece.type == target.value.type &&
                (c !in state.level.solution || piece.openings() != state.level.solution[c]?.openings())
        }
    return Hint(cell, null, placed)
}
const val LEVEL_COUNT = 30

data class Progress(val completed: Set<Int> = emptySet(), val music: Boolean = true, val sfx: Boolean = true, val voice: Boolean = true, val seenTutorial: Boolean = false) {
    val stars get() = completed.count { it in 1..LEVEL_COUNT }
    fun unlocked(id: Int) = id in 1..LEVEL_COUNT
    fun continueLevel() = (1..LEVEL_COUNT).firstOrNull { it !in completed } ?: 1
    fun complete(id: Int) = if (id in 1..LEVEL_COUNT) copy(completed = completed + id) else this
    fun clearProgress() = copy(completed = emptySet())
}

/** Builds [Progress] from raw stored values; anything missing or invalid falls back to defaults. */
fun progressFromRaw(
    completed: Collection<String>?, music: Boolean?, sfx: Boolean?, voice: Boolean?, seenTutorial: Boolean?,
): Progress = Progress(
    completed = completed.orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in 1..LEVEL_COUNT }.toSet(),
    music = music ?: true, sfx = sfx ?: true, voice = voice ?: true, seenTutorial = seenTutorial ?: false,
)
