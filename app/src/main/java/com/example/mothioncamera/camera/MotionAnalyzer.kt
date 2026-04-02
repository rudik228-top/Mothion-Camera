package com.example.mothioncamera.camera

import android.graphics.ImageFormat
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer
import kotlin.math.abs

class MotionAnalyzer(
    private val threshold: Int = 25, // Sensitivity threshold
    private val minAreaPercent: Float = 0.05f, // Minimum area change to trigger motion
    private val onMotionDetected: (Boolean) -> Unit
) : ImageAnalysis.Analyzer {

    private var previousBuffer: ByteArray? = null

    override fun analyze(image: ImageProxy) {
        if (image.format != ImageFormat.YUV_420_888) {
            image.close()
            return
        }

        val buffer = image.planes[0].buffer
        val currentBuffer = buffer.toByteArray()

        if (previousBuffer == null) {
            previousBuffer = currentBuffer
            image.close()
            return
        }

        val isMotion = detectMotion(currentBuffer, previousBuffer!!)
        onMotionDetected(isMotion)

        previousBuffer = currentBuffer
        image.close()
    }

    private fun detectMotion(current: ByteArray, previous: ByteArray): Boolean {
        if (current.size != previous.size) return false

        var changedPixels = 0
        // Downsample for performance
        val step = 8 
        var totalChecked = 0

        for (i in 0 until current.size step step) {
            val currPixel = current[i].toInt() and 0xFF
            val prevPixel = previous[i].toInt() and 0xFF
            
            if (abs(currPixel - prevPixel) > threshold) {
                changedPixels++
            }
            totalChecked++
        }

        val percentChanged = changedPixels.toFloat() / totalChecked.toFloat()
        return percentChanged > minAreaPercent
    }

    private fun ByteBuffer.toByteArray(): ByteArray {
        rewind()
        val data = ByteArray(remaining())
        get(data)
        return data
    }
}
