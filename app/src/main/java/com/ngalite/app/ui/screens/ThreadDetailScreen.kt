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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ngalite.app.data.model.PostFloor
import com.ngalite.app.ui.ComposeRequest
import com.ngalite.app.ui.NgaUiState
import com.ngalite.app.ui.components.RichEmoteText
import com.ngalite.app.ui.theme.LocalNgaColors
import com.ngalite.app.util.BbBlock
import com.ngalite.app.util.BbCodeParser

@Composable
fun ThreadDetailScreen(
    state: NgaUiState,
    onBack: () -> Unit,
    onToggleOnlyOp: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onVoteFloor: (Long, Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenCompose: (ComposeRequest) -> Unit,
    onPreviewImage: (String) -> Unit
) {
    val c = LocalNgaColors.current
    val detail = state.detail
    val tid = state.openTid ?: 0L
    val isFav = tid in state.favedTids

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", tint = c.ink)
                }
                Text(
                    text = detail?.boardName ?: "阅读",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (state.onlyOp) c.pillActiveBg else c.bg)
                        .border(1.dp, if (state.onlyOp) c.pillActiveBg else c.hairlineStrong, RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleOnlyOp)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "只看楼主",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.onlyOp) c.pillActiveInk else c.inkSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            HorizontalDivider(color = c.hairline)

            when {
                state.isDetailLoading && detail == null -> {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    }
                }
                state.detailError != null && detail == null -> {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(state.detailError, fontSize = 13.5.sp, color = c.inkSecondary)
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = { onGoToPage(state.detailPage) }) {
                            Text("重新加载", color = c.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                detail != null -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 104.dp)
                    ) {
                        // Title block
                        item(key = "header") {
                            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                                Text(
                                    text = detail.subject,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 28.sp,
                                    letterSpacing = (-0.4).sp,
                                    color = c.ink
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "TID ${detail.tid} · 第 ${detail.currentPage} / ${detail.totalPages} 页",
                                    fontSize = 12.sp,
                                    color = c.inkTertiary
                                )
                            }
                        }

                        items(detail.floors, key = { "${it.pid}_${it.lou}" }) { floor ->
                            val isLiked = "${detail.tid}_${floor.pid}" in state.likedKeys
                            FloorReadingItem(
                                floor = floor,
                                isLiked = isLiked,
                                onVote = { onVoteFloor(detail.tid, floor.pid) },
                                onQuote = {
                                    onOpenCompose(
                                        ComposeRequest(
                                            action = "quote",
                                            fid = detail.fid,
                                            tid = detail.tid,
                                            pid = floor.pid,
                                            quoteHeader = "引用 #${floor.lou} ${floor.author}"
                                        )
                                    )
                                },
                                onPreviewImage = onPreviewImage
                            )
                        }

                        // Page switcher
                        if (detail.totalPages > 1) {
                            item(key = "pager") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { onGoToPage(detail.currentPage - 1) },
                                        enabled = detail.currentPage > 1
                                    ) {
                                        Text("上一页", color = if (detail.currentPage > 1) c.ink else c.inkTertiary)
                                    }
                                    Text(
                                        text = "${detail.currentPage} / ${detail.totalPages}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.inkSecondary
                                    )
                                    TextButton(
                                        onClick = { onGoToPage(detail.currentPage + 1) },
                                        enabled = detail.currentPage < detail.totalPages
                                    ) {
                                        Text("下一页", color = if (detail.currentPage < detail.totalPages) c.ink else c.inkTertiary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Reply Capsule
        if (detail != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.dockBg)
                        .border(1.dp, c.hairlineStrong, RoundedCornerShape(999.dp))
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "写下你的回复…",
                        fontSize = 13.5.sp,
                        color = c.inkTertiary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onOpenCompose(
                                    ComposeRequest(action = "reply", fid = detail.fid, tid = detail.tid)
                                )
                            }
                    )
                    IconButton(onClick = { onToggleFavorite(detail.tid) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = "收藏",
                            tint = if (isFav) c.accent else c.inkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            onOpenCompose(
                                ComposeRequest(action = "reply", fid = detail.fid, tid = detail.tid)
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "回复",
                            tint = c.ink,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloorReadingItem(
    floor: PostFloor,
    isLiked: Boolean,
    onVote: () -> Unit,
    onQuote: () -> Unit,
    onPreviewImage: (String) -> Unit
) {
    val c = LocalNgaColors.current
    val blocks = remember(floor.content, floor.attachImages) {
        BbCodeParser.parse(floor.content, floor.attachImages)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (floor.lou > 0) {
            HorizontalDivider(color = c.hairline, thickness = 0.7.dp)
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            // Author row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(c.surfaceSubtle)
                            .border(0.75.dp, c.hairlineStrong, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = floor.author.take(1),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.ink
                        )
                        if (floor.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = floor.avatarUrl,
                                contentDescription = floor.author,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                    }
                    Text(
                        text = floor.author,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink
                    )
                    if (floor.isOp) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.accentSoft)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text("楼主", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c.accent)
                        }
                    }
                }
                Text(
                    text = if (floor.lou == 0) "主楼" else "#${floor.lou}",
                    fontSize = 12.sp,
                    color = c.inkTertiary
                )
            }

            Spacer(Modifier.height(10.dp))

            // BBCode Content Blocks
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                blocks.forEach { block ->
                    when (block) {
                        is BbBlock.Text -> {
                            RichEmoteText(
                                text = block.content,
                                fontSize = 15.sp,
                                lineHeight = 26.sp,
                                color = c.ink
                            )
                        }
                        is BbBlock.Quote -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                                    .background(c.quoteBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(48.dp)
                                        .background(c.quoteBar)
                                )
                                RichEmoteText(
                                    text = block.content,
                                    fontSize = 13.sp,
                                    lineHeight = 21.sp,
                                    color = c.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        is BbBlock.Collapse -> {
                            CollapsibleBlock(title = block.title, content = block.content)
                        }
                        is BbBlock.Image -> {
                            AsyncImage(
                                model = block.url,
                                contentDescription = "帖子图片",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surfaceSubtle)
                                    .clickable { onPreviewImage(block.url) }
                            )
                        }
                    }
                }
            }

            // Sub-comments (贴条)
            if (floor.comments.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp)
                        .border(0.dp, c.bg)
                        .background(c.surfaceSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    floor.comments.forEach { cm ->
                        RichEmoteText(
                            text = "${cm.author}：${cm.content}",
                            fontSize = 12.5.sp,
                            lineHeight = 20.sp,
                            color = c.inkSecondary
                        )
                    }
                }
            }

            // Footer meta + actions
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${floor.postDate} · ${floor.fromClient}",
                    fontSize = 11.5.sp,
                    color = c.inkTertiary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.clickable(onClick = onVote),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ThumbUp,
                            contentDescription = "点赞",
                            tint = if (isLiked) c.accent else c.inkTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = (floor.score + if (isLiked) 1 else 0).toString(),
                            fontSize = 12.sp,
                            color = if (isLiked) c.accent else c.inkTertiary
                        )
                    }
                    Text(
                        text = "引用回复",
                        fontSize = 12.sp,
                        color = c.inkTertiary,
                        modifier = Modifier.clickable(onClick = onQuote)
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleBlock(title: String, content: String) {
    val c = LocalNgaColors.current
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(0.8.dp, c.hairlineStrong, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surfaceSubtle)
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.inkSecondary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = c.inkTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
        if (expanded) {
            RichEmoteText(
                text = content.ifBlank { "（无内容）" },
                fontSize = 13.5.sp,
                lineHeight = 22.sp,
                color = c.inkSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .padding(12.dp)
            )
        }
    }
}
