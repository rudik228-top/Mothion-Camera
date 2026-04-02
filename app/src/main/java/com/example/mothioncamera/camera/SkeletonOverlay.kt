package com.example.mothioncamera.camera

import android.util.Size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark

@Composable
fun SkeletonOverlay(
    pose: Pose?,
    sourceSize: Size?,
    modifier: Modifier = Modifier
) {
    val connections = remember {
        listOf(
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
            PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
            PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
            PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
            PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
            PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
            PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
            PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
            PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
            PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE
        )
    }

    if (pose == null || sourceSize == null) return

    val paintColor = Color.Cyan
    val dotColor = Color.White
    val strokeWidth = 3.dp

    Canvas(modifier = modifier.fillMaxSize()) {
        val landmarks = pose.allPoseLandmarks
        if (landmarks.isEmpty()) return@Canvas

        val strokeWidthPx = strokeWidth.toPx()
        
        val scaleX = size.width / sourceSize.width.toFloat()
        val scaleY = size.height / sourceSize.height.toFloat()
        val scale = maxOf(scaleX, scaleY)
        
        val offsetX = (size.width - sourceSize.width * scale) / 2f
        val offsetY = (size.height - sourceSize.height * scale) / 2f

        // Optimization: Use a simple array or list instead of associate (Map) to avoid allocations
        // We'll just fetch landmarks by type directly from the pose object
        
        fun getScaledOffset(landmarkType: Int): Offset? {
            val landmark = pose.getPoseLandmark(landmarkType) ?: return null
            return Offset(
                landmark.position.x * scale + offsetX,
                landmark.position.y * scale + offsetY
            )
        }

        // Draw connections
        connections.forEach { (startType, endType) ->
            val start = getScaledOffset(startType)
            val end = getScaledOffset(endType)
            if (start != null && end != null) {
                drawLine(
                    color = paintColor,
                    start = start,
                    end = end,
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Round
                )
            }
        }

        // Optimization: Use drawPoints for all landmark dots at once
        val points = landmarks.map { 
            Offset(it.position.x * scale + offsetX, it.position.y * scale + offsetY)
        }
        
        drawPoints(
            points = points,
            pointMode = PointMode.Points,
            color = dotColor,
            strokeWidth = 10f, // Joint size
            cap = StrokeCap.Round
        )
    }
}
