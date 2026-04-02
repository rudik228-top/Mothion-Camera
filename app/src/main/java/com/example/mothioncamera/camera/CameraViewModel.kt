package com.example.mothioncamera.camera

import android.util.Size
import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.pose.Pose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DisplayMode {
    VIDEO_WITH_SKELETON,
    SKELETON_ONLY
}

class CameraViewModel : ViewModel() {
    private val _isArmed = MutableStateFlow(false)
    val isArmed: StateFlow<Boolean> = _isArmed.asStateFlow()

    private val _displayMode = MutableStateFlow(DisplayMode.VIDEO_WITH_SKELETON)
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    private val _detectedPose = MutableStateFlow<Pose?>(null)
    val detectedPose: StateFlow<Pose?> = _detectedPose.asStateFlow()

    private val _sourceSize = MutableStateFlow<Size?>(null)
    val sourceSize: StateFlow<Size?> = _sourceSize.asStateFlow()

    fun toggleArmed() {
        _isArmed.value = !_isArmed.value
        if (!_isArmed.value) {
            _detectedPose.value = null
        }
    }

    fun setDisplayMode(mode: DisplayMode) {
        _displayMode.value = mode
    }

    fun setDetectedPose(pose: Pose, size: Size) {
        if (_isArmed.value) {
            _detectedPose.value = pose
            _sourceSize.value = size
        }
    }
}
