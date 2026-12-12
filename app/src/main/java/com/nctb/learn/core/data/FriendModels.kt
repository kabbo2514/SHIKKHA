package com.nctb.learn.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Phase B — friends, blocking and reports.
 *
 * Every row here comes from a security-definer function: the client can read
 * its own relationships but can never insert or change one directly.
 */

@Serializable
data class StudentRow(
    val id: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    /** none | friends | request_sent | request_received | blocked */
    val relationship: String = "none"
)

@Serializable
data class FriendRow(
    val id: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("friends_since") val friendsSince: String? = null
)

@Serializable
data class FriendRequestRow(
    val id: Long = 0,
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    /** incoming | outgoing */
    val direction: String = "incoming",
    @SerialName("created_at") val createdAt: String? = null
) {
    val isIncoming: Boolean get() = direction == "incoming"
}

@Serializable
data class BlockedRow(
    val id: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("blocked_at") val blockedAt: String? = null
)
