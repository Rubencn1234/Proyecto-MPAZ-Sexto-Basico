package com.example.proyectoappsmobiles.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoappsmobiles.data.local.entity.UserEntity
import com.example.proyectoappsmobiles.data.model.UserRole
import com.example.proyectoappsmobiles.data.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel(private val repository: AppRepository) : ViewModel() {

    private val _accounts = MutableStateFlow<List<UserEntity>>(emptyList())
    val accounts: StateFlow<List<UserEntity>> = _accounts.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllUsers().collect { list ->
                _accounts.value = list
                    .filter { !it.email.equals("admin@admin.cl", ignoreCase = true) }
                    .groupBy { it.email.lowercase() }
                    .values
                    .map { group ->
                        group.firstOrNull { !isSeedId(it.id) } ?: group.first()
                    }
                    .sortedWith(compareBy<UserEntity> { it.role.ordinal }.thenBy { it.name.lowercase() })
            }
        }
        refreshUsers()
    }

    private fun isSeedId(id: String): Boolean {
        return id == "utp_01" || id == "doc_01" || id == "est_01" || id == "admin_01"
    }

    fun refreshUsers() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.syncUsersFromFirebase()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun updateUserAccount(
        user: UserEntity,
        newName: String,
        newRole: UserRole,
        newCourseName: String
    ) {
        val cleanName = newName.trim()
        val cleanCourse = newCourseName.trim().ifEmpty { user.courseName }
        if (cleanName.isBlank()) return

        viewModelScope.launch {
            val updated = user.copy(
                name = cleanName,
                role = newRole,
                courseName = cleanCourse
            )
            repository.updateUserAccount(updated)
        }
    }
}
