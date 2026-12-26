package com.ff.assist

import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PointF
import android.os.Build
import android.os.IBinder
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {
    companion object { var instance: OverlayService? = null }
    private lateinit var wm: WindowManager
    private lateinit var view: View
    private var target: PointF? = null
    private var screenW = 0
    private var screenH = 0

    override fun onCreate() {
        super.onCreate()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val dm = resources.displayMetrics
        screenW = dm.widthPixels; screenH = dm.heightPixels
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(screenW, screenH, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT)
        view = object : View(this) {
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                target?.let { t ->
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 4f }
                    canvas.drawCircle(t.x, t.y, 40f, paint)
                    canvas.drawLine(screenW / 2f, screenH / 2f, t.x, t.y, paint)
                }
            }
        }
        wm.addView(view, lp)
    }
    fun updateTarget(x: Float, y: Float) { target = PointF(x, y); view.invalidate() }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { instance = null; if (::view.isInitialized) wm.removeView(view); super.onDestroy() }
}
