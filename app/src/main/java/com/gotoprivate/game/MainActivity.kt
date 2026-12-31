package com.gotoprivate.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.view.MotionEvent
import android.view.View

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContentView(SurvivalGameView(this))
    }
}

private class SurvivalGameView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var playerX = 0f
    private var playerY = 0f
    private var health = 100
    private var hunger = 100
    private var thirst = 100
    private var wood = 0
    private var stone = 0
    private var moveX = 0f
    private var moveY = 0f
    private var lastTick = System.currentTimeMillis()
    private var gathering = false
    private val trees = ArrayList<Pair<Float, Float>>()
    init {
        for (i in 0 until 32) trees.add(Pair(((i * 197) % 1200).toFloat(), ((i * 113) % 720).toFloat()))
        isFocusable = true
    }
    private fun rect(c: Canvas, col: Int, l: Float, t: Float, r: Float, b: Float, radius: Float = 0f) {
        paint.color = col
        if (radius > 0f) c.drawRoundRect(l, t, r, b, radius, radius, paint) else c.drawRect(l, t, r, b, paint)
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        if (playerX == 0f && playerY == 0f) { playerX = w / 2f; playerY = h / 2f }
        rect(c, Color.rgb(65, 105, 62), 0f, 0f, w, h)
        for (i in 0..12) {
            paint.color = Color.argb(28, 20, 50, 20)
            c.drawLine(i * w / 12f, 0f, i * w / 12f, h, paint)
        }
        for ((tx, ty) in trees) {
            val x = (tx - playerX + w / 2f + w) % (w + 100f)
            val y = (ty - playerY + h / 2f + h) % (h + 100f)
            paint.color = Color.rgb(75, 48, 27)
            c.drawRect(x - 5f, y + 4f, x + 5f, y + 27f, paint)
            paint.color = Color.rgb(24, 78, 35)
            c.drawCircle(x, y, 19f, paint)
        }
        paint.color = Color.rgb(45, 55, 65)
        c.drawCircle(w / 2f, h / 2f, 17f, paint)
        paint.color = Color.WHITE
        c.drawCircle(w / 2f, h / 2f - 5f, 6f, paint)
        rect(c, 0xCC101820.toInt(), 14f, 12f, 330f, 112f, 14f)
        paint.color = Color.WHITE
        paint.textSize = 22f
        c.drawText("GO TO PRIVATE  •  TEST 0.1", 28f, 40f, paint)
        paint.textSize = 16f
        c.drawText("HP $health     FOOD $hunger     WATER $thirst", 28f, 68f, paint)
        c.drawText("WOOD $wood     STONE $stone", 28f, 94f, paint)
        rect(c, 0xAA101820.toInt(), 22f, h - 145f, 175f, h - 18f, 18f)
        paint.color = Color.WHITE
        c.drawText("MOVE", 76f, h - 123f, paint)
        c.drawCircle(98f + moveX * 35f, h - 75f + moveY * 28f, 19f, paint)
        rect(c, 0xCC243C35.toInt(), w - 155f, h - 105f, w - 22f, h - 22f, 18f)
        paint.color = Color.WHITE
        paint.textSize = 18f
        c.drawText("GATHER", w - 137f, h - 59f, paint)
        c.drawText("TAP TREES", w - 137f, h - 36f, paint)
        if (gathering) c.drawText("Gathered resources!", w / 2f - 90f, h - 35f, paint)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (e.x < 210f && e.y > h - 180f) {
                    moveX = ((e.x - 98f) / 50f).coerceIn(-1f, 1f)
                    moveY = ((e.y - (h - 75f)) / 45f).coerceIn(-1f, 1f)
                } else if (e.x > w - 180f && e.y > h - 150f) {
                    gathering = true
                    wood += 1
                    if (wood % 3 == 0) stone += 1
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                moveX = 0f; moveY = 0f; gathering = false
                return true
            }
        }
        return true
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(object : Runnable {
            override fun run() {
                val now = System.currentTimeMillis()
                if (now - lastTick > 15000L) {
                    hunger = (hunger - 1).coerceAtLeast(0)
                    thirst = (thirst - 2).coerceAtLeast(0)
                    if (hunger == 0 || thirst == 0) health = (health - 1).coerceAtLeast(0)
                    lastTick = now
                }
                playerX += moveX * 4f
                playerY += moveY * 4f
                invalidate()
                postDelayed(this, 33L)
            }
        })
    }
}
