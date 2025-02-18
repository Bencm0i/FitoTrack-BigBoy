package de.tadris.fitness.ui.workout

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.withStyledAttributes
import de.tadris.fitness.Instance
import de.tadris.fitness.R
import de.tadris.fitness.data.GpsWorkout
import org.mapsforge.core.util.MercatorProjection
import kotlin.math.ceil
import kotlin.math.max

class RouteIconView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val paint: Paint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * context.resources.displayMetrics.density
        isAntiAlias = true
    }
    private var coordinates = mutableListOf<Pair<Double, Double>>()
    private val path: Path = Path()

    init {
        context.withStyledAttributes(attrs, R.styleable.RouteIconView) {
            val routeStrokeWidth =
                getDimension(R.styleable.RouteIconView_strokeWidth, paint.strokeWidth)
            paint.strokeWidth = routeStrokeWidth
        }

        // Ensure padding is sufficient
        val extraPadding = ceil(paint.strokeWidth / 2).toInt()
        setPadding(
            paddingLeft + extraPadding,
            paddingTop + extraPadding,
            paddingRight + extraPadding,
            paddingBottom + extraPadding
        )
    }

    fun setWorkout(workout: GpsWorkout) {
        paint.color = workout.getWorkoutType(context).color
        val mapSize = 1L
        coordinates.clear()
        Instance.getInstance(context).db.gpsWorkoutDao().getAllSamplesOfWorkout(workout.id)
            .forEach { sample ->
                val lat = (MercatorProjection.latitudeToPixelY(sample.lat, mapSize))
                val lon = (MercatorProjection.longitudeToPixelX(sample.lon, mapSize))

                coordinates.add(Pair(lon, lat))
            }
        updatePath()
        invalidate()
    }

    private fun updatePath() {
        path.rewind()
        if (coordinates.size <= 1) {
            return
        }

        val routeMinX = coordinates.minOf(Pair<Double, Double>::first)
        val routeMaxX = coordinates.maxOf(Pair<Double, Double>::first)
        val routeMinY = coordinates.minOf(Pair<Double, Double>::second)
        val routeMaxY = coordinates.maxOf(Pair<Double, Double>::second)
        val routeWidth = routeMaxX - routeMinX
        val routeHeight = routeMaxY - routeMinY

        val availableWidth = (width - paddingRight - paddingLeft).toDouble()
        val availableHeight = (height - paddingBottom - paddingTop).toDouble()

        val scaleX = routeWidth / availableWidth
        val scaleY = routeHeight / availableHeight
        val scale = max(scaleX, scaleY)

        val offsetX = ((availableWidth - routeWidth / scale) / 2F).toFloat()
        val offsetY = ((availableHeight - routeHeight / scale) / -2F).toFloat()

        val minX = paddingLeft
        val minY = paddingTop
        val first = coordinates.first()
        path.moveTo(
            ((first.first - routeMinX) / scale + minX + offsetX).toFloat(),
            ((first.second - routeMinY) / scale + minY - offsetY).toFloat()
        )

        coordinates.drop(1).forEach { point ->
            path.lineTo(
                ((point.first - routeMinX) / scale + minX + offsetX).toFloat(),
                ((point.second - routeMinY) / scale + minY - offsetY).toFloat()
            )
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updatePath()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawPath(path, paint)
    }
}