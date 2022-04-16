package de.tadris.fitness.data

import android.content.Context
import de.tadris.fitness.Instance
import java.util.*

class IndoorWorkoutBuilder(ctx: Context) : BaseWorkoutBuilder(ctx) {

    /**
     * Repetitions can mean different things in different contexts. With a Treadmill, for example
     * each Step defines a "Repetition", while when doing Pullups each Pull-up defines a repetition.
     */
    var repetitions: Int = 0

    /// Fluent API

    fun withRepetitions(repetitionCount: Int) : IndoorWorkoutBuilder {
        this.repetitions = repetitionCount
        return this
    }

    /// Fluent API overrides
    override fun withComment(comment: String?) : IndoorWorkoutBuilder {
        return super.withComment(comment) as IndoorWorkoutBuilder
    }

    override fun withWasEdited(edited: Boolean): IndoorWorkoutBuilder {
        return super.withWasEdited(edited) as IndoorWorkoutBuilder
    }

    override fun withWorkoutDuration(durationInMillis: Long): IndoorWorkoutBuilder {
        return super.withWorkoutDuration(durationInMillis) as IndoorWorkoutBuilder
    }

    override fun withWorkoutStart(calendar: Calendar): IndoorWorkoutBuilder {
        return super.withWorkoutStart(calendar) as IndoorWorkoutBuilder
    }

    override fun withWorkoutStart(timestampMillis: Long): IndoorWorkoutBuilder {
        return super.withWorkoutStart(timestampMillis) as IndoorWorkoutBuilder
    }

    override fun withWorkoutType(workoutType: WorkoutType): IndoorWorkoutBuilder {
        return super.withWorkoutType(workoutType) as IndoorWorkoutBuilder
    }

    override fun withCalories(calories: Int?): IndoorWorkoutBuilder {
        return super.withCalories(calories) as IndoorWorkoutBuilder
    }

    /// Fluent API End



    override fun create(): BaseWorkout {
        var workout : IndoorWorkout = this.importedWorkout as IndoorWorkout? ?: IndoorWorkout()
        workout = super.populateInstanceWithBaseValues(workout) as IndoorWorkout
        workout.repetitions = this.repetitions
        return workout
    }

    override fun updateWorkout(workout: BaseWorkout) {
        val indoorWorkout = workout as IndoorWorkout
        Instance.getInstance(super.ctx).db.indoorWorkoutDao()
                .updateWorkout(indoorWorkout)
    }

    override fun insertWorkout(workout: BaseWorkout) {
        val indoorWorkout = workout as IndoorWorkout
        Instance.getInstance(super.ctx).db.indoorWorkoutDao()
                .insertWorkout(indoorWorkout)
    }

    override fun supportsWorkoutType(workoutType: WorkoutType): Boolean {
        return WorkoutType.RecordingType.INDOOR.id == workoutType.recordingType
    }

}