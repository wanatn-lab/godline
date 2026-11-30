package com.example.waterpipe.domain

import com.example.waterpipe.domain.TestUtil.C
import com.example.waterpipe.domain.TestUtil.S
import com.example.waterpipe.domain.TestUtil.T
import com.example.waterpipe.domain.TestUtil.level
import org.junit.Assert.*
import org.junit.Test

class FlowTest {
    private fun cells(vararg p: Triple<Int, Int, Piece>) = p.associate { Cell(it.first, it.second) to it.third }

    @Test fun straightLineConnects() {
        val l = level(1, 3, 0, 0)
        val g = cells(Triple(0, 0, S()), Triple(0, 1, S()), Triple(0, 2, S()))
        assertEquals(listOf(Cell(0, 0), Cell(0, 1), Cell(0, 2)), winningPath(l, g))
    }

    @Test fun gapBreaksTheRoute() {
        val l = level(1, 3, 0, 0)
        assertNull(winningPath(l, cells(Triple(0, 0, S()), Triple(0, 2, S()))))
    }

    @Test fun mismatchedOpeningsDoNotConnect() {
        val l = level(1, 3, 0, 0)
        assertNull(winningPath(l, cells(Triple(0, 0, S()), Triple(0, 1, S(1)), Triple(0, 2, S()))))
    }

    @Test fun curveChangesDirection() {
        val l = level(2, 2, 1, 0)
        // tap enters (1,0) from the west; the curve turns north, then east to the plant
        val g = cells(Triple(1, 0, C(3)), Triple(0, 0, C(1)), Triple(0, 1, S()))
        assertNotNull(winningPath(l, g))
    }

    @Test fun waterEntersOnlyFromTheWest() {
        val l = level(1, 2, 0, 0)
        // first cell is a vertical straight: no west opening
        assertNull(winningPath(l, cells(Triple(0, 0, S(1)), Triple(0, 1, S()))))
    }

    @Test fun mustExitEastAtThePlantRow() {
        val l = level(2, 2, 0, 1)
        // water reaches (1,1) but that curve has no east opening
        val bad = cells(Triple(0, 0, C(2)), Triple(1, 0, C(0)), Triple(1, 1, C(3)))
        assertNull(winningPath(l, bad))
        val ok = cells(Triple(0, 0, C(2)), Triple(1, 0, C(0)), Triple(1, 1, S()))
        assertNotNull(winningPath(l, ok))
    }

    @Test fun danglingTeeBranchStillWins() {
        val l = level(3, 3, 1, 1)
        val g = cells(Triple(1, 0, S()), Triple(1, 1, T(0)), Triple(1, 2, S()))
        assertNotNull(winningPath(l, g))
    }

    @Test fun teeCanDivertWaterToTheOtherBranchOnly() {
        val l = level(3, 3, 1, 1)
        // TEE rot 0 opens W,E,S; its south branch leads away from the plant, east is empty -> no win
        val g = cells(Triple(1, 0, S()), Triple(1, 1, T(0)))
        assertNull(winningPath(l, g))
    }

    @Test fun rocksAreNotCells() {
        val l = level(1, 3, 0, 0, rocks = setOf(Cell(0, 1)))
        assertFalse(GameState.initial(l).canPlace(Cell(0, 1)))
    }
}
