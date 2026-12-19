package com.talha.messmanager.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.talha.messmanager.data.dao.BazarDao
import com.talha.messmanager.data.dao.DepositDao
import com.talha.messmanager.data.dao.ExpenseDao
import com.talha.messmanager.data.dao.GuestMealDao
import com.talha.messmanager.data.dao.MealDao
import com.talha.messmanager.data.dao.MemberDao
import com.talha.messmanager.data.entity.Bazar
import com.talha.messmanager.data.entity.Deposit
import com.talha.messmanager.data.entity.Expense
import com.talha.messmanager.data.entity.GuestMeal
import com.talha.messmanager.data.entity.Meal
import com.talha.messmanager.data.entity.Member

@Database(
    entities = [
        Member::class, Meal::class, Bazar::class,
        Deposit::class, Expense::class, GuestMeal::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memberDao(): MemberDao
    abstract fun mealDao(): MealDao
    abstract fun bazarDao(): BazarDao
    abstract fun depositDao(): DepositDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun guestMealDao(): GuestMealDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context.applicationContext).also { INSTANCE = it }
            }

        private fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, existingDbName(context))
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()

        /** Ager install kora database er nam khuje ney, jate purono data na haray */
        private fun existingDbName(context: Context): String =
            context.databaseList().firstOrNull {
                !it.endsWith("-journal") && !it.endsWith("-wal") && !it.endsWith("-shm")
            } ?: "mess_manager.db"
    }
}

private fun SupportSQLiteDatabase.createGuestMealTable() {
    execSQL(
        "CREATE TABLE IF NOT EXISTS guest_meals (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "memberId INTEGER NOT NULL, " +
            "date INTEGER NOT NULL, " +
            "session TEXT NOT NULL, " +
            "guestCount INTEGER NOT NULL, " +
            "quantity REAL NOT NULL)"
    )
    execSQL("CREATE INDEX IF NOT EXISTS index_guest_meals_memberId ON guest_meals(memberId)")
    execSQL("CREATE INDEX IF NOT EXISTS index_guest_meals_date ON guest_meals(date)")
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE meals ADD COLUMN guestMeals REAL NOT NULL DEFAULT 0")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.createGuestMealTable()
    }
}

/** Guest table e memberId jog hoyeche (guest meal sodoshyo er nijosho) */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS guest_meals")
        db.createGuestMealTable()
    }
}
