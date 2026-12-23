package com.roguetrader.companion.ui.components

import androidx.annotation.DrawableRes
import com.roguetrader.companion.R

object ArtRegistry {

    @DrawableRes
    fun drawableFor(artKey: String): Int = when (artKey) {
        "art_chainsword" -> R.drawable.art_chainsword
        "art_power_sword" -> R.drawable.art_power_sword
        "art_power_fist" -> R.drawable.art_power_fist
        "art_force_weapon" -> R.drawable.art_force_weapon
        "art_axe_hammer" -> R.drawable.art_axe_hammer
        "art_xenos_blade" -> R.drawable.art_xenos_blade
        "art_bolter" -> R.drawable.ill_wpn_bolter
        "art_lasgun" -> R.drawable.art_lasgun
        "art_plasma" -> R.drawable.art_plasma
        "art_melta" -> R.drawable.art_melta
        "art_flamer" -> R.drawable.art_flamer
        "art_shotgun_stub" -> R.drawable.art_shotgun_stub
        "art_exotic_needle" -> R.drawable.art_exotic_needle
        "art_grenade" -> R.drawable.art_grenade
        "art_flak_carapace" -> R.drawable.art_flak_carapace
        "art_power_armour" -> R.drawable.art_power_armour
        "art_void_suit" -> R.drawable.art_void_suit
        "art_force_field" -> R.drawable.art_force_field
        "art_auspex" -> R.drawable.art_auspex
        "art_medikit" -> R.drawable.art_medikit
        "art_servo_skull" -> R.drawable.art_servo_skull
        "art_relic_warp" -> R.drawable.art_relic_warp
        "art_drug_stimm" -> R.drawable.art_drug_stimm
        "art_upgrade_optic" -> R.drawable.art_upgrade_optic
        "art_shuttle_craft" -> R.drawable.art_shuttle_craft
        "art_armoured_vehicle" -> R.drawable.art_armoured_vehicle
        "art_walker" -> R.drawable.art_walker
        "art_bionic_limb" -> R.drawable.art_bionic_limb
        "art_bionic_eye" -> R.drawable.art_bionic_eye
        "art_neural_miu" -> R.drawable.art_neural_miu
        "art_mechadendrite" -> R.drawable.art_mechadendrite
        "art_subskin_armour" -> R.drawable.art_subskin_armour
        "art_organ_implant" -> R.drawable.art_organ_implant
        "art_class_rogue_trader" -> R.drawable.art_class_rogue_trader
        "art_class_arch_militant" -> R.drawable.art_class_arch_militant
        "art_class_astropath" -> R.drawable.ill_class_astropath
        "art_class_explorator" -> R.drawable.art_class_explorator
        "art_class_missionary" -> R.drawable.ill_class_missionary
        "art_class_navigator" -> R.drawable.art_class_navigator
        "art_class_seneschal" -> R.drawable.art_class_seneschal
        "art_class_void_master" -> R.drawable.art_class_void_master
        "art_class_xenos" -> R.drawable.art_class_xenos
        "art_psy_power" -> R.drawable.art_psy_power
        "art_ship_void" -> R.drawable.art_ship_void
        "art_ship_weapon" -> R.drawable.art_ship_weapon
        "art_ship_reactor" -> R.drawable.art_ship_reactor
        "art_rule_tome" -> R.drawable.art_rule_tome
        "art_action_combat" -> R.drawable.art_action_combat
        else -> R.drawable.art_rule_tome
    }

    @DrawableRes
    fun drawableForRule(category: String): Int = when (category) {
        "Бой" -> R.drawable.art_class_arch_militant
        "Торговля и ФП" -> R.drawable.art_class_rogue_trader
        "Варп и навигация" -> R.drawable.art_class_navigator
        "Космический бой" -> R.drawable.art_ship_void
        "Травмы и Порча" -> R.drawable.art_relic_warp
        "Начинания и колонии" -> R.drawable.art_class_seneschal
        else -> R.drawable.art_rule_tome
    }

    @DrawableRes
    fun drawableForPower(tradition: String, discipline: String): Int = when {
        tradition == "Силы Навигаторов" -> R.drawable.art_class_navigator
        discipline == "Астротелепатия" -> R.drawable.ill_class_astropath
        discipline == "Телекинез" -> R.drawable.art_force_weapon
        discipline == "Прорицание" -> R.drawable.art_class_navigator
        discipline == "Теософамия" -> R.drawable.art_relic_warp
        discipline == "Щит Души" -> R.drawable.art_force_field
        discipline == "Пустотный холод" -> R.drawable.art_psy_power
        else -> R.drawable.art_psy_power
    }

    @DrawableRes
    fun drawableForAction(mode: String, actionType: String): Int = when {
        mode == "Космический бой" && actionType == "Стрельба" -> R.drawable.art_ship_weapon
        mode == "Космический бой" && actionType == "Манёвр" -> R.drawable.art_class_void_master
        mode == "Космический бой" && actionType == "Абордаж и МКА" -> R.drawable.art_shuttle_craft
        mode == "Космический бой" -> R.drawable.art_ship_void
        actionType == "Реакция" -> R.drawable.art_force_field
        else -> R.drawable.art_action_combat
    }

    @DrawableRes
    fun drawableForShipComponent(category: String, slotType: String): Int = when {
        category == "Вооружение" -> R.drawable.art_ship_weapon
        slotType == "Плазменный двигатель" || slotType == "Варп-двигатель" -> R.drawable.art_ship_reactor
        slotType == "Пустотные щиты" || slotType == "Поле Геллера" -> R.drawable.art_force_field
        slotType == "Авгур-массив" -> R.drawable.art_auspex
        slotType == "Религиозный" -> R.drawable.ill_class_missionary
        slotType == "Варп и Пси" -> R.drawable.ill_class_astropath
        slotType == "Боевой" -> R.drawable.art_class_arch_militant
        slotType == "Археотех" -> R.drawable.art_relic_warp
        else -> R.drawable.art_ship_void
    }

    fun isRasterIllustration(@DrawableRes resId: Int): Boolean =
        resId == R.drawable.ill_class_astropath ||
            resId == R.drawable.ill_class_missionary ||
            resId == R.drawable.ill_wpn_bolter
}
