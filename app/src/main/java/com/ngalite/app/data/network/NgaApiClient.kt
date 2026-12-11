package com.ngalite.app.data.network

import com.ngalite.app.data.local.AppPreferences
import com.ngalite.app.data.model.FloorComment
import com.ngalite.app.data.model.ForumBoard
import com.ngalite.app.data.model.NgaAccount
import com.ngalite.app.data.model.NotificationItem
import com.ngalite.app.data.model.PostFloor
import com.ngalite.app.data.model.PostPreflight
import com.ngalite.app.data.model.ThreadDetailResult
import com.ngalite.app.data.model.ThreadSummary
import com.ngalite.app.data.model.UploadedAttachment
import com.ngalite.app.util.BbCodeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class NgaApiClient(private val prefs: AppPreferences) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val gbkCharset: Charset = runCatching { Charset.forName("GBK") }.getOrDefault(Charsets.UTF_8)

    private fun baseUrl(): String = prefs.getBaseDomain().trimEnd('/')

    private fun buildCookieHeader(): String {
        val parts = mutableListOf<String>()
        val acc = prefs.getActiveAccount()
        if (acc != null && acc.uid.isNotBlank() && acc.cid.isNotBlank()) {
            parts.add("ngaPassportUid=${acc.uid}")
            parts.add("ngaPassportCid=${acc.cid}")
        }
        val guestJs = prefs.getGuestJs()
        if (!guestJs.isNullOrBlank()) {
            parts.add("guestJs=$guestJs")
        }
        return parts.joinToString("; ")
    }

    private fun captureGuestCookie(headers: okhttp3.Headers) {
        headers.values("Set-Cookie").forEach { cookie ->
            if (cookie.startsWith("guestJs=")) {
                val value = cookie.substringAfter("guestJs=").substringBefore(";")
                if (value.isNotBlank()) {
                    prefs.setGuestJs(value)
                }
            }
        }
    }

    private fun executeRequest(
        url: String,
        formParams: Map<String, String>? = null,
        retryOnGuestChallenge: Boolean = true
    ): String {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "${baseUrl()}/")
            .header("Accept", "*/*")

        val cookie = buildCookieHeader()
        if (cookie.isNotBlank()) {
            builder.header("Cookie", cookie)
        }

        if (formParams != null) {
            val form = FormBody.Builder(Charsets.UTF_8)
            formParams.forEach { (k, v) -> form.add(k, v) }
            builder.post(form.build())
        } else {
            builder.get()
        }

        client.newCall(builder.build()).execute().use { resp ->
            captureGuestCookie(resp.headers)
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
            val text = if (contentType.contains("gbk") || contentType.contains("gb2312") || contentType.contains("gb18030")) {
                String(bytes, gbkCharset)
            } else {
                val utf8 = String(bytes, Charsets.UTF_8)
                // Fallback if GBK response omitted charset header
                if (utf8.contains('\uFFFD')) String(bytes, gbkCharset) else utf8
            }

            // NGA guestJs anti-bot redirect challenge on first anonymous visit
            if (retryOnGuestChallenge && text.contains("guestJs=") && !text.trimStart().startsWith("{")) {
                val guestMatch = Regex("""guestJs=([0-9a-zA-Z_-]+)""").find(text)
                if (guestMatch != null) {
                    prefs.setGuestJs(guestMatch.groupValues[1])
                    return executeRequest(url, formParams, retryOnGuestChallenge = false)
                }
            }
            return text
        }
    }

    private fun parseNgaJson(raw: String): JSONObject {
        var s = raw.trim()
        if (s.startsWith("window.script_muti_get_var_store=")) {
            s = s.removePrefix("window.script_muti_get_var_store=").trim()
        }
        val firstBrace = s.indexOf('{')
        val lastBrace = s.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            s = s.substring(firstBrace, lastBrace + 1)
        }
        // Clean unescaped control characters (e.g. raw \t inside alterinfo)
        val sanitized = buildString(s.length) {
            for (ch in s) {
                when {
                    ch == '\t' -> append("\\t")
                    ch.code in 0x00..0x08 || ch.code == 0x0B || ch.code == 0x0C || ch.code in 0x0E..0x1F -> append(' ')
                    else -> append(ch)
                }
            }
        }
        return JSONObject(sanitized)
    }

    private fun extractErrorMessage(json: JSONObject): String? {
        val err = json.opt("error")
        if (err is JSONObject) {
            val firstKey = err.keys().asSequence().firstOrNull()
            if (firstKey != null) return err.optString(firstKey)
        } else if (err is JSONArray && err.length() > 0) {
            return err.optString(0)
        }
        val data = json.optJSONObject("data")
        val msg = data?.optJSONObject("__MESSAGE")
        if (msg != null) {
            val text = msg.optString("1")
            if (text.isNotBlank()) return text
        }
        return null
    }

    suspend fun fetchThreads(
        fid: Int,
        page: Int = 1,
        recommendOnly: Boolean = false,
        orderByPostDate: Boolean = false,
        searchKey: String? = null,
        favorOnly: Boolean = false,
        boardNameHint: String = ""
    ): Result<List<ThreadSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__inchst" to "UTF8",
                "__output" to "11",
                "page" to page.toString()
            )
            if (favorOnly) {
                params["favor"] = "1"
            } else {
                if (fid != 0) params["fid"] = fid.toString()
                if (recommendOnly) params["recommend"] = "1"
                if (orderByPostDate) params["order_by"] = "postdatedesc"
                if (!searchKey.isNullOrBlank()) params["key"] = searchKey
            }

            val raw = executeRequest("${baseUrl()}/thread.php", params)
            val json = parseNgaJson(raw)
            val data = json.optJSONObject("data")
                ?: throw IllegalStateException(extractErrorMessage(json) ?: "未获取到帖子数据（可能需要登录或切换域名）")

            val forumName = data.optJSONObject("__F")?.optString("name")?.takeIf { it.isNotBlank() }
                ?: boardNameHint.ifBlank { "FID $fid" }

            val tObj = data.opt("__T")
            val result = mutableListOf<ThreadSummary>()
            val blockWords = prefs.getBlockKeywords()

            fun parseOne(o: JSONObject) {
                val tid = o.optLong("tid", 0L)
                if (tid <= 0L) return
                val subject = BbCodeParser.decodeEntities(o.optString("subject", "")).trim()
                if (subject.isEmpty()) return
                if (blockWords.any { kw -> subject.contains(kw, ignoreCase = true) }) return

                val typeFlags = o.optInt("type", 0)
                val isDigest = (typeFlags and 8192) != 0 || o.optInt("recommend", 0) > 20
                val isTop = o.optInt("topped_topic", 0) > 0
                val hasAttachment = (typeFlags and 1024) != 0 || o.has("attachs")
                val parentName = o.optJSONObject("parent")?.optString("2")?.takeIf { it.isNotBlank() }
                    ?: forumName

                // Extract thread cover / attachment preview images if present in thread.php response
                val covers = mutableListOf<String>()
                fun collectImg(rawUrl: String?) {
                    if (rawUrl.isNullOrBlank()) return
                    val lower = rawUrl.lowercase(Locale.ROOT)
                    if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
                        lower.endsWith(".webp") || lower.endsWith(".gif") || lower.contains("mon_")
                    ) {
                        val resolved = BbCodeParser.resolveNgaImageUrl(rawUrl)
                        if (resolved.isNotEmpty() && resolved !in covers && covers.size < 3) {
                            covers.add(resolved)
                        }
                    }
                }
                fun scanAttachContainer(node: Any?) {
                    when (node) {
                        is JSONObject -> {
                            val type = node.optString("type", "")
                            val aUrl = node.optString("attachurl", "").ifBlank { node.optString("url", "") }
                            if (aUrl.isNotBlank() && (type.isBlank() || type == "img")) {
                                collectImg(aUrl)
                            }
                            node.keys().forEach { k ->
                                if (covers.size < 3) {
                                    val child = node.opt(k)
                                    if (child is JSONObject || child is JSONArray) scanAttachContainer(child)
                                }
                            }
                        }
                        is JSONArray -> {
                            for (i in 0 until node.length()) {
                                if (covers.size >= 3) break
                                scanAttachContainer(node.opt(i))
                            }
                        }
                    }
                }
                scanAttachContainer(o.opt("attachs"))
                if (covers.isEmpty()) {
                    scanAttachContainer(o.optJSONObject("topic_misc_var"))
                }

                result.add(
                    ThreadSummary(
                        tid = tid,
                        fid = o.optInt("fid", fid),
                        boardName = parentName,
                        subject = subject,
                        author = o.optString("author", "匿名用户"),
                        authorId = o.optLong("authorid", 0L),
                        postDate = o.optLong("postdate", 0L),
                        lastPostDate = o.optLong("lastpost", 0L),
                        replies = o.optInt("replies", 0),
                        recommend = o.optInt("recommend", 0),
                        isDigest = isDigest,
                        isTop = isTop,
                        hasAttachment = hasAttachment,
                        coverImages = covers
                    )
                )
            }

            when (tObj) {
                is JSONObject -> {
                    val keys = tObj.keys().asSequence().toList().sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
                    keys.forEach { k -> tObj.optJSONObject(k)?.let(::parseOne) }
                }
                is JSONArray -> {
                    for (i in 0 until tObj.length()) {
                        tObj.optJSONObject(i)?.let(::parseOne)
                    }
                }
            }

            if (result.isEmpty()) {
                val err = extractErrorMessage(json)
                if (!err.isNullOrBlank()) throw IllegalStateException(err)
            }
            result
        }
    }

    suspend fun fetchThreadDetail(
        tid: Long,
        page: Int = 1,
        authorId: Long? = null
    ): Result<ThreadDetailResult> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "tid" to tid.toString(),
                "page" to page.toString(),
                "__inchst" to "UTF8",
                "__output" to "11"
            )
            if (authorId != null && authorId > 0L) {
                params["authorid"] = authorId.toString()
            }

            val raw = executeRequest("${baseUrl()}/read.php", params)
            val json = parseNgaJson(raw)
            val data = json.optJSONObject("data")
                ?: throw IllegalStateException(extractErrorMessage(json) ?: "无法加载帖子详情")

            val tObj = data.optJSONObject("__T")
            val fObj = data.optJSONObject("__F")
            val uObj = data.optJSONObject("__U") ?: JSONObject()
            val rObj = data.opt("__R")

            val subject = BbCodeParser.decodeEntities(tObj?.optString("subject", "帖子 #$tid") ?: "帖子 #$tid")
            val fid = tObj?.optInt("fid", 0) ?: 0
            val opUid = tObj?.optLong("authorid", 0L) ?: 0L
            val boardName = fObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "NGA"
            val totalRows = data.optInt("__ROWS", 20)
            val pageSize = data.optInt("__R__ROWS_PAGE", 20).coerceAtLeast(1)
            val totalPages = ((totalRows + pageSize - 1) / pageSize).coerceAtLeast(1)

            val floors = mutableListOf<PostFloor>()

            fun parseFloor(o: JSONObject) {
                val uid = o.optLong("authorid", 0L)
                val userObj = uObj.optJSONObject(uid.toString())
                val username = userObj?.optString("username")?.takeIf { it.isNotBlank() } ?: "匿名用户"
                val avatarUrl = parseNgaAvatar(userObj?.opt("avatar"))
                val lou = o.optInt("lou", 0)
                val pid = o.optLong("pid", 0L)
                val content = o.optString("content", "")
                val score = o.optInt("score", 0)
                val postDate = o.optString("postdate", "")
                val fromClient = o.optString("from_client", "").substringAfter(" ").ifBlank { "Web" }

                val attachImages = mutableListOf<String>()
                val attachs = o.optJSONObject("attachs")
                if (attachs != null) {
                    attachs.keys().forEach { ak ->
                        val aObj = attachs.optJSONObject(ak)
                        val type = aObj?.optString("type").orEmpty()
                        val url = aObj?.optString("attachurl").orEmpty()
                        if (type == "img" && url.isNotBlank()) {
                            attachImages.add(url)
                        }
                    }
                }

                val comments = mutableListOf<FloorComment>()
                val commentObj = o.opt("comment")
                fun parseComment(co: JSONObject) {
                    val cUid = co.optLong("authorid", 0L)
                    val cName = uObj.optJSONObject(cUid.toString())?.optString("username")
                        ?.takeIf { it.isNotBlank() } ?: "UID $cUid"
                    comments.add(
                        FloorComment(
                            author = cName,
                            content = BbCodeParser.stripInlineTags(BbCodeParser.decodeEntities(co.optString("content", ""))),
                            postDate = co.optString("postdate", "")
                        )
                    )
                }
                when (commentObj) {
                    is JSONObject -> commentObj.keys().forEach { ck -> commentObj.optJSONObject(ck)?.let(::parseComment) }
                    is JSONArray -> for (i in 0 until commentObj.length()) commentObj.optJSONObject(i)?.let(::parseComment)
                }

                floors.add(
                    PostFloor(
                        pid = pid,
                        lou = lou,
                        author = username,
                        authorId = uid,
                        avatarUrl = avatarUrl,
                        postDate = postDate,
                        fromClient = fromClient,
                        content = content,
                        score = score,
                        isOp = (uid > 0L && uid == opUid) || lou == 0,
                        isHot = score >= 15 && lou > 0,
                        comments = comments,
                        attachImages = attachImages
                    )
                )
            }

            when (rObj) {
                is JSONObject -> {
                    val keys = rObj.keys().asSequence().toList().sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
                    keys.forEach { k -> rObj.optJSONObject(k)?.let(::parseFloor) }
                }
                is JSONArray -> {
                    for (i in 0 until rObj.length()) rObj.optJSONObject(i)?.let(::parseFloor)
                }
            }

            if (floors.isEmpty()) {
                val err = extractErrorMessage(json)
                if (!err.isNullOrBlank()) throw IllegalStateException(err)
            }

            ThreadDetailResult(
                tid = tid,
                fid = fid,
                subject = subject,
                boardName = boardName,
                currentPage = page,
                totalPages = totalPages,
                authorId = opUid,
                floors = floors
            )
        }
    }

    suspend fun preflightPost(action: String, fid: Int, tid: Long = 0L, pid: Long = 0L): Result<PostPreflight> =
        withContext(Dispatchers.IO) {
            runCatching {
                val params = linkedMapOf(
                    "action" to action,
                    "step" to "1",
                    "__inchst" to "UTF8",
                    "__output" to "11"
                )
                if (fid != 0) params["fid"] = fid.toString()
                if (tid > 0L) params["tid"] = tid.toString()
                if (pid > 0L) params["pid"] = pid.toString()

                val raw = executeRequest("${baseUrl()}/post.php", params)
                val json = parseNgaJson(raw)
                val data = json.optJSONObject("data")
                    ?: throw IllegalStateException(extractErrorMessage(json) ?: "发帖预检失败，请先登录")

                PostPreflight(
                    auth = data.optString("auth", ""),
                    attachUrl = data.optString("attach_url", "https://img8.nga.cn/attach.php"),
                    fid = data.optInt("fid", fid),
                    tid = tid
                )
            }
        }

    suspend fun uploadImage(
        preflight: PostPreflight,
        imageBytes: ByteArray,
        fileName: String
    ): Result<UploadedAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val uploadUrl = preflight.attachUrl.ifBlank { "https://img8.nga.cn/attach.php" }
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("v2", "1")
                .addFormDataPart("func", "upload")
                .addFormDataPart("auth", preflight.auth)
                .addFormDataPart("fid", preflight.fid.toString())
                .addFormDataPart("attachment_file1_watermark", "")
                .addFormDataPart("attachment_file1_dscp", "")
                .addFormDataPart("attachment_file1_url_utf8_name", fileName)
                .addFormDataPart("origin_domain", "bbs.nga.cn")
                .addFormDataPart("lite", "js")
                .addFormDataPart(
                    "attachment_file1",
                    fileName,
                    imageBytes.toRequestBody("image/jpeg".toMediaType())
                )
                .build()

            val req = Request.Builder()
                .url(uploadUrl)
                .header("User-Agent", USER_AGENT)
                .header("Cookie", buildCookieHeader())
                .header("Referer", "${baseUrl()}/")
                .post(body)
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = parseNgaJson(raw)
                val data = json.optJSONObject("data")
                    ?: throw IllegalStateException(extractErrorMessage(json) ?: "图片上传失败")
                UploadedAttachment(
                    attachments = data.optString("attachments", ""),
                    attachmentsCheck = data.optString("attachments_check", ""),
                    url = data.optString("url", "")
                )
            }
        }
    }

    suspend fun submitPost(
        action: String,
        fid: Int,
        tid: Long = 0L,
        pid: Long = 0L,
        subject: String = "",
        content: String,
        attachments: String = "",
        attachmentsCheck: String = "",
        anonymous: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "action" to action,
                "step" to "2",
                "__inchst" to "UTF8",
                "__output" to "11",
                "post_content" to content
            )
            if (fid != 0) params["fid"] = fid.toString()
            if (tid > 0L) params["tid"] = tid.toString()
            if (pid > 0L) params["pid"] = pid.toString()
            if (subject.isNotBlank()) params["post_subject"] = subject
            if (attachments.isNotBlank()) {
                params["attachments"] = attachments
                params["attachments_check"] = attachmentsCheck
            }
            if (anonymous) params["anony"] = "1"

            val raw = executeRequest("${baseUrl()}/post.php", params)
            val json = parseNgaJson(raw)
            val err = extractErrorMessage(json)
            if (json.has("error") && !err.isNullOrBlank()) {
                throw IllegalStateException(err)
            }
            val msg = json.optJSONObject("data")?.optString("0").orEmpty()
            msg.ifBlank { "发布成功" }
        }
    }

    suspend fun votePost(tid: Long, pid: Long, isUp: Boolean = true): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "topic_recommend",
                "__act" to "add",
                "__inchst" to "UTF8",
                "__output" to "11",
                "raw" to "3",
                "tid" to tid.toString(),
                "pid" to pid.toString(),
                "value" to if (isUp) "1" else "-1"
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val err = extractErrorMessage(json)
            if (json.has("error") && !err.isNullOrBlank()) throw IllegalStateException(err)
            json.optJSONObject("data")?.optString("0")?.takeIf { it.isNotBlank() } ?: "操作成功"
        }
    }

    suspend fun toggleFavorite(tid: Long, add: Boolean = true): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "topic_favor",
                "__act" to "topic_favor",
                "__inchst" to "UTF8",
                "__output" to "11",
                "raw" to "3",
                "action" to if (add) "add" else "del",
                "tid" to tid.toString()
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val err = extractErrorMessage(json)
            if (json.has("error") && !err.isNullOrBlank()) throw IllegalStateException(err)
            json.optJSONObject("data")?.optString("0")?.takeIf { it.isNotBlank() }
                ?: if (add) "已收藏主题" else "已取消收藏"
        }
    }

    suspend fun checkIn(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "check_in",
                "__act" to "check_in",
                "__inchst" to "UTF8",
                "__output" to "11"
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val err = extractErrorMessage(json)
            if (json.has("error") && !err.isNullOrBlank()) throw IllegalStateException(err)
            json.optJSONObject("data")?.optString("0")?.takeIf { it.isNotBlank() } ?: "签到成功"
        }
    }

    suspend fun fetchUserProfile(uid: String): Result<NgaAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "ucp",
                "__act" to "get",
                "__inchst" to "UTF8",
                "__output" to "11",
                "uid" to uid
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val data = json.optJSONObject("data")?.optJSONObject("0")
                ?: throw IllegalStateException(extractErrorMessage(json) ?: "获取用户资料失败")

            val existing = prefs.getAccounts().firstOrNull { it.uid == uid }
            val moneyCopper = data.optLong("money", 0L)
            val gold = moneyCopper / 10000
            val silver = (moneyCopper % 10000) / 100
            val moneyText = if (gold > 0) "${gold}金 ${silver}银" else "${silver}银"
            val rvrc = String.format(Locale.US, "%.1f", data.optDouble("rvrc", 0.0) / 10.0)

            NgaAccount(
                uid = uid,
                cid = existing?.cid.orEmpty(),
                username = data.optString("username", "UID $uid"),
                avatarUrl = parseNgaAvatar(data.opt("avatar")),
                reputation = data.optString("posts", "-"),
                moneyText = moneyText,
                rvrc = rvrc
            )
        }
    }

    suspend fun fetchThreadCoverImages(tid: Long): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val detail = fetchThreadDetail(tid = tid, page = 1).getOrNull() ?: return@runCatching emptyList()
            val firstFloor = detail.floors.firstOrNull() ?: return@runCatching emptyList()
            val blocks = BbCodeParser.parse(firstFloor.content, firstFloor.attachImages)
            blocks.filterIsInstance<com.ngalite.app.util.BbBlock.Image>()
                .map { it.url }
                .distinct()
                .take(3)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchFavoriteForums(): Result<List<ForumBoard>> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "forum_favor2",
                "__act" to "forum_favor",
                "action" to "get",
                "__inchst" to "UTF8",
                "__output" to "11"
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val data0 = json.optJSONObject("data")?.opt("0")
            val result = mutableListOf<ForumBoard>()

            fun parseOne(o: JSONObject) {
                val fid = o.optInt("fid", 0)
                val name = BbCodeParser.decodeEntities(o.optString("name", "")).trim()
                if (fid != 0 && name.isNotEmpty()) {
                    result.add(
                        ForumBoard(
                            fid = fid,
                            name = name,
                            subtitle = "云端收藏 · FID $fid",
                            code = name.take(1),
                            isPinned = true
                        )
                    )
                }
            }

            when (data0) {
                is JSONObject -> data0.keys().forEach { k -> data0.optJSONObject(k)?.let(::parseOne) }
                is JSONArray -> for (i in 0 until data0.length()) data0.optJSONObject(i)?.let(::parseOne)
            }
            result
        }
    }

    suspend fun toggleFavoriteForum(fid: Int, add: Boolean): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "forum_favor2",
                "__act" to "forum_favor",
                "action" to if (add) "add" else "del",
                "fid" to fid.toString(),
                "__inchst" to "UTF8",
                "__output" to "11"
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val err = extractErrorMessage(json)
            if (json.has("error") && !err.isNullOrBlank()) throw IllegalStateException(err)
            if (add) "已收藏版块" else "已取消收藏版块"
        }
    }

    suspend fun fetchNotifications(): Result<List<NotificationItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val params = linkedMapOf(
                "__lib" to "noti",
                "__act" to "get_all",
                "__inchst" to "UTF8",
                "__output" to "11"
            )
            val raw = executeRequest("${baseUrl()}/nuke.php", params)
            val json = parseNgaJson(raw)
            val data = json.optJSONObject("data")?.optJSONObject("0")
                ?: return@runCatching emptyList()

            val items = mutableListOf<NotificationItem>()
            val replyArr = data.optJSONArray("0")
            if (replyArr != null) {
                val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
                for (i in 0 until replyArr.length()) {
                    val o = replyArr.optJSONObject(i) ?: continue
                    val type = o.optInt("0", 1)
                    val fromUser = o.optString("2", "坛友")
                    val subject = BbCodeParser.decodeEntities(o.optString("5", "查看主题"))
                    val tid = o.optLong("6", 0L)
                    val pid = o.optLong("7", 0L)
                    val ts = o.optLong("9", 0L) * 1000L
                    val typeLabel = when (type) {
                        1 -> "回复了你的主题"
                        2 -> "引用了你的回复"
                        3 -> "在你的楼层贴条"
                        7 -> "提到了你"
                        else -> "新动态"
                    }
                    items.add(
                        NotificationItem(
                            id = "${tid}_${pid}_$i",
                            typeLabel = typeLabel,
                            fromUser = fromUser,
                            tid = tid,
                            pid = pid,
                            subject = subject,
                            timeText = if (ts > 0) fmt.format(Date(ts)) else ""
                        )
                    )
                }
            }
            items
        }
    }

    private fun parseNgaAvatar(node: Any?): String {
        if (node == null || node == JSONObject.NULL) return ""
        var raw = when (node) {
            is JSONObject -> {
                node.optString("0").ifBlank {
                    node.keys().asSequence()
                        .mapNotNull { k -> node.optString(k).takeIf { it.startsWith("http") || it.startsWith("//") } }
                        .firstOrNull().orEmpty()
                }
            }
            is String -> node.trim()
            else -> ""
        }
        if (raw.startsWith("{")) {
            val parsed = runCatching { JSONObject(raw) }.getOrNull()
            if (parsed != null) {
                raw = parsed.optString("0").ifBlank {
                    parsed.keys().asSequence()
                        .mapNotNull { k -> parsed.optString(k).takeIf { it.startsWith("http") || it.startsWith("//") } }
                        .firstOrNull().orEmpty()
                }
            }
        }
        // NGA sometimes appends /*...*/ metadata after avatar URL
        raw = raw.substringBefore("/*").trim()
        return when {
            raw.startsWith("https://") -> raw
            raw.startsWith("http://") -> raw.replaceFirst("http://", "https://")
            raw.startsWith("//") -> "https:$raw"
            else -> ""
        }
    }

    companion object {
        private const val USER_AGENT = "Nga_Official/90801 (Android; NgaLite)"

        fun formatRelativeTime(epochSec: Long): String {
            if (epochSec <= 0L) return ""
            val diff = (System.currentTimeMillis() / 1000L) - epochSec
            return when {
                diff < 60 -> "刚刚"
                diff < 3600 -> "${diff / 60} 分钟前"
                diff < 86400 -> "${diff / 3600} 小时前"
                else -> SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(epochSec * 1000L))
            }
        }
    }
}
