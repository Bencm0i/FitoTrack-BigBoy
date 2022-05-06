package de.tadris.fitness.ui.workout.binding

import de.tadris.fitness.data.BaseWorkoutBuilder

class EnterWorkoutSharedDataFragmentBinding {

    fun clear() {
        commentListeners.clear()
        calorieCounterListeners.clear()
    }

    val commentListeners: MutableList<(comment: String) -> Unit> = mutableListOf()
    val calorieCounterListeners: MutableList<(calorieCount: Int) -> Unit> = mutableListOf()
    val newStartTimeListener: MutableList<(newStartTime: Long, reactive: Boolean )-> Unit> = mutableListOf()
    val newDurationTimeListener: MutableList<(newDurationTime: Long, reactive: Boolean) -> Unit> = mutableListOf()
    val newEndTimeListener: MutableList<(newEndTime: Long, reactive: Boolean) -> Unit> = mutableListOf()

    var commentValue: String? = null
        get
        set(value) {
            if(value != commentValue) {
                field = value;
                if(value != null) {
                    for(listener in commentListeners) {
                        listener.invoke(value)
                    }
                }
            }
        }
    var calorieCounter: Int? = null
        get
        set(value) {
            if(value != calorieCounter) {
                field = value
                if(value != null) {
                    for(listener in calorieCounterListeners) {
                        listener.invoke(value)
                    }
                }
            }
        }

    var startTime: Long = 0
    var durationTime: Long = 0
    var endTime: Long = 0


    fun notifyAboutNewStartTime(startTime: Long) {
        this.startTime = startTime;
        for(listener in this.newStartTimeListener) {
            listener.invoke(startTime, true)
        }
    }

    fun notifyAboutNewDuration(duration: Long) {
        this.durationTime = duration;
        for(listener in this.newDurationTimeListener) {
            listener.invoke(duration, true)
        }
    }

    fun notifyAboutEndStartTime(endTime: Long) {
        this.endTime = endTime;
        for(listener in this.newEndTimeListener) {
            listener.invoke(endTime, true)
        }
    }

    fun sync(workoutBuilder: BaseWorkoutBuilder?, emitEvents: Boolean = true) {
        if(workoutBuilder == null) {
            return
        }
        if(workoutBuilder.calories != null) {
            this.calorieCounter = workoutBuilder.calories
        }
        if(workoutBuilder.comment != null) {
            this.commentValue = workoutBuilder.comment
        }
        this.startTime = workoutBuilder.workoutStart.timeInMillis
        this.durationTime = workoutBuilder.duration
        this.endTime = this.startTime + this.durationTime

        if(emitEvents) {
            this.newStartTimeListener.forEach { it.invoke(this.startTime, false) }
            this.newDurationTimeListener.forEach { it.invoke(this.durationTime, false) }
            this.newEndTimeListener.forEach { it.invoke(this.endTime, false) }
            if(this.calorieCounter != null) {
                this.calorieCounterListeners.forEach {it.invoke(this.calorieCounter!!)}
            }
            if(this.commentValue != null) {
                this.commentListeners.forEach { it.invoke(this.commentValue!!) }
            }
        }

    }
}