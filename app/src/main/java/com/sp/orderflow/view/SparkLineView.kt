package com.sp.orderflow.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.toColorInt

class SparkLineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = "#80FFFFFF".toColorInt()
    }

    private val endPointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }

    private val path = Path()
    private var dataPoints = listOf(0.3f, 0.5f, 0.4f, 0.7f, 0.5f, 0.8f, 0.6f, 0.9f)
    private var progress = 0f
    
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1500
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        interpolator = LinearInterpolator()
        addUpdateListener {
            progress = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        animator.start()
    }

    fun setData(points: List<Float>) {
        dataPoints = points
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0 || dataPoints.size < 2) return

        path.reset()
        val segments = dataPoints.size - 1
        val dx = w / segments
        
        var lastX = 0f
        var lastY = 0f

        for (i in dataPoints.indices) {
            val x = i * dx
            // Add some "live" variation to the last point
            val pointValue = if (i == dataPoints.size - 1) {
                dataPoints[i] + (progress - 0.5f) * 0.1f
            } else {
                dataPoints[i]
            }
            val y = h - (pointValue * h * 0.7f + h * 0.15f)
            
            if (i == 0) {
                path.moveTo(x, y)
            } else {
                val prevX = (i - 1) * dx
                val prevPointValue = if (i - 1 == dataPoints.size - 1) {
                    dataPoints[i-1] + (progress - 0.5f) * 0.1f
                } else {
                    dataPoints[i-1]
                }
                val prevY = h - (prevPointValue * h * 0.7f + h * 0.15f)
                
                val cx = (prevX + x) / 2
                path.cubicTo(cx, prevY, cx, y, x, y)
            }
            lastX = x
            lastY = y
        }

        canvas.drawPath(path, paint)
        canvas.drawCircle(lastX, lastY, 8f, endPointPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator.cancel()
    }
}
