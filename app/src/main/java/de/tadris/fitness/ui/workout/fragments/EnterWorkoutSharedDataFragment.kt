package de.tadris.fitness.ui.workout.fragments

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import de.tadris.fitness.R
import de.tadris.fitness.ui.workout.EnterWorkoutActivity


/**
 * A simple [Fragment] subclass.
 * Use the [EnterWorkoutSharedDataFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class EnterWorkoutSharedDataFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_enter_workout_shared_data, container, false)
    }

    private fun notifyParentAboutFragment() {
        (this.activity as EnterWorkoutActivity).notifyAboutNewSharedDataFragment(this)
    }

    companion object {
        @JvmStatic
        fun newInstance() =
                EnterWorkoutSharedDataFragment().apply {
                }
    }
}