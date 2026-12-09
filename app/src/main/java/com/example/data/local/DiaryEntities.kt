package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateIso: String,
    val dayOfWeekIndex: Int, // 0 = Пн .. 5 = Сб
    val lessonNumber: Int,
    val timeRange: String,
    val subject: String,
    val teacher: String,
    val room: String,
    val homework: String,
    val homeworkDone: Boolean = false,
    val gradeValue: String? = null,
    val gradeComment: String? = null,
    val gradeWeight: Double = 1.0,
    val attendanceNote: String? = null,
    val isVerificationFixture: Boolean = false
)

@Entity(tableName = "subject_grades")
data class SubjectGradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val subject: String,
    val term: Int, // 1..4
    val gradesCsv: String, // e.g. "5,4,5,5,4"
    val averageScore: Double,
    val teacher: String,
    val finalMark: String? = null,
    val isVerificationFixture: Boolean = false
)

@Entity(tableName = "http_logs")
data class HttpLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestampMs: Long,
    val method: String,
    val url: String,
    val statusCode: Int,
    val durationMs: Long,
    val contentType: String,
    val headersSummary: String,
    val responsePreview: String,
    val errorMessage: String? = null
)

@Entity(tableName = "student_profile")
data class StudentProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String,
    val schoolName: String,
    val className: String,
    val lastSyncEpochMs: Long,
    val portalSessionActive: Boolean,
    val isVerificationFixture: Boolean = false
)
