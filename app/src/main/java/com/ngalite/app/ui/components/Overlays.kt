package com.ngalite.app.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ngalite.app.ui.ComposeRequest
import com.ngalite.app.ui.NgaUiState
import com.ngalite.app.ui.screens.ThreadRowItem
import com.ngalite.app.ui.theme.LocalNgaColors

@Composable
fun ComposeOverlay(
    request: ComposeRequest,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (subject: String, content: String, anonymous: Boolean, imageUri: Uri?) -> Unit
) {
    val c = LocalNgaColors.current
    var subject by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var anonymous by remember { mutableStateOf(false) }
    var pickedImage by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> pickedImage = uri }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(c.bg)
                .clickable(enabled = false) {}
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (request.action) {
                        "new" -> "发表新主题"
                        "quote" -> request.quoteHeader.ifBlank { "引用回复" }
                        else -> "回复主题"
                    },
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
                Button(
                    onClick = { onSubmit(subject, content, anonymous, pickedImage) },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.pillActiveBg,
                        contentColor = c.pillActiveInk
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = c.pillActiveInk, modifier = Modifier.size(16.dp))
                    } else {
                        Text("发布", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (request.action == "new") {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    placeholder = { Text("输入标题（例如 [讨论] ...）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("输入正文内容，支持 NGA BBCode 标签…") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            // Quick BBCode + Image Picker + Anonymous
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BbToolChip("加粗") { content += "[b][/b]" }
                BbToolChip("折叠") { content += "[collapse=点击展开][/collapse]" }
                BbToolChip(if (pickedImage == null) "插图" else "已选1图") {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                Spacer(Modifier.weight(1f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { anonymous = !anonymous }
                ) {
                    Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
                    Text("匿名", fontSize = 12.5.sp, color = c.inkSecondary)
                }
            }
        }
    }
}

@Composable
private fun BbToolChip(label: String, onClick: () -> Unit) {
    val c = LocalNgaColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.surfaceSubtle)
            .border(0.7.dp, c.hairlineStrong, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.inkSecondary)
    }
}

@Composable
fun SearchOverlay(
    state: NgaUiState,
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenThread: (Long) -> Unit
) {
    val c = LocalNgaColors.current
    var query by remember { mutableStateOf("") }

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
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = c.ink)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("在「${state.activeBoardName}」中搜索主题…", fontSize = 13.5.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { onSearch(query) }) {
                Text("搜索", color = c.accent, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = c.hairline)

        when {
            state.isSearching -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp)
                }
            }
            state.searchError != null -> {
                Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(state.searchError, fontSize = 13.5.sp, color = c.inkSecondary)
                }
            }
            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.searchResults, key = { it.tid }) { thread ->
                        ThreadRowItem(
                            thread = thread,
                            onClick = {
                                onDismiss()
                                onOpenThread(thread.tid)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesOverlay(
    state: NgaUiState,
    onBack: () -> Unit,
    onOpenThread: (Long) -> Unit
) {
    val c = LocalNgaColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = c.ink)
            }
            Text("我的收藏", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        }
        HorizontalDivider(color = c.hairline)

        if (state.isFavLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp)
            }
        } else if (state.favoriteThreads.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无收藏主题", fontSize = 13.5.sp, color = c.inkTertiary)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.favoriteThreads, key = { it.tid }) { thread ->
                    ThreadRowItem(thread = thread, onClick = { onOpenThread(thread.tid) })
                }
            }
        }
    }
}

@Composable
fun ImageLightboxOverlay(
    url: String,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = url,
            contentDescription = "大图预览",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(12.dp)
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Color.White)
        }
    }
}
