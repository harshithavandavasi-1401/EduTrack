package com.example.edutrack.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM accounts WHERE email = :email LIMIT 1")
    suspend fun getAccountByEmail(email: String): Account?

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): Account?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccount(account: Account): Long

    @Update
    suspend fun updateAccount(account: Account)

    @Query("SELECT * FROM study_materials WHERE subjectId = :subjectId ORDER BY createdAtMillis DESC")
    fun getMaterials(subjectId: Long): Flow<List<StudyMaterial>>

    @Insert
    suspend fun insertMaterial(material: StudyMaterial): Long

    @Update
    suspend fun updateMaterial(material: StudyMaterial)

    @Delete
    suspend fun deleteMaterial(material: StudyMaterial)

    @Query("SELECT * FROM subjects WHERE ownerAccountId = :accountId ORDER BY name")
    fun getSubjects(accountId: Long): Flow<List<Subject>>

    @Query("SELECT COUNT(*) FROM subjects WHERE ownerAccountId = :accountId")
    suspend fun countSubjects(accountId: Long): Int

    @Query("UPDATE subjects SET ownerAccountId = :accountId WHERE ownerAccountId = 0")
    suspend fun claimLegacySubjects(accountId: Long): Int

    @Query("SELECT study_sessions.* FROM study_sessions INNER JOIN subjects ON subjects.id = study_sessions.subjectId WHERE subjects.ownerAccountId = :accountId ORDER BY study_sessions.dateMillis DESC")
    fun getSessions(accountId: Long): Flow<List<StudySession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: Subject): Long

    @Update
    suspend fun updateSubject(subject: Subject)

    @Delete
    suspend fun deleteSubject(subject: Subject)

    @Query("SELECT study_sessions.* FROM study_sessions INNER JOIN subjects ON subjects.id = study_sessions.subjectId WHERE study_sessions.id = :id AND subjects.ownerAccountId = :accountId")
    suspend fun getSession(id: Long, accountId: Long): StudySession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySession): Long

    @Update
    suspend fun updateSession(session: StudySession)

    @Delete
    suspend fun deleteSession(session: StudySession)
}
