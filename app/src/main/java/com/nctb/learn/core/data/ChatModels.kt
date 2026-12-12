package com.nctb.learn.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One row of a one-to-one chat, as returned by chat_thread(). */
@Serializable
data class ChatMessage(
    val id: Long = 0,
    @SerialName("sender_id") val senderId: String = "",
    val body: String? = null,
    @SerialName("media_url") val mediaUrl: String? = null,
    /** video | image */
    @SerialName("media_kind") val mediaKind: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
