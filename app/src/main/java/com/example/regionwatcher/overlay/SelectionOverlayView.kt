package com.example.regionwatcher.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * View de overlay em tela cheia que desenha um retângulo de seleção arrastável e
 * redimensionável (pelos cantos) sobre o restante da tela escurecido.
 */
class SelectionOverlayView(context: Context) : View(context) {

    private enum class DragMode { NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    private val rect = RectF(0f, 0f, 1f, 1f)
    private var dragMode = DragMode.NONE
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private val density = context.resources.displayMetrics.density
    private val handleRadius = 14f * density
    private val handleTouchRadius = 32f * density
    private val minSize = 60f * density

    private val scrimPaint = Paint().apply {
        color = Color.parseColor("#88000000")
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint().apply {
        color = Color.parseColor("#FF00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
        isAntiAlias = true
    }
    private val handlePaint = Paint().apply {
        color = Color.parseColor("#FF00E5FF")
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    /** Define o retângulo inicial (chamado assim que o tamanho real da tela é conhecido). */
    fun setInitialRect(left: Float, top: Float, right: Float, bottom: Float) {
        rect.set(left, top, right, bottom)
        invalidate()
    }

    /** Retorna a região atualmente selecionada, em coordenadas de tela (px). */
    fun currentRegion(): RectF = RectF(rect)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Escurece tudo fora do retângulo selecionado (quatro faixas ao redor dele).
        canvas.drawRect(0f, 0f, width.toFloat(), rect.top, scrimPaint)
        canvas.drawRect(0f, rect.bottom, width.toFloat(), height.toFloat(), scrimPaint)
        canvas.drawRect(0f, rect.top, rect.left, rect.bottom, scrimPaint)
        canvas.drawRect(rect.right, rect.top, width.toFloat(), rect.bottom, scrimPaint)

        canvas.drawRect(rect, borderPaint)

        canvas.drawCircle(rect.left, rect.top, handleRadius, handlePaint)
        canvas.drawCircle(rect.right, rect.top, handleRadius, handlePaint)
        canvas.drawCircle(rect.left, rect.bottom, handleRadius, handlePaint)
        canvas.drawCircle(rect.right, rect.bottom, handleRadius, handlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragMode = detectDragMode(event.x, event.y)
                lastTouchX = event.x
                lastTouchY = event.y
                return dragMode != DragMode.NONE
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragMode == DragMode.NONE) return false
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                applyDrag(dx, dy)
                lastTouchX = event.x
                lastTouchY = event.y
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasDragging = dragMode != DragMode.NONE
                dragMode = DragMode.NONE
                return wasDragging
            }
        }
        return false
    }

    private fun detectDragMode(x: Float, y: Float): DragMode {
        if (distance(x, y, rect.left, rect.top) <= handleTouchRadius) return DragMode.TOP_LEFT
        if (distance(x, y, rect.right, rect.top) <= handleTouchRadius) return DragMode.TOP_RIGHT
        if (distance(x, y, rect.left, rect.bottom) <= handleTouchRadius) return DragMode.BOTTOM_LEFT
        if (distance(x, y, rect.right, rect.bottom) <= handleTouchRadius) return DragMode.BOTTOM_RIGHT
        if (rect.contains(x, y)) return DragMode.MOVE
        return DragMode.NONE
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float =
        hypot((x1 - x2).toDouble(), (y1 - y2).toDouble()).toFloat()

    private fun applyDrag(dx: Float, dy: Float) {
        val maxWidth = width.toFloat()
        val maxHeight = height.toFloat()

        when (dragMode) {
            DragMode.MOVE -> {
                var newLeft = rect.left + dx
                var newTop = rect.top + dy
                var newRight = rect.right + dx
                var newBottom = rect.bottom + dy
                if (newLeft < 0f) {
                    newRight -= newLeft
                    newLeft = 0f
                }
                if (newTop < 0f) {
                    newBottom -= newTop
                    newTop = 0f
                }
                if (newRight > maxWidth) {
                    newLeft -= (newRight - maxWidth)
                    newRight = maxWidth
                }
                if (newBottom > maxHeight) {
                    newTop -= (newBottom - maxHeight)
                    newBottom = maxHeight
                }
                rect.set(newLeft, newTop, newRight, newBottom)
            }
            DragMode.TOP_LEFT -> {
                rect.left = min(rect.left + dx, rect.right - minSize).coerceAtLeast(0f)
                rect.top = min(rect.top + dy, rect.bottom - minSize).coerceAtLeast(0f)
            }
            DragMode.TOP_RIGHT -> {
                rect.right = max(rect.right + dx, rect.left + minSize).coerceAtMost(maxWidth)
                rect.top = min(rect.top + dy, rect.bottom - minSize).coerceAtLeast(0f)
            }
            DragMode.BOTTOM_LEFT -> {
                rect.left = min(rect.left + dx, rect.right - minSize).coerceAtLeast(0f)
                rect.bottom = max(rect.bottom + dy, rect.top + minSize).coerceAtMost(maxHeight)
            }
            DragMode.BOTTOM_RIGHT -> {
                rect.right = max(rect.right + dx, rect.left + minSize).coerceAtMost(maxWidth)
                rect.bottom = max(rect.bottom + dy, rect.top + minSize).coerceAtMost(maxHeight)
            }
            DragMode.NONE -> Unit
        }
    }
}
