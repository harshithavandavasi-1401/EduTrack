package com.example.edutrack.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val dao: AppDao) {
    suspend fun insertSubject(subject: Subject) = dao.insertSubject(subject)
    suspend fun updateSubject(subject: Subject) = dao.updateSubject(subject)
    suspend fun deleteSubject(subject: Subject) = dao.deleteSubject(subject)
    suspend fun insertSession(session: StudySession) = dao.insertSession(session)
    suspend fun updateSession(session: StudySession) = dao.updateSession(session)
    suspend fun deleteSession(session: StudySession) = dao.deleteSession(session)
    suspend fun getSession(id: Long, accountId: Long) = dao.getSession(id, accountId)
    fun subjects(accountId: Long): Flow<List<Subject>> = dao.getSubjects(accountId)
    fun sessions(accountId: Long): Flow<List<StudySession>> = dao.getSessions(accountId)
    suspend fun subjectCount(accountId: Long) = dao.countSubjects(accountId)
    suspend fun claimLegacySubjects(accountId: Long) = dao.claimLegacySubjects(accountId)
    suspend fun accountByEmail(email: String) = dao.getAccountByEmail(email)
    suspend fun accountById(id: Long) = dao.getAccountById(id)
    suspend fun insertAccount(account: Account) = dao.insertAccount(account)
    suspend fun updateAccount(account: Account) = dao.updateAccount(account)
    fun materials(subjectId: Long): Flow<List<StudyMaterial>> = dao.getMaterials(subjectId)
    suspend fun insertMaterial(material: StudyMaterial) = dao.insertMaterial(material)
    suspend fun updateMaterial(material: StudyMaterial) = dao.updateMaterial(material)
    suspend fun deleteMaterial(material: StudyMaterial) = dao.deleteMaterial(material)
}
