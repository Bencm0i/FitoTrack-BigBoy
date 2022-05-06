package de.tadris.fitness.ui.workout.fragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.widget.addTextChangedListener
import de.tadris.fitness.R
import de.tadris.fitness.ui.workout.EnterWorkoutActivity
import java.lang.NullPointerException
import java.text.SimpleDateFormat
import java.time.Duration
import java.util.*


/**
 * A simple [Fragment] subclass.
 * Use the [EnterWorkoutSharedDataFragment.newInstance] factory method to
 * create an instance of this fragment.
 */
class EnterWorkoutSharedDataFragment : Fragment() {

    private var workoutActivity: EnterWorkoutActivity? = null;
    private lateinit var workoutCommentEditText: EditText
    private lateinit var workoutCaloriesEditText: EditText
    private lateinit var workoutTimeStartTimeView: View
    private lateinit var workoutTimeDurationView: View
    private lateinit var workoutTimeFinishTimeView: View

    private lateinit var workoutStartTimePrimaryTextView: TextView
    private lateinit var workoutStartTimeSecondaryTextView: TextView

    private lateinit var workoutDurationTimePrimaryTextView: TextView

    private lateinit var workoutEndTimePrimaryTextView: TextView
    private lateinit var workoutEndTimeSecondaryTextView: TextView



    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_enter_workout_shared_data, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        this.workoutCommentEditText = view.findViewById(R.id.commentEditText)
        this.workoutCaloriesEditText = view.findViewById(R.id.caloriesEditText)

        this.workoutTimeStartTimeView = view.findViewById(R.id.fromTimeLayout)
        this.workoutTimeDurationView = view.findViewById(R.id.durationTimeLayout)
        this.workoutTimeFinishTimeView = view.findViewById(R.id.endTimeLayout)

        this.workoutStartTimePrimaryTextView = view.findViewById(R.id.fromTimeLayoutPrimary)
        this.workoutStartTimeSecondaryTextView = view.findViewById(R.id.fromTimeLayoutSecondary)

        this.workoutDurationTimePrimaryTextView = view.findViewById(R.id.durationTimeLayoutPrimary)

        this.workoutEndTimePrimaryTextView = view.findViewById(R.id.endTimeLayoutPrimary)
        this.workoutEndTimeSecondaryTextView = view.findViewById(R.id.endTimeLayoutSecondary)

        super.onViewCreated(view, savedInstanceState)
    }


    override fun onStart() {
        super.onStart()
        this.workoutActivity = (this.activity as EnterWorkoutActivity)
        this.workoutActivity?.notifyAboutNewSharedDataFragment(this)
        val binding = this.workoutActivity?.sharedDataFragmentBinding ?: throw NullPointerException();

        binding.commentListeners.add(this::handleNewCommentEvent)
        binding.calorieCounterListeners.add(this::handleNewCalorieCountEvent)
        binding.newStartTimeListener.add(this::handleNewStartTimeEvent)
        binding.newDurationTimeListener.add(this::handleNewDurationEvent)
        binding.newEndTimeListener.add(this::handleNewEndTimeEvent)

        this.workoutCommentEditText.addTextChangedListener {
            object : TextWatcher {
                override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
                override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
                override fun afterTextChanged(p0: Editable?) {
                    workoutActivity!!.sharedDataFragmentBinding.commentValue =
                            workoutCommentEditText.text.toString()
                }
            }
        }

        this.workoutCaloriesEditText.addTextChangedListener {
            object: TextWatcher {
                override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
                override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
                override fun afterTextChanged(p0: Editable?) {
                    workoutActivity!!.sharedDataFragmentBinding.calorieCounter =
                            workoutCaloriesEditText.text.toString().toInt()
                }

            }
        }
    }

    private fun handleNewStartTimeEvent(value: Long, reactive: Boolean) {
        val date = Date(value)
        val dateString = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date)
        val timeString = SimpleDateFormat("hh:mm:ss", Locale.getDefault()).format(date)
        this.workoutStartTimePrimaryTextView.text = timeString
        this.workoutStartTimeSecondaryTextView.text = dateString
    }

    private fun handleNewDurationEvent(value: Long, reactive: Boolean) {
        val date = Duration.ofMillis(value)
        val timeString = SimpleDateFormat("hh:mm:ss", Locale.getDefault()).format(date)
        this.workoutDurationTimePrimaryTextView.text = timeString

    }

    private fun handleNewEndTimeEvent(value: Long, reactive: Boolean) {
        val date = Date(value)
        val dateString = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date)
        val timeString = SimpleDateFormat("hh:mm:ss", Locale.getDefault()).format(date)
        this.workoutEndTimePrimaryTextView.text = timeString
        this.workoutEndTimeSecondaryTextView.text = dateString

    }

    override fun onDestroy() {
        this.workoutActivity?.sharedDataFragmentBinding?.commentListeners?.remove(this::handleNewCommentEvent)
        this.workoutActivity?.sharedDataFragmentBinding?.calorieCounterListeners?.remove(this::handleNewCalorieCountEvent)
        super.onDestroy()
    }

    private fun handleNewCommentEvent(newComment: String) {
        this.workoutCommentEditText.setText(newComment)
    }

    private fun handleNewCalorieCountEvent(newCalorieCount: Int) {
        this.workoutCaloriesEditText.setText(newCalorieCount.toString())
    }


    companion object {
        @JvmStatic
        fun newInstance() =
                EnterWorkoutSharedDataFragment().apply {
                }
    }
}