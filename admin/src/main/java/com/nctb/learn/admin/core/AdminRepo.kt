package com.nctb.learn.admin.core

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.result.PostgrestResult
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Every call here is one of the admin_* Postgres functions from admin.sql.
 * supabase/open_admin.sql re-creates them so any signed-in account is allowed;
 * the server is still the thing that enforces it.
 */
object AdminRepo {

    /**
     * The admin_* functions return a single JSON object such as {"users": [...]},
     * so the body is decoded here: supabase-kt's decodeSingle() expects a JSON
     * array, and extra columns the app does not declare must not break a screen.
     */
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private fun <T> PostgrestResult.decodeBody(deserializer: DeserializationStrategy<T>): T =
        json.decodeFromString(deserializer, data)

    suspend fun signIn(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() = supabase.auth.signOut()

    /**
     * Waits for Auth to finish reading the saved session from disk. Without this
     * a cold start always looks signed out, even for a logged-in admin.
     */
    suspend fun awaitAuthReady() = supabase.auth.awaitInitialization()

    fun isSignedIn(): Boolean = supabase.auth.currentSessionOrNull() != null

    fun email(): String? = supabase.auth.currentUserOrNull()?.email

    suspend fun users(search: String = ""): List<AdminUser> =
        supabase.postgrest.rpc(
            "admin_list_users",
            buildJsonObject { put("p_search", search) }
        ).decodeBody(AdminUsersResponse.serializer()).users

    suspend fun setUserStatus(userId: String, status: String) {
        supabase.postgrest.rpc(
            "admin_set_user_status",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_status", status)
            }
        )
    }

    suspend fun setRole(userId: String, role: String) {
        supabase.postgrest.rpc(
            "admin_set_role",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_role", role)
            }
        )
    }

    suspend fun chapters(): List<ChapterOption> =
        supabase.postgrest.rpc("admin_chapters")
            .decodeBody(AdminChaptersResponse.serializer()).chapters

    suspend fun questions(chapterId: Long? = null, search: String = ""): List<AdminQuestion> =
        supabase.postgrest.rpc(
            "admin_list_mcqs",
            buildJsonObject {
                put("p_chapter_id", chapterId?.let { JsonPrimitive(it) } ?: JsonNull)
                put("p_search", search)
            }
        ).decodeBody(AdminQuestionsResponse.serializer()).questions

    suspend fun question(id: Long): AdminQuestion =
        supabase.postgrest.rpc("admin_get_mcq", buildJsonObject { put("p_id", id) })
            .decodeBody(AdminQuestionResponse.serializer()).question

    suspend fun saveQuestion(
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
            put("p_id", id?.let { JsonPrimitive(it) } ?: JsonNull)
        }
    ).decodeBody(IdResponse.serializer()).id

    suspend fun deleteQuestion(id: Long) {
        supabase.postgrest.rpc("admin_delete_mcq", buildJsonObject { put("p_id", id) })
    }

    suspend fun cqs(chapterId: Long? = null): List<AdminCq> =
        supabase.postgrest.rpc(
            "admin_list_cqs",
            buildJsonObject { put("p_chapter_id", chapterId?.let { JsonPrimitive(it) } ?: JsonNull) }
        ).decodeBody(AdminCqsResponse.serializer()).questions

    suspend fun cq(id: Long): AdminCq =
        supabase.postgrest.rpc("admin_get_cq", buildJsonObject { put("p_id", id) })
            .decodeBody(AdminCqResponse.serializer()).question

    suspend fun saveCq(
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
            put("p_chapter_id", chapterId)
            put("p_stem_bn", stemBn)
            put("p_sub_questions", JsonArray(subQuestions.map { JsonPrimitive(it) }))
            put("p_model_answers", JsonArray(modelAnswers.map { JsonPrimitive(it) }))
            put("p_marks", marks)
            put("p_review_status", reviewStatus)
            put("p_id", id?.let { JsonPrimitive(it) } ?: JsonNull)
        }
    ).decodeBody(IdResponse.serializer()).id

    suspend fun deleteCq(id: Long) {
        supabase.postgrest.rpc("admin_delete_cq", buildJsonObject { put("p_id", id) })
    }
}
