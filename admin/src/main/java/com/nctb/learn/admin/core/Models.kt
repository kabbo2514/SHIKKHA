package com.nctb.learn.admin.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AdminUser(
    val id: String,
    val email: String? = null,
    @SerialName("display_name") val displayName: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    val medium: String = "bangla",
    val status: String = "pending",
    val role: String = "student",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminUsersResponse(val users: List<AdminUser> = emptyList())

@Serializable
data class ChapterOption(
    val id: Long,
    @SerialName("name_bn") val nameBn: String = "",
    @SerialName("name_en") val nameEn: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    @SerialName("subject_bn") val subjectBn: String = "",
    @SerialName("subject_en") val subjectEn: String = ""
) {
    val label: String get() = "$subjectBn · $nameBn · Class $classLevel"
}

@Serializable
data class AdminChaptersResponse(val chapters: List<ChapterOption> = emptyList())

@Serializable
data class AdminQuestion(
    val id: Long = 0,
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("chapter_bn") val chapterBn: String = "",
    @SerialName("question_bn") val questionBn: String = "",
    @SerialName("question_en") val questionEn: String? = null,
    val options: List<String> = emptyList(),
    @SerialName("correct_index") val correctIndex: Int = 0,
    @SerialName("explanation_bn") val explanationBn: String? = null,
    @SerialName("explanation_en") val explanationEn: String? = null,
    val difficulty: String = "medium",
    val marks: Int = 1,
    @SerialName("review_status") val reviewStatus: String = "draft"
)

@Serializable
data class AdminQuestionsResponse(val questions: List<AdminQuestion> = emptyList())

@Serializable
data class AdminQuestionResponse(val question: AdminQuestion = AdminQuestion())

@Serializable
data class AdminCq(
    val id: Long = 0,
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("chapter_bn") val chapterBn: String = "",
    @SerialName("stem_bn") val stemBn: String = "",
    @SerialName("sub_questions") val subQuestions: List<String> = emptyList(),
    @SerialName("model_answers") val modelAnswers: List<String> = emptyList(),
    val marks: Int = 10,
    @SerialName("review_status") val reviewStatus: String = "draft"
)

@Serializable
data class AdminCqsResponse(val questions: List<AdminCq> = emptyList())

@Serializable
data class AdminCqResponse(val question: AdminCq = AdminCq())

@Serializable
data class IdResponse(val id: Long = 0)
