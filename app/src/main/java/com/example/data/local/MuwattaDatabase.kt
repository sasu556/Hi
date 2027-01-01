package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FatwaEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MuwattaDatabase : RoomDatabase() {
    abstract fun fatwaDao(): FatwaDao

    companion object {
        @Volatile
        private var instance: MuwattaDatabase? = null

        fun getInstance(context: Context): MuwattaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MuwattaDatabase::class.java,
                    "muwatta_smart.db",
                ).build().also { instance = it }
            }
    }
}
