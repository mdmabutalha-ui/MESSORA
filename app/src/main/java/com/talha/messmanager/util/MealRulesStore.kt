package com.talha.messmanager.util

import android.content.Context

/** Ekta rule: effectiveFrom tarikh theke porer rule asha porjonto cholbe */
data class MealRule(
    val effectiveFrom: Long,
    val breakfast: Double,
    val lunch: Double,
    val dinner: Double
)

enum class RuleScope { FROM_TODAY, ENTIRE_MONTH }

/** Meal rule phone e save thake (offline). Purono saved meal record kono bhabe bodlay na. */
class MealRulesStore(context: Context) {

    private val sp = context.getSharedPreferences("meal_rules", Context.MODE_PRIVATE)

    fun all(): List<MealRule> {
        val raw = sp.getString("rules", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { item ->
            val p = item.split("|")
            if (p.size != 4) return@mapNotNull null
            val day = p[0].toLongOrNull() ?: return@mapNotNull null
            val b = p[1].toDoubleOrNull() ?: return@mapNotNull null
            val l = p[2].toDoubleOrNull() ?: return@mapNotNull null
            val d = p[3].toDoubleOrNull() ?: return@mapNotNull null
            MealRule(day, b, l, d)
        }.sortedBy { it.effectiveFrom }
    }

    private fun write(list: List<MealRule>) {
        val raw = list.sortedBy { it.effectiveFrom }.joinToString(";") {
            "${it.effectiveFrom}|${it.breakfast}|${it.lunch}|${it.dinner}"
        }
        sp.edit().putString("rules", raw).apply()
    }

    fun hasRules(): Boolean = all().isNotEmpty()

    /** Ei tarikh er jonno kon rule cholbe */
    fun ruleFor(date: Long): MealRule {
        val list = all()
        return list.lastOrNull { it.effectiveFrom <= date }
            ?: list.firstOrNull()
            ?: DEFAULT
    }

    fun save(scope: RuleScope, today: Long, breakfast: Double, lunch: Double, dinner: Double) {
        require(listOf(breakfast, lunch, dinner).all { it.isFinite() && it >= 0 }) {
            "Invalid meal value"
        }
        val from = when (scope) {
            RuleScope.FROM_TODAY -> today
            RuleScope.ENTIRE_MONTH -> DateUtils.monthStart(today)
        }
        val to = when (scope) {
            RuleScope.FROM_TODAY -> today
            RuleScope.ENTIRE_MONTH -> DateUtils.monthEnd(today)
        }
        val list = all().toMutableList()
        list.removeAll { it.effectiveFrom in from..to }
        list.add(MealRule(from, breakfast, lunch, dinner))
        write(list)
    }

    companion object {
        /** Kono rule set kora na thakle */
        val DEFAULT = MealRule(Long.MIN_VALUE, 1.0, 1.0, 1.0)
    }
}
