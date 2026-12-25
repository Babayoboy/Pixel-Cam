package dev.joshi.pixelcam

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import dev.joshi.pixelcam.ui.PixelCamScreen
import dev.joshi.pixelcam.ui.components.CrtScanlines
import dev.joshi.pixelcam.ui.components.PixelBox
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette
import dev.joshi.pixelcam.ui.theme.PixelCamSettings
import dev.joshi.pixelcam.ui.theme.PixelCamTheme
import dev.joshi.pixelcam.ui.theme.PixelSettingsStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            var settings by remember { mutableStateOf(PixelSettingsStore.load(context)) }

            PixelCamTheme(settings = settings) {
                val palette = LocalPixelPalette.current
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = palette.isLight
                        controller.isAppearanceLightNavigationBars = palette.isLight
                    }
                }

                CameraPermissionWrapper(
                    settings = settings,
                    onSettingsChanged = { updated ->
                        settings = updated
                        PixelSettingsStore.save(context, updated)
                    }
                )
            }
        }
    }
}

@Composable
fun CameraPermissionWrapper(
    settings: PixelCamSettings,
    onSettingsChanged: (PixelCamSettings) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalPixelPalette.current
    val permissionsToRequest = remember {
        if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.P) {
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        } else {
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO
            )
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasCameraPermission = permissions[Manifest.permission.CAMERA] == true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(permissionsToRequest)
        }
    }

    if (hasCameraPermission) {
        PixelCamScreen(
            settings = settings,
            onSettingsChanged = onSettingsChanged
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                PixelBox {
                    Text(
                        text = "PIXEL-CAM v1.0",
                        color = palette.fg,
                        fontSize = 18.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "CAMERA PERMISSION REQUIRED TO RUN VIEWFINDER",
                    color = palette.fg,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(24.dp))

                PixelBox(
                    onClick = {
                        launcher.launch(permissionsToRequest)
                    }
                ) {
                    Text(
                        text = "[ GRANT CAMERA PERMISSION ]",
                        color = palette.fg,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            CrtScanlines(
                lineSpacingDp = 3f,
                lineColor = palette.scanline
            )
        }
    }
}
