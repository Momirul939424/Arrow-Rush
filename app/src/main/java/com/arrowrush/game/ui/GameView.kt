package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import com.arrowrush.game.game.Board
import com.arrowrush.game.game.Level
import com.arrowrush.game.util.SoundManager
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Custom Canvas view that draws the board and handles tap / zoom / pan.
 *
 * Coordinates: "cell units" (1.0 = one grid cell, cell centres at +0.5).
 * Screen position = (tx, ty) + cellUnits * scale.
 */
class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onArrowExit(remaining: Int, total: Int) {}
        fun onBlocked(livesLeft: Int) {}
        fun onLevelCleared() {}
        fun onLevelFailed() {}
    }

    companion object {
        private const val A_IDLE = 0
        private const val A_SLIDE = 1
        private const val A_BUMP = 2
        private const val A_GONE = 3

        const val G_NONE = 0
        const val G_PLAY = 1
        const val G_CLEARED = 2
        const val G_FAILING = 3
        const val G_FAILED = 4
    }

    var listener: Listener? = null
    var vibrationEnabled: Boolean = true

    /** Dotted guideline grid on/off (Settings > Guideline). */
    var showDots: Boolean = true

    /** When false taps are ignored (dialogs on top, loading, etc). */
    var inputEnabled: Boolean = true

    var arrowColor: Int = 0xFF2B2118.toInt()
    var blockedColor: Int = 0xFFD9372B.toInt()
    var hintColor: Int = 0xFF4CAF50.toInt()
    var dotColor: Int = 0xFFCDBFAE.toInt()
        set(value) {
            field = value
            dotPaint.color = value
            invalidate()
        }

    var lives: Int = 3
        private set
    var mistakes: Int = 0
        private set
    var hintsUsed: Int = 0
        private set
    var gameState: Int = G_NONE
        private set

    val arrowsRemaining: Int get() = board?.aliveCount ?: 0
    val totalArrows: Int get() = level?.arrows?.size ?: 0

    /** Id of the arrow currently highlighted by a hint, or -1. */
    val hintArrowId: Int get() = hintId

    private var level: Level? = null
    private var board: Board? = null
    private var cols = 0
    private var rows = 0

    // Per-arrow geometry (cell units). Points: body points then one far point ahead of the head.
    private var gx: Array<FloatArray> = emptyArray()
    private var gy: Array<FloatArray> = emptyArray()
    private var gc: Array<FloatArray> = emptyArray()
    private var bodyLen = FloatArray(0)
    private var bbox = FloatArray(0)

    // Per-arrow animation state
    private var aState = IntArray(0)
    private var aStart = LongArray(0)
    private var aDur = IntArray(0)
    private var aTravel = FloatArray(0)
    private var aRed = LongArray(0)
    private var slidingCount = 0
    private var failAt = 0L
    private var hintId = -1

    // View transform
    private var scale = 1f
    private var tx = 0f
    private var ty = 0f
    private var fitScale = 1f
    private var minScale = 0.5f
    private var maxScale = 4f
    private var lineW = 1f

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val headPath = Path()

    private val vibrator: Vibrator? by lazy {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // Touch state
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var dragging = false
    private var multi = false

    private val scaleDetector = ScaleGestureDetector(context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val ns = (scale * detector.scaleFactor).coerceIn(minScale, maxScale)
                val f = ns / scale
                tx = detector.focusX - (detector.focusX - tx) * f
                ty = detector.focusY - (detector.focusY - ty) * f
                scale = ns
                clampPan()
                invalidate()
                return true
            }
        })

    init {
        linePaint.style = Paint.Style.STROKE
        linePaint.strokeCap = Paint.Cap.ROUND
        linePaint.strokeJoin = Paint.Join.ROUND
        headPaint.style = Paint.Style.FILL
        dotPaint.style = Paint.Style.FILL
        dotPaint.color = dotColor
        rayPaint.style = Paint.Style.STROKE
        rayPaint.strokeCap = Paint.Cap.ROUND
    }

    // ------------------------------------------------------------ public API

    fun loadLevel(lv: Level) {
        level = lv
        board = Board(lv)
        cols = lv.cols
        rows = lv.rows
        val n = lv.arrows.size

        gx = Array(n) { FloatArray(0) }
        gy = Array(n) { FloatArray(0) }
        gc = Array(n) { FloatArray(0) }
        bodyLen = FloatArray(n)
        bbox = FloatArray(n * 4)

        for (i in 0 until n) {
            val a = lv.arrows[i]
            val m = a.cells.size
            val pn = if (m == 1) 2 else m
            val xs = FloatArray(pn + 1)
            val ys = FloatArray(pn + 1)
            val cu = FloatArray(pn + 1)
            if (m == 1) {
                val c = a.cells[0]
                val hx = c % cols + 0.5f
                val hy = c / cols + 0.5f
                xs[0] = hx - a.dir.dx * 0.4f
                ys[0] = hy - a.dir.dy * 0.4f
                xs[1] = hx
                ys[1] = hy
            } else {
                for (k in 0 until m) {
                    xs[k] = a.cells[k] % cols + 0.5f
                    ys[k] = a.cells[k] / cols + 0.5f
                }
            }
            var body = 0f
            for (k in 1 until pn) {
                body += abs(xs[k] - xs[k - 1]) + abs(ys[k] - ys[k - 1])
            }
            val ext = max(cols, rows) + body + 3f
            xs[pn] = xs[pn - 1] + a.dir.dx * ext
            ys[pn] = ys[pn - 1] + a.dir.dy * ext
            for (k in 1..pn) {
                cu[k] = cu[k - 1] + abs(xs[k] - xs[k - 1]) + abs(ys[k] - ys[k - 1])
            }
            gx[i] = xs
            gy[i] = ys
            gc[i] = cu
            bodyLen[i] = cu[pn - 1]

            var minX = xs[0]
            var maxX = xs[0]
            var minY = ys[0]
            var maxY = ys[0]
            for (k in 0 until pn) {
                if (xs[k] < minX) minX = xs[k]
                if (xs[k] > maxX) maxX = xs[k]
                if (ys[k] < minY) minY = ys[k]
                if (ys[k] > maxY) maxY = ys[k]
            }
            bbox[i * 4] = minX - 0.5f
            bbox[i * 4 + 1] = minY - 0.5f
            bbox[i * 4 + 2] = maxX + 0.5f
            bbox[i * 4 + 3] = maxY + 0.5f
        }

        aState = IntArray(n)
        aStart = LongArray(n)
        aDur = IntArray(n)
        aTravel = FloatArray(n)
        aRed = LongArray(n)
        slidingCount = 0
        failAt = 0L
        hintId = -1
        lives = 3
        mistakes = 0
        hintsUsed = 0
        gameState = G_PLAY

        if (width > 0 && height > 0) fitToScreen() else invalidate()
    }

    /** Restart the current level. */
    fun retry() {
        val lv = level ?: return
        loadLevel(lv)
    }

    /** Zoom/pan so the whole board is visible. */
    fun fitToScreen() {
        if (cols == 0 || rows == 0 || width == 0 || height == 0) return
        val margin = 0.94f
        val maxCell = 56f * density
        fitScale = min(min(width * margin / cols, height * margin / rows), maxCell)
        minScale = fitScale * 0.5f
        maxScale = fitScale * 4f
        scale = fitScale
        tx = (width - cols * scale) / 2f
        ty = (height - rows * scale) / 2f
        invalidate()
    }

    /** Highlights one arrow that can leave right now. Returns its id or -1. */
    fun showHint(): Int {
        val b = board ?: return -1
        if (gameState != G_PLAY) return -1
        val id = b.findExitable()
        if (id >= 0) {
            hintId = id
            hintsUsed++
            invalidate()
        }
        return id
    }

    private val tmpPoint = FloatArray(2)

    /** Middle of an arrow that can leave right now, in this view's pixels (tutorial hand). */
    fun exitablePoint(): FloatArray? {
        val b = board ?: return null
        val lv = level ?: return null
        val id = b.findExitable()
        if (id < 0) return null
        val a = lv.arrows[id]
        val c = a.cells[a.cells.size / 2]
        tmpPoint[0] = tx + (c % cols + 0.5f) * scale
        tmpPoint[1] = ty + (c / cols + 0.5f) * scale
        return tmpPoint
    }

    // -------------------------------------------------------------- layout

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (level != null) fitToScreen()
    }

    private fun clampPan() {
        val bw = cols * scale
        val bh = rows * scale
        val mx = width * 0.3f
        val my = height * 0.3f
        tx = tx.coerceIn(mx - bw, width - mx)
        ty = ty.coerceIn(my - bh, height - my)
    }

    // --------------------------------------------------------------- touch

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x
                downY = e.y
                lastX = e.x
                lastY = e.y
                dragging = false
                multi = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                multi = true
                dragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (e.pointerCount == 1 && !scaleDetector.isInProgress) {
                    if (!dragging && hypot(e.x - downX, e.y - downY) > touchSlop) dragging = true
                    if (dragging) {
                        tx += e.x - lastX
                        ty += e.y - lastY
                        clampPan()
                        invalidate()
                    }
                    lastX = e.x
                    lastY = e.y
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val idx = if (e.actionIndex == 0) 1 else 0
                lastX = e.getX(idx)
                lastY = e.getY(idx)
            }
            MotionEvent.ACTION_UP -> {
                if (!dragging && !multi) handleTap(e.x, e.y)
                dragging = false
                multi = false
            }
            MotionEvent.ACTION_CANCEL -> {
                dragging = false
                multi = false
            }
        }
        return true
    }

    private fun handleTap(sx: Float, sy: Float) {
        val b = board ?: return
        if (!inputEnabled || gameState != G_PLAY) return
        val id = hitTest(sx, sy)
        if (id < 0) return
        if (b.canExit(id)) startSlide(id) else startBump(id)
    }

    /** Finds the arrow nearest to the touch point (finger-friendly tolerance). */
    private fun hitTest(sx: Float, sy: Float): Int {
        val b = board ?: return -1
        val gxp = (sx - tx) / scale
        val gyp = (sy - ty) / scale
        val tol = max(0.4f, 26f * density / scale)
        val r = ceil(tol).toInt() + 1
        val cx = floor(gxp).toInt()
        val cy = floor(gyp).toInt()
        var best = -1
        var bestD = tol
        for (yy in cy - r..cy + r) {
            for (xx in cx - r..cx + r) {
                val id = b.ownerAt(xx, yy)
                if (id < 0 || aState[id] != A_IDLE) continue
                val d = distToArrow(id, gxp, gyp)
                if (d < bestD) {
                    bestD = d
                    best = id
                }
            }
        }
        return best
    }

    private fun distToArrow(id: Int, x: Float, y: Float): Float {
        val xs = gx[id]
        val ys = gy[id]
        val pn = xs.size - 1
        var best = Float.MAX_VALUE
        for (k in 0 until pn - 1) {
            val d = segDist(x, y, xs[k], ys[k], xs[k + 1], ys[k + 1])
            if (d < best) best = d
        }
        return best
    }

    private fun segDist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = bx - ax
        val dy = by - ay
        val len2 = dx * dx + dy * dy
        var t = if (len2 == 0f) 0f else ((px - ax) * dx + (py - ay) * dy) / len2
        if (t < 0f) t = 0f
        if (t > 1f) t = 1f
        val qx = ax + dx * t - px
        val qy = ay + dy * t - py
        return sqrt(qx * qx + qy * qy)
    }

    // ------------------------------------------------------------- actions

    private fun startSlide(id: Int) {
        val lv = level ?: return
        val b = board ?: return
        val a = lv.arrows[id]
        var k = 0
        var x = a.head % cols + a.dir.dx
        var y = a.head / cols + a.dir.dy
        while (x in 0 until cols && y in 0 until rows) {
            k++
            x += a.dir.dx
            y += a.dir.dy
        }
        val travel = k + 0.5f + bodyLen[id] + 0.5f
        aTravel[id] = travel
        aState[id] = A_SLIDE
        aStart[id] = SystemClock.uptimeMillis()
        aDur[id] = (220 + travel * 6).toInt().coerceIn(260, 420)
        b.remove(id)
        SoundManager.play(SoundManager.SWOOSH)
        slidingCount++
        if (hintId == id) hintId = -1
        listener?.onArrowExit(b.aliveCount, lv.arrows.size)
        invalidate()
    }

    private fun startBump(id: Int) {
        val now = SystemClock.uptimeMillis()
        aState[id] = A_BUMP
        aStart[id] = now
        aDur[id] = 280
        aTravel[id] = 0.5f
        aRed[id] = now + 600
        lives--
        mistakes++
        SoundManager.play(SoundManager.BUMP)
        vibrate()
        listener?.onBlocked(lives)
        if (lives <= 0) {
            gameState = G_FAILING
            failAt = now + 700
        }
        invalidate()
    }

    fun revive() {
        lives = 1
        failAt = 0L
        gameState = G_PLAY
        inputEnabled = true
        invalidate()
    }

    private fun vibrate() {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= 26) {
            v.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(40)
        }
    }

    // ------------------------------------------------------------- drawing

    override fun onDraw(canvas: Canvas) {
        val b = board ?: return
        val lv = level ?: return
        val now = SystemClock.uptimeMillis()
        var animating = false

        lineW = scale * 0.17f
        linePaint.strokeWidth = lineW
        rayPaint.strokeWidth = lineW * 0.45f

        if (showDots) drawDots(canvas, lv)

        val n = lv.arrows.size
        for (i in 0 until n) {
            val st = aState[i]
            if (st == A_GONE) continue
            var s = 0f
            if (st == A_SLIDE) {
                val p = (now - aStart[i]).toFloat() / aDur[i]
                if (p >= 1f) {
                    aState[i] = A_GONE
                    slidingCount--
                    continue
                }
                s = p * p * aTravel[i]
                animating = true
            } else {
                if (st == A_BUMP) {
                    val p = (now - aStart[i]).toFloat() / aDur[i]
                    if (p >= 1f) {
                        aState[i] = A_IDLE
                    } else {
                        s = aTravel[i] * sin(PI * p).toFloat()
                        animating = true
                    }
                }
                val l = tx + bbox[i * 4] * scale
                val t = ty + bbox[i * 4 + 1] * scale
                val r = tx + bbox[i * 4 + 2] * scale
                val bt = ty + bbox[i * 4 + 3] * scale
                if (r < 0f || l > width || bt < 0f || t > height) continue
            }

            val red = aRed[i] > now
            if (red) animating = true
            val color = if (red) blockedColor else if (i == hintId) hintColor else arrowColor
            if (red) drawRay(canvas, i, blockedColor)
            else if (i == hintId && st == A_IDLE) drawRay(canvas, i, hintColor)
            linePaint.color = color
            headPaint.color = color
            drawArrow(canvas, i, s)
        }

        if (gameState == G_FAILING) {
            if (now >= failAt) {
                gameState = G_FAILED
                post { listener?.onLevelFailed() }
            } else {
                animating = true
            }
        } else if (gameState == G_PLAY && b.aliveCount == 0 && slidingCount == 0) {
            gameState = G_CLEARED
            post { listener?.onLevelCleared() }
        }

        if (animating) postInvalidateOnAnimation()
    }

    private fun drawDots(canvas: Canvas, lv: Level) {
        if (scale < 6f) return
        val x0 = max(0, floor(-tx / scale).toInt())
        val x1 = min(cols - 1, ceil((width - tx) / scale).toInt())
        val y0 = max(0, floor(-ty / scale).toInt())
        val y1 = min(rows - 1, ceil((height - ty) / scale).toInt())
        val r = max(1.2f, scale * 0.045f)
        for (y in y0..y1) {
            for (x in x0..x1) {
                if (lv.mask[y * cols + x]) {
                    canvas.drawCircle(tx + (x + 0.5f) * scale, ty + (y + 0.5f) * scale, r, dotPaint)
                }
            }
        }
    }

    private fun drawRay(canvas: Canvas, i: Int, color: Int) {
        val xs = gx[i]
        val ys = gy[i]
        val pn = xs.size - 1
        rayPaint.color = (color and 0x00FFFFFF) or 0x70000000
        canvas.drawLine(
            tx + xs[pn - 1] * scale, ty + ys[pn - 1] * scale,
            tx + xs[pn] * scale, ty + ys[pn] * scale,
            rayPaint
        )
    }

    /** Draws the visible part [s, s + bodyLen] of the arrow's extended path, plus its head. */
    private fun drawArrow(canvas: Canvas, i: Int, s: Float) {
        val xs = gx[i]
        val ys = gy[i]
        val cu = gc[i]
        val m = xs.size
        val a = s
        val bb = s + bodyLen[i]

        path.rewind()
        var started = false
        var ex = 0f
        var ey = 0f
        var dxn = 0f
        var dyn = 0f
        for (k in 0 until m - 1) {
            val s0 = cu[k]
            val s1 = cu[k + 1]
            if (s1 <= a) continue
            if (s0 >= bb) break
            val segLen = s1 - s0
            val t0 = max(a, s0)
            val t1 = min(bb, s1)
            val u0 = (t0 - s0) / segLen
            val u1 = (t1 - s0) / segLen
            val ddx = xs[k + 1] - xs[k]
            val ddy = ys[k + 1] - ys[k]
            val x0 = tx + (xs[k] + ddx * u0) * scale
            val y0 = ty + (ys[k] + ddy * u0) * scale
            val x1 = tx + (xs[k] + ddx * u1) * scale
            val y1 = ty + (ys[k] + ddy * u1) * scale
            if (!started) {
                path.moveTo(x0, y0)
                started = true
            }
            path.lineTo(x1, y1)
            ex = x1
            ey = y1
            dxn = ddx / segLen
            dyn = ddy / segLen
        }
        if (!started) return
        canvas.drawPath(path, linePaint)

        // Arrow head: small triangle centred on the end of the line.
        val hl = lineW * 2.2f
        val hw = lineW * 1.25f
        val tipX = ex + dxn * hl * 0.5f
        val tipY = ey + dyn * hl * 0.5f
        val baseX = ex - dxn * hl * 0.5f
        val baseY = ey - dyn * hl * 0.5f
        headPath.rewind()
        headPath.moveTo(tipX, tipY)
        headPath.lineTo(baseX - dyn * hw, baseY + dxn * hw)
        headPath.lineTo(baseX + dyn * hw, baseY - dxn * hw)
        headPath.close()
        canvas.drawPath(headPath, headPaint)
    }
}
