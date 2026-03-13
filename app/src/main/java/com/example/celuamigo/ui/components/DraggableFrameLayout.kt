
package com.example.celuamigo.ui.components

import android.content.Context
import android.view.MotionEvent
import android.widget.FrameLayout
import kotlin.math.abs

class DraggableFrameLayout(context: Context) : FrameLayout(context) {

    var onDragMove: ((dx: Float, dy: Float) -> Unit)? = null
    var onDragStart: (() -> Unit)? = null

    private var touchX = 0f
    private var touchY = 0f
    private var isDragging = false

    companion object {
        private const val DRAG_THRESHOLD = 12f
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        android.util.Log.d("BUBBLE_DRAG", "dispatchTouchEvent ACTION: ${event.action}")

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchX     = event.rawX
                touchY     = event.rawY
                isDragging = false
                onDragStart?.invoke()  
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - touchX
                val dy = event.rawY - touchY

                if (!isDragging && abs(dx) < DRAG_THRESHOLD && abs(dy) < DRAG_THRESHOLD) {
                    return super.dispatchTouchEvent(event)
                }

                isDragging = true
                onDragMove?.invoke(dx, dy)
                android.util.Log.d("BUBBLE_DRAG", "DRAG dx=$dx dy=$dy")

                return true
            }

            MotionEvent.ACTION_UP -> {
                if (isDragging) {
                    isDragging = false
                    return true
                }
                isDragging = false
            }
        }

        return super.dispatchTouchEvent(event)
    }
}