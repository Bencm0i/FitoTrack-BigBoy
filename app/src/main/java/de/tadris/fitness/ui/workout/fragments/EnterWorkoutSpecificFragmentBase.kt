package de.tadris.fitness.ui.workout.fragments

import androidx.fragment.app.Fragment
import de.tadris.fitness.ui.workout.EnterWorkoutActivity

abstract class EnterWorkoutSpecificFragmentBase : Fragment() {

    protected fun notifyParentAboutFragment() {
        (activity as EnterWorkoutActivity).notifyAboutNewSpecificDataFragment(this)
    }

    fun dispose() {
        // TODO
    }


}