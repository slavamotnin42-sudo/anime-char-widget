package com.example.animecharwidget.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {

    @Query("SELECT * FROM characters ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun observeFavorites(): Flow<List<CharacterEntity>>

    @Query("SELECT anilistId FROM characters ORDER BY timestamp DESC LIMIT 50")
    suspend fun getLastFiftyAnilistIds(): List<Int>

    @Query("SELECT localImagePath FROM characters")
    suspend fun getAllImagePaths(): List<String>

    @Query("SELECT * FROM characters WHERE anilistId = :anilistId LIMIT 1")
    suspend fun getByAnilistId(anilistId: Int): CharacterEntity?

    @Query("SELECT * FROM characters ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatest(): CharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(character: CharacterEntity): Long

    @Query("UPDATE characters SET isFavorite = :favorite WHERE anilistId = :anilistId")
    suspend fun setFavorite(anilistId: Int, favorite: Boolean)

    @Query("DELETE FROM characters WHERE isFavorite = 0")
    suspend fun clearNonFavorites()
}
