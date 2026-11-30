package com.example.waterpipe.domain

import org.junit.Assert.*
import org.junit.Test

class RotationTest {
    private val dirs = Dir.entries.toSet()

    @Test fun fourTurnsIsIdentity() {
        for (t in PieceType.entries) {
            var p = Piece(t, 0)
            repeat(4) { p = p.rotate() }
            assertEquals(Piece(t, 0), p)
        }
    }

    @Test fun straightHasPeriodTwo() {
        assertEquals(Piece(PieceType.STRAIGHT, 0).openings(), Piece(PieceType.STRAIGHT, 2).openings())
        assertEquals(Piece(PieceType.STRAIGHT, 1).openings(), Piece(PieceType.STRAIGHT, 3).openings())
        assertNotEquals(Piece(PieceType.STRAIGHT, 0).openings(), Piece(PieceType.STRAIGHT, 1).openings())
    }

    @Test fun openingsTable() {
        val S = PieceType.STRAIGHT; val C = PieceType.CURVE; val T = PieceType.TEE
        assertEquals(setOf(Dir.W, Dir.E), Piece(S, 0).openings())
        assertEquals(setOf(Dir.N, Dir.S), Piece(S, 1).openings())
        assertEquals(setOf(Dir.N, Dir.E), Piece(C, 0).openings())
        assertEquals(setOf(Dir.E, Dir.S), Piece(C, 1).openings())
        assertEquals(setOf(Dir.S, Dir.W), Piece(C, 2).openings())
        assertEquals(setOf(Dir.W, Dir.N), Piece(C, 3).openings())
        assertEquals(setOf(Dir.W, Dir.E, Dir.S), Piece(T, 0).openings())
        assertEquals(setOf(Dir.N, Dir.S, Dir.W), Piece(T, 1).openings())
        assertEquals(setOf(Dir.W, Dir.E, Dir.N), Piece(T, 2).openings())
        assertEquals(setOf(Dir.N, Dir.S, Dir.E), Piece(T, 3).openings())
    }

    @Test fun oppositeAndNeighbour() {
        assertEquals(Dir.S, Dir.N.opposite()); assertEquals(Dir.W, Dir.E.opposite())
        assertEquals(Cell(1, 2), Cell(1, 1).neighbour(Dir.E))
        assertEquals(Cell(0, 1), Cell(1, 1).neighbour(Dir.N))
        assertEquals(dirs, Dir.entries.map { it.opposite() }.toSet())
    }

    @Test fun tapRotatesOnlyOnRotatableLevels() {
        val fixedLevel = TestUtil.levels.first { it.id == 1 }
        val s1 = GameState.initial(fixedLevel).place(0, Cell(1, 1))
        assertEquals(s1, s1.rotateCell(Cell(1, 1)))
        assertEquals(s1, s1.rotateTray(0))

        val rot = TestUtil.levels.first { it.id == 6 }
        val s2 = GameState.initial(rot)
        val before = s2.tray.first().piece
        assertEquals(before.rotate(), s2.rotateTray(0).tray.first().piece)
        val placed = s2.place(0, Cell(2, 1))
        assertEquals(before.rotate(), placed.rotateCell(Cell(2, 1)).grid.getValue(Cell(2, 1)))
        assertEquals(Cell(2, 1), placed.rotateCell(Cell(2, 1)).selected)
    }

    @Test fun fixedPiecesNeverRotate() {
        val rot = TestUtil.levels.first { it.id == 6 }
        val s = GameState.initial(rot)
        assertEquals(s, s.rotateCell(Cell(2, 0)))
    }
}
