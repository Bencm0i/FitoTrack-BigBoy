package de.tadris.fitness.ui.workout

import android.content.res.Resources
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.github.clans.fab.FloatingActionButton
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.BaseWorkoutBuilder
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.data.preferences.EnterWorkoutPreferences
import de.tadris.fitness.ui.workout.fragments.EnterWorkoutSpecificFragmentBase
import de.tadris.fitness.ui.workout.fragments.EnterWorkoutSharedDataFragment
import de.tadris.fitness.util.Icon
import de.tadris.fitness.util.unit.DistanceUnitSystem

class EnterWorkoutActivity : InformationActivity() {

    private var workoutBuilder: BaseWorkoutBuilder? = null;
    private lateinit var unitSystem: DistanceUnitSystem;

    private lateinit var commonDataFragment: EnterWorkoutSharedDataFragment;
    private lateinit var specificDataSpecificFragment: EnterWorkoutSpecificFragmentBase;
    private lateinit var selectActivityLinearLayout: LinearLayout;

    private val suggestedActivityTypesFABList: MutableList<FloatingActionButton> = mutableListOf();
    private lateinit var moreActivitiesFab : FloatingActionButton;

    override fun initRoot() {
        this.selectActivityLinearLayout = findViewById(R.id.selectActivityLinearLayout);

        suggestedActivityTypesFABList.add(0, findViewById(R.id.enterWorkoutActivity_SelectActivityFAB1))
        suggestedActivityTypesFABList.add(1, findViewById(R.id.enterWorkoutActivity_SelectActivityFAB2))
        suggestedActivityTypesFABList.add(2, findViewById(R.id.enterWorkoutActivity_SelectActivityFAB3))

        for(i in 0 until EnterWorkoutPreferences.TOTAL_SLOTS) {
            suggestedActivityTypesFABList[i].setOnClickListener { this.handleSelectActivitySlotClicked(i, false) }
            suggestedActivityTypesFABList[i].setOnLongClickListener { this.handleSelectActivitySlotClicked(i, true) }
        }

        moreActivitiesFab = findViewById(R.id.enterWorkoutActivity_SelectActivityFAB4);
    }

    private fun updateActivityUi() {
        val prefs = Instance.getInstance(this).userPreferences.enterWorkoutPreferences;
        val allWorkoutTypes = WorkoutType.getAllTypes(this)
        for(i in 0 until EnterWorkoutPreferences.TOTAL_SLOTS) {
            val fab = this.suggestedActivityTypesFABList[i];
            val activityForSlot = prefs.getSlot(i);
            val workoutType = WorkoutType.getWorkoutTypeById(this, activityForSlot)
                    ?: // TODO: Proper handling
                    continue

            val icon: Int;
            if(workoutType.icon != null) {
                icon = Icon.getIcon(workoutType.icon)
            }
            else {
                icon = R.drawable.ic_bug_report
            }

            fab.setImageDrawable(ContextCompat.getDrawable(this, icon))
            try {
                fab.colorNormal = workoutType.color
                fab.colorPressed = workoutType.color;
            }
            catch (ex: Resources.NotFoundException) {
                ex.printStackTrace()
                fab.backgroundTintList = ContextCompat.getColorStateList(this, R.color.colorAccent)
            }

        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_enter_workout);

        this.initRoot();
        this.updateActivityUi();

        this.unitSystem = Instance.getInstance(this).distanceUnitUtils.distanceUnitSystem


        setTitle(R.string.enterWorkout);
        setupActionBar();

        this.workoutBuilder = BaseWorkoutBuilder.fromWorkoutId(this, intent.getLongExtra(WORKOUT_ID_EXTRA, 0));
        if(this.workoutBuilder == null) {
            Toast.makeText(this, R.string.cannotFindWorkout, Toast.LENGTH_LONG).show();
            finish();
        }

        this.updateSelectedActivityType();





    }

    private fun updateSelectedActivityType() {
        var builder = this.workoutBuilder ?: return;
        val typeId = Instance.getInstance(this).userPreferences.enterWorkoutPreferences.getSlot(0)

        var wasBuilderSwitched = false;
        for(entry in WorkoutType.getAllTypes(this)) {

            if(typeId == entry.id) {
                if (!builder.supportsWorkoutType(entry)) {
                    builder = BaseWorkoutBuilder.switchWorkoutBuilder(this, builder, entry)
                    this.workoutBuilder = builder
                    wasBuilderSwitched = true
                }
                this.title = entry.title
                builder.withWorkoutType(entry)
                break
            }
        }

        if(wasBuilderSwitched) {
            this.regenerateSpecificDataFragment();
        }
    }

    private fun regenerateSpecificDataFragment() {
        //TODO("Not yet implemented")
    }

    private fun handleSelectActivitySlotClicked(slot: Int, isLongClick: Boolean) : Boolean {
        val prefs = Instance.getInstance(this).userPreferences.enterWorkoutPreferences;


        if(!isLongClick) {
            if(slot == 0) {
                return true
            }
            prefs.pushNewValue(prefs.getSlot(slot))
            updateActivityUi()
            updateSelectedActivityType()
        }
        else {
            Toast.makeText(this, WorkoutType.getWorkoutTypeById(this, prefs.getSlot(slot)).title, Toast.LENGTH_LONG).show()
        }

        return true
    }

    companion object {
        const val WORKOUT_ID_EXTRA = "de.tadris.fitness.EnterWorkoutActivity.WORKOUT_ID_EXTRA";
    }
}