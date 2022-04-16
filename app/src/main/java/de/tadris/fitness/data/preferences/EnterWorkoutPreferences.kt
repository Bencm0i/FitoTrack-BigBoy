package de.tadris.fitness.data.preferences

import android.content.SharedPreferences



class EnterWorkoutPreferences(private val prefs: SharedPreferences) {
    fun getSlot(slot: Int) : String {
        if(slot < 0 || slot >= TOTAL_SLOTS) {
            throw UnknownError("Unknown Slot Id $slot")
        }
        val defaultValue = when(slot) {
            0 -> "cycling"
            1 -> "hiking"
            2 -> "walking"
            else -> "hiking"
        };

        val preferenceKey = this.getPreferenceKeyForSlot(slot)
        return this.prefs.getString(preferenceKey, defaultValue)!!
    }

    private fun getPreferenceKeyForSlot(slot: Int): String =
            "enter_workout_activity_suggested_activity_slot_${slot}"

    /**
     * Pushes a new Activity onto the "suggestion queue"
     *
     * First checks if the pushed activity Id is already present in the queue. If true,
     * only values before the ID are moved.
     *
     * Example:
     * ```
     * A is added to
     * C D A B
     * the result is
     * A C D B -> B is not moved
     * ```
     */
    fun pushNewValue(activityId: String) {
        var indexOfActivity = TOTAL_SLOTS - 1;
        for(i in 0 until TOTAL_SLOTS) {
            if(activityId == this.getSlot(i)) {
                indexOfActivity = i;
                break
            }
        }

        if(indexOfActivity == 0) {
            // Sent activity already at the top. No need to do anything
            return
        }

        // TODO: This still is a bit broken
        // Move values "one to the right"
        for(i in (indexOfActivity)..1) {
            val valueToMove = this.getSlot(i-1)
            this.writeActivityToSlot(valueToMove, i)
        }
        // Put in new value
        this.writeActivityToSlot(activityId, 0)
    }

    private fun writeActivityToSlot(activityId: String, slot: Int) {
        this.prefs.edit().putString(getPreferenceKeyForSlot(slot), activityId).apply();
    }

    companion object {
        const val TOTAL_SLOTS: Int = 3;
    }
}