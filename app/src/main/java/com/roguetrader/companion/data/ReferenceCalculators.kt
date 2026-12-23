package com.roguetrader.companion.data

import kotlin.math.ceil
import kotlin.random.Random

data class ModifierOption(
    val label: String,
    val modifier: Int
)

data class AcquisitionCalculation(
    val profitFactor: Int,
    val totalModifier: Int,
    val targetNumber: Int,
    val summaryLabel: String
)

enum class PsyCastMode(val labelRu: String, val labelEn: String) {
    FETTERED("Сдержанный", "Fettered"),
    UNFETTERED("Свободный", "Unfettered"),
    PUSH("Форсаж", "Push")
}

data class PsyCastCalculation(
    val effectivePr: Int,
    val focusBonus: Int,
    val targetNumber: Int,
    val phenomenaRisk: String,
    val phenomenaRollModifier: Int,
    val isSafe: Boolean,
    val canManifest: Boolean
)

object ReferenceCalculators {

    // Official FFG Rogue Trader CRB Table 9-36: Scale Modifiers (p. 273)
    val scaleOptions = listOf(
        ModifierOption("Единичный (1 шт.)", +30),
        ModifierOption("Ничтожный (3–5)", +20),
        ModifierOption("Малый (10–30)", +10),
        ModifierOption("Стандарт (50–100)", 0),
        ModifierOption("Крупный (500–1000)", -10),
        ModifierOption("Значительный (2–5 тыс.)", -20),
        ModifierOption("Огромный (10 000+)", -30)
    )

    // Official FFG Rogue Trader CRB Table 9-35: Craftsmanship Modifiers (p. 272)
    val craftsmanshipOptions = listOf(
        ModifierOption("Низкое (Poor)", +10),
        ModifierOption("Обычное (Common)", 0),
        ModifierOption("Хорошее (Good)", -10),
        ModifierOption("Лучшее (Best)", -30)
    )

    fun calculateAcquisition(
        profitFactor: Int,
        availabilityMod: Int,
        scaleMod: Int,
        craftsmanshipMod: Int,
        extraMod: Int = 0
    ): AcquisitionCalculation {
        val totalMod = availabilityMod + scaleMod + craftsmanshipMod + extraMod
        val target = profitFactor + totalMod
        val summary = when {
            target >= 80 -> "Высокий шанс приобретения"
            target >= 50 -> "Умеренный шанс"
            target >= 25 -> "Трудная сделка"
            target >= 1 -> "Крайне редкая возможность"
            else -> "Недоступно без доп. бонусов (Начинание, Торговля)"
        }
        return AcquisitionCalculation(
            profitFactor = profitFactor,
            totalModifier = totalMod,
            targetNumber = target,
            summaryLabel = summary
        )
    }

    /**
     * Official FFG Rogue Trader CRB (pp. 157-158) + Living Errata v1.4:
     * - Fettered: Effective PR = ceil(basePR / 2), Safe (0 Phenomena).
     * - Unfettered: Effective PR = basePR, Phenomena on doubles (+10 if sustaining powers).
     * - Push: Fixed +3 PR (Sanctioned / Astropath) or +4 PR (Renegade/Sorcerer);
     *   Auto Phenomena with +5 per +1 Push PR (+15 / +20), plus +10 if sustaining powers.
     * - Sustaining powers: -1 Effective PR per sustained power; if Effective PR drops to 0, cannot manifest.
     */
    fun calculatePsyCast(
        basePsyRating: Int,
        focusStat: Int,
        sustainedCount: Int,
        mode: PsyCastMode,
        pushBonus: Int = 3,
        powerTestMod: Int = 0
    ): PsyCastCalculation {
        val clampedPr = basePsyRating.coerceIn(1, 10)
        val clampedPush = if (pushBonus >= 4) 4 else 3
        val sustained = sustainedCount.coerceAtLeast(0)
        val rawEffectivePr = when (mode) {
            PsyCastMode.FETTERED -> ceil(clampedPr / 2.0).toInt()
            PsyCastMode.UNFETTERED -> clampedPr
            PsyCastMode.PUSH -> clampedPr + clampedPush
        }
        val effectivePr = (rawEffectivePr - sustained).coerceAtLeast(0)
        val canManifest = effectivePr >= 1
        val focusBonus = effectivePr * 5
        val target = focusStat + focusBonus + powerTestMod
        val sustainedPhenomMod = if (sustained > 0) 10 else 0

        if (!canManifest) {
            return PsyCastCalculation(
                effectivePr = 0,
                focusBonus = 0,
                targetNumber = focusStat + powerTestMod,
                phenomenaRisk = "Эффективный ПР = 0: невозможно сотворить силу. Завершите поддерживаемые силы!",
                phenomenaRollModifier = 0,
                isSafe = false,
                canManifest = false
            )
        }

        return when (mode) {
            PsyCastMode.FETTERED -> PsyCastCalculation(
                effectivePr = effectivePr,
                focusBonus = focusBonus,
                targetNumber = target,
                phenomenaRisk = "Безопасно (CRB / Errata v1.4): Психические феномены НЕ срабатывают.",
                phenomenaRollModifier = 0,
                isSafe = true,
                canManifest = true
            )
            PsyCastMode.UNFETTERED -> {
                val modText = if (sustainedPhenomMod > 0) " с модификатором +$sustainedPhenomMod (поддержание)" else ""
                PsyCastCalculation(
                    effectivePr = effectivePr,
                    focusBonus = focusBonus,
                    targetNumber = target,
                    phenomenaRisk = "Риск при дублях (11, 22… 99, 100): бросок по Таблице 6-2$modText.",
                    phenomenaRollModifier = sustainedPhenomMod,
                    isSafe = false,
                    canManifest = true
                )
            }
            PsyCastMode.PUSH -> {
                val phenomMod = clampedPush * 5 + sustainedPhenomMod
                val pushKind = if (clampedPush == 4) "Отступник (+4 ПР)" else "Санкционированный (+3 ПР)"
                PsyCastCalculation(
                    effectivePr = effectivePr,
                    focusBonus = focusBonus,
                    targetNumber = target,
                    phenomenaRisk = "$pushKind: АВТОМАТИЧЕСКИЕ Феномены Варпа с модификатором +$phenomMod!",
                    phenomenaRollModifier = phenomMod,
                    isSafe = false,
                    canManifest = true
                )
            }
        }
    }

    fun rollD100(random: Random = Random.Default): Int = random.nextInt(1, 101)
}
