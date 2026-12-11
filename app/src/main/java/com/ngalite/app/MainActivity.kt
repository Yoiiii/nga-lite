package com.ngalite.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ngalite.app.ui.MainTab
import com.ngalite.app.ui.NgaViewModel
import com.ngalite.app.ui.components.ComposeOverlay
import com.ngalite.app.ui.components.FavoritesOverlay
import com.ngalite.app.ui.components.ImageLightboxOverlay
import com.ngalite.app.ui.components.SearchOverlay
import com.ngalite.app.ui.screens.FeedScreen
import com.ngalite.app.ui.screens.ForumsScreen
import com.ngalite.app.ui.screens.InboxScreen
import com.ngalite.app.ui.screens.LoginWebViewScreen
import com.ngalite.app.ui.screens.ProfileScreen
import com.ngalite.app.ui.screens.ThreadDetailScreen
import com.ngalite.app.ui.theme.LocalNgaColors
import com.ngalite.app.ui.theme.NgaLiteTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NgaLiteApp()
        }
    }
}

@Composable
private fun NgaLiteApp(vm: NgaViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current

    // Auto-dismiss toast
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2200)
            vm.clearToast()
        }
    }

    // Handle Android hardware/gesture back button cleanly
    BackHandler(
        enabled = state.previewImageUrl != null ||
            state.composeRequest != null ||
            state.showLoginScreen ||
            state.showSearchSheet ||
            state.openTid != null ||
            state.showFavoritesPage
    ) {
        when {
            state.previewImageUrl != null -> vm.closeImagePreview()
            state.composeRequest != null -> vm.closeCompose()
            state.showLoginScreen -> vm.closeLogin()
            state.showSearchSheet -> vm.closeSearch()
            state.openTid != null -> vm.closeThread()
            state.showFavoritesPage -> vm.closeFavoritesPage()
        }
    }

    NgaLiteTheme(styleMode = state.styleMode) {
        val c = LocalNgaColors.current
        Box(modifier = Modifier.fillMaxSize().background(c.bg)) {
            // Primary Tabs
            when (state.activeTab) {
                MainTab.FEED -> FeedScreen(
                    state = state,
                    onSelectBoard = vm::selectBoard,
                    onToggleRecommend = vm::toggleRecommendOnly,
                    onToggleOrder = vm::toggleOrderByPostDate,
                    onRefresh = {
                        vm.syncFavoriteForums()
                        vm.loadFeed(reset = true)
                    },
                    onLoadMore = { vm.loadFeed(reset = false) },
                    onOpenThread = vm::openThread,
                    onOpenSearch = vm::openSearch,
                    onOpenCompose = vm::openCompose,
                    onOpenLogin = vm::openLogin,
                    onManageForums = { vm.selectTab(MainTab.FORUMS) }
                )
                MainTab.FORUMS -> ForumsScreen(
                    forums = state.forums,
                    onSelectBoard = vm::selectBoard,
                    onTogglePin = vm::toggleForumPin,
                    onAddCustomForum = vm::addCustomForum
                )
                MainTab.INBOX -> InboxScreen(
                    state = state,
                    onRefresh = vm::loadNotifications,
                    onOpenThread = vm::openThread,
                    onOpenLogin = vm::openLogin
                )
                MainTab.PROFILE -> ProfileScreen(
                    state = state,
                    onOpenLogin = vm::openLogin,
                    onSwitchAccount = vm::switchAccount,
                    onRemoveAccount = vm::removeAccount,
                    onCheckIn = vm::performCheckIn,
                    onOpenFavorites = vm::openFavoritesPage,
                    onSelectStyle = vm::setStyleMode,
                    onToggleDomain = vm::toggleDomain,
                    onAddBlockWord = vm::addBlockKeyword,
                    onRemoveBlockWord = vm::removeBlockKeyword
                )
            }

            // Floating Capsule Bottom Dock (visible only on root tabs)
            if (state.openTid == null && !state.showFavoritesPage && !state.showLoginScreen && !state.showSearchSheet) {
                FloatingCapsuleDock(
                    activeTab = state.activeTab,
                    onSelect = vm::selectTab,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                )
            }

            // Favorites subpage
            if (state.showFavoritesPage) {
                FavoritesOverlay(
                    state = state,
                    onBack = vm::closeFavoritesPage,
                    onOpenThread = vm::openThread
                )
            }

            // Thread Detail subpage
            if (state.openTid != null) {
                ThreadDetailScreen(
                    state = state,
                    onBack = vm::closeThread,
                    onToggleOnlyOp = vm::toggleOnlyOp,
                    onGoToPage = vm::goToDetailPage,
                    onVoteFloor = vm::voteFloor,
                    onToggleFavorite = vm::toggleFavorite,
                    onOpenCompose = vm::openCompose,
                    onPreviewImage = vm::openImagePreview
                )
            }

            // Search Overlay
            if (state.showSearchSheet) {
                SearchOverlay(
                    state = state,
                    onDismiss = vm::closeSearch,
                    onSearch = vm::executeSearch,
                    onOpenThread = vm::openThread
                )
            }

            // WebView Login Screen
            if (state.showLoginScreen) {
                LoginWebViewScreen(
                    baseDomain = state.baseDomain,
                    onBack = vm::closeLogin,
                    onLoginSuccess = vm::onLoginCookiesCaptured
                )
            }

            // Compose Sheet
            state.composeRequest?.let { req ->
                ComposeOverlay(
                    request = req,
                    isSubmitting = state.isSubmittingPost,
                    onDismiss = vm::closeCompose,
                    onSubmit = { sub, body, anony, uri ->
                        vm.submitCompose(sub, body, anony, uri, context.contentResolver)
                    }
                )
            }

            // Fullscreen Image Lightbox
            state.previewImageUrl?.let { url ->
                ImageLightboxOverlay(url = url, onDismiss = vm::closeImagePreview)
            }

            // Minimal Top Toast Pill
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.pillActiveBg)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        color = c.pillActiveInk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingCapsuleDock(
    activeTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalNgaColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(c.dockBg)
            .border(1.dp, c.hairlineStrong, RoundedCornerShape(999.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockTabItem(Icons.Rounded.ViewHeadline, "阅读", activeTab == MainTab.FEED) { onSelect(MainTab.FEED) }
        DockTabItem(Icons.Outlined.GridView, "版块", activeTab == MainTab.FORUMS) { onSelect(MainTab.FORUMS) }
        DockTabItem(Icons.Outlined.ChatBubbleOutline, "消息", activeTab == MainTab.INBOX) { onSelect(MainTab.INBOX) }
        DockTabItem(Icons.Outlined.Person, "我的", activeTab == MainTab.PROFILE) { onSelect(MainTab.PROFILE) }
    }
}

@Composable
private fun DockTabItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val c = LocalNgaColors.current
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) c.pillActiveBg else c.dockBg.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = if (active) 16.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) c.pillActiveInk else c.inkTertiary,
            modifier = Modifier.size(19.dp)
        )
        if (active) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.pillActiveInk
            )
        }
    }
}
