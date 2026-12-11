package com.ngalite.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.ngalite.app.ui.theme.LocalNgaColors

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

    fun checkCookies(url: String?) {
        if (captured || url == null) return
        val cm = CookieManager.getInstance()
        val raw = listOf(url, "https://bbs.nga.cn", "https://ngabbs.com", "https://nga.178.com")
            .mapNotNull { cm.getCookie(it) }
            .joinToString("; ")
        val uid = Regex("""ngaPassportUid=([^;]+)""").find(raw)?.groupValues?.getOrNull(1)
        val cid = Regex("""ngaPassportCid=([^;]+)""").find(raw)?.groupValues?.getOrNull(1)
        if (!uid.isNullOrBlank() && !cid.isNullOrBlank()) {
            captured = true
            onLoginSuccess(uid, cid)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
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
            TextButton(onClick = { manualMode = !manualMode }) {
                Text(
                    text = if (manualMode) "网页登录" else "手动 Cookie",
                    color = c.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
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
                    text = "在浏览器登录 bbs.nga.cn 后，从开发者工具复制 ngaPassportUid 与 ngaPassportCid 填入即可。",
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surfaceSubtle)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "使用官方网页登录页（天然兼容短信与滑块验证），登录成功后将自动捕获凭证返回。",
                    fontSize = 12.sp,
                    color = c.inkSecondary
                )
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                checkCookies(request?.url?.toString())
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                checkCookies(url)
                            }
                        }
                        loadUrl("$baseDomain/nuke.php?__lib=login&__act=account&login")
                    }
                }
            )
        }
    }
}
