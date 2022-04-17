package de.tadris.fitness.ui.workout.fragments

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import de.tadris.fitness.R


/**
 * A simple [Fragment] subclass.
 * Use the [EnterWorkoutGpsFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class EnterWorkoutGpsFragment : EnterWorkoutSpecificFragmentBase() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_enter_workout_gps, container, false)
    }

    companion object {

        @JvmStatic
        fun newInstance() =
                EnterWorkoutGpsFragment().apply {
                }
    }
}