package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.SwissHairlineDivider
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun PortalWebViewScreen(
    baseUrl: String,
    onSnapshotCaptured: (url: String, htmlOrJson: String, cookies: String) -> Unit,
    onClose: () -> Unit
) {
    val startUrl = "${baseUrl.trimEnd('/')}/authorize/login"
    var currentUrl by remember { mutableStateOf(startUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    fun captureCurrentPage() {
        val wv = webViewRef ?: return
        val activeUrl = wv.url ?: currentUrl
        val cookies = CookieManager.getInstance().getCookie(baseUrl) ?: ""
        wv.evaluateJavascript("(function(){ return document.documentElement.outerHTML; })();") { rawResult ->
            val unescapedHtml = runCatching {
                JSONObject("{\"html\":$rawResult}").getString("html")
            }.getOrDefault("")
            if (unescapedHtml.isNotBlank()) {
                onSnapshotCaptured(activeUrl, unescapedHtml, cookies)
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "ГИС «СОЛО» • ЕСИА",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = currentUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("webview_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { webViewRef?.reload() },
                            modifier = Modifier.testTag("webview_reload_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить страницу")
                        }
                    }
                )
                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                SwissHairlineDivider()
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SwissHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "После входа откройте «Дневник» или «Оценки» и нажмите:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                captureCurrentPage()
                                onClose()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("webview_capture_button")
                        ) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Загрузить")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            factory = { context ->
                CookieManager.getInstance().setAcceptCookie(true)
                WebView(context).apply {
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onJsonPayload(requestUrl: String, jsonBody: String) {
                                val cookies = CookieManager.getInstance().getCookie(baseUrl) ?: ""
                                mainHandler.post {
                                    onSnapshotCaptured(requestUrl, jsonBody, cookies)
                                }
                            }
                        },
                        "LenregBridge"
                    )

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (!url.isNullOrBlank()) {
                                currentUrl = url
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) {
                                currentUrl = url
                                val isPortalHost = url.contains("e-school.obr.lenreg.ru")
                                val isAuthPage = url.contains("/authorize") || url.contains("esia.gosuslugi.ru")
                                if (isPortalHost && !isAuthPage) {
                                    // Attach a read-only fetch/XHR JSON mirror for SPA endpoints
                                    view?.evaluateJavascript(
                                        """
                                        (function() {
                                            if (window.__lenregHooked) return;
                                            window.__lenregHooked = true;
                                            var origFetch = window.fetch;
                                            window.fetch = function() {
                                                return origFetch.apply(this, arguments).then(function(res) {
                                                    try {
                                                        var clone = res.clone();
                                                        clone.text().then(function(txt) {
                                                            if (txt && (txt.trim().startsWith('{') || txt.trim().startsWith('['))) {
                                                                LenregBridge.onJsonPayload(res.url || window.location.href, txt);
                                                            }
                                                        });
                                                    } catch(e) {}
                                                    return res;
                                                });
                                            };
                                            var origOpen = XMLHttpRequest.prototype.open;
                                            XMLHttpRequest.prototype.open = function(method, reqUrl) {
                                                this.__reqUrl = reqUrl;
                                                return origOpen.apply(this, arguments);
                                            };
                                            var origSend = XMLHttpRequest.prototype.send;
                                            XMLHttpRequest.prototype.send = function() {
                                                this.addEventListener('load', function() {
                                                    try {
                                                        var txt = this.responseText;
                                                        if (txt && (txt.trim().startsWith('{') || txt.trim().startsWith('['))) {
                                                            LenregBridge.onJsonPayload(this.__reqUrl || window.location.href, txt);
                                                        }
                                                    } catch(e) {}
                                                });
                                                return origSend.apply(this, arguments);
                                            };
                                        })();
                                        """.trimIndent(),
                                        null
                                    )

                                    // Wait 1100ms for SPA hydration before capturing DOM
                                    mainHandler.postDelayed({
                                        val cookies = CookieManager.getInstance().getCookie(baseUrl) ?: ""
                                        view?.evaluateJavascript(
                                            "(function(){ return document.documentElement.outerHTML; })();"
                                        ) { raw ->
                                            val html = runCatching {
                                                JSONObject("{\"html\":$raw}").getString("html")
                                            }.getOrDefault("")
                                            if (html.isNotBlank()) {
                                                onSnapshotCaptured(url, html, cookies)
                                            }
                                        }
                                    }, 1100L)
                                }
                            }
                        }
                    }

                    loadUrl(startUrl)
                    webViewRef = this
                }
            }
        )
    }
}
