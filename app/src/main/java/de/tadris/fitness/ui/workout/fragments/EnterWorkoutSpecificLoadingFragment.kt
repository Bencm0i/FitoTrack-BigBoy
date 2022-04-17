package de.tadris.fitness.ui.workout.fragments

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import de.tadris.fitness.R

/**
 *
 * This specific fragment can be considered a place holder that is in place until the
 * WorkoutBuilder-Specific Fragment has been loaded in.
 *
 */


/**
 * A simple [Fragment] subclass.
 * Use the [EnterWorkoutSpecificLoadingFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class EnterWorkoutSpecificLoadingFragment : Fragment() {


    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_enter_workout_specific_loading, container, false)
    }

    companion object {

        @JvmStatic
        fun newInstance() =
                EnterWorkoutSpecificLoadingFragment().apply {
                }
    }
}