package com.andres.notes

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

enum class DrawingTool {
    PEN, MARKER, HIGHLIGHTER, ERASER
}

class DrawingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var currentTool: DrawingTool = DrawingTool.PEN
        set(value) {
            field = value
            applyToolDefaults()
        }

    var currentColor: Int = Color.BLACK
        set(value) {
            field = value
            applyToolDefaults()
        }

    // Multiplicador de grosor: 0.6f (fino), 1.0f (medio), 1.8f (grueso)
    var sizeMultiplier: Float = 1.0f
        set(value) {
            field = value
            applyToolDefaults()
        }

    // Estabilizador continuo (0f = desactivado, 0.35f = bajo, 0.65f = medio, 0.85f = alto)
    var stabilizerStrength: Float = 0.55f
        set(value) {
            field = value.coerceIn(0f, 0.92f)
        }

    var onStrokesChanged: (() -> Unit)? = null

    private val strokes = mutableListOf<StrokeData>()
    private var activePoints = mutableListOf<DrawPoint>()
    private var stabilizedX: Float = 0f
    private var stabilizedY: Float = 0f
    private var activePaint = createPaint(currentTool, currentColor, getEffectiveWidth())

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        applyToolDefaults()
    }

    private fun getBaseWidth(tool: DrawingTool): Float = when (tool) {
        DrawingTool.PEN -> 6f
        DrawingTool.MARKER -> 16f
        DrawingTool.HIGHLIGHTER -> 34f
        DrawingTool.ERASER -> 28f
    }

    private fun getDefaultAlpha(tool: DrawingTool): Int = when (tool) {
        DrawingTool.PEN -> 255
        DrawingTool.MARKER -> 225
        DrawingTool.HIGHLIGHTER -> 95
        DrawingTool.ERASER -> 255
    }

    fun getEffectiveWidth(): Float = getBaseWidth(currentTool) * sizeMultiplier

    private fun applyToolDefaults() {
        activePaint = createPaint(
            currentTool,
            currentColor,
            getEffectiveWidth(),
            getDefaultAlpha(currentTool)
        )
    }

    private fun createPaint(
        tool: DrawingTool,
        color: Int,
        width: Float,
        alpha: Int = 255
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = if (tool == DrawingTool.HIGHLIGHTER) Paint.Cap.SQUARE else Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = width
            if (tool == DrawingTool.ERASER) {
                this.color = Color.WHITE
                this.alpha = 255
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            } else {
                this.color = color
                this.alpha = alpha
                xfermode = null
            }
        }
    }

    fun setStrokes(savedStrokes: List<StrokeData>) {
        strokes.clear()
        strokes.addAll(savedStrokes)
        invalidate()
    }

    fun getStrokes(): MutableList<StrokeData> = strokes.toMutableList()

    fun undo() {
        if (strokes.isNotEmpty()) {
            strokes.removeAt(strokes.lastIndex)
            invalidate()
            onStrokesChanged?.invoke()
        }
    }

    fun clearAll() {
        strokes.clear()
        invalidate()
        onStrokesChanged?.invoke()
    }

    private fun buildPath(points: List<DrawPoint>): Path {
        val path = Path()
        if (points.isEmpty()) return path
        path.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            path.quadTo(prev.x, prev.y, midX, midY)
        }
        val last = points.last()
        path.lineTo(last.x, last.y)
        return path
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val toolEnum = try {
                DrawingTool.valueOf(stroke.tool)
            } catch (_: Exception) {
                DrawingTool.PEN
            }
            val paint = createPaint(toolEnum, stroke.color, stroke.strokeWidth, stroke.alpha)
            if (stroke.points.size == 1) {
                canvas.drawPoint(stroke.points[0].x, stroke.points[0].y, paint)
            } else {
                canvas.drawPath(buildPath(stroke.points), paint)
            }
        }

        if (activePoints.isNotEmpty()) {
            if (activePoints.size == 1) {
                canvas.drawPoint(activePoints[0].x, activePoints[0].y, activePaint)
            } else {
                canvas.drawPath(buildPath(activePoints), activePaint)
            }
        }
    }

    private fun applyStabilizer(rawX: Float, rawY: Float): DrawPoint {
        if (currentTool == DrawingTool.ERASER || stabilizerStrength <= 0f) {
            stabilizedX = rawX
            stabilizedY = rawY
            return DrawPoint(rawX, rawY)
        }
        // Factor de seguimiento: menor fuerza => mayor suavizado continuo
        val followFactor = (1f - stabilizerStrength).coerceIn(0.08f, 1f)
        stabilizedX += (rawX - stabilizedX) * followFactor
        stabilizedY += (rawY - stabilizedY) * followFactor
        return DrawPoint(stabilizedX, stabilizedY)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val rawX = event.x
        val rawY = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                stabilizedX = rawX
                stabilizedY = rawY
                activePoints = mutableListOf(DrawPoint(rawX, rawY))
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                // Procesa puntos históricos si el sistema los agrupa para un trazo más fluido
                val historySize = event.historySize
                var added = false
                for (h in 0 until historySize) {
                    val pt = applyStabilizer(event.getHistoricalX(h), event.getHistoricalY(h))
                    val last = activePoints.lastOrNull()
                    if (last == null || hypot(pt.x - last.x, pt.y - last.y) >= 1.5f) {
                        activePoints.add(pt)
                        added = true
                    }
                }
                val pt = applyStabilizer(rawX, rawY)
                val last = activePoints.lastOrNull()
                if (last == null || hypot(pt.x - last.x, pt.y - last.y) >= 1.5f) {
                    activePoints.add(pt)
                    added = true
                }
                if (added) invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (activePoints.isNotEmpty()) {
                    val endPt = applyStabilizer(rawX, rawY)
                    if (currentTool != DrawingTool.ERASER) {
                        activePoints.add(endPt)
                    }
                    if (currentTool == DrawingTool.ERASER) {
                        eraseIntersectingStrokes(activePoints)
                    } else {
                        strokes.add(
                            StrokeData(
                                tool = currentTool.name,
                                color = currentColor,
                                strokeWidth = getEffectiveWidth(),
                                alpha = getDefaultAlpha(currentTool),
                                points = activePoints.toList()
                            )
                        )
                    }
                    activePoints.clear()
                    invalidate()
                    onStrokesChanged?.invoke()
                }
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun eraseIntersectingStrokes(eraserPoints: List<DrawPoint>) {
        val threshold = (getEffectiveWidth() / 2f) + 14f
        strokes.removeAll { stroke ->
            stroke.points.any { sp ->
                eraserPoints.any { ep -> hypot(sp.x - ep.x, sp.y - ep.y) <= threshold }
            }
        }
    }
}
