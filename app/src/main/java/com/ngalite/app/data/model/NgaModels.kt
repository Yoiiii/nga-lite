package com.ngalite.app.data.model

data class ForumBoard(
    val fid: Int,
    val name: String,
    val subtitle: String,
    val code: String,
    val isPinned: Boolean = false
)

data class ThreadSummary(
    val tid: Long,
    val fid: Int,
    val boardName: String,
    val subject: String,
    val author: String,
    val authorId: Long,
    val postDate: Long,
    val lastPostDate: Long,
    val replies: Int,
    val recommend: Int = 0,
    val isDigest: Boolean = false,
    val isTop: Boolean = false,
    val hasAttachment: Boolean = false,
    val coverImages: List<String> = emptyList()
)

data class FloorComment(
    val author: String,
    val content: String,
    val postDate: String
)

data class PostFloor(
    val pid: Long,
    val lou: Int,
    val author: String,
    val authorId: Long,
    val avatarUrl: String,
    val postDate: String,
    val fromClient: String,
    val content: String,
    val score: Int,
    val isOp: Boolean,
    val isHot: Boolean = false,
    val comments: List<FloorComment> = emptyList(),
    val attachImages: List<String> = emptyList()
)

data class ThreadDetailResult(
    val tid: Long,
    val fid: Int,
    val subject: String,
    val boardName: String,
    val currentPage: Int,
    val totalPages: Int,
    val authorId: Long,
    val floors: List<PostFloor>
)

data class NotificationItem(
    val id: String,
    val typeLabel: String,
    val fromUser: String,
    val tid: Long,
    val pid: Long,
    val subject: String,
    val timeText: String
)

data class NgaAccount(
    val uid: String,
    val cid: String,
    val username: String = "UID $uid",
    val avatarUrl: String = "",
    val reputation: String = "-",
    val moneyText: String = "-",
    val rvrc: String = "-"
)

data class PostPreflight(
    val auth: String,
    val attachUrl: String,
    val fid: Int,
    val tid: Long
)

data class UploadedAttachment(
    val attachments: String,
    val attachmentsCheck: String,
    val url: String
)
