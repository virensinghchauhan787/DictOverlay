package com.dictoverlay.app.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class CachedWordEntity(
    @PrimaryKey val word: String,
    val lang: String,
    val json: String,
    val cachedAt: Long = System.currentTimeMillis()
)
