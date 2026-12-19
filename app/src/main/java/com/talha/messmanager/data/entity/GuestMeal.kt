package com.talha.messmanager.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MealSession { BREAKFAST, LUNCH, DINNER }

/**
 * Sodoshyo er nijosho guest meal.
 * Je sodoshyo guest enechhe tar hishabe jog hoy.
 * total = guestCount * quantity (quantity 0.5 o hote pare)
 */
@Entity(tableName = "guest_meals", indices = [Index("memberId"), Index("date")])
data class GuestMeal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val date: Long,
    val session: MealSession,
    val guestCount: Int,
    val quantity: Double
) {
    val total: Double get() = guestCount * quantity
}
