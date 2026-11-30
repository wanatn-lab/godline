package com.example.waterpipe.domain

import org.junit.Assert.*
import org.junit.Test

class HintTest {
    @Test fun hintPointsAtASolutionCellAndMatchingTrayItem() {
        for (l in TestUtil.levels) {
            val s = GameState.initial(l)
            val h = findHint(s)!!
            assertTrue("level ${l.id}", h.cell in l.solution)
            val item = s.tray.first { it.id == h.trayItemId }
            assertEquals(l.solution.getValue(h.cell).type, item.piece.type)
        }
    }

    @Test fun hintNeverChangesTheState() {
        for (l in TestUtil.levels) {
            val s = GameState.initial(l)
            val copy = s.copy()
            findHint(s)
            assertEquals(copy, s)
            assertNull(s.hint)
        }
    }

    @Test fun hintIsNullWhenEverySolutionCellIsCorrect() {
        val l = TestUtil.levels.first { it.id == 1 }
        assertNull(findHint(GameState.initial(l).place(0, Cell(1, 1))))
    }

    @Test fun hintIsFirstRowMajorMissingCell() {
        val l = TestUtil.levels.first { it.id == 4 }
        assertEquals(Cell(2, 1), findHint(GameState.initial(l))!!.cell)
    }

    @Test fun hintPointsAtWrongPieceOccupyingTheTarget() {
        val l = TestUtil.levels.first { it.id == 6 }
        val s = GameState.initial(l).place(0, Cell(2, 1)) // curve placed with wrong orientation
        val h = findHint(s)!!
        assertEquals(Cell(2, 1), h.cell)
        assertEquals(Cell(2, 1), h.placedCell)
        assertNull(h.trayItemId)
    }

    @Test fun placingClearsHint() {
        val l = TestUtil.levels.first { it.id == 2 }
        val s = GameState.initial(l).copy(hint = findHint(GameState.initial(l)))
        assertNull(s.place(0, Cell(1, 1)).hint)
    }
}
