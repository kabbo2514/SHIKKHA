package com.nctb.learn.core.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String = "",
    val email: String? = null,
    val username: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("school_name") val schoolName: String = "",
    val city: String = "",
    @SerialName("phone_number") val phoneNumber: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    val medium: String = "bangla",
    val status: String = "pending",
    @SerialName("can_watch_videos") val canWatchVideos: Boolean = false,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class Subject(
    val id: Long = 0,
    @SerialName("name_bn") val nameBn: String = "",
    @SerialName("name_en") val nameEn: String = "",
    val code: String = ""
)

@Serializable
data class Chapter(
    val id: Long = 0,
    @SerialName("subject_id") val subjectId: Long = 0,
    @SerialName("class_level") val classLevel: Int = 9,
    @SerialName("name_bn") val nameBn: String = "",
    @SerialName("name_en") val nameEn: String = "",
    val position: Int = 0
)

@Serializable
data class McqQuestion(
    val id: Long = 0,
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("question_bn") val questionBn: String = "",
    @SerialName("question_en") val questionEn: String? = null,
    val options: List<String> = emptyList(),
    val marks: Int = 1,
    val difficulty: String = "medium",
    @SerialName("source_citation") val sourceCitation: String? = null
)

@Serializable
data class PracticeResult(
    val correct: Boolean = false,
    @SerialName("correct_index") val correctIndex: Int = 0,
    @SerialName("explanation_bn") val explanationBn: String? = null,
    @SerialName("explanation_en") val explanationEn: String? = null
)

@Serializable
data class Mistake(
    @SerialName("question_id") val questionId: Long,
    @SerialName("chosen_index") val chosenIndex: Int = 0,
    @SerialName("question_bn") val questionBn: String = "",
    val options: List<String> = emptyList(),
    @SerialName("correct_index") val correctIndex: Int = 0,
    @SerialName("explanation_bn") val explanationBn: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AttemptLite(
    val id: Long = 0,
    @SerialName("is_correct") val isCorrect: Boolean = false
)

@Serializable
data class CqQuestion(
    val id: Long,
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("stem_bn") val stemBn: String = "",
    @SerialName("sub_questions") val subQuestions: List<String> = emptyList(),
    @SerialName("model_answers") val modelAnswers: List<String> = emptyList(),
    val marks: Int = 10
)

@Serializable
data class Exam(
    val id: Long = 0,
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("title_bn") val titleBn: String = "",
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("question_count") val questionCount: Int = 10,
    @SerialName("duration_minutes") val durationMinutes: Int = 15,
    @SerialName("marks_per_question") val marksPerQuestion: Int = 1,
    @SerialName("passing_percent") val passingPercent: Int = 40
)

@Serializable
data class ExamStart(
    @SerialName("attempt_id") val attemptId: Long = 0,
    @SerialName("duration_minutes") val durationMinutes: Int = 15,
    @SerialName("passing_percent") val passingPercent: Int = 40,
    val questions: List<McqQuestion> = emptyList()
)

@Serializable
data class ExamResult(
    val score: Int = 0,
    @SerialName("max_score") val maxScore: Int = 0,
    val correct: Int = 0,
    val answered: Int = 0,
    val total: Int = 0
)

// ---------- statistics (supabase/stats.sql) ----------

@Serializable
data class PracticeLogEntry(
    @SerialName("attempt_id") val attemptId: Long = 0,
    @SerialName("question_id") val questionId: Long = 0,
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("subject_id") val subjectId: Long = 0,
    @SerialName("is_correct") val isCorrect: Boolean = false,
    @SerialName("seconds_spent") val secondsSpent: Int = 0,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class PracticeLogResponse(val attempts: List<PracticeLogEntry> = emptyList())

@Serializable
data class ExamLogEntry(
    @SerialName("attempt_id") val attemptId: Long = 0,
    @SerialName("exam_id") val examId: Long = 0,
    @SerialName("title_bn") val titleBn: String = "",
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("chapter_id") val chapterId: Long = 0,
    @SerialName("subject_id") val subjectId: Long = 0,
    val score: Int = 0,
    @SerialName("max_score") val maxScore: Int = 0,
    @SerialName("submitted_at") val submittedAt: String? = null,
    val status: String = "submitted"
)

@Serializable
data class ExamLogResponse(val attempts: List<ExamLogEntry> = emptyList())

@Serializable
data class LeaderRow(
    @SerialName("display_name") val displayName: String = "",
    @SerialName("class_level") val classLevel: Int = 9,
    val xp: Long = 0,
    @SerialName("rnk") val rank: Int = 0
)

// ---------- admin ----------

@Serializable
data class AdminRoleResponse(val role: String = "student")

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
    val label: String
        get() = "$subjectBn · $nameBn (Class $classLevel)"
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

@Serializable
data class NewProfileMeta(val unused: String = "")
