// Asegúrate de importar estas librerías de Media3
package campalans.m8.cameraappjc
import android.Manifest
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CameraScreen()
        }
    }
}

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var capturedVideoUri by remember { mutableStateOf<Uri?>(null) }

    // 1. Estado para controlar si los permisos fueron concedidos
    var hasPermissions by remember { mutableStateOf(false) }

    // 2. Launcher para solicitar los permisos
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
        // Nota: En Android 13+ READ_EXTERNAL_STORAGE no se usa, se usan permisos de fotos/video específicos
        hasPermissions = cameraGranted
    }

    // 3. Solicitar permisos al iniciar
    androidx.compose.runtime.LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO // Recomendado si grabas video
            )
        )
    }

    // Launcher para capturar VIDEO
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        if (success) {
            capturedVideoUri = videoUri
        }
    }

    // Tu función para crear el archivo (se mantiene igual)
    fun createVideoFile(): Uri {
        val videoFile = File(
            context.getExternalFilesDir(null),
            "VictorCarus_${System.currentTimeMillis()}.mp4" // Usamos millis para evitar líos con caracteres especiales
        )
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            videoFile
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Grabadora de Video",
            style = MaterialTheme.typography.headlineMedium
        )

        Button(
            onClick = {
                if (hasPermissions) {
                    val uri = createVideoFile()
                    videoUri = uri
                    cameraLauncher.launch(uri)
                } else {
                    // Opcional: Volver a pedir si no los tiene
                    permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (hasPermissions) "Grabar Video" else "Conceder Permisos")
        }

        // Mostrar el VIDEO capturado
        capturedVideoUri?.let { uri ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                // LLAMADA AL REPRODUCTOR
                VideoPlayer(uri)
            }
        } ?: run {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("El video aparecerá aquí")
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(uri: Uri) {
    val context = LocalContext.current

    // Inicializamos ExoPlayer
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    // Importante: Liberar el reproductor cuando se destruye el Composable
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    // La vista que renderiza el video
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true // Muestra pausa, play, barra de tiempo
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
}