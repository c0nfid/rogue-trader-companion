package com.roguetrader.companion.data

object SourceBooks {
    const val ALL = "Все"

    val codes = listOf("CRB", "ItS", "BFK", "NP", "HA", "FC", "SoI", "SR")

    fun compactCode(code: String): String = code

    fun shortLabel(code: String): String = when (code) {
        "CRB" -> "CRB"
        "ItS" -> "Into the Storm"
        "BFK" -> "Battlefleet Koronus"
        "NP" -> "Navis Primer"
        "HA" -> "Hostile Acquisitions"
        "FC" -> "Faith & Coin"
        "SoI" -> "Stars of Inequity"
        "SR" -> "Soul Reaver"
        else -> code
    }
}

object ShipSlotNames {
    val essentialSlots = listOf(
        "Плазменный двигатель",
        "Варп-двигатель",
        "Поле Геллера",
        "Пустотные щиты",
        "Мостик",
        "Жизнеобеспечение",
        "Жилые палубы",
        "Авгур-массив"
    )

    val weaponSlots = listOf("prow", "dorsal", "port", "starboard", "keel")

    fun weaponSlotRu(slot: String): String = when (slot) {
        "prow" -> "Нос (Prow)"
        "dorsal" -> "Спина (Dorsal)"
        "port" -> "Левый борт (Port)"
        "starboard" -> "Правый борт (Starboard)"
        "keel" -> "Киль (Keel)"
        else -> slot
    }
}

data class RuleTable(
    val headers: List<String>,
    val rows: List<List<String>>
)

data class RuleEntry(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val category: String,
    val source: String,
    val summary: String,
    val body: String,
    val table: RuleTable?
)

data class WeaponQuality(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val source: String,
    val description: String
)

data class CriticalTier(
    val severity: String,
    val head: String,
    val arm: String,
    val body: String,
    val leg: String
)

data class CriticalTable(
    val id: String,
    val damageTypeRu: String,
    val damageTypeEn: String,
    val source: String,
    val entries: List<CriticalTier>
)

data class StatPair(
    val label: String,
    val value: String
)

data class ItemEntry(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val category: String,
    val subCategory: String,
    val source: String,
    val artKey: String,
    val availability: String,
    val availabilityMod: Int,
    val weight: String,
    val stats: List<StatPair>,
    val qualities: List<String>,
    val description: String
)

data class CareerEntry(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val careerType: String,
    val source: String,
    val artKey: String,
    val shipRole: String,
    val keyCharacteristics: String,
    val specialAbility: String,
    val startingSkills: String,
    val startingTalents: String,
    val startingGear: String,
    val rankPath: List<String>,
    val description: String
)

data class CraftsmanshipTierInfo(
    val tier: String,
    val mod: String,
    val effect: String
)

data class CyberneticEntry(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val category: String,
    val source: String,
    val artKey: String,
    val availability: String,
    val availabilityMod: Int,
    val surgeryDifficulty: String,
    val stats: List<StatPair>,
    val description: String
)

data class PowerEntry(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val tradition: String,
    val discipline: String,
    val source: String,
    val action: String,
    val focusTest: String,
    val range: String,
    val sustained: String,
    val xpCost: String,
    val prerequisites: String,
    val description: String,
    val overbleedOrMastery: String
)

data class WarpTableEntry(
    val roll: String,
    val nameRu: String,
    val nameEn: String,
    val effect: String
)

data class ActionEntry(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val mode: String,
    val actionType: String,
    val subtypes: List<String>,
    val source: String,
    val skillTest: String,
    val role: String,
    val summary: String,
    val effect: String
)

data class WeaponCapacity(
    val prow: Int,
    val dorsal: Int,
    val port: Int,
    val starboard: Int,
    val keel: Int
) {
    fun capacityFor(slot: String): Int = when (slot) {
        "prow" -> prow
        "dorsal" -> dorsal
        "port" -> port
        "starboard" -> starboard
        "keel" -> keel
        else -> 0
    }

    fun asMap(): Map<String, Int> = mapOf(
        "prow" to prow,
        "dorsal" to dorsal,
        "port" to port,
        "starboard" to starboard,
        "keel" to keel
    )
}

data class ShipHull(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val hullClass: String,
    val source: String,
    val spCost: Int,
    val speed: Int,
    val manoeuvrability: Int,
    val detection: Int,
    val armour: Int,
    val hullIntegrity: Int,
    val turretRating: Int,
    val space: Int,
    val weaponCapacity: WeaponCapacity,
    val description: String,
    val builtInPowerDelta: Int = 0
) {
    val isCapitalClass: Boolean
        get() = hullClass in setOf("Лёгкий крейсер", "Крейсер", "Линейный крейсер", "Гранд-крейсер")
}

data class ShipModifiers(
    val speed: Int = 0,
    val manoeuvrability: Int = 0,
    val detection: Int = 0,
    val armour: Int = 0,
    val hullIntegrity: Int = 0,
    val turretRating: Int = 0,
    val voidShields: Int = 0,
    val morale: Int = 0,
    val crew: Int = 0,
    val power: Int = 0
)

data class ShipWeaponStats(
    val strength: Int,
    val damage: String,
    val critRating: Int,
    val range: Int
)

data class ShipComponent(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val category: String,
    val slotType: String,
    val source: String,
    val allowedClasses: List<String>,
    val allowedWeaponSlots: List<String>,
    val power: Int,
    val space: Int,
    val spCost: Int,
    val modifiers: ShipModifiers,
    val weaponStats: ShipWeaponStats?,
    val description: String,
    val capitalPower: Int? = null,
    val capitalSpace: Int? = null,
    val uniqueOnShip: Boolean = false,
    val allowedHullIds: List<String> = emptyList()
) {
    fun effectivePower(hull: ShipHull): Int =
        if (hull.isCapitalClass) (capitalPower ?: power) else power

    fun effectiveSpace(hull: ShipHull): Int =
        if (hull.isCapitalClass) (capitalSpace ?: space) else space

    fun isCompatibleWith(hull: ShipHull): Boolean =
        hull.hullClass in allowedClasses || hull.id in allowedHullIds

    fun hasCapitalScaling(): Boolean =
        (capitalPower != null && capitalPower != power) ||
            (capitalSpace != null && capitalSpace != space)
}

data class MachineSpirit(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val source: String,
    val modifiers: ShipModifiers,
    val effect: String
)

data class PastHistory(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val source: String,
    val modifiers: ShipModifiers,
    val effect: String
)

data class ShipCriticalHit(
    val roll: String,
    val nameRu: String,
    val nameEn: String,
    val effect: String
)

data class InstalledWeapon(
    val id: String,
    val slot: String,
    val componentId: String
)

data class ShipPreset(
    val name: String,
    val hullId: String,
    val crewRating: Int,
    val machineSpiritId: String,
    val pastHistoryId: String,
    val essentialIds: Map<String, String>,
    val weapons: List<Pair<String, String>>,
    val supplementalIds: List<String>
)

data class SavedShip(
    val id: String,
    val name: String,
    val hullId: String,
    val crewRating: Int = 30,
    val machineSpiritId: String = "ms_none",
    val pastHistoryId: String = "ph_none",
    val essentialIds: Map<String, String> = emptyMap(),
    val weapons: List<InstalledWeapon> = emptyList(),
    val supplementalIds: List<String> = emptyList(),
    val currentHull: Int = 35,
    val currentVoidShields: Int = 1,
    val crewPopulation: Int = 100,
    val morale: Int = 100,
    val turnNumber: Int = 1,
    val statusFire: Boolean = false,
    val statusDepressurised: Boolean = false,
    val statusSilentRunning: Boolean = false,
    val statusEnginesDamaged: Boolean = false,
    val statusBridgeDamaged: Boolean = false,
    val damagedComponentIds: Set<String> = emptySet(),
    val notes: String = ""
)

data class CompendiumData(
    val rules: List<RuleEntry>,
    val weaponQualities: List<WeaponQuality>,
    val criticalTables: List<CriticalTable>,
    val careers: List<CareerEntry>,
    val items: List<ItemEntry>,
    val cybernetics: List<CyberneticEntry>,
    val cyberCraftsmanshipGuide: List<CraftsmanshipTierInfo>,
    val powers: List<PowerEntry>,
    val phenomenaTable: List<WarpTableEntry>,
    val perilsTable: List<WarpTableEntry>,
    val actions: List<ActionEntry>,
    val hulls: List<ShipHull>,
    val components: List<ShipComponent>,
    val machineSpirits: List<MachineSpirit>,
    val pastHistories: List<PastHistory>,
    val shipCriticalHits: List<ShipCriticalHit>,
    val shipPresets: List<ShipPreset>
) {
    val hullsById: Map<String, ShipHull> by lazy { hulls.associateBy { it.id } }
    val componentsById: Map<String, ShipComponent> by lazy { components.associateBy { it.id } }
    val spiritsById: Map<String, MachineSpirit> by lazy { machineSpirits.associateBy { it.id } }
    val historiesById: Map<String, PastHistory> by lazy { pastHistories.associateBy { it.id } }
}

data class DiceRollEntry(
    val id: String,
    val value: Int,
    val timestampLabel: String
)
