package com.seniorenlauncher.data.model

data class SmsMessage(
    val id: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val isSent: Boolean,
    val isRead: Boolean,
    /** Local file of the picture in this Telegram message (downloaded), or null. */
    val imagePath: String? = null,
    /** That picture is still being downloaded. */
    val imageLoading: Boolean = false,
    /** TDLib's file id of the video in this Telegram message (downloaded when it is played), or null. */
    val videoFileId: Int? = null
)

data class Conversation(
    val address: String,
    val snippet: String,
    val date: Long,
    val contactName: String? = null,
    val threadId: Long = 0,
    val isRead: Boolean = true,
    val unreadCount: Int = 0
)
