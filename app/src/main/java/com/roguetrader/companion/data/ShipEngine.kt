package com.roguetrader.companion.data

import java.util.UUID
import kotlin.math.max

data class BridgeCheckReference(
    val title: String,
    val skill: String,
    val modifierText: String,
    val note: String
)

data class ComputedShipStats(
    val hull: ShipHull,
    val machineSpirit: MachineSpirit,
    val pastHistory: PastHistory,
    val totalSpCost: Int,
    val powerGenerated: Int,
    val powerUsed: Int,
    val spaceMax: Int,
    val spaceUsed: Int,
    val speed: Int,
    val manoeuvrability: Int,
    val detection: Int,
    val armour: Int,
    val maxHullIntegrity: Int,
    val turretRating: Int,
    val maxVoidShields: Int,
    val moraleModifier: Int,
    val crewModifier: Int,
    val weaponSlotUsage: Map<String, Int>,
    val weaponSlotCapacity: Map<String, Int>,
    val warnings: List<String>,
    val bridgeChecks: List<BridgeCheckReference>
) {
    val isPowerOverloaded: Boolean get() = powerUsed > powerGenerated
    val isSpaceOverloaded: Boolean get() = spaceUsed > spaceMax
    val powerRemaining: Int get() = powerGenerated - powerUsed
    val spaceRemaining: Int get() = spaceMax - spaceUsed
}

object ShipEngine {

    fun createShipFromPreset(
        preset: ShipPreset,
        data: CompendiumData,
        customId: String = UUID.randomUUID().toString()
    ): SavedShip {
        val installedWeapons = preset.weapons.mapIndexed { idx, (slot, compId) ->
            InstalledWeapon(
                id = "${customId}_wpn_$idx",
                slot = slot,
                componentId = compId
            )
        }
        val draft = SavedShip(
            id = customId,
            name = preset.name,
            hullId = preset.hullId,
            crewRating = preset.crewRating,
            machineSpiritId = preset.machineSpiritId,
            pastHistoryId = preset.pastHistoryId,
            essentialIds = preset.essentialIds,
            weapons = installedWeapons,
            supplementalIds = preset.supplementalIds
        )
        val computed = computeStats(draft, data)
        val startMorale = (100 + computed.moraleModifier).coerceIn(0, 110)
        return draft.copy(
            currentHull = computed.maxHullIntegrity,
            currentVoidShields = computed.maxVoidShields,
            crewPopulation = 100,
            morale = startMorale
        )
    }

    fun createDefaultShipForHull(
        hull: ShipHull,
        name: String,
        data: CompendiumData,
        customId: String = UUID.randomUUID().toString()
    ): SavedShip {
        val defaultEssentials = linkedMapOf<String, String>()
        for (slot in ShipSlotNames.essentialSlots) {
            val compatible = data.components.firstOrNull {
                it.category == "Обязательный" &&
                    it.slotType == slot &&
                    hull.hullClass in it.allowedClasses
            }
            if (compatible != null) {
                defaultEssentials[slot] = compatible.id
            }
        }
        val draft = SavedShip(
            id = customId,
            name = name,
            hullId = hull.id,
            crewRating = 30,
            machineSpiritId = "ms_none",
            pastHistoryId = "ph_none",
            essentialIds = defaultEssentials
        )
        val computed = computeStats(draft, data)
        return draft.copy(
            currentHull = computed.maxHullIntegrity,
            currentVoidShields = computed.maxVoidShields,
            crewPopulation = 100,
            morale = (100 + computed.moraleModifier).coerceIn(0, 110)
        )
    }

    fun changeHull(
        ship: SavedShip,
        newHull: ShipHull,
        data: CompendiumData
    ): SavedShip {
        val updatedEssentials = linkedMapOf<String, String>()
        for (slot in ShipSlotNames.essentialSlots) {
            val currentId = ship.essentialIds[slot]
            val currentComp = currentId?.let { data.componentsById[it] }
            if (currentComp != null && newHull.hullClass in currentComp.allowedClasses) {
                updatedEssentials[slot] = currentComp.id
            } else {
                val fallback = data.components.firstOrNull {
                    it.category == "Обязательный" &&
                        it.slotType == slot &&
                        newHull.hullClass in it.allowedClasses
                }
                if (fallback != null) {
                    updatedEssentials[slot] = fallback.id
                }
            }
        }

        val slotUsed = mutableMapOf<String, Int>()
        val keptWeapons = mutableListOf<InstalledWeapon>()
        for (w in ship.weapons) {
            val comp = data.componentsById[w.componentId] ?: continue
            val cap = newHull.weaponCapacity.capacityFor(w.slot)
            val used = slotUsed[w.slot] ?: 0
            if (newHull.hullClass in comp.allowedClasses &&
                w.slot in comp.allowedWeaponSlots &&
                used < cap
            ) {
                keptWeapons.add(w)
                slotUsed[w.slot] = used + 1
            }
        }

        val keptSupplementals = ship.supplementalIds.filter { id ->
            val comp = data.componentsById[id]
            comp != null && newHull.hullClass in comp.allowedClasses
        }

        val updated = ship.copy(
            hullId = newHull.id,
            essentialIds = updatedEssentials,
            weapons = keptWeapons,
            supplementalIds = keptSupplementals
        )
        val stats = computeStats(updated, data)
        return updated.copy(
            currentHull = updated.currentHull.coerceIn(0, stats.maxHullIntegrity),
            currentVoidShields = updated.currentVoidShields.coerceIn(0, stats.maxVoidShields)
        )
    }

    fun computeStats(ship: SavedShip, data: CompendiumData): ComputedShipStats {
        val hull = data.hullsById[ship.hullId] ?: data.hulls.first()
        val spirit = data.spiritsById[ship.machineSpiritId] ?: data.machineSpirits.first()
        val history = data.historiesById[ship.pastHistoryId] ?: data.pastHistories.first()

        var sp = hull.spCost
        var powerGen = max(0, spirit.modifiers.power)
        var powerUsed = 0
        var spaceUsed = 0

        var speed = hull.speed + spirit.modifiers.speed + history.modifiers.speed
        var manoeuvrability = hull.manoeuvrability + spirit.modifiers.manoeuvrability + history.modifiers.manoeuvrability
        var detection = hull.detection + spirit.modifiers.detection + history.modifiers.detection
        var armour = hull.armour + spirit.modifiers.armour + history.modifiers.armour
        var maxHull = hull.hullIntegrity + spirit.modifiers.hullIntegrity + history.modifiers.hullIntegrity
        var turrets = hull.turretRating
        var shields = 0
        var moraleMod = history.modifiers.morale
        var crewMod = history.modifiers.crew

        val warnings = mutableListOf<String>()

        fun applyComponent(comp: ShipComponent, checkCompatibility: Boolean = true) {
            sp += comp.spCost
            if (comp.power >= 0) {
                powerGen += comp.power
            } else {
                powerUsed += -comp.power
            }
            spaceUsed += comp.space
            speed += comp.modifiers.speed
            manoeuvrability += comp.modifiers.manoeuvrability
            detection += comp.modifiers.detection
            armour += comp.modifiers.armour
            maxHull += comp.modifiers.hullIntegrity
            turrets += comp.modifiers.turretRating
            shields += comp.modifiers.voidShields
            moraleMod += comp.modifiers.morale
            crewMod += comp.modifiers.crew

            if (checkCompatibility && hull.hullClass !in comp.allowedClasses) {
                warnings.add("Модуль «${comp.nameRu}» несовместим с классом «${hull.hullClass}»")
            }
        }

        for (slot in ShipSlotNames.essentialSlots) {
            val compId = ship.essentialIds[slot]
            val comp = compId?.let { data.componentsById[it] }
            if (comp == null) {
                warnings.add("Не установлен обязательный модуль: $slot")
            } else {
                applyComponent(comp)
            }
        }

        val weaponSlotUsage = mutableMapOf<String, Int>()
        for (slot in ShipSlotNames.weaponSlots) {
            weaponSlotUsage[slot] = 0
        }
        for (w in ship.weapons) {
            val comp = data.componentsById[w.componentId] ?: continue
            applyComponent(comp)
            weaponSlotUsage[w.slot] = (weaponSlotUsage[w.slot] ?: 0) + 1
            if (w.slot !in comp.allowedWeaponSlots) {
                warnings.add("Орудие «${comp.nameRu}» не предназначено для слота ${ShipSlotNames.weaponSlotRu(w.slot)}")
            }
        }
        for (slot in ShipSlotNames.weaponSlots) {
            val cap = hull.weaponCapacity.capacityFor(slot)
            val used = weaponSlotUsage[slot] ?: 0
            if (used > cap) {
                warnings.add("Превышен лимит орудий в слоте ${ShipSlotNames.weaponSlotRu(slot)}: $used/$cap")
            }
        }

        for (supId in ship.supplementalIds) {
            val comp = data.componentsById[supId] ?: continue
            applyComponent(comp)
        }

        if (powerUsed > powerGen) {
            warnings.add("ПЕРЕГРУЗКА ЭНЕРГИИ: требуется $powerUsed, доступно $powerGen!")
        }
        if (spaceUsed > hull.space) {
            warnings.add("ПЕРЕПОЛНЕНИЕ МЕСТА: занято $spaceUsed, доступно ${hull.space}!")
        }

        val effectiveSpeed = if (ship.statusEnginesDamaged) max(1, speed / 2) else max(1, speed)
        val bridgePenalty = if (ship.statusBridgeDamaged) -20 else 0
        val engineManoeuvrePenalty = if (ship.statusEnginesDamaged) -10 else 0
        val effectiveManoeuvre = manoeuvrability + bridgePenalty + engineManoeuvrePenalty
        val silentPenaltyNote = if (ship.statusSilentRunning) "Тихий ход: щиты выкл., врагам −20 к Обнаружению" else "Активные системы"

        val bridgeChecks = listOf(
            BridgeCheckReference(
                title = "Манёвр / Пилотирование",
                skill = "Пилотирование (Корабль)",
                modifierText = formatSigned(effectiveManoeuvre),
                note = "Скорость: $effectiveSpeed VU" + if (ship.statusEnginesDamaged) " (двигатели повреждены)" else ""
            ),
            BridgeCheckReference(
                title = "Сенсоры / Захват цели",
                skill = "Проницательность (Scrutiny)",
                modifierText = formatSigned(detection),
                note = silentPenaltyNote
            ),
            BridgeCheckReference(
                title = "Орудийный залп (экипаж)",
                skill = "Навык Стрельбы (НС)",
                modifierText = "База ${ship.crewRating}" + if (ship.statusSilentRunning) " (Тихий ход!)" else "",
                note = "Рейтинг экипажа ${ship.crewRating} (или НС канонира)"
            ),
            BridgeCheckReference(
                title = "Командование / Мораль",
                skill = "Командование (Command)",
                modifierText = if (bridgePenalty != 0) "$bridgePenalty (мостик повреждён)" else "+0 (Экипаж ${ship.crewRating})",
                note = "Текущая Мораль: ${ship.morale}%, Экипаж: ${ship.crewPopulation}%"
            ),
            BridgeCheckReference(
                title = "Аварийный ремонт",
                skill = "Техпользование (Tech-Use)",
                modifierText = "−10 (повреждён) / −20 (пожар)",
                note = if (ship.statusFire) "АКТИВЕН ПОЖАР (−1d5 корпус/экипаж в ход!)" else "Критич. пожаров нет"
            )
        )

        return ComputedShipStats(
            hull = hull,
            machineSpirit = spirit,
            pastHistory = history,
            totalSpCost = sp,
            powerGenerated = powerGen,
            powerUsed = powerUsed,
            spaceMax = hull.space,
            spaceUsed = spaceUsed,
            speed = effectiveSpeed,
            manoeuvrability = effectiveManoeuvre,
            detection = detection,
            armour = max(0, armour),
            maxHullIntegrity = max(1, maxHull),
            turretRating = max(0, turrets),
            maxVoidShields = max(0, shields),
            moraleModifier = moraleMod,
            crewModifier = crewMod,
            weaponSlotUsage = weaponSlotUsage,
            weaponSlotCapacity = hull.weaponCapacity.asMap(),
            warnings = warnings,
            bridgeChecks = bridgeChecks
        )
    }

    fun formatSigned(value: Int): String = if (value >= 0) "+$value" else "$value"
}
