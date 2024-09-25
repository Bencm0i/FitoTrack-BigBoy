package de.tadris.fitness.aggregation

import de.tadris.fitness.data.BaseWorkout
import de.tadris.fitness.data.Tag

class TagFilter(tags: Set<Tag>) : WorkoutFilter {

    private val tagIDs = tags.map { tag: Tag -> tag.id }

    companion object {
        const val ID_ALL: String = "_all"
    }

    override fun isAccepted(workout: BaseWorkout): Boolean {
        return if (tagIDs.isEmpty() || tagIDs.contains(ID_ALL)) {
            true
        } else {
            workout.tagId.any { tagIDs.contains(it) }
        }
    }
}

