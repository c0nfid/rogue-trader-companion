package com.roguetrader.companion.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class LocalStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("rogue_trader_companion_prefs", Context.MODE_PRIVATE)

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, true)

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun loadBookmarks(): Set<String> =
        prefs.getStringSet(KEY_BOOKMARKS, emptySet())?.toSet() ?: emptySet()

    fun saveBookmarks(bookmarks: Set<String>) {
        prefs.edit().putStringSet(KEY_BOOKMARKS, bookmarks).apply()
    }

    fun loadDiceHistory(): List<DiceRollEntry> {
        val raw = prefs.getString(KEY_DICE_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<DiceRollEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    DiceRollEntry(
                        id = obj.getString("id"),
                        value = obj.getInt("value"),
                        timestampLabel = obj.getString("timestampLabel")
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    fun saveDiceHistory(history: List<DiceRollEntry>) {
        val arr = JSONArray()
        history.take(50).forEach { entry ->
            arr.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("value", entry.value)
                    .put("timestampLabel", entry.timestampLabel)
            )
        }
        prefs.edit().putString(KEY_DICE_HISTORY, arr.toString()).apply()
    }

    fun loadActiveShipId(): String? = prefs.getString(KEY_ACTIVE_SHIP_ID, null)

    fun saveActiveShipId(shipId: String?) {
        prefs.edit().putString(KEY_ACTIVE_SHIP_ID, shipId).apply()
    }

    fun loadShips(): List<SavedShip> {
        val raw = prefs.getString(KEY_SHIPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<SavedShip>(arr.length())
            for (i in 0 until arr.length()) {
                list.add(deserializeShip(arr.getJSONObject(i)))
            }
            list
        }.getOrDefault(emptyList())
    }

    fun saveShips(ships: List<SavedShip>) {
        val arr = JSONArray()
        ships.forEach { ship -> arr.put(serializeShip(ship)) }
        prefs.edit().putString(KEY_SHIPS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_DICE_HISTORY = "dice_history"
        private const val KEY_SHIPS = "saved_ships"
        private const val KEY_ACTIVE_SHIP_ID = "active_ship_id"

        fun serializeShip(ship: SavedShip): JSONObject {
            val essObj = JSONObject()
            ship.essentialIds.forEach { (k, v) -> essObj.put(k, v) }

            val weaponsArr = JSONArray()
            ship.weapons.forEach { w ->
                weaponsArr.put(
                    JSONObject()
                        .put("id", w.id)
                        .put("slot", w.slot)
                        .put("componentId", w.componentId)
                )
            }

            val supArr = JSONArray()
            ship.supplementalIds.forEach { supArr.put(it) }

            val damagedArr = JSONArray()
            ship.damagedComponentIds.forEach { damagedArr.put(it) }

            return JSONObject()
                .put("id", ship.id)
                .put("name", ship.name)
                .put("hullId", ship.hullId)
                .put("crewRating", ship.crewRating)
                .put("machineSpiritId", ship.machineSpiritId)
                .put("pastHistoryId", ship.pastHistoryId)
                .put("essentialIds", essObj)
                .put("weapons", weaponsArr)
                .put("supplementalIds", supArr)
                .put("currentHull", ship.currentHull)
                .put("currentVoidShields", ship.currentVoidShields)
                .put("crewPopulation", ship.crewPopulation)
                .put("morale", ship.morale)
                .put("turnNumber", ship.turnNumber)
                .put("statusFire", ship.statusFire)
                .put("statusDepressurised", ship.statusDepressurised)
                .put("statusSilentRunning", ship.statusSilentRunning)
                .put("statusEnginesDamaged", ship.statusEnginesDamaged)
                .put("statusBridgeDamaged", ship.statusBridgeDamaged)
                .put("damagedComponentIds", damagedArr)
                .put("notes", ship.notes)
        }

        fun deserializeShip(obj: JSONObject): SavedShip {
            val essObj = obj.optJSONObject("essentialIds") ?: JSONObject()
            val essMap = linkedMapOf<String, String>()
            val keys = essObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                essMap[k] = essObj.getString(k)
            }

            val weaponsArr = obj.optJSONArray("weapons") ?: JSONArray()
            val weapons = ArrayList<InstalledWeapon>(weaponsArr.length())
            for (i in 0 until weaponsArr.length()) {
                val w = weaponsArr.getJSONObject(i)
                weapons.add(
                    InstalledWeapon(
                        id = w.getString("id"),
                        slot = w.getString("slot"),
                        componentId = w.getString("componentId")
                    )
                )
            }

            val supArr = obj.optJSONArray("supplementalIds") ?: JSONArray()
            val supplementals = ArrayList<String>(supArr.length())
            for (i in 0 until supArr.length()) {
                supplementals.add(supArr.getString(i))
            }

            val dmgArr = obj.optJSONArray("damagedComponentIds") ?: JSONArray()
            val damaged = linkedSetOf<String>()
            for (i in 0 until dmgArr.length()) {
                damaged.add(dmgArr.getString(i))
            }

            return SavedShip(
                id = obj.getString("id"),
                name = obj.getString("name"),
                hullId = obj.getString("hullId"),
                crewRating = obj.optInt("crewRating", 30),
                machineSpiritId = obj.optString("machineSpiritId", "ms_none"),
                pastHistoryId = obj.optString("pastHistoryId", "ph_none"),
                essentialIds = essMap,
                weapons = weapons,
                supplementalIds = supplementals,
                currentHull = obj.optInt("currentHull", 35),
                currentVoidShields = obj.optInt("currentVoidShields", 1),
                crewPopulation = obj.optInt("crewPopulation", 100),
                morale = obj.optInt("morale", 100),
                turnNumber = obj.optInt("turnNumber", 1),
                statusFire = obj.optBoolean("statusFire", false),
                statusDepressurised = obj.optBoolean("statusDepressurised", false),
                statusSilentRunning = obj.optBoolean("statusSilentRunning", false),
                statusEnginesDamaged = obj.optBoolean("statusEnginesDamaged", false),
                statusBridgeDamaged = obj.optBoolean("statusBridgeDamaged", false),
                damagedComponentIds = damaged,
                notes = obj.optString("notes", "")
            )
        }
    }
}
