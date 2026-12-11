package com.ngalite.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ngalite.app.ui.theme.LocalNgaColors

private const val MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

private val LOGIN_URLS = listOf(
    "bbs.nga.cn" to "https://bbs.nga.cn/nuke.php?__lib=login&__act=account&login",
    "ngabbs.com" to "https://ngabbs.com/nuke.php?__lib=login&__act=account&login",
    "nga.178.com" to "https://nga.178.com/nuke.php?__lib=login&__act=account&login"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginWebViewScreen(
    baseDomain: String,
    onBack: () -> Unit,
    onLoginSuccess: (uid: String, cid: String) -> Unit
) {
    val c = LocalNgaColors.current
    var manualMode by remember { mutableStateOf(false) }
    var uidInput by remember { mutableStateOf("") }
    var cidInput by remember { mutableStateOf("") }
    var captured by remember { mutableStateOf(false) }

    val initialIdx = remember(baseDomain) {
        LOGIN_URLS.indexOfFirst { baseDomain.contains(it.first) }.coerceAtLeast(0)
    }
    var selectedDomainIdx by remember { mutableIntStateOf(initialIdx) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun checkCookies(url: String?, forceReport: Boolean = false): Boolean {
        if (captured) return true
        val cm = CookieManager.getInstance()
        cm.flush()
        val raw = listOfNotNull(
            url,
            "https://bbs.nga.cn",
            "https://ngabbs.com",
            "https://nga.178.com",
            "https://account.178.com"
        ).mapNotNull { cm.getCookie(it) }.joinToString("; ")

        val uid = Regex("""ngaPassportUid=([^;]+)""").find(raw)?.groupValues?.getOrNull(1)
        val cid = Regex("""ngaPassportCid=([^;]+)""").find(raw)?.groupValues?.getOrNull(1)
        if (!uid.isNullOrBlank() && !cid.isNullOrBlank()) {
            captured = true
            onLoginSuccess(uid, cid)
            return true
        }
        if (forceReport) {
            loadError = "暂未检测到登录凭证，请先在网页中完成登录后再点击同步。"
        }
        return false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = c.ink)
                }
                Text(
                    text = "登录 NGA 账号",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!manualMode) {
                    IconButton(onClick = {
                        loadError = null
                        webViewRef?.reload()
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = c.ink)
                    }
                }
                TextButton(onClick = { manualMode = !manualMode }) {
                    Text(
                        text = if (manualMode) "网页登录" else "手动 Cookie",
                        color = c.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        HorizontalDivider(color = c.hairline)

        if (manualMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "手动导入 Cookie（适合高级用户或多开）",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink
                )
                Text(
                    text = "在浏览器登录 bbs.nga.cn 后，复制 ngaPassportUid 与 ngaPassportCid 填入即可。",
                    fontSize = 12.5.sp,
                    color = c.inkSecondary,
                    lineHeight = 18.sp
                )
                OutlinedTextField(
                    value = uidInput,
                    onValueChange = { uidInput = it },
                    label = { Text("ngaPassportUid") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cidInput,
                    onValueChange = { cidInput = it },
                    label = { Text("ngaPassportCid") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onLoginSuccess(uidInput, cidInput) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.pillActiveBg,
                        contentColor = c.pillActiveInk
                    )
                ) {
                    Text("确认导入并登录", fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            // Domain switcher + Sync cookie helper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceSubtle)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LOGIN_URLS.forEachIndexed { idx, (label, url) ->
                        val active = idx == selectedDomainIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) c.pillActiveBg else c.surface)
                                .clickable {
                                    selectedDomainIdx = idx
                                    loadError = null
                                    webViewRef?.loadUrl(url)
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) c.pillActiveInk else c.inkSecondary
                            )
                        }
                    }
                }
                Text(
                    text = "同步凭证",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accent,
                    modifier = Modifier
                        .clickable { checkCookies(webViewRef?.url, forceReport = true) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = c.accent,
                    trackColor = c.hairline
                )
            }

            if (loadError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.accentSoft)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = loadError.orEmpty(),
                        fontSize = 12.sp,
                        color = c.accent
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            val cm = CookieManager.getInstance()
                            cm.setAcceptCookie(true)
                            cm.setAcceptThirdPartyCookies(this, true)

                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.userAgentString = MOBILE_CHROME_UA

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    loadError = null
                                    checkCookies(url)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return false
                                    checkCookies(url)
                                    return !(url.startsWith("http://") || url.startsWith("https://"))
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    checkCookies(url)
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        loadError = "页面加载失败（${error?.description ?: "网络异常"}），可尝试切换上方域名线路。"
                                    }
                                }

                                @SuppressLint("WebViewClientOnReceivedSslError")
                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    handler?.proceed()
                                }
                            }

                            webViewRef = this
                            loadUrl(LOGIN_URLS[selectedDomainIdx].second)
                        }
                    }
                )
            }
        }
    }
}
