package com.talha.messmanager.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.talha.messmanager.data.entity.GuestMeal
import kotlinx.coroutines.flow.Flow

@Dao
interface GuestMealDao {
    @Query("SELECT * FROM guest_meals ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<GuestMeal>>

    @Query("SELECT * FROM guest_meals WHERE date = :date ORDER BY id")
    fun observeByDate(date: Long): Flow<List<GuestMeal>>

    @Query("SELECT * FROM guest_meals WHERE memberId = :memberId ORDER BY date DESC, id DESC")
    fun observeByMember(memberId: Long): Flow<List<GuestMeal>>

    @Insert
    suspend fun insert(g: GuestMeal): Long

    @Update
    suspend fun update(g: GuestMeal)

    @Delete
    suspend fun delete(g: GuestMeal)
}
