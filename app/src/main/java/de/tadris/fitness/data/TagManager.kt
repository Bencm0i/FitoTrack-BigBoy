package de.tadris.fitness.data

import android.content.Context
import android.util.Log
import androidx.annotation.ColorInt
import de.tadris.fitness.Instance
import java.util.ArrayList
import java.util.UUID

class TagManager(private val ctx: Context) {

    private val database = Instance.getInstance(ctx).db.workoutTagDao()

    fun getAllTags(): List<Tag>? {
        return database.findAll()?.filterNotNull()
    }

    fun getTagFromName(name: String): Tag? {
        return database.findByName(name)
    }

    fun getTagFromId(id: String): Tag? {
        return database.findById(id)
    }

    fun getColorFromTagId(id: String): Int? {
        return getTagFromId(id)?.color
    }

    fun nameExists(tag: String): Boolean {
        return getTagFromName(tag) != null
    }

    fun idExists(id: String): Boolean {
        return database.findById(id) != null
    }

    fun deleteTag(tag: Tag) {
        // Remove id from all workouts
        val gpsDao = Instance.getInstance(ctx).db.gpsWorkoutDao()
        for (workout in gpsDao.workouts) {
            if (workout.tagId.contains(tag.id)) {
                workout.tagId = workout.tagId.filter { it != tag.id} as ArrayList
                gpsDao.updateWorkout(workout)
            }
        }

        val indoorDao = Instance.getInstance(ctx).db.indoorWorkoutDao()
        for (workout in indoorDao.workouts) {
            if (workout.tagId.contains(tag.id)) {
                workout.tagId = workout.tagId.filter { it != tag.id} as ArrayList
                indoorDao.updateWorkout(workout)
            }
        }

        database.delete(tag)
    }

    fun removeTagIdFromWorkouts(tagId: String) {

    }


    fun createTag(name: String, @ColorInt color: Int) {
        if (!nameExists(name)) {
            lateinit var uuid: String
            do {
                uuid = UUID.randomUUID().toString()
            } while (idExists(uuid))
            database.insert(Tag(uuid, name, color))
        } else {
            Log.w("TagManager", "createTag: A tag with the given name \"$name\" already exist. - Did not create new Tag.")
        }
    }

    fun updateTag(tag: Tag) {
        if (idExists(tag.id)) {
            database.update(tag)
        } else {
            Log.w("TagManager", "updateTag: There exists no tag with the given id \"${tag.id}\". - Did not update any Tag.")
        }
    }
}
