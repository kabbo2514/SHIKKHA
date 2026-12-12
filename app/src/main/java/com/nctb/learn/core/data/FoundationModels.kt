package com.nctb.learn.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/*
 * Models for the Extended Release foundation: XP, notifications, preferences,
 * and the admin audit trail. All of them are produced by security-definer
 * functions, never written straight from the client.
 */

@Serializable
data class XpRow(val xp: Long = 0)

@Serializable
data class NotificationItem(
    val id: Long = 0,
    val kind: String = "",
    val payload: JsonObject = JsonObject(emptyMap()),
    @SerialName("deep_link") val deepLink: String? = null,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    val isUnread: Boolean get() = readAt == null
}

@Serializable
data class NotificationPrefs(
    @SerialName("show_online") val showOnline: Boolean = true,
    @SerialName("show_message_text") val showMessageText: Boolean = false,
    @SerialName("quiet_hours") val quietHours: Boolean = false,
    @SerialName("push_social") val pushSocial: Boolean = true,
    @SerialName("push_matches") val pushMatches: Boolean = true,
    @SerialName("push_content") val pushContent: Boolean = true,
    @SerialName("push_reminders") val pushReminders: Boolean = true
)

@Serializable
data class AuditEntry(
    val id: Long = 0,
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("actor_role") val actorRole: String? = null,
    val action: String = "",
    @SerialName("target_type") val targetType: String? = null,
    @SerialName("target_id") val targetId: String? = null,
    val detail: JsonObject = JsonObject(emptyMap()),
    @SerialName("created_at") val createdAt: String? = null
)
