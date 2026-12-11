package com.ngalite.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ngalite.app.data.model.ThreadSummary
import com.ngalite.app.data.network.NgaApiClient
import com.ngalite.app.ui.ComposeRequest
import com.ngalite.app.ui.NgaUiState
import com.ngalite.app.ui.components.RichEmoteText
import com.ngalite.app.ui.theme.LocalNgaColors

@Composable
fun FeedScreen(
    state: NgaUiState,
    onSelectBoard: (Int, String) -> Unit,
    onToggleRecommend: () -> Unit,
    onToggleOrder: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenThread: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCompose: (ComposeRequest) -> Unit,
    onOpenLogin: () -> Unit,
    onManageForums: () -> Unit
) {
    val c = LocalNgaColors.current
    val pinnedForums = state.forums.filter { it.isPinned }.ifEmpty { state.forums.take(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "NGA",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = c.ink
                )
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .padding(bottom = 5.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = c.ink, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索", tint = c.ink, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        onOpenCompose(ComposeRequest(action = "new", fid = state.activeFid))
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "发新帖", tint = c.ink, modifier = Modifier.size(22.dp))
                }
            }
        }

        // Minimal Underline Board Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pinnedForums.forEach { forum ->
                val active = forum.fid == state.activeFid
                Column(
                    modifier = Modifier
                        .clickable { onSelectBoard(forum.fid, forum.name) }
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = forum.name,
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) c.ink else c.inkTertiary
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (active) c.ink else c.bg.copy(alpha = 0f))
                    )
                }
            }
            Text(
                text = "+ 管理",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.inkTertiary,
                modifier = Modifier
                    .clickable(onClick = onManageForums)
                    .padding(bottom = 6.dp)
            )
        }
        HorizontalDivider(color = c.hairline)

        // Sub-filter strip (精华 / 排序)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = state.activeBoardName,
                fontSize = 12.sp,
                color = c.inkTertiary,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniFilterChip(
                    label = "精华",
                    selected = state.recommendOnly,
                    onClick = onToggleRecommend
                )
                MiniFilterChip(
                    label = if (state.orderByPostDate) "最新发布" else "最新回复",
                    selected = state.orderByPostDate,
                    onClick = onToggleOrder
                )
            }
        }

        // Content List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isFeedLoading && state.feedThreads.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                    }
                }
                state.feedError != null && state.feedThreads.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.feedError,
                            fontSize = 13.5.sp,
                            color = c.inkSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(onClick = onRefresh) {
                                Text("重试", color = c.accent, fontWeight = FontWeight.SemiBold)
                            }
                            if (state.activeAccount == null) {
                                TextButton(onClick = onOpenLogin) {
                                    Text("去登录 NGA", color = c.ink, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (c.useCardFeed) 14.dp else 0.dp,
                            end = if (c.useCardFeed) 14.dp else 0.dp,
                            top = 4.dp,
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (c.useCardFeed) 10.dp else 0.dp)
                    ) {
                        items(state.feedThreads, key = { it.tid }) { thread ->
                            ThreadRowItem(
                                thread = thread,
                                onClick = { onOpenThread(thread.tid) }
                            )
                        }

                        item(key = "load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isFeedLoading) {
                                    CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                } else {
                                    TextButton(onClick = onLoadMore) {
                                        Text("加载下一页", color = c.inkSecondary, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = LocalNgaColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) c.pillActiveBg else c.surfaceSubtle)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) c.pillActiveInk else c.inkSecondary
        )
    }
}

@Composable
fun ThreadRowItem(
    thread: ThreadSummary,
    onClick: () -> Unit
) {
    val c = LocalNgaColors.current
    val shape = RoundedCornerShape(if (c.useCardFeed) 16.dp else 0.dp)
    val baseModifier = if (c.useCardFeed) {
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(0.75.dp, c.hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp)
    }

    Column {
        Column(modifier = baseModifier) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = thread.boardName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accent
                    )
                    if (thread.isTop) {
                        Text("置顶", fontSize = 10.5.sp, color = c.inkTertiary, fontWeight = FontWeight.SemiBold)
                    } else if (thread.isDigest) {
                        Text("精华", fontSize = 10.5.sp, color = c.success, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    text = NgaApiClient.formatRelativeTime(thread.lastPostDate),
                    fontSize = 11.5.sp,
                    color = c.inkTertiary
                )
            }

            Spacer(Modifier.height(6.dp))

            RichEmoteText(
                text = thread.subject,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp,
                color = c.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Thread Main / Cover Image(s)
            if (thread.coverImages.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                if (thread.coverImages.size == 1) {
                    AsyncImage(
                        model = thread.coverImages.first(),
                        contentDescription = "帖子主图",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surfaceSubtle)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        thread.coverImages.take(3).forEach { imgUrl ->
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = "帖子配图",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(94.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surfaceSubtle)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = thread.author,
                    fontSize = 12.sp,
                    color = c.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (thread.recommend > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.ThumbUp, contentDescription = null, tint = c.inkTertiary, modifier = Modifier.size(13.dp))
                            Text(thread.recommend.toString(), fontSize = 12.sp, color = c.inkTertiary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = c.inkTertiary, modifier = Modifier.size(13.dp))
                        Text(thread.replies.toString(), fontSize = 12.sp, color = c.inkTertiary)
                    }
                }
            }
        }
        if (!c.useCardFeed) {
            HorizontalDivider(color = c.hairline, thickness = 0.6.dp)
        }
    }
}
