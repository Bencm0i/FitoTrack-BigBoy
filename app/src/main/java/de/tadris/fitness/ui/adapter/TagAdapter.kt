package de.tadris.fitness.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import de.tadris.fitness.R
import de.tadris.fitness.data.Tag
import de.tadris.fitness.data.TagManager

class TagAdapter(
    private val tags: List<Tag>?,
    private val listener: TagAdapterListener
) : RecyclerView.Adapter<TagAdapter.TagHolder>() {

    private lateinit var tagManager : TagManager;

    class TagHolder internal constructor(val root: View) : RecyclerView.ViewHolder(root) {
        val text: TextView = itemView.findViewById(R.id.tagTitle)
        val color: View = itemView.findViewById(R.id.tagColor)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TagHolder {
        // create a new view
        tagManager = TagManager(parent.context)
        val v = LayoutInflater.from(parent.context).inflate(R.layout.view_tag_item, parent, false)
        return TagHolder(v)
    }

    // Replace the contents of a view (invoked by the layout manager)
    override fun onBindViewHolder(holder: TagHolder, position: Int) {
        // Should never be null because other wie item count would be 0
        val tag = tags!![position]

        val color = tag?.let { tagManager.getColorFromTagId(it.id) }
        color?.let { holder.color.setBackgroundColor(it) }

        holder.text.text = tag.name

        holder.root.setOnClickListener {
            listener.onItemSelect(
                position,
                tag
            )
        }
    }

    // Return the size of your dataset (invoked by the layout manager)
    override fun getItemCount(): Int {
        return tags?.size ?: 0
    }

    interface TagAdapterListener {
        fun onItemSelect(pos: Int, tag: Tag)
    }
}
