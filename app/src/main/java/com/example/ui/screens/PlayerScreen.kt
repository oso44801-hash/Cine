package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.CatalogItem
import com.example.data.WatchMode
import com.example.data.isSafeHttpUrl

data class ActivePlayback(
    val item: CatalogItem,
    val url: String,
    val mode: WatchMode,
    val titleOverride: String? = null
)

fun openExternalUrl(context: Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (!isSafeHttpUrl(trimmed)) return false
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

@Composable
fun InAppPlayerScreen(
    playback: ActivePlayback,
    onClose: (progressPercent: Int?) -> Unit
) {
    val context = LocalContext.current
    var trackedProgress by remember { mutableIntStateOf(-1) }
    var isLoading by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val handleExit = {
        onClose(trackedProgress.takeIf { it in 1..100 })
    }

    BackHandler(onBack = handleExit)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("in_app_player_screen")
    ) {
        // Player top control bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xDD0A0D10))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = handleExit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("player_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playback.titleOverride ?: playback.item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = playback.item.sourceHost.ifBlank { playback.mode.label },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            TextButton(
                onClick = { openExternalUrl(context, playback.url) },
                modifier = Modifier.testTag("player_open_external_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.action_open_external),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Video or Embedded Web surface
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
        ) {
            if (!isSafeHttpUrl(playback.url)) {
                PlayerErrorCard(
                    message = "El enlace configurado no es una URL válida (debe empezar por https://).",
                    onOpenExternal = null,
                    onClose = handleExit
                )
            } else if (playback.url.startsWith("http://", ignoreCase = true)) {
                PlayerErrorCard(
                    message = "Por seguridad Android bloquea vídeo HTTP sin cifrar dentro de la app. Usa HTTPS o ábrelo en un reproductor externo.",
                    onOpenExternal = { openExternalUrl(context, playback.url) },
                    onClose = handleExit
                )
            } else if (playback.mode == WatchMode.STREAM) {
                NativeStreamPlayer(
                    url = playback.url,
                    onReady = { isLoading = false },
                    onProgressCaptured = { pct -> trackedProgress = pct },
                    onError = { msg ->
                        isLoading = false
                        playbackError = msg
                    }
                )
            } else {
                EmbeddedWebPlayer(
                    url = playback.url,
                    onLoaded = { isLoading = false },
                    onError = { msg ->
                        isLoading = false
                        playbackError = msg
                    }
                )
            }

            if (isLoading && playbackError == null && playback.url.startsWith("https://", ignoreCase = true)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Conectando con el flujo de streaming...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            playbackError?.let { errorMsg ->
                PlayerErrorCard(
                    message = errorMsg,
                    onOpenExternal = { openExternalUrl(context, playback.url) },
                    onClose = handleExit
                )
            }
        }
    }
}

@Composable
private fun NativeStreamPlayer(
    url: String,
    onReady: () -> Unit,
    onProgressCaptured: (Int) -> Unit,
    onError: (String) -> Unit
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            videoViewRef?.let { vv ->
                val dur = vv.duration
                val pos = vv.currentPosition
                if (dur > 0 && pos > 0) {
                    onProgressCaptured(((pos.toDouble() / dur.toDouble()) * 100.0).toInt().coerceIn(1, 100))
                }
                vv.stopPlayback()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(Uri.parse(url))
                setOnPreparedListener { mp ->
                    onReady()
                    mp.start()
                }
                setOnCompletionListener {
                    onProgressCaptured(100)
                }
                setOnErrorListener { _, _, _ ->
                    onError("Este formato o enlace requiere un reproductor externo o modo «Embebido (Web)».")
                    true
                }
                videoViewRef = this
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedWebPlayer(
    url: String,
    onLoaded: () -> Unit,
    onError: (String) -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val target = request?.url?.toString().orEmpty()
                        return !target.startsWith("https://", ignoreCase = true)
                    }

                    override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                        onLoaded()
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        errorCode: Int,
                        description: String?,
                        failingUrl: String?
                    ) {
                        if (failingUrl == url) {
                            onError("No se pudo cargar el reproductor web. Prueba a abrirlo en tu navegador o reproductor externo.")
                        }
                    }
                }
                loadUrl(url)
                webViewRef = this
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun PlayerErrorCard(
    message: String,
    onOpenExternal: (() -> Unit)?,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (onOpenExternal != null) {
                Button(
                    onClick = onOpenExternal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir en reproductor externo")
                }
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}
