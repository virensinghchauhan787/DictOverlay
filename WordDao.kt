package com.dictoverlay.app.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface WordDao {

    @Query("SELECT * FROM words WHERE word = :word LIMIT 1")
    suspend fun get(word: String): CachedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CachedWordEntity)

    @Query("DELETE FROM words WHERE cachedAt < :before")
    suspend fun evictOlderThan(before: Long)
}
