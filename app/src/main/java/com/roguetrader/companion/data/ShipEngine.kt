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
    val foreArmourBonus: Int = 0,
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

    /** CRB Table 8-4 Crew Rating SP adjustments. */
    fun crewRatingSpCost(crewRating: Int): Int = when {
        crewRating <= 20 -> -5
        crewRating <= 30 -> 0
        crewRating <= 40 -> 5
        crewRating <= 50 -> 15
        else -> 25
    }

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
        val startCrew = (100 + computed.crewModifier).coerceIn(0, 100)
        return draft.copy(
            currentHull = computed.maxHullIntegrity,
            currentVoidShields = computed.maxVoidShields,
            crewPopulation = startCrew,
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
                    it.isCompatibleWith(hull)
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
            crewPopulation = (100 + computed.crewModifier).coerceIn(0, 100),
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
            if (currentComp != null && currentComp.isCompatibleWith(newHull)) {
                updatedEssentials[slot] = currentComp.id
            } else {
                val fallback = data.components.firstOrNull {
                    it.category == "Обязательный" &&
                        it.slotType == slot &&
                        it.isCompatibleWith(newHull)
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
            if (comp.isCompatibleWith(newHull) &&
                w.slot in comp.allowedWeaponSlots &&
                used < cap
            ) {
                keptWeapons.add(w)
                slotUsed[w.slot] = used + 1
            }
        }

        val keptSupplementals = ship.supplementalIds.filter { id ->
            val comp = data.componentsById[id]
            comp != null && comp.isCompatibleWith(newHull)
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

        var sp = max(0, hull.spCost + crewRatingSpCost(ship.crewRating))
        var powerGen = 0
        var powerUsed = 0
        var spaceUsed = 0

        if (hull.builtInPowerDelta > 0) {
            powerGen += hull.builtInPowerDelta
        } else if (hull.builtInPowerDelta < 0) {
            powerUsed += -hull.builtInPowerDelta
        }

        var speed = hull.speed + spirit.modifiers.speed + history.modifiers.speed
        var manoeuvrability = hull.manoeuvrability + spirit.modifiers.manoeuvrability + history.modifiers.manoeuvrability
        var detection = hull.detection + spirit.modifiers.detection + history.modifiers.detection
        var armour = hull.armour + spirit.modifiers.armour + history.modifiers.armour
        var maxHull = hull.hullIntegrity + spirit.modifiers.hullIntegrity + history.modifiers.hullIntegrity
        var turrets = hull.turretRating
        var shields = 0
        var moraleMod = spirit.modifiers.morale + history.modifiers.morale
        var crewMod = spirit.modifiers.crew + history.modifiers.crew

        val warnings = mutableListOf<String>()

        fun applyComponent(comp: ShipComponent, checkCompatibility: Boolean = true) {
            val effPower = comp.effectivePower(hull)
            val effSpace = comp.effectiveSpace(hull)
            sp += comp.spCost
            if (effPower >= 0) {
                powerGen += effPower
            } else {
                powerUsed += -effPower
            }
            spaceUsed += effSpace
            speed += comp.modifiers.speed
            manoeuvrability += comp.modifiers.manoeuvrability
            detection += comp.modifiers.detection
            armour += comp.modifiers.armour
            maxHull += comp.modifiers.hullIntegrity
            turrets += comp.modifiers.turretRating
            shields += comp.modifiers.voidShields
            moraleMod += comp.modifiers.morale
            crewMod += comp.modifiers.crew

            if (checkCompatibility && !comp.isCompatibleWith(hull)) {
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

        // Spirit and Past History power modifiers adjust total generated reactor output (e.g. Wolf in Sheep's Clothing -2 Power)
        powerGen = max(0, powerGen + spirit.modifiers.power + history.modifiers.power)

        val weaponSlotUsage = mutableMapOf<String, Int>()
        for (slot in ShipSlotNames.weaponSlots) {
            weaponSlotUsage[slot] = 0
        }
        var hasProwMacroOrLance = false
        for (w in ship.weapons) {
            val comp = data.componentsById[w.componentId] ?: continue
            applyComponent(comp)
            weaponSlotUsage[w.slot] = (weaponSlotUsage[w.slot] ?: 0) + 1
            if (w.slot !in comp.allowedWeaponSlots) {
                warnings.add("Орудие «${comp.nameRu}» не предназначено для слота ${ShipSlotNames.weaponSlotRu(w.slot)}")
            }
            if (w.slot == "prow" && comp.slotType in setOf("Макробатарея", "Лэнс")) {
                hasProwMacroOrLance = true
            }
        }
        for (slot in ShipSlotNames.weaponSlots) {
            val cap = hull.weaponCapacity.capacityFor(slot)
            val used = weaponSlotUsage[slot] ?: 0
            if (used > cap) {
                warnings.add("Превышен лимит орудий в слоте ${ShipSlotNames.weaponSlotRu(slot)}: $used/$cap")
            }
        }

        val seenUniqueIds = mutableSetOf<String>()
        for (supId in ship.supplementalIds) {
            val comp = data.componentsById[supId] ?: continue
            applyComponent(comp)
            if (comp.uniqueOnShip && !seenUniqueIds.add(comp.id)) {
                warnings.add("Уникальный модуль «${comp.nameRu}» (†) нельзя устанавливать повторно")
            }
        }

        val hasArmouredProw = "comp_sup_armoured_prow" in ship.supplementalIds
        val foreArmourBonus = if (hasArmouredProw) 4 else 0
        if (hasArmouredProw && hasProwMacroOrLance) {
            warnings.add("Бронированный нос несовместим с носовыми макробатареями и лэнсами")
        }

        if (powerUsed > powerGen) {
            warnings.add("ПЕРЕГРУЗКА ЭНЕРГИИ: требуется $powerUsed, доступно $powerGen!")
        }
        if (spaceUsed > hull.space) {
            warnings.add("ПЕРЕПОЛНЕНИЕ МЕСТА: занято $spaceUsed, доступно ${hull.space}!")
        }

        // CRB p.222 Engines Crippled halves Speed (no -10 Man penalty); CRB p.214 Silent Running halves Speed.
        val speedAfterEngines = if (ship.statusEnginesDamaged) max(1, speed / 2) else max(1, speed)
        val effectiveSpeed = if (ship.statusSilentRunning) max(1, speedAfterEngines / 2) else speedAfterEngines
        val effectiveManoeuvre = manoeuvrability

        val speedNotes = buildList {
            add("Скорость: $effectiveSpeed VU")
            if (ship.statusEnginesDamaged) add("двигатели повреждены (½)")
            if (ship.statusSilentRunning) add("Тихий ход (½, проверки на шаг сложнее)")
        }.joinToString(" • ")

        val silentSensorNote = if (ship.statusSilentRunning) {
            "Тихий ход: щиты выкл., врагам −20 к Обнаружению, проверки на шаг сложнее"
        } else {
            "Активные системы"
        }

        val bridgeNote = if (ship.statusBridgeDamaged) {
            "Мостик повреждён (бонусы модуля мостика отключены)"
        } else {
            "Текущая Мораль: ${ship.morale}%, Экипаж: ${ship.crewPopulation}%"
        }

        val bridgeChecks = listOf(
            BridgeCheckReference(
                title = "Манёвр / Пилотирование",
                skill = "Пилотирование (Корабль)",
                modifierText = formatSigned(effectiveManoeuvre),
                note = speedNotes
            ),
            BridgeCheckReference(
                title = "Сенсоры / Захват цели",
                skill = "Проницательность (Scrutiny)",
                modifierText = formatSigned(detection),
                note = silentSensorNote
            ),
            BridgeCheckReference(
                title = "Орудийный залп (экипаж)",
                skill = "Навык Стрельбы (НС)",
                modifierText = "База ${ship.crewRating}" + if (ship.statusSilentRunning) " (−10)" else "",
                note = "Рейтинг экипажа ${ship.crewRating} (или НС канонира)"
            ),
            BridgeCheckReference(
                title = "Командование / Мораль",
                skill = "Командование (Command)",
                modifierText = if (ship.statusBridgeDamaged) "Мостик поврежд." else "+0 (Экипаж ${ship.crewRating})",
                note = bridgeNote
            ),
            BridgeCheckReference(
                title = "Аварийный ремонт / Пожар",
                skill = "Техпользование (+0) / Командование (−10)",
                modifierText = if (ship.statusFire) "Пожар: Ком. −10" else "Ремонт: Тех. +0",
                note = if (ship.statusFire) {
                    "АКТИВЕН ПОЖАР (−1d5 Экипаж и −1d10 Мораль в ход!)"
                } else {
                    "Критич. пожаров нет"
                }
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
            foreArmourBonus = foreArmourBonus,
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
