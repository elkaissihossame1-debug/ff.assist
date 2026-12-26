package com.ff.assist

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat

class ScreenCaptureService : Service() {
    private lateinit var projection: MediaProjection
    private lateinit var reader: ImageReader
    private lateinit var display: VirtualDisplay
    private lateinit var detector: Detector
    private val handler = Handler(Looper.getMainLooper())
    private var busy = false

    override fun onCreate() {
        super.onCreate()
        if (!OpenCVLoader.initDebug()) android.util.Log.e("FF", "OpenCV failed")
        val bitmap = BitmapFactory.decodeResource(resources, R.raw.target_template)
        val tmpl = Mat(); Utils.bitmapToMat(bitmap, tmpl)
        detector = Detector(tmpl)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val data = intent?.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(-1, data)
        val dm = resources.displayMetrics
        val w = dm.widthPixels; val h = dm.heightPixels; val dpi = dm.densityDpi
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        display = projection.createVirtualDisplay("ff_cap", w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, handler)
        startForeground(1, buildNotification())
        reader.setOnImageAvailableListener({ r ->
            if (busy) return@setOnImageAvailableListener
            busy = true
            val img = r.acquireLatestImage()
            if (img == null) { busy = false; return@setOnImageAvailableListener }
            try {
                val plane = img.planes[0]
                val bitmap = Bitmap.createBitmap(img.width, img.height, Bitmap.Config.ARGB_8888)
                bitmap.copyPixelsFromBuffer(plane.buffer)
                val target = detector.findTarget(bitmap)
                if (target != null) OverlayService.instance?.updateTarget(target.x.toFloat(), target.y.toFloat())
            } finally { img.close(); busy = false }
        }, handler)
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val ch = NotificationChannel("ff_cap", "FF Assist", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        return NotificationCompat.Builder(this, "ff_cap")
            .setContentTitle("FF Assist").setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true).build()
    }
    override fun onDestroy() { reader.close(); display.release(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
