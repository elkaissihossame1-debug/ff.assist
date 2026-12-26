package com.ff.assist

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.imgproc.Imgproc

class Detector(private val template: Mat) {
    fun findTarget(screen: Bitmap, threshold: Double = 0.72): Point? {
        val src = Mat(); Utils.bitmapToMat(screen, src)
        Imgproc.cvtColor(src, src, Imgproc.COLOR_RGBA2GRAY)
        val tmpl = Mat(); template.copyTo(tmpl)
        if (tmpl.channels() == 3) Imgproc.cvtColor(tmpl, tmpl, Imgproc.COLOR_RGB2GRAY)
        val result = Mat()
        Imgproc.matchTemplate(src, tmpl, result, Imgproc.TM_CCOEFF_NORMED)
        val mm = Core.minMaxLoc(result)
        if (mm.maxVal < threshold) return null
        return Point(mm.maxLoc.x + tmpl.cols() / 2.0, mm.maxLoc.y + tmpl.rows() / 2.0)
    }
}
