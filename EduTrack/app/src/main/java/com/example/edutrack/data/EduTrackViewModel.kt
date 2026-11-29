package com.example.edutrack.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.Dispatchers
import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EduTrackViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application
    private val repository = AppRepository(AppDatabase.get(appContext).dao())

    private val _currentAccount = MutableStateFlow<Account?>(null)
    val currentAccount = _currentAccount.asStateFlow()
    private val _authChecked = MutableStateFlow(false)
    val authChecked = _authChecked.asStateFlow()

    val subjects: StateFlow<List<Subject>> =
        currentAccount.flatMapLatest { account ->
            if (account == null) flowOf(emptyList()) else repository.subjects(account.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sessions: StateFlow<List<StudySession>> =
        currentAccount.flatMapLatest { account ->
            if (account == null) flowOf(emptyList()) else repository.sessions(account.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableStateFlow("")
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val savedId = appContext.getSharedPreferences("edutrack_auth", 0)
                .getLong("account_id", 0L)
            if (savedId != 0L) {
                repository.accountById(savedId)?.let {
                    ensureSubjectsFor(it.id)
                    _currentAccount.value = it
                }
            }
            _authChecked.value = true
        }
    }

    fun clearMessage() { _message.value = "" }

    private suspend fun ensureSubjectsFor(accountId: Long) {
        if (repository.subjectCount(accountId) > 0) return
        if (repository.claimLegacySubjects(accountId) > 0) return
        repository.insertSubject(Subject(
            name = "Mathematics", colorHex = "#6750A4", weeklyGoalHours = 6.0,
            ownerAccountId = accountId
        ))
        repository.insertSubject(Subject(
            name = "Computer Science", colorHex = "#006B5F", weeklyGoalHours = 8.0,
            ownerAccountId = accountId
        ))
        repository.insertSubject(Subject(
            name = "English", colorHex = "#9C4146", weeklyGoalHours = 4.0,
            ownerAccountId = accountId
        ))
    }

    fun register(username: String, email: String, password: String) = viewModelScope.launch(Dispatchers.IO) {
        val normalizedEmail = email.trim().lowercase()
        val salt = PasswordHasher.newSalt()
        val account = Account(
            username = username.trim(),
            email = normalizedEmail,
            passwordSalt = salt,
            passwordHash = PasswordHasher.hash(password.toCharArray(), salt)
        )
        val id = repository.insertAccount(account)
        if (id == -1L) {
            _message.value = "An account with this email already exists on this device."
        } else {
            val created = account.copy(id = id)
            ensureSubjectsFor(id)
            appContext.getSharedPreferences("edutrack_auth", 0).edit().putLong("account_id", id).apply()
            _currentAccount.value = created
            _message.value = "Welcome to EduTrack, ${created.username}!"
        }
    }

    fun login(email: String, password: String) = viewModelScope.launch(Dispatchers.IO) {
        val account = repository.accountByEmail(email.trim().lowercase())
        val valid = account != null && PasswordHasher.matches(
            password.toCharArray(), account.passwordSalt, account.passwordHash
        )
        if (valid) {
            ensureSubjectsFor(account.id)
            appContext.getSharedPreferences("edutrack_auth", 0)
                .edit().putLong("account_id", account.id).apply()
            _currentAccount.value = account
        } else {
            _message.value = "Email or password is incorrect."
        }
    }

    fun logout() {
        appContext.getSharedPreferences("edutrack_auth", 0).edit().remove("account_id").apply()
        _currentAccount.value = null
    }

    fun updateProfile(username: String, email: String) = viewModelScope.launch(Dispatchers.IO) {
        val account = _currentAccount.value ?: return@launch
        try {
            val updated = account.copy(username = username.trim(), email = email.trim().lowercase())
            repository.updateAccount(updated)
            _currentAccount.value = updated
            _message.value = "Profile updated"
        } catch (_: SQLiteConstraintException) {
            _message.value = "That email is already in use."
        }
    }

    fun materials(subjectId: Long) = repository.materials(subjectId)

    fun saveMaterial(material: StudyMaterial) = viewModelScope.launch {
        if (material.id == 0L) repository.insertMaterial(material) else repository.updateMaterial(material)
        _message.value = if (material.type == "Note") "Study note saved" else "Study file added"
    }

    fun setMaterialCompleted(material: StudyMaterial, completed: Boolean) = viewModelScope.launch {
        repository.updateMaterial(
            material.copy(
                completed = completed,
                completedAtMillis = if (completed) System.currentTimeMillis() else 0L
            )
        )
        _message.value = if (completed) "Progress updated" else "Marked as in progress"
    }

    fun deleteMaterial(material: StudyMaterial) = viewModelScope.launch {
        repository.deleteMaterial(material)
        _message.value = "Study item deleted"
    }

    fun saveSubject(subject: Subject) = viewModelScope.launch {
        val ownerId = _currentAccount.value?.id ?: return@launch
        if (subject.id == 0L) {
            repository.insertSubject(subject.copy(ownerAccountId = ownerId))
        } else {
            repository.updateSubject(subject)
        }
        _message.value = if (subject.id == 0L) "Subject added" else "Subject updated"
    }

    fun deleteSubject(subject: Subject) = viewModelScope.launch {
        repository.deleteSubject(subject)
        _message.value = "Subject deleted"
    }

    fun saveSession(session: StudySession) = viewModelScope.launch {
        if (session.id == 0L) repository.insertSession(session) else repository.updateSession(session)
        _message.value = if (session.id == 0L) "Study session logged" else "Session updated"
    }

    fun deleteSession(session: StudySession) = viewModelScope.launch {
        repository.deleteSession(session)
        _message.value = "Session deleted"
    }

    suspend fun getSession(id: Long): StudySession? {
        val ownerId = _currentAccount.value?.id ?: return null
        return repository.getSession(id, ownerId)
    }
}
