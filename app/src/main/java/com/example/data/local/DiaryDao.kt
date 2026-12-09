package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM lessons ORDER BY dayOfWeekIndex ASC, lessonNumber ASC")
    fun observeAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE dayOfWeekIndex = :dayIndex ORDER BY lessonNumber ASC")
    fun observeLessonsByDay(dayIndex: Int): Flow<List<LessonEntity>>

    @Query("SELECT * FROM subject_grades WHERE term = :term ORDER BY subject ASC")
    fun observeGradesByTerm(term: Int): Flow<List<SubjectGradeEntity>>

    @Query("SELECT * FROM subject_grades ORDER BY term ASC, subject ASC")
    fun observeAllGrades(): Flow<List<SubjectGradeEntity>>

    @Query("SELECT * FROM student_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<StudentProfileEntity?>

    @Query("SELECT * FROM http_logs ORDER BY timestampMs DESC LIMIT 120")
    fun observeHttpLogs(): Flow<List<HttpLogEntity>>

    @Query("SELECT COUNT(*) FROM lessons")
    fun observeLessonCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM subject_grades")
    fun observeGradeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectGrades(grades: List<SubjectGradeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: StudentProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHttpLog(log: HttpLogEntity)

    @Query("UPDATE lessons SET homeworkDone = :done WHERE id = :lessonId")
    suspend fun updateHomeworkDone(lessonId: Int, done: Boolean)

    @Query("DELETE FROM lessons")
    suspend fun clearLessons()

    @Query("DELETE FROM subject_grades")
    suspend fun clearSubjectGrades()

    @Query("DELETE FROM student_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM http_logs")
    suspend fun clearHttpLogs()

    @Query("DELETE FROM lessons WHERE isVerificationFixture = 1")
    suspend fun clearVerificationLessons()

    @Query("DELETE FROM subject_grades WHERE isVerificationFixture = 1")
    suspend fun clearVerificationGrades()

    @Query("DELETE FROM student_profile WHERE isVerificationFixture = 1")
    suspend fun clearVerificationProfile()
}
