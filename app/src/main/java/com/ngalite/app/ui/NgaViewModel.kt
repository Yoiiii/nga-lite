package com.ngalite.app.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ngalite.app.data.local.AppPreferences
import com.ngalite.app.data.model.ForumBoard
import com.ngalite.app.data.model.NgaAccount
import com.ngalite.app.data.model.NotificationItem
import com.ngalite.app.data.model.ThreadDetailResult
import com.ngalite.app.data.model.ThreadSummary
import com.ngalite.app.data.network.NgaApiClient
import com.ngalite.app.ui.theme.NgaStyleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

enum class MainTab { FEED, FORUMS, INBOX, PROFILE }

data class ComposeRequest(
    val action: String, // "new", "reply", "quote"
    val fid: Int,
    val tid: Long = 0L,
    val pid: Long = 0L,
    val quoteHeader: String = ""
)

data class NgaUiState(
    val styleMode: NgaStyleMode = NgaStyleMode.EDITORIAL,
    val activeTab: MainTab = MainTab.FEED,
    val baseDomain: String = "https://bbs.nga.cn",

    // Forums & Feed
    val forums: List<ForumBoard> = AppPreferences.DEFAULT_FORUMS,
    val activeFid: Int = -7,
    val activeBoardName: String = "网事杂谈",
    val recommendOnly: Boolean = false,
    val orderByPostDate: Boolean = false,
    val feedThreads: List<ThreadSummary> = emptyList(),
    val feedPage: Int = 1,
    val isFeedLoading: Boolean = false,
    val feedError: String? = null,

    // Detail
    val openTid: Long? = null,
    val detail: ThreadDetailResult? = null,
    val detailPage: Int = 1,
    val onlyOp: Boolean = false,
    val isDetailLoading: Boolean = false,
    val detailError: String? = null,
    val likedKeys: Set<String> = emptySet(),
    val favedTids: Set<Long> = emptySet(),

    // Inbox
    val notifications: List<NotificationItem> = emptyList(),
    val isInboxLoading: Boolean = false,
    val inboxError: String? = null,

    // Favorites & Search
    val showFavoritesPage: Boolean = false,
    val favoriteThreads: List<ThreadSummary> = emptyList(),
    val isFavLoading: Boolean = false,
    val showSearchSheet: Boolean = false,
    val searchResults: List<ThreadSummary> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: String? = null,

    // Account & Auth
    val accounts: List<NgaAccount> = emptyList(),
    val activeAccount: NgaAccount? = null,
    val showLoginScreen: Boolean = false,
    val checkedInToday: Boolean = false,

    // Blocklist & Compose
    val blockKeywords: List<String> = emptyList(),
    val composeRequest: ComposeRequest? = null,
    val isSubmittingPost: Boolean = false,
    val previewImageUrl: String? = null,

    // Toast
    val toastMessage: String? = null
)

class NgaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val api = NgaApiClient(prefs)
    private val coverImageCache = mutableMapOf<Long, List<String>>()
    private val coverSemaphore = Semaphore(3)

    private val _uiState = MutableStateFlow(
        NgaUiState(
            styleMode = prefs.getStyleMode(),
            baseDomain = prefs.getBaseDomain(),
            forums = prefs.getForums(),
            accounts = prefs.getAccounts(),
            activeAccount = prefs.getActiveAccount(),
            blockKeywords = prefs.getBlockKeywords()
        )
    )
    val uiState: StateFlow<NgaUiState> = _uiState.asStateFlow()

    init {
        val firstForum = _uiState.value.forums.firstOrNull { it.isPinned } ?: _uiState.value.forums.first()
        selectBoard(firstForum.fid, firstForum.name)
        refreshActiveProfile()
        syncFavoriteForums()
    }

    fun syncFavoriteForums() {
        if (prefs.getActiveAccount() == null) return
        viewModelScope.launch {
            api.fetchFavoriteForums().onSuccess { cloudFavs ->
                if (cloudFavs.isEmpty()) return@onSuccess
                val cloudFids = cloudFavs.map { it.fid }.toSet()
                val localOthers = _uiState.value.forums.filterNot { it.fid in cloudFids }
                val merged = cloudFavs + localOthers
                prefs.saveForums(merged)
                _uiState.update { it.copy(forums = merged) }
            }
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun setStyleMode(mode: NgaStyleMode) {
        prefs.setStyleMode(mode)
        _uiState.update { it.copy(styleMode = mode) }
    }

    fun cycleStyleMode() {
        val all = NgaStyleMode.entries
        val next = all[(all.indexOf(_uiState.value.styleMode) + 1) % all.size]
        setStyleMode(next)
        showToast("已切换：${next.label}")
    }

    fun toggleDomain() {
        val next = if (_uiState.value.baseDomain.contains("bbs.nga.cn")) {
            "https://ngabbs.com"
        } else {
            "https://bbs.nga.cn"
        }
        prefs.setBaseDomain(next)
        _uiState.update { it.copy(baseDomain = next) }
        showToast("已切换线路：$next")
        loadFeed(reset = true)
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, openTid = null, showFavoritesPage = false) }
        if (tab == MainTab.INBOX) {
            loadNotifications()
        } else if (tab == MainTab.PROFILE) {
            refreshActiveProfile()
        }
    }

    fun selectBoard(fid: Int, name: String) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.FEED,
                activeFid = fid,
                activeBoardName = name,
                recommendOnly = false,
                orderByPostDate = false,
                openTid = null,
                showFavoritesPage = false
            )
        }
        loadFeed(reset = true)
    }

    fun toggleRecommendOnly() {
        _uiState.update { it.copy(recommendOnly = !it.recommendOnly) }
        loadFeed(reset = true)
    }

    fun toggleOrderByPostDate() {
        _uiState.update { it.copy(orderByPostDate = !it.orderByPostDate) }
        loadFeed(reset = true)
    }

    fun loadFeed(reset: Boolean = true) {
        val state = _uiState.value
        val nextPage = if (reset) 1 else state.feedPage + 1
        _uiState.update { it.copy(isFeedLoading = true, feedError = null) }
        viewModelScope.launch {
            api.fetchThreads(
                fid = state.activeFid,
                page = nextPage,
                recommendOnly = state.recommendOnly,
                orderByPostDate = state.orderByPostDate,
                boardNameHint = state.activeBoardName
            ).onSuccess { list ->
                val withCache = list.map { t ->
                    val cached = coverImageCache[t.tid]
                    if (t.coverImages.isEmpty() && !cached.isNullOrEmpty()) t.copy(coverImages = cached) else t
                }
                _uiState.update { s ->
                    val merged = if (reset) withCache else (s.feedThreads + withCache).distinctBy { it.tid }
                    s.copy(
                        feedThreads = merged,
                        feedPage = nextPage,
                        isFeedLoading = false,
                        feedError = null
                    )
                }
                enrichCoverImages(withCache)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isFeedLoading = false,
                        feedError = err.message ?: "加载失败，请检查网络或尝试登录"
                    )
                }
            }
        }
    }

    private fun enrichCoverImages(threads: List<ThreadSummary>) {
        val candidates = threads
            .filter { it.hasAttachment && it.coverImages.isEmpty() && !coverImageCache.containsKey(it.tid) }
            .take(8)
        candidates.forEach { thread ->
            viewModelScope.launch {
                val imgs = coverSemaphore.withPermit {
                    api.fetchThreadCoverImages(thread.tid)
                }
                coverImageCache[thread.tid] = imgs
                if (imgs.isNotEmpty()) {
                    _uiState.update { s ->
                        s.copy(
                            feedThreads = s.feedThreads.map { item ->
                                if (item.tid == thread.tid) item.copy(coverImages = imgs) else item
                            }
                        )
                    }
                }
            }
        }
    }

    fun toggleForumPin(fid: Int) {
        val target = _uiState.value.forums.firstOrNull { it.fid == fid }
        val newPinned = !(target?.isPinned ?: false)
        val updated = _uiState.value.forums.map {
            if (it.fid == fid) it.copy(isPinned = newPinned) else it
        }
        prefs.saveForums(updated)
        _uiState.update { it.copy(forums = updated) }
        if (prefs.getActiveAccount() != null) {
            viewModelScope.launch {
                api.toggleFavoriteForum(fid, add = newPinned)
            }
        }
    }

    fun addCustomForum(fid: Int, name: String) {
        val cleanName = name.trim().ifBlank { "版块 $fid" }
        val exists = _uiState.value.forums.any { it.fid == fid }
        if (exists) {
            selectBoard(fid, cleanName)
            return
        }
        val newForum = ForumBoard(
            fid = fid,
            name = cleanName,
            subtitle = "自定义 FID $fid",
            code = cleanName.take(1),
            isPinned = true
        )
        val updated = listOf(newForum) + _uiState.value.forums
        prefs.saveForums(updated)
        _uiState.update { it.copy(forums = updated) }
        showToast("已添加版块：$cleanName")
    }

    fun openThread(tid: Long) {
        _uiState.update {
            it.copy(
                openTid = tid,
                detail = null,
                detailPage = 1,
                onlyOp = false,
                detailError = null
            )
        }
        loadThreadDetail(tid, page = 1, onlyOp = false)
    }

    fun closeThread() {
        _uiState.update { it.copy(openTid = null, detail = null, detailError = null) }
    }

    fun toggleOnlyOp() {
        val tid = _uiState.value.openTid ?: return
        val next = !_uiState.value.onlyOp
        _uiState.update { it.copy(onlyOp = next, detailPage = 1) }
        loadThreadDetail(tid, page = 1, onlyOp = next)
    }

    fun goToDetailPage(page: Int) {
        val state = _uiState.value
        val tid = state.openTid ?: return
        val maxPage = state.detail?.totalPages ?: 1
        val target = page.coerceIn(1, maxPage)
        _uiState.update { it.copy(detailPage = target) }
        loadThreadDetail(tid, page = target, onlyOp = state.onlyOp)
    }

    private fun loadThreadDetail(tid: Long, page: Int, onlyOp: Boolean) {
        _uiState.update { it.copy(isDetailLoading = true, detailError = null) }
        val opUid = if (onlyOp) _uiState.value.detail?.authorId else null
        viewModelScope.launch {
            api.fetchThreadDetail(tid = tid, page = page, authorId = opUid)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            detail = res,
                            detailPage = res.currentPage,
                            isDetailLoading = false,
                            detailError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isDetailLoading = false,
                            detailError = err.message ?: "加载帖子失败"
                        )
                    }
                }
        }
    }

    fun voteFloor(tid: Long, pid: Long) {
        if (_uiState.value.activeAccount == null) {
            showToast("请先登录账号后再点赞")
            openLogin()
            return
        }
        val key = "${tid}_$pid"
        viewModelScope.launch {
            api.votePost(tid, pid, isUp = true)
                .onSuccess { msg ->
                    _uiState.update { it.copy(likedKeys = it.likedKeys + key) }
                    showToast(msg)
                }
                .onFailure { showToast(it.message ?: "点赞失败") }
        }
    }

    fun toggleFavorite(tid: Long) {
        if (_uiState.value.activeAccount == null) {
            showToast("请先登录账号后再收藏")
            openLogin()
            return
        }
        val isFav = tid in _uiState.value.favedTids
        viewModelScope.launch {
            api.toggleFavorite(tid, add = !isFav)
                .onSuccess { msg ->
                    _uiState.update {
                        val next = if (isFav) it.favedTids - tid else it.favedTids + tid
                        it.copy(favedTids = next)
                    }
                    showToast(msg)
                }
                .onFailure { showToast(it.message ?: "收藏操作失败") }
        }
    }

    fun openCompose(request: ComposeRequest) {
        if (_uiState.value.activeAccount == null) {
            showToast("发帖与回复需要先登录 NGA 账号")
            openLogin()
            return
        }
        _uiState.update { it.copy(composeRequest = request) }
    }

    fun closeCompose() {
        _uiState.update { it.copy(composeRequest = null) }
    }

    fun submitCompose(
        subject: String,
        content: String,
        anonymous: Boolean,
        imageUri: Uri?,
        contentResolver: ContentResolver
    ) {
        val req = _uiState.value.composeRequest ?: return
        if (content.isBlank()) {
            showToast("请输入正文内容")
            return
        }
        _uiState.update { it.copy(isSubmittingPost = true) }
        viewModelScope.launch {
            runCatching {
                var attachStr = ""
                var attachCheck = ""
                var finalContent = content

                if (imageUri != null) {
                    val preflight = api.preflightPost(req.action, req.fid, req.tid, req.pid).getOrThrow()
                    val bytes = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                    } ?: throw IllegalStateException("无法读取所选图片")
                    val uploaded = api.uploadImage(preflight, bytes, "nga_upload_${System.currentTimeMillis()}.jpg").getOrThrow()
                    attachStr = uploaded.attachments
                    attachCheck = uploaded.attachmentsCheck
                    if (uploaded.url.isNotBlank()) {
                        finalContent = "$finalContent\n[img]./${uploaded.url}[/img]"
                    }
                }

                api.submitPost(
                    action = req.action,
                    fid = req.fid,
                    tid = req.tid,
                    pid = req.pid,
                    subject = subject,
                    content = finalContent,
                    attachments = attachStr,
                    attachmentsCheck = attachCheck,
                    anonymous = anonymous
                ).getOrThrow()
            }.onSuccess { msg ->
                _uiState.update { it.copy(isSubmittingPost = false, composeRequest = null) }
                showToast(msg)
                if (req.tid > 0L) {
                    loadThreadDetail(req.tid, _uiState.value.detailPage, _uiState.value.onlyOp)
                } else {
                    loadFeed(reset = true)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isSubmittingPost = false) }
                showToast(err.message ?: "发布失败")
            }
        }
    }

    fun openLogin() {
        _uiState.update { it.copy(showLoginScreen = true) }
    }

    fun closeLogin() {
        _uiState.update { it.copy(showLoginScreen = false) }
    }

    fun onLoginCookiesCaptured(uid: String, cid: String) {
        val cleanUid = uid.trim()
        val cleanCid = cid.trim()
        if (cleanUid.isBlank() || cleanCid.isBlank()) {
            showToast("UID 或 CID 不能为空")
            return
        }
        val acc = NgaAccount(uid = cleanUid, cid = cleanCid)
        prefs.upsertAccount(acc)
        _uiState.update {
            it.copy(
                accounts = prefs.getAccounts(),
                activeAccount = prefs.getActiveAccount(),
                showLoginScreen = false
            )
        }
        showToast("登录成功（UID $cleanUid）")
        refreshActiveProfile()
        syncFavoriteForums()
        loadFeed(reset = true)
    }

    fun switchAccount(uid: String) {
        prefs.setActiveUid(uid)
        _uiState.update {
            it.copy(
                activeAccount = prefs.getActiveAccount(),
                checkedInToday = false
            )
        }
        showToast("已切换账号 UID $uid")
        refreshActiveProfile()
        syncFavoriteForums()
        loadFeed(reset = true)
    }

    fun removeAccount(uid: String) {
        prefs.removeAccount(uid)
        _uiState.update {
            it.copy(
                accounts = prefs.getAccounts(),
                activeAccount = prefs.getActiveAccount()
            )
        }
        showToast("已移除账号")
    }

    fun refreshActiveProfile() {
        val acc = prefs.getActiveAccount() ?: return
        viewModelScope.launch {
            api.fetchUserProfile(acc.uid).onSuccess { fresh ->
                prefs.upsertAccount(fresh.copy(cid = acc.cid))
                _uiState.update {
                    it.copy(
                        accounts = prefs.getAccounts(),
                        activeAccount = prefs.getActiveAccount()
                    )
                }
            }
        }
    }

    fun performCheckIn() {
        if (_uiState.value.activeAccount == null) {
            showToast("请先登录账号")
            openLogin()
            return
        }
        viewModelScope.launch {
            api.checkIn()
                .onSuccess { msg ->
                    _uiState.update { it.copy(checkedInToday = true) }
                    showToast(msg)
                    refreshActiveProfile()
                }
                .onFailure { showToast(it.message ?: "签到失败") }
        }
    }

    fun loadNotifications() {
        if (_uiState.value.activeAccount == null) {
            _uiState.update { it.copy(notifications = emptyList(), inboxError = "登录后可同步回复、引用与贴条提醒") }
            return
        }
        _uiState.update { it.copy(isInboxLoading = true, inboxError = null) }
        viewModelScope.launch {
            api.fetchNotifications()
                .onSuccess { list ->
                    _uiState.update { it.copy(notifications = list, isInboxLoading = false, inboxError = null) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isInboxLoading = false, inboxError = err.message ?: "加载通知失败") }
                }
        }
    }

    fun openFavoritesPage() {
        if (_uiState.value.activeAccount == null) {
            showToast("请先登录查看云端收藏夹")
            openLogin()
            return
        }
        _uiState.update { it.copy(showFavoritesPage = true, isFavLoading = true) }
        viewModelScope.launch {
            api.fetchThreads(fid = 0, page = 1, favorOnly = true, boardNameHint = "我的收藏")
                .onSuccess { list ->
                    _uiState.update { it.copy(favoriteThreads = list, isFavLoading = false) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isFavLoading = false) }
                    showToast(err.message ?: "拉取收藏失败")
                }
        }
    }

    fun closeFavoritesPage() {
        _uiState.update { it.copy(showFavoritesPage = false) }
    }

    fun openSearch() {
        _uiState.update { it.copy(showSearchSheet = true, searchError = null) }
    }

    fun closeSearch() {
        _uiState.update { it.copy(showSearchSheet = false) }
    }

    fun executeSearch(keyword: String) {
        val kw = keyword.trim()
        if (kw.isEmpty()) return
        _uiState.update { it.copy(isSearching = true, searchError = null) }
        viewModelScope.launch {
            api.fetchThreads(fid = _uiState.value.activeFid, page = 1, searchKey = kw)
                .onSuccess { list ->
                    _uiState.update { it.copy(searchResults = list, isSearching = false, searchError = null) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchError = err.message ?: "搜索受限（NGA 官方搜索有冷却 CD）"
                        )
                    }
                }
        }
    }

    fun addBlockKeyword(word: String) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        val next = (_uiState.value.blockKeywords + clean).distinct()
        prefs.setBlockKeywords(next)
        _uiState.update { it.copy(blockKeywords = next) }
        showToast("已屏蔽关键词：$clean")
        loadFeed(reset = true)
    }

    fun removeBlockKeyword(word: String) {
        val next = _uiState.value.blockKeywords.filterNot { it == word }
        prefs.setBlockKeywords(next)
        _uiState.update { it.copy(blockKeywords = next) }
        loadFeed(reset = true)
    }

    fun openImagePreview(url: String) {
        _uiState.update { it.copy(previewImageUrl = url) }
    }

    fun closeImagePreview() {
        _uiState.update { it.copy(previewImageUrl = null) }
    }
}
