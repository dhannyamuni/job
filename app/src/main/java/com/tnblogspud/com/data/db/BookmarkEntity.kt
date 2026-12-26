package com.tnblogspud.com.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks", primaryKeys = ["id", "itemType"])
data class BookmarkEntity(
    val id: Long,
    val itemType: String, // "JOB", "EMPLOYER", "CANDIDATE"
    val title: String,
    val subtitle: String,
    val location: String,
    val tagInfo: String,
    val imageUrl: String? = null,
    val savedAt: Long = System.currentTimeMillis()
)
