package com.talha.messmanager.data

import com.talha.messmanager.data.entity.*
import com.talha.messmanager.domain.MessData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class MessRepository(db: AppDatabase) {

    private val memberDao = db.memberDao()
    private val mealDao = db.mealDao()
    private val bazarDao = db.bazarDao()
    private val depositDao = db.depositDao()
    private val expenseDao = db.expenseDao()
    private val guestDao = db.guestMealDao()

    val members: Flow<List<Member>> = memberDao.observeAll()
    val meals: Flow<List<Meal>> = mealDao.observeAll()
    val bazars: Flow<List<Bazar>> = bazarDao.observeAll()
    val deposits: Flow<List<Deposit>> = depositDao.observeAll()
    val expenses: Flow<List<Expense>> = expenseDao.observeAll()
    val guestMeals: Flow<List<GuestMeal>> = guestDao.observeAll()

    val messData: Flow<MessData> =
        combine(
            combine(members, meals, bazars) { m, ml, b -> Triple(m, ml, b) },
            combine(deposits, expenses, guestMeals) { d, e, g -> Triple(d, e, g) }
        ) { (m, ml, b), (d, e, g) ->
            MessData(m, ml, b, d, e, g)
        }

    fun mealsByDate(date: Long): Flow<List<Meal>> = mealDao.observeByDate(date)
    fun mealsByMember(memberId: Long): Flow<List<Meal>> = mealDao.observeByMember(memberId)
    fun depositsByMember(memberId: Long): Flow<List<Deposit>> = depositDao.observeByMember(memberId)
    fun guestMealsByDate(date: Long): Flow<List<GuestMeal>> = guestDao.observeByDate(date)
    fun guestMealsByMember(memberId: Long): Flow<List<GuestMeal>> = guestDao.observeByMember(memberId)

    // ---------- Validation helper ----------
    private fun requirePositive(amount: Double) =
        require(amount.isFinite() && amount > 0) { "Amount must be greater than 0" }

    // ---------- Member ----------
    suspend fun addMember(name: String, phone: String?, joinDate: Long, initialBalance: Double): Long {
        require(name.isNotBlank()) { "Member name is required" }
        require(initialBalance.isFinite()) { "Invalid initial balance" }
        return memberDao.insert(
            Member(
                name = name.trim(),
                phone = phone?.trim()?.ifBlank { null },
                joinDate = joinDate,
                initialBalance = initialBalance
            )
        )
    }

    suspend fun updateMember(m: Member) {
        require(m.name.isNotBlank()) { "Member name is required" }
        memberDao.update(m.copy(name = m.name.trim(), phone = m.phone?.trim()?.ifBlank { null }))
    }

    suspend fun setMemberActive(id: Long, active: Boolean) = memberDao.setActive(id, active)

    // ---------- Meal ----------
    suspend fun saveMeals(date: Long, entries: List<Meal>) {
        require(entries.all { it.breakfast >= 0 && it.lunch >= 0 && it.dinner >= 0 && it.guestMeals >= 0 }) {
            "Meal count cannot be negative"
        }
        mealDao.upsertAll(entries.map { it.copy(date = date) })
    }

    suspend fun deleteMeal(m: Meal) = mealDao.delete(m)

    // ---------- Guest meal (sodoshyo er nijosho) ----------
    private suspend fun checkedGuest(g: GuestMeal) {
        require(g.guestCount > 0) { "Guest count must be at least 1" }
        require(g.quantity.isFinite() && g.quantity > 0) { "Quantity must be greater than 0" }
        requireNotNull(memberDao.getById(g.memberId)) { "Please select a member" }
    }

    suspend fun addGuestMeal(
        memberId: Long, date: Long, session: MealSession, guestCount: Int, quantity: Double
    ): Long {
        val g = GuestMeal(
            memberId = memberId, date = date, session = session,
            guestCount = guestCount, quantity = quantity
        )
        checkedGuest(g)
        return guestDao.insert(g)
    }

    suspend fun updateGuestMeal(g: GuestMeal) {
        checkedGuest(g)
        guestDao.update(g)
    }

    suspend fun deleteGuestMeal(g: GuestMeal) = guestDao.delete(g)

    // ---------- Bazar ----------
    suspend fun addBazar(date: Long, amount: Double, description: String): Long {
        requirePositive(amount)
        return bazarDao.insert(Bazar(date = date, amount = amount, description = description.trim()))
    }

    suspend fun updateBazar(b: Bazar) {
        requirePositive(b.amount)
        bazarDao.update(b.copy(description = b.description.trim()))
    }

    suspend fun deleteBazar(b: Bazar) = bazarDao.delete(b)

    // ---------- Deposit ----------
    suspend fun addDeposit(memberId: Long, date: Long, amount: Double, description: String): Long {
        requirePositive(amount)
        requireNotNull(memberDao.getById(memberId)) { "Please select a member" }
        return depositDao.insert(
            Deposit(memberId = memberId, date = date, amount = amount, description = description.trim())
        )
    }

    suspend fun updateDeposit(d: Deposit) {
        requirePositive(d.amount)
        depositDao.update(d.copy(description = d.description.trim()))
    }

    suspend fun deleteDeposit(d: Deposit) = depositDao.delete(d)

    // ---------- Expense ----------
    private suspend fun checkedExpense(e: Expense): Expense {
        require(e.title.isNotBlank()) { "Expense title is required" }
        requirePositive(e.amount)
        return if (e.allocation == AllocationMethod.INDIVIDUAL) {
            requireNotNull(e.memberId?.let { memberDao.getById(it) }) {
                "Select a member for individual expense"
            }
            e.copy(title = e.title.trim(), description = e.description.trim())
        } else {
            e.copy(title = e.title.trim(), description = e.description.trim(), memberId = null)
        }
    }

    suspend fun addExpense(e: Expense): Long = expenseDao.insert(checkedExpense(e))
    suspend fun updateExpense(e: Expense) = expenseDao.update(checkedExpense(e))
    suspend fun deleteExpense(e: Expense) = expenseDao.delete(e)
}
