package com.talha.messmanager.domain

import com.talha.messmanager.data.entity.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

data class MessData(
    val members: List<Member>,
    val meals: List<Meal>,
    val bazars: List<Bazar>,
    val deposits: List<Deposit>,
    val expenses: List<Expense>,
    val guestMeals: List<GuestMeal> = emptyList()
)

enum class BalanceStatus { RECEIVABLE, PAYABLE, SETTLED }

data class MemberSettlement(
    val member: Member,
    val breakfast: Double,
    val lunch: Double,
    val dinner: Double,
    /** max(nijer meal, fixed meal) + nijer guest meal */
    val totalMeals: Double,
    val mealRate: Double,
    val foodCost: Double,
    val deposit: Double,
    val expenseShare: Double,
    val openingBalance: Double,
    val finalBalance: Double,
    /** ei sodoshyo er nijosho guest meal */
    val guestMeals: Double = 0.0,
    val fixedApplied: Boolean = false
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
    /** sob sodoshyo er total meal (nijer/fixed + nijer guest) */
    val totalMeals: Double,
    val totalBazar: Double,
    val mealRate: Double,
    val totalDeposits: Double,
    val totalOtherExpenses: Double,
    val members: List<MemberSettlement>,
    /** sob sodoshyo er guest meal er jogfol (totalMeals er bhitore dhora) */
    val totalGuestMeals: Double = 0.0,
    val fixedMeals: Double = 0.0
) {
    val receivable get() = members.filter { it.status == BalanceStatus.RECEIVABLE }
    val payable get() = members.filter { it.status == BalanceStatus.PAYABLE }
}

/**
 * Pure Kotlin - unit test kora jay.
 * Date = epochDay. start/end null mane "shuru theke / shesh porjonto".
 * Member meals = max(own meals, fixedMeals) + nijer guest meal
 * Rate = totalBazar / totalMeals
 * Final = Opening + Deposit - FoodCost - ExpenseShare
 * Opening = initialBalance + (start-er aager shob data-r net balance)
 */
object SettlementCalculator {

    private class Part(
        var b: Double = 0.0, var l: Double = 0.0, var d: Double = 0.0, var g: Double = 0.0,
        var food: Double = 0.0, var deposit: Double = 0.0, var expense: Double = 0.0,
        var counted: Double = 0.0
    ) {
        val own get() = b + l + d
        val activity get() = b + l + d + g
        val net get() = deposit - food - expense
    }

    private class Core(
        val totalMeals: Double, val totalBazar: Double, val rate: Double,
        val totalDeposits: Double, val totalExpenses: Double, val totalGuest: Double,
        val parts: Map<Long, Part>
    )

    fun calculate(
        data: MessData,
        start: Long? = null,
        end: Long? = null,
        fixedMeals: Double = 0.0
    ): MessSummary {
        fun inRange(d: Long) = (start == null || d >= start) && (end == null || d <= end)
        val fixed = if (fixedMeals.isFinite() && fixedMeals > 0) fixedMeals else 0.0

        val cur = core(
            data.members,
            data.meals.filter { inRange(it.date) },
            data.bazars.filter { inRange(it.date) },
            data.deposits.filter { inRange(it.date) },
            data.expenses.filter { inRange(it.date) },
            data.guestMeals.filter { inRange(it.date) },
            fixed
        )

        // Aager periode fixed meal dhora hoy na (shudhu real meal + guest)
        val before: Core? = if (start == null) null else core(
            data.members,
            data.meals.filter { it.date < start },
            data.bazars.filter { it.date < start },
            data.deposits.filter { it.date < start },
            data.expenses.filter { it.date < start },
            data.guestMeals.filter { it.date < start },
            0.0
        )

        val result = data.members.mapNotNull { m ->
            val p = cur.parts[m.id] ?: Part()
            val opening = m.initialBalance + (before?.parts?.get(m.id)?.net ?: 0.0)
            val show = m.isActive || p.activity > 0 || p.deposit != 0.0 ||
                p.expense != 0.0 || abs(opening) > MemberSettlement.EPS
            if (!show) return@mapNotNull null
            MemberSettlement(
                member = m,
                breakfast = p.b, lunch = p.l, dinner = p.d,
                totalMeals = p.counted,
                mealRate = r2(cur.rate),
                foodCost = r2(p.food),
                deposit = r2(p.deposit),
                expenseShare = r2(p.expense),
                openingBalance = r2(opening),
                finalBalance = r2(opening + p.deposit - p.food - p.expense),
                guestMeals = p.g,
                fixedApplied = fixed > 0 && p.own < fixed && (m.isActive || p.activity > 0)
            )
        }

        return MessSummary(
            totalMembers = result.size,
            totalMeals = cur.totalMeals,
            totalBazar = r2(cur.totalBazar),
            mealRate = r2(cur.rate),
            totalDeposits = r2(cur.totalDeposits),
            totalOtherExpenses = r2(cur.totalExpenses),
            members = result,
            totalGuestMeals = cur.totalGuest,
            fixedMeals = fixed
        )
    }

    private fun core(
        members: List<Member>, meals: List<Meal>, bazars: List<Bazar>,
        deposits: List<Deposit>, expenses: List<Expense>,
        guests: List<GuestMeal>, fixed: Double
    ): Core {
        val parts = HashMap<Long, Part>().apply { members.forEach { put(it.id, Part()) } }

        meals.forEach { m ->
            parts[m.memberId]?.let {
                it.b += m.breakfast; it.l += m.lunch; it.d += m.dinner; it.g += m.guestMeals
            }
        }
        // Notun guest entry: je sodoshyo guest enechhe tar hishabe jog hoy
        guests.forEach { g -> parts[g.memberId]?.let { it.g += g.total } }

        // Fixed meal floor shudhu nijer meal er upor, guest meal tar upore jog hoy
        members.forEach { mem ->
            val p = parts[mem.id] ?: return@forEach
            val eligible = mem.isActive || p.activity > 0
            p.counted = if (eligible) max(p.own, fixed) + p.g else p.own + p.g
        }

        val totalMeals = parts.values.sumOf { it.counted }
        val totalBazar = bazars.sumOf { it.amount }
        val rate = if (totalMeals > 0) totalBazar / totalMeals else 0.0

        parts.values.forEach { it.food = it.counted * rate }
        deposits.forEach { parts[it.memberId]?.let { p -> p.deposit += it.amount } }

        val eligibleMembers = members.filter { it.isActive || (parts[it.id]?.activity ?: 0.0) > 0 }
        expenses.forEach { e ->
            when (e.allocation) {
                AllocationMethod.INDIVIDUAL ->
                    e.memberId?.let { id -> parts[id]?.let { it.expense += e.amount } }
                AllocationMethod.BY_MEAL ->
                    if (totalMeals > 0)
                        parts.values.forEach { it.expense += e.amount * it.counted / totalMeals }
                    else splitEqual(e.amount, eligibleMembers, parts)
                AllocationMethod.EQUAL -> splitEqual(e.amount, eligibleMembers, parts)
            }
        }

        return Core(
            totalMeals, totalBazar, rate,
            deposits.sumOf { it.amount }, expenses.sumOf { it.amount },
            parts.values.sumOf { it.g }, parts
        )
    }

    private fun splitEqual(amount: Double, eligible: List<Member>, parts: Map<Long, Part>) {
        if (eligible.isEmpty()) return
        val share = amount / eligible.size
        eligible.forEach { parts[it.id]?.let { p -> p.expense += share } }
    }

    private fun r2(v: Double) = round(v * 100.0) / 100.0
}
