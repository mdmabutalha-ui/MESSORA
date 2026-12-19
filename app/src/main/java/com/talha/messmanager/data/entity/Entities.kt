package com.talha.messmanager.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Sob date = LocalDate.toEpochDay() (Long)

@Entity(tableName = "members")
data class Member(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String? = null,
    val joinDate: Long,
    val initialBalance: Double = 0.0,
    val isActive: Boolean = true
)

@Entity(
    tableName = "meals",
    foreignKeys = [ForeignKey(
        entity = Member::class, parentColumns = ["id"],
        childColumns = ["memberId"], onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("memberId"), Index(value = ["memberId", "date"], unique = true)]
)
data class Meal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val date: Long,
    val breakfast: Double = 0.0,
    val lunch: Double = 0.0,
        val dinner: Double = 0.0,
    val guestMeals: Double = 0.0
) {
    val total: Double get() = breakfast + lunch + dinner
}

@Entity(tableName = "bazar", indices = [Index("date")])
data class Bazar(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val amount: Double,
    val description: String = ""
)

@Entity(
    tableName = "deposits",
    foreignKeys = [ForeignKey(
        entity = Member::class, parentColumns = ["id"],
        childColumns = ["memberId"], onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("memberId"), Index("date")]
)
data class Deposit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val date: Long,
    val amount: Double,
    val description: String = ""
)

enum class AllocationMethod { EQUAL, BY_MEAL, INDIVIDUAL }

enum class ExpenseCategory { HOUSE_RENT, GAS_BILL, ELECTRICITY_BILL, WIFI_BILL, WATER_BILL, OTHER }

@Entity(
    tableName = "expenses",
    foreignKeys = [ForeignKey(
        entity = Member::class, parentColumns = ["id"],
        childColumns = ["memberId"], onDelete = ForeignKey.RESTRICT
    )],
    indices = [Index("memberId"), Index("date")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val date: Long,
    val amount: Double,
    val description: String = "",
    val allocation: AllocationMethod = AllocationMethod.EQUAL,
    val memberId: Long? = null // shudhu INDIVIDUAL hole
)
