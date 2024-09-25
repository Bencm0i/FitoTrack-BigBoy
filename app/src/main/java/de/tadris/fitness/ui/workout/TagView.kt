package de.tadris.fitness.ui.workout

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.util.TypedValue
import android.widget.FrameLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.Dimension
import androidx.annotation.Size
import androidx.cardview.widget.CardView
import de.tadris.fitness.R
import kotlin.math.max
import kotlin.math.min

class TagView(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {

    @Dimension
    var textSize : Float
    var text : String
    @ColorInt
    var color : Int

    private val textView : TextView
    private val innerView : CardView
    private val borderView : CardView

    init {
        inflate(context, R.layout.tag, this)
        textView = findViewById(R.id.tag_text)
        innerView = findViewById(R.id.tag_inner)
        borderView = findViewById(R.id.tag_border)

        context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.Tag,
            0, 0).apply {

            try {
                textSize = getDimension(R.styleable.Tag_textSize, textView.textSize)
                text = getString(R.styleable.Tag_text).orEmpty()
                color = getColor(R.styleable.Tag_color, Color.DKGRAY)
            } finally {
                recycle()
            }
        }

        specifyColor(color)
        setTagTextSize(textSize)
        setTagText(text)
    }

    fun setTagText(text: String) {
        this.text = text
        textView.text = text
    }

    fun setTagTextSize(@Dimension size: Float) {
        this.textSize = size
        textView.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
    }

    fun setTagColor(@ColorInt color: Int) {
        this.color = color
        specifyColor(color)
    }

    private fun specifyColor(@ColorInt color: Int) {
        var hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = max(hsv[1] - 0.4F, 0F)
        hsv[2] = min(hsv[2] + 0.2F, 1F)

        borderView.setCardBackgroundColor(color)
        innerView.setCardBackgroundColor(Color.HSVToColor(hsv))
    }
}