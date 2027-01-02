package com.example.waterpipe.ui.screens

import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.chooseRoundMonster
import com.example.waterpipe.ui.art.legacyRewardPool
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MonsterRoundTest {
    @Test fun roundsCanChooseEveryExistingAndNewMonster() {
        val random = Random(1234)
        val chosen = (1..512).map { chooseRoundMonster(random) }.toSet()
        assertEquals(MonsterKind.entries.toSet(), chosen)
    }

    @Test fun addingRoundCharactersDoesNotExpandOldRewardPool() {
        assertFalse(MonsterKind.Tidal in legacyRewardPool)
        assertFalse(MonsterKind.Crystal in legacyRewardPool)
        assertEquals(9, legacyRewardPool.size)
    }
}
