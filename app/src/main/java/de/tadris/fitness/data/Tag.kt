package de.tadris.fitness.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_tag")
data class Tag(
    @PrimaryKey
    val id: String,
    val name: String,
    val color: Int
)
