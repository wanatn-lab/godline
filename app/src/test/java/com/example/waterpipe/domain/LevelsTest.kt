package com.example.waterpipe.domain

import com.example.waterpipe.domain.TestUtil.levels
import org.junit.Assert.*
import org.junit.Test

class LevelsTest {
    @Test fun loadsThirtyLevelsInOrder() {
        assertEquals((1..LEVEL_COUNT).toList(), levels.map { it.id })
    }

    @Test fun solutionWinsOnTopOfFixedPieces() {
        for (l in levels) {
            assertNotNull("level ${l.id} solution must win", winningPath(l, TestUtil.solved(l)))
        }
    }

    @Test fun solutionCellsAreNotFixedOrRocksAndInsideGrid() {
        for (l in levels) {
            for (cell in l.solution.keys) {
                assertTrue("level ${l.id} $cell in grid", l.contains(cell))
                assertFalse("level ${l.id} $cell not fixed", cell in l.fixed)
                assertFalse("level ${l.id} $cell not rock", cell in l.rocks)
            }
            assertTrue("level ${l.id} fixed/rocks disjoint", l.fixed.keys.none { it in l.rocks })
        }
    }

    @Test fun trayCoversSolution() {
        for (l in levels) {
            val tray = l.tray.map { it.type to (if (l.rotatable) null else it.openings()) }.toMutableList()
            for (piece in l.solution.values) {
                val key = piece.type to (if (l.rotatable) null else piece.openings())
                assertTrue("level ${l.id} tray lacks $piece", tray.remove(key))
            }
        }
    }

    @Test fun everyFixedPieceIsOnTheWinningRoute() {
        for (l in levels) {
            val route = winningPath(l, TestUtil.solved(l))!!.toSet()
            assertTrue("level ${l.id}", l.fixed.keys.all { it in route })
        }
    }

    @Test fun rotatableLevelsAreExactlySixSevenFourteenFifteen() {
        assertEquals(setOf(6, 7, 14, 15), levels.filter { it.id <= 15 && it.rotatable }.map { it.id }.toSet())
    }

    @Test fun trayRotationsOfRotatableLevelsDifferFromSolution() {
        for (l in levels.filter { it.rotatable }) {
            val mismatched = l.tray.any { tp -> l.solution.values.none { it.type == tp.type && it.openings() == tp.openings() } }
            assertTrue("level ${l.id} should need at least one tap", mismatched)
        }
    }

    @Test fun everyLevelIsSolvableBySearch() {
        for (l in levels) {
            val grid = TestUtil.solve(l)
            assertNotNull("level ${l.id} should be solvable", grid)
            assertNotNull(winningPath(l, grid!!))
        }
    }

    @Test fun initialStateIsNeverAlreadyWon() {
        for (l in levels) assertFalse("level ${l.id}", GameState.initial(l).isWon())
    }

    @Test fun extraPiecesExistOnLevelsNineFourteenFifteen() {
        for (id in listOf(9, 14, 15)) {
            val l = levels.first { it.id == id }
            assertTrue("level $id", l.tray.size > l.solution.size)
        }
    }

    @Test fun jsonParserHandlesEscapesAndNesting() {
        val v = MiniJson.parse("""{"a":[1,2.5,true,null,"x\nA"],"b":{}}""") as Map<*, *>
        assertEquals(listOf(1L, 2.5, true, null, "x\nA"), v["a"])
        assertEquals(emptyMap<String, Any?>(), v["b"])
    }
}
