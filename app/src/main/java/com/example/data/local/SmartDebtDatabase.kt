package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomerEntity::class,
        DebtEntity::class,
        DebtItemEntity::class,
        PaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartDebtDatabase : RoomDatabase() {
    abstract fun smartDebtDao(): SmartDebtDao

    companion object {
        private const val DB_NAME = "smart_debt.db"

        @Volatile
        private var INSTANCE: SmartDebtDatabase? = null

        fun getInstance(context: Context): SmartDebtDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartDebtDatabase::class.java,
                    DB_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
