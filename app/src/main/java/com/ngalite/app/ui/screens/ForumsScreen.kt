package com.ngalite.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngalite.app.data.model.ForumBoard
import com.ngalite.app.ui.theme.LocalNgaColors

@Composable
fun ForumsScreen(
    forums: List<ForumBoard>,
    onSelectBoard: (Int, String) -> Unit,
    onTogglePin: (Int) -> Unit,
    onAddCustomForum: (Int, String) -> Unit
) {
    val c = LocalNgaColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var fidText by remember { mutableStateOf("") }
    var nameText by remember { mutableStateOf("") }

    val pinned = forums.filter { it.isPinned }
    val others = forums.filter { !it.isPinned }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "版块",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = c.ink
            )
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "添加自定义版块", tint = c.ink)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 104.dp)
        ) {
            if (pinned.isNotEmpty()) {
                item {
                    Text(
                        text = "置顶常用",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.inkTertiary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
                items(pinned, key = { "pin_${it.fid}" }) { forum ->
                    ForumIndexRow(
                        forum = forum,
                        onClick = { onSelectBoard(forum.fid, forum.name) },
                        onTogglePin = { onTogglePin(forum.fid) }
                    )
                }
            }

            item {
                Text(
                    text = "全部版块",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.inkTertiary,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
                )
            }
            items(others, key = { "all_${it.fid}" }) { forum ->
                ForumIndexRow(
                    forum = forum,
                    onClick = { onSelectBoard(forum.fid, forum.name) },
                    onTogglePin = { onTogglePin(forum.fid) }
                )
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("添加自定义版块", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fidText,
                        onValueChange = { fidText = it },
                        label = { Text("版块 FID（如 -7、334）") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("版块名称") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val fid = fidText.trim().toIntOrNull()
                        if (fid != null) {
                            onAddCustomForum(fid, nameText)
                            fidText = ""
                            nameText = ""
                            showAddDialog = false
                        }
                    }
                ) { Text("添加", color = c.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("取消", color = c.inkSecondary) }
            }
        )
    }
}

@Composable
private fun ForumIndexRow(
    forum: ForumBoard,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val c = LocalNgaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(c.surfaceSubtle)
                    .border(0.75.dp, c.hairline, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = forum.code,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = forum.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = forum.subtitle,
                    fontSize = 12.sp,
                    color = c.inkTertiary
                )
            }
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = if (forum.isPinned) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                contentDescription = "置顶",
                tint = if (forum.isPinned) c.accent else c.inkTertiary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
