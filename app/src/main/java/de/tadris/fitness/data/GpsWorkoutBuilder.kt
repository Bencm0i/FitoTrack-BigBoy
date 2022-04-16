package de.tadris.fitness.data

import android.content.Context
import de.tadris.fitness.Instance
import java.lang.Exception
import java.util.*

class GpsWorkoutBuilder(ctx: Context) : BaseWorkoutBuilder(ctx) {

    var distanceInMetres: Int = 0

    override fun create(): GpsWorkout {
        var workout : GpsWorkout = this.importedWorkout as GpsWorkout? ?: GpsWorkout()
        workout = super.populateInstanceWithBaseValues(workout) as GpsWorkout
        workout.length = this.distanceInMetres
        return workout
    }

    /// Fluent API
    fun withDistanceMetres(distanceInMetres: Int) : GpsWorkoutBuilder {
        this.distanceInMetres = distanceInMetres
        return this
    }

    /// Fluent API Overrides
    override fun withComment(comment: String?) : GpsWorkoutBuilder {
        return super.withComment(comment) as GpsWorkoutBuilder
    }

    override fun withWasEdited(edited: Boolean): GpsWorkoutBuilder {
        return super.withWasEdited(edited) as GpsWorkoutBuilder
    }

    override fun withWorkoutDuration(durationInMillis: Long): GpsWorkoutBuilder {
        return super.withWorkoutDuration(durationInMillis) as GpsWorkoutBuilder
    }

    override fun withWorkoutStart(calendar: Calendar): GpsWorkoutBuilder {
        return super.withWorkoutStart(calendar) as GpsWorkoutBuilder
    }

    override fun withWorkoutStart(timestampMillis: Long): GpsWorkoutBuilder {
        return super.withWorkoutStart(timestampMillis) as GpsWorkoutBuilder
    }

    override fun withWorkoutType(workoutType: WorkoutType): GpsWorkoutBuilder {
        if(workoutType.recordingType != WorkoutType.RecordingType.GPS.id) {
            throw Exception("The new Workout Type is not supported. Call .supportsWorkoutType(type) first")
        }
        return super.withWorkoutType(workoutType) as GpsWorkoutBuilder
    }

    override fun withCalories(calories: Int?): GpsWorkoutBuilder {
        return super.withCalories(calories) as GpsWorkoutBuilder
    }

    override fun supportsWorkoutType(workoutType: WorkoutType) : Boolean {
        return workoutType.recordingType == WorkoutType.RecordingType.GPS.id
    }




    override fun updateWorkout(workout: BaseWorkout) {
        val gpsWorkout = workout as GpsWorkout
        Instance.getInstance(super.ctx).db.gpsWorkoutDao()
                .updateWorkout(gpsWorkout)
    }

    override fun insertWorkout(workout: BaseWorkout) {
        val gpsWorkout = workout as GpsWorkout
        Instance.getInstance(super.ctx).db.gpsWorkoutDao()
                .insertWorkout(gpsWorkout)
    }

}