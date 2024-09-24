package de.tadris.fitness.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.Tag
import de.tadris.fitness.data.TagManager
import de.tadris.fitness.data.WorkoutType
import de.tadris.fitness.ui.FitoTrackActivity
import de.tadris.fitness.ui.adapter.TagAdapter
import de.tadris.fitness.ui.adapter.WorkoutTypeAdapter
import java.util.Arrays

class ManageTagActivity() : FitoTrackActivity(), TagAdapter.TagAdapterListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var hint: TextView
    private val tagManager = TagManager(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_tags)

        setTitle(R.string.tags)
        setupActionBar()

        hint = findViewById(R.id.tagHin)
        recyclerView = findViewById(R.id.tagList)
        recyclerView.setHasFixedSize(true)

        val layoutManager: RecyclerView.LayoutManager = LinearLayoutManager(this)
        recyclerView.setLayoutManager(layoutManager)

        findViewById<View>(R.id.tagAdd).setOnClickListener { openEditActivity(null) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val tags = tagManager.getAllTags()
        val adapter = TagAdapter(tags, this)
        recyclerView.setAdapter(adapter)
        hint.visibility = if (tags.isNullOrEmpty()) View.VISIBLE else View.INVISIBLE
    }

    private fun openEditActivity(tag: Tag?) {
        val intent = Intent(this, EditTagActivity::class.java)
        if (tag != null) {
            intent.putExtra(EditTagActivity.EXTRA_TAG, tag.id)
        }
        startActivity(intent)
    }


    override fun onItemSelect(pos: Int, tag: Tag) {
        openEditActivity(tag)
    }
}