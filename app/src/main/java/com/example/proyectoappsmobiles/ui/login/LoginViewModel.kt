package com.example.proyectoappsmobiles.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.UserRole
import com.example.proyectoappsmobiles.data.repository.AppRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(private val repository: AppRepository) : ViewModel() {

    private val _users = MutableStateFlow<List<UserEntity>>(emptyList())
    val users: StateFlow<List<UserEntity>> = _users.asStateFlow()

    private val _nameInput = MutableStateFlow("")
    val nameInput: StateFlow<String> = _nameInput.asStateFlow()

    private val _emailInput = MutableStateFlow("estudiante@mpaz.cl")
    val emailInput: StateFlow<String> = _emailInput.asStateFlow()

    private val _passwordInput = MutableStateFlow("123456")
    val passwordInput: StateFlow<String> = _passwordInput.asStateFlow()

    private val _isRegisterMode = MutableStateFlow(false)
    val isRegisterMode: StateFlow<Boolean> = _isRegisterMode.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllUsers().collect { userList ->
                _users.value = userList
            }
        }
    }

    fun onNameChange(newName: String) {
        _nameInput.value = newName
        _errorMessage.value = null
    }

    fun onEmailChange(newEmail: String) {
        _emailInput.value = newEmail.lowercase().trim()
        _errorMessage.value = null
    }

    fun onPasswordChange(newPassword: String) {
        _passwordInput.value = newPassword
        _errorMessage.value = null
    }

    fun toggleAuthMode() {
        _isRegisterMode.value = !_isRegisterMode.value
        _errorMessage.value = null
    }

    fun selectPresetEmail(presetEmail: String) {
        _emailInput.value = presetEmail
        _errorMessage.value = null
    }

    fun signOut() {
        repository.signOut()
    }

    fun login(
        onUtp: () -> Unit,
        onDocente: () -> Unit,
        onEstudiante: (String) -> Unit,
        onAdmin: () -> Unit
    ) {
        val currentEmail = _emailInput.value.trim().lowercase()
        val currentPassword = _passwordInput.value

        if (currentEmail.isBlank() || !currentEmail.contains("@")) {
            _errorMessage.value = "Ingresa un correo electrónico válido."
            return
        }
        if (currentPassword.length < 6) {
            _errorMessage.value = "La contraseña debe tener al menos 6 caracteres."
            return
        }
        if (_isRegisterMode.value && currentEmail == "admin@admin.cl") {
            _errorMessage.value = "El correo admin@admin.cl está reservado para administración."
            return
        }
        if (_isRegisterMode.value && _nameInput.value.isBlank()) {
            _errorMessage.value = "Ingresa tu nombre completo para registrarte."
            return
        }

        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            val result = if (_isRegisterMode.value) {
                repository.registerWithEmail(
                    name = _nameInput.value,
                    email = currentEmail,
                    password = currentPassword
                )
            } else {
                repository.signInWithEmail(
                    email = currentEmail,
                    password = currentPassword
                )
            }

            _isLoading.value = false

            result.onSuccess { user ->
                when (user.role) {
                    UserRole.UTP -> onUtp()
                    UserRole.DOCENTE -> onDocente()
                    UserRole.ESTUDIANTE -> onEstudiante(user.id)
                    UserRole.ADMIN -> onAdmin()
                }
            }.onFailure { throwable ->
                _errorMessage.value = mapAuthError(throwable)
            }
        }
    }

    private fun mapAuthError(error: Throwable): String {
        return when (error) {
            is FirebaseAuthWeakPasswordException ->
                "La contraseña es muy débil (mínimo 6 caracteres)."
            is FirebaseAuthInvalidUserException ->
                "No existe una cuenta registrada con ese correo."
            is FirebaseAuthInvalidCredentialsException ->
                "Correo o contraseña incorrectos."
            is FirebaseAuthUserCollisionException ->
                "Ya existe una cuenta registrada con ese correo."
            is FirebaseNetworkException ->
                "Sin conexión a internet. Verifica tu red."
            is FirebaseAuthException ->
                "Error de autenticación (${error.errorCode}): ${error.localizedMessage ?: "intenta nuevamente"}"
            else ->
                error.localizedMessage ?: "No se pudo autenticar. Intenta nuevamente."
        }
    }
}
