package com.example.waterpipe.domain

import org.junit.Assert.*
import org.junit.Test

class PlacementTest {
    private val l11 = TestUtil.levels.first { it.id == 11 }
    private val l1 = TestUtil.levels.first { it.id == 1 }

    @Test fun rejectsRocksFixedOccupiedAndOutside() {
        val s = GameState.initial(l11)
        assertEquals(s, s.place(0, Cell(1, 2)))      // rock
        assertEquals(s, s.place(0, Cell(1, 0)))      // fixed
        assertEquals(s, s.place(0, Cell(-1, 0)))     // outside
        assertEquals(s, s.place(0, Cell(0, 9)))      // outside
        val placed = s.place(0, Cell(1, 1))
        assertEquals(placed, placed.place(1, Cell(1, 1))) // occupied
    }

    @Test fun placementDoesNotCheckConnection() {
        val s = GameState.initial(l11).place(2, Cell(2, 0))
        assertTrue(Cell(2, 0) in s.grid)
        assertFalse(s.isWon())
    }

    @Test fun placedPieceMovesToEmptyCellAndBackToTray() {
        val s0 = GameState.initial(l1)
        val s1 = s0.place(0, Cell(0, 0))
        val s2 = s1.move(Cell(0, 0), Cell(2, 2))
        assertFalse(Cell(0, 0) in s2.grid); assertTrue(Cell(2, 2) in s2.grid)
        assertEquals(s2, s2.move(Cell(2, 2), Cell(1, 0))) // fixed target rejected
        val s3 = s2.returnToTray(Cell(2, 2))
        assertEquals(s0.grid, s3.grid)
        assertEquals(s0.tray, s3.tray)
        assertTrue(s3.placedFrom.isEmpty())
    }

    @Test fun fixedPiecesCannotBeMovedOrReturned() {
        val s = GameState.initial(l1)
        assertEquals(s, s.move(Cell(1, 0), Cell(0, 0)))
        assertEquals(s, s.returnToTray(Cell(1, 0)))
    }

    @Test fun resetRestoresInitialStateExactly() {
        val s = GameState.initial(l11).place(0, Cell(0, 0)).place(1, Cell(2, 3)).copy(selected = Cell(0, 0))
        assertEquals(GameState.initial(l11), s.reset())
    }

    @Test fun correctPlacementWins() {
        val s = GameState.initial(l1).place(0, Cell(1, 1))
        assertTrue(s.isWon())
    }

    @Test fun inputIgnoredWhileFlowing() {
        val flowing = GameState.initial(l1).withStatus(Status.Flowing)
        assertEquals(flowing, flowing.place(0, Cell(1, 1)))
    }
}
