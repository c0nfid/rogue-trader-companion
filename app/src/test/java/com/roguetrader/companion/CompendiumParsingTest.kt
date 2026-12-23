package com.roguetrader.companion

import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CompendiumParsingTest {

    private fun loadAssets(): CompendiumData {
        val candidates = listOf(
            File("src/main/assets/data"),
            File("app/src/main/assets/data")
        )
        val dir = candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: error("Could not locate assets/data directory from ${File(".").absolutePath}")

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
    fun allJsonAssetsParseAndHaveExpectedContent() {
        val data = loadAssets()
        assertTrue(data.rules.size >= 10)
        assertTrue(data.weaponQualities.size >= 25)
        assertEquals(4, data.criticalTables.size)
        assertTrue(data.careers.size >= 14)
        assertTrue(data.items.size >= 60)
        assertTrue(data.cybernetics.size >= 25)
        assertEquals(4, data.cyberCraftsmanshipGuide.size)
        assertTrue(data.powers.size >= 30)
        assertTrue(data.phenomenaTable.size >= 15)
        assertTrue(data.perilsTable.size >= 12)
        assertTrue(data.actions.size >= 40)
        assertTrue(data.hulls.size >= 12)
        assertTrue(data.components.size >= 40)
        assertTrue(data.machineSpirits.size >= 5)
        assertTrue(data.pastHistories.size >= 5)
        assertEquals(10, data.shipCriticalHits.size)
        assertTrue(data.shipPresets.size >= 3)
    }

    @Test
    fun allEntityIdsAreGloballyUnique() {
        val data = loadAssets()
        val ids = buildList {
            data.rules.forEach { add(it.id) }
            data.weaponQualities.forEach { add(it.id) }
            data.criticalTables.forEach { add(it.id) }
            data.careers.forEach { add(it.id) }
            data.items.forEach { add(it.id) }
            data.cybernetics.forEach { add(it.id) }
            data.powers.forEach { add(it.id) }
            data.actions.forEach { add(it.id) }
            data.hulls.forEach { add(it.id) }
            data.components.forEach { add(it.id) }
            data.machineSpirits.forEach { add(it.id) }
            data.pastHistories.forEach { add(it.id) }
        }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun bilingualQueryMatchesBothRussianAndEnglish() {
        assertTrue(CompendiumRepository.matchesQuery("болтер", "Болтер (модель Лок)", "Bolter (Locke Pattern)"))
        assertTrue(CompendiumRepository.matchesQuery("bolter locke", "Болтер (модель Лок)", "Bolter (Locke Pattern)"))
        assertTrue(CompendiumRepository.matchesQuery("мехадендрит", "Инструментальный мехадендрит", "Utility Mechadendrite"))
        assertFalse(CompendiumRepository.matchesQuery("лазган", "Болтер (модель Лок)", "Bolter (Locke Pattern)"))
    }
}
