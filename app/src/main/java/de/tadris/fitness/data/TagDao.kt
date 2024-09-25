package de.tadris.fitness.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface TagDao {
    @Query("SELECT * FROM tags WHERE id = :id")
    open fun findById(id: String?): Tag?

    @Query("SELECT * FROM tags WHERE name = :name")
    open fun findByName(name: String?): Tag?

    @Query("SELECT * FROM tags")
    open fun findAll(): Array<Tag?>?

    @Delete
    open fun delete(type: Tag?)

    @Insert
    open fun insert(type: Tag?)

    @Update
    open fun update(type: Tag?)
}