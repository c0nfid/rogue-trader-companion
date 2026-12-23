package com.roguetrader.companion.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.roguetrader.companion.data.CompendiumData
import com.roguetrader.companion.data.CompendiumRepository
import com.roguetrader.companion.data.DiceRollEntry
import com.roguetrader.companion.data.InstalledWeapon
import com.roguetrader.companion.data.LocalStorage
import com.roguetrader.companion.data.ReferenceCalculators
import com.roguetrader.companion.data.SavedShip
import com.roguetrader.companion.data.ShipComponent
import com.roguetrader.companion.data.ShipEngine
import com.roguetrader.companion.data.ShipHull
import com.roguetrader.companion.data.ShipPreset
import com.roguetrader.companion.data.ShipSlotNames
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = LocalStorage(application)
    val compendium: CompendiumData = CompendiumRepository.loadFromAssets(application)

    private val _isDarkTheme = MutableStateFlow(storage.isDarkTheme())
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _bookmarks = MutableStateFlow(storage.loadBookmarks())
    val bookmarks: StateFlow<Set<String>> = _bookmarks.asStateFlow()

    private val _diceHistory = MutableStateFlow(storage.loadDiceHistory())
    val diceHistory: StateFlow<List<DiceRollEntry>> = _diceHistory.asStateFlow()

    private val _lastRoll = MutableStateFlow(_diceHistory.value.firstOrNull())
    val lastRoll: StateFlow<DiceRollEntry?> = _lastRoll.asStateFlow()

    private val _ships: MutableStateFlow<List<SavedShip>>
    val ships: StateFlow<List<SavedShip>>

    private val _activeShipId: MutableStateFlow<String>
    val activeShipId: StateFlow<String>

    init {
        val loadedShips = storage.loadShips().ifEmpty {
            val initial = compendium.shipPresets.mapIndexed { idx, preset ->
                ShipEngine.createShipFromPreset(preset, compendium, customId = "preset_$idx")
            }
            storage.saveShips(initial)
            initial
        }
        _ships = MutableStateFlow(loadedShips)
        ships = _ships.asStateFlow()

        val savedActiveId = storage.loadActiveShipId()
        val resolvedActiveId = loadedShips.firstOrNull { it.id == savedActiveId }?.id
            ?: loadedShips.first().id
        _activeShipId = MutableStateFlow(resolvedActiveId)
        activeShipId = _activeShipId.asStateFlow()
        storage.saveActiveShipId(resolvedActiveId)
    }

    fun toggleTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        storage.setDarkTheme(next)
    }

    fun toggleBookmark(id: String) {
        val current = _bookmarks.value.toMutableSet()
        if (!current.add(id)) {
            current.remove(id)
        }
        _bookmarks.value = current
        storage.saveBookmarks(current)
    }

    fun rollD100(): DiceRollEntry {
        val value = ReferenceCalculators.rollD100()
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val entry = DiceRollEntry(
            id = UUID.randomUUID().toString(),
            value = value,
            timestampLabel = timeFmt.format(Date())
        )
        val updated = listOf(entry) + _diceHistory.value.take(49)
        _lastRoll.value = entry
        _diceHistory.value = updated
        storage.saveDiceHistory(updated)
        return entry
    }

    fun clearDiceHistory() {
        _diceHistory.value = emptyList()
        _lastRoll.value = null
        storage.saveDiceHistory(emptyList())
    }

    fun activeShip(): SavedShip =
        _ships.value.firstOrNull { it.id == _activeShipId.value } ?: _ships.value.first()

    fun selectShip(shipId: String) {
        if (_ships.value.any { it.id == shipId }) {
            _activeShipId.value = shipId
            storage.saveActiveShipId(shipId)
        }
    }

    fun createShipFromPreset(preset: ShipPreset) {
        val created = ShipEngine.createShipFromPreset(preset, compendium)
        val updated = _ships.value + created
        persistShips(updated, created.id)
    }

    fun createShipWithHull(name: String, hull: ShipHull) {
        val trimmed = name.trim().ifEmpty { "Новый ${hull.hullClass}" }
        val created = ShipEngine.createDefaultShipForHull(hull, trimmed, compendium)
        val updated = _ships.value + created
        persistShips(updated, created.id)
    }

    fun duplicateActiveShip() {
        val current = activeShip()
        val copy = current.copy(
            id = UUID.randomUUID().toString(),
            name = "${current.name} (копия)"
        )
        persistShips(_ships.value + copy, copy.id)
    }

    fun deleteShip(shipId: String) {
        if (_ships.value.size <= 1) return
        val updated = _ships.value.filterNot { it.id == shipId }
        val nextActive = if (_activeShipId.value == shipId) updated.first().id else _activeShipId.value
        persistShips(updated, nextActive)
    }

    fun updateActiveShip(transform: (SavedShip) -> SavedShip) {
        val activeId = _activeShipId.value
        val updated = _ships.value.map { ship ->
            if (ship.id == activeId) transform(ship) else ship
        }
        persistShips(updated, activeId)
    }

    fun renameActiveShip(newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        updateActiveShip { it.copy(name = clean) }
    }

    fun changeActiveShipHull(newHull: ShipHull) {
        updateActiveShip { ship -> ShipEngine.changeHull(ship, newHull, compendium) }
    }

    fun setEssentialComponent(slot: String, componentId: String) {
        updateActiveShip { ship ->
            val updatedMap = ship.essentialIds.toMutableMap()
            updatedMap[slot] = componentId
            val updated = ship.copy(essentialIds = updatedMap)
            val stats = ShipEngine.computeStats(updated, compendium)
            updated.copy(
                currentHull = updated.currentHull.coerceIn(0, stats.maxHullIntegrity),
                currentVoidShields = updated.currentVoidShields.coerceIn(0, stats.maxVoidShields)
            )
        }
    }

    fun addWeapon(slot: String, componentId: String) {
        updateActiveShip { ship ->
            val newWeapon = InstalledWeapon(
                id = UUID.randomUUID().toString(),
                slot = slot,
                componentId = componentId
            )
            ship.copy(weapons = ship.weapons + newWeapon)
        }
    }

    fun removeWeapon(installedWeaponId: String) {
        updateActiveShip { ship ->
            ship.copy(weapons = ship.weapons.filterNot { it.id == installedWeaponId })
        }
    }

    fun toggleSupplemental(componentId: String) {
        updateActiveShip { ship ->
            val exists = componentId in ship.supplementalIds
            val nextList = if (exists) {
                ship.supplementalIds.filterNot { it == componentId }
            } else {
                ship.supplementalIds + componentId
            }
            val updated = ship.copy(supplementalIds = nextList)
            val stats = ShipEngine.computeStats(updated, compendium)
            updated.copy(
                currentHull = updated.currentHull.coerceIn(0, stats.maxHullIntegrity)
            )
        }
    }

    fun setMachineSpirit(spiritId: String) {
        updateActiveShip { ship ->
            val updated = ship.copy(machineSpiritId = spiritId)
            val stats = ShipEngine.computeStats(updated, compendium)
            updated.copy(currentHull = updated.currentHull.coerceIn(0, stats.maxHullIntegrity))
        }
    }

    fun setPastHistory(historyId: String) {
        updateActiveShip { ship ->
            val updated = ship.copy(pastHistoryId = historyId)
            val stats = ShipEngine.computeStats(updated, compendium)
            updated.copy(currentHull = updated.currentHull.coerceIn(0, stats.maxHullIntegrity))
        }
    }

    fun setCrewRating(rating: Int) {
        updateActiveShip { it.copy(crewRating = rating.coerceIn(10, 80)) }
    }

    fun adjustHull(delta: Int) {
        updateActiveShip { ship ->
            val stats = ShipEngine.computeStats(ship, compendium)
            ship.copy(currentHull = (ship.currentHull + delta).coerceIn(0, stats.maxHullIntegrity))
        }
    }

    fun adjustVoidShields(delta: Int) {
        updateActiveShip { ship ->
            val stats = ShipEngine.computeStats(ship, compendium)
            ship.copy(currentVoidShields = (ship.currentVoidShields + delta).coerceIn(0, stats.maxVoidShields))
        }
    }

    fun resetVoidShields() {
        updateActiveShip { ship ->
            val stats = ShipEngine.computeStats(ship, compendium)
            ship.copy(currentVoidShields = stats.maxVoidShields)
        }
    }

    fun adjustCrewPopulation(delta: Int) {
        updateActiveShip { ship ->
            ship.copy(crewPopulation = (ship.crewPopulation + delta).coerceIn(0, 100))
        }
    }

    fun adjustMorale(delta: Int) {
        updateActiveShip { ship ->
            ship.copy(morale = (ship.morale + delta).coerceIn(0, 110))
        }
    }

    fun nextCombatTurn() {
        updateActiveShip { ship ->
            val stats = ShipEngine.computeStats(ship, compendium)
            val restoredShields = if (ship.statusSilentRunning) 0 else stats.maxVoidShields
            ship.copy(
                turnNumber = ship.turnNumber + 1,
                currentVoidShields = restoredShields
            )
        }
    }

    fun resetTurnCounter() {
        updateActiveShip { it.copy(turnNumber = 1) }
    }

    fun toggleFire() = updateActiveShip { it.copy(statusFire = !it.statusFire) }
    fun toggleDepressurised() = updateActiveShip { it.copy(statusDepressurised = !it.statusDepressurised) }
    fun toggleSilentRunning() = updateActiveShip { ship ->
        val nextSilent = !ship.statusSilentRunning
        ship.copy(
            statusSilentRunning = nextSilent,
            currentVoidShields = if (nextSilent) 0 else ship.currentVoidShields
        )
    }

    fun toggleEnginesDamaged() = updateActiveShip { it.copy(statusEnginesDamaged = !it.statusEnginesDamaged) }
    fun toggleBridgeDamaged() = updateActiveShip { it.copy(statusBridgeDamaged = !it.statusBridgeDamaged) }
    fun updateShipNotes(notes: String) = updateActiveShip { it.copy(notes = notes) }

    fun installFromCatalog(component: ShipComponent): String {
        val ship = activeShip()
        val stats = ShipEngine.computeStats(ship, compendium)
        if (stats.hull.hullClass !in component.allowedClasses) {
            return "Несовместимо с классом «${stats.hull.hullClass}»"
        }
        return when (component.category) {
            "Обязательный" -> {
                setEssentialComponent(component.slotType, component.id)
                "Установлено в слот «${component.slotType}»"
            }
            "Дополнительный" -> {
                if (component.id in ship.supplementalIds) {
                    "Уже установлено на корабле"
                } else {
                    toggleSupplemental(component.id)
                    "Добавлен модуль «${component.nameRu}»"
                }
            }
            "Вооружение" -> {
                val availableSlot = ShipSlotNames.weaponSlots.firstOrNull { slot ->
                    slot in component.allowedWeaponSlots &&
                        (stats.weaponSlotUsage[slot] ?: 0) < (stats.weaponSlotCapacity[slot] ?: 0)
                }
                if (availableSlot != null) {
                    addWeapon(availableSlot, component.id)
                    "Установлено в слот ${ShipSlotNames.weaponSlotRu(availableSlot)}"
                } else {
                    "Нет свободного подходящего орудийного слота"
                }
            }
            else -> "Неизвестный тип модуля"
        }
    }

    private fun persistShips(updated: List<SavedShip>, activeId: String) {
        _ships.value = updated
        _activeShipId.value = activeId
        storage.saveShips(updated)
        storage.saveActiveShipId(activeId)
    }
}
