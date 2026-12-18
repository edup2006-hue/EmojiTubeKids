package com.emojitube.kids.ui

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emojitube.kids.VideoItem

/** User-agent "de navegador" (sem o marcador de WebView) — usado no player e no login. */
object Browser {
    fun userAgent(ctx: Context): String =
        WebSettings.getDefaultUserAgent(ctx)
            .replace("; wv", "")
            .replace("Version/4.0 ", "")
}

@Composable
fun PlayerScreen(video: VideoItem, compat: Boolean, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val webView = remember(video.id) { buildPlayerWebView(ctx, video.id, compat) }

    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webView.onPause()
                Lifecycle.Event.ON_RESUME -> webView.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        FilledIconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(52.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", modifier = Modifier.size(30.dp))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun buildPlayerWebView(ctx: Context, id: String, compat: Boolean): WebView {
    val wv = WebView(ctx)
    wv.setBackgroundColor(android.graphics.Color.BLACK)
    wv.keepScreenOn = true
    wv.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)

    val s = wv.settings
    s.javaScriptEnabled = true
    s.domStorageEnabled = true
    s.mediaPlaybackRequiresUserGesture = false
    s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
    s.useWideViewPort = true
    s.loadWithOverviewMode = true
    s.userAgentString = Browser.userAgent(ctx)

    val cookies = CookieManager.getInstance()
    cookies.setAcceptCookie(true)
    cookies.setAcceptThirdPartyCookies(wv, true)

    wv.webChromeClient = WebChromeClient()
    wv.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            return !isAllowed(request?.url, compat)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            view?.let { injectUnmuteJs(it) }
        }
    }

    if (compat) {
        wv.loadUrl("https://m.youtube.com/watch?v=$id")
    } else {
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
              html, body { margin: 0; padding: 0; width: 100%; height: 100%; background-color: #000; overflow: hidden; }
              iframe { width: 100%; height: 100%; border: 0; }
            </style>
            </head>
            <body>
            <iframe id="player"
              src="https://www.youtube-nocookie.com/embed/$id?autoplay=1&mute=0&playsinline=1&enablejsapi=1&rel=0&controls=1&modestbranding=1&hl=pt-BR"
              allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
              allowfullscreen>
            </iframe>
            <script>
              function unmute() {
                try {
                  var iframe = document.getElementById('player');
                  if (iframe && iframe.contentWindow) {
                    iframe.contentWindow.postMessage('{"event":"command","func":"unMute","args":""}', '*');
                    iframe.contentWindow.postMessage('{"event":"command","func":"setVolume","args":[100]}', '*');
                    iframe.contentWindow.postMessage('{"event":"command","func":"playVideo","args":""}', '*');
                  }
                  var vids = document.getElementsByTagName('video');
                  for (var i = 0; i < vids.length; i++) {
                    vids[i].muted = false;
                    vids[i].volume = 1.0;
                  }
                } catch(e) {}
              }
              window.addEventListener('load', function() {
                setTimeout(unmute, 300);
                setTimeout(unmute, 1000);
                setTimeout(unmute, 2000);
              });
            </script>
            </body>
            </html>
        """.trimIndent()
        wv.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
    }
    return wv
}

private fun injectUnmuteJs(wv: WebView) {
    val js = """
        (function() {
            function doUnmute() {
                try {
                    var vids = document.getElementsByTagName('video');
                    for (var i = 0; i < vids.length; i++) {
                        vids[i].muted = false;
                        vids[i].volume = 1.0;
                        if (vids[i].paused) {
                            vids[i].play().catch(function(e){});
                        }
                    }
                    var iframe = document.getElementById('player');
                    if (iframe && iframe.contentWindow) {
                        iframe.contentWindow.postMessage('{"event":"command","func":"unMute","args":""}', '*');
                        iframe.contentWindow.postMessage('{"event":"command","func":"setVolume","args":[100]}', '*');
                        iframe.contentWindow.postMessage('{"event":"command","func":"playVideo","args":""}', '*');
                    }
                    var unmuteBtn = document.querySelector('.ytp-unmute-button, .ytp-unmute, button[aria-label*="unmute"], button[aria-label*="desmutar"], button[aria-label*="som"]');
                    if (unmuteBtn) { unmuteBtn.click(); }
                } catch(e) {}
            }
            doUnmute();
            setTimeout(doUnmute, 500);
            setTimeout(doUnmute, 1200);
            setTimeout(doUnmute, 2500);
        })();
    """.trimIndent()
    wv.evaluateJavascript(js, null)
}

private fun isAllowed(uri: Uri?, compat: Boolean): Boolean {
    // Nunca deixa abrir o app do YouTube (intent://, vnd.youtube:, market:, etc.):
    // só navegação http/https dentro da própria WebView do app.
    val scheme = uri?.scheme ?: return false
    if (scheme != "https" && scheme != "http") return false
    val host = uri.host ?: return false
    val path = uri.path ?: ""
    val isYouTube = host == "youtube.com" || host.endsWith(".youtube.com") ||
        host.endsWith("youtube-nocookie.com")
    if (isYouTube) return compat || path.startsWith("/embed") || uri.toString().startsWith("https://www.youtube.com")
    return host == "google.com" || host.endsWith(".google.com") ||
        host.endsWith("gstatic.com") || host.endsWith("googlevideo.com")
}
