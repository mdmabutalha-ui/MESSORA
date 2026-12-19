package com.talha.messmanager.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.talha.messmanager.data.MessRepository
import com.talha.messmanager.data.entity.*
import com.talha.messmanager.domain.MessSummary
import com.talha.messmanager.domain.SettlementCalculator
import com.talha.messmanager.util.DateRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MessViewModel(
    private val repo: MessRepository,
    initialFixedMeals: Double = 0.0
) : ViewModel() {

    private fun <T> Flow<T>.asState(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    // ---------- Date range (default: ei mash) ----------
    private val _range = MutableStateFlow(DateRange.currentMonth())
    val range: StateFlow<DateRange> = _range

    fun setRange(r: DateRange) { _range.value = r }

    // ---------- Fixed meal (0 = off) ----------
    private val _fixedMeals = MutableStateFlow(initialFixedMeals)
    val fixedMeals: StateFlow<Double> = _fixedMeals

    fun setFixedMeals(v: Double) {
        _fixedMeals.value = if (v.isFinite() && v > 0) v else 0.0
    }

    // ---------- Data ----------
    val members: StateFlow<List<Member>> = repo.members.asState(emptyList())
    val bazars: StateFlow<List<Bazar>> = repo.bazars.asState(emptyList())
    val deposits: StateFlow<List<Deposit>> = repo.deposits.asState(emptyList())
    val expenses: StateFlow<List<Expense>> = repo.expenses.asState(emptyList())
    val guestMeals: StateFlow<List<GuestMeal>> = repo.guestMeals.asState(emptyList())

    /** null = ekhono load hocche */
    val summary: StateFlow<MessSummary?> =
        combine(repo.messData, _range, _fixedMeals) { data, r, fx ->
            SettlementCalculator.calculate(data, r.start, r.end, fx)
        }
            .flowOn(Dispatchers.Default)
            .asState<MessSummary?>(null)

    fun mealsFor(date: Long): Flow<List<Meal>> = repo.mealsByDate(date)
    fun mealsOfMember(id: Long): Flow<List<Meal>> = repo.mealsByMember(id)
    fun depositsOfMember(id: Long): Flow<List<Deposit>> = repo.depositsByMember(id)
    fun guestMealsFor(date: Long): Flow<List<GuestMeal>> = repo.guestMealsByDate(date)
    fun guestMealsOfMember(id: Long): Flow<List<GuestMeal>> = repo.guestMealsByMember(id)

    // ---------- UI messages (Snackbar) ----------
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private fun launchSafe(success: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                success?.let { _events.emit(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                _events.emit(e.message ?: "Invalid input")
            } catch (e: Exception) {
                _events.emit("Error: ${e.message ?: "Something went wrong"}")
            }
        }
    }

    // ---------- Member ----------
    fun addMember(name: String, phone: String?, joinDate: Long, initialBalance: Double) =
        launchSafe("Member added") { repo.addMember(name, phone, joinDate, initialBalance) }

    fun updateMember(m: Member) = launchSafe("Member updated") { repo.updateMember(m) }

    fun setMemberActive(id: Long, active: Boolean) =
        launchSafe(if (active) "Member activated" else "Member deactivated") {
            repo.setMemberActive(id, active)
        }

    // ---------- Meal ----------
    fun saveMeals(date: Long, entries: List<Meal>) =
        launchSafe("Meals saved") { repo.saveMeals(date, entries) }

    fun deleteMeal(m: Meal) = launchSafe("Meal deleted") { repo.deleteMeal(m) }

    // ---------- Guest meal (sodoshyo er nijosho) ----------
    fun addGuestMeal(memberId: Long, date: Long, session: MealSession, guestCount: Int, quantity: Double) =
        launchSafe("Guest meal saved") {
            repo.addGuestMeal(memberId, date, session, guestCount, quantity)
        }

    fun updateGuestMeal(g: GuestMeal) = launchSafe("Guest meal updated") { repo.updateGuestMeal(g) }
    fun deleteGuestMeal(g: GuestMeal) = launchSafe("Guest meal deleted") { repo.deleteGuestMeal(g) }

    // ---------- Bazar ----------
    fun addBazar(date: Long, amount: Double, description: String) =
        launchSafe("Bazar saved") { repo.addBazar(date, amount, description) }

    fun updateBazar(b: Bazar) = launchSafe("Bazar updated") { repo.updateBazar(b) }
    fun deleteBazar(b: Bazar) = launchSafe("Bazar deleted") { repo.deleteBazar(b) }

    // ---------- Deposit ----------
    fun addDeposit(memberId: Long, date: Long, amount: Double, description: String) =
        launchSafe("Deposit saved") { repo.addDeposit(memberId, date, amount, description) }

    fun updateDeposit(d: Deposit) = launchSafe("Deposit updated") { repo.updateDeposit(d) }
    fun deleteDeposit(d: Deposit) = launchSafe("Deposit deleted") { repo.deleteDeposit(d) }

    // ---------- Expense ----------
    fun addExpense(e: Expense) = launchSafe("Expense saved") { repo.addExpense(e) }
    fun updateExpense(e: Expense) = launchSafe("Expense updated") { repo.updateExpense(e) }
    fun deleteExpense(e: Expense) = launchSafe("Expense deleted") { repo.deleteExpense(e) }
}
