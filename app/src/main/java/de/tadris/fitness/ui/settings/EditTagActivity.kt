package de.tadris.fitness.ui.settings

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.core.widget.doOnTextChanged
import de.tadris.fitness.R
import de.tadris.fitness.data.Tag
import de.tadris.fitness.data.TagManager
import de.tadris.fitness.ui.workout.InformationActivity
import ir.kotlin.kavehcolorpicker.KavehHueSlider.OnHueChangedListener

class EditTagActivity : InformationActivity() {

    companion object {
        const val EXTRA_TAG = "tag"
    }

    private val tagManager = TagManager(this)
    private var isNewTag = false
    private lateinit var tag: Tag

    override fun initRoot() {
        root = findViewById(R.id.enterTagRoot)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tagId = if (intent != null && intent.extras != null) intent.extras!!.getString(EXTRA_TAG, "") else ""

        if (tagId == "") {
            isNewTag = true
            tag = Tag("", "", 0)
        } else {
            isNewTag = false
            tag = tagManager.getTagFromId(tagId)!!
        }

        setContentView(R.layout.activity_edit_tag)
        initRoot()

        setTitle(R.string.edit_tag)
        setupActionBar()

        val tagView = addEditTextLine(getString(R.string.tag))
        tagView.setText(tag.name)
        tagView.doOnTextChanged { text, start, before, count ->
            tag = Tag(tag.id, text.toString(), tag.color)
        }

        val slider = addColorSlider("Color").also {
            it.setOnHueChangedListener(object : OnHueChangedListener {
                override fun onHueChanged(hue: Float, argbColor: Int) {
                    tag = Tag(tag.id, tag.name, argbColor)
                }
            })
        }
        var hsv = floatArrayOf(0F, 0F, 0F)
        Color.colorToHSV(tag.color, hsv)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.edit_workout_type_menu, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.actionSaveWorkoutType).setIcon(if (isNewTag) R.drawable.ic_add_white else R.drawable.ic_save)
        menu.findItem(R.id.actionDeleteWorkoutType).setVisible(!isNewTag)
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.actionDeleteWorkoutType) {
            showDeleteConfirmationDialog()
            return true
        } else if (item.itemId == R.id.actionSaveWorkoutType) {
            checkAndSave()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun checkAndSave() {
        if (isNewTag) {
            if (!tagManager.nameExists(tag.name)) {
                tagManager.createTag(tag.name, tag.color)
            }
        } else {
            tagManager.updateTag(tag)
        }
        finish()
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.deleteTag))
            .setMessage("${getString(R.string.deleteTagConfirmation)}\n\n${tag.name}")
            .setPositiveButton(R.string.delete) { _, _ -> delete() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun delete() {
        tagManager.deleteTag(tag)
        finish()
    }
}
