package com.talha.messmanager.data.dao

import androidx.room.*
import com.talha.messmanager.data.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MemberDao {
    @Insert suspend fun insert(m: Member): Long
    @Update suspend fun update(m: Member)
    @Query("UPDATE members SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)
    @Query("SELECT * FROM members ORDER BY name") fun observeAll(): Flow<List<Member>>
    @Query("SELECT * FROM members ORDER BY name") suspend fun getAll(): List<Member>
    @Query("SELECT * FROM members WHERE id = :id") suspend fun getById(id: Long): Member?
}

@Dao
interface MealDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(m: Meal): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(list: List<Meal>)
    @Delete suspend fun delete(m: Meal)
    @Query("SELECT * FROM meals WHERE date = :date") fun observeByDate(date: Long): Flow<List<Meal>>
    @Query("SELECT * FROM meals WHERE date = :date") suspend fun getByDate(date: Long): List<Meal>
    @Query("SELECT * FROM meals WHERE memberId = :id ORDER BY date DESC")
    fun observeByMember(id: Long): Flow<List<Meal>>
    @Query("SELECT * FROM meals") suspend fun getAll(): List<Meal>
    @Query("SELECT * FROM meals") fun observeAll(): Flow<List<Meal>>
}

@Dao
interface BazarDao {
    @Insert suspend fun insert(b: Bazar): Long
    @Update suspend fun update(b: Bazar)
    @Delete suspend fun delete(b: Bazar)
    @Query("SELECT * FROM bazar ORDER BY date DESC, id DESC") fun observeAll(): Flow<List<Bazar>>
    @Query("SELECT * FROM bazar") suspend fun getAll(): List<Bazar>
}

@Dao
interface DepositDao {
    @Insert suspend fun insert(d: Deposit): Long
    @Update suspend fun update(d: Deposit)
    @Delete suspend fun delete(d: Deposit)
    @Query("SELECT * FROM deposits ORDER BY date DESC, id DESC") fun observeAll(): Flow<List<Deposit>>
    @Query("SELECT * FROM deposits WHERE memberId = :id ORDER BY date DESC")
    fun observeByMember(id: Long): Flow<List<Deposit>>
    @Query("SELECT * FROM deposits") suspend fun getAll(): List<Deposit>
}

@Dao
interface ExpenseDao {
    @Insert suspend fun insert(e: Expense): Long
    @Update suspend fun update(e: Expense)
    @Delete suspend fun delete(e: Expense)
    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC") fun observeAll(): Flow<List<Expense>>
    @Query("SELECT * FROM expenses") suspend fun getAll(): List<Expense>
}
