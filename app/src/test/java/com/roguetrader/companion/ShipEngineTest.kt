package com.roguetrader.companion

import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.InstalledWeapon
import com.roguetrader.companion.data.LocalStorage
import com.roguetrader.companion.data.ShipEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ShipEngineTest {

    private fun loadAssets(): CompendiumData {
        val dir = listOf(File("src/main/assets/data"), File("app/src/main/assets/data"))
            .first { it.exists() && it.isDirectory }
        return CompendiumRepository.parseAll(
            rulesJson = File(dir, "rules.json").readText(Charsets.UTF_8),
            careersJson = File(dir, "careers.json").readText(Charsets.UTF_8),
            itemsJson = File(dir, "items.json").readText(Charsets.UTF_8),
            cyberneticsJson = File(dir, "cybernetics.json").readText(Charsets.UTF_8),
            powersJson = File(dir, "powers.json").readText(Charsets.UTF_8),
            actionsJson = File(dir, "actions.json").readText(Charsets.UTF_8),
            shipJson = File(dir, "ship_data.json").readText(Charsets.UTF_8)
        )
    }

    @Test
    fun allShipPresetsAreBalancedAndValid() {
        val data = loadAssets()
        for (preset in data.shipPresets) {
            val ship = ShipEngine.createShipFromPreset(preset, data, customId = "test_${preset.hullId}")
            val stats = ShipEngine.computeStats(ship, data)
            assertFalse("Power overload in ${preset.name}", stats.isPowerOverloaded)
            assertFalse("Space overload in ${preset.name}", stats.isSpaceOverloaded)
            assertTrue("Unexpected warnings in ${preset.name}: ${stats.warnings}", stats.warnings.isEmpty())
            assertTrue(stats.maxVoidShields >= 1)
            assertTrue(stats.totalSpCost >= stats.hull.spCost)
        }
    }

    @Test
    fun overloadAndHullChangeWorkCorrectly() {
        val data = loadAssets()
        val swordPreset = data.shipPresets.first()
        val frigate = ShipEngine.createShipFromPreset(swordPreset, data, customId = "ship_1")

        val overloaded = frigate.copy(
            weapons = frigate.weapons + InstalledWeapon("extra", "dorsal", "comp_wpn_plasma_macro")
        )
        val overloadedStats = ShipEngine.computeStats(overloaded, data)
        assertTrue(overloadedStats.isPowerOverloaded)
        assertTrue(overloadedStats.warnings.any { it.contains("ПЕРЕГРУЗКА") })
        assertTrue(overloadedStats.warnings.any { it.contains("Превышен лимит орудий") })

        val lunarHull = data.hullsById.getValue("hull_lunar")
        val upgraded = ShipEngine.changeHull(frigate, lunarHull, data)
        val upgradedStats = ShipEngine.computeStats(upgraded, data)
        assertEquals("hull_lunar", upgraded.hullId)
        assertTrue(upgradedStats.warnings.isEmpty())
    }

    @Test
    fun shipSerializationRoundTripPreservesState() {
        val data = loadAssets()
        val original = ShipEngine.createShipFromPreset(data.shipPresets.first(), data, customId = "roundtrip_1")
            .copy(
                currentHull = 21,
                crewPopulation = 88,
                morale = 92,
                turnNumber = 4,
                statusFire = true,
                statusSilentRunning = true,
                notes = "Курс на Поступь"
            )
        val json = LocalStorage.serializeShip(original)
        val restored = LocalStorage.deserializeShip(json)
        assertEquals(original, restored)
    }
}
