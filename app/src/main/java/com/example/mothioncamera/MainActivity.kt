package com.example.mothioncamera

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mothioncamera.camera.CameraPreview
import com.example.mothioncamera.camera.CameraViewModel
import com.example.mothioncamera.camera.DisplayMode
import com.example.mothioncamera.camera.SkeletonOverlay
import com.example.mothioncamera.ui.theme.MothionCameraTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.rememberMultiplePermissionsState

class MainActivity : ComponentActivity() {
    private val viewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MothionCameraTheme {
                MainScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MainScreen(viewModel: CameraViewModel) {
    val permissionsToRequest = mutableListOf(
        Manifest.permission.CAMERA
    ).apply {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    val permissionState = rememberMultiplePermissionsState(
        permissions = permissionsToRequest
    )

    val displayMode by viewModel.displayMode.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = if (displayMode == DisplayMode.SKELETON_ONLY) Color.Black else MaterialTheme.colorScheme.background
        ) {
            if (permissionState.allPermissionsGranted) {
                CameraScreen(viewModel)
            } else {
                PermissionRequestContent(permissionState)
            }
        }
    }
}

@Composable
fun CameraScreen(viewModel: CameraViewModel) {
    val isArmed by viewModel.isArmed.collectAsState()
    val displayMode by viewModel.displayMode.collectAsState()

    val statusBarsPadding = WindowInsets.statusBars.asPaddingValues()
    val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues()

    val statusColor by animateColorAsState(
        targetValue = if (!isArmed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
        label = "statusColor"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Viewfinder
        CameraPreview(
            modifier = Modifier.fillMaxSize(),
            displayMode = displayMode,
            onPoseDetected = { p, size ->
                viewModel.setDetectedPose(p, size)
            }
        )

        // Optimized: Only SkeletonOverlay recomposes on pose updates
        SkeletonContainer(viewModel)

        // Overlay UI
        Box(modifier = Modifier.fillMaxSize()) {
            // Top Status Bar Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(statusBarsPadding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 8.dp
                ) {
                    Text(
                        text = when {
                            !isArmed -> "ANALYSIS STOPPED"
                            displayMode == DisplayMode.VIDEO_WITH_SKELETON -> "SKELETON OVERLAY"
                            else -> "SKELETON ONLY"
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            // Mode Toggle (Top Right)
            IconButton(
                onClick = {
                    val nextMode = if (displayMode == DisplayMode.VIDEO_WITH_SKELETON) 
                        DisplayMode.SKELETON_ONLY else DisplayMode.VIDEO_WITH_SKELETON
                    viewModel.setDisplayMode(nextMode)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(statusBarsPadding)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = if (displayMode == DisplayMode.VIDEO_WITH_SKELETON) 
                        Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = "Toggle Video",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Central Icon (Placeholder when no pose)
            val pose by viewModel.detectedPose.collectAsState()
            if (isArmed && pose == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessibilityNew,
                        contentDescription = null,
                        modifier = Modifier.size(120.dp).alpha(0.2f),
                        tint = statusColor
                    )
                }
            }

            // Bottom Control Area
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                        )
                    )
                    .padding(navigationBarsPadding)
                    .padding(bottom = 24.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LargeFloatingActionButton(
                    onClick = { viewModel.toggleArmed() },
                    containerColor = if (isArmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isArmed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = CircleShape,
                    modifier = Modifier.size(80.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = if (isArmed) "Stop Analysis" else "Start Analysis",
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isArmed) "STOP ANALYSIS" else "START POSE ANALYSIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun SkeletonContainer(viewModel: CameraViewModel) {
    val pose by viewModel.detectedPose.collectAsState()
    val sourceSize by viewModel.sourceSize.collectAsState()
    SkeletonOverlay(
        pose = pose,
        sourceSize = sourceSize,
        modifier = Modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionRequestContent(permissionState: MultiplePermissionsState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Camera Access Required",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "To analyze body movements and show the skeleton, we need access to your camera.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = { permissionState.launchMultiplePermissionRequest() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                "Grant Access",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Preview(showBackground = true, device = "spec:width=411dp,height=891dp,navigation=buttons")
@Composable
fun CameraScreenPreview() {
    MothionCameraTheme {
        PermissionRequestContent(
            permissionState = object : MultiplePermissionsState {
                override val allPermissionsGranted: Boolean = false
                override val permissions: List<PermissionState> = emptyList()
                override val revokedPermissions: List<PermissionState> = emptyList()
                override val shouldShowRationale: Boolean = false
                override fun launchMultiplePermissionRequest() {}
            }
        )
    }
}
