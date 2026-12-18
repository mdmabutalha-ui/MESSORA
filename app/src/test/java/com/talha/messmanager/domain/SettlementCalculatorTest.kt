package com.talha.messmanager.domain

import com.talha.messmanager.data.entity.*
import org.junit.Assert.assertEquals
import org.junit.Test

class SettlementCalculatorTest {
    private val rahim = Member(1, "Rahim", null, 0)
    private val karim = Member(2, "Karim", null, 0)

    private fun data(
        meals: List<Meal> = emptyList(), bazars: List<Bazar> = emptyList(),
        deposits: List<Deposit> = emptyList(), expenses: List<Expense> = emptyList(),
        members: List<Member> = listOf(rahim, karim)
    ) = MessData(members, meals, bazars, deposits, expenses)

    @Test fun mealRateAndFinalBalance() {
        val d = data(
            meals = listOf(Meal(1, 1, 10, 1.0, 1.0, 1.0), Meal(2, 2, 10, 0.0, 1.0, 0.0)),
            bazars = listOf(Bazar(1, 10, 400.0)),
            deposits = listOf(Deposit(1, 1, 10, 500.0))
        )
        val s = SettlementCalculator.calculate(d)
        assertEquals(100.0, s.mealRate, 0.001)
        val r = s.members.first { it.member.id == 1L }
        assertEquals(300.0, r.foodCost, 0.001)
        assertEquals(200.0, r.finalBalance, 0.001)
        val k = s.members.first { it.member.id == 2L }
        assertEquals(-100.0, k.finalBalance, 0.001)
        assertEquals(BalanceStatus.PAYABLE, k.status)
    }

    @Test fun expenseAllocation() {
        val d = data(
            meals = listOf(Meal(1, 1, 10, 3.0, 0.0, 0.0), Meal(2, 2, 10, 1.0, 0.0, 0.0)),
            expenses = listOf(
                Expense(1, "Rent", ExpenseCategory.HOUSE_RENT, 10, 1000.0, allocation = AllocationMethod.EQUAL),
                Expense(2, "Gas", ExpenseCategory.GAS_BILL, 10, 400.0, allocation = AllocationMethod.BY_MEAL),
                Expense(3, "Fine", ExpenseCategory.OTHER, 10, 50.0, allocation = AllocationMethod.INDIVIDUAL, memberId = 2)
            )
        )
        val s = SettlementCalculator.calculate(d)
        assertEquals(500.0 + 300.0, s.members[0].expenseShare, 0.001)
        assertEquals(500.0 + 100.0 + 50.0, s.members[1].expenseShare, 0.001)
    }

    @Test fun carryForwardOpeningBalance() {
        val d = data(
            meals = listOf(Meal(1, 1, 5, 2.0, 0.0, 0.0)),
            bazars = listOf(Bazar(1, 5, 200.0)),
            deposits = listOf(Deposit(1, 1, 5, 500.0))
        )
        val s = SettlementCalculator.calculate(d, start = 20, end = 30)
        assertEquals(300.0, s.members.first { it.member.id == 1L }.openingBalance, 0.001)
        assertEquals(300.0, s.members.first { it.member.id == 1L }.finalBalance, 0.001)
    }

    @Test fun inactiveMemberKeepsHistory() {
        val old = rahim.copy(isActive = false)
        val d = data(
            members = listOf(old, karim),
            meals = listOf(Meal(1, 1, 10, 1.0, 0.0, 0.0)),
            bazars = listOf(Bazar(1, 10, 100.0))
        )
        val s = SettlementCalculator.calculate(d)
        assertEquals(-100.0, s.members.first { it.member.id == 1L }.finalBalance, 0.001)
    }
}
