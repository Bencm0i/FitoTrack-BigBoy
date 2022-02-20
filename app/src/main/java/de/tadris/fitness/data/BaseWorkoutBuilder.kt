package de.tadris.fitness.data

import android.content.Context
import de.tadris.fitness.util.CalorieCalculator
import java.time.Instant
import java.time.ZoneId
import java.util.*


abstract class BaseWorkoutBuilder(protected val ctx: Context) {

    abstract fun create() : BaseWorkout

    var comment: String? = null

    protected var importedWorkout: BaseWorkout? = null

    var wasEdited: Boolean = false
        protected set

    var workoutType: WorkoutType? = null
        protected set

    val isFromExistingWorkout
        get() = this.importedWorkout != null

    var workoutStart: Calendar = Calendar.getInstance()

    var duration: Long = 0

    var calories: Int? = null

    ///
    /// Fluent Api
    ///
    open fun withComment(comment: String?): BaseWorkoutBuilder {
        this.comment = comment
        return this
    }

    open fun withWasEdited(edited: Boolean) : BaseWorkoutBuilder {
        this.wasEdited = edited
        return this
    }

    open fun withWorkoutType(workoutType: WorkoutType) : BaseWorkoutBuilder {
        this.workoutType = workoutType
        return this
    }

    open fun withWorkoutStart(timestampMillis: Long) : BaseWorkoutBuilder {

        workoutStart.timeInMillis = timestampMillis

        return this
    }

    open fun withWorkoutStart(calendar: Calendar) : BaseWorkoutBuilder {
        this.workoutStart = calendar
        return this
    }

    open fun withWorkoutDuration(durationInMillis: Long) : BaseWorkoutBuilder {
        this.duration = durationInMillis
        return this
    }

    open fun withCalories(calories: Int?) : BaseWorkoutBuilder {
        this.calories = calories
        return this
    }

    ///
    /// Fluent API End
    ///

    fun saveWorkout() : BaseWorkout {
        val workout = this.create()
        if(this.isFromExistingWorkout) {
            this.updateWorkout(workout)
        }
        else {
            this.insertWorkout(workout)
        }
        return workout
    }

    protected abstract fun updateWorkout(workout: BaseWorkout)
    protected abstract fun insertWorkout(workout: BaseWorkout)

    /**
     * Builder Implementations invoke this to set common values in Workouts.
     *
     * This Method modifies the provided instance and returns it.
     */
    protected fun populateInstanceWithBaseValues(workout: BaseWorkout) : BaseWorkout {
        // Calculate Values
        workout.start = this.workoutStart.timeInMillis
        workout.duration = this.duration
        workout.end = workout.start + workout.duration

        if(!this.isFromExistingWorkout) {
            workout.id = workout.start
            workout.pauseDuration = 0
        }
        if(this.workoutType != null) {
            workout.setWorkoutType(this.workoutType)
        }

        workout.comment = this.comment
        workout.edited = this.wasEdited
        workout.calorie = this.calories ?: CalorieCalculator.calculateCalories(this.ctx, workout)

        return workout
    }

    companion object {
        @JvmStatic
        fun fromWorkout(ctx: Context, workout: BaseWorkout) : BaseWorkoutBuilder {
            val builder: BaseWorkoutBuilder
            when (workout) {
                is GpsWorkout -> {
                    builder = GpsWorkout.Builder(ctx)
                    builder.distanceInMetres = workout.length
                }
                is IndoorWorkout -> {
                    builder = IndoorWorkout.Builder(ctx)
                    builder.repetitions = workout.repetitions
                }
                else -> {
                    throw UnknownWorkoutException()
                }
            }
            builder.workoutType = workout.getWorkoutType(ctx)
            builder.workoutStart.timeInMillis = workout.start
            builder.duration = workout.duration
            builder.comment = workout.comment
            builder.wasEdited = workout.edited
            builder.importedWorkout = workout
            return builder
        }

        class UnknownWorkoutException : Exception()
    }
}