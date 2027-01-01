package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FatwaDao {
    @Query("SELECT * FROM fatwas ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FatwaEntity>>

    @Query("SELECT * FROM fatwas WHERE isFavorite = 1 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<FatwaEntity>>

    @Query("SELECT * FROM fatwas WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<FatwaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FatwaEntity): Long

    @Query("UPDATE fatwas SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM fatwas WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM fatwas WHERE isFavorite = 0")
    suspend fun deleteNonFavorites()

    @Query("DELETE FROM fatwas")
    suspend fun deleteAll()
}
