package com.example.waterpipe.domain

import java.io.File

object TestUtil {
    /** Gradle runs unit tests with the module directory (app/) as working directory. */
    fun levelsFile(): File {
        val candidates = listOf("src/main/assets/levels.json", "app/src/main/assets/levels.json")
        return candidates.map { File(it) }.first { it.exists() }
    }

    val levels: List<Level> by lazy { LevelRepository.parse(levelsFile().readText(Charsets.UTF_8)) }

    fun S(rot: Int = 0) = Piece(PieceType.STRAIGHT, rot)
    fun C(rot: Int = 0) = Piece(PieceType.CURVE, rot)
    fun T(rot: Int = 0) = Piece(PieceType.TEE, rot)

    fun level(
        rows: Int, cols: Int, tapRow: Int, plantRow: Int,
        fixed: Map<Cell, Piece> = emptyMap(), rocks: Set<Cell> = emptySet(),
        tray: List<Piece> = emptyList(), solution: Map<Cell, Piece> = emptyMap(), rotatable: Boolean = false,
    ) = Level(0, "X", rows, cols, tapRow, plantRow, rotatable, fixed, rocks, tray, solution)

    /** Grid with fixed pieces and the full solution placed. */
    fun solved(level: Level): Map<Cell, Piece> = level.fixed + level.solution

    /**
     * Exhaustive route search: walk from the tap, choosing tray pieces (and rotations when the
     * level is rotatable) for empty cells. Returns a winning grid or null.
     */
    fun solve(level: Level): Map<Cell, Piece>? {
        val start = Cell(level.tapRow, 0)
        val end = Cell(level.plantRow, level.cols - 1)

        fun rotations(p: Piece): List<Piece> =
            if (level.rotatable) (0..3).map { Piece(p.type, it) } else listOf(p)

        fun dfs(cell: Cell, from: Dir, used: Set<Int>, grid: Map<Cell, Piece>, seen: Set<Cell>): Map<Cell, Piece>? {
            if (!level.contains(cell) || cell in level.rocks || cell in seen) return null
            val options = mutableListOf<Triple<Piece, Set<Int>, Map<Cell, Piece>>>()
            val fixed = level.fixed[cell]
            if (fixed != null) {
                options.add(Triple(fixed, used, grid))
            } else if (cell !in grid) {
                level.tray.forEachIndexed { i, tp ->
                    if (i !in used) rotations(tp).distinct().forEach { options.add(Triple(it, used + i, grid + (cell to it))) }
                }
            }
            for ((piece, nextUsed, nextGrid) in options) {
                if (from !in piece.openings()) continue
                if (cell == end && Dir.E in piece.openings() && winningPath(level, nextGrid) != null) return nextGrid
                for (d in piece.openings()) {
                    if (d == from) continue
                    val found = dfs(cell.neighbour(d), d.opposite(), nextUsed, nextGrid, seen + cell)
                    if (found != null) return found
                }
            }
            return null
        }
        return dfs(start, Dir.W, emptySet(), level.fixed, emptySet())
    }
}
