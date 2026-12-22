package com.example.ads

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

private const val TAG = "BannerAdSlot"
private const val BANNER_BASE_URL = "https://bauval.org/"
private const val BANNER_KEY = "7b5e0ce01956d9ce0f75b888167303f2"
private const val BANNER_SCRIPT_URL = "https://bauval.org/22/7b5e0ce01956d9ce0f75b888167303f2"
const val SPONSORED_AD_DURATION_SECONDS = 5

private val BANNER_HTML = """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
      <style>
        html, body {
          margin: 0;
          padding: 0;
          width: 320px;
          height: 50px;
          overflow: hidden;
          background: transparent;
          display: flex;
          align-items: center;
          justify-content: center;
        }
      </style>
    </head>
    <body>
      <script>
        atOptions = {
          'key' : '$BANNER_KEY',
          'format' : 'iframe',
          'height' : 50,
          'width' : 320,
          'params' : {}
        };
      </script>
      <script data-cfasync="false" src="$BANNER_SCRIPT_URL"></script>
    </body>
    </html>
""".trimIndent()

/**
 * Sandboxed 320x50 HTML banner ad slot for Daily Check-In and Rewards screens.
 *
 * Security hardening:
 * - No `@JavascriptInterface` bridge exposed to ad scripts.
 * - File, content, geolocation, DOM storage, and mixed HTTP content access disabled.
 * - Tapped HTTPS destination URLs open in the external browser instead of navigating inside the app.
 */
@Composable
fun BannerAdSlot(
    modifier: Modifier = Modifier,
    tag: String = "banner_ad_slot",
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Ad",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SandboxedBauvalBannerBox()
        }
    }
}

/**
 * Modal sponsored ad dialog used on Spin Wheel, Scratch Card, and Super Offer flows.
 *
 * Shows the configured 320x50 banner ad inside a sandboxed WebView with a countdown timer.
 * Completing the countdown unlocks the claim button; closing early invokes [onDismissedEarly].
 */
@Composable
fun SponsoredAdDialog(
    title: String,
    rewardLabel: String,
    durationSeconds: Int = SPONSORED_AD_DURATION_SECONDS,
    onCompleted: () -> Unit,
    onDismissedEarly: () -> Unit,
) {
    var secondsLeft by remember(durationSeconds) { mutableIntStateOf(durationSeconds.coerceAtLeast(1)) }
    val isReady = secondsLeft <= 0
    val progress = ((durationSeconds - secondsLeft).toFloat() / durationSeconds.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    LaunchedEffect(durationSeconds) {
        secondsLeft = durationSeconds.coerceAtLeast(1)
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    Dialog(
        onDismissRequest = {
            if (isReady) onCompleted() else onDismissedEarly()
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("sponsored_ad_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (isReady) {
                        "Ad complete! Tap below to claim $rewardLabel."
                    } else {
                        "Please wait ${secondsLeft}s to unlock $rewardLabel."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.small),
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Sponsored Ad",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SandboxedBauvalBannerBox()
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onCompleted,
                    enabled = isReady,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sponsored_ad_claim_button"),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = if (isReady) "Continue & Claim ($rewardLabel)" else "Please wait ${secondsLeft}s…",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (!isReady) {
                    TextButton(
                        onClick = onDismissedEarly,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sponsored_ad_close_early_button"),
                    ) {
                        Text(
                            text = "Close Ad (Cancel Reward)",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedBauvalBannerBox() {
    val context = LocalContext.current

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                setGeolocationEnabled(false)
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                useWideViewPort = false
                loadWithOverviewMode = false
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return true
                    val scheme = uri.scheme?.lowercase()
                    if (scheme == "https" && !uri.host.isNullOrBlank()) {
                        if (request.isForMainFrame) {
                            openExternalHttps(context, uri)
                            return true
                        }
                        return false
                    }
                    return true
                }
            }

            loadDataWithBaseURL(
                BANNER_BASE_URL,
                BANNER_HTML,
                "text/html",
                "UTF-8",
                null,
            )
        }
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.clearHistory()
                webView.destroy()
            }
        }
    }

    Box(
        modifier = Modifier
            .width(320.dp)
            .height(50.dp),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier
                .width(320.dp)
                .height(50.dp),
        )
    }
}

private fun openExternalHttps(context: Context, uri: Uri) {
    if (uri.scheme?.lowercase() != "https" || uri.host.isNullOrBlank()) return
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Log.w(TAG, "No browser app available to open banner link.")
    } catch (e: Exception) {
        Log.w(TAG, "Could not open banner link: ${e.javaClass.simpleName}")
    }
}
