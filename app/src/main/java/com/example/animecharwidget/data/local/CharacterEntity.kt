package com.example.animecharwidget.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "characters",
    indices = [Index(value = ["anilistId"], unique = true)]
)
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val anilistId: Int,
    val name: String,
    val animeTitle: String,
    val description: String,
    val localImagePath: String,
    val siteUrl: String,
    val imageUrl: String = "",
    val isFavorite: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
