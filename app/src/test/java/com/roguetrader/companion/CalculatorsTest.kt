package com.roguetrader.companion

import com.roguetrader.companion.data.PsyCastMode
import com.roguetrader.companion.data.ReferenceCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CalculatorsTest {

    @Test
    fun acquisitionCalculatorMatchesRtCrbTables() {
        // Rare (-10) + Single (+30) + Good (-10) = +10 -> 45 + 10 = 55
        val res = ReferenceCalculators.calculateAcquisition(
            profitFactor = 45,
            availabilityMod = -10,
            scaleMod = +30,
            craftsmanshipMod = -10
        )
        assertEquals(+10, res.totalModifier)
        assertEquals(55, res.targetNumber)
    }

    @Test
    fun psyCastCalculatorMatchesRtCrbAndErrataV14() {
        val fettered = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 5,
            focusStat = 40,
            sustainedCount = 0,
            mode = PsyCastMode.FETTERED
        )
        assertEquals(3, fettered.effectivePr)
        assertEquals(15, fettered.focusBonus)
        assertEquals(55, fettered.targetNumber)
        assertTrue(fettered.isSafe)
        assertTrue(fettered.canManifest)

        val unfetteredSustained = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 4,
            focusStat = 45,
            sustainedCount = 1,
            mode = PsyCastMode.UNFETTERED
        )
        assertEquals(3, unfetteredSustained.effectivePr)
        assertEquals(60, unfetteredSustained.targetNumber)
        assertEquals(10, unfetteredSustained.phenomenaRollModifier)
        assertFalse(unfetteredSustained.isSafe)

        val pushedSanctioned = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 3,
            focusStat = 40,
            sustainedCount = 1,
            mode = PsyCastMode.PUSH,
            pushBonus = 3
        )
        assertEquals(5, pushedSanctioned.effectivePr) // 3 + 3 - 1
        assertEquals(65, pushedSanctioned.targetNumber)
        assertEquals(25, pushedSanctioned.phenomenaRollModifier) // +15 Push + 10 Sustained

        val zeroPr = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 2,
            focusStat = 40,
            sustainedCount = 2,
            mode = PsyCastMode.UNFETTERED
        )
        assertEquals(0, zeroPr.effectivePr)
        assertFalse(zeroPr.canManifest)
    }

    @Test
    fun d100AlwaysWithinInclusive1To100() {
        val rng = Random(42)
        val rolls = List(2000) { ReferenceCalculators.rollD100(rng) }
        assertTrue(rolls.all { it in 1..100 })
        assertEquals(1, rolls.min())
        assertEquals(100, rolls.max())
    }
}
