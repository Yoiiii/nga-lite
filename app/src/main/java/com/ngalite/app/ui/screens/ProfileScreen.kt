package com.ngalite.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ngalite.app.BuildConfig
import com.ngalite.app.ui.NgaUiState
import com.ngalite.app.ui.theme.LocalNgaColors
import com.ngalite.app.ui.theme.NgaStyleMode

@Composable
fun ProfileScreen(
    state: NgaUiState,
    onOpenLogin: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onCheckIn: () -> Unit,
    onOpenFavorites: () -> Unit,
    onSelectStyle: (NgaStyleMode) -> Unit,
    onToggleDomain: () -> Unit,
    onAddBlockWord: (String) -> Unit,
    onRemoveBlockWord: (String) -> Unit
) {
    val c = LocalNgaColors.current
    var showAccountsDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showStyleDialog by remember { mutableStateOf(false) }
    var newBlockWord by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 110.dp)
    ) {
        Text(
            text = "我",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            color = c.ink,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )

        // Account Hero (Minimal Editorial)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            val acc = state.activeAccount
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.pillActiveBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = acc?.username?.take(1) ?: "N",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.pillActiveInk
                    )
                    if (!acc?.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = acc?.avatarUrl,
                            contentDescription = acc?.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = acc?.username ?: "未登录（游客浏览）",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.ink
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (acc != null) "UID ${acc.uid} · 威望 ${acc.rvrc}" else "点击右侧登录以发帖、签到与收藏",
                        fontSize = 12.sp,
                        color = c.inkTertiary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (acc == null) c.pillActiveBg else c.surface)
                        .border(1.dp, if (acc == null) c.pillActiveBg else c.hairlineStrong, RoundedCornerShape(999.dp))
                        .clickable { if (acc == null) onOpenLogin() else onCheckIn() }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = when {
                            acc == null -> "登录"
                            state.checkedInToday -> "已签到"
                            else -> "签到"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (acc == null) c.pillActiveInk else c.ink
                    )
                }
            }

            if (acc != null) {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProfileMetric("发帖数", acc.reputation)
                    ProfileMetric("货币", acc.moneyText)
                    ProfileMetric("威望", acc.rvrc)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = c.hairline)

        // Settings rows
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            SettingRow("阅读风格", state.styleMode.label) { showStyleDialog = true }
            SettingRow("我的收藏", "云端同步") { onOpenFavorites() }
            SettingRow("多账号管理", "${state.accounts.size} 个账号") { showAccountsDialog = true }
            SettingRow("关键词屏蔽", "${state.blockKeywords.size} 条生效") { showBlockDialog = true }
            SettingRow("网络线路", state.baseDomain.removePrefix("https://")) { onToggleDomain() }
            SettingRow("版本信息", "NGA 轻阅 v${BuildConfig.VERSION_NAME}") { }
        }
    }

    if (showStyleDialog) {
        AlertDialog(
            onDismissRequest = { showStyleDialog = false },
            title = { Text("选择极简阅读风格", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NgaStyleMode.entries.forEach { mode ->
                        val active = mode == state.styleMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) c.accentSoft else c.surfaceSubtle)
                                .clickable {
                                    onSelectStyle(mode)
                                    showStyleDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(mode.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                                Text(mode.subtitle, fontSize = 12.sp, color = c.inkSecondary)
                            }
                            if (active) {
                                Text("当前", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.accent)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStyleDialog = false }) { Text("关闭") }
            }
        )
    }

    if (showAccountsDialog) {
        AlertDialog(
            onDismissRequest = { showAccountsDialog = false },
            title = { Text("多账号管理", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.accounts.isEmpty()) {
                        Text("尚未登录任何账号", fontSize = 13.sp, color = c.inkSecondary)
                    } else {
                        state.accounts.forEach { acc ->
                            val isCurrent = acc.uid == state.activeAccount?.uid
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) c.accentSoft else c.surfaceSubtle)
                                    .clickable {
                                        onSwitchAccount(acc.uid)
                                        showAccountsDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(acc.username, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text("UID ${acc.uid}", fontSize = 11.5.sp, color = c.inkSecondary)
                                }
                                TextButton(onClick = { onRemoveAccount(acc.uid) }) {
                                    Text("移除", color = c.danger, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAccountsDialog = false
                    onOpenLogin()
                }) { Text("添加新账号", color = c.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAccountsDialog = false }) { Text("关闭") }
            }
        )
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("本地关键词屏蔽", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newBlockWord,
                        onValueChange = { newBlockWord = it },
                        label = { Text("新增屏蔽词") },
                        singleLine = true
                    )
                    if (state.blockKeywords.isEmpty()) {
                        Text("暂无屏蔽词，添加后会自动隐藏包含该词的主题。", fontSize = 12.sp, color = c.inkSecondary)
                    } else {
                        state.blockKeywords.forEach { kw ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(kw, fontSize = 13.5.sp, color = c.ink)
                                TextButton(onClick = { onRemoveBlockWord(kw) }) {
                                    Text("删除", color = c.danger, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newBlockWord.isNotBlank()) {
                        onAddBlockWord(newBlockWord)
                        newBlockWord = ""
                    }
                }) { Text("添加", color = c.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text("完成") }
            }
        )
    }
}

@Composable
private fun ProfileMetric(label: String, value: String) {
    val c = LocalNgaColors.current
    Column {
        Text(label, fontSize = 11.5.sp, color = c.inkTertiary)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = c.ink)
    }
}

@Composable
private fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    val c = LocalNgaColors.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = c.ink)
            Text(value, fontSize = 13.sp, color = c.inkTertiary)
        }
        HorizontalDivider(color = c.hairline, thickness = 0.6.dp)
    }
}
