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
    fun acquisitionCalculatorComputesTargetCorrectly() {
        val res = ReferenceCalculators.calculateAcquisition(
            profitFactor = 45,
            availabilityMod = -20, // Rare
            scaleMod = +10,        // Single
            craftsmanshipMod = -10 // Good
        )
        assertEquals(-20, res.totalModifier)
        assertEquals(25, res.targetNumber)
    }

    @Test
    fun psyCastCalculatorHandlesFetteredUnfetteredAndPush() {
        val fettered = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 5,
            willpower = 40,
            sustainedCount = 0,
            mode = PsyCastMode.FETTERED
        )
        assertEquals(3, fettered.effectivePr) // ceil(5 / 2) = 3
        assertEquals(15, fettered.focusBonus)
        assertEquals(55, fettered.targetNumber)
        assertTrue(fettered.isSafe)

        val unfettered = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 4,
            willpower = 45,
            sustainedCount = 1,
            mode = PsyCastMode.UNFETTERED
        )
        assertEquals(3, unfettered.effectivePr)
        assertEquals(60, unfettered.targetNumber)
        assertFalse(unfettered.isSafe)

        val pushed = ReferenceCalculators.calculatePsyCast(
            basePsyRating = 3,
            willpower = 40,
            sustainedCount = 0,
            mode = PsyCastMode.PUSH,
            pushBonus = 3
        )
        assertEquals(6, pushed.effectivePr)
        assertEquals(70, pushed.targetNumber)
        assertEquals(15, pushed.phenomenaRollModifier)
    }

    @Test
    fun d100AlwaysWithinInclusive1To100() {
        val rng = Random(42)
        val rolls = List(2000) { ReferenceCalculators.rollD100(rng) }
        assertTrue(rolls.all { it in 1..100 })
        assertTrue(rolls.min() == 1)
        assertTrue(rolls.max() == 100)
    }
}
