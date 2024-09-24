package de.tadris.fitness.data

import android.content.Context
import android.util.Log
import androidx.annotation.ColorInt
import de.tadris.fitness.Instance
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
        database.delete(tag)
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
