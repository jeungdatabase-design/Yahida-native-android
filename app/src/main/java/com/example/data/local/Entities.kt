package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.domain.model.ExamReviewItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val role: String,
    val name: String,
    val nis: String,
    val kelas: String,
    val status: String,
    val email: String,
    val mustChange: Boolean,
    val isAdmin: Boolean,
    val lastCourse: String?
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cat: String,
    val kelas: String,
    val createdAt: Long,
    val isActive: Boolean = true
)

@Entity(tableName = "materi")
data class MateriEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val pos: Int,
    val title: String,
    val body: String,
    val video: String,
    val pdf: String,
    val pdfName: String,
    val slideUrl: String = "",
    val imageUrl: String = "",
    val audioUrl: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "progress", primaryKeys = ["userId", "materiId"])
data class ProgressEntity(
    val userId: String,
    val courseId: String,
    val materiId: String
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseId: String,
    val due: String,
    val descr: String,
    val late: Boolean
)

@Entity(tableName = "submissions")
data class SubmissionEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val userId: String,
    val text: String,
    val at: Long,
    val grade: Int?,
    val fb: String
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String,
    val title: String,
    val courseId: String,
    val dateOpen: String,
    val dateUntil: String,
    val dur: Int,
    val rev: Boolean,
    val qcount: Int,
    val isActive: Boolean = true
)

@Entity(tableName = "exam_questions")
data class ExamQuestionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val pos: Int,
    val q: String,
    val options: List<String>,
    val answer: Int
)

@Entity(tableName = "exam_attempts", primaryKeys = ["userId", "examId"])
data class ExamAttemptEntity(
    val examId: String,
    val userId: String,
    val startedAt: Long,
    val ans: Map<Int, Int>
)

@Entity(tableName = "results")
data class ResultEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val userId: String,
    val score: Int,
    val ok: Int,
    val total: Int,
    val at: Long,
    val rv: List<ExamReviewItem>?
)

@Entity(tableName = "threads")
data class ThreadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val by: String,
    val at: Long
)

@Entity(tableName = "replies")
data class ReplyEntity(
    @PrimaryKey val id: String,
    val threadId: String,
    val by: String,
    val text: String,
    val at: Long
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val at: Long,
    val by: String
)

@Entity(tableName = "pending_actions")
data class PendingActionEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val type: String, // "MARK_DONE" | "UNMARK_DONE"
    val userId: String,
    val courseId: String,
    val targetId: String,
    val createdAt: Long = System.currentTimeMillis()
)

class RoomConverters {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)

    private val intMapType = Types.newParameterizedType(
        Map::class.java,
        Integer::class.javaObjectType,
        Integer::class.javaObjectType
    )
    private val intMapAdapter = moshi.adapter<Map<Int, Int>>(intMapType)

    private val reviewListType = Types.newParameterizedType(List::class.java, ExamReviewItem::class.java)
    private val reviewListAdapter = moshi.adapter<List<ExamReviewItem>>(reviewListType)

    @TypeConverter
    fun fromStringList(value: List<String>?): String = stringListAdapter.toJson(value ?: emptyList())

    @TypeConverter
    fun toStringList(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else stringListAdapter.fromJson(value) ?: emptyList()

    @TypeConverter
    fun fromIntMap(value: Map<Int, Int>?): String = intMapAdapter.toJson(value ?: emptyMap())

    @TypeConverter
    fun toIntMap(value: String?): Map<Int, Int> =
        if (value.isNullOrBlank()) emptyMap() else intMapAdapter.fromJson(value) ?: emptyMap()

    @TypeConverter
    fun fromReviewList(value: List<ExamReviewItem>?): String? =
        value?.let { reviewListAdapter.toJson(it) }

    @TypeConverter
    fun toReviewList(value: String?): List<ExamReviewItem>? =
        if (value.isNullOrBlank()) null else reviewListAdapter.fromJson(value)
}
