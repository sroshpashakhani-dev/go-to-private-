package com.gotoprivate.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContentView(SurvivalGameView(this))
    }
}

private class SurvivalGameView(context: android.content.Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var px = 0f
    private var pz = 0f
    private var yaw = 0f
    private var health = 100
    private var hunger = 100
    private var thirst = 100
    private var wood = 0
    private var stone = 0
    private var moveX = 0f
    private var moveY = 0f
    private var lastTick = System.currentTimeMillis()
    private var gather = false
    private val trees = ArrayList<Pair<Float, Float>>()
    init {
        for (i in 0 until 70) {
            val angle = (i * 137.5f) * Math.PI.toFloat() / 180f
            val radius = 5f + (i % 13) * 2.1f
            trees.add(Pair(cos(angle) * radius, sin(angle) * radius))
        }
        isFocusable = true
    }
    private fun fill(c: Canvas, color: Int, points: FloatArray) {
        p.color = color
        val path = Path()
        path.moveTo(points[0], points[1])
        var i = 2
        while (i < points.size) { path.lineTo(points[i], points[i + 1]); i += 2 }
        path.close()
        c.drawPath(path, p)
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        val horizon = h * 0.43f
        c.drawColor(Color.rgb(117, 166, 190))
        p.color = Color.rgb(190, 205, 185)
        c.drawCircle(w * .18f, h * .15f, h * .08f, p)
        fill(c, Color.rgb(55, 91, 62), floatArrayOf(0f,horizon,w,horizon,w,h,0f,h))
        fill(c, Color.rgb(87, 103, 63), floatArrayOf(w*.44f,horizon,w*.56f,horizon,w,h,0f,h))
        // Perspective ground tracks
        p.color = Color.argb(45, 235, 225, 170)
        p.strokeWidth = 2f
        for (i in 1..9) {
            val y = horizon + (h-horizon) * i / 10f
            c.drawLine(w*.5f-(y-horizon)*.55f, y, w*.5f+(y-horizon)*.55f, y, p)
        }
        // distant tree line
        for (i in 0..22) {
            val x = i * w / 22f
            p.color = if (i % 2 == 0) Color.rgb(35,76,45) else Color.rgb(43,88,49)
            c.drawCircle(x, horizon + (i%3)*5f, 18f + (i%4)*5f, p)
        }
        val visible = trees.mapNotNull { (tx,tz) ->
            val dx = tx - px
            val dz = tz - pz
            val forward = dx * sin(yaw) + dz * cos(yaw)
            val side = dx * cos(yaw) - dz * sin(yaw)
            if (forward < 2f || forward > 42f) null else Triple(side, forward, tx to tz)
        }.sortedByDescending { it.second }
        for ((side, depth, _) in visible) {
            val scale = 1f / depth
            val sx = w*.5f + side * (h*.82f) * scale
            val baseY = horizon + (h*.72f) * scale
            val trunkH = h * 1.8f * scale
            val crown = h * 2.4f * scale
            if (sx < -80f || sx > w+80f) continue
            p.color = Color.rgb(79,52,31)
            c.drawRect(sx-trunkH*.09f, baseY-trunkH*.48f, sx+trunkH*.09f, baseY, p)
            p.color = Color.rgb(22, 68 + (depth.toInt()%3)*5, 31)
            c.drawCircle(sx, baseY-trunkH*.55f, crown*.38f, p)
            p.color = Color.rgb(31, 91, 42)
            c.drawCircle(sx-crown*.16f, baseY-trunkH*.68f, crown*.27f, p)
        }
        // first-person hands and simple held tool silhouette
        p.color = Color.rgb(177, 133, 100)
        fill(c, Color.rgb(165, 119, 86), floatArrayOf(w*.73f,h,w*.78f,h*.82f,w*.84f,h*.79f,w*.88f,h))
        fill(c, Color.rgb(91, 65, 43), floatArrayOf(w*.80f,h*.88f,w*.83f,h*.62f,w*.86f,h*.61f,w*.85f,h*.9f))
        // crosshair
        p.color = Color.WHITE
        p.strokeWidth = 2.5f
        c.drawLine(w*.5f-12f,h*.5f,w*.5f-4f,h*.5f,p)
        c.drawLine(w*.5f+4f,h*.5f,w*.5f+12f,h*.5f,p)
        c.drawLine(w*.5f,h*.5f-12f,w*.5f,h*.5f-4f,p)
        c.drawLine(w*.5f,h*.5f+4f,w*.5f,h*.5f+12f,p)
        // HUD
        p.color = 0xCC101820.toInt()
        c.drawRoundRect(16f,14f,370f,104f,14f,14f,p)
        p.color = Color.WHITE
        p.textSize = 21f
        c.drawText("GO TO PRIVATE  |  SURVIVAL", 30f,42f,p)
        p.textSize = 16f
        c.drawText("HP $health    FOOD $hunger    WATER $thirst",30f,70f,p)
        c.drawText("WOOD $wood    STONE $stone",30f,94f,p)
        // touch joystick
        p.color = 0x88202A32.toInt()
        c.drawCircle(100f,h-92f,66f,p)
        p.color = Color.WHITE
        c.drawCircle(100f+moveX*34f,h-92f+moveY*34f,20f,p)
        // action buttons
        p.color = 0xCC243C35.toInt()
        c.drawRoundRect(w-174f,h-145f,w-22f,h-78f,16f,16f,p)
        c.drawRoundRect(w-174f,h-68f,w-22f,h-18f,16f,16f,p)
        p.color = Color.WHITE
        p.textSize = 18f
        c.drawText("GATHER",w-143f,h-103f,p)
        c.drawText("JUMP",w-130f,h-35f,p)
        p.textSize = 13f
        c.drawText("FIRST PERSON",w-145f,30f,p)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (e.x < 210f && e.y > h-190f) {
                    moveX = ((e.x-100f)/60f).coerceIn(-1f,1f)
                    moveY = ((e.y-(h-92f))/60f).coerceIn(-1f,1f)
                } else if (e.x > w-190f && e.y > h-155f && e.y < h-72f) {
                    if (!gather) { wood++; if (wood%3==0) stone++ }
                    gather = true
                } else if (e.x > w*.35f && e.x < w-190f) {
                    yaw += (e.x - w*.5f) / w * .018f
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                moveX=0f; moveY=0f; gather=false
                return true
            }
        }
        return true
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(object: Runnable {
            override fun run() {
                val now=System.currentTimeMillis()
                if (now-lastTick>15000L) {
                    hunger=(hunger-1).coerceAtLeast(0)
                    thirst=(thirst-2).coerceAtLeast(0)
                    if (hunger==0 || thirst==0) health=(health-1).coerceAtLeast(0)
                    lastTick=now
                }
                val speed=0.12f
                px += (moveX*cos(yaw) + moveY*sin(yaw))*speed
                pz += (-moveX*sin(yaw) + moveY*cos(yaw))*speed
                invalidate()
                postDelayed(this,33L)
            }
        })
    }
}
