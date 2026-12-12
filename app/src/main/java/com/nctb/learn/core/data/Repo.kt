package com.nctb.learn.core.data

import com.nctb.learn.core.network.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.result.PostgrestResult
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.upload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * Everything the app asks the backend for.
 * The backend (Postgres + RLS + RPCs) decides permissions and scores.
 */
object Repo {

    /**
     * supabase-kt's decodeSingle() expects a JSON array, so every RPC that returns
     * a single JSON object (start_exam, record_practice_answer, my_exam_log, ...)
     * failed with "Expected start of the array '[', but had '{'".
     * These helpers decode either shape, and drop unknown columns.
     */
    private val appJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    /** Strips JSON-string wrapping, e.g. the body being "{\"...\"}" as a string. */
    private fun unwrapBody(raw: String?): String {
        var text = raw?.trim().orEmpty()
        var guard = 0
        while (guard < 3 && text.length > 1 && text.startsWith("\"") && text.endsWith("\"")) {
            text = appJson.decodeFromString<String>(text).trim()
            guard++
        }
        return text
    }

    private inline fun <reified T> parseOneOrFirst(raw: String?): T {
        val text = unwrapBody(raw)
        require(text.isNotEmpty()) { "The server returned an empty response." }
        if (text.startsWith("[")) {
            return appJson.decodeFromString<List<T>>(text).firstOrNull()
                ?: throw IllegalStateException("The server returned an empty list.")
        }
        return appJson.decodeFromString<T>(text)
    }

    private inline fun <reified T> PostgrestResult.decodeOne(): T = parseOneOrFirst<T>(data)

    suspend fun signUp(
        email: String,
        password: String,
        username: String,
        fullName: String,
        schoolName: String,
        city: String,
        phoneNumber: String,
        classLevel: Int,
        medium: String
    ): Boolean {
        supabase.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("username", username)
                put("full_name", fullName)
                put("display_name", fullName)
                put("school_name", schoolName)
                put("city", city)
                put("phone_number", phoneNumber)
                put("class_level", classLevel)
                put("medium", medium)
            }
        }
        // false means "email confirmation is ON, check your inbox first"
        return supabase.auth.currentSessionOrNull() != null
    }

    suspend fun signIn(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() = supabase.auth.signOut()

    /**
     * On a cold start Supabase Auth reads the saved session from disk in a
     * background job. Checking [isSignedIn] before this returns is always
     * "signed out", even when the user really is logged in — so every screen
     * that decides between login and the app must await this first.
     */
    suspend fun awaitAuthReady() = supabase.auth.awaitInitialization()

    fun isSignedIn(): Boolean = supabase.auth.currentSessionOrNull() != null

    suspend fun myProfile(): Profile? {
        val uid = supabase.auth.currentUserOrNull()?.id ?: return null
        return runCatching {
            supabase.from("profiles").select {
                filter { eq("id", uid) }
            }.decodeOne<Profile>()
        }.getOrNull()
    }

    suspend fun subjects(): List<Subject> =
        supabase.from("subjects").select { order("id", Order.ASCENDING) }.decodeList<Subject>()

    suspend fun allChapters(classLevel: Int): List<Chapter> =
        supabase.from("chapters").select {
            filter { eq("class_level", classLevel) }
            order("position", Order.ASCENDING)
        }.decodeList<Chapter>()

    suspend fun chapters(subjectId: Long, classLevel: Int): List<Chapter> =
        supabase.from("chapters").select {
            filter {
                eq("subject_id", subjectId)
                eq("class_level", classLevel)
            }
            order("position", Order.ASCENDING)
        }.decodeList<Chapter>()

    suspend fun questionsForChapter(chapterId: Long, limit: Int = 20): List<McqQuestion> =
        supabase.from("mcq_questions").select {
            filter {
                eq("chapter_id", chapterId)
                eq("review_status", "approved")
            }
            limit(limit.toLong())
        }.decodeList<McqQuestion>()

    /** Server checks the answer and stores an idempotent attempt row. */
    suspend fun answer(questionId: Long, chosen: Int, seconds: Int): PracticeResult =
        supabase.postgrest.rpc(
            "record_practice_answer",
            buildJsonObject {
                put("p_question_id", questionId)
                put("p_chosen", chosen)
                put("p_seconds", seconds)
                put("p_client_event_id", UUID.randomUUID().toString())
            }
        ).decodeOne<PracticeResult>()

    suspend fun practiceLog(): List<PracticeLogEntry> = runCatching {
        supabase.postgrest.rpc("my_practice_log")
            .decodeOne<PracticeLogResponse>().attempts
    }.getOrDefault(emptyList())

    suspend fun examLog(): List<ExamLogEntry> = runCatching {
        supabase.postgrest.rpc("my_exam_log")
            .decodeOne<ExamLogResponse>().attempts
    }.getOrDefault(emptyList())

    suspend fun practiceLogStrict(): List<PracticeLogEntry> =
        supabase.postgrest.rpc("my_practice_log")
            .decodeOne<PracticeLogResponse>().attempts

    suspend fun myAttempts(limit: Int = 500): List<AttemptLite> {
        val uid = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        return supabase.from("practice_attempts").select {
            filter { eq("user_id", uid) }
            limit(limit.toLong())
        }.decodeList<AttemptLite>()
    }

    suspend fun mistakes(): List<Mistake> =
        supabase.from("v_mistakes").select { limit(100L) }.decodeList<Mistake>()

    suspend fun cqs(): List<CqQuestion> =
        supabase.from("cq_questions").select {
            filter { eq("review_status", "approved") }
            limit(50L)
        }.decodeList<CqQuestion>()

    suspend fun exams(): List<Exam> =
        supabase.from("exams").select {
            filter { eq("is_published", true) }
        }.decodeList<Exam>()

    suspend fun startExam(examId: Long): ExamStart =
        supabase.postgrest.rpc(
            "start_exam",
            buildJsonObject { put("p_exam_id", examId) }
        ).decodeOne<ExamStart>()

    suspend fun submitExam(attemptId: Long, answers: Map<Long, Int>): ExamResult {
        val answerObject = buildJsonObject {
            answers.forEach { (questionId, index) -> put(questionId.toString(), index) }
        }
        return supabase.postgrest.rpc(
            "submit_exam",
            buildJsonObject {
                put("p_attempt_id", attemptId)
                put("p_answers", answerObject)
            }
        ).decodeOne<ExamResult>()
    }

    /** p_period: today | week | all. Errors bubble up so the screen can show them. */
    suspend fun leaderboard(period: String = "week"): List<LeaderRow> =
        supabase.postgrest.rpc(
            "leaderboard",
            buildJsonObject { put("p_period", period) }
        ).decodeList<LeaderRow>()

    // ------------------------------------------------------------------
    // Admin. Every call lands on a SECURITY DEFINER function that checks
    // is_admin() server side, so hiding the tab is only cosmetic.
    // ------------------------------------------------------------------

    suspend fun myRole(): String = runCatching {
        supabase.postgrest.rpc("admin_my_role").decodeOne<AdminRoleResponse>().role
    }.getOrDefault("student")

    suspend fun adminUsers(search: String = ""): List<AdminUser> =
        supabase.postgrest.rpc(
            "admin_list_users",
            buildJsonObject { put("p_search", search) }
        ).decodeOne<AdminUsersResponse>().users

    suspend fun adminSetUserStatus(userId: String, status: String) {
        supabase.postgrest.rpc(
            "admin_set_user_status",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_status", status)
            }
        )
    }

    suspend fun adminSetRole(userId: String, role: String) {
        supabase.postgrest.rpc(
            "admin_set_role",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_role", role)
            }
        )
    }

    suspend fun adminChapters(): List<ChapterOption> =
        supabase.postgrest.rpc("admin_chapters").decodeOne<AdminChaptersResponse>().chapters

    suspend fun adminQuestions(chapterId: Long? = null, search: String = ""): List<AdminQuestion> =
        supabase.postgrest.rpc(
            "admin_list_mcqs",
            buildJsonObject {
                put("p_chapter_id", chapterId?.let { JsonPrimitive(it) } ?: JsonNull)
                put("p_search", search)
            }
        ).decodeOne<AdminQuestionsResponse>().questions

    suspend fun adminQuestion(id: Long): AdminQuestion =
        supabase.postgrest.rpc("admin_get_mcq", buildJsonObject { put("p_id", id) })
            .decodeOne<AdminQuestionResponse>().question

    suspend fun adminSaveQuestion(
        id: Long?,
        chapterId: Long,
        questionBn: String,
        questionEn: String,
        options: List<String>,
        correctIndex: Int,
        explanationBn: String,
        explanationEn: String,
        difficulty: String,
        marks: Int,
        reviewStatus: String
    ): Long = supabase.postgrest.rpc(
        "admin_save_mcq",
        buildJsonObject {
            put("p_id", id?.let { JsonPrimitive(it) } ?: JsonNull)
            put("p_chapter_id", chapterId)
            put("p_question_bn", questionBn)
            put("p_question_en", questionEn.ifBlank { null })
            put("p_options", JsonArray(options.map { JsonPrimitive(it) }))
            put("p_correct_index", correctIndex)
            put("p_explanation_bn", explanationBn.ifBlank { null })
            put("p_explanation_en", explanationEn.ifBlank { null })
            put("p_difficulty", difficulty)
            put("p_marks", marks)
            put("p_review_status", reviewStatus)
        }
    ).decodeOne<IdResponse>().id

    suspend fun adminDeleteQuestion(id: Long) {
        supabase.postgrest.rpc("admin_delete_mcq", buildJsonObject { put("p_id", id) })
    }

    suspend fun adminCqs(chapterId: Long? = null): List<AdminCq> =
        supabase.postgrest.rpc(
            "admin_list_cqs",
            buildJsonObject { put("p_chapter_id", chapterId?.let { JsonPrimitive(it) } ?: JsonNull) }
        ).decodeOne<AdminCqsResponse>().questions

    suspend fun adminCq(id: Long): AdminCq =
        supabase.postgrest.rpc("admin_get_cq", buildJsonObject { put("p_id", id) })
            .decodeOne<AdminCqResponse>().question

    suspend fun adminSaveCq(
        id: Long?,
        chapterId: Long,
        stemBn: String,
        subQuestions: List<String>,
        modelAnswers: List<String>,
        marks: Int,
        reviewStatus: String
    ): Long = supabase.postgrest.rpc(
        "admin_save_cq",
        buildJsonObject {
            put("p_id", id?.let { JsonPrimitive(it) } ?: JsonNull)
            put("p_chapter_id", chapterId)
            put("p_stem_bn", stemBn)
            put("p_sub_questions", JsonArray(subQuestions.map { JsonPrimitive(it) }))
            put("p_model_answers", JsonArray(modelAnswers.map { JsonPrimitive(it) }))
            put("p_marks", marks)
            put("p_review_status", reviewStatus)
        }
    ).decodeOne<IdResponse>().id

    suspend fun adminDeleteCq(id: Long) {
        supabase.postgrest.rpc("admin_delete_cq", buildJsonObject { put("p_id", id) })
    }

    // ---------------- Extended Release foundation ----------------

    /** Total XP from the server ledger — never computed on the client. */
    suspend fun xpTotal(): Long = supabase.postgrest.rpc("my_xp_info")
        .decodeList<XpRow>()
        .firstOrNull()?.xp ?: 0L

    suspend fun notifications(limit: Int = 50): List<NotificationItem> =
        supabase.postgrest.rpc(
            "my_notifications",
            buildJsonObject { put("p_limit", limit) }
        ).decodeList<NotificationItem>()

    suspend fun markNotificationsRead(ids: List<Long>? = null) {
        supabase.postgrest.rpc(
            "mark_notifications_read",
            buildJsonObject {
                put(
                    "p_ids",
                    if (ids == null) JsonNull else JsonArray(ids.map { JsonPrimitive(it) })
                )
            }
        )
    }

    suspend fun prefs(): NotificationPrefs =
        supabase.postgrest.rpc("my_prefs").decodeOne<NotificationPrefs>()

    suspend fun setPref(key: String, value: Boolean): NotificationPrefs =
        supabase.postgrest.rpc(
            "set_notification_pref",
            buildJsonObject {
                put("p_key", key)
                put("p_value", value)
            }
        ).decodeOne<NotificationPrefs>()

    /** Registers this device for push. Called once FCM hands us a token. */
    suspend fun registerDeviceToken(token: String, lockScreenPreview: Boolean) {
        supabase.postgrest.rpc(
            "register_device_token",
            buildJsonObject {
                put("p_token", token)
                put("p_lock_screen_preview", lockScreenPreview)
            }
        )
    }

    suspend fun auditLog(limit: Int = 100): List<AuditEntry> =
        supabase.postgrest.rpc(
            "admin_audit_log",
            buildJsonObject { put("p_limit", limit) }
        ).decodeList<AuditEntry>()

    suspend fun logAdminAction(
        action: String,
        targetType: String? = null,
        targetId: String? = null
    ) {
        supabase.postgrest.rpc(
            "log_admin_action",
            buildJsonObject {
                put("p_action", action)
                put("p_target_type", targetType?.let { JsonPrimitive(it) } ?: JsonNull)
                put("p_target_id", targetId?.let { JsonPrimitive(it) } ?: JsonNull)
            }
        )
    }

    // ---------------- Friends (Phase B) ----------------

    suspend fun searchStudents(query: String): List<StudentRow> =
        supabase.postgrest.rpc(
            "search_students",
            buildJsonObject { put("p_query", query) }
        ).decodeList<StudentRow>()

    /** Returns sent | accepted | already_friends | already_sent. */
    suspend fun sendFriendRequest(username: String): String =
        supabase.postgrest.rpc(
            "send_friend_request",
            buildJsonObject { put("p_username", username) }
        ).decodeOne<String>()

    suspend fun respondFriendRequest(id: Long, accept: Boolean): String =
        supabase.postgrest.rpc(
            "respond_friend_request",
            buildJsonObject {
                put("p_id", id)
                put("p_accept", accept)
            }
        ).decodeOne<String>()

    suspend fun cancelFriendRequest(id: Long) {
        supabase.postgrest.rpc(
            "cancel_friend_request",
            buildJsonObject { put("p_id", id) }
        )
    }

    suspend fun unfriend(userId: String) {
        supabase.postgrest.rpc("unfriend", buildJsonObject { put("p_user", userId) })
    }

    suspend fun friends(): List<FriendRow> =
        supabase.postgrest.rpc("my_friends").decodeList<FriendRow>()

    suspend fun friendRequests(): List<FriendRequestRow> =
        supabase.postgrest.rpc("friend_requests").decodeList<FriendRequestRow>()

    suspend fun blockUser(userId: String) {
        supabase.postgrest.rpc("block_user", buildJsonObject { put("p_user", userId) })
    }

    suspend fun unblockUser(userId: String) {
        supabase.postgrest.rpc("unblock_user", buildJsonObject { put("p_user", userId) })
    }

    suspend fun blockedUsers(): List<BlockedRow> =
        supabase.postgrest.rpc("blocked_users").decodeList<BlockedRow>()

    // ---------------- Chat (Phase C) ----------------

    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    suspend fun chatThread(userId: String): List<ChatMessage> =
        supabase.postgrest.rpc(
            "chat_thread",
            buildJsonObject { put("p_user", userId) }
        ).decodeList<ChatMessage>()

    /**
     * The server checks friendship, blocks and account status before storing.
     *
     * chat_send() returns bigint, and PostgREST answers a scalar function with a
     * bare JSON number ("5"), not an object — decoding it as IdResponse threw
     * "Expected start of the object" on every send while the row was in fact
     * stored. Scalar RPCs must be decoded as scalars.
     */
    suspend fun sendChatMessage(
        toUserId: String,
        body: String?,
        mediaUrl: String? = null,
        mediaKind: String? = null
    ): Long = supabase.postgrest.rpc(
        "chat_send",
        buildJsonObject {
            put("p_to", toUserId)
            put("p_body", body)
            put("p_media_url", mediaUrl)
            put("p_media_kind", mediaKind)
        }
    ).decodeOne<Long>()

    /**
     * Uploads an attachment to the public chat-media bucket, under this user's
     * own folder, and returns its public URL. The bucket policy only allows a
     * signed-in user to write inside their own uid folder.
     */
    suspend fun uploadChatMedia(bytes: ByteArray, extension: String): String {
        val uid = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("You are not signed in.")
        val path = "$uid/${UUID.randomUUID()}.$extension"
        val bucket = supabase.storage.from("chat-media")
        bucket.upload(path, bytes)
        return bucket.publicUrl(path)
    }

    /** Files a report; the server notifies every admin. */
    suspend fun reportUser(userId: String, reason: String, details: String? = null): Long =
        supabase.postgrest.rpc(
            "report_user",
            buildJsonObject {
                put("p_user", userId)
                put("p_reason", reason)
                put("p_details", details?.let { JsonPrimitive(it) } ?: JsonNull)
            }
        ).decodeOne<Long>()
}
