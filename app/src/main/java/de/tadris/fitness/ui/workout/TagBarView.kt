package de.tadris.fitness.ui.workout

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.View.OnClickListener
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import androidx.annotation.ColorInt
import androidx.annotation.Dimension
import de.tadris.fitness.R
import de.tadris.fitness.data.Tag
import de.tadris.fitness.ui.dialog.SelectTagDialog
import de.tadris.fitness.ui.dialog.SelectTagDialog.TagSelectionListener
import kotlin.math.max

class TagBarView(context: Context, attrs: AttributeSet? = null) : RelativeLayout(context, attrs) {

    private val layout: LinearLayout
    private val addButton: TagView
    private val textSize: Float
    private var tagViewFromTag = mutableMapOf<Tag, TagView>()
    private var listener: TagBarListener? = null

    init {
        inflate(context, R.layout.tag_bar, this)
        layout = findViewById(R.id.tag_bar_root)
        addButton = findViewById(R.id.add_tag)

        context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.Tag,
            0, 0).apply {

            try {
                textSize = getDimension(R.styleable.TagBar_tagBarTextSize, addButton.textSize)
            } finally {
                recycle()
            }
        }

        addButton.setOnClickListener {
            SelectTagDialog(
                context,
                object : TagSelectionListener {
                    override fun onSelectTag(tag: Tag) {
                        addTag(tag)
                    }
                }
            ).show()
        }

        setTexSize(textSize)
    }

    fun setTexSize(@Dimension size: Float) {
        addButton.textSize = size
    }

    fun addTag(tag: Tag): TagView? {
        if (tagViewFromTag.containsKey(tag)) {
            return null
        }

        val tagView = addTag(tag.name, tag.color)
        tagViewFromTag[tag] = tagView
        listener?.onAddedTag(tag)
        return tagView
    }

    private fun addTag(text: String, @ColorInt color: Int): TagView {
        val tagView = TagView(context, null)
        tagView.setTagText(text)
        tagView.setTagTextSize(textSize)
        tagView.setTagColor(color)

        val layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        layoutParams.setMargins(0, 0, 15, 0)
        val position = max((layout.childCount - 1).toDouble(), 0.0).toInt()
        layout.addView(tagView, position, layoutParams)
        tagView.setOnLongClickListener { removeTag(tagView) }
        return tagView
    }

    private fun removeTag(tagView: TagView): Boolean {
        layout.removeView(tagView)
        val removedTags = if (listener != null) tagViewFromTag.filterValues { it == tagView } else null
        tagViewFromTag = tagViewFromTag.filterValues { it != tagView } as MutableMap<Tag, TagView>

        if (removedTags != null) {
            for (tag in removedTags.keys) {
                listener!!.onRemovedTag(tag)
            }
        }
        return true
    }

    fun removeTag(tag: Tag) {
        val tagView = tagViewFromTag[tag]
        if (tagView != null) {
            tagViewFromTag.remove(tag)
            layout.removeView(tagView)
            listener?.onRemovedTag(tag)
        }
    }

    fun setListener(listener: TagBarListener) {
        this.listener = listener
    }

    fun getSelectedTags(): Set<Tag> {
        return tagViewFromTag.keys
    }

    interface TagBarListener {
        fun onAddedTag(tag: Tag)
        fun onRemovedTag(tag: Tag)
    }
}