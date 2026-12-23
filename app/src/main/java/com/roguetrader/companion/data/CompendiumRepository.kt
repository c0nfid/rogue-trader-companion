package com.roguetrader.companion.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object CompendiumRepository {

    fun loadFromAssets(context: Context): CompendiumData {
        val assets = context.assets
        fun readAsset(fileName: String): String =
            assets.open("data/$fileName").bufferedReader(Charsets.UTF_8).use { it.readText() }

        return parseAll(
            rulesJson = readAsset("rules.json"),
            careersJson = readAsset("careers.json"),
            itemsJson = readAsset("items.json"),
            cyberneticsJson = readAsset("cybernetics.json"),
            powersJson = readAsset("powers.json"),
            actionsJson = readAsset("actions.json"),
            shipJson = readAsset("ship_data.json")
        )
    }

    fun parseAll(
        rulesJson: String,
        careersJson: String,
        itemsJson: String,
        cyberneticsJson: String,
        powersJson: String,
        actionsJson: String,
        shipJson: String
    ): CompendiumData {
        val rulesRoot = JSONObject(rulesJson)
        val careersRoot = JSONObject(careersJson)
        val itemsRoot = JSONObject(itemsJson)
        val cyberRoot = JSONObject(cyberneticsJson)
        val powersRoot = JSONObject(powersJson)
        val actionsRoot = JSONObject(actionsJson)
        val shipRoot = JSONObject(shipJson)

        val rules = rulesRoot.getJSONArray("rules").mapObjects { obj ->
            val tableObj = obj.optJSONObject("table")
            RuleEntry(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                category = obj.getString("category"),
                source = obj.getString("source"),
                summary = obj.getString("summary"),
                body = obj.getString("body"),
                table = tableObj?.let { t ->
                    RuleTable(
                        headers = t.getJSONArray("headers").toStringList(),
                        rows = t.getJSONArray("rows").mapArrays { row -> row.toStringList() }
                    )
                }
            )
        }

        val weaponQualities = rulesRoot.getJSONArray("weaponQualities").mapObjects { obj ->
            WeaponQuality(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                source = obj.getString("source"),
                description = obj.getString("description")
            )
        }

        val criticalTables = rulesRoot.getJSONArray("criticalTables").mapObjects { obj ->
            CriticalTable(
                id = obj.getString("id"),
                damageTypeRu = obj.getString("damageTypeRu"),
                damageTypeEn = obj.getString("damageTypeEn"),
                source = obj.getString("source"),
                entries = obj.getJSONArray("entries").mapObjects { row ->
                    CriticalTier(
                        severity = row.getString("severity"),
                        head = row.getString("head"),
                        arm = row.getString("arm"),
                        body = row.getString("body"),
                        leg = row.getString("leg")
                    )
                }
            )
        }

        val careers = careersRoot.getJSONArray("careers").mapObjects { obj ->
            CareerEntry(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                careerType = obj.getString("careerType"),
                source = obj.getString("source"),
                artKey = obj.optString("artKey", "art_class_rogue_trader"),
                shipRole = obj.getString("shipRole"),
                keyCharacteristics = obj.getString("keyCharacteristics"),
                specialAbility = obj.getString("specialAbility"),
                startingSkills = obj.getString("startingSkills"),
                startingTalents = obj.getString("startingTalents"),
                startingGear = obj.getString("startingGear"),
                rankPath = obj.getJSONArray("rankPath").toStringList(),
                description = obj.getString("description")
            )
        }

        val items = itemsRoot.getJSONArray("items").mapObjects { obj ->
            ItemEntry(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                category = obj.getString("category"),
                subCategory = obj.getString("subCategory"),
                source = obj.getString("source"),
                artKey = obj.optString("artKey", "art_auspex"),
                availability = obj.getString("availability"),
                availabilityMod = obj.getInt("availabilityMod"),
                weight = obj.getString("weight"),
                stats = obj.getJSONArray("stats").mapObjects { st ->
                    StatPair(st.getString("label"), st.getString("value"))
                },
                qualities = obj.getJSONArray("qualities").toStringList(),
                description = obj.getString("description")
            )
        }

        val cyberCraftsmanshipGuide = cyberRoot.getJSONArray("craftsmanshipGuide").mapObjects { obj ->
            CraftsmanshipTierInfo(
                tier = obj.getString("tier"),
                mod = obj.getString("mod"),
                effect = obj.getString("effect")
            )
        }

        val cybernetics = cyberRoot.getJSONArray("cybernetics").mapObjects { obj ->
            CyberneticEntry(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                category = obj.getString("category"),
                source = obj.getString("source"),
                artKey = obj.optString("artKey", "art_bionic_limb"),
                availability = obj.getString("availability"),
                availabilityMod = obj.getInt("availabilityMod"),
                surgeryDifficulty = obj.getString("surgeryDifficulty"),
                stats = obj.getJSONArray("stats").mapObjects { st ->
                    StatPair(st.getString("label"), st.getString("value"))
                },
                description = obj.getString("description")
            )
        }

        val powers = powersRoot.getJSONArray("powers").mapObjects { obj ->
            PowerEntry(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                tradition = obj.getString("tradition"),
                discipline = obj.getString("discipline"),
                source = obj.getString("source"),
                action = obj.getString("action"),
                focusTest = obj.getString("focusTest"),
                range = obj.getString("range"),
                sustained = obj.getString("sustained"),
                xpCost = obj.getString("xpCost"),
                prerequisites = obj.getString("prerequisites"),
                description = obj.getString("description"),
                overbleedOrMastery = obj.getString("overbleedOrMastery")
            )
        }

        val phenomenaTable = powersRoot.getJSONArray("phenomenaTable").mapObjects { obj ->
            WarpTableEntry(
                roll = obj.getString("roll"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                effect = obj.getString("effect")
            )
        }

        val perilsTable = powersRoot.getJSONArray("perilsTable").mapObjects { obj ->
            WarpTableEntry(
                roll = obj.getString("roll"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                effect = obj.getString("effect")
            )
        }

        val actions = actionsRoot.getJSONArray("actions").mapObjects { obj ->
            ActionEntry(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                mode = obj.getString("mode"),
                actionType = obj.getString("actionType"),
                subtypes = obj.getJSONArray("subtypes").toStringList(),
                source = obj.getString("source"),
                skillTest = obj.getString("skillTest"),
                role = obj.getString("role"),
                summary = obj.getString("summary"),
                effect = obj.getString("effect")
            )
        }

        val hulls = shipRoot.getJSONArray("hulls").mapObjects { obj ->
            val cap = obj.getJSONObject("weaponCapacity")
            ShipHull(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                hullClass = obj.getString("hullClass"),
                source = obj.getString("source"),
                spCost = obj.getInt("spCost"),
                speed = obj.getInt("speed"),
                manoeuvrability = obj.getInt("manoeuvrability"),
                detection = obj.getInt("detection"),
                armour = obj.getInt("armour"),
                hullIntegrity = obj.getInt("hullIntegrity"),
                turretRating = obj.getInt("turretRating"),
                space = obj.getInt("space"),
                weaponCapacity = WeaponCapacity(
                    prow = cap.getInt("prow"),
                    dorsal = cap.getInt("dorsal"),
                    port = cap.getInt("port"),
                    starboard = cap.getInt("starboard"),
                    keel = cap.getInt("keel")
                ),
                description = obj.getString("description"),
                builtInPowerDelta = obj.optInt("builtInPowerDelta", 0)
            )
        }

        val components = shipRoot.getJSONArray("components").mapObjects { obj ->
            val modsObj = obj.getJSONObject("modifiers")
            val wpnObj = obj.optJSONObject("weaponStats")
            val capPower = if (obj.has("capitalPower") && !obj.isNull("capitalPower")) obj.getInt("capitalPower") else null
            val capSpace = if (obj.has("capitalSpace") && !obj.isNull("capitalSpace")) obj.getInt("capitalSpace") else null
            val extraHulls = obj.optJSONArray("allowedHullIds")?.toStringList() ?: emptyList()
            ShipComponent(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                category = obj.getString("category"),
                slotType = obj.getString("slotType"),
                source = obj.getString("source"),
                allowedClasses = obj.getJSONArray("allowedClasses").toStringList(),
                allowedWeaponSlots = obj.getJSONArray("allowedWeaponSlots").toStringList(),
                power = obj.getInt("power"),
                space = obj.getInt("space"),
                spCost = obj.getInt("spCost"),
                modifiers = parseModifiers(modsObj),
                weaponStats = wpnObj?.let { w ->
                    ShipWeaponStats(
                        strength = w.getInt("strength"),
                        damage = w.getString("damage"),
                        critRating = w.getInt("critRating"),
                        range = w.getInt("range")
                    )
                },
                description = obj.getString("description"),
                capitalPower = capPower,
                capitalSpace = capSpace,
                uniqueOnShip = obj.optBoolean("uniqueOnShip", false),
                allowedHullIds = extraHulls
            )
        }

        val machineSpirits = shipRoot.getJSONArray("machineSpirits").mapObjects { obj ->
            MachineSpirit(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                source = obj.getString("source"),
                modifiers = parseModifiers(obj.getJSONObject("modifiers")),
                effect = obj.getString("effect")
            )
        }

        val pastHistories = shipRoot.getJSONArray("pastHistories").mapObjects { obj ->
            PastHistory(
                id = obj.getString("id"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                source = obj.getString("source"),
                modifiers = parseModifiers(obj.getJSONObject("modifiers")),
                effect = obj.getString("effect")
            )
        }

        val shipCriticalHits = shipRoot.getJSONArray("criticalHits").mapObjects { obj ->
            ShipCriticalHit(
                roll = obj.getString("roll"),
                nameRu = obj.getString("nameRu"),
                nameEn = obj.getString("nameEn"),
                effect = obj.getString("effect")
            )
        }

        val shipPresets = shipRoot.getJSONArray("presets").mapObjects { obj ->
            val essObj = obj.getJSONObject("essentialIds")
            val essMap = linkedMapOf<String, String>()
            val keys = essObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                essMap[k] = essObj.getString(k)
            }
            val wpnList = obj.getJSONArray("weapons").mapObjects { w ->
                w.getString("slot") to w.getString("componentId")
            }
            ShipPreset(
                name = obj.getString("name"),
                hullId = obj.getString("hullId"),
                crewRating = obj.getInt("crewRating"),
                machineSpiritId = obj.getString("machineSpiritId"),
                pastHistoryId = obj.getString("pastHistoryId"),
                essentialIds = essMap,
                weapons = wpnList,
                supplementalIds = obj.getJSONArray("supplementalIds").toStringList()
            )
        }

        return CompendiumData(
            rules = rules,
            weaponQualities = weaponQualities,
            criticalTables = criticalTables,
            careers = careers,
            items = items,
            cybernetics = cybernetics,
            cyberCraftsmanshipGuide = cyberCraftsmanshipGuide,
            powers = powers,
            phenomenaTable = phenomenaTable,
            perilsTable = perilsTable,
            actions = actions,
            hulls = hulls,
            components = components,
            machineSpirits = machineSpirits,
            pastHistories = pastHistories,
            shipCriticalHits = shipCriticalHits,
            shipPresets = shipPresets
        )
    }

    fun matchesQuery(query: String, vararg fields: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        val tokens = trimmed.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val combined = fields.joinToString(" ").lowercase()
        return tokens.all { token -> combined.contains(token) }
    }

    private fun parseModifiers(obj: JSONObject): ShipModifiers = ShipModifiers(
        speed = obj.optInt("speed", 0),
        manoeuvrability = obj.optInt("manoeuvrability", 0),
        detection = obj.optInt("detection", 0),
        armour = obj.optInt("armour", 0),
        hullIntegrity = obj.optInt("hullIntegrity", 0),
        turretRating = obj.optInt("turretRating", 0),
        voidShields = obj.optInt("voidShields", 0),
        morale = obj.optInt("morale", 0),
        crew = obj.optInt("crew", 0),
        power = obj.optInt("power", 0)
    )

    private inline fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> {
        val result = ArrayList<T>(length())
        for (i in 0 until length()) {
            result.add(transform(getJSONObject(i)))
        }
        return result
    }

    private inline fun <T> JSONArray.mapArrays(transform: (JSONArray) -> T): List<T> {
        val result = ArrayList<T>(length())
        for (i in 0 until length()) {
            result.add(transform(getJSONArray(i)))
        }
        return result
    }

    private fun JSONArray.toStringList(): List<String> {
        val result = ArrayList<String>(length())
        for (i in 0 until length()) {
            result.add(getString(i))
        }
        return result
    }
}
