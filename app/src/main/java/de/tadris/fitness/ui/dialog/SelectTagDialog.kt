package de.tadris.fitness.ui.dialog

import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.Intent
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import de.tadris.fitness.data.RecordingType
import de.tadris.fitness.data.Tag
import de.tadris.fitness.data.TagManager
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.ui.adapter.TagAdapter
import de.tadris.fitness.ui.settings.EditTagActivity
import de.tadris.fitness.ui.settings.EditWorkoutTypeActivity
import de.tadris.fitness.util.Icon

class SelectTagDialog(
    private val ctx: Context,
    private val listener: TagSelectionListener?
) : TagAdapter.TagAdapterListener {

    companion object {
        const val ADD_TAG_ID = "_add"
    }

    private val tagManager = TagManager(ctx)
    private val options: List<Tag>
    private lateinit var dialog: Dialog

    init {
        var allTags = tagManager.getAllTags() as MutableList<Tag>
        allTags.add(
            0,
            Tag(ADD_TAG_ID, "Create new Tag", 0)
        )
        options = allTags
    }

    fun show() {
        val builderSingle = AlertDialog.Builder(ctx)

        val recyclerView = RecyclerView(ctx)
        val adapter = TagAdapter(options, this)
        recyclerView.layoutManager = LinearLayoutManager(ctx)
        recyclerView.adapter = adapter

        builderSingle.setView(recyclerView)
        dialog = builderSingle.create()
        dialog.show()
    }

    override fun onItemSelect(pos: Int, tag: Tag) {
        dialog!!.dismiss()
        if (tag.id == ADD_TAG_ID) {
            openAddTagActivity()
        } else {
            listener!!.onSelectTag(tag)
        }
    }

    private fun openAddTagActivity() {
        ctx.startActivity(Intent(ctx, EditTagActivity::class.java))
    }

    interface TagSelectionListener {
        fun onSelectTag(tag: Tag)
    }
}
