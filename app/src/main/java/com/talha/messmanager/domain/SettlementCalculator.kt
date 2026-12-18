package com.talha.messmanager.domain

import com.talha.messmanager.data.entity.*
import kotlin.math.abs
import kotlin.math.round

data class MessData(
    val members: List<Member>,
    val meals: List<Meal>,
    val bazars: List<Bazar>,
    val deposits: List<Deposit>,
    val expenses: List<Expense>
)

enum class BalanceStatus { RECEIVABLE, PAYABLE, SETTLED }

data class MemberSettlement(
    val member: Member,
    val breakfast: Double,
    val lunch: Double,
    val dinner: Double,
    val totalMeals: Double,
    val mealRate: Double,
    val foodCost: Double,
    val deposit: Double,
    val expenseShare: Double,
    val openingBalance: Double,
    val finalBalance: Double
) {
    val status: BalanceStatus get() = when {
        finalBalance > EPS -> BalanceStatus.RECEIVABLE
        finalBalance < -EPS -> BalanceStatus.PAYABLE
        else -> BalanceStatus.SETTLED
    }
    companion object { const val EPS = 0.005 }
}

data class MessSummary(
    val totalMembers: Int,
    val totalMeals: Double,
    val totalBazar: Double,
    val mealRate: Double,
    val totalDeposits: Double,
    val totalOtherExpenses: Double,
    val members: List<MemberSettlement>
) {
    val receivable get() = members.filter { it.status == BalanceStatus.RECEIVABLE }
    val payable get() = members.filter { it.status == BalanceStatus.PAYABLE }
}

/**
 * Pure Kotlin - unit test kora jay.
 * Date = epochDay. start/end null mane "shuru theke / shesh porjonto".
 * Final = Opening + Deposit - FoodCost - ExpenseShare
 * Opening = initialBalance + (start-er aager shob data-r net balance)
 */
object SettlementCalculator {

    private class Part(
        var b: Double = 0.0, var l: Double = 0.0, var d: Double = 0.0,
        var food: Double = 0.0, var deposit: Double = 0.0, var expense: Double = 0.0
    ) {
        val meals get() = b + l + d
        val net get() = deposit - food - expense
    }

    private class Core(
        val totalMeals: Double, val totalBazar: Double, val rate: Double,
        val totalDeposits: Double, val totalExpenses: Double,
        val parts: Map<Long, Part>
    )

    fun calculate(data: MessData, start: Long? = null, end: Long? = null): MessSummary {
        fun inRange(d: Long) = (start == null || d >= start) && (end == null || d <= end)

        val cur = core(
            data.members,
            data.meals.filter { inRange(it.date) },
            data.bazars.filter { inRange(it.date) },
            data.deposits.filter { inRange(it.date) },
            data.expenses.filter { inRange(it.date) }
        )

        val before: Core? = if (start == null) null else core(
            data.members,
            data.meals.filter { it.date < start },
            data.bazars.filter { it.date < start },
            data.deposits.filter { it.date < start },
            data.expenses.filter { it.date < start }
        )

        val result = data.members.mapNotNull { m ->
            val p = cur.parts[m.id] ?: Part()
            val opening = m.initialBalance + (before?.parts?.get(m.id)?.net ?: 0.0)
            val show = m.isActive || p.meals > 0 || p.deposit != 0.0 ||
                p.expense != 0.0 || abs(opening) > MemberSettlement.EPS
            if (!show) return@mapNotNull null
            MemberSettlement(
                member = m,
                breakfast = p.b, lunch = p.l, dinner = p.d,
                totalMeals = p.meals,
                mealRate = r2(cur.rate),
                foodCost = r2(p.food),
                deposit = r2(p.deposit),
                expenseShare = r2(p.expense),
                openingBalance = r2(opening),
                finalBalance = r2(opening + p.deposit - p.food - p.expense)
            )
        }

        return MessSummary(
            totalMembers = result.size,
            totalMeals = cur.totalMeals,
            totalBazar = r2(cur.totalBazar),
            mealRate = r2(cur.rate),
            totalDeposits = r2(cur.totalDeposits),
            totalOtherExpenses = r2(cur.totalExpenses),
            members = result
        )
    }

    private fun core(
        members: List<Member>, meals: List<Meal>, bazars: List<Bazar>,
        deposits: List<Deposit>, expenses: List<Expense>
    ): Core {
        val parts = HashMap<Long, Part>().apply { members.forEach { put(it.id, Part()) } }

        meals.forEach { m ->
            parts[m.memberId]?.let { it.b += m.breakfast; it.l += m.lunch; it.d += m.dinner }
        }
        val totalMeals = parts.values.sumOf { it.meals }
        val totalBazar = bazars.sumOf { it.amount }
        val rate = if (totalMeals > 0) totalBazar / totalMeals else 0.0

        parts.values.forEach { it.food = it.meals * rate }
        deposits.forEach { parts[it.memberId]?.let { p -> p.deposit += it.amount } }

        val eligible = members.filter { it.isActive || (parts[it.id]?.meals ?: 0.0) > 0 }
        expenses.forEach { e ->
            when (e.allocation) {
                AllocationMethod.INDIVIDUAL ->
                    e.memberId?.let { id -> parts[id]?.let { it.expense += e.amount } }
                AllocationMethod.BY_MEAL ->
                    if (totalMeals > 0)
                        parts.values.forEach { it.expense += e.amount * it.meals / totalMeals }
                    else splitEqual(e.amount, eligible, parts)
                AllocationMethod.EQUAL -> splitEqual(e.amount, eligible, parts)
            }
        }

        return Core(
            totalMeals, totalBazar, rate,
            deposits.sumOf { it.amount }, expenses.sumOf { it.amount }, parts
        )
    }

    private fun splitEqual(amount: Double, eligible: List<Member>, parts: Map<Long, Part>) {
        if (eligible.isEmpty()) return
        val share = amount / eligible.size
        eligible.forEach { parts[it.id]?.let { p -> p.expense += share } }
    }

    private fun r2(v: Double) = round(v * 100.0) / 100.0
}
