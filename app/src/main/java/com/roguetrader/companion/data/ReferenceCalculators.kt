package com.roguetrader.companion.data

import kotlin.math.ceil
import kotlin.math.max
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
    val isSafe: Boolean
)

object ReferenceCalculators {

    val scaleOptions = listOf(
        ModifierOption("1 штука (Single)", +10),
        ModifierOption("Малая группа (3–10)", 0),
        ModifierOption("Отряд (15–30)", -10),
        ModifierOption("Рота (50–100)", -20),
        ModifierOption("Батальон / Тысяча", -30),
        ModifierOption("Экипаж корабля", -40)
    )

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
            else -> "Практически недоступно без снижения ФП или Начинания"
        }
        return AcquisitionCalculation(
            profitFactor = profitFactor,
            totalModifier = totalMod,
            targetNumber = target,
            summaryLabel = summary
        )
    }

    fun calculatePsyCast(
        basePsyRating: Int,
        willpower: Int,
        sustainedCount: Int,
        mode: PsyCastMode,
        pushBonus: Int = 3,
        powerTestMod: Int = 0
    ): PsyCastCalculation {
        val clampedPr = basePsyRating.coerceIn(1, 10)
        val clampedPush = pushBonus.coerceIn(1, 4)
        val rawEffectivePr = when (mode) {
            PsyCastMode.FETTERED -> ceil(clampedPr / 2.0).toInt()
            PsyCastMode.UNFETTERED -> clampedPr
            PsyCastMode.PUSH -> clampedPr + clampedPush
        }
        val effectivePr = max(1, rawEffectivePr - sustainedCount.coerceAtLeast(0))
        val focusBonus = effectivePr * 5
        val target = willpower + focusBonus + powerTestMod

        return when (mode) {
            PsyCastMode.FETTERED -> PsyCastCalculation(
                effectivePr = effectivePr,
                focusBonus = focusBonus,
                targetNumber = target,
                phenomenaRisk = "Безопасно: Психические феномены НЕ срабатывают.",
                phenomenaRollModifier = 0,
                isSafe = true
            )
            PsyCastMode.UNFETTERED -> PsyCastCalculation(
                effectivePr = effectivePr,
                focusBonus = focusBonus,
                targetNumber = target,
                phenomenaRisk = "Риск при дублях (11, 22, 33… 99, 100) — бросок по таблице Феноменов.",
                phenomenaRollModifier = 0,
                isSafe = false
            )
            PsyCastMode.PUSH -> {
                val phenomMod = clampedPush * 5
                PsyCastCalculation(
                    effectivePr = effectivePr,
                    focusBonus = focusBonus,
                    targetNumber = target,
                    phenomenaRisk = "АВТОМАТИЧЕСКИЕ Психические феномены с модификатором +$phenomMod!",
                    phenomenaRollModifier = phenomMod,
                    isSafe = false
                )
            }
        }
    }

    fun rollD100(random: Random = Random.Default): Int = random.nextInt(1, 101)
}
